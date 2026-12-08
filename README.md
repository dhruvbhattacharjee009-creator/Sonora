# SONORA

**Find the songs you didn't know you needed.**

SONORA is an independent music-discovery product for web and Android (PWA-first). It combines transparent recommendation scoring, music-catalogue discovery, researched artist stories and a premium editorial listening experience.

## Product principles
- Discover emerging and under-the-radar English-language music.
- Explain every recommendation with traceable signals.
- Separate deterministic ranking from generated natural-language copy.
- Never invent artist biographies, song origins, credits or listening statistics.
- Treat Spotify as a listening destination unless the app has the required approved API access and user consent.
- No MIRROR X dependency. SONORA's intelligence patch is an independent, lightweight service.

## Current MVP
- Responsive React/Vite web app with installable PWA shell.
- FastAPI intelligence service: taste profile, candidate scoring and evidence-grounded explanation payloads.
- First live metadata adapter: MusicBrainz recording search and recommendation ranking at `POST /v1/discover/search`.
- Browser search now uses the live catalogue API; listener-entered genre, mood and sound preferences are stored locally and passed to the independent ranking service.
- Saved and liked catalogue IDs persist in the browser's local storage.
- Track-level **Listen on Spotify** actions open Spotify search results for the selected artist and title; the user can choose the exact recording in Spotify. SONORA does not stream or host audio.
- Newsletter signup endpoint with Brevo double-opt-in confirmation (requires provider setup).
- Unit tests and CI workflow.
- Clearly labelled illustrative demo catalogue; live catalogue integrations are intentionally not fabricated.

## Android APK

SONORA is packaged for Android with Capacitor. The GitHub Actions workflow `.github/workflows/android-apk.yml` builds an installable debug APK whenever web source changes are pushed to `main`, or when manually started. Open the workflow run and download the `SONORA-Android-debug-APK` artifact. This is a debug build for testing, not a Play Store-signed release. The Android shell bundles the web app; live catalogue search also needs a publicly deployed backend configured as `VITE_API_BASE_URL` at build time (the current default is local development).

## Run locally
### Web
```bash
cd web
npm install
npm run dev
```

### API
```bash
cd backend
python -m venv .venv
# activate the environment
pip install -r requirements.txt
uvicorn app.main:app --reload
```

For the web app, copy `web/.env.example` to `web/.env.local` and set `VITE_API_BASE_URL` to the API origin. For a deployed API, set `SONORA_WEB_ORIGINS` to the comma-separated web origins allowed by CORS. `backend/Dockerfile` provides a container build for the API.

### Enable real newsletter signup
1. Create a Brevo account, verify your sender/domain, and create a marketing contact list.
2. Create a **double opt-in** email template in Brevo and note its template ID.
3. Set `BREVO_API_KEY`, `BREVO_LIST_ID`, `BREVO_DOI_TEMPLATE_ID`, and `SONORA_PUBLIC_URL` as environment variables on the **backend host only**. Never put the API key in the React app or GitHub source.
4. Set `SONORA_PUBLIC_URL` to a real public confirmation page on your deployed site, and configure the DOI template's confirmation link.
5. Redeploy the backend. Test with an email address you control and confirm the email before expecting it in the final list.

The signup endpoint uses [Brevo's official double-opt-in API](https://developers.brevo.com/reference/create-doi-contact). Successful submission means Brevo accepted the confirmation request; the reader joins the mailing list only after confirming. Regular Daily Five newsletter campaigns still need to be created and scheduled in Brevo.

### Tests
```bash
cd backend
pytest
```

## Architecture
- `web/`: responsive editorial discovery interface and PWA.
- `backend/app/intelligence/`: transparent, lightweight recommendation logic.
- `backend/app/catalog/`: provider adapters that normalize external catalogue metadata.
- `backend/Dockerfile`: container image for hosting the API.
- `backend/tests/`: deterministic unit tests.
- `.github/workflows/`: build and test automation.

## Important integration notes
Spotify listening redirects do not require SONORA account linking: each track action opens a Spotify search URL built from its artist and title. Spotify account linking/importing taste is a separate, currently disabled integration and is subject to Spotify's current developer terms, eligibility rules, scopes and approval requirements. Current Development Mode requires the app owner to have Spotify Premium and limits each app to five authorized users; available endpoints are restricted and can change. A PKCE-based user connection must be explicitly authorized and configured with a real Spotify Client ID. The app must not scrape Spotify or infer access to restricted listening data. Do not enable the connect control until the developer app is eligible, configured, and the required scopes are confirmed. Artist-story claims must include source URLs and evidence snippets before being presented as verified. MusicBrainz is currently used only for non-commercial metadata discovery, requires a descriptive User-Agent, and must be queried at no more than one request per second. Its records are metadata, not streaming/playback links. Re-check MusicBrainz terms before any commercial deployment.

## Status
Working discovery prototype with live MusicBrainz search/ranking, local taste preferences, saved/liked collections, PWA shell, Spotify search redirects, and a Brevo double-opt-in newsletter endpoint. Demo tracks and copy are illustrative, not live recommendations. Production email signup still requires Brevo credentials, a configured DOI template, and deployment. Regular newsletter campaigns need to be scheduled in Brevo. Artist stories are deferred; Spotify account linking and direct playback are not included.
