package dev.sever.client.data

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "observed_messages", primaryKeys = ["peerId", "messageId"])
data class ObservedMessage(
    val peerId: Long,
    val messageId: Int,
    val senderId: Long?,
    val body: String,
    val observedAtEpochMs: Long,
    val editVersion: Int = 0,
    val deletedLocallyObserved: Boolean = false,
)

@Dao
interface ObservedMessageDao {
    @Query("SELECT * FROM observed_messages WHERE peerId = :peerId ORDER BY observedAtEpochMs DESC LIMIT :limit")
    fun observeRecent(peerId: Long, limit: Int = 100): Flow<List<ObservedMessage>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(message: ObservedMessage)

    @Query("UPDATE observed_messages SET deletedLocallyObserved = 1 WHERE peerId = :peerId AND messageId = :messageId")
    suspend fun markDeleted(peerId: Long, messageId: Int)
}

@Database(entities = [ObservedMessage::class], version = 1, exportSchema = true)
abstract class SeverDatabase : RoomDatabase() {
    abstract fun observedMessageDao(): ObservedMessageDao
}
