package com.fitness.tv

import java.text.Normalizer

private fun Clip.titleKey() = Normalizer.normalize(title, Normalizer.Form.NFKC)
    .lowercase().filter { it.isLetterOrDigit() }.ifEmpty { id }

internal class PlaylistRotation(clips: List<Clip>) {
    private val library = clips.distinctBy { it.id }.distinctBy { it.titleKey() }
    private val byTitle = library.associateBy { it.titleKey() }
    private val ids = library.map { it.id }.toSet()

    fun rotationId(clip: Clip): String =
        if (clip.id in ids) clip.id else byTitle[clip.titleKey()]?.id ?: clip.id

    // The API owns its queue order. Never send a local video ID as a completion.
    fun remaining(history: Map<String, Plays>, requests: List<Clip>, failed: Set<String>,
                  skipped: String? = null): List<Clip> {
        val reserved = requests.mapTo(mutableSetOf(), ::rotationId)
        val eligible = library.filter { it.id !in reserved && it.id !in failed }
        val fresh = eligible.filter { history[it.id]?.inRound != true }
        val pool = fresh.ifEmpty { eligible }
        val last = eligible.maxByOrNull { history[it.id]?.last ?: 0 }
            ?.takeIf { (history[it.id]?.last ?: 0) > 0 }?.id
        return pool.sortedWith(compareBy<Clip>(
            { it.id == skipped },
            { it.id == last },
            { history[it.id]?.let { p -> p.automatic + p.chosen } ?: 0L }
        ))
    }
}
