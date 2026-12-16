package com.jshwangbo.commutelog.data

import com.jshwangbo.commutelog.data.db.PlaceDao
import com.jshwangbo.commutelog.data.db.PlaceEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

@Singleton
class PlaceRepository @Inject constructor(
    private val placeDao: PlaceDao,
) {
    fun observePlaces(): Flow<List<PlaceEntity>> = placeDao.observeAll()

    suspend fun getPlaces(): List<PlaceEntity> = placeDao.getAll()

    suspend fun savePlace(place: PlaceEntity) = placeDao.upsert(place)
}
