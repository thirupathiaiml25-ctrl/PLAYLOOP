const express = require('express');
const { Facility, User } = require('../models/schemas');
const { sanitizeUser } = require('../utils/helpers');

const router = express.Router();

// GET /api/radar/nearby?lat=...&lon=...&maxDistance=5000
router.get('/nearby', async (req, res) => {
  try {
    const lat = parseFloat(req.query.lat);
    const lon = parseFloat(req.query.lon);
    const maxDistance = parseInt(req.query.maxDistance, 10) || 5000;

    if (Number.isNaN(lat) || Number.isNaN(lon)) {
      return res.status(400).json({ error: 'Valid lat and lon query params are required' });
    }

    const nearQuery = {
      geoLocation: {
        $near: {
          $geometry: { type: 'Point', coordinates: [lon, lat] },
          $maxDistance: maxDistance
        }
      }
    };

    const facilities = await Facility.find(nearQuery);
    const players = await User.find({
      role: 'PLAYER',
      locationSharingEnabled: true,
      ...nearQuery
    });

    res.json({
      success: true,
      data: {
        facilities: facilities.map((f) => f.toJSON()),
        players: players.map(sanitizeUser)
      }
    });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/radar/location
router.post('/location', async (req, res) => {
  try {
    const { userId, latitude, longitude, area, enabled } = req.body;
    const user = await User.findOne({ id: userId });
    if (!user) {
      return res.status(404).json({ error: 'User not found' });
    }
    if (latitude !== undefined) user.latitude = latitude;
    if (longitude !== undefined) user.longitude = longitude;
    if (area !== undefined && area !== null) user.locationArea = area;
    if (enabled !== undefined) user.locationSharingEnabled = Boolean(enabled);
    await user.save();

    res.json({ success: true, user: sanitizeUser(user) });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

module.exports = router;
