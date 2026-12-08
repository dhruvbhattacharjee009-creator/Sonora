"""MusicBrainz metadata adapter for SONORA.

MusicBrainz is a metadata catalogue, not a streaming service. This adapter only
returns catalogue metadata and canonical MusicBrainz links; it never claims a
track can be played here. Keep requests below one per second and identify SONORA
with a descriptive User-Agent as required by MusicBrainz.
"""
from __future__ import annotations

import asyncio
import time
from typing import Any

import httpx

API_URL = "https://musicbrainz.org/ws/2/recording/"
USER_AGENT = "SONORA/0.1.0 (https://github.com/dhruvbhattacharjee009-creator/Sonora)"
MIN_REQUEST_INTERVAL = 1.05
CACHE_TTL_SECONDS = 900


def normalize_recordings(payload: dict[str, Any]) -> list[dict[str, Any]]:
    """Convert MusicBrainz recording search results into provider-neutral tracks."""
    tracks: list[dict[str, Any]] = []
    for item in payload.get("recordings", []):
        title = item.get("title")
        mbid = item.get("id")
        credits = item.get("artist-credit") or []
        artist_names = [
            credit.get("name") or (credit.get("artist") or {}).get("name")
            for credit in credits
            if isinstance(credit, dict)
        ]
        artist = " ".join(name for name in artist_names if name)
        if not title or not artist or not mbid:
            continue

        first_release_date = item.get("first-release-date")
        length_ms = item.get("length")
        tracks.append({
            "id": f"musicbrainz:{mbid}",
            "title": title,
            "artist": artist,
            "release_date": first_release_date,
            "duration_ms": length_ms if isinstance(length_ms, int) else None,
            "genres": sorted({
                tag["name"].strip().casefold()
                for tag in item.get("tags", [])
                if isinstance(tag, dict) and isinstance(tag.get("name"), str) and tag["name"].strip()
            }),
            "provider": "musicbrainz",
            "provider_url": f"https://musicbrainz.org/recording/{mbid}",
            "playable": False,
        })
    return tracks


class MusicBrainzCatalog:
    """Small cached client that enforces MusicBrainz's per-process rate limit."""

    def __init__(self) -> None:
        self._lock = asyncio.Lock()
        self._last_request_at = 0.0
        self._cache: dict[str, tuple[float, list[dict[str, Any]]]] = {}

    async def _get_payload(self, query: str, limit: int) -> dict[str, Any]:
        async with self._lock:
            wait_for = MIN_REQUEST_INTERVAL - (time.monotonic() - self._last_request_at)
            if wait_for > 0:
                await asyncio.sleep(wait_for)
            # Record the attempt before I/O so even failed requests remain throttled.
            self._last_request_at = time.monotonic()
            async with httpx.AsyncClient(timeout=12.0, headers={
                "User-Agent": USER_AGENT,
                "Accept": "application/json",
            }) as client:
                response = await client.get(API_URL, params={
                    "query": query,
                    "fmt": "json",
                    "limit": limit,
                })
                response.raise_for_status()
                return response.json()

    async def search_recordings(self, query: str, limit: int = 12) -> list[dict[str, Any]]:
        cleaned = " ".join(query.split())
        if len(cleaned) < 2:
            return []
        bounded_limit = max(1, min(int(limit), 25))
        cache_key = f"{cleaned.casefold()}:{bounded_limit}"
        cached = self._cache.get(cache_key)
        now = time.monotonic()
        if cached and now - cached[0] < CACHE_TTL_SECONDS:
            return cached[1]

        payload = await self._get_payload(cleaned, bounded_limit)
        tracks = normalize_recordings(payload)
        self._cache[cache_key] = (time.monotonic(), tracks)
        return tracks
