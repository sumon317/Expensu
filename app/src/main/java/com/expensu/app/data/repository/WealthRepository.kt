package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.InsurancePolicyDao
import com.expensu.app.data.local.dao.InvestmentDao
import com.expensu.app.data.local.entity.InsurancePolicyEntity
import com.expensu.app.data.local.entity.InvestmentEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WealthRepository @Inject constructor(
    private val investmentDao: InvestmentDao,
    private val insurancePolicyDao: InsurancePolicyDao
) {
    fun observeInvestments(): Flow<List<InvestmentEntity>> = investmentDao.observeAll()
    fun observeInvestment(id: Long): Flow<InvestmentEntity?> = investmentDao.observeById(id)
    suspend fun getInvestment(id: Long): InvestmentEntity? = investmentDao.getById(id)
    suspend fun upsertInvestment(item: InvestmentEntity): Long = investmentDao.upsert(item)
    suspend fun deleteInvestment(id: Long) = investmentDao.deleteById(id)

    fun observeInsurancePolicies(): Flow<List<InsurancePolicyEntity>> = insurancePolicyDao.observeAll()
    suspend fun upsertPolicy(policy: InsurancePolicyEntity): Long = insurancePolicyDao.upsert(policy)
    suspend fun deletePolicy(id: Long) = insurancePolicyDao.deleteById(id)
}
