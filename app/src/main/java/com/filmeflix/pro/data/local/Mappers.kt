package com.filmeflix.pro.data.local

import com.filmeflix.pro.data.local.entity.MovieEntity
import com.filmeflix.pro.data.remote.dto.MovieDto
import com.filmeflix.pro.data.local.entity.UserEntity
import com.filmeflix.pro.domain.model.AuthProvider
import com.filmeflix.pro.domain.model.Movie
import com.filmeflix.pro.domain.model.User

fun MovieDto.toEntity(): MovieEntity = MovieEntity(
    id = id,
    title = title,
    overview = overview,
    posterPath = posterPath,
    backdropPath = backdropPath,
    releaseDate = releaseDate,
    voteAverage = voteAverage,
    voteCount = voteCount,
    popularity = popularity,
    adult = adult,
    originalLanguage = originalLanguage
)

fun MovieEntity.toDomain(): Movie = Movie(
    id = id,
    title = title,
    overview = overview,
    posterUrl = posterPath?.let { "https://image.tmdb.org/t/p/w500$it" },
    backdropUrl = backdropPath?.let { "https://image.tmdb.org/t/p/w780$it" },
    releaseDate = releaseDate,
    voteAverage = voteAverage,
    voteCount = voteCount,
    popularity = popularity,
    adult = adult,
    originalLanguage = originalLanguage,
    inWatchlist = inWatchlist
)

fun UserEntity.toDomain(): User = User(
    id = id,
    email = email,
    displayName = displayName,
    photoUrl = photoUrl,
    authProvider = try { AuthProvider.valueOf(authProvider) } catch (_: Exception) { AuthProvider.EMAIL }
)

fun User.toEntity(): UserEntity = UserEntity(
    id = id,
    email = email,
    displayName = displayName,
    photoUrl = photoUrl,
    authProvider = authProvider.name
)
