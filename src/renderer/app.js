const $ = (s) => document.querySelector(s);
const api = window.yns;

let state = { settings: null, versions: [], mods: [], running: false, busy: false };

// ---------- helpers ----------
function toast(msg, isError = false) {
  const t = $('#toast');
  t.textContent = msg;
  t.className = 'toast' + (isError ? ' err' : '');
  clearTimeout(toast.timer);
  toast.timer = setTimeout(() => t.classList.add('hidden'), 4500);
}
const cleanError = (e) => String(e?.message || e).replace(/^Error invoking remote method '[^']+': (Error: )?/, '');
const gb = (mb) => `${(mb / 1024).toFixed(mb % 1024 ? 1 : 0)} GB`;

async function save(patch) {
  state.settings = await api.saveSettings(patch);
  renderPlayButton();
}

function log(line) {
  const c = $('#console');
  const atBottom = c.scrollTop + c.clientHeight >= c.scrollHeight - 20;
  c.textContent += line.replace(/\s+$/, '') + '\n';
  if (c.textContent.length > 200000) c.textContent = c.textContent.slice(-150000);
  if (atBottom) c.scrollTop = c.scrollHeight;
}

// ---------- colour themes ----------
const THEMES = [
  { name: 'Nova', a: '#a77bff', b: '#4fd8ff' },
  { name: 'Crimson', a: '#ff3b5c', b: '#ff9f43' },
  { name: 'Emerald', a: '#1fd17a', b: '#3ee6d0' },
  { name: 'Ocean', a: '#2f7bff', b: '#35e0ff' },
  { name: 'Sunset', a: '#ff6a3d', b: '#ffd23f' },
  { name: 'Sakura', a: '#ff6fb5', b: '#c59bff' },
  { name: 'Gold', a: '#ffb627', b: '#fff1a8' },
  { name: 'Ice', a: '#9fb4ff', b: '#e6f0ff' }
];
function applyTheme(t) {
  document.documentElement.style.setProperty('--purple', t.a);
  document.documentElement.style.setProperty('--cyan', t.b);
  $('#c1').value = t.a;
  $('#c2').value = t.b;
  document.querySelectorAll('.swatch').forEach((el) => el.classList.toggle('on', el.dataset.a === t.a && el.dataset.b === t.b));
  try { localStorage.setItem('yns-theme', JSON.stringify(t)); } catch {}
}
$('#swatches').innerHTML = THEMES.map((t) =>
  `<button class="swatch" data-a="${t.a}" data-b="${t.b}" style="background:linear-gradient(135deg,${t.a},${t.b})">${t.name}</button>`).join('');
document.querySelectorAll('.swatch').forEach((el) => (el.onclick = () => applyTheme({ a: el.dataset.a, b: el.dataset.b })));
$('#c1').oninput = () => applyTheme({ a: $('#c1').value, b: $('#c2').value });
$('#c2').oninput = () => applyTheme({ a: $('#c1').value, b: $('#c2').value });
$('#btn-theme').onclick = (e) => { e.stopPropagation(); $('#theme-pop').classList.toggle('hidden'); };
document.addEventListener('click', (e) => { if (!$('#theme-pop').contains(e.target)) $('#theme-pop').classList.add('hidden'); });
try { applyTheme(JSON.parse(localStorage.getItem('yns-theme')) || THEMES[0]); } catch { applyTheme(THEMES[0]); }

// ---------- window controls ----------
$('#btn-min').onclick = () => api.minimize();
$('#btn-max').onclick = () => api.maximize();
$('#btn-close').onclick = () => api.close();

// ---------- navigation ----------
document.querySelectorAll('.nav').forEach((btn) => {
  btn.onclick = () => {
    document.querySelectorAll('.nav').forEach((b) => b.classList.toggle('active', b === btn));
    document.querySelectorAll('.page').forEach((p) => p.classList.toggle('hidden', p.id !== `page-${btn.dataset.page}`));
  };
});

// ---------- account ----------
function showApp(profile) {
  $('#login').classList.add('hidden');
  $('#app').classList.remove('hidden');
  $('#acc-name').textContent = profile.name;
  $('#hero-name').textContent = profile.name;
  $('#avatar').src = `https://mc-heads.net/avatar/${profile.id}/88`;
  loadVersions();
}

function showLogin() {
  $('#app').classList.add('hidden');
  $('#login').classList.remove('hidden');
}

$('#btn-login').onclick = async () => {
  const btn = $('#btn-login');
  btn.disabled = true;
  btn.querySelector('span').textContent = 'Waiting for Microsoft…';
  $('#login-error').classList.add('hidden');
  try {
    showApp(await api.login());
  } catch (e) {
    const msg = cleanError(e);
    if (!/cancel|closed/i.test(msg)) {
      $('#login-error').textContent = msg;
      $('#login-error').classList.remove('hidden');
    }
  } finally {
    btn.disabled = false;
    btn.querySelector('span').textContent = 'Sign in with Microsoft';
  }
};

$('#btn-logout').onclick = async () => {
  await api.logout();
  showLogin();
};

// ---------- versions & play ----------
async function loadVersions() {
  if (state.versions.length) return;
  const sel = $('#version-select');
  try {
    state.versions = await api.versions();
  } catch {
    sel.innerHTML = '<option>Offline — could not load versions</option>';
    return;
  }
  sel.innerHTML = state.versions.map((v) => `<option value="${v.id}">${v.id}${v.id === '1.21.11' ? '  · YNS HUD' : v === state.versions[0] ? '  · Latest' : ''}</option>`).join('');
  const preferred = state.versions.find((v) => v.id === state.settings.version)
    || state.versions.find((v) => v.id === '1.21.11') // the version YNS HUD supports
    || state.versions[0];
  sel.value = preferred.id;
  if (state.settings.version !== preferred.id) await save({ version: preferred.id });
  renderPlayButton();
  refreshModsPage();
}

$('#version-select').onchange = async (e) => {
  await save({ version: e.target.value });
  refreshModsPage();
};
function refreshModsPage() {
  $('#mods-for').textContent = `Fabric mods for Minecraft ${state.settings.version}. Installing a mod turns on Fabric for you.`;
  loadInstalled().then(() => runSearch(true));
}
$('#fabric-toggle').onchange = (e) => save({ fabric: e.target.checked });

function renderPlayButton() {
  const s = state.settings;
  const v = state.versions.find((x) => x.id === s.version);
  const fabricOk = !!v?.fabric;
  const toggle = $('#fabric-toggle');
  toggle.disabled = !fabricOk;
  toggle.checked = fabricOk && s.fabric;
  $('#fabric-note').textContent = fabricOk ? 'Fabric + performance mods' : 'Not available for this version';
  renderHudStatus();
  if (!state.busy && !state.running) {
    $('#play-sub').textContent = `${s.version || ''} ${toggle.checked ? '· YNS pack' : '· Vanilla'}`;
  }
}

const HUD_VERSION = '1.21.11';
function renderHudStatus() {
  const s = state.settings;
  const box = $('#hud-status');
  if (!box) return;
  const hudOn = s.mods['yns-hud'];
  const ready = s.version === HUD_VERSION && s.fabric && hudOn;
  if (ready) {
    box.innerHTML = '<i class="dot ok"></i><span>YNS HUD is on. In game, press <kbd>Right Shift</kbd> to open the HUD menu.</span>';
  } else {
    const why = s.version !== HUD_VERSION ? `the YNS HUD only works on Minecraft ${HUD_VERSION} (you picked ${esc(s.version || '?')})`
      : !s.fabric ? 'the YNS mod pack is switched off' : 'YNS HUD is switched off in Mods';
    box.innerHTML = `<i class="dot warn"></i><span>No HUD this time: ${why}.</span><button id="btn-fix-hud">Turn on HUD</button>`;
    $('#btn-fix-hud').onclick = async () => {
      if (state.versions.some((v) => v.id === HUD_VERSION)) $('#version-select').value = HUD_VERSION;
      await save({ version: HUD_VERSION, fabric: true, mods: { ...s.mods, 'yns-hud': true } });
      renderMods();
      refreshModsPage();
      toast(`Switched to ${HUD_VERSION} with the YNS HUD on`);
    };
  }
}

$('#btn-play').onclick = async () => {
  if (state.busy || state.running) return;
  state.busy = true;
  const btn = $('#btn-play');
  btn.disabled = true;
  btn.classList.add('busy');
  $('.play-label').textContent = 'LAUNCHING';
  log(`[YNS] Launching ${state.settings.version}…`);
  try {
    await api.launch();
  } catch (e) {
    const msg = cleanError(e);
    log(`[YNS] Error: ${msg}`);
    toast(msg, true);
    resetPlay();
  } finally {
    state.busy = false;
  }
};

function resetPlay() {
  state.running = false;
  const btn = $('#btn-play');
  btn.disabled = false;
  btn.classList.remove('busy');
  $('.play-label').textContent = 'PLAY';
  $('#play-bar').style.width = '0';
  renderPlayButton();
}

api.onProgress(({ stage, pct }) => {
  $('#play-sub').textContent = `${stage}${pct ? ` · ${Math.round(pct * 100)}%` : ''}`;
  $('#play-bar').style.width = `${Math.min(100, Math.round((pct || 0) * 100))}%`;
});
api.onLog(log);
api.onStarted(() => {
  state.running = true;
  $('.play-label').textContent = 'PLAYING';
  $('#play-sub').textContent = 'Have fun!';
  $('#play-bar').style.width = '100%';
  toast('Minecraft is starting — have fun!');
});
api.onClosed((code) => {
  log(`[YNS] Game closed (exit code ${code}).`);
  if (code && code !== 0) toast('Minecraft closed unexpectedly. Check the Console tab.', true);
  resetPlay();
});

// ---------- mods ----------
function renderMods() {
  $('#mod-grid').innerHTML = state.mods.map((m) => `
    <div class="mod glass ${state.settings.mods[m.id] ? 'on' : ''}" data-id="${m.id}">
      <div class="mod-icon">${m.name[0]}</div>
      <div class="mod-body"><b>${m.name}<span class="tag">${m.tag}</span></b><p class="muted">${m.desc}</p></div>
      <label class="switch"><input type="checkbox" ${state.settings.mods[m.id] ? 'checked' : ''} /><span></span></label>
    </div>`).join('');
  document.querySelectorAll('.mod input').forEach((input) => {
    input.onchange = async () => {
      const card = input.closest('.mod');
      card.classList.toggle('on', input.checked);
      await save({ mods: { ...state.settings.mods, [card.dataset.id]: input.checked } });
    };
  });
}
$('#btn-mods-folder').onclick = () => api.openFolder('mods');

// ---------- Modrinth browser ----------
const CATS = [['', 'All'], ['optimization', 'Performance'], ['utility', 'Utility'], ['decoration', 'Decoration'], ['adventure', 'Adventure'],
  ['equipment', 'Equipment'], ['library', 'Library'], ['magic', 'Magic'], ['management', 'Management'], ['social', 'Social'],
  ['storage', 'Storage'], ['technology', 'Technology'], ['worldgen', 'World gen']];
const browse = { query: '', sort: 'relevance', category: '', offset: 0, total: 0, req: 0, installedIds: new Set() };
const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const safeIcon = (u) => (/^https:\/\/cdn\.modrinth\.com\//.test(u || '') ? u : '');
const short = (n) => (n >= 1e6 ? (n / 1e6).toFixed(1) + 'M' : n >= 1e3 ? Math.round(n / 1e3) + 'K' : String(n));
const iconHtml = (m) => safeIcon(m.icon) ? `<img src="${esc(safeIcon(m.icon))}" alt="" loading="lazy" />` : `<div class="noicon">${esc((m.title || '?')[0])}</div>`;

$('#mod-cats').innerHTML = CATS.map(([id, label]) => `<button class="chip${id === '' ? ' on' : ''}" data-cat="${id}">${label}</button>`).join('');
document.querySelectorAll('.chip').forEach((c) => (c.onclick = () => {
  document.querySelectorAll('.chip').forEach((x) => x.classList.toggle('on', x === c));
  browse.category = c.dataset.cat;
  runSearch(true);
}));
let searchTimer;
$('#mod-search').oninput = (e) => { clearTimeout(searchTimer); searchTimer = setTimeout(() => { browse.query = e.target.value.trim(); runSearch(true); }, 300); };
$('#mod-sort').onchange = (e) => { browse.sort = e.target.value; runSearch(true); };
$('#mod-more').onclick = () => runSearch(false);

document.querySelectorAll('.tab').forEach((t) => (t.onclick = () => {
  document.querySelectorAll('.tab').forEach((x) => x.classList.toggle('active', x === t));
  document.querySelectorAll('.tabpane').forEach((p) => p.classList.toggle('hidden', p.id !== `tab-${t.dataset.tab}`));
  if (t.dataset.tab === 'installed') loadInstalled();
}));

function modRow(m) {
  const done = browse.installedIds.has(m.id) || !!state.settings.mods[m.slug];
  return `<div class="mr glass" data-id="${esc(m.id)}">
    ${iconHtml(m)}
    <div><h3>${esc(m.title)} <small>by ${esc(m.author)}</small></h3><p>${esc(m.description)}</p>
      <div class="stats"><span>⬇ ${short(m.downloads)}</span><span>♥ ${short(m.follows)}</span><span>Updated ${esc(new Date(m.updated).toLocaleDateString())}</span></div></div>
    <div class="mr-act"><button class="btn-install${done ? ' done' : ''}" ${done ? 'disabled' : ''}>${done ? '✓ Installed' : 'Install'}</button></div>
  </div>`;
}

async function runSearch(reset) {
  if (!state.settings.version) return;
  const req = ++browse.req;
  if (reset) { browse.offset = 0; $('#mod-results').innerHTML = '<div class="skeleton"></div>'.repeat(4); }
  $('#mod-more').classList.add('hidden');
  try {
    const res = await api.searchMods({ query: browse.query, sort: browse.sort, category: browse.category, offset: browse.offset, limit: 20 });
    if (req !== browse.req) return;
    const html = res.hits.map(modRow).join('');
    if (reset) $('#mod-results').innerHTML = html || '<div class="empty">No Fabric mods found for this version. Try another search.</div>';
    else $('#mod-results').insertAdjacentHTML('beforeend', html);
    browse.offset += res.hits.length;
    browse.total = res.total;
    $('#mod-total').textContent = `Showing ${browse.offset} of ${res.total.toLocaleString()} mods for ${state.settings.version}`;
    $('#mod-more').classList.toggle('hidden', browse.offset >= res.total);
  } catch (e) {
    if (req === browse.req) $('#mod-results').innerHTML = `<div class="empty">Couldn't reach Modrinth. Check your internet and try again.</div>`;
  }
}

$('#mod-results').addEventListener('click', async (e) => {
  const btn = e.target.closest('.btn-install');
  if (!btn || btn.disabled) return;
  const id = btn.closest('.mr').dataset.id;
  btn.disabled = true;
  btn.textContent = 'Installing…';
  const off = api.onModProgress((stage) => (btn.textContent = stage.replace('Downloading ', '') + '…'));
  try {
    const res = await api.installMod(id);
    state.settings = res.settings;
    renderMods();
    renderPlayButton();
    browse.installedIds.add(id);
    btn.classList.add('done');
    btn.textContent = '✓ Installed';
    const extra = res.installed.length > 1 ? ` (+ ${res.installed.length - 1} needed mod${res.installed.length > 2 ? 's' : ''})` : '';
    toast(res.installed.length ? `Installed ${res.installed[0]}${extra}` : 'Turned on in your YNS pack');
    loadInstalled();
  } catch (err) {
    btn.disabled = false;
    btn.textContent = 'Install';
    toast(cleanError(err), true);
  } finally {
    off();
  }
});

async function loadInstalled() {
  try {
    const list = await api.installedMods();
    browse.installedIds = new Set(list.filter((m) => m.id).map((m) => m.id));
    $('#installed-count').textContent = list.length ? `(${list.length})` : '';
    $('#installed-list').innerHTML = list.length ? list.map((m) => `<div class="mr glass">
        ${iconHtml(m)}
        <div><h3>${esc(m.title)} ${m.manual ? '<small>added by you</small>' : '<small>from Modrinth</small>'}</h3><p>${esc(m.file)}</p></div>
        <div class="mr-act"><button class="btn-remove" data-file="${esc(m.file)}">Remove</button></div>
      </div>`).join('') : '<div class="empty">No extra mods yet. Find some in Browse Modrinth, or drop .jar files into the mods folder.</div>';
  } catch {}
}
$('#installed-list').addEventListener('click', async (e) => {
  const btn = e.target.closest('.btn-remove');
  if (!btn) return;
  await api.removeMod(btn.dataset.file);
  toast('Mod removed');
  loadInstalled();
  runSearch(true);
});

// ---------- console ----------
$('#btn-clear-log').onclick = () => ($('#console').textContent = '');

// ---------- settings ----------
function renderSettings(totalRamMb, root, appVersion) {
  const s = state.settings;
  const ram = $('#ram');
  ram.max = Math.max(2048, Math.floor((totalRamMb * 0.75) / 512) * 512);
  ram.value = s.ram;
  $('#ram-val').textContent = gb(s.ram);
  ram.oninput = () => ($('#ram-val').textContent = gb(+ram.value));
  ram.onchange = () => save({ ram: +ram.value });

  $('#res-w').value = s.width;
  $('#res-h').value = s.height;
  $('#res-w').onchange = (e) => save({ width: Math.max(640, +e.target.value || 1280) });
  $('#res-h').onchange = (e) => save({ height: Math.max(480, +e.target.value || 720) });

  api.shaderList().then((list) => {
    const sel = $('#shaders');
    sel.innerHTML = list.map((x) => `<option value="${x.id}">${esc(x.name)}</option>`).join('');
    sel.value = s.shaders || 'off';
    const desc = () => ($('#shader-desc').textContent = (list.find((x) => x.id === sel.value) || list[0]).desc);
    desc();
    sel.onchange = () => { desc(); save({ shaders: sel.value }); };
  });
  $('#close-on-launch').checked = s.closeOnLaunch;
  $('#close-on-launch').onchange = (e) => save({ closeOnLaunch: e.target.checked });

  $('#java-path').value = s.javaPath;
  $('#java-path').onchange = (e) => save({ javaPath: e.target.value.trim() });

  $('#root-path').textContent = root;
  $('#btn-root-folder').onclick = () => api.openFolder('root');
  $('#app-version').textContent = `v${appVersion}`;
}

// ---------- boot ----------
(async function boot() {
  const info = await api.init();
  state.settings = info.settings;
  state.mods = info.mods;
  renderMods();
  renderSettings(info.totalRamMb, info.root, info.appVersion);
  renderPlayButton();

  const profile = await api.restore();
  if (profile) showApp(profile);
})();
