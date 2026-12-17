package org.example.movique.data.local

import androidx.room3.Dao
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Transaction
import kotlinx.coroutines.flow.Flow

/**
 * One of the user's top 5 titles, at [rank] (1 is the top). Kept on its own, with what the
 * card needs, so a pick stays even if the title later leaves the library.
 */
@Entity(tableName = "top_pick")
data class TopPick(
	@PrimaryKey val rank: Int,
	val id: Int,
	val mediaType: String,
	val title: String,
	val posterPath: String?,
	val backdropPath: String?
)

@Dao
interface TopPickDao {
	@Query("SELECT * FROM top_pick ORDER BY rank")
	fun observeAll(): Flow<List<TopPick>>

	@Query("SELECT * FROM top_pick ORDER BY rank")
	suspend fun getAll(): List<TopPick>

	@Query("DELETE FROM top_pick")
	suspend fun deleteAll()

	@Insert
	suspend fun insertAll(picks: List<TopPick>)

	/** The whole list at once (ranks are renumbered on every change, so rows swap places). */
	@Transaction
	suspend fun replace(picks: List<TopPick>) {
		deleteAll()
		if (picks.isNotEmpty()) insertAll(picks)
	}
}

/** The rules for the top 5: always ranked 1..n with no gaps, no title twice, five at most. */
object TopFive {
	const val Size = 5

	fun add(picks: List<TopPick>, pick: TopPick): List<TopPick> =
		if (picks.size >= Size || picks.any { it.id == pick.id && it.mediaType == pick.mediaType }) picks
		else renumber(picks.sortedBy { it.rank } + pick)

	fun remove(picks: List<TopPick>, rank: Int): List<TopPick> = renumber(picks.sortedBy { it.rank }.filter { it.rank != rank })

	/** Moves the pick at [rank] up (-1) or down (+1) a place, swapping with its neighbour. */
	fun move(picks: List<TopPick>, rank: Int, by: Int): List<TopPick> {
		val ordered = picks.sortedBy { it.rank }.toMutableList()
		val from = ordered.indexOfFirst { it.rank == rank }
		val to = from + by
		if (from < 0 || to !in ordered.indices) return picks
		ordered.add(to, ordered.removeAt(from))
		return renumber(ordered)
	}

	/**
	 * Puts the picks in the order of [keys] ("type:id", as [key] gives), e.g. after dragging them
	 * around. Picks the keys don't mention keep their order after the rest; unknown keys are ignored.
	 */
	fun arrange(picks: List<TopPick>, keys: List<String>): List<TopPick> {
		val ordered = picks.sortedBy { it.rank }
		val place = keys.withIndex().associate { (i, k) -> k to i }
		return renumber(ordered.sortedBy { place[key(it)] ?: (keys.size + ordered.indexOf(it)) })
	}

	/** Identifies a pick regardless of its rank: a film and a show can share an id. */
	fun key(pick: TopPick): String = "${pick.mediaType}:${pick.id}"

	/** Ranks 1..n in the order given. */
	private fun renumber(picks: List<TopPick>) = picks.mapIndexed { i, p -> p.copy(rank = i + 1) }
}
