package com.example.data.audio

import android.net.Uri

enum class QuranStationCategory(val id: String, val labelAr: String) {
    ALL("all", "الكل"),
    LIVE_RADIO("live_radio", "إذاعات القرآن"),
    SEERAH("seerah", "السيرة والقصص"),
    HARAMAIN("haramain", "أئمة الحرمين"),
    RECITERS("reciters", "مشايخ وتلاوات"),
    LOCAL("local", "ملفات الجهاز")
}

data class AudioEpisode(
    val titleAr: String,
    val streamUrl: String
)

data class AudioTrackItem(
    val id: String,
    val title: String,
    val artist: String,
    val category: QuranStationCategory = QuranStationCategory.RECITERS,
    val isLiveStream: Boolean = true,
    val streamUrl: String? = null,
    val fallbackStreamUrls: List<String> = emptyList(),
    val episodes: List<AudioEpisode> = emptyList(),
    val durationSeconds: Int = 0,
    val uri: Uri? = null
) {
    val isEpisodeSeries: Boolean
        get() = episodes.isNotEmpty()
}

private val islamSobhiEpisodes: List<AudioEpisode> = listOf(
    AudioEpisode("سورة الكهف", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/018.mp3"),
    AudioEpisode("سورة مريم", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/019.mp3"),
    AudioEpisode("سورة يوسف", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/012.mp3"),
    AudioEpisode("سورة يس", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/036.mp3"),
    AudioEpisode("سورة الرحمن", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/055.mp3"),
    AudioEpisode("سورة الواقعة", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/056.mp3"),
    AudioEpisode("سورة الملك", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/067.mp3"),
    AudioEpisode("سورة البقرة", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/002.mp3"),
    AudioEpisode("سورة آل عمران", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/003.mp3"),
    AudioEpisode("سورة إبراهيم", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/014.mp3"),
    AudioEpisode("سورة الإسراء", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/017.mp3"),
    AudioEpisode("سورة طه", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/020.mp3"),
    AudioEpisode("سورة الأنبياء", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/021.mp3"),
    AudioEpisode("سورة المؤمنون", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/023.mp3"),
    AudioEpisode("سورة الفرقان", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/025.mp3"),
    AudioEpisode("سورة لقمان", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/031.mp3"),
    AudioEpisode("سورة السجدة", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/032.mp3"),
    AudioEpisode("سورة فصلت", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/041.mp3"),
    AudioEpisode("سورة ق", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/050.mp3"),
    AudioEpisode("سورة النبأ", "https://cdn.mp3quran.net/audio/islam-sobhi/r1/078.mp3")
)

private val nabilAwadiSeerahEpisodes: List<AudioEpisode> = (1..30).map { idx ->
    val padded = idx.toString().padStart(2, '0')
    AudioEpisode(
        titleAr = "السيرة النبوية - الحلقة $idx",
        streamUrl = "https://archive.org/download/seera_nabawiya_al3awadi/seera$padded.mp3"
    )
}

private val nabilAwadiSahabaEpisodes: List<AudioEpisode> = listOf(
    AudioEpisode(
        titleAr = "أبو بكر الصديق رضي الله عنه",
        streamUrl = "https://archive.org/download/Selselet_Kholafa2_A-Rachidin_Cheikh_Nabil_Al-awadi_up-by-muslem/01.mp3"
    ),
    AudioEpisode(
        titleAr = "عمر بن الخطاب رضي الله عنه",
        streamUrl = "https://archive.org/download/Selselet_Kholafa2_A-Rachidin_Cheikh_Nabil_Al-awadi_up-by-muslem/02.mp3"
    ),
    AudioEpisode(
        titleAr = "عثمان بن عفان رضي الله عنه",
        streamUrl = "https://archive.org/download/Selselet_Kholafa2_A-Rachidin_Cheikh_Nabil_Al-awadi_up-by-muslem/03.mp3"
    ),
    AudioEpisode(
        titleAr = "علي بن أبي طالب رضي الله عنه",
        streamUrl = "https://archive.org/download/Selselet_Kholafa2_A-Rachidin_Cheikh_Nabil_Al-awadi_up-by-muslem/04.mp3"
    )
)

private val nabilAwadiQuranStoriesEpisodes: List<AudioEpisode> = listOf(
    AudioEpisode(
        titleAr = "قصة البقرة وهاروت وماروت",
        streamUrl = "https://archive.org/download/KassasEl-quran_sheikhNabilAl3awadhy/01.mp3"
    ),
    AudioEpisode(
        titleAr = "قصة طالوت وجالوت وعزير",
        streamUrl = "https://archive.org/download/KassasEl-quran_sheikhNabilAl3awadhy/02.mp3"
    ),
    AudioEpisode(
        titleAr = "قصة ابني آدم وأصحاب السبت",
        streamUrl = "https://archive.org/download/KassasEl-quran_sheikhNabilAl3awadhy/03.mp3"
    ),
    AudioEpisode(
        titleAr = "أصحاب الكهف وصاحب الجنتين",
        streamUrl = "https://archive.org/download/KassasEl-quran_sheikhNabilAl3awadhy/04.mp3"
    ),
    AudioEpisode(
        titleAr = "موسى والخضر وذو القرنين",
        streamUrl = "https://archive.org/download/KassasEl-quran_sheikhNabilAl3awadhy/05.mp3"
    ),
    AudioEpisode(
        titleAr = "يأجوج ومأجوج وقصة قارون",
        streamUrl = "https://archive.org/download/KassasEl-quran_sheikhNabilAl3awadhy/06.mp3"
    ),
    AudioEpisode(
        titleAr = "لقمان وسبأ وأصحاب القرية",
        streamUrl = "https://archive.org/download/KassasEl-quran_sheikhNabilAl3awadhy/07.mp3"
    ),
    AudioEpisode(
        titleAr = "مؤمن آل فرعون وأصحاب الأخدود والفيل",
        streamUrl = "https://archive.org/download/KassasEl-quran_sheikhNabilAl3awadhy/08.mp3"
    )
)

private val badrMashariSeerahEpisodes: List<AudioEpisode> = (1..12).map { idx ->
    val padded = idx.toString().padStart(3, '0')
    AudioEpisode(
        titleAr = "السيرة النبوية المطهرة - الجزء $idx",
        streamUrl = "https://archive.org/download/serat_alrasoul/$padded.mp3"
    )
}

private val badrMashariSahabaEpisodes: List<AudioEpisode> = listOf(
    AudioEpisode(
        titleAr = "أبو بكر الصديق رضي الله عنه",
        streamUrl = "https://archive.org/download/Siyar_alam_nobala/02%20-%20%D8%A3%D8%A8%D9%88%20%D8%A8%D9%83%D8%B1%20%D8%A7%D9%84%D8%B5%D8%AF%D9%8A%D9%82.mp3"
    ),
    AudioEpisode(
        titleAr = "الفاروق عمر بن الخطاب رضي الله عنه",
        streamUrl = "https://archive.org/download/The_best_of_badrBinNaderMishari_up_by_muslem/15_BMashari_Farouq.mp3"
    ),
    AudioEpisode(
        titleAr = "أم المؤمنين عائشة بنت أبي بكر",
        streamUrl = "https://archive.org/download/Siyar_alam_nobala/03%20-%20%D8%B9%D8%A7%D8%A6%D8%B4%D8%A9%20%D8%A8%D9%86%D8%AA%20%D8%A3%D8%A8%D9%8A%20%D8%A8%D9%83%D8%B1.mp3"
    ),
    AudioEpisode(
        titleAr = "أم المؤمنين حفصة بنت عمر",
        streamUrl = "https://archive.org/download/Siyar_alam_nobala/04%20-%20%D8%AD%D9%81%D8%B5%D8%A9%20%D8%A8%D9%86%D8%AA%20%D8%B9%D9%85%D8%B1.mp3"
    ),
    AudioEpisode(
        titleAr = "حذيفة بن اليمان رضي الله عنه",
        streamUrl = "https://archive.org/download/Siyar_alam_nobala/05%20-%20%D8%AD%D8%B0%D9%8A%D9%81%D8%A9%20%D8%A8%D9%86%20%D8%A7%D9%84%D9%8A%D9%85%D8%A7%D9%86.mp3"
    ),
    AudioEpisode(
        titleAr = "خالد بن الوليد سيف الله المسلول",
        streamUrl = "https://archive.org/download/Siyar_alam_nobala/06%20-%20%D8%AE%D8%A7%D9%84%D8%AF%20%D8%A8%D9%86%20%D8%A7%D9%84%D9%88%D9%84%D9%8A%D8%AF.mp3"
    ),
    AudioEpisode(
        titleAr = "عمر بن عبد العزيز رضي الله عنه",
        streamUrl = "https://archive.org/download/Siyar_alam_nobala/07%20-%20%D8%B9%D9%85%D8%B1%20%D8%A8%D9%86%20%D8%B9%D8%A8%D8%AF%20%D8%A7%D9%84%D8%B9%D8%B2%D9%8A%D8%B2.mp3"
    ),
    AudioEpisode(
        titleAr = "نصرة النبي صلى الله عليه وسلم",
        streamUrl = "https://archive.org/download/The_best_of_badrBinNaderMishari_up_by_muslem/265_Badr_Nosrah.mp3"
    ),
    AudioEpisode(
        titleAr = "أيتام صنعوا التاريخ",
        streamUrl = "https://archive.org/download/The_best_of_badrBinNaderMishari_up_by_muslem/265_Badr_Aytam.mp3"
    ),
    AudioEpisode(
        titleAr = "قصة يوسف الصديق عليه السلام",
        streamUrl = "https://archive.org/download/Siyar_alam_nobala/01%20-%20%D9%8A%D9%88%D8%B3%D9%81%20%D8%A7%D9%84%D8%B5%D8%AF%D9%8A%D9%82.mp3"
    )
)

private val sulaimanJubailanEpisodes: List<AudioEpisode> = listOf(
    AudioEpisode(
        titleAr = "ركاز - كلامك عنوانك",
        streamUrl = "https://archive.org/download/thexinxyway_388/jobilanrekazyourwords.mp3"
    ),
    AudioEpisode(
        titleAr = "أين أنت؟ - قصص ومواعظ",
        streamUrl = "https://archive.org/download/20240619_20240619_1623/%D8%A3%D9%8A%D9%86%20%D8%A3%D9%86%D8%AA%D8%9F%20%D8%A7%D9%84%D8%B4%D9%8A%D8%AE%20%D8%B3%D9%84%D9%8A%D9%85%D8%A7%D9%86%20%D8%A7%D9%84%D8%AC%D8%A8%D9%8A%D9%84%D8%A7%D9%86.mp3"
    ),
    AudioEpisode(
        titleAr = "محاضرة لكل الناس - قصص وتجارب",
        streamUrl = "https://archive.org/download/20250413_20250413_2127/%D9%85%D8%AD%D8%A7%D8%B6%D8%B1%D8%A9%20%D9%84%D9%84%D8%B4%D9%8A%D8%AE%20%D8%B3%D9%84%D9%8A%D9%85%D8%A7%D9%86%20%D8%A7%D9%84%D8%AC%D8%A8%D9%8A%D9%84%D8%A7%D9%86%20%D8%AD%D9%81%D8%B8%D9%87%20%D8%A7%D9%84%D9%84%D9%87%20%D8%A8%D8%B9%D9%86%D9%88%D8%A7%D9%86%20%D9%84%D9%83%D9%84%20%D8%A7%D9%84%D9%86%D8%A7%D8%B3%20%D9%84%D8%B9%D8%A7%D9%85%20%D9%A1%D9%A4%D9%A2%D9%A4%20%D9%85%D8%AD%D8%A7%D8%B6%D8%B1%D8%A9%20%D9%82%D9%8A%D9%85%D9%87%20%D8%A3%D9%86%D8%B5%D8%AD%20%D8%A8%D8%B3%D9%85%D8%A7%D8%B9%D9%87%D8%A7%20%D9%83%D8%A7%D9%85%D9%84%D9%87.mp3"
    ),
    AudioEpisode(
        titleAr = "فوضى الموضة - مواقف وعبر",
        streamUrl = "https://archive.org/download/20250410_20250410_2203/%D9%81%D9%88%D8%B6%D8%A9%20%D8%A7%D9%84%D9%85%D9%88%D8%B6%D8%A9%20%D9%85%D8%AD%D8%A7%D8%B6%D8%B1%D8%A9%20%D9%84%D9%84%D8%B4%D9%8A%D8%AE%20%D8%B3%D9%84%D9%8A%D9%85%D8%A7%D9%86%20%D8%A7%D9%84%D8%AC%D8%A8%D9%8A%D9%84%D8%A7%D9%86%20%D8%AD%D9%81%D8%B8%D9%87%20%D8%A7%D9%84%D9%84%D9%87.mp3"
    ),
    AudioEpisode(
        titleAr = "نظرة شرعية وكيف نستفيد من رمضان",
        streamUrl = "https://archive.org/download/thexinxyway_394/nazrahsalman.mp3"
    ),
    AudioEpisode(
        titleAr = "طرائف ومواقف دعوية مع الشيخ",
        streamUrl = "https://archive.org/download/amerahsalehalj_gmail_20140904/%D8%A7%D8%B6%D8%AD%D9%83%20%D9%85%D8%B9%20%D8%A7%D9%84%D8%B4%D9%8A%D8%AE%20%2C%20%D8%A7%D9%84%D8%AC%D8%A8%D9%8A%D9%84%D8%A7%D9%86.mp3"
    )
)

val defaultQuranStations = listOf(
    AudioTrackItem(
        id = "makkah_live",
        title = "إذاعة القرآن الكريم - السعودية",
        artist = "البث المباشر لإذاعة القرآن الكريم",
        category = QuranStationCategory.LIVE_RADIO,
        isLiveStream = true,
        streamUrl = "https://stream.radiojar.com/0tpy1h0kxtzuv",
        fallbackStreamUrls = listOf(
            "https://backup.qurango.net/radio/saud_alshuraim",
            "https://backup.qurango.net/radio/abdulrahman_alsudaes"
        )
    ),
    AudioTrackItem(
        id = "cairo_quran",
        title = "إذاعة القرآن الكريم - القاهرة",
        artist = "البث الإذاعي المباشر 98.2 FM",
        category = QuranStationCategory.LIVE_RADIO,
        isLiveStream = true,
        streamUrl = "https://stream.radiojar.com/8s5u5tpdtwzuv",
        fallbackStreamUrls = listOf("https://backup.qurango.net/radio/tarateel")
    ),
    AudioTrackItem(
        id = "tarateel_radio",
        title = "إذاعة تراتيل خاشعة",
        artist = "تلاوات متواصلة على مدار الساعة",
        category = QuranStationCategory.LIVE_RADIO,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/tarateel"
    ),
    // Seerah, Sahaba & Stories — Requested Sheikhs
    AudioTrackItem(
        id = "nabil_awadi_seerah",
        title = "الشيخ نبيل العوضي - السيرة النبوية",
        artist = "سلسلة السيرة النبوية كاملة (30 حلقة)",
        category = QuranStationCategory.SEERAH,
        isLiveStream = false,
        streamUrl = nabilAwadiSeerahEpisodes.first().streamUrl,
        episodes = nabilAwadiSeerahEpisodes
    ),
    AudioTrackItem(
        id = "nabil_awadi_sahaba",
        title = "الشيخ نبيل العوضي - قصص الصحابة والخلفاء",
        artist = "سيرة الخلفاء الراشدين والصحابة رضي الله عنهم",
        category = QuranStationCategory.SEERAH,
        isLiveStream = false,
        streamUrl = nabilAwadiSahabaEpisodes.first().streamUrl,
        episodes = nabilAwadiSahabaEpisodes
    ),
    AudioTrackItem(
        id = "nabil_awadi_stories",
        title = "الشيخ نبيل العوضي - قصص القرآن",
        artist = "روائع القصص القرآني والعبر (8 حلقات)",
        category = QuranStationCategory.SEERAH,
        isLiveStream = false,
        streamUrl = nabilAwadiQuranStoriesEpisodes.first().streamUrl,
        episodes = nabilAwadiQuranStoriesEpisodes
    ),
    AudioTrackItem(
        id = "badr_mashari_seerah",
        title = "الشيخ بدر المشاري - السيرة النبوية المطهرة",
        artist = "سيرة النبي ﷺ الكاملة بأسلوب مؤثر (12 جزءاً)",
        category = QuranStationCategory.SEERAH,
        isLiveStream = false,
        streamUrl = badrMashariSeerahEpisodes.first().streamUrl,
        episodes = badrMashariSeerahEpisodes
    ),
    AudioTrackItem(
        id = "badr_mashari_sahaba",
        title = "الشيخ بدر المشاري - قصص الصحابة والنبلاء",
        artist = "أبو بكر وعمر وخالد وعائشة وحذيفة (10 حلقات)",
        category = QuranStationCategory.SEERAH,
        isLiveStream = false,
        streamUrl = badrMashariSahabaEpisodes.first().streamUrl,
        episodes = badrMashariSahabaEpisodes
    ),
    AudioTrackItem(
        id = "sulaiman_jubailan_stories",
        title = "الشيخ سليمان الجبيلان - قصص ومحاضرات",
        artist = "قصص ومواعظ وتجارب دعوية بأسلوب شيّق (6 محاضرات)",
        category = QuranStationCategory.SEERAH,
        isLiveStream = false,
        streamUrl = sulaimanJubailanEpisodes.first().streamUrl,
        episodes = sulaimanJubailanEpisodes
    ),
    AudioTrackItem(
        id = "fi_zilal_alsiyra",
        title = "في ظلال السيرة النبوية",
        artist = "قصص وأحداث السيرة النبوية الشريفة - بث مباشر",
        category = QuranStationCategory.SEERAH,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/fi_zilal_alsiyra"
    ),
    AudioTrackItem(
        id = "almukhtasar_fi_alsiyra",
        title = "المختصر في السيرة النبوية",
        artist = "سيرة النبي ﷺ والأحداث النبوية - بث مباشر",
        category = QuranStationCategory.SEERAH,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/almukhtasar_fi_alsiyra"
    ),
    AudioTrackItem(
        id = "sahabah_stories",
        title = "صور من حياة الصحابة",
        artist = "قصص الصحابة والمواقف النبوية - بث مباشر",
        category = QuranStationCategory.SEERAH,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/sahabah"
    ),
    AudioTrackItem(
        id = "alanbiya_radio",
        title = "إذاعة قصص الأنبياء",
        artist = "قصص الأنبياء والمرسلين - بث مباشر",
        category = QuranStationCategory.SEERAH,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/alanbiya"
    ),
    // Haramain Imams
    AudioTrackItem(
        id = "saud_shuraim",
        title = "الشيخ سعود الشريم",
        artist = "تلاوات الحرم المكي - بث مباشر",
        category = QuranStationCategory.HARAMAIN,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/saud_alshuraim"
    ),
    AudioTrackItem(
        id = "maher_muaiqly",
        title = "الشيخ ماهر المعيقلي",
        artist = "إمام الحرم المكي - المصحف المرتل",
        category = QuranStationCategory.HARAMAIN,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/maher"
    ),
    AudioTrackItem(
        id = "abdulrahman_sudais",
        title = "الشيخ عبدالرحمن السديس",
        artist = "إمام الحرم المكي الشريف",
        category = QuranStationCategory.HARAMAIN,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/abdulrahman_alsudaes"
    ),
    AudioTrackItem(
        id = "yasser_dosari",
        title = "الشيخ ياسر الدوسري",
        artist = "إمام الحرم المكي - تلاوات ندية",
        category = QuranStationCategory.HARAMAIN,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/yasser_aldosari"
    ),
    // Reciters
    AudioTrackItem(
        id = "muhammad_luhaidan",
        title = "الشيخ محمد اللحيدان",
        artist = "تلاوات خاشعة ومؤثرة - بث مباشر",
        category = QuranStationCategory.RECITERS,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/mohammed_allohaidan",
        fallbackStreamUrls = listOf(
            "https://cdn.mp3quran.net/audio/muhammad-luhaidan/r1/018.mp3",
            "https://cdn.mp3quran.net/audio/muhammad-luhaidan/r1/019.mp3"
        )
    ),
    AudioTrackItem(
        id = "islam_sobhi",
        title = "القارئ إسلام صبحي",
        artist = "تلاوات هادئة ومريحة - 20 سورة مختارة",
        category = QuranStationCategory.RECITERS,
        isLiveStream = false,
        streamUrl = islamSobhiEpisodes.first().streamUrl,
        episodes = islamSobhiEpisodes
    ),
    AudioTrackItem(
        id = "mishary_afasy",
        title = "الشيخ مشاري راشد العفاسي",
        artist = "المصحف المرتل - بث مباشر",
        category = QuranStationCategory.RECITERS,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/mishary_alafasi"
    ),
    AudioTrackItem(
        id = "nasser_qatami",
        title = "الشيخ ناصر القطامي",
        artist = "تلاوات خاشعة ومؤثرة",
        category = QuranStationCategory.RECITERS,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/nasser_alqatami"
    ),
    AudioTrackItem(
        id = "saad_ghamdi",
        title = "الشيخ سعد الغامدي",
        artist = "المصحف المرتل كاملاً",
        category = QuranStationCategory.RECITERS,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/saad_alghamdi"
    ),
    AudioTrackItem(
        id = "abdulbasit_mojawwad",
        title = "الشيخ عبدالباسط عبدالصمد",
        artist = "المصحف المجود النادر",
        category = QuranStationCategory.RECITERS,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/abdulbasit_abdulsamad_mojawwad"
    ),
    AudioTrackItem(
        id = "minshawi_mojawwad",
        title = "الشيخ محمد صديق المنشاوي",
        artist = "المصحف المجود الخاشع",
        category = QuranStationCategory.RECITERS,
        isLiveStream = true,
        streamUrl = "https://backup.qurango.net/radio/mohammed_siddiq_alminshawi_mojawwad"
    )
)
