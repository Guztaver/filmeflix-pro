package com.filmeflix.pro.di

import android.content.Context
import com.filmeflix.pro.data.local.AppDatabase
import com.filmeflix.pro.data.remote.ApiService
import com.filmeflix.pro.data.remote.RetrofitClient
import com.filmeflix.pro.data.repository.AuthRepository
import com.filmeflix.pro.data.repository.ConnectivityRepository
import com.filmeflix.pro.data.repository.MovieRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideApiService(): ApiService = RetrofitClient.apiService

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase =
        AppDatabase.getInstance(context)

    @Provides
    @Singleton
    fun provideMovieRepository(apiService: ApiService, database: AppDatabase): MovieRepository =
        MovieRepository(apiService, database)

    @Provides
    @Singleton
    fun provideAuthRepository(database: AppDatabase): AuthRepository =
        AuthRepository(database)

    @Provides
    @Singleton
    fun provideConnectivityRepository(
        @ApplicationContext context: Context,
        database: AppDatabase
    ): ConnectivityRepository = ConnectivityRepository(context, database)
}
