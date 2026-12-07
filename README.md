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
- Unit tests and CI workflow.
- Clearly labelled illustrative demo catalogue; live catalogue integrations are intentionally not fabricated.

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

### Tests
```bash
cd backend
pytest
```

## Architecture
- `web/`: responsive editorial discovery interface and PWA.
- `backend/app/intelligence/`: transparent, lightweight recommendation logic.
- `backend/tests/`: deterministic unit tests.
- `.github/workflows/`: build and test automation.

## Important integration notes
Spotify API access is subject to Spotify's current developer terms, eligibility rules, scopes and approval requirements. The app must not scrape Spotify or infer access to restricted listening data. A future connector must use approved scopes and official endpoints. Artist-story claims must include source URLs and evidence snippets before being presented as verified.

## Status
Early development scaffold. Demo tracks and copy are illustrative, not live recommendations.
