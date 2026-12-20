# Reintroduction Log

Personal FODMAP reintroduction progress for the Phase 1 elimination diet.
App side: **Progress → Reintroduction Tracker** stores the same trials in Room
(`reintro_trials`). This file is the durable record; the app is the working UI.

## Scoring rule

Score symptoms 0-10 over the 24 h after each dose, on the morning check-in:

| Score | Meaning | Verdict contribution |
| --- | --- | --- |
| 0-3 | tolerated | PASS if all three days stay here |
| 4-6 | mild reaction | INCONCLUSIVE, retest before deciding |
| 7-10 | clear reaction | FAIL immediately |

Three escalating doses per trigger, minimum 24 h apart. A trial is PASS or FAIL
only after all three days are scored. Return to baseline (no symptoms) before
starting the next group.

## Status

| Group | Trigger | Day 1 | Day 2 | Day 3 | Verdict | Notes |
| --- | --- | --- | --- | --- | --- | --- |
| Lactose | dairy / yogurt | done | done | done | **PASS** | tolerated, no symptoms |
| Fructose | fruit / honey | done | done | done | **PASS** | tolerated, no symptoms |
| Fructans | bread | done | done | day 3 | **pending** | currently testing, scores not recorded yet |
| GOS | legumes | — | — | — | not started | next after fructans |
| Polyols (sorbitol) | stone fruit, sugar-free gum | — | — | — | not started | |
| Polyols (mannitol) | mushrooms, cauliflower | — | — | — | not started | |

Exact dates and doses for the completed lactose and fructose trials predate this
log; record them in the app if needed for history.

## Observations

- Lactose and fructose both passed cleanly, so dairy and fruit can stay in the
  maintenance diet within Monash portion limits.
- Fructans are the last of the carbohydrate groups in progress; bread is the test
  food. Watch stacking with other fructan sources (wheat, onion, garlic, oats) on
  scoring days so the reaction is attributable.

## Next steps

1. Finish the fructans trial and log the day 3 score, then a verdict.
2. Once fructans settle, run GOS (legumes) then the two polyol groups.
3. Add accepted groups to the maintenance rotation and re-check caps in
   `docs/FODMAP_RULES.md` if portions change.

Updated: 2026-12-20
