package com.filmeflix.pro.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.filmeflix.pro.data.repository.ConnectivityRepository
import com.filmeflix.pro.data.repository.MovieRepository
import com.filmeflix.pro.domain.model.Movie
import com.filmeflix.pro.domain.model.Resource
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
    val movies: List<Movie> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val error: String? = null,
    val isOffline: Boolean = false,
    val searchQuery: String = ""
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val movieRepository: MovieRepository,
    private val connectivityRepository: ConnectivityRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    init {
        observeConnectivity()
        observeLocalMovies()
        refreshMovies()
    }

    private fun observeConnectivity() {
        viewModelScope.launch {
            connectivityRepository.isOnline.collect { online ->
                _uiState.value = _uiState.value.copy(isOffline = !online)
                if (online && _uiState.value.movies.isEmpty()) {
                    refreshMovies()
                }
            }
        }
    }

    private fun observeLocalMovies() {
        viewModelScope.launch {
            movieRepository.getPopularMovies().collectLatest { resource ->
                when (resource) {
                    is Resource.Success -> {
                        _uiState.value = _uiState.value.copy(
                            movies = resource.data,
                            isLoading = false,
                            error = null
                        )
                    }
                    is Resource.Error -> {
                        if (_uiState.value.movies.isEmpty()) {
                            _uiState.value = _uiState.value.copy(
                                error = resource.message,
                                isLoading = false
                            )
                        }
                    }
                    is Resource.Loading -> {
                        _uiState.value = _uiState.value.copy(isLoading = true)
                    }
                }
            }
        }
    }

    fun refreshMovies() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true, error = null)
            val result = movieRepository.refreshPopularMovies()
            _uiState.value = _uiState.value.copy(isRefreshing = false)
            if (result is Resource.Error) {
                _uiState.value = _uiState.value.copy(error = result.message)
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(searchQuery = query)
        if (query.isBlank()) {
            refreshMovies()
        } else {
            searchMovies(query)
        }
    }

    private fun searchMovies(query: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            movieRepository.searchMovies(query).collectLatest { movies ->
                _uiState.value = _uiState.value.copy(
                    movies = movies,
                    isLoading = false
                )
            }
        }
    }

    fun toggleWatchlist(movieId: Long) {
        viewModelScope.launch {
            movieRepository.toggleWatchlist(movieId)
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
