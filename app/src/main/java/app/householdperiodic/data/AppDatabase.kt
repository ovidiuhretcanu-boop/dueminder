package app.householdperiodic.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [Asset::class, Item::class, Completion::class, ReminderStateRow::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun assets(): AssetDao
    abstract fun items(): ItemDao
    abstract fun completions(): CompletionDao
    abstract fun reminderState(): ReminderStateDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "dueminder.db").build()
    }
}
