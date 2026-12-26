# Annavo

> Recipes that fit your kitchen, your cuisine and your macros, with nutrition numbers you can trust.

Annavo is an Android app that tells you what you can cook **today**. You tell it which ingredients you have, how many people you are cooking for and what nutrition targets you want to hit. It generates recipes with AI, then **checks them with code** (allergens, equipment, ingredients, nutrition) before showing them to you.


**Status:** In development (pre-MVP)

---

## Table of contents

- [Why Annavo](#why-annavo)
- [Features](#features)
- [How it works](#how-it-works)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Project structure](#project-structure)
- [Getting started](#getting-started)
- [Firebase setup](#firebase-setup)
- [Configuration](#configuration)
- [Testing](#testing)
- [Roadmap](#roadmap)
- [Contributing](#contributing)
- [Safety and disclaimer](#safety-and-disclaimer)
- [License](#license)

---

## Why Annavo

Plenty of apps turn a list of ingredients into a recipe. Annavo focuses on what most of them skip:

- **Your kitchen is a hard constraint.** A recipe that needs an oven is useless if you do not own one. Annavo stores your utensils, appliances and tools in **My Kitchen** and only generates recipes you can actually cook.
- **Cuisine authenticity.** Pick from Indian, American, French, Italian, Chinese and Japanese cuisines, with recipes grounded in real dishes rather than generic "inspired by" output.
- **Verified nutrition.** The AI returns ingredient quantities in grams, and the app **computes** macros from a food-composition dataset instead of trusting an LLM's guess.
- **Safety first.** Declared allergens and diet type are enforced in code, not only in the prompt.

## Features

**MVP (in progress)**

- Sign in with Google or email (Firebase Auth)
- One-time setup: region and cuisine, diet type, allergens, **My Kitchen**
- Daily flow: craving, servings, today's ingredients, nutrition goals
- AI recipe generation with structured JSON output
- Validation layer: allergens, equipment, ingredients, serving scaling
- Computed nutrition per serving and a goal-fit indicator
- Recipe detail and step-by-step cook mode
- Save recipes, with offline access to saved items

**Planned**

- Daily nutrition budget across meals
- Regenerate with feedback ("less spicy", "faster", "no frying")
- Camera ingredient scan and voice input
- Hindi and Marathi ingredient input
- Household mode with per-person portions

## How it works

```mermaid
flowchart TD
    A[User input: craving, servings, ingredients, goals] --> B[Build context from profile + My Kitchen]
    B --> C[Gemini generates recipes as JSON]
    C --> D{Validators pass?<br/>allergens, equipment, ingredients}
    D -- no --> X[Discard draft]
    D -- yes --> E[Compute nutrition from food-composition data]
    E --> F{Goals met?}
    F -- no, retry available --> G[Repair prompt with exact gap] --> C
    F -- yes or retries exhausted --> H[Rank and show recipes]
```

The AI **proposes**; deterministic code **verifies**. A recipe is only shown if it passes validation.

## Tech stack

| Area | Choice |
| --- | --- |
| Language | Kotlin |
| UI | Jetpack Compose, Navigation Compose |
| Architecture | Clean Architecture, MVVM, unidirectional data flow |
| DI | Hilt |
| Async | Coroutines, Flow |
| Auth | Firebase Authentication |
| Database | Cloud Firestore (offline persistence on) |
| AI | Gemini via Firebase AI Logic |
| Abuse protection | Firebase App Check |
| Remote config | Firebase Remote Config |
| Local data | Room (nutrition dataset, recipe cache) |
| Serialization | kotlinx.serialization |
| Monitoring | Crashlytics, Analytics |
| Build | Gradle (Kotlin DSL), version catalog, KSP |

## Architecture

Dependencies point inward. The domain layer is pure Kotlin and owns the interfaces that the data layer implements.

```
Presentation (Compose, ViewModels, UiState)
        |
        v
Domain (use cases, validators, nutrition calculator)   <- no Android / Firebase imports
        |
        v
Data (repositories, mappers, AI gateway)
        |
        v
Firestore | Firebase AI | Room | Firebase Auth
```

Key rules:

1. Domain code never imports Android, Firebase or Compose.
2. Firestore DTOs, domain models and UI models are separate classes connected by mappers.
3. Each screen exposes a single `UiState` via `StateFlow` and receives one-way `UiEvent`s.
4. Errors are modelled as values (`Result` or `DomainError`), not thrown across layers.
5. `RecipeGenerator` is an interface, so the Gemini implementation can be swapped or faked in tests.

## Project structure

```
app/src/main/java/com/annavo/app/
├── core/                  Result, dispatchers, design system, utilities
├── domain/
│   ├── model/             Recipe, KitchenItem, UserProfile, NutritionGoals
│   ├── repository/        Repository and generator interfaces
│   ├── usecase/           GenerateRecipes, SaveRecipe, ...
│   ├── validation/        AllergenCheck, EquipmentCheck, IngredientCheck
│   └── nutrition/         NutritionCalculator, GoalFit
├── data/
│   ├── remote/firestore/  DTOs and data sources
│   ├── remote/ai/         GeminiRecipeGenerator, PromptBuilder, response schema
│   ├── local/             Room database (food composition, recipe cache)
│   ├── repository/        Repository implementations
│   └── di/                Hilt modules
└── feature/
    ├── auth/  onboarding/  kitchen/  daily/
    └── recipes/  cook/  saved/  settings/
```

### Firestore data model

```
users/{uid}
  ├─ profile fields: region, cuisines[], dietType, allergens[], nutritionDefaults
  ├─ kitchen/{itemId}       equipment and tools
  ├─ staples/{itemId}       pantry staples assumed available
  ├─ sessions/{sessionId}   past requests
  ├─ recipes/{recipeId}     saved recipes
  └─ usage/{yyyy-mm-dd}     daily generation counter
```

## Getting started

### Prerequisites

- Android Studio (latest stable)
- JDK 17
- An Android device or emulator running Android 8.0 (API 26) or higher
- A Google account for creating a Firebase project

### Clone and open

```bash
git clone https://github.com/KalpeshM13/Annavo.git
cd Annavo
```

Open the project in Android Studio and let Gradle sync.

### Run

1. Complete the [Firebase setup](#firebase-setup) below and add `google-services.json`.
2. Select a device or emulator.
3. Press **Run**, or from the command line:

```bash
./gradlew installDebug
```

## Firebase setup

1. Create a project in the [Firebase console](https://console.firebase.google.com/).
2. Add an Android app with package name `com.example.annavo` (or your own package name).
3. Download `google-services.json` and place it in the `app/` directory.
   **Do not commit this file.** It is listed in `.gitignore`.
4. Enable **Authentication** and turn on the Google and Email/Password providers. Add your debug SHA-1 and SHA-256 fingerprints for Google Sign-In.
5. Create a **Firestore** database and deploy the security rules (see below).
6. Open **AI Logic** in the Firebase console and enable the Gemini API for your project.
7. (Recommended) Turn on **App Check** and **Remote Config**.

### Firestore security rules (starting point)

Each user may read and write only their own data:

```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{userId}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == userId;
    }
  }
}
```

Tighten these before release, for example by validating the daily usage counter.

## Configuration

Runtime settings come from Firebase Remote Config, so they can change without an app update.

| Key | Purpose |
| --- | --- |
| `ai_model_name` | Gemini model used for generation |
| `daily_generation_limit` | Maximum generations per user per day |
| `max_repair_attempts` | How many repair re-prompts to allow |
| `ai_enabled` | Kill switch for AI generation |

## Testing

```bash
./gradlew test                  # unit tests (domain, ViewModels)
./gradlew connectedAndroidTest  # instrumented and Compose UI tests
```

- **Domain tests** use a fake `RecipeGenerator` that returns deliberately bad recipes (an allergen, an unavailable appliance, a missing ingredient) and assert that the validators reject them.
- **ViewModel tests** use fake use cases and Turbine for Flow assertions.
- **AI evaluation** uses a separate set of at least 50 realistic requests across all six cuisines, run manually against the real model whenever the prompt or model changes. Tracked metrics: first-try validation pass rate, nutrition error, latency and cost per request.

## Roadmap

- [x] Project setup, Firebase, authentication
- [x] Onboarding and My Kitchen
- [x] Daily input and first AI generation (thin slice)
- [x] Validation layer
- [ ] Nutrition engine
- [x] Save recipes, cook mode, offline support
- [x] Security rules, App Check, usage limits, analytics
- [ ] Closed beta on Google Play
- [ ] Daily nutrition budget, regenerate with feedback, timers
- [ ] Camera scan, voice input, Hindi and Marathi support
- [ ] Household mode

## Contributing

Contributions are welcome once the MVP is stable.

1. Fork the repository and create a feature branch.
2. Follow the layering rules above and keep domain code free of Android and Firebase imports.
3. Run `./gradlew test` and the linter before opening a pull request.
4. Describe what changed and why in the pull request.

## Safety and disclaimer

- Recipes are suggestions generated by AI and checked by automated rules. They are **not** a substitute for your own judgement.
- Always read ingredient labels yourself if you have allergies. Allergen checks depend on what you declared and on the ingredient names in the recipe.
- Nutrition values are calculated from reference food data and are estimates. Ingredients that cannot be matched are marked as estimated.
- Annavo does not provide medical or clinical dietary advice. Consult a qualified professional for health conditions.

## License

Choose a license before publishing, for example [MIT](LICENSE).

---

Built by Kalpesh More.
