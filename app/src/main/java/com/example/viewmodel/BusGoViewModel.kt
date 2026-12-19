package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.BoardingPoint
import com.example.data.Booking
import com.example.data.BusCatalog
import com.example.data.BusFilterChip
import com.example.data.BusGoRepository
import com.example.data.BusSortOption
import com.example.data.BusTrip
import com.example.data.Gender
import com.example.data.PassengerFormEntry
import com.example.data.PaymentMethod
import com.example.data.PromoOffer
import com.example.data.RecentSearch
import com.example.data.SavedPassenger
import com.example.data.SeatItem
import com.example.data.SeatStatus
import com.example.data.SupportCategory
import com.example.data.SupportTicket
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MainTab(val label: String) {
    SEARCH("Search"),
    TRIPS("My Trips"),
    OFFERS("Offers"),
    PROFILE("Profile")
}

sealed interface AppScreen {
    data class Main(val tab: MainTab = MainTab.SEARCH) : AppScreen
    data object Results : AppScreen
    data class SeatSelection(val trip: BusTrip) : AppScreen
    data class Checkout(val trip: BusTrip) : AppScreen
    data class TicketDetail(val booking: Booking, val justBooked: Boolean = false) : AppScreen
}

data class TravelDateOption(
    val displayLabel: String,
    val dayLabel: String,
    val storageLabel: String,
    val offsetDays: Int
)

data class SearchFormState(
    val fromCity: String = "Pune",
    val toCity: String = "Mumbai",
    val dateOption: TravelDateOption = buildDateOptions().first(),
    val passengerCount: Int = 1,
    val activeFilters: Set<BusFilterChip> = emptySet(),
    val sortOption: BusSortOption = BusSortOption.PRICE_LOW,
    val results: List<BusTrip> = emptyList()
)

data class BookingDraftState(
    val trip: BusTrip? = null,
    val selectedSeats: List<SeatItem> = emptyList(),
    val boardingPoint: BoardingPoint? = null,
    val droppingPoint: BoardingPoint? = null,
    val passengers: List<PassengerFormEntry> = emptyList(),
    val contactPhone: String = "",
    val contactEmail: String = "",
    val couponInput: String = "",
    val appliedCoupon: PromoOffer? = null,
    val couponMessage: String? = null,
    val addInsurance: Boolean = false,
    val addFreeCancel: Boolean = false,
    val paymentMethod: PaymentMethod = PaymentMethod.UPI,
    val holdSecondsRemaining: Int = SEAT_HOLD_SECONDS,
    val isSubmitting: Boolean = false
) {
    val baseFare: Int get() = selectedSeats.sumOf { it.price }
    val gstAmount: Int get() = if (baseFare > 0) ((baseFare * 5) / 100) else 0
    val convenienceFee: Int get() = if (selectedSeats.isNotEmpty()) 30 else 0
    val insuranceFee: Int get() = if (addInsurance) selectedSeats.size * 19 else 0
    val freeCancelFee: Int get() = if (addFreeCancel) selectedSeats.size * 49 else 0
    val addonAmount: Int get() = insuranceFee + freeCancelFee
    val discountAmount: Int
        get() = appliedCoupon?.let { BusCatalog.calculateCouponDiscount(it, baseFare) } ?: 0
    val totalAmount: Int
        get() = (baseFare + gstAmount + convenienceFee + addonAmount - discountAmount).coerceAtLeast(0)
}

fun buildDateOptions(): List<TravelDateOption> {
    val cal = Calendar.getInstance()
    val dayFmt = SimpleDateFormat("EEE", Locale.ENGLISH)
    val shortFmt = SimpleDateFormat("d MMM", Locale.ENGLISH)
    return (0..6).map { offset ->
        val c = cal.clone() as Calendar
        c.add(Calendar.DAY_OF_YEAR, offset)
        val dayName = when (offset) {
            0 -> "Today"
            1 -> "Tomorrow"
            else -> dayFmt.format(c.time)
        }
        val dateText = shortFmt.format(c.time)
        TravelDateOption(
            displayLabel = "$dayName, $dateText",
            dayLabel = dayName,
            storageLabel = dateText,
            offsetDays = offset
        )
    }
}

private const val SEAT_HOLD_SECONDS = 600

class BusGoViewModel(
    private val repository: BusGoRepository,
    val currentUserId: String,
    val userEmail: String,
    val userName: String,
    val userPhotoUrl: String
) : ViewModel() {

    val dateOptions: List<TravelDateOption> = buildDateOptions()

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Main(MainTab.SEARCH))
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _selectedTab = MutableStateFlow(MainTab.SEARCH)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _searchState = MutableStateFlow(SearchFormState(dateOption = dateOptions.first()))
    val searchState: StateFlow<SearchFormState> = _searchState.asStateFlow()

    private val _bookingDraft = MutableStateFlow(BookingDraftState(contactEmail = userEmail))
    val bookingDraft: StateFlow<BookingDraftState> = _bookingDraft.asStateFlow()

    private val _pendingCouponCode = MutableStateFlow<String?>(null)
    val pendingCouponCode: StateFlow<String?> = _pendingCouponCode.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private var holdTimerJob: Job? = null

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error -> emitStreamError(error, "profile") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val passengersState: StateFlow<UiState<List<SavedPassenger>>> = repository.observePassengers(currentUserId)
        .map<List<SavedPassenger>, UiState<List<SavedPassenger>>> { UiState.Success(it) }
        .catch { error -> emitStreamError(error, "passengers") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val recentSearchesState: StateFlow<UiState<List<RecentSearch>>> = repository.observeRecentSearches(currentUserId)
        .map<List<RecentSearch>, UiState<List<RecentSearch>>> { UiState.Success(it) }
        .catch { error -> emitStreamError(error, "recent searches") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val bookingsState: StateFlow<UiState<List<Booking>>> = repository.observeBookings(currentUserId)
        .map<List<Booking>, UiState<List<Booking>>> { UiState.Success(it) }
        .catch { error -> emitStreamError(error, "bookings") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val supportTicketsState: StateFlow<UiState<List<SupportTicket>>> = repository.observeSupportTickets(currentUserId)
        .map<List<SupportTicket>, UiState<List<SupportTicket>>> { UiState.Success(it) }
        .catch { error -> emitStreamError(error, "support tickets") }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(userName, userEmail, userPhotoUrl)
        }
    }

    private suspend fun kotlinx.coroutines.flow.FlowCollector<UiState<Nothing>>.emitStreamError(
        error: Throwable,
        label: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        emit(UiState.Error(rootError.message ?: "Unable to load $label"))
    }

    // ---------------- Navigation ----------------

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
        _currentScreen.value = AppScreen.Main(tab)
    }

    fun navigateBack(): Boolean {
        val current = _currentScreen.value
        return when (current) {
            is AppScreen.Main -> {
                if (current.tab != MainTab.SEARCH) {
                    selectTab(MainTab.SEARCH)
                    true
                } else {
                    false
                }
            }
            is AppScreen.Results -> {
                _currentScreen.value = AppScreen.Main(MainTab.SEARCH)
                true
            }
            is AppScreen.SeatSelection -> {
                stopSeatHoldTimer()
                _currentScreen.value = AppScreen.Results
                true
            }
            is AppScreen.Checkout -> {
                _currentScreen.value = AppScreen.SeatSelection(current.trip)
                true
            }
            is AppScreen.TicketDetail -> {
                _selectedTab.value = MainTab.TRIPS
                _currentScreen.value = AppScreen.Main(MainTab.TRIPS)
                true
            }
        }
    }

    fun openTicket(booking: Booking) {
        _currentScreen.value = AppScreen.TicketDetail(booking, justBooked = false)
    }

    // ---------------- Search & Filters ----------------

    fun setFromCity(city: String) {
        _searchState.update { state ->
            val updatedTo = if (state.toCity.equals(city, ignoreCase = true)) state.fromCity else state.toCity
            state.copy(fromCity = city, toCity = updatedTo)
        }
    }

    fun setToCity(city: String) {
        _searchState.update { state ->
            val updatedFrom = if (state.fromCity.equals(city, ignoreCase = true)) state.toCity else state.fromCity
            state.copy(fromCity = updatedFrom, toCity = city)
        }
    }

    fun swapCities() {
        _searchState.update { it.copy(fromCity = it.toCity, toCity = it.fromCity) }
    }

    fun selectDate(option: TravelDateOption) {
        _searchState.update { it.copy(dateOption = option) }
    }

    fun updatePassengerCount(delta: Int) {
        _searchState.update {
            it.copy(passengerCount = (it.passengerCount + delta).coerceIn(1, 6))
        }
    }

    fun runSearch(fromOverride: String? = null, toOverride: String? = null) {
        val current = _searchState.value
        val from = (fromOverride ?: current.fromCity).trim()
        val to = (toOverride ?: current.toCity).trim()
        if (from.isBlank() || to.isBlank() || from.equals(to, ignoreCase = true)) {
            emitMessage("Please choose two different cities.")
            return
        }
        val trips = BusCatalog.searchTrips(from, to)
        _searchState.update {
            it.copy(
                fromCity = from,
                toCity = to,
                results = trips,
                activeFilters = emptySet()
            )
        }
        _currentScreen.value = AppScreen.Results
        viewModelScope.launch {
            repository.saveRecentSearch(from, to, current.dateOption.storageLabel, current.passengerCount)
        }
    }

    fun toggleFilter(chip: BusFilterChip) {
        _searchState.update { state ->
            val next = if (chip in state.activeFilters) {
                state.activeFilters - chip
            } else {
                state.activeFilters + chip
            }
            state.copy(activeFilters = next)
        }
    }

    fun clearFilters() {
        _searchState.update { it.copy(activeFilters = emptySet()) }
    }

    fun setSortOption(option: BusSortOption) {
        _searchState.update { it.copy(sortOption = option) }
    }

    fun filteredSortedTrips(state: SearchFormState): List<BusTrip> {
        val filtered = state.results.filter { trip ->
            state.activeFilters.all { filter ->
                when (filter) {
                    BusFilterChip.AC -> trip.ac
                    BusFilterChip.SLEEPER -> trip.sleeper
                    BusFilterChip.SEATER -> !trip.sleeper
                    BusFilterChip.LIVE_TRACKING -> trip.liveTracking
                    BusFilterChip.FREE_CANCEL -> trip.freeCancellation
                    BusFilterChip.WOMEN_SAFE -> trip.womenSafe
                }
            }
        }
        return when (state.sortOption) {
            BusSortOption.PRICE_LOW -> filtered.sortedBy { it.basePrice }
            BusSortOption.DEPARTURE_EARLY -> filtered.sortedBy { it.departureMinutes }
            BusSortOption.DURATION_SHORT -> filtered.sortedBy { it.durationMinutes }
            BusSortOption.RATING_HIGH -> filtered.sortedByDescending { it.rating }
        }
    }

    // ---------------- Seat Selection & Hold ----------------

    fun openTripSeats(trip: BusTrip) {
        val profile = (profileState.value as? UiState.Success)?.data
        val defaultCoupon = _pendingCouponCode.value?.let { code ->
            BusCatalog.offers.firstOrNull { it.code.equals(code, ignoreCase = true) }
        }
        _bookingDraft.value = BookingDraftState(
            trip = trip,
            boardingPoint = trip.boardingPoints.firstOrNull(),
            droppingPoint = trip.droppingPoints.lastOrNull(),
            contactPhone = profile?.phone.orEmpty(),
            contactEmail = profile?.email?.ifBlank { userEmail } ?: userEmail,
            couponInput = defaultCoupon?.code.orEmpty(),
            appliedCoupon = defaultCoupon,
            addFreeCancel = trip.freeCancellation
        )
        _currentScreen.value = AppScreen.SeatSelection(trip)
    }

    fun toggleSeat(seat: SeatItem) {
        if (seat.status == SeatStatus.BOOKED || seat.status == SeatStatus.UNAVAILABLE) return
        _bookingDraft.update { draft ->
            val exists = draft.selectedSeats.any { it.seatNo == seat.seatNo }
            if (exists) {
                draft.copy(selectedSeats = draft.selectedSeats.filterNot { it.seatNo == seat.seatNo })
            } else {
                if (draft.selectedSeats.size >= 6) {
                    emitMessage("Maximum 6 seats per booking.")
                    return@update draft
                }
                draft.copy(selectedSeats = (draft.selectedSeats + seat).sortedBy { it.seatNo })
            }
        }
    }

    fun selectBoardingPoint(point: BoardingPoint) {
        _bookingDraft.update { it.copy(boardingPoint = point) }
    }

    fun selectDroppingPoint(point: BoardingPoint) {
        _bookingDraft.update { it.copy(droppingPoint = point) }
    }

    fun proceedToCheckout() {
        val draft = _bookingDraft.value
        val trip = draft.trip ?: return
        if (draft.selectedSeats.isEmpty()) {
            emitMessage("Select at least one seat to continue.")
            return
        }
        val profile = (profileState.value as? UiState.Success)?.data
        val entries = draft.selectedSeats.mapIndexed { index, seat ->
            val existing = draft.passengers.firstOrNull { it.seatNo == seat.seatNo }
            if (existing != null) {
                existing
            } else {
                val defaultGender = when {
                    seat.status == SeatStatus.LADIES_ONLY -> Gender.FEMALE
                    index == 0 && profile?.gender == Gender.FEMALE.name -> Gender.FEMALE
                    else -> Gender.MALE
                }
                PassengerFormEntry(
                    seatNo = seat.seatNo,
                    seatPrice = seat.price,
                    name = if (index == 0) (profile?.name ?: userName) else "",
                    age = "",
                    gender = defaultGender,
                    ladiesSeat = seat.status == SeatStatus.LADIES_ONLY
                )
            }
        }
        _bookingDraft.update {
            it.copy(
                passengers = entries,
                contactEmail = it.contactEmail.ifBlank { profile?.email ?: userEmail },
                contactPhone = it.contactPhone.ifBlank { profile?.phone.orEmpty() },
                holdSecondsRemaining = SEAT_HOLD_SECONDS
            )
        }
        startSeatHoldTimer()
        _currentScreen.value = AppScreen.Checkout(trip)
    }

    private fun startSeatHoldTimer() {
        stopSeatHoldTimer()
        holdTimerJob = viewModelScope.launch {
            while (_bookingDraft.value.holdSecondsRemaining > 0) {
                delay(1000L)
                _bookingDraft.update {
                    it.copy(holdSecondsRemaining = (it.holdSecondsRemaining - 1).coerceAtLeast(0))
                }
            }
            emitMessage("Seat hold expired. Please re-select your seats.")
            val trip = _bookingDraft.value.trip
            if (trip != null && _currentScreen.value is AppScreen.Checkout) {
                _currentScreen.value = AppScreen.SeatSelection(trip)
            }
        }
    }

    private fun stopSeatHoldTimer() {
        holdTimerJob?.cancel()
        holdTimerJob = null
    }

    // ---------------- Checkout & Booking ----------------

    fun updatePassengerEntry(seatNo: String, name: String, age: String, gender: Gender) {
        _bookingDraft.update { draft ->
            val updated = draft.passengers.map { entry ->
                if (entry.seatNo == seatNo) {
                    val safeGender = if (entry.ladiesSeat) Gender.FEMALE else gender
                    entry.copy(
                        name = name.take(60),
                        age = age.filter { it.isDigit() }.take(3),
                        gender = safeGender
                    )
                } else entry
            }
            draft.copy(passengers = updated)
        }
    }

    fun applySavedPassenger(seatNo: String, passenger: SavedPassenger) {
        updatePassengerEntry(
            seatNo = seatNo,
            name = passenger.name,
            age = passenger.age.toString(),
            gender = Gender.fromRaw(passenger.gender)
        )
    }

    fun updateContactInfo(phone: String, email: String) {
        _bookingDraft.update {
            it.copy(
                contactPhone = phone.filter { c -> c.isDigit() || c == '+' || c == ' ' }.take(15),
                contactEmail = email.take(100)
            )
        }
    }

    fun updateCouponInput(code: String) {
        _bookingDraft.update { it.copy(couponInput = code.uppercase().take(20), couponMessage = null) }
    }

    fun applyCoupon(codeOverride: String? = null) {
        val code = (codeOverride ?: _bookingDraft.value.couponInput).trim().uppercase()
        val offer = BusCatalog.offers.firstOrNull { it.code.equals(code, ignoreCase = true) }
        if (offer == null) {
            _bookingDraft.update {
                it.copy(appliedCoupon = null, couponMessage = "Invalid coupon code.")
            }
            return
        }
        val base = _bookingDraft.value.baseFare
        if (base < offer.minAmount) {
            _bookingDraft.update {
                it.copy(
                    appliedCoupon = null,
                    couponInput = offer.code,
                    couponMessage = "Minimum fare ₹${offer.minAmount} required."
                )
            }
            return
        }
        val savings = BusCatalog.calculateCouponDiscount(offer, base)
        _bookingDraft.update {
            it.copy(
                couponInput = offer.code,
                appliedCoupon = offer,
                couponMessage = "Saved ₹$savings with ${offer.code}"
            )
        }
    }

    fun removeCoupon() {
        _bookingDraft.update { it.copy(appliedCoupon = null, couponInput = "", couponMessage = null) }
    }

    fun saveOfferForNextBooking(offer: PromoOffer) {
        _pendingCouponCode.value = offer.code
        emitMessage("${offer.code} ready to apply at checkout!")
    }

    fun toggleInsurance(enabled: Boolean) {
        _bookingDraft.update { it.copy(addInsurance = enabled) }
    }

    fun toggleFreeCancel(enabled: Boolean) {
        _bookingDraft.update { it.copy(addFreeCancel = enabled) }
    }

    fun selectPaymentMethod(method: PaymentMethod) {
        _bookingDraft.update { it.copy(paymentMethod = method) }
    }

    fun confirmBooking() {
        val draft = _bookingDraft.value
        val trip = draft.trip ?: return
        val boarding = draft.boardingPoint ?: trip.boardingPoints.first()
        val dropping = draft.droppingPoint ?: trip.droppingPoints.last()
        if (draft.isSubmitting) return

        // Validate passengers
        for (p in draft.passengers) {
            if (p.name.trim().length < 2) {
                emitMessage("Enter full name for seat ${p.seatNo}.")
                return
            }
            val age = p.age.toIntOrNull()
            if (age == null || age !in 1..120) {
                emitMessage("Enter a valid age (1–120) for seat ${p.seatNo}.")
                return
            }
        }
        val phoneDigits = draft.contactPhone.filter { it.isDigit() }
        if (phoneDigits.length < 7) {
            emitMessage("Enter a valid contact phone number.")
            return
        }
        if (!draft.contactEmail.contains("@")) {
            emitMessage("Enter a valid email address for your e-ticket.")
            return
        }

        _bookingDraft.update { it.copy(isSubmitting = true) }
        viewModelScope.launch {
            delay(500L)
            val result = repository.createBooking(
                trip = trip,
                travelDate = _searchState.value.dateOption.storageLabel,
                boarding = boarding,
                dropping = dropping,
                seats = draft.selectedSeats.map { it.seatNo },
                passengers = draft.passengers,
                contactPhone = draft.contactPhone,
                contactEmail = draft.contactEmail,
                baseFare = draft.baseFare,
                gstAmount = draft.gstAmount,
                convenienceFee = draft.convenienceFee,
                addonAmount = draft.addonAmount,
                discountAmount = draft.discountAmount,
                totalAmount = draft.totalAmount,
                couponCode = draft.appliedCoupon?.code.orEmpty(),
                paymentMethod = draft.paymentMethod,
                freeCancellation = trip.freeCancellation || draft.addFreeCancel
            )
            result.onSuccess { booking ->
                stopSeatHoldTimer()
                _pendingCouponCode.value = null
                _bookingDraft.update { it.copy(isSubmitting = false) }
                _currentScreen.value = AppScreen.TicketDetail(booking, justBooked = true)
                emitMessage("Booking confirmed! PNR ${booking.pnr}")
            }.onFailure { err ->
                _bookingDraft.update { it.copy(isSubmitting = false) }
                emitMessage(err.localizedMessage ?: "Booking failed. Seats are still held.")
            }
        }
    }

    fun calculateRefundQuote(booking: Booking): Int = repository.calculateRefundQuote(booking)

    fun cancelBooking(booking: Booking) {
        viewModelScope.launch {
            repository.cancelBooking(booking)
                .onSuccess { refund ->
                    val updated = booking.copy(
                        status = "CANCELLED",
                        refundAmount = refund.toLong(),
                        refundStatus = "INITIATED"
                    )
                    if (_currentScreen.value is AppScreen.TicketDetail) {
                        _currentScreen.value = AppScreen.TicketDetail(updated, justBooked = false)
                    }
                    emitMessage("Ticket cancelled. Refund of ₹$refund initiated.")
                }
                .onFailure { err ->
                    emitMessage(err.localizedMessage ?: "Could not cancel booking.")
                }
        }
    }

    // ---------------- Profile / Passengers / Support ----------------

    fun saveProfile(name: String, phone: String, gender: Gender, language: AppLanguage) {
        viewModelScope.launch {
            repository.updateProfile(name, phone, gender, language)
                .onSuccess { emitMessage("Profile updated.") }
                .onFailure { emitMessage(it.localizedMessage ?: "Failed to update profile.") }
        }
    }

    fun addPassenger(name: String, ageText: String, gender: Gender) {
        val age = ageText.toIntOrNull()
        if (name.trim().length < 2) {
            emitMessage("Enter passenger name (at least 2 characters).")
            return
        }
        if (age == null || age !in 1..120) {
            emitMessage("Enter valid age between 1 and 120.")
            return
        }
        viewModelScope.launch {
            repository.addPassenger(name, age, gender)
                .onSuccess { emitMessage("Passenger saved.") }
                .onFailure { emitMessage(it.localizedMessage ?: "Failed to save passenger.") }
        }
    }

    fun deletePassenger(passengerId: String) {
        viewModelScope.launch {
            repository.deletePassenger(passengerId)
                .onSuccess { emitMessage("Passenger removed.") }
                .onFailure { emitMessage(it.localizedMessage ?: "Failed to remove passenger.") }
        }
    }

    fun submitSupportTicket(pnr: String, category: SupportCategory, description: String) {
        viewModelScope.launch {
            repository.createSupportTicket(pnr, category, description)
                .onSuccess { emitMessage("Support ticket submitted.") }
                .onFailure { emitMessage(it.localizedMessage ?: "Could not submit ticket.") }
        }
    }

    private fun emitMessage(message: String) {
        _snackbarMessages.tryEmit(message)
    }

    override fun onCleared() {
        super.onCleared()
        stopSeatHoldTimer()
    }

    companion object {
        private const val TAG = "BusGoVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
