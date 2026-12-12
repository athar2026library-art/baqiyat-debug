package com.example.data

data class Zekr(
    val id: Int,
    val text: String,
    val source: String,
    val fadl: String,
    val repeatCount: Int,
    val category: String, // sabah, masaa, sleep, travel, or a topic category
    val audioUrl: String? = null,
    val audioUrlsByReciter: Map<String, String> = emptyMap()
)

object AzkarData {
    val morningAzkar = listOf(
        Zekr(1, "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ.", "القرآن الكريم: البقرة 255", "من قالها حين يصبح أُجير من الجن حتى يمسي.", 1, "sabah"),
        Zekr(2, "أَصْبَحْنَا وَأَصْبَحَ الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذَا الْيَوْمِ وَخَيْرَ مَا بَعْدَهُ، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذَا الْيَوْمِ وَشَرِّ مَا بَعْدَهُ، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ.", "رواه مسلم", "من أذكار الصباح الثابتة.", 1, "sabah"),
        Zekr(3, "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ لَكَ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.", "رواه البخاري", "سيد الاستغفار.", 1, "sabah"),
        Zekr(4, "اللَّهُمَّ بِكَ أَصْبَحْنَا، وَبِكَ أَمْسَيْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ النُّشُورُ.", "رواه الترمذي", "من أذكار الصباح.", 1, "sabah"),
        Zekr(5, "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي وَآمِنْ رَوْعَاتِي، اللَّهُمَّ احْفَظْنِي مِنْ بَيْنِ يَدَيَّ، وَمِنْ خَلْفِي، وَعَنْ يَمِينِي، وَعَنْ شِمَالِي، وَمِنْ فَوْقِي، وَأَعُوذُ بِعَظَمَتِكَ أَنْ أُغْتَالَ مِنْ تَحْتِي.", "رواه أبو داود", "دعاء العافية.", 1, "sabah"),
        Zekr(6, "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.", "رواه أبو داود والترمذي", "من قالها ثلاثاً لم يصبه فجأة بلاء.", 3, "sabah"),
        Zekr(7, "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا.", "رواه أبو داود والترمذي", "من قالها كان حقاً على الله أن يرضيه.", 3, "sabah"),
        Zekr(17, "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ، قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ، قُلْ أَعُوذُ بِرَبِّ النَّاسِ.", "القرآن + أبو داود", "المعوذات ثلاث مرات.", 3, "sabah"),
        Zekr(8, "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.", "رواه مسلم", "مائة مرة حطت خطاياه.", 100, "sabah")
    )

    val eveningAzkar = listOf(
        Zekr(9, "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ.", "القرآن: البقرة 255", "من قالها حين يمسي أُجير من الجن حتى يصبح.", 1, "masaa"),
        Zekr(10, "أَمْسَيْنَا وَأَمْسَى الْمُلْكُ لِلَّهِ، وَالْحَمْدُ لِلَّهِ، لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، رَبِّ أَسْأَلُكَ خَيْرَ مَا فِي هَذِهِ اللَّيْلَةِ وَخَيْرَ مَا بَعْدَهَا، وَأَعُوذُ بِكَ مِنْ شَرِّ مَا فِي هَذِهِ اللَّيْلَةِ وَشَرِّ مَا بَعْدَهَا، رَبِّ أَعُوذُ بِكَ مِنَ الْكَسَلِ وَسُوءِ الْكِبَرِ، رَبِّ أَعُوذُ بِكَ مِنْ عَذَابٍ فِي النَّارِ وَعَذَابٍ فِي الْقَبْرِ.", "رواه مسلم", "من أذكار المساء.", 1, "masaa"),
        Zekr(11, "اللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ لَكَ بِذَنْبِي فَاغْفِرْ لِي فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.", "رواه البخاري", "سيد الاستغفار.", 1, "masaa"),
        Zekr(12, "اللَّهُمَّ بِكَ أَمْسَيْنَا، وَبِكَ أَصْبَحْنَا، وَبِكَ نَحْيَا، وَبِكَ نَمُوتُ، وَإِلَيْكَ الْمَصِيرُ.", "رواه الترمذي", "من أذكار المساء.", 1, "masaa"),
        Zekr(13, "اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي وَآمِنْ رَوْعَاتِي، اللَّهُمَّ احْفَظْنِي مِنْ بَيْنِ يَدَيَّ، وَمِنْ خَلْفِي، وَعَنْ يَمِينِي، وَعَنْ شِمَالِي، وَمِنْ فَوْقِي، وَأَعُوذُ بِعَظَمَتِكَ أَنْ أُغْتَالَ مِنْ تَحْتِي.", "رواه أبو داود", "دعاء العافية.", 1, "masaa"),
        Zekr(14, "بِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.", "رواه أبو داود والترمذي", "ثلاث مرات.", 3, "masaa"),
        Zekr(15, "رَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ صَلَّى اللَّهُ عَلَيْهِ وَسَلَّمَ نَبِيًّا.", "رواه أبو داود والترمذي", "ثلاث مرات.", 3, "masaa"),
        Zekr(20, "قُلْ هُوَ اللَّهُ أَحَدٌ ۝ اللَّهُ الصَّمَدُ ۝ لَمْ يَلِدْ وَلَمْ يُولَدْ ۝ وَلَمْ يَكُنْ لَهُ كُفُوًا أَحَدٌ، قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ، قُلْ أَعُوذُ بِرَبِّ النَّاسِ.", "القرآن + أبو داود", "المعوذات.", 3, "masaa"),
        Zekr(16, "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ.", "رواه مسلم", "مائة مرة.", 100, "masaa")
    )

    val sleepAzkar = listOf(
        Zekr(30, "بِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.", "رواه البخاري", "كان النبي ﷺ يقولها إذا أوى إلى فراشه.", 1, "sleep"),
        Zekr(31, "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ.", "رواه أبو داود والترمذي", "ثلاث مرات عند النوم.", 3, "sleep"),
        Zekr(32, "اللَّهُمَّ بِاسْمِكَ أَحْيَا وَبِاسْمِكَ أَمُوتُ.", "رواه البخاري ومسلم", "من أذكار النوم.", 1, "sleep"),
        Zekr(33, "سُبْحَانَ اللَّهِ (33) الْحَمْدُ لِلَّهِ (33) اللَّهُ أَكْبَرُ (34).", "رواه البخاري ومسلم", "تسبيح فاطمة رضي الله عنها قبل النوم.", 1, "sleep"),
        Zekr(34, "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ... (آية الكرسي + خواتيم البقرة).", "رواه البخاري", "من قرأ آية الكرسي لا يزال عليه من الله حافظ.", 1, "sleep")
    )

    val travelAzkar = listOf(
        Zekr(40, "اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ، سُبْحَانَ الَّذِي سَخَّرَ لَنَا هَذَا وَمَا كُنَّا لَهُ مُقْرِنِينَ وَإِنَّا إِلَى رَبِّنَا لَمُنقَلِبُونَ.", "رواه مسلم", "دعاء ركوب الدابة / المركوب.", 1, "travel"),
        Zekr(41, "اللَّهُمَّ إِنَّا نَسْأَلُكَ فِي سَفَرِنَا هَذَا الْبِرَّ وَالتَّقْوَى، وَمِنَ الْعَمَلِ مَا تَرْضَى، اللَّهُمَّ هَوِّنْ عَلَيْنَا سَفَرَنَا هَذَا وَاطْوِ عَنَّا بُعْدَهُ، اللَّهُمَّ أَنْتَ الصَّاحِبُ فِي السَّفَرِ وَالْخَلِيفَةُ فِي الْأَهْلِ.", "رواه مسلم", "دعاء السفر.", 1, "travel"),
        Zekr(42, "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ شَرِّ مَا خَلَقَ.", "رواه مسلم", "ثلاث مرات عند نزول منزل.", 3, "travel"),
        Zekr(43, "آئِبُونَ تَائِبُونَ عَابِدُونَ لِرَبِّنَا حَامِدُونَ.", "رواه البخاري ومسلم", "عند الرجوع من السفر.", 1, "travel")
    )

    fun all(): List<Zekr> =
        morningAzkar + eveningAzkar + sleepAzkar + travelAzkar + TopicAzkarData.items + EverydayAzkarData.items + HisnAlMuslimData.items

    fun byIds(ids: Set<Int>): List<Zekr> = all().filter { it.id in ids }

    /**
     * Returns book material inside the app's existing topic categories. The book's
     * original source text is preferred when the same dhikr already exists locally.
     * The old "hisn" route remains reserved for backward compatibility, but is no
     * longer shown as a separate category.
     */
    fun forCategory(category: String, predicate: (Zekr) -> Boolean = { true }): List<Zekr> {
        if (category == "hisn") return emptyList()
        if (HisnAlMuslimData.isChapterId(category)) return HisnAlMuslimData.itemsFor(category).filter(predicate)

        val existing = when (category) {
            "sabah" -> morningAzkar
            "masaa" -> eveningAzkar
            "sleep" -> sleepAzkar
            "travel" -> travelAzkar
            else -> (TopicAzkarData.items + EverydayAzkarData.items).filter { it.category == category }
        }
        val bookItems = HisnAlMuslimData.chapters
            .asSequence()
            .filter { chapter -> categoryForHisnChapter(chapter.order) == category }
            .flatMap { it.items.asSequence() }
            .toList()

        // Normalize only for duplicate detection; preserve the original Arabic text,
        // source, repetition count and book order in the displayed data.
        return (bookItems + existing).filter(predicate).distinctBy { ArabicText.normalize(it.text) }
    }

    internal fun categoryForHisnChapter(order: Int): String = when {
        order == 1 -> "waking"
        order in 2..5 -> "clothing"
        order in 6..7 -> "toilet"
        order in 8..9 -> "wudu"
        order in 10..11 -> "home"
        order in 12..14 -> "mosque"
        order in 15..26 || order in 33..34 || order == 108 -> "prayer"
        order == 27 -> "sabah"
        order == 28 -> "masaa"
        order in 29..32 -> "sleep"
        order == 35 || order == 41 || order == 43 || order == 46 ||
            order == 89 || order == 93 || order == 95 || order == 127 || order == 129 -> "worry"
        order == 36 || order in 37..40 || order in 44..45 ||
            order == 47 || order == 54 || order == 130 -> "distress"
        order == 42 || order == 91 || order == 92 -> "rizq"
        order in 48..49 || order == 126 -> "children"
        order in 50..61 || order == 84 -> "illness"
        order in 62..68 || order in 111..112 -> "weather"
        order == 69 || order in 74..76 -> "fasting"
        order in 70..73 || order == 77 || order == 128 -> "food"
        order in 78..82 || order in 85..88 || order == 90 || order == 94 ||
            order == 107 || order in 109..110 || order in 113..115 ||
            order in 123..124 || order in 131..132 || order == 133 -> "gathering"
        order == 83 -> "anger"
        order in 96..106 || order in 116..122 -> "travel"
        order == 125 -> "pain"
        else -> "gathering"
    }

    /** الأذكار المضمّنة لتصنيف، أو فارغة لتصنيف ديناميكي (يأتي من الشبكة). */
    fun builtInOrEmpty(category: String): List<Zekr> =
        if (CategoryDefaults.isBuiltIn(category)) forCategory(category) else emptyList()

    fun titleFor(category: String): String = when (category) {
        "sabah" -> "أذكار الصباح"
        "masaa" -> "أذكار المساء"
        "sleep" -> "أذكار النوم"
        "travel" -> "أذكار السفر"
        "worry" -> "الهم والقلق"
        "rizq" -> "أذكار الرزق"
        "illness" -> "أذكار المرض والشفاء"
        "waking" -> "أذكار الاستيقاظ"
        "clothing" -> "أذكار الملابس"
        "toilet" -> "دخول الخلاء والخروج منه"
        "wudu" -> "أذكار الوضوء"
        "home" -> "أذكار المنزل"
        "mosque" -> "أذكار المسجد"
        "prayer" -> "أذكار ما بعد الصلاة"
        "food" -> "أذكار الطعام والشراب"
        "distress" -> "أدعية الكرب والشدة"
        "weather" -> "أدعية المطر"
        "anger" -> "ما يقال عند الغضب"
        "fasting" -> "أذكار الصيام والإفطار"
        "gathering" -> "أذكار المجالس والآداب"
        "children" -> "دعاء تحصين الأولاد"
        "pain" -> "دعاء الألم والوجع"
        "hisn" -> HisnAlMuslimData.bookTitle
        "favorites" -> "المفضلة"
        else -> if (HisnAlMuslimData.isChapterId(category)) HisnAlMuslimData.chapterTitleFor(category) else "الأذكار"
    }

    private fun hasAnyTopic(query: String, vararg aliases: String): Boolean {
        val queryTokens = query.split(Regex("\\s+")).filter(String::isNotBlank).toSet()
        return aliases.any { alias ->
            val normalized = ArabicText.normalize(alias)
            if (normalized.length <= 2) normalized in queryTokens
            else query.contains(normalized)
        }
    }

    /**
     * Offline topic matching complements literal text search. The result still
     * includes the original text, repetition count, and source stored on each Zekr.
     */
    fun search(query: String): List<Zekr> {
        val q = ArabicText.normalize(query)
        if (q.isEmpty()) return emptyList()

        val topics = buildSet {
            if (hasAnyTopic(q, "الصباح", "صبح", "نهار", "morning")) add("sabah")
            if (hasAnyTopic(q, "المساء", "مساء", "مغرب", "evening")) add("masaa")
            if (hasAnyTopic(q, "النوم", "نوم", "الفراش", "sleep", "bed")) add("sleep")
            if (hasAnyTopic(q, "السفر", "سفر", "مسافر", "رحلة", "طريق", "سيارة", "travel", "trip")) add("travel")
            if (hasAnyTopic(q, "هم", "الهم", "قلق", "خوف", "فزع", "ضيق", "كرب", "حزن", "fear", "worry", "anxiety")) add("worry")
            if (hasAnyTopic(q, "رزق", "الرزق", "معيشة", "عمل", "مال", "بركة", "rizq", "provision")) add("rizq")
            if (hasAnyTopic(q, "مرض", "مريض", "شفاء", "وجع", "صحة", "illness", "sick", "healing")) add("illness")
            if (hasAnyTopic(q, "استيقاظ", "استيقظ", "يقظة", "صحوت", "waking", "wake up")) add("waking")
            if (hasAnyTopic(q, "لباس", "الملابس", "ثوب", "لبس", "clothing", "dress")) add("clothing")
            if (hasAnyTopic(q, "الخلاء", "الحمام", "قضاء الحاجة", "toilet", "bathroom")) add("toilet")
            if (hasAnyTopic(q, "الوضوء", "وضوء", "wudu")) add("wudu")
            if (hasAnyTopic(q, "المنزل", "البيت", "دخول البيت", "خروج البيت", "home")) add("home")
            if (hasAnyTopic(q, "المسجد", "دخول المسجد", "mosque")) add("mosque")
            if (hasAnyTopic(q, "بعد الصلاة", "ما بعد الصلاة", "التسليم", "salah", "prayer")) add("prayer")
            if (hasAnyTopic(q, "الطعام", "الأكل", "الشراب", "food", "eating")) add("food")
            if (hasAnyTopic(q, "الكرب", "الشدة", "ضيق", "كرب", "distress")) add("distress")
            if (hasAnyTopic(q, "المطر", "نزول المطر", "الاستسقاء", "rain", "weather")) add("weather")
            if (hasAnyTopic(q, "الغضب", "غضبان", "anger", "angry")) add("anger")
            if (hasAnyTopic(q, "الصيام", "الإفطار", "صائم", "fasting", "iftar")) add("fasting")
            if (hasAnyTopic(q, "المجلس", "المجالس", "كفارة المجلس", "gathering")) add("gathering")
            if (hasAnyTopic(q, "الأولاد", "الأطفال", "تحصين الطفل", "children")) add("children")
            if (hasAnyTopic(q, "الألم", "وجع", "يؤلم", "pain")) add("pain")
        }

        return all().filter { zekr ->
            (zekr.category in topics || HisnAlMuslimData.chapterFor(zekr.category)?.let { categoryForHisnChapter(it.order) in topics } == true) ||
                ArabicText.normalize(zekr.text).contains(q) ||
                ArabicText.normalize(zekr.source).contains(q) ||
                ArabicText.normalize(zekr.fadl).contains(q) ||
                ArabicText.normalize(titleFor(zekr.category)).contains(q)
        }
    }
}
