package com.pocketlauncher.data.games

data class ScrapedGameData(
    val title: String? = null,
    val description: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val genre: String? = null,
    val releaseYear: String? = null,
    val players: String? = null,
    val rating: Float? = null,
    val coverUrl: String? = null,
    val backcoverUrl: String? = null,
    val screenshotUrl: String? = null,
    val titlescreenUrl: String? = null,
    val fanartUrl: String? = null,
    val marqueeUrl: String? = null,
    val marqueeFallbackUrls: List<String> = emptyList(),
    val physicalMediaUrl: String? = null,
    val box3dUrl: String? = null,
    val miximageUrl: String? = null,
    val videoUrl: String? = null,
    val manualUrl: String? = null
)

data class ScrapeProgress(
    val active: Boolean = false,
    val systemId: String? = null,
    val currentTitle: String = "",
    val completed: Int = 0,
    val total: Int = 0,
    val updatedCount: Int = 0
)

data class StagedScrapeMedia(
    val mediaType: String,
    val tempFile: java.io.File,
    val extension: String
) {
    val previewUri: String get() = android.net.Uri.fromFile(tempFile).toString()
}

data class PendingSingleScrapeReview(
    val game: GameEntry,
    val system: GameSystem,
    val data: ScrapedGameData,
    val stagedMedia: Map<String, StagedScrapeMedia>
)

data class PendingSingleScrapeRetry(
    val game: GameEntry,
    val providerOverride: String?,
    val lastQuery: String
)

data class PendingSingleScrapeChoices(
    val game: GameEntry,
    val system: GameSystem,
    val providerOverride: String?,
    val query: String,
    val candidates: List<ScrapeMatchCandidate>
)
