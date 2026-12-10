// Installs a Fabric loader profile so minecraft-launcher-core can launch it as a custom version.
const fs = require('fs');
const path = require('path');
const { getJson } = require('./net');

const META = 'https://meta.fabricmc.net/v2';

async function fabricGameVersions() {
  const list = await getJson(`${META}/versions/game`);
  return new Set(list.filter((v) => v.stable).map((v) => v.version));
}

async function ensureFabric(root, mcVersion) {
  const loaders = await getJson(`${META}/versions/loader/${mcVersion}`);
  const stable = loaders.find((l) => l.loader.stable) || loaders[0];
  if (!stable) throw new Error(`Fabric does not support Minecraft ${mcVersion}`);

  const id = `fabric-loader-${stable.loader.version}-${mcVersion}`;
  const file = path.join(root, 'versions', id, `${id}.json`);
  if (!fs.existsSync(file)) {
    const profile = await getJson(`${META}/versions/loader/${mcVersion}/${stable.loader.version}/profile/json`);
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(file, JSON.stringify(profile, null, 2));
  }
  return id;
}

module.exports = { ensureFabric, fabricGameVersions };
