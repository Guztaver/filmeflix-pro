package com.filmeflix.pro.ui.screens.detail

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

data class DetailUiState(
    val movie: Movie? = null,
    val isLoading: Boolean = true,
    val isInWatchlist: Boolean = false,
    val error: String? = null
)

@HiltViewModel
class DetailViewModel @Inject constructor(
    private val movieRepository: MovieRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState.asStateFlow()

    fun loadMovie(movieId: Long) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val movie = movieRepository.getMovieById(movieId)
            if (movie != null) {
                val inWatchlist = movieRepository.isInWatchlist(movieId)
                _uiState.value = _uiState.value.copy(
                    movie = movie,
                    isLoading = false,
                    isInWatchlist = inWatchlist,
                    error = null
                )
            }

            val result = movieRepository.getMovieDetailRemote(movieId)
            when (result) {
                is com.filmeflix.pro.domain.model.Resource.Success -> {
                    val updatedMovie = movieRepository.getMovieById(movieId)
                    val inWatchlist = movieRepository.isInWatchlist(movieId)
                    _uiState.value = _uiState.value.copy(
                        movie = updatedMovie ?: result.data,
                        isLoading = false,
                        isInWatchlist = inWatchlist,
                        error = null
                    )
                }
                is com.filmeflix.pro.domain.model.Resource.Error -> {
                    if (_uiState.value.movie == null) {
                        _uiState.value = _uiState.value.copy(
                            isLoading = false,
                            error = result.message
                        )
                    } else {
                        _uiState.value = _uiState.value.copy(isLoading = false)
                    }
                }
                is com.filmeflix.pro.domain.model.Resource.Loading -> {}
            }
        }
    }

    fun toggleWatchlist() {
        viewModelScope.launch {
            _uiState.value.movie?.let { movie ->
                val newStatus = movieRepository.toggleWatchlist(movie.id)
                _uiState.value = _uiState.value.copy(isInWatchlist = newStatus)
            }
        }
    }
}
