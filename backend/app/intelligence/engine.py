"""SONORA's small, deterministic music-curation intelligence patch.

This module ranks catalogue candidates from metadata supplied by a permitted
provider. It does not scrape Spotify, infer private listening history, or invent
artist stories. Generated prose is deliberately separated from ranking.
"""
from __future__ import annotations

from dataclasses import dataclass
from math import log1p
from typing import Iterable


@dataclass(frozen=True)
class TasteProfile:
    genres: tuple[str, ...] = ()
    moods: tuple[str, ...] = ()
    descriptors: tuple[str, ...] = ()
    known_artists: tuple[str, ...] = ()


@dataclass(frozen=True)
class MusicCandidate:
    title: str
    artist: str
    genres: tuple[str, ...] = ()
    moods: tuple[str, ...] = ()
    descriptors: tuple[str, ...] = ()
    monthly_listeners: int | None = None
    popularity: float | None = None


def _normalise(values: Iterable[str]) -> set[str]:
    return {value.strip().casefold() for value in values if value and value.strip()}


def _overlap_score(preferred: Iterable[str], candidate: Iterable[str]) -> float:
    left, right = _normalise(preferred), _normalise(candidate)
    if not left or not right:
        return 0.0
    return len(left & right) / len(left | right)


def _discovery_score(monthly_listeners: int | None, popularity: float | None) -> float:
    """Higher for less-exposed tracks, without treating obscurity as quality."""
    signals: list[float] = []
    if monthly_listeners is not None and monthly_listeners >= 0:
        # Smoothly moves from 1 for very small audiences toward 0 for large ones.
        signals.append(max(0.0, 1.0 - min(log1p(monthly_listeners) / log1p(10_000_000), 1.0)))
    if popularity is not None:
        bounded = min(max(popularity, 0.0), 100.0)
        signals.append(1.0 - bounded / 100.0)
    return sum(signals) / len(signals) if signals else 0.5


def rank_candidate(profile: TasteProfile, candidate: MusicCandidate) -> dict:
    genre = _overlap_score(profile.genres, candidate.genres)
    mood = _overlap_score(profile.moods, candidate.moods)
    sound = _overlap_score(profile.descriptors, candidate.descriptors)
    discovery = _discovery_score(candidate.monthly_listeners, candidate.popularity)
    artist_known = candidate.artist.casefold() in _normalise(profile.known_artists)

    # A small known-artist penalty helps surface new names without excluding them.
    raw = (0.34 * genre) + (0.25 * mood) + (0.21 * sound) + (0.20 * discovery)
    score = max(0.0, min(1.0, raw - (0.12 if artist_known else 0.0)))
    reasons = []
    if genre:
        reasons.append("genre overlap")
    if mood:
        reasons.append("mood overlap")
    if sound:
        reasons.append("sound-description overlap")
    if discovery >= 0.55:
        reasons.append("lower-exposure discovery signal")
    if artist_known:
        reasons.append("known-artist novelty adjustment")

    return {
        "title": candidate.title,
        "artist": candidate.artist,
        "match_score": round(score * 100),
        "signals": {
            "genre": round(genre, 3),
            "mood": round(mood, 3),
            "sound": round(sound, 3),
            "discovery": round(discovery, 3),
            "known_artist": artist_known,
        },
        "reason_codes": reasons,
    }


def explain_recommendation(result: dict) -> str:
    """Produce conservative copy from actual ranking signals only."""
    signals = result["signals"]
    parts = []
    if signals["genre"] > 0:
        parts.append("its genre overlaps with your stated preferences")
    if signals["mood"] > 0:
        parts.append("its mood aligns with sounds you enjoy")
    if signals["sound"] > 0:
        parts.append("its described musical character is familiar to your taste")
    if signals["discovery"] >= 0.55:
        parts.append("it has a lower-exposure discovery profile")
    if not parts:
        return "This is an exploratory pick. SONORA needs more feedback to explain a stronger personal connection."
    return "SONORA picked this because " + ", and ".join(parts) + "."
