package com.example.game

/**
 * Single centralized file containing all Arabic UI text for آخر ضوء (Last Light).
 */
object Strings {
    // App identity & story
    const val APP_TITLE = "آخر ضوء"
    const val APP_SUBTITLE = "أعِد النور إلى أحياء المدينة المظلمة"
    const val TOTAL_STARS_FORMAT = "%d / %d"
    const val HINTS_LABEL = "تلميحات"

    // World names & descriptions
    fun worldName(world: Int): String = when (world) {
        1 -> "حي المرايا"
        2 -> "حي الانشطار"
        3 -> "حي الألوان"
        4 -> "حي البوابات"
        5 -> "قلب المدينة"
        else -> "حي $world"
    }

    fun worldTagline(world: Int): String = when (world) {
        1 -> "المرايا والجدران"
        2 -> "مقسمات الضوء"
        3 -> "المرشحات والألوان"
        4 -> "البوابات الضوئية"
        5 -> "الاختبار الكامل"
        else -> ""
    }

    fun worldTutorialHint(world: Int): String = when (world) {
        1 -> "اضغط على المرآة لتدويرها وتوجيه الضوء نحو البلورة"
        2 -> "المقسم يمرر جزءاً من الضوء ويعكس الباقي في نفس الوقت"
        3 -> "يمر الضوء عبر المرشح فيتخذ لونه لإضاءة البلورة المطابقة"
        4 -> "البوابة تنقل الشعاع فوراً إلى البوابة المماثلة بنفس الاتجاه"
        5 -> "ادمج جميع الأدوات لإضاءة برج قلب المدينة"
        else -> ""
    }

    // World status & locking
    const val DISTRICT_LIT = "مضاء"
    const val DISTRICT_DARK = "مظلم"
    const val DISTRICT_PARTIAL = "قيد الإنارة"
    const val WORLD_LOCK_REQUIREMENT = "أنهِ المرحلة 10 واجمع 16 نجمة في الحي السابق"
    const val LEVEL_LOCKED = "مغلق"
    const val BUILDING_LABEL_FORMAT = "مبنى %d"

    // Game HUD & actions
    const val LEVEL_HEADER_FORMAT = "%s · %d"
    const val TAPS_LABEL = "النقرات"
    const val OPTIMAL_HINT_FORMAT = "الأفضل للثلاث: %d"
    const val BEST_STARS_DESC = "النجوم"
    const val ACTION_UNDO = "تراجع"
    const val ACTION_RESTART = "إعادة"
    const val ACTION_HINT = "تلميح"
    const val ACTION_BACK = "رجوع"
    const val NO_HINTS_MESSAGE = "لا توجد تلميحات متبقية، اجمع 5 نجوم جديدة للحصول على تلميح"
    const val ALL_CORRECT_HINT_MESSAGE = "المسار الحالي يطابق الحل الأمثل"
    const val HINT_CAPPED_NOTICE = "تم استخدام تلميح (الحد الأقصى نجمتان)"
    const val HINT_LOCKED_DESC = "مقفل بتلميح"
    const val FIXED_OBJECT_DESC = "عنصر ثابت"

    // Crystal & filter color labels for accessibility
    const val COLOR_WHITE = "أبيض"
    const val COLOR_RED = "أحمر"
    const val COLOR_BLUE = "أزرق"
    const val COLOR_GREEN = "أخضر"

    // Win overlay
    const val WIN_TITLE = "أُضيء المبنى!"
    const val WIN_WORLD_COMPLETE = "تمت إنارة الحي بالكامل!"
    const val WIN_TAPS_SUMMARY = "عدد النقرات: %d"
    const val WIN_MIN_TAPS_SUMMARY = "الحد الأدنى: %d"
    const val WIN_NEW_BEST = "رقم قياسي جديد"
    const val WIN_HINT_BONUS = "+1 تلميح جديد!"
    const val WIN_NEXT = "التالي"
    const val WIN_REPLAY = "إعادة"
    const val WIN_MAP = "الخريطة"
    const val WIN_ALL_DONE = "أعدت النور إلى المدينة بأكملها!"

    // Settings
    const val SETTINGS_TITLE = "الإعدادات"
    const val SETTING_SOUND = "الصوت"
    const val SETTING_SOUND_DESC = "مؤثرات صوتية عند النقر وإضاءة البلورات"
    const val SETTING_VIBRATION = "الاهتزاز"
    const val SETTING_VIBRATION_DESC = "نبضات لمسية خفيفة مع الحركات"
    const val SETTING_REDUCED_MOTION = "تقليل الحركة"
    const val SETTING_REDUCED_MOTION_DESC = "إيقاف الجزيئات والتدوير المتدرج"
    const val SETTING_RESET = "إعادة تعيين التقدم"
    const val SETTING_RESET_DESC = "حذف جميع النجوم والمراحل المفتوحة"
    const val RESET_CONFIRM_TITLE = "تأكيد إعادة التعيين"
    const val RESET_CONFIRM_BODY = "هل أنت متأكد من حذف كل تقدمك؟ لا يمكن التراجع عن هذا الإجراء."
    const val CONFIRM_YES = "نعم، احذف"
    const val CONFIRM_CANCEL = "إلغاء"
    const val ACTION_CLOSE = "إغلاق"

    // In-app diagnostics screen (section 9)
    const val DIAGNOSTICS_BUTTON = "فحص المراحل والمنطق"
    const val DIAGNOSTICS_TITLE = "تقرير الفحص الذاتي"
    const val DIAGNOSTICS_RUNNING = "جارٍ التحقق من جميع المراحل الخمسين..."
    const val DIAGNOSTICS_SUMMARY_PASS = "نجح جميع الفحوصات (%d / %d)"
    const val DIAGNOSTICS_SUMMARY_FAIL = "فشل في %d من %d"
    const val DIAGNOSTICS_PASS = "ناجح"
    const val DIAGNOSTICS_FAIL = "فشل"
    const val DIAGNOSTICS_RULE_TESTS = "اختبارات قواعد المحرك"
    const val DIAGNOSTICS_LEVEL_TESTS = "التحقق من المراحل (50)"
    const val DIAGNOSTICS_RERUN = "إعادة الفحص"

    // Content descriptions
    const val CD_SETTINGS = "فتح الإعدادات"
    const val CD_BACK = "العودة"
    const val CD_STAR_FILLED = "نجمة مكتسبة"
    const val CD_STAR_EMPTY = "نجمة غير مكتسبة"
    const val CD_LOCKED = "مقفل"
    const val CD_BOARD = "لوحة الألغاز الضوئية"
    const val CD_TAP_CELL = "اضغط لتدوير العنصر"
}
