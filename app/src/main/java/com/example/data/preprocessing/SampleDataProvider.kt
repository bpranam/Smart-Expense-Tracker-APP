package com.example.data.preprocessing

import com.example.data.model.BudgetEntity
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseEntity

object SampleDataProvider {

    fun defaultBudgets(): List<BudgetEntity> {
        return ExpenseCategory.entries.map { cat ->
            BudgetEntity(
                category = cat.displayName,
                monthlyLimit = cat.defaultBudget
            )
        }
    }

    /**
     * Generates realistic 3-month sample expenses anchored relative to the current date
     * so K-means clusters, Apriori category associations, and Isolation Forest anomalies
     * all produce clear, meaningful patterns out of the box when requested.
     */
    fun generateSampleExpenses(): List<ExpenseEntity> {
        val rawRows = listOf(
            // Current month — Week 1 (Travel + Food + Farm & Work pattern)
            Triple(DateUtils.shiftMonthsFromToday(0, 2), 180.0, listOf("Food", "Annapurna Kirana", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(0, 2), 120.0, listOf("Travel", "KSRTC Village Bus", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(0, 3), 950.0, listOf("Farm & Work", "Kisan Agro Seeds", "UPI")),
            Triple(DateUtils.shiftMonthsFromToday(0, 3), 240.0, listOf("Food", "Fresh Vegetable Mandi", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(0, 4), 450.0, listOf("Bills", "MESCOM Electricity", "UPI")),

            // Current month — Week 2 (Travel + Food + Health)
            Triple(DateUtils.shiftMonthsFromToday(0, 8), 320.0, listOf("Travel", "HP Petrol Pump", "UPI")),
            Triple(DateUtils.shiftMonthsFromToday(0, 8), 210.0, listOf("Food", "Sri Ganesh Hotel", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(0, 9), 640.0, listOf("Health", "Gramin Medical Store", "UPI")),
            Triple(DateUtils.shiftMonthsFromToday(0, 10), 1150.0, listOf("Shopping", "Market Cloth Centre", "Card")),
            Triple(DateUtils.shiftMonthsFromToday(0, 10), 299.0, listOf("Bills", "Jio Mobile Recharge", "UPI")),

            // Current month — Week 3 (Farm & Work + Travel + Anomaly!)
            Triple(DateUtils.shiftMonthsFromToday(0, 15), 1400.0, listOf("Farm & Work", "Urea & Fertilizer Depot", "Bank")),
            Triple(DateUtils.shiftMonthsFromToday(0, 15), 260.0, listOf("Travel", "Auto Rickshaw Stand", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(0, 16), 310.0, listOf("Food", "Dairy Milk & Ration", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(0, 17), 9200.0, listOf("Farm & Work", "Krishi Tractor Pump Repair", "Bank")),

            // Current month — Recent days
            Triple(DateUtils.shiftDaysFromToday(-3), 160.0, listOf("Food", "Tea & Tiffin Stall", "Cash")),
            Triple(DateUtils.shiftDaysFromToday(-2), 540.0, listOf("Education", "Vidya Book House", "UPI")),
            Triple(DateUtils.shiftDaysFromToday(-1), 390.0, listOf("Food", "Weekly Haat Bazaar", "Cash")),
            Triple(DateUtils.shiftDaysFromToday(0), 150.0, listOf("Travel", "Bus Pass Top-up", "UPI")),

            // 1 Month ago — consistent weekly patterns
            Triple(DateUtils.shiftMonthsFromToday(-1, 3), 220.0, listOf("Food", "Annapurna Kirana", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(-1, 3), 190.0, listOf("Travel", "Fuel Station", "UPI")),
            Triple(DateUtils.shiftMonthsFromToday(-1, 5), 520.0, listOf("Bills", "Electricity & Water", "UPI")),
            Triple(DateUtils.shiftMonthsFromToday(-1, 6), 880.0, listOf("Shopping", "Home Utensils Store", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(-1, 11), 270.0, listOf("Food", "Grain & Rice Shop", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(-1, 11), 150.0, listOf("Travel", "Town Bus Fare", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(-1, 13), 1250.0, listOf("Farm & Work", "Tool Shed Hardware", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(-1, 19), 780.0, listOf("Education", "School Uniform & Copies", "UPI")),
            Triple(DateUtils.shiftMonthsFromToday(-1, 20), 210.0, listOf("Food", "Milk & Fruit Cart", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(-1, 22), 5400.0, listOf("Health", "City Clinic Checkup & Lab", "Card")),

            // 2 Months ago — baseline history
            Triple(DateUtils.shiftMonthsFromToday(-2, 4), 260.0, listOf("Food", "Ration Depot", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(-2, 4), 170.0, listOf("Travel", "Petrol Pump", "UPI")),
            Triple(DateUtils.shiftMonthsFromToday(-2, 7), 480.0, listOf("Bills", "Electricity Bill", "UPI")),
            Triple(DateUtils.shiftMonthsFromToday(-2, 9), 750.0, listOf("Shopping", "Festival Market", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(-2, 14), 1100.0, listOf("Farm & Work", "Pesticide & Sprayer", "UPI")),
            Triple(DateUtils.shiftMonthsFromToday(-2, 15), 230.0, listOf("Food", "Village Hotel Meals", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(-2, 15), 140.0, listOf("Travel", "Bus Ticket", "Cash")),
            Triple(DateUtils.shiftMonthsFromToday(-2, 23), 310.0, listOf("Bills", "Phone & DTH Recharge", "UPI")),
            Triple(DateUtils.shiftMonthsFromToday(-2, 25), 420.0, listOf("Health", "Ayurvedic Pharmacy", "Cash"))
        )

        return rawRows.map { (dateIso, amount, meta) ->
            ExpenseEntity(
                dateIso = dateIso,
                monthKey = DateUtils.extractMonthKey(dateIso),
                amount = amount,
                category = meta[0],
                merchant = meta[1],
                paymentMode = meta[2],
                note = "Sample record"
            )
        }
    }

    fun sampleCsvTemplate(): String {
        return buildString {
            appendLine("date,amount,category,merchant,payment_mode,note")
            appendLine("${DateUtils.todayIso()},250,Food,Kirana Store,Cash,Daily groceries")
            appendLine("${DateUtils.todayIso()},180,Travel,Petrol Pump,UPI,Two-wheeler fuel")
            appendLine("${DateUtils.shiftDaysFromToday(-1)},450,Bills,Electricity Board,UPI,Monthly bill")
            appendLine("${DateUtils.shiftDaysFromToday(-2)},1200,Farm & Work,Agro Seeds Center,Bank,Crop seeds")
        }
    }
}
