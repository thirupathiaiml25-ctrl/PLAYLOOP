const {
  User,
  Facility,
  Slot,
  Game,
  GameMember,
  ChatMessage
} = require('./models/schemas');
const { getNextNDates, generateSlotsForFacility } = require('./utils/helpers');

async function seedIfEmpty() {
  const userCount = await User.countDocuments();
  const facilityCount = await Facility.countDocuments();
  if (userCount > 0 || facilityCount > 0) {
    return;
  }

  console.log('Seeding starter PlayLoop ecosystem into MongoDB Atlas...');

  const owner = {
    id: 'owner_skyline',
    email: 'owner@skylinearena.in',
    username: 'skyline_owner',
    displayName: 'Vikram Mehta',
    role: 'OWNER',
    preferredSports: 'Football,Cricket',
    locationArea: 'Indiranagar, Bangalore',
    latitude: 12.9784,
    longitude: 77.6408,
    locationSharingEnabled: false,
    password: 'password123'
  };

  const players = [
    {
      id: 'player_marcus',
      email: 'marcus@playloop.in',
      username: 'marcus_striker',
      displayName: 'Marcus Sterling',
      role: 'PLAYER',
      preferredSports: 'Football,Cricket',
      skillLevel: 'Advanced',
      locationArea: 'Indiranagar, Bangalore',
      latitude: 12.9756,
      longitude: 77.6066,
      locationSharingEnabled: true,
      gamesPlayed: 24,
      attendancePercentage: 98,
      ratingAverage: 4.9,
      ratingsCount: 19,
      reliabilityScore: 96,
      password: 'password123'
    },
    {
      id: 'player_rohan',
      email: 'rohan@playloop.in',
      username: 'rohan_pace',
      displayName: 'Rohan Verma',
      role: 'PLAYER',
      preferredSports: 'Cricket,Badminton',
      skillLevel: 'Intermediate',
      locationArea: 'Koramangala, Bangalore',
      latitude: 12.9612,
      longitude: 77.6194,
      locationSharingEnabled: true,
      gamesPlayed: 15,
      attendancePercentage: 95,
      ratingAverage: 4.7,
      ratingsCount: 12,
      reliabilityScore: 91,
      password: 'password123'
    },
    {
      id: 'player_ananya',
      email: 'ananya@playloop.in',
      username: 'ananya_smash',
      displayName: 'Ananya Rao',
      role: 'PLAYER',
      preferredSports: 'Badminton,Tennis',
      skillLevel: 'Semi-Pro',
      locationArea: 'Ulsoor, Bangalore',
      latitude: 12.9817,
      longitude: 77.6285,
      locationSharingEnabled: true,
      gamesPlayed: 31,
      attendancePercentage: 99,
      ratingAverage: 4.9,
      ratingsCount: 26,
      reliabilityScore: 98,
      password: 'password123'
    }
  ];

  await User.insertMany([owner, ...players]);

  const facilities = [
    {
      id: 'fac_skyline',
      ownerId: owner.id,
      name: 'Skyline Turf Arena',
      description:
        'FIFA-grade 7v7 shock-absorbent turf with LED floodlights, dugout seating, and chilled water stations.',
      sports: 'Football,Cricket',
      address: '100 Feet Road, HAL 2nd Stage, Indiranagar',
      area: 'Indiranagar, Bangalore',
      latitude: 12.9784,
      longitude: 77.6408,
      pricePerHourPaise: 120000,
      slotDurationMinutes: 60,
      openTime: '06:00',
      closeTime: '23:00',
      amenities: 'Floodlights,Parking,Changing Rooms,Showers,Drinking Water',
      isIndoor: false,
      rating: 4.9,
      reviewsCount: 64
    },
    {
      id: 'fac_apex',
      ownerId: owner.id,
      name: 'Apex Box Cricket & Rooftop',
      description:
        'Rooftop box cricket & 5v5 futsal turf with high safety netting and stadium lighting.',
      sports: 'Cricket,Football',
      address: '80 Feet Road, 4th Block, Koramangala',
      area: 'Koramangala, Bangalore',
      latitude: 12.9352,
      longitude: 77.6245,
      pricePerHourPaise: 90000,
      slotDurationMinutes: 60,
      openTime: '07:00',
      closeTime: '22:00',
      amenities: 'Floodlights,Equipment Rental,Cafeteria,Parking',
      isIndoor: false,
      rating: 4.7,
      reviewsCount: 42
    },
    {
      id: 'fac_smashzone',
      ownerId: owner.id,
      name: 'SmashZone Indoor Courts',
      description: 'BWF-approved wooden & synthetic cushioned indoor courts with climate control.',
      sports: 'Badminton,Tennis,Basketball',
      address: 'Cambridge Layout, Ulsoor',
      area: 'Ulsoor, Bangalore',
      latitude: 12.9749,
      longitude: 77.6295,
      pricePerHourPaise: 70000,
      slotDurationMinutes: 60,
      openTime: '06:00',
      closeTime: '22:00',
      amenities: 'AC Courts,Showers,Locker Facility,Equipment Rental',
      isIndoor: true,
      rating: 4.8,
      reviewsCount: 51
    }
  ];

  await Facility.insertMany(facilities);

  const dates = getNextNDates(7);
  const allSlots = facilities.flatMap((fac) => generateSlotsForFacility(fac, dates));
  await Slot.insertMany(allSlots);

  const today = dates[0];
  const sampleGameId = 'game_weekend_7v7';
  await Game.create({
    id: sampleGameId,
    creatorId: 'player_marcus',
    creatorName: 'Marcus Sterling',
    facilityId: 'fac_skyline',
    facilityName: 'Skyline Turf Arena',
    sport: 'Football',
    title: 'Evening Floodlit 7v7 Clash',
    date: today,
    startTime: '19:00',
    endTime: '20:00',
    maxPlayers: 10,
    confirmedPlayersCount: 2,
    openPositions: 8,
    totalCostPaise: 120000,
    skillLevel: 'Intermediate',
    description:
      'Friendly 7v7 under lights. Bibs & match football provided. Split updates automatically as players join!',
    status: 'OPEN'
  });

  await GameMember.insertMany([
    {
      id: `${sampleGameId}-player_marcus`,
      gameId: sampleGameId,
      userId: 'player_marcus',
      userName: 'Marcus Sterling',
      skillLevel: 'Advanced',
      role: 'CREATOR',
      requestStatus: 'ACCEPTED',
      paidPaise: 60000,
      paymentStatus: 'PAID'
    },
    {
      id: `${sampleGameId}-player_rohan`,
      gameId: sampleGameId,
      userId: 'player_rohan',
      userName: 'Rohan Verma',
      skillLevel: 'Intermediate',
      role: 'MEMBER',
      requestStatus: 'ACCEPTED',
      paidPaise: 60000,
      paymentStatus: 'PAID'
    }
  ]);

  await ChatMessage.insertMany([
    {
      id: 'msg_seed_1',
      gameId: sampleGameId,
      senderId: 'system',
      senderName: 'PlayLoop',
      messageText:
        '⚽ Match room created for Evening Floodlit 7v7 Clash! Cost split updates live as squad members are approved.',
      timestamp: Date.now() - 3600000
    },
    {
      id: 'msg_seed_2',
      gameId: sampleGameId,
      senderId: 'player_marcus',
      senderName: 'Marcus Sterling',
      messageText: 'Hey squad! Turf is confirmed at 7 PM. Request to join and drop a message here!',
      timestamp: Date.now() - 1800000
    }
  ]);

  console.log('Starter PlayLoop ecosystem seeded in MongoDB Atlas.');
}

module.exports = { seedIfEmpty };
