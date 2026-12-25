package ir.ramzyar.core.data.sms

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.Telephony
import androidx.core.content.ContextCompat
import ir.ramzyar.core.model.OtpMessage
import ir.ramzyar.core.model.OtpSourceType
import ir.ramzyar.core.parser.OtpParserEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SmsInboxScanner(
    private val context: Context,
    private val parserEngine: OtpParserEngine
) {

    suspend fun scanRecentSms(lookbackMinutes: Int = DEFAULT_LOOKBACK_MINUTES): List<OtpMessage> =
        withContext(Dispatchers.IO) {
            val hasReadSmsPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_SMS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasReadSmsPermission) {
                return@withContext emptyList()
            }

            val safeLookbackMinutes = lookbackMinutes.coerceAtLeast(1)
            val cutoffMillis = System.currentTimeMillis() - safeLookbackMinutes * 60_000L

            val projection = arrayOf(
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE
            )
            val selection = "${Telephony.Sms.DATE} >= ?"
            val selectionArgs = arrayOf(cutoffMillis.toString())
            val sortOrder = "${Telephony.Sms.DATE} DESC"

            runCatching {
                val results = mutableListOf<OtpMessage>()
                val seenKeys = HashSet<Pair<String, String>>()

                context.contentResolver.query(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder
                )?.use { cursor ->
                    val addressColumn = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                    val bodyColumn = cursor.getColumnIndex(Telephony.Sms.BODY)
                    val dateColumn = cursor.getColumnIndex(Telephony.Sms.DATE)
                    if (addressColumn < 0 || bodyColumn < 0 || dateColumn < 0) {
                        return@use
                    }

                    var scannedRows = 0
                    while (cursor.moveToNext() && scannedRows < MAX_SCAN_ROWS) {
                        scannedRows++
                        val sender = cursor.getString(addressColumn).orEmpty()
                        val body = cursor.getString(bodyColumn).orEmpty()
                        if (body.isBlank()) continue
                        val receivedAtMillis = cursor.getLong(dateColumn)

                        val parsed = parserEngine.parseRaw(
                            sender,
                            body,
                            receivedAtMillis,
                            OtpSourceType.INBOX_SCAN
                        )
                        if (parsed != null && seenKeys.add(parsed.code to parsed.sender)) {
                            results.add(parsed)
                        }
                    }
                }

                results
            }.getOrDefault(emptyList())
        }

    companion object {
        const val DEFAULT_LOOKBACK_MINUTES: Int = 10
        const val MAX_SCAN_ROWS: Int = 25
    }
}
