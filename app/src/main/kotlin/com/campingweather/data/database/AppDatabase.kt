package com.campingweather.data.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.campingweather.data.model.CampingSite

@Database(
    entities = [CampingSite::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun campingSiteDao(): CampingSiteDao

    companion object {
        const val DATABASE_NAME = "camping_weather.db"
    }
}
