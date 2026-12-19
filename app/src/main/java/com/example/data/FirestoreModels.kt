package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
enum class Gender(val label: String) {
    MALE("Male"),
    FEMALE("Female"),
    OTHER("Other"),
    UNSPECIFIED("Not set");

    companion object {
        fun fromRaw(raw: String?): Gender =
            entries.firstOrNull { it.name == raw } ?: UNSPECIFIED
    }
}

@Keep
enum class AppLanguage(val code: String, val displayName: String, val nativeLabel: String) {
    EN("EN", "English", "English"),
    HI("HI", "Hindi", "हिन्दी"),
    MR("MR", "Marathi", "मराठी");

    companion object {
        fun fromRaw(raw: String?): AppLanguage =
            entries.firstOrNull { it.code == raw } ?: EN
    }
}

@Keep
enum class PaymentMethod(val label: String, val subtitle: String) {
    UPI("UPI", "GPay, PhonePe, Paytm, BHIM"),
    CARD("Credit / Debit Card", "Visa, Mastercard, RuPay"),
    NET_BANKING("Net Banking", "All major Indian banks"),
    WALLET("BusGo Wallet", "Use refund credits & cashback");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

@Keep
enum class BookingStatus(val label: String) {
    CONFIRMED("Upcoming"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: CONFIRMED
    }
}

@Keep
enum class RefundStatus(val label: String) {
    NONE("None"),
    INITIATED("Refund initiated"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String?): RefundStatus =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

@Keep
enum class SupportCategory(val label: String) {
    BOOKING("Booking Issue"),
    REFUND("Refund Status"),
    BOARDING("Boarding Point"),
    SAFETY("Safety & Conduct"),
    OTHER("Other");

    companion object {
        fun fromRaw(raw: String?): SupportCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val gender: String = Gender.UNSPECIFIED.name,
    val preferredLanguage: String = AppLanguage.EN.code,
    val photoUrl: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedPassenger(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val age: Long = 0L,
    val gender: String = Gender.MALE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecentSearch(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fromCity: String = "",
    val toCity: String = "",
    val travelDate: String = "",
    val passengerCount: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val userId: String = "",
    val pnr: String = "",
    val tripId: String = "",
    val operatorName: String = "",
    val busType: String = "",
    val fromCity: String = "",
    val toCity: String = "",
    val travelDate: String = "",
    val departureTime: String = "",
    val arrivalTime: String = "",
    val durationText: String = "",
    val boardingPoint: String = "",
    val droppingPoint: String = "",
    val seats: List<String> = emptyList(),
    val passengerSummary: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val baseFare: Long = 0L,
    val gstAmount: Long = 0L,
    val convenienceFee: Long = 0L,
    val addonAmount: Long = 0L,
    val discountAmount: Long = 0L,
    val totalAmount: Long = 0L,
    val couponCode: String = "",
    val paymentMethod: String = PaymentMethod.UPI.name,
    val status: String = BookingStatus.CONFIRMED.name,
    val refundAmount: Long = 0L,
    val refundStatus: String = RefundStatus.NONE.name,
    val freeCancellation: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val bookingPnr: String = "",
    val category: String = SupportCategory.BOOKING.name,
    val description: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)
