package uz.nodir.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import uz.nodir.app.data.OrderStatusKind
import uz.nodir.app.data.PriceEstimator
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirShapes
import uz.nodir.app.ui.theme.NodirType

// ───────────────────────────── Buttons ─────────────────────────────

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    icon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        modifier = modifier.heightIn(min = 48.dp),
        shape = NodirShapes.Button,
        colors = ButtonDefaults.buttonColors(
            containerColor = NodirColors.Primary,
            contentColor = Color.White,
            disabledContainerColor = NodirColors.Primary.copy(alpha = 0.35f),
            disabledContentColor = Color.White,
        ),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    ) {
        if (loading) {
            CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
        } else {
            if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
            Text(text, style = NodirType.Button)
        }
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        shape = NodirShapes.Button,
        border = BorderStroke(1.dp, if (enabled) NodirColors.Primary else NodirColors.Border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = NodirColors.Primary),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        if (icon != null) { Icon(icon, null, Modifier.size(20.dp)); Spacer(Modifier.width(8.dp)) }
        Text(text, style = NodirType.Button, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = NodirColors.Primary) {
    TextButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp)) {
        Text(text, style = NodirType.Button, color = color)
    }
}

// ───────────────────────────── Top bar and sections ─────────────────────────────

@Composable
fun NodirTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
        } else {
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f).padding(horizontal = 4.dp)) {
            Text(title, style = NodirType.Title3, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) Text(subtitle, style = NodirType.Caption, color = NodirColors.TextSecondary, maxLines = 1)
        }
        actions()
    }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    Row(modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = NodirType.Title3, modifier = Modifier.weight(1f))
        if (action != null) {
            Text(
                action, style = NodirType.Caption.copy(fontWeight = FontWeight.SemiBold), color = NodirColors.Primary,
                modifier = Modifier.clip(NodirShapes.Chip).clickable(onClick = onAction).padding(horizontal = 8.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
fun NodirCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = NodirColors.Surface,
    content: @Composable () -> Unit,
) {
    val m = modifier.clip(NodirShapes.Card).border(1.dp, NodirColors.Border, NodirShapes.Card)
    Surface(
        modifier = if (onClick != null) m.clickable(onClick = onClick) else m,
        color = color,
        shape = NodirShapes.Card,
    ) { content() }
}

// ───────────────────────────── Chips ─────────────────────────────

@Composable
fun ChoiceChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier
            .heightIn(min = 40.dp)
            .clip(NodirShapes.Chip)
            .background(if (selected) NodirColors.Primary else NodirColors.Surface)
            .border(1.dp, if (selected) NodirColors.Primary else NodirColors.Border, NodirShapes.Chip)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (leading != null) leading()
        if (selected && leading == null) Icon(Icons.Rounded.Check, null, Modifier.size(16.dp), tint = Color.White)
        Text(label, style = NodirType.Caption.copy(fontWeight = FontWeight.SemiBold), color = if (selected) Color.White else NodirColors.TextPrimary)
    }
}

/** A suggestion chip: tapping sends its text. */
@Composable
fun SuggestionChip(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Text(
        label,
        style = NodirType.Caption.copy(fontWeight = FontWeight.SemiBold),
        color = if (enabled) NodirColors.Primary else NodirColors.TextSecondary,
        modifier = modifier
            .clip(NodirShapes.Chip)
            .background(NodirColors.PrimarySoft)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    )
}

/** Metal swatch: a circle in the metal's colour with a label. */
@Composable
fun Swatch(color: Color, label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, size: Dp = 40.dp) {
    Column(
        modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier
                .size(size + 8.dp)
                .border(2.dp, if (selected) NodirColors.AccentGold else Color.Transparent, CircleShape)
                .padding(4.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, Color.Black.copy(alpha = 0.08f), CircleShape),
        )
        Spacer(Modifier.height(4.dp))
        Text(label, style = NodirType.Caption, color = if (selected) NodirColors.TextPrimary else NodirColors.TextSecondary, maxLines = 1)
    }
}

// ───────────────────────────── Badges, status, rating, price ─────────────────────────────

@Composable
fun VerifiedBadge(modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Verified, contentDescription = "Verified", tint = NodirColors.Primary, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun Badge(text: String, background: Color = NodirColors.SurfaceAlt, color: Color = NodirColors.TextSecondary, modifier: Modifier = Modifier) {
    Text(
        text,
        style = NodirType.Caption.copy(fontWeight = FontWeight.SemiBold),
        color = color,
        modifier = modifier.clip(RoundedCornerShape(6.dp)).background(background).padding(horizontal = 8.dp, vertical = 3.dp),
        maxLines = 1,
    )
}

/** Promoted label: visible but quiet. */
@Composable
fun PromotedLabel(modifier: Modifier = Modifier) = Badge("Promoted", modifier = modifier)

@Composable
fun StatusChip(text: String, kind: OrderStatusKind, modifier: Modifier = Modifier) {
    val (bg, fg) = when (kind) {
        OrderStatusKind.InProgress -> NodirColors.PrimarySoft to NodirColors.Primary
        OrderStatusKind.ActionNeeded -> NodirColors.WarningSoft to NodirColors.Warning
        OrderStatusKind.Done -> NodirColors.SuccessSoft to NodirColors.Success
        OrderStatusKind.Problem -> NodirColors.ErrorSoft to NodirColors.Error
        OrderStatusKind.Cancelled -> NodirColors.NeutralSoft to NodirColors.Neutral
    }
    Badge(text, bg, fg, modifier)
}

@Composable
fun Rating(value: Double, count: Int?, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Rounded.Star, null, tint = NodirColors.AccentGold, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(2.dp))
        Text(String.format(java.util.Locale.US, "%.1f", value), style = NodirType.Caption.copy(fontWeight = FontWeight.Bold))
        if (count != null) Text(" · $count reviews", style = NodirType.Caption, color = NodirColors.TextSecondary)
    }
}

@Composable
fun Price(value: Long, modifier: Modifier = Modifier, sale: Long? = null) {
    Row(modifier, verticalAlignment = Alignment.Bottom) {
        Text(PriceEstimator.formatSom(sale ?: value), style = NodirType.Price, color = if (sale != null) NodirColors.Error else NodirColors.TextPrimary)
        if (sale != null) {
            Spacer(Modifier.width(6.dp))
            Text(
                PriceEstimator.formatSom(value), style = NodirType.Caption.copy(textDecoration = androidx.compose.ui.text.style.TextDecoration.LineThrough),
                color = NodirColors.TextSecondary,
            )
        }
    }
}

@Composable
fun ProgressBar(progress: Float, modifier: Modifier = Modifier, color: Color = NodirColors.AccentGold) {
    LinearProgressIndicator(
        progress = { progress },
        modifier = modifier.fillMaxWidth().height(6.dp).clip(CircleShape),
        color = color,
        trackColor = NodirColors.SurfaceAlt,
        strokeCap = StrokeCap.Round,
        gapSize = 0.dp,
        drawStopIndicator = {},
    )
}

@Composable
fun Avatar(initials: String, modifier: Modifier = Modifier, size: Dp = 44.dp, background: Color = NodirColors.PrimarySoft, color: Color = NodirColors.Primary) {
    Box(modifier.size(size).clip(CircleShape).background(background), contentAlignment = Alignment.Center) {
        Text(initials.uppercase(), style = NodirType.Caption.copy(fontWeight = FontWeight.Bold), color = color)
    }
}

/** Empty state: a small gold line drawing, one sentence, one action. */
@Composable
fun EmptyState(text: String, action: String?, onAction: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(72.dp).border(2.dp, NodirColors.AccentGold, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(18.dp).border(2.dp, NodirColors.AccentGold, RoundedCornerShape(4.dp)))
        }
        Spacer(Modifier.height(16.dp))
        Text(text, style = NodirType.Body, color = NodirColors.TextSecondary)
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            PrimaryButton(action, onAction)
        }
    }
}

@Composable
fun InfoBanner(text: String, modifier: Modifier = Modifier, background: Color = NodirColors.GoldSoft, color: Color = NodirColors.GoldText, icon: ImageVector? = null) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(background).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) { Icon(icon, null, tint = color, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(10.dp)) }
        Text(text, style = NodirType.BodySmall, color = color)
    }
}
