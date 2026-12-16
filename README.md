# Filme Android App

Native Android app built with Kotlin and Jetpack Compose.

## Current scope

This repository starts with the app foundation:
- Material 3 dark UI
- Movie search screen and result cards
- Provider configuration screen
- A provider abstraction designed for documented, authorized APIs and feeds
- Built-in Internet Archive movie search (free; results open on archive.org)
- No hard-coded third-party streaming domains

Provider integrations must use sources that are authorized to distribute or link to the relevant films. The app does not implement scraping or playback extraction for unauthorized streaming sites.

## Build

Open the project in Android Studio (Ladybug or newer) and let Gradle sync. Use JDK 17 and Android SDK 36.

## Project structure

- `app/src/main/java/de/aquato/filme/MainActivity.kt` – Compose UI
- `app/src/main/java/de/aquato/filme/data/` – provider contracts and models
- `app/src/main/java/de/aquato/filme/ui/` – screens and theme

## Built-in free catalog: Internet Archive

The app searches Internet Archive movie records that declare a license URL. It shows the title, available metadata and license URL, then opens the item's own archive.org page when tapped. Playback is handled by the archive.org page; the app does not extract or proxy media files.

Important: Internet Archive states that uploader-provided rights information is not guaranteed. Check the rights/license on each item's detail page before relying on it. A license URL being present is a useful filter, not an absolute legal guarantee. This catalog is free and does not require a streaming subscription, but it mainly contains older, archival and independent material rather than current commercial releases.

## Provider integration

Implement a provider against an official/documented API or feed, and declare its base URL and required configuration explicitly. Do not treat a domain name alone as proof that its content is licensed.

## Generic JSON search API

The app's first generic adapter uses this contract for each configured source:

- Request: `GET {baseUrl}/search?q={URL-encoded search term}`
- Response: a JSON object with a `results` array.
- Each result must contain `title`.
- Optional fields: `id`, `year`, `overview`, `posterUrl`.

Example response:

```json
{
  "results": [
    {
      "id": "interstellar-2014",
      "title": "Interstellar",
      "year": 2014,
      "overview": "A team travels beyond our galaxy.",
      "posterUrl": "https://cdn.example.org/posters/interstellar.jpg"
    }
  ]
}
```

The adapter sends an HTTPS GET request, parses the response and maps each result to the app's common `Movie` model. A source with a different API shape needs a small dedicated adapter or a documented mapping configuration; entering its domain alone is not enough.
