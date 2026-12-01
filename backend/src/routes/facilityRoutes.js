const express = require('express');
const { Facility, Slot, Booking, InAppNotification } = require('../models/schemas');
const { shortId, fullId, getNextNDates, generateSlotsForFacility } = require('../utils/helpers');

const router = express.Router();

// GET /api/facilities
router.get('/', async (_req, res) => {
  try {
    const facilities = await Facility.find().sort({ rating: -1 });
    res.json({ success: true, facilities: facilities.map((f) => f.toJSON()) });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/facilities (register facility + generate slots)
router.post('/', async (req, res) => {
  try {
    const facilityData = req.body.facility || req.body;
    const dates = Array.isArray(req.body.dates) && req.body.dates.length > 0
      ? req.body.dates
      : getNextNDates(7);

    const id = facilityData.id || shortId('fac');
    const facility = await Facility.create({
      ...facilityData,
      id
    });

    const slots = generateSlotsForFacility(facility, dates);
    if (slots.length > 0) {
      await Slot.bulkWrite(
        slots.map((slot) => ({
          updateOne: {
            filter: { id: slot.id },
            update: { $setOnInsert: slot },
            upsert: true
          }
        }))
      );
    }

    const createdSlots = await Slot.find({ facilityId: facility.id });
    res.status(201).json({
      success: true,
      facility: facility.toJSON(),
      slots: createdSlots.map((s) => s.toJSON())
    });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// PUT /api/facilities/:facilityId
router.put('/:facilityId', async (req, res) => {
  try {
    const facility = await Facility.findOne({ id: req.params.facilityId });
    if (!facility) {
      return res.status(404).json({ error: 'Facility not found' });
    }
    const updatable = [
      'name',
      'description',
      'sports',
      'address',
      'area',
      'latitude',
      'longitude',
      'pricePerHourPaise',
      'slotDurationMinutes',
      'openTime',
      'closeTime',
      'amenities',
      'isIndoor',
      'contactPhone',
      'imageUrl'
    ];
    for (const key of updatable) {
      if (req.body[key] !== undefined) {
        facility[key] = req.body[key];
      }
    }
    await facility.save();
    res.json({ success: true, facility: facility.toJSON() });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// DELETE /api/facilities/:facilityId
router.delete('/:facilityId', async (req, res) => {
  try {
    await Slot.deleteMany({ facilityId: req.params.facilityId });
    await Facility.deleteOne({ id: req.params.facilityId });
    res.json({ success: true });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// GET /api/facilities/:facilityId/slots
router.get('/:facilityId/slots', async (req, res) => {
  try {
    const query = { facilityId: req.params.facilityId };
    if (req.query.date) {
      query.date = req.query.date;
    }
    const slots = await Slot.find(query).sort({ date: 1, startTime: 1 });
    res.json({ success: true, slots: slots.map((s) => s.toJSON()) });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// PATCH /api/facilities/slots/:slotId/block
router.patch('/slots/:slotId/block', async (req, res) => {
  try {
    const slot = await Slot.findOneAndUpdate(
      { id: req.params.slotId },
      { $set: { isBlocked: Boolean(req.body.blocked) } },
      { new: true }
    );
    if (!slot) {
      return res.status(404).json({ error: 'Slot not found' });
    }
    res.json({ success: true, slot: slot.toJSON() });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/facilities/book (Atomic double-booking prevention)
router.post('/book', async (req, res) => {
  try {
    const { slotId, userId, userName = 'Player' } = req.body;
    if (!slotId || !userId) {
      return res.status(400).json({ error: 'slotId and userId are required' });
    }

    const existingSlot = await Slot.findOne({ id: slotId });
    if (!existingSlot) {
      return res.status(404).json({ error: 'Slot not found' });
    }
    if (existingSlot.isBooked) {
      return res.status(409).json({ error: 'Slot already booked by another player. Double booking prevented!' });
    }
    if (existingSlot.isBlocked) {
      return res.status(409).json({ error: 'Slot is marked as unavailable or under maintenance by facility owner.' });
    }

    const bookingRef = `PL-BK-${Math.floor(10000 + Math.random() * 90000)}`;
    const lockedSlot = await Slot.findOneAndUpdate(
      { id: slotId, isBooked: false, isBlocked: false },
      {
        $set: {
          isBooked: true,
          bookedByUserId: userId,
          bookingReference: bookingRef
        }
      },
      { new: true }
    );

    if (!lockedSlot) {
      return res.status(409).json({ error: 'Slot was just reserved by another player.' });
    }

    const facility = await Facility.findOne({ id: lockedSlot.facilityId });
    if (!facility) {
      return res.status(404).json({ error: 'Facility not found' });
    }

    const booking = await Booking.create({
      id: fullId('bk'),
      bookingReference: bookingRef,
      facilityId: facility.id,
      facilityName: facility.name,
      userId,
      userName,
      sport: (facility.sports || 'Sports').split(',')[0].trim() || 'Sports',
      date: lockedSlot.date,
      startTime: lockedSlot.startTime,
      endTime: lockedSlot.endTime,
      totalAmountPaise: lockedSlot.pricePaise,
      status: 'CONFIRMED',
      createdAt: Date.now()
    });

    const priceInRupees = Math.floor(lockedSlot.pricePaise / 100);
    await InAppNotification.insertMany([
      {
        id: fullId('notif'),
        userId,
        title: `Booking Confirmed: ${facility.name}`,
        message: `Ref ${bookingRef} confirmed for ${lockedSlot.date} (${lockedSlot.startTime} - ${lockedSlot.endTime}). Paid ₹${priceInRupees}.`,
        type: 'BOOKING'
      },
      {
        id: fullId('notif'),
        userId: facility.ownerId,
        title: 'New Reservation Received',
        message: `${userName} reserved ${lockedSlot.date} (${lockedSlot.startTime} - ${lockedSlot.endTime}) at ${facility.name}. Ref: ${bookingRef}.`,
        type: 'BOOKING'
      }
    ]);

    res.status(201).json({
      success: true,
      booking: booking.toJSON(),
      slot: lockedSlot.toJSON()
    });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/facilities/bookings/:bookingId/cancel
router.post('/bookings/:bookingId/cancel', async (req, res) => {
  try {
    const booking = await Booking.findOne({ id: req.params.bookingId });
    if (!booking) {
      return res.status(404).json({ error: 'Booking not found' });
    }

    const slotId = `${booking.facilityId}_${booking.date}_${booking.startTime}`;
    await Slot.updateOne(
      { id: slotId },
      { $set: { isBooked: false, bookedByUserId: null, bookingReference: null } }
    );

    booking.status = 'CANCELLED';
    await booking.save();

    await InAppNotification.create({
      id: fullId('notif'),
      userId: booking.userId,
      title: 'Booking Cancelled',
      message: `Your booking Ref ${booking.bookingReference} for ${booking.facilityName} has been cancelled.`,
      type: 'BOOKING'
    });

    res.json({ success: true, booking: booking.toJSON() });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// PATCH /api/facilities/bookings/:bookingId/status
router.patch('/bookings/:bookingId/status', async (req, res) => {
  try {
    const { status, ownerId } = req.body;
    const booking = await Booking.findOne({ id: req.params.bookingId });
    if (!booking) {
      return res.status(404).json({ error: 'Booking not found' });
    }

    if (status === 'CANCELLED') {
      const slotId = `${booking.facilityId}_${booking.date}_${booking.startTime}`;
      await Slot.updateOne(
        { id: slotId },
        { $set: { isBooked: false, bookedByUserId: null, bookingReference: null } }
      );
    }

    booking.status = status;
    await booking.save();

    const title =
      status === 'COMPLETED'
        ? 'Match Checked In / Completed'
        : status === 'CANCELLED'
          ? 'Reservation Cancelled by Owner'
          : 'Booking Status Updated';
    const message =
      status === 'COMPLETED'
        ? `Your session at ${booking.facilityName} (${booking.date}) was marked completed. Thanks for playing!`
        : status === 'CANCELLED'
          ? `Your booking Ref ${booking.bookingReference} at ${booking.facilityName} was cancelled by the venue owner.`
          : `Booking Ref ${booking.bookingReference} is now ${status}.`;

    await InAppNotification.create({
      id: fullId('notif'),
      userId: booking.userId,
      title,
      message,
      type: 'BOOKING',
      referenceId: booking.id,
      senderId: ownerId || null,
      senderName: booking.facilityName,
      requestStatus: status
    });

    res.json({ success: true, booking: booking.toJSON() });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

module.exports = router;
