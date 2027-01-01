package app.project.habitura.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import app.project.habitura.data.local.dao.*
import app.project.habitura.data.local.entity.*

@Database(entities = [HabitEntity::class, HabitLogEntity::class], version = 3, exportSchema = false)
abstract class HabituraDatabase : RoomDatabase() {
    abstract fun habits(): HabitDao
    abstract fun logs(): HabitLogDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN useAlarm INTEGER NOT NULL DEFAULT 0")
            }
        }
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE habits ADD COLUMN vibrateEnabled INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE habits ADD COLUMN alarmSoundUri TEXT NOT NULL DEFAULT ''")
            }
        }
    }
}
