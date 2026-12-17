# YNS Client

A custom Minecraft: Java Edition launcher with a sleek dark UI, Microsoft account login,
one-click Fabric + performance mods, and automatic Java management.

![Home](screenshots/home.png)

## Features
- **YNS HUD** (in game, Minecraft 1.21.11): press **Right Shift** to open the HUD menu. Toggle and drag
  FPS, CPS, Ping, Coordinates (with direction + biome), Speed, Clock, Memory, Server, Keystrokes, Armor and Potions.
  You can change the menu key from the same menu.
- **Team HUD**: see every teammate's name, coordinates, direction arrow + distance (or which dimension
  they're in), health and a "no totem" warning. Everyone on the team uses YNS Client, the same team
  server and the same secret team code (Right Shift → Team settings...).
- **Microsoft sign-in**: uses Microsoft's official login page. Your password never touches the launcher.
  Your session is remembered and encrypted with your OS keychain (Windows DPAPI / macOS Keychain / libsecret).
- **Every release version** from 1.8 to the latest, loaded live from Mojang.
- **YNS mod pack** (Fabric): Sodium, Lithium, FerriteCore, Iris, Mod Menu, AppleSkin and Fabric API,
  downloaded from Modrinth for the version you picked. Toggle mods on the Mods page.
- **Java handled for you**: downloads the right Eclipse Temurin runtime (8 / 17 / 21) on first launch.
- Separate game folder per version, so mods for different versions never clash.
- RAM slider, game resolution, "hide launcher while playing", custom Java path, and a live console.

## Run it
You need [Node.js](https://nodejs.org) 18 or newer.

```bash
npm install
npm run build-hud   # once: builds the YNS HUD mod (downloads its own JDK + Gradle, takes a few minutes)
npm start
```

## Build an installer (.exe / .dmg / AppImage)
```bash
npm run dist
```
The installer appears in `dist/`. Build on the OS you're targeting (build the Windows .exe on Windows).

## Where things live
| What | Where |
|---|---|
| Game files, Java, instances | `%APPDATA%\.ynsclient` (Windows) · `~/Library/Application Support/.ynsclient` (macOS) · `~/.config/.ynsclient` (Linux) |
| Your mods for a version | `.ynsclient/instances/<version>-fabric/mods` (or use **Open mods folder**) |
| Settings + saved login | the app's userData folder, `yns-store.json` |

Mods you add yourself to a mods folder are left alone. YNS only adds and removes the mods it manages.

## Customize
- **Branding / colors**: `src/renderer/styles.css` (see `:root` variables) and `src/renderer/icon.png`.
- **Mod pack**: edit `MOD_CATALOG` in `src/lib/mods.js`. Use any Modrinth project slug.
- **Default settings**: `src/lib/store.js`.

## Project layout
```
src/main.js          Electron main process: login, launching, IPC
src/preload.js       Safe bridge between UI and main process
src/lib/java.js      Java runtime auto-download
src/lib/fabric.js    Fabric loader install
src/lib/mods.js      Mod catalog + Modrinth sync
src/renderer/        The UI (HTML/CSS/JS)
hud-mod/             YNS HUD Fabric mod (Java). Elements live in hud-mod/src/main/java/dev/yns/hud/element
scripts/build-hud.js Builds the mod into src/bundled/yns-hud.jar
```

Built on [minecraft-launcher-core](https://github.com/Pierce01/MinecraftLauncher-core) and
[msmc](https://github.com/Hanro50/MSMC). Not affiliated with Mojang or Microsoft.

## Download (GitHub)
Push this project to GitHub, then open the **Actions** tab → **Build YNS Client** → **Run workflow**.
After about 10 minutes the **Releases** page has a Windows installer (`YNS-Client-Setup-1.0.0.exe`),
Mac `.dmg` files and a Linux `.AppImage`. Pushing a tag like `v1.0.1` makes a new release too.

## Team server
The Team HUD needs a small relay server (in `team-server/`) that every teammate connects to.
Free hosting on Render: sign in at render.com → **New** → **Blueprint** → pick this GitHub repo.
It reads `render.yaml` and gives you an address like `yns-team-server.onrender.com`; put that in
Team settings. Free servers sleep when nobody is online, so the first connect can take about a minute.
Run it yourself instead with `cd team-server && npm install && npm start` (port 8080).
Only teammates with your team code see your position. Check your server's rules before sharing coordinates.
