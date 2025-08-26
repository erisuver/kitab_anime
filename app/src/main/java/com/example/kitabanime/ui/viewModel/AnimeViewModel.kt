package com.example.kitabanime.ui.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.kitabanime.data.local.AnimeEntity
import com.example.kitabanime.data.repository.AnimeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AnimeViewModel(private val repository: AnimeRepository) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isOnline = MutableStateFlow(true)
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    // Pagination state
    private val _currentPage = MutableStateFlow(1)
    private val _hasMoreData = MutableStateFlow(true)
    val hasMoreData: StateFlow<Boolean> = _hasMoreData.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val animeList: StateFlow<List<AnimeEntity>> =
        _searchQuery.flatMapLatest { query ->
            if (query.isEmpty()) {
                repository.getAnimeWithPagination(PAGE_SIZE, 0)
            } else {
                repository.searchAnimeFromDb(query, PAGE_SIZE, 0)
            }
        }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _animeDetail = MutableStateFlow<AnimeEntity?>(null)
    val animeDetail: StateFlow<AnimeEntity?> = _animeDetail.asStateFlow()

    companion object {
        private const val PAGE_SIZE = 20
    }

    fun refreshAnime() {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null
            _currentPage.value = 1
            _searchQuery.value = "" // Reset search query state

            val success = repository.searchAnimeFromApi("", _currentPage.value)
            _isOnline.value = success

            if (!success) {
                _errorMessage.value = "Using offline data. Connect to internet to refresh."
            }

            // Check if more data is available
            val totalCount = repository.getTotalCount()
            _hasMoreData.value = totalCount > PAGE_SIZE

            _isLoading.value = false
        }
    }

    fun searchAnime(query: String) {
        _searchQuery.value = query
        _currentPage.value = 1
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val success = repository.searchAnimeFromApi(query, _currentPage.value)
            _isOnline.value = success

            if (!success && query.isNotEmpty()) {
                _errorMessage.value = "Using offline data. Connect to internet to search."
            }

            // Check if more data is available
            val totalCount = repository.getSearchCount(query)
            _hasMoreData.value = totalCount > PAGE_SIZE

            _isLoading.value = false
        }
    }

    fun loadMoreData() {
        if (_isLoading.value || !_hasMoreData.value) return

        viewModelScope.launch {
            _isLoading.value = true
            _currentPage.value += 1

            val success = if (_searchQuery.value.isEmpty()) {
                repository.searchAnimeFromApi("", _currentPage.value)
            } else {
                repository.searchAnimeFromApi(_searchQuery.value, _currentPage.value)
            }

            if (success) {
                // Update hasMoreData based on new data
                val totalCount = if (_searchQuery.value.isEmpty()) {
                    repository.getTotalCount()
                } else {
                    repository.getSearchCount(_searchQuery.value)
                }
                _hasMoreData.value = totalCount > (_currentPage.value * PAGE_SIZE)
            }

            _isLoading.value = false
        }
    }

    fun loadAnimeDetail(id: Int) {
        viewModelScope.launch {
            _isLoading.value = true
            _errorMessage.value = null

            val detail = repository.getAnimeDetail(id)
            _animeDetail.value = detail

            if (detail == null) {
                _errorMessage.value = "Cannot load details. Connect to internet or try again."
            }

            _isLoading.value = false
        }
    }

    fun clearErrorMessage() {
        _errorMessage.value = null
    }
}