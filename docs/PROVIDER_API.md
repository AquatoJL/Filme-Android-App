# Film provider API contract

Filme-Android-App connects to catalog providers through an HTTPS JSON API. A provider must only expose catalog entries and media URLs that the app operator is authorized to distribute or play.

## Search

`GET {BASE_URL}/search?q={URL_ENCODED_QUERY}`

Example response:

```json
{
  "results": [
    {
      "id": "movie-123",
      "title": "Example Movie",
      "year": 2024,
      "overview": "Description",
      "posterUrl": "https://images.example.org/poster.jpg"
    }
  ]
}
```

Required field: `title`. The app uses `id` to request playback; if omitted, it creates a local fallback ID, which is not suitable for playback.

## Playback

When the user taps a movie card, the app requests:

`GET {BASE_URL}/playback/{URL_ENCODED_MOVIE_ID}`

Example response:

```json
{
  "url": "https://cdn.example.org/media/example-movie.mp4"
}
```

The `url` must be a direct HTTPS media resource, with a path ending in one of:

- `.mp4`, `.m4v`, `.webm`
- `.m3u8` (HLS)
- `.mpd` (DASH)
- `.mp3`, `.m4a` (audio)

The app passes the returned URL to AndroidX Media3. HTML pages, iframe pages, hoster landing pages, DRM-protected streams, login-gated sources, CAPTCHA-protected sources, and access-control workarounds are not supported.

## Response and transport requirements

- Return valid JSON with UTF-8 encoding and an appropriate JSON content type.
- Use HTTPS and do not require browser cookies or an interactive browser session.
- Return a 2xx status on success and a meaningful 4xx/5xx status on errors.
- Ensure the user and app are entitled to access the returned media URL.
- Keep media URLs short-lived if required by the provider; issue them at playback-request time.
