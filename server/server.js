/**
 * Book Shooter '90s — Zero-Dependency Online Multiplayer Relay Server
 *
 * Run locally (LAN Wi-Fi play):
 *   node server/server.js
 *
 * Deploy free on Render / Railway / Fly.io:
 *   Start command: node server/server.js
 *   Health check:  /health
 */

const http = require("http");
const crypto = require("crypto");

const PORT = Number(process.env.PORT || 3000);
const ODD_SLOTS = [1, 3, 5, 7, 9];
const STAGES = [
  "EMPTY",
  "HEAD",
  "BODY",
  "LEFT_HAND",
  "RIGHT_HAND",
  "LEFT_LEG",
  "RIGHT_LEG",
  "FACE",
  "GUN",
  "BULLET_1",
  "BULLET_2",
  "BULLET_3"
];
const STAGE_ORDER = Object.fromEntries(STAGES.map((s, i) => [s, i]));
STAGE_ORDER.ELIMINATED = -1;
STAGE_ORDER.COMPLETED = -2;

const ROOM_TTL_MS = 2 * 60 * 60 * 1000; // 2 hours
const rooms = new Map();

function randomRoomCode() {
  const chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // no ambiguous 0/O/1/I
  let code = "";
  for (let i = 0; i < 6; i++) {
    code += chars[crypto.randomInt(chars.length)];
  }
  return rooms.has(code) ? randomRoomCode() : code;
}

function randomToken() {
  return crypto.randomBytes(12).toString("hex");
}

function emptySlots() {
  return Object.fromEntries(ODD_SLOTS.map((n) => [String(n), "EMPTY"]));
}

function createInitialState(p1Name, p2Name, settings) {
  return {
    players: [
      {
        id: 0,
        name: p1Name || "Player 1",
        slots: emptySlots(),
        pagesFlipped: 0,
        evenRolls: 0,
        shotsFired: 0,
        eliminations: 0
      },
      {
        id: 1,
        name: p2Name || "Waiting...",
        slots: emptySlots(),
        pagesFlipped: 0,
        evenRolls: 0,
        shotsFired: 0,
        eliminations: 0
      }
    ],
    currentPlayerIndex: 0,
    attackRule: settings.attackRule === "ANY_OPEN_SLOT" ? "ANY_OPEN_SLOT" : "DEVELOPED_ONLY",
    maxBookPages: Math.max(10, Math.min(999, Number(settings.maxBookPages) || 200)),
    turnNumber: 1,
    lastPageOpened: null,
    lastDigit: null,
    highlightedSlot: null,
    winnerIndex: null,
    lastTurn: {
      actorName: p1Name || "Player 1",
      pageNumber: null,
      lastDigit: null,
      outcome: "GAME_START",
      message: `${p1Name || "Player 1"}, open the book! Odd digit develops, even = No Game.`,
      slotAffected: null
    },
    pendingShot: null,
    eventCounter: 0
  };
}

function isDisabledStage(stage) {
  return stage === "ELIMINATED" || stage === "COMPLETED";
}

function isValidTarget(targetStage, rule) {
  if (isDisabledStage(targetStage)) return false;
  return rule === "ANY_OPEN_SLOT" ? true : targetStage !== "EMPTY";
}

function executeShot(state, shooterIdx, shooterSlot, targetSlot, pageNumber, isAuto) {
  const oppIdx = 1 - shooterIdx;
  const shooter = state.players[shooterIdx];
  const opp = state.players[oppIdx];
  const sKey = String(shooterSlot);
  const tKey = String(targetSlot);

  // Shooter is disabled (COMPLETED / NOT eliminated!), target is OUT (ELIMINATED)!
  shooter.slots[sKey] = "COMPLETED";
  if (pageNumber !== null) shooter.pagesFlipped += 1;
  shooter.shotsFired += 1;
  shooter.eliminations += 1;

  opp.slots[tKey] = "ELIMINATED";
  state.eventCounter += 1;

  const shooterActive = ODD_SLOTS.filter((n) => !isDisabledStage(shooter.slots[String(n)])).length;
  const oppActive = ODD_SLOTS.filter((n) => !isDisabledStage(opp.slots[String(n)])).length;
  const isMatchOver = shooterActive === 0 || oppActive === 0;

  let winnerIdx = null;
  if (isMatchOver) {
    if (shooter.eliminations !== opp.eliminations) {
      winnerIdx = shooter.eliminations > opp.eliminations ? shooterIdx : oppIdx;
    } else {
      const shooterAlive = ODD_SLOTS.filter((n) => shooter.slots[String(n)] !== "ELIMINATED").length;
      const oppAlive = ODD_SLOTS.filter((n) => opp.slots[String(n)] !== "ELIMINATED").length;
      winnerIdx = shooterAlive >= oppAlive ? shooterIdx : oppIdx;
    }
  }

  state.pendingShot = {
    id: state.eventCounter,
    shooterIndex: shooterIdx,
    targetIndex: oppIdx,
    shooterSlot,
    targetSlot,
    slotNumber: targetSlot
  };
  state.highlightedSlot = targetSlot;
  if (pageNumber !== null) {
    state.lastPageOpened = pageNumber;
    state.lastDigit = shooterSlot;
  }

  if (isMatchOver) {
    const loserIdx = 1 - winnerIdx;
    state.winnerIndex = winnerIdx;
    state.currentPlayerIndex = winnerIdx;
    state.lastTurn = {
      actorName: shooter.name,
      pageNumber,
      lastDigit: pageNumber !== null ? shooterSlot : null,
      outcome: "VICTORY",
      message: `MATCH OVER! ${state.players[winnerIdx].name} WINS (${state.players[winnerIdx].eliminations}–${state.players[loserIdx].eliminations} kills)!`,
      slotAffected: targetSlot
    };
  } else {
    state.currentPlayerIndex = oppIdx;
    state.turnNumber += 1;
    state.lastTurn = {
      actorName: shooter.name,
      pageNumber,
      lastDigit: pageNumber !== null ? shooterSlot : null,
      outcome: isAuto ? "AUTO_SHOT_ELIMINATE" : "MANUAL_SHOT_ELIMINATE",
      message: isAuto
        ? `Page ${pageNumber} → Auto-FIRE #${shooterSlot}! Opponent #${targetSlot} OUT, your #${shooterSlot} DONE!`
        : `BANG! #${shooterSlot} KO'd opponent's #${targetSlot}! Your #${shooterSlot} is DONE.`,
      slotAffected: targetSlot
    };
  }
}

function applyFlip(state) {
  if (state.winnerIndex !== null) return;
  const actorIdx = state.currentPlayerIndex;
  const oppIdx = 1 - actorIdx;
  const actor = state.players[actorIdx];
  const opp = state.players[oppIdx];
  const pageNumber = crypto.randomInt(1, state.maxBookPages + 1);
  const lastDigit = pageNumber % 10;
  const key = String(lastDigit);

  state.eventCounter += 1;
  state.lastPageOpened = pageNumber;
  state.lastDigit = lastDigit;
  state.pendingShot = null;

  if (lastDigit % 2 === 0) {
    actor.pagesFlipped += 1;
    actor.evenRolls += 1;
    state.currentPlayerIndex = oppIdx;
    state.turnNumber += 1;
    state.highlightedSlot = null;
    state.lastTurn = {
      actorName: actor.name,
      pageNumber,
      lastDigit,
      outcome: "EVEN_NO_GAME",
      message: `Page ${pageNumber} → ${lastDigit} is even! No Game.`,
      slotAffected: null
    };
    return;
  }

  const stage = actor.slots[key];
  if (isDisabledStage(stage)) {
    actor.pagesFlipped += 1;
    state.currentPlayerIndex = oppIdx;
    state.turnNumber += 1;
    state.highlightedSlot = lastDigit;
    state.lastTurn = {
      actorName: actor.name,
      pageNumber,
      lastDigit,
      outcome: "SLOT_ELIMINATED_SKIP",
      message:
        stage === "COMPLETED"
          ? `Page ${pageNumber} → #${lastDigit} already completed (DONE)! No turn.`
          : `Page ${pageNumber} → #${lastDigit} is already eliminated! No turn.`,
      slotAffected: lastDigit
    };
    return;
  }

  if (stage === "BULLET_3") {
    const validTargets = ODD_SLOTS.filter((n) => isValidTarget(opp.slots[String(n)], state.attackRule));
    if (validTargets.length > 0) {
      const chosenTarget = validTargets.includes(lastDigit)
        ? lastDigit
        : validTargets.reduce((best, n) =>
            STAGE_ORDER[opp.slots[String(n)]] > STAGE_ORDER[opp.slots[String(best)]] ? n : best
          );
      executeShot(state, actorIdx, lastDigit, chosenTarget, pageNumber, true);
    } else {
      actor.pagesFlipped += 1;
      state.currentPlayerIndex = oppIdx;
      state.turnNumber += 1;
      state.highlightedSlot = lastDigit;
      state.lastTurn = {
        actorName: actor.name,
        pageNumber,
        lastDigit,
        outcome: "AMMO_FULL_HOLD",
        message: `Page ${pageNumber} → Gun #${lastDigit} full (3/3)! Waiting for opponent to draw a character.`,
        slotAffected: lastDigit
      };
    }
    return;
  }

  const nextStage = STAGES[Math.min(STAGE_ORDER[stage] + 1, STAGES.length - 1)];
  actor.slots[key] = nextStage;
  actor.pagesFlipped += 1;
  state.currentPlayerIndex = oppIdx;
  state.turnNumber += 1;
  state.highlightedSlot = lastDigit;

  const labels = {
    HEAD: `Page ${pageNumber} → +${lastDigit}! Head drawn!`,
    BODY: `Page ${pageNumber} → +${lastDigit}! Body drawn!`,
    LEFT_HAND: `Page ${pageNumber} → +${lastDigit}! Left hand drawn!`,
    RIGHT_HAND: `Page ${pageNumber} → +${lastDigit}! Right hand drawn!`,
    LEFT_LEG: `Page ${pageNumber} → +${lastDigit}! Left leg drawn!`,
    RIGHT_LEG: `Page ${pageNumber} → +${lastDigit}! Right leg drawn!`,
    FACE: `Page ${pageNumber} → +${lastDigit}! Face drawn!`,
    GUN: `Page ${pageNumber} → +${lastDigit}! Gun drawn!`,
    BULLET_1: `Page ${pageNumber} → +${lastDigit}! Bullet 1/3 loaded!`,
    BULLET_2: `Page ${pageNumber} → +${lastDigit}! Bullet 2/3 loaded!`,
    BULLET_3: `Page ${pageNumber} → +${lastDigit}! 3/3 LOADED — Ready to FIRE!`
  };

  state.lastTurn = {
    actorName: actor.name,
    pageNumber,
    lastDigit,
    outcome: nextStage === "BULLET_3" ? "GUN_ARMED" : "DEVELOPED",
    message: labels[nextStage] || `Page ${pageNumber} → +${lastDigit}!`,
    slotAffected: lastDigit
  };
}

function sendJson(res, status, data) {
  const body = JSON.stringify(data);
  res.writeHead(status, {
    "Content-Type": "application/json",
    "Access-Control-Allow-Origin": "*",
    "Access-Control-Allow-Methods": "GET,POST,OPTIONS",
    "Access-Control-Allow-Headers": "Content-Type"
  });
  res.end(body);
}

function readJson(req) {
  return new Promise((resolve, reject) => {
    let raw = "";
    req.on("data", (chunk) => {
      raw += chunk;
      if (raw.length > 64 * 1024) reject(new Error("Payload too large"));
    });
    req.on("end", () => {
      if (!raw.trim()) return resolve({});
      try {
        resolve(JSON.parse(raw));
      } catch {
        reject(new Error("Invalid JSON"));
      }
    });
    req.on("error", reject);
  });
}

function publicRoom(room) {
  return {
    code: room.code,
    status: room.status,
    version: room.version,
    state: room.state
  };
}

// Periodic cleanup of expired rooms
setInterval(() => {
  const now = Date.now();
  for (const [code, room] of rooms.entries()) {
    if (now - room.updatedAt > ROOM_TTL_MS) {
      rooms.delete(code);
    }
  }
}, 10 * 60 * 1000).unref();

const server = http.createServer(async (req, res) => {
  if (req.method === "OPTIONS") {
    res.writeHead(204, {
      "Access-Control-Allow-Origin": "*",
      "Access-Control-Allow-Methods": "GET,POST,OPTIONS",
      "Access-Control-Allow-Headers": "Content-Type"
    });
    return res.end();
  }

  const url = new URL(req.url, `http://${req.headers.host || "localhost"}`);
  const path = url.pathname;

  try {
    if (req.method === "GET" && path === "/health") {
      return sendJson(res, 200, { ok: true, rooms: rooms.size });
    }

    // Create room
    if (req.method === "POST" && path === "/api/rooms") {
      const body = await readJson(req);
      const name = String(body.playerName || "Player 1").trim().slice(0, 14) || "Player 1";
      const code = randomRoomCode();
      const token = randomToken();
      const room = {
        code,
        status: "waiting",
        version: 1,
        tokens: [token, null],
        updatedAt: Date.now(),
        state: createInitialState(name, "Waiting...", body)
      };
      rooms.set(code, room);
      return sendJson(res, 201, {
        ...publicRoom(room),
        playerIndex: 0,
        token
      });
    }

    // Join room
    const joinMatch = path.match(/^\/api\/rooms\/([A-Z0-9]{4,8})\/join$/i);
    if (req.method === "POST" && joinMatch) {
      const code = joinMatch[1].toUpperCase();
      const room = rooms.get(code);
      if (!room) return sendJson(res, 404, { error: "Room not found. Check the code." });
      if (room.tokens[1]) return sendJson(res, 409, { error: "Room is already full." });

      const body = await readJson(req);
      const name = String(body.playerName || "Player 2").trim().slice(0, 14) || "Player 2";
      const token = randomToken();
      room.tokens[1] = token;
      room.state.players[1].name = name;
      room.status = "playing";
      room.version += 1;
      room.updatedAt = Date.now();
      room.state.lastTurn.message = `${name} joined! ${room.state.players[0].name}, flip the book!`;

      return sendJson(res, 200, {
        ...publicRoom(room),
        playerIndex: 1,
        token
      });
    }

    // Poll room state
    const getMatch = path.match(/^\/api\/rooms\/([A-Z0-9]{4,8})$/i);
    if (req.method === "GET" && getMatch) {
      const code = getMatch[1].toUpperCase();
      const room = rooms.get(code);
      if (!room) return sendJson(res, 404, { error: "Room closed or not found." });
      return sendJson(res, 200, publicRoom(room));
    }

    // Apply player action
    const actMatch = path.match(/^\/api\/rooms\/([A-Z0-9]{4,8})\/action$/i);
    if (req.method === "POST" && actMatch) {
      const code = actMatch[1].toUpperCase();
      const room = rooms.get(code);
      if (!room) return sendJson(res, 404, { error: "Room not found." });
      const body = await readJson(req);
      const playerIdx = room.tokens.indexOf(body.token);
      if (playerIdx === -1) return sendJson(res, 403, { error: "Invalid player token." });
      if (room.status === "waiting") return sendJson(res, 409, { error: "Waiting for Player 2 to join." });

      if (body.type === "restart") {
        const p1 = room.state.players[0].name;
        const p2 = room.state.players[1].name;
        room.state = createInitialState(p1, p2, room.state);
        room.status = "playing";
        room.version += 1;
        room.updatedAt = Date.now();
        return sendJson(res, 200, publicRoom(room));
      }

      if (room.state.winnerIndex !== null) {
        return sendJson(res, 409, { error: "Match is already finished." });
      }
      if (room.state.currentPlayerIndex !== playerIdx) {
        return sendJson(res, 409, { error: "It is your opponent's turn." });
      }

      if (body.type === "flip") {
        applyFlip(room.state);
      } else if (body.type === "attack") {
        const shooterSlot = Number(body.shooterSlot ?? body.slot);
        const targetSlot = Number(body.targetSlot ?? body.slot ?? shooterSlot);
        const sKey = String(shooterSlot);
        const tKey = String(targetSlot);
        if (
          !ODD_SLOTS.includes(shooterSlot) ||
          !ODD_SLOTS.includes(targetSlot) ||
          room.state.players[playerIdx].slots[sKey] !== "BULLET_3" ||
          !isValidTarget(room.state.players[1 - playerIdx].slots[tKey], room.state.attackRule)
        ) {
          return sendJson(res, 400, { error: "Invalid attack target." });
        }
        executeShot(room.state, playerIdx, shooterSlot, targetSlot, null, false);
      } else {
        return sendJson(res, 400, { error: "Unknown action type." });
      }

      if (room.state.winnerIndex !== null) room.status = "finished";
      room.version += 1;
      room.updatedAt = Date.now();
      return sendJson(res, 200, publicRoom(room));
    }

    sendJson(res, 404, { error: "Not found" });
  } catch (err) {
    sendJson(res, 400, { error: err.message || "Bad request" });
  }
});

server.listen(PORT, "0.0.0.0", () => {
  console.log(`Book Shooter '90s relay server listening on http://0.0.0.0:${PORT}`);
});
