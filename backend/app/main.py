from fastapi import FastAPI, HTTPException, Query
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field
import httpx
import os
import re

from app.catalog.musicbrainz import MusicBrainzCatalog
from app.intelligence.engine import (
    MusicCandidate, TasteProfile, explain_recommendation, rank_candidate,
)
from app.editorial.stories import PUBLISHED_STORIES

app = FastAPI(
    title="SONORA Intelligence",
    description="Independent lightweight music-discovery intelligence service.",
    version="0.2.0",
)

musicbrainz_catalog = MusicBrainzCatalog()

allowed_origins = [origin.strip() for origin in os.getenv(
    "SONORA_WEB_ORIGINS", "http://localhost:5173,http://127.0.0.1:5173"
).split(",") if origin.strip()]

app.add_middleware(
    CORSMiddleware,
    allow_origins=allowed_origins,
    allow_credentials=False,
    allow_methods=["GET", "POST"],
    allow_headers=["Content-Type"],
)


class ProfileInput(BaseModel):
    genres: list[str] = Field(default_factory=list)
    moods: list[str] = Field(default_factory=list)
    descriptors: list[str] = Field(default_factory=list)
    known_artists: list[str] = Field(default_factory=list)


class CandidateInput(BaseModel):
    title: str
    artist: str
    genres: list[str] = Field(default_factory=list)
    moods: list[str] = Field(default_factory=list)
    descriptors: list[str] = Field(default_factory=list)
    monthly_listeners: int | None = Field(default=None, ge=0)
    popularity: float | None = Field(default=None, ge=0, le=100)


class RankRequest(BaseModel):
    profile: ProfileInput
    candidates: list[CandidateInput]


class DiscoverySearchRequest(BaseModel):
    query: str = Field(min_length=2, max_length=120)
    profile: ProfileInput = Field(default_factory=ProfileInput)




class NewsletterSubscribeRequest(BaseModel):
    email: str = Field(min_length=3, max_length=254)
    consent: bool


@app.post("/v1/newsletter/subscribe")
async def subscribe_newsletter(request: NewsletterSubscribeRequest):
    """Start a Brevo double-opt-in flow; only confirmed addresses join the list."""
    email = request.email.strip().lower()
    if not re.fullmatch(r"[^\s@]+@[^\s@]+\.[^\s@]+", email):
        raise HTTPException(status_code=422, detail="Enter a valid email address.")
    if not request.consent:
        raise HTTPException(status_code=422, detail="Please confirm that you want to receive SONORA emails.")

    api_key = os.getenv("BREVO_API_KEY", "").strip()
    list_id = os.getenv("BREVO_LIST_ID", "").strip()
    template_id = os.getenv("BREVO_DOI_TEMPLATE_ID", "").strip()
    public_url = os.getenv("SONORA_PUBLIC_URL", "").strip()
    if not all((api_key, list_id, template_id, public_url)):
        raise HTTPException(
            status_code=503,
            detail="Newsletter signup is not configured yet. Please try again later.",
        )
    try:
        list_number = int(list_id)
        template_number = int(template_id)
    except ValueError as exc:
        raise HTTPException(status_code=503, detail="Newsletter configuration is invalid.") from exc

    try:
        async with httpx.AsyncClient(timeout=12.0) as client:
            response = await client.post(
                "https://api.brevo.com/v3/contacts/doubleOptinConfirmation",
                headers={"api-key": api_key, "accept": "application/json", "content-type": "application/json"},
                json={
                    "email": email,
                    "includeListIds": [list_number],
                    "templateId": template_number,
                    "redirectionUrl": public_url,
                    "contactPixelTrackingConsent": False,
                },
            )
    except httpx.HTTPError as exc:
        raise HTTPException(status_code=502, detail="The email service could not be reached. Please try again.") from exc

    if response.status_code not in (201, 204):
        raise HTTPException(
            status_code=502,
            detail="The email service could not accept this signup. Please check the address and try again.",
        )
    return {
        "status": "confirmation_sent",
        "message": "Check your inbox for a confirmation email. You will join the SONORA list after confirming.",
    }


@app.get("/health")
def health():
    return {"status": "ok", "service": "sonora-intelligence", "version": "0.2.0"}


@app.get("/v1/catalog/search")
async def search_catalog(
    q: str = Query(min_length=2, max_length=120),
    limit: int = Query(default=12, ge=1, le=25),
):
    """Search real recording metadata; MusicBrainz results are not playback links."""
    try:
        tracks = await musicbrainz_catalog.search_recordings(q, limit)
    except (httpx.HTTPError, ValueError) as exc:
        raise HTTPException(
            status_code=502,
            detail="The music metadata provider is temporarily unavailable.",
        ) from exc
    return {
        "provider": "MusicBrainz",
        "attribution": "Metadata supplied by MusicBrainz",
        "playback_note": "Catalogue matches are metadata records, not playable audio.",
        "count": len(tracks),
        "tracks": tracks,
    }


@app.post("/v1/discover/search")
async def discover_search(request: DiscoverySearchRequest):
    """Search catalogue metadata, then rank it against explicitly supplied taste."""
    try:
        tracks = await musicbrainz_catalog.search_recordings(request.query, 20)
    except (httpx.HTTPError, ValueError) as exc:
        raise HTTPException(
            status_code=502,
            detail="The music metadata provider is temporarily unavailable.",
        ) from exc

    profile = TasteProfile(**request.profile.model_dump())
    ranked = []
    for track in tracks:
        candidate = MusicCandidate(
            title=track["title"],
            artist=track["artist"],
            genres=tuple(track.get("genres", [])),
        )
        result = rank_candidate(profile, candidate)
        result["why_recommended"] = explain_recommendation(result)
        result["catalogue"] = track
        ranked.append(result)
    ranked.sort(key=lambda item: item["match_score"], reverse=True)
    return {
        "provider": "MusicBrainz",
        "count": len(ranked),
        "recommendations": ranked,
        "personalization_note": (
            "Ranking uses only the taste preferences supplied in this request. "
            "MusicBrainz does not provide personal listening history or verified mood descriptors."
        ),
    }


@app.post("/v1/discover/rank")
def rank(request: RankRequest):
    profile = TasteProfile(**request.profile.model_dump())
    ranked = []
    for item in request.candidates:
        candidate = MusicCandidate(**item.model_dump())
        result = rank_candidate(profile, candidate)
        result["why_recommended"] = explain_recommendation(result)
        ranked.append(result)
    ranked.sort(key=lambda item: item["match_score"], reverse=True)
    return {"recommendations": ranked, "count": len(ranked)}


@app.get("/v1/artist-story/schema")
def artist_story_schema():
    """Expose SONORA's claim-level evidence and editorial publishing contract."""
    return {
        "story_fields": ["artist_background", "song_creation", "recording_details", "credits"],
        "claim_fields": ["text", "category", "verification_status", "sources"],
        "source_fields": ["title", "publisher", "url", "published_at", "accessed_at", "evidence_note"],
        "publishing_gate": "A published story must contain claims, and every claim must be verified and supported by an editor-reviewed source.",
        "source_policy": "Source URLs are evidence leads, not automatic proof. Editorial review is required; unsupported claims are not published.",
        "current_published_story_count": len(PUBLISHED_STORIES),
    }


@app.get("/v1/stories/{recording_id}")
def get_artist_story(recording_id: str):
    """Return only editorially approved stories; never fabricate a fallback."""
    story = PUBLISHED_STORIES.get(recording_id)
    if story is None:
        raise HTTPException(
            status_code=404,
            detail="No editor-verified artist story is available for this recording yet.",
        )
    return story.model_dump(mode="json")
