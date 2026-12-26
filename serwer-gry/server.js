// Spike Six – serwer gry online: pośrednik połączeń (PeerJS) + krótkoterminowe hasła do przekaźnika TURN (coturn).
// Sam mecz nie idzie przez ten serwer: telefony łączą się bezpośrednio, a gdy sieć na to nie pozwala – przez TURN.
'use strict';
const express = require('express');
const crypto = require('crypto');
const {ExpressPeerServer} = require('peer');

const PORT = +process.env.PORT || 9000;
const SECRET = process.env.TURN_SECRET || '';
const TURN_HOST = process.env.TURN_HOST || '';
const PEER_KEY = process.env.PEER_KEY || 'spikesix';
const TTL = 6 * 3600; // hasło TURN ważne 6 godzin
if (!SECRET || SECRET.length < 24) { console.error('Ustaw TURN_SECRET (min. 24 znaki) w pliku .env'); process.exit(1); }
if (!TURN_HOST) { console.error('Ustaw TURN_HOST (domena albo IP serwera) w pliku .env'); process.exit(1); }

const app = express();
app.disable('x-powered-by');
app.set('trust proxy', 1);
app.use((req, res, next) => { res.set('Access-Control-Allow-Origin', '*'); res.set('Cache-Control', 'no-store'); next(); });

// prosty limit: najwyżej 30 próśb o hasło na minutę z jednego adresu
const hits = new Map();
setInterval(() => hits.clear(), 60e3).unref();
function limited(ip) { const n = (hits.get(ip) || 0) + 1; hits.set(ip, n); return n > 30; }

// hasła TURN w standardzie „TURN REST API” (coturn: use-auth-secret) – bez zapisywania czegokolwiek o graczu
app.get('/ice', (req, res) => {
  if (limited(req.ip)) return res.status(429).json({error: 'za dużo prób'});
  const username = `${Math.floor(Date.now() / 1000) + TTL}:s6`;
  const credential = crypto.createHmac('sha1', SECRET).update(username).digest('base64');
  res.json({ttl: TTL, iceServers: [
    {urls: [`stun:${TURN_HOST}:3478`]},
    {urls: [`turn:${TURN_HOST}:3478?transport=udp`, `turn:${TURN_HOST}:3478?transport=tcp`], username, credential}
  ]});
});
// konta graczy i znajomi
require('./konta').trasy(app, express);
app.get('/zdrowie', (req, res) => res.type('text').send('ok'));

const server = app.listen(PORT, () => console.log(`Spike Six: serwer gry na porcie ${PORT}`));
// gra łączy się pod /peer/s6 (bez listy podłączonych graczy)
app.use('/peer', ExpressPeerServer(server, {path: '/s6', key: PEER_KEY, allow_discovery: false, proxied: true, alive_timeout: 60000}));
