# Second Timezone

An Android home screen widget: an analogue or digital clock for any timezone, with your choice of face and colours.

- **Any timezone.** Search by city, region or offset (`+5:30`, `utc-3`). Each place shows its UTC offset and how far ahead or behind it is.
- **One clock, one setup.** Every widget you place has its own timezone, label, face, background and colours. Tap a clock to change it.
- **Put away, not lost.** Removing a clock from the home screen keeps it in the app under Put away, settings and all, ready to place again for the next trip. Forget it there to delete it.
- **Set up first, placed to fit.** Add clock in the app opens the clock's settings before it goes on the home screen, then places it at a size that suits the face: four cells across for Digital, LCD and LED, three cells square for the others. The home screen's widget list has both, Timezone clock and Wide timezone clock. Android won't let an app resize a placed widget, so a clock switched to a digital face says to drag it wider.
- **Build your own analogue face** from 11 markings (none, dots, fives, batons, minutes, railway, quarter numerals, all the hour numerals, minute numerals, pilot, chronograph), 11 hands (from tapered and sword to a wavy squiggle, or no hands at all: pointers or orbiting dots) and a rim (none, a line or a band). Or start from one of ten presets: Minimal, Classic, Bold, Numerals, Chronograph, Pilot, Wall clock, Station, Pop and Orbit.
- **Digital faces too:** Digital, Stacked (hours over minutes), and seven-segment LCD and LED.
- **Circle, squircle or no background**, with adjustable opacity. On the squircle the markings follow its edge, as on a square wall clock.
- **Date on any face:** off, date, or day and date (Sunday in red), in a window at 3 o'clock or under the digits.
- **Day or night there, at a glance:** a sun or moon, or the time difference from your phone ("+5"), in a small dial towards 6 o'clock or beside the date.
- **Hands and digits:** a clock with hands can show the time in digits towards 6 o'clock as well, its own or your phone's, like an ana-digi watch. With the sun and moon on too, the digits sit above them. Give it its own background, text and rim colours, or leave it matching the clock.
- **Fade to night colours.** Pick a second set of colours for the night and the face fades to them over the hour around 18:00 there, and back around 6:00. The background blends in steps; the hands and time switch once, to whichever set reads better.
- **Digital in six fonts** (Clean, Thin, Bold, Condensed, Serif, Mono), and every digital face **in 12 or 24 hours:** follow the phone's setting or pick one per clock. The digits sit on a landscape panel fitted around them, like a bedside clock's display, so a wide widget gets big digits. On a wide, short widget the weekday and AM/PM sit to the left of the time and the date to the right, like a wall clock.
- **Colours:** nine presets, or pick your own for the background, markings, hands and second hand, by day and, if the clock fades, at night. The app tells you when the hands would be hard to read.
- **Label under the clock or written on the face** in one of seven fonts, or no label.
- **Optional seconds**, per widget: a second hand, or seconds on the digital face (not on Stacked, LCD or LED).
- **Weekday label** in the clock's own timezone, so you can see when it is already tomorrow there.
- **A clock board in the app.** Open the app to see your clocks large and ticking, as they look on the home screen, with how far ahead or behind each one is.
- **No battery cost, LCD and LED aside.** The widget hosts the platform `AnalogClock` (or `TextClock`s for the digital face), which the launcher ticks. The app's own alarm redraws a clock only when something on it changes with the hour (Sunday turning red, day turning to night, a step of the dusk fade, a daylight-saving change), without waking the phone.
- **LCD and LED are redrawn by the app.** A widget can't use an app's fonts, so on the home screen their digits are pictures the app swaps at the start of each minute while the screen is on. That takes Android's "Alarms & reminders" permission, asked for when you pick one of them; without it they show the time in the phone's font, with "Tap to allow alarms" under the clock. It is the app's only permission, and those two faces are the only ones that use it.

Requires Android 12 (API 31) or later.

## How it works

| Piece | Where |
|---|---|
| Widget provider | `widget/ClockWidgetProvider.kt` |
| Widget types and their sizes | `widget/WidgetTypes.kt`, `data/model/WidgetShape.kt`, `res/xml/clock_widget*_info.xml` |
| Placing a clock set up in the app | `widget/ClockPlacement.kt` |
| Put-away clocks (removed from the home screen, kept) | `data/model/SavedClocks.kt`, `widget/ClockWidgetStore.kt` |
| Building the widget's views | `widget/ClockRemoteViews.kt`, layouts `res/layout/widget_clock*.xml` |
| Per-widget settings screen | `widget/ClockConfigActivity.kt`, `ClockConfigScreen.kt`, `ClockConfigViewModel.kt` |
| Per-widget storage (DataStore) | `widget/ClockWidgetStore.kt` |
| Settings model, presets, contrast | `data/model/ClockConfig.kt` |
| Date window placement per widget size | `data/model/DateWindow.kt` |
| Time in digits towards 6 o'clock, and sharing it with the sub-dial | `data/model/TimeWindow.kt` |
| Day/night, time difference, refresh times | `data/model/DayNight.kt`, `widget/WidgetRefresh.kt` |
| Fade to night colours, colour blending | `data/model/NightFade.kt` |
| Digital sizing and patterns | `data/model/DigitalClock.kt` |
| Digital layouts, one per style | `tools/generate_widget_layouts.py` → `res/layout/widget_digital_*.xml` |
| Seven-segment digits (LCD, LED): fonts for the previews, pictures for the widget | `tools/generate_segment_fonts.py` → `res/font/segment_*.ttf`, `res/drawable/segment_*.xml` |
| Redrawing LCD and LED each minute | `widget/MinuteRedraw.kt`, `widget/RedrawPermission.kt` |
| Timezone list, search, offset wording | `data/model/TimeZones.kt` |
| Clock board on the app's home screen | `ui/screens/home/`, `data/model/PlacedClocks.kt` |
| Live preview (same AnalogClock as the widget) | `ui/components/ClockPreview.kt` |
| Face artwork | `tools/generate_clock_faces.py` → `res/drawable/clock_*.xml` |

### Adding a face

An analogue face is three parts chosen apart: markings, hands and rim.

1. Add a function to `tools/generate_clock_faces.py` and register it in `MARKS`, `HANDS` or `RIMS`. Markings take `date`: with it, clear 3 o'clock for the date window. Place markings with `polar`, `radial_line`, `ring_d` and `numeral` so they follow the squircle's edge too, and keep them inside radius 90, where a rim goes.
2. Run `python3 tools/generate_clock_faces.py`. It also writes `widget/GeneratedFaceDrawables.kt`, the table from the settings to the drawables.
3. Add the entry to `DialMarks`, `HandStyle` or `DialRim` (`data/model/ClockConfig.kt`) with the same id, in the same order. For a ready-made look, add an `AnalogueStyle`.

Everything is drawn in white on a 200 x 200 viewport centred on (100, 100); colour comes from tints at runtime.

## Building

CI builds, tests and lints every PR (`.github/workflows/build.yml`, via the shared workflows in `mapgie/android-Actions`).

```bash
gradle assembleDebug
gradle :app:test
gradle :app:lintDebug
python3 ../android-Actions/.github/actions/a11y-check/a11y_check.py
```

## Releasing

Every PR that touches app code adds a fragment in `changelog/unreleased/` (see its README). Run the **Release** workflow to consolidate fragments into `CHANGELOG.md`, bump the version and publish a GitHub Release.

Built from [Android-App-Template](https://github.com/mapgie/android-app-template).
