// Nicer default video settings and optional shaders (Iris + a shader pack from Modrinth).
const fs = require('fs');
const path = require('path');
const { getJson, download } = require('./net');

const API = 'https://api.modrinth.com/v2';

// Shader packs offered in Settings. Downloaded from their official Modrinth pages.
const SHADERS = [
  { id: 'off', name: 'Off', desc: 'Best FPS. Vanilla lighting with nicer settings.' },
  { id: 'complementary-reimagined', name: 'Complementary Reimagined', desc: 'Bright, clean and close to vanilla. Good all-rounder.' },
  { id: 'complementary-unbound', name: 'Complementary Unbound', desc: 'More dramatic lighting, clouds and water.' },
  { id: 'bsl-shaders', name: 'BSL', desc: 'Warm, cinematic look. Heavier on your GPU.' },
  { id: 'makeup-ultra-fast-shaders', name: 'MakeUp Ultra Fast', desc: 'Light shaders for weaker PCs.' }
];

// Written only when the instance has no options.txt yet, so a player's own changes are never overwritten.
const DEFAULT_OPTIONS = [
  'graphicsPreset:"fancy"',
  'ao:true',
  'biomeBlendRadius:3',
  'renderClouds:"true"',
  'entityShadows:true',
  'mipmapLevels:4',
  'renderDistance:12',
  'simulationDistance:10',
  'maxFps:260',
  'enableVsync:false',
  'gamma:0.6',
  'menuBackgroundBlurriness:3',
  'resourcePacks:["yns-hud:yns_look"]'
];

function writeDefaultOptions(gameDir) {
  const file = path.join(gameDir, 'options.txt');
  if (fs.existsSync(file)) return false;
  fs.writeFileSync(file, DEFAULT_OPTIONS.join('\n') + '\n');
  return true;
}

function readProps(file) {
  const out = {};
  try {
    for (const line of fs.readFileSync(file, 'utf8').split(/\r?\n/)) {
      const m = line.match(/^([^#=]+)=(.*)$/);
      if (m) out[m[1].trim()] = m[2];
    }
  } catch {}
  return out;
}

function writeProps(file, props) {
  fs.mkdirSync(path.dirname(file), { recursive: true });
  fs.writeFileSync(file, Object.entries(props).map(([k, v]) => `${k}=${v}`).join('\n') + '\n');
}

async function shaderFile(slug, mcVersion, shaderDir, onProgress) {
  const q = (gv) => `loaders=${encodeURIComponent('["iris"]')}` + (gv ? `&game_versions=${encodeURIComponent(JSON.stringify([gv]))}` : '');
  let versions = await getJson(`${API}/project/${slug}/version?${q(mcVersion)}`);
  if (!versions.length) versions = await getJson(`${API}/project/${slug}/version?${q()}`);
  if (!versions.length) throw new Error(`No Iris version of ${slug} found`);
  const file = versions[0].files.find((f) => f.primary) || versions[0].files[0];
  const dest = path.join(shaderDir, file.filename);
  if (!fs.existsSync(dest)) {
    // Remove older versions of the same pack we downloaded before.
    for (const f of fs.readdirSync(shaderDir)) {
      if (f.startsWith('.yns-')) continue;
      const marker = path.join(shaderDir, `.yns-${f}`);
      if (fs.existsSync(marker) && fs.readFileSync(marker, 'utf8') === slug) {
        fs.rmSync(path.join(shaderDir, f), { force: true });
        fs.rmSync(marker, { force: true });
      }
    }
    onProgress?.(`Downloading shaders`, 0);
    await download(file.url, dest, (p) => onProgress?.('Downloading shaders', p));
    fs.writeFileSync(path.join(shaderDir, `.yns-${file.filename}`), slug);
  }
  return file.filename;
}

/**
 * Apply the chosen shader to an instance. Only touches Iris' config when the choice in the
 * launcher changed, so picking a different pack in game is kept.
 */
async function applyShaders(gameDir, mcVersion, choice, onProgress, log) {
  const shaderDir = path.join(gameDir, 'shaderpacks');
  fs.mkdirSync(shaderDir, { recursive: true });
  const stamp = path.join(gameDir, '.yns-shader');
  const last = fs.existsSync(stamp) ? fs.readFileSync(stamp, 'utf8') : null;
  const irisFile = path.join(gameDir, 'config', 'iris.properties');

  let fileName = null;
  if (choice !== 'off') {
    try {
      fileName = await shaderFile(choice, mcVersion, shaderDir, onProgress);
    } catch (e) {
      log?.(`[YNS] Could not get shaders (${e.message}). Starting without them.`);
      return;
    }
  }
  if (last === choice) return;
  const props = readProps(irisFile);
  props.enableShaders = choice === 'off' ? 'false' : 'true';
  if (fileName) props.shaderPack = fileName;
  writeProps(irisFile, props);
  fs.writeFileSync(stamp, choice);
}

module.exports = { SHADERS, writeDefaultOptions, applyShaders };
