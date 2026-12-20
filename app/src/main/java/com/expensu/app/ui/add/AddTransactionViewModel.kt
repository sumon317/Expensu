package com.expensu.app.ui.add

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.expensu.app.data.local.entity.AccountEntity
import com.expensu.app.data.local.entity.RecurringBillEntity
import com.expensu.app.data.local.entity.TransactionEntity
import com.expensu.app.data.local.entity.TransactionTemplateEntity
import com.expensu.app.data.repository.AccountRepository
import com.expensu.app.data.repository.PlanningRepository
import com.expensu.app.data.repository.RecurringRepository
import com.expensu.app.data.repository.SettingsRepository
import com.expensu.app.data.repository.TransactionRepository
import com.expensu.app.util.ExpressionEvaluator
import com.expensu.app.util.MoneyParser
import com.expensu.app.util.QuickExpenseParser
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddTransactionUiState(
    val type: String = "expense",
    val expressionInput: String = "",
    val evaluatedAmount: Double? = null,
    val currencyCode: String = "INR",
    val activeProfileId: Long = 1L,
    val category: String = "Food",
    val subCategory: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val place: String = "",
    val tagsCsv: String = "",
    val personName: String = "",
    val assetName: String = "",
    val isRefundable: Boolean = false,
    val refundedAmount: Double = 0.0,
    val paymentMethod: String = "UPI",
    val accountId: Long? = null,
    val toAccountId: Long? = null,
    val attachmentUri: String = "",
    val creditCardId: Long? = null,
    val quickPhrase: String = "",
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val targetMissing: Boolean = false,
    val amountError: String? = null,
    val message: String? = null,
    val autoSuggestion: AutoSuggestion? = null
)

/** Category/payment hint learned from a similar past transaction. */
data class AutoSuggestion(val category: String, val paymentMethod: String)

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    private val transactions: TransactionRepository,
    private val planningRepo: PlanningRepository,
    recurringRepo: RecurringRepository,
    settingsRepo: SettingsRepository,
    accountRepo: AccountRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val editingId: Long? = readTransactionId(savedStateHandle)
    private var historyCache: List<TransactionEntity> = emptyList()

    private val _uiState = MutableStateFlow(
        AddTransactionUiState(
            isEditing = editingId != null,
            isLoading = editingId != null
        )
    )
    val uiState: StateFlow<AddTransactionUiState> = _uiState.asStateFlow()

    val creditCards: StateFlow<List<RecurringBillEntity>> = recurringRepo.observeAll()
        .map { list -> list.filter { it.kind == "credit_card" && it.isActive } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val accounts: StateFlow<List<AccountEntity>> = accountRepo.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val templates: StateFlow<List<TransactionTemplateEntity>> = planningRepo.observeTemplates()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _saved = MutableStateFlow(false)
    val saved: StateFlow<Boolean> = _saved.asStateFlow()

    init {
        viewModelScope.launch {
            historyCache = transactions.observeAll().first()
        }
        viewModelScope.launch {
            settingsRepo.settingsFlow.collect { s ->
                _uiState.update { it.copy(currencyCode = s.currencyCode, activeProfileId = s.activeProfileId) }
            }
        }
        if (editingId != null) {
            viewModelScope.launch {
                try {
                    val tx = transactions.getById(editingId)
                    if (tx == null) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                targetMissing = true,
                                message = "Transaction no longer exists"
                            )
                        }
                    } else {
                        val formatted = ExpressionEvaluator.formatResult(tx.amount)
                        _uiState.update {
                            it.copy(
                                type = tx.type,
                                expressionInput = formatted,
                                evaluatedAmount = tx.amount,
                                category = tx.category,
                                subCategory = tx.subCategory,
                                dateMillis = tx.date,
                                note = tx.note,
                                place = tx.place,
                                tagsCsv = tx.tagsCsv,
                                personName = tx.personName,
                                assetName = tx.assetName,
                                isRefundable = tx.isRefundable,
                                refundedAmount = tx.refundedAmount,
                                paymentMethod = tx.paymentMethod,
                                accountId = tx.accountId,
                                toAccountId = tx.toAccountId,
                                attachmentUri = tx.attachmentUri,
                                creditCardId = tx.creditCardId,
                                isLoading = false
                            )
                        }
                    }
                } catch (c: CancellationException) {
                    throw c
                } catch (e: Exception) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            targetMissing = true,
                            message = "Could not load transaction: ${e.message}"
                        )
                    }
                }
            }
        }
    }

    fun applyDeepLinkPrefill(type: String?, amount: String?, category: String?, note: String?) {
        if (editingId != null) return
        val parsedAmt = amount?.let { MoneyParser.parse(it) }
        _uiState.update { state ->
            state.copy(
                type = when (type?.lowercase()) {
                    "income" -> "income"
                    "transfer" -> "transfer"
                    "expense" -> "expense"
                    else -> state.type
                },
                expressionInput = parsedAmt?.let { ExpressionEvaluator.formatResult(it) } ?: state.expressionInput,
                evaluatedAmount = parsedAmt ?: state.evaluatedAmount,
                category = category?.takeIf { it.isNotBlank() } ?: state.category,
                note = note?.takeIf { it.isNotBlank() } ?: state.note
            )
        }
    }

    fun onTypeChange(type: String) {
        _uiState.update { state ->
            val nextCategory = when {
                type == "transfer" -> "Transfer"
                type == "income" && (state.category == "Food" || state.category == "Transfer") -> "Salary"
                type == "expense" && (state.category == "Salary" || state.category == "Transfer") -> "Food"
                else -> state.category
            }
            state.copy(type = type, category = nextCategory, subCategory = "", amountError = null)
        }
    }

    fun onQuickPhraseChange(text: String) {
        _uiState.update { it.copy(quickPhrase = text) }
    }

    fun applyQuickPhrase(overridePhrase: String? = null) {
        val raw = overridePhrase ?: _uiState.value.quickPhrase
        val parsed = QuickExpenseParser.parse(raw)
        _uiState.update { state ->
            val expr = parsed.amount?.let { ExpressionEvaluator.formatResult(it) } ?: state.expressionInput
            state.copy(
                quickPhrase = raw,
                type = if (parsed.isIncome) "income" else state.type,
                expressionInput = expr,
                evaluatedAmount = parsed.amount ?: state.evaluatedAmount,
                category = parsed.category,
                place = parsed.place.ifBlank { state.place },
                note = parsed.note.ifBlank { state.note },
                amountError = null
            )
        }
    }

    fun applyTemplate(t: TransactionTemplateEntity) {
        _uiState.update { state ->
            state.copy(
                type = t.type,
                expressionInput = ExpressionEvaluator.formatResult(t.amount),
                evaluatedAmount = t.amount,
                category = t.category,
                subCategory = t.subCategory,
                paymentMethod = t.paymentMethod,
                accountId = t.accountId,
                toAccountId = t.toAccountId,
                note = t.note,
                place = t.place,
                tagsCsv = t.tagsCsv,
                amountError = null,
                message = "Applied template \"${t.name}\""
            )
        }
    }

    fun saveCurrentAsTemplate(templateName: String) {
        val clean = templateName.trim()
        val state = _uiState.value
        val amt = state.evaluatedAmount ?: ExpressionEvaluator.evaluate(state.expressionInput) ?: 0.0
        if (clean.isEmpty() || amt <= 0.0) {
            _uiState.update { it.copy(message = "Enter a template name and amount > 0") }
            return
        }
        viewModelScope.launch {
            planningRepo.upsertTemplate(
                TransactionTemplateEntity(
                    name = clean,
                    type = state.type,
                    amount = amt,
                    category = state.category,
                    subCategory = state.subCategory,
                    paymentMethod = state.paymentMethod,
                    accountId = state.accountId,
                    toAccountId = state.toAccountId,
                    note = state.note.trim(),
                    place = state.place.trim(),
                    tagsCsv = state.tagsCsv.trim(),
                    profileId = state.activeProfileId
                )
            )
            _uiState.update { it.copy(message = "Template \"$clean\" saved") }
        }
    }

    fun deleteTemplate(id: Long) {
        viewModelScope.launch { planningRepo.deleteTemplate(id) }
    }

    fun onKeypadPress(key: String) {
        _uiState.update { state ->
            if (key == "=") {
                val res = ExpressionEvaluator.evaluate(state.expressionInput)
                return@update if (res != null && res >= 0.0) {
                    state.copy(
                        expressionInput = ExpressionEvaluator.formatResult(res),
                        evaluatedAmount = res,
                        amountError = null
                    )
                } else state
            }
            val current = state.expressionInput
            val ops = setOf("+", "−", "×", "÷")
            val nextExpr = when {
                key in ops && current.isEmpty() -> ""
                key in ops && current.last().toString() in ops -> current.dropLast(1) + key
                key == "." && current.takeLastWhile { it.isDigit() || it == '.' }.contains('.') -> current
                else -> current + key
            }
            val evaluated = ExpressionEvaluator.evaluate(nextExpr) ?: MoneyParser.parse(nextExpr)
            state.copy(
                expressionInput = nextExpr,
                evaluatedAmount = evaluated,
                amountError = null
            )
        }
    }

    fun onBackspace() {
        _uiState.update { state ->
            val nextExpr = state.expressionInput.dropLast(1)
            val evaluated = ExpressionEvaluator.evaluate(nextExpr) ?: MoneyParser.parse(nextExpr)
            state.copy(expressionInput = nextExpr, evaluatedAmount = evaluated, amountError = null)
        }
    }

    fun onClearAmount() {
        _uiState.update { it.copy(expressionInput = "", evaluatedAmount = null, amountError = null) }
    }

    fun addQuickAmount(delta: Double) {
        _uiState.update { state ->
            val current = state.evaluatedAmount ?: ExpressionEvaluator.evaluate(state.expressionInput) ?: 0.0
            val next = current + delta
            state.copy(
                expressionInput = ExpressionEvaluator.formatResult(next),
                evaluatedAmount = next,
                amountError = null
            )
        }
    }

    fun onCategoryChange(cat: String) {
        _uiState.update { it.copy(category = cat, subCategory = "") }
    }

    fun onSubCategoryChange(sub: String) {
        _uiState.update { it.copy(subCategory = sub) }
    }

    fun onDateChange(dateMillis: Long) {
        _uiState.update { it.copy(dateMillis = dateMillis) }
    }

    fun onNoteChange(note: String) {
        _uiState.update { it.copy(note = note, autoSuggestion = suggestFor(note)) }
    }

    /** Applies the suggested category/payment method and clears the hint. */
    fun applyAutoSuggestion() {
        val s = _uiState.value.autoSuggestion ?: return
        _uiState.update {
            it.copy(category = s.category, paymentMethod = s.paymentMethod, autoSuggestion = null)
        }
    }

    private fun suggestFor(note: String): AutoSuggestion? {
        val q = note.trim().lowercase()
        if (q.length < 3) return null
        return historyCache
            .asSequence()
            .filter { it.type == "expense" && it.note.isNotBlank() && it.note.lowercase().contains(q) }
            .maxByOrNull { it.date }
            ?.let { AutoSuggestion(it.category, it.paymentMethod) }
    }

    fun onPlaceChange(place: String) {
        _uiState.update { it.copy(place = place) }
    }

    fun onTagsChange(tags: String) {
        _uiState.update { it.copy(tagsCsv = tags) }
    }

    fun onPersonChange(person: String) {
        _uiState.update { it.copy(personName = person) }
    }

    fun onAssetChange(asset: String) {
        _uiState.update { it.copy(assetName = asset) }
    }

    fun onRefundableChange(refundable: Boolean) {
        _uiState.update { it.copy(isRefundable = refundable) }
    }

    fun onPaymentMethodChange(method: String) {
        _uiState.update { state ->
            val selectedAccount = accounts.value.firstOrNull { it.id == state.accountId }
            state.copy(
                paymentMethod = method,
                accountId = if (selectedAccount?.type == method) state.accountId else null,
                creditCardId = if (method == "Card") state.creditCardId else null
            )
        }
    }

    fun onAccountSelected(account: AccountEntity?) {
        _uiState.update { state ->
            if (account == null) {
                state.copy(accountId = null)
            } else {
                state.copy(
                    accountId = account.id,
                    paymentMethod = account.type,
                    creditCardId = if (account.type == "Card") state.creditCardId else null
                )
            }
        }
    }

    fun onToAccountSelected(account: AccountEntity?) {
        _uiState.update { it.copy(toAccountId = account?.id) }
    }

    fun onCreditCardSelected(id: Long?) {
        _uiState.update { it.copy(creditCardId = id) }
    }

    fun onAttachmentPicked(uri: String) {
        _uiState.update { it.copy(attachmentUri = uri) }
    }

    fun dismissMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun save() {
        val state = _uiState.value
        if (state.targetMissing) {
            _uiState.update { it.copy(message = "Transaction no longer exists") }
            return
        }
        val amount = ExpressionEvaluator.evaluate(state.expressionInput)
            ?: MoneyParser.parse(state.expressionInput)
        if (amount == null || amount <= 0.0 || !amount.isFinite()) {
            _uiState.update { it.copy(amountError = "Enter an amount greater than 0") }
            return
        }
        if (state.type == "transfer" && (state.accountId == null || state.toAccountId == null || state.accountId == state.toAccountId)) {
            _uiState.update { it.copy(message = "Select two different accounts (From & To) for a transfer") }
            return
        }
        viewModelScope.launch {
            try {
                if (editingId != null && transactions.getById(editingId) == null) {
                    _uiState.update {
                        it.copy(targetMissing = true, message = "Transaction no longer exists")
                    }
                    return@launch
                }
                val tx = TransactionEntity(
                    id = editingId ?: 0L,
                    type = state.type,
                    amount = amount,
                    date = state.dateMillis,
                    category = if (state.type == "transfer") "Transfer" else state.category,
                    subCategory = state.subCategory.trim(),
                    note = state.note.trim(),
                    place = state.place.trim(),
                    tagsCsv = state.tagsCsv.trim(),
                    personName = state.personName.trim(),
                    assetName = state.assetName.trim(),
                    profileId = state.activeProfileId,
                    isRefundable = state.type == "expense" && state.isRefundable,
                    refundedAmount = if (state.type == "expense" && state.isRefundable) state.refundedAmount else 0.0,
                    paymentMethod = state.paymentMethod,
                    accountId = state.accountId,
                    toAccountId = if (state.type == "transfer") state.toAccountId else null,
                    attachmentUri = state.attachmentUri,
                    creditCardId = if (state.paymentMethod == "Card") state.creditCardId else null
                )
                transactions.upsert(tx)
                _saved.value = true
            } catch (c: CancellationException) {
                throw c
            } catch (e: Exception) {
                _uiState.update { it.copy(message = "Could not save: ${e.message}") }
            }
        }
    }

    private companion object {
        fun readTransactionId(handle: SavedStateHandle): Long? {
            val raw: Any? = handle.get<Any>("transactionId")
            val parsed = when (raw) {
                is Number -> raw.toLong()
                is String -> raw.toLongOrNull()
                else -> null
            }
            return parsed?.takeIf { it > 0L }
        }
    }
}
