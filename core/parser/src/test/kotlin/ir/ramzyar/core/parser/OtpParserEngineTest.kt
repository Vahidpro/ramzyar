package ir.ramzyar.core.parser

import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.model.OtpSourceType
import ir.ramzyar.core.model.ServiceInfo
import ir.ramzyar.core.model.ServiceKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OtpParserEngineTest {

    private val engine = OtpParserEngine()
    private val now = 1_700_000_000_000L

    // ================================================================
    // Iranian Bank Dynamic Password SMSs
    // ================================================================

    @Test
    fun `parses Bank Mellat dynamic password with Persian digits card date and amount`() {
        val body = """
            بانک ملت
            رمز پویا: ۵۸۳۹۲۱
            مبلغ: ۲۵۰,۰۰۰ ریال
            کارت: ۶۱۰۴-****-۱۲۳۴
            تاریخ: ۱۴۰۴/۰۱/۱۵ ۱۴:۳۰
        """.trimIndent()

        val result = engine.parseRaw("BankMellat", body, now)

        assertNotNull(result)
        assertEquals("583921", result!!.code)
        assertEquals("mellat", result.service.id)
        assertEquals(ServiceKind.BANK, result.service.kind)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
        assertEquals("250,000 ریال", result.amount)
        assertEquals(now + OtpParserEngine.DYNAMIC_PASSWORD_TTL_MILLIS, result.expiresAtMillis)
    }

    @Test
    fun `parses Bank Melli dynamic password with Arabic digits and Arabic letters`() {
        val body = "بانك ملي ايران\nرمز دوم پويا: ٦٤٨٢٩١\nمبلغ: ١٬٥٠٠٬٠٠٠ ريال\nشماره كارت: ٦٠٣٧٩٩******١٢٣٤"

        val result = engine.parseRaw("BMI", body, now)

        assertNotNull(result)
        assertEquals("648291", result!!.code)
        assertEquals("melli", result.service.id)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
        assertEquals("1,500,000 ریال", result.amount)
    }

    @Test
    fun `parses Saman Bank dynamic password with 7 digits and Toman amount`() {
        val body = "بانک سامان\nرمز دوم یکبار مصرف شما: 4928173\nمبلغ: 500,000 تومان\nکارت: 6219-****-8899"

        val result = engine.parseRaw("SamanBank", body, now)

        assertNotNull(result)
        assertEquals("4928173", result!!.code)
        assertEquals("saman", result.service.id)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
        assertEquals("500,000 تومان", result.amount)
    }

    @Test
    fun `parses Bank Pasargad multiline dynamic password with parenthesized currency`() {
        val body = """
            بانک پاسارگاد
            رمز پویا کارت 5022-****-1234
            583921
            مبلغ(ریال): 120,000
        """.trimIndent()

        val result = engine.parseRaw("Pasargad", body, now)

        assertNotNull(result)
        assertEquals("583921", result!!.code)
        assertEquals("pasargad", result.service.id)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
        assertEquals("120,000 ریال", result.amount)
    }

    @Test
    fun `parses BluBank dynamic password with RTL direction marks and prefers BluBank over Saman`() {
        val body = "\u200Fبلوبانک (بانک سامان)\nرمز پویا: \u200E748291\u200F\nمبلغ: 350,000 ریال\nخرید اینترنتی"

        val result = engine.parseRaw("+9820001020", body, now)

        assertNotNull(result)
        assertEquals("748291", result!!.code)
        assertEquals("blubank", result.service.id)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
        assertEquals("350,000 ریال", result.amount)
    }

    @Test
    fun `parses Tejarat Bank compact keyword and formats plain Toman amount with commas`() {
        val body = "بانک تجارت\nرمزپویا: 61928374\nمبلغ:50000 تومان"

        val result = engine.parseRaw("Tejarat", body, now)

        assertNotNull(result)
        assertEquals("61928374", result!!.code)
        assertEquals("tejarat", result.service.id)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
        assertEquals("50,000 تومان", result.amount)
    }

    @Test
    fun `parses Bank Saderat when OTP precedes keyword and message includes unsubscribe 11`() {
        val body = """
            بانک صادرات ایران
            583921
            رمز پویا کارت *1234
            مبلغ: 150,000 ریال
            لغو 11
        """.trimIndent()

        val result = engine.parseRaw("Saderat", body, now)

        assertNotNull(result)
        assertEquals("583921", result!!.code)
        assertEquals("saderat", result.service.id)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
        assertEquals("150,000 ریال", result.amount)
    }

    @Test
    fun `parses Bank Sepah bare ramz colon with date and time`() {
        val body = "بانک سپه\nرمز: 918273\nمبلغ: 90,000 ریال\n1404/01/15 14:30:22"

        val result = engine.parseRaw("BankSepah", body, now)

        assertNotNull(result)
        assertEquals("918273", result!!.code)
        assertEquals("sepah", result.service.id)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
        assertEquals("90,000 ریال", result.amount)
    }

    @Test
    fun `parses Keshavarzi Bank dynamic password with English IRR amount`() {
        val body = "بانک کشاورزی\nرمز یکبار مصرف: 384756\nAmount: 120,000 IRR"

        val result = engine.parseRaw("BKI", body, now)

        assertNotNull(result)
        assertEquals("384756", result!!.code)
        assertEquals("keshavarzi", result.service.id)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
        assertEquals("120,000 ریال", result.amount)
    }

    @Test
    fun `parses Resalat Bank dynamic password ignoring IBAN digits`() {
        val body = "بانک قرض الحسنه رسالت\nشبا: IR120700001000223456789001\nرمز اینترنتی شما: 472910\nمبلغ: 450,000 ریال"

        val result = engine.parseRaw("Resalat", body, now)

        assertNotNull(result)
        assertEquals("472910", result!!.code)
        assertEquals("resalat", result.service.id)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
        assertEquals("450,000 ریال", result.amount)
    }

    @Test
    fun `parses Shahr Bank phrasing barabar ast ba and ignores support phone`() {
        val body = "بانک شهر\nرمز پویا برابر است با 839201\nمبلغ: 600,000 ریال\nپشتیبانی: 02187611"

        val result = engine.parseRaw("ShahrBank", body, now)

        assertNotNull(result)
        assertEquals("839201", result!!.code)
        assertEquals("shahr", result.service.id)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
        assertEquals("600,000 ریال", result.amount)
    }

    @Test
    fun `parses Ayandeh Bank ramz kart without masking password digits`() {
        val body = "بانک آینده\nرمز کارت: 192837\nکارت 6362-****-4321\nمبلغ: 2,500,000 ریال"

        val result = engine.parseRaw("Ayandeh", body, now)

        assertNotNull(result)
        assertEquals("192837", result!!.code)
        assertEquals("ayandeh", result.service.id)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
        assertEquals("2,500,000 ریال", result.amount)
    }

    @Test
    fun `resolves bank via card BIN fallback when sender is numeric and bank name omitted`() {
        val body = "رمز پویا: 604921\nکارت 610433****4455\nمبلغ: 75,000 ریال"

        val result = engine.parseRaw("+9830001122", body, now)

        assertNotNull(result)
        assertEquals("604921", result!!.code)
        assertEquals("mellat", result.service.id)
        assertEquals(OtpCategory.DYNAMIC_PASSWORD, result.category)
    }

    // ================================================================
    // Iranian Platforms
    // ================================================================

    @Test
    fun `parses Digikala verification OTP`() {
        val body = "دیجی‌کالا\nکد تایید شما: ۴۸۲۹۱\nاین کد تا ۲ دقیقه معتبر است."

        val result = engine.parseRaw("Digikala", body, now)

        assertNotNull(result)
        assertEquals("48291", result!!.code)
        assertEquals("digikala", result.service.id)
        assertEquals(ServiceKind.PLATFORM, result.service.kind)
        assertEquals(OtpCategory.VERIFICATION, result.category)
        assertNull(result.amount)
        assertEquals(now + OtpParserEngine.DEFAULT_OTP_TTL_MILLIS, result.expiresAtMillis)
    }

    @Test
    fun `parses Snapp login OTP`() {
        val body = "کد ورود شما به اسنپ: ۵۹۲۰۴\nلغو11"

        val result = engine.parseRaw("Snapp!", body, now)

        assertNotNull(result)
        assertEquals("59204", result!!.code)
        assertEquals("snapp", result.service.id)
        assertEquals(OtpCategory.LOGIN_CODE, result.category)
    }

    @Test
    fun `prefers SnappFood over Snapp when body mentions SnappFood`() {
        val body = "اسنپ‌فود\nکد ورود: 77412"

        val result = engine.parseRaw("+982000999", body, now)

        assertNotNull(result)
        assertEquals("77412", result!!.code)
        assertEquals("snappfood", result.service.id)
        assertEquals(OtpCategory.LOGIN_CODE, result.category)
    }

    @Test
    fun `parses Divar verification OTP when code precedes keyword`() {
        val body = "482910 کد تأیید شما در دیوار است. آن را در اختیار دیگران قرار ندهید."

        val result = engine.parseRaw("Divar", body, now)

        assertNotNull(result)
        assertEquals("482910", result!!.code)
        assertEquals("divar", result.service.id)
        assertEquals(OtpCategory.VERIFICATION, result.category)
    }

    @Test
    fun `parses Bale login OTP`() {
        val body = "کد ورود به پیام‌رسان بله: 83921"

        val result = engine.parseRaw("Bale", body, now)

        assertNotNull(result)
        assertEquals("83921", result!!.code)
        assertEquals("bale", result.service.id)
        assertEquals(OtpCategory.LOGIN_CODE, result.category)
    }

    @Test
    fun `parses Rubika activation OTP`() {
        val body = "کد فعال سازی روبیکا: 492017"

        val result = engine.parseRaw("Rubika", body, now)

        assertNotNull(result)
        assertEquals("492017", result!!.code)
        assertEquals("rubika", result.service.id)
        assertEquals(OtpCategory.VERIFICATION, result.category)
    }

    @Test
    fun `parses Nobitex security OTP`() {
        val body = "نوبیتکس\nکد امنیتی ورود به حساب کاربری: 738291"

        val result = engine.parseRaw("Nobitex", body, now)

        assertNotNull(result)
        assertEquals("738291", result!!.code)
        assertEquals("nobitex", result.service.id)
        assertEquals(OtpCategory.VERIFICATION, result.category)
    }

    // ================================================================
    // International Platforms & Prefixed / WebOTP Formats
    // ================================================================

    @Test
    fun `parses Google G-prefixed code and strips prefix`() {
        val body = "G-482910 is your Google verification code."

        val result = engine.parseRaw("Google", body, now)

        assertNotNull(result)
        assertEquals("482910", result!!.code)
        assertEquals("google", result.service.id)
        assertEquals(OtpCategory.VERIFICATION, result.category)
    }

    @Test
    fun `parses Telegram login code`() {
        val body = "Telegram code: 59182\nYou can also tap on this link to log in: https://t.me/login/59182"

        val result = engine.parseRaw("Telegram", body, now)

        assertNotNull(result)
        assertEquals("59182", result!!.code)
        assertEquals("telegram", result.service.id)
        assertEquals(OtpCategory.LOGIN_CODE, result.category)
    }

    @Test
    fun `parses GitHub authentication code`() {
        val body = "Your GitHub authentication code is 849201. Do not share it with anyone."

        val result = engine.parseRaw("GitHub", body, now)

        assertNotNull(result)
        assertEquals("849201", result!!.code)
        assertEquals("github", result.service.id)
        assertEquals(OtpCategory.VERIFICATION, result.category)
    }

    @Test
    fun `parses WhatsApp hyphenated 6-digit code`() {
        val body = "Your WhatsApp code: 123-456\nDon't share this code with others"

        val result = engine.parseRaw("WhatsApp", body, now)

        assertNotNull(result)
        assertEquals("123456", result!!.code)
        assertEquals("whatsapp", result.service.id)
    }

    @Test
    fun `parses WebOTP standard format`() {
        val body = "کد ورود شما: 654321\n@site.com #654321"

        val result = engine.parseRaw("WebApp", body, now, OtpSourceType.SMS)

        assertNotNull(result)
        assertEquals("654321", result!!.code)
        assertEquals(OtpCategory.LOGIN_CODE, result.category)
        assertEquals(OtpSourceType.SMS, result.source)
    }

    @Test
    fun `parses WA-prefixed code and strips prefix`() {
        val body = "Your verification code is WA-948271"

        val result = engine.parseRaw("WhatsApp", body, now)

        assertNotNull(result)
        assertEquals("948271", result!!.code)
        assertEquals("whatsapp", result.service.id)
        assertEquals(OtpCategory.VERIFICATION, result.category)
    }

    // ================================================================
    // False Positives (Must Return Null)
    // ================================================================

    @Test
    fun `rejects bank debit receipt without OTP keyword`() {
        val body = """
            بانک ملت
            برداشت از حساب 123456
            مبلغ: 500,000 ریال
            مانده: 12,500,000 ریال
            1404/01/15 14:30
        """.trimIndent()

        assertNull(engine.parseRaw("BankMellat", body, now))
    }

    @Test
    fun `rejects bank credit receipt without OTP keyword`() {
        val body = "بانک ملی\nواریز به حساب 987654\nمبلغ: 2,000,000 ریال\nموجودی: 25,000,000 ریال"

        assertNull(engine.parseRaw("BMI", body, now))
    }

    @Test
    fun `rejects promotional SMS with discount code and cancel 11`() {
        val body = "۵۰٪ تخفیف ویژه! کد تخفیف: 40500 تا پایان هفته. لغو 11"

        assertNull(engine.parseRaw("Promo", body, now))
    }

    @Test
    fun `rejects postal tracking code SMS`() {
        val body = "مرسوله پستی شما ارسال شد. کد رهگیری مرسوله: 12345678"

        assertNull(engine.parseRaw("Post", body, now))
    }

    @Test
    fun `rejects normal chat message containing phone number and date`() {
        val body = "سلام، قرارمون ۱۴۰۴/۰۲/۱۰ ساعت ۱۶:۳۰ هست. شماره من ۰۹۱۲۳۴۵۶۷۸۹"

        assertNull(engine.parseRaw("+989121112233", body, now))
    }

    @Test
    fun `rejects plain invoice message with 6 digits and no OTP keyword`() {
        val body = "سفارش شما با شماره فاکتور 482910 ثبت شد."

        assertNull(engine.parseRaw("Shop", body, now))
    }

    // ================================================================
    // Utility Unit Tests
    // ================================================================

    @Test
    fun `DigitNormalizer converts Persian and Arabic digits letters and strips bidi marks`() {
        val input = "\u200Fكارت ملي\u200E: ۰۱۲۳۴۵۶۷۸۹ - ٠١٢٣٤٥٦٧٨٩ - تأیید - ة"
        val normalized = DigitNormalizer.normalize(input)

        assertEquals("کارت ملی: 0123456789 - 0123456789 - تایید - ه", normalized)
        assertEquals("01234567890123456789", DigitNormalizer.digitsOnly(input))
    }

    @Test
    fun `AmountExtractor extracts transaction amount but ignores balance lines`() {
        assertEquals("250,000 ریال", AmountExtractor.extract("مبلغ: 250,000 ریال"))
        assertEquals("50,000 تومان", AmountExtractor.extract("مبلغ:50000 تومان"))
        assertEquals("120,000 ریال", AmountExtractor.extract("Amount: 120,000 IRR"))
        assertNull(AmountExtractor.extract("مانده: 10,000,000 ریال"))
        assertNull(AmountExtractor.extract("موجودی: 5,000,000 تومان"))
    }

    @Test
    fun `ServiceCatalog contains rich bank and platform registry and falls back to Generic`() {
        assertTrue(ServiceCatalog.allServices.count { it.kind == ServiceKind.BANK } >= 25)
        assertTrue(ServiceCatalog.allServices.count { it.kind == ServiceKind.PLATFORM } >= 35)
        assertEquals(ServiceInfo.Generic, ServiceCatalog.findById("unknown_service"))
        assertEquals("mellat", ServiceCatalog.findById("mellat").id)
        assertFalse(FalsePositiveFilter.isLikelyNonOtp("کد تایید شما: 123456\nلغو 11"))
    }
}
