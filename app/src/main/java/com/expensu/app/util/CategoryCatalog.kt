package com.expensu.app.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.LocalGroceryStore
import androidx.compose.material.icons.rounded.MedicalServices
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class CategoryInfo(
    val name: String,
    val icon: ImageVector,
    val color: Color,
    val isIncomeDefault: Boolean = false
)

object CategoryCatalog {
    val all: List<CategoryInfo> = listOf(
        CategoryInfo("Food", Icons.Rounded.Restaurant, Color(0xFFD9643A)),
        CategoryInfo("Coffee", Icons.Rounded.Coffee, Color(0xFF8E5A38)),
        CategoryInfo("Groceries", Icons.Rounded.LocalGroceryStore, Color(0xFF3E8447)),
        CategoryInfo("Transport", Icons.Rounded.DirectionsCar, Color(0xFF346DB3)),
        CategoryInfo("Travel", Icons.Rounded.Flight, Color(0xFF28828A)),
        CategoryInfo("Stay", Icons.Rounded.Hotel, Color(0xFF6B53A3)),
        CategoryInfo("Bills", Icons.AutoMirrored.Rounded.ReceiptLong, Color(0xFFC2831F)),
        CategoryInfo("Shopping", Icons.Rounded.ShoppingBag, Color(0xFFBF4475)),
        CategoryInfo("Entertainment", Icons.Rounded.Movie, Color(0xFF7B4DA8)),
        CategoryInfo("Health", Icons.Rounded.MedicalServices, Color(0xFFC43F49)),
        CategoryInfo("Education", Icons.Rounded.School, Color(0xFF2D769E)),
        CategoryInfo("Gifts", Icons.Rounded.CardGiftcard, Color(0xFFD45982)),
        CategoryInfo("Group Split", Icons.Rounded.Group, Color(0xFF4758B8)),
        CategoryInfo("Salary", Icons.Rounded.AccountBalance, Color(0xFF1F7A3E), isIncomeDefault = true),
        CategoryInfo("Freelance", Icons.Rounded.Work, Color(0xFF2B7A78), isIncomeDefault = true),
        CategoryInfo("Investment", Icons.AutoMirrored.Rounded.TrendingUp, Color(0xFF3D7D3A), isIncomeDefault = true),
        CategoryInfo("General", Icons.Rounded.AttachMoney, Color(0xFF607066))
    )

    val expenseCategories: List<CategoryInfo> = all.filter { !it.isIncomeDefault }
    val incomeCategories: List<CategoryInfo> = all.filter { it.isIncomeDefault || it.name in listOf("Gifts", "General") }

    fun find(name: String?): CategoryInfo =
        all.firstOrNull { it.name.equals(name?.trim(), ignoreCase = true) } ?: all.last()
}
