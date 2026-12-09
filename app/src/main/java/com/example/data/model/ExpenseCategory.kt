package com.example.data.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Agriculture
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

enum class ExpenseCategory(
    val displayName: String,
    val simpleHint: String,
    val icon: ImageVector,
    val accentColor: Color,
    val defaultBudget: Double
) {
    FOOD(
        displayName = "Food",
        simpleHint = "Meals, tea, groceries",
        icon = Icons.Rounded.Restaurant,
        accentColor = Color(0xFFF15A22),
        defaultBudget = 5000.0
    ),
    TRAVEL(
        displayName = "Travel",
        simpleHint = "Bus, fuel, auto",
        icon = Icons.Rounded.DirectionsBus,
        accentColor = Color(0xFF1565C0),
        defaultBudget = 3000.0
    ),
    BILLS(
        displayName = "Bills",
        simpleHint = "Power, phone, water",
        icon = Icons.Rounded.ReceiptLong,
        accentColor = Color(0xFF0B2C5D),
        defaultBudget = 3500.0
    ),
    SHOPPING(
        displayName = "Shopping",
        simpleHint = "Clothes, market items",
        icon = Icons.Rounded.ShoppingBag,
        accentColor = Color(0xFF7C3AED),
        defaultBudget = 4000.0
    ),
    FARM_WORK(
        displayName = "Farm & Work",
        simpleHint = "Seeds, tools, wages",
        icon = Icons.Rounded.Agriculture,
        accentColor = Color(0xFF15803D),
        defaultBudget = 6000.0
    ),
    HEALTH(
        displayName = "Health",
        simpleHint = "Medicine, doctor",
        icon = Icons.Rounded.LocalHospital,
        accentColor = Color(0xFFDC2626),
        defaultBudget = 2500.0
    ),
    EDUCATION(
        displayName = "Education",
        simpleHint = "Books, school fees",
        icon = Icons.Rounded.School,
        accentColor = Color(0xFF0284C7),
        defaultBudget = 3000.0
    ),
    OTHER(
        displayName = "Other",
        simpleHint = "Daily misc needs",
        icon = Icons.Rounded.Category,
        accentColor = Color(0xFF475467),
        defaultBudget = 2000.0
    );

    companion object {
        fun fromRaw(raw: String): Pair<ExpenseCategory, Boolean> {
            val cleaned = raw.trim().lowercase()
            entries.firstOrNull { it.displayName.lowercase() == cleaned }?.let {
                val changed = raw.trim() != it.displayName
                return it to changed
            }
            val mapped = when {
                cleaned in setOf("food", "foods", "groceries", "grocery", "dining", "meal", "meals", "snacks", "tea", "kirana", "ration", "vegetables", "milk") -> FOOD
                cleaned in setOf("travel", "transport", "transportation", "bus", "train", "auto", "fuel", "petrol", "diesel", "taxi", "commute") -> TRAVEL
                cleaned in setOf("bill", "bills", "utilities", "utility", "electricity", "power", "water", "recharge", "mobile", "phone", "internet", "gas") -> BILLS
                cleaned in setOf("shopping", "shop", "clothes", "clothing", "market", "household", "electronics", "purchase") -> SHOPPING
                cleaned in setOf("farm", "farming", "farm & work", "agriculture", "seeds", "fertilizer", "tools", "work", "tractor", "labor", "labour") -> FARM_WORK
                cleaned in setOf("health", "medical", "medicine", "doctor", "hospital", "pharmacy", "clinic") -> HEALTH
                cleaned in setOf("education", "school", "college", "books", "book", "fees", "tuition", "stationery") -> EDUCATION
                else -> OTHER
            }
            return mapped to (raw.trim() != mapped.displayName)
        }
    }
}

enum class PaymentMode(
    val displayName: String,
    val shortHint: String
) {
    CASH("Cash", "Notes & coins"),
    UPI("UPI", "Phone / QR scan"),
    CARD("Card", "Debit / ATM card"),
    BANK_TRANSFER("Bank", "Account transfer");

    companion object {
        fun fromRaw(raw: String): PaymentMode {
            val cleaned = raw.trim().lowercase()
            return when {
                cleaned.contains("upi") || cleaned.contains("gpay") || cleaned.contains("phonepe") || cleaned.contains("paytm") || cleaned.contains("qr") -> UPI
                cleaned.contains("card") || cleaned.contains("debit") || cleaned.contains("credit") || cleaned.contains("atm") -> CARD
                cleaned.contains("bank") || cleaned.contains("neft") || cleaned.contains("imps") || cleaned.contains("transfer") -> BANK_TRANSFER
                else -> CASH
            }
        }
    }
}
