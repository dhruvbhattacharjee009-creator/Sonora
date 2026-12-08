from fastapi.testclient import TestClient

from app.catalog.musicbrainz import normalize_recordings
from app.main import app, musicbrainz_catalog


def test_musicbrainz_normalization_maps_recording_metadata():
    payload = {
        "recordings": [{
            "id": "abc-123",
            "title": "Hidden Light",
            "first-release-date": "2021-04-02",
            "length": 213000,
            "artist-credit": [{"name": "An Artist"}],
            "tags": [{"name": "dream pop", "count": 4}, {"name": "indie", "count": 2}],
        }]
    }
    tracks = normalize_recordings(payload)
    assert len(tracks) == 1
    assert tracks[0]["title"] == "Hidden Light"
    assert tracks[0]["artist"] == "An Artist"
    assert tracks[0]["genres"] == ["dream pop", "indie"]
    assert tracks[0]["playable"] is False
    assert tracks[0]["provider_url"].endswith("/abc-123")


def test_musicbrainz_normalization_skips_incomplete_records():
    assert normalize_recordings({"recordings": [{"title": "No artist"}]}) == []


def test_catalog_search_endpoint_uses_provider_without_network(monkeypatch):
    async def fake_search(query, limit):
        assert query == "dream pop"
        assert limit == 7
        return [{"id": "musicbrainz:1", "title": "Track", "artist": "Artist", "playable": False}]

    monkeypatch.setattr(musicbrainz_catalog, "search_recordings", fake_search)
    response = TestClient(app).get("/v1/catalog/search", params={"q": "dream pop", "limit": 7})
    assert response.status_code == 200
    body = response.json()
    assert body["provider"] == "MusicBrainz"
    assert body["tracks"][0]["title"] == "Track"
    assert body["tracks"][0]["playable"] is False


def test_discover_search_ranks_catalogue_results_using_supplied_taste(monkeypatch):
    async def fake_search(query, limit):
        assert query == "dream pop"
        return [
            {"id": "musicbrainz:1", "title": "Dream Track", "artist": "New Artist", "genres": ["dream pop"], "playable": False},
            {"id": "musicbrainz:2", "title": "Heavy Track", "artist": "Other Artist", "genres": ["metal"], "playable": False},
        ]

    monkeypatch.setattr(musicbrainz_catalog, "search_recordings", fake_search)
    response = TestClient(app).post("/v1/discover/search", json={
        "query": "dream pop",
        "profile": {"genres": ["dream pop"], "moods": [], "descriptors": [], "known_artists": []},
    })
    assert response.status_code == 200
    body = response.json()
    assert body["count"] == 2
    assert body["recommendations"][0]["title"] == "Dream Track"
    assert body["recommendations"][0]["signals"]["genre"] > body["recommendations"][1]["signals"]["genre"]
    assert "supplied in this request" in body["personalization_note"]
