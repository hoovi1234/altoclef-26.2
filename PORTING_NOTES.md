# Porting AltoClef: Fabric 1.18.2 → Fabric 26.2

Status: **plan only, awaiting review.** No code or build files have changed yet.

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

## 3. Baritone: the main risk

AltoClef needs **gaucho-matrero's Baritone fork**, not stock Baritone:

- `baritone.altoclef.AltoClefSettings` exists only in the fork. AltoClef uses it
  for protected blocks and items, `setInteractionPaused`, avoiding block breaks
  and placements, bucket and fall handling, global heuristics, and forced tools.
- The fork reads those settings in **58 places across 16 Baritone files**:
  `MovementHelper`, `InventoryBehavior`, `BuilderProcess`, `CalculationContext`,
  `MovementTraverse`, `PathExecutor`, `MineProcess`, `ToolSet`, the movements,
  and others.
- It also adds `GoalRandomSpotNearby`, `RandomSpotNearby` and the
  `shouldReplaceCrops` setting.
- AltoClef imports 28 Baritone classes, including the internals `Baritone`,
  `MineProcess`, `MovementHelper`, `CalculationContext`, `ToolSet` and
  `BlockStateInterface`. It therefore needs the **unoptimized**,
  non-ProGuarded jar.
- gaucho-matrero's fork stops at `1.19.4`, and MiranCZ's stops at `1.21.4`.
  Neither has a 26.x branch.

Stubbing these hooks would compile but quietly turn off AltoClef's safety
behavior, so I won't ship that.

**Plan (recommended):** forward-port the AltoClef patch set onto
`cabaletta/baritone` tag `v1.19.0`, the 26.2 release. MiranCZ's `1.21.4` branch
is the reference for how each hook survived the 1.19–1.21 changes. The result
can live in one of these places:

- **(a) Your Baritone fork.** You fork `cabaletta/baritone` on GitHub, and I push
  an `altoclef-26.2` branch there. AltoClef's build then pulls a pinned commit,
  through a composite build or a jar built in CI. This is the cleanest option
  and matches how upstream did it, but it needs you to create the fork and
  attach it to this session.
- **(b) Patches vendored in this repo (default if you don't choose).** Add
  `baritone/patches/*.patch` and a Gradle task that clones `cabaletta/baritone`
  at `v1.19.0`, applies the patches, builds `baritone-unoptimized-fabric`, and
  `include`s it. Everything stays in one PR, but the build is slower and needs
  network access to GitHub and Baritone's build repositories.
- **(c) Mixins into stock Baritone**, as kiaclef does: keep `AltoClefSettings`
  in AltoClef and inject the 58 hooks through mixins into the official
  `v1.19.0` jar. It needs no Baritone build, but it's the most brittle option
  and the hardest to review against the original.

## 4. Migration path

1. **Toolchain (temporary, still on 1.18.2):** Gradle 9.8.2 and Loom 1.19.7,
   with Yarn still in place. Then run Loom's `migrateMappings` to move the
   source from **Yarn to Mojang names on 1.18.2**. This is the step Fabric's
   docs require before 26.1. Because it happens on the same game version, the
   rename can be checked by compiling without any API changes mixed in. If the
   1.18.2 Baritone jar can't be resolved here (it's hosted on
   `gaucho-matrero.github.io`), I'll compile it from the fork's `1.18.2`
   branch.
2. **Baritone 26.2:** build the patched fork from §3.
3. **Jump straight to 26.2** with the toolchain from §1, then fix compile errors
   package by package: mixins → utilities and helpers → trackers → tasks →
   commands → UI.

   Why not step through 1.20.1 and 1.21.x? Each extra stop would need its own
   patched Baritone build and its own validation, roughly tripling the Baritone
   work. With Mojang names the compiler errors are concrete enough, and the
   NeoForge primers (1.20→26.2) and MiranCZ's 1.21.1 code show the
   intermediate API moves. If the direct jump turns out unmanageable, the
   fallback is a compile-only stop at 1.21.11 against stock Baritone `1.21.11`.
4. Update `fabric.mod.json` (`minecraft ~26.2`, `fabricloader >=0.20.1`,
   `java >=25`, `fabric-api`, `baritone`), `README.md`, and the CI workflows
   (Java 25, current action versions).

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

This session runs in the personal cloud environment `altoclef-26.2`. It allows
the Fabric maven, meta and docs, Mojang's piston, library and resource hosts,
minecraft.net, and the repositories Baritone's build uses (wagyourtail,
spongepowered, minecraftforge). The Default environment's network blocked all
of these.

## 8. Disabled or stubbed features, known bugs, manual testing

None yet. These sections will be filled in as the port goes on.
