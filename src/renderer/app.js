const $ = (s) => document.querySelector(s);
const yns = window.yns;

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
  state.settings = await yns.saveSettings(patch);
  renderPlayButton();
}

function log(line) {
  const c = $('#console');
  const atBottom = c.scrollTop + c.clientHeight >= c.scrollHeight - 20;
  c.textContent += line.replace(/\s+$/, '') + '\n';
  if (c.textContent.length > 200000) c.textContent = c.textContent.slice(-150000);
  if (atBottom) c.scrollTop = c.scrollHeight;
}

// ---------- window controls ----------
$('#btn-min').onclick = () => yns.minimize();
$('#btn-max').onclick = () => yns.maximize();
$('#btn-close').onclick = () => yns.close();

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
    showApp(await yns.login());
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
  await yns.logout();
  showLogin();
};

// ---------- versions & play ----------
async function loadVersions() {
  if (state.versions.length) return;
  const sel = $('#version-select');
  try {
    state.versions = await yns.versions();
  } catch {
    sel.innerHTML = '<option>Offline — could not load versions</option>';
    return;
  }
  sel.innerHTML = state.versions.map((v) => `<option value="${v.id}">${v.id}${v.id === '1.21.4' ? '  · YNS HUD' : v === state.versions[0] ? '  · Latest' : ''}</option>`).join('');
  const preferred = state.versions.find((v) => v.id === state.settings.version)
    || state.versions.find((v) => v.id === '1.21.4') // the version YNS HUD supports
    || state.versions[0];
  sel.value = preferred.id;
  if (state.settings.version !== preferred.id) await save({ version: preferred.id });
  renderPlayButton();
}

$('#version-select').onchange = (e) => save({ version: e.target.value });
$('#fabric-toggle').onchange = (e) => save({ fabric: e.target.checked });

function renderPlayButton() {
  const s = state.settings;
  const v = state.versions.find((x) => x.id === s.version);
  const fabricOk = !!v?.fabric;
  const toggle = $('#fabric-toggle');
  toggle.disabled = !fabricOk;
  toggle.checked = fabricOk && s.fabric;
  $('#fabric-note').textContent = fabricOk ? 'Fabric + performance mods' : 'Not available for this version';
  if (!state.busy && !state.running) {
    $('#play-sub').textContent = `${s.version || ''} ${toggle.checked ? '· YNS pack' : '· Vanilla'}`;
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
    await yns.launch();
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

yns.onProgress(({ stage, pct }) => {
  $('#play-sub').textContent = `${stage}${pct ? ` · ${Math.round(pct * 100)}%` : ''}`;
  $('#play-bar').style.width = `${Math.min(100, Math.round((pct || 0) * 100))}%`;
});
yns.onLog(log);
yns.onStarted(() => {
  state.running = true;
  $('.play-label').textContent = 'PLAYING';
  $('#play-sub').textContent = 'Have fun!';
  $('#play-bar').style.width = '100%';
  toast('Minecraft is starting — have fun!');
});
yns.onClosed((code) => {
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
$('#btn-mods-folder').onclick = () => yns.openFolder('mods');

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

  $('#close-on-launch').checked = s.closeOnLaunch;
  $('#close-on-launch').onchange = (e) => save({ closeOnLaunch: e.target.checked });

  $('#java-path').value = s.javaPath;
  $('#java-path').onchange = (e) => save({ javaPath: e.target.value.trim() });

  $('#root-path').textContent = root;
  $('#btn-root-folder').onclick = () => yns.openFolder('root');
  $('#app-version').textContent = `v${appVersion}`;
}

// ---------- boot ----------
(async function boot() {
  const info = await yns.init();
  state.settings = info.settings;
  state.mods = info.mods;
  renderMods();
  renderSettings(info.totalRamMb, info.root, info.appVersion);
  renderPlayButton();

  const profile = await yns.restore();
  if (profile) showApp(profile);
})();
