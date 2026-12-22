# Sculpt

> [!WARNING]
> Most of this plugin was generated with AI. Review it, test it, and back up your data before using it on a production server.

Sculpt is a Paper plugin that lets players turn blocks into editable voxel sculptures. A block can be divided into `1×1×1`, `2×2×2`, `4×4×4`, `8×8×8`, or `16×16×16` cells; players can remove, restore, extend, and mix those cells, then save their work as blueprints.

This README is split into a [player guide](#for-players) and an [administrator guide](#for-administrators). The commands available to a player always depend on the permissions granted by the server. Run `/sculpt help` in game to see the commands you may use.

## For Players

### Quick start

1. Run `/sculpt` to open the Sculpt menu, then choose **Enter editor**. You can also run `/sculpt edit`, or take the **Sculpt Knife** from the menu and right-click it.
2. Your hotbar turns into a tool palette. Your real items are safe; they come back when you leave.
3. Scroll or press `1`–`9` to choose a tool. Look at a block: a preview shows exactly what the tool will change.
4. Left-click for the tool's main action and right-click for its second action.
5. Press `Shift` + `Q` to undo, and `Shift` + `F` to leave the editor.

Previews are only sent to you and change nothing. The world only changes when you confirm with a click, and every change can be undone.

### Controls

The same keys work for every tool:

| Input | Result |
| --- | --- |
| Scroll or `1`–`9` | Choose a tool. |
| Left-click | The tool's main action. |
| Right-click | The tool's second action or confirmation. |
| `Shift` + scroll | Adjust the tool: what Sculpt draws, brush radius, shape thickness, or rotation. |
| `Shift` + right-click | Open the tool's settings. |
| `F` | Cycle through your permitted resolutions. |
| `Shift` + `F` | Leave the editor. |
| `Q` | Cancel what the tool is doing, such as a selection or unfinished shape. |
| `Q` twice quickly | Drop everything the tool is holding at once, such as every control point of a shape. |
| `Shift` + `Q` | Undo your last edit. |
| Middle click | Use the material under the cursor. |

The action bar shows the current tool, resolution, and material. A boss bar shows the progress of large edits.

You can target cells behind holes in a sculpture. At `1×1×1`, whole blocks are edited instead of cells.

### Tools

| Slot | Tool | Left-click | Right-click |
| --- | --- | --- | --- |
| 1 | Sculpt | Remove the targeted cell, or draw a box, arc, or arc surface to remove. | Place a cell in front of the targeted face, or draw a box, arc, or arc surface to add. |
| 2 | Brush | Carve a sphere or cube of cells. | Add material in a sphere or cube. |
| 3 | Smooth | Round off spikes and corners and fill pits. | Same as left-click. |
| 4 | Paint | Pick the targeted material. | Repaint cells without changing the shape. |
| 5 | Select | Set the two corners of a box of cells. | Open the selection actions. |
| 6 | Transform | Grab the handle under the cursor, then left-click again to release it. | Apply the pending move, rotation, or mirror. |
| 7 | Shape | Add a control point, or grab and drag an existing one. `Shift` + left-click starts the next surface line, on a block or in the air. | Build the previewed shape. |
| 8 | Blueprint | Choose a blueprint. | Preview the paste; right-click the same spot again to paste. |
| 9 | Settings | Open the material palette. | Open the editor settings. |

**Drawing with the Sculpt tool.** Left-click always removes and right-click always places. `Shift` + scroll (or `Shift` + right-click) chooses what the clicks draw:

| Form | Clicks with the same button | Result |
| --- | --- | --- |
| Single cell | 1 | One cell per click. This is the default. |
| Box | 2: both corners | A solid box. `Shift` + scroll after the first corner sets its depth: out of the clicked face when placing, into it when removing. |
| Arc | 3: start, end, height | A circular arc. Move your view to bend it; close to a semicircle it snaps to an exact one. |
| Arc surface | 4: start, end, height, length | The arc swept sideways, such as a vault or a curved wall. |

The drawing is previewed until the last click, and nothing changes before that. Points can also be set in the air, on a plane through the points already drawn: look horizontally for an upright arc and downwards for a flat one. `Shift` + scroll sets the thickness of arcs while drawing. `Q` takes back the last point, and the other mouse button cancels the drawing. Holding a button counts as one click.

Everything except the single cell needs the `sculpt.editor.draw` permission.

**Materials.** The editor keeps a palette of nine materials. Middle-click a block or cell to use its material, choose one in the palette (Settings tool, left-click), or pick one with the Paint tool. The material is shown in the action bar.

**Selection actions.** With a selection, right-click with the Select tool to delete, fill, or repaint it, replace its material while keeping the visible shape, restore automatic lighting, change its fill mode, or save it as a blueprint.

**Transform.** A gizmo sits at the center of the selection with a handle for each action: three arrows for axis moves, a square for free movement in the horizontal plane, a ring for rotation, and a cube on each horizontal axis for mirroring. Left-click grabs the handle under the cursor and it follows your view until you left-click again, so looking around never moves the selection on its own. Only movement along the handle you grabbed counts, which is why a drag stays on its axis. Handles are a fixed size, so they never move on their own as you walk; the hovered handle brightens.

`Shift` + scroll cycles the rotation snap step (90°, 45°, 15°, 5°, 1°, then free), `Shift` freezes an active drag, `Q` resets it, and right-click applies it. Rotating by a whole quarter turn is exact; any other angle resamples the destination so the result has no holes. `Shift` + right-click opens the dialog, which chooses between moving and copying.

**Smoothing.** `Shift` + right-click with the Smooth tool sets the brush radius, its sphere or cube shape, and the number of smoothing passes. Each pass repeats the majority filter on the result of the previous one, so a rough surface keeps rounding instead of stopping after a single cell of change. The result is still applied as one undoable edit.

**Shapes.** Choose a shape type in the Shape tool settings (`Shift` + right-click). You can also set the thickness, hollow spheres and cylinders, and carving instead of adding. The preview updates live while you add or drag points.

A surface is drawn one line at a time: left-click to add the points of the current line, then press `Shift` + left-click to start the next one. The `Shift` click works in the air as well as on a block, so you do not have to find something to aim at. Every line is smoothed with a spline, and the strips between consecutive lines are swept into a single surface that passes through all of them, so line A, then B, then C gives a surface from A through B to C. A single line is a complete shape on its own: it is built as the curve through its points, so two or more points are enough to right-click and build. `Q` removes the last point, or the last line once it is empty; press `Q` twice quickly to drop the whole surface at once.

| Shape | Points | Result |
| --- | --- | --- |
| Plane | 3 or more | A multi-angle plane joined as a fan from the first point. Three points form a triangle at any angle; four points form a quad, which may be folded. |
| Surface | 2 or more lines of 2 or more points | A surface lofted through the lines in order. Two points per line stay straight; more curve the line. |
| Curve | 2 or more | A beam or smooth curve passing through every point. |
| Sphere | 2 | A sphere around the first point, passing through the second. |
| Cylinder | 3 | A cylinder whose axis runs from the first to the second point, with the third point on its side. |

Points snap to cell centers in front of the targeted face. A shape uses at most 16 points. Building replaces air, grass, fluids, and other replaceable blocks, joins existing SculptBlocks, and can carve or extend plain full blocks. Partial blocks such as stairs and blocks with contents such as chests are left untouched.

### Settings

Open the editor settings with the Settings tool (right-click) or from the `/sculpt` menu:

| Setting | Purpose |
| --- | --- |
| Resolution | Cell size: `1`, `2`, `4`, `8`, or `16` cells per block edge. `F` cycles it too. |
| Fill mode | Physical collision inside a SculptBlock: `barrier` (one full barrier), `shulker` (collision follows the shape), or `null` (no collision). |
| Display mode | How cells are rendered: `head` (player-head textures, fewer entities, no transparency), `textdisplay` (texture pixels, including transparency), or `auto` (TextDisplay for transparent materials and heads that are not ready yet). |
| Animations | Turn preview animations on or off. |

Only the choices you have permission to use are listed. Player-head cells are always rendered as a complete texture unit and cannot be split into smaller cells.

Your settings remain associated with your UUID when you leave and rejoin during the same server process. A server restart returns them to the defaults in `config.yml`.

### Undo and redo

`Shift` + `Q` in the editor, `/sculpt undo [steps]`, and `/sculpt redo [steps]` revert and reapply your edits from every tool, blueprint pastes included. A block that someone else changed after your edit is skipped instead of being overwritten, and region protection is checked again. History is kept per player until they leave the server. Replacing a selection's material is not recorded in the history.

### Merged cells

Every edit collapses its octree before it is installed, so cells that end up identical merge back into larger cells, down to a plain vanilla block when the whole block is uniform again. Blueprint pastes and `/sculpt replace` do the same, so pasting a full block or replacing a whole shape does not leave one display entity per cell. Cells that carry their own texture are never merged.

### Player commands

| Command | Description |
| --- | --- |
| `/sculpt` | Open the Sculpt menu. |
| `/sculpt help` | Show the commands available to you. |
| `/sculpt edit [on\|off]` | Enter or leave the editor. |
| `/sculpt undo [steps]` / `/sculpt redo [steps]` | Undo or redo your recent edits. |
| `/sculpt blueprint ...` | Manage, share, and download blueprints. |

The old commands `mode`, `resolution`, `preview`, `fill`, `display`, `convert`, `replace`, `relight`, `build`, `brush`, `tool`, and `heads` were replaced by the editor. Running one of them explains where the feature moved.

### Blueprints

Blueprints can store one SculptBlock or a cuboid selection containing SculptBlocks, regular non-air blocks, their `BlockData`, relative positions, and empty space. Container contents and block-entity data are not stored.

1. In the editor, use the Select tool to select a box, right-click, and choose **Save as blueprint**.
2. Use the Blueprint tool to choose a blueprint, preview it in the world, and paste it with two right-clicks on the same spot.

Common blueprint commands:

| Command | Description |
| --- | --- |
| `/sculpt blueprint list [--public] [--page <n>]` | List your blueprints. |
| `/sculpt blueprint save <name> [--public]` | Save the current selection. |
| `/sculpt blueprint rename <old> <new>` | Rename a blueprint. |
| `/sculpt blueprint delete <name>` | Delete a blueprint. |
| `/sculpt blueprint give <name>` | Receive a blueprint item that can be right-clicked to paste. |
| `/sculpt blueprint bind <name>` | Bind a blueprint to the held item. |
| `/sculpt blueprint unbind` | Remove the blueprint binding from the held item. |
| `/sculpt blueprint settings` | Change your default paste settings. |
| `/sculpt blueprint publish <name> [--visibility <mode>]` | Publish to SculptWeb. |
| `/sculpt blueprint unpublish <name\|UUID>` | Remove a previously published SculptWeb copy. |
| `/sculpt blueprint download <url>` | Download from an administrator-approved SculptWeb domain. |
| `/sculpt blueprint export <name>` / `import <file>` | Export or import a server-side blueprint file. |

Blueprint paste options can control air, overwriting, adhesion, rotation, and mirroring. Pastes from blueprint items can be undone as well.

## For Administrators

### Requirements

- Paper 1.21.11 or a compatible fork
- Java 21 or newer
- [PacketEvents](https://github.com/retrooper/packetevents) 2.14.0 or newer, for the editor
- Optional: WorldEdit or FastAsyncWorldEdit (FAWE)
- Optional for `head` rendering: matching pre-baked head packs or a MineSkin API key

Sculpt supports Folia. PacketEvents, WorldEdit, and FAWE are soft dependencies. Without PacketEvents, Sculpt logs a warning and the editor is unavailable; undo, redo, blueprint, and administrative commands, and existing SculptBlocks, keep working.

### Installation

1. Download the latest `Sculpt-*.jar` from the [Releases page](https://github.com/TWME-TW/SculptPlugin/releases).
2. Put the JAR and PacketEvents in the server's `plugins/` directory.
3. Start the server once to create `plugins/Sculpt/`.
4. Install head packs or configure runtime baking if you want `head` rendering or want `auto` to switch opaque cells to heads.
5. Restart the server and run `/sculpt admin status` to confirm that Sculpt is ready.

On its first start, Paper downloads `sqlite-jdbc` to the server's `libraries/` cache. The server therefore needs access to Maven Central for that first download; later starts reuse the local cache.

### Textures and `.sbh` head packs

`head`, `textdisplay`, and `auto` share the vanilla model and texture cache, but they render cells differently:

- `head` reads pre-baked player-head textures.
- `textdisplay` renders cached vanilla texture pixels directly, including alpha transparency.
- `auto` chooses TextDisplay for transparent materials and missing opaque head textures, then replaces ready opaque cells with heads.

Install one administrator-provided head-pack file per resolution at:

```text
plugins/Sculpt/
├── config.yml
├── heads/
│   ├── heads-2.sbh
│   ├── heads-4.sbh
│   └── heads-16.sbh
├── cache/
│   └── heads.sqlite
├── lang/
├── blueprints/
└── non-bakeable-blocks.txt
```

Sculpt only reads `.sbh` files; it never creates, exports, or overwrites them. To obtain `.sbh` head-pack files, contact `twme` on Discord.

`cache/heads.sqlite` is managed by Sculpt and stores runtime-generated texture information. Do not edit or distribute it as a replacement for a head pack.

Alternatively, configure `runtimeBaking.mineskin.apiKey` in `plugins/Sculpt/config.yml`. The default API endpoint is `https://api.mineskin.org`; set `runtimeBaking.mineskin.apiUrl` only to a trusted HTTPS-compatible endpoint. A runtime-baking API key must be kept private.

### WorldEdit and FAWE integration

Sculpt automatically integrates with WorldEdit when it is installed. For FAWE, allow Sculpt's paste-tracking extent in `plugins/FastAsyncWorldEdit/config.yml`:

```yaml
extent:
  allowed-plugins:
    - com.example.ExistingPlugin
    - dev.twme.sculpt.integration.SculptPasteExtent
```

Keep existing entries. FAWE checks the full class name, not the plugin name; use `dev.twme.sculpt.integration.SculptPasteExtent` exactly.

### Permissions

Permissions default conservatively. Grant only the nodes appropriate for each group; do not grant `sculpt.command.*` or `sculpt.editor.*` to ordinary players unless you intend to grant their full scope.

| Need | Permission nodes |
| --- | --- |
| Enter the editor (default: everyone) | `sculpt.command.edit` |
| Undo and redo your own edits (default: everyone) | `sculpt.command.undo` |
| Editor tools | `sculpt.editor.<sculpt\|brush\|smooth\|paint\|select\|transform\|shape\|blueprint>`; Sculpt and Paint default to everyone, the others to operators. The Settings tool needs no permission. |
| Draw boxes, arcs, and arc surfaces with the Sculpt tool (default: operators) | `sculpt.editor.draw` |
| Resolutions | `sculpt.command.resolution.<1\|2\|4\|8\|16>` |
| Fill modes | `sculpt.command.fill.<barrier\|shulker\|null>` |
| Display modes | `sculpt.command.display.<head\|textdisplay\|auto>` |
| Selection actions: change fill, replace material, restore lighting | `sculpt.command.convert`, `sculpt.command.replace`, `sculpt.command.relight` |
| Blueprints | Grant the required `sculpt.command.blueprint.<operation>` nodes |
| Browse head textures from the menu | `sculpt.command.heads` |
| Bypass region-protection build checks | `sculpt.bypass.region-protection` |
| Administrative commands | `sculpt.command.admin.*` |

`sculpt.bypass.region-protection` is intentionally separate from the command wildcards and should only be granted to trusted administrators.

### Configuration

The main configuration file is `plugins/Sculpt/config.yml`.

The current configuration schema is `configVersion: 6`, and bundled language files use `languageVersion: 6`. These values are migration markers and should not be edited manually.

| Setting | Default | Purpose |
| --- | --- | --- |
| `sculpt.defaultGridSize` | `2` | Default player resolution. |
| `sculpt.defaultFillMode` | `shulker` | Default collision strategy. |
| `sculpt.defaultDisplayMode` | `auto` | Default cell-rendering strategy. |
| `sculpt.maxActiveBlocks` | `-1` | Server-wide SculptBlock limit; `-1` is unlimited. |
| `sculpt.convertNormalBlocks` | `true` | Let editor tools convert supported normal blocks into SculptBlocks. |
| `storage.autoSaveIntervalSeconds` | `300` | Interval for saving dirty SculptBlock data. |
| `rendering.textDisplay.maxEntitiesPerBlock` | `4096` | Safety limit for TextDisplay entities per SculptBlock. |
| `regionOperations.replace.maxVolume` | `32768` | Maximum world-block volume for `/sculpt replace`. |
| `regionOperations.replace.maxGeneratedLeaves` | `131072` | Safety budget for partial-shape replacement output. |
| `editor.reach` | `6.0` | How far, in blocks, editor tools reach. |
| `editor.previewBudget` | `1024` | Maximum preview entities per player; larger previews are simplified. |
| `editor.animations` | `true` | Default for preview animations. |
| `editor.hudIntervalTicks` | `5` | How often the action bar is refreshed. |
| `editor.progressBarThreshold` | `64` | Edits touching at least this many blocks show a progress bar. |
| `building.maxBlocks` | `4096` | Maximum world blocks one edit may touch. |
| `building.maxCells` | `262144` | Maximum cells one edit may generate. |
| `building.maxThickness` | `16` | Largest shape thickness. |
| `building.maxTransformVoxels` | `2097152` | Largest selection, in 1/16-block voxels, that can be moved or copied. |
| `building.brush.maxRadius` | `8` | Largest brush radius in cells. |
| `building.smooth.passes` | `1` | Smoothing passes one Smooth-tool click runs. |
| `building.smooth.maxPasses` | `8` | Largest number of passes a player may choose in the Smooth tool settings. |
| `building.history.maxEntries` | `30` | Undo steps kept per player. |
| `building.history.maxBlocks` | `32768` | Block snapshots kept per player; the oldest steps are dropped first. |
| `language.default` | `en_us` | Fallback language. |
| `language.autoDetect` | `true` | Use the player's client language when possible. |
| `blueprint.enabled` | `true` | Enable the blueprint system. |
| `blueprint.selection.maxVolume` | `4096` | Maximum cuboid blueprint-selection volume. |
| `blueprint.storage.maxPerPlayer` | `100` | Blueprint limit per player. |
| `blueprint.storage.maxFolderDepth` | `3` | Maximum blueprint folder depth. |
| `blueprint.web.apiEndpoint` | SculptWeb API | SculptWeb publishing and download endpoint. |
| `blueprint.download.allowedDomains` | `sculpt-web.twme.workers.dev` | Domains accepted for blueprint downloads. |

Run `/sculpt admin reload` after changing reloadable settings. Restart the server after changing head-pack files, MineSkin settings, or `rendering.textDisplay.maxEntitiesPerBlock`.

### Region protection and backups

Before Sculpt changes a world location, it performs the same build check used for block placement. This covers every editor tool, selection actions, undo, redo, and blueprint paste operations. Region-protection plugins such as WorldGuard can therefore keep enforcing their normal rules.

Back up the complete `plugins/Sculpt/` directory and the relevant world data. SculptBlock data is stored in entity PDC data in the world; deleting the plugin directory does not remove Sculpt entities from existing worlds.

### Administrative commands

| Command | Description |
| --- | --- |
| `/sculpt admin status` | Show texture and runtime health. |
| `/sculpt admin reload` | Reload supported configuration, language, blueprint, and debug settings. |
| `/sculpt admin list [--page <n>]` | List active SculptBlocks in your current world. |
| `/sculpt admin teleport <world,x,y,z>` | Teleport to a listed SculptBlock location. |

### Build from source

Sculpt requires JDK 21 and Maven:

```bash
git clone https://github.com/TWME-TW/SculptPlugin.git
cd SculptPlugin
mvn -B verify
```

The built plugin is written to `target/Sculpt-*.jar`.

### Integration tests

`integration/paper-plugin` is a probe plugin that inspects Sculpt's state over a command, and `integration/mineflayer` drives a real client against a real server. The scripts in that directory download Paper (and the editor plugin they need), start a server, and run their test:

```bash
integration/mineflayer/run-e2e.sh                 # WorldEdit/FAWE paste detection
integration/mineflayer/run-folia-blueprint-e2e.sh # Folia region ownership
integration/mineflayer/run-gizmo-e2e.sh           # transform gizmo picking and dragging
integration/mineflayer/run-draw-e2e.sh            # boxes, arcs, and arc surfaces with real clicks
integration/mineflayer/run-shape-e2e.sh           # one-line surfaces and Shift + left-click in the air
```

They need Node 22+, `jq`, and network access on the first run to fetch the server jars. Set `SCULPT_E2E_KEEP_SERVER=true` to keep the temporary server for inspection.

## License

Copyright 2026 TWME-TW

Sculpt is licensed under the [Apache License 2.0](LICENSE). See [NOTICE](NOTICE) for attribution information.
