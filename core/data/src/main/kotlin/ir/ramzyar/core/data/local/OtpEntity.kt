package ir.ramzyar.core.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.model.OtpMessage
import ir.ramzyar.core.model.OtpRiskLevel
import ir.ramzyar.core.model.OtpSourceType
import ir.ramzyar.core.model.ServiceInfo
import ir.ramzyar.core.model.ServiceKind

@Entity(
    tableName = "otp_messages",
    indices = [
        Index(value = ["retainUntilMillis"]),
        Index(value = ["receivedAtMillis"])
    ]
)
data class OtpEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val code: String,
    val sender: String,
    val rawBody: String,
    val serviceId: String,
    val serviceNameFa: String,
    val serviceNameEn: String,
    val serviceColorHex: Long,
    val serviceKind: String,
    val serviceBadge: String,
    val category: String,
    val amount: String?,
    val amountValueToman: Long? = null,
    val riskLevel: String = OtpRiskLevel.NORMAL.name,
    val source: String,
    val receivedAtMillis: Long,
    val expiresAtMillis: Long,
    val retainUntilMillis: Long,
    val isCopied: Boolean
) {
    fun toDomain(): OtpMessage = OtpMessage(
        id = id,
        code = code,
        sender = sender,
        rawBody = rawBody,
        service = ServiceInfo(
            id = serviceId,
            nameFa = serviceNameFa,
            nameEn = serviceNameEn,
            accentColorHex = serviceColorHex,
            kind = runCatching { ServiceKind.valueOf(serviceKind) }
                .getOrDefault(ServiceKind.UNKNOWN),
            shortBadge = serviceBadge
        ),
        category = runCatching { OtpCategory.valueOf(category) }
            .getOrDefault(OtpCategory.GENERAL),
        amount = amount,
        amountValueToman = amountValueToman,
        riskLevel = runCatching { OtpRiskLevel.valueOf(riskLevel) }
            .getOrDefault(OtpRiskLevel.NORMAL),
        source = runCatching { OtpSourceType.valueOf(source) }
            .getOrDefault(OtpSourceType.SMS),
        receivedAtMillis = receivedAtMillis,
        expiresAtMillis = expiresAtMillis,
        isCopied = isCopied
    )
}

fun OtpMessage.toEntity(retainUntilMillis: Long): OtpEntity = OtpEntity(
    id = id,
    code = code,
    sender = sender,
    rawBody = rawBody,
    serviceId = service.id,
    serviceNameFa = service.nameFa,
    serviceNameEn = service.nameEn,
    serviceColorHex = service.accentColorHex,
    serviceKind = service.kind.name,
    serviceBadge = service.shortBadge,
    category = category.name,
    amount = amount,
    amountValueToman = amountValueToman,
    riskLevel = riskLevel.name,
    source = source.name,
    receivedAtMillis = receivedAtMillis,
    expiresAtMillis = expiresAtMillis,
    retainUntilMillis = retainUntilMillis,
    isCopied = isCopied
)
