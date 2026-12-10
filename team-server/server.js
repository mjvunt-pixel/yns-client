// YNS team relay. Players who enter the same team code see each other on the Team HUD.
// It only forwards what teammates send; nothing is stored on disk.
const http = require('http');
const { WebSocketServer } = require('ws');

const PORT = process.env.PORT || 8080;
const rooms = new Map(); // team code -> Map<ws, member>

const server = http.createServer((_req, res) => {
  res.writeHead(200, { 'Content-Type': 'text/plain' });
  res.end(`YNS team relay is running. ${wssClients()} players online.\n`);
});
const wss = new WebSocketServer({ server, maxPayload: 2048 });
const wssClients = () => wss.clients.size;

const str = (v, max) => (typeof v === 'string' ? v.slice(0, max) : '');
const int = (v) => (Number.isFinite(v) ? Math.round(Math.max(-3e7, Math.min(3e7, v))) : 0);

function broadcast(room, from, payload) {
  const data = JSON.stringify(payload);
  for (const ws of room.keys()) if (ws !== from && ws.readyState === ws.OPEN) ws.send(data);
}

wss.on('connection', (ws) => {
  let team = null;
  let me = null;
  let tokens = 20;
  let refill = Date.now();
  ws.alive = true;
  ws.on('pong', () => (ws.alive = true));

  ws.on('message', (raw) => {
    // Simple rate limit: about 10 messages a second per player.
    const now = Date.now();
    tokens = Math.min(20, tokens + ((now - refill) / 1000) * 10);
    refill = now;
    if (tokens < 1) return;
    tokens--;

    let msg;
    try { msg = JSON.parse(raw); } catch { return; }

    if (msg.type === 'hello' && !team) {
      const code = str(msg.team, 64).trim();
      const name = str(msg.name, 16);
      if (code.length < 3 || !/^\w{1,16}$/.test(name)) return ws.close(1008, 'bad hello');
      team = code;
      me = { id: str(msg.uuid, 36) || name, name, last: null };
      if (!rooms.has(team)) rooms.set(team, new Map());
      const room = rooms.get(team);
      if (room.size >= 50) return ws.close(1008, 'team full');
      room.set(ws, me);
      for (const other of room.values()) if (other !== me && other.last) ws.send(JSON.stringify(other.last));
      return;
    }

    if (msg.type === 'state' && team) {
      me.last = {
        type: 'state', id: me.id, name: me.name,
        x: int(msg.x), y: int(msg.y), z: int(msg.z),
        dim: str(msg.dim, 32), hp: Math.max(0, Math.min(1000, Number(msg.hp) || 0)), totems: int(msg.totems)
      };
      broadcast(rooms.get(team), ws, me.last);
    }
  });

  ws.on('close', () => {
    if (!team) return;
    const room = rooms.get(team);
    room.delete(ws);
    broadcast(room, ws, { type: 'leave', id: me.id });
    if (room.size === 0) rooms.delete(team);
  });
});

// Drop connections that stopped answering.
setInterval(() => {
  for (const ws of wss.clients) {
    if (!ws.alive) { ws.terminate(); continue; }
    ws.alive = false;
    ws.ping();
  }
}, 30000).unref();

server.listen(PORT, () => console.log(`YNS team relay listening on port ${PORT}`));
