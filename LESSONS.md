# Transferable Lessons

Keep entries short and principle-focused — the "why" matters more than the project-specific "what". Merge or remove entries if they become redundant.

Entries within each section are ordered by risk to a new project if forgotten: build failures and data loss first, UX degradation last.

---

### Android / Compose

**`SwipeToDismissBox`: use `confirmValueChange` returning `false` to intercept — not `LaunchedEffect` + `reset()`**
When a swipe should show a confirmation dialog before committing, the natural-looking approach is `confirmValueChange = { true }` (allow the state change) then call `state.reset()` in the dialog's Cancel handler. This causes two bugs: (1) if the composition survives navigation, the `LaunchedEffect` key hasn't changed on return so the dialog silently re-appears; (2) `reset()` takes one animation frame, leaving a brief window where swiping is disabled. The correct pattern is `confirmValueChange = { newValue -> if (newValue == EndToStart) { showConfirm = true; false } else true }`. Returning `false` rejects the transition entirely — the box springs back immediately, no `reset()` call is needed, and the dialog fully controls the outcome. Remove the `LaunchedEffect` and the coroutine scope from the composable.

**`SwipeToDismissBox` `backgroundContent` clips to a rectangle — clip it to match the foreground card's shape**
`backgroundContent` in `SwipeToDismissBox` fills the full layout bounds, which is a rectangle. If the dismissible card uses rounded corners (e.g. Material 3 `Card` with `MaterialTheme.shapes.medium`), the coloured background bleeds outside those corners and appears as a square halo. Fix: add `.clip(MaterialTheme.shapes.medium)` as the first modifier on the `Box` inside `backgroundContent` to confine it to the same shape.


Compose's high-level interactive components (Button, IconButton, Card with onClick, etc.) declare their role automatically. Any element that uses a raw `.clickable {}` modifier instead — typically a Row, Box, or ListItem acting as a button — has no role by default and is therefore unreachable by keyboard navigation, switch access, and TalkBack's explore-by-touch linear mode. Always append `.semantics { role = Role.Button }` (or `RadioButton`, `Switch`, `Checkbox`) after `.clickable {}`. For toggle controls, also set `stateDescription` to the current state string (e.g. "Expanded") so TalkBack announces the result of the tap, not just the label. Pattern: `Modifier.clickable { … }.semantics { role = Role.Button; stateDescription = "…" }`.

**Status changes need `liveRegion` — visibility changes alone are silent to screen readers**
When text appears or changes in response to user action (error messages, validation hints, loading confirmators, counts), screen readers only notice if the node carries `liveRegion = LiveRegionMode.Polite` (for non-urgent updates) or `LiveRegionMode.Assertive` (for errors that must interrupt). A Composable that conditionally adds a `Text` to the tree on error will recompose visually but TalkBack will not announce it without the live region. Apply the modifier to the Text itself, not to a wrapper: `modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive }`.

**Icon-only FABs and SmallFABs need an explicit `contentDescription` on the container, not just the icon**
When a SmallFloatingActionButton contains an Icon with `contentDescription = null` and its label lives in an adjacent Surface (as in a speed-dial layout), TalkBack focuses on the FAB alone and reads nothing. Setting `contentDescription` on the Icon inside fixes the raw Icon composable but TalkBack still reads the FAB as unlabelled if the two are in separate composable trees. The reliable fix is `Modifier.semantics { contentDescription = label }` on the FAB itself, which takes precedence.

**`ModalBottomSheetProperties` requires all parameters explicitly in Material3 1.2.x**
The constructor has no default values in this version — passing only `shouldDismissOnBackPress` fails to compile. Always supply all three: `securePolicy = SecureFlagPolicy.Inherit, isFocusable = true, shouldDismissOnBackPress = false`. `SecureFlagPolicy` also needs an explicit import from `androidx.compose.ui.window`.

**Room generates no SQLite DEFAULTs without `@ColumnInfo(defaultValue=…)` — fresh-install seeds rot as the schema grows**
Room emits `NOT NULL` with no SQL `DEFAULT` for every entity field that lacks a `@ColumnInfo(defaultValue=…)` annotation. Migrations protect existing users because `ALTER TABLE … ADD COLUMN … DEFAULT …` always supplies a value. The `onCreate` seed INSERT is hand-written and must list every column explicitly — omitting any `NOT NULL` column causes a constraint violation on first open, crashing the app before any screen is shown. Two defences: (1) enumerate all non-PK columns in seed INSERTs; (2) annotate every entity field with `@ColumnInfo(defaultValue=…)` so Room's generated DDL also includes SQL `DEFAULT` clauses and the two stay in sync automatically.

**Commit a stable debug keystore to the repo**
Android generates a fresh debug keystore per machine/CI runner. Without a committed keystore, every CI build has a different signature and OTA updates are blocked — users get a "conflicting package" error and must uninstall first. Commit a single debug keystore and wire it into `signingConfigs.debug`.

**Time-critical notifications need the alarm audio stream, not the notification stream**
A notification channel created without explicit `AudioAttributes` plays at notification volume and respects Do Not Disturb — both of which users routinely silence. For any reminder that must be heard (alarm, timer, urgent alert), call `setSound(uri, AudioAttributes(USAGE_ALARM))` on the channel so it plays at alarm volume and bypasses Do Not Disturb. Channel properties are written once and then immutable — changing stream type requires a new channel ID, since the OS ignores `createNotificationChannel()` for properties on an existing channel.

**`onDismissRequest = {}` causes a stuck invisible sheet overlay**
A no-op `onDismissRequest` lets the sheet animate to its hidden state (e.g. via swipe-down), but the parent `show` flag stays `true` so the composable stays in the tree. The result: an invisible `ModalBottomSheet` overlay that blocks all touches behind it, with no way to re-open or dismiss it. Fix: bounce the sheet back to expanded in `onDismissRequest` using `sheetScope.launch { sheetState.show() }`. This preserves data-loss protection while preventing the stuck state.

**Prevent accidental dismissal of data-entry sheets**
`ModalBottomSheet` dismisses on backdrop tap and back gesture by default. For any sheet containing a form, set `onDismissRequest = { sheetScope.launch { sheetState.show() } }` and `properties = ModalBottomSheetProperties(shouldDismissOnBackPress = false)`. The only exit paths should be an explicit close button and a save/submit button.

**Hoist SheetState above the composable that uses it**
If `SheetState` (or similar stateful objects) is created inside a composable, it gets reset on recomposition. Hoist it to the parent screen so it survives the child composable's lifecycle. This also allows the parent to programmatically show/hide the sheet without losing form state.

**Theme-builder parameters must come from user state, not compile-time constants**
A dynamic colour scheme builder called with a hardcoded flag (`buildCustomColorScheme(..., isDark = false)`) compiles, runs, and looks correct in the default configuration, so the dead branch ships silently — dark mode for custom themes was unreachable for months. Same family of bug: preview swatches drawn with their own S/L constants instead of the values the builder actually applies, so the picker shows colours the theme never uses. Rule: every input the scheme builder takes must be traceable back to persisted user state, and previews must call the same resolution function as the builder (share a single `resolve…()` helper rather than duplicating constants).

**Never hardcode colours in TextStyle / typography**
Hardcoded colours in `TextStyle` entries override Material3's `LocalContentColor`, breaking contrast in non-default themes. Always omit `color` from `TextStyle` and let the theme propagate it.

**Denied "exact alarms" / notifications permissions need a Settings link, not a retry**
`AlarmManager.canScheduleExactAlarms()` (API 31+) and the `POST_NOTIFICATIONS` runtime permission can't be re-prompted with the normal permission dialog once denied — calling the same request again is a no-op. If your app schedules reminders, a denied permission silently means "nothing fires", with no indication to the user why. Use `permission/PermissionHelper.kt` to deep-link into the right Settings screen (`Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM` with a `package:` URI, or `Settings.ACTION_APP_NOTIFICATION_SETTINGS`), and surface the current state in your settings screen. Re-check the permission state on `ON_RESUME` (via a `LifecycleEventObserver`) since the user returns from the Settings app without the Activity restarting.

**Read BoxWithConstraints' maxWidth and maxHeight in its own scope**
Compose's layout scopes carry a DSL marker, so inside a nested `Row { }`, `Column { }` or `Box { }` the outer `BoxWithConstraintsScope` is no longer an implicit receiver, and `maxHeight` there fails to compile ("cannot be called in this context with an implicit receiver"). Read the constraints into plain values at the top of the `BoxWithConstraints` content (`val wide = maxWidth > maxHeight`) and pass those down.

---

### UI / UX

**Never ship partially visible controls**
`LazyRow` (and similar clipping containers) gives no affordance that content is hidden — it just clips silently. A partially visible chip or control looks like a bug and may hide required input. For short chip groups (5–8 items) in a vertical-scroll form, use `FlowRow` (wraps to next line) so nothing is hidden. Apply `@OptIn(ExperimentalLayoutApi::class)` per composable.

**Half-implemented validation is worse than no validation**
A guard that sometimes fails to catch bad input creates false confidence — users stop double-checking because they believe the app is doing it for them. If a feature is meant to prevent a harmful outcome (data corruption, wrong entry, unsafe action), implement it completely or don't ship it. A partial check that occasionally passes bad data is the worst outcome.

**UI feedback must always reference the current action**
If actions can occur in rapid succession, snackbars or toasts queue up. An UNDO or CANCEL on what *appears* to be the latest notification may actually target an earlier queued one. Cancel the current notification before showing the next so feedback always belongs to the most recent action.

**Dark theme colour tokens drift if not pinned to exact hex values**
Colour values in dark themes can drift incrementally (e.g. toward olive or gray) without anyone noticing the change in isolation. Treat all design token hex values as spec, not preference — any change is a deliberate decision reviewed against the full palette. Regular visual QA against the canonical token table catches drift before it compounds.

**Separate immediate completion feedback from long-term progress**
A "done today" indicator (e.g. 3 of 4 tasks complete) and a long-term progress indicator (e.g. level or streak progress) serve different cognitive needs — immediate reinforcement vs. sustained motivation. Conflating them in a single bar weakens both signals and makes it hard for the user to read their current state at a glance.

**Reduce border opacity to lower visual weight — don't remove borders**
Removing chip, text-field, or button borders entirely loses the affordance that a control is interactive. Setting unfocused / unselected border colour to ~40 % opacity (`outline.copy(alpha = 0.4f)`) reduces visual noise and improves form hierarchy without sacrificing interactivity cues. Apply consistently across all interactive controls on the same screen so they share a single visual weight tier.

**Section labels and values need different visual tiers — colour is the cheapest separator**
When a form has section labels ("Flow", "Symptoms") and entered values ("Medium", "2 hours"), both at the same font size and colour, nothing reads as primary. Applying `onSurfaceVariant` to labels (without changing their size) immediately pushes them into a supporting role and lets the values — already in the accent/primary colour — become the visual hero. No size changes needed; colour difference alone establishes the hierarchy.

**Fade the background, switch the text: a colour halfway between light and dark reads on neither**
To move a surface from a light theme to a dark one over time, blend only the background, and blend it in Oklab so each step changes lightness by the same amount (plain RGB is close for neutrals but dips darker than either end between two hues). Do not blend the text or hands with it: switch them in one step to whichever set has more contrast on the current background. Then check every step against your contrast floor across all preset pairs: a mid-bright foreground (red LED digits) leaves a mid-grey band where neither set reads, so hold the background nearer the end being shown until the text clears 3:1.

---

### Data / State

**Gate prediction display on window end, not window start**
A prediction window (e.g. a 5-day expected period) should remain visible as long as any part of the window is current — gate on `windowEnd >= today`, not `windowStart >= today`. Gating on the start collapses the display to zero the moment the window begins, which is precisely when it matters most. Apply the same principle to any "active range" feature: fertility windows, ovulation windows, reminders that span multiple days.

**Don't double-count with offset when SQLite immediately reflects inserts in aggregate queries**
In a Room migration loop that inserts rows one-by-one, calling `MAX(displayOrder)+1` in a subquery correctly reflects all previously-inserted rows in the same transaction — SQLite is not a snapshot. Adding a separate `offset` counter on top of that result double-counts and produces gaps (e.g., displayOrder 7, 9, 11 instead of 7, 8, 9). Remove the offset variable and let the `MAX+1` subquery self-increment across the loop.


**Insert/upsert flags need a separate edit-by-ID path**
A flag like `allowMultiple` controls whether saving a log upserts an existing row (keyed by date + category) or always inserts a new one. Neither branch handles "update this specific existing row by ID." Routing an edit through `allowMultiple = false` works only when the existing row is uniquely keyed by the natural key; using `allowMultiple = true` creates a duplicate instead. The correct pattern is a dedicated `updateInPlace(existingLog, …)` method. Callers check `existingLog != null` and take this path directly, bypassing the insert/upsert decision entirely.

**Remap all foreign keys on data import**
When importing data that generates new primary IDs (e.g. JSON/CSV restore), every foreign key referencing those IDs must also be remapped. Importing parent records with new IDs but leaving child records pointing at old IDs silently breaks relational integrity.

**Store the per-event delta on the event record, not only in the running aggregate**
When an action adds to a running total (points, balance, count), store the per-event amount on the event itself. Every deletion and undo path can then read and subtract that stored delta, keeping the aggregate in sync. An aggregate that's only ever incremented drifts away from the true value over time — the only reliable fix is a symmetric decrement path that reads from the event record.

**`remember` state resets on every tab switch — use ViewModel `StateFlow` for session-persistent UI state**
In a Compose Navigation graph with a bottom nav bar, navigating between tabs destroys and recreates each destination composable. Any state held in `remember { mutableStateOf(...) }` resets on every tab switch. For UI state that should persist within a session (e.g. a banner was dismissed, a filter was applied), hoist it into the ViewModel as a `MutableStateFlow` — the ViewModel survives recomposition. Reserve `remember` for truly ephemeral UI state (hover, in-flight animation) that is fine to lose.

**SQL `:param IS NULL` in a parameterised `OR` condition matches every row when the param is null**
A Room DAO query like `AND (:id IS NULL OR col = :id)` evaluates to `AND TRUE` when `:id` is null, returning all rows rather than only those where `col IS NULL`. This silently broadens the result set in ways that are hard to spot in testing. Fix by splitting into separate query methods — one for the null case and one for the non-null case — or handle the branch in application code before calling the DAO.

**Non-reactive suspend calls inside a `combine` lambda silently break reactivity**
Calling a `suspend` DAO function inside a `combine { }` transform reads data once at emission time and never again. If the queried table changes, the outer flow won't re-emit. Fix: promote the query to a `Flow` and include it as an additional `combine` argument so the pipeline re-fires on every table change.

**Design data models for anticipated features before you need the UI**
For features you know are coming (e.g. user export, audit logging, sharing), design the schema to accommodate them even if the UI isn't built. Retrofitting relational structure after data has accumulated is expensive and risky; an extra nullable column now costs nothing.

**Store raw values; enrich for display at render time**
Numeric values stored in the database should be raw (e.g. `"3"`, `"2.0"`) so they stay usable for stats, aggregation, and future transforms. Unit suffixes ("hours", "explosions") and scale-label mappings ("3" → "What's my name again?") belong only at the display layer, resolved by a single `enrichDisplayValue(rawValue, category)` function called just before the `Text` composable renders. This keeps storage stable, lets stats code operate directly on numbers, and means a unit change or label edit is reflected immediately without a data migration.

**Chip selected states must be unambiguous at a glance**
The default Material3 `FilterChip` selected treatment (slightly brighter text, subtle border change) requires interpretation — it fails the "readable in 100ms" bar. Override `FilterChipDefaults.filterChipColors(selectedContainerColor, selectedLabelColor)` with a high-contrast fill (e.g. amber + dark text) to make selection state immediately obvious. Encapsulate this in a shared `FormChip` wrapper so the treatment is consistent everywhere.

**Thick colored outlines read as alerts, not selections**
High-contrast colored borders (primary-colored, 2 dp or more) on chips and tiles carry the visual semantics of form-validation errors, not selection. Users must decode them rather than read them. Use filled containers for selection state — fill is visually distinct from the outlined-means-warning convention. Reserve thick colored outlines for genuine warnings or required-field indicators.

**One selection language per screen**
Using different visual paradigms for "selected" across components on the same screen (filled pill for one, thick colored border for another, filled tile for a third) forces users to decode three visual languages at once. Pick one treatment — fill-based or outline-based — and apply it to every selectable element. Spot-check by covering the labels and asking whether you can still tell what is selected and how it differs from its neighbours.

**All section headers must sit at least one weight step above body text**
When every card or section header uses the same style as its neighbours — even if it is technically a heading style — the screen reads as a flat wall. Use at minimum `titleMedium` for section headers and `bodyMedium` for content within a card; the step between them is what creates scannability. If headers and body text look the same in a quick squint test, the hierarchy is broken.

**Key configuration summaries need a visual container**
State that captures the user's entire current configuration (e.g. "X axis = Category A · Y axis = Category B") carries more decision weight than inline annotation text implies. Burying it as low-style inline text treats the most important context on the screen as incidental. Wrap configuration summaries in a surface container (even a subtle `surfaceVariant` pill) so they read as a distinct UI element rather than a label.

---

### Code Quality / Review

**Pin GitHub Actions to a full commit SHA, not a floating version tag**
Floating tags (`@v4`, `@v7`) can be yanked, deprecated, or removed by the action author. When GitHub cannot resolve the reference at workflow startup, every run fails immediately with `startup_failure` — before any job even starts, so there are no logs to debug from. Always pin to a full 40-character SHA with a version comment: `actions/checkout@df4cb1c069e1874edd31b4311f1884172cec0e10 # v6.0.3`. Dependabot keeps these up to date automatically when the `github-actions` ecosystem is enabled in `.github/dependabot.yml`.

**Branch protection blocks force push — use merge, not rebase, for conflict resolution**
When a branch is protected against force push and upstream has moved on, `git rebase origin/main` rewrites local history that can no longer be pushed. The only forward path is `git merge origin/main`, which creates a merge commit but preserves the existing remote history. If both branches claimed the same version string, resolve by bumping the lower-priority branch's version upward in the same merge commit — don't leave the version collision for the reviewer to spot.

**A parameter present in a function signature but never forwarded at the call site**
A function may accept a flag (`wcag: Boolean = false`) and correctly wire it through internally, yet if the call site omits it the flag silently takes its default for every caller. Function signature looks correct, internal logic looks correct — only the gap between them is wrong. This is especially common in theming chains, feature flags, and composable parameter cascades where defaults mask the omission. When adding a parameter to a shared function, grep all call sites and verify each one explicitly passes the new argument.

**Primitive arrays don't have every collection function**
`IntArray` (an `appWidgetIds` from the launcher) has `map`, `filter` and `forEach`, but not `mapNotNull`: `ids.mapNotNull { ... }` fails to compile, and Kotlin reports it as `Unresolved reference 'it'`, which points away from the cause. Call `asList()` first. The scratch Gradle project here compiles `data/model` only, so a slip like this in `widget/` shows up first in CI.

---

### Auth

**Auth state transitions need explicit guards**
Don't assume UI flow enforces auth invariants. Guard at the data layer: block enabling biometric if no PIN exists; clear dependent auth factors when a prerequisite is removed. Silent auth gaps (biometric enabled, PIN removed, lock screen never triggers) are worse than a visible error.

**Never make "no exact-alarm permission" mean "no reminder at all"**
`AlarmScheduler.schedule` early-returned when `canScheduleExactAlarms()` was false, so on Android 12+ a revoked or never-granted permission silently dropped every reminder with no error and no fallback. `setExactAndAllowWhileIdle` and `setAndAllowWhileIdle` take the same arguments: branch on the permission and fall back to the inexact variant, so the worst case is a reminder delayed by system batching instead of one that never fires. Pair the fallback with a settings-screen indicator (PermissionHelper) so users can restore exact delivery; the two mechanisms cover different failure modes and both are needed.

---

### App widgets

**For a clock widget, host the platform AnalogClock instead of drawing the time yourself**
Since Android 12 an AnalogClock in RemoteViews takes a timezone (`setString(id, "setTimeZone", zoneId)`), dial and hand drawables (`setIcon(id, "setDial", icon)` and friends) and tint lists (`setColorStateList(id, "setDialTintList", csl)`). The launcher ticks it, handles daylight saving, and can sweep a second hand, with no alarms, no periodic updates and no battery cost to the app. Drawing a bitmap yourself means an update at least once a minute, drift, and no second hand. Ship the faces as white vector drawables and colour them with tints: large bitmaps in RemoteViews go over Binder and hit the 1 MB transaction limit.

**AnalogClock centres every drawable and only ever scales down**
Each of the dial, hour, minute and second drawables is drawn centred on the view at its intrinsic size, shrunk to fit if needed and never enlarged. So all four must share one viewport and intrinsic size, with hands drawn pointing at 12 from the viewport centre, and the intrinsic size sets the largest the clock can get. A background ImageView behind it needs `scaleType="centerInside"` (also shrink-only) to stay the same size as the dial at every widget size. The scale for all four comes from the dial's intrinsic size, so a face with no markings still needs a full-size dial: an empty vector of the same size with one invisible path, not no dial.

**A widget update with the same layout id is re-applied, not re-inflated**
When `updateAppWidget` gets RemoteViews with the layout id the host already shows, the host replays the actions onto the existing views. Anything an earlier update set and the new one does not touch stays. Turning a second hand off by simply not setting it leaves the old hand ticking. Either set every property on every update, or give mutually exclusive states different layout files so the host inflates fresh (`widget_clock` and `widget_clock_seconds`).

**A TextClock with no timezone follows the phone's, trip included**
For "the phone's time" in a widget, set the TextClock's zone to null (`setString(id, "setTimeZone", null)`) rather than the phone's zone at build time. With no zone it uses the default and listens for the phone's timezone changing, so it is right the moment the plane lands, with no rebuild. Set the null on every update all the same: the host re-applies actions to the existing view (above), which may still hold a zone from the clock's own-time setting.

**An exported configure activity must check the widget id is yours**
The APPWIDGET_CONFIGURE activity has to be exported so the launcher can start it, which means any app can start it with any id. Check `AppWidgetManager.getAppWidgetInfo(id)?.provider` is your provider before reading or writing anything, and call `setResult(RESULT_CANCELED)` first thing so backing out of first-time setup removes the half-placed widget.

**To lay a live view over a widget's AnalogClock, build one RemoteViews per size**
RemoteViews has no aspect-ratio or percentage layout, and the dial is a square as big as the clock area's shorter side, so a date window on the 3 o'clock radius needs a margin computed from the widget's size. On API 31+ pass `RemoteViews(Map<SizeF, RemoteViews>)` built from `OPTION_APPWIDGET_SIZES` (fall back to min/max width and height), set the offset with `setViewLayoutMargin(..., MARGIN_LEFT, dp, COMPLEX_UNIT_DIP)`, and rebuild in `onAppWidgetOptionsChanged`. Keep the arithmetic in a pure function next to the layout constants it mirrors (`DateWindow.kt`), and use MARGIN_LEFT, not START: 3 o'clock is on the right in every language.

**A widget view takes one background tint: nest two views for a fill and a frame**
A shape background tinted with `setColorStateList(id, "setBackgroundTintList", ...)` comes out in one colour, so a box whose fill and outline are set apart can't be one view with a layer-list. Wrap it: the outer FrameLayout carries the fill (a solid shape, tinted, or tinted `Color.TRANSPARENT` for none: SRC_IN keeps the tint's alpha), the inner LinearLayout the outline and the padding. Keep layout margins on the outer view and padding on the inner one. Set both tints on every update: the host re-applies onto the views it has.

**Put anything the hands pass over under the AnalogClock, not on top of it**
AnalogClock draws its dial and hands in one view, so a date window, sub-dial or label is either under both or over both. Over both means the hands slide under the date, which no watch does. Put the view before the AnalogClock in the FrameLayout and leave its spot empty in the dial artwork (the `_date` dials clear 3 o'clock), so it shows through and the hands sweep across it. A Compose preview has the same stacking: an `AndroidView` draws in composition order, so give the AnalogClock its own `AndroidView` composed after the overlay, rather than one frame with the overlay drawn on top in Compose.

**A widget view cannot change on the hour by itself: rebuild with an inexact, non-waking alarm**
TextClock text changes on its own, but nothing else about the view does, so "Sunday in red" needs the app to rebuild the widget when the day changes in the clock's timezone. Schedule one `AlarmManager.setWindow(RTC, ...)` for the earliest change across all such widgets: no permission (exact alarms need one), and RTC rather than RTC_WAKEUP, so a sleeping phone is not woken and the update lands when the screen next comes on, which is when anyone looks. Re-arm on every widget update (boot and app updates send APPWIDGET_UPDATE), and cancel when no widget needs it. Only schedule the boundaries that change something (Sunday start and end), not every midnight.

**Fade a tinted widget ImageView with setImageAlpha, not the tint's alpha**
A translucent `setImageTintList` colour on a vector background did not fade it on device, while the same colour as a background tint on a shape did. Tint with the opaque colour and send the opacity through `setInt(id, "setImageAlpha", alpha)`. Check transparency on a real launcher: a browser or SVG mock-up composites alpha the textbook way and hides this.

**A widget cannot change a view's font: one view per font, or one layout per style**
RemoteViews has no remotable way to set a typeface. For a short list of fonts on one view (the face label), put one view per font in the layout and set every one's visibility on every update, since the host re-applies onto the views it already has. When the font comes with other layout differences (the digital styles, stacked digits), give each style its own layout file, generated from one template so they cannot drift, and let the layout id change force a fresh inflate.

**Centre a group, not its parts: put what belongs together in one column**
The digital face's label was a separate view lifted above a centred time-and-date block, so with the label on, the whole group sat high in the circle. Laying the label, time and date out in one centred column keeps the group centred whatever is shown, without arithmetic.

**A widget layout gets system fonts only: the host ignores the app's font resources**
The host inflates RemoteViews in a restricted context (`createApplicationContext(..., CONTEXT_RESTRICTED)`), and TextView loads an `android:fontFamily="@font/..."` resource only when its context is not restricted. Otherwise it reads the attribute as a family name, finds none, and falls back to the default font, with no error anywhere. The app's own preview loads the font, so the two disagree and only a real launcher shows it. Use the system families the host resolves by name (`sans-serif-condensed`, `serif`, `monospace`, `casual`, `cursive`, `sans-serif-smallcaps`). Neither does an XML font family, a custom TextView subclass (the host only inflates classes marked `@RemoteView`), or a span carrying a Typeface (it crosses processes as a local reference and arrives null). A display that needs its own glyphs, such as seven segments, has to be pictures the app swaps itself (next entry). An earlier entry here said a bundled font was the way round that, from the in-app preview alone. Check a widget capability against the platform source (`RemoteViews`, `TextView`) or a real launcher before building on it.

**If a widget must show the time in pictures, redraw it with a non-waking exact alarm and keep an inexact one behind it**
One white vector per digit, tinted, swapped with `setImageViewResource` at the start of each minute by `setExact(RTC, ...)`: no bitmaps over Binder, and the picture rows are sized from the same advances as the font so the layout arithmetic still holds. An RTC (non-waking) alarm is held while the screen is off and delivered as soon as it comes on, so the cost is only while the screen is on and the first redraw after waking is immediate; a package with a bound widget sits in the ACTIVE standby bucket, so the alarm isn't rationed. Exact alarms need `SCHEDULE_EXACT_ALARM` (off by default from Android 14 for apps targeting 13 or later, and that includes an update that adds it, so widgets placed before the update need to ask from the home screen; ask with `ACTION_REQUEST_SCHEDULE_EXACT_ALARM`, and hear about a grant from `ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`, which is sent to the package, so a manifest receiver gets it). Turning it off cancels the exact alarms and kills the app without a word, which would freeze the last minute on screen: keep an inexact alarm a quarter of an hour out that every redraw pushes back, so it only fires once the redraws stop, and build the clock from TextClocks when the permission is missing. Draw the unlit segments as a second picture under each digit, and fade both with `setImageAlpha`, not a translucent tint.

**Round a widget panel's corners at runtime with its outline, not the drawable**
A vector background stretched to a new aspect ratio stretches its corners into ellipses, and a shape drawable's corner radius is fixed in the XML. For a panel whose size is worked out per widget size (the digital face), use a plain rectangle drawable with `scaleType="fitXY"` and `android:clipToOutline="true"`, size the view with `setViewLayoutWidth`/`Height`, and set the radius with `setViewOutlinePreferredRadius` (API 31). Half the height gives a pill. Tint and image alpha work as on any ImageView.

**A widget's default size comes from its type: register one type per size and place the one that fits**
Android places a widget at its provider's `targetCellWidth` and `targetCellHeight`, and gives the app no way to resize a placed widget or remove one. To place clocks at different sizes, declare a provider per size (a subclass sharing all the code, with its own widget info) and ask for the right one with `requestPinAppWidget`. Keep the original provider's class name, or every placed widget is orphaned. Route every id lookup (`getAppWidgetIds`, "is this ours") through one helper that covers all the types; the app's own broadcasts can keep going to a single receiver, which looks after them all.

**A phone's cells are taller than wide: make a widget wider, not taller**
Android's reference grid, held upright, is about 73n - 16dp wide by 118m - 16dp tall for n by m cells. Anything sized to fit a box (a round dial, a line of digits, digits stacked two by two) is held back by the width, so a 2 x 3 widget shows nothing bigger than a 2 x 2. Run the candidate sizes through the app's own sizing code before choosing a default; the obvious "tall shape for a tall face" was wrong here. Then try them on a real phone: grids differ by phone and launcher, and a label row under the dial takes height, so on a large Samsung 3 x 3 suited the hands better than the reference grid's 3 x 2.

**Set a pinned widget up before placing it, and save its settings from a receiver no other app can reach**
A launcher doesn't open the configure activity for a widget placed with `requestPinAppWidget`; the callback `PendingIntent` is the app's cue, with `EXTRA_APPWIDGET_ID` filled in by the system (so it must be mutable, and explicit). Carry the settings in it to a receiver with `exported="false"`: an exported widget provider would let any app write a widget's settings. Put a `RemoteViews` of the finished widget in the extras under `EXTRA_APPWIDGET_PREVIEW` so the confirmation shows it. Keep the editor open behind the launcher's confirmation and close it when the receiver reports the placement, so backing out of the confirmation keeps what was set up.

**When the app can place a widget again, keep a removed widget's settings instead of deleting them**
`onDeleted` is the only notice a widget is gone, and a user who removes a clock until the next trip doesn't expect to set it up from scratch. Move its settings to a key of its own there (newest first, with the time), drop copies with the same settings so the list doesn't fill with twins, cap it, and let the user forget one explicitly, with a confirmation. Placing one again passes its key through the pin callback, so it leaves the list only once it is really back on the home screen.

**A widget id Android reports may be on no home screen: let the user take it off the list**
`getAppWidgetIds` lists every id bound to the provider, and a launcher can answer `requestPinAppWidget` (callback and all, so the settings get saved) and then never put the widget down. The id stays bound, no `onDeleted` comes, and only the host that holds it can delete it, so a list built from those ids shows a clock nobody can remove. Give each listed clock a way off the list: put its settings away as removal would, and remember the id as hidden rather than trusting the launcher. Clear the mark when the id is set up again or deleted, so a widget that was there after all comes back.

### Editing screens

**A screen holding a draft needs its own back handling**
A settings screen that edits a copy and saves on a button loses the copy to the system back, which finishes the activity without a word, and a dialog on top makes it worse: one back closes the dialog, the next takes the whole draft. Keep the state the screen opened on beside the draft, and while they differ intercept back (`BackHandler(enabled = changed)`) and the close button with Save / Discard / Keep editing, where back and a tap outside keep editing. With nothing changed, let back leave straight away.
