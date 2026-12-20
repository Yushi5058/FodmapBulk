# Backlog — reported issues and reworks

Captured from hands-on use. Ordered by dependency, not by complaint order.
IDs are stable so branches and commits can reference them (`B-07`).

Priority: **P1** behaviour is wrong or blocks a task · **P2** rework with clear
user value · **P3** polish.

Tracked on Codeberg (issues are the work queue; this file is the specification):

| Area | Issue |
| --- | --- |
| A. Plan generation correctness | [#11](https://codeberg.org/yushi_61/FodmapBulk/issues/11) |
| C. Shopping ↔ pantry ↔ plan | [#12](https://codeberg.org/yushi_61/FodmapBulk/issues/12) |
| B + D. Pantry CRUD, live FODMAP preview, reintroduction | [#13](https://codeberg.org/yushi_61/FodmapBulk/issues/13) |
| E. Workout | [#14](https://codeberg.org/yushi_61/FodmapBulk/issues/14) |
| F. Budget | [#15](https://codeberg.org/yushi_61/FodmapBulk/issues/15) |
| G. Progress | [#16](https://codeberg.org/yushi_61/FodmapBulk/issues/16) |
| H. Database merge | [#17](https://codeberg.org/yushi_61/FodmapBulk/issues/17) |
| I. Navigation | [#18](https://codeberg.org/yushi_61/FodmapBulk/issues/18) |
| J. Coach / on-device AI | [#19](https://codeberg.org/yushi_61/FodmapBulk/issues/19) |

## A. Plan generation correctness

- **B-01** [P1] **Pantry quantities are ignored when building a plan.** `generatePlanFromFridge()`
  (`ui/planner/DayPlanViewModel.kt:428`) matches foods by name and writes fixed
  gram values (250 / 380 / 150) plus evenly split macros. A 100 g mandarin in the
  pantry produced >100 g in the plan; 400 g peanut butter produced a 1060 g entry.
  Plan must allocate grams from actual pantry stock, deduct what it used, and
  refuse when stock is short.
- **B-02** [P1] **Cap guardrails are evaluated only after logging, never during generation.**
  The generator does not consult `FodmapCapGuardrailEngine`, so peanut butter
  (32 g/day cap), oats (30 g/day) and eggs (4/day) can be exceeded by a generated
  plan. Generation must respect the same caps as manual entries.
- **B-03** [P2] **Remove the "Monash Phase 1 Daily Cap Guardrails" card from Plan.**
  Caps belong in the engine as invisible constraints; the visible list is noise.
  Keep per-food cap awareness in the food detail / tooltip instead.
- **B-04** [P1] **Avoid Amber foods unless required.** Prefer Green staples; use
  Amber only when a macro target cannot be met otherwise, and then at or below
  the portion cap. Never place Red in a generated plan.
- **B-05** [P2] **Plan needs per-item completion state.** Each food/meal row gets a
  check that reflects whether it was logged. Unlogged items are re-planned as the
  day advances; once roughly 70% of macro targets are covered, the generator stops
  adding meals and only fills remaining gaps.

## B. Pantry

- **B-06** [P1] **Full CRUD in pantry.** Edit name and quantity in place; delete
  exists already. `GroceryViewModel.updateFridgeItemQuantity` covers quantity only,
  with no rename path.
- **B-07** [P1] **FODMAP verdict does not react to quantity before saving.** The add
  dialog shows a fixed risk for the food; it must recompute as grams change
  (`FodmapRuleEngine` on the chosen food + portion) and show the resulting Green /
  Amber / Red plus the cap headroom.

## C. Shopping list ↔ pantry ↔ plan workflow

- **B-08** [P1] **There is no circular-safe workflow today.** Shopping list generation
  reads tomorrow's plan (`GroceryRepository.generateFromTomorrowPlan`), plan
  generation reads the pantry, and the pantry is filled by hand, so a cold start
  deadlocks. New model: **plan → shopping list → pantry**, with no reverse reads.
- **B-09** [P1] **Plan must not read the pantry or the shopping list.** Build the plan
  from targets + FODMAP rules + price, not from stock. Stock only warns.
- **B-10** [P1] **Shopping list is a to-do list.** Checking an item moves it into the
  pantry (with quantity), unchecking returns it to the list.
- **B-11** [P1] **Shopping list CRUD:** add, edit quantity/unit, check, uncheck,
  delete, clear-checked. Same operations for pantry rows (B-06).
- **B-12** [P2] **Remove the Pantry tab from Plan.** Pantry lives only in Kitchen;
  Plan keeps the diary alone.

## D. Reintroduction inside plans

- **B-13** [P2] **Remove "Perly Lactose Step-Up" from Plan.** Reintroduction is
  configured in Profile (which trials were done, which are pending), then the plan
  automatically schedules the next dose day.
- **B-14** [P2] **Dose scheduling + rollover.** If Monday is Lactose Day 1 and it was
  not consumed, Day 1 moves to the next day; the plan must cap the food to that
  day's dose (e.g. 80 g yogurt) and never exceed it.

## E. Workout planner

- **B-15** [P2] **Exercise library with tutorials.** Local catalogue (name, tier,
  muscles, YouTube link, short description) the user can browse and add to a
  template; seeded data can be scraped/authored once, shipped as an asset.
- **B-16** [P2] **De-clutter the session view.** One card per lift, progressive
  disclosure for set details, rest timer collapsed to a compact bar, history and
  PRs behind a segment or sheet.
- **B-17** [P2] **Sessions section with card blocks.** Merge template picker, active
  session, and history into one "Workout" surface with card blocks rather than
  stacked sections.

## F. Budget

- **B-18** [P2] **Budget rework tied to the shopping list.** Prices per country
  (Morocco first) per food; the shopping list shows the estimated total; editing a
  price and checking the item writes the real expense into Budget.
- **B-19** [P2] **Reduce budget clutter:** monthly total, remaining, per-category
  split, and a single list. No duplicate summary tiles.

## G. Progress

- **B-20** [P2] **Progress is too long and graph-poor.** Sub-tabs or segments
  (Body / Intake / Gut), fewer text rows, real charts: weight trend with 7-day
  average, intake adherence bars, gut-score strip with reintroduction markers.

## H. Database / capture

- **B-21** [P2] **Merge the food database and barcode scanner into one section.** One
  search field that accepts a barcode or a name and returns the same list; camera
  OCR stays a separate section.
- **B-22** [P3] **Keep "Foods & Scale" reachable** after the merge rather than
  duplicating it.

## I. Navigation

- **B-23** [P1] **Back stack trap.** Entering Workout or Budget from a tab, then
  tapping another bottom tab, can return to Workout/Budget instead of the tab.
  Bottom tabs must reset to their own destination (`popUpTo(startDestination)`
  without restoring the detail route), and detail screens must not become the
  restored state.

## J. Coach / on-device AI

- **B-24** [P3] **Replace the laptop-dependent coach with a bundled on-device model.**
  Ship a small instruct model (e.g. 1-3B quantized GGUF) with llama.cpp/MediaPipe
  LLM Inference, download-on-first-run with an in-app progress screen, then run
  fully offline. Capabilities: log meals, explain low-FODMAP rules, build a plan,
  populate the shopping list, operate app features through tools.
- **B-25** [P3] **Personalise locally.** Fine-tune or adapt (LoRA on-device is
  impractical at phone scale, so use retrieval over the user's own Room data plus
  a small preference profile) so answers reflect the user's pantry, targets, and
  reintroduction history. No server calls, no telemetry.
- **B-26** [P3] **Remove the LAN/Ollama requirement** once the on-device model lands;
  keep it as an optional "connect to my machine" provider for people who want it.

## Suggested delivery order

1. **Plan engine rewrite** — B-01, B-02, B-04, B-09 (one branch, one engine, tests).
2. **Shopping ↔ pantry flow** — B-08, B-10, B-11, B-12, B-06.
3. **Plan UX** — B-03, B-05, B-13, B-14.
4. **Navigation fix** — B-23 (small, do early since it blocks testing).
5. **Pantry quantity FODMAP preview** — B-07.
6. **Workout rework** — B-15, B-16, B-17.
7. **Progress** — B-20.
8. **Budget** — B-18, B-19.
9. **Database merge** — B-21, B-22.
10. **Coach** — B-24, B-25, B-26 (own milestone).

## Testable acceptance criteria

- Generating a plan from a pantry of 100 g mandarin + 400 g peanut butter never
  allocates more than 100 g mandarin or 32 g peanut butter, and the plan totals
  reflect the grams actually allocated.
- Deleting a pantry item after planning does not silently shrink the plan; the
  diary shows the shortfall and offers to rebuild.
- Checking every shopping item moves it to the pantry exactly once, with the
  quantity from the list.
- Any generated day stays inside every FODMAP cap, has no Red foods, and is
  reproducible from the same inputs.
- Back navigation from Workout/Budget returns to the tab that was active.
