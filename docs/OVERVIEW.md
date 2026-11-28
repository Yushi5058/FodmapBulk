# FodmapBulk — Overview

FodmapBulk is an offline-first Android app for athletes who need to eat in a caloric surplus while managing IBS symptoms. It combines a Monash-style low-FODMAP food reference, meal logging, pantry-aware planning, adaptive macro targets, bodyweight charts, and a local coach.

## What you can do

- **Coach** — ask low-FODMAP questions and get clinical, on-device answers.
- **Plan** — build TDEE-matched days using only what is actually in your pantry.
- **Kitchen** — generate tomorrow's shopping list, check items off into your pantry, keep FODMAP risk tags visible.
- **Database** — scan barcodes or read labels with offline OCR; browse 140+ foods and a precision gram scale.
- **Progress** — log weight, review nutrition and stacking-load charts.
- **Profile** — read-only metrics/TDEE summary with an Edit mode for deliberate changes.

## Defaults

Dark theme is the default with a teal primary and neutral gray secondary/outline. Navigation icons are compact so all six destinations fit. Brand assets live in `app/src/main/assets/logo/`.

See `docs/MOTIVATION.md` for why this exists and `docs/ARCHITECTURE.md` for how it is built. Laptop AI setup is in `docs/GROK_AI.md`; phone-over-LAN binding is in `docs/LOCAL_AI_LAN.md`.
