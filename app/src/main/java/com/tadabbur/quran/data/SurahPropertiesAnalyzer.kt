package com.tadabbur.quran.data

import com.tadabbur.quran.model.Ayah
import com.tadabbur.quran.model.QuranDataset
import com.tadabbur.quran.model.Surah

data class SurahPropertiesReport(
    val surah: Surah,
    val repeatedKeywords: List<Pair<String, Int>>,
    val uniqueWords: List<String>,
    val interrogativeAyahs: List<Ayah>,
    val openingAyah: Ayah?,
    val closingAyah: Ayah?,
    val nuzulContextGuide: String,
    val suggestedConcernsPrompt: String
)

/**
 * Computes authentic, data-driven «خواص السورة الاجتهادية» directly from the Uthmani Quran text,
 * implementing Dr. Ahmed Abdelmoneim's method (e.g. repeated thematic words like «الرحمن» in Maryam,
 * unique vocabulary «فرائد السورة», interrogative verse count like the questions in Al-Mulk,
 * opening/closing symmetry, and Meccan vs Medinan Seerah context).
 */
object SurahPropertiesAnalyzer {

    private val STOP_WORDS = setOf(
        "من", "في", "علي", "على", "الي", "إلى", "عن", "مع", "ما", "لا", "ان", "إن", "أن",
        "الا", "إلا", "اذا", "إذا", "اذ", "إذ", "او", "أو", "ثم", "بل", "قد", "لم", "لن",
        "لو", "لولا", "كي", "حتي", "حتى", "هل", "يا", "هو", "هي", "هم", "هن", "انت", "انتم",
        "انا", "نحن", "هذا", "هذه", "ذلك", "تلك", "اولئك", "الذي", "التي", "الذين", "اللاتي",
        "اللائي", "وما", "ولا", "وان", "فان", "بما", "فيها", "فيهم", "منهم", "منها", "منكم",
        "عليهم", "عليها", "عليكم", "اليه", "اليهم", "اليها", "اليكم", "لهم", "لكم", "لها",
        "له", "بهم", "بكم", "بها", "به", "فيه", "منه", "عليه", "عنه", "عنهم", "معهم",
        "كان", "كانوا", "كانت", "تكن", "يكون", "يكونوا", "قال", "قالوا", "قالت", "قل", "قلنا",
        "قول", "اني", "انهم", "انكم", "انه", "انها", "انا", "كل", "بعض", "غير", "عند", "بين",
        "قبل", "بعد", "فوق", "تحت", "دون", "حيث", "كما", "لكن", "ولكن", "فلا", "فما", "ولم",
        "ولن", "ولو", "واما", "اما", "ايها", "ياايها", "والذين", "للذين", "فالذين", "وهو",
        "وهم", "فهم", "وهي", "فانهم", "بانه", "بانهم", "وانهم", "وانكم", "وانا", "واني",
        "فانك", "انك", "لك", "عليك", "اليك", "منك", "بك", "فيك", "معك", "عندي", "لدي",
        "ولقد", "لقد", "وقد", "فقد", "وانت", "وانتم", "فانتم", "ومن", "فمن", "وفي", "وعلي",
        "والي", "وعن", "ولما", "لما", "فلما", "ايه", "اي", "شيء", "شيئا", "يوم", "اليوم",
        "الله", "لله", "بالله", "والله", "فالله", "تالله"
    )

    private val INTERROGATIVE_TOKENS = listOf(
        "افلا", "أفلا", "الم", "ألم", "اولم", "أولم", "هل", "افرايتم", "أفرأيتم",
        "كيف", "اين", "أين", "متي", "متى", "ايان", "أيان", "ماذا", "فباي", "فبأي",
        "افمن", "أفمن", "اليس", "أليس", "افحسبتم", "أفحسبتم", "افانت", "أفأنت",
        "اماذا", "فانّي", "فأني", "فانى", "ام لهم", "أم لهم", "ام خلقوا", "أم خلقوا",
        "ام من", "أم من", "ام امنتم", "أم أمنتم", "ام حسبتم", "أم حسبتم", "ام يقولون", "أم يقولون",
        "وما ادراك", "وما أدراك", "ما لكم", "مالكم", "لم تقولون", "لم تلبسون",
        "اتامرون", "أتأمرون", "اتدعون", "أتدعون", "االه مع الله", "أإله مع الله",
        "اانتم", "أأنتم", "امن هذا", "أمن هذا", "افلم", "أفلم", "اوكلما", "أوكلما",
        "اتجعل", "أتجعل", "اين شركاؤكم", "فالي اين", "فاين تذهبون", "فأين تذهبون"
    ).map { ArabicNormalizer.normalizeForSearch(it) }.distinct()

    private fun tokenize(simpleText: String): List<String> {
        val norm = ArabicNormalizer.normalizeForSearch(simpleText)
        return norm.split(" ")
            .map { it.trim() }
            .filter { it.length >= 3 && !STOP_WORDS.contains(it) }
    }

    fun analyze(surah: Surah, quran: QuranDataset): SurahPropertiesReport {
        val wordCountsInSurah = LinkedHashMap<String, Int>()
        val originalForms = HashMap<String, String>()

        for (ayah in surah.ayahs) {
            val simpleWords = ayah.textSimple.split(Regex("\\s+")).filter { it.isNotBlank() }
            for (rawW in simpleWords) {
                val normW = ArabicNormalizer.normalizeForSearch(rawW)
                if (normW.length >= 3 && !STOP_WORDS.contains(normW)) {
                    wordCountsInSurah[normW] = (wordCountsInSurah[normW] ?: 0) + 1
                    originalForms.putIfAbsent(normW, rawW.trim())
                }
            }
        }

        // Top repeated thematic keywords (appearing >= 2 times)
        val repeated = wordCountsInSurah.entries
            .filter { it.value >= 2 }
            .sortedByDescending { it.value }
            .take(10)
            .map { (norm, count) -> (originalForms[norm] ?: norm) to count }

        // Unique words («فرائد السورة»): words present in this Surah and nowhere else in the Quran
        val otherSurahWords = HashSet<String>(12000)
        for (other in quran.surahs) {
            if (other.number == surah.number) continue
            for (a in other.ayahs) {
                for (w in tokenize(a.textSimple)) {
                    otherSurahWords.add(w)
                }
            }
        }
        val unique = wordCountsInSurah.keys
            .filter { it.length >= 4 && !otherSurahWords.contains(it) }
            .map { originalForms[it] ?: it }
            .distinct()
            .take(14)

        // Interrogative verses (الأسئلة القرآنية في السورة)
        val questions = surah.ayahs.filter { ayah ->
            val norm = " " + ArabicNormalizer.normalizeForSearch(ayah.textSimple) + " "
            INTERROGATIVE_TOKENS.any { tok -> norm.contains(" $tok ") || norm.startsWith(" $tok") }
        }

        val isMeccan = surah.revelationType.equals("Meccan", ignoreCase = true)
        val nuzulGuide = if (isMeccan) {
            "سورة مكية (العهد المكي): كما نبّه د. أحمد عبد المنعم، يحتاج استشعار واقع النزول المكي لجهد أعمق لقلة تواريخه التفصيلية مقارنة بالمدني؛ فاستحضر أجواء الاستضعاف والوحدة ومواجهة الشبهات وتثبيت فؤاد النبي ﷺ والصحابة، واستعن بكتب السيرة المكية."
        } else {
            "سورة مدنية (العهد المدني): الأحداث والتواريخ المدنية غزيرة وموثّقة (الغزوات، بناء المجتمع الجديد، المنافقون، التشريعات)؛ فاربط مقاطع السورة بحركية السيرة وأسباب النزول لتستشعر الخلفية الدرامية والمشاعر النفسية للصحابة وقت النزول."
        }

        val concernPrompt = "اسأل نفسك قبل القراءة: ما الهمّ الحقيقي الذي أحمله اليوم وأبحث له عن هداية وشفاء في سورة ${surah.shortName}؟ (استفادتك من الآيات على قدر احتياجك لها)."

        return SurahPropertiesReport(
            surah = surah,
            repeatedKeywords = repeated,
            uniqueWords = unique,
            interrogativeAyahs = questions,
            openingAyah = surah.ayahs.firstOrNull(),
            closingAyah = surah.ayahs.lastOrNull(),
            nuzulContextGuide = nuzulGuide,
            suggestedConcernsPrompt = concernPrompt
        )
    }
}
