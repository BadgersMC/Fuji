> [!WARNING]
> **Fuji 26.4 is experimental.** The full migrated feature stack compiles against official Paper 26.4 alpha build #50. Final clean-replay compilation, server startup, plugin compatibility, and cannon physics validation are still pending. Do not use this branch for production worlds.

<p align="center">
  <img src="assets/fuji-logo.png" width="200" alt="Fuji logo ΓÇö Mount Fuji at golden hour with hanging wisteria">
</p>

<h1 align="center">Fuji&nbsp;&nbsp;Φùñ</h1>

<p align="center"><em>the peak of cannoning</em></p>

<p align="center">
  <a href="https://github.com/BadgersMC/Fuji/tree/experimental/26.4"><img src="https://img.shields.io/badge/Minecraft-26.4-3E4C7E" alt="Minecraft 26.4"></a>
  <img src="https://img.shields.io/badge/Java-25-7C6BC4" alt="Java 25">
  <img src="https://img.shields.io/badge/Paper-alpha%20build%2050-3E4C7E" alt="Paper alpha build 50">
  <img src="https://img.shields.io/badge/status-experimental-F4BC88" alt="Experimental">
  <a href="LICENSE.md"><img src="https://img.shields.io/badge/license-upstream%20licenses-2B2540" alt="Upstream licenses"></a>
</p>

---

**Fuji** is a Minecraft server fork combining **[Leaf](https://github.com/Winds-Studio/Leaf)** performance work with **[Sakura](https://github.com/Samsuik/Sakura)**-derived cannoning mechanics. It is designed for factions, raiding, technical Minecraft, and networks that need configurable cannoning and combat behavior while retaining Paper's plugin ecosystem.

## Minecraft 26.4

This experimental branch migrates Fuji's 26.3 patch stack to **official Paper 26.4 alpha build #50**, rather than the earlier Frontier snapshot baseline.

- **Branch:** `experimental/26.4`
- **Upstream:** [PaperMC/Paper @ 8e3e4c9](https://github.com/PaperMC/Paper/commit/8e3e4c95a16a56368d7c466a7225ca67d4e40a97)
- **Java:** 25

| Feature patch stack | Count |
| --- | ---: |
| Minecraft | 333 |
| Paper-server | 84 |
| Paper API | 25 |
| **Total** | **442** |

The original feature patches have been reconciled, with seven compiler compatibility patches and seven subsequent combat, test, and compatibility patches. API and server Java compilation succeeded using GraalVM JDK 25.

The [26.3 branch](https://github.com/BadgersMC/Fuji/tree/26.3) remains separate. The earlier [Frontier snapshot experiment](https://github.com/BadgersMC/Fuji/tree/experimental/frontier-paper-26.4-snapshot-8) is a separate development line; the Frontier port notes inherited by this branch are historical, not its current build instructions.

## Features

### ≡ƒÄ» Cannoning

- Sakura-derived configurable TNT, falling-block, and explosion mechanics.
- World-specific cannoning settings, durable materials, and technical gameplay options.
- Fuji's optional instant falling-block stacking and cannon-related fixes.

### ΓÜí Performance

- Leaf's Paper-based optimization stack, including Moonrise.
- Integrated Gale, Purpur, Pufferfish, and Lithium-derived improvements.
- Configurable asynchronous pathfinding and other inherited performance options.

Parallel-world ticking, asynchronous entity tracking, and unsynchronized chunk lookups remain disabled in this port pending thread-ownership and lifecycle validation.

### ΓÜö∩╕Å Combat and gameplay

- Optional stable-latency melee knockback synchronization, immediate velocity flushing, and duplicate prevention.
- Opt-in authoritative crystal, respawn-anchor, and totem interaction synchronization.
- Configurable player movement tracking, legacy knockback, and hurt-camera behavior.
- Per-world gameplay settings and Fuji maintenance controls.

> **Cannoning note:** More frequent movement packets do not change server-side TNT physics. Cannon timing, stacking, water interaction, and knockback require separate behavioral testing.

## Building Fuji 26.4

**Requirements:** JDK 25, Git, and the included Gradle wrapper.

On Linux, macOS, or Git Bash:

```bash
git clone --branch experimental/26.4 https://github.com/BadgersMC/Fuji.git
cd Fuji
./gradlew applyAllPatches
./gradlew :leaf-server:compileJava
./gradlew :leaf-server:createLeafclipJar
```

On Windows PowerShell, use `.\gradlew.bat` instead of `./gradlew`. Windows long-path support may be necessary for Paperweight's deep source paths.

The packaging task is expected to produce a server JAR under `leaf-server/build/libs/`. Packaging and startup have not yet been validated for this branch. Use Java 25 and a disposable test world, and review the Minecraft EULA before running a server.

### Contributing patches

Fuji uses Paperweight. Edit applied sources, commit changes in the corresponding applied-source repository, and regenerate patches with the appropriate Gradle rebuild task. See [CONTRIBUTING.md](CONTRIBUTING.md) and [AGENTS.md](AGENTS.md).

## Configuration

Start with the generated Sakura world configuration for cannoning and combat options. In addition to Paper and Leaf settings, Fuji retains opt-in controls including:

| Setting | Default | Purpose |
| --- | --- | --- |
| `players.knockback.sync` | `false` | Compensate certain melee knockback timing cases |
| `players.knockback.flush` | `false` | Immediately flush the final melee knockback packet |
| `players.movement-packet-interval-ticks` | `2` | Set to 1 to request per-tick player movement tracking |

Do not copy older configurations wholesale without checking renamed settings and changed defaults.

## Validation status

| Stage | Status |
| --- | --- |
| Feature patch reconciliation | Complete |
| Original migrated stack reapplication | Passed |
| API and server Java compilation | Passed |
| Compiler compatibility patch regeneration | Passed |
| Fuji knockback regression tests | 4/4 passed |
| Clean replay and compilation of final regenerated stack | Pending |
| Runnable JAR packaging and server startup | Pending |
| Cannon physics, combat, and plugin regression tests | Pending |

Compilation is a milestone, not proof of gameplay parity or production stability. Test TNT and falling-block trajectories, water explosions, block stacking, player knockback, visibility, world saves, and your plugins before deployment.

## Credits

Fuji builds on the work of:

- [Leaf](https://github.com/Winds-Studio/Leaf) ΓÇö performance-focused Paper fork
- [Sakura](https://github.com/Samsuik/Sakura) ΓÇö cannoning mechanics and inspiration
- [Paper](https://github.com/PaperMC/Paper) ΓÇö server and plugin-API foundation
- [Gale](https://github.com/GaleMC/Gale), [Purpur](https://github.com/PurpurMC/Purpur), [Pufferfish](https://github.com/pufferfish-gg/Pufferfish), [Moonrise](https://github.com/Spottedleaf/Moonrise), and the many contributors whose work Leaf incorporates
- Contributors to the earlier Frontier and Flint 26.4 ports, which provided useful compatibility references

Please credit the applicable upstream projects and original patch authors when distributing modified builds.

## License

Fuji inherits multiple open-source licenses from its upstream dependencies and individual patches. See [LICENSE.md](LICENSE.md) and the individual patch headers for applicable terms. Server binaries are GPL-3.0-only as described in the current license file.

---

<p align="center"><sub>Φùñ ΓÇö Leaf ├ù Sakura ┬╖ Minecraft 26.4</sub></p>
