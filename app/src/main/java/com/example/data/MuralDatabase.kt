package com.example.data

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteMuralDao {
    @Query("SELECT * FROM favorites ORDER BY addedTime DESC")
    fun getAllFavorites(): Flow<List<FavoriteMural>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: FavoriteMural)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun deleteFavoriteById(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM favorites WHERE id = :id LIMIT 1)")
    suspend fun isFavorite(id: String): Boolean
}

@Database(entities = [FavoriteMural::class], version = 1, exportSchema = false)
abstract class MuralDatabase : RoomDatabase() {
    abstract fun favoriteDao(): FavoriteMuralDao

    companion object {
        @Volatile
        private var INSTANCE: MuralDatabase? = null

        fun getDatabase(context: Context): MuralDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MuralDatabase::class.java,
                    "mural_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}

class FavoriteMuralRepository(private val favoriteMuralDao: FavoriteMuralDao) {
    val allFavorites: Flow<List<FavoriteMural>> = favoriteMuralDao.getAllFavorites()

    suspend fun insert(favorite: FavoriteMural) {
        favoriteMuralDao.insertFavorite(favorite)
    }

    suspend fun delete(id: String) {
        favoriteMuralDao.deleteFavoriteById(id)
    }

    suspend fun isFavorite(id: String): Boolean {
        return favoriteMuralDao.isFavorite(id)
    }
}
