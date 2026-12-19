package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOut
import com.example.data.BusGoRepository
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.MyTripsScreen
import com.example.ui.screens.OffersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ResultsScreen
import com.example.ui.screens.SearchHomeScreen
import com.example.ui.screens.SeatSelectionScreen
import com.example.ui.screens.TicketScreen
import com.example.viewmodel.AppScreen
import com.example.viewmodel.BusGoViewModel
import com.example.viewmodel.MainTab
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun BusGoApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedBusGoRoot(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                userName = user.displayName.orEmpty(),
                userPhotoUrl = user.photoUrl?.toString().orEmpty()
            )
        }
    }
}

@Composable
private fun AuthenticatedBusGoRoot(
    currentUserId: String,
    userEmail: String,
    userName: String,
    userPhotoUrl: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: BusGoViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                BusGoViewModel(
                    repository = BusGoRepository(db),
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    userName = userName,
                    userPhotoUrl = userPhotoUrl
                )
            }
        }
    )

    val screen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val searchState by viewModel.searchState.collectAsStateWithLifecycle()
    val bookingDraft by viewModel.bookingDraft.collectAsStateWithLifecycle()
    val pendingCoupon by viewModel.pendingCouponCode.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val passengersState by viewModel.passengersState.collectAsStateWithLifecycle()
    val recentSearchesState by viewModel.recentSearchesState.collectAsStateWithLifecycle()
    val bookingsState by viewModel.bookingsState.collectAsStateWithLifecycle()
    val supportTicketsState by viewModel.supportTicketsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val handleSignOut: () -> Unit = {
        signOut(credentialManager = credentialManager, scope = scope)
    }

    when (val active = screen) {
        is AppScreen.Main -> {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets.statusBars,
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = tab == selectedTab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { padding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                    ) {
                        if (useRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = tab == selectedTab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) }
                                    )
                                }
                            }
                        }

                        when (active.tab) {
                            MainTab.SEARCH -> SearchHomeScreen(
                                userName = (profileState as? UiState.Success)?.data?.name ?: userName,
                                searchState = searchState,
                                dateOptions = viewModel.dateOptions,
                                recentSearchesState = recentSearchesState,
                                pendingCouponCode = pendingCoupon,
                                onSelectFrom = viewModel::setFromCity,
                                onSelectTo = viewModel::setToCity,
                                onSwapCities = viewModel::swapCities,
                                onSelectDate = viewModel::selectDate,
                                onChangePassengers = viewModel::updatePassengerCount,
                                onSearch = { viewModel.runSearch() },
                                onQuickCorridor = { from, to -> viewModel.runSearch(from, to) },
                                onOpenOffers = { viewModel.selectTab(MainTab.OFFERS) }
                            )
                            MainTab.TRIPS -> MyTripsScreen(
                                bookingsState = bookingsState,
                                onOpenTicket = viewModel::openTicket,
                                onBookNewTrip = { viewModel.selectTab(MainTab.SEARCH) }
                            )
                            MainTab.OFFERS -> OffersScreen(
                                pendingCouponCode = pendingCoupon,
                                onApplyOffer = viewModel::saveOfferForNextBooking
                            )
                            MainTab.PROFILE -> ProfileScreen(
                                fallbackName = userName,
                                fallbackEmail = userEmail,
                                fallbackPhotoUrl = userPhotoUrl,
                                profileState = profileState,
                                passengersState = passengersState,
                                supportTicketsState = supportTicketsState,
                                onSaveProfile = viewModel::saveProfile,
                                onAddPassenger = viewModel::addPassenger,
                                onDeletePassenger = viewModel::deletePassenger,
                                onSubmitSupportTicket = viewModel::submitSupportTicket,
                                onSignOut = handleSignOut
                            )
                        }
                    }
                }
            }
        }

        is AppScreen.Results -> ResultsScreen(
            searchState = searchState,
            trips = viewModel.filteredSortedTrips(searchState),
            onBack = { viewModel.navigateBack() },
            onToggleFilter = viewModel::toggleFilter,
            onClearFilters = viewModel::clearFilters,
            onSelectSort = viewModel::setSortOption,
            onSelectTrip = viewModel::openTripSeats
        )

        is AppScreen.SeatSelection -> SeatSelectionScreen(
            trip = active.trip,
            draft = bookingDraft,
            onBack = { viewModel.navigateBack() },
            onToggleSeat = viewModel::toggleSeat,
            onSelectBoarding = viewModel::selectBoardingPoint,
            onSelectDropping = viewModel::selectDroppingPoint,
            onProceedCheckout = viewModel::proceedToCheckout
        )

        is AppScreen.Checkout -> CheckoutScreen(
            trip = active.trip,
            travelDate = searchState.dateOption.displayLabel,
            draft = bookingDraft,
            savedPassengers = (passengersState as? UiState.Success)?.data.orEmpty(),
            onBack = { viewModel.navigateBack() },
            onUpdatePassenger = viewModel::updatePassengerEntry,
            onApplySavedPassenger = viewModel::applySavedPassenger,
            onUpdateContact = viewModel::updateContactInfo,
            onCouponInput = viewModel::updateCouponInput,
            onApplyCoupon = viewModel::applyCoupon,
            onRemoveCoupon = viewModel::removeCoupon,
            onToggleInsurance = viewModel::toggleInsurance,
            onToggleFreeCancel = viewModel::toggleFreeCancel,
            onSelectPayment = viewModel::selectPaymentMethod,
            onConfirmPay = viewModel::confirmBooking
        )

        is AppScreen.TicketDetail -> TicketScreen(
            booking = active.booking,
            justBooked = active.justBooked,
            refundQuote = viewModel.calculateRefundQuote(active.booking),
            onBack = { viewModel.navigateBack() },
            onCancelBooking = { viewModel.cancelBooking(active.booking) }
        )
    }
}

private fun tabIcon(tab: MainTab, selected: Boolean): ImageVector = when (tab) {
    MainTab.SEARCH -> if (selected) Icons.Rounded.Search else Icons.Outlined.Search
    MainTab.TRIPS -> if (selected) Icons.Rounded.ConfirmationNumber else Icons.Outlined.ConfirmationNumber
    MainTab.OFFERS -> if (selected) Icons.Rounded.LocalOffer else Icons.Outlined.LocalOffer
    MainTab.PROFILE -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
}
