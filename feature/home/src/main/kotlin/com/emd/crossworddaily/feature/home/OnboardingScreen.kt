package com.emd.crossworddaily.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import com.emd.crossworddaily.core.ui.R
import com.emd.crossworddaily.core.ui.component.CenteredContent
import com.emd.crossworddaily.core.ui.component.Eyebrow
import com.emd.crossworddaily.core.ui.component.MiniGridArt
import com.emd.crossworddaily.core.ui.component.PrimaryButton
import com.emd.crossworddaily.core.ui.component.softShadow
import com.emd.crossworddaily.core.ui.theme.BodyFont
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme
import com.emd.crossworddaily.core.ui.theme.DisplayFont
import kotlinx.coroutines.delay
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emd.crossworddaily.core.data.settings.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class OnboardingViewModel @Inject constructor(private val settings: SettingsRepository) : ViewModel() {
    fun finish(then: () -> Unit) {
        viewModelScope.launch {
            settings.setOnboardingComplete(true)
            then()
        }
    }
}

private enum class Art { GRID, TYPE, HINT }

private data class Page(val art: Art, val eyebrow: String, val title: String, val body: String)

private val PAGES = listOf(
    Page(Art.GRID, "Every day", "A new crossword every day", "Three fresh puzzles daily: a quick Easy mini, a Medium and a Hard. Solve one each day to build your streak."),
    Page(Art.TYPE, "How to play", "Tap, type, solve", "Tap a square to pick it, tap again to switch between across and down. The clue for your word is always just above the keyboard."),
    Page(Art.HINT, "Never stuck", "Stuck? Ask for a hint", "Check your answers for free, or reveal a letter or word. Every answer comes with an explanation once you've solved it."),
)

@Composable
internal fun OnboardingRoute(onFinished: () -> Unit, viewModel: OnboardingViewModel = hiltViewModel()) {
    OnboardingScreen(onFinished = { viewModel.finish(onFinished) })
}

@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val pager = rememberPagerState { PAGES.size }
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == PAGES.lastIndex

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        CenteredContent(maxWidth = 560.dp) {
            Column(Modifier.safeDrawingPadding().padding(horizontal = 24.dp, vertical = 16.dp)) {
                Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Crossword Daily", style = MaterialTheme.typography.titleMedium.copy(fontFamily = DisplayFont), modifier = Modifier.weight(1f))
                    if (!last) TextButton(onClick = onFinished) { Text("Skip", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                HorizontalPager(pager, Modifier.weight(1f)) { index ->
                    val page = PAGES[index]
                    Column(
                        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Illustration(page.art)
                        Spacer(Modifier.height(36.dp))
                        Eyebrow(page.eyebrow, color = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.height(8.dp))
                        Text(page.title, style = MaterialTheme.typography.headlineLarge, textAlign = TextAlign.Center)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            page.body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 20.dp), horizontalArrangement = Arrangement.Center) {
                    PAGES.indices.forEach { i ->
                        val selected = i == pager.currentPage
                        val width by animateDpAsState(if (selected) 28.dp else 8.dp, spring(dampingRatio = 0.7f), label = "dot")
                        Box(
                            Modifier
                                .padding(4.dp)
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                        )
                    }
                }
                PrimaryButton(
                    text = if (last) "Get started" else "Next",
                    onClick = { if (last) onFinished() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** Artwork for each page, on soft gold circles. */
@Composable
private fun Illustration(art: Art) {
    val colors = CrosswordTheme.colors
    Box(Modifier.size(240.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(240.dp).clip(CircleShape).background(colors.accentSoft.copy(alpha = 0.5f)))
        Box(Modifier.size(180.dp).clip(CircleShape).background(colors.accentSoft))
        when (art) {
            Art.GRID -> Box(
                Modifier.size(132.dp).softShadow(RoundedCornerShape(20.dp), 18.dp).clip(RoundedCornerShape(20.dp)).background(colors.card).padding(12.dp),
            ) {
                MiniGridArt(size = 5, seed = 11, modifier = Modifier.fillMaxSize(), cell = MaterialTheme.colorScheme.surfaceContainerHigh, filled = 0.4f)
            }
            Art.TYPE -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                "CLUE".forEachIndexed { i, letter ->
                    val lift = remember { Animatable(0f) }
                    LaunchedEffect(Unit) {
                        delay(200L + i * 120L)
                        lift.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 400f))
                    }
                    Box(
                        Modifier
                            .graphicsLayer {
                                scaleX = 0.5f + 0.5f * lift.value
                                scaleY = 0.5f + 0.5f * lift.value
                                alpha = lift.value.coerceIn(0f, 1f)
                            }
                            .size(52.dp)
                            .softShadow(RoundedCornerShape(12.dp), 8.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (i == 3) colors.accent else colors.card),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(letter.toString(), style = MaterialTheme.typography.headlineSmall.copy(fontFamily = BodyFont))
                    }
                }
            }
            Art.HINT -> Box(
                Modifier.size(112.dp).softShadow(CircleShape, 18.dp).clip(CircleShape).background(colors.hero),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_lightbulb), contentDescription = null, tint = colors.accent, modifier = Modifier.size(56.dp))
            }
        }
    }
}
