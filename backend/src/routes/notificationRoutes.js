const express = require('express');
const { InAppNotification } = require('../models/schemas');

const router = express.Router();

// GET /api/notifications/:userId
router.get('/:userId', async (req, res) => {
  try {
    const uid = req.params.userId;
    const notifications = await InAppNotification.find({
      $or: [{ userId: uid }, { senderId: uid }]
    }).sort({
      createdAt: -1
    });
    res.json({ success: true, notifications: notifications.map((n) => n.toJSON()) });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// PATCH /api/notifications/:id/read
router.patch('/:id/read', async (req, res) => {
  try {
    await InAppNotification.updateOne({ id: req.params.id }, { $set: { isRead: true } });
    res.json({ success: true });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// PATCH /api/notifications/read-all/:userId
router.patch('/read-all/:userId', async (req, res) => {
  try {
    await InAppNotification.updateMany({ userId: req.params.userId }, { $set: { isRead: true } });
    res.json({ success: true });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

module.exports = router;
