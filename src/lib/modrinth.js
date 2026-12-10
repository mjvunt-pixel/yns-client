// Browse and install any Fabric mod from Modrinth into a version's mods folder.
const fs = require('fs');
const path = require('path');
const { getJson, download } = require('./net');
const { MOD_CATALOG } = require('./mods');

const API = 'https://api.modrinth.com/v2';
const USER_MANIFEST = '.yns-user.json';
const PACK_IDS = new Set(MOD_CATALOG.filter((m) => !m.bundled).map((m) => m.id));

function readManifest(modsDir) {
  try { return JSON.parse(fs.readFileSync(path.join(modsDir, USER_MANIFEST), 'utf8')); } catch { return {}; }
}
function writeManifest(modsDir, data) {
  fs.mkdirSync(modsDir, { recursive: true });
  fs.writeFileSync(path.join(modsDir, USER_MANIFEST), JSON.stringify(data, null, 2));
}

async function search({ query = '', sort = 'relevance', offset = 0, limit = 20, category = '', version }) {
  const facets = [['project_type:mod'], ['categories:fabric']];
  if (version) facets.push([`versions:${version}`]);
  if (category) facets.push([`categories:${category}`]);
  const q = new URLSearchParams({ query, index: sort, offset: String(offset), limit: String(limit), facets: JSON.stringify(facets) });
  const res = await getJson(`${API}/search?${q}`);
  return {
    total: res.total_hits,
    hits: res.hits.map((h) => ({
      id: h.project_id, slug: h.slug, title: h.title, author: h.author, description: h.description,
      icon: h.icon_url || '', downloads: h.downloads, follows: h.follows, updated: h.date_modified, categories: h.categories
    }))
  };
}

/**
 * Installs a mod and its required dependencies. Mods that are part of the YNS pack
 * are switched on in the pack instead, so they never end up installed twice.
 * Returns { installed: [titles], enabledPack: [ids] }.
 */
async function install({ projectId, modsDir, version, onProgress }) {
  const manifest = readManifest(modsDir);
  const result = { installed: [], enabledPack: [] };
  const seen = new Set();

  async function add(id, depth) {
    if (seen.has(id) || depth > 4) return;
    seen.add(id);
    const project = await getJson(`${API}/project/${id}`);
    if (PACK_IDS.has(project.slug)) { result.enabledPack.push(project.slug); return; }
    if (manifest[project.id]) return;

    const q = new URLSearchParams({ loaders: JSON.stringify(['fabric']), game_versions: JSON.stringify([version]) });
    const versions = await getJson(`${API}/project/${project.id}/version?${q}`);
    const v = versions[0];
    if (!v) {
      if (depth === 0) throw new Error(`${project.title} has no Fabric version for Minecraft ${version}.`);
      return; // optional dependency we can't satisfy: skip it
    }
    const file = v.files.find((f) => f.primary) || v.files[0];
    onProgress?.(`Downloading ${project.title}`);
    await download(file.url, path.join(modsDir, file.filename));
    manifest[project.id] = { file: file.filename, title: project.title, icon: project.icon_url || '', slug: project.slug };
    result.installed.push(project.title);

    for (const dep of v.dependencies || []) {
      if (dep.dependency_type === 'required' && dep.project_id) await add(dep.project_id, depth + 1);
    }
  }

  await add(projectId, 0);
  writeManifest(modsDir, manifest);
  return result;
}

/** Everything in the mods folder: mods installed from the browser, plus jars you dropped in yourself. */
function listInstalled(modsDir) {
  const manifest = readManifest(modsDir);
  let managedByPack = {};
  try { managedByPack = JSON.parse(fs.readFileSync(path.join(modsDir, '.yns-managed.json'), 'utf8')); } catch {}
  const packFiles = new Set(Object.values(managedByPack));
  const byFile = new Map(Object.entries(manifest).map(([id, m]) => [m.file, { id, ...m }]));
  let files = [];
  try { files = fs.readdirSync(modsDir).filter((f) => f.endsWith('.jar') && !packFiles.has(f)); } catch {}
  return files.map((f) => byFile.get(f) || { id: null, file: f, title: f.replace(/\.jar$/, ''), icon: '', manual: true });
}

function remove({ modsDir, file }) {
  if (!file || file.includes('/') || file.includes('\\') || !file.endsWith('.jar')) throw new Error('Bad file name');
  fs.rmSync(path.join(modsDir, file), { force: true });
  const manifest = readManifest(modsDir);
  for (const [id, m] of Object.entries(manifest)) if (m.file === file) delete manifest[id];
  writeManifest(modsDir, manifest);
}

module.exports = { search, install, listInstalled, remove };
