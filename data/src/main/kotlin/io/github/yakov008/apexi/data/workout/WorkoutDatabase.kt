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
    @Query("""SELECT COALESCE(SUM(c.minutes), 0) FROM CardioEntry c
        JOIN Workout w ON w.id = c.workoutId WHERE w.endedAt >= :start AND w.endedAt < :end""")
    abstract fun weeklyCardio(start: Long, end: Long): Flow<Long>

    @Query("SELECT * FROM CardioEntry WHERE workoutId = :id ORDER BY id")
    abstract fun cardio(id: Long): Flow<List<CardioEntry>>

    @Insert protected abstract suspend fun insert(entry: CardioEntry)

    @Transaction open suspend fun recordCardio(entry: CardioEntry) {
        require(entry.minutes > 0)
        require(entry.speed == null || entry.speed.isFinite() && entry.speed > 0)
        require(entry.incline == null || entry.incline.isFinite())
        check(activeId() == entry.workoutId)
        insert(entry)
    }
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

@Entity(foreignKeys = [ForeignKey(entity = Workout::class, parentColumns = ["id"], childColumns = ["workoutId"])],
    indices = [Index("workoutId")])
data class CardioEntry(@PrimaryKey(autoGenerate = true) val id: Long = 0, val workoutId: Long,
    val exerciseId: String, val minutes: Int, val speed: Double?, val incline: Double?)

@Database(entities = [Workout::class, SetEntry::class, CardioEntry::class], version = 3, exportSchema = false)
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
                }, object : androidx.room.migration.Migration(2, 3) {
                    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("""CREATE TABLE CardioEntry (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            workoutId INTEGER NOT NULL, exerciseId TEXT NOT NULL, minutes INTEGER NOT NULL,
                            speed REAL, incline REAL, FOREIGN KEY(workoutId) REFERENCES Workout(id)
                            ON UPDATE NO ACTION ON DELETE NO ACTION)""")
                        db.execSQL("CREATE INDEX index_CardioEntry_workoutId ON CardioEntry(workoutId)")
                    }
                }).build().also { instance = it }
        }
    }
}
