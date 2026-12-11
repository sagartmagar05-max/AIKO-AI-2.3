package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.CosmicMidnight
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AikoCosmicBackground(
    modifier: Modifier = Modifier,
    showCityHorizon: Boolean = false,
    content: @Composable () -> Unit
) {
    val visual = com.example.ui.theme.LocalAikoVisualConfig.current
    val gradientColors = if (visual.isDark) {
        listOf(DeepBlack, CosmicMidnight, Color(0xFF130B2E), DeepBlack)
    } else {
        listOf(Color(0xFFF4F6FC), Color(0xFFEAEEF9), Color(0xFFE4E9F8), Color(0xFFF6F7FC))
    }
    Box(
        modifier = modifier.background(Brush.verticalGradient(gradientColors))
    ) {
        if (showCityHorizon) {
            Image(
                painter = painterResource(id = R.drawable.img_aiko_splash_bg_1796976501632),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = if (visual.isDark) 0.42f else 0.14f,
                modifier = Modifier.matchParentSize()
            )
        }
        content()
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color = com.example.ui.theme.LocalAikoVisualConfig.current.cardBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    val visual = com.example.ui.theme.LocalAikoVisualConfig.current
    val shape = RoundedCornerShape(20.dp)
    val baseMod = modifier
        .clip(shape)
        .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    Surface(
        modifier = baseMod,
        shape = shape,
        color = visual.cardBackground,
        border = BorderStroke(if (visual.highContrast) 1.5.dp else 1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun NeonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "",
    icon: ImageVector? = null,
    colors: List<Color> = listOf(NeonViolet, NeonPurple, NeonMagenta)
) {
    val mod = modifier
        .minimumInteractiveComponentSize()
        .height(54.dp)
        .clip(RoundedCornerShape(28.dp))
        .background(Brush.horizontalGradient(colors))
        .clickable(onClick = onClick)
        .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)

    Box(
        modifier = mod,
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun AikoSubScreenTopBar(
    title: String,
    onBack: () -> Unit,
    trailingAction: @Composable (() -> Unit)? = null
) {
    val visual = com.example.ui.theme.LocalAikoVisualConfig.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("top_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(id = R.string.cd_back),
                tint = visual.titleColor
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = visual.titleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingAction != null) {
            trailingAction()
        }
    }
}

@Composable
fun VisibleMicStatusPill(
    isActive: Boolean,
    isPaused: Boolean,
    isListening: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = when {
        !isActive -> TextMuted
        isPaused -> Color(0xFFF59E0B)
        isListening -> ActiveEmerald
        else -> ElectricBlue
    }
    val label = when {
        !isActive -> "AI Offline • Tap to Turn ON"
        isPaused -> "AI Paused • Tap to Resume"
        isListening -> "AI Active ∞ • Mic Listening"
        else -> "AI Active ∞ • Wake Word Ready"
    }

    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("mic_status_pill"),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xCC121426),
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary
            )
            if (isListening && isActive && !isPaused) {
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Filled.Mic,
                    contentDescription = "Microphone active",
                    tint = ActiveEmerald,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
fun AikoBottomNavBar(
    currentRoute: String,
    isAiActive: Boolean,
    onNavigate: (String) -> Unit,
    onOrbClick: () -> Unit
) {
    Surface(
        color = Color(0xEB0B091B),
        border = BorderStroke(1.dp, GlassBorder.copy(alpha = 0.4f)),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BottomNavItem(
                label = "Home",
                icon = Icons.Filled.Home,
                selected = currentRoute == "home",
                tag = "nav_home",
                onClick = { onNavigate("home") }
            )
            BottomNavItem(
                label = "Chat",
                icon = Icons.AutoMirrored.Filled.Chat,
                selected = currentRoute == "chat",
                tag = "nav_chat",
                onClick = { onNavigate("chat") }
            )

            // Center floating glowing orb shortcut (matches reference mockup)
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            if (isAiActive) listOf(ElectricBlue, NeonPurple, NeonViolet)
                            else listOf(Color(0xFF4C3D7A), Color(0xFF1F1A3D))
                        )
                    )
                    .border(
                        width = 2.dp,
                        brush = Brush.linearGradient(listOf(ElectricBlue, NeonMagenta)),
                        shape = CircleShape
                    )
                    .clickable(onClick = onOrbClick)
                    .testTag("nav_center_orb"),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_aiko_logo_transparent),
                    contentDescription = "Voice Assistant",
                    modifier = Modifier.size(34.dp)
                )
            }

            BottomNavItem(
                label = "History",
                icon = Icons.Filled.History,
                selected = currentRoute == "history",
                tag = "nav_history",
                onClick = { onNavigate("history") }
            )
            BottomNavItem(
                label = "Settings",
                icon = Icons.Filled.Settings,
                selected = currentRoute == "settings",
                tag = "nav_settings",
                onClick = { onNavigate("settings") }
            )
        }
    }
}

@Composable
private fun BottomNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val tint = if (selected) ElectricBlue else TextSecondary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
            .testTag(tag)
    ) {
        Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            maxLines = 1
        )
    }
}
