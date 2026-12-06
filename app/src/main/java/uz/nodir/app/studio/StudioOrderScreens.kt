@file:OptIn(ExperimentalLayoutApi::class)

package uz.nodir.app.studio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import uz.nodir.app.Routes
import uz.nodir.app.ai.DesignStatus
import uz.nodir.app.ai.Metal
import uz.nodir.app.data.Master
import uz.nodir.app.data.PriceEstimator
import uz.nodir.app.data.SampleData
import uz.nodir.app.ui.components.Avatar
import uz.nodir.app.ui.components.Badge
import uz.nodir.app.ui.components.ChoiceChip
import uz.nodir.app.ui.components.DesignImage
import uz.nodir.app.ui.components.EmptyState
import uz.nodir.app.ui.components.InfoBanner
import uz.nodir.app.ui.components.NodirCard
import uz.nodir.app.ui.components.PieceArt
import uz.nodir.app.ui.components.PrimaryButton
import uz.nodir.app.ui.components.PromotedLabel
import uz.nodir.app.ui.components.Rating
import uz.nodir.app.ui.components.SecondaryButton
import uz.nodir.app.ui.components.TextAction
import uz.nodir.app.ui.components.VerifiedBadge
import uz.nodir.app.ui.components.jewelryBackdrop
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirShapes
import uz.nodir.app.ui.theme.NodirType
import java.time.format.DateTimeFormatter
import java.util.Locale

private val dayMonth = DateTimeFormatter.ofPattern("d MMM", Locale.US)

// ───────────────────────────── A-07 Design card ─────────────────────────────

@Composable
fun DesignCardScreen(studio: StudioViewModel, nav: NavHostController) {
    val s by studio.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val design = s.design
    if (design == null) {
        StudioScreen(title = "Design card", onBack = { nav.popBackStack() }) { EmptyState("No design is open.", null, {}) }
        return
    }
    val v = design.current
    val spec = v.spec
    val eligible = remember(spec) { PriceEstimator.eligible(spec, SampleData.masters) }
    val ranges = remember(spec) { eligible.mapNotNull { PriceEstimator.estimateRange(spec, it) } }

    StudioScreen(
        title = "Design card",
        onBack = { nav.popBackStack() },
        actions = {
            IconButton(onClick = { shareDesign(context, v, "My jewelry design \"${design.title}\", made on nodir.") }) {
                Icon(Icons.Rounded.Share, "Share")
            }
        },
        bottomBar = {
            PrimaryButton("Find masters", icon = Icons.Rounded.Search, onClick = { studio.saveDesign(); nav.navigate(Routes.Masters) }, modifier = Modifier.fillMaxWidth())
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Save", onClick = { studio.saveDesign(); studio.say("Saved to My designs") }, modifier = Modifier.weight(1f))
                SecondaryButton("Gift", icon = Icons.Rounded.CardGiftcard, modifier = Modifier.weight(1f), onClick = {
                    shareDesign(context, v, "I designed this for you on nodir: \"${design.title}\". Pick a master to make it!", "Gift this design")
                })
            }
        },
    ) {
        VerticalSpace(4.dp)
        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(NodirShapes.Card).jewelryBackdrop().selectableFrame(false, 16.dp)) {
            DesignImage(v, Modifier.fillMaxSize(), padding = 16.dp, description = design.title)
        }
        VerticalSpace(12.dp)
        Text(design.title, style = NodirType.Title1)
        Text(design.summary, style = NodirType.Body, color = NodirColors.TextSecondary)
        TextAction("Edit design", onClick = { if (!nav.popBackStack(Routes.Edit, false)) nav.navigate(Routes.Edit) })
        InfoBanner(
            "This is an AI concept. Your master confirms the final look, weight and price before making it.",
            icon = Icons.Rounded.Info,
        )
        if (v.warning.isNotBlank()) {
            VerticalSpace(8.dp)
            InfoBanner(v.warning, background = NodirColors.WarningSoft, color = NodirColors.Warning, icon = Icons.Rounded.WarningAmber)
        }

        FieldLabel("Estimated price", hint = "From ${eligible.size} masters who can make it")
        Text(
            if (ranges.isEmpty()) "No master can make this exactly yet" else PriceEstimator.formatRange(ranges.minOf { it.min }, ranges.maxOf { it.max }),
            style = NodirType.Title2.copy(fontWeight = FontWeight.Bold),
        )

        FieldLabel("Specification", hint = "Masters price from this. You can fix anything here.")
        NodirCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                SpecRow("Item", spec.itemType.label)
                SpecRow("Metal", "${spec.metal.label}, ${spec.fineness}")
                SpecRow("Weight (estimate)", "${fmt(spec.weightMinG)}–${fmt(spec.weightMaxG)} g")
                if (spec.dimensions.isNotBlank()) SpecRow("Size of piece", spec.dimensions)
                SpecRow(
                    "Stones",
                    if (spec.stones.isEmpty()) "None"
                    else spec.stones.joinToString("\n") { "${it.count} × ${it.type}, ${it.colour}, ${fmt(it.sizeMm)} mm" },
                )
                SpecRow("Band", spec.bandWidth.label)
                SpecRow("Complexity", spec.complexity.label)
                SpecRow("Engraving", if (spec.engraving.text.isBlank()) "None" else "\"${spec.engraving.text}\" · ${spec.engraving.font.label} · ${if (spec.engraving.inside) "inside" else "outside"}", last = true)
            }
        }

        FieldLabel("Purity")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val options = if (spec.metal == Metal.Silver) listOf("925") else listOf("585", "750")
            options.forEach { f -> ChoiceChip(f, spec.fineness == f, onClick = { studio.updateSpec(spec.copy(fineness = f)) }) }
        }
        FieldLabel("Size")
        OutlinedTextField(
            value = spec.size, onValueChange = { studio.setSize(it.take(12)) }, singleLine = true,
            placeholder = { Text("e.g. 17 or 45 cm") }, shape = NodirShapes.Input, modifier = Modifier.fillMaxWidth(),
        )
        FieldLabel("Notes to the master")
        OutlinedTextField(
            value = spec.notes, onValueChange = { studio.updateSpec(spec.copy(notes = it.take(300))) }, minLines = 2,
            placeholder = { Text("e.g. Needed by 25 December, please keep the stone low") }, shape = NodirShapes.Input, modifier = Modifier.fillMaxWidth(),
        )
        VerticalSpace(24.dp)
    }
}

@Composable
private fun SpecRow(label: String, value: String, last: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp)) {
        Text(label, style = NodirType.BodySmall, color = NodirColors.TextSecondary, modifier = Modifier.weight(1f))
        Text(value, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1.4f))
    }
    if (!last) HorizontalDivider(color = NodirColors.Border)
}

// ───────────────────────────── A-08 Masters for this design ─────────────────────────────

private enum class Sort(val label: String) { Best("Best match"), Price("Lowest price"), Fast("Fastest"), Rating("Top rated") }

@Composable
fun MastersForDesignScreen(studio: StudioViewModel, nav: NavHostController) {
    val s by studio.state.collectAsStateWithLifecycle()
    val design = s.design
    if (design == null) {
        StudioScreen(title = "Masters", onBack = { nav.popBackStack() }) { EmptyState("No design is open.", null, {}) }
        return
    }
    val spec = design.current.spec
    var sort by rememberSaveable { mutableStateOf(Sort.Best) }
    var tashkentOnly by rememberSaveable { mutableStateOf(false) }
    val selected = remember { mutableStateListOf<String>() }

    val eligible = remember(spec) { PriceEstimator.eligible(spec, SampleData.masters) }
    val estimates = remember(spec) { eligible.associate { it.id to PriceEstimator.estimateRange(spec, it)!! } }
    val cheapest = estimates.values.minOfOrNull { it.min } ?: 1L
    val fastest = estimates.values.minOfOrNull { it.days } ?: 1
    val list = eligible
        .filter { !tashkentOnly || it.city == "Tashkent" }
        .sortedWith(
            when (sort) {
                Sort.Best -> compareByDescending<Master> { PriceEstimator.bestMatchScore(spec, it, cheapest, fastest) }
                Sort.Price -> compareBy { estimates.getValue(it.id).min }
                Sort.Fast -> compareBy { estimates.getValue(it.id).days }
                Sort.Rating -> compareByDescending { PriceEstimator.adjustedRating(it.rating, it.reviews) }
            },
        )
    val hidden = SampleData.masters.size - eligible.size

    StudioScreen(
        title = "Masters for your design",
        subtitle = "${list.size} can make it",
        onBack = { nav.popBackStack() },
        bottomBar = {
            PrimaryButton(
                if (selected.isEmpty()) "Select up to 3 masters" else "Request quotes (${selected.size})",
                enabled = selected.isNotEmpty(),
                onClick = { studio.requestQuotes(selected.toList()); nav.navigate(Routes.Quotes) { popUpTo(Routes.Card) } },
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) {
        VerticalSpace(4.dp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(NodirShapes.Button).jewelryBackdrop()) { DesignImage(design.current, Modifier.fillMaxSize(), padding = 2.dp) }
            Spacer(Modifier.width(12.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                spec.chips().forEach { Badge(it) }
            }
        }
        VerticalSpace(12.dp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Sort.entries.forEach { o -> ChoiceChip(o.label, sort == o, onClick = { sort = o }) }
            ChoiceChip("Tashkent only", tashkentOnly, onClick = { tashkentOnly = !tashkentOnly })
        }
        VerticalSpace(12.dp)
        if (list.isEmpty()) {
            EmptyState("No master can make this exactly. Try silver, fewer stones or no engraving.", "Edit design", onAction = { nav.navigate(Routes.Edit) })
        }
        list.forEach { m ->
            val est = estimates.getValue(m.id)
            val isSel = m.id in selected
            NodirCard(
                Modifier.fillMaxWidth().padding(bottom = 12.dp).selectableFrame(isSel, 16.dp),
                onClick = { nav.navigate(Routes.master(m.id)) },
            ) {
                Column(Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(m.initials)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(m.name, style = NodirType.BodySmall.copy(fontWeight = FontWeight.Bold), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, false))
                                if (m.verified) { Spacer(Modifier.width(4.dp)); VerifiedBadge() }
                            }
                            Rating(PriceEstimator.adjustedRating(m.rating, m.reviews), m.reviews)
                        }
                        Icon(
                            if (isSel) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (isSel) "Selected" else "Select",
                            tint = if (isSel) NodirColors.AccentGold else NodirColors.TextSecondary,
                            modifier = Modifier.size(32.dp).clip(CircleShape).clickable {
                                if (isSel) selected.remove(m.id)
                                else if (selected.size < 3) selected.add(m.id)
                                else studio.say("You can ask up to 3 masters at once.")
                            }.padding(4.dp),
                        )
                    }
                    VerticalSpace(10.dp)
                    Text(PriceEstimator.formatRange(est.min, est.max), style = NodirType.Title3.copy(fontWeight = FontWeight.Bold))
                    Text(
                        "Ready by ${est.readyBy.format(dayMonth)} (${est.days} days) · ${m.city} · ${(m.onTimeRate * 100).toInt()}% on time",
                        style = NodirType.Caption, color = NodirColors.TextSecondary,
                    )
                    VerticalSpace(10.dp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        m.portfolio.take(3).forEach { (p, st) -> PieceArt(p, st, Modifier.size(52.dp).clip(NodirShapes.Button), padding = 3.dp) }
                        Spacer(Modifier.weight(1f))
                        if (m.promoted) PromotedLabel()
                    }
                }
            }
        }
        if (hidden > 0) {
            Text(
                "$hidden master${if (hidden > 1) "s" else ""} not shown: they don't make this item, set stones or engrave, or are fully booked.",
                style = NodirType.Caption, color = NodirColors.TextSecondary,
            )
        }
        VerticalSpace(24.dp)
    }
}

// ───────────────────────────── Quotes requested ─────────────────────────────

@Composable
fun QuotesRequestedScreen(studio: StudioViewModel, nav: NavHostController) {
    val s by studio.state.collectAsStateWithLifecycle()
    val spec = s.design?.current?.spec
    StudioScreen(
        title = "Quotes requested",
        onBack = { nav.popBackStack() },
        bottomBar = {
            PrimaryButton("Go to My designs", onClick = { nav.navigate(Routes.MyDesigns) { popUpTo(Routes.Home) } }, modifier = Modifier.fillMaxWidth())
            SecondaryButton("Back to home", onClick = { nav.navigate(Routes.Home) { popUpTo(Routes.Home) { inclusive = true } } }, modifier = Modifier.fillMaxWidth())
        },
    ) {
        Column(Modifier.fillMaxWidth().padding(top = 32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(80.dp).clip(CircleShape).background(NodirColors.SuccessSoft), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.CheckCircle, null, tint = NodirColors.Success, modifier = Modifier.size(44.dp))
            }
            VerticalSpace(16.dp)
            Text("Your design is on its way", style = NodirType.Title2)
            VerticalSpace(4.dp)
            Text("Masters usually reply within a few hours. We'll let you know.", style = NodirType.Body, color = NodirColors.TextSecondary)
        }
        VerticalSpace(24.dp)
        s.quoteMasterIds.mapNotNull { id -> SampleData.masters.firstOrNull { it.id == id } }.forEach { m ->
            val est = spec?.let { PriceEstimator.estimateRange(it, m) }
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Avatar(m.initials)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.name, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold))
                    if (est != null) Text("Estimate ${PriceEstimator.formatRange(est.min, est.max)}", style = NodirType.Caption, color = NodirColors.TextSecondary)
                }
                Badge("Waiting", NodirColors.WarningSoft, NodirColors.Warning)
            }
            HorizontalDivider(color = NodirColors.Border)
        }
    }
}

// ───────────────────────────── C-12 My designs ─────────────────────────────

@Composable
fun MyDesignsScreen(studio: StudioViewModel, nav: NavHostController) {
    val s by studio.state.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableStateOf<String?>(null) }
    val list = s.saved.filter { filter == null || it.status.name == filter }

    StudioScreen(title = "My designs", subtitle = "${s.saved.size} saved", onBack = { nav.popBackStack() }) {
        VerticalSpace(4.dp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ChoiceChip("All", filter == null, onClick = { filter = null })
            DesignStatus.entries.forEach { st -> ChoiceChip(st.label, filter == st.name, onClick = { filter = st.name }) }
        }
        VerticalSpace(12.dp)
        if (list.isEmpty()) {
            EmptyState("No designs here yet. Make your first one with AI.", "Design with AI", onAction = { studio.startNew(); nav.navigate(Routes.Studio) })
            return@StudioScreen
        }
        list.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(bottom = 12.dp)) {
                pair.forEach { d ->
                    var menu by remember { mutableStateOf(false) }
                    Column(Modifier.weight(1f).clip(NodirShapes.Card).clickable { studio.openSaved(d.id); nav.navigate(Routes.Edit) }) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(NodirShapes.Card).jewelryBackdrop().selectableFrame(false, 16.dp)) {
                            DesignImage(d.current, Modifier.fillMaxSize(), description = d.title)
                            Box(Modifier.align(Alignment.TopEnd)) {
                                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, "More") }
                                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                    DropdownMenuItem(text = { Text("Open card") }, onClick = { menu = false; studio.openSaved(d.id); nav.navigate(Routes.Card) })
                                    DropdownMenuItem(text = { Text("Duplicate") }, onClick = { menu = false; studio.duplicateSaved(d.id) })
                                    DropdownMenuItem(text = { Text("Delete", color = NodirColors.Error) }, onClick = { menu = false; studio.deleteSaved(d.id) })
                                }
                            }
                        }
                        VerticalSpace(6.dp)
                        Text(d.title, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Badge(d.status.label, if (d.status == DesignStatus.Draft) NodirColors.NeutralSoft else NodirColors.PrimarySoft, if (d.status == DesignStatus.Draft) NodirColors.Neutral else NodirColors.Primary)
                            Spacer(Modifier.width(6.dp))
                            Text("v${d.versions.size}", style = NodirType.Caption, color = NodirColors.TextSecondary)
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        VerticalSpace(24.dp)
    }
}
