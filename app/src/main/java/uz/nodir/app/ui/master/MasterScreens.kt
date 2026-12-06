package uz.nodir.app.ui.master

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import uz.nodir.app.Routes
import uz.nodir.app.data.OrderStatusKind
import uz.nodir.app.data.PriceEstimator
import uz.nodir.app.data.SampleData
import uz.nodir.app.studio.FieldLabel
import uz.nodir.app.studio.StudioScreen
import uz.nodir.app.studio.VerticalSpace
import uz.nodir.app.ui.components.Avatar
import uz.nodir.app.ui.components.Badge
import uz.nodir.app.ui.components.ChoiceChip
import uz.nodir.app.ui.components.NodirCard
import uz.nodir.app.ui.components.OrderCard
import uz.nodir.app.ui.components.PieceArt
import uz.nodir.app.ui.components.PrimaryButton
import uz.nodir.app.ui.components.ProgressTimeline
import uz.nodir.app.ui.components.Rating
import uz.nodir.app.ui.components.SecondaryButton
import uz.nodir.app.ui.components.StatusChip
import uz.nodir.app.ui.customer.ProfileRow
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirShapes
import uz.nodir.app.ui.theme.NodirType

private val me = SampleData.master("m1")

@Composable
fun MasterOrdersScreen(nav: NavHostController) {
    var filter by rememberSaveable { mutableStateOf(0) }
    val filters = listOf("All", "Action needed", "In production", "Done")
    val orders = SampleData.masterOrders.filter {
        when (filter) {
            1 -> it.statusKind == OrderStatusKind.ActionNeeded || it.statusKind == OrderStatusKind.Problem
            2 -> it.statusKind == OrderStatusKind.InProgress
            3 -> it.statusKind == OrderStatusKind.Done
            else -> true
        }
    }
    StudioScreen(title = me.name, subtitle = "Master · ${me.activeOrders} active of ${me.capacity}", onBack = null) {
        VerticalSpace(4.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Kpi("2", "Need action", NodirColors.WarningSoft, Modifier.weight(1f))
            Kpi("1", "Late", NodirColors.ErrorSoft, Modifier.weight(1f))
            Kpi("3", "New requests", NodirColors.PrimarySoft, Modifier.weight(1f))
        }
        VerticalSpace(16.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEachIndexed { i, f -> ChoiceChip(f, filter == i, onClick = { filter = i }) }
        }
        VerticalSpace(16.dp)
        orders.forEach { o ->
            OrderCard(o, onClick = { nav.navigate(Routes.mOrder(o.id)) }, showCustomer = true)
            VerticalSpace(12.dp)
        }
    }
}

@Composable
private fun Kpi(value: String, label: String, bg: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier.clip(NodirShapes.Card).background(bg).padding(12.dp)) {
        Text(value, style = NodirType.Title1)
        Text(label, style = NodirType.Caption, color = NodirColors.TextSecondary)
    }
}

@Composable
fun MasterOrderDetailScreen(id: String, nav: NavHostController) {
    val o = SampleData.masterOrders.firstOrNull { it.id == id } ?: return
    val steps = remember { mutableStateListOf(*o.steps.toTypedArray()) }
    StudioScreen(
        title = "Order ${o.number}", subtitle = "${o.title} · ${o.customerName}", onBack = { nav.popBackStack() },
        bottomBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Message", onClick = {}, modifier = Modifier.weight(1f), icon = Icons.AutoMirrored.Rounded.Chat)
                PrimaryButton("Add photo", onClick = {}, modifier = Modifier.weight(1f), icon = Icons.Rounded.PhotoCamera)
            }
        },
    ) {
        PieceArt(o.params, o.style, Modifier.fillMaxWidth().height(200.dp).clip(NodirShapes.Card), padding = 24.dp)
        VerticalSpace(12.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(o.status, o.statusKind)
            Spacer(Modifier.width(8.dp))
            Text("Due ${o.dueDate}", style = NodirType.Caption, color = if (o.late) NodirColors.Error else NodirColors.TextSecondary)
        }
        VerticalSpace(8.dp)
        Text("Customer paid ${PriceEstimator.formatSom(o.paid)} of ${PriceEstimator.formatSom(o.total)}", style = NodirType.BodySmall)
        FieldLabel("Production checklist", hint = "Tap a step to mark it done")
        ProgressTimeline(steps, onToggle = { i -> steps[i] = steps[i].copy(done = !steps[i].done, date = if (!steps[i].done) "Today" else null) })
        VerticalSpace(24.dp)
    }
}

@Composable
fun MasterRequestsScreen() {
    StudioScreen(title = "Quote requests", subtitle = "Reply within 24 hours", onBack = null) {
        VerticalSpace(4.dp)
        SampleData.quoteRequests.forEach { q ->
            NodirCard(Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Row {
                        PieceArt(q.params, q.style, Modifier.size(84.dp).clip(RoundedCornerShape(12.dp)), padding = 4.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(q.title, style = NodirType.BodySmall.copy(fontWeight = FontWeight.Bold))
                            Text("${q.customer} · ${q.city}", style = NodirType.Caption, color = NodirColors.TextSecondary)
                            VerticalSpace(6.dp)
                            Badge("AI design", NodirColors.GoldSoft, NodirColors.GoldText)
                        }
                        Badge("${q.hoursLeft} h left", if (q.hoursLeft < 12) NodirColors.WarningSoft else NodirColors.SurfaceAlt, if (q.hoursLeft < 12) NodirColors.Warning else NodirColors.TextSecondary)
                    }
                    VerticalSpace(10.dp)
                    Info(Icons.Rounded.AttachMoney, "Budget: ${q.budget}")
                    Info(Icons.Rounded.CalendarMonth, q.neededBy)
                    Info(Icons.Rounded.Verified, "Your price table says ${q.estimate}")
                    VerticalSpace(10.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SecondaryButton("Decline", onClick = {}, modifier = Modifier.weight(1f))
                        PrimaryButton("Send quote", onClick = {}, modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun Info(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = NodirColors.TextSecondary, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, style = NodirType.Caption, color = NodirColors.TextSecondary)
    }
}

@Composable
fun MasterShopScreen() {
    val pieces = SampleData.pieces.filter { it.masterId == me.id } + SampleData.pieces.take(2)
    StudioScreen(title = "My shop", subtitle = "${pieces.size} pieces listed", onBack = null, actions = { IconButton(onClick = {}) { Icon(Icons.Rounded.Add, "Add piece") } }) {
        VerticalSpace(4.dp)
        pieces.forEach { p ->
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                PieceArt(p.params, p.style, Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)), padding = 4.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(p.title, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold))
                    Text(PriceEstimator.formatSom(p.price), style = NodirType.Caption, color = NodirColors.TextSecondary)
                }
                Badge("Live", NodirColors.SuccessSoft, NodirColors.Success)
            }
            HorizontalDivider(color = NodirColors.Border)
        }
    }
}

@Composable
fun MasterEarningsScreen() {
    val weeks = listOf(4.2f, 6.8f, 3.1f, 9.4f, 7.7f, 12.9f)
    StudioScreen(title = "Earnings", onBack = null) {
        VerticalSpace(4.dp)
        Column(Modifier.fillMaxWidth().clip(NodirShapes.Card).background(NodirColors.Primary).padding(20.dp)) {
            Text("This month", style = NodirType.BodySmall, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f))
            Text(PriceEstimator.formatSom(44_100_000), style = NodirType.Display, color = androidx.compose.ui.graphics.Color.White)
            Text("6 orders · 2 payouts pending", style = NodirType.Caption, color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.8f))
        }
        FieldLabel("Last 6 weeks", hint = "Million so'm")
        Row(Modifier.fillMaxWidth().height(160.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
            weeks.forEach { v ->
                Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(String.format(java.util.Locale.US, "%.1f", v), style = NodirType.Caption, color = NodirColors.TextSecondary)
                    Box(Modifier.fillMaxWidth().fillMaxHeight(v / 14f).clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)).background(NodirColors.AccentGold))
                }
            }
        }
        FieldLabel("Payouts")
        listOf("Order #1012" to 8_400_000L, "Order #1039" to 4_300_000L, "Deposit #1045" to 3_050_000L).forEach { (t, v) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Text(t, style = NodirType.BodySmall, modifier = Modifier.weight(1f))
                Text(PriceEstimator.formatSom(v), style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold))
            }
            HorizontalDivider(color = NodirColors.Border)
        }
    }
}

@Composable
fun MasterProfileTabScreen(onSwitch: () -> Unit) {
    StudioScreen(title = "Profile", onBack = null) {
        VerticalSpace(8.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(me.initials, size = 64.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(me.name, style = NodirType.Title2)
                Rating(me.rating, me.reviews)
            }
        }
        VerticalSpace(16.dp)
        ProfileRow(Icons.Rounded.AttachMoney, "Price table", "Gold, labour, stones, engraving") {}
        ProfileRow(Icons.Rounded.Schedule, "Capacity and lead times", "${me.capacity} orders at once") {}
        ProfileRow(Icons.Rounded.Storefront, "Shop settings", null) {}
        ProfileRow(Icons.Rounded.Verified, "Verification", "Verified") {}
        ProfileRow(Icons.Rounded.Person, "Switch to customer mode", null, onSwitch)
        Spacer(Modifier.aspectRatio(4f))
    }
}
