package com.mohdk.watched.data.remote

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * TMDB REST endpoints. The api_key and language query params are added for every request
 * by an OkHttp interceptor (see NetworkModule), so they are not declared here. Movies and
 * shows have parallel endpoints; the Search screen toggle picks which to call.
 */
interface TmdbApi {

    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
    ): TmdbSearchResponseDto

    @GET("search/tv")
    suspend fun searchTv(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
    ): TmdbSearchResponseDto

    @GET("movie/popular")
    suspend fun popularMovies(
        @Query("page") page: Int = 1,
    ): TmdbSearchResponseDto

    @GET("tv/popular")
    suspend fun popularTv(
        @Query("page") page: Int = 1,
    ): TmdbSearchResponseDto

    @GET("movie/{id}")
    suspend fun movieDetails(@Path("id") id: Int): TmdbDetailDto

    @GET("tv/{id}")
    suspend fun tvDetails(@Path("id") id: Int): TmdbDetailDto

    @GET("movie/{id}/watch/providers")
    suspend fun movieProviders(@Path("id") id: Int): TmdbProvidersResponseDto

    @GET("tv/{id}/watch/providers")
    suspend fun tvProviders(@Path("id") id: Int): TmdbProvidersResponseDto
}
