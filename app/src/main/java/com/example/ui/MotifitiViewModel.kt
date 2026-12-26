package com.example.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.ChecklistItem
import com.example.data.MotifitiConstants
import com.example.data.MotifitiStore
import com.example.data.MotifitiTab
import com.example.data.SavedListing
import com.example.data.VisitedPage
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class MotifitiUiState(
    val activeTab: MotifitiTab = MotifitiTab.EXPLORE,
    val currentUrl: String = MotifitiConstants.HOME_URL,
    val currentTitle: String = "Motifiti",
    val pageProgress: Int = 0,
    val isPageLoading: Boolean = true,
    val hasError: Boolean = false,
    val errorDescription: String? = null,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val savedListings: List<SavedListing> = emptyList(),
    val savedSearchQuery: String = "",
    val recentPages: List<VisitedPage> = emptyList(),
    val checklistItems: List<ChecklistItem> = MotifitiConstants.defaultChecklist(),
    val darkThemeOverride: Boolean? = null,
    val pendingLoadUrl: String? = null,
    val reloadNonce: Int = 0,
    val clearCacheNonce: Int = 0,
    val goBackNonce: Int = 0,
    val goForwardNonce: Int = 0,
    val snackbarMessage: String? = null,
) {
    val isCurrentPageSaved: Boolean
        get() = savedListings.any { normalizeUrl(it.url) == normalizeUrl(currentUrl) }

    val filteredSavedListings: List<SavedListing>
        get() {
            val q = savedSearchQuery.trim().lowercase()
            if (q.isEmpty()) return savedListings
            return savedListings.filter {
                it.title.lowercase().contains(q) || it.url.lowercase().contains(q)
            }
        }

    val checklistCompletedCount: Int
        get() = checklistItems.count { it.isChecked }
}

private fun normalizeUrl(raw: String): String =
    raw.trim().removeSuffix("/").lowercase()

class MotifitiViewModel(application: Application) : AndroidViewModel(application) {

    private val store = MotifitiStore(application.applicationContext)

    private val _uiState = MutableStateFlow(MotifitiUiState())
    val uiState: StateFlow<MotifitiUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            store.savedListingsFlow.collect { items ->
                _uiState.update { it.copy(savedListings = items) }
            }
        }
        viewModelScope.launch {
            store.recentPagesFlow.collect { pages ->
                _uiState.update { it.copy(recentPages = pages) }
            }
        }
        viewModelScope.launch {
            store.checklistItemsFlow.collect { items ->
                _uiState.update { it.copy(checklistItems = items) }
            }
        }
        viewModelScope.launch {
            store.darkThemeOverrideFlow.collect { override ->
                _uiState.update { it.copy(darkThemeOverride = override) }
            }
        }
    }

    fun selectTab(tab: MotifitiTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun onPageStarted(url: String) {
        _uiState.update {
            it.copy(
                currentUrl = url,
                isPageLoading = true,
                hasError = false,
                errorDescription = null,
            )
        }
    }

    fun onProgressChanged(progress: Int) {
        _uiState.update {
            it.copy(
                pageProgress = progress,
                isPageLoading = progress in 0..99,
            )
        }
    }

    fun onPageTitleChanged(title: String) {
        val cleaned = title.trim().ifBlank { "Motifiti" }
        _uiState.update { it.copy(currentTitle = cleaned) }
    }

    fun onPageFinished(url: String, title: String, canGoBack: Boolean, canGoForward: Boolean) {
        val cleanedTitle = title.trim().ifBlank { "Motifiti" }
        val wasError = _uiState.value.hasError
        _uiState.update {
            it.copy(
                currentUrl = url,
                currentTitle = cleanedTitle,
                isPageLoading = false,
                pageProgress = 100,
                canGoBack = canGoBack,
                canGoForward = canGoForward,
            )
        }
        val isErrorTitle = cleanedTitle.equals("Webpage not available", ignoreCase = true)
        if (!wasError && !isErrorTitle) {
            recordPageVisited(url, cleanedTitle)
        }
    }

    fun updateHistoryState(canGoBack: Boolean, canGoForward: Boolean) {
        _uiState.update { it.copy(canGoBack = canGoBack, canGoForward = canGoForward) }
    }

    fun onPageError(description: String?) {
        _uiState.update {
            it.copy(
                isPageLoading = false,
                hasError = true,
                errorDescription = description,
            )
        }
    }

    private fun recordPageVisited(url: String, title: String) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return
        val normalized = normalizeUrl(url)
        val current = _uiState.value.recentPages
        val updated = buildList {
            add(VisitedPage(url = url, title = title, visitedAtMillis = System.currentTimeMillis()))
            current.forEach { page ->
                if (normalizeUrl(page.url) != normalized) add(page)
            }
        }.take(MotifitiConstants.MAX_HISTORY_ITEMS)
        _uiState.update { it.copy(recentPages = updated) }
        viewModelScope.launch { store.saveRecentPages(updated) }
    }

    fun toggleSaveCurrentPage() {
        val state = _uiState.value
        val app = getApplication<Application>()
        if (!state.currentUrl.startsWith("https://") && !state.currentUrl.startsWith("http://")) {
            return
        }
        val normalized = normalizeUrl(state.currentUrl)
        val existing = state.savedListings.firstOrNull { normalizeUrl(it.url) == normalized }
        val updated: List<SavedListing>
        val message: String
        if (existing != null) {
            updated = state.savedListings.filterNot { normalizeUrl(it.url) == normalized }
            message = app.getString(R.string.saved_removed_toast)
        } else {
            val item = SavedListing(
                id = UUID.randomUUID().toString(),
                title = state.currentTitle.ifBlank { MotifitiConstants.DISPLAY_DOMAIN },
                url = state.currentUrl,
                savedAtMillis = System.currentTimeMillis(),
            )
            updated = listOf(item) + state.savedListings
            message = app.getString(R.string.saved_added_toast)
        }
        _uiState.update { it.copy(savedListings = updated, snackbarMessage = message) }
        viewModelScope.launch { store.saveListings(updated) }
    }

    fun removeSavedListing(id: String) {
        val updated = _uiState.value.savedListings.filterNot { it.id == id }
        val msg = getApplication<Application>().getString(R.string.saved_removed_toast)
        _uiState.update { it.copy(savedListings = updated, snackbarMessage = msg) }
        viewModelScope.launch { store.saveListings(updated) }
    }

    fun clearAllSaved() {
        _uiState.update { it.copy(savedListings = emptyList(), snackbarMessage = "Saved Garage cleared") }
        viewModelScope.launch { store.saveListings(emptyList()) }
    }

    fun onSavedSearchChange(query: String) {
        _uiState.update { it.copy(savedSearchQuery = query) }
    }

    fun openUrlInExplore(url: String) {
        _uiState.update {
            it.copy(
                activeTab = MotifitiTab.EXPLORE,
                pendingLoadUrl = url,
                hasError = false,
                errorDescription = null,
            )
        }
    }

    fun requestHome() {
        openUrlInExplore(MotifitiConstants.HOME_URL)
    }

    fun requestReload() {
        _uiState.update {
            it.copy(
                activeTab = MotifitiTab.EXPLORE,
                hasError = false,
                errorDescription = null,
                reloadNonce = it.reloadNonce + 1,
            )
        }
    }

    fun requestGoBack() {
        _uiState.update { it.copy(goBackNonce = it.goBackNonce + 1) }
    }

    fun requestGoForward() {
        _uiState.update { it.copy(goForwardNonce = it.goForwardNonce + 1) }
    }

    fun requestClearCache() {
        val msg = getApplication<Application>().getString(R.string.cache_cleared_toast)
        _uiState.update {
            it.copy(
                clearCacheNonce = it.clearCacheNonce + 1,
                snackbarMessage = msg,
            )
        }
    }

    fun consumePendingLoadUrl() {
        _uiState.update { it.copy(pendingLoadUrl = null) }
    }

    fun clearHistory() {
        _uiState.update { it.copy(recentPages = emptyList(), snackbarMessage = "Viewing history cleared") }
        viewModelScope.launch { store.saveRecentPages(emptyList()) }
    }

    fun toggleChecklistItem(id: String) {
        val updated = _uiState.value.checklistItems.map { item ->
            if (item.id == id) item.copy(isChecked = !item.isChecked) else item
        }
        _uiState.update { it.copy(checklistItems = updated) }
        viewModelScope.launch { store.saveChecklist(updated) }
    }

    fun addCustomChecklistItem(label: String) {
        val cleaned = label.trim()
        if (cleaned.isEmpty()) return
        val newItem = ChecklistItem(
            id = "custom_${UUID.randomUUID()}",
            category = "Custom",
            label = cleaned,
            isChecked = false,
            isCustom = true,
        )
        val updated = listOf(newItem) + _uiState.value.checklistItems
        _uiState.update { it.copy(checklistItems = updated) }
        viewModelScope.launch { store.saveChecklist(updated) }
    }

    fun removeChecklistItem(id: String) {
        val updated = _uiState.value.checklistItems.filterNot { it.id == id }
        _uiState.update { it.copy(checklistItems = updated) }
        viewModelScope.launch { store.saveChecklist(updated) }
    }

    fun resetChecklist() {
        val updated = _uiState.value.checklistItems.map { it.copy(isChecked = false) }
        val msg = getApplication<Application>().getString(R.string.checklist_reset_confirm)
        _uiState.update { it.copy(checklistItems = updated, snackbarMessage = msg) }
        viewModelScope.launch { store.saveChecklist(updated) }
    }

    fun setDarkTheme(enabled: Boolean) {
        _uiState.update { it.copy(darkThemeOverride = enabled) }
        viewModelScope.launch { store.setDarkThemeOverride(enabled) }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
