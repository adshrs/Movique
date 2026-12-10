package org.example.movique.data.repository

import kotlinx.coroutines.flow.Flow
import org.example.movique.data.local.FollowedPerson
import org.example.movique.data.local.FollowedPersonDao
import kotlin.time.Clock

/** Following actors and directors, and unfollowing them. Local only (Room). */
class FollowingRepository(private val dao: FollowedPersonDao) {
	fun observeAll(): Flow<List<FollowedPerson>> = dao.observeAll()

	suspend fun getAll(): List<FollowedPerson> = dao.getAll()

	fun observeIsFollowed(id: Int): Flow<Boolean> = dao.observeIsFollowed(id)

	suspend fun follow(id: Int, name: String, profilePath: String?, department: String) =
		dao.upsert(FollowedPerson(id, name, profilePath, department, Clock.System.now().toEpochMilliseconds()))

	suspend fun unfollow(id: Int) = dao.delete(id)
}
