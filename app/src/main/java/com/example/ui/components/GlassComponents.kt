package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.BackgroundType
import com.example.data.model.KeyShape
import com.example.data.model.ThemeEntity
import com.example.ui.theme.DarkBgBottom
import com.example.ui.theme.DarkBgMid
import com.example.ui.theme.DarkBgTop
import com.example.ui.theme.GlassBlue
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.GlassIndigo
import com.example.ui.theme.GlassViolet
import com.example.ui.theme.LightBgBottom
import com.example.ui.theme.LightBgMid
import com.example.ui.theme.LightBgTop

/** Atmospheric Liquid Glass full-screen canvas backdrop with soft floating refractive orbs. */
@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val bgBrush = if (isDark) {
        Brush.linearGradient(listOf(DarkBgTop, DarkBgMid, DarkBgBottom))
    } else {
        Brush.linearGradient(listOf(LightBgTop, LightBgMid, LightBgBottom))
    }
    val orb1 = if (isDark) GlassBlue.copy(alpha = 0.22f) else GlassCyan.copy(alpha = 0.26f)
    val orb2 = if (isDark) GlassViolet.copy(alpha = 0.18f) else GlassIndigo.copy(alpha = 0.14f)
    val orb3 = if (isDark) GlassCyan.copy(alpha = 0.14f) else GlassViolet.copy(alpha = 0.12f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orb1, Color.Transparent),
                        center = Offset(size.width * 0.18f, size.height * 0.12f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.18f, size.height * 0.12f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orb2, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.28f),
                        radius = size.width * 0.65f
                    ),
                    radius = size.width * 0.65f,
                    center = Offset(size.width * 0.88f, size.height * 0.28f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(orb3, Color.Transparent),
                        center = Offset(size.width * 0.45f, size.height * 0.90f),
                        radius = size.width * 0.80f
                    ),
                    radius = size.width * 0.80f,
                    center = Offset(size.width * 0.45f, size.height * 0.90f)
                )
            },
        content = content
    )
}

/** Frosted translucent glass card with crisp white refractive edge & subtle drop shadow. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val shape = RoundedCornerShape(cornerRadius)
    val fillBrush = if (isDark) {
        Brush.verticalGradient(
            listOf(Color(0xA6233252), Color(0x80151E33))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xE0FFFFFF), Color(0xB3F2F7FF))
        )
    }
    val borderBrush = if (isDark) {
        Brush.verticalGradient(listOf(Color(0x59FFFFFF), Color(0x1AFFFFFF)))
    } else {
        Brush.verticalGradient(listOf(Color(0xF2FFFFFF), Color(0x66FFFFFF)))
    }

    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isDark) 6.dp else 10.dp,
                shape = shape,
                ambientColor = Color(0x280A1F44),
                spotColor = Color(0x220A1F44)
            )
            .clip(shape)
            .background(fillBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .then(clickableModifier)
            .padding(contentPadding)
    ) {
        Column(content = content)
    }
}

@Composable
fun GlassTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = CircleShape,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("top_bar_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
        } else {
            Spacer(Modifier.width(8.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun TyporaLogoMark(size: Dp = 44.dp) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.typora_icon_fg)
    } else null
    AsyncImage(
        model = R.drawable.typora_icon_fg,
        contentDescription = stringResource(R.string.cd_typora_logo),
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.28f))
            .border(1.dp, Color.White.copy(alpha = 0.65f), RoundedCornerShape(size * 0.28f))
    )
}

@Composable
fun GlassSettingSwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    accentColor: Color = MaterialTheme.colorScheme.primary
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accentColor.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = accentColor,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accentColor
            )
        )
    }
}

/** Compact stylized miniature Liquid Glass keyboard preview rendered natively in Compose for Theme Cards. */
@Composable
fun MiniKeyboardSwatch(
    theme: ThemeEntity,
    modifier: Modifier = Modifier
) {
    val bgModifier = when (theme.bgType) {
        BackgroundType.SOLID -> Modifier.background(Color(theme.backgroundColorHex.toInt()))
        BackgroundType.GRADIENT -> Modifier.background(
            Brush.linearGradient(
                listOf(Color(theme.gradientStartHex.toInt()), Color(theme.gradientEndHex.toInt()))
            )
        )
        BackgroundType.TRANSPARENT -> Modifier.background(
            Brush.linearGradient(listOf(Color(0x80DCE8FA), Color(0x80C7D9F2)))
        )
        BackgroundType.IMAGE -> Modifier.background(
            Brush.linearGradient(
                listOf(Color(theme.gradientStartHex.toInt()), Color(theme.gradientEndHex.toInt()))
            )
        )
    }

    val drawableRes = when (theme.backgroundImageKey) {
        "drawable:img_liquid_glass_bg" -> R.drawable.img_liquid_glass_bg
        "drawable:img_ocean_glass_bg" -> R.drawable.img_ocean_glass_bg
        "drawable:img_sunset_glass_bg" -> R.drawable.img_sunset_glass_bg
        "drawable:img_purple_glass_bg" -> R.drawable.img_purple_glass_bg
        else -> null
    }

    val keyAlpha = (1f - theme.keyTransparency).coerceIn(0.18f, 0.96f)
    val keyFill = Color(theme.keyColorHex.toInt()).copy(alpha = keyAlpha)
    val specFill = Color(theme.specialKeyColorHex.toInt()).copy(alpha = keyAlpha)
    val accentFill = Color(theme.accentKeyColorHex.toInt()).copy(alpha = 0.92f)
    val borderCol = Color(theme.keyBorderColorHex.toInt()).copy(alpha = 0.45f + theme.borderGlow * 0.4f)
    val keyRadius = when (theme.shape) {
        KeyShape.PILL -> 10.dp
        KeyShape.SOFT_RECT -> 3.dp
        else -> (theme.keyCornerRadiusDp * 0.42f).coerceIn(3f, 8f).dp
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(bgModifier)
    ) {
        if (theme.bgType == BackgroundType.IMAGE && drawableRes != null) {
            val previewPainter = if (LocalInspectionMode.current) painterResource(drawableRes) else null
            AsyncImage(
                model = drawableRes,
                contentDescription = theme.name,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.Bottom)
        ) {
            val keyCounts = listOf(10, 9, 7)
            keyCounts.forEachIndexed { rIdx, count ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = if (rIdx == 1) 5.dp else 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    if (rIdx == 2) {
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(keyRadius))
                                .background(specFill)
                                .border(0.6.dp, borderCol, RoundedCornerShape(keyRadius))
                        )
                    }
                    repeat(count) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(keyRadius))
                                .background(keyFill)
                                .border(0.6.dp, borderCol, RoundedCornerShape(keyRadius))
                        )
                    }
                    if (rIdx == 2) {
                        Box(
                            modifier = Modifier
                                .weight(1.3f)
                                .height(16.dp)
                                .clip(RoundedCornerShape(keyRadius))
                                .background(specFill)
                                .border(0.6.dp, borderCol, RoundedCornerShape(keyRadius))
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(
                    Modifier
                        .weight(1.3f)
                        .height(16.dp)
                        .clip(RoundedCornerShape(keyRadius))
                        .background(specFill)
                        .border(0.6.dp, borderCol, RoundedCornerShape(keyRadius))
                )
                Box(
                    Modifier
                        .weight(4.5f)
                        .height(16.dp)
                        .clip(RoundedCornerShape(keyRadius))
                        .background(keyFill)
                        .border(0.6.dp, borderCol, RoundedCornerShape(keyRadius))
                )
                Box(
                    Modifier
                        .weight(1.6f)
                        .height(16.dp)
                        .clip(RoundedCornerShape(keyRadius))
                        .background(accentFill)
                        .border(0.6.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(keyRadius))
                )
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    active: Boolean,
    activeColor: Color = Color(0xFF30D158),
    inactiveColor: Color = Color(0xFFFF9F0A)
) {
    val color = if (active) activeColor else inactiveColor
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color
        )
    }
}
