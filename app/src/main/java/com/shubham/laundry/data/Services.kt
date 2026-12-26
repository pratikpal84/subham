package com.shubham.laundry.data
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao interface ServiceDao {
    @Query("SELECT * FROM Service WHERE active = 1 ORDER BY name") fun all(): Flow<List<Service>>
    @Upsert suspend fun save(s: Service)
}
