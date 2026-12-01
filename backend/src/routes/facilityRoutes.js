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

    const existingConfirmed = await Booking.findOne({
      facilityId: facility.id,
      date: existingSlot.date,
      startTime: existingSlot.startTime,
      sport: chosenSport,
      status: 'CONFIRMED'
    });
    if (existingConfirmed) {
      return res.status(409).json({
        error: `${chosenSport} is already booked for ${existingSlot.startTime}–${existingSlot.endTime}. Select a different sport or time slot.`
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
      status: 'CONFIRMED',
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
        title: `Booking Confirmed: ${facility.name}`,
        message: `Ref ${bookingRef} (${chosenSport}) confirmed for ${existingSlot.date} (${existingSlot.startTime} - ${existingSlot.endTime}). Paid ₹${priceInRupees}.`,
        type: 'BOOKING'
      },
      {
        id: fullId('notif'),
        userId: facility.ownerId,
        title: 'New Reservation Received',
        message: `${userName} reserved ${chosenSport} on ${existingSlot.date} (${existingSlot.startTime} - ${existingSlot.endTime}) at ${facility.name}. Ref: ${bookingRef}.`,
        type: 'BOOKING'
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
    if (status === 'CANCELLED') {
      await releaseSportFromSlot(booking);
    }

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
