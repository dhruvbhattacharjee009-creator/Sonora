package com.sonora.music

data class TasteMatch(
    val score: Int,
    val matchedTags: List<String>,
    val explanation: String
)

/**
 * Conservative on-device matching against MusicBrainz's community tags.
 * Tags are not audio analysis and are never relabelled as verified moods or genres.
 */
fun matchMusicBrainzTags(tags: List<String>, genres: String, moods: String, sounds: String): TasteMatch {
    val preferences = (genres + "," + moods + "," + sounds)
        .split(",")
        .map { it.trim().lowercase() }
        .filter { it.isNotBlank() }
        .distinct()
    val cleanTags = tags.map { it.trim() }.filter { it.isNotBlank() }.distinct()
    if (preferences.isEmpty()) {
        return TasteMatch(0, emptyList(), "An exploratory catalogue result. Add taste preferences to receive a more personal tag-match report.")
    }
    if (cleanTags.isEmpty()) {
        return TasteMatch(0, emptyList(), "MusicBrainz has no community tags for this recording, so SONORA cannot explain a personal match.")
    }
    val matched = cleanTags.filter { it.lowercase() in preferences }
    val score = ((matched.size.toDouble() / preferences.size) * 100.0).toInt().coerceIn(0, 100)
    val explanation = if (matched.isEmpty()) {
        "This is an exploratory result. Its available MusicBrainz tags do not exactly match your stated taste terms."
    } else {
        "Matched your taste terms: ${matched.joinToString(", ")}. Based on MusicBrainz community tags only, not audio analysis."
    }
    return TasteMatch(score, matched, explanation)
}
