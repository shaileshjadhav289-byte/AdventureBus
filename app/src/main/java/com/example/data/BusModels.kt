package com.example.data

enum class SeatDeck(val label: String) {
    LOWER("Lower Deck"),
    UPPER("Upper Deck")
}

enum class SeatType {
    SEATER,
    SLEEPER
}

enum class SeatStatus {
    AVAILABLE,
    BOOKED,
    LADIES_ONLY,
    UNAVAILABLE
}

data class BusCity(
    val name: String,
    val state: String,
    val alias: String,
    val popularPickup: String
)

data class BoardingPoint(
    val id: String,
    val name: String,
    val time: String,
    val landmark: String
)

data class SeatItem(
    val seatNo: String,
    val deck: SeatDeck,
    val row: Int,
    val column: Int, // 0 = left single, 1 = aisle gap, 2 = right inner, 3 = right window
    val type: SeatType,
    val price: Int,
    val status: SeatStatus
)

data class CancellationSlab(
    val window: String,
    val refundPct: Int,
    val feeNote: String
)

data class BusTrip(
    val tripId: String,
    val operatorName: String,
    val busType: String,
    val fromCity: String,
    val toCity: String,
    val departureTime: String,
    val arrivalTime: String,
    val departureMinutes: Int, // minutes since midnight for sorting/filtering
    val durationMinutes: Int,
    val durationText: String,
    val basePrice: Int,
    val seatsLeft: Int,
    val rating: Double,
    val reviewCount: Int,
    val ac: Boolean,
    val sleeper: Boolean,
    val verifiedOperator: Boolean,
    val liveTracking: Boolean,
    val freeCancellation: Boolean,
    val womenSafe: Boolean,
    val amenities: List<String>,
    val boardingPoints: List<BoardingPoint>,
    val droppingPoints: List<BoardingPoint>,
    val cancellationSlabs: List<CancellationSlab>,
    val seats: List<SeatItem>,
    val routeStops: List<String>
)

data class PopularCorridor(
    val fromCity: String,
    val toCity: String,
    val startingPrice: Int,
    val durationHint: String,
    val dailyBuses: Int
)

data class PromoOffer(
    val code: String,
    val title: String,
    val description: String,
    val minAmount: Int,
    val discountFlat: Int,
    val discountPct: Int,
    val maxDiscount: Int,
    val tag: String
)

data class PassengerFormEntry(
    val seatNo: String,
    val seatPrice: Int,
    val name: String = "",
    val age: String = "",
    val gender: Gender = Gender.MALE,
    val ladiesSeat: Boolean = false
)

data class FaqItem(
    val question: String,
    val answer: String
)

enum class BusSortOption(val label: String) {
    PRICE_LOW("Price: Low to High"),
    DEPARTURE_EARLY("Earliest Departure"),
    DURATION_SHORT("Fastest"),
    RATING_HIGH("Highest Rated")
}

enum class BusFilterChip(val label: String) {
    AC("AC"),
    SLEEPER("Sleeper"),
    SEATER("Seater"),
    LIVE_TRACKING("Live Tracking"),
    FREE_CANCEL("Free Cancel"),
    WOMEN_SAFE("Women Safe")
}
