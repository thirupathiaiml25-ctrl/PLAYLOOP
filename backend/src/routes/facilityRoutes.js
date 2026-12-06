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
      'rating',
      'reviewsCount',
      'contactPhone',
      'imageUrl',
      'isActive'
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

// PATCH /api/facilities/slots/:slotId (Owner updates availability and/or custom slot price)
router.patch('/slots/:slotId', async (req, res) => {
  try {
    const slot = await Slot.findOne({ id: req.params.slotId });
    if (!slot) {
      return res.status(404).json({ error: 'Slot not found' });
    }
    const updates = {};
    if (req.body.isBlocked !== undefined || req.body.blocked !== undefined) {
      const nextBlocked = Boolean(req.body.isBlocked !== undefined ? req.body.isBlocked : req.body.blocked);
      if (nextBlocked && (slot.isBooked || (slot.bookedSports || '').trim().length > 0)) {
        return res.status(409).json({ error: 'Cannot block a slot that already has active bookings.' });
      }
      updates.isBlocked = nextBlocked;
    }
    if (req.body.pricePaise !== undefined) {
      const parsed = Number(req.body.pricePaise);
      if (!Number.isFinite(parsed) || parsed <= 0) {
        return res.status(400).json({ error: 'Price must be greater than zero.' });
      }
      updates.pricePaise = Math.round(parsed);
    }
    const updated = await Slot.findOneAndUpdate(
      { id: req.params.slotId },
      { $set: updates },
      { new: true }
    );
    res.json({ success: true, slot: updated.toJSON() });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/facilities/book (Atomic per-sport double-booking prevention)
router.post('/book', async (req, res) => {
  try {
    const { slotId, userId, userName = 'Player', sport } = req.body;
    if (!slotId || !userId) {
      return res.status(400).json({ error: 'Slot and user details are required.' });
    }

    const existingSlot = await Slot.findOne({ id: slotId });
    if (!existingSlot) {
      return res.status(404).json({ error: 'Slot not found.' });
    }
    if (existingSlot.isBlocked) {
      return res.status(409).json({ error: 'This slot is marked unavailable by the ground owner.' });
    }

    const facility = await Facility.findOne({ id: existingSlot.facilityId });
    if (!facility) {
      return res.status(404).json({ error: 'Sports ground not found.' });
    }
    if (facility.isActive === false) {
      return res.status(409).json({ error: 'This ground is currently paused/deactivated by the owner.' });
    }

    const facilitySports = (facility.sports || 'Sports')
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);

    const requestedSportRaw = (sport || '').trim();
    const chosenSport = requestedSportRaw
      ? facilitySports.find((s) => s.toLowerCase() === requestedSportRaw.toLowerCase())
      : facilitySports.length === 1
        ? facilitySports[0]
        : null;

    if (!chosenSport) {
      return res.status(400).json({ error: 'Please select a valid sport for this ground.' });
    }

    const bookedList = (existingSlot.bookedSports || '')
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);

    if (bookedList.some((s) => s.toLowerCase() === chosenSport.toLowerCase())) {
      return res.status(409).json({
        error: `${chosenSport} is already booked for ${existingSlot.startTime}–${existingSlot.endTime}. Select a different sport or time slot.`
      });
    }

    const existingActive = await Booking.findOne({
      facilityId: facility.id,
      date: existingSlot.date,
      startTime: existingSlot.startTime,
      sport: chosenSport,
      status: { $in: ['PENDING', 'CONFIRMED'] }
    });
    if (existingActive) {
      return res.status(409).json({
        error: `${chosenSport} is already reserved for ${existingSlot.startTime}–${existingSlot.endTime}. Select a different sport or time slot.`
      });
    }

    const bookingRef = `PL-BK-${Math.floor(10000 + Math.random() * 90000)}`;
    const booking = await Booking.create({
      id: fullId('bk'),
      bookingReference: bookingRef,
      facilityId: facility.id,
      facilityName: facility.name,
      userId,
      userName,
      sport: chosenSport,
      date: existingSlot.date,
      startTime: existingSlot.startTime,
      endTime: existingSlot.endTime,
      totalAmountPaise: existingSlot.pricePaise,
      status: 'PENDING',
      createdAt: Date.now()
    });

    const updatedBookedList = [...bookedList, chosenSport];
    const allSportsBooked =
      facilitySports.length > 0 &&
      facilitySports.every((fs) => updatedBookedList.some((bs) => bs.toLowerCase() === fs.toLowerCase()));

    const updatedSlot = await Slot.findOneAndUpdate(
      { id: slotId },
      {
        $set: {
          bookedSports: updatedBookedList.join(','),
          isBooked: allSportsBooked,
          bookedByUserId: userId,
          bookingReference: bookingRef
        }
      },
      { new: true }
    );

    const priceInRupees = Math.floor(existingSlot.pricePaise / 100);
    await InAppNotification.insertMany([
      {
        id: fullId('notif'),
        userId,
        title: `Booking Request Sent: ${facility.name}`,
        message: `Ref ${bookingRef} (${chosenSport}) for ${existingSlot.date} (${existingSlot.startTime} - ${existingSlot.endTime}, ₹${priceInRupees}) is awaiting owner confirmation.`,
        type: 'BOOKING',
        referenceId: booking.id,
        requestStatus: 'PENDING'
      },
      {
        id: fullId('notif'),
        userId: facility.ownerId,
        title: `New Booking Request (${chosenSport})`,
        message: `${userName} requested ${existingSlot.date} (${existingSlot.startTime} - ${existingSlot.endTime}) at ${facility.name}. Ref: ${bookingRef}. Please confirm or decline.`,
        type: 'BOOKING',
        referenceId: booking.id,
        senderId: userId,
        senderName: userName,
        requestStatus: 'PENDING'
      }
    ]);

    res.status(201).json({
      success: true,
      booking: booking.toJSON(),
      slot: updatedSlot ? updatedSlot.toJSON() : existingSlot.toJSON()
    });
  } catch (err) {
    if (err && err.code === 11000) {
      return res.status(409).json({
        error: 'This sport is already booked for the selected time slot. Please choose another sport or slot.'
      });
    }
    res.status(500).json({ error: err.message });
  }
});

async function releaseSportFromSlot(booking) {
  const slotId = `${booking.facilityId}_${booking.date}_${booking.startTime}`;
  const slot = await Slot.findOne({ id: slotId });
  if (!slot) return;
  const remaining = (slot.bookedSports || '')
    .split(',')
    .map((s) => s.trim())
    .filter((s) => s && s.toLowerCase() !== (booking.sport || '').toLowerCase());
  const facility = await Facility.findOne({ id: booking.facilityId });
  const facilitySports = (facility?.sports || '')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean);
  const allBooked =
    facilitySports.length > 0 &&
    facilitySports.every((fs) => remaining.some((bs) => bs.toLowerCase() === fs.toLowerCase()));

  slot.bookedSports = remaining.join(',');
  slot.isBooked = allBooked;
  if (remaining.length === 0) {
    slot.bookedByUserId = null;
    slot.bookingReference = null;
  }
  await slot.save();
}

// POST /api/facilities/bookings/:bookingId/cancel
router.post('/bookings/:bookingId/cancel', async (req, res) => {
  try {
    const booking = await Booking.findOne({ id: req.params.bookingId });
    if (!booking) {
      return res.status(404).json({ error: 'Booking not found' });
    }

    booking.status = 'CANCELLED';
    await booking.save();
    await releaseSportFromSlot(booking);

    await InAppNotification.create({
      id: fullId('notif'),
      userId: booking.userId,
      title: 'Booking Cancelled',
      message: `Your ${booking.sport} booking Ref ${booking.bookingReference} for ${booking.facilityName} has been cancelled.`,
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

    booking.status = status;
    await booking.save();
    if (status === 'CANCELLED' || status === 'REJECTED') {
      await releaseSportFromSlot(booking);
    }

    if (status === 'CONFIRMED' || status === 'CANCELLED' || status === 'REJECTED') {
      await InAppNotification.updateMany(
        { referenceId: booking.id, type: 'BOOKING', requestStatus: 'PENDING' },
        { $set: { requestStatus: status === 'CONFIRMED' ? 'ACCEPTED' : 'DECLINED', isRead: true } }
      );
    }

    const title =
      status === 'CONFIRMED'
        ? `Booking Confirmed: ${booking.facilityName}`
        : status === 'COMPLETED'
          ? `Session Completed at ${booking.facilityName} — Rate Players!`
          : status === 'REJECTED'
            ? `Booking Declined: ${booking.facilityName}`
            : status === 'CANCELLED'
              ? 'Reservation Cancelled'
              : 'Booking Status Updated';
    const message =
      status === 'CONFIRMED'
        ? `Great news! Your ${booking.sport} booking Ref ${booking.bookingReference} at ${booking.facilityName} (${booking.date}, ${booking.startTime}–${booking.endTime}) is confirmed.`
        : status === 'COMPLETED'
          ? `Your ${booking.sport} session at ${booking.facilityName} (${booking.date}, ${booking.startTime}–${booking.endTime}) is completed. Rate teammates you played with to boost profiles!`
          : status === 'REJECTED'
            ? `Your ${booking.sport} booking request Ref ${booking.bookingReference} at ${booking.facilityName} (${booking.date}) was declined by the owner. The slot has been released.`
            : status === 'CANCELLED'
              ? `Your ${booking.sport} booking Ref ${booking.bookingReference} at ${booking.facilityName} was cancelled by the venue owner.`
              : `Booking Ref ${booking.bookingReference} is now ${status}.`;

    await InAppNotification.create({
      id: fullId('notif'),
      userId: booking.userId,
      title,
      message,
      type: status === 'COMPLETED' ? 'RATING_REMINDER' : 'BOOKING',
      referenceId: booking.id,
      senderId: ownerId || booking.facilityId,
      senderName: booking.facilityName,
      requestStatus: status
    });

    res.json({ success: true, booking: booking.toJSON() });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

module.exports = router;
