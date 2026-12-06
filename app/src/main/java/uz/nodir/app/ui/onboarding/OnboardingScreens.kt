package uz.nodir.app.ui.onboarding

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uz.nodir.app.ai.BandWidth
import uz.nodir.app.ai.DesignStyle
import uz.nodir.app.ai.ItemType
import uz.nodir.app.ai.Metal
import uz.nodir.app.ai.OfflineParams
import uz.nodir.app.ai.StoneColor
import uz.nodir.app.ui.components.NodirCard
import uz.nodir.app.ui.components.NodirTopBar
import uz.nodir.app.ui.components.PieceArt
import uz.nodir.app.ui.components.PrimaryButton
import uz.nodir.app.ui.components.TextAction
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirShapes
import uz.nodir.app.ui.theme.NodirType
import uz.nodir.app.ui.theme.Playfair

@Composable
fun SplashScreen(onDone: () -> Unit) {
    LaunchedEffect(Unit) { delay(1300); onDone() }
    Box(Modifier.fillMaxSize().background(NodirColors.Primary), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("nodir", style = NodirType.Display.copy(fontSize = 56.sp, lineHeight = 64.sp), color = Color.White)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.width(48.dp).height(2.dp).background(NodirColors.AccentGold))
            Spacer(Modifier.height(12.dp))
            Text("Jewelry, designed by you", style = NodirType.BodySmall, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

@Composable
fun LanguageScreen(current: String, onSelect: (String) -> Unit, onNext: () -> Unit) {
    val options = listOf("Oʻzbekcha" to "Uzbek", "Русский" to "Russian", "English" to "English")
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Spacer(Modifier.height(48.dp))
        Text("nodir", style = NodirType.Display, color = NodirColors.Primary)
        Spacer(Modifier.height(24.dp))
        Text("Choose your language", style = NodirType.Title1)
        Text("Tilni tanlang · Выберите язык", style = NodirType.Body, color = NodirColors.TextSecondary)
        Spacer(Modifier.height(24.dp))
        options.forEach { (label, value) ->
            val selected = current == value
            Row(
                Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(NodirShapes.Card)
                    .border(1.dp, if (selected) NodirColors.Primary else NodirColors.Border, NodirShapes.Card)
                    .background(NodirColors.Surface).clickable { onSelect(value) }.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(label, style = NodirType.Title3, modifier = Modifier.weight(1f))
                RadioButton(selected = selected, onClick = { onSelect(value) }, colors = RadioButtonDefaults.colors(selectedColor = NodirColors.Primary))
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            "The AI designer replies in your language.", style = NodirType.Caption, color = NodirColors.TextSecondary,
            modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        PrimaryButton("Continue", onNext, Modifier.fillMaxWidth())
    }
}

private data class IntroCard(val title: String, val text: String, val params: OfflineParams, val style: DesignStyle)

@Composable
fun IntroScreen(onDone: () -> Unit) {
    val cards = listOf(
        IntroCard("Design it with AI", "Upload a sketch or describe your idea. The AI draws it in seconds.", OfflineParams(ItemType.Ring, 1, ornament = false), DesignStyle(Metal.YellowGold, StoneColor.Emerald)),
        IntroCard("Choose your master", "Local jewelers show a price, a ready date and their rating.", OfflineParams(ItemType.Pendant, 2, ornament = true), DesignStyle(Metal.YellowGold, StoneColor.Ruby)),
        IntroCard("Watch it being made", "Follow every step with photos, from wax model to final polish.", OfflineParams(ItemType.Earrings, 0, BandWidth.Medium), DesignStyle(Metal.RoseGold, StoneColor.Pink)),
    )
    val pager = rememberPagerState { cards.size }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), horizontalArrangement = Arrangement.End) {
            TextAction("Skip", onDone)
        }
        HorizontalPager(pager, Modifier.weight(1f)) { page ->
            val c = cards[page]
            Column(Modifier.fillMaxSize().padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PieceArt(c.params, c.style, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(28.dp)), padding = 24.dp, description = c.title)
                Spacer(Modifier.height(32.dp))
                Text(c.title, style = NodirType.Display.copy(fontSize = 28.sp, lineHeight = 36.sp), textAlign = TextAlign.Center)
                Spacer(Modifier.height(12.dp))
                Text(c.text, style = NodirType.Body, color = NodirColors.TextSecondary, textAlign = TextAlign.Center)
            }
        }
        Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.Center) {
            repeat(cards.size) { i ->
                Box(
                    Modifier.padding(4.dp).height(8.dp).width(if (pager.currentPage == i) 24.dp else 8.dp).clip(CircleShape)
                        .background(if (pager.currentPage == i) NodirColors.Primary else NodirColors.Border),
                )
            }
        }
        PrimaryButton(
            if (pager.currentPage == cards.lastIndex) "Get started" else "Next",
            { if (pager.currentPage == cards.lastIndex) onDone() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        )
    }
}

@Composable
fun RoleScreen(onCustomer: () -> Unit, onMaster: () -> Unit, onGuest: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Spacer(Modifier.height(32.dp))
        Text("How will you use nodir?", style = NodirType.Title1)
        Spacer(Modifier.height(24.dp))
        RoleCard(Icons.Rounded.Diamond, "I want jewelry", "Buy ready pieces or design your own with AI.", onCustomer)
        Spacer(Modifier.height(12.dp))
        RoleCard(Icons.Rounded.Handyman, "I make jewelry", "Sell your pieces and take custom orders.", onMaster)
        Spacer(Modifier.height(16.dp))
        Text("You can change this later in Profile.", style = NodirType.BodySmall, color = NodirColors.TextSecondary)
        Spacer(Modifier.weight(1f))
        TextAction("Browse as a guest", onGuest, Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable
private fun RoleCard(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, text: String, onClick: () -> Unit) {
    NodirCard(Modifier.fillMaxWidth(), onClick = onClick) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(56.dp).clip(CircleShape).background(NodirColors.GoldSoft), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = NodirColors.GoldText)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(title, style = NodirType.Title3)
                Text(text, style = NodirType.BodySmall, color = NodirColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = NodirColors.Primary,
    unfocusedBorderColor = NodirColors.Border,
    focusedContainerColor = NodirColors.Surface,
    unfocusedContainerColor = NodirColors.Surface,
)

@Composable
fun PhoneScreen(onBack: () -> Unit, onNext: () -> Unit) {
    var phone by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize()) {
        NodirTopBar("", onBack = onBack)
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text("Your phone number", style = NodirType.Title1)
            Text("We'll send a 6-digit code by SMS.", style = NodirType.Body, color = NodirColors.TextSecondary)
            Spacer(Modifier.height(24.dp))
            Text("Phone", style = NodirType.Caption, color = NodirColors.TextSecondary)
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { v -> phone = v.filter(Char::isDigit).take(9) },
                prefix = { Text("+998 ", style = NodirType.Body) },
                placeholder = { Text("90 123 45 67") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = NodirShapes.Input,
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            )
        }
        Spacer(Modifier.weight(1f))
        PrimaryButton("Send code", onNext, Modifier.fillMaxWidth().padding(24.dp), enabled = phone.length == 9)
    }
}

@Composable
fun OtpScreen(onBack: () -> Unit, onNext: () -> Unit) {
    var code by remember { mutableStateOf("") }
    var seconds by remember { mutableIntStateOf(60) }
    LaunchedEffect(Unit) { while (seconds > 0) { delay(1000); seconds-- } }
    LaunchedEffect(code) { if (code.length == 6) { delay(300); onNext() } }
    Column(Modifier.fillMaxSize()) {
        NodirTopBar("", onBack = onBack)
        Column(Modifier.padding(horizontal = 24.dp)) {
            Text("Enter the code", style = NodirType.Title1)
            Text("Sent to your number. Any 6 digits work in this prototype.", style = NodirType.Body, color = NodirColors.TextSecondary)
            Spacer(Modifier.height(24.dp))
            Box {
                OutlinedTextField(
                    value = code, onValueChange = { code = it.filter(Char::isDigit).take(6) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth().height(56.dp), singleLine = true,
                    textStyle = NodirType.Title2.copy(color = Color.Transparent),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent, unfocusedBorderColor = Color.Transparent,
                        cursorColor = Color.Transparent,
                    ),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(6) { i ->
                        Box(
                            Modifier.weight(1f).height(56.dp).clip(NodirShapes.Input).background(NodirColors.Surface)
                                .border(1.5.dp, if (i == code.length) NodirColors.Primary else NodirColors.Border, NodirShapes.Input),
                            contentAlignment = Alignment.Center,
                        ) { Text(code.getOrNull(i)?.toString() ?: "", style = NodirType.Title2) }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(
                if (seconds > 0) "Resend code in 0:${seconds.toString().padStart(2, '0')}" else "Resend code",
                style = NodirType.BodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (seconds > 0) NodirColors.TextSecondary else NodirColors.Primary,
            )
        }
    }
}

@Composable
fun NameScreen(name: String, onName: (String) -> Unit, onBack: () -> Unit, onDone: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        NodirTopBar("", onBack = onBack)
        Column(Modifier.padding(horizontal = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("What's your name?", style = NodirType.Title1, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(24.dp))
            Box(Modifier.size(96.dp).clip(CircleShape).background(NodirColors.SurfaceAlt), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PhotoCamera, contentDescription = "Add a photo (optional)", tint = NodirColors.TextSecondary)
            }
            Text("Photo (optional)", style = NodirType.Caption, color = NodirColors.TextSecondary, modifier = Modifier.padding(top = 6.dp))
            Spacer(Modifier.height(24.dp))
            OutlinedTextField(
                value = name, onValueChange = onName, label = { Text("Name") }, singleLine = true,
                shape = NodirShapes.Input, colors = fieldColors(), modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(Modifier.weight(1f))
        PrimaryButton("Continue", onDone, Modifier.fillMaxWidth().padding(24.dp), enabled = name.isNotBlank())
    }
}
