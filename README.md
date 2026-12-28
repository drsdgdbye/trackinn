# <img src="screenshots/icon.png" width="40" alt="" /> TrackInn

[![Latest release](https://img.shields.io/github/v/release/drsdgdbye/trackinn?color=E02639)](https://github.com/drsdgdbye/trackinn/releases/latest)
![API Level](https://img.shields.io/badge/API-28-orange)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-purple)
![License](https://img.shields.io/badge/license-WTFPL-red)

TrackInn is an offline-first Android app for tasks, nutrition, meditation, and body measurements. Your records stay on your device. No account or cloud sync is required.

## What it does

TrackInn is built around four independent modules that can be enabled or disabled individually. The app is available in English and Russian.

### Todo

A simple task list with manual ordering. Tasks can be reordered via drag-and-drop. Each task optionally has a deadline (date + time), and the text color gradually shifts from the theme’s text color to amber and red as the deadline approaches. Tasks can be added to Google Calendar with one tap. A top bar provides quick access to clear all completed tasks.

Double-tap a task to copy its text. Swipe right to complete or reopen it, or left to delete it after confirmation. Share text or a link from another Android app to open a new task draft in TrackInn. If a draft is already open, you can keep editing it or replace its text.

### Calorie tracker

Track meals across four categories: breakfast, lunch, snack, dinner. The app maintains a local product database with per-100g nutritional values (calories, protein, fat, carbs) and supports composite dishes — recipes made of multiple ingredients with automatic calorie calculation. A built-in product editor lets you manage your food database. The daily summary shows progress toward your calorie goal and how many calories you’re over it. The diary and statistics share a color-coded breakdown of protein, fat and carbs. A statistics screen provides a dashboard with daily/weekly/monthly summaries, bar charts, and a GitHub-style heatmap calendar.

Swipe right on a meal entry to edit its name or portion size without changing the catalog product. Swipe left to delete the entry after confirmation.

#### Log food by piece

Each meal header shows its calorie total, even when collapsed. To count individual items, set **Weight per piece** or **Volume per piece** in the product editor. Keep the nutrition values per 100 g or 100 ml. The editor also previews the nutrition for one piece.

When logging food or adding a recipe ingredient, switch between **Pieces** and **Grams** or **Milliliters**. For example, half a 105 g banana is 52.5 g, and two 330 ml cans are 660 ml. You can also enter fractional amounts directly. Leave the piece size blank to use only grams or milliliters.

Diary entries keep the original portion even if you later change the product. Repeating an entry from **Recently added** uses that saved portion. Selecting the product through search uses the current piece size with your last piece count.

#### Find and repeat meals

With the search field empty, **Recently added** shows up to 20 distinct foods from all meals. Tap one to reuse its last portion, or adjust the amount before adding it. The card shows nutrition for that portion rather than for 100 g or 100 ml.

Search by word fragments in any order, by recipe ingredients, or by a local barcode. For example, `bre chick` matches “Chicken breast”, and `banana milk` can find a smoothie containing both. Matches are highlighted. If nothing matches directly, TrackInn looks for similar spellings. Among equally relevant results, it favors foods you use often, especially for the selected meal.

**All**, **Products**, and **Dishes** show counts for the full result set, including items loaded as you scroll. Selecting a result saves the query on this device. Tap one of the last 10 distinct queries to repeat it, or tap its × to remove it.

#### Macro targets

Enable **Settings → Goals → Macro targets** to split your daily calories between protein, fat, and carbs. The default is 30/30/40. Changes save when the percentages total 100. The diary shows grams consumed, targets, and the difference for each macro.

In **Macro balance**, tap a day to see how it compares with your current targets. Aim for 90–100% of daily calories. Up to 1% over still counts toward your calorie goal and streak. For macro balance, each macro must also be within 5 percentage points of its target. Days without entries and an unfinished day in progress are excluded from the success rate.

#### Share products and recipes

Double-tap a catalog card to copy it, then paste it into a message. Recipes include ingredient quantities and cooked weight. To import, copy the full message and tap the clipboard icon in **Products** or **Dishes**, or share the text to TrackInn through Android. Review the matches and resolve any conflicts before saving.

Cards with piece sizes or fractional recipe quantities use format v2 and require TrackInn 1.3.12 or later to import. Earlier v1 cards still work.

#### Barcode lookup

Packaged foods can be scanned from the product catalog, meal diary, or recipe editor. Scan an EAN-13, EAN-8, or UPC-A barcode, or enter its digits manually. TrackInn searches the local catalog first and queries [Open Food Facts](https://world.openfoodfacts.org/) only when the code is missing locally. Review online values against the label before saving. Camera frames stay on the device. Open Food Facts data is available under the [ODbL](https://opendatacommons.org/licenses/odbl/1-0/).

#### JSON product import and export

Use **Settings → Product catalog** to export or import a JSON file containing products only. To transfer recipes, diary entries, and other app data as well, use **Settings → Full backup** instead. Restoring a full backup replaces current data after confirmation.

Products can be imported from a JSON file. The JSON must contain an array of product objects. Example:

```json
[
  {
    "name": "Chicken breast",
    "category": "Meat",
    "unit": "GRAM",
    "pieceSize": 150,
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
| `unit` | String | No | `"GRAM"` (default) or `"ML"` |
| `pieceSize` | Number | No | Grams or milliliters per piece, positive with up to two decimal places |
| `barcode` | String | No | EAN-8, EAN-13, or UPC-A barcode |
| `caloriesPer100` | Number | Yes | kcal per 100 g or ml |
| `proteinPer100` | Number | Yes | Protein (g) per 100 g or ml |
| `fatPer100` | Number | Yes | Fat (g) per 100 g or ml |
| `carbsPer100` | Number | Yes | Carbs (g) per 100 g or ml |

> Catalog import skips products with a matching barcode or name. Name comparisons ignore case and surrounding spaces.

### Weight and waist measurements

Tap **Add weight** to record a weigh-in in kilograms. The previous value is selected so you can replace it immediately. TrackInn records the date and time automatically.

Turn on **Settings → Goals → Waist circumference** to track your waist in centimeters and optionally set a target. The **Weight** tab becomes **Measurements**, with separate **+ Weight** and **+ Waist** buttons. Turning waist tracking off hides those measurements and keeps their history and target. Disabling the entire module deletes both histories after confirmation.

Filter the timeline by **All**, **Weight**, or **Waist**. Swipe right to edit a measurement or left to delete it after confirmation. Each change compares measurements of the same kind. Green means you moved closer to your target, whether you gained or lost weight.

**Measurement statistics** shows separate trend charts for the last 7 days, 30 days, 12 months, or all time. Each chart shows the target line when set, along with the minimum, maximum, and average. JSON backups include both histories and their targets. Backups made before waist tracking was added still work.

### Meditation timer

A configurable meditation timer with a circular progress ring and checkpoint markers. Timers support a preparation countdown, multiple checkpoints with separate sounds, and five built-in sounds (plink, bell, chime, gong, drop). Sessions are recorded to a local history with completion status and can be filtered by date range. The statistics screen includes a dashboard with key metrics (total sessions, time, streak, completion rate), weekly bar charts, and a GitHub-style heatmap calendar showing meditation intensity.

### Settings and customization

Open **Settings → Appearance → Color theme** to choose Pomegranate (default), Basil, Lavender, or Mocha. The palette applies immediately to headers, controls, navigation, and charts. Choose Light, Dark, or System mode separately. Your palette is saved and included in JSON backups.

Modules can be toggled on or off; disabling a module requires confirmation because it clears that module’s history. App data can be exported and restored as JSON.

## Installation

1. Download the latest `.apk` from [Releases](https://github.com/drsdgdbye/trackinn/releases/latest)
2. On your device, enable **Unknown sources** in security settings
3. Disable **Play Protect** scanning (the APK is self-signed, so Play Protect will block installation)
4. Install the APK

> Publication in Google Play Store is in progress.

## Screenshots

Captured on a Nothing A015 with TrackInn set to English.

### Color palettes

Pomegranate, Basil, Lavender, and Mocha from left to right, in light and dark mode.

![Four TrackInn color palettes in light and dark mode](screenshots/en-color-themes.png)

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
