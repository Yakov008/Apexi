package io.github.yakov008.apexi.data.workout

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity
data class Workout(@PrimaryKey(autoGenerate = true) val id: Long = 0, val startedAt: Long, val endedAt: Long? = null, val plan: String? = null)

@Entity(foreignKeys = [ForeignKey(entity = Workout::class, parentColumns = ["id"], childColumns = ["workoutId"])],
    indices = [Index("workoutId")])
data class SetEntry(@PrimaryKey(autoGenerate = true) val id: Long = 0, val workoutId: Long,
    val exerciseId: String, val kg: Double, val reps: Int, val rir: Int? = null, @ColumnInfo(defaultValue = "0") val warmup: Boolean = false)

@Dao
abstract class WorkoutDao {
    @Query("SELECT * FROM MeasuredSet WHERE workoutId = :id ORDER BY id")
    abstract fun measuredSets(id: Long): Flow<List<MeasuredSet>>

    @Insert protected abstract suspend fun insert(entry: MeasuredSet)

    @Transaction open suspend fun recordMeasured(entry: MeasuredSet) {
        require(entry.valid())
        check(activeId() == entry.workoutId)
        insert(entry)
    }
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

    @Query("SELECT * FROM SetEntry WHERE exerciseId = :exerciseId AND warmup = 0 ORDER BY id DESC LIMIT 1")
    abstract fun latest(exerciseId: String): Flow<SetEntry?>

    @Query("""SELECT s.*, w.startedAt AS previousStart,
        (SELECT MIN(firstWorkout.startedAt) FROM Workout firstWorkout
         JOIN SetEntry firstSet ON firstSet.workoutId = firstWorkout.id
         WHERE firstSet.warmup = 0) AS trainingStart
        FROM SetEntry s JOIN Workout w ON w.id = s.workoutId
        WHERE s.exerciseId = :exercise AND s.warmup = 0 AND w.id = (
            SELECT past.id FROM Workout past JOIN SetEntry p ON past.id = p.workoutId
            WHERE past.endedAt IS NOT NULL AND p.exerciseId = :exercise AND p.warmup = 0
            AND (past.plan IS NULL OR instr(past.plan, '"dayLevel":2') = 0)
            AND (past.plan IS NULL OR instr(past.plan, '"deloadUntil":') = 0)
            ORDER BY past.endedAt DESC, past.id DESC LIMIT 1)
        ORDER BY s.id""")
    abstract fun previousWork(exercise: String): Flow<List<PreviousWork>>

    @Query("""SELECT s.* FROM SetEntry s WHERE s.exerciseId = :exercise AND s.warmup = 0
        AND s.workoutId IN (SELECT w.id FROM Workout w WHERE w.endedAt IS NOT NULL
            AND instr(w.plan, '"dayLevel":0') > 0 AND instr(w.plan, '"deloadUntil":') = 0
            AND EXISTS (SELECT 1 FROM SetEntry p WHERE p.workoutId = w.id AND p.warmup = 0
                AND p.exerciseId = :exercise)
            ORDER BY w.endedAt DESC, w.id DESC LIMIT 3)
        ORDER BY s.workoutId, s.id""")
    abstract fun plateauSets(exercise: String): Flow<List<SetEntry>>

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
        WHERE w.endedAt IS NULL AND s.workoutId = :workout AND s.exerciseId = :exercise AND s.warmup = 0)""")
    abstract suspend fun setLastReserve(entry: Long, workout: Long, exercise: String, reserve: Int?)

    @Transaction open suspend fun start() {
        if (activeId() == null) insert(Workout(startedAt = System.currentTimeMillis()))
    }

    @Query("UPDATE Workout SET plan = :next WHERE id = :id AND endedAt IS NULL AND plan = :previous")
    abstract suspend fun changePlan(id: Long, previous: String, next: String): Int

    @Transaction open suspend fun startPlan(snapshot: String): Boolean {
        if (activeId() != null) return false
        insert(Workout(startedAt = System.currentTimeMillis(), plan = snapshot))
        return true
    }

    @Transaction open suspend fun record(entry: SetEntry) {
        require(entry.reps > 0 && entry.kg.isFinite() && entry.kg >= 0)
        check(activeId() == entry.workoutId)
        if (!entry.warmup) clearReserve(entry.workoutId, entry.exerciseId)
        insert(entry.copy(rir = null))
    }

    @Query("UPDATE Workout SET endedAt = :time WHERE id = :id AND endedAt IS NULL")
    abstract suspend fun finish(id: Long, time: Long)
}

@Entity(foreignKeys = [ForeignKey(entity = Workout::class, parentColumns = ["id"], childColumns = ["workoutId"])],
    indices = [Index("workoutId")])
data class CardioEntry(@PrimaryKey(autoGenerate = true) val id: Long = 0, val workoutId: Long,
    val exerciseId: String, val minutes: Int, val speed: Double?, val incline: Double?)

@Entity(foreignKeys = [ForeignKey(entity = Workout::class, parentColumns = ["id"], childColumns = ["workoutId"])],
    indices = [Index("workoutId")])
data class MeasuredSet(@PrimaryKey(autoGenerate = true) val id: Long = 0, val workoutId: Long,
    val exerciseId: String, val seconds: Int? = null, val side: String? = null,
    val kgPerHand: Double? = null, val metres: Double? = null, @ColumnInfo(defaultValue = "0") val warmup: Boolean = false) {
    fun valid(): Boolean = when (exerciseId) {
        "farmer_walk" -> seconds == null && side == null &&
            kgPerHand != null && kgPerHand.isFinite() && kgPerHand > 0 &&
            metres != null && metres.isFinite() && metres > 0
        "side_plank", "plank", "dead_hang" -> seconds != null && seconds > 0 &&
            kgPerHand == null && metres == null &&
            (if (exerciseId == "side_plank") side in listOf("left", "right") else side == null)
        else -> false
    }
}

data class PreviousWork(@Embedded val entry: SetEntry, val previousStart: Long, val trainingStart: Long)

@Database(entities = [Workout::class, SetEntry::class, CardioEntry::class, MeasuredSet::class], version = 6, exportSchema = false)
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
                }, object : androidx.room.migration.Migration(3, 4) {
                    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("""CREATE TABLE MeasuredSet (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            workoutId INTEGER NOT NULL, exerciseId TEXT NOT NULL, seconds INTEGER, side TEXT,
                            kgPerHand REAL, metres REAL, FOREIGN KEY(workoutId) REFERENCES Workout(id)
                            ON UPDATE NO ACTION ON DELETE NO ACTION)""")
                        db.execSQL("CREATE INDEX index_MeasuredSet_workoutId ON MeasuredSet(workoutId)")
                    }
                }, object : androidx.room.migration.Migration(4, 5) {
                    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE Workout ADD COLUMN plan TEXT")
                    }
                }, object : androidx.room.migration.Migration(5, 6) {
                    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                        db.execSQL("ALTER TABLE SetEntry ADD COLUMN warmup INTEGER NOT NULL DEFAULT 0")
                        db.execSQL("ALTER TABLE MeasuredSet ADD COLUMN warmup INTEGER NOT NULL DEFAULT 0")
                    }
                }).build().also { instance = it }
        }
    }
}
