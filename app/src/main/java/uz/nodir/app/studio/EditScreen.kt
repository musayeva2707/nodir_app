@file:OptIn(ExperimentalLayoutApi::class)

package uz.nodir.app.studio

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import uz.nodir.app.Routes
import uz.nodir.app.ai.BandWidth
import uz.nodir.app.ai.Engraving
import uz.nodir.app.ai.EngravingFont
import uz.nodir.app.ai.ItemType
import uz.nodir.app.ai.Metal
import uz.nodir.app.ai.SvgStyler
import uz.nodir.app.ui.components.ChoiceChip
import uz.nodir.app.ui.components.DesignImage
import uz.nodir.app.ui.components.EmptyState
import uz.nodir.app.ui.components.InfoBanner
import uz.nodir.app.ui.components.PrimaryButton
import uz.nodir.app.ui.components.SecondaryButton
import uz.nodir.app.ui.components.SuggestionChip
import uz.nodir.app.ui.components.TextAction
import uz.nodir.app.ui.components.jewelryBackdrop
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirShapes
import uz.nodir.app.ui.theme.NodirType
import uz.nodir.app.ui.theme.Playfair

private val suggestions = listOf("Thinner band", "Add a small stone", "Rose gold", "Add initials", "More minimal", "Uzbek ornament")

/** A-05: change the kept design by typing, painting an area, or with the instant controls. */
@Composable
fun EditScreen(studio: StudioViewModel, nav: NavHostController) {
    val s by studio.state.collectAsStateWithLifecycle()
    val design = s.design
    if (design == null) {
        StudioScreen(title = "Edit design", onBack = { nav.popBackStack() }) {
            EmptyState("No design is open.", "Design with AI", onAction = { studio.startNew(); nav.navigate(Routes.Studio) { popUpTo(Routes.Studio) { inclusive = true } } })
        }
        return
    }
    val cur = design.current
    val spec = cur.spec
    var prompt by rememberSaveable { mutableStateOf("") }
    var brush by rememberSaveable { mutableStateOf(false) }
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var showEngraving by rememberSaveable { mutableStateOf(spec.engraving.text.isNotBlank()) }
    val hasStones = remember(cur.svg) { SvgStyler.hasStones(cur.svg) }

    /** The painted area as a box in the design's 400 × 400 viewBox. */
    fun region(): FloatArray? {
        val pts = strokes.flatten()
        if (pts.isEmpty() || canvasSize.width == 0) return null
        val k = 400f / canvasSize.width
        val pad = 12f
        return floatArrayOf(
            (pts.minOf { it.x } * k - pad).coerceIn(0f, 400f),
            (pts.minOf { it.y } * k - pad).coerceIn(0f, 400f),
            (pts.maxOf { it.x } * k + pad).coerceIn(0f, 400f),
            (pts.maxOf { it.y } * k + pad).coerceIn(0f, 400f),
        )
    }

    fun send(text: String) {
        val r = if (brush) region() else null
        if (brush && r == null) { studio.say("Paint over the part you want to change first."); return }
        studio.applyPrompt(text, r)
        prompt = ""
        if (brush) { strokes.clear(); brush = false }
    }

    fun suggestion(label: String) = when (label) {
        "Rose gold" -> studio.setMetal(Metal.RoseGold)
        "Add initials" -> showEngraving = true
        else -> send(label)
    }

    StudioScreen(
        title = design.title,
        subtitle = "Version ${design.currentIndex + 1} of ${design.versions.size}",
        onBack = { nav.popBackStack() },
        modifier = Modifier.imePadding(),
        actions = {
            IconButton(onClick = studio::undo, enabled = design.canUndo && !s.editBusy) { Icon(Icons.AutoMirrored.Rounded.Undo, "Undo") }
            IconButton(onClick = studio::redo, enabled = design.canRedo && !s.editBusy) { Icon(Icons.AutoMirrored.Rounded.Redo, "Redo") }
        },
        bottomBar = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SecondaryButton("Save", onClick = { studio.saveDesign(); studio.say("Saved to My designs") }, modifier = Modifier.weight(1f), enabled = !s.editBusy)
                PrimaryButton("Done", onClick = { studio.saveDesign(); nav.navigate(Routes.Card) }, modifier = Modifier.weight(2f), enabled = !s.editBusy)
            }
        },
    ) {
        // ── The design, with the brush overlay and the busy overlay ──
        VerticalSpace(4.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(NodirShapes.Card)
                .jewelryBackdrop()
                .selectableFrame(brush, 16.dp)
                .onSizeChanged { canvasSize = it },
        ) {
            DesignImage(cur, Modifier.fillMaxSize(), padding = 0.dp, description = design.title)
            if (brush) {
                Canvas(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { start -> strokes.add(listOf(start)) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    if (strokes.isNotEmpty()) strokes[strokes.lastIndex] = strokes.last() + change.position
                                },
                            )
                        },
                ) {
                    strokes.forEach { line ->
                        line.zipWithNext().forEach { (a, b) ->
                            drawLine(NodirColors.AccentGold.copy(alpha = 0.45f), a, b, strokeWidth = 28.dp.toPx(), cap = StrokeCap.Round)
                        }
                        if (line.size == 1) drawCircle(NodirColors.AccentGold.copy(alpha = 0.45f), 14.dp.toPx(), line[0])
                    }
                }
                Text(
                    if (strokes.isEmpty()) "Paint over the part to change" else "Now describe the change below",
                    style = NodirType.Caption.copy(fontWeight = FontWeight.SemiBold), color = Color.White,
                    modifier = Modifier.align(Alignment.TopCenter).padding(8.dp)
                        .clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.6f)).padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
            // Brush toggle
            Row(Modifier.align(Alignment.BottomEnd).padding(8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (brush && strokes.isNotEmpty()) {
                    ToolButton("Clear", Icons.Rounded.Close, active = false) { strokes.clear() }
                }
                ToolButton(if (brush) "Brush on" else "Paint an area", Icons.Rounded.Brush, active = brush) {
                    brush = !brush; if (!brush) strokes.clear()
                }
            }
            if (s.editBusy) {
                Column(
                    Modifier.fillMaxSize().background(Color.White.copy(alpha = 0.78f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator(color = NodirColors.Primary)
                    VerticalSpace(12.dp)
                    Text("Updating your design…", style = NodirType.Body.copy(fontWeight = FontWeight.SemiBold))
                    Text("Usually 15–40 seconds", style = NodirType.Caption, color = NodirColors.TextSecondary)
                    TextAction("Cancel", onClick = studio::cancelEdit)
                }
            }
        }

        // ── Version strip ──
        if (design.versions.size > 1) {
            VerticalSpace(10.dp)
            val listState = rememberLazyListState()
            LaunchedEffect(design.versions.size) { listState.animateScrollToItem(design.versions.lastIndex) }
            LazyRow(state = listState, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(design.versions, key = { _, v -> v.id }) { i, v ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(60.dp)) {
                        Box(
                            Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).jewelryBackdrop()
                                .selectableFrame(i == design.currentIndex, 10.dp)
                                .clickable(enabled = !s.editBusy) { studio.selectVersion(i) },
                        ) { DesignImage(v, Modifier.fillMaxSize(), padding = 2.dp) }
                        Text(
                            "v${i + 1}", style = NodirType.Caption.copy(fontWeight = if (i == design.currentIndex) FontWeight.Bold else FontWeight.Normal),
                            color = if (i == design.currentIndex) NodirColors.TextPrimary else NodirColors.TextSecondary,
                        )
                    }
                }
            }
        }

        if (cur.warning.isNotBlank()) {
            VerticalSpace(10.dp)
            InfoBanner(cur.warning, background = NodirColors.WarningSoft, color = NodirColors.Warning, icon = Icons.Rounded.WarningAmber)
        }

        // ── Prompt box ──
        FieldLabel(if (brush) "Change the painted area" else "Describe a change")
        OutlinedTextField(
            value = prompt,
            onValueChange = { prompt = it.take(300) },
            placeholder = { Text(if (brush) "e.g. Make this a small flower" else "e.g. Make the band thinner and add a tiny ruby") },
            modifier = Modifier.fillMaxWidth(),
            shape = NodirShapes.Input,
            enabled = !s.editBusy,
            maxLines = 4,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { send(prompt) }),
            trailingIcon = {
                IconButton(onClick = { send(prompt) }, enabled = prompt.isNotBlank() && !s.editBusy) {
                    Icon(Icons.AutoMirrored.Rounded.Send, "Apply change", tint = if (prompt.isNotBlank()) NodirColors.Primary else NodirColors.TextSecondary)
                }
            },
        )
        VerticalSpace(10.dp)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            suggestions.forEach { SuggestionChip(it, onClick = { suggestion(it) }, enabled = !s.editBusy) }
        }
        if (s.demoMode) {
            VerticalSpace(8.dp)
            Text(
                "Demo mode understands simple changes. Add your API key and describe anything.",
                style = NodirType.Caption, color = NodirColors.TextSecondary,
            )
        }

        // ── Instant controls: no AI call, applied right away ──
        FieldLabel("Metal", hint = "Changes instantly")
        MetalPicker(cur.style.metal, onSelect = studio::setMetal)

        FieldLabel("Stones")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    !hasStones -> "This design has no stones. Ask for one above."
                    cur.style.stonesVisible -> "${spec.stoneCount.coerceAtLeast(1)} stone${if (spec.stoneCount == 1) "" else "s"} shown"
                    else -> "Stones hidden"
                },
                style = NodirType.BodySmall, color = NodirColors.TextSecondary, modifier = Modifier.weight(1f),
            )
            Switch(
                checked = hasStones && cur.style.stonesVisible,
                onCheckedChange = { studio.setStonesVisible(it) },
                enabled = hasStones && !s.editBusy,
                colors = SwitchDefaults.colors(checkedTrackColor = NodirColors.Primary),
            )
        }
        if (hasStones && cur.style.stonesVisible) {
            VerticalSpace(6.dp)
            StoneColorPicker(cur.style.stoneColor, onSelect = studio::setStoneColor, enabled = !s.editBusy)
        }

        if (spec.itemType in setOf(ItemType.Ring, ItemType.Bracelet, ItemType.Chain)) {
            FieldLabel("Band width", hint = if (cur.offline != null) "Changes instantly" else "Redrawn by AI")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BandWidth.entries.forEach { w ->
                    ChoiceChip(w.label, spec.bandWidth == w, onClick = { if (!s.editBusy) studio.setBandWidth(w) })
                }
            }
        }

        if (spec.itemType in setOf(ItemType.Ring, ItemType.Bracelet, ItemType.Chain, ItemType.Necklace)) {
            FieldLabel(if (spec.itemType == ItemType.Ring) "Ring size" else "Length")
            OutlinedTextField(
                value = spec.size,
                onValueChange = { studio.setSize(it.take(12)) },
                placeholder = { Text(if (spec.itemType == ItemType.Ring) "e.g. 17" else "e.g. 45 cm") },
                singleLine = true,
                shape = NodirShapes.Input,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        // ── Engraving ──
        FieldLabel("Engraving", hint = "Up to 20 characters")
        if (!showEngraving) {
            SecondaryButton("Add engraving", onClick = { showEngraving = true })
        } else {
            EngravingEditor(spec.engraving, onChange = studio::setEngraving)
        }
        VerticalSpace(24.dp)
    }
}

@Composable
private fun ToolButton(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, active: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (active) NodirColors.Primary else Color.White.copy(alpha = 0.92f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = if (active) Color.White else NodirColors.TextPrimary, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = NodirType.Caption.copy(fontWeight = FontWeight.SemiBold), color = if (active) Color.White else NodirColors.TextPrimary)
    }
}

@Composable
private fun EngravingEditor(engraving: Engraving, onChange: (Engraving) -> Unit) {
    OutlinedTextField(
        value = engraving.text,
        onValueChange = { onChange(engraving.copy(text = it.take(20))) },
        placeholder = { Text("e.g. M & A 2026") },
        singleLine = true,
        shape = NodirShapes.Input,
        modifier = Modifier.fillMaxWidth(),
        supportingText = { Text("${engraving.text.length}/20") },
    )
    VerticalSpace(4.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        EngravingFont.entries.forEach { f ->
            ChoiceChip(f.label, engraving.font == f, onClick = { onChange(engraving.copy(font = f)) })
        }
    }
    VerticalSpace(8.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ChoiceChip("Inside", engraving.inside, onClick = { onChange(engraving.copy(inside = true)) })
        ChoiceChip("Outside", !engraving.inside, onClick = { onChange(engraving.copy(inside = false)) })
    }
    if (engraving.text.isNotBlank()) {
        VerticalSpace(12.dp)
        Box(
            Modifier.fillMaxWidth().clip(NodirShapes.Card).background(NodirColors.SurfaceAlt).padding(vertical = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                engraving.text,
                style = engravingStyle(engraving.font),
                color = NodirColors.GoldText,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            "Preview · engraved ${if (engraving.inside) "inside" else "outside"}",
            style = NodirType.Caption, color = NodirColors.TextSecondary, modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private fun engravingStyle(font: EngravingFont): TextStyle = when (font) {
    EngravingFont.Script -> TextStyle(fontFamily = Playfair, fontStyle = FontStyle.Italic, fontSize = 26.sp)
    EngravingFont.Serif -> TextStyle(fontFamily = Playfair, fontSize = 24.sp, letterSpacing = 1.sp)
    EngravingFont.Sans -> TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 22.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Medium)
}

