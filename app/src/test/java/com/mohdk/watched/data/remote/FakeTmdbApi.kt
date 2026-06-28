package com.mohdk.watched.data.remote

/**
 * No-op [TmdbApi] for repository tests. The methods under test (add, update, remove, observe) never
 * touch the network, so empty responses are enough to satisfy the constructor.
 */
class FakeTmdbApi : TmdbApi {
    override suspend fun searchMovies(query: String, page: Int) = TmdbSearchResponseDto()
    override suspend fun searchTv(query: String, page: Int) = TmdbSearchResponseDto()
    override suspend fun popularMovies(page: Int) = TmdbSearchResponseDto()
    override suspend fun popularTv(page: Int) = TmdbSearchResponseDto()
}
