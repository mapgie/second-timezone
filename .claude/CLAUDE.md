# Second Timezone: Claude Code Instructions

When fixing a bug or solving a non-obvious problem, check `LESSONS.md` for prior art. If the fix produces a transferable lesson, add it to `LESSONS.md` in the same commit.

## Versioning

Every PR that touches app code **must** add a changelog fragment. No exceptions.

### Scheme: `MAJOR.MINOR.PATCH[-prerelease]`

Version numbers communicate **compatibility risk**, not effort or importance.

| Bump | When to use |
|---|---|
| MAJOR | Breaking change: removes or changes behaviour users depend on, destructive DB migration (data loss risk), incompatible export/backup format change |
| MINOR | Backward-compatible addition: new feature, new screen, new setting, deprecation of existing behaviour |
| PATCH | Backward-compatible fix: bug fix, copy change, performance improvement, internal refactor with no user-visible impact |

Rules:
- Releasing a MINOR resets PATCH to 0 (`1.4.2 → 1.5.0`)
- Releasing a MAJOR resets MINOR and PATCH to 0 (`1.4.2 → 2.0.0`)
- Released versions are immutable — never re-tag or amend a released version
- When in doubt between MINOR and MAJOR, ask: can a user who doesn't update continue using their exported data without loss? If yes → MINOR.

Pre-release suffix: `-beta.N` (increment N for each beta on the same base version).

Current status: **beta** — all versions carry `-beta.N` until explicitly promoted.

### How to record a change (every PR)

Do **not** edit `CHANGELOG.md` or `app/build.gradle.kts`'s `versionCode`/`versionName`
directly — these are owned by the release automation. Instead, add **one** fragment file
at `changelog/unreleased/<short-slug>.json`:

```json
{
  "bump": "patch",
  "added": ["..."],
  "changed": ["..."],
  "fixed": ["..."]
}
```

`bump` is required (`patch`/`minor`/`major`); include only the `added`/`changed`/`fixed`
sections that apply, each a list of one-line user-facing descriptions. CI
(`changelog-check.yml`, via `check_changelog_fragment.py`) fails the PR if no valid fragment is added. The "Release"
workflow consolidates fragments into `CHANGELOG.md` and bumps
`versionCode`/`versionName`. See `changelog/unreleased/README.md` for details.

### Changelog immutability rules — NO EXCEPTIONS

- **Never edit an existing entry.** Once a changelog entry is committed, its version string and change list are frozen. Treat them like a released tag.
- **Never reuse a version string.** If a merge conflict tempts you to keep a version number that already exists in the file, bump to the next available number instead.
- **Never delete an entry.** Even if a feature was reverted, keep the original entry and add a new entry at the top describing the revert.
- **Merge conflicts in CHANGELOG.md must preserve both sides.** When resolving a conflict, keep all entries from both branches and order them by version number (newest at top). If two branches used the same version number, keep both entries and renumber the lower-priority one.

### Examples

```
Bug fix only           → 1.4.2-beta.1 → 1.4.3-beta.1   (versionCode +1)
New feature            → 1.4.2-beta.1 → 1.5.0-beta.1   (versionCode +1)
Breaking DB migration  → 1.4.2-beta.1 → 2.0.0-beta.1   (versionCode +1)
Second beta iteration  → 1.4.2-beta.1 → 1.4.2-beta.2   (versionCode +1)
Promote to release     → 1.4.2-beta.1 → 1.4.2           (versionCode +1)
```

## Architecture Notes

- **What the app is:** a home screen widget showing an analogue clock in a chosen timezone. Each placed widget has its own settings. See README "How it works" for a file map.
- **Two widget types, one widget.** The standard clock (3 × 3 cells) and the wide one (4 × 2, `WideClockWidgetProvider`) are the same code at two default sizes, because Android takes a widget's size from its type and never lets the app resize one (`WidgetShape`, `widget/WidgetTypes.kt`). Add clock sets a clock up first and places the type that suits its face (`ClockPlacement`). Look widgets up through `ClockWidgetProvider.placedIds`, `isOurs` and `shapeOf`, which cover both types. A phone's cells are taller than wide, so a new shape should differ in width (LESSONS).
- **The clock is the platform `AnalogClock` in RemoteViews** (API 31+, hence `minSdk = 31`). The launcher ticks it, and the digital face's TextClocks. `WidgetRefresh`'s alarm is inexact and non-waking: it redraws clocks when something changes with the hour (Sunday red, day/night, a daylight-saving change in the time difference). Never replace the launcher-ticked clock with app drawing (LESSONS "App widgets"), with one exception: the LCD and LED faces.
- **LCD and LED are drawn by the app.** A widget can't use the app's fonts, so their digits are pictures swapped once a minute by an exact, non-waking alarm (`MinuteRedraw`), which needs `SCHEDULE_EXACT_ALARM`. Without it they are built as Digital in the phone's font (`ClockConfig.withoutRedraw`), and the previews show that too (`redrawAllowed`). Keep the exception to those two faces.
- **Analogue faces** are put together from three settings: markings (`DialMarks`), hands (`HandStyle`) and rim (`DialRim`), with `AnalogueStyle` presets. All are generated white vectors (`tools/generate_clock_faces.py`), coloured with tint lists; markings come on a circle and following the squircle background (`_sq`), each with a `_date` version that clears 3 o'clock. The script also writes the drawable table `widget/GeneratedFaceDrawables.kt`. The digital layouts, one per style, are generated too (`tools/generate_widget_layouts.py`), as are the LCD and LED seven-segment digits, a font for the previews and a picture per digit for the widget (`tools/generate_segment_fonts.py`, needs fontTools). Edit the scripts, not their output.
- **Settings per widget** live in DataStore (`widget/ClockWidgetStore.kt`), one encoded `ClockConfig` per appWidgetId. Decoding is tolerant: missing fields take defaults, an unknown timezone means "not set up". Removing a widget puts its clock away (`putAwayWidgets`, `SavedClock` under `saved_` keys) rather than deleting it; placing it again from the app's board takes it back out.
- **Pure state, tested.** Config encoding, presets, contrast, timezone search and wording, and the clocks-list ordering live in `data/model` with JVM tests named for behaviours. Keep logic there, not in composables or RemoteViews code.
- **Settings screen:** follow `docs/SETTINGS_PATTERN.md`.
- **UI layer:** Jetpack Compose + Material 3, MVVM with ViewModels; navigation via Compose Navigation (single Activity) plus the separate `ClockConfigActivity` the launcher opens.
- **Data layer:** DataStore for preferences and widget settings; Room only for saved custom app themes. Always add a migration for schema changes, never use `fallbackToDestructiveMigration`.
- **Theme:** the template's 19 palettes plus custom picker (`ui/theme/`), applied in every activity through `AppThemeHost`.
- **Privacy defaults:** cloud backup and device transfer are disabled in the manifest.
- **Permissions:** `SCHEDULE_EXACT_ALARM`, for the LCD and LED faces only, asked for when one is picked. No others. Only declare one a feature uses, and document why in the manifest.
- **No build here.** The web/remote container has no Android SDK; CI is the check. `python3 check_changelog_fragment.py` and the shared a11y check run locally. The pure `data/model` tests can be run with a throwaway Kotlin JVM Gradle project pointed at `data/model` and its tests.

## Key Rules

- `MaterialTheme.colorScheme.error` is reserved for genuine errors and destructive confirmations — do not repurpose for general UI states
- All colour-coded states must also communicate via shape or label (not colour alone) — the Blue & Orange theme exists for red-green colour blindness (~9% of users)
- Minimum tap target: 44x44dp
- Never use `fallbackToDestructiveMigration` in the Room database config
- A library added to `gradle/libs.versions.toml` is also listed in `ui/screens/licenses/LicensesScreen.kt` in the same PR (CI's licence sync check fails otherwise)
- **Never use en dashes (–) or em dashes (—) in user-facing text.** They read as robotic. Use a period, colon, or reword the sentence instead. Hyphens in genuine compound words ("in-app", "4-digit", "built-in") are fine.
- Never hardcode colours in `TextStyle` / typography — let `MaterialTheme` propagate `LocalContentColor`

## Accessibility Rules (enforced by the shared `a11y_check.py` in CI)

Every `.clickable {}` or `.combinedClickable {}` modifier **must** carry a matching `.semantics { role = Role.<Type> }` in the same modifier chain. Use the role that best describes the element:

| Role | Use for |
|---|---|
| `Role.Button` | Navigation, generic action, expand/collapse, dialog dismiss |
| `Role.RadioButton` | Mutually exclusive single-select (theme pickers, format selectors) |
| `Role.Checkbox` | Toggle with two named states where the element acts as a row wrapping a Checkbox |
| `Role.Switch` | Toggle with two named states; pair with `stateDescription` to announce current state |

Additional rules:
- Place `.semantics { role = }` **before** `.clickable {}` in the chain when the clickable lambda is longer than a few lines, so the CI window check can find it.
- When the parent Row/Box handles the click, set the inner `Checkbox` / `RadioButton` to `onClick = null` to prevent double-focus.
- `clearAndSetSemantics { }` must also include `role = Role.<Type>` — it replaces all child semantics, so the role must be re-declared there.
- Status text that appears or changes in response to user action needs `Modifier.semantics { liveRegion = LiveRegionMode.Assertive }` (errors) or `LiveRegionMode.Polite` (non-urgent feedback).
- Icon-only interactive controls (FABs, icon-only buttons outside of `IconButton`) need `Modifier.semantics { contentDescription = "<action label>" }` on the container itself.
- Before pushing, run `python3 ../android-Actions/.github/actions/a11y-check/a11y_check.py` from the repo root (with android-Actions cloned beside it). CI runs that same shared copy.
