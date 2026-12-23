/* Link Index front-end.
   One UI, three storage backends behind the same async `store` interface:
   DbStore (claude.ai artifact db), RestStore (Spring Boot /api), MemoryStore (seed or empty). */
(() => {
'use strict';

/* ---------- helpers ---------- */
const $ = (s, r = document) => r.querySelector(s);
const $$ = (s, r = document) => [...r.querySelectorAll(s)];
const ESC = { '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' };
const esc = v => String(v ?? '').replace(/[&<>"']/g, c => ESC[c]);
const safeUrl = u => (typeof u === 'string' && /^https:\/\/\S+$/i.test(u.trim())) ? u.trim() : '';
const uid = p => p + Date.now().toString(36) + Math.random().toString(36).slice(2, 8);
const nowIso = () => new Date().toISOString();
const num = n => Number(n || 0).toLocaleString('en-US');
const plural = (n, one, many) => `${num(n)} ${n === 1 ? one : many}`;
const arr = v => Array.isArray(v) ? v : [];
const reduced = () => matchMedia('(prefers-reduced-motion: reduce)').matches;
const DEFAULTS = { siteName: 'Link Index', tagline: 'Hand-picked videos, organized.', accent: '', skin: 'broadcast', tipBtc: '', tipEth: '', tipLtc: '', amazonTag: '' };
/* the looks app.css draws; accent is each one's own colour, for the colour picker to start from */
const SKINS = {
  broadcast: { name: 'Broadcast', hint: 'late-night TV', accent: '#f2c230' },
  halcyon: { name: 'Halcyon', hint: 'periwinkle and silver, light or dark', accent: '#7f86e0' }
};
const PALETTES = 14;

function hash(s) {
  let h = 2166136261;
  for (let i = 0; i < s.length; i++) { h ^= s.charCodeAt(i); h = Math.imul(h, 16777619); }
  h ^= h >>> 16; h = Math.imul(h, 0x85ebca6b); h ^= h >>> 13; h = Math.imul(h, 0xc2b2ae35); h ^= h >>> 16;
  return h >>> 0;
}
const STOP = new Set('a an and the of to in on for with how why what is at by my your our from'.split(' '));
function initials(title) {
  const words = String(title || '').match(/[\p{L}\p{N}]+/gu) || [];
  const keep = words.filter(w => !STOP.has(w.toLowerCase()));
  return (keep.length ? keep : words).slice(0, 2).map(w => [...w][0]).join('').toUpperCase() || '?';
}
function hostOf(u) { try { return new URL(u).hostname.replace(/^www\./, ''); } catch { return ''; } }
function fmtDate(iso) {
  const d = new Date(iso);
  return isNaN(d) ? '' : d.toLocaleDateString('en-US', { year: 'numeric', month: 'short', day: 'numeric' });
}

/* ---------- URL parsing ---------- */
const YT_HOSTS = ['youtube.com', 'm.youtube.com', 'music.youtube.com', 'youtube-nocookie.com'];
const YT_ID = /^[A-Za-z0-9_-]{11}$/;
function parseVideo(raw) {
  const s = String(raw || '').trim();
  if (!s) return { error: 'Paste the address of a video.' };
  if (!/^https:\/\//i.test(s)) return { error: 'Use a full address that starts with https://' };
  let u;
  try { u = new URL(s); } catch { return { error: 'That address is not valid. Copy it again from the video page.' }; }
  const host = u.hostname.toLowerCase().replace(/^www\./, '');
  if (host === 'youtu.be') {
    const id = u.pathname.split('/')[1] || '';
    if (YT_ID.test(id)) return yt(id);
    return { error: 'This YouTube address has no video id in it.' };
  }
  if (YT_HOSTS.includes(host)) {
    let id = '';
    if (u.pathname === '/watch') id = u.searchParams.get('v') || '';
    else { const m = u.pathname.match(/^\/(?:shorts|embed|live|v)\/([^/?#]+)/); if (m) id = m[1]; }
    if (YT_ID.test(id)) return yt(id);
    return { error: 'This YouTube address has no video id in it. Copy the address from the video itself.' };
  }
  if (host === 'vimeo.com' || host === 'player.vimeo.com') {
    const m = u.pathname.match(/(?:^|\/)(\d{5,12})(?=\/|$)/);
    if (m) return { url: u.href, provider: 'vimeo', videoId: m[1] };
  }
  return { url: u.href, provider: 'other', videoId: '' };
}
function yt(id) { return { url: 'https://www.youtube.com/watch?v=' + id, provider: 'youtube', videoId: id }; }
function linkKey(l) {
  if (l.provider !== 'other' && l.videoId) return l.provider + ':' + l.videoId;
  try { const u = new URL(l.url); return (u.hostname.replace(/^www\./, '') + u.pathname.replace(/\/$/, '') + u.search).toLowerCase(); }
  catch { return String(l.url || '').toLowerCase(); }
}

/* ---------- record shapes ---------- */
function normTags(list) {
  const out = [];
  for (const t of (typeof list === 'string' ? list.split(',') : arr(list))) {
    const v = String(t).trim().toLowerCase().replace(/^#+/, '').replace(/\s+/g, ' ').slice(0, 40);
    if (v && !out.includes(v)) out.push(v);
  }
  return out.slice(0, 15);
}
function normLink(d, id) {
  d = d || {};
  const status = ['approved', 'pending', 'rejected'].includes(d.status) ? d.status : 'approved';
  return {
    id: String(id ?? d.id ?? ''),
    url: String(d.url || ''),
    provider: d.provider === 'youtube' || d.provider === 'vimeo' ? d.provider : 'other',
    videoId: String(d.videoId || ''),
    title: String(d.title || ''),
    author: String(d.author || ''),
    description: String(d.description || ''),
    tags: normTags(d.tags),
    collection: String(d.collection || ''),
    status,
    featured: !!d.featured,
    series: String(d.series || '').trim().slice(0, 80),
    watchOrder: normOrder(d.watchOrder),
    seriesStatus: SERIES_STATUS[d.seriesStatus] ? d.seriesStatus : '',
    note: String(d.note || '').trim().slice(0, NOTE_MAX),
    flags: arr(d.flags).map(String).filter(f => FLAGS[f]),
    channelCheckedAt: String(d.channelCheckedAt || ''),
    clicks: Math.max(0, parseInt(d.clicks, 10) || 0),
    createdAt: String(d.createdAt || '')
  };
}
/* curation: where a video sits in its series, whether the series is still running, and a short original note */
const SERIES_STATUS = { ongoing: 'Ongoing', complete: 'Complete', hiatus: 'On hiatus', standalone: 'Standalone' };
const NOTE_MAX = 500;
function normOrder(v) { const n = parseInt(v, 10); return Number.isFinite(n) && n > 0 && n < 10000 ? n : 0; }
const curated = l => !!(l.note && l.seriesStatus);
/* review flags: links that may not come from the creator's own channel (same rules as LinkReview.java) */
const FLAGS = {
  compilation: 'Looks like a compilation',
  reaction: 'Looks like a reaction or commentary video',
  reupload: 'Looks like a re-upload',
  'no-channel': 'No channel given: check who uploaded it',
  'new-channel': "Channel isn't on the index yet: check it's the creator's own",
  'series-channel': 'Other parts of this series come from a different channel',
  unchecked: 'Channel not confirmed with YouTube or Vimeo yet: use Check channel'
};
const RX_COMPILATION = /\b(compilations?|supercut|marathon|full series|complete series|full playlist|all (?:the )?(?:episodes|parts|tapes|videos)|every (?:episode|tape|part)|in order|top \d+|\d+ (?:scariest|creepiest|best|most))\b/i;
const RX_REACTION = /\b(reacts?|reacting|reactions?|first time watching|explained|explaining|analysis|theory|theories|breakdown|review(?:s|ing)?|commentary)\b/i;
const RX_REUPLOAD = /\b(re-?uploade?d?|reup|mirror(?:ed)?|not mine|i (?:do not|don'?t) own|no copyright infringement|all rights (?:go|belong) to|credits? (?:to|goes to)|fan[- ]?(?:edit|made|upload)|slowed|reversed)\b/i;
function reviewFlags(l, approvedList) {
  const out = [];
  const text = [l.title, l.description, l.author].join(' ');
  const channel = String(l.author || '').trim().toLowerCase();
  if (RX_COMPILATION.test(text)) out.push('compilation');
  if (RX_REACTION.test(text) || channel.includes('react')) out.push('reaction');
  if (RX_REUPLOAD.test(text)) out.push('reupload');
  if (!channel) out.push('no-channel');
  else {
    const others = approvedList.filter(x => x.id !== l.id);
    const chan = x => String(x.author || '').trim().toLowerCase();
    if (!others.some(x => chan(x) === channel)) out.push('new-channel');
    const series = String(l.series || '').trim().toLowerCase();
    const sameSeries = series ? others.filter(x => chan(x) && String(x.series || '').trim().toLowerCase() === series) : [];
    if (sameSeries.length && !sameSeries.some(x => chan(x) === channel)) out.push('series-channel');
  }
  // 'unchecked' comes only from the Spring Boot backend: the other stores can't ask YouTube
  return out;
}
/* the server works flags out on the Spring Boot backend; the browser does it for the other stores */
function flagsOf(l) { return store && store.kind === 'rest' ? l.flags : reviewFlags(l, data.links.filter(x => x.status === 'approved')); }
const flagText = codes => codes.map(c => FLAGS[c]).join('. ') + '.';
function normCol(d, id) {
  d = d || {};
  return { id: String(id ?? d.id ?? ''), name: String(d.name || ''), description: String(d.description || ''), order: Number.isFinite(+d.order) ? +d.order : 0 };
}
function normSettings(d) {
  d = d || {};
  return {
    siteName: String(d.siteName || '').trim() || DEFAULTS.siteName,
    tagline: d.tagline == null ? DEFAULTS.tagline : String(d.tagline),
    accent: /^#[0-9a-f]{6}$/i.test(d.accent || '') ? String(d.accent).toLowerCase() : '',
    skin: Object.hasOwn(SKINS, d.skin) ? d.skin : DEFAULTS.skin,
    // only the Spring Boot backend keeps these; the server checks them and draws the pages that use them
    tipBtc: String(d.tipBtc || ''), tipEth: String(d.tipEth || ''), tipLtc: String(d.tipLtc || ''),
    amazonTag: String(d.amazonTag || '')
  };
}
const LINK_FIELDS = ['url', 'provider', 'videoId', 'title', 'author', 'description', 'tags', 'collection', 'featured', 'series', 'watchOrder', 'seriesStatus', 'note'];
function linkFields(l) { const o = {}; for (const k of LINK_FIELDS) o[k] = k === 'tags' ? [...l[k]] : l[k]; return o; }
function exportLink(l) { const { sub, ...rest } = l; return rest; }
function diff(cur, next) {
  const p = {};
  for (const k of Object.keys(next)) {
    const a = cur[k], b = next[k];
    if (Array.isArray(b) ? JSON.stringify(a) !== JSON.stringify(b) : a !== b) p[k] = b;
  }
  return p;
}

/* ---------- stores ----------
   Interface (all async):
   start(emit(data, {ready}), fail(err))   data = {settings, collections, links}
   addLink(fields, asPending) -> link      updateLink(link, patch)      deleteLink(link)
   approve(link)   reject(link)            click(link) -> clicks
   addCollection(fields) -> collection     updateCollection(id, patch)  deleteCollection(id)
   saveSettings(settings)
   kind: 'db' | 'rest' | 'memory'          canEmbed: may show third-party players
*/
function MemoryStore(seed) {
  const st = {
    settings: normSettings(seed && seed.settings),
    collections: arr(seed && seed.collections).map(c => normCol(c, c.id || uid('c'))),
    links: arr(seed && seed.links).map(l => normLink({ createdAt: nowIso(), ...l }, l.id || uid('l')))
  };
  let emit = () => {};
  const push = () => emit({ settings: { ...st.settings }, collections: st.collections.map(c => ({ ...c })), links: st.links.map(l => ({ ...l, tags: [...l.tags] })) }, { ready: true });
  const find = id => { const l = st.links.find(x => x.id === id); if (!l) throw new Error('That link no longer exists.'); return l; };
  return {
    kind: 'memory', canEmbed: true,
    async start(e) { emit = e; push(); },
    async addLink(f, pending) {
      const l = normLink({ ...f, status: pending ? 'pending' : 'approved', featured: pending ? false : f.featured, clicks: 0, createdAt: nowIso() }, uid('l'));
      st.links.push(l); push(); return l;
    },
    async updateLink(l, patch) { Object.assign(find(l.id), normPatch(patch)); push(); },
    async deleteLink(l) { st.links = st.links.filter(x => x.id !== l.id); push(); },
    async approve(l) { find(l.id).status = 'approved'; push(); },
    async reject(l) { find(l.id).status = 'rejected'; push(); },
    async click(l) { const x = find(l.id); x.clicks++; push(); return x.clicks; },
    async addCollection(f) { const c = normCol(f, uid('c')); st.collections.push(c); push(); return c; },
    async updateCollection(id, patch) { const c = st.collections.find(x => x.id === id); if (c) Object.assign(c, patch); push(); },
    async deleteCollection(id) { st.collections = st.collections.filter(x => x.id !== id); push(); },
    async saveSettings(s) { st.settings = normSettings(s); push(); }
  };
}
function normPatch(p) {
  const o = { ...p };
  if ('tags' in o) o.tags = normTags(o.tags);
  if ('featured' in o) o.featured = !!o.featured;
  if ('watchOrder' in o) o.watchOrder = normOrder(o.watchOrder);
  if ('series' in o) o.series = String(o.series || '').trim().slice(0, 80);
  if ('seriesStatus' in o) o.seriesStatus = SERIES_STATUS[o.seriesStatus] ? o.seriesStatus : '';
  if ('note' in o) o.note = String(o.note || '').trim().slice(0, NOTE_MAX);
  return o;
}

/* The server sets an XSRF-TOKEN cookie; every write copies it into the X-XSRF-TOKEN header.
   Another site can make the browser send the cookie but can't read it, so it can't forge the header. */
function xsrfToken() {
  const m = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]*)/);
  return m ? decodeURIComponent(m[1]) : '';
}
function RestStore() {
  const st = { settings: normSettings(), collections: [], links: [] };
  let emit = () => {};
  const push = () => emit({ settings: { ...st.settings }, collections: st.collections.slice(), links: st.links.slice() }, { ready: true });
  async function api(method, path, body, form) {
    const opt = { method, headers: { Accept: 'application/json' }, credentials: 'same-origin' };
    if (form) { opt.headers['Content-Type'] = 'application/x-www-form-urlencoded'; opt.body = new URLSearchParams(form).toString(); }
    else if (body !== undefined) { opt.headers['Content-Type'] = 'application/json'; opt.body = JSON.stringify(body); }
    if (method !== 'GET') { const t = xsrfToken(); if (t) opt.headers['X-XSRF-TOKEN'] = t; }
    const r = await fetch(path, opt);
    if (!r.ok) {
      let msg = '', code = '';
      try { const j = await r.json(); msg = j.message || j.error || ''; code = j.error || ''; } catch { /* no body */ }
      const e = new Error(msg || 'The server answered ' + r.status + '.');
      e.status = r.status;
      e.code = code;
      throw e;
    }
    if (r.status === 204) return null;
    const t = await r.text();
    return t ? JSON.parse(t) : null;
  }
  const put = l => { const i = st.links.findIndex(x => x.id === l.id); if (i < 0) st.links.push(l); else st.links[i] = l; };
  async function load() {
    const me = await api('GET', '/api/auth/me').catch(() => null);
    store.owner = !!(me && me.owner);
    const [s, cols, ok, guides, pend] = await Promise.all([
      api('GET', '/api/settings').catch(() => null),
      api('GET', '/api/collections'),
      api('GET', '/api/links?status=approved&sort=new'),
      api('GET', '/api/guides').catch(() => null),
      // the review queue is owner-only; visitors don't ask for it
      store.owner ? api('GET', '/api/links?status=pending&sort=new').catch(() => null) : null
    ]);
    store.guides = new Map(arr(guides).map(g => [String(g.series).toLowerCase(), String(g.url)]));
    st.settings = normSettings(s);
    st.collections = arr(cols).map(c => normCol(c));
    st.links = [...arr(ok && ok.items), ...arr(pend && pend.items)].map(l => normLink(l));
    push();
  }
  const store = {
    kind: 'rest', canEmbed: true,
    /* true once the owner has signed in; only then can links, collections and settings change */
    owner: false,
    /* series name in small letters -> address of its written guide */
    guides: new Map(),
    async start(e) { emit = e; await load(); },
    async signIn(username, password) {
      await api('POST', '/api/auth/login', undefined, { username, password });
      await load();
    },
    async signOut() {
      try { await api('POST', '/api/auth/logout'); }
      finally { store.owner = false; st.links = st.links.filter(l => l.status === 'approved'); push(); }
    },
    async addLink(f, pending, confirm) {
      const body = { ...f, status: pending ? 'pending' : 'approved', featured: pending ? false : !!f.featured };
      if (confirm) body.confirm = true;
      const l = normLink(await api('POST', '/api/links', body));
      put(l); push(); return l;
    },
    async updateLink(l, patch) { put(normLink(await api('PATCH', '/api/links/' + encodeURIComponent(l.id), normPatch(patch)))); push(); },
    async deleteLink(l) { await api('DELETE', '/api/links/' + encodeURIComponent(l.id)); st.links = st.links.filter(x => x.id !== l.id); push(); },
    async approve(l, confirm) { return this.updateLink(l, confirm ? { status: 'approved', confirm: true } : { status: 'approved' }); },
    /* title and channel from YouTube or Vimeo, looked up by the server: {found, title, author} */
    async videoInfo(url) { return api('GET', '/api/video-info?url=' + encodeURIComponent(url)); },
    /* asks YouTube or Vimeo who uploaded the video, saves that channel; returns {title, author} as the site gave them */
    async check(l) {
      const r = await api('POST', '/api/links/' + encodeURIComponent(l.id) + '/check');
      put(normLink(r.link)); push();
      return r.found || {};
    },
    async reject(l) { return this.updateLink(l, { status: 'rejected' }); },
    async click(l) {
      const r = await api('POST', '/api/links/' + encodeURIComponent(l.id) + '/click');
      const x = st.links.find(y => y.id === l.id);
      if (x && r && Number.isFinite(+r.clicks)) { x.clicks = +r.clicks; push(); }
      return r && +r.clicks;
    },
    async addCollection(f) { const c = normCol(await api('POST', '/api/collections', f)); st.collections.push(c); push(); return c; },
    async updateCollection(id, patch) {
      const c = normCol(await api('PATCH', '/api/collections/' + encodeURIComponent(id), patch));
      st.collections = st.collections.map(x => x.id === id ? c : x); push();
    },
    async deleteCollection(id) { await api('DELETE', '/api/collections/' + encodeURIComponent(id)); st.collections = st.collections.filter(x => x.id !== id); push(); },
    async saveSettings(s) { st.settings = normSettings(await api('PUT', '/api/settings', s)); push(); }
  };
  return store;
}

function DbStore(db) {
  const c = { links: new Map(), subs: new Map(), cols: new Map(), stats: new Map(), settings: null };
  let emit = () => {}, fail = () => {}, ready = false;
  const chains = new Map();
  // one write at a time per document
  const serial = (path, fn) => {
    const p = (chains.get(path) || Promise.resolve()).catch(() => {}).then(fn);
    chains.set(path, p);
    return p;
  };
  const push = () => {
    const links = [];
    for (const [id, d] of c.links) links.push(normLink({ ...d, clicks: c.stats.get(id) || 0 }, id));
    for (const [id, d] of c.subs) {
      const l = normLink({ ...d, clicks: 0, featured: false }, id);
      l.status = d.status === 'rejected' ? 'rejected' : 'pending';
      l.sub = true;
      links.push(l);
    }
    const collections = [...c.cols].map(([id, d]) => normCol(d, id));
    emit({ settings: normSettings(c.settings), collections, links }, { ready });
  };
  const watch = (ref, next, onErr) => {
    try { return ref.onSnapshot(next, onErr); } catch (e) { onErr(e); }
  };
  const docsToMap = snap => new Map(arr(snap && snap.docs).map(d => [d.id, { ...d.data() }]));
  const linkData = f => {
    const o = linkFields(normLink(f));
    return o;
  };
  return {
    kind: 'db', canEmbed: false,
    async start(e, f) {
      emit = e; fail = f;
      watch(db.collection('links'), snap => {
        c.links = docsToMap(snap);
        // An empty answer from cache does not mean nothing is stored: keep waiting.
        if (!(c.links.size === 0 && snap.metadata && snap.metadata.fromCache)) ready = true;
        push();
      }, err => fail(err));
      watch(db.collection('collections'), snap => { c.cols = docsToMap(snap); push(); }, () => {});
      watch(db.doc('meta/settings'), snap => { c.settings = snap && snap.exists ? { ...snap.data() } : null; push(); }, () => {});
      watch(db.collection('stats'), snap => {
        c.stats = new Map(arr(snap && snap.docs).map(d => [d.id, Math.max(0, parseInt(d.data().clicks, 10) || 0)]));
        push();
      }, () => {});
      watch(db.collection('submissions'), snap => { c.subs = docsToMap(snap); push(); }, () => {});
    },
    async addLink(f, pending) {
      const id = uid('l');
      const data = { ...linkData(f), status: pending ? 'pending' : 'approved', featured: pending ? false : !!f.featured, createdAt: nowIso() };
      const path = (pending ? 'submissions/' : 'links/') + id;
      await serial(path, () => db.doc(path).set(data));
      return normLink(data, id);
    },
    async updateLink(l, patch) {
      const p = normPatch(patch);
      if (!Object.keys(p).length) return;
      const path = (l.sub ? 'submissions/' : 'links/') + l.id;
      await serial(path, () => db.doc(path).update(p));
    },
    async deleteLink(l) {
      const path = (l.sub ? 'submissions/' : 'links/') + l.id;
      await serial(path, () => db.doc(path).delete());
      if (!l.sub && c.stats.has(l.id)) serial('stats/' + l.id, () => db.doc('stats/' + l.id).delete()).catch(() => {});
    },
    async approve(l) {
      if (!l.sub) return this.updateLink(l, { status: 'approved' });
      const data = { ...linkFields(l), featured: false, status: 'approved', createdAt: l.createdAt || nowIso() };
      await serial('links/' + l.id, () => db.doc('links/' + l.id).set(data));
      await serial('submissions/' + l.id, () => db.doc('submissions/' + l.id).delete());
    },
    async reject(l) {
      const path = (l.sub ? 'submissions/' : 'links/') + l.id;
      await serial(path, () => db.doc(path).update({ status: 'rejected' }));
    },
    async click(l) {
      const path = 'stats/' + l.id;
      return serial(path, async () => {
        const ref = db.doc(path);
        const snap = await ref.get();
        const cur = snap && snap.exists ? Math.max(0, parseInt(snap.data().clicks, 10) || 0) : 0;
        await ref.set({ clicks: cur + 1 });
        return cur + 1;
      });
    },
    async addCollection(f) {
      const id = uid('c');
      const data = { name: String(f.name || ''), description: String(f.description || ''), order: +f.order || 0 };
      await serial('collections/' + id, () => db.doc('collections/' + id).set(data));
      return normCol(data, id);
    },
    async updateCollection(id, patch) { await serial('collections/' + id, () => db.doc('collections/' + id).update({ ...patch })); },
    async deleteCollection(id) { await serial('collections/' + id, () => db.doc('collections/' + id).delete()); },
    async saveSettings(s) {
      const n = normSettings(s);
      await serial('meta/settings', () => db.doc('meta/settings').set({ siteName: n.siteName, tagline: n.tagline, accent: n.accent, skin: n.skin }));
    }
  };
}

async function probeRest() {
  if (!/^https?:$/.test(location.protocol)) return false;
  const ac = new AbortController();
  const t = setTimeout(() => ac.abort(), 2000);
  try {
    const r = await fetch('/api/health', { signal: ac.signal, headers: { Accept: 'application/json' }, cache: 'no-store' });
    if (r.status !== 200) return false;
    const j = await r.json().catch(() => null);
    return !!j && typeof j === 'object';
  } catch { return false; } finally { clearTimeout(t); }
}
async function pickStore() {
  if (window.claude && window.claude.use) {
    try { const db = await window.claude.use('db'); if (db) return DbStore(db); } catch { /* unavailable */ }
    return MemoryStore(window.__LI_SEED);
  }
  if (!window.__LI_SEED && await probeRest()) return RestStore();
  return MemoryStore(window.__LI_SEED);
}

/* ---------- state ---------- */
let store = null;
let data = { settings: normSettings(), collections: [], links: [] };
const ui = { q: '', tag: '', col: '', sort: 'new', edit: false, loading: true, slow: false, error: '', panel: null, detailId: null };
const hidden = new Set();          // links being deleted (undo window) or just deleted
const pendingDel = new Map();      // id -> {timer, link}
const badThumbs = new Set();       // video ids whose thumbnail failed
let loadTimer = 0, frame = 0, featSig = '', lastOpener = null;

const visible = l => !hidden.has(l.id);
const approved = () => data.links.filter(l => l.status === 'approved' && visible(l));
const pending = () => data.links.filter(l => l.status === 'pending' && visible(l));
const cols = () => data.collections.slice().sort((a, b) => a.order - b.order || a.name.localeCompare(b.name));
const colName = id => (data.collections.find(c => c.id === id) || {}).name || '';
const byId = id => data.links.find(l => l.id === id);
const filtering = () => !!(ui.q.trim() || ui.tag || ui.col);

function topTags(list, n) {
  const m = new Map();
  for (const l of list) for (const t of l.tags) m.set(t, (m.get(t) || 0) + 1);
  return [...m].sort((a, b) => b[1] - a[1] || a[0].localeCompare(b[0])).slice(0, n);
}
function hay(l) { return [l.title, l.author, l.description, l.series, l.note, l.tags.join(' '), colName(l.collection), hostOf(l.url)].join(' ').toLowerCase(); }
function filtered() {
  const words = ui.q.toLowerCase().split(/\s+/).filter(Boolean);
  const list = approved().filter(l =>
    (!ui.col || l.collection === ui.col) &&
    (!ui.tag || l.tags.includes(ui.tag)) &&
    (!words.length || words.every(w => hay(l).includes(w))));
  const t = l => Date.parse(l.createdAt) || 0;
  if (ui.sort === 'order') {
    // series grouped A–Z, each in watch order; videos outside a series follow, newest first
    const key = l => l.series.toLowerCase();
    return list.sort((a, b) => (!a.series - !b.series) || key(a).localeCompare(key(b)) ||
      ((a.watchOrder || 9999) - (b.watchOrder || 9999)) || t(b) - t(a));
  }
  return list.sort(ui.sort === 'popular' ? (a, b) => b.clicks - a.clicks || t(b) - t(a) : (a, b) => t(b) - t(a) || b.clicks - a.clicks);
}
function errText(e) {
  if (e && e.status === 401 && store && store.kind === 'rest') {
    store.owner = false;
    return 'Your owner sign-in has ended. Turn Edit mode off and on to sign in again.';
  }
  if (e && e.status === 403 && store && store.kind === 'rest' && e.message) return e.message;
  const s = String((e && (e.code || '')) + ' ' + (e && e.message || ''));
  if ((e && (e.status === 401 || e.status === 403)) || /permission|denied|forbidden|unauthori[sz]ed|read-?only/i.test(s)) return 'You do not have permission to change this index.';
  const m = (e && e.message) || 'Unknown error.';
  return 'Could not save. ' + (m.length > 140 ? m.slice(0, 140) + '…' : m);
}

/* ---------- pieces of markup (all values escaped) ---------- */
const ICON = {
  close: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M6 6l12 12M18 6 6 18"/></svg>',
  play: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M8 5.5v13l10.5-6.5z"/></svg>',
  out: '<svg viewBox="0 0 24 24" aria-hidden="true"><path d="M14 4h6v6M20 4l-9 9M18 14v5a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V7a1 1 0 0 1 1-1h5"/></svg>'
};
const closeBtn = '<button class="btn icon x" type="button" data-close aria-label="Close">' + ICON.close + '</button>';

function cover(l, opts = {}) {
  const h = hash(l.title || l.url || '?');
  const p = h % PALETTES, v = Math.floor(h / PALETTES) % 3;
  const showImg = store && store.kind !== 'db' && l.provider === 'youtube' && YT_ID.test(l.videoId) && !badThumbs.has(l.videoId);
  const img = showImg ? `<img src="https://i.ytimg.com/vi/${esc(l.videoId)}/hqdefault.jpg" alt="" loading="${opts.eager ? 'eager' : 'lazy'}" decoding="async" data-vid="${esc(l.videoId)}">` : '';
  return `<div class="cover p${p} v${v}" aria-hidden="true"><span class="bands"></span><span class="ini">${esc(initials(l.title))}</span><span class="play">${ICON.play}</span>${img}</div>`;
}
function card(l) {
  const by = l.author || hostOf(l.url);
  const place = partLabel(l);
  const ops = ui.edit ? `<div class="ops">
      <button class="btn sm" type="button" data-act="edit" data-id="${esc(l.id)}" data-key="ed:${esc(l.id)}">Edit</button>
      <button class="btn sm" type="button" data-act="feature" data-id="${esc(l.id)}" data-key="ft:${esc(l.id)}" aria-pressed="${l.featured}">${l.featured ? 'Featured' : 'Feature'}</button>
      <button class="btn sm danger" type="button" data-act="delete" data-id="${esc(l.id)}" data-key="dl:${esc(l.id)}">Delete</button>
    </div>` : '';
  return `<article class="card">
    ${cover(l)}
    <div class="body">
      <h3><button class="open" type="button" data-open="${esc(l.id)}" data-key="op:${esc(l.id)}">${esc(l.title)}</button></h3>
      ${by ? `<p class="by">${esc(by)}</p>` : ''}
      ${place || l.seriesStatus ? `<p class="cur">${place ? `<span>${esc(place)}</span>` : ''}${l.seriesStatus ? `<span class="st ${esc(l.seriesStatus)}">${esc(SERIES_STATUS[l.seriesStatus])}</span>` : ''}</p>` : ''}
      ${ui.edit && !curated(l) ? '<p class="todo">Needs curation</p>' : ''}
      ${l.tags.length ? `<ul class="tl" aria-label="Tags">${l.tags.slice(0, 4).map(t => `<li>${esc(t)}</li>`).join('')}</ul>` : ''}
      <p class="meta"><span>${plural(l.clicks, 'click', 'clicks')}</span>${colName(l.collection) ? `<span>${esc(colName(l.collection))}</span>` : ''}</p>
      ${ops}
    </div>
  </article>`;
}
function partLabel(l) {
  if (l.series && l.watchOrder) return `${l.series} · Part ${l.watchOrder}`;
  if (l.series) return l.series;
  return l.watchOrder ? `Part ${l.watchOrder}` : '';
}
function fcard(l) {
  return `<li class="fcard">
    ${cover(l, { eager: true })}
    <div class="body">
      <h3><button class="open" type="button" data-open="${esc(l.id)}" data-key="fo:${esc(l.id)}">${esc(l.title)}</button></h3>
      <p class="by">${esc(l.author || hostOf(l.url))}</p>
    </div>
  </li>`;
}
function ghost() { return '<div class="card ghost" aria-hidden="true"><div class="cover"></div><div class="body"><span></span><span></span></div></div>'; }
function emptyView() {
  const spines = ['p1', 'p6', 'p9', 'p5', 'p0', 'p3'].map(p => `<span class="spine ${p}"></span>`).join('');
  return `<div class="empty">
    <div class="shelf" aria-hidden="true">${spines}</div>
    <div class="copy">
      <h2>This shelf is empty</h2>
      <p>Add a video link and it lands here as a cover card. Sort links into collections, tag them, and feature the best ones at the top.</p>
      <button class="btn primary big" type="button" data-act="first" data-key="first">Add your first link</button>
    </div>
  </div>`;
}

/* ---------- render ---------- */
function schedule() { if (!frame) frame = requestAnimationFrame(() => { frame = 0; render(); }); }
function render() {
  const key = document.activeElement && document.activeElement.dataset && document.activeElement.dataset.key;
  applySettings();
  renderHeader();
  renderOwner();
  renderFeatured();
  renderFilters();
  renderGrid();
  refreshPanel();
  if (key) {
    const el = document.querySelector(`[data-key="${CSS.escape(key)}"]`);
    if (el && el !== document.activeElement) el.focus({ preventScroll: true });
  }
}
function applySettings() {
  const s = data.settings;
  $('#site-name').textContent = s.siteName;
  const tg = $('#tagline');
  tg.textContent = s.tagline;
  tg.hidden = !s.tagline;
  if (document.title !== s.siteName) document.title = s.siteName;
  // the server already put the saved skin on <html>; keep it until the real settings are here
  const root = document.documentElement;
  if (!root.dataset.skin || !(ui.loading || ui.error)) root.dataset.skin = s.skin;
  const r = root.style;
  if (s.accent) { r.setProperty('--accent', s.accent); r.setProperty('--on-accent', onColor(s.accent)); }
  else { r.removeProperty('--accent'); r.removeProperty('--on-accent'); }
}
function onColor(hex) {
  const lin = v => { v /= 255; return v <= 0.03928 ? v / 12.92 : Math.pow((v + 0.055) / 1.055, 2.4); };
  const n = parseInt(hex.slice(1), 16);
  const L = 0.2126 * lin(n >> 16 & 255) + 0.7152 * lin(n >> 8 & 255) + 0.0722 * lin(n & 255);
  return (1.05 / (L + 0.05)) >= ((L + 0.05) / 0.05) ? '#ffffff' : '#16110a';
}
function renderHeader() {
  $('#suggest').textContent = ui.edit ? 'Add a link' : 'Suggest a link';
  $('#edit-toggle').setAttribute('aria-pressed', String(ui.edit));
  document.body.classList.toggle('editing', ui.edit);
  const n = approved().length, c = data.collections.length;
  $('#foot-note').textContent = ui.loading || ui.error || !n ? '' : `${data.settings.siteName}: ${plural(n, 'video', 'videos')} in ${plural(c, 'collection', 'collections')}.`;
  // the guides, Support and Privacy pages are the Spring Boot backend's
  const s = data.settings, rest = !store || store.kind === 'rest';
  $('#guides-link').hidden = $('#privacy-link').hidden = !rest;
  $('#support-link').hidden = !rest || !(s.tipBtc || s.tipEth || s.tipLtc);
  $('.foot').hidden = !rest && !$('#foot-note').textContent;
}
function renderOwner() {
  const o = $('#owner');
  o.hidden = !ui.edit;
  if (!ui.edit) { o.innerHTML = ''; return; }
  const n = pending().length;
  const signedIn = store && store.kind === 'rest' && store.owner;
  o.innerHTML = `<p>Edit mode is on. Changes save to this index.</p>
    <div class="otools">
      <button class="btn${n ? ' hot' : ''}" type="button" data-panel="pending" data-key="pn-pending">Pending (${num(n)})</button>
      <button class="btn" type="button" data-panel="collections" data-key="pn-cols">Collections</button>
      <button class="btn" type="button" data-panel="stats" data-key="pn-stats">Stats</button>
      <button class="btn" type="button" data-panel="settings" data-key="pn-settings">Settings</button>
      <button class="btn" type="button" data-panel="io" data-key="pn-io">Import and export</button>
      ${signedIn ? '<button class="btn" type="button" data-act="sign-out" data-key="sign-out">Sign out</button>' : ''}
    </div>`;
}
function renderFeatured() {
  const sec = $('#featured');
  const list = ui.loading || ui.error ? [] : approved().filter(l => l.featured).sort((a, b) => (Date.parse(b.createdAt) || 0) - (Date.parse(a.createdAt) || 0));
  sec.hidden = !list.length || filtering();
  const sig = list.map(l => [l.id, l.title, l.author, l.videoId, badThumbs.has(l.videoId)].join('|')).join('~') + (store ? store.kind : '');
  if (sig !== featSig) {
    featSig = sig;
    $('#strip').innerHTML = list.map(fcard).join('');
    updateNav();
  }
}
function renderFilters() {
  const all = approved();
  $('#filters').hidden = ui.loading || !!ui.error || !all.length;
  if (!all.length) return;
  const counts = new Map();
  for (const l of all) counts.set(l.collection, (counts.get(l.collection) || 0) + 1);
  const cs = cols().filter(c => counts.get(c.id) || ui.col === c.id);
  const chip = (id, label, n) => `<button class="chip" type="button" data-col="${esc(id)}" data-key="cc:${esc(id)}" aria-pressed="${ui.col === id}">${esc(label)}<span>${num(n)}</span></button>`;
  $('#cols').innerHTML = cs.length ? chip('', 'All', all.length) + cs.map(c => chip(c.id, c.name, counts.get(c.id) || 0)).join('') : '';
  $('#cols').hidden = !cs.length;
  const tags = topTags(ui.col ? all.filter(l => l.collection === ui.col) : all, 8);
  if (ui.tag && !tags.some(t => t[0] === ui.tag)) tags.push([ui.tag, all.filter(l => l.tags.includes(ui.tag)).length]);
  $('#tags').innerHTML = tags.map(([t]) => `<button class="chip tag" type="button" data-tag="${esc(t)}" data-key="tg:${esc(t)}" aria-pressed="${ui.tag === t}">#${esc(t)}</button>`).join('');
  $('#tags').hidden = !tags.length;
  $$('[data-sort]').forEach(b => b.setAttribute('aria-pressed', String(b.dataset.sort === ui.sort)));
}
function renderGrid() {
  const grid = $('#grid'), state = $('#state'), count = $('#count');
  grid.removeAttribute('aria-busy');
  if (ui.error) {
    grid.innerHTML = '';
    state.innerHTML = `<div class="notice" role="alert"><h2>The index did not load</h2><p>${esc(ui.error)}</p></div>`;
    return;
  }
  if (ui.loading) {
    grid.setAttribute('aria-busy', 'true');
    if (!grid.querySelector('.ghost')) grid.innerHTML = Array.from({ length: 8 }, ghost).join('');
    state.innerHTML = `<p class="loading" role="status">${ui.slow ? 'This is taking longer than usual. The index will appear here as soon as it arrives.' : 'Loading the index…'}</p>`;
    return;
  }
  const all = approved();
  if (!all.length) { grid.innerHTML = ''; count.textContent = ''; state.innerHTML = emptyView(); return; }
  const list = filtered();
  count.textContent = plural(list.length, 'video', 'videos') + (filtering() ? ' found' : '');
  grid.innerHTML = list.map(card).join('');
  if (list.length) { state.innerHTML = ''; return; }
  const what = ui.q.trim() ? `“${esc(ui.q.trim())}”` : 'these filters';
  state.innerHTML = `<div class="none"><p>No videos match ${what}.</p><button class="btn" type="button" data-act="clear" data-key="clear">Clear search and filters</button></div>`;
}

/* ---------- featured strip ---------- */
function stripStep(dir) {
  const s = $('#strip');
  const first = s.querySelector('li');
  const w = first ? first.getBoundingClientRect().width + 16 : s.clientWidth * 0.8;
  s.scrollBy({ left: dir * w, behavior: reduced() ? 'auto' : 'smooth' });
}
function updateNav() {
  const s = $('#strip');
  const max = s.scrollWidth - s.clientWidth;
  $('#prev').disabled = s.scrollLeft <= 2;
  $('#next').disabled = s.scrollLeft >= max - 2;
  $('#featured .nav').hidden = max <= 2;
}

/* ---------- dialogs ---------- */
function openDialog(html, panel, wide) {
  const d = $('#dlg');
  if (!d.open) lastOpener = document.activeElement;
  ui.panel = panel || null;
  d.classList.toggle('wide', !!wide);
  d.innerHTML = `<div class="in">${html}</div>`;
  if (!d.open) d.showModal();
  const f = d.querySelector('[autofocus]');
  if (f) f.focus();
}
function closeDialog() { const d = $('#dlg'); if (d.open) d.close(); }
function ask(title, body, okLabel) {
  return new Promise(resolve => {
    const d = $('#ask');
    d.returnValue = '';
    d.innerHTML = `<form method="dialog" class="in">
      <h2 id="ask-title">${esc(title)}</h2>
      ${body ? `<p>${esc(body)}</p>` : ''}
      <div class="acts"><button class="btn danger" value="ok">${esc(okLabel)}</button><button class="btn" value="no" autofocus>Cancel</button></div>
    </form>`;
    d.addEventListener('close', () => resolve(d.returnValue === 'ok'), { once: true });
    d.showModal();
  });
}
/* a flagged link goes live only after the owner says it comes from the creator's own channel */
const OWN_CHANNEL_ONLY = 'Approve it only if it comes from the creator\'s or rights holder\'s own channel.';
function askToConfirm(text) { return ask('Is this from the creator\'s own channel?', text, 'Approve anyway'); }
let toastTimer = 0, toastUndo = null;
function toast(text, undo) {
  const t = $('#toast');
  t.innerHTML = `<span>${esc(text)}</span>${undo ? '<button class="btn sm" type="button" data-act="undo" data-key="undo">Undo</button>' : ''}`;
  t.classList.add('on');
  toastUndo = undo || null;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { t.classList.remove('on'); toastUndo = null; setTimeout(() => { if (!t.classList.contains('on')) t.innerHTML = ''; }, 300); }, undo ? 6000 : 3500);
}
function setMsg(id, text, ok) { const m = document.getElementById(id); if (m) { m.textContent = text; m.classList.toggle('ok', !!ok); } }

/* detail */
function detailView(l) {
  const site = l.provider === 'youtube' ? 'YouTube' : l.provider === 'vimeo' ? 'Vimeo' : (hostOf(l.url) || 'the site');
  const href = safeUrl(l.url);
  const guide = store.guides && l.series ? store.guides.get(l.series.toLowerCase()) : '';
  const canPlay = store.canEmbed && ((l.provider === 'youtube' && YT_ID.test(l.videoId)) || (l.provider === 'vimeo' && /^\d+$/.test(l.videoId)));
  const facts = [
    colName(l.collection) ? ['Collection', esc(colName(l.collection))] : null,
    l.series ? ['Series', esc(l.series)] : null,
    l.watchOrder ? ['Watch order', 'Part ' + num(l.watchOrder)] : null,
    l.seriesStatus ? ['Series status', esc(SERIES_STATUS[l.seriesStatus])] : null,
    ['Clicks', `<span id="d-clicks">${num(l.clicks)}</span>`],
    l.createdAt && fmtDate(l.createdAt) ? ['Added', esc(fmtDate(l.createdAt))] : null
  ].filter(Boolean);
  return `<div class="dhead"><h2 id="dlg-title">${esc(l.title)}</h2>${closeBtn}</div>
    <div class="media" id="media">${cover(l, { eager: true })}${canPlay ? `<button class="btn primary playbtn" type="button" data-act="play" data-id="${esc(l.id)}">${ICON.play}Play here</button>` : ''}</div>
    ${l.author ? `<p class="by">${esc(l.author)}</p>` : ''}
    ${l.description ? `<p class="desc">${esc(l.description)}</p>` : ''}
    ${l.note ? `<div class="cnote"><h3>Curator's note</h3><p>${esc(l.note)}</p></div>` : ''}
    <dl class="facts">${facts.map(([k, v]) => `<div><dt>${k}</dt><dd>${v}</dd></div>`).join('')}</dl>
    ${l.tags.length ? `<div class="chips small">${l.tags.map(t => `<button class="chip tag" type="button" data-tag="${esc(t)}" data-from="detail">#${esc(t)}</button>`).join('')}</div>` : ''}
    <div class="acts">
      ${href ? `<a class="btn primary" id="watch" href="${esc(href)}" target="_blank" rel="noopener" data-watch="${esc(l.id)}">Watch on ${esc(site)}${ICON.out}</a>` : '<p class="msg">This link cannot be opened because it does not use https.</p>'}
      <button class="btn" type="button" data-act="copy" data-id="${esc(l.id)}">Copy link</button>
      ${guide ? `<a class="btn" href="${esc(guide)}">Series guide</a>` : ''}
    </div>
    <p class="msg" id="d-msg" role="status"></p>
    <label class="sr" for="d-url">Video address</label>
    <input class="url" id="d-url" type="text" readonly value="${esc(l.url)}">`;
}
function openDetail(id) {
  const l = byId(id);
  if (!l) return;
  ui.detailId = id;
  openDialog(detailView(l), 'detail', true);
}
function playHere(l) {
  const src = l.provider === 'youtube'
    ? `https://www.youtube-nocookie.com/embed/${encodeURIComponent(l.videoId)}?autoplay=1&rel=0`
    : `https://player.vimeo.com/video/${encodeURIComponent(l.videoId)}?autoplay=1`;
  const m = $('#media');
  if (!m) return;
  m.innerHTML = `<iframe src="${esc(src)}" title="${esc(l.title)}" allow="autoplay; encrypted-media; picture-in-picture; fullscreen" allowfullscreen referrerpolicy="strict-origin-when-cross-origin"></iframe>`;
}
function recordClick(id) {
  const l = byId(id);
  if (!l) return;
  Promise.resolve().then(() => store.click(l)).then(n => {
    const el = $('#d-clicks');
    if (el && ui.detailId === id && Number.isFinite(n)) el.textContent = num(n);
  }).catch(() => { /* a refused count never blocks the visit */ });
}

/* add / edit form */
function formView(l) {
  const editing = !!l;
  const v = l || { url: '', title: '', author: '', description: '', tags: [], collection: '', featured: false, series: '', watchOrder: 0, seriesStatus: '', note: '' };
  const ss = Object.entries(SERIES_STATUS);
  const title = editing ? 'Edit link' : ui.edit ? 'Add a link' : 'Suggest a link';
  const submit = editing ? 'Save changes' : ui.edit ? 'Add link' : 'Send suggestion';
  const cs = cols();
  const colField = ui.edit
    ? `<input id="f-col" type="text" list="f-cols" autocomplete="off" value="${esc(colName(v.collection))}" placeholder="Pick one or type a new name">
       <datalist id="f-cols">${cs.map(c => `<option value="${esc(c.name)}"></option>`).join('')}</datalist>`
    : `<select id="f-col"><option value="">No collection</option>${cs.map(c => `<option value="${esc(c.id)}"${c.id === v.collection ? ' selected' : ''}>${esc(c.name)}</option>`).join('')}</select>`;
  return `<form id="lf" class="form" novalidate data-id="${esc(editing ? l.id : '')}">
    <div class="dhead"><h2 id="dlg-title">${title}</h2>${closeBtn}</div>
    ${!editing && !ui.edit ? '<p class="lead">Suggestions show up on the shelf after the owner approves them.</p>' : ''}
    <div class="field"><label for="f-url">Video address</label>
      <input id="f-url" type="url" inputmode="url" autocomplete="off" required value="${esc(v.url)}" placeholder="https://www.youtube.com/watch?v=…" autofocus>
      <p class="note" id="f-url-note"></p></div>
    <div class="field"><label for="f-title">Title</label><input id="f-title" type="text" required maxlength="200" value="${esc(v.title)}"></div>
    <div class="field"><label for="f-author">Channel or author</label><input id="f-author" type="text" maxlength="120" value="${esc(v.author)}"></div>
    <div class="field"><label for="f-desc">Description</label><textarea id="f-desc" rows="3" maxlength="2000">${esc(v.description)}</textarea></div>
    <div class="field"><label for="f-tags">Tags</label><input id="f-tags" type="text" autocomplete="off" value="${esc(v.tags.join(', '))}" placeholder="for example: woodworking, hand tools">
      <p class="note">Separate tags with commas.</p></div>
    <div class="field"><label for="f-col">Collection</label>${colField}</div>
    ${ui.edit ? `<fieldset class="curate"><legend>Curation</legend>
      <p class="note">Ad-supported pages need original content. Give every link its place in the series, the series status and a short note in your own words.</p>
      <div class="two">
        <div class="field"><label for="f-series">Series</label><input id="f-series" type="text" maxlength="80" value="${esc(v.series)}" placeholder="for example: LOCAL58"></div>
        <div class="field"><label for="f-order">Watch order</label><input id="f-order" type="number" inputmode="numeric" min="1" max="9999" step="1" value="${v.watchOrder || ''}" placeholder="Part number"></div>
      </div>
      <div class="field"><label for="f-status">Series status</label><select id="f-status"><option value="">Not set</option>${ss.map(([k, n]) => `<option value="${k}"${k === v.seriesStatus ? ' selected' : ''}>${n}</option>`).join('')}</select></div>
      <div class="field"><label for="f-note">Curator's note</label><textarea id="f-note" rows="3" maxlength="${NOTE_MAX}" placeholder="Where to start, what to watch first, why it's worth it">${esc(v.note)}</textarea>
        <p class="note"><span id="f-note-n">${v.note.length}</span> of ${NOTE_MAX} characters.</p></div>
    </fieldset>` : ''}
    ${ui.edit ? `<label class="check" for="f-feat"><input id="f-feat" type="checkbox"${v.featured ? ' checked' : ''}><span>Feature this link at the top</span></label>` : ''}
    <p class="msg err" id="f-msg" role="alert"></p>
    <div class="acts"><button class="btn primary" type="submit" id="f-submit">${submit}</button><button class="btn" type="button" data-close>Cancel</button></div>
  </form>`;
}
function openForm(l) { openDialog(formView(l), 'form'); urlNote(); }

/* owner sign-in: only on the Spring Boot backend, where visitors and the owner share one page */
const needsSignIn = () => !!store && store.kind === 'rest' && !store.owner;
let afterSignIn = null;
function signInView() {
  return `<form id="auth" class="form" novalidate>
    <div class="dhead"><h2 id="dlg-title">Owner sign-in</h2>${closeBtn}</div>
    <p class="lead">Sign in to add, approve, edit and delete links. Visitors can only suggest links.</p>
    <div class="field"><label for="a-user">Username</label><input id="a-user" type="text" autocomplete="username" autocapitalize="off" spellcheck="false" required autofocus></div>
    <div class="field"><label for="a-pass">Password</label><input id="a-pass" type="password" autocomplete="current-password" required></div>
    <p class="msg err" id="a-msg" role="alert"></p>
    <div class="acts"><button class="btn primary" type="submit" id="a-submit">Sign in</button><button class="btn" type="button" data-close>Cancel</button></div>
  </form>`;
}
function openSignIn(then) { afterSignIn = then || null; openDialog(signInView(), 'sign-in'); }
async function submitSignIn() {
  const user = $('#a-user').value.trim(), pass = $('#a-pass').value;
  setMsg('a-msg', '');
  if (!user || !pass) { setMsg('a-msg', 'Enter the username and password.'); (user ? $('#a-pass') : $('#a-user')).focus(); return; }
  const btn = $('#a-submit');
  btn.disabled = true;
  try {
    await store.signIn(user, pass);
    const then = afterSignIn;
    afterSignIn = null;
    closeDialog();
    ui.edit = true;
    render();
    toast('Signed in. Edit mode is on.');
    if (then) then();
  } catch (e) {
    setMsg('a-msg', e.status === 401 ? 'Wrong username or password.' : e.status === 429 ? e.message : errText(e));
    const p = $('#a-pass');
    if (p) { p.value = ''; p.focus(); }
  } finally { if (btn.isConnected) btn.disabled = false; }
}
async function signOut() {
  ui.edit = false;
  try { await store.signOut(); toast('Signed out.'); }
  catch (e) { toast('Signed out here. The server answered: ' + (e && e.message || 'no answer') + '.'); }
  render();
}
function urlNote() {
  const i = $('#f-url'), n = $('#f-url-note');
  if (!i || !n) return;
  const v = i.value.trim();
  if (!v) { n.textContent = ''; n.className = 'note'; return; }
  const p = parseVideo(v);
  if (p.error) { n.textContent = p.error; n.className = 'note bad'; return; }
  n.className = 'note good';
  n.textContent = p.provider === 'youtube' ? 'YouTube video found.' : p.provider === 'vimeo' ? 'Vimeo video found.' : `Link to ${hostOf(p.url)}.`;
}
/* On the Spring Boot backend, a pasted YouTube or Vimeo address fills in the title and channel. */
let infoTimer = 0, infoSeq = 0;
function lookupVideo() {
  clearTimeout(infoTimer);
  const seq = ++infoSeq;
  if (!store || store.kind !== 'rest' || !store.videoInfo) return;
  const p = parseVideo(($('#f-url') || {}).value);
  if (p.error || p.provider === 'other') return;
  infoTimer = setTimeout(async () => {
    let r = null;
    try { r = await store.videoInfo(p.url); } catch { return; /* the form still works by hand */ }
    if (seq !== infoSeq || !r || !r.found) return;
    const t = $('#f-title'), a = $('#f-author'), n = $('#f-url-note');
    const filled = [];
    if (t && !t.value.trim()) { t.value = r.title || ''; filled.push('title'); }
    if (a && !a.value.trim() && r.author) { a.value = r.author; filled.push('channel'); }
    if (n) {
      n.className = 'note good';
      n.textContent = `${p.provider === 'youtube' ? 'YouTube' : 'Vimeo'}: “${r.title}”${r.author ? ' by ' + r.author : ''}.` + (filled.length ? ` Filled in the ${filled.join(' and ')}.` : '');
    }
  }, 350);
}
async function submitForm(form) {
  const btn = $('#f-submit');
  setMsg('f-msg', '');
  const id = form.dataset.id;
  const cur = id ? byId(id) : null;
  const p = parseVideo($('#f-url').value);
  if (p.error) { setMsg('f-msg', p.error); $('#f-url').focus(); return; }
  const title = $('#f-title').value.trim();
  if (!title) { setMsg('f-msg', 'Give the video a title.'); $('#f-title').focus(); return; }
  const ord = ui.edit ? $('#f-order').value.trim() : '';
  if (ord && !normOrder(ord)) { setMsg('f-msg', 'Watch order must be a whole number from 1 to 9999.'); $('#f-order').focus(); return; }
  const key = linkKey(p);
  const dupe = data.links.find(l => l.id !== id && l.status !== 'rejected' && visible(l) && linkKey(l) === key);
  if (dupe) { setMsg('f-msg', dupe.status === 'pending' ? 'This video is already waiting for approval.' : `This video is already on the shelf as “${dupe.title}”.`); return; }
  btn.disabled = true;
  try {
    let collection = '';
    const raw = $('#f-col').value.trim();
    if (ui.edit) {
      if (raw) {
        const ex = data.collections.find(c => c.name.trim().toLowerCase() === raw.toLowerCase());
        collection = ex ? ex.id : (await store.addCollection({ name: raw, description: '', order: nextOrder() })).id;
      }
    } else collection = data.collections.some(c => c.id === raw) ? raw : '';
    const fields = {
      url: p.url, provider: p.provider, videoId: p.videoId, title,
      author: $('#f-author').value.trim(), description: $('#f-desc').value.trim(),
      tags: normTags($('#f-tags').value), collection,
      featured: ui.edit ? $('#f-feat').checked : (cur ? cur.featured : false),
      series: ui.edit ? $('#f-series').value.trim() : (cur ? cur.series : ''),
      watchOrder: ui.edit ? normOrder($('#f-order').value) : (cur ? cur.watchOrder : 0),
      seriesStatus: ui.edit ? $('#f-status').value : (cur ? cur.seriesStatus : ''),
      note: ui.edit ? $('#f-note').value.trim() : (cur ? cur.note : '')
    };
    if (cur) {
      const patch = diff(linkFields(cur), fields);
      if (Object.keys(patch).length) await store.updateLink(cur, patch);
      closeDialog();
      toast(Object.keys(patch).length ? 'Changes saved.' : 'No changes to save.');
    } else {
      try { await store.addLink(fields, !ui.edit); }
      catch (err) {
        if (err.code !== 'needs_confirmation' || !await askToConfirm(err.message)) throw err;
        await store.addLink(fields, !ui.edit, true);
      }
      closeDialog();
      toast(ui.edit ? 'Link added.' : 'Suggestion sent. It appears once the owner approves it.');
    }
  } catch (e) {
    setMsg('f-msg', errText(e));
  } finally {
    if (btn.isConnected) btn.disabled = false;
  }
}
function nextOrder() { return data.collections.reduce((m, c) => Math.max(m, c.order), -1) + 1; }

/* owner panels */
function pendingView() {
  const list = pending().sort((a, b) => (Date.parse(a.createdAt) || 0) - (Date.parse(b.createdAt) || 0));
  return `<div class="dhead"><h2 id="dlg-title">Pending suggestions</h2>${closeBtn}</div>
    <p class="msg" id="p-msg" role="status"></p>
    ${list.length ? `<ul class="queue">${list.map(l => `<li>
      ${cover(l)}
      <div class="qb">
        <h3>${esc(l.title)}</h3>
        <p class="by">${esc([l.author, colName(l.collection)].filter(Boolean).join(', ') || hostOf(l.url))}</p>
        ${l.series ? `<p class="by">${esc(l.series)}${l.watchOrder ? ' · part ' + num(l.watchOrder) : ''}</p>` : ''}
        ${l.tags.length ? `<p class="by">${l.tags.map(t => '#' + esc(t)).join(' ')}</p>` : ''}
        ${l.note ? `<p class="qnote">${esc(l.note)}</p>` : ''}
        ${safeUrl(l.url) ? `<a class="src" href="${esc(safeUrl(l.url))}" target="_blank" rel="noopener noreferrer">${esc(l.url)}</a>` : `<p class="src">${esc(l.url)}</p>`}
        ${flagsOf(l).length ? `<ul class="flags" aria-label="Check before approving">${flagsOf(l).map(f => `<li>${esc(FLAGS[f])}</li>`).join('')}</ul>` : ''}
        <div class="acts"><button class="btn primary sm" type="button" data-act="approve" data-id="${esc(l.id)}" data-key="ap:${esc(l.id)}">Approve</button><button class="btn sm" type="button" data-act="reject" data-id="${esc(l.id)}" data-key="rj:${esc(l.id)}">Reject</button>${store.check && l.provider !== 'other' ? `<button class="btn sm" type="button" data-act="check" data-id="${esc(l.id)}" data-key="ck:${esc(l.id)}">Check channel</button>` : ''}</div>
      </div></li>`).join('')}</ul>` : '<p class="lead">No suggestions are waiting. New ones from visitors land here.</p>'}`;
}
function statsView() {
  const all = approved();
  const total = all.reduce((s, l) => s + l.clicks, 0);
  const top = all.slice().sort((a, b) => b.clicks - a.clicks).slice(0, 5).filter(l => l.clicks > 0);
  const max = top.length ? top[0].clicks : 1;
  return `<div class="dhead"><h2 id="dlg-title">Stats</h2>${closeBtn}</div>
    <div class="kpis">
      <div><b>${num(all.length)}</b><span>${all.length === 1 ? 'link' : 'links'} on the shelf</span></div>
      <div><b>${num(total)}</b><span>outbound ${total === 1 ? 'click' : 'clicks'}</span></div>
      <div><b>${num(pending().length)}</b><span>waiting for approval</span></div>
    </div>
    <h3 class="sub">Most clicked</h3>
    ${top.length ? `<ol class="bars">${top.map(l => `<li>
      <div class="bl"><span class="bt">${esc(l.title)}</span><span class="bn">${num(l.clicks)}</span></div>
      <div class="track"><span class="fill" data-w="${Math.max(2, Math.round(l.clicks / max * 100))}"></span></div>
    </li>`).join('')}</ol>` : '<p class="lead">No clicks yet. Counts rise when visitors follow a link out.</p>'}`;
}
function colsView() {
  const list = cols();
  const count = id => approved().filter(l => l.collection === id).length;
  return `<div class="dhead"><h2 id="dlg-title">Collections</h2>${closeBtn}</div>
    ${list.length ? `<ol class="colist">${list.map((c, i) => `<li data-cid="${esc(c.id)}">
      <div class="cf">
        <label for="cn-${esc(c.id)}">Name <span>${plural(count(c.id), 'link', 'links')}</span></label>
        <input id="cn-${esc(c.id)}" type="text" value="${esc(c.name)}" maxlength="60">
        <label class="sr" for="cd-${esc(c.id)}">Description of ${esc(c.name)}</label>
        <input id="cd-${esc(c.id)}" type="text" value="${esc(c.description)}" maxlength="200" placeholder="Description (optional)">
      </div>
      <div class="acts">
        <button class="btn sm" type="button" data-act="col-save" data-id="${esc(c.id)}" data-key="cs:${esc(c.id)}">Save</button>
        <button class="btn sm icon" type="button" data-act="col-up" data-id="${esc(c.id)}" data-key="cu:${esc(c.id)}" aria-label="Move ${esc(c.name)} up"${i === 0 ? ' disabled' : ''}><svg viewBox="0 0 24 24" aria-hidden="true"><path d="m6 15 6-6 6 6"/></svg></button>
        <button class="btn sm icon" type="button" data-act="col-down" data-id="${esc(c.id)}" data-key="cw:${esc(c.id)}" aria-label="Move ${esc(c.name)} down"${i === list.length - 1 ? ' disabled' : ''}><svg viewBox="0 0 24 24" aria-hidden="true"><path d="m6 9 6 6 6-6"/></svg></button>
        <button class="btn sm danger" type="button" data-act="col-del" data-id="${esc(c.id)}" data-key="cx:${esc(c.id)}">Delete</button>
      </div></li>`).join('')}</ol>` : '<p class="lead">No collections yet. Add one below, or type a new name when you add a link.</p>'}
    <form id="col-add" class="addrow" novalidate>
      <label for="cn-new">New collection</label>
      <div class="inline"><input id="cn-new" type="text" maxlength="60" placeholder="Name"><button class="btn primary" type="submit">Add collection</button></div>
    </form>
    <p class="msg" id="c-msg" role="status"></p>`;
}
function settingsView() {
  const s = data.settings;
  return `<form id="sf" class="form" novalidate>
    <div class="dhead"><h2 id="dlg-title">Settings</h2>${closeBtn}</div>
    <div class="field"><label for="s-name">Site name</label><input id="s-name" type="text" maxlength="60" value="${esc(s.siteName)}" required></div>
    <div class="field"><label for="s-tag">Tagline</label><input id="s-tag" type="text" maxlength="120" value="${esc(s.tagline)}"></div>
    <div class="field"><label for="s-skin">Skin</label>
      <select id="s-skin">${Object.entries(SKINS).map(([k, v]) => `<option value="${k}"${k === s.skin ? ' selected' : ''}>${esc(v.name)}: ${esc(v.hint)}</option>`).join('')}</select></div>
    <div class="field"><label for="s-accent">Accent colour</label>
      <div class="inline"><input id="s-accent" type="color" value="${esc(s.accent || SKINS[s.skin].accent)}"><label class="check" for="s-def"><input id="s-def" type="checkbox"${s.accent ? '' : ' checked'}><span>Use the skin's own colour</span></label></div></div>
    ${store.kind === 'rest' ? moneyFields(s) : ''}
    <p class="msg err" id="s-msg" role="alert"></p>
    <div class="acts"><button class="btn primary" type="submit" id="s-submit">Save settings</button><button class="btn" type="button" data-close>Cancel</button></div>
  </form>`;
}
function exportJson() {
  return JSON.stringify({
    settings: data.settings,
    collections: cols().map(c => ({ id: c.id, name: c.name, description: c.description, order: c.order })),
    links: data.links.filter(visible).map(exportLink)
  }, null, 2);
}
function ioView() {
  return `<div class="dhead"><h2 id="dlg-title">Import and export</h2>${closeBtn}</div>
    <div class="field"><label for="io-out">Everything in this index, as JSON</label>
      <textarea id="io-out" rows="8" readonly spellcheck="false">${esc(exportJson())}</textarea></div>
    <div class="acts"><button class="btn" type="button" data-act="io-copy">Copy JSON</button></div>
    <p class="msg" id="io-out-msg" role="status"></p>
    <div class="field"><label for="io-in">Paste JSON to import</label>
      <textarea id="io-in" rows="6" spellcheck="false" placeholder='{"settings": {…}, "collections": […], "links": […]}'></textarea>
      <p class="note">Links with an address already in the index are updated; new ones are added.</p></div>
    <div class="acts"><button class="btn primary" type="button" data-act="io-import" id="io-go">Import</button></div>
    <p class="msg" id="io-msg" role="status"></p>`;
}
const PANELS = { pending: pendingView, stats: statsView, collections: colsView, settings: settingsView, io: ioView };
function openPanel(name) { openDialog(PANELS[name](), name, name === 'pending' || name === 'stats'); fillBars(); }
function refreshPanel() {
  const d = $('#dlg');
  if (!d.open) return;
  if (ui.panel === 'detail') {
    const l = byId(ui.detailId), el = $('#d-clicks');
    if (l && el) el.textContent = num(l.clicks);
    return;
  }
  if (!['pending', 'stats', 'collections'].includes(ui.panel)) return;
  // never wipe what someone is typing
  if ($$('input, textarea', d).some(i => i.type !== 'checkbox' && i.value !== i.defaultValue)) return;
  const a = document.activeElement;
  const sel = a && d.contains(a) ? (a.dataset.key ? `[data-key="${CSS.escape(a.dataset.key)}"]` : a.id ? '#' + CSS.escape(a.id) : '') : '';
  const scroll = d.scrollTop;
  const msgs = $$('.msg', d).map(m => [m.id, m.textContent, m.classList.contains('ok')]);
  d.querySelector('.in').innerHTML = PANELS[ui.panel]();
  msgs.forEach(([id, t, ok]) => id && setMsg(id, t, ok));
  fillBars();
  d.scrollTop = scroll;
  const el = sel && d.querySelector(sel);
  if (el) el.focus({ preventScroll: true });
  else if (!d.contains(document.activeElement)) (d.querySelector('[data-act="approve"]') || d.querySelector('.x')).focus({ preventScroll: true });
}
function fillBars() { $$('#dlg .fill[data-w]').forEach(f => { f.style.width = f.dataset.w + '%'; }); }

/* tips and Amazon links: public addresses only. The server has the last word (Coin.java); this check comes first
   so that a private key pasted by mistake never leaves the browser. Keep the patterns the same in both. */
const TIPS = { tipBtc: ['Bitcoin', 'starts with bc1, 1 or 3'], tipEth: ['Ethereum', 'starts with 0x'], tipLtc: ['Litecoin', 'starts with ltc1, L or M'] };
const SECRETS = [/[\p{L}\p{N}_]+(?:[^\p{L}\p{N}_]+[\p{L}\p{N}_]+){4,}/u, /^(0x)?[0-9a-f]{64}$/i, /^[5KLT6][1-9A-HJ-NP-Za-km-z]{50,51}$/, /^([a-z]prv|ltpv|mtpv|[a-z]pub|ltub|mtub)[0-9a-z]{50,}$/i];
const looksSecret = v => SECRETS.some(rx => rx.test(v));
const SECRET_MSG = "That looks like a private key or recovery phrase. It was not sent or saved, and the box is cleared. Never paste one anywhere: whoever has it can take everything in the wallet. Use the public address from your wallet's Receive screen.";
function moneyFields(s) {
  return `<fieldset class="curate"><legend>Crypto tips</legend>
      <p class="note">Public receiving addresses only, from your wallet's Receive screen. Never paste a private key or recovery phrase here. A box left empty shows nothing on the site. Use a wallet kept just for tips: anyone can look up the balance and history of a posted address.</p>
      ${Object.entries(TIPS).map(([k, [name, hint]]) => `<div class="field"><label for="s-${k}">${name} address</label>
        <input id="s-${k}" type="text" maxlength="400" autocomplete="off" autocapitalize="off" spellcheck="false" value="${esc(s[k])}" placeholder="${hint}"></div>`).join('')}
    </fieldset>
    <fieldset class="curate"><legend>Amazon links</legend>
      <div class="field"><label for="s-amazonTag">Amazon Associates tag</label>
        <input id="s-amazonTag" type="text" maxlength="60" autocomplete="off" autocapitalize="off" spellcheck="false" value="${esc(s.amazonTag)}" placeholder="yourname-20">
        <p class="note">Leave it empty until Amazon gives you one. With a tag, the guides' Amazon links earn a commission and say so.</p></div>
    </fieldset>`;
}
async function saveSettings(form) {
  const btn = $('#s-submit');
  setMsg('s-msg', '');
  const money = {};
  for (const k of [...Object.keys(TIPS), 'amazonTag']) {
    const i = $('#s-' + k);
    if (!i) continue;
    const v = i.value.trim();
    if (looksSecret(v)) { i.value = ''; setMsg('s-msg', SECRET_MSG); i.focus(); return; }
    money[k] = v;
  }
  const next = normSettings({ ...data.settings, ...money, siteName: $('#s-name').value.trim(), tagline: $('#s-tag').value.trim(), accent: $('#s-def').checked ? '' : $('#s-accent').value, skin: $('#s-skin').value });
  if (!$('#s-name').value.trim()) { setMsg('s-msg', 'The site needs a name.'); $('#s-name').focus(); return; }
  if (!Object.keys(diff(data.settings, next)).length) { closeDialog(); return; }
  btn.disabled = true;
  try { await store.saveSettings(next); closeDialog(); toast('Settings saved.'); }
  catch (e) { setMsg('s-msg', errText(e)); }
  finally { if (btn.isConnected) btn.disabled = false; }
}
async function colAction(act, id) {
  const list = cols();
  const i = list.findIndex(c => c.id === id);
  const c = list[i];
  if (!c) return;
  setMsg('c-msg', '');
  try {
    if (act === 'col-save') {
      const name = $('#cn-' + CSS.escape(id)).value.trim(), description = $('#cd-' + CSS.escape(id)).value.trim();
      if (!name) { setMsg('c-msg', 'A collection needs a name.'); return; }
      if (list.some(x => x.id !== id && x.name.toLowerCase() === name.toLowerCase())) { setMsg('c-msg', `There is already a collection called “${name}”.`); return; }
      const patch = diff(c, { name, description });
      if (Object.keys(patch).length) { await store.updateCollection(id, patch); setMsg('c-msg', 'Saved.', true); }
      else setMsg('c-msg', 'Nothing changed.', true);
      $$(`#cn-${CSS.escape(id)}, #cd-${CSS.escape(id)}`).forEach(i => { i.defaultValue = i.value; });
      schedule();
    } else if (act === 'col-up' || act === 'col-down') {
      const j = act === 'col-up' ? i - 1 : i + 1;
      if (j < 0 || j >= list.length) return;
      const order = list.slice();
      [order[i], order[j]] = [order[j], order[i]];
      for (let k = 0; k < order.length; k++) if (order[k].order !== k) await store.updateCollection(order[k].id, { order: k });
    } else if (act === 'col-del') {
      const n = approved().filter(l => l.collection === id).length;
      const ok = await ask(`Delete the collection “${c.name}”?`, n ? `Its ${plural(n, 'link stays', 'links stay')} on the shelf without a collection.` : 'It has no links.', 'Delete collection');
      if (!ok) return;
      await store.deleteCollection(id);
      if (ui.col === id) ui.col = '';
      setMsg('c-msg', `Deleted “${c.name}”.`, true);
    }
  } catch (e) { setMsg('c-msg', errText(e)); }
}
async function addCol(form) {
  const i = $('#cn-new'), name = i.value.trim();
  if (!name) { setMsg('c-msg', 'Type a name for the new collection.'); i.focus(); return; }
  if (data.collections.some(c => c.name.toLowerCase() === name.toLowerCase())) { setMsg('c-msg', `There is already a collection called “${name}”.`); return; }
  try { await store.addCollection({ name, description: '', order: nextOrder() }); i.value = ''; setMsg('c-msg', `Added “${name}”.`, true); i.focus(); }
  catch (e) { setMsg('c-msg', errText(e)); }
}
async function importJson(text) {
  let obj;
  try { obj = JSON.parse(text); } catch { throw new Error('That is not valid JSON. Paste the whole export, from the first { to the last }.'); }
  if (!obj || typeof obj !== 'object' || Array.isArray(obj)) throw new Error('Expected an object with settings, collections and links.');
  const res = { added: 0, updated: 0, same: 0, skipped: 0, cols: 0 };
  if (obj.settings && typeof obj.settings === 'object') {
    // an import never changes where tips and commissions go: that takes the owner typing it in Settings
    const { tipBtc, tipEth, tipLtc, amazonTag } = data.settings;
    const next = normSettings({ ...data.settings, ...obj.settings, tipBtc, tipEth, tipLtc, amazonTag });
    if (Object.keys(diff(data.settings, next)).length) await store.saveSettings(next);
  }
  const colMap = new Map();
  const known = data.collections.slice();
  let order = nextOrder();
  for (const c of arr(obj.collections)) {
    const name = String(c && c.name || '').trim();
    if (!name) continue;
    let ex = known.find(x => x.name.toLowerCase() === name.toLowerCase());
    if (!ex) { ex = await store.addCollection({ name, description: String(c.description || ''), order: order++ }); known.push(ex); res.cols++; }
    if (c.id != null) colMap.set(String(c.id), ex.id);
    colMap.set(name.toLowerCase(), ex.id);
  }
  const byKey = new Map(data.links.filter(visible).map(l => [linkKey(l), l]));
  for (const raw of arr(obj.links)) {
    const p = parseVideo(raw && raw.url);
    const title = String(raw && raw.title || '').trim();
    if (p.error || !title) { res.skipped++; continue; }
    const rc = String(raw.collection || '');
    const collection = colMap.get(rc) || colMap.get(rc.toLowerCase()) || (known.some(c => c.id === rc) ? rc : '');
    const fields = {
      url: p.url, provider: p.provider, videoId: p.videoId, title,
      author: String(raw.author || ''), description: String(raw.description || ''),
      tags: normTags(raw.tags), collection, featured: !!raw.featured,
      series: String(raw.series || '').trim().slice(0, 80), watchOrder: normOrder(raw.watchOrder),
      seriesStatus: SERIES_STATUS[raw.seriesStatus] ? raw.seriesStatus : '', note: String(raw.note || '').trim().slice(0, NOTE_MAX)
    };
    const ex = byKey.get(linkKey(p));
    if (ex) {
      const patch = diff(linkFields(ex), fields);
      if (Object.keys(patch).length) { await store.updateLink(ex, patch); res.updated++; } else res.same++;
    } else {
      const l = await store.addLink(fields, raw.status === 'pending');
      byKey.set(linkKey(p), l);
      res.added++;
    }
  }
  return res;
}

/* delete with undo */
async function removeLink(l) {
  const ok = await ask(`Delete “${l.title}”?`, 'You can undo this for a few seconds.', 'Delete link');
  if (!ok) return;
  hidden.add(l.id);
  const timer = setTimeout(() => commitDelete(l.id), 6000);
  pendingDel.set(l.id, { timer, link: l });
  schedule();
  toast(`Deleted “${l.title}”.`, () => {
    const p = pendingDel.get(l.id);
    if (!p) return;
    clearTimeout(p.timer);
    pendingDel.delete(l.id);
    hidden.delete(l.id);
    schedule();
    toast('Link restored.');
  });
}
async function commitDelete(id) {
  const p = pendingDel.get(id);
  if (!p) return;
  pendingDel.delete(id);
  try { await store.deleteLink(p.link); }
  catch (e) { hidden.delete(id); schedule(); toast(errText(e).replace('Could not save.', 'Could not delete.')); }
}
function flushDeletes() { for (const [id, p] of pendingDel) { clearTimeout(p.timer); commitDelete(id); } }

/* ---------- events ---------- */
function guard(fn) {
  return function (e) {
    try {
      const r = fn.call(this, e);
      if (r && typeof r.catch === 'function') r.catch(report);
    } catch (err) { report(err); }
  };
}
function report(err) { toast('Something went wrong: ' + (err && err.message || err)); }
const on = (t, type, fn, opt) => t.addEventListener(type, guard(fn), opt);

async function onClick(e) {
  const t = e.target.closest('[data-open],[data-act],[data-col],[data-tag],[data-sort],[data-panel],[data-close],[data-watch]');
  if (!t) return;
  if (t.hasAttribute('data-watch')) { recordClick(t.dataset.watch); return; } // let the link open normally
  if (t.hasAttribute('data-close')) { const d = t.closest('dialog'); if (d) d.close(); return; }
  if (t.dataset.open) { openDetail(t.dataset.open); return; }
  if (t.hasAttribute('data-col')) { ui.col = ui.col === t.dataset.col ? '' : t.dataset.col; if (!t.dataset.col) ui.col = ''; ui.tag = ''; schedule(); return; }
  if (t.dataset.tag) {
    ui.tag = t.dataset.from === 'detail' ? t.dataset.tag : (ui.tag === t.dataset.tag ? '' : t.dataset.tag);
    if (t.dataset.from === 'detail') { closeDialog(); $('#filters').scrollIntoView({ block: 'start', behavior: reduced() ? 'auto' : 'smooth' }); }
    schedule();
    return;
  }
  if (t.dataset.sort) { ui.sort = t.dataset.sort; schedule(); return; }
  if (t.dataset.panel) { openPanel(t.dataset.panel); return; }
  const id = t.dataset.id, act = t.dataset.act;
  const l = id ? byId(id) : null;
  switch (act) {
    case 'add': openForm(); break;
    case 'first':
      if (needsSignIn()) { openSignIn(() => openForm()); break; }
      if (!ui.edit) { ui.edit = true; render(); }
      openForm();
      break;
    case 'edit-mode':
      if (!ui.edit && needsSignIn()) { openSignIn(); break; }
      ui.edit = !ui.edit;
      render();
      break;
    case 'sign-out': await signOut(); break;
    case 'clear': ui.q = ''; ui.tag = ''; ui.col = ''; $('#q').value = ''; schedule(); break;
    case 'undo': if (toastUndo) { const u = toastUndo; toastUndo = null; u(); } break;
    case 'edit': if (l) openForm(l); break;
    case 'delete': if (l) await removeLink(l); break;
    case 'feature':
      if (!l) break;
      t.disabled = true;
      try { await store.updateLink(l, { featured: !l.featured }); toast(l.featured ? 'Removed from featured.' : 'Added to featured.'); }
      catch (err) { toast(errText(err)); }
      finally { if (t.isConnected) t.disabled = false; }
      break;
    case 'approve': case 'reject': {
      if (!l) break;
      let confirm = false;
      const flags = act === 'approve' ? flagsOf(l) : [];
      if (flags.length) {
        if (!await askToConfirm(flagText(flags) + ' ' + OWN_CHANNEL_ONLY)) break;
        confirm = true;
      }
      t.disabled = true;
      try {
        try { await store[act](l, confirm); }
        catch (err) {
          // the server found a flag the browser didn't: ask, then send it again confirmed
          if (err.code !== 'needs_confirmation' || !await askToConfirm(err.message)) throw err;
          await store[act](l, true);
        }
        setMsg('p-msg', `${act === 'approve' ? 'Approved' : 'Rejected'} “${l.title}”.`, true);
      } catch (err) { setMsg('p-msg', errText(err)); if (t.isConnected) t.disabled = false; }
      break;
    }
    case 'check': {
      if (!l || !store.check) break;
      const site = l.provider === 'vimeo' ? 'Vimeo' : 'YouTube';
      t.disabled = true;
      setMsg('p-msg', `Asking ${site} who uploaded “${l.title}”…`, true);
      try {
        const found = await store.check(l);
        const now = byId(l.id);
        const left = now ? flagsOf(now) : [];
        setMsg('p-msg', `${site}: “${found.title || l.title}” is from ${found.author || 'an unnamed channel'}.`
          + (left.length ? ' Still to check: ' + flagText(left) : ' Nothing left to check.'), !left.length);
      } catch (err) { setMsg('p-msg', errText(err)); }
      finally { if (t.isConnected) t.disabled = false; }
      break;
    }
    case 'play': if (l) playHere(l); break;
    case 'copy': {
      if (!l) break;
      const done = () => setMsg('d-msg', 'Link copied.', true);
      const fail = () => { setMsg('d-msg', 'Copying is blocked here. The address is selected below; copy it with your keyboard.'); const u = $('#d-url'); if (u) { u.focus(); u.select(); } };
      try { navigator.clipboard.writeText(l.url).then(done, fail); } catch { fail(); }
      break;
    }
    case 'io-copy': {
      const out = $('#io-out');
      const fail = () => { setMsg('io-out-msg', 'Copying is blocked here. The JSON is selected; copy it with your keyboard.'); out.focus(); out.select(); };
      try { navigator.clipboard.writeText(out.value).then(() => setMsg('io-out-msg', 'JSON copied.', true), fail); } catch { fail(); }
      break;
    }
    case 'io-import': {
      const text = $('#io-in').value.trim();
      if (!text) { setMsg('io-msg', 'Paste JSON into the box first.'); break; }
      t.disabled = true;
      setMsg('io-msg', 'Importing…', true);
      try {
        const r = await importJson(text);
        setMsg('io-msg', `Added ${plural(r.added, 'link', 'links')}, updated ${num(r.updated)}, unchanged ${num(r.same)}` + (r.skipped ? `, skipped ${num(r.skipped)} without a valid https address or title` : '') + (r.cols ? `. Created ${plural(r.cols, 'collection', 'collections')}.` : '.'), true);
        const out = $('#io-out'); if (out) setTimeout(() => { out.value = exportJson(); }, 50);
      } catch (err) { setMsg('io-msg', err.message && !err.code && !err.status ? err.message : errText(err)); }
      finally { if (t.isConnected) t.disabled = false; }
      break;
    }
    default:
      if (act && act.startsWith('col-')) await colAction(act, id);
  }
}

function bind() {
  on(document, 'click', onClick);
  on(document, 'auxclick', e => { const a = e.button === 1 && e.target.closest('[data-watch]'); if (a) recordClick(a.dataset.watch); });
  on(document, 'submit', async e => {
    const f = e.target;
    if (f.id === 'lf') { e.preventDefault(); await submitForm(f); }
    else if (f.id === 'auth') { e.preventDefault(); await submitSignIn(); }
    else if (f.id === 'sf') { e.preventDefault(); await saveSettings(f); }
    else if (f.id === 'col-add') { e.preventDefault(); await addCol(f); }
  });
  on(document, 'input', e => {
    if (e.target.id === 'q') { ui.q = e.target.value; schedule(); }
    else if (e.target.id === 'f-url') { urlNote(); lookupVideo(); }
    else if (e.target.id === 'f-note') { const c = $('#f-note-n'); if (c) c.textContent = e.target.value.length; }
    else if (e.target.id === 's-accent') { const d = $('#s-def'); if (d) d.checked = false; }
  });
  on(document, 'keydown', e => {
    if (e.key === '/' && !e.ctrlKey && !e.metaKey && !e.altKey) {
      const a = document.activeElement;
      const typing = a && (a.matches('input, textarea, select') || a.isContentEditable);
      if (!typing && !document.querySelector('dialog[open]')) { e.preventDefault(); const q = $('#q'); q.focus(); q.select(); }
    }
  });
  const strip = $('#strip');
  on($('#prev'), 'click', () => stripStep(-1));
  on($('#next'), 'click', () => stripStep(1));
  on(strip, 'scroll', () => requestAnimationFrame(updateNav), { passive: true });
  on(strip, 'keydown', e => {
    if (e.key !== 'ArrowRight' && e.key !== 'ArrowLeft') return;
    e.preventDefault();
    const dir = e.key === 'ArrowRight' ? 1 : -1;
    const li = document.activeElement && document.activeElement.closest('#strip li');
    const to = li && (dir > 0 ? li.nextElementSibling : li.previousElementSibling);
    if (to) { const b = to.querySelector('.open'); b.focus({ preventScroll: true }); to.scrollIntoView({ inline: 'start', block: 'nearest', behavior: reduced() ? 'auto' : 'smooth' }); }
    else if (!li) stripStep(dir);
  });
  on(window, 'resize', () => requestAnimationFrame(updateNav));
  const dlg = $('#dlg');
  on(dlg, 'click', e => { if (e.target === dlg) dlg.close(); });
  on(dlg, 'close', () => {
    ui.panel = null; ui.detailId = null;
    dlg.innerHTML = '';
    if (lastOpener && lastOpener.isConnected) lastOpener.focus({ preventScroll: true });
    else if (lastOpener && lastOpener.dataset && lastOpener.dataset.key) { const el = document.querySelector(`[data-key="${CSS.escape(lastOpener.dataset.key)}"]`); if (el) el.focus({ preventScroll: true }); }
    lastOpener = null;
  });
  const askD = $('#ask');
  on(askD, 'click', e => { if (e.target === askD) askD.close(); });
  // thumbnails: any failure falls back to the generated cover underneath
  document.addEventListener('error', e => {
    const t = e.target;
    if (t instanceof HTMLImageElement && t.closest('.cover')) { if (t.dataset.vid) badThumbs.add(t.dataset.vid); t.remove(); }
  }, true);
  document.addEventListener('load', e => {
    const t = e.target;
    if (t instanceof HTMLImageElement && t.closest('.cover')) {
      if (t.naturalWidth && t.naturalWidth <= 120) { if (t.dataset.vid) badThumbs.add(t.dataset.vid); t.remove(); }
      else t.classList.add('ok');
    }
  }, true);
  on(window, 'pagehide', flushDeletes);
}

/* ---------- boot ---------- */
function onData(d, meta) {
  data = { settings: d.settings || normSettings(), collections: arr(d.collections), links: arr(d.links) };
  if (ui.loading && !(meta && meta.ready === false)) { ui.loading = false; clearTimeout(loadTimer); }
  for (const id of [...hidden]) if (!pendingDel.has(id) && !data.links.some(l => l.id === id)) hidden.delete(id);
  schedule();
}
function onFail(err) {
  clearTimeout(loadTimer);
  if (!ui.loading) { toast('Live updates stopped: ' + (err && err.message || 'connection lost') + '.'); return; }
  ui.loading = false;
  ui.error = /permission|denied/i.test(String(err && (err.code || err.message))) ? 'You do not have permission to view this index.' : 'Reload the page to try again. ' + (err && err.message ? '(' + err.message + ')' : '');
  schedule();
}
async function boot() {
  bind();
  render();
  loadTimer = setTimeout(() => { if (ui.loading) { ui.slow = true; schedule(); } }, 10000);
  store = await pickStore();
  document.documentElement.dataset.store = store.kind;
  try { await store.start(onData, onFail); }
  catch (e) { onFail(e); }
}
try {
  boot().catch(e => { ui.loading = false; ui.error = String(e && e.message || e); clearTimeout(loadTimer); try { render(); } catch { /* nothing more to do */ } });
} catch (e) {
  const s = document.getElementById('state');
  if (s) s.textContent = 'The page could not start: ' + (e && e.message || e);
}
})();
