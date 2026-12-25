package ir.ramzyar.core.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.ramzyar.core.model.IgnoredSender

@Entity(
    tableName = "ignored_senders",
    indices = [
        Index(value = ["pattern"], unique = true)
    ]
)
data class IgnoredSenderEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val pattern: String,
    val label: String,
    val createdAtMillis: Long
) {
    fun toDomain(): IgnoredSender = IgnoredSender(
        id = id,
        pattern = pattern,
        label = label,
        createdAtMillis = createdAtMillis
    )
}

fun IgnoredSender.toEntity(): IgnoredSenderEntity = IgnoredSenderEntity(
    id = id,
    pattern = pattern,
    label = label,
    createdAtMillis = createdAtMillis
)
