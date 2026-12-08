# SONORA

**Discover deeper. Listen closer.**

SONORA is being rebuilt as a native Android music-discovery app using **Kotlin and Jetpack Compose**. The React/Vite and Capacitor versions are retired as product targets; the new native app is the only Android direction.

## Native Android foundation

- Kotlin + Jetpack Compose UI, with native Android navigation and system integration.
- Dark editorial visual system with bronze and muted-green accents.
- Animated native opening screen and SONORA developer/about section.
- Taste-profile setup for genres, moods and sound descriptors, stored locally on-device.
- Native catalogue search client for the existing FastAPI recommendation endpoint.
- Transparent recommendation explanations and an expandable report/story-status view.
- Saved and liked collections, with local persistence.
- Spotify search hand-off for real catalogue results; SONORA does not host or stream copyrighted audio.
- Clear separation between illustrative sample cards and real MusicBrainz catalogue metadata.

## Build the Android app

The native project lives at the repository root:

- `app/`: Android application module.
- `app/src/main/java/com/sonora/music/MainActivity.kt`: Compose application entry point and screens.
- `settings.gradle.kts`, `build.gradle.kts`: Kotlin/Android Gradle configuration.
- `.github/workflows/android-native.yml`: builds a debug APK and runs Android unit-test tasks.

Open the repository in Android Studio, or use the **SONORA Native Android** GitHub Actions workflow and download the `SONORA-Native-Android-APK` artifact after a successful run.

For a connected catalogue search, deploy the existing FastAPI service and provide its HTTPS base URL at build time:

```bash
gradle assembleDebug -PSONORA_API_BASE_URL=https://YOUR-API-HOST
```

The API base URL is compiled into the app. Do not put private API keys in the Android client. An empty API URL leaves catalogue search safely unavailable rather than silently using localhost.

## Intelligence backend

The FastAPI backend remains the metadata and recommendation service:

- `backend/app/catalog/`: MusicBrainz metadata adapter.
- `backend/app/intelligence/`: deterministic taste matching and explanations.
- `backend/app/editorial/`: evidence-gated artist story models.
- `backend/tests/`: backend tests.

Run it locally:

```bash
cd backend
pip install -r requirements.txt
pytest
uvicorn app.main:app --reload
```

MusicBrainz records are metadata, not audio. The app must not imply that a metadata result is playable. Spotify actions open a search page so the listener can select the exact recording.

## Trust and product constraints

- Do not fabricate artist biographies, song origins, credits, listener counts or audio analysis.
- Artist stories remain unpublished until every claim has reliable evidence and editorial review.
- MusicBrainz metadata access must use a descriptive User-Agent and respect its one-request-per-second limit.
- Spotify is a listening destination; account linking and direct streaming are not included.
- The sample tracks in the native app are clearly labelled illustrative interface samples, not actual releases.
- The app currently requires a deployed backend URL for live catalogue search. A release build must be tested with that service configured.

## Migration status

The native Kotlin app is now the active implementation. The old web source is retained temporarily as migration reference while native feature parity and backend deployment are completed; it is not used by the native Android APK workflow.
