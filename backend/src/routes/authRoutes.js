const express = require('express');
const { User, Game, InAppNotification } = require('../models/schemas');
const { shortId, fullId, sanitizeUser } = require('../utils/helpers');

const router = express.Router();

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

function escapeRegex(str) {
  return str.replace(/[.*+?^${}()|[\]\\]/g, '\\$&');
}

module.exports = router;
