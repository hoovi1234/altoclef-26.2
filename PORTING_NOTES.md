# Porting AltoClef: Fabric 1.18.2 → Fabric 26.2

Status: **in progress.**

- ✅ Plan reviewed.
- ✅ Gradle 9.8.2 / Loom 1.19.7 on 1.18.2.
- ✅ Yarn → Mojang names on 1.18.2. It builds, and all 22 mixin targets were checked.
- ✅ Baritone hooks forward-ported to `v1.19.0` (local, see §3.2).
- ⏳ Jump to 26.2.

Baseline: `origin/main` at `af22e3b`, which matches the upstream
`gaucho-matrero/altoclef` commit. That baseline is Minecraft 1.18.2, Yarn
`1.18.2+build.3`, Loader 0.13.3, Fabric API 0.50.0, Loom 0.10-SNAPSHOT,
Gradle 7.3.3 and Java 17, with Baritone from gaucho-matrero's fork (`1.18.2`).

## 1. Target toolchain (checked 2026-12-02)

| Component | Version | Source |
|---|---|---|
| Minecraft | **26.2**, released 2026-06-16 | Mojang `version_manifest_v2.json` |
| Java | **25**: `javaVersion.majorVersion = 25` in the 26.2 version JSON | Mojang `26.2.json`. The Fabric 26.1 blog also says "requires Java 25 minimum" |
| Obfuscation / mappings | **Unobfuscated, with Mojang names.** No mappings line in `build.gradle`. The 26.2 version JSON has no `client_mappings` download. Yarn's last build is `1.21.11+build.6`, and Fabric no longer maintains Yarn. | minecraft.net article "Removing obfuscation in Java Edition", Fabric 26.1 blog, docs.fabricmc.net "Migrating Mappings" |
| Loom | Plugin `net.fabricmc.fabric-loom`, which does not remap. Pin **1.19.7**, the latest non-alpha release. The blog's minimum for 26.2 is 1.17. | maven.fabricmc.net metadata, Fabric 26.2 blog, `fabric-example-mod` branch `26.2` (`1.19-SNAPSHOT`) |
| Gradle | **9.8.2**. The blog's minimum for 26.2 is 9.5.1. | `fabric-example-mod` branch `26.2` wrapper |
| Fabric Loader | **0.20.1**, the latest stable release, listed by meta for 26.2 | meta.fabricmc.net |
| Fabric API | **0.161.0+26.2**, the newest build for 26.2 | maven.fabricmc.net, `fabric-example-mod` branch `26.2` |
| Baritone | No published build includes AltoClef's hooks (see §3). Stock `cabaletta/baritone` has branch `26.2` and tag `v1.19.0` (`9fadf7c`, mod version 1.19.0). It targets Java 25, uses Mojang names, and builds with Unimined and Gradle 8.14.4. | `cabaletta/baritone` git |

Build-script changes required by the Fabric 26.1 porting guide: the plugin id
becomes `net.fabricmc.fabric-loom`, the `mappings` line goes,
`modImplementation` becomes `implementation`, `remapJar` becomes `jar`, Java is
set to 25, and the mixin `compatibilityLevel` is raised. The old
`com.github.johnrengelman.shadow` 2.0.4 plugin doesn't work on Gradle 9. I'll
bundle Jackson with Loom's `include` (jar-in-jar) instead. The runtime result is
the same.

## 2. Existing community forks

From `gh search repos altoclef`, cross-checked with `git ls-remote` and shallow
clones. I read them only; I didn't add any as a remote.

| Fork | Targets | Assessment |
|---|---|---|
| **MiranCZ/altoclef** (99★, last push 2025-05) | 1.16.5–1.21.1, multi-version preprocessor, Yarn | This is the established maintained fork, and its own Baritone fork (`MiranCZ/baritone_altoclef`) goes up to `1.21.4`. Its behavior diverges a lot from upstream: 435 source files against 337 here, plus many task and speedrun changes. Starting from it would not keep upstream behavior. It's still Yarn and stops at 1.21.1, so it covers neither the mappings move nor 26.x. **Useful as a reference** for 1.19–1.21 API translations and for how the Baritone hooks were carried forward. |
| ran4om/kiaclef (1★) | 26.2 | A one-day port by one author (6 commits, Oct 2026) that adds features: a control panel, Litematica building, a test harness. It bundles an unverified `libs/baritone-*.jar` and reimplements the Baritone hooks as mixins into stock Baritone. Not a clean base, but its mixin targets are a useful reference. |
| smallduuude/unionclef-26.3-native | 26.3 and a `26.2` branch | One squashed commit with 746 files: a heavy rewrite (Baritone accessed through reflection, Tungsten, Cloth Config) with a bundled binary jar. Not suitable as a base. |
| chenf888/altoclef | 26.3 | One commit, an "AI-generated" port of MiranCZ's fork to 26.3. It copies `AltoClefSettings` into AltoClef but runs on stock Baritone, so most hooks would silently do nothing. Wrong version, not suitable. |

**Recommendation:** no maintained fork is a good starting point for 26.2 that
keeps upstream behavior. I'll port from upstream (this repo) and use MiranCZ's
fork and kiaclef only as read-only references when a translation is unclear.
I won't merge or cherry-pick them. If you'd rather start from MiranCZ (a smaller
jump, but different behavior), tell me and I'll re-plan.

## 3. Baritone

### 3.1 Why stock Baritone isn't enough

AltoClef needs **gaucho-matrero's Baritone fork**, not stock Baritone:

- `baritone.altoclef.AltoClefSettings` exists only in the fork. AltoClef uses it
  for protected blocks and items, `setInteractionPaused`, avoiding block breaks
  and placements, bucket and fall handling, global heuristics, and forced tools.
- The fork reads those settings in 58 places across 16 Baritone files.
- AltoClef also uses `RayTraceUtils.fluidHandling` and relies on the fork's
  per-block-type limit in `MineProcess.searchWorld`, which `BlockTracker` calls.
- AltoClef imports 28 Baritone classes, including internals (`Baritone`,
  `MineProcess`, `MovementHelper`, `CalculationContext`, `ToolSet`,
  `BlockStateInterface`). It therefore needs the **unoptimized**,
  non-ProGuarded jar.
- gaucho-matrero's fork stops at `1.19.4`, and MiranCZ's stops at `1.21.4`.

Stubbing these hooks would compile but quietly turn off AltoClef's safety
behavior, so that is not an option.

### 3.2 Decision: hooks re-applied in `hoovi1234/baritone-altoclef`

Option (a) was chosen. Branch `altoclef/26.2` is cut from `cabaletta/baritone`
tag **`v1.19.0`** (`9fadf7c`, the 26.2 release). The changes gaucho-matrero's
fork made on top of its merge base (`v1.8.3`, `8a0771e`) are re-applied as
separate commits, so they can be rebased onto later upstream tags:

| Commit (subject) | What it carries over |
|---|---|
| `altoclef: add AltoClefSettings singleton` | `baritone.altoclef.AltoClefSettings`, unchanged |
| `altoclef: honour AltoClefSettings in MovementHelper walk/break/place checks` | break/place avoidance, forced walk-on and walk-through avoidance, lava swimming, `END_PORTAL_FRAME` walkable, no tool switching while paused |
| `altoclef: honour AltoClefSettings in movement costs and execution` | `CalculationContext`, `PathNode` global heuristic, `MovementTraverse`/`Descend`/`Fall`/`Pillar`, `PathExecutor` |
| `altoclef: honour AltoClefSettings in inventory, tool and input handling` | `InputOverrideHandler`, `InventoryBehavior` (protected items, pause), `ToolSet` (forced tools) |
| `altoclef: per-block-type world search limits and mining pause` | `MineProcess.searchWorld`/`prune`, `WorldScanner` |
| `altoclef: make block raytrace fluid handling configurable` | `RayTraceUtils.fluidHandling` |
| `altoclef: default chatControl and freeLook to false` | Same defaults as the fork |
| `altoclef: add Trail anti-stuck run-away and GoalRandomSpotNearby` | Meloweh's "trail" loop breaker in the custom-goal, explore, follow, get-to-block and mine processes |
| `altoclef: don't place or move inventory in BuilderProcess while paused` | The builder's `AltoClefSettings` hooks |

Notes on the forward-port:

- Upstream Baritone now caches walkability **per block state**
  (`PrecomputedData`, added after 1.18.2). AltoClef's checks depend on the
  position, so they run *before* that cache. In 1.18.2 every query went
  through `MovementHelper`, so this keeps the old behavior.
- `InventoryBehavior`: upstream added rate-limited `requestSwapWithHotBar`. The
  fork's "only swap throwaway/pickaxe while pathing or mining" gate wraps the
  new calls.
- `MovementHelper.isWater` is carried over **verbatim**, including its operator
  precedence: still lava always counts as water, and flowing lava counts only
  when lava swimming is on. This was already the fork's behavior. It's flagged
  in §8 as a pre-existing quirk, not fixed.
- **Not carried over:** most of the fork's `BuilderProcess` rewrite (Meloweh's
  beta "build schematics for AltoClef" feature: the state stack,
  missing-material tracking, break-history limits, the `fromAltoclef`
  overloads in `IBuilderProcess`, and `distanceTrim` turned off). This AltoClef
  version never calls that API, and it would have to be rewritten against a
  much newer upstream `BuilderProcess`. AltoClef's own builder uses
  (`PlaceBlockTask`, `DestroyBlockTask`, `ClearRegionTask`) only call
  `build`, `clearArea`, `isActive` and `onLostControl`, which exist upstream.
  See §8.
- Build: `./gradlew -Pavailable_loaders=fabric :fabric:build` on JDK 25 with
  Baritone's own wrapper (Gradle 8.14.4). AltoClef uses
  `dist/baritone-unoptimized-fabric-<version>.jar`.

Status: all nine commits are ready locally and build. **Waiting for push access
to `hoovi1234/baritone-altoclef`.**

### 3.3 Proposal: how AltoClef consumes the fork (not wired in yet)

| Option | Pros | Cons |
|---|---|---|
| **Submodule + `includeBuild`** | Pinned commit and source live in this repo | **Doesn't work as is.** An included build runs on the including build's Gradle (9.8.2). Baritone's `buildSrc` fails to compile on Gradle 9 (tested), and its Unimined plugin would share the build with Loom. It would need patches to Baritone's build scripts and more rebase friction. |
| **Submodule + Baritone's own wrapper** (recommended) | Pinned commit in git; Baritone builds with its own Gradle 8.14.4 in a separate process; no auth and no third-party service; CI only needs `submodules: true` | Clean builds take about 2 minutes longer; contributors run `git submodule update --init`; the build needs Baritone's repositories (Fabric, Forge, Sponge, Parchment, Impact, babbaj, MultiMC, BetaCraft) |
| **JitPack** | No local Baritone build | Third-party service on the critical path; JDK 25 support and Baritone's multi-loader build on JitPack are unverified (jitpack.io is unreachable from here); slow, flaky first builds |
| **GitHub Packages** | Real Maven coordinates, built once by the fork's CI | GitHub's Maven registry needs a token **even to read public packages**, so every contributor and this repo's CI need a PAT with `read:packages`; the fork needs a publish workflow |

**Recommendation: git submodule at `deps/baritone`, pinned to a commit on
`altoclef/26.2`, built with Baritone's own wrapper.** A small Gradle `Exec`
task in AltoClef runs `./gradlew -Pavailable_loaders=fabric :fabric:build`
inside the submodule. AltoClef then compiles against the unoptimized jar and
`include`s it, so it ships jar-in-jar exactly as today. The existing
`-Paltoclef.development` switch keeps pointing at a local checkout for anyone
hacking on Baritone. (`deps/` is used because `baritone/` is already
git-ignored for that development flow.)

## 5. API areas expected to break

| Area | Affected code (the 20 mixins are listed in `altoclef.mixins.json`) |
|---|---|
| Yarn → Mojang names | Every file (`MinecraftClient`→`Minecraft`, `ClientPlayerEntity`→`LocalPlayer`, `ScreenHandler`→`AbstractContainerMenu`, …) |
| NBT → data components (1.20.5), data-driven enchantments (1.21), `ItemStackTemplate` (26.1) | `ItemHelper`, `StorageHelper`, the armor, tool and enchantment checks, potion handling, item-target matching |
| Registries (`Registry.ITEM`→`BuiltInRegistries`), renamed or removed items and blocks (e.g. `GRASS`→`SHORT_GRASS`), 26.2 `BlockIds`/`ItemIds` | `ItemHelper`, `TaskCatalogue`, `CataloguedResources.txt`, block lists |
| Chat (signed chat in 1.19+, `sendChat`/`sendCommand`) | `ChatInputMixin`, `ChatReadMixin`, Butler whisper parsing, `@` command interception |
| HUD and rendering (`GuiGraphics`, `HudRenderCallback` removed in 26.1, Blaze3D only) | `GameOverlayMixin`, `ClientUIMixin`, the task-list overlay |
| 26.2 GUI reorganization (`Minecraft.gui.setScreen()`, screen access moved) | `ClientOpenScreenMixin`, every `currentScreen`/`setScreen` use |
| Container menus, `ClickType`, recipe book (1.21.2+ recipes are no longer synced to the client) | `SlotClickMixin`, `AbstractFurnaceScreenHandlerAccessor`, `SlotHandler`, the crafting and furnace tasks |
| Block interaction and breaking | `ClientBlockBreakMixin`/`Accessor`, `ClientInteractWithBlockMixin`, `ClientPlayerInteractionAccessor`, `BlockModifiedByPlayerMixin`, `WorldBlockModifiedMixin` |
| Entities, damage sources (1.19.4), attributes as `Holder`s | `EntityAccessor`, `PersistentProjectileEntityAccessor`, `PlayerCollidesWithEntityMixin`, mob-defense chains |
| Networking, chunk loading, ticks | `ClientConnectionAccessor`, `LoadChunkMixin`, `ClientTickMixin`, `EntryMixin` |
| Gameplay changes that may affect behavior | Netherite needs an upgrade smithing template (1.20), along with other recipe and loot changes. I'll keep the original logic and record any visible effect as a known issue. |

## 6. Verification plan

- Run `./gradlew build` on JDK 25 (`openjdk-25-jdk-headless` is available
  through apt in this container) and get the CI workflow passing on `port/26.2`.
- Try `runClient` headless with Xvfb and Mesa (llvmpipe). If it starts, test
  `@help`, `@get dirt` and `@goto` in a singleplayer world, possibly driven by
  Fabric API's client game-test module. If it can't run here, I'll say so below
  rather than claim it works.

## 7. Environment notes

This session runs in the personal cloud environment `altoclef-26.2`, created
during this port because the Default environment blocked all of these hosts.
Allowed hosts:

- Fabric: maven, meta, docs
- Mojang: piston, launcher meta, libraries, resources; minecraft.net
- Baritone's build: wagyourtail, spongepowered, minecraftforge, parchmentmc,
  impactdevelopment, babbaj, multimc, betacraft
- `gaucho-matrero.github.io`, for the 1.18.2 Baritone jar used during the
  mappings step
- JDK 25 comes from Ubuntu's `openjdk-25-jdk-headless`

## 8. Disabled or stubbed features, known bugs, manual testing

### Not carried over / changed on purpose
- **Baritone `BuilderProcess` rewrite from gaucho-matrero's fork** (Meloweh's
  beta schematic-building feature). See §3.2. AltoClef's own build and clear
  tasks only use the basic builder API. Possible visible differences: the
  builder places blocks up to 1 block above the player (the fork used 3), and
  upstream's `distanceTrim` and placement logic apply. Test placing and
  destroying blocks in game.

### Known pre-existing quirks (kept for behavior parity)
- Baritone `MovementHelper.isWater` treats still lava as water (the fork's
  operator precedence). This is unchanged from 1.18.2.

### Needs manual testing in game
_To be filled in after the 26.2 build works._
