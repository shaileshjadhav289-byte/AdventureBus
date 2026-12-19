package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class BusGoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun handleStreamError(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, op, path)
        }
        throw error
    }

    // ---------------- Profile ----------------

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user read" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, uid) }
        )
    }

    suspend fun ensureProfileExists(name: String, email: String, photoUrl: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = name.trim().ifBlank { "BusGo Traveler" }.take(80)
                val safeEmail = email.trim().ifBlank { "traveler@busgo.app" }.take(120)
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "name" to safeName,
                    "email" to safeEmail,
                    "gender" to Gender.UNSPECIFIED.name,
                    "preferredLanguage" to AppLanguage.EN.code,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (photoUrl.isNotBlank()) {
                    payload["photoUrl"] = photoUrl.take(500)
                }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        name: String,
        phone: String,
        gender: Gender,
        language: AppLanguage
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 1..80) { "Name must be between 1 and 80 characters." }
            val cleanPhone = phone.trim()
            require(cleanPhone.length <= 20) { "Phone number is too long." }
            val ref = db.collection("users").document(uid)
            path = ref.path
            val updates = mapOf<String, Any>(
                "name" to cleanName,
                "phone" to cleanPhone,
                "gender" to gender.name,
                "preferredLanguage" to language.code,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---------------- Saved Passengers ----------------

    fun observePassengers(userId: String): Flow<List<SavedPassenger>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user read" }
        val path = "users/$uid/passengers"
        emitAll(
            db.collection("users").document(uid).collection("passengers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SavedPassenger::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.name.lowercase() }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun addPassenger(name: String, age: Int, gender: Gender): Result<Unit> {
        var path = "users/passengers"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            require(cleanName.length in 2..80) { "Passenger name must be at least 2 characters." }
            require(age in 1..120) { "Age must be between 1 and 120." }
            val safeGender = if (gender == Gender.UNSPECIFIED) Gender.OTHER else gender
            val ref = db.collection("users").document(uid).collection("passengers").document()
            path = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "name" to cleanName,
                    "age" to age,
                    "gender" to safeGender.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePassenger(passengerId: String, name: String, age: Int, gender: Gender): Result<Unit> {
        var path = "users/passengers/$passengerId"
        return try {
            val uid = requireUserId()
            require(passengerId.isNotBlank()) { "Passenger ID missing." }
            val cleanName = name.trim()
            require(cleanName.length in 2..80) { "Passenger name must be at least 2 characters." }
            require(age in 1..120) { "Age must be between 1 and 120." }
            val safeGender = if (gender == Gender.UNSPECIFIED) Gender.OTHER else gender
            val ref = db.collection("users").document(uid).collection("passengers").document(passengerId)
            path = ref.path
            ref.update(
                mapOf(
                    "name" to cleanName,
                    "age" to age,
                    "gender" to safeGender.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePassenger(passengerId: String): Result<Unit> {
        var path = "users/passengers/$passengerId"
        return try {
            val uid = requireUserId()
            require(passengerId.isNotBlank()) { "Passenger ID missing." }
            val ref = db.collection("users").document(uid).collection("passengers").document(passengerId)
            path = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---------------- Recent Searches ----------------

    fun observeRecentSearches(userId: String): Flow<List<RecentSearch>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user read" }
        val path = "users/$uid/recent_searches"
        emitAll(
            db.collection("users").document(uid).collection("recent_searches")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(6)
                .snapshots()
                .map { snap ->
                    snap.toObjects(RecentSearch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun saveRecentSearch(
        fromCity: String,
        toCity: String,
        travelDate: String,
        passengerCount: Int
    ): Result<Unit> {
        var path = "users/recent_searches"
        return try {
            val uid = requireUserId()
            val cleanFrom = fromCity.trim().take(60)
            val cleanTo = toCity.trim().take(60)
            require(cleanFrom.length >= 2 && cleanTo.length >= 2) { "Select valid cities." }
            val docId = "${cleanFrom.lowercase().replace(Regex("[^a-z0-9]"), "")}_${cleanTo.lowercase().replace(Regex("[^a-z0-9]"), "")}"
            val ref = db.collection("users").document(uid).collection("recent_searches").document(docId)
            path = ref.path
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "travelDate" to travelDate.take(30),
                        "passengerCount" to passengerCount.coerceIn(1, 6),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "fromCity" to cleanFrom,
                        "toCity" to cleanTo,
                        "travelDate" to travelDate.take(30),
                        "passengerCount" to passengerCount.coerceIn(1, 6),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------------- Bookings ----------------

    fun observeBookings(userId: String): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user read" }
        val path = "users/$uid/bookings"
        emitAll(
            db.collection("users").document(uid).collection("bookings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun createBooking(
        trip: BusTrip,
        travelDate: String,
        boarding: BoardingPoint,
        dropping: BoardingPoint,
        seats: List<String>,
        passengers: List<PassengerFormEntry>,
        contactPhone: String,
        contactEmail: String,
        baseFare: Int,
        gstAmount: Int,
        convenienceFee: Int,
        addonAmount: Int,
        discountAmount: Int,
        totalAmount: Int,
        couponCode: String,
        paymentMethod: PaymentMethod,
        freeCancellation: Boolean
    ): Result<Booking> {
        var path = "users/bookings"
        return try {
            val uid = requireUserId()
            require(seats.size in 1..6) { "Select between 1 and 6 seats." }
            val cleanPhone = contactPhone.trim()
            require(cleanPhone.length in 7..20) { "Enter a valid contact phone number." }
            val cleanEmail = contactEmail.trim()
            require(cleanEmail.length in 3..120) { "Enter a valid contact email." }

            val pnr = generatePnr()
            val passengerSummary = passengers.joinToString(", ") {
                "${it.name.trim()} (${it.age}, ${it.gender.name.first()})"
            }.take(400)

            val ref = db.collection("users").document(uid).collection("bookings").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "pnr" to pnr,
                "tripId" to trip.tripId.take(64),
                "operatorName" to trip.operatorName.take(80),
                "busType" to trip.busType.take(80),
                "fromCity" to trip.fromCity.take(60),
                "toCity" to trip.toCity.take(60),
                "travelDate" to travelDate.take(30),
                "departureTime" to trip.departureTime.take(20),
                "arrivalTime" to trip.arrivalTime.take(20),
                "durationText" to trip.durationText.take(30),
                "boardingPoint" to "${boarding.name} (${boarding.time})".take(140),
                "droppingPoint" to "${dropping.name} (${dropping.time})".take(140),
                "seats" to seats,
                "passengerSummary" to passengerSummary,
                "contactPhone" to cleanPhone,
                "contactEmail" to cleanEmail,
                "baseFare" to baseFare.coerceAtLeast(0),
                "gstAmount" to gstAmount.coerceAtLeast(0),
                "convenienceFee" to convenienceFee.coerceAtLeast(0),
                "addonAmount" to addonAmount.coerceAtLeast(0),
                "discountAmount" to discountAmount.coerceAtLeast(0),
                "totalAmount" to totalAmount.coerceAtLeast(0),
                "paymentMethod" to paymentMethod.name,
                "status" to BookingStatus.CONFIRMED.name,
                "refundAmount" to 0,
                "refundStatus" to RefundStatus.NONE.name,
                "freeCancellation" to freeCancellation,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (couponCode.isNotBlank()) {
                payload["couponCode"] = couponCode.trim().take(30)
            }

            ref.set(payload).await()
            val booking = Booking(
                id = ref.id,
                userId = uid,
                pnr = pnr,
                tripId = trip.tripId,
                operatorName = trip.operatorName,
                busType = trip.busType,
                fromCity = trip.fromCity,
                toCity = trip.toCity,
                travelDate = travelDate,
                departureTime = trip.departureTime,
                arrivalTime = trip.arrivalTime,
                durationText = trip.durationText,
                boardingPoint = "${boarding.name} (${boarding.time})",
                droppingPoint = "${dropping.name} (${dropping.time})",
                seats = seats,
                passengerSummary = passengerSummary,
                contactPhone = cleanPhone,
                contactEmail = cleanEmail,
                baseFare = baseFare.toLong(),
                gstAmount = gstAmount.toLong(),
                convenienceFee = convenienceFee.toLong(),
                addonAmount = addonAmount.toLong(),
                discountAmount = discountAmount.toLong(),
                totalAmount = totalAmount.toLong(),
                couponCode = couponCode.trim(),
                paymentMethod = paymentMethod.name,
                status = BookingStatus.CONFIRMED.name,
                refundAmount = 0L,
                refundStatus = RefundStatus.NONE.name,
                freeCancellation = freeCancellation
            )
            Result.success(booking)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelBooking(booking: Booking): Result<Int> {
        var path = "users/bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            require(booking.id.isNotBlank()) { "Booking ID missing." }
            val refundQuote = calculateRefundQuote(booking)
            val ref = db.collection("users").document(uid).collection("bookings").document(booking.id)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to BookingStatus.CANCELLED.name,
                    "refundAmount" to refundQuote,
                    "refundStatus" to RefundStatus.INITIATED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(refundQuote)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun calculateRefundQuote(booking: Booking): Int {
        val total = booking.totalAmount.toInt()
        val pct = if (booking.freeCancellation) 95 else 75
        return ((booking.baseFare.toInt() * pct) / 100).coerceIn(0, total)
    }

    // ---------------- Support Tickets ----------------

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing cross-user read" }
        val path = "users/$uid/support_tickets"
        emitAll(
            db.collection("users").document(uid).collection("support_tickets")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun createSupportTicket(
        bookingPnr: String,
        category: SupportCategory,
        description: String
    ): Result<Unit> {
        var path = "users/support_tickets"
        return try {
            val uid = requireUserId()
            val cleanDesc = description.trim()
            require(cleanDesc.length in 5..600) { "Please describe your issue (at least 5 characters)." }
            val ref = db.collection("users").document(uid).collection("support_tickets").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "category" to category.name,
                "description" to cleanDesc,
                "status" to "OPEN",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (bookingPnr.isNotBlank()) {
                payload["bookingPnr"] = bookingPnr.trim().take(24)
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun generatePnr(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "BG$suffix"
    }
}
