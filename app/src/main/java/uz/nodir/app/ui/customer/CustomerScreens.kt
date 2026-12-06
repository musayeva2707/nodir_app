@file:OptIn(ExperimentalLayoutApi::class)

package uz.nodir.app.ui.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import uz.nodir.app.Routes
import uz.nodir.app.ai.DesignStyle
import uz.nodir.app.ai.ItemType
import uz.nodir.app.ai.Metal
import uz.nodir.app.ai.OfflineParams
import uz.nodir.app.ai.StoneColor
import uz.nodir.app.data.PriceEstimator
import uz.nodir.app.data.SampleData
import uz.nodir.app.studio.FieldLabel
import uz.nodir.app.studio.StudioScreen
import uz.nodir.app.studio.StudioViewModel
import uz.nodir.app.studio.VerticalSpace
import uz.nodir.app.ui.components.Avatar
import uz.nodir.app.ui.components.Badge
import uz.nodir.app.ui.components.ChoiceChip
import uz.nodir.app.ui.components.DesignImage
import uz.nodir.app.ui.components.EmptyState
import uz.nodir.app.ui.components.MasterMiniCard
import uz.nodir.app.ui.components.NodirCard
import uz.nodir.app.ui.components.OrderCard
import uz.nodir.app.ui.components.PieceArt
import uz.nodir.app.ui.components.PieceCard
import uz.nodir.app.ui.components.Price
import uz.nodir.app.ui.components.PrimaryButton
import uz.nodir.app.ui.components.ProgressTimeline
import uz.nodir.app.ui.components.PromotedLabel
import uz.nodir.app.ui.components.Rating
import uz.nodir.app.ui.components.SecondaryButton
import uz.nodir.app.ui.components.SectionHeader
import uz.nodir.app.ui.components.StatusChip
import uz.nodir.app.ui.components.VerifiedBadge
import uz.nodir.app.ui.components.jewelryBackdrop
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirShapes
import uz.nodir.app.ui.theme.NodirType

private val categoryArt = listOf(
    ItemType.Ring to (OfflineParams(ItemType.Ring, 0) to DesignStyle(Metal.YellowGold)),
    ItemType.Earrings to (OfflineParams(ItemType.Earrings, 1) to DesignStyle(Metal.WhiteGold)),
    ItemType.Pendant to (OfflineParams(ItemType.Pendant, 0) to DesignStyle(Metal.RoseGold, StoneColor.Pink)),
    ItemType.Bracelet to (OfflineParams(ItemType.Bracelet, 0) to DesignStyle(Metal.YellowGold)),
    ItemType.Necklace to (OfflineParams(ItemType.Necklace, 0) to DesignStyle(Metal.WhiteGold, StoneColor.Sapphire)),
    ItemType.Chain to (OfflineParams(ItemType.Chain, 1) to DesignStyle(Metal.YellowGold, stonesVisible = false)),
    ItemType.Set to (OfflineParams(ItemType.Set, 0) to DesignStyle(Metal.RoseGold, StoneColor.Ruby)),
)

/** Two-column grid of pieces. */
@Composable
private fun PieceGrid(pieces: List<uz.nodir.app.data.Piece>, nav: NavHostController) {
    pieces.chunked(2).forEach { pair ->
        Row(Modifier.fillMaxWidth().padding(bottom = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            pair.forEach { p -> PieceCard(p, onClick = { nav.navigate(Routes.piece(p.id)) }, modifier = Modifier.weight(1f)) }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

// ───────────────────────────── Home ─────────────────────────────

@Composable
fun HomeScreen(nav: NavHostController, userName: String, studio: StudioViewModel, onDesignWithAi: () -> Unit) {
    val s by studio.state.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().background(NodirColors.Background).verticalScrollable()) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("nodir", style = NodirType.Title2.copy(fontFamily = uz.nodir.app.ui.theme.Playfair, fontWeight = FontWeight.Bold), color = NodirColors.Primary)
                Text("Salom, $userName", style = NodirType.BodySmall, color = NodirColors.TextSecondary)
            }
            IconButton(onClick = { nav.navigate(Routes.Notifications) }) { Icon(Icons.Rounded.Notifications, "Notifications") }
        }
        // Search (design only)
        Row(
            Modifier.padding(16.dp).fillMaxWidth().clip(NodirShapes.Input).background(NodirColors.Surface)
                .clickable { }.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Search, null, tint = NodirColors.TextSecondary)
            Spacer(Modifier.width(10.dp))
            Text("Rings, earrings, masters…", style = NodirType.Body, color = NodirColors.TextSecondary)
        }
        // AI hero
        Column(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(NodirShapes.Card).background(NodirColors.Primary)
                .clickable(onClick = onDesignWithAi).padding(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Badge("New · AI", NodirColors.AccentGold, Color.White)
                    VerticalSpace(10.dp)
                    Text("Design your own piece", style = NodirType.Title1, color = Color.White)
                    VerticalSpace(4.dp)
                    Text("Sketch it, snap it or describe it. Get 4 designs in a minute, then a master makes it.", style = NodirType.BodySmall, color = Color.White.copy(alpha = 0.85f))
                }
                Spacer(Modifier.width(8.dp))
                PieceArt(OfflineParams(ItemType.Ring, 1, ornament = true), DesignStyle(Metal.YellowGold, StoneColor.Ruby), Modifier.size(96.dp).clip(CircleShape), padding = 6.dp)
            }
            VerticalSpace(14.dp)
            Row(
                Modifier.clip(NodirShapes.Button).background(Color.White).padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = NodirColors.Primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Design with AI", style = NodirType.Button, color = NodirColors.Primary)
            }
        }
        if (s.saved.isNotEmpty()) {
            VerticalSpace(24.dp)
            SectionHeader("Your designs", action = "See all") { nav.navigate(Routes.MyDesigns) }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                s.saved.take(6).forEach { d ->
                    Box(
                        Modifier.size(96.dp).clip(NodirShapes.Card).jewelryBackdrop()
                            .clickable { studio.openSaved(d.id); nav.navigate(Routes.Edit) },
                    ) { DesignImage(d.current, Modifier.fillMaxSize(), description = d.title) }
                }
            }
        }
        VerticalSpace(24.dp)
        SectionHeader("Categories")
        VerticalSpace(8.dp)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            categoryArt.forEach { (type, art) ->
                Column(
                    Modifier.width(76.dp).clip(NodirShapes.Card).clickable { nav.navigate(Routes.category(type.id)) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    PieceArt(art.first, art.second, Modifier.size(72.dp).clip(CircleShape), padding = 8.dp)
                    VerticalSpace(6.dp)
                    Text(type.label, style = NodirType.Caption)
                }
            }
        }
        VerticalSpace(24.dp)
        SectionHeader("Masters near you", action = "See all")
        VerticalSpace(8.dp)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SampleData.masters.sortedByDescending { it.promoted }.take(5).forEach { m ->
                MasterMiniCard(m, onClick = { nav.navigate(Routes.master(m.id)) })
            }
        }
        VerticalSpace(24.dp)
        SectionHeader("New this week")
        VerticalSpace(8.dp)
        Column(Modifier.padding(horizontal = 16.dp)) { PieceGrid(SampleData.pieces.filter { it.isNew }, nav) }
        SectionHeader("Popular")
        VerticalSpace(8.dp)
        Column(Modifier.padding(horizontal = 16.dp)) { PieceGrid(SampleData.pieces.filterNot { it.isNew }, nav) }
        VerticalSpace(16.dp)
    }
}

@Composable
private fun Modifier.verticalScrollable(): Modifier = this.then(Modifier.verticalScroll(rememberScrollState()))

// ───────────────────────────── Category ─────────────────────────────

@Composable
fun CategoryScreen(type: String, nav: NavHostController, onDesign: (ItemType) -> Unit) {
    val item = ItemType.from(type)
    var metal by rememberSaveable { mutableStateOf<String?>(null) }
    val pieces = SampleData.pieces.filter { it.params.itemType == item && (metal == null || it.style.metal.name == metal) }
    StudioScreen(title = item.label, subtitle = "${pieces.size} pieces", onBack = { nav.popBackStack() }) {
        VerticalSpace(4.dp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChip("All metals", metal == null, onClick = { metal = null })
            Metal.entries.forEach { m -> ChoiceChip(m.label, metal == m.name, onClick = { metal = m.name }) }
        }
        VerticalSpace(16.dp)
        NodirCard(Modifier.fillMaxWidth(), onClick = { onDesign(item) }, color = NodirColors.GoldSoft) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = NodirColors.GoldText)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Can't find it? Design your own ${item.label.lowercase()}", style = NodirType.BodySmall.copy(fontWeight = FontWeight.Bold), color = NodirColors.GoldText)
                    Text("With AI, in about a minute", style = NodirType.Caption, color = NodirColors.GoldText)
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = NodirColors.GoldText)
            }
        }
        VerticalSpace(16.dp)
        if (pieces.isEmpty()) EmptyState("No ready-made pieces here yet.", "Design one with AI", onAction = { onDesign(item) })
        PieceGrid(pieces, nav)
    }
}

// ───────────────────────────── Piece detail ─────────────────────────────

@Composable
fun PieceDetailScreen(id: String, nav: NavHostController) {
    val p = SampleData.pieces.firstOrNull { it.id == id } ?: return
    val m = SampleData.master(p.masterId)
    var size by rememberSaveable { mutableStateOf(p.sizes.first()) }
    StudioScreen(
        title = p.title, onBack = { nav.popBackStack() },
        actions = { IconButton(onClick = {}) { Icon(Icons.Rounded.Favorite, "Save", tint = NodirColors.Error) } },
        bottomBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Ask the master", onClick = {}, modifier = Modifier.weight(1f), icon = Icons.AutoMirrored.Rounded.Chat)
                PrimaryButton("Buy now", onClick = {}, modifier = Modifier.weight(1f))
            }
        },
    ) {
        PieceArt(p.params, p.style, Modifier.fillMaxWidth().aspectRatio(1f).clip(NodirShapes.Card), padding = 28.dp, description = p.title)
        VerticalSpace(12.dp)
        Text(p.title, style = NodirType.Title1)
        Price(p.price, sale = p.salePrice)
        Rating(p.rating, p.reviews)
        FieldLabel("Size")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            p.sizes.forEach { sz -> ChoiceChip(sz, size == sz, onClick = { size = sz }) }
        }
        FieldLabel("Details")
        NodirCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Detail("Metal", "${p.style.metal.label}, ${p.fineness}")
                Detail("Weight", "${p.weightG} g")
                Detail("Stones", p.stones)
                Detail("Ships in", "${p.daysToShip} day${if (p.daysToShip > 1) "s" else ""}")
                Detail("Purity mark", "Hallmarked")
            }
        }
        FieldLabel("Made by")
        NodirCard(Modifier.fillMaxWidth(), onClick = { nav.navigate(Routes.master(m.id)) }) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(m.initials)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) { Text(m.name, style = NodirType.BodySmall.copy(fontWeight = FontWeight.Bold)); Spacer(Modifier.width(4.dp)); if (m.verified) VerifiedBadge() }
                    Rating(m.rating, m.reviews)
                }
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = NodirColors.TextSecondary)
            }
        }
        VerticalSpace(24.dp)
    }
}

@Composable
private fun Detail(label: String, value: String) {
    Row {
        Text(label, style = NodirType.BodySmall, color = NodirColors.TextSecondary, modifier = Modifier.weight(1f))
        Text(value, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1.4f))
    }
}

// ───────────────────────────── Master profile ─────────────────────────────

@Composable
fun MasterProfileScreen(id: String, nav: NavHostController, onRequestCustom: () -> Unit) {
    val m = SampleData.masters.firstOrNull { it.id == id } ?: return
    StudioScreen(
        title = m.name, onBack = { nav.popBackStack() },
        bottomBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Message", onClick = {}, modifier = Modifier.weight(1f), icon = Icons.AutoMirrored.Rounded.Chat)
                PrimaryButton("Custom order", onClick = onRequestCustom, modifier = Modifier.weight(1f), icon = Icons.Rounded.AutoAwesome)
            }
        },
    ) {
        VerticalSpace(8.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(m.initials, size = 72.dp)
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(m.name, style = NodirType.Title2, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                    if (m.verified) { Spacer(Modifier.width(6.dp)); VerifiedBadge() }
                }
                Rating(PriceEstimator.adjustedRating(m.rating, m.reviews), m.reviews)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, null, tint = NodirColors.TextSecondary, modifier = Modifier.size(14.dp))
                    Text(" ${m.city}, ${m.district}", style = NodirType.Caption, color = NodirColors.TextSecondary)
                }
            }
        }
        VerticalSpace(12.dp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (m.promoted) PromotedLabel()
            m.badges.forEach { Badge(it, NodirColors.GoldSoft, NodirColors.GoldText) }
        }
        VerticalSpace(12.dp)
        Text(m.bio, style = NodirType.Body)
        VerticalSpace(16.dp)
        Row(Modifier.fillMaxWidth().clip(NodirShapes.Card).background(NodirColors.SurfaceAlt).padding(vertical = 14.dp)) {
            Stat("${m.years} yrs", "Experience", Modifier.weight(1f))
            Stat("${m.completedOrders}", "Orders", Modifier.weight(1f))
            Stat("${(m.onTimeRate * 100).toInt()}%", "On time", Modifier.weight(1f))
            Stat("~${m.replyHours.toInt().coerceAtLeast(1)} h", "Replies", Modifier.weight(1f))
        }
        FieldLabel("Makes")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            m.itemTypes.forEach { Badge(it.label) }
            if (m.setsStones) Badge("Stone setting")
            if (m.engraves) Badge("Engraving")
        }
        FieldLabel("Portfolio")
        m.portfolio.chunked(3).forEach { row ->
            Row(Modifier.padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (p, st) -> PieceArt(p, st, Modifier.weight(1f).aspectRatio(1f).clip(NodirShapes.Button), padding = 6.dp) }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        FieldLabel("In stock")
        PieceGrid(SampleData.pieces.filter { it.masterId == m.id }, nav)
        VerticalSpace(16.dp)
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = NodirType.Title3)
        Text(label, style = NodirType.Caption, color = NodirColors.TextSecondary)
    }
}

// ───────────────────────────── Orders ─────────────────────────────

@Composable
fun OrdersScreen(nav: NavHostController, onDesign: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(0) }
    val orders = SampleData.customerOrders.filter { if (tab == 0) it.statusKind != uz.nodir.app.data.OrderStatusKind.Done else it.statusKind == uz.nodir.app.data.OrderStatusKind.Done }
    StudioScreen(title = "Orders", onBack = null) {
        VerticalSpace(4.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChip("Active", tab == 0, onClick = { tab = 0 })
            ChoiceChip("Completed", tab == 1, onClick = { tab = 1 })
        }
        VerticalSpace(16.dp)
        if (orders.isEmpty()) EmptyState("No orders here yet.", "Design something with AI", onAction = onDesign)
        orders.forEach { o ->
            OrderCard(o, onClick = { nav.navigate(Routes.order(o.id)) })
            VerticalSpace(12.dp)
        }
    }
}

@Composable
fun OrderDetailScreen(id: String, nav: NavHostController) {
    val o = SampleData.customerOrders.firstOrNull { it.id == id } ?: return
    val m = SampleData.master(o.masterId)
    StudioScreen(
        title = "Order ${o.number}", subtitle = o.title, onBack = { nav.popBackStack() },
        bottomBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Message ${m.name.substringBefore('\'').substringBefore(' ')}", onClick = {}, modifier = Modifier.weight(1f), icon = Icons.AutoMirrored.Rounded.Chat)
                if (o.paid < o.total) PrimaryButton("Pay balance", onClick = {}, modifier = Modifier.weight(1f))
            }
        },
    ) {
        PieceArt(o.params, o.style, Modifier.fillMaxWidth().height(220.dp).clip(NodirShapes.Card), padding = 24.dp)
        VerticalSpace(12.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusChip(o.status, o.statusKind)
            Spacer(Modifier.width(8.dp))
            Text("Due ${o.dueDate}", style = NodirType.Caption, color = NodirColors.TextSecondary)
        }
        VerticalSpace(8.dp)
        Text("Paid ${PriceEstimator.formatSom(o.paid)} of ${PriceEstimator.formatSom(o.total)}", style = NodirType.BodySmall)
        FieldLabel("Progress", hint = "Your master posts photos at each step")
        ProgressTimeline(o.steps)
        VerticalSpace(24.dp)
    }
}

// ───────────────────────────── Friends ─────────────────────────────

@Composable
fun FriendsScreen() {
    StudioScreen(title = "Friends", onBack = null, actions = { IconButton(onClick = {}) { Icon(Icons.Rounded.PersonAdd, "Add friend") } }) {
        VerticalSpace(4.dp)
        NodirCard(Modifier.fillMaxWidth(), color = NodirColors.GoldSoft) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Cake, null, tint = NodirColors.GoldText)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Aziza's birthday is in 7 days", style = NodirType.BodySmall.copy(fontWeight = FontWeight.Bold), color = NodirColors.GoldText)
                    Text("Her ring size is saved. Design a gift?", style = NodirType.Caption, color = NodirColors.GoldText)
                }
            }
        }
        FieldLabel("Requests")
        SampleData.friendRequests.forEach { name ->
            Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(name.split(" ").joinToString("") { it.take(1) })
                Spacer(Modifier.width(12.dp))
                Text(name, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
                PrimaryButton("Accept", onClick = {})
            }
        }
        FieldLabel("Your friends")
        SampleData.friends.forEach { f ->
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(f.name.split(" ").joinToString("") { it.take(1) })
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(f.name, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold))
                    Text(
                        listOfNotNull(f.birthday?.let { "Birthday $it" }, if (f.sizeSaved) "Sizes saved" else null, if (f.wishlist > 0) "${f.wishlist} in wishlist" else null).joinToString(" · ").ifBlank { "No details yet" },
                        style = NodirType.Caption, color = NodirColors.TextSecondary,
                    )
                }
                if (f.daysToBirthday != null && f.daysToBirthday <= 14) Badge("in ${f.daysToBirthday} d", NodirColors.GoldSoft, NodirColors.GoldText)
            }
            HorizontalDivider(color = NodirColors.Border)
        }
        VerticalSpace(24.dp)
    }
}

// ───────────────────────────── Profile ─────────────────────────────

@Composable
fun ProfileScreen(nav: NavHostController, userName: String, savedCount: Int, onSwitchRole: () -> Unit) {
    StudioScreen(title = "Profile", onBack = null) {
        VerticalSpace(8.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(userName.take(1), size = 64.dp)
            Spacer(Modifier.width(16.dp))
            Column {
                Text(userName, style = NodirType.Title2)
                Text("+998 90 123 45 67", style = NodirType.BodySmall, color = NodirColors.TextSecondary)
            }
        }
        VerticalSpace(16.dp)
        ProfileRow(Icons.Rounded.Palette, "My designs", "$savedCount saved") { nav.navigate(Routes.MyDesigns) }
        ProfileRow(Icons.Rounded.Favorite, "Wishlist", "4 pieces") {}
        ProfileRow(Icons.Rounded.Straighten, "My sizes", "Ring 17 · Chain 45 cm") {}
        ProfileRow(Icons.Rounded.LocationOn, "Addresses", "Tashkent, Yunusobod") {}
        ProfileRow(Icons.Rounded.Notifications, "Notifications", null) { nav.navigate(Routes.Notifications) }
        ProfileRow(Icons.Rounded.Language, "Language", "English") {}
        ProfileRow(Icons.Rounded.Storefront, "Switch to master mode", "See the master side of the app", onSwitchRole)
        VerticalSpace(24.dp)
        Text("nodir prototype · AI studio is live, other screens are design only", style = NodirType.Caption, color = NodirColors.TextSecondary)
        VerticalSpace(24.dp)
    }
}

@Composable
internal fun ProfileRow(icon: ImageVector, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(NodirShapes.Button).clickable(onClick = onClick).padding(vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = NodirColors.Primary)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = NodirType.Body)
            if (subtitle != null) Text(subtitle, style = NodirType.Caption, color = NodirColors.TextSecondary)
        }
        Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = NodirColors.TextSecondary, modifier = Modifier.size(18.dp))
    }
    HorizontalDivider(color = NodirColors.Border)
}

// ───────────────────────────── Notifications ─────────────────────────────

@Composable
fun NotificationsScreen(nav: NavHostController) {
    StudioScreen(title = "Notifications", onBack = { nav.popBackStack() }) {
        SampleData.notifications.forEach { (from, text, ago) ->
            Row(Modifier.fillMaxWidth().padding(vertical = 12.dp)) {
                Avatar(from.take(1))
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(from, style = NodirType.BodySmall.copy(fontWeight = FontWeight.Bold))
                    Text(text, style = NodirType.BodySmall)
                }
                Text(ago, style = NodirType.Caption, color = NodirColors.TextSecondary)
            }
            HorizontalDivider(color = NodirColors.Border)
        }
    }
}
