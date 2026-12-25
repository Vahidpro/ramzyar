package ir.ramzyar.app.ui.strings

import ir.ramzyar.core.model.AppLanguage
import ir.ramzyar.core.model.HistoryTtl
import ir.ramzyar.core.model.OtpCategory
import ir.ramzyar.core.model.ThemeMode
import ir.ramzyar.core.model.toPersianDigits

data class AppStrings(
    val appName: String,
    val appSubtitle: String,
    val statusActive: String,
    val statusNeedsSetup: String,
    val offlineBadge: String,
    val setupTitle: String,
    val setupSubtitle: String,
    val permSmsTitle: String,
    val permSmsDesc: String,
    val permOverlayTitle: String,
    val permOverlayDesc: String,
    val permNotifTitle: String,
    val permNotifDesc: String,
    val permBatteryTitle: String,
    val permBatteryDesc: String,
    val grantAction: String,
    val grantedBadge: String,
    val openSettingsAction: String,
    val recentOtpsTitle: String,
    val clearAllAction: String,
    val scanInboxAction: String,
    val testOverlayAction: String,
    val emptyTitle: String,
    val emptySubtitle: String,
    val copyCode: String,
    val copied: String,
    val autoCopiedBadge: String,
    val dismiss: String,
    val expired: String,
    val secondsLeftFormat: (Long) -> String,
    val minutesLeftFormat: (Long) -> String,
    val amountLabel: String,
    val settingsTitle: String,
    val backContentDesc: String,
    val settingsContentDesc: String,
    val deleteContentDesc: String,
    val sectionCopy: String,
    val autoCopyTitle: String,
    val autoCopyDesc: String,
    val autoClearTitle: String,
    val autoClearDesc: String,
    val clearDelayTitle: String,
    val hapticTitle: String,
    val hapticDesc: String,
    val sectionOverlay: String,
    val overlayDurationTitle: String,
    val showAmountTitle: String,
    val showAmountDesc: String,
    val notifFallbackTitle: String,
    val notifFallbackDesc: String,
    val sectionPrivacy: String,
    val historyTtlTitle: String,
    val historyClearedToast: String,
    val offlinePrivacyNote: String,
    val sectionAppearance: String,
    val themeTitle: String,
    val dynamicColorTitle: String,
    val dynamicColorDesc: String,
    val languageTitle: String,
    val sectionSimulator: String,
    val simulatorDesc: String,
    val simulatorInputHint: String,
    val simulatorRunAction: String,
    val simulatorNoOtpFound: String,
    val simulatorSuccessToast: (String) -> String,
    val scanNoOtpFound: String,
    val scanFoundCount: (Int) -> String,
    val copiedToast: (String) -> String,
    val notifTitleFormat: (String, String) -> String,
    val notifCopyAction: String,
    val categoryLabel: (OtpCategory) -> String,
    val ttlLabel: (HistoryTtl) -> String,
    val themeLabel: (ThemeMode) -> String,
    val secondsChip: (Int) -> String
) {
    companion object {
        fun forLanguage(language: AppLanguage): AppStrings = when (language) {
            AppLanguage.PERSIAN -> Persian
            AppLanguage.ENGLISH -> English
        }

        val Persian = AppStrings(
            appName = "رمزیار",
            appSubtitle = "کپی هوشمند رمز پویا و کدهای تایید",
            statusActive = "آماده دریافت رمز",
            statusNeedsSetup = "نیاز به تکمیل دسترسی",
            offlineBadge = "۱۰۰٪ آفلاین",
            setupTitle = "راه‌اندازی سریع",
            setupSubtitle = "برای نمایش خودکار رمز روی صفحه پرداخت، دسترسی‌های زیر را فعال کنید.",
            permSmsTitle = "خواندن پیامک‌ها",
            permSmsDesc = "برای تشخیص آنی رمز پویا و پیامک‌های تایید",
            permOverlayTitle = "نمایش روی سایر برنامه‌ها",
            permOverlayDesc = "برای نمایش کارت شناور بدون خروج از صفحه پرداخت",
            permNotifTitle = "ارسال اعلان (پشتیبان)",
            permNotifDesc = "برای نمایش نوتیفیکیشن با دکمه کپی در صورت نبود کارت شناور",
            permBatteryTitle = "بهینه‌سازی باتری",
            permBatteryDesc = "پیشنهادی برای گوشی‌های شیائومی و سامسونگ جهت دریافت بدون تاخیر",
            grantAction = "فعال‌سازی",
            grantedBadge = "فعال",
            openSettingsAction = "تنظیمات",
            recentOtpsTitle = "رمزهای اخیر",
            clearAllAction = "پاک‌سازی همه",
            scanInboxAction = "اسکن پیامک اخیر",
            testOverlayAction = "تست کارت شناور",
            emptyTitle = "هنوز رمزی دریافت نشده",
            emptySubtitle = "به‌محض رسیدن پیامک رمز پویا یا کد تایید، کارت شناور روی صفحه ظاهر می‌شود.",
            copyCode = "کپی رمز",
            copied = "کپی شد",
            autoCopiedBadge = "کپی خودکار شد",
            dismiss = "بستن",
            expired = "منقضی شد",
            secondsLeftFormat = { sec -> "${sec.toPersianDigits()} ثانیه" },
            minutesLeftFormat = { min -> "${min.toPersianDigits()} دقیقه" },
            amountLabel = "مبلغ",
            settingsTitle = "تنظیمات",
            backContentDesc = "بازگشت",
            settingsContentDesc = "تنظیمات",
            deleteContentDesc = "حذف رمز",
            sectionCopy = "کپی و کلیپ‌بورد",
            autoCopyTitle = "کپی خودکار هنگام دریافت",
            autoCopyDesc = "رمز بلافاصله پس از رسیدن پیامک در کلیپ‌بورد ذخیره شود",
            autoClearTitle = "پاک‌سازی امن کلیپ‌بورد",
            autoClearDesc = "پس از مدت مشخص، رمز از کلیپ‌بورد پاک شود",
            clearDelayTitle = "زمان پاک‌سازی کلیپ‌بورد",
            hapticTitle = "بازخورد لمسی (لرزش ملایم)",
            hapticDesc = "لرزش ظریف هنگام کپی کردن رمز",
            sectionOverlay = "کارت شناور و نمایش",
            overlayDurationTitle = "مدت نمایش کارت شناور",
            showAmountTitle = "نمایش مبلغ تراکنش",
            showAmountDesc = "نمایش مبلغ کنار رمز پویا برای اطمینان بیشتر هنگام پرداخت",
            notifFallbackTitle = "اعلان پشتیبان با دکمه کپی",
            notifFallbackDesc = "در صورت غیرفعال بودن کارت شناور، اعلان با دکمه کپی ارسال شود",
            sectionPrivacy = "حریم خصوصی و تاریخچه",
            historyTtlTitle = "مدت نگهداری تاریخچه رمزها",
            historyClearedToast = "تاریخچه رمزها پاک شد",
            offlinePrivacyNote = "رمزیار هیچ دسترسی به اینترنت ندارد و تمام پردازش‌ها به‌صورت محلی روی گوشی انجام می‌شود.",
            sectionAppearance = "ظاهر و زبان",
            themeTitle = "پوسته برنامه",
            dynamicColorTitle = "رنگ پویا (Material You)",
            dynamicColorDesc = "هماهنگی رنگ برنامه با پس‌زمینه گوشی در اندروید ۱۲ به بالا",
            languageTitle = "زبان برنامه",
            sectionSimulator = "تست موتور تشخیص و کارت شناور",
            simulatorDesc = "یک پیامک نمونه انتخاب کنید یا متن دلخواه بنویسید تا کارت شناور را بلافاصله ببینید.",
            simulatorInputHint = "متن پیامک را اینجا بنویسید یا جای‌گذاری کنید...",
            simulatorRunAction = "اجرای تست و نمایش کارت",
            simulatorNoOtpFound = "رمزی در این متن تشخیص داده نشد (ممکن است پیامک غیررمزی باشد).",
            simulatorSuccessToast = { code -> "رمز ${code.toPersianDigits()} با موفقیت تشخیص داده شد" },
            scanNoOtpFound = "در پیامک‌های ۱۰ دقیقه اخیر رمزی پیدا نشد.",
            scanFoundCount = { count -> "${count.toPersianDigits()} رمز اخیر پیدا و اضافه شد" },
            copiedToast = { code -> "رمز ${code.toPersianDigits()} کپی شد" },
            notifTitleFormat = { service, category -> "$service • $category" },
            notifCopyAction = "کپی رمز",
            categoryLabel = { cat ->
                when (cat) {
                    OtpCategory.DYNAMIC_PASSWORD -> "رمز پویا"
                    OtpCategory.LOGIN_CODE -> "کد ورود"
                    OtpCategory.VERIFICATION -> "کد تایید"
                    OtpCategory.GENERAL -> "رمز یکبارمصرف"
                }
            },
            ttlLabel = { ttl ->
                when (ttl) {
                    HistoryTtl.OFF -> "خاموش"
                    HistoryTtl.FIFTEEN_MINUTES -> "۱۵ دقیقه"
                    HistoryTtl.ONE_HOUR -> "۱ ساعت"
                    HistoryTtl.TWENTY_FOUR_HOURS -> "۲۴ ساعت"
                }
            },
            themeLabel = { mode ->
                when (mode) {
                    ThemeMode.SYSTEM -> "سیستم"
                    ThemeMode.LIGHT -> "روشن"
                    ThemeMode.DARK -> "تیره"
                }
            },
            secondsChip = { sec -> "${sec.toPersianDigits()} ثانیه" }
        )

        val English = AppStrings(
            appName = "Ramzyar",
            appSubtitle = "Smart OTP & Dynamic Password Copy",
            statusActive = "Protection Active",
            statusNeedsSetup = "Setup Needed",
            offlineBadge = "100% Offline",
            setupTitle = "Quick Setup",
            setupSubtitle = "Enable the permissions below so OTP cards appear cleanly over any app.",
            permSmsTitle = "Read SMS Messages",
            permSmsDesc = "Instantly detect bank dynamic passwords and OTP codes",
            permOverlayTitle = "Display Over Other Apps",
            permOverlayDesc = "Show the floating OTP card without leaving your payment page",
            permNotifTitle = "Notifications (Fallback)",
            permNotifDesc = "Show a heads-up notification with a Copy button when overlay is off",
            permBatteryTitle = "Battery Optimization",
            permBatteryDesc = "Recommended on Xiaomi/Samsung devices to prevent SMS delays",
            grantAction = "Enable",
            grantedBadge = "Active",
            openSettingsAction = "Open",
            recentOtpsTitle = "Recent Codes",
            clearAllAction = "Clear all",
            scanInboxAction = "Scan recent SMS",
            testOverlayAction = "Test overlay card",
            emptyTitle = "No OTPs received yet",
            emptySubtitle = "As soon as a bank dynamic password or login code arrives, a clean floating card will appear.",
            copyCode = "Copy Code",
            copied = "Copied",
            autoCopiedBadge = "Auto-copied",
            dismiss = "Dismiss",
            expired = "Expired",
            secondsLeftFormat = { sec -> "${sec}s left" },
            minutesLeftFormat = { min -> "${min}m left" },
            amountLabel = "Amount",
            settingsTitle = "Settings",
            backContentDesc = "Back",
            settingsContentDesc = "Settings",
            deleteContentDesc = "Delete code",
            sectionCopy = "Copy & Clipboard",
            autoCopyTitle = "Auto-copy on arrival",
            autoCopyDesc = "Automatically place detected OTP codes into clipboard",
            autoClearTitle = "Secure clipboard auto-clear",
            autoClearDesc = "Clear the copied code from clipboard after a timeout",
            clearDelayTitle = "Clipboard clear delay",
            hapticTitle = "Haptic feedback",
            hapticDesc = "Subtle vibration when copying a code",
            sectionOverlay = "Floating Card",
            overlayDurationTitle = "Overlay display timeout",
            showAmountTitle = "Show transaction amount",
            showAmountDesc = "Display amount beside dynamic bank passwords for extra safety",
            notifFallbackTitle = "Fallback copy notification",
            notifFallbackDesc = "Show a copyable notification if overlay permission is unavailable",
            sectionPrivacy = "Privacy & History",
            historyTtlTitle = "Keep recent history for",
            historyClearedToast = "OTP history cleared",
            offlinePrivacyNote = "Ramzyar requests zero INTERNET permission. All SMS parsing happens strictly on-device.",
            sectionAppearance = "Appearance & Language",
            themeTitle = "Theme",
            dynamicColorTitle = "Dynamic Color (Material You)",
            dynamicColorDesc = "Match wallpaper colors on Android 12+",
            languageTitle = "Language",
            sectionSimulator = "Parser & Overlay Simulator",
            simulatorDesc = "Pick a realistic sample SMS or paste your own text to test parsing and preview the floating card.",
            simulatorInputHint = "Type or paste a sample SMS message here...",
            simulatorRunAction = "Test & Show Overlay",
            simulatorNoOtpFound = "No OTP code detected in this text.",
            simulatorSuccessToast = { code -> "Detected code: $code" },
            scanNoOtpFound = "No OTP messages found in the last 10 minutes.",
            scanFoundCount = { count -> "Found $count recent OTP(s)" },
            copiedToast = { code -> "Copied $code" },
            notifTitleFormat = { service, category -> "$service • $category" },
            notifCopyAction = "Copy Code",
            categoryLabel = { cat ->
                when (cat) {
                    OtpCategory.DYNAMIC_PASSWORD -> "Dynamic Pass"
                    OtpCategory.LOGIN_CODE -> "Login Code"
                    OtpCategory.VERIFICATION -> "Verification"
                    OtpCategory.GENERAL -> "OTP"
                }
            },
            ttlLabel = { ttl ->
                when (ttl) {
                    HistoryTtl.OFF -> "Off"
                    HistoryTtl.FIFTEEN_MINUTES -> "15 min"
                    HistoryTtl.ONE_HOUR -> "1 hour"
                    HistoryTtl.TWENTY_FOUR_HOURS -> "24 hours"
                }
            },
            themeLabel = { mode ->
                when (mode) {
                    ThemeMode.SYSTEM -> "System"
                    ThemeMode.LIGHT -> "Light"
                    ThemeMode.DARK -> "Dark"
                }
            },
            secondsChip = { sec -> "${sec}s" }
        )
    }
}
