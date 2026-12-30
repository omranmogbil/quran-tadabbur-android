package com.tadabbur.quran.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tadabbur.quran.data.ArabicNormalizer
import com.tadabbur.quran.data.AtharNarrationsExtractor
import com.tadabbur.quran.data.AtharSchool
import com.tadabbur.quran.data.BundledContent
import com.tadabbur.quran.data.SurahPropertiesAnalyzer
import com.tadabbur.quran.model.Ayah
import com.tadabbur.quran.model.AyahRange
import com.tadabbur.quran.model.Surah
import com.tadabbur.quran.model.TadabburPassage
import com.tadabbur.quran.ui.theme.TadabburColors

/**
 * Ready-made, automated 7-section Tadabbur Dossier built directly around Dr. Ahmed Abdelmoneim's
 * methodology («نحو منهجية مقترحة لمعايشة سورة من القرآن الكريم» — https://youtu.be/FD2pnGsMEcY):
 *
 *  ١. المعنى الإجمالي (المختصر + السعدي + تدبر وعمل)
 *  ٢. المفردة والتركيب والإعراب وتوجيه القراءات (غريب القرآن + الإعراب الميسر + القراءات)
 *  ٣. الأثر: روايات السلف وأسانيدهم ومدارسهم + ترجيح الطبري (الطبري + ابن أبي حاتم + أسباب النزول + البغوي)
 *  ٤. البلاغة والتناسب والوحدة الموضوعية (البقاعي + أبو السعود + ابن عاشور)
 *  ٥. واقع النزول وخواص الآية في سورتها (أسباب النزول + العهد المكي/المدني + خصائص السورة)
 *  ٦. الإسقاط الواقعي وواقع التلقي ومذهب التخلّق (الشعراوي/المنير/الشوكاني + أسئلة المعايشة العملية)
 *  ٧. محاضرات العلماء التي تتحدث عن هذه الآية تحديداً
 */
@Composable
fun IntegratedAyahTadabburDossier(
    surah: Surah,
    ayah: Ayah,
    comparedBooksMap: Map<String, TadabburPassage?>,
    isComparing: Boolean,
    isDark: Boolean,
    tadabburFontSizeSp: Float,
    content: BundledContent?,
    onOpenFullBook: (String) -> Unit,
    onAddJournal: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    if (isComparing && comparedBooksMap.isEmpty()) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.2.dp)
                Text(
                    text = "جاري تجهيز بطاقة التدبر المنهجي الكاملة (المجمل • المفردات • الأثر بالأسانيد • البلاغة • المعايشة)...",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        return
    }

    val mukhtasar = comparedBooksMap["mukhtasar"]?.text
    val saadi = comparedBooksMap["saadi"]?.text
    val tadabburAmal = comparedBooksMap["tadabbur_wa_amal"]?.text
    val gharib = comparedBooksMap["gharib"]?.text
    val irab = comparedBooksMap["irab_muyassar"]?.text
    val qiraat = comparedBooksMap["qiraat"]?.text
    val asbab = comparedBooksMap["asbab_nuzul"]?.text
    val tabari = comparedBooksMap["tabari"]?.text
    val ibnAbiHatim = comparedBooksMap["ibn_abi_hatim"]?.text
    val baghawi = comparedBooksMap["baghawi"]?.text
    val biqai = comparedBooksMap["biqai"]?.text
    val abiSuood = comparedBooksMap["abi_suood"]?.text
    val ibnAshur = comparedBooksMap["ibn_ashur"]?.text
    val shaarawi = comparedBooksMap["shaarawi"]?.text
    val munir = comparedBooksMap["munir"]?.text
    val shawkani = comparedBooksMap["shawkani"]?.text

    val atharDossier = remember(surah.number, ayah.numberInSurah, asbab, tabari, ibnAbiHatim, baghawi) {
        AtharNarrationsExtractor.extract(
            asbabNuzulText = asbab,
            tabariText = tabari,
            ibnAbiHatimText = ibnAbiHatim,
            baghawiText = baghawi,
            maxNarrations = 10
        )
    }

    val ayahLectures = remember(surah.number, ayah.numberInSurah, content) {
        content?.relevantLectures(listOf(AyahRange(surah.number, ayah.numberInSurah, ayah.numberInSurah)))
    }

    val surahReport = remember(surah.number, content) {
        content?.let { SurahPropertiesAnalyzer.analyze(surah, it.quran) }
    }

    val bodyStyle = MaterialTheme.typography.bodyMedium.copy(
        fontSize = tadabburFontSizeSp.sp,
        lineHeight = (tadabburFontSizeSp * 1.75f).sp
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ═══════════════════════════════════════════════════════════════════
        // ١. المعنى الإجمالي والوقفات التدبرية (الخطوة الأولى قبل التحليل)
        // ═══════════════════════════════════════════════════════════════════
        MethodologySectionCard(
            stepBadge = "١",
            title = "المعنى الإجمالي والوقفات التدبرية",
            subtitle = "الترتيب المنهجي: استيعاب المعنى المجمل أولاً (المختصر • السعدي • تدبر وعمل)",
            accentColor = TadabburColors.EmeraldPrimary,
            icon = Icons.Rounded.Lightbulb,
            isDark = isDark,
            initiallyExpanded = true
        ) {
            if (!mukhtasar.isNullOrBlank()) {
                LabeledSubBlock(
                    label = "المعنى المجمل (المختصر في التفسير)",
                    accent = TadabburColors.EmeraldPrimary,
                    text = mukhtasar,
                    bodyStyle = bodyStyle,
                    onOpenFull = { onOpenFullBook("mukhtasar") }
                )
            }
            if (!saadi.isNullOrBlank()) {
                ExpandableSubBlock(
                    label = "التفسير الإجمالي الإيماني (تفسير السعدي)",
                    accent = Color(0xFF2E7D5E),
                    text = saadi,
                    bodyStyle = bodyStyle,
                    defaultExpanded = mukhtasar.isNullOrBlank(),
                    onOpenFull = { onOpenFullBook("saadi") }
                )
            }
            if (!tadabburAmal.isNullOrBlank()) {
                ExpandableSubBlock(
                    label = "وقفات التدبر والعمل والتوجيهات (القرآن تدبر وعمل)",
                    accent = TadabburColors.EmeraldDark,
                    text = tadabburAmal,
                    bodyStyle = bodyStyle,
                    defaultExpanded = false,
                    onOpenFull = { onOpenFullBook("tadabbur_wa_amal") }
                )
            }
        }

        // ═══════════════════════════════════════════════════════════════════
        // ٢. المفردات والتركيب ولماذا استُخدمت هذه الكلمة دون غيرها؟
        // ═══════════════════════════════════════════════════════════════════
        MethodologySectionCard(
            stepBadge = "٢",
            title = "المفردات ولماذا استُخدمت هذه الكلمة؟",
            subtitle = "معنى اللفظة • الإعراب والمتعلقات • القراءات • أسرار اختيار الكلمة والصيغة",
            accentColor = Color(0xFF244E73),
            icon = Icons.Rounded.Translate,
            isDark = isDark,
            initiallyExpanded = true
        ) {
            if (!gharib.isNullOrBlank()) {
                LabeledSubBlock(
                    label = "معاني المفردات (الميسر في غريب القرآن)",
                    accent = Color(0xFF6B5B3E),
                    text = gharib,
                    bodyStyle = bodyStyle,
                    onOpenFull = { onOpenFullBook("gharib") }
                )
            } else {
                Text(
                    text = "• ألفاظ هذه الآية مألوفة واضحة؛ وتأمّل دقتها اللغوية في الإعراب والتحرير والتنوير أدناه.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!irab.isNullOrBlank()) {
                ExpandableSubBlock(
                    label = "التركيب النحوي وتعلّق الجمل (الإعراب الميسر)",
                    accent = Color(0xFF305673),
                    text = irab,
                    bodyStyle = bodyStyle,
                    defaultExpanded = true,
                    onOpenFull = { onOpenFullBook("irab_muyassar") }
                )
            }

            if (!ibnAshur.isNullOrBlank()) {
                ExpandableSubBlock(
                    label = "لماذا هذه الكلمة والصيغة؟ — التحليل اللغوي والبياني (ابن عاشور)",
                    accent = Color(0xFF244E73),
                    text = ibnAshur,
                    bodyStyle = bodyStyle,
                    defaultExpanded = false,
                    onOpenFull = { onOpenFullBook("ibn_ashur") }
                )
            }

            if (!qiraat.isNullOrBlank()) {
                ExpandableSubBlock(
                    label = "توجيه القراءات المتواترة (كل قراءة تزيد المعنى ثراءً)",
                    accent = Color(0xFF475C82),
                    text = qiraat,
                    bodyStyle = bodyStyle,
                    defaultExpanded = true,
                    onOpenFull = { onOpenFullBook("qiraat") }
                )
            }
        }

        // ═══════════════════════════════════════════════════════════════════
        // ٣. الأثر: روايات السلف وأسانيدهم ومدارسهم + ترجيح الإمام الطبري
        // ═══════════════════════════════════════════════════════════════════
        MethodologySectionCard(
            stepBadge = "٣",
            title = "الأثر: روايات السلف وأسانيدهم ومدارسهم",
            subtitle = "«كلام السلف ضبط لنا الفهم، وترك لنا الطريق واسعاً» (الطبري • ابن أبي حاتم • البغوي • الواحدي)",
            accentColor = Color(0xFF144B3B),
            icon = Icons.Rounded.AccountTree,
            isDark = isDark,
            initiallyExpanded = true
        ) {
            if (atharDossier.schoolsFound.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(atharDossier.schoolsFound) { sch ->
                        val scColor = TadabburColors.parseHex(sch.accentHex)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = scColor.copy(alpha = 0.16f),
                            border = BorderStroke(0.8.dp, scColor.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = sch.labelAr,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = scColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            // Al-Tabari's explicit preferred ruling («ترجيح الإمام الطبري»)
            if (!atharDossier.tabariTarjih.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TadabburColors.EmeraldPrimary.copy(alpha = if (isDark) 0.22f else 0.11f),
                    border = BorderStroke(1.dp, TadabburColors.EmeraldPrimary.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "✦ ترجيح الإمام الطبري (جامع البيان):",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = TadabburColors.EmeraldPrimary
                        )
                        Text(
                            text = atharDossier.tabariTarjih,
                            style = bodyStyle,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Individual Salaf Narrations with separated ISNAD (سند) and MATN (متن)!
            if (atharDossier.narrations.isNotEmpty()) {
                var showAllNarrations by remember(surah.number, ayah.numberInSurah) { mutableStateOf(false) }
                val visibleList = if (showAllNarrations) atharDossier.narrations else atharDossier.narrations.take(4)

                visibleList.forEachIndexed { idx, item ->
                    val schoolColor = TadabburColors.parseHex(item.school.accentHex)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.9.dp, schoolColor.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${ArabicNormalizer.toArabicDigits(idx + 1)}. ${item.authorityName} • ${item.school.labelAr}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = schoolColor,
                                    modifier = Modifier.weight(1f)
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = TadabburColors.GoldPrimary.copy(alpha = 0.2f)
                                ) {
                                    Text(
                                        text = item.workDomainAr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TadabburColors.GoldDark,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            if (item.isnadChain.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                ) {
                                    Text(
                                        text = "السند: ${item.isnadChain}",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontSize = (tadabburFontSizeSp - 2f).coerceAtLeast(12f).sp,
                                            lineHeight = ((tadabburFontSizeSp - 2f).coerceAtLeast(12f) * 1.55f).sp,
                                            fontStyle = FontStyle.Italic
                                        ),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }

                            Text(
                                text = item.matnText,
                                style = bodyStyle,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Text(
                                text = "المصدر: ${item.sourceBookTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (atharDossier.narrations.size > 4) {
                    TextButton(
                        onClick = { showAllNarrations = !showAllNarrations },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (showAllNarrations) "إخفاء بقية الروايات"
                            else "عرض جميع الروايات المسندة (${ArabicNormalizer.toArabicDigits(atharDossier.narrations.size)} رواية)"
                        )
                    }
                }
            } else if (!atharDossier.baghawiSummary.isNullOrBlank()) {
                LabeledSubBlock(
                    label = "الخلاصة الأثرية (تفسير البغوي)",
                    accent = Color(0xFF1E5B48),
                    text = atharDossier.baghawiSummary.take(900),
                    bodyStyle = bodyStyle,
                    onOpenFull = { onOpenFullBook("baghawi") }
                )
            }

            // Quick deep links to the full classical Athar books
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (!tabari.isNullOrBlank()) {
                    item {
                        AssistChip(onClick = { onOpenFullBook("tabari") }, label = { Text("نص الطبري كاملاً") })
                    }
                }
                if (!ibnAbiHatim.isNullOrBlank()) {
                    item {
                        AssistChip(onClick = { onOpenFullBook("ibn_abi_hatim") }, label = { Text("ابن أبي حاتم كاملاً") })
                    }
                }
                if (!baghawi.isNullOrBlank()) {
                    item {
                        AssistChip(onClick = { onOpenFullBook("baghawi") }, label = { Text("البغوي كاملاً") })
                    }
                }
            }
        }

        // ═══════════════════════════════════════════════════════════════════
        // ٤. البلاغة والتناسب والوحدة الموضوعية (البقاعي • أبو السعود • ابن عاشور)
        // ═══════════════════════════════════════════════════════════════════
        MethodologySectionCard(
            stepBadge = "٤",
            title = "البلاغة والتناسب والوحدة الموضوعية",
            subtitle = "الالتقاط البلاغي ثم التفسير بالسياق (البقاعي • أبو السعود • التحرير والتنوير)",
            accentColor = Color(0xFF5C4B8A),
            icon = Icons.Rounded.AutoAwesome,
            isDark = isDark,
            initiallyExpanded = false
        ) {
            if (!biqai.isNullOrBlank()) {
                ExpandableSubBlock(
                    label = "تناسب الآية مع ما قبلها ومقصد السورة (نظم الدرر للبقاعي)",
                    accent = Color(0xFF5C4B8A),
                    text = biqai,
                    bodyStyle = bodyStyle,
                    defaultExpanded = true,
                    onOpenFull = { onOpenFullBook("biqai") }
                )
            }
            if (!abiSuood.isNullOrBlank()) {
                ExpandableSubBlock(
                    label = "التحليل البلاغي والبياني (إرشاد العقل السليم لأبي السعود)",
                    accent = Color(0xFF5E4582),
                    text = abiSuood,
                    bodyStyle = bodyStyle,
                    defaultExpanded = false,
                    onOpenFull = { onOpenFullBook("abi_suood") }
                )
            }
            if (!ibnAshur.isNullOrBlank()) {
                ExpandableSubBlock(
                    label = "التحرير اللغوي والمقاصدي (التحرير والتنوير لابن عاشور)",
                    accent = Color(0xFF244E73),
                    text = ibnAshur,
                    bodyStyle = bodyStyle,
                    defaultExpanded = false,
                    onOpenFull = { onOpenFullBook("ibn_ashur") }
                )
            }
        }

        // ═══════════════════════════════════════════════════════════════════
        // ٥. جانب المعايشة (١): واقع النزول وخواص الآية في سورتها
        // ═══════════════════════════════════════════════════════════════════
        MethodologySectionCard(
            stepBadge = "٥",
            title = "واقع النزول وخواص الآية في سورتها",
            subtitle = "استحضار الخلفية الدرامية للسيرة النبوية وأسباب النزول وموقع الآية",
            accentColor = Color(0xFF8C4A2F),
            icon = Icons.Rounded.HistoryEdu,
            isDark = isDark,
            initiallyExpanded = !asbab.isNullOrBlank()
        ) {
            if (!asbab.isNullOrBlank()) {
                LabeledSubBlock(
                    label = "سبب النزول الوارد في هذه الآية (الواحدي)",
                    accent = Color(0xFF8C4A2F),
                    text = asbab,
                    bodyStyle = bodyStyle,
                    onOpenFull = { onOpenFullBook("asbab_nuzul") }
                )
            } else {
                Text(
                    text = "• لم يُنقل سبب نزول خاص لهذه الآية في أسباب النزول للواحدي؛ فتُعايَش من خلال السياق العام للعهد ${surah.revelationArabic} وسيرة النبي ﷺ والصحابة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (surahReport != null) {
                Text(
                    text = surahReport.nuzulContextGuide,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val isQuestionVerse = surahReport.interrogativeAyahs.any { it.numberInSurah == ayah.numberInSurah }
                val normAyah = ArabicNormalizer.normalizeForSearch(ayah.textSimple)
                val matchingKeywords = surahReport.repeatedKeywords.filter { (w, _) ->
                    normAyah.contains(ArabicNormalizer.normalizeForSearch(w))
                }
                val matchingUnique = surahReport.uniqueWords.filter { w ->
                    normAyah.contains(ArabicNormalizer.normalizeForSearch(w))
                }
                if (isQuestionVerse || matchingKeywords.isNotEmpty() || matchingUnique.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = TadabburColors.GoldPrimary.copy(alpha = 0.14f)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "✦ خواص اجتهادية في هذه الآية:",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = TadabburColors.GoldDark
                            )
                            if (isQuestionVerse) {
                                Text("• تحتوي هذه الآية على أسلوب استفهام قرآني يوقظ القلب والعقل.", style = MaterialTheme.typography.bodySmall)
                            }
                            if (matchingKeywords.isNotEmpty()) {
                                Text(
                                    text = "• تحوي ألفاظاً محورية متكررة في السورة: ${matchingKeywords.joinToString("، ") { "${it.first} (${ArabicNormalizer.toArabicDigits(it.second)})" }}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                            if (matchingUnique.isNotEmpty()) {
                                Text(
                                    text = "• تحوي فرائد انفردت بها سورة ${surah.shortName} في القرآن كله: ${matchingUnique.joinToString("، ")}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }

        // ═══════════════════════════════════════════════════════════════════
        // ٦. الهدايات الواقعية ومساعدك للتدبر الذاتي
        // ═══════════════════════════════════════════════════════════════════
        MethodologySectionCard(
            stepBadge = "٦",
            title = "الهدايات الواقعية ومساعدك للتدبر الذاتي",
            subtitle = "التدبر الحيّ للآية + أسئلة عملية تعينك إذا أردت أن تتدبر الآية بنفسك",
            accentColor = Color(0xFF9A5B25),
            icon = Icons.Rounded.SelfImprovement,
            isDark = isDark,
            initiallyExpanded = true
        ) {
            if (!shaarawi.isNullOrBlank()) {
                ExpandableSubBlock(
                    label = "خواطر الشيخ الشعراوي (التدبر الحيّ والواقع)",
                    accent = Color(0xFF9A5B25),
                    text = shaarawi,
                    bodyStyle = bodyStyle,
                    defaultExpanded = false,
                    onOpenFull = { onOpenFullBook("shaarawi") }
                )
            }
            if (!munir.isNullOrBlank()) {
                ExpandableSubBlock(
                    label = "فقه الحياة والهدايات (التفسير المنير)",
                    accent = Color(0xFFA67C2E),
                    text = munir,
                    bodyStyle = bodyStyle,
                    defaultExpanded = false,
                    onOpenFull = { onOpenFullBook("munir") }
                )
            }
            if (!shawkani.isNullOrBlank()) {
                ExpandableSubBlock(
                    label = "الجمع بين الرواية والدراية (فتح القدير للشوكاني)",
                    accent = Color(0xFF8A5A2B),
                    text = shawkani,
                    bodyStyle = bodyStyle,
                    defaultExpanded = false,
                    onOpenFull = { onOpenFullBook("shawkani") }
                )
            }

            // Interactive Self-Tadabbur Assistant Card («مساعدك للتدبر الذاتي»)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = TadabburColors.GoldPrimary.copy(alpha = 0.14f),
                border = BorderStroke(0.9.dp, TadabburColors.GoldDark.copy(alpha = 0.45f))
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "✦ مساعدك للتدبر الذاتي — تأمّل الآية بنفسك:",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = TadabburColors.GoldDark
                    )
                    Text("١. سرّ الكلمة: توقّف عند لفظة لفتت انتباهك في الآية — لماذا جاءت هذه الكلمة بصيغتها هذه دون مرادفها؟", style = MaterialTheme.typography.bodySmall)
                    Text("٢. خيط السياق: ما علاقة هذه الآية بالآية التي قبلها وبمقصد سورة ${surah.shortName}؟", style = MaterialTheme.typography.bodySmall)
                    Text("٣. واقع النزول والتلقي: كيف تلقّى الصحابة هذا الخطاب؟ وما الهمّ في حياتك اليوم الذي تعالجه الآية؟", style = MaterialTheme.typography.bodySmall)
                    Text("٤. العمل والتخلّق: ما الشعور القلبي أو السلوك العملي الذي أخرج به من هذه الآية في صلاتي ويومي؟", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onAddJournal,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("دوّن تدبرك الخاص وخطوتك العملية في الدفتر")
                    }
                }
            }
        }

        // ═══════════════════════════════════════════════════════════════════
        // ٧. محاضرات العلماء التي تتحدث عن هذه الآية تحديداً
        // ═══════════════════════════════════════════════════════════════════
        if (ayahLectures != null && !ayahLectures.isEmpty && content != null) {
            val scholarMap = remember(content.scholars) { content.scholars.associateBy { it.id } }
            val topLecs = remember(ayahLectures) { (ayahLectures.ayahSpecific + ayahLectures.wholeSurah).take(6) }

            MethodologySectionCard(
                stepBadge = "٧",
                title = "محاضرات تتناول هذه الآية تحديداً (${ArabicNormalizer.toArabicDigits(ayahLectures.total)})",
                subtitle = "روابط يوتيوب مباشرة للمشايخ والعلماء في تفسير وتدبر هذا الموضع فقط",
                accentColor = Color(0xFFB71C1C),
                icon = Icons.Rounded.OndemandVideo,
                isDark = isDark,
                initiallyExpanded = ayahLectures.ayahSpecific.isNotEmpty()
            ) {
                topLecs.forEach { lec ->
                    val sc = scholarMap[lec.scholarId]
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { openExternalYouTubeUrl(context, lec.youtubeUrl) },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircleFilled,
                                contentDescription = null,
                                tint = Color(0xFFD32F2F),
                                modifier = Modifier.size(28.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = buildString {
                                        append(sc?.shortName ?: lec.channel)
                                        if (!lec.isWholeSurah) {
                                            append(" • آية ${ArabicNormalizer.toArabicDigits(lec.fromAyah)}")
                                            if (lec.toAyah != lec.fromAyah) append("–${ArabicNormalizer.toArabicDigits(lec.toAyah)}")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = lec.title,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MethodologySectionCard(
    stepBadge: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    icon: ImageVector,
    isDark: Boolean,
    initiallyExpanded: Boolean,
    content: @Composable ColumnScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = TadabburColors.softTint(accentColor, isDark),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accentColor
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Text(
                            text = stepBadge,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = accentColor
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = accentColor
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
private fun LabeledSubBlock(
    label: String,
    accent: Color,
    text: String,
    bodyStyle: androidx.compose.ui.text.TextStyle,
    onOpenFull: () -> Unit
) {
    val previewLimit = 950
    var showFull by remember(text) { mutableStateOf(text.length <= previewLimit) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = onOpenFull,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Text("فتح الكتاب", style = MaterialTheme.typography.labelSmall)
                }
            }
            Text(
                text = if (showFull) text else text.take(previewLimit) + "…",
                style = bodyStyle,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (text.length > previewLimit) {
                TextButton(
                    onClick = { showFull = !showFull },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Text(if (showFull) "اختصار" else "قراءة النص كاملاً", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun ExpandableSubBlock(
    label: String,
    accent: Color,
    text: String,
    bodyStyle: androidx.compose.ui.text.TextStyle,
    defaultExpanded: Boolean,
    onOpenFull: () -> Unit
) {
    var open by remember(text) { mutableStateOf(defaultExpanded) }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { open = !open },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (open) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            AnimatedVisibility(visible = open) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    val limit = 950
                    var full by remember(text) { mutableStateOf(text.length <= limit) }
                    Text(
                        text = if (full) text else text.take(limit) + "…",
                        style = bodyStyle,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        if (text.length > limit) {
                            TextButton(
                                onClick = { full = !full },
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                            ) {
                                Text(if (full) "اختصار" else "قراءة المزيد", style = MaterialTheme.typography.labelSmall)
                            }
                        } else Spacer(Modifier.width(1.dp))
                        TextButton(
                            onClick = onOpenFull,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                        ) {
                            Text("فتح في وضع الكتب", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
