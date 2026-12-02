const mongoose = require('mongoose');

async function connectDB() {
  const uri = process.env.MONGODB_URI;
  if (!uri) {
    throw new Error('MONGODB_URI is not set in environment (.env)');
  }

  mongoose.set('strictQuery', true);
  await mongoose.connect(uri, {
    dbName: process.env.MONGODB_DB_NAME || 'playloop',
    serverSelectionTimeoutMS: 10000
  });

  console.log(`Connected to MongoDB Atlas (db: ${mongoose.connection.name})`);
  try {
    const { Booking } = require('../models/schemas');
    await Booking.syncIndexes();
  } catch (idxErr) {
    console.warn('Booking index sync warning:', idxErr.message);
  }
  return mongoose.connection;
}

module.exports = { connectDB };
