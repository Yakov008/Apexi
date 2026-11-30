package io.github.yakov008.apexi.data.workout

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class Workout(@PrimaryKey(autoGenerate = true) val id: Long = 0, val startedAt: Long, val endedAt: Long? = null)

@Entity(foreignKeys = [ForeignKey(entity = Workout::class, parentColumns = ["id"], childColumns = ["workoutId"])],
    indices = [Index("workoutId")])
data class SetEntry(@PrimaryKey(autoGenerate = true) val id: Long = 0, val workoutId: Long,
    val exerciseId: String, val kg: Double, val reps: Int, val rir: Int? = null)

@Dao
abstract class WorkoutDao {
    @Query("SELECT * FROM Workout WHERE endedAt IS NOT NULL ORDER BY endedAt DESC, id DESC")
    abstract fun history(): Flow<List<Workout>>

    @Query("SELECT * FROM SetEntry WHERE exerciseId = :exerciseId ORDER BY id DESC LIMIT 1")
    abstract fun latest(exerciseId: String): Flow<SetEntry?>

    @Query("SELECT * FROM Workout WHERE endedAt IS NULL ORDER BY id DESC LIMIT 1")
    abstract fun active(): Flow<Workout?>

    @Query("SELECT * FROM SetEntry WHERE workoutId = :id ORDER BY id")
    abstract fun entries(id: Long): Flow<List<SetEntry>>

    @Query("SELECT id FROM Workout WHERE endedAt IS NULL LIMIT 1")
    protected abstract suspend fun activeId(): Long?

    @Insert protected abstract suspend fun insert(workout: Workout): Long
    @Insert protected abstract suspend fun insert(entry: SetEntry)

    @Query("UPDATE SetEntry SET rir = NULL WHERE workoutId = :workout AND exerciseId = :exercise AND rir IS NOT NULL")
    protected abstract suspend fun clearReserve(workout: Long, exercise: String)

    @Query("""UPDATE SetEntry SET rir = :reserve WHERE id = :entry AND id = (
        SELECT MAX(s.id) FROM SetEntry s JOIN Workout w ON w.id = s.workoutId
        WHERE w.endedAt IS NULL AND s.workoutId = :workout AND s.exerciseId = :exercise)""")
    abstract suspend fun setLastReserve(entry: Long, workout: Long, exercise: String, reserve: Int?)

    @Transaction open suspend fun start() {
        if (activeId() == null) insert(Workout(startedAt = System.currentTimeMillis()))
    }

    @Transaction open suspend fun record(entry: SetEntry) {
        require(entry.reps > 0 && entry.kg.isFinite() && entry.kg >= 0)
        check(activeId() == entry.workoutId)
        clearReserve(entry.workoutId, entry.exerciseId)
        insert(entry.copy(rir = null))
    }

    @Query("UPDATE Workout SET endedAt = :time WHERE id = :id AND endedAt IS NULL")
    abstract suspend fun finish(id: Long, time: Long)
}

@Database(entities = [Workout::class, SetEntry::class], version = 2, exportSchema = false)
abstract class WorkoutDatabase : RoomDatabase() {
    abstract fun workouts(): WorkoutDao

    companion object {
        @Volatile private var instance: WorkoutDatabase? = null
        fun get(context: Context): WorkoutDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, WorkoutDatabase::class.java,
                "workouts.db").addMigrations(object : androidx.room.migration.Migration(1, 2) {
                    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE SetEntry ADD COLUMN rir INTEGER")
                    }
                }).build().also { instance = it }
        }
    }
}
