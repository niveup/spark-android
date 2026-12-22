package com.spark.app.home

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.spark.app.R
import com.spark.app.data.Card
import com.spark.app.data.CardType
import com.spark.app.data.SavedExportFormat
import com.spark.app.data.SettingsStore
import com.spark.app.feed.DeckRefreshState
import com.spark.app.feed.FeedUiState
import com.spark.app.ui.OfflineConnectivityButton
import com.spark.app.ui.theme.EmptyDeckIllustration
import com.spark.app.ui.theme.EmptySavedIllustration
import com.spark.app.ui.theme.EmptySearchIllustration
import com.spark.app.ui.theme.OrnamentalDivider
import com.spark.app.ui.theme.SparkModalDialog
import com.spark.app.ui.theme.SparkMotion
import com.spark.app.ui.theme.SparkPalette
import com.spark.app.ui.theme.SparkShapes
import com.spark.app.ui.theme.SparkSpacing
import com.spark.app.ui.theme.SparkType
import com.spark.app.ui.theme.atmosphere
import com.spark.app.ui.theme.cardTypeIconRes
import com.spark.app.ui.theme.editorialAtmosphere
import com.spark.app.ui.theme.rememberSparkHaptics
import com.spark.app.ui.theme.sparkPress
import com.spark.app.ui.theme.tabular
import com.spark.app.ui.theme.topicIconRes
import kotlinx.coroutines.delay

private val CardLimitPresets = listOf(10, 15, 20, 30)
private val MinuteLimitPresets = listOf(5, 10, 15, 25)

// ---------------------------------------------------------------------------
// Saved
// ---------------------------------------------------------------------------

@Composable
fun SavedScreen(
    state: SavedUiState,
    query: String,
    onQueryChange: (String) -> Unit,
    onRetry: () -> Unit,
    onExport: (SavedExportFormat) -> Unit,
    onOpenReels: () -> Unit = {},
    offline: Boolean = false,
    onRetryConnection: () -> Unit = {},
    /** Opens a saved card in the Reels tab. */
    onOpenCard: (Card) -> Unit = {},
    /** Id of the card that is currently being opened, if any. */
    openingItemId: String? = null,
    onClose: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    bottomClearance: Dp = 100.dp
) {
    val haptics = rememberSparkHaptics()
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var quoteCardsMode by rememberSaveable { mutableStateOf(false) }

    val contentState = state as? SavedUiState.Content
    val cards = contentState?.cards.orEmpty()
    val shown = when (filter) {
        1 -> cards.filter { it.type == CardType.QUOTE }
        2 -> cards.filter { it.type != CardType.QUOTE }
        else -> cards
    }
    val savedCount = contentState?.let { shown.size }
    val countLabel = if (query.isBlank() && filter == 0) "saved" else "results"
    val canExport = state is SavedUiState.Content && cards.isNotEmpty()
    val isOfflineSnapshot = contentState?.offline == true

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SparkPalette.Page)
            .statusBarsPadding()
    ) {
        Column(modifier = Modifier.padding(horizontal = SparkSpacing.pageGutter)) {
            Spacer(Modifier.height(SparkSpacing.screenTop))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onClose != null) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(SparkShapes.pill)
                                .sparkPress(
                                    onClick = {
                                        haptics.tick()
                                        onClose()
                                    },
                                    shape = SparkShapes.pill,
                                    role = Role.Button,
                                    contentDescription = "Close saved library"
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = null,
                                tint = SparkPalette.OnPage
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "KEPT CLOSE",
                                style = SparkType.kicker,
                                color = SparkPalette.OnPageDim
                            )
                            if (isOfflineSnapshot) {
                                OfflineNotchedTag(text = "Offline copy")
                            }
                        }
                        Spacer(Modifier.height(SparkSpacing.labelGap))
                        Text(
                            text = "Your library",
                            style = SparkType.pageTitle,
                            color = SparkPalette.OnPage,
                            modifier = Modifier.semantics { heading() }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (offline) {
                        OfflineConnectivityButton(
                            onRetry = onRetryConnection,
                            modifier = Modifier.size(48.dp),
                            description = "Offline. Tap to retry saved cards and check the connection."
                        )
                    }

                    SavedCountPill(
                        savedCount = savedCount,
                        countLabel = countLabel
                    )

                    SavedViewModeToggle(
                        quoteCardsMode = quoteCardsMode,
                        onToggle = { quoteCardsMode = !quoteCardsMode }
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics(mergeDescendants = true) { contentDescription = "Search saved cards" },
                singleLine = true,
                shape = SparkShapes.pill,
                textStyle = SparkType.body.copy(fontSize = 14.sp, color = SparkPalette.OnPage),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = SparkPalette.OnPageDim.copy(alpha = 0.65f),
                        modifier = Modifier.size(18.dp)
                    )
                },
                trailingIcon = {
                    AnimatedVisibility(
                        visible = query.isNotEmpty(),
                        enter = fadeIn(tween(SparkMotion.FadeOutMs)) + scaleIn(SparkMotion.spatialEnter),
                        exit = fadeOut(tween(SparkMotion.FadeOutMs)) + scaleOut(SparkMotion.spatialExit)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .sparkPress(
                                    onClick = {
                                        haptics.tick()
                                        onQueryChange("")
                                    },
                                    shape = SparkShapes.pill,
                                    role = Role.Button,
                                    contentDescription = "Clear search query"
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(SparkShapes.pill)
                                    .background(SparkPalette.Raise3),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = null,
                                    tint = SparkPalette.OnPageDim,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                },
                placeholder = {
                    Text(
                        text = "Search saved cards…",
                        style = SparkType.body.copy(fontSize = 14.sp),
                        color = SparkPalette.OnPageDim
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SparkPalette.Raise1,
                    unfocusedContainerColor = SparkPalette.Raise1,
                    focusedBorderColor = SparkPalette.Amber,
                    unfocusedBorderColor = SparkPalette.Line,
                    cursorColor = SparkPalette.Amber,
                    focusedTextColor = SparkPalette.OnPage,
                    unfocusedTextColor = SparkPalette.OnPage
                )
            )

            Spacer(Modifier.height(10.dp))

            if (canExport) {
                Surface(
                    shape = SparkShapes.slab,
                    color = SparkPalette.Raise1,
                    border = BorderStroke(1.dp, SparkPalette.Line.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Export",
                            style = SparkType.meta,
                            color = SparkPalette.OnPageDim
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            ExportLink("Export .json", enabled = true) { onExport(SavedExportFormat.JSON) }
                            ExportLink("Export .md", enabled = true) { onExport(SavedExportFormat.MARKDOWN) }
                        }
                    }
                }
                Spacer(Modifier.height(SparkSpacing.rowGap))
            }

            if (cards.isNotEmpty()) {
                SavedSegmentedFilterBar(
                    selectedIndex = filter,
                    onSelect = { filter = it }
                )
            }

            Spacer(Modifier.height(14.dp))
        }

        when (state) {
            is SavedUiState.Loading -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = SparkSpacing.pageGutter)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = SparkPalette.Amber,
                            strokeWidth = 2.dp
                        )
                        Text("Loading saved cards…", style = SparkType.body, color = SparkPalette.OnPageDim)
                    }
                    Spacer(Modifier.height(SparkSpacing.rowGap))
                    repeat(2) {
                        Surface(
                            shape = SparkShapes.card,
                            color = SparkPalette.Raise1,
                            border = BorderStroke(1.dp, SparkPalette.Line.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                        ) {
                            Column(Modifier.padding(SparkSpacing.cardInset)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        Modifier
                                            .size(24.dp)
                                            .clip(SparkShapes.pill)
                                            .background(SparkPalette.Line.copy(alpha = 0.7f))
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Box(
                                        Modifier
                                            .width(90.dp)
                                            .height(12.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(SparkPalette.Line.copy(alpha = 0.5f))
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    Modifier
                                        .fillMaxWidth(0.85f)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(SparkPalette.Line.copy(alpha = 0.5f))
                                )
                                Spacer(Modifier.height(6.dp))
                                Box(
                                    Modifier
                                        .fillMaxWidth(0.5f)
                                        .height(14.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(SparkPalette.Line.copy(alpha = 0.35f))
                                )
                            }
                        }
                    }
                }
            }

            is SavedUiState.Error -> Surface(
                shape = SparkShapes.card,
                color = SparkPalette.Raise1,
                border = BorderStroke(1.dp, SparkPalette.Amber.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SparkSpacing.pageGutter)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(state.message, style = SparkType.body, color = SparkPalette.OnPage)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = SparkShapes.slab,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SparkPalette.Forest,
                            contentColor = SparkPalette.OnPage
                        )
                    ) {
                        Text("Try again", style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }

            is SavedUiState.Content -> {
                if (shown.isEmpty()) {
                    EmptySaved(
                        hasQuery = query.isNotBlank(),
                        filter = filter,
                        onClearQuery = if (query.isNotBlank()) ({ onQueryChange("") }) else null,
                        onClearFilter = if (query.isBlank() && filter != 0) ({ filter = 0 }) else null,
                        onBrowse = if (query.isBlank() && filter == 0) {
                            {
                                haptics.tick()
                                onOpenReels()
                            }
                        } else null
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = SparkSpacing.pageGutter,
                            end = SparkSpacing.pageGutter,
                            bottom = bottomClearance
                        ),
                        verticalArrangement = Arrangement.spacedBy(SparkSpacing.rowGap)
                    ) {
                        items(shown, key = { it.id }) { card ->
                            SavedCard(
                                card = card,
                                quoteCardStyle = quoteCardsMode,
                                opening = openingItemId == card.id,
                                onOpen = { onOpenCard(card) },
                                modifier = Modifier.animateItem(
                                    fadeInSpec = SparkMotion.spatialEnter,
                                    fadeOutSpec = SparkMotion.spatialExit,
                                    placementSpec = spring(
                                        dampingRatio = Spring.DampingRatioNoBouncy,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OfflineNotchedTag(text: String) {
    Surface(
        shape = SparkShapes.notchedTag,
        color = SparkPalette.TealContainer,
        border = BorderStroke(1.dp, SparkPalette.Teal.copy(alpha = 0.28f))
    ) {
        Text(
            text = text,
            style = SparkType.compactMeta,
            color = SparkPalette.OnTealContainer,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun SavedCountPill(
    savedCount: Int?,
    countLabel: String
) {
    Surface(
        shape = SparkShapes.pill,
        color = SparkPalette.Raise1,
        border = BorderStroke(1.dp, SparkPalette.Line),
        modifier = Modifier.semantics {
            contentDescription = savedCount?.let { "$it $countLabel" } ?: "Loading saved cards"
        }
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            AnimatedContent(
                targetState = savedCount,
                transitionSpec = {
                    if ((targetState ?: -1) > (initialState ?: -1)) {
                        (slideInVertically { it / 2 } + fadeIn()) togetherWith
                            (slideOutVertically { -it / 2 } + fadeOut())
                    } else {
                        (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                            (slideOutVertically { it / 2 } + fadeOut())
                    }
                },
                label = "savedCounterRoll"
            ) { count ->
                Text(
                    text = count?.toString() ?: "—",
                    style = SparkType.meta.tabular().copy(fontWeight = FontWeight.SemiBold),
                    color = SparkPalette.Amber
                )
            }
            Spacer(Modifier.width(4.dp))
            Text(
                text = countLabel,
                style = SparkType.meta,
                color = SparkPalette.OnPageDim
            )
        }
    }
}

@Composable
private fun SavedViewModeToggle(
    quoteCardsMode: Boolean,
    onToggle: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    Surface(
        shape = SparkShapes.pill,
        color = SparkPalette.Raise1,
        border = BorderStroke(1.dp, SparkPalette.Line),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clip(SparkShapes.pill)
            .sparkPress(
                onClick = {
                    haptics.tick()
                    onToggle()
                },
                shape = SparkShapes.pill,
                role = Role.Button,
                contentDescription = if (quoteCardsMode) {
                    "Quote cards view active. Switch to editorial list."
                } else {
                    "Editorial list view active. Switch to quote cards."
                }
            )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(SparkShapes.pill)
                    .background(if (!quoteCardsMode) SparkPalette.Forest else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_type_summary),
                    contentDescription = null,
                    tint = if (!quoteCardsMode) SparkPalette.OnPage else SparkPalette.OnPageDim,
                    modifier = Modifier.size(15.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(SparkShapes.pill)
                    .background(if (quoteCardsMode) SparkPalette.Forest else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_type_quote),
                    contentDescription = null,
                    tint = if (quoteCardsMode) SparkPalette.OnPage else SparkPalette.OnPageDim,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun SavedSegmentedFilterBar(
    selectedIndex: Int,
    onSelect: (Int) -> Unit
) {
    val haptics = rememberSparkHaptics()
    var rowWidthPx by remember { mutableIntStateOf(0) }
    val stepPx = rowWidthPx / 3f
    val pillXState = animateFloatAsState(
        targetValue = stepPx * selectedIndex,
        animationSpec = SparkMotion.snappySpring,
        label = "segmentPillX"
    )
    val activeTextColor = SparkPalette.OnPage
    val inactiveTextColor = SparkPalette.OnPageDim

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(SparkShapes.pill)
            .background(SparkPalette.Raise3.copy(alpha = 0.65f))
            .border(1.dp, SparkPalette.Line.copy(alpha = 0.8f), SparkShapes.pill)
            .onSizeChanged { rowWidthPx = it.width }
            .drawBehind {
                if (size.width > 0f) {
                    val pad = 3.dp.toPx()
                    val pillW = (size.width / 3f) - pad * 2f
                    val pillH = (size.height - pad * 2f).coerceAtLeast(0f)
                    val corner = pillH / 2f
                    drawRoundRect(
                        color = SparkPalette.Forest,
                        topLeft = Offset(pillXState.value + pad, pad),
                        size = Size(pillW.coerceAtLeast(0f), pillH),
                        cornerRadius = CornerRadius(corner, corner)
                    )
                }
            }
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("All", "Quotes", "Ideas").forEachIndexed { index, label ->
                val isSelected = selectedIndex == index
                val selectionProgress = animateFloatAsState(
                    targetValue = if (isSelected) 1f else 0f,
                    animationSpec = tween(durationMillis = SparkMotion.FadeInMs),
                    label = "segmentTextColor_$index"
                )
                val tabStyle = remember { SparkType.meta.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(SparkShapes.pill)
                        .semantics(mergeDescendants = true) {
                            role = Role.Tab
                            this.selected = isSelected
                            stateDescription = if (isSelected) "Selected" else "Not selected"
                            contentDescription = "$label filter tab, ${if (isSelected) "selected" else "not selected"}"
                        }
                        .sparkPress(
                            onClick = {
                                if (selectedIndex != index) {
                                    haptics.tick()
                                    onSelect(index)
                                }
                            },
                            shape = SparkShapes.pill,
                            role = Role.Tab
                        )
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        text = label,
                        style = tabStyle,
                        color = { lerp(inactiveTextColor, activeTextColor, selectionProgress.value.coerceIn(0f, 1f)) },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun ExportLink(label: String, enabled: Boolean, onClick: () -> Unit) {
    val accessibleDescription = if (label.contains("json", ignoreCase = true)) {
        "Export JSON"
    } else {
        "Export Markdown"
    }

    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .heightIn(min = 48.dp)
            .semantics(mergeDescendants = true) { contentDescription = accessibleDescription }
    ) {
        Text(
            text = label,
            style = SparkType.meta.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
            color = SparkPalette.Amber
        )
    }
}

/**
 * One saved card. Tapping it opens the card in the Reels tab (the saved id
 * is mapped back to the card); "Preview" expands the card inline instead.
 */
@Composable
private fun SavedCard(
    card: Card,
    quoteCardStyle: Boolean,
    opening: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = rememberSparkHaptics()
    var expanded by rememberSaveable(card.id) { mutableStateOf(false) }
    val contextLabel = card.bookLine?.let { "${card.type.label()} · ${card.topic}" } ?: card.topic
    val isQuote = card.type == CardType.QUOTE
    val quoteText = if (isQuote) "“${card.body.trim('"', '“', '”')}”" else card.title
    val atmosphere = remember(card.type) { card.type.atmosphere() }

    val cardModifier = modifier
        .fillMaxWidth()
        .clip(SparkShapes.card)
        .let { base ->
            if (quoteCardStyle) {
                base.editorialAtmosphere(
                    atmosphere = atmosphere,
                    cornerRadius = 20.dp,
                    showHalos = true,
                    showGrain = true
                )
            } else {
                base
                    .background(SparkPalette.Raise1)
                    .border(1.dp, SparkPalette.Line.copy(alpha = 0.9f), SparkShapes.card)
            }
        }
        .sparkPress(
            onClick = {
                haptics.tick()
                onOpen()
            },
            shape = SparkShapes.card,
            squishScale = 0.985f,
            role = Role.Button,
            contentDescription = "Open in Reels: $quoteText",
            stateDescription = if (opening) "Opening" else "Opens the card in Reels"
        )

    Box(modifier = cardModifier) {
        Column(modifier = Modifier.padding(SparkSpacing.cardInset)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(SparkShapes.pill)
                        .background(atmosphere.pillBg)
                        .border(1.dp, atmosphere.accent.copy(alpha = 0.28f), SparkShapes.pill),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(cardTypeIconRes(card.type)),
                        contentDescription = null,
                        tint = atmosphere.accent,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = card.bookLine?.let { authorOf(it) } ?: card.type.label(),
                        style = SparkType.body.copy(fontWeight = FontWeight.SemiBold),
                        color = SparkPalette.OnPage,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            painter = painterResource(topicIconRes(card.topic)),
                            contentDescription = null,
                            tint = card.type.savedAccent(),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = contextLabel,
                            style = SparkType.meta,
                            color = SparkPalette.OnPageDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (card.grounded) {
                    Surface(
                        shape = SparkShapes.notchedTag,
                        color = SparkPalette.TealContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, SparkPalette.Teal.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "Grounded",
                            style = SparkType.compactMeta,
                            color = SparkPalette.OnTealContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(SparkSpacing.rowGap))

            Text(
                text = quoteText,
                style = if (quoteCardStyle) SparkType.quote else SparkType.displaySmall,
                color = SparkPalette.OnPage,
                maxLines = if (expanded || quoteCardStyle) Int.MAX_VALUE else 3,
                overflow = TextOverflow.Ellipsis
            )

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(SparkMotion.FadeInMs)) + fadeIn(tween(SparkMotion.FadeInMs)),
                exit = shrinkVertically(tween(SparkMotion.FadeOutMs)) + fadeOut(tween(SparkMotion.FadeOutMs))
            ) {
                Column {
                    if (!isQuote && card.body.isNotBlank()) {
                        Spacer(Modifier.height(SparkSpacing.contentGap))
                        Text(
                            text = card.body,
                            style = SparkType.body.copy(lineHeight = 21.sp),
                            color = SparkPalette.OnPage
                        )
                    }

                    if (card.actionLine.isNotBlank()) {
                        Spacer(Modifier.height(SparkSpacing.rowGap))
                        Surface(
                            shape = SparkShapes.slab,
                            color = SparkPalette.TealContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, SparkPalette.Line.copy(alpha = 0.65f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(SparkShapes.pill)
                                        .background(SparkPalette.Amber)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = card.actionLine,
                                    style = SparkType.body.copy(fontStyle = FontStyle.Italic),
                                    color = SparkPalette.OnPage
                                )
                            }
                        }
                    }
                }
            }

            if (quoteCardStyle) {
                Spacer(Modifier.height(SparkSpacing.rowGap))
                OrnamentalDivider(starColor = atmosphere.accent.copy(alpha = 0.6f))
            }

            Spacer(Modifier.height(SparkSpacing.contentGap))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = card.bookLine?.let { titleOf(it) } ?: card.sourceLabel(),
                    style = SparkType.meta,
                    color = SparkPalette.OnPageDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (opening) {
                    // Identical 48dp footprint as Preview button so row height never shifts.
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .padding(horizontal = 10.dp)
                            .semantics(mergeDescendants = true) {
                                contentDescription = "Opening this card in Reels"
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Opening…",
                            style = SparkType.meta,
                            color = SparkPalette.Amber
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(SparkShapes.pill)
                            .sparkPress(
                                onClick = {
                                    haptics.tick()
                                    expanded = !expanded
                                },
                                shape = SparkShapes.pill,
                                role = Role.Button,
                                contentDescription = if (expanded) {
                                    "Hide the preview of this card"
                                } else {
                                    "Preview this card here"
                                },
                                stateDescription = if (expanded) "Preview shown" else "Preview hidden"
                            )
                            .padding(horizontal = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (expanded) "Hide preview" else "Preview",
                            style = SparkType.meta,
                            color = SparkPalette.OnPageDim
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptySaved(
    hasQuery: Boolean,
    filter: Int,
    onClearQuery: (() -> Unit)? = null,
    onClearFilter: (() -> Unit)? = null,
    onBrowse: (() -> Unit)? = null
) {
    val isEmptyFilter = !hasQuery && filter != 0
    val title = when {
        hasQuery -> "Nothing matches"
        isEmptyFilter -> if (filter == 1) "No saved quotes yet" else "No saved ideas yet"
        else -> "Nothing saved yet"
    }
    val subtitle = when {
        hasQuery -> "Try searching for another word or author."
        isEmptyFilter -> if (filter == 1) {
            "Quotes you save from Reels or books will live here."
        } else {
            "Ideas, summaries, and concepts you save will live here."
        }
        else -> "Tap the save action on a card in Reels and it will live here."
    }

    val containerSemantics = if (!hasQuery && filter == 0) {
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = "Nothing saved yet. Tap ♡ Save on any card in Reels."
        }
    } else if (hasQuery) {
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = "Nothing matches. Try a different word."
        }
    } else {
        Modifier
    }

    Surface(
        shape = SparkShapes.card,
        color = SparkPalette.Raise1.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, SparkPalette.Line),
        modifier = Modifier
            .padding(horizontal = SparkSpacing.pageGutter)
            .fillMaxWidth()
            .then(containerSemantics)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when {
                hasQuery -> EmptySearchIllustration(modifier = Modifier.size(72.dp))
                isEmptyFilter -> EmptyDeckIllustration(modifier = Modifier.size(72.dp))
                else -> EmptySavedIllustration(modifier = Modifier.size(76.dp))
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = title,
                style = SparkType.cardTitle.copy(fontSize = 18.sp),
                color = SparkPalette.OnPage,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = SparkType.body,
                color = SparkPalette.OnPageDim,
                textAlign = TextAlign.Center
            )

            if (hasQuery && onClearQuery != null) {
                Spacer(Modifier.height(14.dp))
                TextButton(
                    onClick = onClearQuery,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Clear search",
                        style = SparkType.meta.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        color = SparkPalette.Amber
                    )
                }
            } else if (isEmptyFilter && onClearFilter != null) {
                Spacer(Modifier.height(14.dp))
                TextButton(
                    onClick = onClearFilter,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Show all",
                        style = SparkType.meta.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        color = SparkPalette.Amber
                    )
                }
            } else if (!hasQuery && onBrowse != null) {
                Spacer(Modifier.height(14.dp))
                TextButton(
                    onClick = onBrowse,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .semantics(mergeDescendants = true) { contentDescription = "Browse ideas in Reels" }
                ) {
                    Text(
                        text = "Browse Reels",
                        style = SparkType.meta.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                        color = SparkPalette.Amber
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Me
// ---------------------------------------------------------------------------

@Composable
fun MeScreen(
    stats: StatsUiState,
    deckRefreshState: DeckRefreshState = DeckRefreshState.Idle,
    offline: Boolean = false,
    onRetryConnection: () -> Unit = {},
    cardLimit: Int,
    minuteLimit: Int,
    pendingSync: Int,
    onCardLimitDelta: (Int) -> Unit,
    onMinuteLimitDelta: (Int) -> Unit,
    onRetryStats: () -> Unit,
    cachedCount: Int,
    onClearCache: () -> Unit,
    onLogout: () -> Unit,
    deckState: FeedUiState,
    onRefreshDeck: () -> Unit,
    modifier: Modifier = Modifier,
    bottomClearance: Dp = 96.dp
) {
    val haptics = rememberSparkHaptics()
    var showClearDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(SparkPalette.Page)
                .statusBarsPadding(),
            state = rememberLazyListState(),
            contentPadding = PaddingValues(
                start = SparkSpacing.pageGutter,
                top = SparkSpacing.screenTop,
                end = SparkSpacing.pageGutter,
                bottom = bottomClearance
            )
        ) {
            item(key = "me-header") {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "PREFERENCES",
                                style = SparkType.kicker,
                                color = SparkPalette.OnPageDim
                            )
                            Spacer(Modifier.height(SparkSpacing.labelGap))
                            Text(
                                text = "Your space",
                                style = SparkType.pageTitle,
                                color = SparkPalette.OnPage,
                                modifier = Modifier.semantics { heading() }
                            )
                        }
                        if (offline) {
                            OfflineConnectivityButton(
                                onRetry = onRetryConnection,
                                modifier = Modifier.size(48.dp),
                                description = "Offline. Tap to check the connection."
                            )
                        }
                    }
                    Spacer(Modifier.height(SparkSpacing.labelGap))
                    Text(
                        text = "Your reading, session limits, and offline library",
                        style = SparkType.body.copy(fontSize = 14.sp),
                        color = SparkPalette.OnPageDim
                    )
                    Spacer(Modifier.height(20.dp))
                }
            }

            item(key = "reading-history") {
                Column {
                    ReadingHistoryPanel(
                        state = stats,
                        onRetry = onRetryStats
                    )
                    Spacer(Modifier.height(SparkSpacing.sectionGap))
                }
            }

            item(key = "deck") {
                Column {
                    SectionCard(
                        title = "Your deck",
                        headerTrailing = {
                            TextButton(
                                onClick = {
                                    haptics.tick()
                                    onRefreshDeck()
                                },
                                enabled = deckRefreshState !is DeckRefreshState.Refreshing,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .semantics(mergeDescendants = true) {
                                        contentDescription = "Refresh your deck"
                                    }
                            ) {
                                Text(
                                    text = if (deckRefreshState is DeckRefreshState.Refreshing) {
                                        "Refreshing…"
                                    } else {
                                        "Refresh deck"
                                    },
                                    style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (deckRefreshState is DeckRefreshState.Refreshing) {
                                        SparkPalette.Muted
                                    } else {
                                        SparkPalette.Amber
                                    }
                                )
                            }
                        }
                    ) {
                        when (val current = deckState) {
                            FeedUiState.Loading -> Row(
                                modifier = Modifier.heightIn(min = 48.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = SparkPalette.Amber,
                                    strokeWidth = 2.dp
                                )
                                Text(
                                    text = "Checking your deck…",
                                    style = SparkType.body,
                                    color = SparkPalette.OnPageDim
                                )
                            }

                            FeedUiState.Empty -> DeckStatusMessage(
                                message = "No cards are ready yet. Use Refresh deck above to pull more."
                            )

                            is FeedUiState.Error -> DeckStatusMessage(
                                message = current.message
                            )

                            is FeedUiState.Content -> Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "${current.cards.size} cards ready",
                                    style = SparkType.cardTitle.tabular(),
                                    color = SparkPalette.OnPage
                                )
                                if (current.offline) {
                                    OfflineNotchedTag(text = "Offline copy")
                                }
                            }
                        }

                        AnimatedContent(
                            targetState = deckRefreshState,
                            transitionSpec = {
                                (fadeIn(tween(150)) + slideInVertically(tween(170)) { it / 5 }) togetherWith
                                    (fadeOut(tween(100)) + slideOutVertically(tween(100)) { -it / 6 })
                            },
                            label = "deckRefreshFeedback"
                        ) { refresh ->
                            when (refresh) {
                                DeckRefreshState.Idle -> Unit
                                DeckRefreshState.Refreshing -> Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 44.dp)
                                        .padding(top = 8.dp)
                                        .semantics { liveRegion = LiveRegionMode.Polite },
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ShuffleDeckSilhouettes()
                                    Text(
                                        text = "Checking for cards to read again…",
                                        style = SparkType.meta,
                                        color = SparkPalette.OnPageDim
                                    )
                                }
                                is DeckRefreshState.Refreshed -> DeckRefreshMessage(
                                    message = "Deck refreshed — ${refresh.cardsReady} " +
                                        if (refresh.cardsReady == 1) "card ready to read again" else "cards ready to read again",
                                    color = SparkPalette.Teal,
                                    showCheck = true
                                )
                                is DeckRefreshState.RestartedOffline -> DeckRefreshMessage(
                                    message = "Offline deck restarted — ${refresh.cardsReady} local " +
                                        if (refresh.cardsReady == 1) "card ready to read again" else "cards ready to read again",
                                    color = SparkPalette.Teal,
                                    showCheck = true
                                )
                                is DeckRefreshState.NoCards -> DeckRefreshMessage(
                                    message = "No cards are available to read again right now.",
                                    color = SparkPalette.OnPageDim
                                )
                                is DeckRefreshState.Failed -> DeckRefreshMessage(
                                    message = refresh.message,
                                    color = SparkPalette.Amber
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(SparkSpacing.sectionGap))
                }
            }

            item(key = "session-limits") {
                Column {
                    SectionCard(title = "Session limits") {
                        StepperRow(
                            label = "Cards",
                            value = cardLimit,
                            unit = "cards",
                            minimum = SettingsStore.MIN_CARD_LIMIT,
                            maximum = SettingsStore.MAX_CARD_LIMIT,
                            presets = CardLimitPresets,
                            onDelta = onCardLimitDelta
                        )
                        Spacer(Modifier.height(SparkSpacing.rowGap))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(SparkPalette.Line.copy(alpha = 0.75f))
                        )
                        Spacer(Modifier.height(SparkSpacing.contentGap))
                        StepperRow(
                            label = "Time",
                            value = minuteLimit,
                            unit = "min",
                            minimum = SettingsStore.MIN_MINUTE_LIMIT,
                            maximum = SettingsStore.MAX_MINUTE_LIMIT,
                            presets = MinuteLimitPresets,
                            onDelta = onMinuteLimitDelta
                        )
                        Spacer(Modifier.height(SparkSpacing.contentGap))
                        Text(
                            text = "Changes start with your next session.",
                            style = SparkType.meta,
                            color = SparkPalette.OnPageDim
                        )
                    }
                    Spacer(Modifier.height(SparkSpacing.sectionGap))
                }
            }

            item(key = "device-data") {
                Column {
                    SectionCard(title = "Device & data") {
                        val waitingText = if (pendingSync == 1) {
                            "1 change waiting to sync"
                        } else {
                            "$pendingSync changes waiting to sync"
                        }
                        val cachedText = when (cachedCount) {
                            -1 -> "Checking offline library…"
                            0 -> "No cards stored for offline reading"
                            1 -> "1 card stored for offline reading"
                            else -> "$cachedCount cards stored for offline reading"
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .semantics {
                                    stateDescription = if (pendingSync > 0) waitingText else "All changes synced"
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(SparkShapes.pill)
                                    .background(if (pendingSync > 0) SparkPalette.Amber else SparkPalette.Teal)
                            )
                            Column {
                                Text("Sync", style = SparkType.meta, color = SparkPalette.OnPageDim)
                                Text(
                                    text = if (pendingSync > 0) waitingText else "All changes synced",
                                    style = SparkType.body,
                                    color = SparkPalette.OnPage
                                )
                            }
                        }

                        Spacer(Modifier.height(SparkSpacing.rowGap))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(SparkPalette.Line.copy(alpha = 0.75f))
                        )
                        Spacer(Modifier.height(SparkSpacing.contentGap))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Offline library", style = SparkType.meta, color = SparkPalette.OnPageDim)
                                Text(text = cachedText, style = SparkType.body, color = SparkPalette.OnPage)
                            }
                            TextButton(
                                onClick = {
                                    haptics.tick()
                                    showClearDialog = true
                                },
                                enabled = cachedCount > 0,
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(
                                    text = "Clear",
                                    style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (cachedCount > 0) SparkPalette.Amber else SparkPalette.Muted
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(SparkSpacing.rowGap))
                }
            }

            item(key = "logout") {
                TextButton(
                    onClick = {
                        haptics.tick()
                        if (pendingSync > 0) {
                            showLogoutDialog = true
                        } else {
                            onLogout()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Log out",
                        style = SparkType.body.copy(fontWeight = FontWeight.SemiBold),
                        color = SparkPalette.Error
                    )
                }
            }
        }

        SparkModalDialog(
            visible = showClearDialog,
            onDismiss = { showClearDialog = false }
        ) {
            Surface(
                shape = SparkShapes.card,
                color = SparkPalette.Raise2,
                border = BorderStroke(1.dp, SparkPalette.Line)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Clear offline library?",
                        style = SparkType.cardTitle,
                        color = SparkPalette.OnPage
                    )
                    Spacer(Modifier.height(SparkSpacing.contentGap))
                    Text(
                        text = "This removes cached cards from this phone. Changes waiting to sync are kept.",
                        style = SparkType.body,
                        color = SparkPalette.OnPageDim
                    )
                    Spacer(Modifier.height(SparkSpacing.sectionGap))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showClearDialog = false },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Keep cards",
                                style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold),
                                color = SparkPalette.OnPageDim
                            )
                        }
                        Spacer(Modifier.width(SparkSpacing.contentGap))
                        TextButton(
                            onClick = {
                                showClearDialog = false
                                onClearCache()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Clear cards",
                                style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold),
                                color = SparkPalette.Error
                            )
                        }
                    }
                }
            }
        }

        SparkModalDialog(
            visible = showLogoutDialog,
            onDismiss = { showLogoutDialog = false }
        ) {
            Surface(
                shape = SparkShapes.card,
                color = SparkPalette.Raise2,
                border = BorderStroke(1.dp, SparkPalette.Line)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Log out with unsynced changes?",
                        style = SparkType.cardTitle,
                        color = SparkPalette.OnPage
                    )
                    Spacer(Modifier.height(SparkSpacing.contentGap))
                    val pendingLabel = if (pendingSync == 1) {
                        "1 change hasn't synced yet. Logging out will discard unsynced activity on this device."
                    } else {
                        "$pendingSync changes haven't synced yet. Logging out will discard unsynced activity on this device."
                    }
                    Text(
                        text = pendingLabel,
                        style = SparkType.body,
                        color = SparkPalette.OnPageDim
                    )
                    Spacer(Modifier.height(SparkSpacing.sectionGap))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { showLogoutDialog = false },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Cancel",
                                style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold),
                                color = SparkPalette.OnPageDim
                            )
                        }
                        Spacer(Modifier.width(SparkSpacing.contentGap))
                        TextButton(
                            onClick = {
                                showLogoutDialog = false
                                onLogout()
                            },
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Text(
                                text = "Log out anyway",
                                style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold),
                                color = SparkPalette.Error
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShuffleDeckSilhouettes() {
    val transition = rememberInfiniteTransition(label = "shuffleDeckSilhouettes")
    val shift by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 720, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shuffleShift"
    )

    Box(
        modifier = Modifier.size(width = 36.dp, height = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(width = 14.dp, height = 20.dp)
                .graphicsLayer {
                    translationX = -7f + shift * 3f
                    rotationZ = -8f + shift * 4f
                }
                .clip(RoundedCornerShape(4.dp))
                .background(SparkPalette.Raise3)
                .border(1.dp, SparkPalette.Line, RoundedCornerShape(4.dp))
        )
        Box(
            modifier = Modifier
                .size(width = 14.dp, height = 20.dp)
                .graphicsLayer {
                    translationX = 7f - shift * 3f
                    rotationZ = 8f - shift * 4f
                }
                .clip(RoundedCornerShape(4.dp))
                .background(SparkPalette.Raise2)
                .border(1.dp, SparkPalette.Line, RoundedCornerShape(4.dp))
        )
        Box(
            modifier = Modifier
                .size(width = 14.dp, height = 20.dp)
                .graphicsLayer {
                    translationY = -1.5f - kotlin.math.abs(shift) * 1.5f
                }
                .clip(RoundedCornerShape(4.dp))
                .background(SparkPalette.Raise4)
                .border(1.dp, SparkPalette.Amber.copy(alpha = 0.5f), RoundedCornerShape(4.dp))
        )
    }
}

@Composable
private fun DeckRefreshMessage(message: String, color: Color, showCheck: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .padding(top = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (showCheck) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = color
            )
        }
        Text(
            text = message,
            style = SparkType.meta,
            color = color
        )
    }
}

@Composable
private fun DeckStatusMessage(message: String) {
    Text(
        text = message,
        style = SparkType.body,
        color = SparkPalette.OnPageDim,
        maxLines = 3,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun RollingStatNumber(
    value: Int,
    fontSize: TextUnit = 18.sp,
    color: Color = SparkPalette.OnPage
) {
    AnimatedContent(
        targetState = value,
        transitionSpec = {
            (slideInVertically(tween(150)) { it / 4 } + fadeIn(tween(120))) togetherWith
                (slideOutVertically(tween(120)) { -it / 4 } + fadeOut(tween(90)))
        },
        label = "readingStat"
    ) { shownValue ->
        Text(
            text = shownValue.toString(),
            style = SparkType.displaySmall.tabular().copy(
                fontSize = fontSize,
                lineHeight = fontSize * 1.12f,
                fontWeight = FontWeight.Medium
            ),
            color = color
        )
    }
}

@Composable
private fun StatCell(value: Int, label: String, modifier: Modifier = Modifier) {
    val numberColor = if (value == 0) SparkPalette.OnPageDim else SparkPalette.OnPage
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        RollingStatNumber(value = value, fontSize = 18.sp, color = numberColor)
        Text(
            text = label,
            style = SparkType.compactMeta,
            color = SparkPalette.OnPageDim
        )
    }
}

@Composable
private fun RecentRhythmRow(sessionsTotal: Int) {
    val activeDots = sessionsTotal.coerceIn(0, 7)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                contentDescription = "Recent rhythm: $sessionsTotal sessions logged"
            },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Recent rhythm",
            style = SparkType.meta,
            color = SparkPalette.OnPageDim
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            repeat(7) { index ->
                val lit = index < activeDots
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(SparkShapes.pill)
                        .background(if (lit) SparkPalette.Teal else SparkPalette.Raise3)
                        .border(
                            width = 1.dp,
                            color = if (lit) SparkPalette.Teal else SparkPalette.Line.copy(alpha = 0.6f),
                            shape = SparkShapes.pill
                        )
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadingHistoryPanel(
    state: StatsUiState,
    onRetry: () -> Unit
) {
    val isOfflineSnapshot = (state as? StatsUiState.Content)?.isOfflineSnapshot == true
    val isLargeFont = LocalConfiguration.current.fontScale >= 1.5f

    SectionCard(
        title = "Reading history",
        headerTrailing = if (isOfflineSnapshot) {
            { OfflineNotchedTag(text = "On this device") }
        } else null
    ) {
        Spacer(Modifier.height(SparkSpacing.contentGap))
        when (state) {
            StatsUiState.Loading -> Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = SparkPalette.Amber,
                    strokeWidth = 2.dp
                )
                Text(
                    text = "Loading your reading history…",
                    style = SparkType.body.copy(fontSize = 14.sp),
                    color = SparkPalette.OnPageDim
                )
            }

            is StatsUiState.Error -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "Your reading history isn’t available right now.",
                    style = SparkType.body.copy(fontSize = 14.sp),
                    color = SparkPalette.OnPage
                )
                Spacer(Modifier.height(SparkSpacing.labelGap))
                Text(
                    text = state.message,
                    style = SparkType.meta,
                    color = SparkPalette.OnPageDim
                )
                Spacer(Modifier.height(SparkSpacing.labelGap))
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text(
                        text = "Try again",
                        style = SparkType.meta.copy(fontWeight = FontWeight.SemiBold),
                        color = SparkPalette.Amber
                    )
                }
            }

            is StatsUiState.Content -> {
                val data = state.stats
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        RollingStatNumber(
                            value = data.seenTotal,
                            fontSize = 40.sp,
                            color = if (data.seenTotal > 0) SparkPalette.Amber else SparkPalette.OnPageDim
                        )
                        Text(
                            text = if (data.seenTotal == 1) "card read" else "cards read",
                            style = SparkType.body.copy(fontSize = 13.sp),
                            color = SparkPalette.OnPageDim
                        )
                    }
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(42.dp)
                            .background(SparkPalette.Line.copy(alpha = 0.8f))
                    )
                    Column(
                        modifier = Modifier.weight(0.8f),
                        horizontalAlignment = Alignment.End
                    ) {
                        RollingStatNumber(
                            value = data.sessionsTotal,
                            fontSize = 23.sp,
                            color = SparkPalette.OnPage
                        )
                        Text(
                            text = "Sessions",
                            style = SparkType.compactMeta,
                            color = SparkPalette.OnPageDim
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(SparkPalette.Line.copy(alpha = 0.65f))
                )
                Spacer(Modifier.height(14.dp))

                if (isLargeFont) {
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatCell(value = data.savedTotal, label = "Saved")
                        StatCell(value = data.likedTotal, label = "Liked")
                        StatCell(value = data.quizzesDue, label = "Quizzes due")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatCell(
                            value = data.savedTotal,
                            label = "Saved",
                            modifier = Modifier.weight(1f)
                        )
                        StatCell(
                            value = data.likedTotal,
                            label = "Liked",
                            modifier = Modifier.weight(1f)
                        )
                        StatCell(
                            value = data.quizzesDue,
                            label = "Quizzes due",
                            modifier = Modifier.weight(1.25f)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(SparkPalette.Line.copy(alpha = 0.45f))
                )
                Spacer(Modifier.height(12.dp))
                RecentRhythmRow(sessionsTotal = data.sessionsTotal)
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    headerTrailing: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        shape = SparkShapes.card,
        color = SparkPalette.Raise1,
        border = BorderStroke(1.dp, SparkPalette.Line),
        modifier = modifier
            .animateContentSize()
            .fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(SparkSpacing.cardInset)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 32.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = title,
                    style = SparkType.body.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = SparkPalette.OnPage,
                    modifier = Modifier
                        .weight(1f)
                        .semantics { heading() }
                )
                if (headerTrailing != null) {
                    headerTrailing()
                }
            }
            Spacer(Modifier.height(SparkSpacing.contentGap))
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StepperRow(
    label: String,
    value: Int,
    unit: String,
    minimum: Int,
    maximum: Int,
    presets: List<Int>,
    onDelta: (Int) -> Unit
) {
    val haptics = rememberSparkHaptics()
    val isLargeFont = LocalConfiguration.current.fontScale >= 1.5f

    Column(modifier = Modifier.fillMaxWidth()) {
        if (isLargeFont) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = label,
                    style = SparkType.body.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                    color = SparkPalette.OnPage
                )
                StepperControls(
                    label = label,
                    value = value,
                    unit = unit,
                    minimum = minimum,
                    maximum = maximum,
                    onDelta = onDelta
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    style = SparkType.body.copy(fontSize = 14.sp),
                    color = SparkPalette.OnPage,
                    modifier = Modifier.weight(1f)
                )
                StepperControls(
                    label = label,
                    value = value,
                    unit = unit,
                    minimum = minimum,
                    maximum = maximum,
                    onDelta = onDelta
                )
            }
        }

        FlowRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            presets.forEach { preset ->
                val active = value == preset
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(SparkShapes.pill)
                        .sparkPress(
                            onClick = {
                                if (!active) {
                                    haptics.tick()
                                    onDelta(preset - value)
                                }
                            },
                            shape = SparkShapes.pill,
                            role = Role.Button,
                            contentDescription = "Set $label to $preset $unit"
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = SparkShapes.pill,
                        color = if (active) SparkPalette.Forest else SparkPalette.Raise2,
                        border = BorderStroke(
                            1.dp,
                            if (active) SparkPalette.Teal.copy(alpha = 0.55f) else SparkPalette.Line
                        )
                    ) {
                        Text(
                            text = "$preset $unit",
                            style = SparkType.compactMeta.tabular().copy(
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium
                            ),
                            color = if (active) SparkPalette.OnPage else SparkPalette.OnPageDim,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperControls(
    label: String,
    value: Int,
    unit: String,
    minimum: Int,
    maximum: Int,
    onDelta: (Int) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        StepButton(
            symbol = "−",
            description = "Decrease $label",
            enabled = value > minimum,
            onStep = { onDelta(-1) }
        )
        Text(
            text = "$value $unit",
            style = SparkType.body.tabular().copy(fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
            color = SparkPalette.OnPage,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 66.dp)
        )
        StepButton(
            symbol = "+",
            description = "Increase $label",
            enabled = value < maximum,
            onStep = { onDelta(1) }
        )
    }
}

@Composable
private fun StepButton(
    symbol: String,
    description: String,
    enabled: Boolean,
    onStep: () -> Unit
) {
    val haptics = rememberSparkHaptics()
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val currentEnabled by rememberUpdatedState(enabled)
    val currentOnStep by rememberUpdatedState(onStep)

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.92f else 1f,
        animationSpec = SparkMotion.snappySpring,
        label = "stepButtonScale"
    )

    // Hold-to-repeat acceleration: 380ms initial delay -> 95ms -> 55ms.
    LaunchedEffect(isPressed) {
        if (isPressed && currentEnabled) {
            delay(380L)
            var repeats = 0
            while (currentEnabled) {
                haptics.tick()
                currentOnStep()
                repeats++
                delay(if (repeats < 5) 95L else 55L)
            }
        }
    }

    Box(
        modifier = Modifier
            .size(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(SparkShapes.pill)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                contentDescription = description
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button
            ) {
                haptics.tick()
                onStep()
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(SparkShapes.pill)
                .background(if (enabled) SparkPalette.Raise3 else SparkPalette.Raise3.copy(alpha = 0.45f))
                .border(
                    1.dp,
                    if (enabled) SparkPalette.Line else SparkPalette.Line.copy(alpha = 0.4f),
                    SparkShapes.pill
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = symbol,
                style = SparkType.body.copy(fontSize = 19.sp, lineHeight = 22.sp),
                color = if (enabled) SparkPalette.OnPage else SparkPalette.Muted.copy(alpha = 0.6f)
            )
        }
    }
}

private fun CardType.label(): String = when (this) {
    CardType.BOOK_IDEA -> "Book idea"
    CardType.SUMMARY -> "Summary"
    CardType.QUOTE -> "Quote"
    CardType.CONCEPT -> "Concept"
    CardType.QUIZ -> "Quiz"
    CardType.AUDIO -> "Audio"
    CardType.CHALLENGE -> "Challenge"
}

private fun CardType.savedAccent(): Color = when (this) {
    CardType.BOOK_IDEA, CardType.SUMMARY -> SparkPalette.Teal
    CardType.QUOTE -> SparkPalette.Amber
    CardType.CONCEPT -> SparkPalette.Teal
    CardType.QUIZ -> SparkPalette.Clay
    CardType.AUDIO -> SparkPalette.Amber
    CardType.CHALLENGE -> SparkPalette.Sand
}

private fun Card.sourceLabel(): String = when {
    source.startsWith("Wikipedia", ignoreCase = true) -> "Wikipedia"
    source.startsWith("ebook", ignoreCase = true) -> "Project Gutenberg"
    source.startsWith("Bartlett", ignoreCase = true) -> "Bartlett’s Quotations"
    else -> source.take(30)
}

private fun titleOf(bookLine: String): String {
    val parts = bookLine.split("—", "·").map { it.trim() }.filter { it.isNotEmpty() }
    return parts.firstOrNull() ?: bookLine
}

private fun authorOf(bookLine: String): String {
    val parts = bookLine.split("—", "·").map { it.trim() }.filter { it.isNotEmpty() }
    return if (parts.size >= 2) parts.last() else bookLine
}
