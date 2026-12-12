package com.spark.app.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.spark.app.R
import com.spark.app.ui.theme.SparkPalette
import com.spark.app.ui.theme.SparkShapes
import com.spark.app.ui.theme.SparkSpacing
import com.spark.app.ui.theme.SparkType
import com.spark.app.ui.theme.rememberSparkHaptics
import com.spark.app.ui.theme.sparkPress

@Composable
fun LoginScreen(
    state: AuthUiState,
    onLogin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // Keep credentials in memory only; do not put the passcode in saved UI state.
    var passcode by remember { mutableStateOf("") }
    var passcodeVisible by remember { mutableStateOf(false) }
    var errorEdited by remember(state.message) { mutableStateOf(false) }
    val busy = state.status == AuthStatus.LOGGING_IN
    val hasError = state.message != null && !busy && !errorEdited
    val haptics = rememberSparkHaptics()

    LaunchedEffect(state.status, state.message) {
        if (state.status == AuthStatus.LOGGED_OUT && state.message != null) {
            haptics.reject()
        }
    }

    val submit: () -> Unit = {
        if (!busy && passcode.isNotBlank()) {
            haptics.confirm()
            onLogin(passcode)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SparkPalette.Page)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            SparkPalette.Amber.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.16f),
                        radius = size.maxDimension * 0.58f
                    )
                )
            }
            .systemBarsPadding()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SparkSpacing.pageGutter, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(R.drawable.ic_spark_mark),
            contentDescription = null,
            modifier = Modifier.size(40.dp)
        )
        Spacer(Modifier.height(10.dp))
        Image(
            painter = painterResource(R.drawable.ic_spark_wordmark),
            contentDescription = "SPARK",
            colorFilter = ColorFilter.tint(SparkPalette.OnPage),
            modifier = Modifier.height(22.dp)
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Make room for a good idea.",
            style = SparkType.pageTitle,
            color = SparkPalette.OnPage,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .semantics { heading() }
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Your private finite reading deck.",
            style = SparkType.body,
            color = SparkPalette.OnPageDim,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(28.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 440.dp),
            shape = SparkShapes.heroCard,
            color = SparkPalette.Raise1,
            border = BorderStroke(1.dp, SparkPalette.Line)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = passcode,
                    onValueChange = {
                        passcode = it
                        errorEdited = true
                    },
                    label = { Text("Passcode", style = SparkType.meta) },
                    singleLine = true,
                    enabled = !busy,
                    isError = hasError,
                    supportingText = {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { liveRegion = LiveRegionMode.Polite }
                        ) {
                            Text(
                                text = if (hasError) state.message.orEmpty() else "",
                                style = SparkType.compactMeta,
                                color = SparkPalette.Error,
                                maxLines = 2
                            )
                        }
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                haptics.tick()
                                passcodeVisible = !passcodeVisible
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .semantics {
                                    contentDescription =
                                        if (passcodeVisible) "Hide passcode" else "Show passcode"
                                }
                        ) {
                            PasscodeVisibilityGlyph(
                                visible = passcodeVisible,
                                tint = SparkPalette.OnPageDim,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    },
                    visualTransformation = if (passcodeVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Go
                    ),
                    keyboardActions = KeyboardActions(onGo = { submit() }),
                    shape = SparkShapes.slab,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = SparkPalette.Amber,
                        unfocusedBorderColor = SparkPalette.Line,
                        errorBorderColor = SparkPalette.Error,
                        focusedLabelColor = SparkPalette.Amber,
                        unfocusedLabelColor = SparkPalette.OnPageDim,
                        errorLabelColor = SparkPalette.Error,
                        focusedTextColor = SparkPalette.OnPage,
                        unfocusedTextColor = SparkPalette.OnPage,
                        disabledTextColor = SparkPalette.Muted,
                        cursorColor = SparkPalette.Amber,
                        focusedContainerColor = SparkPalette.Raise2,
                        unfocusedContainerColor = SparkPalette.Raise2,
                        errorContainerColor = SparkPalette.Raise2
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                val unlockEnabled = !busy && passcode.isNotBlank()
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .clip(SparkShapes.slab)
                        .background(
                            if (unlockEnabled || busy) SparkPalette.Amber else SparkPalette.Raise3
                        )
                        .sparkPress(
                            onClick = submit,
                            enabled = unlockEnabled,
                            squishScale = 0.97f,
                            shape = SparkShapes.slab,
                            role = Role.Button
                        )
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (busy) {
                            CircularProgressIndicator(
                                color = SparkPalette.OnAmber,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                        }
                        Text(
                            text = if (busy) "Unlocking…" else "Unlock",
                            style = SparkType.body.copy(fontWeight = FontWeight.SemiBold),
                            color = if (unlockEnabled || busy) SparkPalette.OnAmber else SparkPalette.Muted
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Stays logged in on this phone.",
            style = SparkType.meta,
            color = SparkPalette.Muted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun PasscodeVisibilityGlyph(
    visible: Boolean,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 20f
        val sy = size.height / 20f
        val stroke = Stroke(
            width = 1.7.dp.toPx(),
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val eyePath = Path().apply {
            moveTo(2f * sx, 10f * sy)
            cubicTo(5.5f * sx, 4.5f * sy, 14.5f * sx, 4.5f * sy, 18f * sx, 10f * sy)
            cubicTo(14.5f * sx, 15.5f * sy, 5.5f * sx, 15.5f * sy, 2f * sx, 10f * sy)
            close()
        }
        drawPath(path = eyePath, color = tint, style = stroke)
        drawCircle(
            color = tint,
            radius = 2.6f * sx,
            center = Offset(10f * sx, 10f * sy),
            style = stroke
        )
        if (visible) {
            drawLine(
                color = tint,
                start = Offset(3.5f * sx, 16.5f * sy),
                end = Offset(16.5f * sx, 3.5f * sy),
                strokeWidth = 1.8.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}
