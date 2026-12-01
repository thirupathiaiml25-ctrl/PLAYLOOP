const express = require('express');
const crypto = require('crypto');
const { User, Game, InAppNotification } = require('../models/schemas');
const { shortId, fullId, sanitizeUser } = require('../utils/helpers');

const router = express.Router();
const pendingOtps = new Map(); // email -> { code, expiresAt, mode }

// GET /api/auth/check-username/:username
router.get('/check-username/:username', async (req, res) => {
  try {
    const username = (req.params.username || '').trim().toLowerCase();
    if (!username) {
      return res.json({ available: false, username: null });
    }
    const existing = await User.findOne({ username: new RegExp(`^${escapeRegex(username)}$`, 'i') });
    res.json({ available: !existing, username });
  } catch (err) {
    res.status(500).json({ error: 'Unable to check username right now. Please try again.' });
  }
});

// POST /api/auth/send-otp
router.post('/send-otp', async (req, res) => {
  try {
    const email = (req.body.email || '').trim().toLowerCase();
    const recipientName = (req.body.name || 'PlayLoop Athlete').trim();
    const mode = req.body.mode === 'signup' ? 'signup' : 'login';

    if (!email || !email.includes('@') || !email.includes('.')) {
      return res.status(400).json({ error: 'Please enter a valid email address.' });
    }

    const existingEmail = await User.findOne({ email });

    if (mode === 'login') {
      if (!existingEmail) {
        return res.status(404).json({
          error: 'No account found with this email. Please sign up first.'
        });
      }
    } else {
      const role = req.body.role;
      const username = (req.body.username || '').trim().toLowerCase();
      if (role !== 'PLAYER' && role !== 'OWNER') {
        return res.status(400).json({ error: 'Please select a role (Player or Turf Owner).' });
      }
      if (!username || !/^[a-zA-Z0-9_]{3,20}$/.test(username)) {
        return res.status(400).json({
          error: 'Username must be 3–20 characters using letters, numbers, or underscores.'
        });
      }
      if (existingEmail) {
        return res.status(409).json({
          error: 'An account with this email already exists. Please log in instead.'
        });
      }
      const existingUsername = await User.findOne({
        username: new RegExp(`^${escapeRegex(username)}$`, 'i')
      });
      if (existingUsername) {
        return res.status(409).json({
          error: `Username '@${username}' is already taken. Please choose another.`
        });
      }
    }

    const apiKey = (process.env.BREVO_API_KEY || '').trim();
    const senderEmail = (process.env.BREVO_SENDER_EMAIL || 'tirupatiakashkumar@gmail.com').trim();
    const senderName = (process.env.BREVO_SENDER_NAME || 'PlayLoop Sports').trim();
    if (!apiKey) {
      return res.status(503).json({
        error: 'Email verification is temporarily unavailable. Please try again later.'
      });
    }

    const code = String(crypto.randomInt(100000, 1000000));
    const subjectLine =
      mode === 'signup'
        ? `Verify your PlayLoop account: ${code}`
        : `PlayLoop Login Verification Code: ${code}`;

    const mailRes = await fetch('https://api.brevo.com/v3/smtp/email', {
      method: 'POST',
      headers: {
        accept: 'application/json',
        'content-type': 'application/json',
        'api-key': apiKey
      },
      body: JSON.stringify({
        sender: { name: senderName, email: senderEmail },
        to: [{ email, name: recipientName }],
        subject: subjectLine,
        textContent: `Your PlayLoop verification code is ${code}. Valid for 10 minutes.`,
        htmlContent: `<div style="font-family:sans-serif;padding:24px;background:#0A192F;color:#E2E8F0;border-radius:12px;"><h2>PlayLoop Email Verification</h2><p>Use this 6-digit code to continue (valid for 10 minutes):</p><div style="font-size:32px;font-weight:800;letter-spacing:6px;color:#10B981;margin:16px 0;">${code}</div><p style="color:#94A3B8;font-size:12px;">If you did not request this code, you can ignore this email.</p></div>`
      })
    });

    if (!mailRes.ok) {
      return res.status(502).json({
        error: 'Could not send verification email right now. Please check your email address and try again.'
      });
    }

    pendingOtps.set(email, { code, expiresAt: Date.now() + 10 * 60 * 1000, mode });
    res.json({ success: true, message: `6-digit verification code sent to ${email}.` });
  } catch (err) {
    res.status(500).json({ error: 'Unable to send verification code. Please try again.' });
  }
});

// POST /api/auth/verify-otp (Login for existing registered users only)
router.post('/verify-otp', async (req, res) => {
  try {
    const email = (req.body.email || '').trim().toLowerCase();
    const code = (req.body.code || '').trim();

    const user = await User.findOne({ email });
    if (!user) {
      return res.status(404).json({
        error: 'No account found with this email. Please sign up first.'
      });
    }

    const record = pendingOtps.get(email);
    if (!record) {
      return res.status(400).json({ error: 'No pending verification code found. Please request a new code.' });
    }
    if (Date.now() > record.expiresAt) {
      pendingOtps.delete(email);
      return res.status(400).json({ error: 'Verification code has expired. Please request a new one.' });
    }
    if (record.code !== code) {
      return res.status(401).json({ error: 'Invalid 6-digit verification code.' });
    }

    pendingOtps.delete(email);
    res.json({ success: true, user: sanitizeUser(user) });
  } catch (err) {
    res.status(500).json({ error: 'Unable to verify code right now. Please try again.' });
  }
});

// POST /api/auth/login
router.post('/login', async (req, res) => {
  try {
    const identity = (req.body.identity || req.body.email || '').trim();
    const password = req.body.password;
    const passwordless = Boolean(req.body.passwordless);

    if (!identity) {
      return res.status(400).json({ error: 'Please enter your email or username.' });
    }

    const query = identity.includes('@')
      ? { email: identity.toLowerCase() }
      : {
          $or: [
            { username: new RegExp(`^${escapeRegex(identity)}$`, 'i') },
            { email: identity.toLowerCase() }
          ]
        };

    const user = await User.findOne(query);
    if (!user) {
      return res.status(404).json({
        error: 'No account found for this email or username. Please sign up first.'
      });
    }

    if (!passwordless && user.password && password !== undefined && user.password !== password) {
      return res.status(401).json({ error: 'Incorrect password. Please verify and try again.' });
    }

    res.json({ success: true, user: sanitizeUser(user) });
  } catch (err) {
    res.status(500).json({ error: 'Unable to sign in right now. Please try again.' });
  }
});

// POST /api/auth/register
router.post('/register', async (req, res) => {
  try {
    const {
      id,
      email,
      username,
      displayName,
      name,
      role,
      preferredSports,
      skillLevel = 'Intermediate',
      locationArea = 'Indiranagar, Bangalore',
      latitude = 12.9716,
      longitude = 77.5946,
      password = '',
      otpCode,
      emailVerified = false
    } = req.body;

    if (role !== 'PLAYER' && role !== 'OWNER') {
      return res.status(400).json({ error: 'Please select a role (Player or Turf Owner).' });
    }

    const cleanEmail = (email || '').trim().toLowerCase();
    const cleanName = (displayName || name || '').trim();
    const cleanUsername = (username || '').trim().toLowerCase();

    if (!cleanName) {
      return res.status(400).json({ error: 'Please enter your full name.' });
    }
    if (!cleanUsername || !/^[a-zA-Z0-9_]{3,20}$/.test(cleanUsername)) {
      return res.status(400).json({
        error: 'Username must be 3–20 characters using letters, numbers, or underscores.'
      });
    }
    if (!cleanEmail || !cleanEmail.includes('@') || !cleanEmail.includes('.')) {
      return res.status(400).json({ error: 'Please enter a valid email address.' });
    }

    // Verify Email OTP during signup (unless already verified by Android OTP/Google provider)
    if (!emailVerified) {
      const code = (otpCode || '').trim();
      const record = pendingOtps.get(cleanEmail);
      if (!record || record.mode !== 'signup') {
        return res.status(400).json({ error: 'Please request an email verification code first.' });
      }
      if (Date.now() > record.expiresAt) {
        pendingOtps.delete(cleanEmail);
        return res.status(400).json({ error: 'Verification code has expired. Please request a new one.' });
      }
      if (record.code !== code) {
        return res.status(401).json({ error: 'Invalid 6-digit verification code. Please check your email.' });
      }
      pendingOtps.delete(cleanEmail);
    }

    const existingEmail = await User.findOne({ email: cleanEmail });
    if (existingEmail) {
      return res.status(409).json({ error: 'An account with this email already exists. Please log in.' });
    }

    const existingUsername = await User.findOne({
      username: new RegExp(`^${escapeRegex(cleanUsername)}$`, 'i')
    });
    if (existingUsername) {
      return res.status(409).json({ error: `Username '@${cleanUsername}' is already taken.` });
    }

    const sportsStr = Array.isArray(preferredSports)
      ? preferredSports.join(',')
      : preferredSports || (role === 'OWNER' ? 'Football,Cricket' : 'Cricket,Football,Badminton');

    const userId = id || shortId('user');
    const created = await User.create({
      id: userId,
      email: cleanEmail,
      username: cleanUsername,
      displayName: cleanName,
      role,
      preferredSports: sportsStr,
      skillLevel,
      locationArea,
      latitude,
      longitude,
      locationSharingEnabled: role !== 'OWNER',
      password
    });

    await InAppNotification.create({
      id: fullId('notif'),
      userId: created.id,
      title: `Welcome to PlayLoop, ${created.displayName}!`,
      message:
        created.role === 'OWNER'
          ? 'Register your sports arena in Venue Management to generate booking slots and accept reservations.'
          : 'Discover nearby turfs, invite radar teammates, and split booking costs seamlessly.',
      type: 'SYSTEM'
    });

    if (created.role === 'PLAYER') {
      const sampleGame = await Game.findOne({ id: 'game_weekend_7v7', status: 'OPEN' });
      if (sampleGame) {
        await InAppNotification.create({
          id: fullId('notif'),
          userId: created.id,
          title: `Squad Invitation from ${sampleGame.creatorName}`,
          message: `Join '${sampleGame.title}' at ${sampleGame.facilityName} (${sampleGame.date}, ${sampleGame.startTime}).`,
          type: 'INVITATION',
          referenceId: sampleGame.id,
          senderId: sampleGame.creatorId,
          senderName: sampleGame.creatorName,
          requestStatus: 'PENDING'
        });
      }
    }

    res.status(201).json({ success: true, user: sanitizeUser(created) });
  } catch (err) {
    res.status(500).json({ error: 'Unable to complete sign up right now. Please try again.' });
  }
});

// POST /api/auth/reset-password
router.post('/reset-password', async (req, res) => {
  try {
    const email = (req.body.email || '').trim().toLowerCase();
    const newPassword = req.body.newPassword || '';
    if (!email || newPassword.length < 6) {
      return res.status(400).json({ error: 'Valid email and password (min 6 characters) required.' });
    }
    const user = await User.findOne({ email });
    if (!user) {
      return res.status(404).json({ error: 'No account found with this email. Please sign up first.' });
    }
    user.password = newPassword;
    await user.save();
    res.json({ success: true });
  } catch (err) {
    res.status(500).json({ error: 'Unable to reset password right now. Please try again.' });
  }
});

// PUT /api/auth/users/:userId
router.put('/users/:userId', async (req, res) => {
  try {
    const user = await User.findOne({ id: req.params.userId });
    if (!user) {
      return res.status(404).json({ error: 'User not found.' });
    }

    const allowedFields = [
      'displayName',
      'locationArea',
      'preferredSports',
      'skillLevel',
      'locationSharingEnabled',
      'latitude',
      'longitude',
      'avatarUrl'
    ];
    for (const field of allowedFields) {
      if (req.body[field] !== undefined) {
        user[field] = req.body[field];
      }
    }
    await user.save();
    res.json({ success: true, user: sanitizeUser(user) });
  } catch (err) {
    res.status(500).json({ error: 'Unable to update profile right now.' });
  }
});

function escapeRegex(str) {
  return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

module.exports = router;
