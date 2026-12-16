# Filme Android App

Native Android app built with Kotlin and Jetpack Compose.

## Current scope

This repository starts with the app foundation:
- Material 3 dark UI
- Movie search screen and result cards
- Provider configuration screen
- A provider abstraction designed for documented, authorized APIs and feeds
- No hard-coded provider domains

Provider integrations must use sources that are authorized to distribute or link to the relevant films. The app does not implement scraping or playback extraction for unauthorized streaming sites.

## Build

Open the project in Android Studio (Ladybug or newer) and let Gradle sync. Use JDK 17 and Android SDK 36.

## Project structure

- `app/src/main/java/de/aquato/filme/MainActivity.kt` – Compose UI
- `app/src/main/java/de/aquato/filme/data/` – provider contracts and models
- `app/src/main/java/de/aquato/filme/ui/` – screens and theme

## Provider integration

Implement a provider against an official/documented API or feed, and declare its base URL and required configuration explicitly. Do not treat a domain name alone as proof that its content is licensed.
