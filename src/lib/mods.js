// Curated mod pack, downloaded from Modrinth for the selected Minecraft version.
const fs = require('fs');
const path = require('path');
const { getJson, download } = require('./net');

// The YNS HUD jar is built from hud-mod/ with `npm run build-hud`.
const HUD_JAR = path.join(__dirname, '..', 'bundled', 'yns-hud.jar');
const HUD_VERSIONS = ['1.21.11'];

const MOD_CATALOG = [
  { id: 'yns-hud', name: 'YNS HUD', tag: 'HUD', bundled: true, desc: '31 HUDs + Zoom, Freelook, Fullbright, Crosshair, Toggle Sprint and more. Right Shift in game. Press Right Shift in game. (1.21.11)' },
  { id: 'fabric-api', name: 'Fabric API', tag: 'Core', desc: 'Required library that most Fabric mods depend on.' },
  { id: 'sodium', name: 'Sodium', tag: 'FPS', desc: 'Modern rendering engine. Often doubles or triples your FPS.' },
  { id: 'lithium', name: 'Lithium', tag: 'FPS', desc: 'Optimizes game logic, physics and chunk ticking.' },
  { id: 'ferrite-core', name: 'FerriteCore', tag: 'Memory', desc: 'Cuts RAM usage significantly with zero gameplay changes.' },
  { id: 'iris', name: 'Iris Shaders', tag: 'Visuals', desc: 'Shader pack support that works on top of Sodium.' },
  { id: 'modmenu', name: 'Mod Menu', tag: 'Utility', desc: 'Adds an in-game menu to see and configure your mods.' },
  { id: 'appleskin', name: 'AppleSkin', tag: 'HUD', desc: 'Shows hunger and saturation info on your HUD.' }
];

const MANIFEST = '.yns-managed.json';

async function syncMods(gameDir, mcVersion, enabled, onProgress) {
  const modsDir = path.join(gameDir, 'mods');
  fs.mkdirSync(modsDir, { recursive: true });
  const manifestPath = path.join(modsDir, MANIFEST);
  let managed = {};
  try { managed = JSON.parse(fs.readFileSync(manifestPath, 'utf8')); } catch {}

  const wanted = MOD_CATALOG.filter((m) => enabled[m.id]);
  const skipped = [];

  // Remove managed mods the player switched off.
  for (const [id, fileName] of Object.entries(managed)) {
    if (!enabled[id]) {
      fs.rmSync(path.join(modsDir, fileName), { force: true });
      delete managed[id];
    }
  }

  for (let i = 0; i < wanted.length; i++) {
    const mod = wanted[i];
    onProgress?.(`Checking ${mod.name}`, i / wanted.length);
    if (mod.bundled) {
      if (!HUD_VERSIONS.includes(mcVersion) || !fs.existsSync(HUD_JAR)) {
        skipped.push(fs.existsSync(HUD_JAR) ? `${mod.name} (only for ${HUD_VERSIONS.join(', ')})` : `${mod.name} (run "npm run build-hud" first)`);
        if (managed[mod.id]) fs.rmSync(path.join(modsDir, managed[mod.id]), { force: true });
        delete managed[mod.id];
        continue;
      }
      fs.writeFileSync(path.join(modsDir, 'yns-hud.jar'), fs.readFileSync(HUD_JAR)); // readFileSync works inside asar
      managed[mod.id] = 'yns-hud.jar';
      continue;
    }
    const q = `loaders=${encodeURIComponent('["fabric"]')}&game_versions=${encodeURIComponent(JSON.stringify([mcVersion]))}`;
    let versions;
    try {
      versions = await getJson(`https://api.modrinth.com/v2/project/${mod.id}/version?${q}`);
    } catch {
      skipped.push(mod.name);
      continue;
    }
    const latest = versions[0];
    const file = latest && (latest.files.find((f) => f.primary) || latest.files[0]);
    if (!file) { skipped.push(mod.name); continue; }

    if (managed[mod.id] !== file.filename || !fs.existsSync(path.join(modsDir, file.filename))) {
      if (managed[mod.id]) fs.rmSync(path.join(modsDir, managed[mod.id]), { force: true });
      await download(file.url, path.join(modsDir, file.filename), (p) => onProgress?.(`Downloading ${mod.name}`, (i + p) / wanted.length));
      managed[mod.id] = file.filename;
    }
  }

  fs.writeFileSync(manifestPath, JSON.stringify(managed, null, 2));
  return { skipped };
}

module.exports = { MOD_CATALOG, syncMods, HUD_VERSIONS };
