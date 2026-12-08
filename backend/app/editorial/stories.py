"""Evidence-gated artist and recording stories for SONORA."""
from __future__ import annotations
from datetime import date
from enum import Enum
from pydantic import BaseModel, ConfigDict, Field, HttpUrl, model_validator

class StoryCategory(str, Enum):
    ARTIST_BACKGROUND = "artist_background"
    SONG_CREATION = "song_creation"
    RECORDING_DETAILS = "recording_details"
    CREDITS = "credits"

class VerificationStatus(str, Enum):
    VERIFIED = "verified"
    NEEDS_REVIEW = "needs_review"

class EditorialStatus(str, Enum):
    DRAFT = "draft"
    IN_REVIEW = "in_review"
    PUBLISHED = "published"

class StorySource(BaseModel):
    model_config = ConfigDict(extra="forbid")
    title: str = Field(min_length=3, max_length=180)
    publisher: str = Field(min_length=2, max_length=120)
    url: HttpUrl
    published_at: date | None = None
    accessed_at: date
    evidence_note: str = Field(min_length=8, max_length=320)
    editor_reviewed: bool = False

class StoryClaim(BaseModel):
    model_config = ConfigDict(extra="forbid")
    text: str = Field(min_length=12, max_length=500)
    category: StoryCategory
    verification_status: VerificationStatus
    sources: list[StorySource] = Field(default_factory=list, max_length=8)

class ArtistStory(BaseModel):
    model_config = ConfigDict(extra="forbid")
    recording_id: str = Field(min_length=3, max_length=100)
    artist: str = Field(min_length=1, max_length=180)
    track: str = Field(min_length=1, max_length=180)
    summary: str = Field(min_length=20, max_length=900)
    claims: list[StoryClaim] = Field(min_length=1, max_length=30)
    editorial_status: EditorialStatus = EditorialStatus.DRAFT
    last_reviewed_at: date | None = None

    @model_validator(mode="after")
    def enforce_publication_gate(self):
        if self.editorial_status == EditorialStatus.PUBLISHED:
            if not self.last_reviewed_at:
                raise ValueError("Published stories require last_reviewed_at.")
            for claim in self.claims:
                if claim.verification_status != VerificationStatus.VERIFIED:
                    raise ValueError("Published stories cannot contain unverified claims.")
                if not claim.sources:
                    raise ValueError("Every published claim requires at least one source.")
                if not any(source.editor_reviewed for source in claim.sources):
                    raise ValueError("Every published claim needs an editor-reviewed source.")
        return self

# Intentionally empty until stories are researched and approved by an editor.
PUBLISHED_STORIES: dict[str, ArtistStory] = {}
