package com.filmeflix.pro.ui.screens.watchlist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.filmeflix.pro.data.repository.MovieRepository
import com.filmeflix.pro.domain.model.Movie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WatchlistUiState(
    val movies: List<Movie> = emptyList(),
    val isLoading: Boolean = true
)

@HiltViewModel
class WatchlistViewModel @Inject constructor(
    private val movieRepository: MovieRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(WatchlistUiState())
    val uiState: StateFlow<WatchlistUiState> = _uiState.asStateFlow()

    init {
        observeWatchlist()
    }

    private fun observeWatchlist() {
        viewModelScope.launch {
            movieRepository.getWatchlistMovies().collect { movies ->
                _uiState.value = WatchlistUiState(
                    movies = movies,
                    isLoading = false
                )
            }
        }
    }

    fun removeFromWatchlist(movieId: Long) {
        viewModelScope.launch {
            movieRepository.toggleWatchlist(movieId)
        }
    }
}
