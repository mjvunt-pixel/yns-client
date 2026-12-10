// Builds the YNS HUD mod (hud-mod/) into src/bundled/yns-hud.jar.
// Downloads its own JDK 21 and Gradle into .build-tools/, so nothing needs to be installed.
// Usage: npm run build-hud
const fs = require('fs');
const path = require('path');
const { spawn } = require('child_process');
const { ensureJava } = require('../src/lib/java');
const { download } = require('../src/lib/net');

const ROOT = path.join(__dirname, '..');
const TOOLS = path.join(ROOT, '.build-tools');
const MOD = path.join(ROOT, 'hud-mod');
const OUT = path.join(ROOT, 'src', 'bundled', 'yns-hud.jar');
const GRADLE_VERSION = '9.2.1';

const bar = (label) => (stage, pct) => {
  const text = typeof stage === 'number' ? label : stage;
  const p = typeof stage === 'number' ? stage : pct;
  process.stdout.write(`\r${text} ${Math.round((p || 0) * 100)}%   `);
};

async function ensureGradle() {
  const dir = path.join(TOOLS, `gradle-${GRADLE_VERSION}`);
  const bin = path.join(dir, 'bin', process.platform === 'win32' ? 'gradle.bat' : 'gradle');
  if (fs.existsSync(bin)) return bin;
  const zip = path.join(TOOLS, `gradle-${GRADLE_VERSION}.zip`);
  await download(`https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip`, zip, bar('Downloading Gradle'));
  console.log('\nExtracting Gradle...');
  await require('extract-zip')(zip, { dir: TOOLS });
  fs.rmSync(zip, { force: true });
  if (process.platform !== 'win32') fs.chmodSync(bin, 0o755);
  return bin;
}

(async () => {
  fs.mkdirSync(TOOLS, { recursive: true });
  const java = await ensureJava(21, TOOLS, bar('JDK 21'), 'jdk');
  const javaHome = path.dirname(path.dirname(java));
  console.log(`\nUsing JDK at ${javaHome}`);
  const gradle = await ensureGradle();

  console.log('Building YNS HUD (the first build downloads Minecraft and takes a few minutes)...\n');
  const code = await new Promise((resolve) => {
    const p = spawn(gradle, ['build', '--no-daemon'], {
      cwd: MOD,
      stdio: 'inherit',
      shell: process.platform === 'win32',
      env: { ...process.env, JAVA_HOME: javaHome }
    });
    p.on('close', resolve);
  });
  if (code !== 0) {
    console.error('\nBuild failed. Copy the error above and send it over so it can be fixed.');
    process.exit(code || 1);
  }

  const libs = path.join(MOD, 'build', 'libs');
  const jar = fs.readdirSync(libs).find((f) => f.endsWith('.jar') && !f.includes('sources'));
  fs.mkdirSync(path.dirname(OUT), { recursive: true });
  fs.copyFileSync(path.join(libs, jar), OUT);
  console.log(`\nDone! YNS HUD saved to ${path.relative(ROOT, OUT)}. Run "npm start" and pick Minecraft 1.21.11.`);
})().catch((e) => {
  console.error('\n' + (e.stack || e));
  process.exit(1);
});
