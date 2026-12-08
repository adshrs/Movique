package org.example.movique.recommendation

import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.example.movique.data.local.MediaKey
import org.example.movique.data.local.TitleInterest
import org.example.movique.data.local.TitleInterestDao
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

/**
 * Notes what the user does with titles (recommended cards seen, details opened, time spent there)
 * so the engine can learn from it. Screens call it on the main thread; it only adds to an
 * in-memory queue (no I/O, never blocks). The batch is written to [TitleInterestDao] every
 * few seconds while the app is open and once more when it goes to the background, so nothing is
 * written per scroll frame.
 */
class InteractionTracker(
	private val dao: TitleInterestDao,
	private val now: () -> Long = { Clock.System.now().toEpochMilliseconds() }
) {
	private val flushLock = Mutex()

	private sealed interface Event {
		val key: MediaKey
		val title: String
		class Seen(override val key: MediaKey, override val title: String) : Event
		class Opened(override val key: MediaKey, override val title: String) : Event
		class Dwelled(override val key: MediaKey, override val title: String, val ms: Long) : Event
	}

	/** Lock-free hand-off from the UI: trySend never blocks or suspends. */
	private val events = Channel<Event>(Channel.UNLIMITED)

	/** Recommended cards that were on screen long enough to have been seen: (id, mediaType, title). */
	fun seen(items: List<Triple<Int, String, String>>) =
		items.forEach { (id, mediaType, title) -> events.trySend(Event.Seen(MediaKey(id, mediaType), title)) }

	fun opened(id: Int, mediaType: String, title: String) {
		events.trySend(Event.Opened(MediaKey(id, mediaType), title))
	}

	fun dwelled(id: Int, mediaType: String, title: String, ms: Long) {
		// Left open in the background isn't interest: cap each visit.
		events.trySend(Event.Dwelled(MediaKey(id, mediaType), title, ms.coerceIn(0, MaxDwellPerVisit.inWholeMilliseconds)))
	}

	/** Writes the batch every few seconds; call from the engine's foreground loop. */
	suspend fun flushPeriodically() {
		try {
			while (true) {
				delay(FlushEveryMs)
				flush()
			}
		} finally {
			withContext(NonCancellable) { flush() } // app going to the background: keep what's pending
		}
	}

	suspend fun flush() = flushLock.withLock {
		class Totals(var title: String, var seen: Boolean = false, var opens: Int = 0, var dwellMs: Long = 0)
		val batch = HashMap<MediaKey, Totals>()
		while (true) {
			val e = events.tryReceive().getOrNull() ?: break
			val t = batch.getOrPut(e.key) { Totals(e.title) }
			when (e) {
				is Event.Seen -> t.seen = true
				is Event.Opened -> t.opens++
				is Event.Dwelled -> t.dwellMs += e.ms
			}
		}
		if (batch.isEmpty()) return@withLock
		val t = now()
		val rows = batch.map { (key, p) ->
			val old = dao.get(key.id, key.mediaType) ?: TitleInterest(key.id, key.mediaType, p.title)
			// A card seen again within a few hours is the same viewing, not another one.
			val countSeen = p.seen && t - old.lastImpressionAt >= ImpressionGap.inWholeMilliseconds
			old.copy(
				title = p.title,
				impressions = old.impressions + if (countSeen) 1 else 0,
				lastImpressionAt = if (countSeen) t else old.lastImpressionAt,
				opens = old.opens + p.opens,
				lastOpenAt = if (p.opens > 0) t else old.lastOpenAt,
				dwellMs = old.dwellMs + p.dwellMs
			)
		}
		dao.upsertAll(rows)
	}

	private companion object {
		const val FlushEveryMs = 5_000L
		val ImpressionGap = 6.hours
		val MaxDwellPerVisit = 10.minutes
	}
}
