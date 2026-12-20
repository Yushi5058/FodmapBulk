# DESIGN.md — FodmapBulk

Design system for the native Android app (Jetpack Compose, Material 3).
Mode: **Operate** — the user is mid-task (log a meal, run a workout, score a
reintroduction day). Precision and speed beat decoration.

## Principles

1. **Traffic light before decoration.** FODMAP risk (green / amber / red) is the
   only colour that carries clinical meaning. Macro colours stay in a separate
   family so they are never confused with risk.
2. **One number, one place.** Calories, gut score, weight, and next workout each
   appear once, at the top of their screen, in the dashboard, or nowhere.
3. **Quiet chrome.** Dark surfaces, low-elevation cards, no gradients, no glass.
   Content and data are the only contrast.
4. **Never invent a step.** Spacing, radius, and type come from tokens below.

## Colors

Semantic Material roles only — never raw hex in a screen.

| Role | Dark | Use |
| --- | --- | --- |
| `primary` | `#4DD0C1` | primary actions, active nav, key numbers |
| `onPrimary` | `#003B36` | text on primary |
| `primaryContainer` | `#00695F` | selected chips, emphasis surfaces |
| `secondary` | `#BFBFBF` | secondary text and icons |
| `tertiary` | `#D7B26D` | surplus / caution callouts |
| `error` | `#FF6E6E` | destructive actions and failures |
| `surface` | `#1A1F1D` | cards |
| `surfaceContainerLow … Highest` | `#161B19 … #2C3330` | tonal hierarchy instead of stacking identical cards |
| `onSurfaceVariant` | `#BFBFBF` | supporting copy |
| `outlineVariant` | `#33373A` | dividers, borders |

Risk tokens (screens may use these directly because they are domain data):

| Token | Dark | Container |
| --- | --- | --- |
| `FodmapGreen` | `#3DDC97` | `FodmapGreenContainer` `#10312A` |
| `FodmapAmber` | `#FFB74D` | `FodmapAmberContainer` `#3A2A12` |
| `FodmapRed` | `#FF6E6E` | `FodmapRedContainer` `#3B1A1A` |

Macro tokens (never risk colours): `MacroCalories` `#FFB74D`,
`MacroProtein` `#64B5F6`, `MacroCarbs` `#FFA94D`, `MacroFat` `#9CCC65`.

Rules:
- Text on a coloured surface tints from that hue; never neutral grey on tint.
- Risk colour fills are reserved for badges, verdict chips, and progress bars.
  Never use risk colour as a large background behind body copy.

## Typography

Material 3 roles from `app/src/main/java/com/fodmapbulk/app/ui/theme/Type.kt`. Sans-serif (Roboto), weights Bold /
SemiBold for headings and numbers, Regular for body.

- `headlineSmall` — screen-level section titles that need weight.
- `titleLarge` — app bar title, screen title.
- `titleMedium` — card titles.
- `titleSmall` / `labelLarge` — row titles, button labels.
- `bodyMedium` — primary reading text; `bodySmall` — supporting copy.
- `labelMedium` / `labelSmall` — chips, badge text, meta. **Floor: 11 sp.**
- Numbers use tabular-friendly alignment via fixed-width layouts, not mono.

Avoid per-screen `fontSize =` overrides; if a value is missing, add a role.

## Spacing and shape

`Spacing`: `xxs 2`, `xs 4`, `sm 8`, `md 12`, `lg 16`, `xl 24`, `xxl 32`.

- Screen padding: `lg` (16 dp).
- Card internal padding: `md` (12 dp) for dense rows, `lg` for hero cards.
- Gap between cards: `md`.
- More space above a section heading than below it.
- `Sizes.touchTarget = 48.dp` minimum for every interactive element.
- Card radius: `shapes.medium` (16 dp). Chips: `shapes.small` (10 dp).

## Components

- **Cards** are the unit of grouping, not nesting. A card inside a card is a bug;
  use `surfaceContainerHigh`/`Low` surfaces for inner blocks.
- **Primary action per screen:** filled `Button`. Secondary: `OutlinedButton`.
  Tertiary: `TextButton`. One filled button per screen region.
- **Risk badge:** pill `Surface` with `onFodmap*Container` text, `labelMedium`.
- **Progress:** `LinearProgressIndicator` with `Sizes.progressTrack` height;
  macro bars use macro tokens, not primary.
- **Status feedback:** transient confirmations belong in a `Snackbar`; persistent
  saved state belongs in the content, not a coloured banner per action.
- **Dialogs:** only for decisions that must interrupt (delete, start trial,
  confirm AI values). Everything else is inline.

## Navigation

- Bottom `NavigationBar`: **exactly 5** destinations — Coach, Plan, Kitchen,
  Database, Progress.
- Profile lives in the top app bar (person icon). Workout and Budget are top-bar
  shortcuts because they cut across tabs.
- Detail screens (Workout, Budget, Lookup) show a back arrow wired to
  `navController.popBackStack()`, and the system Back gesture keeps working.
- Edge-to-edge: `enableEdgeToEdge()` with Scaffold insets; content never hides
  under status, navigation, or IME bars.

## Motion

Material default easing and durations. One authored moment per screen at most
(sheet/dialog entrance, progress fill). Respect the system "Remove animations"
setting; never block interaction behind motion.

## Accessibility

- Every icon-only control has a `contentDescription` naming its action.
- Decorative icons use `contentDescription = null` **and** sit next to a text
  label.
- Support font scale up to 1.3× without clipping: avoid fixed-height text rows.
- Contrast floor: 4.5:1 body, 3:1 large text, in both light and dark schemes.

## Do not

- Emoji or Unicode glyphs as icons.
- Gradients on text or surfaces; blur/glass decoration.
- One-sided accent bars on cards.
- Raw hex inside screen files.
- More than one FAB, or a FAB for a secondary action.
