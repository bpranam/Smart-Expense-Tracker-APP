package com.example.data.preprocessing

import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseEntity
import com.example.data.model.PaymentMode
import java.util.Locale
import kotlin.math.roundToLong

data class PreprocessingReport(
    val totalRowsRead: Int,
    val validRecords: Int,
    val skippedInvalidRows: Int,
    val duplicatesRemoved: Int,
    val categoriesStandardized: Int,
    val cleanedExpenses: List<ExpenseEntity>
) {
    fun toPlainSummary(): String {
        return buildString {
            append("Added $validRecords clean entries")
            if (duplicatesRemoved > 0) append(" • $duplicatesRemoved duplicates removed")
            if (categoriesStandardized > 0) append(" • $categoriesStandardized categories fixed")
            if (skippedInvalidRows > 0) append(" • $skippedInvalidRows incomplete rows skipped")
        }
    }
}

class ExpensePreprocessor {

    fun cleanSingleExpense(
        dateRaw: String,
        amountRaw: String,
        categoryRaw: String,
        merchantRaw: String,
        paymentModeRaw: String,
        noteRaw: String = ""
    ): ExpenseEntity? {
        val cleanedAmount = parseAmount(amountRaw) ?: return null
        if (cleanedAmount <= 0.0) return null

        val dateIso = DateUtils.standardizeDateIso(dateRaw) ?: DateUtils.todayIso()
        val monthKey = DateUtils.extractMonthKey(dateIso)
        val (categoryEnum, _) = ExpenseCategory.fromRaw(categoryRaw)
        val paymentEnum = PaymentMode.fromRaw(paymentModeRaw)
        val merchant = merchantRaw.trim().replace(Regex("\\s+"), " ").ifEmpty {
            "${categoryEnum.displayName} Expense"
        }

        return ExpenseEntity(
            dateIso = dateIso,
            monthKey = monthKey,
            amount = cleanedAmount,
            category = categoryEnum.displayName,
            merchant = merchant,
            paymentMode = paymentEnum.displayName,
            note = noteRaw.trim()
        )
    }

    fun preprocessCsv(
        csvContent: String,
        existingExpenses: List<ExpenseEntity>
    ): PreprocessingReport {
        val lines = csvContent
            .replace("\r\n", "\n")
            .replace("\r", "\n")
            .split("\n")
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        if (lines.isEmpty()) {
            return PreprocessingReport(0, 0, 0, 0, 0, emptyList())
        }

        val existingKeys = existingExpenses.mapTo(HashSet()) { dedupeKey(it) }
        val seenInBatch = HashSet<String>()

        val firstCols = splitCsvLine(lines.first()).map { it.trim().lowercase() }
        val hasHeader = firstCols.any {
            it.contains("date") || it.contains("amount") || it.contains("category") || it.contains("merchant")
        }

        val headerMap = if (hasHeader) {
            buildHeaderIndexMap(firstCols)
        } else {
            mapOf("date" to 0, "amount" to 1, "category" to 2, "merchant" to 3, "payment" to 4, "note" to 5)
        }

        val dataLines = if (hasHeader) lines.drop(1) else lines
        var validCount = 0
        var skippedInvalid = 0
        var duplicatesRemoved = 0
        var categoriesFixed = 0
        val cleanedList = mutableListOf<ExpenseEntity>()

        for (line in dataLines) {
            val cols = splitCsvLine(line)
            if (cols.size < 2) {
                skippedInvalid++
                continue
            }

            val dateStr = cols.getOrNull(headerMap["date"] ?: 0)?.trim().orEmpty()
            val amountStr = cols.getOrNull(headerMap["amount"] ?: 1)?.trim().orEmpty()
            val categoryStr = cols.getOrNull(headerMap["category"] ?: 2)?.trim().orEmpty()
            val merchantStr = cols.getOrNull(headerMap["merchant"] ?: 3)?.trim().orEmpty()
            val paymentStr = cols.getOrNull(headerMap["payment"] ?: 4)?.trim().orEmpty()
            val noteStr = cols.getOrNull(headerMap["note"] ?: 5)?.trim().orEmpty()

            val dateIso = DateUtils.standardizeDateIso(dateStr)
            val amount = parseAmount(amountStr)
            if (dateIso == null || amount == null || amount <= 0.0) {
                skippedInvalid++
                continue
            }

            val (catEnum, wasCategoryStandardized) = ExpenseCategory.fromRaw(
                categoryStr.ifEmpty { "Other" }
            )
            if (wasCategoryStandardized) {
                categoriesFixed++
            }

            val paymentMode = PaymentMode.fromRaw(paymentStr.ifEmpty { "Cash" }).displayName
            val merchant = merchantStr.replace(Regex("\\s+"), " ").ifEmpty {
                "${catEnum.displayName} Purchase"
            }

            val entity = ExpenseEntity(
                dateIso = dateIso,
                monthKey = DateUtils.extractMonthKey(dateIso),
                amount = amount,
                category = catEnum.displayName,
                merchant = merchant,
                paymentMode = paymentMode,
                note = noteStr
            )

            val key = dedupeKey(entity)
            if (existingKeys.contains(key) || seenInBatch.contains(key)) {
                duplicatesRemoved++
                continue
            }

            seenInBatch.add(key)
            cleanedList.add(entity)
            validCount++
        }

        return PreprocessingReport(
            totalRowsRead = dataLines.size,
            validRecords = validCount,
            skippedInvalidRows = skippedInvalid,
            duplicatesRemoved = duplicatesRemoved,
            categoriesStandardized = categoriesFixed,
            cleanedExpenses = cleanedList
        )
    }

    fun parseAmount(raw: String): Double? {
        val cleaned = raw
            .replace("₹", "")
            .replace("Rs.", "", ignoreCase = true)
            .replace("Rs", "", ignoreCase = true)
            .replace("INR", "", ignoreCase = true)
            .replace(",", "")
            .trim()
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (!parsed.isFinite() || parsed <= 0.0) return null
        return (parsed * 100.0).roundToLong() / 100.0
    }

    private fun dedupeKey(e: ExpenseEntity): String {
        val roundedAmt = (e.amount * 100.0).roundToLong()
        return "${e.dateIso}|$roundedAmt|${e.category.lowercase(Locale.US)}|${e.merchant.trim().lowercase(Locale.US)}|${e.paymentMode.lowercase(Locale.US)}"
    }

    private fun buildHeaderIndexMap(headers: List<String>): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        headers.forEachIndexed { idx, h ->
            when {
                h.contains("date") -> map.putIfAbsent("date", idx)
                h.contains("amount") || h.contains("cost") || h.contains("price") || h.contains("spent") -> map.putIfAbsent("amount", idx)
                h.contains("cat") -> map.putIfAbsent("category", idx)
                h.contains("merchant") || h.contains("desc") || h.contains("shop") || h.contains("item") || h.contains("title") -> map.putIfAbsent("merchant", idx)
                h.contains("pay") || h.contains("mode") || h.contains("method") -> map.putIfAbsent("payment", idx)
                h.contains("note") || h.contains("remark") -> map.putIfAbsent("note", idx)
            }
        }
        return map
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        result.add(current.toString())
        return result
    }
}
