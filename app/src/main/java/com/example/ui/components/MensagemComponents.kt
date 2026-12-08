package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.media.MediaUtils
import com.example.ui.theme.CyanPrimary
import com.example.ui.theme.DeepBlack
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalMensagemColors
import com.example.ui.theme.LuminousCyan
import com.example.ui.theme.OnlineGreen
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun MensagemLogo(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    glowEnabled: Boolean = true
) {
    val primary = MaterialTheme.colorScheme.primary
    val glow = LocalMensagemColors.current.luminousGlow

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            if (glowEnabled) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glow.copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.5f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.5f, h * 0.5f)
                )
            }

            // Stylized speech bubble path
            val bubblePath = Path().apply {
                val left = w * 0.14f
                val top = h * 0.16f
                val right = w * 0.86f
                val bottom = h * 0.76f
                val radius = w * 0.22f
                moveTo(left + radius, top)
                lineTo(right - radius, top)
                quadraticTo(right, top, right, top + radius)
                lineTo(right, bottom - radius)
                quadraticTo(right, bottom, right - radius * 0.75f, bottom)
                lineTo(w * 0.78f, h * 0.87f)
                lineTo(w * 0.58f, bottom)
                lineTo(left + radius, bottom)
                quadraticTo(left, bottom, left, bottom - radius)
                lineTo(left, top + radius)
                quadraticTo(left, top, left + radius, top)
                close()
            }

            drawPath(
                path = bubblePath,
                brush = Brush.linearGradient(
                    colors = listOf(glow, primary, ElectricBlue),
                    start = Offset(0f, 0f),
                    end = Offset(w, h)
                ),
                style = Stroke(width = w * 0.085f, cap = StrokeCap.Round)
            )

            // Connection wave arcs inside bubble
            val wavePath = Path().apply {
                moveTo(w * 0.26f, h * 0.48f)
                cubicTo(
                    w * 0.38f, h * 0.34f,
                    w * 0.60f, h * 0.60f,
                    w * 0.74f, h * 0.43f
                )
            }
            drawPath(
                path = wavePath,
                color = glow,
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
            )

            drawCircle(
                color = glow,
                radius = w * 0.055f,
                center = Offset(w * 0.36f, h * 0.36f)
            )
            drawCircle(
                color = primary,
                radius = w * 0.045f,
                center = Offset(w * 0.64f, h * 0.56f)
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val extra = LocalMensagemColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(cornerRadius),
        color = extra.glassFill,
        border = BorderStroke(1.dp, extra.glassStroke),
        tonalElevation = 2.dp
    ) {
        Column(content = content)
    }
}

@Composable
fun UserAvatar(
    name: String,
    avatarBase64: String?,
    size: Dp = 48.dp,
    showOnline: Boolean = false,
    hasUnreadStatusRing: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(avatarBase64) { MediaUtils.decodeBase64ToBitmap(avatarBase64) }
    val primary = MaterialTheme.colorScheme.primary
    val glow = LocalMensagemColors.current.luminousGlow
    val initials = remember(name) {
        name.trim().split(" ").filter { it.isNotBlank() }
            .take(2)
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifBlank { "M" }
    }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        val innerModifier = if (hasUnreadStatusRing) {
            Modifier
                .fillMaxSize()
                .border(
                    width = 2.dp,
                    brush = Brush.linearGradient(listOf(glow, primary)),
                    shape = CircleShape
                )
                .padding(3.dp)
                .clip(CircleShape)
        } else {
            Modifier
                .fillMaxSize()
                .clip(CircleShape)
        }

        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "Foto de perfil de $name",
                modifier = innerModifier,
                contentScale = ContentScale.Crop
            )
        } else {
            Box(
                modifier = innerModifier.background(
                    Brush.linearGradient(
                        colors = listOf(primary.copy(alpha = 0.85f), ElectricBlue)
                    )
                ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.36f).sp
                )
            }
        }

        if (showOnline) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size((size.value * 0.27f).dp.coerceIn(10.dp, 16.dp))
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.background)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(OnlineGreen)
            )
        }
    }
}

@Composable
fun MensagemBackdrop(
    wallpaperId: String = "network_glow",
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val extra = LocalMensagemColors.current
    val bgColor = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary

    Box(modifier = modifier.fillMaxSize().background(bgColor)) {
        if (!extra.isLightMode) {
            if (wallpaperId == "network_glow") {
                Image(
                    painter = painterResource(id = R.drawable.img_mensagem_backdrop_1796767826982),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    alpha = 0.28f
                )
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    when (wallpaperId) {
                        "ocean" -> {
                            drawRect(
                                brush = Brush.verticalGradient(
                                    listOf(DeepBlack, Color(0xFF091C30), DeepBlack)
                                )
                            )
                        }
                        "grid" -> {
                            val step = 52.dp.toPx()
                            var x = 0f
                            while (x < size.width) {
                                drawLine(
                                    color = primary.copy(alpha = 0.05f),
                                    start = Offset(x, 0f),
                                    end = Offset(x, size.height),
                                    strokeWidth = 1f
                                )
                                x += step
                            }
                            var y = 0f
                            while (y < size.height) {
                                drawLine(
                                    color = primary.copy(alpha = 0.05f),
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1f
                                )
                                y += step
                            }
                        }
                        else -> {
                            drawRoundRect(
                                brush = Brush.radialGradient(
                                    listOf(primary.copy(alpha = 0.08f), Color.Transparent),
                                    center = Offset(size.width * 0.5f, size.height * 0.18f),
                                    radius = size.width * 0.7f
                                ),
                                cornerRadius = CornerRadius.Zero,
                                size = Size(size.width, size.height)
                            )
                        }
                    }
                }
            }
        }
        content()
    }
}

fun formatTimestampShort(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return ""
    val fmt = SimpleDateFormat("HH:mm", Locale("pt", "BR"))
    return fmt.format(date)
}

fun formatDateSeparator(ts: Timestamp?): String {
    val date = ts?.toDate() ?: return "Hoje"
    val cal = Calendar.getInstance().apply { time = date }
    val now = Calendar.getInstance()
    return when {
        cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) -> "Hoje"
        cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR) - 1 -> "Ontem"
        else -> SimpleDateFormat("dd 'de' MMMM", Locale("pt", "BR")).format(date)
    }
}

fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}
