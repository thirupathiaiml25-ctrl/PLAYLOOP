const path = require('path');
const express = require('express');
const cors = require('cors');
const mongoose = require('mongoose');
require('dotenv').config({ path: path.resolve(__dirname, '../.env') });

const { connectDB } = require('./src/config/db');
const authRoutes = require('./src/routes/authRoutes');
const facilityRoutes = require('./src/routes/facilityRoutes');
const gameRoutes = require('./src/routes/gameRoutes');
const notificationRoutes = require('./src/routes/notificationRoutes');
const radarRoutes = require('./src/routes/radarRoutes');
const syncRoutes = require('./src/routes/syncRoutes');

const app = express();
app.use(cors());
app.use(express.json({ limit: '2mb' }));

app.get('/api/health', (_req, res) => {
  const stateMap = { 0: 'disconnected', 1: 'connected', 2: 'connecting', 3: 'disconnecting' };
  res.json({
    ok: mongoose.connection.readyState === 1,
    database: mongoose.connection.name || null,
    mongoState: stateMap[mongoose.connection.readyState] || 'unknown'
  });
});

app.use('/api/auth', authRoutes);
app.use('/api/facilities', facilityRoutes);
app.use('/api/games', gameRoutes);
app.use('/api/notifications', notificationRoutes);
app.use('/api/radar', radarRoutes);
app.use('/api/sync', (_req, res, next) => {
  res.set('Cache-Control', 'no-store');
  next();
}, syncRoutes);

const docsDir = path.resolve(__dirname, '../docs');
app.use('/docs', express.static(docsDir));
app.get('/', (_req, res) => {
  res.set('Cache-Control', 'no-store');
  res.sendFile(path.join(docsDir, 'playloop_app_interface.html'));
});

const PORT = process.env.PORT || 5000;

async function start() {
  try {
    await connectDB();
    app.listen(PORT, '0.0.0.0', () => {
      console.log(`PlayLoop API server listening on http://0.0.0.0:${PORT}`);
    });
  } catch (err) {
    console.error('Failed to start PlayLoop server:', err.message);
    process.exit(1);
  }
}

start();
