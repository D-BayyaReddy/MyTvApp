package com.fitness.tv.trainer;
import androidx.annotation.NonNull;
import androidx.room.*;

@Database(entities = DisplayCache.Snapshot.class, version = 1, exportSchema = false)
public abstract class DisplayCache extends RoomDatabase {
    public abstract Store store();
    @Entity(tableName = "display_snapshot")
    public static class Snapshot {
        @PrimaryKey public int id = 1;
        @NonNull public String payload = "";
    }
    @Dao public interface Store {
        @Query("SELECT payload FROM display_snapshot WHERE id=1") String read();
        @Insert(onConflict = OnConflictStrategy.REPLACE) void save(Snapshot snapshot);
        @Query("DELETE FROM display_snapshot") void clear();
    }
}

