package com.example.data

object BusCatalog {

    val cities: List<BusCity> = listOf(
        BusCity("Pune", "Maharashtra", "पुणे • PNQ", "Swargate / Wakad"),
        BusCity("Mumbai", "Maharashtra", "मुंबई • BOM", "Dadar / Borivali"),
        BusCity("Bengaluru", "Karnataka", "बेंगलुरु • BLR", "Madiwala / Majestic"),
        BusCity("Hyderabad", "Telangana", "हैदराबाद • HYD", "Gachibowli / KPHB"),
        BusCity("Goa", "Goa", "गोवा • GOI", "Panjim / Mapusa"),
        BusCity("Delhi", "Delhi NCR", "दिल्ली • DEL", "ISBT Kashmere Gate"),
        BusCity("Jaipur", "Rajasthan", "जयपुर • JAI", "Sindhi Camp"),
        BusCity("Chennai", "Tamil Nadu", "चेन्नई • MAA", "Koyambedu / Guindy"),
        BusCity("Ahmedabad", "Gujarat", "अहमदाबाद • AMD", "Paldi / Iskcon"),
        BusCity("Chandigarh", "Chandigarh", "चंडीगढ़ • IXC", "Sector 43 ISBT"),
        BusCity("Nashik", "Maharashtra", "नाशिक • NSK", "Mumbai Naka / Dwarka"),
        BusCity("Mysuru", "Karnataka", "मैसूरु • MYQ", "Suburban Bus Stand")
    )

    val popularCorridors: List<PopularCorridor> = listOf(
        PopularCorridor("Pune", "Mumbai", 420, "3h 30m", 84),
        PopularCorridor("Bengaluru", "Hyderabad", 890, "8h 45m", 62),
        PopularCorridor("Delhi", "Jaipur", 520, "5h 15m", 56),
        PopularCorridor("Mumbai", "Goa", 950, "11h 30m", 41),
        PopularCorridor("Chennai", "Bengaluru", 640, "6h 15m", 73),
        PopularCorridor("Pune", "Bengaluru", 1250, "14h 00m", 29)
    )

    val offers: List<PromoOffer> = listOf(
        PromoOffer(
            code = "BUSGO100",
            title = "Flat ₹100 off",
            description = "Valid on intercity bookings above ₹600 across all verified operators.",
            minAmount = 600,
            discountFlat = 100,
            discountPct = 0,
            maxDiscount = 100,
            tag = "POPULAR"
        ),
        PromoOffer(
            code = "FIRST50",
            title = "Save ₹50 on first ride",
            description = "No minimum fare. Ideal for Pune–Mumbai & Delhi–Jaipur express routes.",
            minAmount = 250,
            discountFlat = 50,
            discountPct = 0,
            maxDiscount = 50,
            tag = "NEW USER"
        ),
        PromoOffer(
            code = "FESTIVAL15",
            title = "15% off up to ₹250",
            description = "Enjoy extra savings on AC Sleeper coaches for weekend getaways.",
            minAmount = 800,
            discountFlat = 0,
            discountPct = 15,
            maxDiscount = 250,
            tag = "WEEKEND"
        )
    )

    val faqs: List<FaqItem> = listOf(
        FaqItem(
            "How does the 10-minute seat hold work?",
            "Once you pick your seats and continue to checkout, BusGo locks those seats for 10 minutes so nobody else can claim them while you enter passenger details and complete payment."
        ),
        FaqItem(
            "How are refunds calculated on cancellation?",
            "Refunds follow each operator's slab shown before booking. If you add Free Cancellation Protection, you receive a full base fare refund up to 4 hours before departure."
        ),
        FaqItem(
            "Can I access my e-ticket offline?",
            "Yes. Every confirmed booking syncs to your account and remains visible in My Trips along with your PNR, boarding landmark, and scannable boarding pass QR."
        ),
        FaqItem(
            "What are ladies-only seats?",
            "Seats highlighted in rose pink are reserved exclusively for female travelers to support safer, more comfortable intercity journeys."
        )
    )

    private val defaultSlabs = listOf(
        CancellationSlab("More than 24 hrs before departure", 90, "10% deduction"),
        CancellationSlab("12 to 24 hrs before departure", 75, "25% deduction"),
        CancellationSlab("4 to 12 hrs before departure", 50, "50% deduction"),
        CancellationSlab("Less than 4 hrs before departure", 0, "Non-refundable")
    )

    private data class OperatorSpec(
        val name: String,
        val busType: String,
        val ac: Boolean,
        val sleeper: Boolean,
        val verified: Boolean,
        val liveTracking: Boolean,
        val freeCancel: Boolean,
        val womenSafe: Boolean,
        val rating: Double,
        val reviews: Int,
        val departureHour: Int,
        val departureMin: Int,
        val priceOffset: Int,
        val amenities: List<String>
    )

    private val operatorSpecs = listOf(
        OperatorSpec(
            name = "Neeta Primo Express",
            busType = "Volvo 9600 AC Multi-Axle Sleeper (2+1)",
            ac = true, sleeper = true, verified = true, liveTracking = true, freeCancel = true, womenSafe = true,
            rating = 4.7, reviews = 1482, departureHour = 21, departureMin = 30, priceOffset = 220,
            amenities = listOf("WiFi", "Charging", "Blanket", "Water", "Reading Light")
        ),
        OperatorSpec(
            name = "VRL Travels",
            busType = "Scania AC Sleeper (2+1)",
            ac = true, sleeper = true, verified = true, liveTracking = true, freeCancel = false, womenSafe = true,
            rating = 4.5, reviews = 2310, departureHour = 22, departureMin = 15, priceOffset = 140,
            amenities = listOf("Charging", "Blanket", "Water", "Emergency Exit")
        ),
        OperatorSpec(
            name = "Shivneri Highway Line",
            busType = "AC Semi-Sleeper Executive (2+2)",
            ac = true, sleeper = false, verified = true, liveTracking = true, freeCancel = true, womenSafe = true,
            rating = 4.6, reviews = 945, departureHour = 7, departureMin = 15, priceOffset = 0,
            amenities = listOf("Charging", "Water", "Push Back", "CCTV")
        ),
        OperatorSpec(
            name = "Orange Tours & Travels",
            busType = "Mercedes-Benz AC Sleeper (2+1)",
            ac = true, sleeper = true, verified = true, liveTracking = true, freeCancel = true, womenSafe = false,
            rating = 4.4, reviews = 1120, departureHour = 23, departureMin = 0, priceOffset = 180,
            amenities = listOf("WiFi", "Charging", "Blanket", "Snacks")
        ),
        OperatorSpec(
            name = "Deccan Comforts",
            busType = "Non-AC Seater / Sleeper (2+1)",
            ac = false, sleeper = false, verified = false, liveTracking = false, freeCancel = false, womenSafe = false,
            rating = 3.9, reviews = 382, departureHour = 14, departureMin = 45, priceOffset = -120,
            amenities = listOf("Charging", "Water")
        ),
        OperatorSpec(
            name = "ZingBus Electric",
            busType = "EV AC Seater Executive (2+2)",
            ac = true, sleeper = false, verified = true, liveTracking = true, freeCancel = true, womenSafe = true,
            rating = 4.8, reviews = 764, departureHour = 10, departureMin = 0, priceOffset = 60,
            amenities = listOf("WiFi", "Charging", "Water", "GPS Tracking")
        )
    )

    fun searchTrips(fromCity: String, toCity: String): List<BusTrip> {
        val cleanFrom = fromCity.trim().ifBlank { "Pune" }
        val cleanTo = toCity.trim().ifBlank { "Mumbai" }
        val baseDurationMin = estimateDurationMinutes(cleanFrom, cleanTo)
        val baseFare = estimateBaseFare(cleanFrom, cleanTo)
        val boarding = buildBoardingPoints(cleanFrom)
        val dropping = buildDroppingPoints(cleanTo)

        return operatorSpecs.mapIndexed { idx, spec ->
            val depMin = spec.departureHour * 60 + spec.departureMin
            val durationMin = (baseDurationMin + (idx - 2) * 15).coerceAtLeast(150)
            val arrMin = (depMin + durationMin) % (24 * 60)
            val price = (baseFare + spec.priceOffset).coerceAtLeast(290)
            val seats = buildSeatLayout(price, spec.sleeper, idx)
            val seatsLeft = seats.count { it.status == SeatStatus.AVAILABLE || it.status == SeatStatus.LADIES_ONLY }
            val hours = durationMin / 60
            val mins = durationMin % 60
            val durationText = if (mins == 0) "${hours}h" else "${hours}h ${mins}m"

            BusTrip(
                tripId = "${cleanFrom.take(3).uppercase()}_${cleanTo.take(3).uppercase()}_$idx",
                operatorName = spec.name,
                busType = spec.busType,
                fromCity = cleanFrom,
                toCity = cleanTo,
                departureTime = formatMinutes(depMin),
                arrivalTime = formatMinutes(arrMin),
                departureMinutes = depMin,
                durationMinutes = durationMin,
                durationText = durationText,
                basePrice = price,
                seatsLeft = seatsLeft,
                rating = spec.rating,
                reviewCount = spec.reviews,
                ac = spec.ac,
                sleeper = spec.sleeper,
                verifiedOperator = spec.verified,
                liveTracking = spec.liveTracking,
                freeCancellation = spec.freeCancel,
                womenSafe = spec.womenSafe,
                amenities = spec.amenities,
                boardingPoints = shiftPointTimes(boarding, depMin),
                droppingPoints = shiftPointTimes(dropping, arrMin),
                cancellationSlabs = if (spec.freeCancel) {
                    listOf(
                        CancellationSlab("More than 12 hrs before departure", 100, "Free cancellation"),
                        CancellationSlab("4 to 12 hrs before departure", 75, "25% deduction"),
                        CancellationSlab("Less than 4 hrs before departure", 0, "Non-refundable")
                    )
                } else {
                    defaultSlabs
                },
                seats = seats,
                routeStops = listOf(
                    "$cleanFrom Central Pickup",
                    "$cleanFrom Expressway Bypass",
                    "Highway Food Plaza Halt (20m)",
                    "$cleanTo Entry Toll",
                    "$cleanTo Main Terminal"
                )
            )
        }
    }

    private fun estimateDurationMinutes(from: String, to: String): Int {
        val pair = setOf(from.lowercase(), to.lowercase())
        return when (pair) {
            setOf("pune", "mumbai") -> 210
            setOf("delhi", "jaipur") -> 315
            setOf("delhi", "chandigarh") -> 290
            setOf("chennai", "bengaluru") -> 375
            setOf("bengaluru", "mysuru") -> 185
            setOf("bengaluru", "hyderabad") -> 525
            setOf("mumbai", "goa") -> 690
            setOf("pune", "bengaluru") -> 840
            setOf("ahmedabad", "mumbai") -> 540
            setOf("pune", "nashik") -> 300
            else -> 390
        }
    }

    private fun estimateBaseFare(from: String, to: String): Int {
        val pair = setOf(from.lowercase(), to.lowercase())
        return when (pair) {
            setOf("pune", "mumbai") -> 520
            setOf("delhi", "jaipur") -> 620
            setOf("delhi", "chandigarh") -> 590
            setOf("chennai", "bengaluru") -> 740
            setOf("bengaluru", "mysuru") -> 380
            setOf("bengaluru", "hyderabad") -> 990
            setOf("mumbai", "goa") -> 1120
            setOf("pune", "bengaluru") -> 1360
            setOf("ahmedabad", "mumbai") -> 890
            setOf("pune", "nashik") -> 480
            else -> 760
        }
    }

    private fun buildBoardingPoints(city: String): List<BoardingPoint> = listOf(
        BoardingPoint("b1", "$city Main Bus Stand", "", "Platform 4, near Metro Gate"),
        BoardingPoint("b2", "$city Bypass Highway Junction", "", "Opposite Grand Plaza Hotel"),
        BoardingPoint("b3", "$city IT Park Circle", "", "Pickup Bay B, Service Road")
    )

    private fun buildDroppingPoints(city: String): List<BoardingPoint> = listOf(
        BoardingPoint("d1", "$city Outer Ring Entry", "", "Near Expressway Toll Plaza"),
        BoardingPoint("d2", "$city Central Railway Square", "", "Exit Gate 2 Taxi Bay"),
        BoardingPoint("d3", "$city Main Terminus", "", "Arrival Bay 1")
    )

    private fun shiftPointTimes(points: List<BoardingPoint>, baseMin: Int): List<BoardingPoint> =
        points.mapIndexed { idx, pt ->
            pt.copy(time = formatMinutes((baseMin + idx * 20) % (24 * 60)))
        }

    private fun buildSeatLayout(basePrice: Int, sleeper: Boolean, seed: Int): List<SeatItem> {
        val result = mutableListOf<SeatItem>()
        val decks = if (sleeper) listOf(SeatDeck.LOWER, SeatDeck.UPPER) else listOf(SeatDeck.LOWER)
        val rows = if (sleeper) 5 else 7

        decks.forEachIndexed { deckIdx, deck ->
            val prefix = if (deck == SeatDeck.LOWER) "L" else "U"
            val deckPremium = if (deck == SeatDeck.UPPER) 60 else 0
            for (r in 0 until rows) {
                val cols = if (sleeper) listOf(0, 2, 3) else listOf(0, 2, 3)
                cols.forEachIndexed { colIdx, col ->
                    val seatIndex = r * 3 + colIdx + 1
                    val seatNo = "$prefix$seatIndex"
                    val hash = (seatIndex * 7 + seed * 13 + deckIdx * 5) % 11
                    val status = when {
                        hash == 0 || hash == 3 || hash == 6 -> SeatStatus.BOOKED
                        hash == 2 -> SeatStatus.LADIES_ONLY
                        hash == 9 && r == rows - 1 -> SeatStatus.UNAVAILABLE
                        else -> SeatStatus.AVAILABLE
                    }
                    val type = if (sleeper) SeatType.SLEEPER else SeatType.SEATER
                    val singlePremium = if (col == 0) 80 else 0
                    result.add(
                        SeatItem(
                            seatNo = seatNo,
                            deck = deck,
                            row = r,
                            column = col,
                            type = type,
                            price = basePrice + deckPremium + singlePremium,
                            status = status
                        )
                    )
                }
            }
        }
        return result
    }

    fun calculateCouponDiscount(coupon: PromoOffer, subtotal: Int): Int {
        if (subtotal < coupon.minAmount) return 0
        val raw = if (coupon.discountFlat > 0) {
            coupon.discountFlat
        } else {
            (subtotal * coupon.discountPct) / 100
        }
        return raw.coerceAtMost(coupon.maxDiscount).coerceAtMost(subtotal)
    }

    private fun formatMinutes(totalMin: Int): String {
        val h24 = (totalMin / 60) % 24
        val m = totalMin % 60
        val period = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return String.format("%d:%02d %s", h12, m, period)
    }
}
