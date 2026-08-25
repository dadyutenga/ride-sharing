# Ride Sharing — Kotlin Multiplatform

Ride-sharing app built with **Kotlin Multiplatform (KMP)** and **Compose Multiplatform**,
targeting Android and iOS from a shared codebase.

## Project structure

```
ride-sharing/
├── androidApp/                  # Pure Android application module (launcher)
│   └── src/main/
│       ├── kotlin/.../app/      # MainActivity
│       └── res/                 # Launcher icons, themes, strings
├── shared/                      # KMP library — all shared code lives here
│   └── src/
│       ├── commonMain/kotlin/com/dadyutenga/rideshare/shared/
│       │   ├── App.kt           # Root composable (shared UI entry point)
│       │   ├── theme/           # Material 3 theme, colors, typography
│       │   ├── domain/          # Models, repository interfaces, use cases
│       │   ├── data/            # Repository implementations, networking
│       │   └── presentation/    # Shared view models / UI state
│       ├── androidMain/         # Android-specific actuals
│       └── iosMain/             # iOS entry point (MainViewController)
├── gradle/libs.versions.toml    # Version catalog
└── settings.gradle.kts
```

## Modules

| Module        | Plugin(s)                                                                 | Purpose                                  |
|---------------|---------------------------------------------------------------------------|------------------------------------------|
| `androidApp`  | `com.android.application` (+ built-in Kotlin)                              | Android launcher, thin shell around shared |
| `shared`      | `org.jetbrains.kotlin.multiplatform` + `com.android.kotlin.multiplatform.library` + `org.jetbrains.compose` | Shared UI & business logic (Android + iOS) |

> Note: with AGP 9+, `com.android.application` cannot be combined with the KMP plugin in one
> module — hence the split between `androidApp` and `shared`.

## Toolchain

- Kotlin 2.3.20 / AGP 9.3.2 / Compose Multiplatform 1.11.1
- JVM toolchain 25 (managed via Gradle daemon JVM properties)

## Building

```bash
# Android app
./gradlew :androidApp:assembleDebug

# Shared module (Android target AAR)
./gradlew :shared:assemble

# Shared framework for iOS (requires macOS + Xcode)
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64
```

## iOS

The iOS Xcode project (`iosApp/`) is not included yet — it must be generated on a Mac.
On macOS, create an Xcode project whose entry point calls
`MainViewController()` from the `Shared` framework produced by `:shared`
(e.g. via the KMP Wizard at kmp.jetbrains.com), then wire it up with:

```bash
./gradlew :shared:embedAndSignAppleFrameworkForXcode
```
