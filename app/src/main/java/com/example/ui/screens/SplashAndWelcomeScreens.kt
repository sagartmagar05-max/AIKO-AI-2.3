package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SettingsPower
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.service.OrbPhase
import com.example.ui.components.AikoCosmicBackground
import com.example.ui.components.AikoSubScreenTopBar
import com.example.ui.components.AnimatedAikoOrb
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

/**
 * Screen 1: Splash Screen
 */
@Composable
fun SplashScreen(
    onFinished: () -> Unit
) {
    val fade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        fade.animateTo(1f, animationSpec = tween(550, easing = FastOutSlowInEasing))
        delay(950L)
        onFinished()
    }

    AikoCosmicBackground(
        modifier = Modifier.fillMaxSize(),
        showCityHorizon = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp)
                .alpha(fade.value),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = Color(0xFFFACC15),
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            AnimatedAikoOrb(
                orbPhase = OrbPhase.IDLE_LISTENING,
                micLevel = 0.35f,
                size = 210.dp,
                showAvatar = true
            )
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "AIKO AI",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 42.sp,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 2.sp
                ),
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(id = R.string.tagline_subtitle),
                style = MaterialTheme.typography.titleMedium,
                color = TextSecondary
            )
        }
    }
}

/**
 * Screen 2: Loading Screen (warm-up offline database, RAM mode & TTS check)
 */
@Composable
fun LoadingScreen(
    ramLabel: String,
    onLoaded: () -> Unit
) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(1100, easing = FastOutSlowInEasing))
        onLoaded()
    }

    AikoCosmicBackground(
        modifier = Modifier.fillMaxSize(),
        showCityHorizon = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                AnimatedAikoOrb(
                    orbPhase = OrbPhase.THINKING,
                    micLevel = 0.5f,
                    size = 180.dp,
                    showAvatar = false
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = "AIKO AI",
                    style = MaterialTheme.typography.displayLarge.copy(fontStyle = FontStyle.Italic),
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Initializing offline brain • $ramLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(28.dp))
                CircularProgressIndicator(
                    progress = { progress.value },
                    color = ElectricBlue,
                    trackColor = GlassSurface,
                    strokeWidth = 4.dp,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Loading... ${(progress.value * 100).toInt()}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricBlue
                )
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = GlassSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.padding(bottom = 12.dp)
            ) {
                Text(
                    text = "Smart  •  Fast  •  Offline",
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
                )
            }
        }
    }
}

/**
 * Screen 3: AIKO AI Logo Showcase Screen (Transparent logo, launcher icon & splash emblem)
 */
@Composable
fun AikoLogoScreen(
    onBack: () -> Unit
) {
    AikoCosmicBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            AikoSubScreenTopBar(title = "AIKO AI Brand & Logo", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Original AIKO AI Orb Emblem",
                        style = MaterialTheme.typography.titleMedium,
                        color = ElectricBlue
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(DeepBlack)
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_aiko_logo_transparent),
                                contentDescription = stringResource(id = R.string.cd_aiko_logo),
                                modifier = Modifier.size(128.dp)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "AIKO AI",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontStyle = FontStyle.Italic,
                                    letterSpacing = 2.sp
                                ),
                                color = TextPrimary
                            )
                            Text(
                                text = "Transparent Vector Version (res/drawable/ic_aiko_logo_transparent.xml)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    GlassCard(modifier = Modifier.weight(1f)) {
                        Text("Launcher Icon", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .border(1.dp, GlassBorder, RoundedCornerShape(22.dp))
                                .align(Alignment.CenterHorizontally),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_aiko_launcher_fg_1796976499994),
                                contentDescription = "Adaptive launcher icon preview",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Adaptive + Round PNGs",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }

                    GlassCard(modifier = Modifier.weight(1f)) {
                        Text("Assistant Avatar", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                        Spacer(modifier = Modifier.height(10.dp))
                        Image(
                            painter = painterResource(id = R.drawable.img_aiko_avatar_1796976501379),
                            contentDescription = stringResource(id = R.string.cd_aiko_avatar),
                            modifier = Modifier
                                .size(84.dp)
                                .clip(CircleShape)
                                .border(2.dp, ElectricBlue, CircleShape)
                                .align(Alignment.CenterHorizontally)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Splash & Orb Core",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Screen 4: Welcome Screen (matches reference mockup)
 */
@Composable
fun WelcomeScreen(
    onGetStarted: () -> Unit
) {
    val features = listOf(
        Triple(Icons.Filled.Mic, "Voice Assistant (Offline)", "Hands-free local speech recognition & fast responses"),
        Triple(Icons.Filled.RecordVoiceOver, "Natural Female Voice", "Nepali, English, Hindi & multilingual warm TTS"),
        Triple(Icons.Filled.Language, "नेपाली भाषा सहित सबै भाषा", "13+ languages with automatic script & speech detection"),
        Triple(Icons.Filled.SettingsPower, "Always Active (Background)", "Foreground mic service works across apps & screen off"),
        Triple(Icons.Filled.PhoneAndroid, "Phone Control (Alarms, Apps)", "Voice calculator, notes, Wi-Fi, camera & confirmed calls"),
        Triple(Icons.Filled.Build, "Android 7 - 16 Support", "Adaptive RAM optimizer from Lite (0.5GB) to Pro (20GB)")
    )

    AikoCosmicBackground(
        modifier = Modifier.fillMaxSize(),
        showCityHorizon = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = Color(0xFFFACC15),
                modifier = Modifier.size(26.dp)
            )
            Text(
                text = "AIKO AI",
                style = MaterialTheme.typography.displayLarge.copy(fontStyle = FontStyle.Italic),
                color = TextPrimary
            )
            Text(
                text = "Offline Siri Like AI",
                style = MaterialTheme.typography.titleMedium,
                color = ElectricBlue
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier.widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                features.forEachIndexed { index, (icon, title, desc) ->
                    val accent = when (index % 3) {
                        0 -> NeonPurple
                        1 -> ElectricBlue
                        else -> ActiveEmerald
                    }
                    WelcomeFeatureRow(icon = icon, title = title, subtitle = desc, accent = accent)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            NeonGradientButton(
                text = "One Time ON  •  Until You Turn OFF",
                onClick = onGetStarted,
                testTag = "welcome_continue_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                colors = listOf(NeonViolet, NeonPurple, NeonMagenta)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Smart AI, Smarter You",
                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                color = NeonMagenta
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun WelcomeFeatureRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = GlassSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}
