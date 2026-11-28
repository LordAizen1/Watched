package com.mohdk.watched.data.remote

/**
 * [TmdbApi] stand-in for repository tests. Search and popular return nothing. The details calls
 * answer through [onDetails], which a test can set to return a language, throw an HTTP error, or
 * throw an IOException to act offline. [detailCalls] records which titles were asked for.
 */
class FakeTmdbApi : TmdbApi {

    var onDetails: (id: Int) -> TmdbDetailDto = { TmdbDetailDto(it, "en") }
    val detailCalls = mutableListOf<Int>()

    var onProviders: (id: Int) -> TmdbProvidersResponseDto = { TmdbProvidersResponseDto() }
    val providerCalls = mutableListOf<Int>()

    override suspend fun movieProviders(id: Int): TmdbProvidersResponseDto {
        providerCalls += id
        return onProviders(id)
    }

    override suspend fun tvProviders(id: Int): TmdbProvidersResponseDto {
        providerCalls += id
        return onProviders(id)
    }

    override suspend fun searchMovies(query: String, page: Int) = TmdbSearchResponseDto()
    override suspend fun searchTv(query: String, page: Int) = TmdbSearchResponseDto()
    override suspend fun popularMovies(page: Int) = TmdbSearchResponseDto()
    override suspend fun popularTv(page: Int) = TmdbSearchResponseDto()

    override suspend fun movieDetails(id: Int): TmdbDetailDto {
        detailCalls += id
        return onDetails(id)
    }

    override suspend fun tvDetails(id: Int): TmdbDetailDto {
        detailCalls += id
        return onDetails(id)
    }
}
