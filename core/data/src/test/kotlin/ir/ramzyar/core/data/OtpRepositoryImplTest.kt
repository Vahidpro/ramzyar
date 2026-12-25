package ir.ramzyar.core.data

import ir.ramzyar.core.data.local.OtpDao
import ir.ramzyar.core.data.local.OtpEntity
import ir.ramzyar.core.data.repository.OtpRepositoryImpl
import ir.ramzyar.core.model.HistoryTtl
import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.model.OtpMessage
import ir.ramzyar.core.model.OtpSourceType
import ir.ramzyar.core.model.ServiceInfo
import ir.ramzyar.core.model.ServiceKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpRepositoryImplTest {

    @Test
    fun `saveOtp with TTL OFF returns 0 and does not insert`() = runTest {
        val fakeDao = FakeOtpDao()
        val now = 1_000_000L
        val repository = OtpRepositoryImpl(fakeDao, clock = { now })

        val id = repository.saveOtp(sampleOtp(receivedAtMillis = now), HistoryTtl.OFF)

        assertEquals(0L, id)
        assertTrue(fakeDao.snapshot().isEmpty())
    }

    @Test
    fun `saveOtp deduplicates same code and sender within 15 seconds`() = runTest {
        val fakeDao = FakeOtpDao()
        var currentTime = 1_000_000L
        val repository = OtpRepositoryImpl(fakeDao, clock = { currentTime })

        val firstId = repository.saveOtp(
            sampleOtp(code = "482915", sender = "BankMelli", receivedAtMillis = currentTime),
            HistoryTtl.ONE_HOUR
        )

        currentTime += 10_000L
        val duplicateId = repository.saveOtp(
            sampleOtp(code = "482915", sender = "BankMelli", receivedAtMillis = currentTime),
            HistoryTtl.ONE_HOUR
        )

        assertEquals(firstId, duplicateId)
        assertEquals(1, fakeDao.snapshot().size)

        currentTime += 20_000L
        val afterWindowId = repository.saveOtp(
            sampleOtp(code = "482915", sender = "BankMelli", receivedAtMillis = currentTime),
            HistoryTtl.ONE_HOUR
        )

        assertTrue(afterWindowId > firstId)
        assertEquals(2, fakeDao.snapshot().size)
    }

    @Test
    fun `markCopied updates item and reflects in observeRecentOtps`() = runTest {
        val fakeDao = FakeOtpDao()
        val now = 1_000_000L
        val repository = OtpRepositoryImpl(fakeDao, clock = { now })

        val id = repository.saveOtp(
            sampleOtp(code = "739201", sender = "Snapp", receivedAtMillis = now),
            HistoryTtl.FIFTEEN_MINUTES
        )

        val beforeCopy = repository.observeRecentOtps().first()
        assertEquals(1, beforeCopy.size)
        assertFalse(beforeCopy.first().isCopied)

        repository.markCopied(id)

        val afterCopy = repository.observeRecentOtps().first()
        assertEquals(1, afterCopy.size)
        assertTrue(afterCopy.first().isCopied)
    }

    @Test
    fun `purgeExpired removes only expired entries`() = runTest {
        val fakeDao = FakeOtpDao()
        var currentTime = 1_000_000L
        val repository = OtpRepositoryImpl(fakeDao, clock = { currentTime })

        repository.saveOtp(
            sampleOtp(code = "111111", sender = "BankA", receivedAtMillis = currentTime),
            HistoryTtl.FIFTEEN_MINUTES
        )
        repository.saveOtp(
            sampleOtp(code = "222222", sender = "BankB", receivedAtMillis = currentTime),
            HistoryTtl.ONE_HOUR
        )

        currentTime += HistoryTtl.FIFTEEN_MINUTES.durationMillis
        repository.purgeExpired(currentTime)

        val remaining = repository.observeRecentOtps().first()
        assertEquals(1, remaining.size)
        assertEquals("222222", remaining.first().code)
    }

    @Test
    fun `saveOtp purges expired entries automatically before inserting`() = runTest {
        val fakeDao = FakeOtpDao()
        var currentTime = 1_000_000L
        val repository = OtpRepositoryImpl(fakeDao, clock = { currentTime })

        repository.saveOtp(
            sampleOtp(code = "123456", sender = "OldSender", receivedAtMillis = currentTime),
            HistoryTtl.FIFTEEN_MINUTES
        )

        currentTime += HistoryTtl.FIFTEEN_MINUTES.durationMillis + 1_000L
        repository.saveOtp(
            sampleOtp(code = "654321", sender = "NewSender", receivedAtMillis = currentTime),
            HistoryTtl.ONE_HOUR
        )

        val stored = fakeDao.snapshot()
        assertEquals(1, stored.size)
        assertEquals("654321", stored.first().code)
    }

    private fun sampleOtp(
        code: String = "583920",
        sender: String = "Mellat",
        receivedAtMillis: Long = 1_000_000L
    ): OtpMessage = OtpMessage(
        code = code,
        sender = sender,
        rawBody = "رمز پویا: $code",
        service = ServiceInfo(
            id = "mellat",
            nameFa = "بانک ملت",
            nameEn = "Bank Mellat",
            accentColorHex = 0xFFB71C1C,
            kind = ServiceKind.BANK,
            shortBadge = "MLT"
        ),
        category = OtpCategory.DYNAMIC_PASSWORD,
        amount = "250,000 ریال",
        source = OtpSourceType.SMS,
        receivedAtMillis = receivedAtMillis,
        expiresAtMillis = receivedAtMillis + 120_000L,
        isCopied = false
    )

    private class FakeOtpDao : OtpDao {
        private var nextId = 1L
        private val items = MutableStateFlow<List<OtpEntity>>(emptyList())

        fun snapshot(): List<OtpEntity> = items.value

        override fun observeActive(nowMillis: Long): Flow<List<OtpEntity>> =
            items.map { list ->
                list.filter { it.retainUntilMillis > nowMillis }
                    .sortedByDescending { it.receivedAtMillis }
            }

        override suspend fun insert(entity: OtpEntity): Long {
            val assignedId = if (entity.id == 0L) nextId++ else entity.id
            val stored = entity.copy(id = assignedId)
            items.value = items.value.filterNot { it.id == assignedId } + stored
            return assignedId
        }

        override suspend fun findRecentDuplicate(
            code: String,
            sender: String,
            sinceMillis: Long
        ): OtpEntity? = items.value
            .filter {
                it.code == code &&
                    it.sender == sender &&
                    it.receivedAtMillis >= sinceMillis
            }
            .maxByOrNull { it.receivedAtMillis }

        override suspend fun markCopied(id: Long) {
            items.value = items.value.map { entity ->
                if (entity.id == id) entity.copy(isCopied = true) else entity
            }
        }

        override suspend fun deleteById(id: Long) {
            items.value = items.value.filterNot { it.id == id }
        }

        override suspend fun clearAll() {
            items.value = emptyList()
        }

        override suspend fun purgeExpired(nowMillis: Long) {
            items.value = items.value.filter { it.retainUntilMillis > nowMillis }
        }
    }
}
