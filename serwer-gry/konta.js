// Spike Six – konta graczy i znajomi (v1). Bez maili i haseł: telefon dostaje tajny „kod konta”,
// a na serwerze zapisujemy tylko jego skrót (SHA-256), pseudonim, kraj i statystyki z gry.
'use strict';
const crypto = require('crypto');
const path = require('path');
const fs = require('fs');
const {DatabaseSync} = require('node:sqlite');

const DIR = process.env.DATA_DIR || path.join(__dirname, 'dane');
fs.mkdirSync(DIR, {recursive: true});
const db = new DatabaseSync(path.join(DIR, 'spikesix.db'));
db.exec(`PRAGMA journal_mode=WAL; PRAGMA foreign_keys=ON;
CREATE TABLE IF NOT EXISTS gracze (id INTEGER PRIMARY KEY, klucz TEXT UNIQUE NOT NULL, kod TEXT UNIQUE NOT NULL, nick TEXT NOT NULL, kraj TEXT,
  staty TEXT, polecil INTEGER, utw INTEGER NOT NULL, widz INTEGER NOT NULL);
CREATE TABLE IF NOT EXISTS znajomi (a INTEGER NOT NULL REFERENCES gracze(id) ON DELETE CASCADE, b INTEGER NOT NULL REFERENCES gracze(id) ON DELETE CASCADE,
  stan TEXT NOT NULL, t INTEGER NOT NULL, PRIMARY KEY (a, b));
CREATE INDEX IF NOT EXISTS znajomi_b ON znajomi(b);
CREATE INDEX IF NOT EXISTS gracze_polecil ON gracze(polecil);`);

const A32 = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
const rnd = n => { const b = crypto.randomBytes(n); let s = ''; for (let i = 0; i < n; i++) s += A32[b[i] % 32]; return s; };
const hash = k => crypto.createHash('sha256').update('s6|' + k).digest('hex');
const now = () => Date.now();
const MAX_ZN = 100;

// ---- pseudonimy: krótkie, bez wulgaryzmów (prosty filtr; gra sprawdza to samo przed wysłaniem) ----
const ZLE = ['kurw', 'chuj', 'huj', 'pizd', 'jeba', 'jebi', 'jebn', 'jebc', 'pierdol', 'cipa', 'cipk', 'dziwk', 'pedal', 'fiut', 'kutas', 'szmat', 'spierdal', 'zjeb', 'debil', 'cwel',
  'fuck', 'shit', 'cunt', 'dick', 'bitch', 'nigg', 'nazi', 'hitler', 'porn', 'sex', 'seks', 'whore', 'slut', 'fag', 'rape', 'penis', 'vagin', 'anal', 'puta', 'merda', 'cazzo', 'scheiss'];
const norm = s => s.toLowerCase().normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/ł/g, 'l')
  .replace(/[0134578@$]/g, c => ({0: 'o', 1: 'i', 3: 'e', 4: 'a', 5: 's', 7: 't', 8: 'b', '@': 'a', $: 's'})[c]).replace(/[^a-z]/g, '');
function nickOk(n) {
  n = String(n || '').replace(/\s+/g, ' ').trim();
  if (!/^[\p{L}\p{N} _.\-]{2,16}$/u.test(n)) return null;
  const z = norm(n); if (ZLE.some(w => z.includes(w))) return null;
  return n;
}
const KRAJE = /^[A-Z]{3}$|^X$/;
// statystyki: tylko znane pola, liczby w rozsądnych granicach
const ST_POLA = {lv: 99, xp: 9e6, best: 9999, days: 9999, top: 200, ace: 99, blk: 99, big: 25, w: 99999, m: 99999, cups: 9999, st: 9999};
function staty(o) {
  const s = {}; if (!o || typeof o !== 'object') return s;
  for (const k in ST_POLA) if (o[k] != null) s[k] = Math.max(0, Math.min(ST_POLA[k], Math.round(+o[k] || 0)));
  const L = o.last; if (L && typeof L === 'object') s.last = {w: !!L.w, s: String(L.s || '').slice(0, 7).replace(/[^0-9:]/g, ''), my: String(L.my || '').slice(0, 4).replace(/[^\p{L}\p{N}]/gu, ''),
    vs: String(L.vs || '').slice(0, 4).replace(/[^\p{L}\p{N}]/gu, ''), d: String(L.d || '').slice(0, 10).replace(/[^0-9-]/g, '')};
  return s;
}

const q = {
  poKluczu: db.prepare('SELECT * FROM gracze WHERE klucz = ?'),
  poKodzie: db.prepare('SELECT * FROM gracze WHERE kod = ?'),
  nowy: db.prepare('INSERT INTO gracze (klucz, kod, nick, kraj, staty, polecil, utw, widz) VALUES (?, ?, ?, ?, ?, ?, ?, ?)'),
  akt: db.prepare('UPDATE gracze SET nick = ?, kraj = ?, staty = ?, widz = ? WHERE id = ?'),
  polecil: db.prepare('UPDATE gracze SET polecil = ? WHERE id = ? AND polecil IS NULL'),
  usun: db.prepare('DELETE FROM gracze WHERE id = ?'),
  rel: db.prepare('SELECT * FROM znajomi WHERE a = ? AND b = ?'),
  relSet: db.prepare('INSERT INTO znajomi (a, b, stan, t) VALUES (?, ?, ?, ?) ON CONFLICT(a, b) DO UPDATE SET stan = excluded.stan, t = excluded.t'),
  relDel: db.prepare('DELETE FROM znajomi WHERE (a = ? AND b = ?) OR (a = ? AND b = ?)'),
  ileZn: db.prepare("SELECT COUNT(*) n FROM znajomi WHERE a = ? AND stan = 'ok'"),
  // znajomi: para wpisów a→b i b→a ze stanem 'ok'; zaproszenie: tylko a→b ze stanem 'zap'
  znajomi: db.prepare("SELECT g.kod, g.nick, g.kraj, g.staty, g.widz FROM znajomi z JOIN gracze g ON g.id = z.b WHERE z.a = ? AND z.stan = 'ok' ORDER BY g.widz DESC"),
  przych: db.prepare("SELECT g.kod, g.nick, g.kraj FROM znajomi z JOIN gracze g ON g.id = z.a WHERE z.b = ? AND z.stan = 'zap' ORDER BY z.t DESC LIMIT 20"),
  wysl: db.prepare("SELECT g.kod FROM znajomi z JOIN gracze g ON g.id = z.b WHERE z.a = ? AND z.stan = 'zap'"),
  polec: db.prepare('SELECT kod FROM gracze WHERE polecil = ? ORDER BY utw LIMIT 50'),
};

// profile nieużywane od 2 lat usuwamy (raz dziennie)
const czysc = () => db.prepare('DELETE FROM gracze WHERE widz < ?').run(now() - 730 * 864e5);
czysc(); setInterval(czysc, 864e5).unref();
function znajomi(a, b) { const t = now(); q.relSet.run(a, b, 'ok', t); q.relSet.run(b, a, 'ok', t); }
function polec(g, kod) { // nowy gracz wpisał kod polecającego: zaliczamy polecenie i od razu dodajemy się do znajomych
  if (!kod || g.polecil || now() - g.utw > 30 * 864e5) return;
  const p = q.poKodzie.get(String(kod).toUpperCase()); if (!p || p.id === g.id) return;
  q.polecil.run(p.id, g.id); g.polecil = p.id;
  if (q.ileZn.get(p.id).n < MAX_ZN && q.ileZn.get(g.id).n < MAX_ZN) znajomi(g.id, p.id);
}
function stan(g) {
  const parse = s => { try { return JSON.parse(s || '{}'); } catch (e) { return {}; } };
  return {kod: g.kod, nick: g.nick, kraj: g.kraj, staty: parse(g.staty),
    znajomi: q.znajomi.all(g.id).map(x => ({kod: x.kod, nick: x.nick, kraj: x.kraj, staty: parse(x.staty), widz: x.widz})),
    zaproszenia: q.przych.all(g.id), wyslane: q.wysl.all(g.id).map(x => x.kod), polecenia: q.polec.all(g.id).map(x => x.kod)};
}

// ---- limity zapytań z jednego adresu ----
const L = new Map();
setInterval(() => L.clear(), 3600e3).unref();
function limit(ip, rodz, ile) { const k = rodz + '|' + ip, n = (L.get(k) || 0) + 1; L.set(k, n); return n > ile; }

function trasy(app, express) {
  const r = express.Router();
  r.use(express.json({limit: '8kb'}));
  r.use((req, res, next) => { if (limit(req.ip, 'api', 600)) return res.status(429).json({error: 'limit'}); next(); });
  const auth = (req, res, next) => {
    const k = /^Bearer ([A-Z0-9]{20})$/.exec(req.get('Authorization') || ''); const g = k && q.poKluczu.get(hash(k[1]));
    if (!g) return res.status(401).json({error: 'konto'}); req.g = g; next();
  };
  const KOD = /^SPK-[A-Z0-9]{5}$/;

  // nowe konto: pseudonim, kraj, statystyki, własny kod polecający (jeśli wolny) i ewentualnie kod osoby, która poleciła grę
  r.post('/konto', (req, res) => {
    if (limit(req.ip, 'konto', 20)) return res.status(429).json({error: 'limit'});
    const b = req.body || {}, nick = nickOk(b.nick); if (!nick) return res.status(400).json({error: 'nick'});
    const kraj = KRAJE.test(b.kraj || '') ? b.kraj : null, t = now();
    let kod = KOD.test(b.kod || '') && !q.poKodzie.get(b.kod) ? b.kod : null;
    while (!kod) { const k = 'SPK-' + rnd(5); if (!q.poKodzie.get(k)) kod = k; }
    const klucz = rnd(20);
    const id = Number(q.nowy.run(hash(klucz), kod, nick, kraj, JSON.stringify(staty(b.staty)), null, t, t).lastInsertRowid);
    const g = {id, kod, utw: t, polecil: null};
    if (KOD.test(b.polecil || '')) polec(g, b.polecil);
    res.json({klucz, ...stan(q.poKodzie.get(kod))});
  });

  // synchronizacja: wysyłamy swoje statystyki, dostajemy znajomych, zaproszenia i zaliczone polecenia
  r.post('/sync', auth, (req, res) => {
    const b = req.body || {}, g = req.g;
    const nick = b.nick != null ? nickOk(b.nick) : g.nick; if (!nick) return res.status(400).json({error: 'nick'});
    const kraj = KRAJE.test(b.kraj || '') ? b.kraj : g.kraj;
    const st = b.staty ? JSON.stringify(staty(b.staty)) : g.staty;
    q.akt.run(nick, kraj, st, now(), g.id);
    if (KOD.test(b.polecil || '')) polec(g, b.polecil);
    res.json(stan(q.poKodzie.get(g.kod)));
  });

  // zaproszenie do znajomych po kodzie; jeśli tamta osoba już zaprosiła nas – od razu jesteśmy znajomymi
  r.post('/zapros', auth, (req, res) => {
    if (limit(req.ip, 'zapros', 60)) return res.status(429).json({error: 'limit'});
    const kod = String((req.body || {}).kod || '').toUpperCase(), g = req.g;
    const o = KOD.test(kod) && q.poKodzie.get(kod);
    if (!o) return res.status(404).json({error: 'brak'});
    if (o.id === g.id) return res.status(400).json({error: 'ja'});
    const ja = q.rel.get(g.id, o.id), on = q.rel.get(o.id, g.id);
    if (ja && ja.stan === 'ok') return res.json({wynik: 'juz', ...stan(g)});
    if (q.ileZn.get(g.id).n >= MAX_ZN || q.ileZn.get(o.id).n >= MAX_ZN) return res.status(400).json({error: 'pelno'});
    if (on && on.stan === 'zap') { znajomi(g.id, o.id); return res.json({wynik: 'ok', ...stan(g)}); }
    q.relSet.run(g.id, o.id, 'zap', now());
    res.json({wynik: 'zap', ...stan(g)});
  });

  r.post('/odpowiedz', auth, (req, res) => {
    const b = req.body || {}, o = q.poKodzie.get(String(b.kod || '').toUpperCase()), g = req.g;
    if (!o) return res.status(404).json({error: 'brak'});
    const on = q.rel.get(o.id, g.id);
    if (!on || on.stan !== 'zap') return res.json(stan(g));
    if (b.ok && q.ileZn.get(g.id).n < MAX_ZN && q.ileZn.get(o.id).n < MAX_ZN) znajomi(g.id, o.id); else q.relDel.run(o.id, g.id, g.id, o.id);
    res.json(stan(g));
  });

  r.post('/usun-znajomego', auth, (req, res) => {
    const o = q.poKodzie.get(String((req.body || {}).kod || '').toUpperCase()), g = req.g;
    if (o) q.relDel.run(g.id, o.id, o.id, g.id);
    res.json(stan(g));
  });

  // usunięcie profilu: znika gracz i wszystkie jego powiązania
  r.delete('/konto', auth, (req, res) => { q.usun.run(req.g.id); res.json({ok: true}); });

  r.use((err, req, res, next) => res.status(400).json({error: 'zle'}));
  app.use('/api', r);
}
module.exports = {trasy, nickOk, staty, db};
