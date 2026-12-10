// Finds or downloads the right Java runtime (Eclipse Temurin) for a Minecraft version.
const fs = require('fs');
const path = require('path');
const { download } = require('./net');

function cmpVersion(a, b) {
  const pa = a.split('.').map(Number), pb = b.split('.').map(Number);
  for (let i = 0; i < 3; i++) {
    const d = (pa[i] || 0) - (pb[i] || 0);
    if (d) return d;
  }
  return 0;
}

function javaMajorFor(mcVersion) {
  if (cmpVersion(mcVersion, '1.20.5') >= 0) return 21;
  if (cmpVersion(mcVersion, '1.17') >= 0) return 17;
  return 8;
}

function findJavaBinary(dir) {
  const exe = process.platform === 'win32' ? 'javaw.exe' : 'java';
  const stack = [dir];
  while (stack.length) {
    const cur = stack.pop();
    for (const entry of fs.readdirSync(cur, { withFileTypes: true })) {
      const full = path.join(cur, entry.name);
      if (entry.isDirectory()) stack.push(full);
      else if (entry.name === exe && path.basename(cur) === 'bin') return full;
    }
  }
  return null;
}

async function ensureJava(major, root, onProgress, imageType = 'jre') {
  const runtimeDir = path.join(root, 'runtime', `${imageType === 'jdk' ? 'jdk' : 'java'}-${major}`);
  if (fs.existsSync(runtimeDir)) {
    const bin = findJavaBinary(runtimeDir);
    if (bin) return bin;
    fs.rmSync(runtimeDir, { recursive: true, force: true });
  }

  const os = { win32: 'windows', darwin: 'mac', linux: 'linux' }[process.platform];
  const arch = process.arch === 'arm64' ? 'aarch64' : 'x64';
  if (!os) throw new Error(`Unsupported platform: ${process.platform}`);

  const url = `https://api.adoptium.net/v3/binary/latest/${major}/ga/${os}/${arch}/${imageType}/hotspot/normal/eclipse`;
  const isZip = os === 'windows';
  const archive = path.join(root, 'runtime', `${imageType}-${major}.${isZip ? 'zip' : 'tar.gz'}`);

  await download(url, archive, (p) => onProgress?.(`Downloading Java ${major}`, p));
  onProgress?.(`Installing Java ${major}`, 1);
  fs.mkdirSync(runtimeDir, { recursive: true });
  if (isZip) {
    await require('extract-zip')(archive, { dir: runtimeDir });
  } else {
    await require('tar').x({ file: archive, cwd: runtimeDir });
  }
  fs.rmSync(archive, { force: true });

  const bin = findJavaBinary(runtimeDir);
  if (!bin) throw new Error(`Java ${major} installed but no java binary was found`);
  if (process.platform !== 'win32') fs.chmodSync(bin, 0o755);
  return bin;
}

module.exports = { ensureJava, javaMajorFor, cmpVersion, findJavaBinary };
