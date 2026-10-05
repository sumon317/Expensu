package com.expensu.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/** type in {expense, income, both}. icon = key/name, color = ARGB Long. */
@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val icon: String = "",
    val color: Long = 0L,
    val type: String = "expense"
)
