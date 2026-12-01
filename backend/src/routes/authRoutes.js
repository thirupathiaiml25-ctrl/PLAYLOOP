const express = require('express');
const crypto = require('crypto');
const { User, Game, InAppNotification } = require('../models/schemas');
const { shortId, fullId, sanitizeUser } = require('../utils/helpers');

const router = express.Router();
const pendingOtps = new Map(); // email -> { code, expiresAt }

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
    res.status(500).json({ error: err.message });
  }
});

// POST /api/auth/login
router.post('/login', async (req, res) => {
  try {
    const identity = (req.body.identity || req.body.email || '').trim();
    const password = req.body.password;
    const passwordless = Boolean(req.body.passwordless);

    if (!identity) {
      return res.status(400).json({ error: 'Email or username is required' });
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
      return res.status(404).json({ error: 'No account found with this email or username.' });
    }

    if (!passwordless && user.password && password !== undefined && user.password !== password) {
      return res.status(401).json({ error: 'Incorrect password. Please verify and try again.' });
    }

    res.json({ success: true, user: sanitizeUser(user) });
  } catch (err) {
    res.status(500).json({ error: err.message });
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
      role = 'PLAYER',
      preferredSports,
      skillLevel = 'Intermediate',
      locationArea = 'Indiranagar, Bangalore',
      latitude = 12.9716,
      longitude = 77.5946,
      password = ''
    } = req.body;

    const cleanEmail = (email || '').trim().toLowerCase();
    const cleanName = (displayName || name || '').trim();
    let cleanUsername = (username || '').trim().toLowerCase();

    if (!cleanEmail) {
      return res.status(400).json({ error: 'Email is required' });
    }

    const existingEmail = await User.findOne({ email: cleanEmail });
    if (existingEmail) {
      return res.status(409).json({ error: 'An account with this email already exists.' });
    }

    if (cleanUsername) {
      const existingUsername = await User.findOne({
        username: new RegExp(`^${escapeRegex(cleanUsername)}$`, 'i')
      });
      if (existingUsername) {
        return res.status(409).json({ error: `Username '@${cleanUsername}' is already taken.` });
      }
    } else {
      const base = cleanEmail.split('@')[0].replace(/[^a-z0-9_]/g, '').slice(0, 14) || 'player';
      cleanUsername = base;
      let tries = 0;
      while (await User.findOne({ username: cleanUsername })) {
        cleanUsername = `${base}_${Math.floor(100 + Math.random() * 900)}`;
        tries++;
        if (tries > 15) break;
      }
    }

    const sportsStr = Array.isArray(preferredSports)
      ? preferredSports.join(',')
      : preferredSports || (role === 'OWNER' ? 'Football,Cricket' : 'Cricket,Football,Badminton');

    const userId = id || shortId('user');
    const created = await User.create({
      id: userId,
      email: cleanEmail,
      username: cleanUsername,
      displayName: cleanName || cleanUsername,
      role: role === 'OWNER' ? 'OWNER' : 'PLAYER',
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
          ? 'Register your sports arena in Owner Portal to generate 7-day booking slots and accept reservations.'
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
    res.status(500).json({ error: err.message });
  }
});

// POST /api/auth/reset-password
router.post('/reset-password', async (req, res) => {
  try {
    const email = (req.body.email || '').trim().toLowerCase();
    const newPassword = req.body.newPassword || '';
    if (!email || newPassword.length < 6) {
      return res.status(400).json({ error: 'Valid email and password (min 6 chars) required.' });
    }
    const user = await User.findOne({ email });
    if (!user) {
      return res.status(404).json({ error: 'No account found with this email' });
    }
    user.password = newPassword;
    await user.save();
    res.json({ success: true });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// PUT /api/auth/users/:userId
router.put('/users/:userId', async (req, res) => {
  try {
    const user = await User.findOne({ id: req.params.userId });
    if (!user) {
      return res.status(404).json({ error: 'User not found' });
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
    res.status(500).json({ error: err.message });
  }
});

// POST /api/auth/send-otp
router.post('/send-otp', async (req, res) => {
  try {
    const email = (req.body.email || '').trim().toLowerCase();
    const recipientName = (req.body.name || 'PlayLoop Athlete').trim();
    if (!email || !email.includes('@') || !email.includes('.')) {
      return res.status(400).json({ error: 'Please enter a valid email address' });
    }

    const apiKey = (process.env.BREVO_API_KEY || '').trim();
    const senderEmail = (process.env.BREVO_SENDER_EMAIL || 'tirupatiakashkumar@gmail.com').trim();
    const senderName = (process.env.BREVO_SENDER_NAME || 'PlayLoop Sports').trim();
    if (!apiKey) {
      return res.status(503).json({
        error: 'BREVO_API_KEY is not configured on this server. Add it to environment variables to enable Email OTP.'
      });
    }

    const code = String(crypto.randomInt(100000, 1000000));
    const brevoRes = await fetch('https://api.brevo.com/v3/smtp/email', {
      method: 'POST',
      headers: {
        accept: 'application/json',
        'content-type': 'application/json',
        'api-key': apiKey
      },
      body: JSON.stringify({
        sender: { name: senderName, email: senderEmail },
        to: [{ email, name: recipientName }],
        subject: `PlayLoop Login Verification Code: ${code}`,
        textContent: `Your PlayLoop one-time login code is ${code}. Valid for 10 minutes.`,
        htmlContent: `<div style="font-family:sans-serif;padding:24px;background:#0A192F;color:#E2E8F0;border-radius:12px;"><h2>PlayLoop Verification Code</h2><p>Use this 6-digit code to sign in (valid 10 minutes):</p><div style="font-size:32px;font-weight:800;letter-spacing:6px;color:#10B981;margin:16px 0;">${code}</div></div>`
      })
    });

    if (!brevoRes.ok) {
      const errText = await brevoRes.text();
      return res.status(brevoRes.status).json({ error: `Brevo error: ${errText}` });
    }

    pendingOtps.set(email, { code, expiresAt: Date.now() + 10 * 60 * 1000 });
    res.json({ success: true, message: `Verification code sent to ${email}!` });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/auth/verify-otp
router.post('/verify-otp', async (req, res) => {
  try {
    const email = (req.body.email || '').trim().toLowerCase();
    const code = (req.body.code || '').trim();
    const record = pendingOtps.get(email);
    if (!record) {
      return res.status(400).json({ error: 'No pending OTP found. Please request a new code.' });
    }
    if (Date.now() > record.expiresAt) {
      pendingOtps.delete(email);
      return res.status(400).json({ error: 'OTP has expired. Please request a new code.' });
    }
    if (record.code !== code) {
      return res.status(401).json({ error: 'Invalid 6-digit verification code.' });
    }

    pendingOtps.delete(email);
    let user = await User.findOne({ email });
    if (!user) {
      const role = req.body.role === 'OWNER' ? 'OWNER' : 'PLAYER';
      const base = email.split('@')[0].replace(/[^a-z0-9_]/g, '').slice(0, 14) || 'player';
      let username = (req.body.username || base).trim().toLowerCase();
      let tries = 0;
      while (await User.findOne({ username })) {
        username = `${base}_${Math.floor(100 + Math.random() * 900)}`;
        tries++;
        if (tries > 15) break;
      }
      const displayName = (req.body.displayName || base).trim();
      user = await User.create({
        id: shortId('user'),
        email,
        username,
        displayName,
        role,
        preferredSports: role === 'OWNER' ? 'Football,Cricket' : 'Cricket,Football,Badminton',
        locationArea: 'Indiranagar, Bangalore',
        locationSharingEnabled: role !== 'OWNER'
      });
      await InAppNotification.create({
        id: fullId('notif'),
        userId: user.id,
        title: `Welcome to PlayLoop, ${user.displayName}!`,
        message: 'Your email is verified and your PlayLoop account is live on MongoDB Atlas.',
        type: 'SYSTEM'
      });
    }

    res.json({ success: true, user: sanitizeUser(user) });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

function escapeRegex(str) {
  return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

module.exports = router;
