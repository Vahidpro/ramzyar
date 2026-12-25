package ir.ramzyar.core.parser

import ir.ramzyar.core.model.ServiceInfo
import ir.ramzyar.core.model.ServiceKind

object ServiceCatalog {

    private data class ServiceEntry(
        val info: ServiceInfo,
        val senderPatterns: List<String>,
        val bodyKeywords: List<String>,
        val exactSenderMatches: List<String> = emptyList(),
        val wordBoundaryKeywords: List<String> = emptyList(),
        val cardBins: List<String> = emptyList(),
        val specificityBoost: Int = 0
    )

    private val entries: List<ServiceEntry> = listOf(
        // ============================================================
        // Iranian Banks & Neobanks (26)
        // ============================================================
        ServiceEntry(
            info = ServiceInfo(
                id = "mellat",
                nameFa = "بانک ملت",
                nameEn = "Mellat Bank",
                accentColorHex = 0xFFB71C1C,
                kind = ServiceKind.BANK,
                shortBadge = "MLT"
            ),
            senderPatterns = listOf("bankmellat", "mellat", "b.mellat", "behpardakht"),
            bodyKeywords = listOf("بانک ملت", "ملت بانک", "مگابانک", "bank mellat", "mellat bank"),
            cardBins = listOf("610433", "991975")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "melli",
                nameFa = "بانک ملی",
                nameEn = "Bank Melli",
                accentColorHex = 0xFF1A237E,
                kind = ServiceKind.BANK,
                shortBadge = "BMI"
            ),
            senderPatterns = listOf("bankmelli", "b.melli", "melli", "bank melli", "sadad"),
            exactSenderMatches = listOf("bmi"),
            bodyKeywords = listOf("بانک ملی", "ملی ایران", "سامانه بام", "همراه بام", "bank melli", "melli iran"),
            wordBoundaryKeywords = listOf("بام", "bmi"),
            cardBins = listOf("603799")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "blubank",
                nameFa = "بلوبانک",
                nameEn = "Blu Bank",
                accentColorHex = 0xFF2196F3,
                kind = ServiceKind.BANK,
                shortBadge = "BLU"
            ),
            senderPatterns = listOf("blubank", "blu bank", "blujunior"),
            exactSenderMatches = listOf("blu"),
            bodyKeywords = listOf("بلوبانک", "بلو بانک", "blubank", "blu bank"),
            wordBoundaryKeywords = listOf("بلو"),
            cardBins = listOf("62198619", "62198618"),
            specificityBoost = 25
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "saman",
                nameFa = "بانک سامان",
                nameEn = "Saman Bank",
                accentColorHex = 0xFF0077C8,
                kind = ServiceKind.BANK,
                shortBadge = "SAM"
            ),
            senderPatterns = listOf("samanbank", "banksaman", "b.saman", "saman", "sb24"),
            bodyKeywords = listOf("بانک سامان", "سامان بانک", "saman bank", "bank saman", "sb24"),
            cardBins = listOf("621986")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "wepod",
                nameFa = "ویپاد",
                nameEn = "Wepod",
                accentColorHex = 0xFF00BFA5,
                kind = ServiceKind.BANK,
                shortBadge = "WPD"
            ),
            senderPatterns = listOf("wepod"),
            bodyKeywords = listOf("ویپاد", "وی پاد", "wepod"),
            specificityBoost = 25
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "pasargad",
                nameFa = "بانک پاسارگاد",
                nameEn = "Bank Pasargad",
                accentColorHex = 0xFFF5A623,
                kind = ServiceKind.BANK,
                shortBadge = "BPI"
            ),
            senderPatterns = listOf("pasargad", "bankpasargad", "b.pasargad"),
            exactSenderMatches = listOf("bpi"),
            bodyKeywords = listOf("بانک پاسارگاد", "پاسارگاد", "pasargad", "bank pasargad"),
            cardBins = listOf("502229", "639347")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "tejarat",
                nameFa = "بانک تجارت",
                nameEn = "Tejarat Bank",
                accentColorHex = 0xFF1565C0,
                kind = ServiceKind.BANK,
                shortBadge = "TEJ"
            ),
            senderPatterns = listOf("tejarat", "banktejarat", "b.tejarat", "tejaratbank"),
            bodyKeywords = listOf("بانک تجارت", "تجارت بانک", "tejarat bank", "bank tejarat"),
            cardBins = listOf("627353", "585983")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "saderat",
                nameFa = "بانک صادرات",
                nameEn = "Bank Saderat",
                accentColorHex = 0xFF0D47A1,
                kind = ServiceKind.BANK,
                shortBadge = "BSI"
            ),
            senderPatterns = listOf("saderat", "banksaderat", "b.saderat", "saderatbank"),
            exactSenderMatches = listOf("bsi"),
            bodyKeywords = listOf("بانک صادرات", "صادرات ایران", "سپهر صادرات", "bank saderat", "saderat bank"),
            cardBins = listOf("603769")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "sepah",
                nameFa = "بانک سپه",
                nameEn = "Bank Sepah",
                accentColorHex = 0xFF880E4F,
                kind = ServiceKind.BANK,
                shortBadge = "SEP"
            ),
            senderPatterns = listOf("sepah", "banksepah", "b.sepah", "sepahbank", "ebanksepah"),
            bodyKeywords = listOf("بانک سپه", "سپه بانک", "امیدبانک", "bank sepah", "sepah bank"),
            cardBins = listOf("589210")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "keshavarzi",
                nameFa = "بانک کشاورزی",
                nameEn = "Keshavarzi Bank",
                accentColorHex = 0xFF2E7D32,
                kind = ServiceKind.BANK,
                shortBadge = "BKI"
            ),
            senderPatterns = listOf("keshavarzi", "bankkeshavarzi", "b.keshavarzi", "agri-bank", "agribank"),
            exactSenderMatches = listOf("bki"),
            bodyKeywords = listOf("بانک کشاورزی", "کشاورزی", "keshavarzi", "agri bank"),
            cardBins = listOf("603770", "639217")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "resalat",
                nameFa = "بانک رسالت",
                nameEn = "Resalat Bank",
                accentColorHex = 0xFF00838F,
                kind = ServiceKind.BANK,
                shortBadge = "RES"
            ),
            senderPatterns = listOf("resalat", "rqbank", "bankresalat", "b.resalat"),
            bodyKeywords = listOf("بانک رسالت", "قرض الحسنه رسالت", "رسالت", "resalat", "rqbank"),
            cardBins = listOf("504172")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "shahr",
                nameFa = "بانک شهر",
                nameEn = "Shahr Bank",
                accentColorHex = 0xFFC62828,
                kind = ServiceKind.BANK,
                shortBadge = "SHR"
            ),
            senderPatterns = listOf("shahrbank", "bankshahr", "b.shahr", "shahr-bank", "shahrnet"),
            exactSenderMatches = listOf("shahr"),
            bodyKeywords = listOf("بانک شهر", "شهرنت", "همراه شهر", "shahr bank", "bank shahr"),
            cardBins = listOf("504706", "502806")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "abank",
                nameFa = "آبانک",
                nameEn = "Abank",
                accentColorHex = 0xFF6200EA,
                kind = ServiceKind.BANK,
                shortBadge = "ABN"
            ),
            senderPatterns = listOf("abank", "a-bank"),
            bodyKeywords = listOf("آبانک", "آ بانک", "abank")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "ayandeh",
                nameFa = "بانک آینده",
                nameEn = "Ayandeh Bank",
                accentColorHex = 0xFF6A1B9A,
                kind = ServiceKind.BANK,
                shortBadge = "AYN"
            ),
            senderPatterns = listOf("ayandeh", "bankayandeh", "b.ayandeh", "ba24"),
            bodyKeywords = listOf("بانک آینده", "آینده بانک", "ayandeh", "ba24"),
            cardBins = listOf("636214")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "parsian",
                nameFa = "بانک پارسیان",
                nameEn = "Parsian Bank",
                accentColorHex = 0xFFAD1457,
                kind = ServiceKind.BANK,
                shortBadge = "PAR"
            ),
            senderPatterns = listOf("parsian", "bankparsian", "b.parsian"),
            exactSenderMatches = listOf("pec"),
            bodyKeywords = listOf("بانک پارسیان", "پارسیان", "parsian"),
            cardBins = listOf("622106", "639194", "627884")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "enbank",
                nameFa = "بانک اقتصاد نوین",
                nameEn = "EN Bank",
                accentColorHex = 0xFF512DA8,
                kind = ServiceKind.BANK,
                shortBadge = "ENB"
            ),
            senderPatterns = listOf("enbank", "eghtesadnovin", "en-bank"),
            bodyKeywords = listOf("اقتصاد نوین", "اقتصادنوین", "enbank", "eghtesad novin"),
            cardBins = listOf("627412")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "refah",
                nameFa = "بانک رفاه",
                nameEn = "Refah Bank",
                accentColorHex = 0xFF0277BD,
                kind = ServiceKind.BANK,
                shortBadge = "REF"
            ),
            senderPatterns = listOf("refah", "bankrefah", "b.refah", "refahbank"),
            bodyKeywords = listOf("بانک رفاه", "رفاه کارگران", "refah bank", "bank refah"),
            cardBins = listOf("589463")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "day",
                nameFa = "بانک دی",
                nameEn = "Day Bank",
                accentColorHex = 0xFF00695C,
                kind = ServiceKind.BANK,
                shortBadge = "DAY"
            ),
            senderPatterns = listOf("daybank", "bankday", "b.day", "bank-day", "day bank"),
            bodyKeywords = listOf("بانک دی", "دی بانک", "day bank", "daybank"),
            cardBins = listOf("502938")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "sina",
                nameFa = "بانک سینا",
                nameEn = "Sina Bank",
                accentColorHex = 0xFF283593,
                kind = ServiceKind.BANK,
                shortBadge = "SIN"
            ),
            senderPatterns = listOf("sinabank", "banksina", "b.sina", "sina24"),
            exactSenderMatches = listOf("sina"),
            bodyKeywords = listOf("بانک سینا", "سینابانک", "sina bank", "sinabank"),
            cardBins = listOf("639346")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "tourism",
                nameFa = "بانک گردشگری",
                nameEn = "Tourism Bank",
                accentColorHex = 0xFFD84315,
                kind = ServiceKind.BANK,
                shortBadge = "TRM"
            ),
            senderPatterns = listOf("tourismbank", "tourism", "gardeshgari"),
            exactSenderMatches = listOf("tob"),
            bodyKeywords = listOf("بانک گردشگری", "گردشگری", "توبانک", "tourism bank"),
            cardBins = listOf("505416")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "postbank",
                nameFa = "پست بانک",
                nameEn = "Post Bank",
                accentColorHex = 0xFF1B5E20,
                kind = ServiceKind.BANK,
                shortBadge = "PST"
            ),
            senderPatterns = listOf("postbank", "post bank"),
            exactSenderMatches = listOf("pbi"),
            bodyKeywords = listOf("پست بانک", "پستبانک", "post bank", "postbank"),
            cardBins = listOf("627760")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "karafarin",
                nameFa = "بانک کارآفرین",
                nameEn = "Karafarin Bank",
                accentColorHex = 0xFF004D40,
                kind = ServiceKind.BANK,
                shortBadge = "KAR"
            ),
            senderPatterns = listOf("karafarin", "kb24", "bankkarafarin"),
            bodyKeywords = listOf("بانک کارآفرین", "کارآفرین", "karafarin"),
            cardBins = listOf("627488", "502910")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "mehriran",
                nameFa = "بانک مهر ایران",
                nameEn = "Mehr Iran Bank",
                accentColorHex = 0xFF388E3C,
                kind = ServiceKind.BANK,
                shortBadge = "MHR"
            ),
            senderPatterns = listOf("mehriran", "bankmehr", "mehr iran"),
            exactSenderMatches = listOf("qmb"),
            bodyKeywords = listOf("مهر ایران", "مهرایران", "قرض الحسنه مهر", "mehr iran"),
            wordBoundaryKeywords = listOf("qmb"),
            cardBins = listOf("606373")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "middleeast",
                nameFa = "بانک خاورمیانه",
                nameEn = "Middle East Bank",
                accentColorHex = 0xFF37474F,
                kind = ServiceKind.BANK,
                shortBadge = "MEB"
            ),
            senderPatterns = listOf("middleeast", "khavarmianeh", "mebank"),
            exactSenderMatches = listOf("meb"),
            bodyKeywords = listOf("بانک خاورمیانه", "خاورمیانه", "middle east bank", "khavarmianeh"),
            cardBins = listOf("585947")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "iranzamin",
                nameFa = "بانک ایران‌زمین",
                nameEn = "Iran Zamin Bank",
                accentColorHex = 0xFF4527A0,
                kind = ServiceKind.BANK,
                shortBadge = "IZB"
            ),
            senderPatterns = listOf("iranzamin", "izbank", "b.iranzamin"),
            exactSenderMatches = listOf("izb"),
            bodyKeywords = listOf("ایران زمین", "ایرانزمین", "iran zamin", "iranzamin", "izbank"),
            cardBins = listOf("505785")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "sarmayeh",
                nameFa = "بانک سرمایه",
                nameEn = "Sarmayeh Bank",
                accentColorHex = 0xFF4E342E,
                kind = ServiceKind.BANK,
                shortBadge = "SRM"
            ),
            senderPatterns = listOf("sarmayeh", "sbank", "banksarmayeh"),
            bodyKeywords = listOf("بانک سرمایه", "sarmayeh", "sarmaye bank"),
            cardBins = listOf("639607")
        ),

        // ============================================================
        // Iranian Platforms (24)
        // ============================================================
        ServiceEntry(
            info = ServiceInfo(
                id = "snappfood",
                nameFa = "اسنپ‌فود",
                nameEn = "SnappFood",
                accentColorHex = 0xFFFF00A6,
                kind = ServiceKind.PLATFORM,
                shortBadge = "SFD"
            ),
            senderPatterns = listOf("snappfood", "snapp food", "zoodfood", "miare"),
            bodyKeywords = listOf("اسنپ فود", "اسنپفود", "میاره", "snappfood", "snapp food"),
            specificityBoost = 25
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "digikala",
                nameFa = "دیجی‌کالا",
                nameEn = "Digikala",
                accentColorHex = 0xFFEF394E,
                kind = ServiceKind.PLATFORM,
                shortBadge = "DGK"
            ),
            senderPatterns = listOf("digikala", "digipay", "digijet"),
            bodyKeywords = listOf("دیجی کالا", "دیجیکالا", "دیجی پی", "دیجی جت", "digikala", "digipay")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "snapp",
                nameFa = "اسنپ",
                nameEn = "Snapp",
                accentColorHex = 0xFF00D170,
                kind = ServiceKind.PLATFORM,
                shortBadge = "SNP"
            ),
            senderPatterns = listOf("snapp", "snapp!", "snapppay", "snappbox", "snappmarket"),
            bodyKeywords = listOf("اسنپ", "snapp")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "tapsi",
                nameFa = "تپسی",
                nameEn = "Tapsi",
                accentColorHex = 0xFFFF5722,
                kind = ServiceKind.PLATFORM,
                shortBadge = "TPS"
            ),
            senderPatterns = listOf("tapsi", "tap30"),
            bodyKeywords = listOf("تپسی", "تپ سی", "tapsi", "tap30")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "divar",
                nameFa = "دیوار",
                nameEn = "Divar",
                accentColorHex = 0xFFA62626,
                kind = ServiceKind.PLATFORM,
                shortBadge = "DVR"
            ),
            senderPatterns = listOf("divar"),
            bodyKeywords = listOf("دیوار", "divar.ir", "divar")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "bale",
                nameFa = "بله",
                nameEn = "Bale",
                accentColorHex = 0xFF00B894,
                kind = ServiceKind.PLATFORM,
                shortBadge = "BAL"
            ),
            senderPatterns = listOf("bale", "bale.ai"),
            bodyKeywords = listOf("پیام رسان بله", "اپلیکیشن بله", "bale.ai"),
            wordBoundaryKeywords = listOf("بله", "bale")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "eitaa",
                nameFa = "ایتا",
                nameEn = "Eitaa",
                accentColorHex = 0xFFEF6C00,
                kind = ServiceKind.PLATFORM,
                shortBadge = "EIT"
            ),
            senderPatterns = listOf("eitaa", "eitaa.com"),
            bodyKeywords = listOf("ایتا", "eitaa")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "rubika",
                nameFa = "روبیکا",
                nameEn = "Rubika",
                accentColorHex = 0xFF8E24AA,
                kind = ServiceKind.PLATFORM,
                shortBadge = "RBK"
            ),
            senderPatterns = listOf("rubika", "rubino"),
            bodyKeywords = listOf("روبیکا", "روبینو", "rubika")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "asanpardakht",
                nameFa = "آپ",
                nameEn = "Asan Pardakht",
                accentColorHex = 0xFFD32F2F,
                kind = ServiceKind.PLATFORM,
                shortBadge = "AP"
            ),
            senderPatterns = listOf("asanpardakht", "asan pardakht"),
            exactSenderMatches = listOf("ap", "آپ", "733", "*733#"),
            bodyKeywords = listOf("آسان پرداخت", "اپلیکیشن آپ", "کیف پول آپ", "asanpardakht", "asan pardakht"),
            wordBoundaryKeywords = listOf("آپ")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "780",
                nameFa = "۷۸۰",
                nameEn = "780",
                accentColorHex = 0xFFE53935,
                kind = ServiceKind.PLATFORM,
                shortBadge = "780"
            ),
            senderPatterns = listOf("780.ir", "*780#", "haft hashtad"),
            exactSenderMatches = listOf("780"),
            bodyKeywords = listOf("*780#", "هفت هشتاد", "اپلیکیشن 780", "سامانه 780", "780.ir")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "zarinpal",
                nameFa = "زرین‌پال",
                nameEn = "ZarinPal",
                accentColorHex = 0xFFFBC02D,
                kind = ServiceKind.PLATFORM,
                shortBadge = "ZRP"
            ),
            senderPatterns = listOf("zarinpal", "zarin"),
            bodyKeywords = listOf("زرین پال", "زرینپال", "zarinpal")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "alibaba",
                nameFa = "علی‌بابا",
                nameEn = "Alibaba",
                accentColorHex = 0xFFFDB713,
                kind = ServiceKind.PLATFORM,
                shortBadge = "ALB"
            ),
            senderPatterns = listOf("alibaba"),
            bodyKeywords = listOf("علی بابا", "علیبابا", "alibaba.ir", "alibaba")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "tara",
                nameFa = "تارا",
                nameEn = "Tara",
                accentColorHex = 0xFF1E88E5,
                kind = ServiceKind.PLATFORM,
                shortBadge = "TAR"
            ),
            senderPatterns = listOf("tara", "tara360"),
            bodyKeywords = listOf("تارا360", "اپلیکیشن تارا", "کیف پول تارا", "tara360"),
            wordBoundaryKeywords = listOf("تارا")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "azki",
                nameFa = "ازکی",
                nameEn = "Azki",
                accentColorHex = 0xFF00897B,
                kind = ServiceKind.PLATFORM,
                shortBadge = "AZK"
            ),
            senderPatterns = listOf("azki", "azkivam"),
            bodyKeywords = listOf("ازکی وام", "ازکی", "azki", "azkivam")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "filimo",
                nameFa = "فیلیمو",
                nameEn = "Filimo",
                accentColorHex = 0xFFF5A623,
                kind = ServiceKind.PLATFORM,
                shortBadge = "FLM"
            ),
            senderPatterns = listOf("filimo"),
            bodyKeywords = listOf("فیلیمو", "filimo")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "namava",
                nameFa = "نماوا",
                nameEn = "Namava",
                accentColorHex = 0xFF1976D2,
                kind = ServiceKind.PLATFORM,
                shortBadge = "NMV"
            ),
            senderPatterns = listOf("namava"),
            bodyKeywords = listOf("نماوا", "namava")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "taaghche",
                nameFa = "طاقچه",
                nameEn = "Taaghche",
                accentColorHex = 0xFF00ACC1,
                kind = ServiceKind.PLATFORM,
                shortBadge = "TGH"
            ),
            senderPatterns = listOf("taaghche", "taghche"),
            bodyKeywords = listOf("طاقچه", "taaghche")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "nobitex",
                nameFa = "نوبیتکس",
                nameEn = "Nobitex",
                accentColorHex = 0xFF6C3CE9,
                kind = ServiceKind.PLATFORM,
                shortBadge = "NBT"
            ),
            senderPatterns = listOf("nobitex"),
            bodyKeywords = listOf("نوبیتکس", "nobitex")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "wallex",
                nameFa = "والکس",
                nameEn = "Wallex",
                accentColorHex = 0xFF0D47A1,
                kind = ServiceKind.PLATFORM,
                shortBadge = "WLX"
            ),
            senderPatterns = listOf("wallex"),
            bodyKeywords = listOf("والکس", "wallex")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "sheypoor",
                nameFa = "شیپور",
                nameEn = "Sheypoor",
                accentColorHex = 0xFF039BE5,
                kind = ServiceKind.PLATFORM,
                shortBadge = "SHP"
            ),
            senderPatterns = listOf("sheypoor"),
            bodyKeywords = listOf("شیپور", "sheypoor")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "torob",
                nameFa = "ترب",
                nameEn = "Torob",
                accentColorHex = 0xFFD73948,
                kind = ServiceKind.PLATFORM,
                shortBadge = "TRB"
            ),
            senderPatterns = listOf("torob"),
            bodyKeywords = listOf("ترب", "torob")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "mci",
                nameFa = "همراه اول",
                nameEn = "MCI",
                accentColorHex = 0xFF0097A7,
                kind = ServiceKind.PLATFORM,
                shortBadge = "MCI"
            ),
            senderPatterns = listOf("hamrah", "hamraheavval", "hamrahaval", "mci.ir"),
            exactSenderMatches = listOf("mci", "9990"),
            bodyKeywords = listOf("همراه اول", "همراه من", "همراهاول", "mci.ir"),
            wordBoundaryKeywords = listOf("mci")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "irancell",
                nameFa = "ایرانسل",
                nameEn = "Irancell",
                accentColorHex = 0xFFFFC107,
                kind = ServiceKind.PLATFORM,
                shortBadge = "MTN"
            ),
            senderPatterns = listOf("irancell", "mtnirancell", "myirancell"),
            exactSenderMatches = listOf("mtn"),
            bodyKeywords = listOf("ایرانسل", "ایرانسل من", "irancell", "myirancell")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "shatel",
                nameFa = "شاتل",
                nameEn = "Shatel",
                accentColorHex = 0xFF1565C0,
                kind = ServiceKind.PLATFORM,
                shortBadge = "SHT"
            ),
            senderPatterns = listOf("shatel", "shatelmobile"),
            bodyKeywords = listOf("شاتل", "شاتل موبایل", "shatel")
        ),

        // ============================================================
        // International Platforms (13)
        // ============================================================
        ServiceEntry(
            info = ServiceInfo(
                id = "google",
                nameFa = "گوگل",
                nameEn = "Google",
                accentColorHex = 0xFF4285F4,
                kind = ServiceKind.PLATFORM,
                shortBadge = "G"
            ),
            senderPatterns = listOf("google", "gmail"),
            bodyKeywords = listOf("google", "گوگل", "gmail")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "telegram",
                nameFa = "تلگرام",
                nameEn = "Telegram",
                accentColorHex = 0xFF26A5E4,
                kind = ServiceKind.PLATFORM,
                shortBadge = "TG"
            ),
            senderPatterns = listOf("telegram"),
            bodyKeywords = listOf("telegram", "تلگرام")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "whatsapp",
                nameFa = "واتس‌اپ",
                nameEn = "WhatsApp",
                accentColorHex = 0xFF25D366,
                kind = ServiceKind.PLATFORM,
                shortBadge = "WA"
            ),
            senderPatterns = listOf("whatsapp"),
            bodyKeywords = listOf("whatsapp", "واتساپ", "واتس اپ")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "github",
                nameFa = "گیت‌هاب",
                nameEn = "GitHub",
                accentColorHex = 0xFF24292F,
                kind = ServiceKind.PLATFORM,
                shortBadge = "GH"
            ),
            senderPatterns = listOf("github"),
            bodyKeywords = listOf("github", "گیت هاب", "گیتهاب")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "microsoft",
                nameFa = "مایکروسافت",
                nameEn = "Microsoft",
                accentColorHex = 0xFF00A4EF,
                kind = ServiceKind.PLATFORM,
                shortBadge = "MS"
            ),
            senderPatterns = listOf("microsoft", "msft", "outlook"),
            bodyKeywords = listOf("microsoft", "مایکروسافت", "outlook")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "apple",
                nameFa = "اپل",
                nameEn = "Apple",
                accentColorHex = 0xFF555555,
                kind = ServiceKind.PLATFORM,
                shortBadge = "APL"
            ),
            senderPatterns = listOf("apple", "icloud"),
            bodyKeywords = listOf("apple id", "apple account", "icloud", "اپل آیدی"),
            wordBoundaryKeywords = listOf("apple")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "openai",
                nameFa = "اوپن‌ای‌آی",
                nameEn = "OpenAI",
                accentColorHex = 0xFF10A37F,
                kind = ServiceKind.PLATFORM,
                shortBadge = "OAI"
            ),
            senderPatterns = listOf("openai", "chatgpt"),
            bodyKeywords = listOf("openai", "chatgpt", "اوپن ای آی")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "discord",
                nameFa = "دیسکورد",
                nameEn = "Discord",
                accentColorHex = 0xFF5865F2,
                kind = ServiceKind.PLATFORM,
                shortBadge = "DSC"
            ),
            senderPatterns = listOf("discord"),
            bodyKeywords = listOf("discord", "دیسکورد")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "instagram",
                nameFa = "اینستاگرام",
                nameEn = "Instagram",
                accentColorHex = 0xFFE1306C,
                kind = ServiceKind.PLATFORM,
                shortBadge = "IG"
            ),
            senderPatterns = listOf("instagram", "insta"),
            bodyKeywords = listOf("instagram", "اینستاگرام")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "x",
                nameFa = "ایکس",
                nameEn = "X",
                accentColorHex = 0xFF14171A,
                kind = ServiceKind.PLATFORM,
                shortBadge = "X"
            ),
            senderPatterns = listOf("twitter"),
            exactSenderMatches = listOf("x"),
            bodyKeywords = listOf("twitter", "x.com", "x confirmation", "x verification", "توییتر")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "steam",
                nameFa = "استیم",
                nameEn = "Steam",
                accentColorHex = 0xFF1B2838,
                kind = ServiceKind.PLATFORM,
                shortBadge = "STM"
            ),
            senderPatterns = listOf("steam"),
            bodyKeywords = listOf("steam guard", "steam", "استیم")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "linkedin",
                nameFa = "لینکدین",
                nameEn = "LinkedIn",
                accentColorHex = 0xFF0A66C2,
                kind = ServiceKind.PLATFORM,
                shortBadge = "IN"
            ),
            senderPatterns = listOf("linkedin"),
            bodyKeywords = listOf("linkedin", "لینکدین")
        ),
        ServiceEntry(
            info = ServiceInfo(
                id = "amazon",
                nameFa = "آمازون",
                nameEn = "Amazon",
                accentColorHex = 0xFFFF9900,
                kind = ServiceKind.PLATFORM,
                shortBadge = "AMZ"
            ),
            senderPatterns = listOf("amazon"),
            exactSenderMatches = listOf("aws"),
            bodyKeywords = listOf("amazon", "آمازون")
        )
    )

    private val byId: Map<String, ServiceInfo> = entries.associate { it.info.id to it.info }

    val allServices: List<ServiceInfo> = entries.map { it.info }

    fun findById(id: String): ServiceInfo = byId[id.lowercase()] ?: ServiceInfo.Generic

    fun resolve(normalizedSender: String, normalizedBody: String): ServiceInfo {
        val senderLower = prepareForMatching(normalizedSender)
        val bodyLower = prepareForMatching(normalizedBody)
        val compactBodyDigits = extractCardCandidateDigits(normalizedBody)

        var bestService: ServiceInfo? = null
        var bestScore = 0

        for (entry in entries) {
            var score = 0

            // 1. Exact sender match (highest priority)
            if (senderLower.isNotEmpty() && entry.exactSenderMatches.any { it == senderLower }) {
                score = maxOf(score, 200 + senderLower.length)
            }

            // 2. Sender pattern match
            if (senderLower.isNotEmpty()) {
                for (pattern in entry.senderPatterns) {
                    if (senderLower.contains(pattern)) {
                        score = maxOf(score, 120 + pattern.length)
                    }
                }
            }

            // 3. Body keyword match
            if (bodyLower.isNotEmpty()) {
                for (keyword in entry.bodyKeywords) {
                    if (bodyLower.contains(keyword)) {
                        score = maxOf(score, 60 + keyword.length)
                    }
                }
                for (keyword in entry.wordBoundaryKeywords) {
                    if (containsWholeWord(bodyLower, keyword)) {
                        score = maxOf(score, 55 + keyword.length)
                    }
                }
            }

            // 4. Fallback: Iranian bank BIN match inside card-like numbers
            if (score == 0 && entry.cardBins.isNotEmpty() && compactBodyDigits.isNotEmpty()) {
                for (bin in entry.cardBins) {
                    if (compactBodyDigits.any { it.startsWith(bin) }) {
                        score = maxOf(score, 25 + bin.length)
                    }
                }
            }

            if (score > 0) {
                score += entry.specificityBoost
            }

            if (score > bestScore) {
                bestScore = score
                bestService = entry.info
            }
        }

        return bestService ?: ServiceInfo.Generic
    }

    private fun prepareForMatching(text: String): String {
        if (text.isBlank()) return ""
        return text
            .replace('\u200C', ' ')
            .lowercase()
            .replace(MULTI_SPACE_REGEX, " ")
            .trim()
    }

    private fun containsWholeWord(text: String, word: String): Boolean {
        var idx = text.indexOf(word)
        while (idx >= 0) {
            val beforeOk = idx == 0 || !isWordChar(text[idx - 1])
            val afterIdx = idx + word.length
            val afterOk = afterIdx == text.length || !isWordChar(text[afterIdx])
            if (beforeOk && afterOk) return true
            idx = text.indexOf(word, startIndex = idx + 1)
        }
        return false
    }

    private fun isWordChar(ch: Char): Boolean {
        return ch.isLetterOrDigit() || ch == '\u200C'
    }

    private fun extractCardCandidateDigits(body: String): List<String> {
        return CARD_BIN_CANDIDATE_REGEX.findAll(body)
            .map { match -> match.value.filter { it in '0'..'9' } }
            .filter { it.length >= 6 }
            .toList()
    }

    private val MULTI_SPACE_REGEX = Regex("""[ \t]+""")
    private val CARD_BIN_CANDIDATE_REGEX = Regex(
        pattern = """(?<!\d)(?:\d{4}[- ]?\d{2,4}[- ]?\*{2,}|\d{4}[- ]?\d{4}[- ]?\d{4}[- ]?\d{4})(?!\d)"""
    )
}
