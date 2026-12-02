package com.miandra.tradersdiary

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private val DeepSlate = Color(0xFF111316)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(17, 19, 22)
        window.navigationBarColor = android.graphics.Color.rgb(17, 19, 22)

        setContent {
            MaterialTheme {
                var splashVisible by remember { mutableStateOf(true) }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = DeepSlate
                ) {
                    if (splashVisible) {
                        BrandSplash(onFinished = { splashVisible = false })
                    } else {
                        HomePlaceholder()
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandSplash(onFinished: () -> Unit) {
    val shineProgress = remember { Animatable(-0.9f) }

    LaunchedEffect(Unit) {
        // 450 ms pause + 1,450 ms gleam + 2,100 ms hold = 4 seconds.
        delay(450)
        shineProgress.animateTo(
            targetValue = 1.9f,
            animationSpec = tween(
                durationMillis = 1_450,
                easing = FastOutSlowInEasing
            )
        )
        delay(2_100)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlate),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.traders_diary_logo),
            contentDescription = "Logo Trader's Diary",
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .aspectRatio(1f)
                .clipToBounds()
                .drawWithContent {
                    drawContent()

                    val centerX = ((shineProgress.value + 1f) / 2f) * size.width
                    val gleam = Brush.linearGradient(
                        colorStops = arrayOf(
                            0f to Color.Transparent,
                            0.5f to Color.White.copy(alpha = 0.27f),
                            1f to Color.Transparent
                        ),
                        start = Offset(centerX - size.width * 0.22f, 0f),
                        end = Offset(centerX + size.width * 0.22f, size.height)
                    )
                    drawRect(
                        brush = gleam,
                        blendMode = BlendMode.Screen
                    )
                },
            contentScale = ContentScale.Fit
        )
    }
}

@Composable
private fun HomePlaceholder() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DeepSlate),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "TRADER'S DIARY",
            color = Color(0xFFE7E9ED),
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 2.sp
        )
    }
}
