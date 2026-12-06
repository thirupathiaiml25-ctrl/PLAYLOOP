const express = require('express');
const {
  Game,
  GameMember,
  ChatMessage,
  InAppNotification,
  User,
  PlayerRating
} = require('../models/schemas');
const {
  shortId,
  fullId,
  recalculateCostSplits,
  calculateReliability
} = require('../utils/helpers');

const router = express.Router();

// GET /api/games
router.get('/', async (_req, res) => {
  try {
    const games = await Game.find({ status: { $ne: 'CANCELLED' } }).sort({ createdAt: -1 });
    const members = await GameMember.find();
    res.json({
      success: true,
      games: games.map((g) => g.toJSON()),
      members: members.map((m) => m.toJSON())
    });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/games
router.post('/', async (req, res) => {
  try {
    const {
      id,
      creatorId,
      creatorName,
      creatorAvatar = '',
      creatorSkillLevel = 'Intermediate',
      facilityId = null,
      facilityName,
      bookingId = null,
      sport,
      title,
      date,
      startTime,
      endTime,
      maxPlayers,
      totalCostPaise,
      skillLevel,
      description = ''
    } = req.body;

    const gameId = id || shortId('game');
    const game = await Game.create({
      id: gameId,
      creatorId,
      creatorName,
      facilityId,
      facilityName,
      bookingId,
      sport,
      title,
      date,
      startTime,
      endTime,
      maxPlayers,
      confirmedPlayersCount: 1,
      openPositions: Math.max(0, maxPlayers - 1),
      totalCostPaise,
      skillLevel,
      description,
      status: maxPlayers <= 1 ? 'FULL' : 'OPEN',
      createdAt: Date.now()
    });

    const member = await GameMember.create({
      id: `${gameId}-${creatorId}`,
      gameId,
      userId: creatorId,
      userName: creatorName,
      userAvatar: creatorAvatar,
      skillLevel: creatorSkillLevel,
      role: 'CREATOR',
      requestStatus: 'ACCEPTED',
      paidPaise: Math.floor(totalCostPaise / Math.max(1, maxPlayers)),
      paymentStatus: 'PAID',
      requestedAt: Date.now()
    });

    await InAppNotification.create({
      id: fullId('notif'),
      userId: creatorId,
      title: 'Game Created & Squad Chat Ready!',
      message: `Your '${title}' game is live. Players can request to join & chat with your team.`,
      type: 'SYSTEM',
      referenceId: gameId,
      senderId: creatorId,
      senderName: creatorName,
      requestStatus: 'ACCEPTED'
    });

    const welcomeChat = await ChatMessage.create({
      id: fullId('msg'),
      gameId,
      senderId: 'system',
      senderName: 'PlayLoop',
      messageText: `⚽ Team room created for '${title}' at ${facilityName} (${date}, ${startTime} - ${endTime}). Say hi to your squad!`,
      timestamp: Date.now()
    });

    res.status(201).json({
      success: true,
      game: game.toJSON(),
      member: member.toJSON(),
      chatMessage: welcomeChat.toJSON()
    });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/games/invite
router.post('/invite', async (req, res) => {
  try {
    const { gameId, targetUserId, inviterName, inviterId = '' } = req.body;
    if (!gameId || !targetUserId) {
      return res.status(400).json({ error: 'Game ID and target player are required.' });
    }
    const game = await Game.findOne({ id: gameId });
    if (!game) {
      return res.status(404).json({ error: 'Game not found' });
    }
    if (game.status === 'COMPLETED' || game.status === 'CANCELLED') {
      return res.status(409).json({ error: 'Cannot invite players to a closed or completed match.' });
    }
    if (game.status === 'FULL' || game.openPositions <= 0) {
      return res.status(409).json({ error: 'Match roster is already full.' });
    }
    const actualSenderId = inviterId || game.creatorId;
    if (targetUserId === actualSenderId) {
      return res.status(400).json({ error: 'You cannot invite yourself to a game.' });
    }

    const targetUser = await User.findOne({ id: targetUserId });
    if (!targetUser) {
      return res.status(404).json({ error: 'Player not found.' });
    }

    const existingMember = await GameMember.findOne({ gameId, userId: targetUserId });
    if (existingMember) {
      if (existingMember.requestStatus === 'ACCEPTED') {
        return res.status(409).json({ error: `${targetUser.displayName} is already in this squad.` });
      }
      if (existingMember.requestStatus === 'PENDING') {
        return res.status(409).json({ error: `${targetUser.displayName} already requested to join this match.` });
      }
    }

    const duplicateInvite = await InAppNotification.findOne({
      userId: targetUserId,
      type: 'INVITATION',
      referenceId: gameId,
      requestStatus: 'PENDING'
    });
    if (duplicateInvite) {
      return res.status(409).json({ error: `An invitation is already pending for ${targetUser.displayName}.` });
    }

    const actualSenderName = inviterName || game.creatorName || 'Team Captain';
    const notification = await InAppNotification.create({
      id: fullId('notif'),
      userId: targetUserId,
      title: `Match Invite • ${game.sport}`,
      message: `${actualSenderName} invited you to '${game.title}' (${game.sport}) at ${game.facilityName} on ${game.date} (${game.startTime}–${game.endTime}). ${game.openPositions} spot${game.openPositions === 1 ? '' : 's'} left.`,
      type: 'INVITATION',
      referenceId: gameId,
      senderId: actualSenderId,
      senderName: actualSenderName,
      requestStatus: 'PENDING'
    });

    res.json({ success: true, notification: notification.toJSON() });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/games/:gameId/join
router.post('/:gameId/join', async (req, res) => {
  try {
    const { gameId } = req.params;
    const { userId, userName, userAvatar = '', skillLevel = 'Intermediate', reliabilityScore = 94 } = req.body;

    const game = await Game.findOne({ id: gameId });
    if (!game) {
      return res.status(404).json({ error: 'Game not found' });
    }
    if (game.status === 'FULL' || game.openPositions <= 0) {
      return res.status(409).json({ error: 'Game is already full!' });
    }

    const existingMember = await GameMember.findOne({ gameId, userId });
    if (existingMember) {
      if (existingMember.requestStatus === 'PENDING') {
        return res.status(409).json({ error: 'You have already sent a join request.' });
      }
      if (existingMember.requestStatus === 'ACCEPTED') {
        return res.status(409).json({ error: 'You are already part of this game team.' });
      }
    }

    const member = await GameMember.findOneAndUpdate(
      { id: `${gameId}-${userId}` },
      {
        id: `${gameId}-${userId}`,
        gameId,
        userId,
        userName,
        userAvatar,
        skillLevel,
        role: 'MEMBER',
        requestStatus: 'PENDING',
        requestedAt: Date.now()
      },
      { upsert: true, new: true }
    );

    await InAppNotification.create({
      id: fullId('notif'),
      userId: game.creatorId,
      title: `${userName} requested to join '${game.title}'`,
      message: `Skill: ${skillLevel} • Reliability ${reliabilityScore}% • ${game.sport} at ${game.facilityName}`,
      type: 'JOIN_REQUEST',
      referenceId: gameId,
      senderId: userId,
      senderName: userName,
      senderAvatar: userAvatar,
      requestStatus: 'PENDING'
    });

    res.json({ success: true, member: member.toJSON() });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/games/:gameId/requests/:userId/respond
router.post('/:gameId/requests/:userId/respond', async (req, res) => {
  try {
    const { gameId, userId: memberUserId } = req.params;
    const { accept, responderUserId } = req.body;

    const game = await Game.findOne({ id: gameId });
    if (!game) {
      return res.status(404).json({ error: 'Game not found' });
    }
    if (game.creatorId !== responderUserId) {
      return res.status(403).json({
        error: 'Unauthorized: Only the game creator can approve or reject requests.'
      });
    }

    const member = await GameMember.findOne({ gameId, userId: memberUserId });
    if (!member) {
      return res.status(404).json({ error: 'Request not found' });
    }

    if (accept) {
      if (member.requestStatus === 'ACCEPTED') {
        await InAppNotification.updateMany(
          { referenceId: gameId, senderId: memberUserId, type: 'JOIN_REQUEST' },
          { $set: { requestStatus: 'ACCEPTED', isRead: true } }
        );
        return res.json({ success: true, game: game.toJSON() });
      }
      if (game.confirmedPlayersCount >= game.maxPlayers) {
        return res.status(409).json({ error: 'Game is at maximum capacity.' });
      }

      const newConfirmed = game.confirmedPlayersCount + 1;
      const newOpen = Math.max(0, game.maxPlayers - newConfirmed);
      game.confirmedPlayersCount = newConfirmed;
      game.openPositions = newOpen;
      game.status = newOpen === 0 ? 'FULL' : 'OPEN';
      await game.save();

      member.requestStatus = 'ACCEPTED';
      await member.save();
      const splitCostPaise = await recalculateCostSplits(gameId, game.totalCostPaise);

      await InAppNotification.updateMany(
        { referenceId: gameId, senderId: memberUserId, type: 'JOIN_REQUEST' },
        { $set: { requestStatus: 'ACCEPTED', isRead: true } }
      );

      await InAppNotification.create({
        id: fullId('notif'),
        userId: memberUserId,
        title: 'Squad Request Accepted! 🎉',
        message: `${game.creatorName} approved you for '${game.title}'. Share: ₹${Math.floor(splitCostPaise / 100)}. Team chat is now unlocked!`,
        type: 'APPROVAL',
        referenceId: gameId,
        senderId: game.creatorId,
        senderName: game.creatorName,
        requestStatus: 'ACCEPTED'
      });

      await ChatMessage.create({
        id: fullId('msg'),
        gameId,
        senderId: 'system',
        senderName: 'PlayLoop',
        messageText: `🎉 ${member.userName} was approved to join the team! Updated split is ₹${Math.floor(splitCostPaise / 100)}/player.`,
        timestamp: Date.now()
      });
    } else {
      member.requestStatus = 'REJECTED';
      await member.save();

      await InAppNotification.updateMany(
        { referenceId: gameId, senderId: memberUserId, type: 'JOIN_REQUEST' },
        { $set: { requestStatus: 'DECLINED', isRead: true } }
      );

      await InAppNotification.create({
        id: fullId('notif'),
        userId: memberUserId,
        title: 'Join Request Declined',
        message: `Your request to join '${game.title}' was declined by ${game.creatorName}.`,
        type: 'DECLINE',
        referenceId: gameId,
        senderId: game.creatorId,
        senderName: game.creatorName,
        requestStatus: 'DECLINED'
      });
    }

    res.json({ success: true, game: game.toJSON() });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/games/:gameId/leave
router.post('/:gameId/leave', async (req, res) => {
  try {
    const { gameId } = req.params;
    const { userId } = req.body;

    const game = await Game.findOne({ id: gameId });
    if (!game) return res.status(404).json({ error: 'Game not found' });

    const member = await GameMember.findOne({ gameId, userId });
    if (!member) return res.status(404).json({ error: 'Member record not found' });
    if (member.role === 'CREATOR') {
      return res.status(400).json({ error: 'Game creator cannot leave. Cancel game instead.' });
    }

    const wasAccepted = member.requestStatus === 'ACCEPTED';
    await GameMember.deleteOne({ gameId, userId });

    if (wasAccepted) {
      const newConfirmed = Math.max(1, game.confirmedPlayersCount - 1);
      const newOpen = Math.max(0, game.maxPlayers - newConfirmed);
      game.confirmedPlayersCount = newConfirmed;
      game.openPositions = newOpen;
      game.status = 'OPEN';
      await game.save();

      const newSplit = await recalculateCostSplits(gameId, game.totalCostPaise);
      await ChatMessage.create({
        id: fullId('msg'),
        gameId,
        senderId: 'system',
        senderName: 'PlayLoop',
        messageText: `ℹ️ ${member.userName} left the squad. Updated split is ₹${Math.floor(newSplit / 100)}/player.`,
        timestamp: Date.now()
      });
    }

    res.json({ success: true });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/games/invitations/:notificationId/respond
router.post('/invitations/:notificationId/respond', async (req, res) => {
  try {
    const { notificationId } = req.params;
    const { userId, userName, userAvatar = '', skillLevel = 'Intermediate', accept, gameId: bodyGameId } = req.body;

    const notif = await InAppNotification.findOne({ id: notificationId });
    const gameId = bodyGameId || notif?.referenceId;
    const game = await Game.findOne({ id: gameId });
    if (!game) {
      return res.status(404).json({ error: 'Game not found' });
    }

    if (accept) {
      const existing = await GameMember.findOne({ gameId, userId });
      if (existing && existing.requestStatus === 'ACCEPTED') {
        await InAppNotification.updateOne({ id: notificationId }, { $set: { requestStatus: 'ACCEPTED', isRead: true } });
        return res.json({ success: true });
      }
      if (game.confirmedPlayersCount >= game.maxPlayers) {
        return res.status(409).json({ error: 'Game is already full!' });
      }

      const newConfirmed = game.confirmedPlayersCount + 1;
      const newOpen = Math.max(0, game.maxPlayers - newConfirmed);
      game.confirmedPlayersCount = newConfirmed;
      game.openPositions = newOpen;
      game.status = newOpen === 0 ? 'FULL' : 'OPEN';
      await game.save();

      await GameMember.findOneAndUpdate(
        { id: `${gameId}-${userId}` },
        {
          id: `${gameId}-${userId}`,
          gameId,
          userId,
          userName,
          userAvatar,
          skillLevel,
          role: 'MEMBER',
          requestStatus: 'ACCEPTED',
          paidPaise: Math.floor(game.totalCostPaise / newConfirmed),
          paymentStatus: 'UNPAID',
          requestedAt: Date.now()
        },
        { upsert: true, new: true }
      );

      const splitCostPaise = await recalculateCostSplits(gameId, game.totalCostPaise);
      await InAppNotification.updateOne({ id: notificationId }, { $set: { requestStatus: 'ACCEPTED', isRead: true } });

      const recipientId = notif?.senderId || game.creatorId;
      await InAppNotification.create({
        id: fullId('notif'),
        userId: recipientId,
        title: `Invite Accepted • ${game.sport}`,
        message: `${userName} accepted your invite and joined '${game.title}' (${game.date}, ${game.startTime}).`,
        type: 'APPROVAL',
        referenceId: gameId,
        senderId: userId,
        senderName: userName,
        requestStatus: 'ACCEPTED'
      });

      await ChatMessage.create({
        id: fullId('msg'),
        gameId,
        senderId: 'system',
        senderName: 'PlayLoop',
        messageText: `🎉 ${userName} joined the squad! Team split updated to ₹${Math.floor(splitCostPaise / 100)} each.`,
        timestamp: Date.now()
      });
    } else {
      await InAppNotification.updateOne({ id: notificationId }, { $set: { requestStatus: 'DECLINED', isRead: true } });
      const recipientId = notif?.senderId || game.creatorId;
      if (recipientId && recipientId !== userId) {
        await InAppNotification.create({
          id: fullId('notif'),
          userId: recipientId,
          title: `Invite Declined • ${game.sport}`,
          message: `${userName} declined your invitation to '${game.title}' (${game.date}, ${game.startTime}).`,
          type: 'DECLINE',
          referenceId: gameId,
          senderId: userId,
          senderName: userName,
          requestStatus: 'DECLINED'
        });
      }
    }

    res.json({ success: true });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/games/:gameId/complete
router.post('/:gameId/complete', async (req, res) => {
  try {
    const { gameId } = req.params;
    const { requesterId } = req.body;

    const game = await Game.findOne({ id: gameId });
    if (!game) return res.status(404).json({ error: 'Game not found' });
    if (game.creatorId !== requesterId) {
      return res.status(403).json({ error: 'Only the organizer can mark this game completed' });
    }

    game.status = 'COMPLETED';
    await game.save();

    const members = await GameMember.find({ gameId, requestStatus: 'ACCEPTED' });
    for (const m of members) {
      const u = await User.findOne({ id: m.userId });
      if (u) {
        u.gamesPlayed += 1;
        u.reliabilityScore = calculateReliability(u.attendancePercentage, u.ratingAverage, u.gamesPlayed);
        await u.save();
      }
      if (m.userId !== requesterId) {
        await InAppNotification.create({
          id: fullId('notif'),
          userId: m.userId,
          title: 'Match Completed — Rate Teammates!',
          message: `'${game.title}' is complete. Tap to review teammates and boost reliability scores.`,
          type: 'RATING_REMINDER',
          referenceId: gameId,
          senderId: game.creatorId,
          senderName: game.creatorName
        });
      }
    }

    await ChatMessage.create({
      id: fullId('msg'),
      gameId,
      senderId: 'system',
      senderName: 'PlayLoop',
      messageText: '🏁 Match marked as COMPLETED! Great game everyone — remember to rate your teammates.',
      timestamp: Date.now()
    });

    res.json({ success: true });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// PATCH /api/games/:gameId/members/:userId/payment
router.patch('/:gameId/members/:userId/payment', async (req, res) => {
  try {
    const { gameId, userId } = req.params;
    const isPaid = Boolean(req.body.isPaid);
    const member = await GameMember.findOneAndUpdate(
      { gameId, userId },
      { $set: { paymentStatus: isPaid ? 'PAID' : 'UNPAID' } },
      { new: true }
    );
    if (!member) return res.status(404).json({ error: 'Member not found' });

    if (isPaid) {
      const game = await Game.findOne({ id: gameId });
      if (game && game.creatorId !== userId) {
        await InAppNotification.create({
          id: fullId('notif'),
          userId: game.creatorId,
          title: 'Split Share Paid! 💸',
          message: `${member.userName} marked their ₹${Math.floor(member.paidPaise / 100)} share as PAID for '${game.title}'.`,
          type: 'PAYMENT',
          referenceId: gameId,
          senderId: userId,
          senderName: member.userName
        });
      }
    }
    res.json({ success: true, member: member.toJSON() });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// GET /api/games/:gameId/chat
router.get('/:gameId/chat', async (req, res) => {
  try {
    const messages = await ChatMessage.find({ gameId: req.params.gameId }).sort({ timestamp: 1 });
    res.json({ success: true, messages: messages.map((m) => m.toJSON()) });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/games/:gameId/chat
router.post('/:gameId/chat', async (req, res) => {
  try {
    const { senderId, senderName, senderAvatar = '', messageText } = req.body;
    const trimmed = (messageText || '').trim();
    if (!trimmed) {
      return res.status(400).json({ error: 'Message cannot be empty' });
    }
    const msg = await ChatMessage.create({
      id: fullId('msg'),
      gameId: req.params.gameId,
      senderId,
      senderName,
      senderAvatar,
      messageText: trimmed,
      timestamp: Date.now()
    });
    res.status(201).json({ success: true, message: msg.toJSON() });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

// POST /api/games/:gameId/ratings
router.post('/:gameId/ratings', async (req, res) => {
  try {
    const { gameId } = req.params;
    const { fromUserId, toUserId, toUserName, skillStars, punctualityStars, sportsmanshipStars, feedback = '' } = req.body;

    if (!fromUserId || !toUserId) {
      return res.status(400).json({ error: 'Both rater and target player are required.' });
    }
    if (fromUserId === toUserId) {
      return res.status(400).json({ error: 'You cannot rate your own profile.' });
    }

    const sStars = Math.max(1, Math.min(5, Number(skillStars) || 5));
    const pStars = Math.max(1, Math.min(5, Number(punctualityStars) || sStars));
    const spStars = Math.max(1, Math.min(5, Number(sportsmanshipStars) || sStars));

    const rating = await PlayerRating.findOneAndUpdate(
      { id: `${gameId}_${fromUserId}_${toUserId}` },
      {
        id: `${gameId}_${fromUserId}_${toUserId}`,
        gameId,
        fromUserId,
        toUserId,
        toUserName,
        skillStars: sStars,
        punctualityStars: pStars,
        sportsmanshipStars: spStars,
        feedback,
        createdAt: Date.now()
      },
      { upsert: true, new: true }
    );

    const targetUser = await User.findOne({ id: toUserId });
    if (targetUser) {
      const allRatings = await PlayerRating.find({ toUserId });
      const count = allRatings.length;
      const avg =
        count > 0
          ? allRatings.reduce(
              (acc, r) => acc + (r.skillStars + r.punctualityStars + r.sportsmanshipStars) / 3,
              0
            ) / count
          : targetUser.ratingAverage;
      targetUser.ratingAverage = Math.round(avg * 10) / 10;
      targetUser.ratingsCount = count;
      targetUser.reliabilityScore = calculateReliability(
        targetUser.attendancePercentage,
        targetUser.ratingAverage,
        targetUser.gamesPlayed
      );
      await targetUser.save();
    }

    await InAppNotification.create({
      id: fullId('notif'),
      userId: toUserId,
      title: 'New Teammate Review ★',
      message: `You received a ${sStars}-star review from your recent session! Your profile rating & reliability score updated.`,
      type: 'RATING_REMINDER',
      referenceId: gameId,
      senderId: fromUserId
    });

    res.status(201).json({ success: true, rating: rating.toJSON() });
  } catch (err) {
    res.status(500).json({ error: err.message });
  }
});

module.exports = router;
