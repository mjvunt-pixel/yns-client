const { app, BrowserWindow, ipcMain, shell, safeStorage } = require('electron');
const path = require('path');
const fs = require('fs');
const os = require('os');
const { Auth } = require('msmc');
const { Client } = require('minecraft-launcher-core');

const store = require('./lib/store');
const { getJson } = require('./lib/net');
const { ensureJava, javaMajorFor, cmpVersion } = require('./lib/java');
const { ensureFabric, fabricGameVersions } = require('./lib/fabric');
const { MOD_CATALOG, syncMods } = require('./lib/mods');

const ROOT = path.join(app.getPath('appData'), '.ynsclient');
const auth = new Auth('select_account');

let win = null;
let xbox = null;      // signed-in Xbox session (holds the Microsoft refresh token)
let profile = null;   // { id, name }
let gameProcess = null;

// ---------- window ----------
function createWindow() {
  win = new BrowserWindow({
    width: 1200,
    height: 740,
    minWidth: 1000,
    minHeight: 640,
    frame: false,
    backgroundColor: '#07070d',
    show: false,
    icon: path.join(__dirname, 'renderer', 'icon.png'),
    webPreferences: {
      preload: path.join(__dirname, 'preload.js'),
      contextIsolation: true,
      nodeIntegration: false,
      sandbox: true
    }
  });
  win.loadFile(path.join(__dirname, 'renderer', 'index.html'));
  win.once('ready-to-show', () => win.show());
  // Open external links in the user's browser, never inside the launcher.
  win.webContents.setWindowOpenHandler(({ url }) => {
    if (/^https:\/\//.test(url)) shell.openExternal(url);
    return { action: 'deny' };
  });
}

const send = (channel, payload) => win && !win.isDestroyed() && win.webContents.send(channel, payload);
const progress = (stage, pct) => send('launch:progress', { stage, pct });

ipcMain.on('win:minimize', () => win.minimize());
ipcMain.on('win:maximize', () => (win.isMaximized() ? win.unmaximize() : win.maximize()));
ipcMain.on('win:close', () => win.close());

// ---------- account ----------
function persistSession() {
  // The refresh token is encrypted with the OS keychain (DPAPI / Keychain / libsecret).
  // If the OS can't encrypt, we don't save it at all and the player just signs in again next time.
  if (!safeStorage.isEncryptionAvailable()) return store.set('account', null);
  store.set('account', { enc: safeStorage.encryptString(xbox.save()).toString('base64') });
}

async function finishLogin(session) {
  xbox = session;
  const mc = await xbox.getMinecraft();
  if (!mc.profile) throw new Error("This Microsoft account doesn't own Minecraft: Java Edition.");
  profile = { id: mc.profile.id, name: mc.profile.name };
  persistSession();
  return profile;
}

ipcMain.handle('auth:login', async () => {
  // Opens Microsoft's official sign-in page. YNS never sees your password.
  const session = await auth.launch('electron', {
    width: 520, height: 680, parent: win, modal: true, autoHideMenuBar: true, backgroundColor: '#ffffff'
  });
  return finishLogin(session);
});

ipcMain.handle('auth:restore', async () => {
  const saved = store.get('account');
  if (!saved?.enc || !safeStorage.isEncryptionAvailable()) return null;
  try {
    const token = safeStorage.decryptString(Buffer.from(saved.enc, 'base64'));
    return await finishLogin(await auth.refresh(token));
  } catch {
    store.set('account', null);
    return null;
  }
});

ipcMain.handle('auth:logout', () => {
  xbox = null;
  profile = null;
  store.set('account', null);
  return true;
});

// ---------- data ----------
ipcMain.handle('app:init', () => ({
  settings: store.get('settings'),
  mods: MOD_CATALOG,
  totalRamMb: Math.floor(os.totalmem() / 1024 / 1024),
  root: ROOT,
  appVersion: app.getVersion()
}));

ipcMain.handle('settings:save', (_e, settings) => {
  store.set('settings', { ...store.get('settings'), ...settings });
  return store.get('settings');
});

ipcMain.handle('versions:list', async () => {
  const [manifest, fabric] = await Promise.all([
    getJson('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json'),
    fabricGameVersions().catch(() => new Set())
  ]);
  return manifest.versions
    .filter((v) => v.type === 'release' && cmpVersion(v.id, '1.8') >= 0)
    .map((v) => ({ id: v.id, fabric: fabric.has(v.id), released: v.releaseTime }));
});

ipcMain.handle('folder:open', (_e, which) => {
  const settings = store.get('settings');
  const dir = which === 'mods'
    ? path.join(ROOT, 'instances', `${settings.version}-fabric`, 'mods')
    : ROOT;
  fs.mkdirSync(dir, { recursive: true });
  shell.openPath(dir);
});

// ---------- launching ----------
ipcMain.handle('game:launch', async () => {
  if (gameProcess) throw new Error('Minecraft is already running.');
  if (!xbox) throw new Error('Please sign in first.');
  const settings = store.get('settings');
  const version = settings.version;
  if (!version) throw new Error('Pick a version first.');

  progress('Refreshing your session', 0);
  const mc = await (await xbox.refresh()).getMinecraft();

  const javaPath = settings.javaPath || await ensureJava(javaMajorFor(version), ROOT, progress);

  const useFabric = settings.fabric && cmpVersion(version, '1.14') >= 0;
  const gameDir = path.join(ROOT, 'instances', useFabric ? `${version}-fabric` : version);
  fs.mkdirSync(gameDir, { recursive: true });

  let custom;
  if (useFabric) {
    progress('Installing Fabric', 0);
    custom = await ensureFabric(ROOT, version);
    const { skipped } = await syncMods(gameDir, version, settings.mods, progress);
    if (skipped.length) send('game:log', `[YNS] Not available for ${version} yet: ${skipped.join(', ')}`);
  }

  const launcher = new Client();
  launcher.on('progress', (e) => progress(`Downloading ${e.type}`, e.total ? e.task / e.total : 0));
  launcher.on('debug', (line) => send('game:log', String(line)));
  launcher.on('data', (line) => send('game:log', String(line)));
  launcher.on('close', (code) => {
    gameProcess = null;
    send('game:closed', code);
    if (win && !win.isVisible()) win.show();
  });

  progress('Preparing game files', 0);
  gameProcess = await launcher.launch({
    root: ROOT,
    authorization: mc.mclc(),
    version: { number: version, type: 'release', custom },
    memory: { max: `${settings.ram}M`, min: '1024M' },
    javaPath,
    window: { width: settings.width, height: settings.height },
    overrides: { gameDirectory: gameDir }
  });
  if (!gameProcess) throw new Error('Minecraft failed to start. Check the console for details.');

  send('game:started');
  if (settings.closeOnLaunch) win.hide();
  return true;
});

// ---------- lifecycle ----------
app.whenReady().then(createWindow);
app.on('window-all-closed', () => { if (!gameProcess) app.quit(); });
app.on('activate', () => { if (BrowserWindow.getAllWindows().length === 0) createWindow(); });
