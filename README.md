# ParkCore

All-in-one theme park management plugin for **Paper 1.21+** (Java 21).

Fork of [NDGwebdesign/ParkCore](https://github.com/NDGwebdesign/ParkCore) with security hardening, UUID-based rank persistence, full GUI permission/filter/search wiring, WorldEdit-optional audio regions, persistent attraction status signs, and Paper 1.21 Adventure API compliance.

## Requirements

- **Server:** Paper `1.21.4` or newer (`api-version: 1.21`)
- **Java:** Java 21
- **Optional Plugins:**
  - `WorldEdit` (for `/parkcore audio region worldedit ...`)
  - `RideOperate` (for optional ride control panel creation prompts)

## Features

- **Attractions & Status Signs**
  - Group attractions by park region (`attractions.yml`), with statuses `open`, `closed`, `maintenance`, and `testing`.
  - Automatic warp creation on attraction creation and paginated Attractions GUI for visitors.
  - Persistent in-world status signs (`[parkcore]` / `attraction` / `<name>`) that update live on status changes and unregister when broken.
  - Optional `RideOperate` chat confirmation prompt when creating an attraction.
- **Web Audio Client & Cuboid Audio Regions**
  - Per-player UUID session token URLs (`/audio` or `/parkcore audio`) with clickable links on join.
  - World-indexed cuboid audio regions (`audio.yml`) created via `pos1`/`pos2` or WorldEdit selection, supporting direct `.mp3`/`.ogg`/`.wav` URLs and YouTube links with optional looping.
  - Triggers companion web server endpoints (`GET /api/play.php` and `GET /api/stop.php`) with optional `X-API-Key` authentication when entering/leaving regions (including teleport and world changes).
- **Rank & Permission Manager**
  - Ranks and inheritance stored in `Ranks/ranks.yml`; player assignments stored by UUID in `Ranks/players.yml` (with automatic migration from legacy username entries).
  - Live `PermissionAttachment` updates on promotion, demotion, permission toggles, and reloads, with full cleanup on disconnect.
  - In-game GUIs for assigning ranks, toggling permissions (showing direct vs inherited states), filtering permissions by plugin prefix, and searching permissions via chat.
- **Park Menu, Warps & Gamemode Shortcuts**
  - Customizable `Menu/menu.yml` opened via the tagged Park Menu Nether Star (given on join without overwriting occupied slots).
  - `/warp` management with tab completion and `/gmc`, `/gms`, `/gma`, `/gmsp` shortcuts.
- **External TCP API**
  - Optional loopback-bound TCP socket server (`api.enabled: false` by default) for external websites or dashboards (`PING`, `GET_ATTRACTIONS`).

## Building

```bash
mvn clean package
```

The compiled plugin JAR is written to `target/ParkCore-1.0.jar`.

## Commands

| Command | Description | Permission |
| --- | --- | --- |
| `/parkcore help` | Show available commands | - |
| `/parkcore info` | Show plugin version, counts, and hook status | - |
| `/parkcore reload` | Reload all configs, regions, attractions, warps, ranks, and API server | `parkcore.reload` |
| `/parkcore att create <region> <name>` | Create an attraction and matching warp | `parkcore.attraction` |
| `/parkcore att delete [region] <name>` | Delete an attraction and its warp | `parkcore.attraction` |
| `/parkcore att status <name> <open\|closed\|maintenance\|testing>` | Update status, broadcast update, and refresh status signs | `parkcore.attraction` |
| `/parkcore rank create <name>` | Create a rank | `parkcore.rank.create` |
| `/parkcore rank delete <name>` | Delete a rank (cannot delete `visitor`) | `parkcore.rank.delete` |
| `/parkcore rank set <player> <rank>` | Assign a rank to a player | `parkcore.rank.set` |
| `/parkcore rank info <player>` | Inspect a player's rank and effective permissions | `parkcore.rank.info` |
| `/parkcore rank gui <player>` | Open the Rank GUI for an online player | `parkcore.rank.gui` |
| `/parkcore rank perm <add\|remove> <rank> <perm>` | Add or remove a direct permission on a rank | `parkcore.rank.permission` |
| `/audio` or `/parkcore audio` | Get clickable web audio client link | `parkcore.audio.use` |
| `/parkcore audio play <url>` | Play an ad-hoc audio URL for yourself | `parkcore.audio.play` |
| `/parkcore audio playregion <region> <url>` | Temporarily override audio for players in a region | `parkcore.audio.admin` |
| `/parkcore audio region <pos1\|pos2\|create\|worldedit\|delete\|list>` | Manage cuboid audio regions | `parkcore.audio.admin` |
| `/warp [name]` | List warps or teleport to a warp | `parkcore.warp.use` |
| `/warp create <name>` | Create a warp at your location | `parkcore.warp.create` |
| `/warp delete <name>` | Delete a warp | `parkcore.warp.delete` |
| `/gmc`, `/gms`, `/gma`, `/gmsp` | Switch gamemode | `parkcore.gm.<mode>` |

## Permissions

- `parkcore.admin` (default: `op`) - grants all administrative, attraction, sign, warp, rank, gamemode, reload, and audio admin permissions.
- `parkcore.visitor` (default: `true`) - grants `parkcore.warp.use` and `parkcore.audio.use`.
- `parkcore.admin.gui` (default: `op`) - access to the Admin Menu GUI.
- `parkcore.sign.create` (default: `op`) - create `[parkcore]` attraction status signs.

## Configuration (`config.yml`)

```yaml
api:
  enabled: false
  host: "127.0.0.1"
  port: 8080
  key: "CHANGE-ME"
  max_connections: 16
  socket_timeout_ms: 5000

audio:
  web_url: "http://localhost:3000"
  api_key: ""
  debug: false
  connect_timeout_ms: 3000
  read_timeout_ms: 10000
  playregion_restore_seconds: 30
  send_join_message: true
  join_message: "&aConnect to audio server: &e{audio_url}"
```

### External TCP API Protocol

Enable `api.enabled: true` and set a strong non-default `api.key` (the server refuses to start with placeholder keys such as `CHANGE-ME`, `your-api-key-here`, or `secret`).

Send two newline-terminated UTF-8 lines per connection:

1. `<api_key>`
2. `PING` or `GET_ATTRACTIONS`

Responses:
- `OK PONG`
- `OK [{"name":"...","region":"...","status":"OPEN","world":"...","x":0.0,"y":0.0,"z":0.0}]`
- `ERROR <reason>`

### Audio Web Backend Endpoints

When players enter or leave audio regions, ParkCore sends asynchronous HTTP `GET` requests to `audio.web_url` (with header `X-API-Key: <audio.api_key>` if configured):

- `GET /api/play.php?token=<uuid>&url=<encoded_url>&loop=<0|1>`
- `GET /api/stop.php?token=<uuid>`

## Status Signs

Place a sign with the following lines (requires `parkcore.sign.create`):

```text
[parkcore]
attraction
<AttractionName>
```

The sign formats automatically and persists in `attractions.yml` across restarts.
