package com.campingweather.di

import com.campingweather.data.api.GooglePlacesApiService
import com.campingweather.data.api.GooglePlacesDetailApiService
import com.campingweather.data.api.OpenMeteoApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.NONE   // BODY → NONE: 응답 버퍼링 제거
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    @Named("googlePlaces")
    fun provideGooglePlacesRetrofit(okHttpClient: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://places.googleapis.com/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    @Named("openMeteo")
    fun provideOpenMeteoRetrofit(okHttpClient: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/v1/")
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()

    @Provides
    @Singleton
    fun provideGooglePlacesApiService(
        @Named("googlePlaces") retrofit: Retrofit
    ): GooglePlacesApiService =
        retrofit.create(GooglePlacesApiService::class.java)

    @Provides
    @Singleton
    fun provideGooglePlacesDetailApiService(
        @Named("googlePlaces") retrofit: Retrofit
    ): GooglePlacesDetailApiService =
        retrofit.create(GooglePlacesDetailApiService::class.java)

    @Provides
    @Singleton
    fun provideOpenMeteoApiService(
        @Named("openMeteo") retrofit: Retrofit
    ): OpenMeteoApiService =
        retrofit.create(OpenMeteoApiService::class.java)
}
