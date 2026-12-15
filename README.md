# <img src="screenshots/icon.png" width="40" alt="" /> TrackInn

[![Release v1.3.5](https://img.shields.io/badge/release-v1.3.5-E02639)](https://github.com/drsdgdbye/trackinn/releases/tag/v1.3.5)
![API Level](https://img.shields.io/badge/API-28-orange)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-purple)
![License](https://img.shields.io/badge/license-WTFPL-red)

TrackInn is an offline-first Android app that combines a task tracker, calorie counter, meditation timer, and weight tracker into a single interface. No accounts, no cloud sync — everything stays on your device.

## What it does

TrackInn is built around four independent modules that can be enabled or disabled individually. The app is fully bilingual (English and Russian) and supports light, dark, and system themes.

### Todo

A simple task list with manual ordering. Tasks can be reordered via drag-and-drop. Each task optionally has a deadline (date + time), and the text color gradually shifts from the theme’s text color to amber and red as the deadline approaches. Tasks can be added to Google Calendar with one tap. A top bar provides quick access to clear all completed tasks.

### Calorie tracker

Track meals across four categories: breakfast, lunch, snack, dinner. The app maintains a local product database with per-100g nutritional values (calories, protein, fat, carbs) and supports composite dishes — recipes made of multiple ingredients with automatic calorie calculation. A built-in product editor lets you manage your food database. The daily summary shows progress toward your calorie goal and how many calories you’re over it. The diary and statistics share a color-coded breakdown of protein, fat and carbs. A statistics screen provides a dashboard with daily/weekly/monthly summaries, bar charts, and a GitHub-style heatmap calendar.

#### JSON product import

Packaged foods can be scanned from the product catalog, meal diary, or recipe editor. Scan an EAN-13, EAN-8, or UPC-A barcode, or enter its digits manually. TrackInn searches the local catalog first and queries [Open Food Facts](https://world.openfoodfacts.org/) only when the code is missing locally. Review online values against the label before saving. Camera frames stay on the device. Open Food Facts data is available under the [ODbL](https://opendatacommons.org/licenses/odbl/1-0/).

Products can be imported from a JSON file. The JSON must contain an array of product objects. Example:

```json
[
  {
    "name": "Chicken breast",
    "category": "Meat",
    "unit": "GRAM",
    "caloriesPer100": 165,
    "proteinPer100": 31,
    "fatPer100": 4,
    "carbsPer100": 0
  },
  {
    "name": "Rice (cooked)",
    "category": "Grains",
    "unit": "GRAM",
    "caloriesPer100": 130,
    "proteinPer100": 3,
    "fatPer100": 0,
    "carbsPer100": 28
  }
]
```

**Schema fields:**

| Field | Type | Required | Description |
|---|---|---|---|
| `name` | String | Yes | Product name |
| `category` | String | No | Category (e.g. "Meat", "Grains", "Dairy") |
| `unit` | String | No | Default unit, defaults to `"GRAM"` |
| `caloriesPer100` | Number | Yes | kcal per 100 g or ml |
| `proteinPer100` | Number | Yes | Protein (g) per 100 g or ml |
| `fatPer100` | Number | Yes | Fat (g) per 100 g or ml |
| `carbsPer100` | Number | Yes | Carbs (g) per 100 g or ml |

> Imported products are merged by name — duplicate names are skipped.

### Weight tracking

Log daily weight measurements and track your progress over time. A statistics screen with a line chart shows your weight trend. History can be reviewed and individual entries can be edited or deleted.

### Meditation timer

A configurable meditation timer with a circular progress ring and checkpoint markers. Timers support a preparation countdown, multiple checkpoints with separate sounds, and five built-in sounds (plink, bell, chime, gong, drop). Sessions are recorded to a local history with completion status and can be filtered by date range. The statistics screen includes a dashboard with key metrics (total sessions, time, streak, completion rate), weekly bar charts, and a GitHub-style heatmap calendar showing meditation intensity.

### Settings and customization

The light and dark themes define status colors automatically. Modules can be toggled on or off; when disabling a module, the app warns and offers to wipe its history. All data can be exported to and imported from JSON.

## Installation

1. Download the latest `.apk` from [Releases](https://github.com/drsdgdbye/trackinn/releases/latest)
2. On your device, enable **Unknown sources** in security settings
3. Disable **Play Protect** scanning (the APK is self-signed, so Play Protect will block installation)
4. Install the APK

> Publication in Google Play Store is in progress.

## Screenshots

Captured on a Nothing A015 with TrackInn set to English.

### Light and dark themes

| Tasks | Food diary | Meditation | Weight | Settings |
|---|---|---|---|---|
| ![Tasks](screenshots/en-tasks-light.png) | ![Meals and macros](screenshots/en-food-light.png) | ![Timers](screenshots/en-meditation-light.png) | ![Weigh-ins](screenshots/en-weight-light.png) | ![Settings](screenshots/en-settings-light.png) |
| ![Tasks in dark mode](screenshots/en-tasks.png) | ![Food diary in dark mode](screenshots/en-food.png) | ![Timers in dark mode](screenshots/en-meditation.png) | ![Weight in dark mode](screenshots/en-weight.png) | ![Settings in dark mode](screenshots/en-settings.png) |

### Quick actions

| New task sheet | Barcode scanner | Manual barcode entry | Meditation sound previews |
|---|---|---|---|
| ![Create a task without leaving the list](screenshots/en-new-task.png) | ![Barcode scanner with a red guide line](screenshots/en-barcode.png) | ![Enter a barcode without the camera](screenshots/en-barcode-manual.png) | ![Select and preview meditation sounds](screenshots/en-sounds.png) |

### Products, recipes and portions

| Product catalog | Nutrition editor | Recipe | Portion size |
|---|---|---|---|
| ![Search and filter products](screenshots/en-products.png) | ![Product editor with nutrition and barcode fields](screenshots/en-product-editor.png) | ![Ingredients and cooked weight](screenshots/en-dish-editor.png) | ![Choose a portion](screenshots/en-portion.png) |

### Statistics

| Daily calories | Meditation history |
|---|---|
| ![Daily calories and macros](screenshots/en-calorie-stats-light.png) | ![Meditation history](screenshots/en-meditation-stats.png) |

## Tech stack

| Component | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Database | Room |
| Preferences | DataStore |
| Navigation | Navigation Compose |
| Drag-and-drop | sh.calvin.reorderable |
| Charts | Vico |
| Annotation processing | KSP |

## Development

The `:app` module uses Clean Architecture and MVVM (`ui → domain ← data`).
ViewModels receive use cases from `di/AppContainer.kt`. Each use case exposes
a single `invoke` operation. The `domain` layer defines the models and repository
interfaces. The `data` layer contains repository implementations, Room mappers,
DataStore preferences, and the backup format.

From the project root, run `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`
to run JVM tests and Android Lint and build the debug APK. The JVM tests also check
architectural boundaries. To test database migrations on a connected Android test
device, run `./gradlew :app:connectedDebugAndroidTest`.

See [AGENTS.md](AGENTS.md) for development guidelines and task-specific instructions.

## License

This project is licensed under the [WTFPL](https://www.wtfpl.net/).
