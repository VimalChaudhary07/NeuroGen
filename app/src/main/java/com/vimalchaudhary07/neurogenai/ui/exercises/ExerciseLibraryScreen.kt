package com.vimalchaudhary07.neurogenai.ui.exercises

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults.SecondaryIndicator
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

private val Purple = Color(0xFF7B5EA7)
private val Teal = Color(0xFF4A9B8E)
private val NeutralGray = Color(0xFF8B8B9E)
private val Gold = Color(0xFFFFB800)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseLibraryScreen(
    currentMoodScore: Int = 5,
    currentEmotions: List<String> = emptyList(),
    userConditions: List<String> = emptyList(),
    modifier: Modifier = Modifier,
) {
    val pagerState = rememberPagerState(pageCount = { 2 })
    val coroutineScope = rememberCoroutineScope()
    val tabs = listOf("✨ For You", "🫀 Body Map")
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp
    val hPad: Dp = when {
        screenWidthDp > 840.dp -> 48.dp
        screenWidthDp > 600.dp -> 32.dp
        else -> 20.dp
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Header gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(Purple.copy(alpha = 0.13f), Color.Transparent),
                    ),
                )
                .padding(horizontal = hPad, vertical = 18.dp),
        ) {
            Column {
                Text(
                    text = "Exercise Library",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = Purple,
                )
                Text(
                    text = "Mind & body exercises personalised for you",
                    fontSize = 14.sp,
                    color = NeutralGray,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }

        TabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = Color.Transparent,
            contentColor = Purple,
            indicator = { tabPositions ->
                if (pagerState.currentPage < tabPositions.size) {
                    SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[pagerState.currentPage]),
                        color = Purple,
                    )
                }
            },
        ) {
            tabs.forEachIndexed { index, title ->
                Tab(
                    selected = pagerState.currentPage == index,
                    onClick = { coroutineScope.launch { pagerState.animateScrollToPage(index) } },
                    text = {
                        Text(
                            text = title,
                            fontWeight = if (pagerState.currentPage == index) FontWeight.SemiBold else FontWeight.Normal,
                            fontSize = 15.sp,
                        )
                    },
                )
            }
        }

        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            when (page) {
                0 -> RecommendedTab(
                    moodScore = currentMoodScore,
                    emotions = currentEmotions,
                    conditions = userConditions,
                    hPad = hPad,
                )
                1 -> BodyMapTab(hPad = hPad)
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Tab 1 — Recommended
// ──────────────────────────────────────────────────────────────

@Composable
private fun RecommendedTab(
    moodScore: Int,
    emotions: List<String>,
    conditions: List<String>,
    hPad: Dp,
) {
    val recommended = remember(moodScore, emotions, conditions) {
        getRecommendedExercises(moodScore, emotions, conditions)
    }
    val remaining = remember(recommended) {
        EXERCISE_CATALOGUE.filter { ex -> recommended.none { it.id == ex.id } }
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = hPad,
            end = hPad,
            top = 12.dp,
            bottom = 40.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { MoodBanner(moodScore) }
        items(recommended, key = { it.id }) { ExerciseCard(it) }
        if (remaining.isNotEmpty()) {
            item {
                Text(
                    text = "All Exercises",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Purple,
                    modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
                )
            }
            items(remaining, key = { "all_${it.id}" }) { ExerciseCard(it) }
        }
    }
}

@Composable
private fun MoodBanner(moodScore: Int) {
    val (emoji, msg) = when {
        moodScore <= 3 -> "💙" to "Gentle, restorative exercises chosen for low mood"
        moodScore <= 6 -> "🌿" to "Exercises to help you feel balanced and grounded"
        else -> "⚡" to "You're doing well! These will amplify your energy"
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = Purple.copy(alpha = 0.08f)),
        shape = RoundedCornerShape(12.dp),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(text = emoji, fontSize = 24.sp)
            Text(text = msg, fontSize = 13.sp, color = Purple, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ExerciseCard(exercise: Exercise) {
    var expanded by remember { mutableStateOf(false) }
    val context = LocalContext.current

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Title row
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Purple.copy(alpha = 0.1f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(text = exercise.category.emoji, fontSize = 20.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exercise.name,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(exercise.category.label, fontSize = 12.sp, color = Purple)
                        Text("·", fontSize = 12.sp, color = NeutralGray)
                        Text("${exercise.durationMinutes} min", fontSize = 12.sp, color = NeutralGray)
                        Text("·", fontSize = 12.sp, color = NeutralGray)
                        // Difficulty dots
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            repeat(3) { i ->
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .background(
                                            if (i < exercise.difficulty) Teal else NeutralGray.copy(alpha = 0.3f),
                                            CircleShape,
                                        ),
                                )
                            }
                        }
                    }
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = if (expanded) "Collapse" else "Expand",
                        tint = NeutralGray,
                    )
                }
            }

            // Description
            Text(
                text = exercise.description,
                fontSize = 13.sp,
                color = NeutralGray,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 8.dp),
                maxLines = if (expanded) Int.MAX_VALUE else 2,
                overflow = TextOverflow.Ellipsis,
            )

            // Mood target chips
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                exercise.moodTargets.take(3).forEach { target ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Teal.copy(alpha = 0.12f),
                    ) {
                        Text(
                            text = target.label,
                            fontSize = 11.sp,
                            color = Teal,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            // Expanded detail
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "How to do it:",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = Purple,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )
                    exercise.steps.forEachIndexed { idx, step ->
                        Row(
                            modifier = Modifier.padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .background(Purple, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    fontSize = 10.sp,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = step,
                                fontSize = 13.sp,
                                lineHeight = 18.sp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Benefits card
                    Spacer(Modifier.height(8.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Gold.copy(alpha = 0.08f)),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        Text(
                            text = "✨ ${exercise.benefits}",
                            fontSize = 12.sp,
                            color = Color(0xFFB8860B),
                            fontStyle = FontStyle.Italic,
                            modifier = Modifier.padding(10.dp),
                        )
                    }

                    // YouTube button
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(exercise.youtubeUrl()))
                            context.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFCC0000)),
                        border = BorderStroke(1.dp, Color(0xFFCC0000).copy(alpha = 0.5f)),
                    ) {
                        Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Watch on YouTube", fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}

// ──────────────────────────────────────────────────────────────
// Tab 2 — Body Map
// ──────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BodyMapTab(hPad: Dp) {
    var selectedRegion by remember { mutableStateOf<BodyRegion?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val coroutineScope = rememberCoroutineScope()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp.dp

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = hPad, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Tap a body area to see targeted exercises",
            fontSize = 14.sp,
            color = NeutralGray,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(bottom = 20.dp),
        )

        // Body map silhouette + interactive zones
        val mapMaxWidth = minOf(screenWidthDp - hPad * 2, 360.dp)
        Box(
            modifier = Modifier.widthIn(max = mapMaxWidth),
            contentAlignment = Alignment.TopCenter,
        ) {
            BodyZoneGrid(onRegionClick = { region ->
                selectedRegion = region
                coroutineScope.launch { sheetState.show() }
            })
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "16 exercises across all body regions",
            fontSize = 12.sp,
            color = NeutralGray,
            textAlign = TextAlign.Center,
        )
    }

    // Bottom sheet showing exercises for chosen region
    if (selectedRegion != null) {
        ModalBottomSheet(
            onDismissRequest = {
                selectedRegion = null
                coroutineScope.launch { sheetState.hide() }
            },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            val region = selectedRegion!!
            val exercises = EXERCISE_CATALOGUE.filter { region in it.bodyRegions }

            Column(modifier = Modifier.padding(bottom = 40.dp)) {
                // Sheet header
                Row(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(text = region.emoji, fontSize = 28.sp)
                    Column {
                        Text(
                            text = region.label,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = Purple,
                        )
                        Text(
                            text = "${exercises.size} exercise${if (exercises.size != 1) "s" else ""} available",
                            fontSize = 13.sp,
                            color = NeutralGray,
                        )
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(horizontal = 20.dp))
                Spacer(Modifier.height(8.dp))

                if (exercises.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(40.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "No targeted exercises for this area yet.\nCheck the 'For You' tab!",
                            textAlign = TextAlign.Center,
                            color = NeutralGray,
                            fontSize = 14.sp,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        exercises.forEach { exercise -> ExerciseCard(exercise) }
                        Spacer(Modifier.height(8.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun BodyZoneGrid(onRegionClick: (BodyRegion) -> Unit) {
    val regionColors = mapOf(
        BodyRegion.HEAD to Color(0xFF7B5EA7),
        BodyRegion.NECK to Color(0xFF4A9B8E),
        BodyRegion.CHEST to Color(0xFF5B8ED6),
        BodyRegion.ARMS to Color(0xFFE8A838),
        BodyRegion.BACK to Color(0xFF6DBF67),
        BodyRegion.CORE to Color(0xFFD95F5F),
        BodyRegion.LEGS to Color(0xFF7DC4B8),
        BodyRegion.FEET to Color(0xFF8B8B9E),
        BodyRegion.FULL_BODY to Color(0xFF7B5EA7),
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // HEAD (top, centered)
        BodyZoneButton(BodyRegion.HEAD, regionColors[BodyRegion.HEAD]!!, Modifier.fillMaxWidth(0.55f), onRegionClick)

        // NECK
        BodyZoneButton(BodyRegion.NECK, regionColors[BodyRegion.NECK]!!, Modifier.fillMaxWidth(0.65f), onRegionClick)

        // CHEST + BACK (side by side)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BodyZoneButton(BodyRegion.CHEST, regionColors[BodyRegion.CHEST]!!, Modifier.weight(1f), onRegionClick)
            BodyZoneButton(BodyRegion.BACK, regionColors[BodyRegion.BACK]!!, Modifier.weight(1f), onRegionClick)
        }

        // ARMS + CORE (side by side)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            BodyZoneButton(BodyRegion.ARMS, regionColors[BodyRegion.ARMS]!!, Modifier.weight(1f), onRegionClick)
            BodyZoneButton(BodyRegion.CORE, regionColors[BodyRegion.CORE]!!, Modifier.weight(1f), onRegionClick)
        }

        // LEGS
        BodyZoneButton(BodyRegion.LEGS, regionColors[BodyRegion.LEGS]!!, Modifier.fillMaxWidth(0.65f), onRegionClick)

        // FEET
        BodyZoneButton(BodyRegion.FEET, regionColors[BodyRegion.FEET]!!, Modifier.fillMaxWidth(0.55f), onRegionClick)

        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = NeutralGray.copy(alpha = 0.2f))
        Spacer(Modifier.height(4.dp))

        // FULL BODY (wide)
        BodyZoneButton(BodyRegion.FULL_BODY, regionColors[BodyRegion.FULL_BODY]!!, Modifier.fillMaxWidth(), onRegionClick)
    }
}

@Composable
private fun BodyZoneButton(
    region: BodyRegion,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: (BodyRegion) -> Unit,
) {
    val exerciseCount = EXERCISE_CATALOGUE.count { region in it.bodyRegions }
    Surface(
        modifier = modifier.clickable { onClick(region) },
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(text = region.emoji, fontSize = 16.sp)
            Spacer(Modifier.width(8.dp))
            Column {
                Text(text = region.label, fontSize = 13.sp, color = color, fontWeight = FontWeight.SemiBold)
                if (exerciseCount > 0) {
                    Text(text = "$exerciseCount exercise${if (exerciseCount != 1) "s" else ""}", fontSize = 10.sp, color = color.copy(alpha = 0.7f))
                }
            }
        }
    }
}
