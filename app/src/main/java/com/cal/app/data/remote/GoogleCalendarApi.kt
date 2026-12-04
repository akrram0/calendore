package com.cal.app.data.remote

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface GoogleCalendarApi {
    @GET("users/me/calendarList")
    suspend fun listCalendars(
        @Header("Authorization") bearerToken: String,
        @Query("pageToken") pageToken: String? = null
    ): CalendarListResponse

    @GET("calendars/{calendarId}/events")
    suspend fun listEvents(
        @Header("Authorization") bearerToken: String,
        @Path("calendarId") calendarId: String,
        @Query("singleEvents") singleEvents: Boolean = false,
        @Query("timeMin") timeMin: String? = null,
        @Query("maxResults") maxResults: Int = 250,
        @Query("pageToken") pageToken: String? = null,
        @Query("syncToken") syncToken: String? = null
    ): EventsListResponse

    @POST("calendars/{calendarId}/events")
    suspend fun insertEvent(
        @Header("Authorization") bearerToken: String,
        @Path("calendarId") calendarId: String,
        @Query("conferenceDataVersion") conferenceDataVersion: Int = 1,
        @Body body: EventWriteRequest
    ): GoogleEventDto

    @PATCH("calendars/{calendarId}/events/{eventId}")
    suspend fun patchEvent(
        @Header("Authorization") bearerToken: String,
        @Path("calendarId") calendarId: String,
        @Path("eventId") eventId: String,
        @Query("conferenceDataVersion") conferenceDataVersion: Int = 1,
        @Body body: EventWriteRequest
    ): GoogleEventDto

    @DELETE("calendars/{calendarId}/events/{eventId}")
    suspend fun deleteEvent(
        @Header("Authorization") bearerToken: String,
        @Path("calendarId") calendarId: String,
        @Path("eventId") eventId: String
    ): Response<Unit>

    companion object {
        private const val BASE_URL = "https://www.googleapis.com/calendar/v3/"

        @OptIn(ExperimentalSerializationApi::class)
        val json: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            explicitNulls = false
        }

        fun create(): GoogleCalendarApi {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            val client = OkHttpClient.Builder()
                .addInterceptor(logging)
                .build()
            return Retrofit.Builder()
                .baseUrl(BASE_URL)
                .client(client)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(GoogleCalendarApi::class.java)
        }
    }
}
