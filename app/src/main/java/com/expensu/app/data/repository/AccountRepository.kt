package com.expensu.app.data.repository

import com.expensu.app.data.local.dao.AccountDao
import com.expensu.app.data.local.entity.AccountEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AccountRepository @Inject constructor(
    private val dao: AccountDao
) {
    fun observeAll(): Flow<List<AccountEntity>> = dao.observeAll()

    suspend fun getAllOnce(): List<AccountEntity> = dao.getAllOnce()

    suspend fun getById(id: Long): AccountEntity? = dao.getById(id)

    suspend fun upsert(account: AccountEntity): Long = dao.upsert(account)

    suspend fun deleteById(id: Long) = dao.deleteById(id)
}
