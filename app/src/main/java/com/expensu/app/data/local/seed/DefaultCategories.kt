package com.expensu.app.data.local.seed

import com.expensu.app.data.local.entity.CategoryEntity

/**
 * Default categories seeded on first run.
 * icon = stable string key (mapped to Material icons in UI).
 * color = ARGB Long (0xFF...).
 */
object DefaultCategories {
    val ALL: List<CategoryEntity> = listOf(
        CategoryEntity(name = "Food", icon = "restaurant", color = 0xFFE57373, type = "expense"),
        CategoryEntity(name = "Transport", icon = "directions_bus", color = 0xFF64B5F6, type = "expense"),
        CategoryEntity(name = "Rent", icon = "home", color = 0xFFBA68C8, type = "expense"),
        CategoryEntity(name = "Shopping", icon = "shopping_cart", color = 0xFFFFB74D, type = "expense"),
        CategoryEntity(name = "Health", icon = "favorite", color = 0xFF4DB6AC, type = "expense"),
        CategoryEntity(name = "Utilities", icon = "bolt", color = 0xFFDCE775, type = "expense"),
        CategoryEntity(name = "Entertainment", icon = "movie", color = 0xFF7986CB, type = "expense"),
        CategoryEntity(name = "Salary", icon = "payments", color = 0xFF81C784, type = "income"),
        CategoryEntity(name = "Other", icon = "category", color = 0xFFB0BEC5, type = "both")
    )
}
