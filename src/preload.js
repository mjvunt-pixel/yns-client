const { contextBridge, ipcRenderer } = require('electron');

const on = (channel) => (cb) => {
  const handler = (_e, data) => cb(data);
  ipcRenderer.on(channel, handler);
  return () => ipcRenderer.removeListener(channel, handler);
};

contextBridge.exposeInMainWorld('yns', {
  shaderList: () => ipcRenderer.invoke('graphics:shaders'),
  minimize: () => ipcRenderer.send('win:minimize'),
  maximize: () => ipcRenderer.send('win:maximize'),
  close: () => ipcRenderer.send('win:close'),

  init: () => ipcRenderer.invoke('app:init'),
  login: () => ipcRenderer.invoke('auth:login'),
  restore: () => ipcRenderer.invoke('auth:restore'),
  logout: () => ipcRenderer.invoke('auth:logout'),
  versions: () => ipcRenderer.invoke('versions:list'),
  saveSettings: (s) => ipcRenderer.invoke('settings:save', s),
  openFolder: (which) => ipcRenderer.invoke('folder:open', which),
  launch: () => ipcRenderer.invoke('game:launch'),
  searchMods: (opts) => ipcRenderer.invoke('modrinth:search', opts),
  installMod: (id) => ipcRenderer.invoke('modrinth:install', id),
  installedMods: () => ipcRenderer.invoke('mods:installed'),
  removeMod: (file) => ipcRenderer.invoke('mods:remove', file),
  onModProgress: on('mods:progress'),

  onProgress: on('launch:progress'),
  onLog: on('game:log'),
  onStarted: on('game:started'),
  onClosed: on('game:closed')
});
