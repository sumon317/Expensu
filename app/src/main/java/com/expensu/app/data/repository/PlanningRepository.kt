package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.CategoryBudgetDao
import com.expensu.app.data.local.dao.ProfileDao
import com.expensu.app.data.local.dao.SavingsGoalDao
import com.expensu.app.data.local.dao.TransactionTemplateDao
import com.expensu.app.data.local.entity.CategoryBudgetEntity
import com.expensu.app.data.local.entity.ProfileEntity
import com.expensu.app.data.local.entity.SavingsGoalEntity
import com.expensu.app.data.local.entity.TransactionTemplateEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PlanningRepository @Inject constructor(
    private val categoryBudgetDao: CategoryBudgetDao,
    private val savingsGoalDao: SavingsGoalDao,
    private val templateDao: TransactionTemplateDao,
    private val profileDao: ProfileDao
) {
    fun observeCategoryBudgets(): Flow<List<CategoryBudgetEntity>> = categoryBudgetDao.observeActive()
    suspend fun upsertCategoryBudget(budget: CategoryBudgetEntity): Long = categoryBudgetDao.upsert(budget)
    suspend fun deleteCategoryBudget(id: Long) = categoryBudgetDao.deleteById(id)

    fun observeGoals(): Flow<List<SavingsGoalEntity>> = savingsGoalDao.observeAll()
    suspend fun upsertGoal(goal: SavingsGoalEntity): Long = savingsGoalDao.upsert(goal)
    suspend fun deleteGoal(id: Long) = savingsGoalDao.deleteById(id)
    suspend fun contributeToGoal(goalId: Long, delta: Double) {
        val goal = savingsGoalDao.getById(goalId) ?: return
        val newSaved = (goal.savedAmount + delta).coerceAtLeast(0.0)
        savingsGoalDao.upsert(
            goal.copy(
                savedAmount = newSaved,
                isCompleted = newSaved + 0.01 >= goal.targetAmount
            )
        )
    }

    fun observeTemplates(): Flow<List<TransactionTemplateEntity>> = templateDao.observeAll()
    suspend fun upsertTemplate(template: TransactionTemplateEntity): Long = templateDao.upsert(template)
    suspend fun deleteTemplate(id: Long) = templateDao.deleteById(id)

    fun observeProfiles(): Flow<List<ProfileEntity>> = profileDao.observeAll()
    suspend fun upsertProfile(profile: ProfileEntity): Long = profileDao.upsert(profile)
    suspend fun deleteProfile(id: Long) = profileDao.deleteById(id)
    suspend fun ensureDefaultProfile() {
        if (profileDao.getAllOnce().isEmpty()) {
            profileDao.upsert(
                ProfileEntity(
                    id = 1L,
                    name = "Personal",
                    emoji = "🏠",
                    currencyCode = "INR",
                    isDefault = true
                )
            )
        }
    }
}
