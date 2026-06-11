package com.filmeflix.pro.domain.model

sealed class Resource<out T> {
    data class Success<T>(val data: T) : Resource<T>()
    data class Error(val message: String, val code: Int = 0) : Resource<Nothing>()
    data object Loading : Resource<Nothing>()
}
