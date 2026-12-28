package com.example.ophelia_phamrsolone.api

import okhttp3.MultipartBody
import retrofit2.HttpException
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap
import java.io.IOException

/** API RoomCy (backend src/roomcy). Tên trường khớp JSON backend trả về. */
interface RoomCyApi {
    @GET("room-types") suspend fun roomTypes(): List<RoomTypeDto>
    @GET("rooms") suspend fun search(@QueryMap q: Map<String, String>): RoomPageDto
    @GET("rooms/{id}") suspend fun room(@Path("id") id: Long): RoomDetailDto
    @GET("rooms/{id}/ratings") suspend fun ratings(@Path("id") id: Long): List<RoomRatingDto>
    @GET("favorites") suspend fun favorites(): List<RoomCardDto>
    @PUT("favorites/{id}") suspend fun addFavorite(@Path("id") roomId: Long): FavoriteDto
    @DELETE("favorites/{id}") suspend fun removeFavorite(@Path("id") roomId: Long): FavoriteDto

    @POST("appointments") suspend fun book(@Body body: BookBody): AppointmentDto
    @GET("appointments") suspend fun myAppointments(@Query("status") status: String?): List<AppointmentDto>
    @GET("appointments/{id}") suspend fun appointment(@Path("id") id: Long): AppointmentDto
    @POST("appointments/{id}/cancel") suspend fun cancel(@Path("id") id: Long, @Body body: ReasonBody): AppointmentDto
    @POST("appointments/{id}/rating") suspend fun rate(@Path("id") id: Long, @Body body: RateBody): AppointmentDto

    // Chủ trọ
    @GET("landlord/dashboard") suspend fun dashboard(): DashboardDto
    @GET("landlord/appointments") suspend fun landlordAppointments(@Query("status") status: String?): List<AppointmentDto>
    @POST("appointments/{id}/confirm") suspend fun confirm(@Path("id") id: Long): AppointmentDto
    @POST("appointments/{id}/reject") suspend fun reject(@Path("id") id: Long, @Body body: ReasonBody): AppointmentDto
    @POST("appointments/{id}/complete") suspend fun complete(@Path("id") id: Long, @Body body: CodeBody): AppointmentDto
    @POST("appointments/{id}/no-show") suspend fun noShow(@Path("id") id: Long): AppointmentDto

    @GET("my/houses") suspend fun myHouses(): List<HouseDto>
    @POST("houses") suspend fun createHouse(@Body body: HouseBody): HouseDto
    @PUT("houses/{id}") suspend fun updateHouse(@Path("id") id: Long, @Body body: HouseBody): HouseDto
    @GET("my/rooms") suspend fun myRooms(): List<RoomCardDto>
    @POST("rooms") suspend fun createRoom(@Body body: RoomBody): RoomDetailDto
    @PUT("rooms/{id}") suspend fun updateRoom(@Path("id") id: Long, @Body body: RoomBody): RoomDetailDto
    @POST("rooms/{id}/listed") suspend fun setListed(@Path("id") id: Long, @Body body: FlagBody): RoomDetailDto
    @POST("rooms/{id}/rented") suspend fun setRented(@Path("id") id: Long, @Body body: FlagBody): RoomDetailDto
    @DELETE("rooms/{id}") suspend fun deleteRoom(@Path("id") id: Long): Map<String, Any>
    @GET("rooms/{id}/slots") suspend fun slots(@Path("id") id: Long): List<OwnerSlotDto>
    @POST("rooms/{id}/slots") suspend fun createSlots(@Path("id") id: Long, @Body body: SlotsBody): SlotsResultDto
    @DELETE("slots/{id}") suspend fun deleteSlot(@Path("id") id: Long): Map<String, Any>
    @Multipart @POST("images/custom/room") suspend fun uploadRoomImage(@Part file: MultipartBody.Part): UploadDto
}

/** Gọi API, đổi lỗi HTTP thành câu báo của backend. */
suspend fun <T> api(block: suspend RoomCyApi.() -> T): Result<T> = try {
    Result.success(ApiClient.getInstance().roomCyApi.block())
} catch (e: HttpException) {
    Result.failure(Exception(e.response()?.let { ApiErrors.messageOf(it, "Có lỗi xảy ra") } ?: "Có lỗi xảy ra"))
} catch (e: IOException) {
    Result.failure(Exception(e.message ?: "Không kết nối được máy chủ"))
}

data class RoomTypeDto(val id: Long, val name: String)

data class RoomCardDto(
    val id: Long, val houseId: Long, val title: String, val price: Long, val area: Double,
    val roomTypeId: Long, val roomType: String, val houseName: String, val street: String, val ward: String,
    val district: String, val latitude: Double, val longitude: Double, val distanceKm: Double?, val coverUrl: String?, val ratingAvg: Double, val ratingCount: Int,
    val isListed: Boolean, val isRented: Boolean,
)

data class RoomPageDto(val totalCount: Int, val items: List<RoomCardDto>)

data class HouseInfoDto(
    val id: Long, val name: String, val street: String, val ward: String, val district: String,
    val latitude: Double, val longitude: Double, val addressDetail: String?, val contactPhone: String?,
)

data class LandlordDto(
    val id: Long, val name: String, val completedViewings: Int, val ratingAvg: Double, val ratingCount: Int,
    val listedRooms: Int, val joinedAt: String,
)

data class SlotDto(val id: Long, val startTime: String, val endTime: String)

data class RoomDetailDto(
    val id: Long, val houseId: Long, val title: String, val price: Long, val area: Double, val roomTypeId: Long,
    val roomType: String, val ward: String, val district: String, val street: String, val ratingAvg: Double,
    val ratingCount: Int, val isListed: Boolean, val isRented: Boolean, val description: String,
    val electricityPrice: Long, val waterPrice: Long, val maxPeople: Int, val amenities: List<String>,
    val images: List<String>, val house: HouseInfoDto, val landlord: LandlordDto, val isFavorite: Boolean,
    val isMine: Boolean, val openSlots: List<SlotDto>, val cancelledAppointments: Int?,
)

data class RoomRatingDto(val stars: Int, val comment: String, val userName: String, val createdAt: String)
data class FavoriteDto(val roomId: Long, val isFavorite: Boolean)

data class ApptRoomDto(val id: Long, val title: String, val price: Long, val coverUrl: String?)
data class TenantDto(val name: String, val phoneNumber: String?)
data class RatedDto(val stars: Int, val comment: String)
data class StepDto(val oldStatus: String?, val newStatus: String, val reason: String?, val changedAt: String, val bySystem: Boolean)

data class AppointmentDto(
    val id: Long, val status: String, val startTime: String, val endTime: String, val note: String, val partySize: Int,
    val cancelReason: String?, val meetCode: String?, val room: ApptRoomDto, val house: HouseInfoDto,
    val landlordName: String, val tenant: TenantDto?, val rating: RatedDto?, val canRate: Boolean,
    val history: List<StepDto>?,
)

data class DashboardDto(val today: List<AppointmentDto>, val pendingCount: Int, val vacantRooms: Int, val totalRooms: Int)

data class HouseDto(
    val id: Long, val name: String, val addressDetail: String, val street: String, val ward: String,
    val district: String, val latitude: Double, val longitude: Double, val contactPhone: String, val roomCount: Int?,
)

data class OwnerSlotDto(
    val id: Long, val startTime: String, val endTime: String, val appointmentId: Long?,
    val appointmentStatus: String?, val tenantName: String?,
)

data class SlotsResultDto(val created: Int, val slots: List<OwnerSlotDto>)
data class UploadDto(val url: String)

data class BookBody(val slotId: Long, val note: String, val partySize: Int)
data class ReasonBody(val reason: String?)
data class CodeBody(val code: String)
data class RateBody(val stars: Int, val comment: String)
data class FlagBody(val value: Boolean)
data class SlotsBody(val date: String, val times: List<String>, val durationMinutes: Int = 30)
data class HouseBody(
    val name: String, val addressDetail: String, val street: String, val ward: String, val district: String,
    val latitude: Double, val longitude: Double, val contactPhone: String,
)
data class RoomBody(
    val houseId: Long, val roomTypeId: Long, val title: String, val description: String, val price: Long,
    val area: Double, val electricityPrice: Long, val waterPrice: Long, val maxPeople: Int,
    val amenities: List<String>, val imageUrls: List<String>,
)
