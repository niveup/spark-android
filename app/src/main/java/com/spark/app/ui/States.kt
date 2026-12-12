package com.spark.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spark.app.ui.theme.SparkPalette
import com.spark.app.ui.theme.SparkShapes
import com.spark.app.ui.theme.SparkSpacing
import com.spark.app.ui.theme.SparkType
import com.spark.app.ui.theme.sparkPress

// Reusable loading / error / empty / offline states (Phase 4+).

@Composable
fun LoadingState(text: String = "Loading…", modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        CircularProgressIndicator(
            color = SparkPalette.Amber,
            trackColor = SparkPalette.Raise3,
            strokeWidth = 2.5.dp,
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = text,
            style = SparkType.body,
            color = SparkPalette.OnPageDim,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ErrorState(
    text: String,
    onRetry: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SparkSpacing.pageGutter, vertical = 16.dp),
        shape = SparkShapes.card,
        color = SparkPalette.Raise2,
        border = BorderStroke(1.dp, SparkPalette.Clay.copy(alpha = 0.35f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = text,
                style = SparkType.body,
                color = SparkPalette.Error,
                textAlign = TextAlign.Center,
            )
            if (onRetry != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onRetry,
                    shape = SparkShapes.pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SparkPalette.Amber,
                        contentColor = SparkPalette.OnAmber,
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(text = "Retry", style = SparkType.meta)
                }
            }
        }
    }
}

@Composable
fun EmptyState(
    text: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = SparkSpacing.pageGutter, vertical = 16.dp),
        shape = SparkShapes.card,
        color = SparkPalette.Raise1,
        border = BorderStroke(1.dp, SparkPalette.Line.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = text,
                style = SparkType.body,
                color = SparkPalette.OnPageDim,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    shape = SparkShapes.pill,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SparkPalette.Amber,
                        contentColor = SparkPalette.OnAmber,
                    ),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(text = actionLabel, style = SparkType.meta)
                }
            }
        }
    }
}

@Composable
fun OfflineConnectivityButton(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = "Offline. Tap to check the connection.",
) {
    val tint = SparkPalette.Amber
    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(SparkShapes.pill)
            .sparkPress(
                onClick = onRetry,
                shape = SparkShapes.pill,
                role = Role.Button,
                contentDescription = description,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(SparkShapes.pill)
                .background(SparkPalette.Raise2)
                .border(1.dp, SparkPalette.Line, SparkShapes.pill),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(20.dp)) {
                val scaleX = size.width / 20f
                val scaleY = size.height / 20f
                val strokeWidth = 1.8.dp.toPx()
                val waves = Path().apply {
                    moveTo(1.8f * scaleX, 6.3f * scaleY)
                    cubicTo(6f * scaleX, 2.1f * scaleY, 14f * scaleX, 2.1f * scaleY, 18.2f * scaleX, 6.3f * scaleY)
                    moveTo(5f * scaleX, 9.8f * scaleY)
                    cubicTo(8f * scaleX, 7f * scaleY, 12f * scaleX, 7f * scaleY, 15f * scaleX, 9.8f * scaleY)
                    moveTo(8.2f * scaleX, 13.1f * scaleY)
                    cubicTo(9.2f * scaleX, 12.2f * scaleY, 10.8f * scaleX, 12.2f * scaleY, 11.8f * scaleX, 13.1f * scaleY)
                }
                drawPath(
                    path = waves,
                    color = tint,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                drawCircle(
                    color = tint,
                    radius = strokeWidth * 0.7f,
                    center = Offset(10f * scaleX, 17f * scaleY),
                )
                drawLine(
                    color = tint,
                    start = Offset(4f * scaleX, 4.3f * scaleY),
                    end = Offset(16f * scaleX, 16.3f * scaleY),
                    strokeWidth = strokeWidth,
                    cap = StrokeCap.Round,
                )
            }
        }
    }
}
