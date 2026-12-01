const crypto = require('crypto');
const { GameMember } = require('../models/schemas');

function shortId(prefix) {
  return `${prefix}_${crypto.randomUUID().slice(0, 8)}`;
}

function fullId(prefix) {
  return `${prefix}_${crypto.randomUUID()}`;
}

function getNextNDates(days = 7) {
  const dates = [];
  const now = new Date();
  for (let i = 0; i < days; i++) {
    const d = new Date(now);
    d.setDate(now.getDate() + i);
    const yyyy = d.getFullYear();
    const mm = String(d.getMonth() + 1).padStart(2, '0');
    const dd = String(d.getDate()).padStart(2, '0');
    dates.push(`${yyyy}-${mm}-${dd}`);
  }
  return dates;
}

function generateSlotsForFacility(facility, dates) {
  const openHour = parseInt((facility.openTime || '06:00').split(':')[0], 10) || 6;
  const closeHour = parseInt((facility.closeTime || '23:00').split(':')[0], 10) || 23;
  const durationMin = Math.max(30, Number(facility.slotDurationMinutes) || 60);
  const slots = [];

  for (const date of dates) {
    let currentMinutes = openHour * 60;
    const endMinutes = closeHour * 60;
    while (currentMinutes + durationMin <= endMinutes) {
      const startH = Math.floor(currentMinutes / 60);
      const startM = currentMinutes % 60;
      const nextMinutes = currentMinutes + durationMin;
      const endH = Math.floor(nextMinutes / 60);
      const endM = nextMinutes % 60;

      const startTime = `${String(startH).padStart(2, '0')}:${String(startM).padStart(2, '0')}`;
      const endTime = `${String(endH).padStart(2, '0')}:${String(endM).padStart(2, '0')}`;

      slots.push({
        id: `${facility.id}_${date}_${startTime}`,
        facilityId: facility.id,
        date,
        startTime,
        endTime,
        pricePaise: facility.pricePerHourPaise,
        isBooked: false,
        isBlocked: false,
        bookedSports: '',
        bookedByUserId: null,
        bookingReference: null
      });
      currentMinutes = nextMinutes;
    }
  }
  return slots;
}

function calculateReliability(attendancePercent, ratingAvg, gamesPlayed) {
  const attendanceFactor = Math.floor((attendancePercent || 96) * 0.4);
  const ratingFactor = Math.floor(((ratingAvg || 4.8) / 5.0) * 40);
  const experienceFactor = Math.floor(Math.min(gamesPlayed || 0, 20) * 1.0);
  const score = attendanceFactor + ratingFactor + experienceFactor;
  return Math.max(40, Math.min(100, score));
}

async function recalculateCostSplits(gameId, totalCostPaise) {
  const accepted = await GameMember.find({ gameId, requestStatus: 'ACCEPTED' });
  const count = Math.max(1, accepted.length);
  const splitPaise = Math.floor(totalCostPaise / count);
  await GameMember.updateMany(
    { gameId, requestStatus: 'ACCEPTED' },
    { $set: { paidPaise: splitPaise } }
  );
  return splitPaise;
}

function sanitizeUser(userDoc) {
  if (!userDoc) return null;
  const obj = typeof userDoc.toObject === 'function' ? userDoc.toObject() : { ...userDoc };
  delete obj.password;
  delete obj._id;
  delete obj.geoLocation;
  return obj;
}

module.exports = {
  shortId,
  fullId,
  getNextNDates,
  generateSlotsForFacility,
  calculateReliability,
  recalculateCostSplits,
  sanitizeUser
};
