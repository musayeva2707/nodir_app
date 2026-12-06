package uz.nodir.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import uz.nodir.app.data.Master
import uz.nodir.app.data.Order
import uz.nodir.app.data.OrderStep
import uz.nodir.app.data.Piece
import uz.nodir.app.data.SampleData
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirShapes
import uz.nodir.app.ui.theme.NodirType

/** Piece card: 4:5 photo, heart button, one-line title, price, master name with rating. */
@Composable
fun PieceCard(piece: Piece, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val master = SampleData.master(piece.masterId)
    Column(modifier.clip(NodirShapes.Card).clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(4f / 5f).clip(NodirShapes.Card).border(1.dp, NodirColors.Border, NodirShapes.Card)) {
            PieceArt(piece.params, piece.style, Modifier.fillMaxWidth().fillMaxHeight(), description = piece.title)
            Box(
                Modifier.align(Alignment.TopEnd).padding(8.dp).size(36.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f)),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.FavoriteBorder, contentDescription = "Save", tint = NodirColors.TextPrimary, modifier = Modifier.size(20.dp)) }
            if (piece.isNew) Badge("New", NodirColors.Primary, Color.White, Modifier.align(Alignment.TopStart).padding(8.dp))
        }
        Spacer(Modifier.height(8.dp))
        Text(piece.title, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Price(piece.price, sale = piece.salePrice)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(master.name, style = NodirType.Caption, color = NodirColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(4.dp))
            Rating(piece.rating, null)
        }
    }
}

/** Compact master card for Home: logo, name, rating, city. */
@Composable
fun MasterMiniCard(master: Master, onClick: () -> Unit, modifier: Modifier = Modifier) {
    NodirCard(modifier.width(220.dp), onClick = onClick) {
        Column {
            Row(Modifier.fillMaxWidth().height(92.dp)) {
                master.portfolio.take(2).forEach { (p, s) ->
                    PieceArt(p, s, Modifier.weight(1f).fillMaxHeight(), padding = 6.dp)
                }
            }
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(master.initials, size = 40.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(master.name, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                        if (master.verified) { Spacer(Modifier.width(4.dp)); VerifiedBadge() }
                    }
                    Rating(master.rating, master.reviews)
                }
            }
            if (master.promoted) PromotedLabel(Modifier.padding(start = 12.dp, bottom = 12.dp))
        }
    }
}

/** Order card: photo, title, master or customer name, status chip, progress bar, next step. */
@Composable
fun OrderCard(order: Order, onClick: () -> Unit, modifier: Modifier = Modifier, showCustomer: Boolean = false) {
    NodirCard(modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(12.dp)) {
            PieceArt(order.params, order.style, Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)), padding = 4.dp, description = order.title)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(order.title, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    Text(order.number, style = NodirType.Caption, color = NodirColors.TextSecondary)
                }
                Text(
                    if (showCustomer) order.customerName else SampleData.master(order.masterId).name,
                    style = NodirType.Caption, color = NodirColors.TextSecondary,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusChip(order.status, order.statusKind)
                    Badge(if (order.custom) "Custom" else "Ready-made")
                }
                Spacer(Modifier.height(8.dp))
                ProgressBar(order.progress)
                Spacer(Modifier.height(6.dp))
                Row {
                    Text("Next: ${order.nextStep}", style = NodirType.Caption, color = NodirColors.TextSecondary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "Due ${order.dueDate}", style = NodirType.Caption,
                        color = if (order.late) NodirColors.Error else NodirColors.TextSecondary,
                    )
                }
            }
        }
    }
}

/**
 * Progress timeline: done (gold dot with tick and date), current (lapis ring), upcoming (grey outline);
 * photos as thumbnails under each step.
 */
@Composable
fun ProgressTimeline(steps: List<OrderStep>, modifier: Modifier = Modifier, onToggle: ((Int) -> Unit)? = null) {
    val current = steps.indexOfFirst { !it.done }
    Column(modifier) {
        steps.forEachIndexed { i, step ->
            Row(
                Modifier.fillMaxWidth().then(if (onToggle != null) Modifier.clickable { onToggle(i) } else Modifier),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(28.dp)) {
                    val dot = Modifier.size(22.dp).clip(CircleShape)
                    when {
                        step.done -> Box(dot.background(NodirColors.AccentGold), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                        i == current -> Box(dot.border(3.dp, NodirColors.Primary, CircleShape))
                        else -> Box(dot.border(1.5.dp, NodirColors.Border, CircleShape))
                    }
                    if (i < steps.lastIndex) {
                        Box(
                            Modifier.width(2.dp).height(if (step.photos > 0 || step.note.isNotBlank()) 64.dp else 30.dp)
                                .background(if (step.done) NodirColors.AccentGold else NodirColors.Border),
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f).padding(bottom = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            step.title,
                            style = NodirType.BodySmall.copy(fontWeight = if (i == current) FontWeight.Bold else FontWeight.Medium),
                            color = if (step.done || i == current) NodirColors.TextPrimary else NodirColors.TextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                        if (step.date != null) Text(step.date, style = NodirType.Caption, color = NodirColors.TextSecondary)
                        else if (i == current) Text("In progress", style = NodirType.Caption, color = NodirColors.Primary)
                    }
                    if (step.note.isNotBlank()) Text(step.note, style = NodirType.Caption, color = NodirColors.TextSecondary)
                    if (step.photos > 0) {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            repeat(step.photos) {
                                Box(
                                    Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(NodirColors.SurfaceAlt),
                                    contentAlignment = Alignment.Center,
                                ) { Icon(Icons.Rounded.PhotoCamera, contentDescription = "Progress photo", tint = NodirColors.TextSecondary, modifier = Modifier.size(18.dp)) }
                            }
                        }
                    }
                }
            }
        }
    }
}
