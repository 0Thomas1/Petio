package dev.thomascheng.petio.petio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.thomascheng.petio.petio.domain.models.Pet
import dev.thomascheng.petio.petio.ui.components.CalendarDayItem
import dev.thomascheng.petio.petio.ui.components.PetioCalendarStrip
import dev.thomascheng.petio.petio.ui.components.PetioFitnessRings
import dev.thomascheng.petio.petio.ui.components.PetioNeedsAttentionCard
import dev.thomascheng.petio.petio.ui.components.PetioQuickActionRow
import dev.thomascheng.petio.petio.ui.components.PetioTimelineItem
import dev.thomascheng.petio.petio.ui.components.TimelineEventItem
import dev.thomascheng.petio.petio.ui.sheets.LogActivityBottomSheet
import dev.thomascheng.petio.petio.ui.sheets.LogBathroomBottomSheet
import dev.thomascheng.petio.petio.ui.sheets.LogMealBottomSheet
import dev.thomascheng.petio.petio.ui.sheets.LogMoodBottomSheet
import dev.thomascheng.petio.petio.ui.theme.PetioTheme
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    activePet: Pet?,
    timelineEvents: List<TimelineEventItem> = emptyList(),
    totalActivityMins: Int = 0,
    totalMealsLogged: Int = 0,
    activityProgress: Float = 0.67f,
    nutritionProgress: Float = 0.50f,
    careProgress: Float = 1.0f,
    urgentAlertTitle: String? = "Heartworm Chewable Due",
    urgentAlertSubtitle: String? = "Scheduled today at 10:00 AM",
    isRefreshing: Boolean = false,
    onRefresh: () -> Unit = {},
    onUrgentAction: () -> Unit = {},
    onDeleteTimelineEvent: (String) -> Unit = {},
    onLogMeal: (foodType: String, portion: Double, unit: String, appetite: String, date: String) -> Unit = { _, _, _, _, _ -> },
    onLogActivity: (type: String, minutes: Int, notes: String?, date: String) -> Unit = { _, _, _, _ -> },
    onLogBathroom: (type: String, stoolScore: String?, hasAbnormality: Boolean, date: String) -> Unit = { _, _, _, _ -> },
    onLogMood: (energy: String, mood: String, date: String) -> Unit = { _, _, _ -> }
) {
    val colors = PetioTheme.colors
    val targetMins = activePet?.activityGoalMins ?: 45
    val targetMeals = activePet?.dailyMeals ?: 2

    // Dynamic Today's Date
    val todayDate = remember {
        Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).date
    }
    var selectedDate by remember { mutableStateOf(todayDate.toString()) }
    var selectedCategory by remember { mutableStateOf("All") }

    var showMealSheet by remember { mutableStateOf(false) }
    var showActivitySheet by remember { mutableStateOf(false) }
    var showBathroomSheet by remember { mutableStateOf(false) }
    var showMoodSheet by remember { mutableStateOf(false) }

    // Dynamic 7-day strip from today backwards
    val days = remember(todayDate, timelineEvents, activePet) {
        val targetM = (activePet?.dailyMeals ?: 2).toFloat()
        val targetA = (activePet?.activityGoalMins ?: 45).toFloat()
        (6 downTo 0).map { daysAgo ->
            val date = todayDate.minus(DatePeriod(days = daysAgo))
            val dateStr = date.toString()
            val dayOfWeekShort = date.dayOfWeek.name.take(3).lowercase().replaceFirstChar { it.uppercase() }
            val dayOfMonth = date.dayOfMonth.toString()
            val isToday = (daysAgo == 0)

            val dayMealsCount = timelineEvents.count { it.date == dateStr && it.category == "meal" }
            val dayWalkMins = timelineEvents.filter { it.date == dateStr && it.category == "activity" }
                .sumOf { event ->
                    event.tags.find { it.endsWith("m") }?.removeSuffix("m")?.toIntOrNull() ?: 0
                }
            val mealProgress = if (targetM > 0) (dayMealsCount / targetM).coerceIn(0f, 1f) else 0f
            val actProgress = if (targetA > 0) (dayWalkMins / targetA).coerceIn(0f, 1f) else 0f
            val avgCompletion = (((mealProgress + actProgress) / 2f) * 100f).toInt()

            CalendarDayItem(
                dateString = dateStr,
                dayOfWeekShort = dayOfWeekShort,
                dayOfMonth = dayOfMonth,
                isToday = isToday,
                completionPercent = avgCompletion
            )
        }
    }

    val categories = listOf("All", "Meals", "Walks", "Potty", "Mood")

    // Filter events STRICTLY for the selected date
    val dayEvents = remember(selectedDate, timelineEvents) {
        timelineEvents.filter { it.date == selectedDate }
    }

    val filteredEvents = if (selectedCategory == "All") {
        dayEvents
    } else {
        dayEvents.filter {
            when (selectedCategory) {
                "Meals" -> it.category == "meal"
                "Walks" -> it.category == "activity"
                "Potty" -> it.category == "bathroom"
                "Mood" -> it.category == "mood"
                else -> true
            }
        }
    }

    // Dynamic calculation of rings for the selected day
    val selectedDayMeals = dayEvents.count { it.category == "meal" }
    val selectedDayMins = dayEvents.filter { it.category == "activity" }
        .sumOf { event ->
            event.tags.find { it.endsWith("m") }?.removeSuffix("m")?.toIntOrNull() ?: 0
        }
    val dayActivityProgress = if (targetMins > 0) (selectedDayMins.toFloat() / targetMins.toFloat()).coerceIn(0f, 1f) else 0f
    val dayNutritionProgress = if (targetMeals > 0) (selectedDayMeals.toFloat() / targetMeals.toFloat()).coerceIn(0f, 1f) else 0f

    val isViewingPastDay = selectedDate != todayDate.toString()
    val contextualBanner = if (isViewingPastDay) "Logging for $selectedDate" else null

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(horizontal = 16.dp)
        ) {
        // Warm Greeting Banner
        item {
            Column(modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)) {
                Text(
                    text = "Welcome to ${activePet?.name ?: "Pet"}'s Day 🐾",
                    style = PetioTheme.typography.title.copy(fontSize = 18.sp),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isViewingPastDay) "Viewing historical records for $selectedDate" else "Track meals, walks, and wellness milestones.",
                    style = PetioTheme.typography.caption,
                    color = if (isViewingPastDay) colors.careBlue else colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
        }

        // 1. Calendar 7-Day Strip
        item {
            PetioCalendarStrip(
                days = days,
                selectedDate = selectedDate,
                onDateSelected = { selectedDate = it }
            )
        }

        // 2. High-Priority Alert Banner (if applicable)
        if (urgentAlertTitle != null && !isViewingPastDay) {
            item {
                Spacer(modifier = Modifier.height(6.dp))
                PetioNeedsAttentionCard(
                    title = urgentAlertTitle,
                    subtitle = urgentAlertSubtitle ?: "",
                    actionLabel = "Mark Taken",
                    onAction = onUrgentAction
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        // 3. Apple-style Fitness Rings Card (calculated for selectedDate)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(colors.surface)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(20.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isViewingPastDay) "Wellness for $selectedDate" else "Daily Wellness Rings",
                        style = PetioTheme.typography.headline.copy(fontSize = 16.sp),
                        color = colors.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    RingLegendRow(
                        color = colors.activityGreen,
                        label = "Activity",
                        value = "$selectedDayMins / ${targetMins}m"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    RingLegendRow(
                        color = colors.nutritionAmber,
                        label = "Nutrition",
                        value = "$selectedDayMeals / $targetMeals meals"
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    RingLegendRow(
                        color = colors.careBlue,
                        label = "Care & Meds",
                        value = if (careProgress >= 1f) "All Completed" else "1 Due"
                    )
                }

                PetioFitnessRings(
                    activityProgress = dayActivityProgress,
                    nutritionProgress = dayNutritionProgress,
                    careProgress = careProgress
                )
            }
        }

        // 4. Quick Action Row
        item {
            Spacer(modifier = Modifier.height(12.dp))
            PetioQuickActionRow(
                onMealClick = { showMealSheet = true },
                onWalkClick = { showActivitySheet = true },
                onBathroomClick = { showBathroomSheet = true },
                onMoodClick = { showMoodSheet = true }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        // 5. Category Filter Row
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                items(categories) { category ->
                    val isSelected = category == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) colors.textPrimary else colors.surface)
                            .border(1.dp, colors.cardBorder, RoundedCornerShape(16.dp))
                            .clickable { selectedCategory = category }
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = category,
                            style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = if (isSelected) colors.surface else colors.textSecondary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // 6. Timeline Stream Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (selectedDate == todayDate.toString()) "Today's Activity" else "Activity for $selectedDate",
                    style = PetioTheme.typography.title.copy(fontSize = 17.sp),
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${filteredEvents.size} logged",
                    style = PetioTheme.typography.caption,
                    color = colors.textSecondary
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // 7. Timeline Items or Empty State
        if (filteredEvents.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = "🐾", fontSize = 32.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (isViewingPastDay) "No activities logged on $selectedDate" else "No activities logged today",
                            style = PetioTheme.typography.headline.copy(fontSize = 15.sp),
                            color = colors.textPrimary
                        )
                        Text(
                            text = "Tap any quick action above to record meals, walks, or potty.",
                            style = PetioTheme.typography.caption,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        } else {
            items(filteredEvents) { event ->
                PetioTimelineItem(
                    event = event,
                    onDeleteClick = onDeleteTimelineEvent
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

    // Modal Bottom Sheets (with contextual date banner)
    if (showMealSheet) {
        LogMealBottomSheet(
            onDismiss = { showMealSheet = false },
            contextualDateBanner = contextualBanner,
            onSaveMeal = { food, portion, unit, appetite ->
                onLogMeal(food, portion, unit, appetite, selectedDate)
                showMealSheet = false
            }
        )
    }

    if (showActivitySheet) {
        LogActivityBottomSheet(
            onDismiss = { showActivitySheet = false },
            contextualDateBanner = contextualBanner,
            onSaveActivity = { type, mins, notes ->
                onLogActivity(type, mins, notes, selectedDate)
                showActivitySheet = false
            }
        )
    }

    if (showBathroomSheet) {
        LogBathroomBottomSheet(
            onDismiss = { showBathroomSheet = false },
            contextualDateBanner = contextualBanner,
            onSaveBathroom = { type, score, abnormal ->
                onLogBathroom(type, score, abnormal, selectedDate)
                showBathroomSheet = false
            }
        )
    }

    if (showMoodSheet) {
        LogMoodBottomSheet(
            onDismiss = { showMoodSheet = false },
            contextualDateBanner = contextualBanner,
            onSaveMood = { energy, mood ->
                onLogMood(energy, mood, selectedDate)
                showMoodSheet = false
            }
        )
    }
}

@Composable
private fun RingLegendRow(color: Color, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .padding(end = 8.dp)
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$label: ",
            style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Medium),
            color = PetioTheme.colors.textSecondary
        )
        Text(
            text = value,
            style = PetioTheme.typography.caption.copy(fontWeight = FontWeight.Bold),
            color = PetioTheme.colors.textPrimary
        )
    }
}
