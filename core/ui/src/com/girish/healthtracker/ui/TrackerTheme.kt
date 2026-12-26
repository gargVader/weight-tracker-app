package com.girish.healthtracker.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.girish.healthtracker.ui.generated.resources.Res
import com.girish.healthtracker.ui.generated.resources.bricolage_grotesque
import com.girish.healthtracker.ui.generated.resources.instrument_sans
import org.jetbrains.compose.resources.Font
import kotlin.math.roundToLong

object TrackerSpacing {
    val extraSmall = 4.dp
    val small = 8.dp
    val medium = 16.dp
    val large = 24.dp
    val extraLarge = 32.dp
}

object TrackerColors {
    val warmPaper = Color(0xFFF6F3EC)
    val input = Color(0xFFFAF8F3)
    val warmSand = Color(0xFFE2DCCD)
    val ink = Color(0xFF16201F)
    val muted = Color(0xFF5B6663)
    val teal = Color(0xFF0F6B5E)
    val softTeal = Color(0xFFD8EDE9)
    val onSoftTeal = Color(0xFF09433B)

    val darkPaper = Color(0xFF141615)
    val darkInput = Color(0xFF1B1E1D)
    val darkSand = Color(0xFF323836)
    val darkInk = Color(0xFFF2EFE8)
    val darkMuted = Color(0xFFA3ABA8)
    val darkTeal = Color(0xFF6BC4B4)
    val darkSoftTeal = Color(0xFF0F6B5E)
}

private val LightColors = lightColorScheme(
    primary = TrackerColors.teal,
    onPrimary = Color.White,
    primaryContainer = TrackerColors.softTeal,
    onPrimaryContainer = TrackerColors.onSoftTeal,
    secondary = Color(0xFF4D5C58),
    onSecondary = Color.White,
    secondaryContainer = TrackerColors.warmSand,
    onSecondaryContainer = TrackerColors.ink,
    background = TrackerColors.warmPaper,
    surface = TrackerColors.warmPaper,
    surfaceVariant = TrackerColors.input,
    onSurface = TrackerColors.ink,
    onSurfaceVariant = TrackerColors.muted,
    outline = TrackerColors.muted,
    outlineVariant = TrackerColors.warmSand,
    error = Color(0xFFB3261E),
)
private val DarkColors = darkColorScheme(
    primary = TrackerColors.darkTeal,
    onPrimary = Color(0xFF052B25),
    primaryContainer = TrackerColors.darkSoftTeal,
    onPrimaryContainer = Color(0xFFD8F4EE),
    secondary = Color(0xFFA5B5B0),
    onSecondary = Color(0xFF192623),
    secondaryContainer = Color(0xFF2C3331),
    onSecondaryContainer = Color(0xFFE6E3DC),
    background = TrackerColors.darkPaper,
    surface = TrackerColors.darkPaper,
    surfaceVariant = TrackerColors.darkInput,
    onSurface = TrackerColors.darkInk,
    onSurfaceVariant = TrackerColors.darkMuted,
    outline = Color(0xFF8C9491),
    outlineVariant = TrackerColors.darkSand,
    error = Color(0xFFF2B8B5),
)

@Composable
private fun trackerTypography(): Typography {
    val displayFont = FontFamily(
        Font(Res.font.bricolage_grotesque, FontWeight.Normal),
        Font(Res.font.bricolage_grotesque, FontWeight.Medium),
        Font(Res.font.bricolage_grotesque, FontWeight.SemiBold),
    )
    val uiFont = FontFamily(
        Font(Res.font.instrument_sans, FontWeight.Normal),
        Font(Res.font.instrument_sans, FontWeight.Medium),
        Font(Res.font.instrument_sans, FontWeight.SemiBold),
    )

    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 80.sp,
            lineHeight = 84.sp,
            letterSpacing = (-1.5).sp,
            fontFeatureSettings = "tnum",
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Medium,
            fontSize = 24.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.3).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 24.sp,
            lineHeight = 29.sp,
            letterSpacing = (-0.3).sp,
            fontFeatureSettings = "tnum",
        ),
        titleLarge = TextStyle(
            fontFamily = uiFont,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = uiFont,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp,
            lineHeight = 22.5.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = uiFont,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = uiFont,
            fontSize = 13.sp,
            lineHeight = 19.5.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = uiFont,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 24.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = uiFont,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.1.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = uiFont,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.2.sp,
        ),
    )
}

@Composable
fun TrackerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = trackerTypography(),
        content = content,
    )
}

enum class TrackerTextRole { Display, Headline, Title, Body, Label, Caption }

@Composable
fun TrackerText(
    text: String,
    role: TrackerTextRole = TrackerTextRole.Body,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurface,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    val style = when (role) {
        TrackerTextRole.Display -> MaterialTheme.typography.displayLarge
        TrackerTextRole.Headline -> MaterialTheme.typography.headlineLarge
        TrackerTextRole.Title -> MaterialTheme.typography.titleLarge
        TrackerTextRole.Body -> MaterialTheme.typography.bodyLarge
        TrackerTextRole.Label -> MaterialTheme.typography.labelMedium
        TrackerTextRole.Caption -> MaterialTheme.typography.labelSmall
    }
    Text(
        text = text,
        modifier = if (role == TrackerTextRole.Headline) modifier.semantics { heading() } else modifier,
        style = style,
        color = color,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

enum class TrackerButtonStyle { Primary, Secondary }

@Composable
fun TrackerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    style: TrackerButtonStyle = TrackerButtonStyle.Primary,
) {
    val shape = RoundedCornerShape(percent = 50)
    if (style == TrackerButtonStyle.Primary) {
        Button(
            onClick = onClick,
            modifier = modifier.defaultMinSize(minHeight = 48.dp),
            enabled = enabled,
            shape = shape,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            TrackerText(text, TrackerTextRole.Title, color = MaterialTheme.colorScheme.onPrimary)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = modifier.defaultMinSize(minHeight = 48.dp),
            enabled = enabled,
            shape = shape,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.onSurface),
        ) {
            TrackerText(text, TrackerTextRole.Title)
        }
    }
}

@Composable
fun TrackerPage(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        content()
    }
}

@Composable
fun TrackerDivider(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant))
}

@Composable
fun TrackerBottomNavigation(
    selectedDestination: String,
    onDestinationSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        TrackerDivider()
        Row(Modifier.fillMaxWidth().height(56.dp)) {
            listOf("Weigh", "History", "Settings").forEach { destination ->
                val selected = destination == selectedDestination
                Column(
                    Modifier.weight(1f)
                        .fillMaxSize()
                        .clickable(
                            role = Role.Tab,
                            onClickLabel = destination,
                            onClick = { onDestinationSelected(destination) },
                        )
                        .padding(vertical = TrackerSpacing.small),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(TrackerSpacing.extraSmall, Alignment.CenterVertically),
                ) {
                    TrackerNavigationIcon(destination, selected, Modifier.size(22.dp))
                    TrackerText(
                        destination,
                        TrackerTextRole.Caption,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackerNavigationIcon(destination: String, selected: Boolean, modifier: Modifier = Modifier) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier) {
        val stroke = 1.8.dp.toPx()
        val centerX = size.width / 2f
        val centerY = size.height / 2f
        when (destination) {
            "Weigh" -> {
                drawRoundRect(
                    tint,
                    topLeft = androidx.compose.ui.geometry.Offset(size.width * .19f, size.height * .12f),
                    size = androidx.compose.ui.geometry.Size(size.width * .62f, size.height * .76f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * .06f),
                    style = Stroke(stroke),
                )
                drawCircle(tint, radius = stroke * 1.3f, center = androidx.compose.ui.geometry.Offset(centerX, size.height * .32f))
            }
            "History" -> {
                drawArc(tint, 45f, 295f, false, androidx.compose.ui.geometry.Offset(size.width * .12f, size.height * .12f), androidx.compose.ui.geometry.Size(size.width * .76f, size.height * .76f), style = Stroke(stroke, cap = StrokeCap.Round))
                drawLine(tint, androidx.compose.ui.geometry.Offset(centerX, centerY), androidx.compose.ui.geometry.Offset(centerX, size.height * .29f), stroke, StrokeCap.Round)
                drawLine(tint, androidx.compose.ui.geometry.Offset(centerX, centerY), androidx.compose.ui.geometry.Offset(size.width * .67f, size.height * .61f), stroke, StrokeCap.Round)
            }
            else -> {
                drawCircle(tint, radius = size.minDimension * .25f, center = androidx.compose.ui.geometry.Offset(centerX, centerY), style = Stroke(stroke))
                drawCircle(tint, radius = size.minDimension * .1f, center = androidx.compose.ui.geometry.Offset(centerX, centerY))
                repeat(8) { index ->
                    val angle = index * (kotlin.math.PI / 4.0)
                    val inner = size.minDimension * .34f
                    val outer = size.minDimension * .46f
                    val x = kotlin.math.cos(angle).toFloat()
                    val y = kotlin.math.sin(angle).toFloat()
                    drawLine(tint, androidx.compose.ui.geometry.Offset(centerX + x * inner, centerY + y * inner), androidx.compose.ui.geometry.Offset(centerX + x * outer, centerY + y * outer), stroke, StrokeCap.Round)
                }
            }
        }
    }
}

@Composable
fun StatusCard(title: String, message: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TrackerSpacing.small),
    ) {
        TrackerText(title, TrackerTextRole.Title, modifier = Modifier.semantics { heading() })
        TrackerText(message, TrackerTextRole.Body, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun MetricCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(TrackerSpacing.extraSmall),
    ) {
        TrackerText(label, TrackerTextRole.Label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TrackerText(value, TrackerTextRole.Headline)
    }
}

fun decimal(value: Double, digits: Int = 1): String {
    require(value.isFinite())
    require(digits in 0..3)
    val factor = when (digits) { 0 -> 1L; 1 -> 10L; 2 -> 100L; else -> 1000L }
    val rounded = (value * factor).roundToLong()
    val sign = if (rounded < 0) "-" else ""
    val magnitude = kotlin.math.abs(rounded)
    return if (digits == 0) "$sign$magnitude" else {
        "$sign${magnitude / factor}.${(magnitude % factor).toString().padStart(digits, '0')}"
    }
}
