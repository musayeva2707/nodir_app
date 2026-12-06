@file:OptIn(ExperimentalLayoutApi::class)

package uz.nodir.app.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import uz.nodir.app.ApiConfig
import uz.nodir.app.Routes
import uz.nodir.app.ai.ItemType
import uz.nodir.app.ui.components.ChoiceChip
import uz.nodir.app.ui.components.DesignImage
import uz.nodir.app.ui.components.InfoBanner
import uz.nodir.app.ui.components.NodirCard
import uz.nodir.app.ui.components.PrimaryButton
import uz.nodir.app.ui.components.ProgressBar
import uz.nodir.app.ui.components.SecondaryButton
import uz.nodir.app.ui.components.SectionHeader
import uz.nodir.app.ui.components.TextAction
import uz.nodir.app.ui.components.jewelryBackdrop
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirShapes
import uz.nodir.app.ui.theme.NodirType

// ───────────────────────────── A-01 Studio start ─────────────────────────────

@Composable
fun StudioStartScreen(studio: StudioViewModel, nav: NavHostController) {
    val s by studio.state.collectAsStateWithLifecycle()
    StudioScreen(title = "Design with AI", onBack = { nav.popBackStack() }) {
        if (s.demoMode) {
            VerticalSpace(4.dp)
            InfoBanner(
                "Demo mode: designs come from the built-in designer. Paste your Claude API key in ApiConfig.kt to design with AI.",
                icon = Icons.Rounded.Science,
            )
        }
        VerticalSpace(16.dp)
        Text("What shall we make?", style = NodirType.Display)
        VerticalSpace(6.dp)
        Text(
            "Show us a sketch or a photo, or just describe it. You'll get 4 designs to choose from, then make it yours.",
            style = NodirType.Body, color = NodirColors.TextSecondary,
        )
        VerticalSpace(20.dp)
        StartOption(
            icon = Icons.Rounded.AddPhotoAlternate,
            title = "From a photo or sketch",
            text = "Upload up to 3 pictures: a drawing, a piece you like, or a symbol.",
        ) { studio.startNew(s.brief.itemType); nav.navigate(Routes.Upload) }
        VerticalSpace(12.dp)
        StartOption(
            icon = Icons.Rounded.Forum,
            title = "Describe it in chat",
            text = "Answer a few short questions and see designs right in the chat.",
        ) { studio.startChat(); nav.navigate(Routes.Chat) }

        FieldLabel("Quick start", hint = "Skip the pictures and go straight to the basics")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(ItemType.Ring, ItemType.Earrings, ItemType.Pendant, ItemType.Bracelet, ItemType.Necklace, ItemType.Set).forEach { t ->
                ChoiceChip(t.label, selected = false, onClick = { studio.startNew(t); nav.navigate(Routes.Basics) })
            }
        }

        VerticalSpace(20.dp)
        UsageMeter(used = s.usedToday, remaining = s.remaining)

        if (s.saved.isNotEmpty()) {
            VerticalSpace(24.dp)
            SectionHeader("Recent designs", Modifier.padding(horizontal = 0.dp), action = "See all") { nav.navigate(Routes.MyDesigns) }
            VerticalSpace(8.dp)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                s.saved.take(8).forEach { d ->
                    Column(
                        Modifier.width(120.dp).clip(NodirShapes.Card).clickable { studio.openSaved(d.id); nav.navigate(Routes.Edit) },
                    ) {
                        Box(Modifier.size(120.dp).clip(NodirShapes.Card).jewelryBackdrop().selectableFrame(false, 16.dp)) {
                            DesignImage(d.current, Modifier.fillMaxSize(), description = d.title)
                        }
                        VerticalSpace(6.dp)
                        Text(d.title, style = NodirType.Caption.copy(fontWeight = FontWeight.SemiBold), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(d.status.label, style = NodirType.Caption, color = NodirColors.TextSecondary)
                    }
                }
            }
        }
        VerticalSpace(24.dp)
    }
}

@Composable
private fun StartOption(icon: ImageVector, title: String, text: String, onClick: () -> Unit) {
    NodirCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(CircleShape).background(NodirColors.PrimarySoft), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = NodirColors.Primary)
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = NodirType.Title3)
                Text(text, style = NodirType.BodySmall, color = NodirColors.TextSecondary)
            }
            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = NodirColors.TextSecondary)
        }
    }
}

@Composable
fun UsageMeter(used: Int, remaining: Int, modifier: Modifier = Modifier) {
    val total = ApiConfig.FREE_GENERATIONS_PER_DAY
    Column(modifier.fillMaxWidth().clip(NodirShapes.Card).background(NodirColors.SurfaceAlt).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.AutoAwesome, null, tint = NodirColors.AccentGold, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("$remaining of $total free designs left today", style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold))
        }
        VerticalSpace(8.dp)
        ProgressBar((used.toFloat() / total).coerceIn(0f, 1f))
        VerticalSpace(6.dp)
        Text("Each set of 4 designs or AI change counts as one. Resets at midnight.", style = NodirType.Caption, color = NodirColors.TextSecondary)
    }
}

// ───────────────────────────── A-02 Upload ─────────────────────────────

@Composable
fun UploadScreen(studio: StudioViewModel, nav: NavHostController) {
    val s by studio.state.collectAsStateWithLifecycle()
    val pickImages = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(3)) { uris ->
        if (uris.isNotEmpty()) studio.addReferences(uris)
    }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bmp ->
        if (bmp != null) studio.addReferenceBitmap(bmp)
    }
    val openGallery = { pickImages.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    val openCamera = { runCatching { takePhoto.launch(null) }.onFailure { studio.say("No camera app found on this phone.") }; Unit }

    StudioScreen(
        title = "Add a sketch or photo",
        subtitle = "Step 1 of 2",
        onBack = { nav.popBackStack() },
        bottomBar = {
            PrimaryButton(if (s.references.isEmpty()) "Continue without a picture" else "Next", onClick = { nav.navigate(Routes.Basics) }, modifier = Modifier.fillMaxWidth())
        },
    ) {
        VerticalSpace(8.dp)
        Text("Show us what you have in mind", style = NodirType.Title2)
        VerticalSpace(4.dp)
        Text(
            "A pencil sketch, a photo of a piece you like, or a symbol that means something to you. Up to 3 pictures.",
            style = NodirType.Body, color = NodirColors.TextSecondary,
        )
        VerticalSpace(16.dp)

        if (s.references.isEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.2f)
                    .clip(NodirShapes.Card)
                    .background(NodirColors.Surface)
                    .drawBehind {
                        drawRoundRect(
                            color = NodirColors.AccentGold,
                            style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f))),
                            cornerRadius = CornerRadius(16.dp.toPx()),
                        )
                    }
                    .clickable(onClick = openGallery)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, tint = NodirColors.AccentGold, modifier = Modifier.size(48.dp))
                VerticalSpace(12.dp)
                Text("Tap to add pictures", style = NodirType.Title3)
                Text("JPG, PNG or HEIC, up to 10 MB each", style = NodirType.Caption, color = NodirColors.TextSecondary)
            }
        } else {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                s.references.forEach { ref ->
                    ReferenceThumb(ref, onRotate = { studio.rotateReference(ref.id) }, onRemove = { studio.removeReference(ref.id) })
                }
                if (s.references.size < 3) {
                    Box(
                        Modifier.size(104.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, NodirColors.Border, RoundedCornerShape(12.dp))
                            .clickable(onClick = openGallery),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.AddPhotoAlternate, null, tint = NodirColors.Primary)
                            Text("Add more", style = NodirType.Caption, color = NodirColors.Primary)
                        }
                    }
                }
            }
            VerticalSpace(8.dp)
            Text("${s.references.size} of 3 added. Use ↻ to turn a picture the right way up.", style = NodirType.Caption, color = NodirColors.TextSecondary)
        }

        VerticalSpace(16.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SecondaryButton("Gallery", onClick = openGallery, modifier = Modifier.weight(1f), enabled = s.references.size < 3, icon = Icons.Rounded.PhotoLibrary)
            SecondaryButton("Camera", onClick = openCamera, modifier = Modifier.weight(1f), enabled = s.references.size < 3, icon = Icons.Rounded.PhotoCamera)
        }
        VerticalSpace(16.dp)
        InfoBanner(
            "Tip: a clear photo on a plain background works best. Pictures are only used to design your piece.",
            background = NodirColors.PrimarySoft, color = NodirColors.Primary,
        )
        VerticalSpace(24.dp)
    }
}

// ───────────────────────────── A-03 Basics ─────────────────────────────

@Composable
fun BasicsScreen(studio: StudioViewModel, nav: NavHostController) {
    val s by studio.state.collectAsStateWithLifecycle()
    val brief = s.brief
    val sized = brief.itemType in setOf(ItemType.Ring, ItemType.Bracelet, ItemType.Chain, ItemType.Necklace)

    StudioScreen(
        title = "The basics",
        subtitle = "Step 2 of 2",
        onBack = { nav.popBackStack() },
        bottomBar = {
            PrimaryButton(
                "Create 4 designs",
                icon = Icons.Rounded.AutoAwesome,
                onClick = {
                    if (studio.canGenerate()) {
                        studio.generate()
                        nav.navigate(Routes.Generating)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = s.remaining > 0,
            )
            Text(
                if (s.demoMode) "Demo mode · ${s.remaining} free designs left today" else "${s.remaining} free designs left today",
                style = NodirType.Caption, color = NodirColors.TextSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        },
    ) {
        if (s.references.isNotEmpty()) {
            VerticalSpace(8.dp)
            Row(verticalAlignment = Alignment.CenterVertically) {
                s.references.forEach { ReferenceThumb(it, size = 48.dp); Spacer(Modifier.width(6.dp)) }
                Spacer(Modifier.width(6.dp))
                Text("${s.references.size} picture${if (s.references.size > 1) "s" else ""} added", style = NodirType.Caption, color = NodirColors.TextSecondary)
            }
        }

        FieldLabel("What is it?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ItemType.entries.forEach { t ->
                ChoiceChip(t.label, brief.itemType == t, onClick = { studio.updateBrief(brief.copy(itemType = t)) })
            }
        }

        FieldLabel("Metal")
        MetalPicker(brief.metal, onSelect = { studio.updateBrief(brief.copy(metal = it)) })

        FieldLabel("Stones", hint = "Colour only for now. The master suggests the exact stone and size.")
        ChoiceChip("No stones", brief.stoneColor == null, onClick = { studio.updateBrief(brief.copy(stoneColor = null)) })
        VerticalSpace(8.dp)
        StoneColorPicker(brief.stoneColor, onSelect = { studio.updateBrief(brief.copy(stoneColor = it)) })

        if (sized) {
            FieldLabel(
                if (brief.itemType == ItemType.Ring) "Ring size" else "Length",
                hint = "Not sure? Leave it empty and the master will help.",
            )
            OutlinedTextField(
                value = brief.size,
                onValueChange = { studio.updateBrief(brief.copy(size = it.take(12))) },
                placeholder = { Text(if (brief.itemType == ItemType.Ring) "e.g. 17" else "e.g. 45 cm") },
                singleLine = true,
                shape = NodirShapes.Input,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        FieldLabel("Anything else?", hint = "Who it's for, a name, a meaning, what to avoid")
        OutlinedTextField(
            value = brief.note,
            onValueChange = { studio.updateBrief(brief.copy(note = it.take(300))) },
            placeholder = { Text("e.g. A thin band with a small flower, for my mother's birthday") },
            minLines = 3,
            shape = NodirShapes.Input,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            modifier = Modifier.fillMaxWidth(),
            supportingText = { Text("${brief.note.length}/300") },
        )
        VerticalSpace(16.dp)
        if (!s.demoMode) {
            Text(
                "Your pictures and notes are sent to Claude to draw the designs.",
                style = NodirType.Caption, color = NodirColors.TextSecondary,
            )
        } else {
            TextAction("Why demo mode?", onClick = { studio.say("No API key yet. Paste it in ApiConfig.kt (or local.properties) and rebuild.") }, color = NodirColors.GoldText)
        }
        VerticalSpace(24.dp)
    }
}

/** Small helper so the progress dot colour reads clearly. */
internal fun stepColor(done: Boolean, active: Boolean): Color = when {
    done -> NodirColors.AccentGold
    active -> NodirColors.Primary
    else -> NodirColors.Border
}
