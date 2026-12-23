# Art style guide

Goal: **sweet, readable, vanilla-compatible pixel art**. Everything should look like it could be a
Minecraft update, only a bit cuter. Young audience: friendly faces, soft colours, clear silhouettes.

## Density and sizes

* 16 texels per block, never mixed densities. Block textures 16×16 (per face), item sprites 16×16,
  particle sprites 8×8 (emote bubbles 16×16 shown at small size), entity textures 64×64 (128×64 if needed).
* Models are built from boxes on a 1-px grid (no half pixels except for flat planes).
* Never two faces in the same plane, that flickers (z-fighting). A detail that lies on a surface is lifted by
  0.15 to 0.25 px, a part nobody can see is left out, and two flat sheets back to back are 0.2 px apart. The same goes
  for poses: folded wings and tucked-in legs stop a little before they are level with the body. Plushies and running wheels
  reach into the block next to them, so `OffGrid` moves them by a hair from place to place. `./gradlew test` checks it all.
* Pets are drawn from the outside only. So both sides of a wing or leaf need the same outline, and where one can look into
  a part (a notch in an ear) it needs inner sides, which `tools/petart/build.py` adds by itself.

## Colour

* Every material gets a **ramp of 4–5 shades** (highlight, light, base, shadow, deep shadow). Hue-shift
  the ramp: shadows a little cooler/more saturated, highlights a little warmer. Never shade with pure black
  or lighten with pure white.
* Light comes from the **top-left**. Top faces lightest, front faces base, sides and bottoms darker.
* Low-contrast texture noise (1 shade apart) on large areas so faces never look flat; no random
  full-contrast speckle.
* Outlines: no black outlines on entity/block textures (vanilla doesn't use them). Item sprites get a
  **dark hue-tinted outline** (like vanilla items), never pure black.
* Accent colours sparingly: one accent per object (gem, flower, scarf, glowing spots).

## Faces (pets)

* Big eyes (2×2 or 2×3) with a 1-px white catch-light in the upper corner; pupils dark but tinted.
* Optional blush (1–2 px pink) under the eyes; small mouths (1–2 px) or none.
* Expressions are full texture variants: `normal`, `blink`, `happy` (^ ^), `sleep`, `sad`, `angry`, `love` (heart eyes).
* Emissive bits (lava cracks, sculk spots, glowing eyes) live in a separate `_glow` texture.

## Files

* `assets/tamacraft/textures/entity/<pet>/<pet>.png` (+ `_<expression>.png`, `_glow*.png`)
* `assets/tamacraft/textures/block/*.png`, `textures/item/*.png`, `textures/particle/*.png`, `textures/gui/*.png`
* Sources (generators, pixel maps) live in `tools/` so every asset can be regenerated and tweaked.
