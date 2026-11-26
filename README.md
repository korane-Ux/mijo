# Mijo · RecipeBox

Native Android recipe manager written in Kotlin with Jetpack Compose (project theme 2, RecipeBox).

Mijo is a little cooking pot who lives in the app. He reads the steps out loud while your hands are covered in flour, listens to voice commands ("next", "repeat", "timer 5 minutes"), and answers questions in a chat: what can I cook with eggs, how do I replace butter, how many °C is 350 °F. Under the character there is a classic, well-tested recipe manager built on Room.

## What the brief asks, and where it is

| Requirement | Where to look |
|---|---|
| Entities Recipe, Ingredient, RecipeIngredient | `data/local/entity/Entities.kt`. RecipeIngredient is the junction table of a many-to-many relation and carries `quantity`, `unit` and `position`. |
| Manage recipes and ingredients | Recipe editor (`ui/editor`), Pantry screen (`ui/pantry`), delete with confirmation in the detail screen. |
| Associate ingredients and quantities | Editor rows (name, quantity, unit). Quantities like `1/2`, `1,5` or `½` are parsed. Unknown ingredients are created on the fly, known ones are reused (case-insensitive). |
| Search by category or ingredient | Search tab: free text (title, description or ingredient name), category filter, and "must contain" ingredients (the recipe must contain all of them). One SQL query in `RecipeDao.search`. |
| Favorite recipes | Heart on every card, favorites row on Home, `isFavorite` column. |
| Shopping lists | Groceries tab. "Plan from recipes" scales quantities to the number of people, skips what is already at home, adds up the same ingredient across recipes (kg/g and l/ml are merged) and sorts the list by supermarket aisle. "Done" moves bought items into the pantry. |
| UI development | Jetpack Compose, Material 3, custom design system (`ui/theme`), mascot assets, animations. |
| Navigation | Navigation Compose: onboarding, 4 tabs with saved state, detail, editor, cook mode, chat. Arguments are typed (`recipeId: Long`, `servings: Int`). |
| Room persistence | Database version 2 (photo links), 4 entities, 3 DAOs, type converters, foreign keys with cascade, `@Relation` + `Junction`, a JOIN query, transactions (`withTransaction`), Flows. |
| Architecture | MVVM + Repository + unidirectional data flow, manual dependency injection (`AppContainer`). |
| Debugging | See the Debugging section below. |
| Automated tests | 32 local unit tests on the domain layer, ViewModel tests with fakes, Room integration tests, Compose UI tests. |

## Running the project

1. Open the `RecipeBox` folder in Android Studio and let Gradle sync.
2. Run the `app` configuration on an emulator or a phone (Android 8.0, API 26 minimum).
3. Optional: to give Mijo a "Gemini boost", add this line to `local.properties` (this file is never committed):
   ```
   GEMINI_API_KEY=your_key_here
   ```
   Without a key the chatbot still works: its offline brain answers recipes, pantry, substitutions, conversions and shopping list questions.

The app ships with 22 recipes, each with a real photo loaded from the web (TheMealDB and Unsplash); without network, or while a photo loads, the recipe's emoji is shown instead, so the app stays fully usable offline. You can also paste a photo link when you create a recipe.

Voice commands need a device with Google speech services. On an emulator, enable the host microphone (Extended controls > Microphone > "Virtual microphone uses host audio input").

If the sync complains about the Java version, go to Settings > Build, Execution, Deployment > Build Tools > Gradle and select a JDK 17 or 21 as "Gradle JDK".

Versions: AGP 8.7.3, Gradle 8.11.1, Kotlin 2.0.21, KSP 2.0.21-1.0.28, Compose BOM 2024.12.01, Room 2.6.1, Navigation 2.8.5.

## Architecture

```
 UI (Compose screens, stateless content)
        │  events (onClick, voice commands)         ▲ StateFlow<UiState>
        ▼                                            │
 ViewModels (one per screen, SavedStateHandle for nav arguments)
        │
        ▼
 Repositories (RecipeRepository, ShoppingRepository, UserPreferencesRepository)
        │                         │
        ▼                         ▼
 Room (DAOs, SQLite)        DataStore (onboarding answers)

 Domain (pure Kotlin, no Android, unit-tested):
   ShoppingListBuilder · Quantities · VoiceCommandParser · ChefBrain · Conversions · Substitutions
```

Each screen exposes a single immutable `UiState` through a `StateFlow`. Screens collect it with `collectAsStateWithLifecycle()` and send events back to the ViewModel. One-off events (snackbars, sentences to speak) go through a `Channel`, so nothing is lost while the screen is starting.

The logic that matters most (scaling, merging the shopping list, understanding voice commands, the chatbot brain) lives in the `domain` package and does not depend on Android, which is why it can be tested in milliseconds on the JVM.

`AppContainer` builds the object graph once (database, repositories, Gemini client) and `AppViewModelProvider` creates every ViewModel with its dependencies. We chose manual injection over Hilt to keep the build simple and the wiring visible.

### Data model

```
recipes (id, title, description, category, durationMinutes, servings, caloriesPerServing,
         steps, emoji, tint, imageName, isFavorite, createdAt)
   1 ──< recipe_ingredients (recipeId, ingredientId, quantity, unit, position) >── 1
                                                                        ingredients (id, name UNIQUE, aisle, emoji, inPantry)
shopping_items (id, ingredientId?, name, emoji, aisle, quantity?, unit, note, checked)
```

Deleting a recipe removes its rows in `recipe_ingredients` (ON DELETE CASCADE). Deleting an ingredient removes it from the recipes that used it, and unlinks it from the shopping list (SET NULL).

### Navigation

```
onboarding ─► home ┬─ search
                   ├─ shopping       (bottom bar, state saved per tab)
                   ├─ pantry
                   ├─ chef           (floating Mijo button)
                   └─ recipe/{id} ─┬─ editor?recipeId={id}
                                   └─ cook/{id}?servings={n}
```

## Mijo's voice and brain

Cook mode (`ui/cook`) combines `TextToSpeech` and a continuous `SpeechRecognizer`. Recognized sentences go through `VoiceCommandParser`, which understands English and French ("next" / "suivant", "timer ten minutes" / "minuteur dix minutes"). The screen stays on while cooking, and steps that mention a duration ("bake for 10 minutes") offer a one-tap timer.

The chatbot is hybrid. `ChefBrain` detects intents with keywords over the Room data and answers offline. When it does not understand a question and a Gemini key is configured, `SousChef` sends it to Gemini with the user's own recipes and pantry in the system prompt. Any network failure falls back to a friendly local answer.

## Keeping the app light

The team's four MP4 animations (12 MB) were cut out and converted to transparent animated WebP at 300 px and 12 frames per second, 1.9 MB for the four of them. Still pictures of Mijo are WebP at 480 px, the logo at 600 px. Fonts are subset to Latin characters, which brings them from 1.5 MB to 0.3 MB. Recipe photos are not bundled at all: Coil downloads each one once, decodes it at the size it takes on screen and keeps it in its disk cache. Release builds go through R8 with resource shrinking, which removes the thousands of unused Material icons. All bundled assets together weigh about 2.4 MB.

## Debugging

These are the tools we used and the problems the code handles.

- Logcat with one tag per component: `RecipeRepository`, `ShoppingRepository`, `CookVoice`, `GeminiClient`, `ChefViewModel`, `AppContainer`. Filter with `tag:CookVoice` to watch what the recognizer hears in cook mode.
- App Inspection > Database Inspector to look at the four tables live, for example to check the rows of `recipe_ingredients` after editing a recipe, or `inPantry` after "Done shopping".
- StrictMode is enabled in debug builds and logs any disk write or network call made on the main thread.
- Breakpoints in `ShoppingListBuilder.build` are the fastest way to understand why a quantity was merged or skipped.

Problems worth knowing about:

1. The microphone hears Mijo. If the recognizer stays on while TextToSpeech reads "next step", it understands "next" and skips steps by itself. The controller pauses recognition while speaking and restarts it in `onDone`.
2. `ERROR_RECOGNIZER_BUSY` / `ERROR_CLIENT` when the recognizer is restarted too fast. The controller destroys and recreates it after a short delay.
3. Android 11+ package visibility: without the `<queries>` block in the manifest, `SpeechRecognizer.isRecognitionAvailable()` returns false on real devices.
4. Race condition at start-up: the intro sentence of cook mode could be sent to a voice that was about to be replaced, because the user's language arrives from DataStore a few milliseconds later. The voice is created only once the screen state is loaded, and events wait in a Channel until the screen collects them.

## Tests

| Type | File | What it checks |
|---|---|---|
| Unit (JVM) | `QuantitiesTest` | scaling, kg/g merge, friendly formatting, parsing "1 1/2" |
| Unit (JVM) | `ShoppingListBuilderTest` | merge across recipes, scaling, pantry skip, aisle order |
| Unit (JVM) | `VoiceCommandParserTest` | English and French commands, timers in digits and words |
| Unit (JVM) | `ChefBrainTest` | intents, French answers, conversions, substitutions, list items |
| Unit (JVM) | `RecipeEditorViewModelTest` | validation errors, saved drafts, fake repository |
| Instrumented | `RecipeRepositoryTest` | Room in memory: junction table, shared ingredients, search, cascade delete, shopping list |
| Instrumented | `ComponentsUiTest` | Compose UI: servings stepper, onboarding flow |

Run the unit tests with `./gradlew test` (or right click on `app/src/test` > Run). Instrumented tests need a device or emulator: `./gradlew connectedAndroidTest`.

## Demo script (3 minutes)

1. Fresh install: onboarding, type a name, choose the voice language, explain why the microphone is asked at the end.
2. Home: "Cook with what you have" is computed from the pantry. Open Avocado Toast, change the number of people and watch the quantities, tap an ingredient to mark it at home.
3. Start cooking, turn on the mic and say "next", "repeat", "timer 1 minute". Finish to see Mijo celebrate.
4. Groceries: Plan from recipes with Pancakes and Margherita Pizza for 4 people. Show the merged quantities and the aisles, check two items, tap Done and show they moved to the pantry.
5. Ask Mijo: "what can I cook with eggs?", "substitute for butter", "350 °F in °C", "add milk to my list".
6. Search: filter by an ingredient and a category.
7. Open the Database Inspector to show the junction table, then run the unit tests (green in a second).

## Suggested split for a team of three

- Data and architecture: Room entities and DAOs, repositories, Room tests.
- Screens and navigation: Home, Search, Detail, Editor, Pantry, Groceries, UI tests.
- Mijo: brand, mascot, onboarding, cook mode voice, chatbot, domain tests.

## Credits

Mascot and logo generated by the team. Recipe photos: [TheMealDB](https://www.themealdb.com), free for educational use, and [Unsplash](https://unsplash.com) (Unsplash License) for avocado toast, spaghetti aglio e olio, banana smoothie, fried plantains, Greek salad, strawberry bowl and egg fried rice. They are loaded at runtime and never bundled in the app. Recipe texts are our own. Fonts: Fraunces and Inter (SIL Open Font License).
