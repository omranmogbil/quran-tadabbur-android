package com.tadabbur.quran.model

import kotlinx.serialization.Serializable

/**
 * The 4 structured verse-level study stages derived directly from Dr. Ahmed Abdelmoneim's
 * lecture «نحو منهجية مقترحة لمعايشة سورة من القرآن الكريم» (https://youtu.be/FD2pnGsMEcY).
 */
@Serializable
enum class MethodologyStage(
    val shortTabAr: String,
    val titleAr: String,
    val subtitleAr: String
) {
    IJMALI(
        shortTabAr = "١. الإجمالي",
        titleAr = "التفسير الإجمالي (المجمل)",
        subtitleAr = "الخطوة الأولى قبل التحليل: استيعاب المعنى العام المحكم للآية والمقطع."
    ),
    ATHAR_NUZUL(
        shortTabAr = "٢. الأثر والنزول",
        titleAr = "الجانب الأثري وأسباب النزول",
        subtitleAr = "كلام السلف ضبط لنا الفهم وترك لنا الطريق واسعاً (مفردة • ضبط فهم • سبب نزول • قياس منضبط)."
    ),
    LANGUAGE_BALAGHA(
        shortTabAr = "٣. اللغة والبلاغة",
        titleAr = "المفردة والتركيب والبلاغة والقراءات",
        subtitleAr = "فهم المفردة وجذرها وصيغتها وحروفها ← التركيب النحوي والالتقاط البلاغي ← توجيه القراءات والتناسب."
    ),
    CONTEMPORARY_MUAYASHAH(
        shortTabAr = "٤. المتأخرة والمعايشة",
        titleAr = "التفاسير المتأخرة وواقع التلقي",
        subtitleAr = "المتأخرة الجامعة التي تعايش واقعنا + استشعار واقع النزول وصناعة الهموم والتخلّق العملي."
    );

    companion object {
        fun fromKey(key: String?): MethodologyStage = when (key?.uppercase()) {
            "IJMALI" -> IJMALI
            "ATHAR_NUZUL" -> ATHAR_NUZUL
            "LANGUAGE_BALAGHA" -> LANGUAGE_BALAGHA
            "CONTEMPORARY_MUAYASHAH" -> CONTEMPORARY_MUAYASHAH
            else -> IJMALI
        }
    }
}

/**
 * The 6 milestones of «مشروع معايشة سورة» — living with a single Surah until it becomes
 * part of one's flesh, blood, and character («مذهب التخلّق» — فريد الأنصاري).
 */
enum class SurahMilestone(
    val id: String,
    val stepNumber: Int,
    val pillarAr: String,
    val titleAr: String,
    val guidanceAr: String,
    val linkedStage: MethodologyStage
) {
    IJMALI_FIRST(
        id = "ijmali_first",
        stepNumber = 1,
        pillarAr = "الجانب العلمي • ١",
        titleAr = "التفسير الإجمالي أولاً",
        guidanceAr = "ابدأ بالمعنى الإجمالي للسورة ومقاطعها (المختصر / السعدي / تدبر وعمل) قبل الانتقال إلى التحليل والموضوعي.",
        linkedStage = MethodologyStage.IJMALI
    ),
    ATHAR_AND_ASBAB(
        id = "athar_and_asbab",
        stepNumber = 2,
        pillarAr = "الجانب العلمي • ٢",
        titleAr = "آثار السلف وأسباب النزول ومجال عملها",
        guidanceAr = "راجع مدارس السلف (مكة والمدينة والكوفة والبصرة) وأسباب النزول والطبري والبغوي وابن كثير؛ وميّز بين شرح المفردة وضبط الفهم والقياس المنضبط.",
        linkedStage = MethodologyStage.ATHAR_NUZUL
    ),
    LANGUAGE_AND_BALAGHA(
        id = "language_and_balagha",
        stepNumber = 3,
        pillarAr = "الجانب العلمي • ٣",
        titleAr = "المفردة والتركيب والحس البلاغي والقراءات",
        guidanceAr = "ثوّر المفردات (المعنى + الجذر + الصيغة + حروف الجر والعطف)، ثم افهم التركيب النحوي، ثم التقط اللمسة البلاغية وفسّرها بالسياق والحالة الشعورية، ووجّه القراءات.",
        linkedStage = MethodologyStage.LANGUAGE_BALAGHA
    ),
    TAFSIR_MAP_SURVEY(
        id = "tafsir_map_survey",
        stepNumber = 4,
        pillarAr = "الجانب العلمي • ٤",
        titleAr = "خريطة التفاسير (البلاغية والأندلسية والمتأخرة)",
        guidanceAr = "اجمع بين التناسب والبلاغة (البقاعي وأبو السعود والزمخشري) والأندلسية (ابن عطية والقرطبي وأبو حيان) والمتأخرة الجامعة (الشوكاني وابن عاشور والقاسمي والألوسي).",
        linkedStage = MethodologyStage.CONTEMPORARY_MUAYASHAH
    ),
    PROPERTIES_AND_NUZUL_REALITY(
        id = "properties_and_nuzul",
        stepNumber = 5,
        pillarAr = "جانب المعايشة • ٥",
        titleAr = "خواص السورة ومعايشة واقع النزول",
        guidanceAr = "تأمّل الخواص التوقيفية (الفضائل والآثار) والاجتهادية (فرائد الألفاظ، الأسئلة المتكررة، المطالع والخواتيم)، وعِش الخلفية الدرامية للسيرة النبوية ومشاعر الصحابة وقت النزول.",
        linkedStage = MethodologyStage.ATHAR_NUZUL
    ),
    REALITY_CONCERNS_AND_QIYAM(
        id = "reality_and_qiyam",
        stepNumber = 6,
        pillarAr = "جانب المعايشة • ٦",
        titleAr = "واقع التلقي وصناعة الهموم والتخلّق وقيام الليل",
        guidanceAr = "المعادلة: إنسان ممتلئ بالعلم والمشاعر + واقع حيّ وصناعة هموم + قيام الليل بالآيات. دوّن قضية السورة وهمومك العملية في دفتر التخلّق.",
        linkedStage = MethodologyStage.CONTEMPORARY_MUAYASHAH
    )
}

@Serializable
data class SurahStudyProgress(
    val surahNumber: Int,
    val completedMilestones: Set<String> = emptySet(),
    val personalConcern: String = "",
    val surahCentralIssue: String = "",
    val qiyamCount: Int = 0,
    val updatedAtMillis: Long = 0L
) {
    val progressFraction: Float
        get() = completedMilestones.size.toFloat() / SurahMilestone.entries.size.toFloat()
}

data class MethodologyReferenceBook(
    val title: String,
    val author: String,
    val categoryAr: String,
    val stage: MethodologyStage,
    val roleNote: String,
    val cautionNote: String? = null,
    val linkedTafsirBookId: String? = null
)

/**
 * Complete structured reference catalog from Dr. Ahmed Abdelmoneim's lecture
 * «نحو منهجية مقترحة لمعايشة سورة من القرآن الكريم» (https://youtu.be/FD2pnGsMEcY).
 */
object MethodologyCurriculum {
    const val REFERENCE_VIDEO_ID = "FD2pnGsMEcY"
    const val REFERENCE_VIDEO_URL = "https://www.youtube.com/watch?v=FD2pnGsMEcY"
    const val REFERENCE_VIDEO_TITLE = "نحو منهجية مقترحة لمعايشة سورة من القرآن الكريم"
    const val REFERENCE_SPEAKER = "د. أحمد عبد المنعم — قناة إنه القرآن"

    const val CORE_EQUATION = "إنسان (ممتلئ بالعلم والمشاعر) + واقع (اشتباك وصناعة هموم) + نص ثري (وقيام ليل) = معايشة حيّة وتخلّق بالقرآن"
    const val GOLDEN_ATHAR_RULE = "كلام السلف ضبط لنا الفهم، وترك لنا الطريق واسعاً"
    const val GOLDEN_BALANCE = "الموازنة بين حبس النص (إغلاق الفهم وتاريخية النص) وبين الجرأة على النص (التدبر بلا أدوات)"
    const val GOLDEN_ORDER = "الترتيب المنهجي الصحيح: ١) التفسير الإجمالي ← ٢) التفسير التحليلي ← ٣) التفسير الموضوعي (صياغة قضية السورة لا اختزالها في كلمة)"
    const val GOLDEN_NEED_RULE = "استفادتك من أي عبادة — ومن النص القرآني — على قدر احتياجك لها وهمومك التي تحملها"

    val referenceBooks: List<MethodologyReferenceBook> = listOf(
        // ─── ١. التفسير الإجمالي ───
        MethodologyReferenceBook(
            title = "المختصر في التفسير",
            author = "مركز تفسير للدراسات القرآنية",
            categoryAr = "التفسير الإجمالي (المجمل)",
            stage = MethodologyStage.IJMALI,
            roleNote = "تقديم المعنى الإجمالي السهل المنضبط لكل آية تمهيداً للغوص التحليلي.",
            linkedTafsirBookId = "mukhtasar"
        ),
        MethodologyReferenceBook(
            title = "تيسير الكريم الرحمن (تفسير السعدي)",
            author = "الشيخ عبد الرحمن بن ناصر السعدي",
            categoryAr = "التفسير الإجمالي (المجمل)",
            stage = MethodologyStage.IJMALI,
            roleNote = "جمع المقاطع في معنى إجمالي عذب وإيماني يفتح باب التدبر والتربية.",
            linkedTafsirBookId = "saadi"
        ),
        MethodologyReferenceBook(
            title = "القرآن تدبر وعمل",
            author = "مركز المنهاج (بإشراف أ.د. ناصر العمر)",
            categoryAr = "التدبر العملي والمقاطع",
            stage = MethodologyStage.IJMALI,
            roleNote = "ربط المقاطع بالوقفات التدبرية والعمل بالآيات والتوجيهات اليومية.",
            linkedTafsirBookId = "tadabbur_wa_amal"
        ),

        // ─── ٢. الجانب الأثري والمدارس والأسانيد وأسباب النزول ───
        MethodologyReferenceBook(
            title = "تفسير التابعين (عرض ودراسة مقارنة)",
            author = "د. محمد بن عبد الله الخضيري",
            categoryAr = "المدارس التفسيرية الأثرية",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "خاصة المجلد الأول: استقراء المدارس الأثرية الأربع (مكة، المدينة، الكوفة، البصرة) وشجرة التلاميذ."
        ),
        MethodologyReferenceBook(
            title = "المفسرون من الصحابة",
            author = "د. عبد الرحمن المشد",
            categoryAr = "المدارس التفسيرية الأثرية",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "التعريف بمدارس الصحابة (ابن عباس، ابن مسعود، علي، أُبي بن كعب) ونشأة التفسير."
        ),
        MethodologyReferenceBook(
            title = "جامع البيان عن تأويل آي القرآن (تفسير الطبري)",
            author = "الإمام محمد بن جرير الطبري",
            categoryAr = "التفاسير الأثرية (السرد مع الترجيح)",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "العُمدة الأولى: أوصى د. أحمد بإعطاء النفس وقتاً طويلاً لمعايشته وفقه لغته في الترجيح، مع مطالعة كتب منهجه (كد. نايف الزهراني).",
            linkedTafsirBookId = "tabari"
        ),
        MethodologyReferenceBook(
            title = "معالم التنزيل (تفسير البغوي)",
            author = "الإمام الحسين بن مسعود البغوي",
            categoryAr = "التفاسير الأثرية (السرد مع الترجيح)",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "تفسير أثري مهذّب يجمع الآثار مع التوجيه والاختيار المختصر المحكم.",
            linkedTafsirBookId = "baghawi"
        ),
        MethodologyReferenceBook(
            title = "تفسير القرآن العظيم (ابن كثير)",
            author = "الحافظ إسماعيل بن كثير",
            categoryAr = "التفاسير الأثرية (السرد مع الترجيح)",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "تفسير القرآن بالقرآن وبالسنة وبأقوال السلف مع الترجيح والتدعيم بالنصوص.",
            linkedTafsirBookId = "ibn_kathir"
        ),
        MethodologyReferenceBook(
            title = "تفسير ابن أبي حاتم",
            author = "الإمام عبد الرحمن بن أبي حاتم الرازي",
            categoryAr = "التفاسير الأثرية (السرد المجرد للآثار)",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "سرد الآثار المسندة عن السلف دون تدخل بالترجيح — مصدر أصيل لاستقراء المدارس.",
            linkedTafsirBookId = "ibn_abi_hatim"
        ),
        MethodologyReferenceBook(
            title = "الدر المنثور في التفسير بالمأثور",
            author = "الإمام جلال الدين السيوطي",
            categoryAr = "التفاسير الأثرية (السرد المجرد للآثار)",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "سرد موسوعي واسع ينقل آثاراً من مصادر لم تصل إلينا.",
            linkedTafsirBookId = "durr_manthur"
        ),
        MethodologyReferenceBook(
            title = "موسوعة التفسير بالمأثور",
            author = "مركز الدراسات والمعلومات القرآنية (بمعهد الإمام الشاطبي)",
            categoryAr = "التفاسير الأثرية المعاصرة",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "وفّرت جهداً عظيماً بجمع آثار السلف المرتبة والمخرجة في موضع واحد.",
            linkedTafsirBookId = "mathoor_enc"
        ),
        MethodologyReferenceBook(
            title = "التقرير في أسانيد التفسير",
            author = "الشيخ عبد العزيز الطريفي",
            categoryAr = "أسانيد التفاسير",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "كتاب متميز ومختصر لبناء الوعي بشجرة الأسانيد والفرق بين الراوي المفسر وروايته عن غيره."
        ),
        MethodologyReferenceBook(
            title = "اختلاف السلف في التفسير",
            author = "د. محمد سليمان (مدرسة أ.د. مساعد الطيار)",
            categoryAr = "أسانيد التفاسير ومناهج السلف",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "تحرير التعامل مع أسانيد التفسير وأسباب اختلاف السلف وتنوعه."
        ),
        MethodologyReferenceBook(
            title = "أسانيد نسخ التفسير والأسانيد المتكررة في التفسير",
            author = "د. عطية بن نوري آل خلف",
            categoryAr = "أسانيد التفاسير",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "دراسة معمقة لمسألة صحف ونسخ التفسير المتكررة (كصحيفة علي بن أبي طلحة وغيرها)."
        ),
        MethodologyReferenceBook(
            title = "العقائدية وتفسير النص القرآني (ص ١١٥–١١٧)",
            author = "د. ياسر المطرفي",
            categoryAr = "مجال عمل الآثار والتفريق بين الفهم والاستنباط",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "التفريق المنهجي بين تفسير المفردة وتفسير السياق التركيبي ومرحلة ما بعد التفسير (الاستنباط)."
        ),
        MethodologyReferenceBook(
            title = "المحرر في أسباب النزول + أسباب النزول للواحدي",
            author = "د. خالد المزيني / الإمام الواحدي",
            categoryAr = "أسباب النزول وفقهها",
            stage = MethodologyStage.ATHAR_NUZUL,
            roleNote = "تحرير أسباب النزول والترجيح بينها لاستحضار الخلفية الدرامية لنزول الآيات.",
            linkedTafsirBookId = "asbab_nuzul"
        ),

        // ─── ٣. الجانب اللغوي والبلاغي والنحوي والقراءات ───
        MethodologyReferenceBook(
            title = "مفردات ألفاظ القرآن الكريم",
            author = "الإمام الراغب الأصفهاني",
            categoryAr = "المفردة القرآنية والجذر",
            stage = MethodologyStage.LANGUAGE_BALAGHA,
            roleNote = "مرجع لا غنى عنه لتحقيق معاني الألفاظ والفروق الدقيقة بينها وعدم الترادف."
        ),
        MethodologyReferenceBook(
            title = "معجم مقاييس اللغة + لسان العرب + تهذيب الأزهري",
            author = "ابن فارس / ابن منظور / الأزهري",
            categoryAr = "الجذر الجامع والمعاجم اللغوية",
            stage = MethodologyStage.LANGUAGE_BALAGHA,
            roleNote = "استقصاء المعاني المعجمية للفظة والوصول إلى الجذر الجامع لكل اشتقاقاتها."
        ),
        MethodologyReferenceBook(
            title = "المعجم الاشتقاقي المؤصل لألفاظ القرآن الكريم",
            author = "د. محمد حسن حسن جبل",
            categoryAr = "المفردة والجذر الاشتقاقي",
            stage = MethodologyStage.LANGUAGE_BALAGHA,
            roleNote = "عمل معاصر مبدع في تأصيل الجذر الدلالي المحوري لكل لفظة قرآنية."
        ),
        MethodologyReferenceBook(
            title = "التحقيق في كلمات القرآن الكريم",
            author = "حسن المصطفوي",
            categoryAr = "المفردة القرآنية (مع تنبيه منهجي)",
            stage = MethodologyStage.LANGUAGE_BALAGHA,
            roleNote = "جهد لغوي واسع في الجذور القرآنية (١٤ مجلداً).",
            cautionNote = "تنبيه د. أحمد عبد المنعم: يُستفاد منه في البحث اللغوي المحض مع الحذر من أخطاء عقدية وتصوف وتشيع فيه."
        ),
        MethodologyReferenceBook(
            title = "معاني الأبنية في العربية",
            author = "أ.د. فاضل صالح السامرائي",
            categoryAr = "الصيغة ومعاني الأبنية الصرفية",
            stage = MethodologyStage.LANGUAGE_BALAGHA,
            roleNote = "كتيّب مبدع يكشف دلالة الصيغة الصرفية (فاعل/فعيل/تفعل، ضائق/ضيّق، المصدر والمشتق)."
        ),
        MethodologyReferenceBook(
            title = "من أسرار حروف الجر • وحروف العطف • والواو في الذكر الحكيم",
            author = "د. محمد الأمين الخضري",
            categoryAr = "معاني الحروف والتضمين",
            stage = MethodologyStage.LANGUAGE_BALAGHA,
            roleNote = "فهم أسرار حروف الجر والعطف وعدم التناوب وقضية التضمين البلاغي."
        ),
        MethodologyReferenceBook(
            title = "أسرار البلاغة ودلائل الإعجاز",
            author = "الإمام عبد القاهر الجرجاني",
            categoryAr = "صناعة الحس البلاغي والتركيب",
            stage = MethodologyStage.LANGUAGE_BALAGHA,
            roleNote = "الارتقاء من القواعد الجامدة إلى التذوق والالتقاط البلاغي ثم تفسيره بالسياق والحالة الشعورية."
        ),
        MethodologyReferenceBook(
            title = "دلائل التراكيب والمعاني وتطبيقات السور (الأحزاب، آل حم، محمد، الزمر)",
            author = "أ.د. محمد محمد أبو موسى",
            categoryAr = "البلاغة التطبيقية",
            stage = MethodologyStage.LANGUAGE_BALAGHA,
            roleNote = "ميزة نادرة: جمع بين التأصيل البلاغي والتطبيق العملي المباشر على سور القرآن."
        ),
        MethodologyReferenceBook(
            title = "إعراب القرآن الميسر + الدر المصون للسمين الحلبي + الطراز",
            author = "السمين الحلبي / يحيى العلوي",
            categoryAr = "النحو والإعراب والتركيب",
            stage = MethodologyStage.LANGUAGE_BALAGHA,
            roleNote = "ضبط المتعلقات والإعراب (مثل «في يوم» في سورة السجدة) والإنصاف بين أبي حيان والزمخشري.",
            linkedTafsirBookId = "irab_muyassar"
        ),
        MethodologyReferenceBook(
            title = "توجيه القراءات (الحجة لأبي علي الفارسي • الكشف لمكي بن أبي طالب • الموسوعة في القراءات)",
            author = "أبو علي الفارسي / مكي بن أبي طالب",
            categoryAr = "علم القراءات وتوجيهها",
            stage = MethodologyStage.LANGUAGE_BALAGHA,
            roleNote = "قاعدة: «تنزيل القراءتين منزلة الآيتين — تفيد معنى زائداً لا معنى مخالفاً».",
            linkedTafsirBookId = "qiraat"
        ),
        MethodologyReferenceBook(
            title = "المدارس البلاغية والتناسب الكبرى: الزمخشري (وحاشية الطيبي) ← البقاعي ← أبو السعود",
            author = "الزمخشري / البقاعي / أبو السعود / البيضاوي",
            categoryAr = "خريطة التفاسير البلاغية والتناسب",
            stage = MethodologyStage.LANGUAGE_BALAGHA,
            roleNote = "البقاعي أعمق من مجرد التناسب (فك المفردات والبلاغة الضمنية) وأبو السعود استصفى الزمخشري والبيضاوي.",
            cautionNote = "تنبيه د. أحمد: يُنتفع بمدرسة الكشاف في صناعة التذوق البلاغي مع التنبه للاعتزاليات ومراجعة حاشية الطيبي.",
            linkedTafsirBookId = "biqai"
        ),
        MethodologyReferenceBook(
            title = "المدرسة الأندلسية والمغربية: ابن عطية ← القرطبي ← أبو حيان ← السمين الحلبي ← ابن عادل",
            author = "ابن عطية / القرطبي / أبو حيان",
            categoryAr = "خريطة التفاسير (التفاسير المبثوثة)",
            stage = MethodologyStage.LANGUAGE_BALAGHA,
            roleNote = "فهم هذه الخريطة يوفّر الجهد؛ فكلام ابن عطية مبثوث في القرطبي وأبي حيان، وكلام الرازي والسمين مبثوث في اللباب.",
            linkedTafsirBookId = "ibn_atiyyah"
        ),

        // ─── ٤. التفاسير المتأخرة وخواص السورة وواقع النزول والتلقي ───
        MethodologyReferenceBook(
            title = "التحرير والتنوير",
            author = "الإمام محمد الطاهر بن عاشور",
            categoryAr = "التفاسير المتأخرة (بلاغة وإسقاطات واقعية)",
            stage = MethodologyStage.CONTEMPORARY_MUAYASHAH,
            roleNote = "إبداع لغوي وبلاغي ومقاصدي مع إسقاطات واقعية عميقة ومعاصرة.",
            linkedTafsirBookId = "ibn_ashur"
        ),
        MethodologyReferenceBook(
            title = "فتح القدير",
            author = "الإمام محمد بن علي الشوكاني",
            categoryAr = "التفاسير المتأخرة (الجامع بين الرواية والدراية)",
            stage = MethodologyStage.CONTEMPORARY_MUAYASHAH,
            roleNote = "مزج بين تفاسير الرواية (الطبري وابن أبي حاتم والسيوطي) وتفاسير الدراية (الزمخشري وأبي السعود).",
            linkedTafsirBookId = "shawkani"
        ),
        MethodologyReferenceBook(
            title = "محاسن التأويل",
            author = "الإمام جمال الدين القاسمي",
            categoryAr = "التفاسير المتأخرة (جامع المدارس)",
            stage = MethodologyStage.CONTEMPORARY_MUAYASHAH,
            roleNote = "خليط فريد جمع مدرسة ابن تيمية وابن القيم وأبي السعود مع استحضار الواقع.",
            linkedTafsirBookId = "qasimi"
        ),
        MethodologyReferenceBook(
            title = "روح المعاني",
            author = "الإمام شهاب الدين الألوسي",
            categoryAr = "التفاسير المتأخرة (الكنز الجامع)",
            stage = MethodologyStage.CONTEMPORARY_MUAYASHAH,
            roleNote = "لخّص وفصّل كلام المتقدمين فصار كنزاً جامعاً يوفر الجهد على المتدبر.",
            linkedTafsirBookId = "alusi"
        ),
        MethodologyReferenceBook(
            title = "في ظلال القرآن",
            author = "سيد قطب",
            categoryAr = "الاشتباك الواقعي والمعايشة",
            stage = MethodologyStage.CONTEMPORARY_MUAYASHAH,
            roleNote = "قوته في الاشتباك الحي مع الواقع والمشاعر الوجدانية الملتهبة وقضايا الاستضعاف.",
            cautionNote = "تنبيه د. أحمد: يُقرأ للمعايشة والواقع مع التنبه للملحوظات العقدية في بعض مواضع الأسماء والصفات وعدم الاكتفاء به عن الأدوات العلمية.",
            linkedTafsirBookId = "zilal"
        ),
        MethodologyReferenceBook(
            title = "معارج التفكر + قواعد التدبر الأمثل + الكتب الموضوعية (ظاهرة النفاق، أمثال القرآن، الهجرة)",
            author = "الشيخ عبد الرحمن حبنكة الميداني",
            categoryAr = "قواعد التدبر والقضايا القرآنية",
            stage = MethodologyStage.CONTEMPORARY_MUAYASHAH,
            roleNote = "أصّل قواعد التدبر ثم طبّقها، وكتبه المفردة في القضايا القرآنية قوية جداً وعميقة."
        ),
        MethodologyReferenceBook(
            title = "خواص سور القرآن الكريم + أفانين السورة القرآنية",
            author = "دار ابن الجوزي / د. توفيق زبادي",
            categoryAr = "خواص السورة (التوقيفية والاجتهادية)",
            stage = MethodologyStage.CONTEMPORARY_MUAYASHAH,
            roleNote = "اكتشاف ما تميزت به كل سورة: فضائلها الأثرية + فرائد ألفاظها وأسئلتها وقصصها ومطالعها."
        ),
        MethodologyReferenceBook(
            title = "السيرة النبوية في ضوء الهدايات القرآنية • السور القرآنية في حركية السيرة • سيرة الرسول من القرآن",
            author = "فخر الدين المحسي / أمير عبد الكريم / محمد عزت دروزة",
            categoryAr = "معايشة واقع النزول والسيرة",
            stage = MethodologyStage.CONTEMPORARY_MUAYASHAH,
            roleNote = "ربط الآيات المكية والمدنية بأحداث السيرة النبوية ومشاعر النبي ﷺ والصحابة."
        ),
        MethodologyReferenceBook(
            title = "منظومة الهجرة في القرآن • بناء الإيمان من خلال القرآن • تنزيل الآيات على الواقع • القرآن وماهية التغيير",
            author = "مجدي الهلالي / باحثون معاصرون",
            categoryAr = "واقع التلقي وصناعة الهموم والتنزيل المنضبط",
            stage = MethodologyStage.CONTEMPORARY_MUAYASHAH,
            roleNote = "كيف تصنع همومك الحية، وكيف نزّل السلف وابن تيمية والقرطبي الآيات على واقعهم بانضباط بلا ليّ لعنق النص."
        )
    )
}
