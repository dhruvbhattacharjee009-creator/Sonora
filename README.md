# SONORA

**Discover deeper. Listen closer.**

SONORA is a native Android music-discovery app built with **Kotlin and Jetpack Compose**. The React/Vite and Capacitor web client are retired; the Android app is the product.

## Native app

- Kotlin + Jetpack Compose screens and native Android navigation.
- Editorial dark theme with bronze and muted-green accents.
- Animated opening scene and developer/about section.
- Taste profile for genres, moods and sound descriptors, stored locally on the device.
- MusicBrainz recording search directly from Android over HTTPS, with a descriptive User-Agent and request throttling.
- On-device recommendation report that compares user-entered taste terms with actual MusicBrainz community tags. It does not pretend those tags are audio analysis.
- Saved tracks and liked tracks persisted locally.
- Spotify search hand-off for real recordings; SONORA does not host or stream music.
- MusicBrainz source link on each catalogue result.
- No fabricated sample tracks or invented artist stories.

## Build

Open this repository in Android Studio and build the `app` module, or run:

```bash
gradle assembleDebug
gradle testDebugUnitTest
```

The **SONORA Native Android** GitHub Actions workflow builds a debug APK, runs unit tests, and uploads the `SONORA-Native-Android-APK` artifact.

## App capabilities and honest limitations

- Catalogue search uses MusicBrainz metadata. MusicBrainz is not a music player and does not grant audio playback rights.
- The app can open a Spotify search for the selected artist and recording. Spotify account linking and in-app streaming are not included.
- Native on-device matching is based on exact overlap with MusicBrainz community tags. Those tags can be incomplete or user-contributed.
- The optional FastAPI backend provides the richer deterministic ranking endpoint and evidence-gated story API. No public backend deployment is configured in this repository yet.
- Artist stories are only shown when claims have been sourced and editorially reviewed. The published story catalogue is currently empty, so the app must not invent one.
- Taste preferences, saved tracks and liked tracks remain on-device.

## Repository

- `app/`: Kotlin Android application.
- `backend/`: FastAPI catalogue, recommendation and evidence-gated editorial services.
- `.github/workflows/android-native.yml`: Android APK build and unit-test workflow.
- `.github/workflows/ci.yml`: backend test workflow.

## Backend development

```bash
cd backend
pip install -r requirements.txt
pytest
uvicorn app.main:app --reload
```

MusicBrainz requests must remain below one request per second and identify SONORA with a descriptive User-Agent. Never add private API keys to the Android client.
