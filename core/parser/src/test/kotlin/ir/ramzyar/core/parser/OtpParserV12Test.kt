package ir.ramzyar.core.parser

import ir.ramzyar.core.model.CustomOtpRule
import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.model.OtpRiskLevel
import ir.ramzyar.core.model.ServiceKind
import ir.ramzyar.core.parser.rules.UserCustomRuleAdapter
import ir.ramzyar.core.parser.rules.toCustomServiceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OtpParserV12Test {

    private val engine = OtpParserEngine()
    private val now = 1_700_000_000_000L

    // ================================================================
    // AmountExtractor.extractAmountInToman
    // ================================================================

    @Test
    fun `extractAmountInToman divides Rial variants by 10`() {
        assertEquals(5_000_000L, AmountExtractor.extractAmountInToman("مبلغ: 50,000,000 ریال"))
        assertEquals(5_000_000L, AmountExtractor.extractAmountInToman("مبلغ: 50,000,000 ريال"))
        assertEquals(120_000L, AmountExtractor.extractAmountInToman("Amount: 1,200,000 IRR"))
        assertEquals(250_000L, AmountExtractor.extractAmountInToman("2,500,000 Rial"))
        assertEquals(5_000_000L, AmountExtractor.extractAmountInToman("مبلغ: ۵۰٬۰۰۰٬۰۰۰ ریال"))
    }

    @Test
    fun `extractAmountInToman returns Toman variants directly 1 to 1`() {
        assertEquals(2_500_000L, AmountExtractor.extractAmountInToman("مبلغ: 2,500,000 تومان"))
        assertEquals(750_000L, AmountExtractor.extractAmountInToman("مبلغ: 750,000 تومن"))
        assertEquals(1_200_000L, AmountExtractor.extractAmountInToman("Amount: 1,200,000 IRT"))
        assertEquals(3_000_000L, AmountExtractor.extractAmountInToman("3,000,000 Toman"))
    }

    @Test
    fun `extractAmountInToman ignores balance lines and handles overflow safely`() {
        assertNull(AmountExtractor.extractAmountInToman("مانده: 100,000,000 ریال"))
        assertNull(AmountExtractor.extractAmountInToman("موجودی: 15,000,000 تومان"))
        assertEquals(
            2_000_000L,
            AmountExtractor.extractAmountInToman("مانده: 900,000,000 ریال\nمبلغ: 20,000,000 ریال")
        )
        // >15 digits should safely return null without throwing
        assertNull(AmountExtractor.extractAmountInToman("مبلغ: 9999999999999999999999999 ریال"))
        assertNull(AmountExtractor.extractAmountInToman("مبلغ: 0000 ریال"))
    }

    // ================================================================
    // TransactionRiskAnalyzer
    // ================================================================

    @Test
    fun `TransactionRiskAnalyzer flags Persian and English transfer keywords as TRANSFER`() {
        val transferSamples = listOf(
            "بانک ملت\nرمز پویا: 583921\nکارت به کارت\nمبلغ: 10,000,000 ریال",
            "بانک سامان\nرمز پویا: 583921\nکارت‌به‌کارت\nمبلغ: 1,000,000 تومان",
            "بانک ملی\nرمز پویا: 583921\nانتقال وجه پایا\nمبلغ: 20,000,000 ریال",
            "بانک تجارت\nرمز پویا: 583921\nحواله ساتنا\nمبلغ: 30,000,000 ریال",
            "بانک پاسارگاد\nرمز پویا: 583921\nانتقال پل\nمبلغ: 5,000,000 ریال",
            "بانک صادرات\nرمز پویا: 583921\nواریز به کارت مقصد\nمبلغ: 10,000,000 ریال",
            "بانک رسالت\nرمز پویا: 583921\nواریز به حساب شبا\nمبلغ: 10,000,000 ریال",
            "Bank OTP: 583921 for card to card transaction",
            "Dynamic password: 583921 for money transfer",
            "Dynamic password: 583921 for wire transfer"
        )

        for (sample in transferSamples) {
            val risk = TransactionRiskAnalyzer.analyze(
                normalizedBody = sample,
                category = OtpCategory.DYNAMIC_PASSWORD,
                amountValueToman = 1_000_000L,
                highAmountThresholdToman = 5_000_000L
            )
            assertEquals("Expected TRANSFER for: $sample", OtpRiskLevel.TRANSFER, risk)
        }
    }

    @Test
    fun `TransactionRiskAnalyzer keeps online purchase and bill payment below threshold NORMAL`() {
        val purchaseBody = "بانک ملت\nرمز پویا: 583921\nخرید اینترنتی از اپلیکیشن فروشگاه\nمبلغ: 3,500,000 ریال"
        val billBody = "بانک سامان\nرمز پویا: 583921\nپرداخت قبض برق\nمبلغ: 1,200,000 ریال"

        assertEquals(
            OtpRiskLevel.NORMAL,
            TransactionRiskAnalyzer.analyze(purchaseBody, OtpCategory.DYNAMIC_PASSWORD, 350_000L, 5_000_000L)
        )
        assertEquals(
            OtpRiskLevel.NORMAL,
            TransactionRiskAnalyzer.analyze(billBody, OtpCategory.DYNAMIC_PASSWORD, 120_000L, 5_000_000L)
        )
    }

    @Test
    fun `TransactionRiskAnalyzer flags HIGH_AMOUNT when purchase meets or exceeds threshold`() {
        val body = "بانک ملت\nرمز پویا: 583921\nخرید اینترنتی\nمبلغ: 50,000,000 ریال"

        val risk = TransactionRiskAnalyzer.analyze(
            normalizedBody = body,
            category = OtpCategory.DYNAMIC_PASSWORD,
            amountValueToman = 5_000_000L,
            highAmountThresholdToman = 5_000_000L
        )
        assertEquals(OtpRiskLevel.HIGH_AMOUNT, risk)
    }

    @Test
    fun `TransactionRiskAnalyzer flags TRANSFER_AND_HIGH_AMOUNT when both apply`() {
        val body = "بانک ملت\nرمز پویا: 583921\nانتقال وجه کارت به کارت\nمبلغ: 80,000,000 ریال"

        val risk = TransactionRiskAnalyzer.analyze(
            normalizedBody = body,
            category = OtpCategory.DYNAMIC_PASSWORD,
            amountValueToman = 8_000_000L,
            highAmountThresholdToman = 5_000_000L
        )
        assertEquals(OtpRiskLevel.TRANSFER_AND_HIGH_AMOUNT, risk)
    }

    @Test
    fun `TransactionRiskAnalyzer disables high amount warning when threshold is zero`() {
        val purchaseBody = "بانک ملت\nرمز پویا: 583921\nخرید اینترنتی\nمبلغ: 200,000,000 ریال"
        val transferBody = "بانک ملت\nرمز پویا: 583921\nکارت به کارت\nمبلغ: 200,000,000 ریال"

        assertEquals(
            OtpRiskLevel.NORMAL,
            TransactionRiskAnalyzer.analyze(purchaseBody, OtpCategory.DYNAMIC_PASSWORD, 20_000_000L, 0L)
        )
        assertEquals(
            OtpRiskLevel.TRANSFER,
            TransactionRiskAnalyzer.analyze(transferBody, OtpCategory.DYNAMIC_PASSWORD, 20_000_000L, 0L)
        )
    }

    @Test
    fun `TransactionRiskAnalyzer keeps non-financial login and verification OTPs NORMAL`() {
        assertEquals(
            OtpRiskLevel.NORMAL,
            TransactionRiskAnalyzer.analyze(
                normalizedBody = "دیجی‌کالا\nکد تایید شما: 48291\nانتقال به صفحه ورود",
                category = OtpCategory.VERIFICATION,
                amountValueToman = null,
                highAmountThresholdToman = 5_000_000L
            )
        )
        assertEquals(
            OtpRiskLevel.NORMAL,
            TransactionRiskAnalyzer.analyze(
                normalizedBody = "G-482910 is your Google verification code for fund transfer alerts.",
                category = OtpCategory.LOGIN_CODE,
                amountValueToman = null,
                highAmountThresholdToman = 5_000_000L
            )
        )
    }

    // ================================================================
    // UserCustomRuleAdapter
    // ================================================================

    @Test
    fun `UserCustomRuleAdapter simple mode matches keyword and digit length`() {
        val rule = CustomOtpRule(
            id = 7L,
            name = "سازمان من",
            senderPattern = "MyOrg",
            keywordBefore = "توکن ورود",
            minDigits = 5,
            maxDigits = 6,
            isRegexMode = false,
            isEnabled = true
        )
        val adapter = UserCustomRuleAdapter(rule)

        assertEquals(120, adapter.priority)
        assertEquals("custom:سازمان من", adapter.name)

        val match = adapter.parse(
            normalizedBody = "سلام\nتوکن ورود شما: 749201\nمدت اعتبار 2 دقیقه",
            normalizedSender = "MyOrg-SMS",
            originalBody = "سلام\nتوکن ورود شما: ۷۴۹۲۰۱\nمدت اعتبار ۲ دقیقه"
        )
        assertNotNull(match)
        assertEquals("749201", match!!.code)
        assertEquals(OtpCategory.VERIFICATION, match.category)
        assertEquals(98, match.confidence)
    }

    @Test
    fun `UserCustomRuleAdapter regex mode extracts capture group 1 and normalizes Persian digits`() {
        val rule = CustomOtpRule(
            id = 2L,
            name = "University Portal",
            senderPattern = "UniPortal",
            regexPattern = """TOKEN\[([0-9۰-۹]{4,8})]""",
            isRegexMode = true,
            isEnabled = true
        )
        val adapter = UserCustomRuleAdapter(rule)

        val match = adapter.parse(
            normalizedBody = "UniPortal: TOKEN[۸۳۹۲۰] expires soon",
            normalizedSender = "+982000555",
            originalBody = "UniPortal: TOKEN[۸۳۹۲۰] expires soon"
        )
        assertNotNull(match)
        assertEquals("83920", match!!.code)
        assertEquals(OtpCategory.VERIFICATION, match.category)
        assertEquals(98, match.confidence)
    }

    @Test
    fun `UserCustomRuleAdapter regex mode falls back to full match when no capture group exists`() {
        val rule = CustomOtpRule(
            id = 6L,
            name = "Direct Match",
            regexPattern = """\d{6}""",
            isRegexMode = true,
            isEnabled = true
        )
        val adapter = UserCustomRuleAdapter(rule)

        val match = adapter.parse(
            normalizedBody = "Code is 492817 now",
            normalizedSender = "DirectSender",
            originalBody = "Code is 492817 now"
        )
        assertNotNull(match)
        assertEquals("492817", match!!.code)
    }

    @Test
    fun `UserCustomRuleAdapter regex mode safely ignores malformed regex without throwing`() {
        val rule = CustomOtpRule(
            id = 3L,
            name = "Broken Regex",
            regexPattern = """(?P<invalid[unclosed""",
            isRegexMode = true,
            isEnabled = true
        )
        val adapter = UserCustomRuleAdapter(rule)

        val match = adapter.parse(
            normalizedBody = "کد شما: 123456",
            normalizedSender = "AnySender",
            originalBody = "کد شما: 123456"
        )
        assertNull(match)
    }

    @Test
    fun `UserCustomRuleAdapter skips disabled rules and non-matching senders`() {
        val disabledRule = CustomOtpRule(
            id = 4L,
            name = "Disabled",
            keywordBefore = "توکن",
            isEnabled = false
        )
        assertNull(
            UserCustomRuleAdapter(disabledRule).parse("توکن: 123456", "Sender", "توکن: 123456")
        )

        val senderFilteredRule = CustomOtpRule(
            id = 5L,
            name = "Specific Sender",
            senderPattern = "AcmeCorp",
            keywordBefore = "توکن",
            isEnabled = true
        )
        assertNull(
            UserCustomRuleAdapter(senderFilteredRule).parse("توکن: 123456", "OtherSender", "توکن: 123456")
        )
    }

    @Test
    fun `CustomOtpRule toCustomServiceInfo produces PLATFORM service with brand accent`() {
        val rule = CustomOtpRule(id = 11L, name = "پورتال شرکت")
        val info = rule.toCustomServiceInfo()

        assertEquals("پورتال شرکت", info.nameFa)
        assertEquals("پورتال شرکت", info.nameEn)
        assertEquals(ServiceKind.PLATFORM, info.kind)
        assertEquals(0xFF0E7C66L, info.accentColorHex)
    }

    // ================================================================
    // OtpParserEngine v1.2 Integration
    // ================================================================

    @Test
    fun `engine rejects messages from ignoredSenders using exact and case-insensitive substring match`() {
        val body = "دیجی‌کالا\nکد تایید شما: 48291"

        assertNull(
            engine.parseRaw(
                sender = "Digikala",
                body = body,
                receivedAtMillis = now,
                ignoredSenders = setOf("digikala")
            )
        )
        assertNull(
            engine.parseRaw(
                sender = "+9830001122",
                body = "بانک ملت\nرمز پویا: 583921\nمبلغ: 250,000 ریال",
                receivedAtMillis = now,
                ignoredSenders = setOf("30001122")
            )
        )
        // Blank ignored entries must not block everything
        assertNotNull(
            engine.parseRaw(
                sender = "Digikala",
                body = body,
                receivedAtMillis = now,
                ignoredSenders = setOf("", "   ", "unrelated_sender")
            )
        )
    }

    @Test
    fun `engine evaluates custom rules before built-in rules and bypasses false positive filter`() {
        // Contains "تخفیف" and "لغو 11" which FalsePositiveFilter rejects when no standard OTP keyword exists
        val body = "پیشنهاد ویژه تخفیف شرکت آریا\nشناسه ورود: 918273\nلغو 11"
        val customRule = CustomOtpRule(
            id = 9L,
            name = "آریا سیستم",
            senderPattern = "AriaSys",
            keywordBefore = "شناسه ورود",
            minDigits = 6,
            maxDigits = 6,
            isEnabled = true
        )

        // Without custom rule, rejected as non-OTP
        assertNull(engine.parseRaw("AriaSys", body, now))

        // With custom rule, parsed and assigned custom ServiceInfo
        val result = engine.parseRaw(
            sender = "AriaSys",
            body = body,
            receivedAtMillis = now,
            customRules = listOf(customRule)
        )
        assertNotNull(result)
        assertEquals("918273", result!!.code)
        assertEquals("آریا سیستم", result.service.nameFa)
        assertEquals("آریا سیستم", result.service.nameEn)
        assertEquals(ServiceKind.PLATFORM, result.service.kind)
        assertEquals(0xFF0E7C66L, result.service.accentColorHex)
    }

    @Test
    fun `engine populates amountValueToman and riskLevel for high-amount transfer dynamic password`() {
        val body = """
            بانک ملت
            رمز پویا: ۵۸۳۹۲۱
            انتقال وجه کارت به کارت
            مبلغ: ۶۰,۰۰۰,۰۰۰ ریال
            کارت: ۶۱۰۴-****-۱۲۳۴
        """.trimIndent()

        val result = engine.parseRaw(
            sender = "BankMellat",
            body = body,
            receivedAtMillis = now,
            highAmountThresholdToman = 5_000_000L
        )

        assertNotNull(result)
        assertEquals("583921", result!!.code)
        assertEquals("60,000,000 ریال", result.amount)
        assertEquals(6_000_000L, result.amountValueToman)
        assertEquals(OtpRiskLevel.TRANSFER_AND_HIGH_AMOUNT, result.riskLevel)
    }

    @Test
    fun `engine populates NORMAL risk for regular Digikala login and low-amount bank purchase`() {
        val digikala = engine.parseRaw("Digikala", "دیجی‌کالا\nکد تایید شما: ۴۸۲۹۱", now)
        assertNotNull(digikala)
        assertNull(digikala!!.amountValueToman)
        assertEquals(OtpRiskLevel.NORMAL, digikala.riskLevel)

        val purchase = engine.parseRaw(
            sender = "BankMellat",
            body = "بانک ملت\nرمز پویا: 583921\nخرید اینترنتی\nمبلغ: 2,500,000 ریال",
            receivedAtMillis = now,
            highAmountThresholdToman = 5_000_000L
        )
        assertNotNull(purchase)
        assertEquals(250_000L, purchase!!.amountValueToman)
        assertEquals(OtpRiskLevel.NORMAL, purchase.riskLevel)
    }

    @Test
    fun `engine extracts card-to-card transfer OTP immediately following kart be kart colon`() {
        val result = engine.parseRaw(
            sender = "BankMellat",
            body = "بانک ملت\nرمز پویا جهت انتقال وجه کارت به کارت: ۶۱۹۴۸۲\nمبلغ: ۸۵,۰۰۰,۰۰۰ ریال\nمدت اعتبار: ۲ دقیقه",
            receivedAtMillis = now,
            highAmountThresholdToman = 5_000_000L
        )

        assertNotNull(result)
        assertEquals("619482", result!!.code)
        assertEquals(8_500_000L, result.amountValueToman)
        assertEquals(OtpRiskLevel.TRANSFER_AND_HIGH_AMOUNT, result.riskLevel)
    }
}
