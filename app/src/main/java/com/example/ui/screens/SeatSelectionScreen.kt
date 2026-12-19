package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RadioButtonChecked
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BoardingPoint
import com.example.data.BusTrip
import com.example.data.SeatDeck
import com.example.data.SeatItem
import com.example.data.SeatStatus
import com.example.data.SeatType
import com.example.ui.components.formatInr
import com.example.ui.theme.CrimsonPrimary
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldTertiary
import com.example.ui.theme.LadiesRose
import com.example.ui.theme.LadiesRoseContainer
import com.example.ui.theme.SeatBookedColor
import com.example.ui.theme.SeatUnavailableColor
import com.example.viewmodel.BookingDraftState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeatSelectionScreen(
    trip: BusTrip,
    draft: BookingDraftState,
    onBack: () -> Unit,
    onToggleSeat: (SeatItem) -> Unit,
    onSelectBoarding: (BoardingPoint) -> Unit,
    onSelectDropping: (BoardingPoint) -> Unit,
    onProceedCheckout: () -> Unit
) {
    BackHandler(onBack = onBack)
    val availableDecks = remember(trip.tripId) {
        trip.seats.map { it.deck }.distinct()
    }
    var activeDeck by remember { mutableStateOf(availableDecks.firstOrNull() ?: SeatDeck.LOWER) }
    var showPolicyDialog by remember { mutableStateOf(false) }

    val deckSeats = remember(trip.seats, activeDeck) {
        trip.seats.filter { it.deck == activeDeck }
    }
    val rowNumbers = remember(deckSeats) {
        deckSeats.map { it.row }.distinct().sorted()
    }
    val selectedSeatNos = remember(draft.selectedSeats) {
        draft.selectedSeats.map { it.seatNo }.toSet()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("seat_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text(
                            text = trip.operatorName,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${trip.departureTime} → ${trip.arrivalTime} • ${trip.durationText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showPolicyDialog = true },
                        modifier = Modifier.testTag("policy_button")
                    ) {
                        Icon(Icons.Rounded.Info, contentDescription = "Cancellation policy")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (draft.selectedSeats.isEmpty()) {
                                "Pick up to 6 seats"
                            } else {
                                "Seats: ${draft.selectedSeats.joinToString(", ") { it.seatNo }}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (draft.selectedSeats.isEmpty()) {
                                "Tap available seats above"
                            } else {
                                "${formatInr(draft.baseFare)} + taxes"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = if (draft.selectedSeats.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Button(
                        onClick = onProceedCheckout,
                        enabled = draft.selectedSeats.isNotEmpty(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("proceed_checkout_button")
                    ) {
                        Text(
                            text = "Continue",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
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
                    .widthIn(max = 640.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Legend
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        SeatLegendItem(color = EmeraldContainer, border = EmeraldTertiary, label = "Available")
                        SeatLegendItem(color = CrimsonPrimary, border = CrimsonPrimary, label = "Selected")
                        SeatLegendItem(color = LadiesRoseContainer, border = LadiesRose, label = "Ladies")
                        SeatLegendItem(color = SeatBookedColor, border = SeatBookedColor, label = "Booked")
                    }
                }

                // Deck Switcher
                if (availableDecks.size > 1) {
                    item {
                        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                            availableDecks.forEachIndexed { index, deck ->
                                SegmentedButton(
                                    selected = deck == activeDeck,
                                    onClick = { activeDeck = deck },
                                    shape = SegmentedButtonDefaults.itemShape(
                                        index = index,
                                        count = availableDecks.size
                                    ),
                                    modifier = Modifier.testTag("deck_${deck.name.lowercase()}")
                                ) {
                                    Text(deck.label)
                                }
                            }
                        }
                    }
                }

                // Interactive Bus Seat Layout
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Front / Driver header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${activeDeck.label} • 10 min hold at checkout",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.DirectionsBus,
                                            contentDescription = "Front of bus",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text("Front", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))

                            rowNumbers.forEach { r ->
                                val rowSeats = deckSeats.filter { it.row == r }
                                val leftSeat = rowSeats.firstOrNull { it.column == 0 }
                                val rightInner = rowSeats.firstOrNull { it.column == 2 }
                                val rightWindow = rowSeats.firstOrNull { it.column == 3 }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (leftSeat != null) {
                                        SeatCell(
                                            seat = leftSeat,
                                            isSelected = leftSeat.seatNo in selectedSeatNos,
                                            onClick = { onToggleSeat(leftSeat) },
                                            modifier = Modifier.width(86.dp)
                                        )
                                    } else {
                                        Spacer(Modifier.width(86.dp))
                                    }

                                    // Aisle
                                    Spacer(Modifier.width(24.dp))

                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        if (rightInner != null) {
                                            SeatCell(
                                                seat = rightInner,
                                                isSelected = rightInner.seatNo in selectedSeatNos,
                                                onClick = { onToggleSeat(rightInner) },
                                                modifier = Modifier.width(86.dp)
                                            )
                                        }
                                        if (rightWindow != null) {
                                            SeatCell(
                                                seat = rightWindow,
                                                isSelected = rightWindow.seatNo in selectedSeatNos,
                                                onClick = { onToggleSeat(rightWindow) },
                                                modifier = Modifier.width(86.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Boarding Points
                item {
                    PointSelectionCard(
                        title = "Boarding Point",
                        points = trip.boardingPoints,
                        selectedId = draft.boardingPoint?.id,
                        onSelect = onSelectBoarding
                    )
                }

                // Dropping Points
                item {
                    PointSelectionCard(
                        title = "Dropping Point",
                        points = trip.droppingPoints,
                        selectedId = draft.droppingPoint?.id,
                        onSelect = onSelectDropping
                    )
                }

                // Cancellation Policy Summary
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Cancellation Policy", style = MaterialTheme.typography.titleMedium)
                            trip.cancellationSlabs.forEach { slab ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = slab.window,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${slab.refundPct}% refund",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (slab.refundPct >= 75) EmeraldTertiary else MaterialTheme.colorScheme.onSurface,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPolicyDialog = false },
            title = { Text("Cancellation & Amenities") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Amenities: ${trip.amenities.joinToString(", ")}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    HorizontalDivider()
                    trip.cancellationSlabs.forEach { slab ->
                        Text(
                            text = "• ${slab.window}: ${slab.refundPct}% refund (${slab.feeNote})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPolicyDialog = false }) { Text("Got it") }
            }
        )
    }
}

@Composable
private fun SeatLegendItem(color: Color, border: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color)
                .border(1.dp, border, RoundedCornerShape(4.dp))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SeatCell(
    seat: SeatItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val clickable = seat.status == SeatStatus.AVAILABLE || seat.status == SeatStatus.LADIES_ONLY
    val bgColor = when {
        isSelected -> CrimsonPrimary
        seat.status == SeatStatus.LADIES_ONLY -> LadiesRoseContainer
        seat.status == SeatStatus.BOOKED -> SeatBookedColor
        seat.status == SeatStatus.UNAVAILABLE -> SeatUnavailableColor.copy(alpha = 0.5f)
        else -> EmeraldContainer.copy(alpha = 0.55f)
    }
    val borderColor = when {
        isSelected -> CrimsonPrimary
        seat.status == SeatStatus.LADIES_ONLY -> LadiesRose
        seat.status == SeatStatus.AVAILABLE -> EmeraldTertiary
        else -> Color.Transparent
    }
    val textColor = when {
        isSelected -> Color.White
        seat.status == SeatStatus.LADIES_ONLY -> LadiesRose
        seat.status == SeatStatus.AVAILABLE -> Color(0xFF065F46)
        else -> Color(0xFF6B7280)
    }
    val height = if (seat.type == SeatType.SLEEPER) 58.dp else 48.dp

    Surface(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(10.dp))
            .then(if (clickable) Modifier.clickable { onClick() } else Modifier)
            .testTag("seat_${seat.seatNo}"),
        color = bgColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.2.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = seat.seatNo,
                style = MaterialTheme.typography.labelLarge,
                color = textColor,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (clickable) formatInr(seat.price) else if (seat.status == SeatStatus.BOOKED) "Sold" else "Hold",
                style = MaterialTheme.typography.labelSmall,
                color = textColor.copy(alpha = 0.9f),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun PointSelectionCard(
    title: String,
    points: List<BoardingPoint>,
    selectedId: String?,
    onSelect: (BoardingPoint) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            points.forEachIndexed { idx, pt ->
                val selected = pt.id == selectedId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(pt) }
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (selected) Icons.Rounded.RadioButtonChecked else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pt.name, style = MaterialTheme.typography.bodyLarge, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
                        Text(pt.landmark, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(pt.time, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.secondary)
                }
                if (idx < points.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                }
            }
        }
    }
}
