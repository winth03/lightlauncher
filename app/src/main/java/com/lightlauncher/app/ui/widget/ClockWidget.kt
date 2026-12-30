package com.lightlauncher.app.ui.widget

import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lightlauncher.app.data.ClockStyle
import com.lightlauncher.app.ui.theme.CardSurface
import com.lightlauncher.app.ui.theme.TabularNums
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val ClockContent = Color.White

@Composable
fun ClockWidget(
    style: ClockStyle,
    modifier: Modifier = Modifier
) {
    var calendar by remember { mutableStateOf(Calendar.getInstance()) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            calendar = Calendar.getInstance()
        }
    }

    Box(modifier = modifier) {
        when (style) {
            ClockStyle.DIGITAL -> DigitalClock(calendar)
            ClockStyle.ANALOG -> AnalogClock(calendar)
        }
    }
}

@Composable
private fun DigitalClock(cal: Calendar) {
    val hour = cal.get(Calendar.HOUR_OF_DAY)
    val minute = cal.get(Calendar.MINUTE)
    val locale = currentLocale()
    val dayKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    val dateText = remember(locale, dayKey) { formatFullDate(cal, locale) }
    val baseTextStyle = LocalTextStyle.current
    val textMeasurer = rememberTextMeasurer()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minSide = min(maxWidth.value, maxHeight.value)
        val timeSize = min(maxWidth.value * 0.27f, maxHeight.value * 0.45f)
            .coerceIn(26f, 112f).sp
        val padH = (maxWidth.value * 0.055f).coerceIn(10f, 22f).dp
        val maxDateSize = min(minSide * 0.19f, maxWidth.value * 0.065f)
            .coerceIn(14f, 28f)
        val maxPillWidthPx = with(density) { (maxWidth - padH * 2).roundToPx() }
        val dateSize = remember(dateText, maxPillWidthPx, maxDateSize, baseTextStyle) {
            var candidate = maxDateSize
            while (candidate > 12f) {
                val measured = textMeasurer.measure(
                    text = dateText,
                    style = baseTextStyle.copy(
                        fontSize = candidate.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 0.1.sp,
                        fontFeatureSettings = TabularNums
                    ),
                    maxLines = 1,
                    softWrap = false
                )
                val pillPaddingPx = with(density) {
                    (candidate * 0.50f * 2f).dp.roundToPx()
                }
                if (measured.size.width + pillPaddingPx <= maxPillWidthPx) break
                candidate -= 0.5f
            }
            candidate.coerceAtLeast(12f).sp
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = padH),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "%02d:%02d".format(hour, minute),
                color = ClockContent,
                fontSize = timeSize,
                fontWeight = FontWeight.Light,
                letterSpacing = (timeSize.value * -0.03f).sp,
                textAlign = TextAlign.Center,
                style = LocalTextStyle.current.copy(
                    fontFeatureSettings = TabularNums,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.45f),
                        offset = Offset(0f, 2f),
                        blurRadius = 16f
                    )
                ),
                maxLines = 1,
                softWrap = false
            )
            Box(
                modifier = Modifier
                    .padding(top = (minSide * 0.02f).coerceAtLeast(2f).dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.26f))
                    .padding(
                        horizontal = (dateSize.value * 0.50f).dp,
                        vertical = (dateSize.value * 0.20f).dp
                    )
            ) {
                Text(
                    text = dateText,
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = dateSize,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.1.sp,
                    textAlign = TextAlign.Center,
                    style = LocalTextStyle.current.copy(fontFeatureSettings = TabularNums),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AnalogClock(cal: Calendar) {
    val hour = cal.get(Calendar.HOUR).toFloat()
    val minute = cal.get(Calendar.MINUTE).toFloat()
    val second = cal.get(Calendar.SECOND).toFloat()
    val locale = currentLocale()
    val dayKey = cal.get(Calendar.YEAR) * 1000 + cal.get(Calendar.DAY_OF_YEAR)
    val dateText = remember(locale, dayKey) { formatShortDate(cal, locale) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val minSide = min(maxWidth.value, maxHeight.value)

        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            val radius = size.minDimension / 2f * 0.80f
            val ringColor = Color.White.copy(alpha = 0.16f)

            drawCircle(
                color = ringColor,
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(1.dp.toPx())
            )

            for (i in 0 until 60) {
                val angle = (Math.PI * 2 / 60 * i - Math.PI / 2).toFloat()
                val isHour = i % 5 == 0
                val isQuarter = i % 15 == 0
                val inner = when {
                    isQuarter -> 0.80f
                    isHour -> 0.85f
                    else -> 0.90f
                }
                drawLine(
                    color = when {
                        isQuarter -> Color.White.copy(alpha = 0.9f)
                        isHour -> Color.White.copy(alpha = 0.45f)
                        else -> Color.White.copy(alpha = 0.18f)
                    },
                    start = Offset(cx + cos(angle) * radius * inner, cy + sin(angle) * radius * inner),
                    end = Offset(cx + cos(angle) * radius * 0.96f, cy + sin(angle) * radius * 0.96f),
                    strokeWidth = if (isQuarter) 1.5.dp.toPx() else 0.8.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            val hAngle = ((hour / 12f + minute / 720f) * 2 * Math.PI - Math.PI / 2).toFloat()
            drawLine(
                color = Color.White,
                start = Offset(cx - cos(hAngle) * radius * 0.14f, cy - sin(hAngle) * radius * 0.14f),
                end = Offset(cx + cos(hAngle) * radius * 0.50f, cy + sin(hAngle) * radius * 0.50f),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round
            )

            val mAngle = ((minute / 60f) * 2 * Math.PI - Math.PI / 2).toFloat()
            drawLine(
                color = Color.White.copy(alpha = 0.82f),
                start = Offset(cx - cos(mAngle) * radius * 0.14f, cy - sin(mAngle) * radius * 0.14f),
                end = Offset(cx + cos(mAngle) * radius * 0.74f, cy + sin(mAngle) * radius * 0.74f),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            val sAngle = ((second / 60f) * 2 * Math.PI - Math.PI / 2).toFloat()
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(cx - cos(sAngle) * radius * 0.22f, cy - sin(sAngle) * radius * 0.22f),
                end = Offset(cx + cos(sAngle) * radius * 0.88f, cy + sin(sAngle) * radius * 0.88f),
                strokeWidth = 0.8.dp.toPx(),
                cap = StrokeCap.Round
            )

            drawCircle(color = CardSurface, radius = 4.dp.toPx(), center = Offset(cx, cy))
            drawCircle(
                color = Color.White,
                radius = 2.5.dp.toPx(),
                center = Offset(cx, cy),
                style = Stroke(1.dp.toPx())
            )
        }

        val dateSize = (minSide * 0.15f).coerceIn(12f, 24f).sp
        val offsetY = (minSide * 0.24f).dp
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = offsetY)
                .clip(RoundedCornerShape(50))
                .background(Color.Black.copy(alpha = 0.26f))
                .padding(horizontal = 12.dp, vertical = 5.dp)
        ) {
            Text(
                text = dateText,
                color = Color.White.copy(alpha = 0.86f),
                fontSize = dateSize,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.6.sp,
                style = LocalTextStyle.current.copy(
                    fontFeatureSettings = TabularNums,
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.5f),
                        offset = Offset(0f, 1f),
                        blurRadius = 8f
                    )
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun currentLocale(): Locale {
    val configuration = LocalConfiguration.current
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        configuration.locales[0]
    } else {
        @Suppress("DEPRECATION")
        configuration.locale
    }
}

/** e.g. "Monday, 15 June 2009", with names in the system language. */
private fun formatFullDate(cal: Calendar, locale: Locale): String {
    val formatter = SimpleDateFormat("EEEE, d MMMM yyyy", locale)
    formatter.timeZone = cal.timeZone
    return formatter.format(cal.time)
}

private fun formatShortDate(cal: Calendar, locale: Locale): String {
    val formatter = SimpleDateFormat("EEE d", locale)
    formatter.timeZone = cal.timeZone
    return formatter.format(cal.time)
}
