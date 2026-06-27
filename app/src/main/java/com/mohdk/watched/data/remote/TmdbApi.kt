package com.mohdk.watched.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

/**
 * TMDB REST endpoints. The api_key and language query params are added for every request
 * by an OkHttp interceptor (see NetworkModule), so they are not declared here.
 */
interface TmdbApi {

    @GET("search/movie")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("page") page: Int = 1,
    ): TmdbSearchResponseDto

    @GET("movie/popular")
    suspend fun popularMovies(
        @Query("page") page: Int = 1,
    ): TmdbSearchResponseDto
}
