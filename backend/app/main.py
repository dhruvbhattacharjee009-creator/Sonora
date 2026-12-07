from fastapi import FastAPI
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel, Field

from app.intelligence.engine import (
    MusicCandidate, TasteProfile, explain_recommendation, rank_candidate,
)

app = FastAPI(
    title="SONORA Intelligence",
    description="Independent lightweight music-discovery intelligence service.",
    version="0.1.0",
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["http://localhost:5173", "http://127.0.0.1:5173"],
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


@app.get("/health")
def health():
    return {"status": "ok", "service": "sonora-intelligence", "version": "0.1.0"}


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
    return {
        "required_fields": ["artist", "track", "summary", "sources"],
        "source_policy": "Only publish claims supported by reliable source URLs.",
        "story_fields": ["artist_background", "song_creation", "recording_details", "credits"],
        "verification": "unverified claims must be omitted or clearly labelled",
    }
