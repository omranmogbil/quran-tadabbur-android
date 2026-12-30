package com.tadabbur.quran.data

/**
 * Parses verbatim authentic Athar texts (Al-Tabari, Ibn Abi Hatim, Al-Wahidi's Asbab al-Nuzul,
 * Al-Baghawi, Al-Shawkani) into structured Salaf narrations with separated Isnad (سند), Matn (متن),
 * Salaf School (المدارس الأثرية الأربع), Authority (الصحابي/التابعي), Work Domain (مجال عمل الأثر),
 * and Al-Tabari's own preferred ruling (ترجيح الإمام الطبري).
 */
enum class AtharSchool(val labelAr: String, val accentHex: String) {
    PROPHETIC("حديث / أثر مرفوع", "#8C4A2F"),
    MECCAN("المدرسة المكية", "#1B6B53"),
    MEDINAN("المدرسة المدنية", "#244E73"),
    KUFAN("المدرسة الكوفية", "#9A5B25"),
    BASRAN("المدرسة البصرية", "#5C4B8A"),
    SALAF_GENERAL("آثار السلف", "#4A6058")
}

data class ExtractedAtharItem(
    val sourceBookTitle: String,
    val school: AtharSchool,
    val authorityName: String,
    val workDomainAr: String,
    val isnadChain: String,
    val matnText: String,
    val fullRawText: String
)

data class AtharDossier(
    val asbabNuzulText: String?,
    val tabariTarjih: String?,
    val narrations: List<ExtractedAtharItem>,
    val schoolsFound: List<AtharSchool>,
    val baghawiSummary: String?
) {
    val isEmpty: Boolean
        get() = asbabNuzulText.isNullOrBlank() && tabariTarjih.isNullOrBlank() &&
            narrations.isEmpty() && baghawiSummary.isNullOrBlank()
}

object AtharNarrationsExtractor {

    private data class AuthorityRule(
        val displayName: String,
        val school: AtharSchool,
        val normalizedPatterns: List<String>
    )

    private val AUTHORITIES = listOf(
        AuthorityRule("النبي ﷺ", AtharSchool.PROPHETIC, listOf("رسول الله", "عن النبي", "قال النبي")),
        // المدرسة المكية (ابن عباس وتلامذته)
        AuthorityRule("ابن عباس", AtharSchool.MECCAN, listOf("ابن عباس", "بن عباس")),
        AuthorityRule("مجاهد", AtharSchool.MECCAN, listOf("عن مجاهد", "قال مجاهد", "مجاهد في قوله")),
        AuthorityRule("سعيد بن جبير", AtharSchool.MECCAN, listOf("سعيد بن جبير")),
        AuthorityRule("عكرمة", AtharSchool.MECCAN, listOf("عن عكرمه", "قال عكرمه")),
        AuthorityRule("عطاء", AtharSchool.MECCAN, listOf("عن عطاء", "قال عطاء")),
        AuthorityRule("طاووس", AtharSchool.MECCAN, listOf("عن طاوس", "عن طاووس", "قال طاووس")),
        // المدرسة المدنية
        AuthorityRule("أُبي بن كعب", AtharSchool.MEDINAN, listOf("ابي بن كعب")),
        AuthorityRule("زيد بن أسلم", AtharSchool.MEDINAN, listOf("زيد بن اسلم", "ابن زيد")),
        AuthorityRule("أبو العالية", AtharSchool.MEDINAN, listOf("ابي العاليه", "ابو العاليه")),
        AuthorityRule("محمد بن كعب القرظي", AtharSchool.MEDINAN, listOf("محمد بن كعب")),
        // المدرسة الكوفية
        AuthorityRule("ابن مسعود", AtharSchool.KUFAN, listOf("ابن مسعود", "بن مسعود")),
        AuthorityRule("علي بن أبي طالب", AtharSchool.KUFAN, listOf("علي بن ابي طالب", "الي علي رضي", "عليا رضي", "عن علي رضي", "قال علي")),
        AuthorityRule("السدي", AtharSchool.KUFAN, listOf("عن السدي", "قال السدي")),
        AuthorityRule("إبراهيم النخعي", AtharSchool.KUFAN, listOf("ابراهيم النخعي", "عن ابراهيم قال")),
        AuthorityRule("الشعبي", AtharSchool.KUFAN, listOf("عن الشعبي", "قال الشعبي")),
        AuthorityRule("مسروق", AtharSchool.KUFAN, listOf("عن مسروق", "قال مسروق")),
        // المدرسة البصرية
        AuthorityRule("الحسن البصري", AtharSchool.BASRAN, listOf("عن الحسن", "قال الحسن")),
        AuthorityRule("قتادة", AtharSchool.BASRAN, listOf("عن قتاده", "قال قتاده")),
        AuthorityRule("الربيع بن أنس", AtharSchool.BASRAN, listOf("الربيع بن انس", "عن الربيع")),
        AuthorityRule("ابن سيرين", AtharSchool.BASRAN, listOf("ابن سيرين")),
        // سائر السلف
        AuthorityRule("الضحاك", AtharSchool.SALAF_GENERAL, listOf("عن الضحاك", "قال الضحاك")),
        AuthorityRule("أبو الدرداء", AtharSchool.SALAF_GENERAL, listOf("ابي الدرداء", "ابو الدرداء")),
        AuthorityRule("مقاتل", AtharSchool.SALAF_GENERAL, listOf("مقاتل بن حيان", "قال مقاتل")),
        AuthorityRule("أبو هريرة", AtharSchool.SALAF_GENERAL, listOf("ابي هريره", "ابو هريره")),
        AuthorityRule("عائشة رضي الله عنها", AtharSchool.SALAF_GENERAL, listOf("عن عائشه", "قالت عائشه")),
        AuthorityRule("عمر بن الخطاب", AtharSchool.SALAF_GENERAL, listOf("عمر بن الخطاب"))
    )

    private val ISNAD_STARTERS = listOf(
        "حدثنا", "حدثني", "اخبرنا", "اخبرني", "انبانا", "ثنا", "نا ", "وروي عن", "روي عن", "به عن"
    )

    private val TARJIH_MARKERS = listOf(
        "اولي الاقوال", "الصواب من القول", "والصواب عندي", "واولي التاويلين", "واولي التاويلات",
        "قال ابو جعفر والصواب", "والقول الذي هو اولي"
    )

    fun extract(
        asbabNuzulText: String?,
        tabariText: String?,
        ibnAbiHatimText: String?,
        baghawiText: String?,
        maxNarrations: Int = 12
    ): AtharDossier {
        val narrations = ArrayList<ExtractedAtharItem>()
        val seenKeys = HashSet<String>()

        fun addFromSource(sourceTitle: String, rawText: String?, defaultDomain: String? = null) {
            if (rawText.isNullOrBlank()) return
            val paragraphs = splitIntoCandidateUnits(rawText)
            for (para in paragraphs) {
                if (narrations.size >= maxNarrations) break
                val norm = ArabicNormalizer.normalizeForSearch(para)
                val hasIsnad = ISNAD_STARTERS.any { norm.contains(it) }
                val authority = detectAuthority(norm)
                if (!hasIsnad && authority == null) continue
                if (para.length < 30) continue

                val (isnad, matn) = splitIsnadAndMatn(para)
                val dedupeKey = ArabicNormalizer.normalizeForSearch((matn.ifBlank { para }).take(55))
                if (dedupeKey.length < 12 || !seenKeys.add(dedupeKey)) continue

                val domain = defaultDomain ?: classifyWorkDomain(norm)
                narrations.add(
                    ExtractedAtharItem(
                        sourceBookTitle = sourceTitle,
                        school = authority?.school ?: AtharSchool.SALAF_GENERAL,
                        authorityName = authority?.displayName ?: "أثر مسند عن السلف",
                        workDomainAr = domain,
                        isnadChain = isnad,
                        matnText = matn.ifBlank { para },
                        fullRawText = para
                    )
                )
            }
        }

        // Priority: 1. Asbab al-Nuzul (with isnads), 2. Al-Tabari (all 114 surahs with full isnads!), 3. Ibn Abi Hatim, 4. Al-Baghawi
        addFromSource("أسباب النزول (الواحدي)", asbabNuzulText, defaultDomain = "سبب نزول وواقع")
        addFromSource("تفسير الطبري (جامع البيان)", tabariText)
        addFromSource("تفسير ابن أبي حاتم", ibnAbiHatimText)
        if (narrations.size < 4) {
            addFromSource("تفسير البغوي (معالم التنزيل)", baghawiText)
        }

        val tabariTarjih = extractTabariTarjih(tabariText)
        val schoolsFound = narrations.map { it.school }.distinct()

        return AtharDossier(
            asbabNuzulText = asbabNuzulText?.trim()?.ifBlank { null },
            tabariTarjih = tabariTarjih,
            narrations = narrations,
            schoolsFound = schoolsFound,
            baghawiSummary = baghawiText?.trim()?.ifBlank { null }
        )
    }

    private fun splitIntoCandidateUnits(raw: String): List<String> {
        val cleaned = raw.replace(Regex("\\(p-[٠-٩0-9]+\\)"), "").trim()
        // Split on newlines, Tabari bullet (⁕), or numbered narration brackets [١٢]
        return cleaned
            .split(Regex("\n+|⁕|(?=\\[[٠-٩0-9]+\\])"))
            .map { it.trim().trimStart('•', '-', '⁕').trim() }
            .filter { it.length >= 25 }
    }

    private fun detectAuthority(norm: String): AuthorityRule? {
        for (rule in AUTHORITIES) {
            if (rule.normalizedPatterns.any { norm.contains(it) }) {
                return rule
            }
        }
        return null
    }

    private fun classifyWorkDomain(norm: String): String = when {
        norm.contains("نزلت") || norm.contains("انزل") || norm.contains("سبب") -> "سبب نزول وواقع"
        norm.contains("يعني") || norm.contains("يقول") || norm.contains("معناه") || norm.contains("تفسير") -> "بيان مفردة ومعنى"
        else -> "ضبط فهم وسياق"
    }

    private fun splitIsnadAndMatn(text: String): Pair<String, String> {
        val norm = ArabicNormalizer.normalizeForSearch(text)
        val hasIsnad = ISNAD_STARTERS.any { norm.contains(it) }
        if (!hasIsnad) return "" to text

        // Look for the transition from Isnad chain into the Matn (usually ": " or "قال:" or "في قوله")
        val markers = listOf("قال:", "قال :", "يقول:", "يقول :", "في قوله تعالى:", "في قوله:", "قالت:", ":")
        var bestSplit = -1
        for (m in markers) {
            val idx = text.indexOf(m)
            if (idx in 22..(text.length * 3 / 4)) {
                // Make sure we're past at least one "عن" or "ثنا" or "حدثنا"
                val prefixNorm = ArabicNormalizer.normalizeForSearch(text.substring(0, idx))
                if (prefixNorm.contains("عن ") || prefixNorm.contains("ثنا") || prefixNorm.contains("حدثن") || prefixNorm.contains("اخبرن")) {
                    bestSplit = idx + m.length
                    break
                }
            }
        }
        return if (bestSplit in 20 until text.length - 8) {
            text.substring(0, bestSplit).trim() to text.substring(bestSplit).trim()
        } else {
            "" to text
        }
    }

    private fun extractTabariTarjih(tabariText: String?): String? {
        if (tabariText.isNullOrBlank()) return null
        val paragraphs = tabariText.split("\n").map { it.trim() }.filter { it.length > 35 }
        return paragraphs.firstOrNull { p ->
            val n = ArabicNormalizer.normalizeForSearch(p)
            TARJIH_MARKERS.any { n.contains(it) }
        }?.take(700)
    }
}
