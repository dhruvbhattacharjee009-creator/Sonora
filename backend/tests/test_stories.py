import pytest
from pydantic import ValidationError
from app.editorial.stories import ArtistStory

def valid_story(**overrides):
    data = {
        "recording_id": "musicbrainz:recording-123",
        "artist": "Example Artist",
        "track": "Example Song",
        "summary": "A carefully sourced account of this recording and its creation.",
        "claims": [{
            "text": "The artist described the song's writing process in an interview.",
            "category": "song_creation",
            "verification_status": "verified",
            "sources": [{
                "title": "Artist interview",
                "publisher": "Independent Music Journal",
                "url": "https://example.org/interview",
                "accessed_at": "2026-12-08",
                "evidence_note": "Interview discusses the writing process and inspiration.",
                "editor_reviewed": True
            }]
        }],
        "editorial_status": "published",
        "last_reviewed_at": "2026-12-08"
    }
    data.update(overrides)
    return data

def test_published_story_requires_verified_claims_and_reviewed_sources():
    story = ArtistStory.model_validate(valid_story())
    assert story.editorial_status.value == "published"

def test_published_story_rejects_claim_without_source():
    data = valid_story()
    data["claims"][0]["sources"] = []
    with pytest.raises(ValidationError):
        ArtistStory.model_validate(data)

def test_published_story_rejects_unreviewed_source():
    data = valid_story()
    data["claims"][0]["sources"][0]["editor_reviewed"] = False
    with pytest.raises(ValidationError):
        ArtistStory.model_validate(data)

def test_published_story_rejects_unverified_claim():
    data = valid_story()
    data["claims"][0]["verification_status"] = "needs_review"
    with pytest.raises(ValidationError):
        ArtistStory.model_validate(data)

def test_draft_can_hold_unverified_research_without_publishing_it():
    data = valid_story(editorial_status="draft", last_reviewed_at=None)
    data["claims"][0]["verification_status"] = "needs_review"
    data["claims"][0]["sources"][0]["editor_reviewed"] = False
    assert ArtistStory.model_validate(data).editorial_status.value == "draft"

def test_api_never_invents_missing_artist_story():
    from fastapi.testclient import TestClient
    from app.main import app
    response = TestClient(app).get("/v1/stories/musicbrainz:missing-recording")
    assert response.status_code == 404
    assert "No editor-verified artist story" in response.json()["detail"]
