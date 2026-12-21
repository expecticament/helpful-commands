<p align="center">
    <img alt="Helpful Commands Banner" src="assets/banner.png">
</p>

<p align="center">
  <strong>A feature-rich Minecraft mod that adds useful commands to improve gameplay and server management.<br>Interactive and easy to configure, with flexible permission support.</strong>
</p>

<p align="center">
    <a href="https://helpfulcommands.expecticament.com"><img alt="documentation" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy/documentation/ghpages_vector.svg"></a>
    <a href="https://github.com/expecticament/helpful-commands"><img alt="github" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy-minimal/available/github_vector.svg"></a>
    <a href="https://modrinth.com/mod/helpful-commands"><img alt="modrinth" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy-minimal/available/modrinth_vector.svg"></a>
    <a href="https://www.curseforge.com/minecraft/mc-mods/helpful-commands"><img alt="curseforge" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy-minimal/available/curseforge_vector.svg"></a>
    <a href="https://ko-fi.com/expecticament"><img alt="kofi" height="56" src="https://cdn.jsdelivr.net/npm/@intergrav/devins-badges@3/assets/cozy-minimal/donate/kofi-singular_vector.svg"></a>
</p>

***

## ✨ Features

- **Lots of new commands:** everything from social and fun commands to powerful management tools.
- **Interactive feedback:** hover over highlighted text for additional information or click to perform actions.
- **Flexible permissions:** control access to individual commands and arguments.
- **Entity selectors:** target individual players or other entities.
- **Warps:** create, manage and restrict access to global teleportation points.
- **Homes:** set, manage and teleport to personal locations.
- **Inventory management:** view and edit inventories and Ender Chests, even when players are offline.
- **Modules:** enable or disable groups of features.
- **In-game configuration:** customize settings and adjust limits directly in-game.
- **Server-side:** players can join your server without installing the mod.

## ⌨️ Commands

Use `/hc commands` to browse available commands in-game, view descriptions and aliases.

| Category | Commands |
|---|---|
| General | `/helpfulcommands` (`/hc`) |
| Abilities | `/fly`, `/god`, `/speed`, `/reach` |
| Inventory | `/hat`, `/echest`, `/invsee`, `/more`, `/rename`, `/repair`, `/smelt`, `/disenchant` |
| Teleportation | `/home`, `/homes`, `/warp`, `/warps`, `/tpa`, `/tpahere`, `/tpaccept`, `/tpdeny`, `/tpcancel`, `/jump`, `/dimension`, `/spawn`, `/deathpos` |
| Entities | `/coords`, `/gm`, `/heal`, `/feed`, `/dmg`, `/ignite`, `/extinguish`, `/near` |
| World | `/day`, `/night`, `/killitems`, `/lightning`, `/explosion`, `/fireball` |
| Fun | `/coinflip` |

> Some commands belong to modules that are disabled by default.

> See the [documentation](https://helpfulcommands.expecticament.com/) for the complete command reference, arguments, and permissions.

## 📦 Installation

| Mod loader  | Required dependencies  |
|---|---|
| Fabric | [Fabric API](https://modrinth.com/mod/fabric-api) |
| NeoForge | None |

- **Singleplayer:** place the mod in your client's `mods` folder.
- **Server:** place the mod in your server's `mods` folder. Players don't need to install it.

You can download the mod from [Modrinth](https://modrinth.com/mod/helpful-commands), [CurseForge](https://www.curseforge.com/minecraft/mc-mods/helpful-commands), or [GitHub Releases](https://github.com/expecticament/helpful-commands/releases).

## 🖼️ Screenshots
<p align="center">
    <img alt="Paginated /help command list" src="assets/command-list.png" width="49%">
    <img alt="Argument descriptions" src="assets/warp.png" width="49%">
    <img alt="Mod attribution with a homepage link" src="assets/about.png" width="49%">
    <img alt="Mod attribution with a homepage link" src="assets/feedback.png" width="49%">
</p>

## ❓ FAQ

**If Helpful Commands is installed on a server, do players also need to install it?**<br>
No. Helpful Commands is a server-side mod.

**Does it work in singleplayer?**<br>
Yes.

**Do I need LuckPerms?**<br>
No. Helpful Commands uses vanilla permission levels by default.
But it is recommended to install LuckPerms on your server for more flexible permission control and meta support.

**Can I include it in a modpack?**<br>
Yes. No need to ask for permission.

## 🔨 Building from source

Requirements: a compatible JDK (see `java_version` in `gradle.properties`). [Eclipse Temurin](https://adoptium.net/) is recommended.

```bash
./gradlew build
```

Where to find the JARs:

| Module | Output |
|---|---|
| API | `api/build/libs/` |
| Fabric | `fabric/build/libs/` |
| NeoForge | `neoforge/build/libs/` |
