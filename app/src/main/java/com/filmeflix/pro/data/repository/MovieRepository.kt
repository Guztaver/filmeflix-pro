package com.filmeflix.pro.data.repository

import com.filmeflix.pro.data.local.AppDatabase
import com.filmeflix.pro.data.local.dao.MovieDao
import com.filmeflix.pro.data.local.toDomain
import com.filmeflix.pro.data.local.toEntity
import com.filmeflix.pro.data.remote.ApiService
import com.filmeflix.pro.domain.model.Movie
import com.filmeflix.pro.domain.model.Resource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.flow
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MovieRepository @Inject constructor(
    private val apiService: ApiService,
    private val database: AppDatabase
) {
    private val movieDao: MovieDao get() = database.movieDao()

    fun getPopularMovies(): Flow<Resource<List<Movie>>> = flow {
        emit(Resource.Loading)

        val cached = movieDao.getAllMovies()
        cached.collect { localMovies ->
            if (localMovies.isNotEmpty()) {
                emit(Resource.Success(localMovies.map { it.toDomain() }))
            }
        }
    }

    suspend fun refreshPopularMovies(page: Int = 1): Resource<List<Movie>> {
        return try {
            val response = apiService.getPopularMovies(page = page)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    val entities = body.results.map { it.toEntity() }
                    movieDao.insertMovies(entities)
                    Resource.Success(entities.map { it.toDomain() })
                } else {
                    Resource.Error("Resposta vazia do servidor")
                }
            } else {
                Resource.Error("Erro ${response.code()}: ${response.message()}", response.code())
            }
        } catch (e: IOException) {
            Resource.Error("Erro de conexão. Verifique sua internet.")
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Erro desconhecido")
        }
    }

    fun getWatchlistMovies(): Flow<List<Movie>> {
        return movieDao.getWatchlistMovies().map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun toggleWatchlist(movieId: Long): Boolean {
        val movie = movieDao.getMovieById(movieId)
        return if (movie != null) {
            val newStatus = !movie.inWatchlist
            movieDao.updateWatchlistStatus(movieId, newStatus)
            newStatus
        } else {
            false
        }
    }

    suspend fun isInWatchlist(movieId: Long): Boolean {
        val movie = movieDao.getMovieById(movieId)
        return movie?.inWatchlist == true
    }

    suspend fun getMovieById(movieId: Long): Movie? {
        return movieDao.getMovieById(movieId)?.toDomain()
    }

    suspend fun searchMovies(query: String): Flow<List<Movie>> {
        return movieDao.searchMovies(query).map { entities ->
            entities.map { it.toDomain() }
        }
    }

    suspend fun searchMoviesRemote(query: String): Resource<List<Movie>> {
        return try {
            val response = apiService.searchMovies(query = query)
            if (response.isSuccessful) {
                val body = response.body()
                if (body != null) {
                    val entities = body.results.map { it.toEntity() }
                    movieDao.insertMovies(entities)
                    Resource.Success(entities.map { it.toDomain() })
                } else {
                    Resource.Error("Nenhum resultado encontrado")
                }
            } else {
                Resource.Error("Erro na busca: ${response.message()}", response.code())
            }
        } catch (e: IOException) {
            Resource.Error("Erro de conexão")
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Erro desconhecido")
        }
    }

    suspend fun getMovieDetailRemote(movieId: Long): Resource<Movie> {
        return try {
            val response = apiService.getMovieDetail(movieId = movieId)
            if (response.isSuccessful) {
                val dto = response.body()
                if (dto != null) {
                    val entity = dto.toEntity()
                    movieDao.insertMovie(entity)
                    Resource.Success(entity.toDomain())
                } else {
                    Resource.Error("Filme não encontrado")
                }
            } else {
                Resource.Error("Erro ${response.code()}: ${response.message()}", response.code())
            }
        } catch (e: IOException) {
            Resource.Error("Erro de conexão")
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Erro desconhecido")
        }
    }

    suspend fun cleanOldCache() {
        val sevenDaysAgo = System.currentTimeMillis() - 7 * 24 * 60 * 60 * 1000
        movieDao.deleteOldCache(sevenDaysAgo)
    }
}
