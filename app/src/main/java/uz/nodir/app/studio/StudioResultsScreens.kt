package uz.nodir.app.studio

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import uz.nodir.app.Routes
import uz.nodir.app.ai.Concept
import uz.nodir.app.ui.components.Badge
import uz.nodir.app.ui.components.DesignImage
import uz.nodir.app.ui.components.InfoBanner
import uz.nodir.app.ui.components.PrimaryButton
import uz.nodir.app.ui.components.ProgressBar
import uz.nodir.app.ui.components.SecondaryButton
import uz.nodir.app.ui.components.TextAction
import uz.nodir.app.ui.components.jewelryBackdrop
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirShapes
import uz.nodir.app.ui.theme.NodirType

// ───────────────────────────── Generating ─────────────────────────────

private val generationSteps = listOf("Reading your sketch", "Shaping the metal", "Adding details")

@Composable
fun GeneratingScreen(studio: StudioViewModel, nav: NavHostController) {
    val s by studio.state.collectAsStateWithLifecycle()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(s.phase) {
        while (s.phase == GenerationPhase.Running) { now = System.currentTimeMillis(); delay(250) }
    }
    LaunchedEffect(s.phase) {
        if (s.phase == GenerationPhase.Done) {
            nav.navigate(Routes.Results) { popUpTo(Routes.Generating) { inclusive = true } }
        }
    }

    // The expected wait: the offline designer is quick; Claude draws 4 designs in parallel.
    val expectedMs = if (s.demoMode) 2_600L else 45_000L
    val elapsed = (now - s.startedAt).coerceAtLeast(0L)
    val ready = s.slots.count { it is ConceptSlot.Ready }
    val timeShare = (elapsed.toFloat() / expectedMs).coerceIn(0f, 0.92f)
    val progress = maxOf(timeShare, ready / 4f * 0.95f)
    val activeStep = when {
        progress < 0.3f -> 0
        progress < 0.7f -> 1
        else -> 2
    }

    StudioScreen(title = "Creating your designs", onBack = null, actions = {
        if (s.phase == GenerationPhase.Running) {
            TextAction("Cancel", onClick = { studio.cancelGeneration(); nav.popBackStack() })
        }
    }) {
        if (s.phase == GenerationPhase.Failed) {
            GenerationFailed(
                message = s.generationError ?: "Something went wrong.",
                onRetry = { studio.generate() },
                onOffline = { studio.useOfflineConcepts() },
                onBack = { nav.popBackStack() },
            )
            return@StudioScreen
        }
        if (s.phase == GenerationPhase.Idle) {
            VerticalSpace(48.dp)
            Text("Nothing is being created right now.", style = NodirType.Body, color = NodirColors.TextSecondary)
            TextAction("Back", onClick = { nav.popBackStack() })
            return@StudioScreen
        }

        VerticalSpace(24.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) { i -> PreviewTile(s.slots.getOrNull(i), Modifier.weight(1f)) }
        }
        VerticalSpace(10.dp)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            repeat(2) { i -> PreviewTile(s.slots.getOrNull(i + 2), Modifier.weight(1f)) }
        }
        VerticalSpace(24.dp)
        ProgressBar(progress, color = NodirColors.Primary)
        VerticalSpace(20.dp)
        generationSteps.forEachIndexed { i, label ->
            val done = i < activeStep
            val active = i == activeStep
            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                when {
                    done -> Icon(Icons.Rounded.CheckCircle, null, tint = NodirColors.AccentGold, modifier = Modifier.size(22.dp))
                    active -> CircularProgressIndicator(Modifier.size(20.dp), color = NodirColors.Primary, strokeWidth = 2.dp)
                    else -> Icon(Icons.Rounded.RadioButtonUnchecked, null, tint = NodirColors.Border, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    label,
                    style = NodirType.Body.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal),
                    color = if (done || active) NodirColors.TextPrimary else NodirColors.TextSecondary,
                )
            }
        }
        VerticalSpace(16.dp)
        Text(
            if (s.demoMode) "This takes a few seconds." else "This usually takes 30–60 seconds. Designs appear as soon as each one is ready.",
            style = NodirType.BodySmall, color = NodirColors.TextSecondary,
        )
        if (ready > 0) {
            VerticalSpace(16.dp)
            SecondaryButton("See the first $ready now", onClick = { nav.navigate(Routes.Results) { popUpTo(Routes.Generating) { inclusive = true } } }, modifier = Modifier.fillMaxWidth())
        }
        VerticalSpace(24.dp)
    }
}

@Composable
private fun PreviewTile(slot: ConceptSlot?, modifier: Modifier) {
    Box(modifier.aspectRatio(1f).clip(NodirShapes.Card).jewelryBackdrop().selectableFrame(false, 16.dp), contentAlignment = Alignment.Center) {
        when (slot) {
            is ConceptSlot.Ready -> DesignImage(slot.concept.version, Modifier.fillMaxSize(), description = slot.concept.title)
            is ConceptSlot.Failed -> Icon(Icons.Rounded.ErrorOutline, "Couldn't draw this one", tint = NodirColors.Error)
            else -> Shimmer(Modifier.fillMaxSize())
        }
    }
}

@Composable
fun Shimmer(modifier: Modifier, color: Color = NodirColors.SurfaceAlt) {
    val t = rememberInfiniteTransition(label = "shimmer")
    val a by t.animateFloat(0.25f, 0.7f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "alpha")
    Box(modifier.alpha(a).background(color))
}

@Composable
private fun GenerationFailed(message: String, onRetry: () -> Unit, onOffline: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(top = 48.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(72.dp).clip(CircleShape).background(NodirColors.ErrorSoft), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.ErrorOutline, null, tint = NodirColors.Error, modifier = Modifier.size(36.dp))
        }
        VerticalSpace(16.dp)
        Text("We couldn't create designs", style = NodirType.Title2)
        VerticalSpace(6.dp)
        Text(message, style = NodirType.Body, color = NodirColors.TextSecondary, textAlign = TextAlign.Center)
        VerticalSpace(8.dp)
        Text("This didn't use up a free design.", style = NodirType.Caption, color = NodirColors.TextSecondary)
        VerticalSpace(24.dp)
        PrimaryButton("Try again", onClick = onRetry, modifier = Modifier.fillMaxWidth(), icon = Icons.Rounded.Refresh)
        VerticalSpace(8.dp)
        SecondaryButton("Show built-in designs", onClick = onOffline, modifier = Modifier.fillMaxWidth())
        TextAction("Change the basics", onClick = onBack)
    }
}

// ───────────────────────────── A-04 Results ─────────────────────────────

@Composable
fun ResultsScreen(studio: StudioViewModel, nav: NavHostController) {
    val s by studio.state.collectAsStateWithLifecycle()
    var comparing by rememberSaveable { mutableStateOf(false) }
    var enlarged by remember { mutableStateOf<Concept?>(null) }
    var showCompare by remember { mutableStateOf(false) }

    val keep: (Concept) -> Unit = { c ->
        studio.keep(c, source = if (s.references.isEmpty()) "basics" else "photo")
        nav.navigate(Routes.Edit) { popUpTo(Routes.Studio) }
    }

    StudioScreen(
        title = "Pick a design",
        subtitle = if (comparing) "Choose 2 to compare" else "Tap a design to see it larger",
        onBack = { nav.popBackStack() },
        actions = {
            IconButton(onClick = { comparing = !comparing; if (!comparing) studio.clearCompare() }) {
                Icon(
                    Icons.Rounded.CompareArrows, contentDescription = if (comparing) "Stop comparing" else "Compare",
                    tint = if (comparing) NodirColors.AccentGold else NodirColors.TextPrimary,
                )
            }
        },
        bottomBar = {
            if (comparing) {
                PrimaryButton(
                    "Compare (${s.compareIds.size}/2)", onClick = { showCompare = true },
                    enabled = s.compareIds.size == 2, modifier = Modifier.fillMaxWidth(),
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecondaryButton("Change basics", onClick = { nav.popBackStack(Routes.Basics, inclusive = false).let { ok -> if (!ok) nav.navigate(Routes.Basics) } }, modifier = Modifier.weight(1f))
                    PrimaryButton(
                        "4 new designs", icon = Icons.Rounded.Refresh, modifier = Modifier.weight(1f),
                        onClick = { if (studio.canGenerate()) { studio.generate(); nav.navigate(Routes.Generating) { popUpTo(Routes.Results) { inclusive = true } } } },
                    )
                }
            }
        },
    ) {
        if (s.slots.isEmpty()) {
            VerticalSpace(48.dp)
            Text("No designs yet.", style = NodirType.Body, color = NodirColors.TextSecondary)
            return@StudioScreen
        }
        VerticalSpace(8.dp)
        if (s.demoMode) {
            InfoBanner("Demo designs from the built-in designer. Add your API key for designs drawn by Claude.")
            VerticalSpace(12.dp)
        }
        s.slots.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEachIndexed { col, slot ->
                    val index = row * 2 + col
                    ConceptTile(
                        slot = slot,
                        comparing = comparing,
                        selected = (slot as? ConceptSlot.Ready)?.concept?.id in s.compareIds,
                        canRetry = !s.demoMode,
                        onClick = { c -> if (comparing) studio.toggleCompare(c.id) else enlarged = c },
                        onRetry = { studio.retrySlot(index) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
            VerticalSpace(12.dp)
        }
        Text(
            "These are AI concepts. The master you choose will confirm the final look, weight and price.",
            style = NodirType.Caption, color = NodirColors.TextSecondary,
        )
        VerticalSpace(24.dp)
    }

    enlarged?.let { c ->
        ConceptDialog(c, onDismiss = { enlarged = null }, onKeep = { enlarged = null; keep(c) })
    }
    if (showCompare) {
        val picked = s.readyConcepts.filter { it.id in s.compareIds }
        if (picked.size == 2) {
            CompareDialog(picked, onDismiss = { showCompare = false }, onKeep = { c -> showCompare = false; comparing = false; keep(c) })
        } else showCompare = false
    }
}

@Composable
private fun ConceptTile(
    slot: ConceptSlot,
    comparing: Boolean,
    selected: Boolean,
    canRetry: Boolean,
    onClick: (Concept) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier,
) {
    Column(modifier) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(NodirShapes.Card)
                .jewelryBackdrop()
                .selectableFrame(selected, 16.dp)
                .then(if (slot is ConceptSlot.Ready) Modifier.clickable { onClick(slot.concept) } else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            when (slot) {
                is ConceptSlot.Ready -> {
                    DesignImage(slot.concept.version, Modifier.fillMaxSize(), description = slot.concept.title)
                    if (comparing) {
                        Icon(
                            if (selected) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                            contentDescription = if (selected) "Selected" else "Not selected",
                            tint = if (selected) NodirColors.AccentGold else NodirColors.TextSecondary,
                            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).background(Color.White, CircleShape),
                        )
                    }
                    if (slot.concept.version.warning.isNotBlank()) {
                        Icon(
                            Icons.Rounded.WarningAmber, contentDescription = "Has a note from the AI",
                            tint = NodirColors.Warning, modifier = Modifier.align(Alignment.TopStart).padding(8.dp).size(20.dp),
                        )
                    }
                }
                is ConceptSlot.Loading -> {
                    Shimmer(Modifier.fillMaxSize())
                    CircularProgressIndicator(Modifier.size(24.dp), color = NodirColors.Primary, strokeWidth = 2.dp)
                }
                is ConceptSlot.Failed -> Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.ErrorOutline, null, tint = NodirColors.Error)
                    Text(slot.message, style = NodirType.Caption, color = NodirColors.TextSecondary, maxLines = 4, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    if (canRetry) TextAction("Try again", onClick = onRetry)
                }
            }
        }
        VerticalSpace(6.dp)
        when (slot) {
            is ConceptSlot.Ready -> {
                Text(slot.concept.title, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(slot.concept.summary, style = NodirType.Caption, color = NodirColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            is ConceptSlot.Loading -> Text("Drawing…", style = NodirType.Caption, color = NodirColors.TextSecondary)
            is ConceptSlot.Failed -> Text("Couldn't draw this one", style = NodirType.Caption, color = NodirColors.Error)
        }
    }
}

@Composable
private fun ConceptDialog(c: Concept, onDismiss: () -> Unit, onKeep: () -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(16.dp), shape = NodirShapes.Card, color = NodirColors.Surface) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(c.title, style = NodirType.Title2, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close") }
                }
                Box(Modifier.fillMaxWidth().aspectRatio(1f).clip(NodirShapes.Card).jewelryBackdrop()) {
                    DesignImage(c.version, Modifier.fillMaxSize(), padding = 16.dp, description = c.title)
                }
                VerticalSpace(12.dp)
                Text(c.summary, style = NodirType.Body, color = NodirColors.TextSecondary)
                VerticalSpace(10.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    c.version.spec.chips().forEach { Badge(it) }
                    Badge("${fmt(c.version.spec.weightMinG)}–${fmt(c.version.spec.weightMaxG)} g")
                }
                if (c.version.warning.isNotBlank()) {
                    VerticalSpace(12.dp)
                    InfoBanner(c.version.warning, background = NodirColors.WarningSoft, color = NodirColors.Warning, icon = Icons.Rounded.WarningAmber)
                }
                VerticalSpace(16.dp)
                PrimaryButton("Keep this one", onClick = onKeep, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CompareDialog(pair: List<Concept>, onDismiss: () -> Unit, onKeep: (Concept) -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth().padding(12.dp), shape = NodirShapes.Card, color = NodirColors.Surface) {
            Column(Modifier.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Compare", style = NodirType.Title2, modifier = Modifier.weight(1f).padding(start = 4.dp))
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { c ->
                        Column(Modifier.weight(1f)) {
                            Box(Modifier.fillMaxWidth().aspectRatio(0.8f).clip(NodirShapes.Card).jewelryBackdrop().border(1.dp, NodirColors.Border, NodirShapes.Card)) {
                                DesignImage(c.version, Modifier.fillMaxSize(), description = c.title)
                            }
                            VerticalSpace(8.dp)
                            Text(c.title, style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 2)
                            Text(c.version.spec.chips().joinToString(" · "), style = NodirType.Caption, color = NodirColors.TextSecondary)
                            Text("${fmt(c.version.spec.weightMinG)}–${fmt(c.version.spec.weightMaxG)} g · ${c.version.spec.complexity.label}", style = NodirType.Caption, color = NodirColors.TextSecondary)
                            VerticalSpace(8.dp)
                            PrimaryButton("Keep", onClick = { onKeep(c) }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

internal fun fmt(d: Double): String = if (d % 1.0 == 0.0) d.toInt().toString() else String.format(java.util.Locale.US, "%.1f", d)
