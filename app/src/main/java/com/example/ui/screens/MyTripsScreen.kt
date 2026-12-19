package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.ui.components.BadgeChip
import com.example.ui.components.EmptyStateView
import com.example.ui.components.formatInr
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldTertiary
import com.example.viewmodel.UiState

@Composable
fun MyTripsScreen(
    bookingsState: UiState<List<Booking>>,
    onOpenTicket: (Booking) -> Unit,
    onBookNewTrip: () -> Unit
) {
    val tabs = listOf(BookingStatus.CONFIRMED, BookingStatus.COMPLETED, BookingStatus.CANCELLED)
    var selectedIndex by remember { mutableIntStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Text("My Trips", style = MaterialTheme.typography.headlineLarge)
            Text(
                text = "Your e-tickets, boarding points & refund status",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        PrimaryTabRow(
            selectedTabIndex = selectedIndex,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            tabs.forEachIndexed { idx, status ->
                Tab(
                    selected = selectedIndex == idx,
                    onClick = { selectedIndex = idx },
                    text = { Text(status.label) },
                    modifier = Modifier.testTag("trips_tab_${status.name.lowercase()}")
                )
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        when (bookingsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                EmptyStateView(
                    icon = Icons.Rounded.ConfirmationNumber,
                    title = "Couldn't load trips",
                    subtitle = bookingsState.message
                )
            }
            is UiState.Success -> {
                val activeStatus = tabs[selectedIndex]
                val filtered = bookingsState.data.filter { BookingStatus.fromRaw(it.status) == activeStatus }
                if (filtered.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.ConfirmationNumber,
                        title = "No ${activeStatus.label.lowercase()} trips",
                        subtitle = if (activeStatus == BookingStatus.CONFIRMED) {
                            "Search intercity routes, pick exact seats, and your e-ticket will appear here."
                        } else {
                            "Trips marked as ${activeStatus.label.lowercase()} will appear in this tab."
                        },
                        action = if (activeStatus == BookingStatus.CONFIRMED) {
                            {
                                Button(onClick = onBookNewTrip, modifier = Modifier.testTag("empty_trips_search_button")) {
                                    Text("Search Buses")
                                }
                            }
                        } else null
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                                .align(Alignment.TopCenter),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filtered, key = { it.id }) { booking ->
                                TripCard(booking = booking, onClick = { onOpenTicket(booking) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TripCard(booking: Booking, onClick: () -> Unit) {
    val status = BookingStatus.fromRaw(booking.status)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("trip_booking_${booking.pnr}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PNR ${booking.pnr}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
                BadgeChip(
                    text = status.label,
                    containerColor = when (status) {
                        BookingStatus.CONFIRMED -> EmeraldContainer
                        BookingStatus.CANCELLED -> CrimsonContainer
                        BookingStatus.COMPLETED -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    contentColor = when (status) {
                        BookingStatus.CONFIRMED -> EmeraldTertiary
                        BookingStatus.CANCELLED -> CrimsonPrimary
                        BookingStatus.COMPLETED -> Color(0xFF475569)
                    }
                )
            }
            Text(
                text = "${booking.fromCity} → ${booking.toCity}",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "${booking.travelDate} • ${booking.departureTime} - ${booking.arrivalTime} • ${booking.operatorName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Seats: ${booking.seats.joinToString(", ")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = if (status == BookingStatus.CANCELLED && booking.refundAmount > 0L) {
                        "Refund: ${formatInr(booking.refundAmount)}"
                    } else {
                        formatInr(booking.totalAmount)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = if (status == BookingStatus.CANCELLED) EmeraldTertiary else MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
