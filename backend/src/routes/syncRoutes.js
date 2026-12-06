const express = require('express');
const {
  User,
  Facility,
  Slot,
  Booking,
  Game,
  GameMember,
  PlayerRating,
  InAppNotification,
  ChatMessage
} = require('../models/schemas');
const { sanitizeUser } = require('../utils/helpers');

const router = express.Router();

// GET /api/sync?userId=...
router.get('/', async (req, res) => {
  try {
    const userId = (req.query.userId || '').trim();

    const [players, facilities, slots, games, gameMembers, chatMessages] = await Promise.all([
      User.find({ role: 'PLAYER' }),
      Facility.find().sort({ rating: -1 }),
      Slot.find().sort({ date: 1, startTime: 1 }),
      Game.find({ status: { $ne: 'CANCELLED' } }).sort({ createdAt: -1 }),
      GameMember.find(),
      ChatMessage.find().sort({ timestamp: 1 })
    ]);

    const currentUserDoc = userId ? await User.findOne({ id: userId }) : null;
    const ownedFacilityIds =
      currentUserDoc?.role === 'OWNER'
        ? facilities.filter((f) => f.ownerId === userId).map((f) => f.id)
        : [];

    const bookingFilter = userId
      ? {
          $or: [{ userId }, { facilityId: { $in: ownedFacilityIds } }]
        }
      : {};

    const [bookings, notifications, ratings] = await Promise.all([
      userId ? Booking.find(bookingFilter).sort({ createdAt: -1 }) : [],
      userId
        ? InAppNotification.find({ $or: [{ userId }, { senderId: userId }] }).sort({ createdAt: -1 })
        : [],
      PlayerRating.find().sort({ createdAt: -1 })
    ]);

    res.json({
      success: true,
      currentUser: sanitizeUser(currentUserDoc),
      players: players.map(sanitizeUser),
      facilities: facilities.map((f) => f.toJSON()),
      slots: slots.map((s) => s.toJSON()),
      bookings: bookings.map((b) => b.toJSON()),
      games: games.map((g) => g.toJSON()),
      gameMembers: gameMembers.map((m) => m.toJSON()),
      notifications: notifications.map((n) => n.toJSON()),
      ratings: ratings.map((r) => r.toJSON()),
      chatMessages: chatMessages.map((c) => c.toJSON())
    });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

module.exports = router;
