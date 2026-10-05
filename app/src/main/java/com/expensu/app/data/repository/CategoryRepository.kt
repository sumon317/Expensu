package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.CategoryDao
import com.expensu.app.data.local.entity.CategoryEntity
import com.expensu.app.data.local.seed.DefaultCategories
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CategoryRepository @Inject constructor(
    private val dao: CategoryDao
) {
    fun observeAll(): Flow<List<CategoryEntity>> = dao.observeAll()

    fun observeByType(type: String): Flow<List<CategoryEntity>> = dao.observeByType(type)

    suspend fun getById(id: Long): CategoryEntity? = dao.getById(id)

    suspend fun upsert(category: CategoryEntity): Long = dao.upsert(category)

    /** Insert defaults if the table is empty. Safe to call on every app start. */
    suspend fun ensureSeeded() {
        if (dao.count() == 0) {
            dao.insertAll(DefaultCategories.ALL)
        }
    }
}
