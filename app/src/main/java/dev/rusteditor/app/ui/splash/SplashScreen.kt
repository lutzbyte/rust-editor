package dev.rusteditor.app.ui.splash

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.rusteditor.app.R
import dev.rusteditor.app.ui.theme.RustBackground
import dev.rusteditor.app.ui.theme.RustOrange
import dev.rusteditor.app.ui.theme.RustTextPrimary
import dev.rusteditor.app.ui.theme.RustTextSecondary
import kotlinx.coroutines.delay
import kotlin.math.abs

private const val SPLASH_DURATION_MS = 1800L
private val DotIdle = Color(0xFF4A4D58)

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val currentOnFinished by rememberUpdatedState(onFinished)
    LaunchedEffect(Unit) {
        delay(SPLASH_DURATION_MS)
        currentOnFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(RustBackground, Color(0xFF1A0F0A)))),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = "RustEditor logo",
                modifier = Modifier.size(220.dp)
            )
            Row {
                Text("Rust", style = MaterialTheme.typography.displayMedium, color = RustOrange)
                Text("Editor", style = MaterialTheme.typography.displayMedium, color = RustTextPrimary)
            }
            Text(
                text = "Personal Rust Development\nEnvironment",
                style = MaterialTheme.typography.bodyLarge,
                color = RustTextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        LoadingDots(modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp))
    }
}

/** Tiga titik; titik aktif berpindah kiri ke kanan secara berulang, menyala dan sedikit membesar. */
@Composable
private fun LoadingDots(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "splash-dots")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 1200, easing = LinearEasing)),
        label = "dots-phase"
    )
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { index ->
            val raw = abs(phase - index)
            val distance = minOf(raw, 3f - raw)
            val intensity = (1f - distance).coerceIn(0f, 1f)
            Box(modifier = Modifier.size(14.dp), contentAlignment = Alignment.Center) {
                Box(
                    modifier = Modifier
                        .size((8f + 4f * intensity).dp)
                        .background(lerp(DotIdle, RustOrange, intensity), CircleShape)
                )
            }
        }
    }
}