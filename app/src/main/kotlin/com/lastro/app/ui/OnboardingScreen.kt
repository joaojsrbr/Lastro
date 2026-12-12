package com.lastro.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lastro.core.designsystem.component.AccentPicker
import com.lastro.core.designsystem.component.PrimaryButton
import com.lastro.core.designsystem.component.ThemeModePicker
import com.lastro.core.designsystem.component.bounceClick
import com.lastro.core.designsystem.theme.LastroColors
import com.lastro.core.designsystem.theme.accentLabel
import com.lastro.core.designsystem.theme.accentPreview
import com.lastro.core.model.AccentChoice
import com.lastro.core.model.ThemeMode
import kotlinx.coroutines.launch
import kotlin.math.absoluteValue

private data class Page(val icon: ImageVector, val title: String, val body: String)

private val pages = listOf(
    Page(Icons.Rounded.AccountBalanceWallet, "Seu dinheiro,\nnum só lugar", "Contas, cartões, gastos e receitas organizados por mês, com saldo sempre em dia."),
    Page(Icons.Rounded.ShowChart, "Planeje e\nveja crescer", "Orçamentos por categoria, metas com prazo e uma carteira de investimentos com preço médio."),
    Page(Icons.Rounded.Lock, "Privado de\nverdade", "Tudo fica só neste aparelho. Sem conta, sem nuvem, com bloqueio por biometria."),
    Page(Icons.Rounded.Palette, "Do seu\njeito", "Escolha o tema e a cor do app. Dá para mudar depois em Mais."),
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun OnboardingScreen(
    themeMode: ThemeMode,
    accent: AccentChoice,
    onThemeMode: (ThemeMode) -> Unit,
    onAccent: (AccentChoice) -> Unit,
    onFinish: () -> Unit,
) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == pages.lastIndex

    Column(
        Modifier.fillMaxSize().background(LastroColors.Background).statusBarsPadding().navigationBarsPadding(),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Lastro", style = MaterialTheme.typography.titleLarge, color = LastroColors.Ink, modifier = Modifier.weight(1f))
            if (!last) {
                Text(
                    "Pular",
                    style = MaterialTheme.typography.labelLarge,
                    color = LastroColors.Muted,
                    modifier = Modifier.clip(RoundedCornerShape(50)).bounceClick { scope.launch { pager.animateScrollToPage(pages.lastIndex) } }.padding(10.dp),
                )
            }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { index ->
            val page = pages[index]
            // Efeito de profundidade: a página que sai encolhe e esmaece.
            val offset = ((pager.currentPage - index) + pager.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
            Column(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = 1f - offset * 0.6f
                        scaleX = 1f - offset * 0.12f
                        scaleY = 1f - offset * 0.12f
                    }
                    .padding(horizontal = 28.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Illustration(page.icon)
                Spacer(Modifier.height(36.dp))
                Text(page.title, style = MaterialTheme.typography.displayLarge, color = LastroColors.Ink)
                Spacer(Modifier.height(14.dp))
                Text(page.body, style = MaterialTheme.typography.bodyLarge, color = LastroColors.Muted)
                if (index == pages.lastIndex) {
                    Spacer(Modifier.height(24.dp))
                    ThemeModePicker(selected = themeMode, onSelect = onThemeMode)
                    Spacer(Modifier.height(18.dp))
                    AccentPicker(selected = accent, onSelect = onAccent)
                }
            }
        }

        // Indicador de páginas: o ponto ativo se alonga.
        Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.Center) {
            repeat(pages.size) { i ->
                val on = i == pager.currentPage
                val w by animateDpAsState(if (on) 28.dp else 8.dp, label = "dotW")
                val c by animateColorAsState(if (on) LastroColors.Accent else LastroColors.Line, label = "dotC")
                Box(Modifier.padding(horizontal = 4.dp).height(8.dp).width(w).clip(CircleShape).background(c))
            }
        }

        AnimatedContent(
            targetState = last,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "cta",
            modifier = Modifier.padding(horizontal = 24.dp).padding(bottom = 16.dp),
        ) { isLast ->
            PrimaryButton(
                text = if (isLast) "Começar" else "Continuar",
                onClick = { if (isLast) onFinish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun Illustration(icon: ImageVector) {
    val t = rememberInfiniteTransition(label = "illu")
    val float by t.animateFloat(-6f, 6f, infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "float")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(14000)), label = "spin")
    Box(Modifier.size(180.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(180.dp)
                .graphicsLayer { rotationZ = spin }
                .clip(RoundedCornerShape(64.dp))
                .background(LastroColors.AccentSoft),
        )
        Box(
            Modifier
                .offset(y = float.dp)
                .size(112.dp)
                .clip(RoundedCornerShape(36.dp))
                .background(Brush.linearGradient(listOf(LastroColors.HeroStart, LastroColors.HeroEnd))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(52.dp))
        }
    }
}
