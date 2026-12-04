package uz.ttpu.hiltlab.data.db

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Update
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.Flow
import javax.inject.Singleton

@Entity(tableName = "note")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val body: String,
    val createdAt: Long,
)

@Entity(tableName = "github_user")
data class UserEntity(@PrimaryKey val id: Long, val login: String, val avatarUrl: String?)

@Dao
interface NoteDao {
    @Query("SELECT * FROM note ORDER BY createdAt DESC, id DESC") fun observeAll(): Flow<List<NoteEntity>>
    @Query("SELECT * FROM note WHERE id = :id") suspend fun getById(id: Long): NoteEntity?
    @Insert suspend fun insert(note: NoteEntity): Long
    @Update suspend fun update(note: NoteEntity): Int
    @Query("DELETE FROM note WHERE id = :id") suspend fun deleteById(id: Long): Int
}

@Dao
interface UserDao {
    @Query("SELECT * FROM github_user ORDER BY id") fun observeAll(): Flow<List<UserEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(users: List<UserEntity>)
    @Query("DELETE FROM github_user") suspend fun deleteAll()
}

@Database(entities = [NoteEntity::class, UserEntity::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun userDao(): UserDao
}

/**
 * Q13. Room needs a Context. A plain `Context` parameter is ambiguous (which one? the
 * Application, or some Activity?), and Hilt has no binding for it, so the build fails.
 * @ApplicationContext says "the Application": safe to keep in a @Singleton.
 * (This replaces Lecture 21's DatabaseProvider / AppDatabase.getInstance(context).)
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides @Singleton
    fun database(@ApplicationContext context: Context): AppDatabase {
        println("DatabaseModule: building AppDatabase")
        return Room.databaseBuilder(context, AppDatabase::class.java, "hiltlab.db").build()
    }

    @Provides
    fun noteDao(db: AppDatabase): NoteDao = db.noteDao()

    @Provides
    fun userDao(db: AppDatabase): UserDao = db.userDao()
}
