# Frostglow

Standalone, client-side programmatic OpenGL shader mod for **Minecraft 1.21.1** (**Fabric**).

Frostglow compiles GLSL `#version 150 core` shaders directly from Java at runtime — no Iris, no OptiFine, no shaderpack zip files, and no core-class Mixins required.

---

## Features

- **Procedural 3D Aurora Borealis:** Animated multi-curtain northern lights in night skies using depth-buffer sky masking (`depth >= 0.99985`), fading smoothly during storms and occluded behind clouds.
- **Dual Kawase Bloom Pyramid:** Multi-pass half-res `GL_RGBA16F` (with automatic `GL_RGBA8` fallback) downsample/upsample glow for warm lights, hearths, and emissive highlights.
- **Depth-Aware Volumetric Winter Mist:** Height- and distance-based fog plus wind-driven atmospheric snow veil.
- **Depth-Occluded 3D Dynamic Warm Lights:** Zero-allocation amortized block scanner (`WarmLightScanner`) finds up to 12 nearby warm or glacial light sources (`torches`, `lanterns`, `campfires`, `candles`, `lava`, modded hearths, etc.) and applies localized surface warmth bounce and wall-occluded air halos.
- **Cold ↔ Cozy Color Grading & Soft Filmic Contrast:** Dynamic transition between crisp icy highlights outdoors and warm golden hearth hues near fire/shelter.
- **World-Locked Micro Snow Sparkle:** Subtle specular ice glints across snow surfaces as the camera moves.
- **Procedural Crystalline Frost Vignette:** Subtle faceted ice-edge overlay and gentle border UV refraction when exposed to cold or powder snow (keeps center HUD and first-person hand sharp).

---

## Independence & Compatibility

- **Zero hard dependencies:** Works standalone on vanilla Fabric `1.21.1` (`minecraft`, `fabricloader`, `fabric-api`).
- **Sodium friendly:** Zero chunk-meshing mixins; attaches cleanly to `WorldRenderEvents.END` on `mainTarget` before first-person hand & HUD rendering.
- **Iris cooperative:** Automatically yields via reflection (`IrisApi.isShaderPackInUse()`) when an Iris shaderpack is active.
- **Optional Winterheart synergy:** When [Winterheart](https://github.com/DySh-1789/minecraft-mod-2/tree/main) is installed, Frostglow optionally reads blizzard intensity, wind vector, shelter factor, chill, and cozy metrics via `MethodHandle` reflection; otherwise it seamlessly drives every effect from vanilla world, biome, weather, time, and light state.
- **Client-only:** Marked `"environment": "client"` in `fabric.mod.json` (safe to leave out of dedicated servers, and won't crash if mistakenly placed there).

---

## Controls & Commands

- **Hotkey:** `K` (configurable in Controls -> *Frostglow Shaders*) — cycles quality presets: `HIGH` -> `MEDIUM` -> `LOW` -> `OFF`.
- **Client Commands:**
  - `/frostglow status`
  - `/frostglow toggle`
  - `/frostglow preset <off|low|medium|high>`
  - `/frostglow scale <0.5..1.0>`
  - `/frostglow set <aurora|bloom|mist|lights|grading|frost|sparkle|iris_yield|winterheart_sync> <on|off>`
  - `/frostglow reload`

Configuration is persisted to `config/frostglow.json`.

---

## Building & Testing

```bash
./gradlew clean test build --console=plain
```

Compiled artifact output: `build/libs/frostglow-1.0.1.jar`.
