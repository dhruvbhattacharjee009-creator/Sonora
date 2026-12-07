from app.intelligence.engine import (
    MusicCandidate, TasteProfile, explain_recommendation, rank_candidate,
)


def test_matching_candidate_scores_higher_than_unrelated_candidate():
    profile = TasteProfile(
        genres=("indie pop", "dream pop"),
        moods=("dreamy", "reflective"),
        descriptors=("layered guitars", "soft vocals"),
    )
    match = MusicCandidate(
        title="A", artist="New Artist", genres=("dream pop",),
        moods=("dreamy",), descriptors=("layered guitars",),
        monthly_listeners=12000,
    )
    unrelated = MusicCandidate(
        title="B", artist="Other Artist", genres=("metal",),
        moods=("aggressive",), descriptors=("distorted",),
        monthly_listeners=12000,
    )
    assert rank_candidate(profile, match)["match_score"] > rank_candidate(profile, unrelated)["match_score"]


def test_known_artist_gets_novelty_adjustment():
    profile = TasteProfile(genres=("indie",), known_artists=("Familiar Artist",))
    candidate = MusicCandidate(title="Track", artist="Familiar Artist", genres=("indie",), popularity=20)
    result = rank_candidate(profile, candidate)
    assert result["signals"]["known_artist"] is True
    assert "known-artist novelty adjustment" in result["reason_codes"]


def test_explanation_uses_only_observed_signals():
    profile = TasteProfile(genres=("dream pop",), moods=("calm",))
    candidate = MusicCandidate(title="Track", artist="Artist", genres=("dream pop",), moods=("calm",), popularity=15)
    result = rank_candidate(profile, candidate)
    explanation = explain_recommendation(result)
    assert "genre overlaps" in explanation
    assert "mood aligns" in explanation


def test_missing_metadata_is_safe_and_bounded():
    result = rank_candidate(TasteProfile(), MusicCandidate(title="Track", artist="Artist"))
    assert 0 <= result["match_score"] <= 100
    assert "exploratory pick" in explain_recommendation(result)
