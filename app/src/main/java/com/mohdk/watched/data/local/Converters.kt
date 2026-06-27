package com.mohdk.watched.data.local

import androidx.room.TypeConverter
import com.mohdk.watched.domain.model.MediaType
import com.mohdk.watched.domain.model.Status
import java.time.LocalDate

/**
 * Room type converters. Genres are stored as a single pipe-delimited string;
 * TMDB genre names never contain a pipe, so it is a safe separator.
 */
class Converters {

    @TypeConverter
    fun localDateToEpochDay(date: LocalDate?): Long? = date?.toEpochDay()

    @TypeConverter
    fun epochDayToLocalDate(epochDay: Long?): LocalDate? =
        epochDay?.let { LocalDate.ofEpochDay(it) }

    @TypeConverter
    fun genresToString(genres: List<String>): String = genres.joinToString(GENRE_DELIMITER)

    @TypeConverter
    fun stringToGenres(value: String): List<String> =
        if (value.isEmpty()) emptyList() else value.split(GENRE_DELIMITER)

    @TypeConverter
    fun statusToString(status: Status): String = status.name

    @TypeConverter
    fun stringToStatus(value: String): Status = Status.valueOf(value)

    @TypeConverter
    fun mediaTypeToString(type: MediaType): String = type.name

    @TypeConverter
    fun stringToMediaType(value: String): MediaType = MediaType.valueOf(value)

    private companion object {
        const val GENRE_DELIMITER = "|"
    }
}
