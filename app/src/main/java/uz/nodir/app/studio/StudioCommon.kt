package uz.nodir.app.studio

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import uz.nodir.app.ai.DesignVersion
import uz.nodir.app.ai.Metal
import uz.nodir.app.ai.ReferenceImage
import uz.nodir.app.ai.StoneColor
import uz.nodir.app.ai.SvgStyler
import uz.nodir.app.ui.components.NodirTopBar
import uz.nodir.app.ui.components.SvgRender
import uz.nodir.app.ui.components.Swatch
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirType
import java.io.File

internal fun hexColor(hex: String): Color = Color(android.graphics.Color.parseColor(hex))

/** The colour a metal swatch shows, taken from the same palette the design is painted with. */
fun Metal.swatchColor(): Color = hexColor(SvgStyler.metalPalette(this).base)

fun StoneColor.swatchColor(): Color = hexColor(SvgStyler.stonePalette(this).base)

val Metal.shortLabel: String get() = label.substringBefore(' ')

/**
 * The frame every studio screen uses: top bar, a scrolling body with 16 dp side margins,
 * and an optional bottom bar for the main action.
 */
@Composable
fun StudioScreen(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    scroll: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {},
    bottomBar: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier.fillMaxSize().background(NodirColors.Background)) {
        NodirTopBar(title, onBack, subtitle, actions)
        Column(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(if (scroll) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .padding(horizontal = 16.dp),
        ) { content() }
        if (bottomBar != null) {
            HorizontalDivider(color = NodirColors.Border)
            Column(
                Modifier.fillMaxWidth().background(NodirColors.Surface).padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) { bottomBar() }
        }
    }
}

/** A small uppercase-free section label inside a screen. */
@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier, hint: String? = null) {
    Column(modifier.padding(top = 20.dp, bottom = 8.dp)) {
        Text(text, style = NodirType.BodySmall.copy(fontWeight = FontWeight.Bold))
        if (hint != null) Text(hint, style = NodirType.Caption, color = NodirColors.TextSecondary)
    }
}

@Composable
fun MetalPicker(selected: Metal, onSelect: (Metal) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Metal.entries.forEach { m ->
            Swatch(m.swatchColor(), m.shortLabel, selected == m, onClick = { onSelect(m) })
        }
    }
}

@Composable
fun StoneColorPicker(selected: StoneColor?, onSelect: (StoneColor) -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Row(
        modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        StoneColor.entries.forEach { s ->
            Swatch(
                s.swatchColor(), s.name, selected == s,
                onClick = { if (enabled) onSelect(s) },
                size = 32.dp,
            )
        }
    }
}

/** A reference picture with optional rotate and remove buttons. */
@Composable
fun ReferenceThumb(
    ref: ReferenceImage,
    modifier: Modifier = Modifier,
    size: Dp = 104.dp,
    onRotate: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
) {
    val bitmap = remember(ref.id, ref.jpeg) {
        BitmapFactory.decodeByteArray(ref.jpeg, 0, ref.jpeg.size)?.asImageBitmap()
    }
    Box(modifier.size(size).clip(RoundedCornerShape(12.dp)).background(NodirColors.SurfaceAlt)) {
        if (bitmap != null) {
            Image(bitmap, contentDescription = "Reference picture", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        if (onRemove != null) {
            SmallRoundButton(Modifier.align(Alignment.TopEnd).padding(4.dp), "Remove", onRemove) {
                Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        if (onRotate != null) {
            SmallRoundButton(Modifier.align(Alignment.BottomEnd).padding(4.dp), "Rotate", onRotate) {
                Icon(Icons.Rounded.RotateRight, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun SmallRoundButton(modifier: Modifier, label: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    Box(
        modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClickLabel = label, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { icon() }
}

/** A selectable square used for design tiles and version thumbnails. */
fun Modifier.selectableFrame(selected: Boolean, radius: Dp = 12.dp): Modifier =
    this.border(if (selected) 2.dp else 1.dp, if (selected) NodirColors.AccentGold else NodirColors.Border, RoundedCornerShape(radius))

@Composable
fun VerticalSpace(height: Dp) = Spacer(Modifier.height(height))

/** Renders the design to a PNG and opens the share sheet. */
fun shareDesign(context: Context, version: DesignVersion, text: String, chooserTitle: String = "Share design") {
    runCatching {
        val bmp = SvgRender.bitmap(SvgStyler.apply(version.svg, version.style))
        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "nodir-design.png")
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        val uri = FileProvider.getUriForFile(context, context.packageName + ".files", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, text)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
