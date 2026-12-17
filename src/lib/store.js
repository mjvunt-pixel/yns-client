// Tiny JSON settings store kept in the app's userData folder.
const fs = require('fs');
const path = require('path');
const { app } = require('electron');

const DEFAULTS = {
  account: null, // { enc: base64 of OS-encrypted refresh token }
  settings: {
    ram: 4096,
    shaders: 'complementary-reimagined',
    version: null,
    fabric: true,
    closeOnLaunch: false,
    javaPath: '',
    width: 1280,
    height: 720,
    mods: { 'yns-hud': true, 'fabric-api': true, sodium: true, lithium: true, 'ferrite-core': true, iris: false, modmenu: true, appleskin: false }
  }
};

const file = () => path.join(app.getPath('userData'), 'yns-store.json');
let cache = null;

function load() {
  if (cache) return cache;
  try {
    const data = JSON.parse(fs.readFileSync(file(), 'utf8'));
    cache = { ...DEFAULTS, ...data, settings: { ...DEFAULTS.settings, ...data.settings, mods: { ...DEFAULTS.settings.mods, ...(data.settings?.mods || {}) } } };
    // One-time move: older YNS builds saved 1.21.4, which the YNS HUD no longer supports.
    if (!cache.migratedHud11) {
      if (cache.settings.version === '1.21.4') cache.settings.version = '1.21.11';
      cache.settings.mods['yns-hud'] = true;
      cache.migratedHud11 = true;
    }
  } catch {
    cache = structuredClone(DEFAULTS);
  }
  return cache;
}

module.exports = {
  get: (key) => load()[key],
  set(key, value) {
    load()[key] = value;
    fs.mkdirSync(path.dirname(file()), { recursive: true });
    fs.writeFileSync(file(), JSON.stringify(cache, null, 2));
  }
};
