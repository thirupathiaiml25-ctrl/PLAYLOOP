const mongoose = require('mongoose');

const baseSchemaOptions = {
  versionKey: false,
  toJSON: {
    transform: (_doc, ret) => {
      delete ret._id;
      delete ret.geoLocation;
      return ret;
    }
  },
  toObject: {
    transform: (_doc, ret) => {
      delete ret._id;
      delete ret.geoLocation;
      return ret;
    }
  }
};

const geoPointSchema = new mongoose.Schema(
  {
    type: { type: String, enum: ['Point'], default: 'Point' },
    coordinates: { type: [Number], default: [77.5946, 12.9716] } // [longitude, latitude]
  },
  { _id: false }
);

const userSchema = new mongoose.Schema(
  {
    id: { type: String, required: true, unique: true, index: true },
    email: { type: String, required: true, unique: true, lowercase: true, trim: true },
    username: { type: String, default: '', trim: true, index: true },
    displayName: { type: String, required: true, trim: true },
    role: { type: String, enum: ['PLAYER', 'OWNER'], default: 'PLAYER' },
    avatarUrl: { type: String, default: '' },
    preferredSports: { type: String, default: 'Cricket,Football' },
    skillLevel: { type: String, default: 'Intermediate' },
    locationArea: { type: String, default: 'Indiranagar, Bangalore' },
    latitude: { type: Number, default: 12.9716 },
    longitude: { type: Number, default: 77.5946 },
    locationSharingEnabled: { type: Boolean, default: true },
    gamesPlayed: { type: Number, default: 12 },
    attendancePercentage: { type: Number, default: 96 },
    ratingAverage: { type: Number, default: 4.8 },
    ratingsCount: { type: Number, default: 14 },
    reliabilityScore: { type: Number, default: 94 },
    password: { type: String, default: '' },
    geoLocation: { type: geoPointSchema, default: () => ({ type: 'Point', coordinates: [77.5946, 12.9716] }) }
  },
  baseSchemaOptions
);
userSchema.index({ geoLocation: '2dsphere' });
userSchema.pre('save', function syncGeo(next) {
  this.geoLocation = { type: 'Point', coordinates: [this.longitude || 77.5946, this.latitude || 12.9716] };
  next();
});

const facilitySchema = new mongoose.Schema(
  {
    id: { type: String, required: true, unique: true, index: true },
    ownerId: { type: String, required: true, index: true },
    name: { type: String, required: true, trim: true },
    description: { type: String, default: '' },
    sports: { type: String, required: true },
    address: { type: String, required: true },
    area: { type: String, required: true },
    latitude: { type: Number, default: 12.9716 },
    longitude: { type: Number, default: 77.5946 },
    pricePerHourPaise: { type: Number, required: true },
    slotDurationMinutes: { type: Number, default: 60 },
    openTime: { type: String, default: '06:00' },
    closeTime: { type: String, default: '23:00' },
    amenities: { type: String, default: 'Floodlights,Parking,Changing Rooms,Showers,Equipment Rental' },
    isIndoor: { type: Boolean, default: false },
    rating: { type: Number, default: 4.7 },
    reviewsCount: { type: Number, default: 38 },
    contactPhone: { type: String, default: '+91 98765 43210' },
    imageUrl: { type: String, default: '' },
    isActive: { type: Boolean, default: true },
    geoLocation: { type: geoPointSchema, default: () => ({ type: 'Point', coordinates: [77.5946, 12.9716] }) }
  },
  baseSchemaOptions
);
facilitySchema.index({ geoLocation: '2dsphere' });
facilitySchema.pre('save', function syncGeo(next) {
  this.geoLocation = { type: 'Point', coordinates: [this.longitude || 77.5946, this.latitude || 12.9716] };
  next();
});

const slotSchema = new mongoose.Schema(
  {
    id: { type: String, required: true, unique: true, index: true },
    facilityId: { type: String, required: true, index: true },
    date: { type: String, required: true, index: true },
    startTime: { type: String, required: true },
    endTime: { type: String, required: true },
    pricePaise: { type: Number, required: true },
    isBooked: { type: Boolean, default: false },
    isBlocked: { type: Boolean, default: false },
    bookedSports: { type: String, default: '' },
    bookedByUserId: { type: String, default: null },
    bookingReference: { type: String, default: null }
  },
  baseSchemaOptions
);
slotSchema.index({ facilityId: 1, date: 1, startTime: 1 });

const bookingSchema = new mongoose.Schema(
  {
    id: { type: String, required: true, unique: true, index: true },
    bookingReference: { type: String, required: true, unique: true },
    facilityId: { type: String, required: true, index: true },
    facilityName: { type: String, required: true },
    userId: { type: String, required: true, index: true },
    userName: { type: String, required: true },
    sport: { type: String, required: true },
    date: { type: String, required: true },
    startTime: { type: String, required: true },
    endTime: { type: String, required: true },
    totalAmountPaise: { type: Number, required: true },
    status: { type: String, default: 'CONFIRMED' },
    createdAt: { type: Number, default: () => Date.now() }
  },
  baseSchemaOptions
);
bookingSchema.index(
  { facilityId: 1, date: 1, startTime: 1, sport: 1 },
  { unique: true, partialFilterExpression: { status: { $in: ['PENDING', 'CONFIRMED'] } } }
);

const gameSchema = new mongoose.Schema(
  {
    id: { type: String, required: true, unique: true, index: true },
    creatorId: { type: String, required: true, index: true },
    creatorName: { type: String, required: true },
    facilityId: { type: String, default: null },
    facilityName: { type: String, required: true },
    bookingId: { type: String, default: null },
    sport: { type: String, required: true },
    title: { type: String, required: true },
    date: { type: String, required: true },
    startTime: { type: String, required: true },
    endTime: { type: String, required: true },
    maxPlayers: { type: Number, required: true },
    confirmedPlayersCount: { type: Number, default: 1 },
    openPositions: { type: Number, required: true },
    totalCostPaise: { type: Number, required: true },
    skillLevel: { type: String, required: true },
    description: { type: String, default: '' },
    status: { type: String, default: 'OPEN' },
    createdAt: { type: Number, default: () => Date.now() }
  },
  baseSchemaOptions
);

const gameMemberSchema = new mongoose.Schema(
  {
    id: { type: String, required: true, unique: true, index: true },
    gameId: { type: String, required: true, index: true },
    userId: { type: String, required: true, index: true },
    userName: { type: String, required: true },
    userAvatar: { type: String, default: '' },
    skillLevel: { type: String, default: 'Intermediate' },
    role: { type: String, default: 'MEMBER' },
    requestStatus: { type: String, default: 'PENDING' },
    paidPaise: { type: Number, default: 0 },
    paymentStatus: { type: String, default: 'UNPAID' },
    requestedAt: { type: Number, default: () => Date.now() }
  },
  baseSchemaOptions
);

const playerRatingSchema = new mongoose.Schema(
  {
    id: { type: String, required: true, unique: true, index: true },
    gameId: { type: String, required: true, index: true },
    fromUserId: { type: String, required: true },
    toUserId: { type: String, required: true, index: true },
    toUserName: { type: String, required: true },
    skillStars: { type: Number, required: true },
    punctualityStars: { type: Number, required: true },
    sportsmanshipStars: { type: Number, required: true },
    feedback: { type: String, default: '' },
    createdAt: { type: Number, default: () => Date.now() }
  },
  baseSchemaOptions
);

const notificationSchema = new mongoose.Schema(
  {
    id: { type: String, required: true, unique: true, index: true },
    userId: { type: String, required: true, index: true },
    title: { type: String, required: true },
    message: { type: String, required: true },
    type: { type: String, required: true },
    isRead: { type: Boolean, default: false },
    createdAt: { type: Number, default: () => Date.now() },
    actionRoute: { type: String, default: null },
    referenceId: { type: String, default: null },
    senderId: { type: String, default: null },
    senderName: { type: String, default: null },
    senderAvatar: { type: String, default: null },
    requestStatus: { type: String, default: 'PENDING' }
  },
  baseSchemaOptions
);

const chatMessageSchema = new mongoose.Schema(
  {
    id: { type: String, required: true, unique: true, index: true },
    gameId: { type: String, required: true, index: true },
    senderId: { type: String, required: true },
    senderName: { type: String, required: true },
    senderAvatar: { type: String, default: '' },
    messageText: { type: String, required: true },
    timestamp: { type: Number, default: () => Date.now() }
  },
  baseSchemaOptions
);

module.exports = {
  User: mongoose.model('User', userSchema),
  Facility: mongoose.model('Facility', facilitySchema),
  Slot: mongoose.model('Slot', slotSchema),
  Booking: mongoose.model('Booking', bookingSchema),
  Game: mongoose.model('Game', gameSchema),
  GameMember: mongoose.model('GameMember', gameMemberSchema),
  PlayerRating: mongoose.model('PlayerRating', playerRatingSchema),
  InAppNotification: mongoose.model('InAppNotification', notificationSchema),
  ChatMessage: mongoose.model('ChatMessage', chatMessageSchema)
};
