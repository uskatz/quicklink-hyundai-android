package com.quicklink.hyundai.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.quicklink.hyundai.R
import com.quicklink.hyundai.model.BoxColorPalette
import com.quicklink.hyundai.model.BoxFontStyle
import com.quicklink.hyundai.ui.theme.parseHexColor

val HelloScriptFont = FontFamily(
    Font(R.font.pacifico_regular, weight = FontWeight.Normal)
)

@OptIn(ExperimentalTextApi::class)
val BalloonDisplayFont = FontFamily(
    Font(
        resId = R.font.fredoka_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700)
        )
    ),
    Font(
        resId = R.font.fredoka_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600)
        )
    )
)

fun fontFamilyFor(style: BoxFontStyle): FontFamily = when (style) {
    BoxFontStyle.HELLO_SCRIPT -> HelloScriptFont
    BoxFontStyle.BALLOON_3D -> BalloonDisplayFont
    BoxFontStyle.CLEAN -> FontFamily.SansSerif
}

/**
 * Renders inflated, glossy 3D glassy-balloon lettering inspired by Apple's iconic "hello" welcome
 * typography and liquid-glass 3D balloon graphics.
 */
@Composable
fun GlassyBalloonText(
    text: String,
    fontStyle: BoxFontStyle,
    fontSize: TextUnit,
    primaryColor: Color,
    highlightColor: Color,
    deepColor: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 1
) {
    val family = fontFamilyFor(fontStyle)
    val weight = if (fontStyle == BoxFontStyle.HELLO_SCRIPT) FontWeight.Normal else FontWeight.Bold

    if (fontStyle == BoxFontStyle.CLEAN) {
        Text(
            text = text,
            fontFamily = family,
            fontWeight = FontWeight.Bold,
            fontSize = fontSize,
            color = deepColor,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = modifier
        )
        return
    }

    val baseStyle = TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = fontSize,
        lineHeight = fontSize * 1.18f
    )

    Box(modifier = modifier) {
        // Layer 1: Soft 3D inflated outer rim + floating drop shadow
        Text(
            text = text,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = baseStyle.copy(
                color = deepColor.copy(alpha = 0.28f),
                drawStyle = Stroke(width = 6f, join = StrokeJoin.Round),
                shadow = Shadow(
                    color = primaryColor.copy(alpha = 0.28f),
                    offset = Offset(2f, 5f),
                    blurRadius = 10f
                )
            ),
            modifier = Modifier.offset(y = 1.2.dp)
        )

        // Layer 2: Rich glossy balloon gradient body
        Text(
            text = text,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = baseStyle.copy(
                brush = Brush.verticalGradient(
                    0.0f to highlightColor,
                    0.35f to primaryColor,
                    0.85f to deepColor,
                    1.0f to primaryColor
                )
            )
        )

        // Layer 3: Upper glassy specular highlight reflection
        Text(
            text = text,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = baseStyle.copy(
                brush = Brush.verticalGradient(
                    0.0f to Color.White.copy(alpha = 0.65f),
                    0.42f to Color.White.copy(alpha = 0.08f),
                    0.55f to Color.Transparent
                )
            ),
            modifier = Modifier.offset(x = (-0.5).dp, y = (-0.7).dp)
        )
    }
}

/**
 * Translucent liquid-glass rounded card with soft colored ambient shadow, inner specular top rim,
 * and subtle glass sheen across the upper edge.
 */
@Composable
fun GlassyBalloonCard(
    palette: BoxColorPalette,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 28.dp,
    isSelected: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val primary = parseHexColor(palette.primaryHex)
    val surfaceTop = parseHexColor(palette.surfaceTopHex)
    val surfaceBottom = parseHexColor(palette.surfaceBottomHex)
    val borderCol = parseHexColor(palette.borderHex)
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .shadow(
                elevation = if (isSelected) 12.dp else 6.dp,
                shape = shape,
                ambientColor = primary.copy(alpha = 0.22f),
                spotColor = primary.copy(alpha = 0.24f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(surfaceTop, Color.White.copy(alpha = 0.94f), surfaceBottom),
                    start = Offset(0f, 0f),
                    end = Offset(600f, 900f)
                )
            )
            .drawBehind {
                // Soft curved upper glass specular reflection
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.72f),
                        1.0f to Color.White.copy(alpha = 0.0f)
                    ),
                    topLeft = Offset(size.width * 0.04f, size.height * 0.02f),
                    size = Size(size.width * 0.92f, size.height * 0.36f),
                    cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
                )
            }
            .border(
                width = if (isSelected) 2.2.dp else 1.3.dp,
                brush = Brush.linearGradient(
                    colors = if (isSelected) {
                        listOf(primary, primary.copy(alpha = 0.7f))
                    } else {
                        listOf(Color.White.copy(alpha = 0.95f), borderCol.copy(alpha = 0.75f))
                    }
                ),
                shape = shape
            ),
        content = content
    )
}

/**
 * Plump, glossy 3D pillow button for comfortable 1-tap start/action inside dashboard boxes.
 */
@Composable
fun GlossyBalloonButton(
    text: String,
    icon: ImageVector?,
    palette: BoxColorPalette,
    enabled: Boolean,
    isLoading: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 46.dp
) {
    val primary = parseHexColor(palette.primaryHex)
    val highlight = parseHexColor(palette.highlightHex)
    val deep = parseHexColor(palette.deepHex)
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = modifier
            .height(height)
            .shadow(
                elevation = if (enabled) 7.dp else 1.dp,
                shape = shape,
                ambientColor = primary.copy(alpha = 0.45f),
                spotColor = primary.copy(alpha = 0.5f)
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    0.0f to highlight.copy(alpha = if (enabled) 1f else 0.5f),
                    0.28f to primary.copy(alpha = if (enabled) 1f else 0.55f),
                    1.0f to deep.copy(alpha = if (enabled) 1f else 0.6f)
                )
            )
            .drawBehind {
                // Glossy top balloon highlight streak
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.42f),
                        1.0f to Color.Transparent
                    ),
                    topLeft = Offset(size.width * 0.08f, size.height * 0.07f),
                    size = Size(size.width * 0.84f, size.height * 0.42f),
                    cornerRadius = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                )
            }
            .border(1.dp, Color.White.copy(alpha = 0.45f), shape)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.4.dp,
                    color = Color.White
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Working...",
                    color = Color.White,
                    fontFamily = BalloonDisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            } else {
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = text,
                    color = Color.White,
                    fontFamily = BalloonDisplayFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
