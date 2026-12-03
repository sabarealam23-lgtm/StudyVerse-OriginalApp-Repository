package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.model.CategoryCurriculumContent
import com.example.core.model.ServiceStatus
import com.example.core.model.StudyCategory
import com.example.core.model.StudyCategoryGroup
import com.example.data.repository.StudyCatalogRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StudyUiState(
    val searchQuery: String = "",
    val selectedGroup: StudyCategoryGroup = StudyCategoryGroup.ALL,
    val categories: List<StudyCategory> = emptyList(),
    val selectedCategoryForSheet: StudyCategory? = null,
    val contentSyncStatus: ServiceStatus,
    val selectedCategoryCurriculum: CategoryCurriculumContent? = null,
    val isSelectedCategoryFirestoreSupported: Boolean = false,
    val isLoadingCurriculum: Boolean = false,
    val curriculumError: String? = null
)

class StudyViewModel(
    private val studyCatalogRepository: StudyCatalogRepository
) : ViewModel() {

    private val allCategories = studyCatalogRepository.getCategories()
    private var curriculumLoadJob: Job? = null
    private var hasTriggeredInitialSeed = false

    private val _uiState = MutableStateFlow(
        StudyUiState(
            categories = allCategories,
            contentSyncStatus = studyCatalogRepository.contentSyncStatus
        )
    )
    val uiState: StateFlow<StudyUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            studyCatalogRepository.observeContentSyncStatus().collect { status ->
                _uiState.update { it.copy(contentSyncStatus = status) }
                if (status is ServiceStatus.Connected && !hasTriggeredInitialSeed) {
                    hasTriggeredInitialSeed = true
                    studyCatalogRepository.ensureSeededCurriculumForSupportedTracks()
                    val openCategory = _uiState.value.selectedCategoryForSheet
                    if (openCategory != null &&
                        studyCatalogRepository.isLiveCurriculumSupported(openCategory.id) &&
                        _uiState.value.selectedCategoryCurriculum == null
                    ) {
                        loadCategoryCurriculum(openCategory.id)
                    }
                }
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { state ->
            state.copy(
                searchQuery = query,
                categories = filterCategories(query, state.selectedGroup)
            )
        }
    }

    fun onGroupSelected(group: StudyCategoryGroup) {
        _uiState.update { state ->
            state.copy(
                selectedGroup = group,
                categories = filterCategories(state.searchQuery, group)
            )
        }
    }

    fun openCategoryDetail(category: StudyCategory) {
        val supported = studyCatalogRepository.isLiveCurriculumSupported(category.id)
        val connected = _uiState.value.contentSyncStatus is ServiceStatus.Connected
        _uiState.update {
            it.copy(
                selectedCategoryForSheet = category,
                isSelectedCategoryFirestoreSupported = supported,
                selectedCategoryCurriculum = null,
                curriculumError = null,
                isLoadingCurriculum = supported && connected
            )
        }
        if (supported && connected) {
            loadCategoryCurriculum(category.id)
        }
    }

    fun dismissCategoryDetail() {
        curriculumLoadJob?.cancel()
        curriculumLoadJob = null
        _uiState.update {
            it.copy(
                selectedCategoryForSheet = null,
                selectedCategoryCurriculum = null,
                isSelectedCategoryFirestoreSupported = false,
                isLoadingCurriculum = false,
                curriculumError = null
            )
        }
    }

    private fun loadCategoryCurriculum(categoryId: String) {
        curriculumLoadJob?.cancel()
        curriculumLoadJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingCurriculum = true, curriculumError = null) }
            val result = studyCatalogRepository.getCategoryCurriculum(categoryId)
            result.fold(
                onSuccess = { curriculum ->
                    _uiState.update { state ->
                        if (state.selectedCategoryForSheet?.id == categoryId) {
                            state.copy(
                                selectedCategoryCurriculum = curriculum,
                                isLoadingCurriculum = false,
                                curriculumError = null
                            )
                        } else {
                            state
                        }
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        if (state.selectedCategoryForSheet?.id == categoryId) {
                            state.copy(
                                isLoadingCurriculum = false,
                                curriculumError = error.localizedMessage
                                    ?: "Unable to load live curriculum from Firestore."
                            )
                        } else {
                            state
                        }
                    }
                }
            )
        }
    }

    private fun filterCategories(query: String, group: StudyCategoryGroup): List<StudyCategory> {
        val normalizedQuery = query.trim().lowercase()
        return allCategories.filter { category ->
            val matchesGroup = group == StudyCategoryGroup.ALL || category.group == group
            val matchesQuery = normalizedQuery.isEmpty() ||
                category.title.lowercase().contains(normalizedQuery) ||
                category.subtitle.lowercase().contains(normalizedQuery) ||
                category.syllabusTopics.any { it.lowercase().contains(normalizedQuery) }
            matchesGroup && matchesQuery
        }
    }

    companion object {
        fun factory(repository: StudyCatalogRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return StudyViewModel(repository) as T
                }
            }
    }
}

