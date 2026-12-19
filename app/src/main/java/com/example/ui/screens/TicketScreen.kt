package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Booking
import com.example.data.BookingStatus
import com.example.data.RefundStatus
import com.example.ui.components.BadgeChip
import com.example.ui.components.QrCodeMatrix
import com.example.ui.components.formatInr
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.NavySecondary

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TicketScreen(
    booking: Booking,
    justBooked: Boolean,
    refundQuote: Int,
    onBack: () -> Unit,
    onCancelBooking: () -> Unit
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showCancelDialog by remember { mutableStateOf(false) }
    var showRouteSheet by remember { mutableStateOf(false) }
    val status = BookingStatus.fromRaw(booking.status)
    val refundStatus = RefundStatus.fromRaw(booking.refundStatus)

    val shareTicket = {
        val text = buildString {
            appendLine("BusGo E-Ticket • PNR: ${booking.pnr}")
            appendLine("${booking.fromCity} → ${booking.toCity} (${booking.travelDate})")
            appendLine("Operator: ${booking.operatorName}")
            appendLine("Departure: ${booking.departureTime} • Arrival: ${booking.arrivalTime}")
            appendLine("Boarding: ${booking.boardingPoint}")
            appendLine("Seats: ${booking.seats.joinToString(", ")}")
            appendLine("Passengers: ${booking.passengerSummary}")
            appendLine("Total Paid: ${formatInr(booking.totalAmount)}")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "BusGo Ticket ${booking.pnr}")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share e-ticket"))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ticket_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to trips")
                    }
                },
                title = { Text("E-Ticket", style = MaterialTheme.typography.titleLarge) },
                actions = {
                    IconButton(
                        onClick = { shareTicket() },
                        modifier = Modifier.testTag("share_ticket_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share ticket")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 600.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (justBooked) {
                    item {
                        Surface(
                            color = EmeraldContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldTertiary)
                                Column {
                                    Text(
                                        text = "Booking Confirmed!",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color(0xFF065F46),
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Your e-ticket is saved to My Trips and works offline.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF047857)
                                    )
                                }
                            }
                        }
                    }
                }

                // Boarding Pass Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Navy Header
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(NavySecondary)
                                    .padding(20.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "PNR NUMBER",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = Color.White.copy(alpha = 0.7f)
                                            )
                                            Text(
                                                text = booking.pnr,
                                                style = MaterialTheme.typography.headlineMedium,
                                                color = Color.White,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        BadgeChip(
                                            text = status.label.uppercase(),
                                            containerColor = when (status) {
                                                BookingStatus.CONFIRMED -> EmeraldTertiary
                                                BookingStatus.CANCELLED -> CrimsonPrimary
                                                BookingStatus.COMPLETED -> Color(0xFF475569)
                                            },
                                            contentColor = Color.White
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text(booking.departureTime, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                            Text(booking.fromCity, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(booking.durationText, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.7f))
                                            Icon(Icons.Rounded.DirectionsBus, contentDescription = null, tint = Color(0xFFFFB4AB), modifier = Modifier.size(20.dp))
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(booking.arrivalTime, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                            Text(booking.toCity, style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                                        }
                                    }
                                }
                            }

                            // Details Body
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                TicketField("Operator", booking.operatorName)
                                TicketField("Bus Type", booking.busType)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    TicketField("Travel Date", booking.travelDate, modifier = Modifier.weight(1f))
                                    TicketField("Seats", booking.seats.joinToString(", "), modifier = Modifier.weight(1f))
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                TicketField("Boarding Point", booking.boardingPoint)
                                TicketField("Dropping Point", booking.droppingPoint)
                                TicketField("Passengers", booking.passengerSummary)
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Total Paid (${booking.paymentMethod})", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(formatInr(booking.totalAmount), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                                    }
                                    if (status == BookingStatus.CANCELLED && refundStatus != RefundStatus.NONE) {
                                        Surface(color = CrimsonContainer, shape = RoundedCornerShape(10.dp)) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), horizontalAlignment = Alignment.End) {
                                                Text(refundStatus.label, style = MaterialTheme.typography.labelSmall, color = CrimsonPrimary)
                                                Text(formatInr(booking.refundAmount), style = MaterialTheme.typography.labelLarge, color = CrimsonPrimary)
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.height(4.dp))
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    QrCodeMatrix(seedText = "${booking.pnr}_${booking.fromCity}_${booking.toCity}_${booking.seats.joinToString()}")
                                    Text(
                                        text = "Show this QR code while boarding",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Action Buttons
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { showRouteSheet = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("track_route_button")
                        ) {
                            Icon(Icons.Rounded.Timeline, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("View Corridor Route & Stops")
                        }
                        if (status == BookingStatus.CONFIRMED) {
                            OutlinedButton(
                                onClick = { showCancelDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("cancel_booking_button")
                            ) {
                                Icon(Icons.Rounded.Cancel, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Cancel Ticket & Request Refund")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCancelDialog) {
        AlertDialog(
            onDismissRequest = { showCancelDialog = false },
            title = { Text("Cancel Ticket ${booking.pnr}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Estimated refund quote based on your fare slab:")
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Instant Refund", style = MaterialTheme.typography.titleSmall, color = Color(0xFF065F46))
                            Text(formatInr(refundQuote), style = MaterialTheme.typography.titleLarge, color = EmeraldTertiary)
                        }
                    }
                    Text(
                        text = if (booking.freeCancellation) {
                            "Free Cancellation protection applied (95% of base fare)."
                        } else {
                            "Standard cancellation slab applied (75% of base fare)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showCancelDialog = false
                        onCancelBooking()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_cancel_button")
                ) {
                    Text("Confirm Cancel")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelDialog = false }) { Text("Keep Ticket") }
            }
        )
    }

    if (showRouteSheet) {
        ModalBottomSheet(
            onDismissRequest = { showRouteSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            val stops = listOf(
                booking.boardingPoint,
                "${booking.fromCity} Expressway Bypass",
                "Midway Food Plaza Halt (20 min)",
                "${booking.toCity} Entry Toll Plaza",
                booking.droppingPoint
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Corridor Schedule", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Planned stops and checkpoints for ${booking.operatorName}. Live GPS telemetry activates once connected by the operator.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                stops.forEachIndexed { idx, stop ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(
                                    if (idx == 0) EmeraldContainer
                                    else if (idx == stops.lastIndex) CrimsonContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.LocationOn,
                                contentDescription = null,
                                tint = if (idx == 0) EmeraldTertiary
                                else if (idx == stops.lastIndex) CrimsonPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(stop, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun TicketField(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium
        )
    }
}
