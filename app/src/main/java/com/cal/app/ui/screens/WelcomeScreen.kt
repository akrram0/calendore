package com.cal.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cal.app.ui.theme.CalRadius
import com.cal.app.ui.theme.CalSpacing
import com.cal.app.ui.theme.CalType
import com.cal.app.ui.theme.LocalCalColors
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun WelcomeScreen(
    onConnectGoogle: () -> Unit,
    onImportCalendars: () -> Unit,
    onContinueOffline: () -> Unit
) {
    val colors = LocalCalColors.current
    val today = LocalDate.now()
    val dayName = today.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase()
    val monthName = today.month.getDisplayName(TextStyle.FULL, Locale.ENGLISH)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = CalSpacing.lg, vertical = CalSpacing.md),
        horizontalAlignment = Alignment.Start
    ) {
        // Hero illustration area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                // Lime cloud circles
                drawCircle(
                    color = colors.accentLime,
                    radius = w * 0.22f,
                    center = Offset(w * 0.50f, h * 0.30f)
                )
                drawCircle(
                    color = colors.accentLime,
                    radius = w * 0.21f,
                    center = Offset(w * 0.65f, h * 0.45f)
                )
                drawCircle(
                    color = colors.accentLime,
                    radius = w * 0.21f,
                    center = Offset(w * 0.36f, h * 0.50f)
                )
                // Coral pill top-left
                drawRoundRect(
                    color = Color(0xFFF8B49B),
                    topLeft = Offset(-w * 0.04f, h * 0.16f),
                    size = Size(w * 0.36f, 64.dp.toPx()),
                    cornerRadius = CornerRadius(32.dp.toPx())
                )
                // Sky blue arch bottom-right
                drawRoundRect(
                    color = Color(0xFFD1E5FE),
                    topLeft = Offset(w * 0.62f, h * 0.56f),
                    size = Size(w * 0.32f, h * 0.40f),
                    cornerRadius = CornerRadius(48.dp.toPx())
                )
            }

            // Tilted indigo date card
            Surface(
                modifier = Modifier
                    .offset(y = (-24).dp)
                    .size(width = 164.dp, height = 172.dp)
                    .rotate(-8f),
                shape = RoundedCornerShape(36.dp),
                color = colors.primary,
                shadowElevation = 10.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = dayName,
                        style = CalType.caption,
                        color = colors.onPrimary.copy(alpha = 0.85f)
                    )
                    Text(
                        text = today.dayOfMonth.toString(),
                        fontSize = 62.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.onPrimary
                    )
                    Text(
                        text = monthName,
                        style = CalType.bodyBold,
                        color = colors.onPrimary.copy(alpha = 0.9f)
                    )
                }
            }

            // Floating mini event preview card
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(bottom = 28.dp, start = 4.dp, end = 48.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(CalRadius.lg),
                color = colors.surface,
                shadowElevation = 12.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = CalSpacing.md, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(colors.primary)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sprint review",
                            style = CalType.bodyBold,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "14:30 – 16:00 · Work",
                            style = CalType.caption,
                            color = colors.textSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(CalRadius.full),
                        color = colors.accentLime
                    ) {
                        Text(
                            text = "in 1h 40m",
                            style = CalType.micro,
                            color = colors.onAccentLime,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(CalSpacing.md))

        Text(
            text = "Your days,\nbeautifully\nplanned.",
            fontSize = 36.sp,
            lineHeight = 40.sp,
            fontWeight = FontWeight.Bold,
            color = colors.textPrimary
        )

        Spacer(modifier = Modifier.height(CalSpacing.md))

        Text(
            text = "One calm place for Google Calendar events, reminders and the people you plan with. Month, day and agenda views that feel effortless.",
            style = CalType.bodyMedium,
            color = colors.textSecondary
        )

        // Guaranteed minimum 24.dp clearance above CTA so subtitle never clips
        Spacer(
            modifier = Modifier
                .heightIn(min = CalSpacing.lg)
                .weight(1f, fill = false)
        )

        Button(
            onClick = onConnectGoogle,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(CalRadius.full),
            colors = ButtonDefaults.buttonColors(
                containerColor = colors.primary,
                contentColor = colors.onPrimary
            )
        ) {
            Text(text = "Connect Google Calendar", style = CalType.bodyBold)
            Spacer(modifier = Modifier.width(CalSpacing.sm))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.height(CalSpacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            TextButton(onClick = onImportCalendars) {
                Text(
                    text = "Import existing calendars",
                    style = CalType.bodyBold,
                    color = colors.primary
                )
            }
            TextButton(onClick = onContinueOffline) {
                Text(
                    text = "Offline preview",
                    style = CalType.caption,
                    color = colors.textSecondary
                )
            }
        }
    }
}
