package com.example.domain

import com.example.data.ExpenseCategory

data class ParsedExpense(
    val rawText: String,
    val amount: Double?,
    val category: ExpenseCategory,
    val note: String,
    val wasAutoCategorized: Boolean
)

/**
 * Offline Arabic voice/text parser that extracts amounts (Western digits, Arabic-Indic digits,
 * or common spoken Arabic number words) and classifies expenses using keyword dictionaries.
 */
object ArabicExpenseParser {

    private val arabicDigitsMap = mapOf(
        '٠' to '0', '١' to '1', '٢' to '2', '٣' to '3', '٤' to '4',
        '٥' to '5', '٦' to '6', '٧' to '7', '٨' to '8', '٩' to '9',
        '۰' to '0', '۱' to '1', '۲' to '2', '۳' to '3', '۴' to '4',
        '۵' to '5', '۶' to '6', '۷' to '7', '۸' to '8', '۹' to '9',
        '٫' to '.', '،' to ' '
    )

    private val numericRegex = Regex("""(\d+(?:\.\d{1,2})?)""")

    private val foodKeywords = listOf(
        "طعام", "اكل", "اكلة", "غداء", "غدا", "عشاء", "عشا", "فطور", "افطار",
        "مطعم", "كافيه", "كافي", "مقهى", "قهوه", "قهوة", "شاي", "نسكافيه",
        "عصير", "ساندويش", "سندويش", "شاورما", "برجر", "بيتزا", "بقاله", "بقالة",
        "سوبرماركت", "سوبر ماركت", "تموينات", "ماركت", "مخبز", "خبز", "فرن",
        "حلا", "حلويات", "كيك", "دونات", "لحم", "دجاج", "سمك", "خضار", "فواكه",
        "فاكهه", "وجبه", "وجبة", "مشروب", "موية", "مويه", "ببسي", "بيبسي",
        "كولا", "رز", "مندي", "كبسه", "كبسة", "فول", "فلافل", "بوفيه", "مطبخ"
    )

    private val carKeywords = listOf(
        "سيارة", "سياره", "بنزين", "وقود", "بترول", "ديزل", "سولار",
        "تاكسي", "اوبر", "كريم", "بولت", "توصيل", "مشوار", "موقف", "مواقف",
        "غسيل", "مغسلة", "مغسله", "زيت", "صيانة", "صيانه", "ورشة", "ورشه",
        "كفر", "كفرات", "اطار", "اطارات", "ميكانيكي", "بطارية", "بطاريه",
        "قطع غيار", "باص", "حافله", "حافلة", "قطار", "مترو", "نقل", "اجرة",
        "اجره", "سفر", "تذكرة", "تذكره", "طيران", "مواصلات", "اويل", "بنشر"
    )

    private val billsKeywords = listOf(
        "فاتورة", "فاتوره", "فواتير", "كهرباء", "كهربا", "ماء", "مياه",
        "نت", "انترنت", "واي فاي", "جوال", "هاتف", "اتصالات", "رصيد",
        "باقة", "باقه", "شحن", "ايجار", "إيجار", "اجار", "اشتراك", "تامين",
        "تأمين", "قسط", "اقساط", "ضريبة", "ضريبه", "رسوم", "مخالفه", "مخالفة",
        "غاز", "مدرسة", "مدرسه", "جامعة", "جامعه", "روضة", "روضه", "علاج شهري",
        "ديون", "سداد", "تحويل", "بنك", "نتفليكس"
    )

    private val shoppingKeywords = listOf(
        "تسوق", "ملابس", "لبس", "قميص", "بنطلون", "فستان", "عباية", "عبايه",
        "ثوب", "شماغ", "حذاء", "جزمة", "جزمه", "شنطة", "شنطه", "حقيبة",
        "عطر", "عطور", "مكياج", "هدية", "هديه", "هدايا", "مول", "متجر",
        "سوق", "شريت", "اشتريت", "شراء", "مشتريات", "جهاز", "الكترونيات",
        "سماعة", "سماعه", "شاحن", "ساعة", "ساعه", "صيدلية", "صيدليه", "دواء",
        "علاج", "عيادة", "عياده", "مستشفى", "دكتور", "طبيب", "اثاث", "أثاث",
        "ادوات", "أدوات", "اغراض", "أغراض", "مكتبة", "مكتبه", "كتاب", "كتب",
        "مستلزمات", "اماكن", "امازون", "نون", "شي ان"
    )

    private val unitsMap = mapOf(
        "صفر" to 0.0,
        "واحد" to 1.0, "وحده" to 1.0, "واحدة" to 1.0,
        "اثنين" to 2.0, "اتنين" to 2.0, "اثنان" to 2.0, "ثنتين" to 2.0,
        "ثلاثه" to 3.0, "ثلاثة" to 3.0, "ثلاث" to 3.0, "تلاته" to 3.0,
        "اربعه" to 4.0, "اربعة" to 4.0, "اربع" to 4.0,
        "خمسه" to 5.0, "خمسة" to 5.0, "خمس" to 5.0,
        "سته" to 6.0, "ستة" to 6.0, "ست" to 6.0,
        "سبعه" to 7.0, "سبعة" to 7.0, "سبع" to 7.0,
        "ثمانيه" to 8.0, "ثمانية" to 8.0, "ثمان" to 8.0, "تمنيه" to 8.0,
        "تسعه" to 9.0, "تسعة" to 9.0, "تسع" to 9.0,
        "عشره" to 10.0, "عشرة" to 10.0, "عشر" to 10.0,
        "احداشر" to 11.0, "احد عشر" to 11.0, "حدعش" to 11.0,
        "اثناشر" to 12.0, "اثني عشر" to 12.0, "طعش" to 12.0,
        "ثلاثطعش" to 13.0, "ثلطعش" to 13.0,
        "اربعطعش" to 14.0,
        "خمسطعش" to 15.0, "خمسطاشر" to 15.0,
        "ستطعش" to 16.0,
        "سبعطعش" to 17.0,
        "ثمنطعش" to 18.0,
        "تسعطعش" to 19.0
    )

    private val tensMap = mapOf(
        "عشرين" to 20.0, "عشرون" to 20.0,
        "ثلاثين" to 30.0, "ثلاثون" to 30.0, "تلاتين" to 30.0,
        "اربعين" to 40.0, "اربعون" to 40.0,
        "خمسين" to 50.0, "خمسون" to 50.0,
        "ستين" to 60.0, "ستون" to 60.0,
        "سبعين" to 70.0, "سبعون" to 70.0,
        "ثمانين" to 80.0, "ثمانون" to 80.0, "تمانين" to 80.0,
        "تسعين" to 90.0, "تسعون" to 90.0
    )

    private val hundredsMap = mapOf(
        "ميه" to 100.0, "مية" to 100.0, "مئه" to 100.0, "مئة" to 100.0, "مايه" to 100.0, "مائة" to 100.0,
        "ميتين" to 200.0, "مئتين" to 200.0, "مائتين" to 200.0,
        "ثلاثميه" to 300.0, "ثلاثمئة" to 300.0, "تلاتميه" to 300.0,
        "اربعميه" to 400.0, "اربعمئة" to 400.0,
        "خمسميه" to 500.0, "خمسمئة" to 500.0,
        "ستميه" to 600.0, "ستمئة" to 600.0,
        "سبعميه" to 700.0, "سبعمئة" to 700.0,
        "ثمانميه" to 800.0, "ثمانمئة" to 800.0,
        "تسعميه" to 900.0, "تسعمئة" to 900.0
    )

    private val thousandsMap = mapOf(
        "الف" to 1000.0, "آلف" to 1000.0,
        "الفين" to 2000.0
    )

    private val fillerWords = setOf(
        "دفعت", "صرفت", "شريت", "اشتريت", "سجل", "سجلي", "اضف", "أضف",
        "ريال", "ريالات", "ر.س", "درهم", "دراهم", "جنيه", "دينار", "دولار", "يورو",
        "هللة", "هلله", "قرش", "فلس", "ب", "بـ", "على", "في", "من", "الى", "إلى", "عن", "مع", "لي"
    )

    fun parse(rawInput: String): ParsedExpense {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) {
            return ParsedExpense(
                rawText = "",
                amount = null,
                category = ExpenseCategory.OTHER,
                note = "",
                wasAutoCategorized = false
            )
        }

        val normalizedDigits = normalizeDigits(trimmed)
        val extractedAmount = extractAmount(normalizedDigits)
        val (category, matchedKeyword) = detectCategory(trimmed)
        val cleanNote = buildCleanNote(trimmed, normalizedDigits)

        return ParsedExpense(
            rawText = trimmed,
            amount = extractedAmount,
            category = category,
            note = cleanNote.ifBlank { trimmed },
            wasAutoCategorized = matchedKeyword
        )
    }

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(arabicDigitsMap[ch] ?: ch)
        }
        return sb.toString()
    }

    private fun normalizeArabic(input: String): String {
        return input
            .replace(Regex("[\u064B-\u065F\u0670]"), "") // Strip diacritics
            .replace('أ', 'ا')
            .replace('إ', 'ا')
            .replace('آ', 'ا')
            .replace('ة', 'ه')
            .replace('ى', 'ي')
            .lowercase()
    }

    private fun extractAmount(normalizedDigitsText: String): Double? {
        // 1. Check explicit digits (e.g. "45", "12.5", "بـ 120")
        val matches = numericRegex.findAll(normalizedDigitsText).toList()
        if (matches.isNotEmpty()) {
            val firstVal = matches.first().groupValues[1].toDoubleOrNull()
            if (firstVal != null && firstVal > 0.0) {
                var amount = firstVal
                val normalizedAr = normalizeArabic(normalizedDigitsText)
                // Handle "45 ريال و 50 هللة"
                if (matches.size >= 2 && (normalizedAr.contains("هلله") || normalizedAr.contains("قرش") || normalizedAr.contains("فلس"))) {
                    val subVal = matches[1].groupValues[1].toDoubleOrNull()
                    if (subVal != null && subVal in 1.0..99.0 && amount == amount.toInt().toDouble()) {
                        amount += subVal / 100.0
                    }
                } else if ((normalizedAr.contains("ونص") || normalizedAr.contains("ونصف")) && amount == amount.toInt().toDouble()) {
                    amount += 0.5
                } else if (normalizedAr.contains("وربع") && amount == amount.toInt().toDouble()) {
                    amount += 0.25
                }
                return amount
            }
        }

        // 2. Fallback: parse spoken Arabic number words
        val tokens = normalizeArabic(normalizedDigitsText)
            .split(Regex("""\s+|[،,.!?]+"""))
            .filter { it.isNotBlank() }

        var total = 0.0
        var foundWordNumber = false

        for (rawToken in tokens) {
            val token = if (rawToken.startsWith("و") && rawToken.length > 2) rawToken.substring(1) else rawToken
            when {
                thousandsMap.containsKey(token) -> {
                    total += thousandsMap.getValue(token)
                    foundWordNumber = true
                }
                hundredsMap.containsKey(token) -> {
                    total += hundredsMap.getValue(token)
                    foundWordNumber = true
                }
                tensMap.containsKey(token) -> {
                    total += tensMap.getValue(token)
                    foundWordNumber = true
                }
                unitsMap.containsKey(token) -> {
                    total += unitsMap.getValue(token)
                    foundWordNumber = true
                }
                token == "نص" || token == "نصف" -> {
                    if (foundWordNumber) {
                        total += 0.5
                    } else {
                        total = 0.5
                        foundWordNumber = true
                    }
                }
                token == "ربع" && foundWordNumber -> {
                    total += 0.25
                }
            }
        }

        return if (foundWordNumber && total > 0.0) total else null
    }

    private fun detectCategory(text: String): Pair<ExpenseCategory, Boolean> {
        val normalized = normalizeArabic(text)
        // Check most specific multi-word or single-word matches first
        fun matchesAny(keywords: List<String>): Boolean =
            keywords.any { keyword -> normalized.contains(normalizeArabic(keyword)) }

        return when {
            matchesAny(carKeywords) -> ExpenseCategory.CAR to true
            matchesAny(billsKeywords) -> ExpenseCategory.BILLS to true
            matchesAny(foodKeywords) -> ExpenseCategory.FOOD to true
            matchesAny(shoppingKeywords) -> ExpenseCategory.SHOPPING to true
            else -> ExpenseCategory.OTHER to false
        }
    }

    private fun buildCleanNote(rawText: String, normalizedDigitsText: String): String {
        val withoutNumbers = normalizedDigitsText
            .replace(Regex("""\bب[ـ\s]*\d+(?:\.\d{1,2})?\b"""), " ")
            .replace(Regex("""\d+(?:\.\d{1,2})?"""), " ")
        val words = withoutNumbers
            .split(Regex("""\s+"""))
            .filter { word ->
                val norm = normalizeArabic(word).trim(',', '.', '،', '!', '?')
                val withoutWaw = if (norm.startsWith("و") && norm.length > 2) norm.substring(1) else norm
                val isNumberWord = unitsMap.containsKey(norm) || unitsMap.containsKey(withoutWaw) ||
                    tensMap.containsKey(norm) || tensMap.containsKey(withoutWaw) ||
                    hundredsMap.containsKey(norm) || hundredsMap.containsKey(withoutWaw) ||
                    thousandsMap.containsKey(norm) || thousandsMap.containsKey(withoutWaw) ||
                    norm == "ونص" || norm == "ونصف" || norm == "وربع"
                norm.isNotBlank() &&
                    !fillerWords.contains(norm) &&
                    !isNumberWord
            }
        val joined = words.joinToString(" ").trim()
        return joined.ifBlank { rawText.trim() }
    }
}
