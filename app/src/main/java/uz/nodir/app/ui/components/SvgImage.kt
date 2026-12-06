package uz.nodir.app.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.caverock.androidsvg.RenderOptions
import com.caverock.androidsvg.SVG
import uz.nodir.app.ai.DesignStyle
import uz.nodir.app.ai.DesignVersion
import uz.nodir.app.ai.OfflineDesigner
import uz.nodir.app.ai.OfflineParams
import uz.nodir.app.ai.SvgStyler
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirType

/** Parses and caches an SVG document; null when it can't be read. */
object SvgCache {
    private val cache = object : android.util.LruCache<String, SVG>(64) {}

    fun get(svg: String): SVG? {
        cache.get(svg)?.let { return it }
        val doc = runCatching { SVG.getFromString(svg) }.getOrNull() ?: return null
        cache.put(svg, doc)
        return doc
    }
}

object SvgRender {
    /** Renders [svg] into a square bitmap with a soft ivory backdrop, for sharing. */
    fun bitmap(svg: String, size: Int = 1080, background: Int = 0xFFF6F1E9.toInt()): Bitmap {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(background)
        SvgCache.get(svg)?.renderToCanvas(canvas, RenderOptions.create().viewPort(0f, 0f, size.toFloat(), size.toFloat()))
        return bmp
    }
}

/** Draws an SVG string scaled to the composable's size. */
@Composable
fun SvgImage(svg: String, modifier: Modifier = Modifier, description: String? = null) {
    val doc = remember(svg) { SvgCache.get(svg) }
    Box(modifier.semantics { if (description != null) contentDescription = description }) {
        if (doc == null) {
            Text("Drawing unavailable", style = NodirType.Caption, color = NodirColors.TextSecondary, modifier = Modifier.align(Alignment.Center))
        } else {
            Canvas(Modifier.fillMaxSize()) {
                drawIntoCanvas { c ->
                    doc.renderToCanvas(c.nativeCanvas, RenderOptions.create().viewPort(0f, 0f, size.width, size.height))
                }
            }
        }
    }
}

/** The soft "studio" backdrop jewelry is shown on: product photos first, neutral light background. */
fun Modifier.jewelryBackdrop(): Modifier = background(
    Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF4EEE4)), radius = 900f),
)

/** A design version painted with its style. */
@Composable
fun DesignImage(version: DesignVersion, modifier: Modifier = Modifier, padding: Dp = 8.dp, description: String? = null) {
    val styled = remember(version.svg, version.style) { SvgStyler.apply(version.svg, version.style) }
    SvgImage(styled, modifier.padding(padding), description)
}

/** Catalog art for a ready piece or order, drawn by the offline designer. */
@Composable
fun PieceArt(params: OfflineParams, style: DesignStyle, modifier: Modifier = Modifier, description: String? = null, padding: Dp = 10.dp) {
    val svg = remember(params, style) { SvgStyler.apply(OfflineDesigner.svg(params), style) }
    Box(modifier.jewelryBackdrop()) {
        SvgImage(svg, Modifier.fillMaxSize().padding(padding).aspectRatio(1f).align(Alignment.Center), description)
    }
}
