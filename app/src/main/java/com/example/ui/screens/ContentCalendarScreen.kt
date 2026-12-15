package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Campaign
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.KolCollaborator
import com.example.data.repository.StrategyPlaybookEngine
import com.example.ui.UiState
import com.example.ui.components.BadgeTone
import com.example.ui.components.CreatifiesCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.Burgundy
import com.example.ui.theme.BurgundySoft
import com.example.ui.theme.Cream
import com.example.ui.theme.CreamOutline
import com.example.ui.theme.CreamSurfaceCard
import com.example.ui.theme.CreamSurfaceMuted
import com.example.ui.theme.DarkChocolate
import com.example.ui.theme.DarkChocolateMuted
import com.example.ui.theme.LightBlue
import com.example.ui.theme.PlayfairDisplayFamily
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class CalendarViewMode(val label: String) {
  MONTH("Month"),
  WEEK("Week"),
  LIST("List"),
}

@Composable
fun ContentCalendarScreen(
  contentsState: UiState<List<ContentItem>>,
  campaignsState: UiState<List<Campaign>>,
  kolsState: UiState<List<KolCollaborator>>,
  onSaveContent: (ContentItem) -> Unit,
  onDeleteContent: (String) -> Unit,
) {
  val contents = (contentsState as? UiState.Success)?.data.orEmpty()
  val campaigns = (campaignsState as? UiState.Success)?.data.orEmpty()
  val kols = (kolsState as? UiState.Success)?.data.orEmpty()

  var viewMode by remember { mutableStateOf(CalendarViewMode.MONTH) }
  var currentMonth by remember { mutableStateOf(YearMonth.now()) }
  var selectedDate by remember { mutableStateOf(LocalDate.now()) }
  var statusFilter by remember { mutableStateOf<ContentStatus?>(null) }
  var showFilterMenu by remember { mutableStateOf(false) }

  var editingContent by remember { mutableStateOf<ContentItem?>(null) }
  var showEditor by remember { mutableStateOf(false) }

  val dateFmt = remember { DateTimeFormatter.ISO_LOCAL_DATE }
  val selectedDateStr = selectedDate.format(dateFmt)

  val filteredContents =
    remember(contents, statusFilter) {
      val base =
        if (statusFilter == null) contents
        else contents.filter { it.status == statusFilter?.name }
      base.sortedBy { it.publishDate }
    }

  val reminders = remember(contents) { StrategyPlaybookEngine.upcomingReminders(contents) }

  val visibleListContents =
    remember(filteredContents, viewMode, selectedDateStr) {
      when (viewMode) {
        CalendarViewMode.LIST -> filteredContents
        CalendarViewMode.WEEK -> {
          val weekStart = selectedDate.with(DayOfWeek.SUNDAY).let {
            if (it.isAfter(selectedDate)) it.minusWeeks(1) else it
          }
          val weekEnd = weekStart.plusDays(6)
          val inWeek = filteredContents.filter { item ->
            val d = runCatching { LocalDate.parse(item.publishDate, dateFmt) }.getOrNull()
            d != null && !d.isBefore(weekStart) && !d.isAfter(weekEnd)
          }
          inWeek.ifEmpty { filteredContents }
        }
        CalendarViewMode.MONTH -> {
          val onDate = filteredContents.filter { it.publishDate == selectedDateStr }
          onDate.ifEmpty { filteredContents }
        }
      }
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Content Calendar",
            fontFamily = PlayfairDisplayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 28.sp,
            color = Burgundy,
          )
          Box {
            IconButton(
              onClick = { showFilterMenu = true },
              modifier = Modifier.testTag("calendar_filter_btn"),
            ) {
              Icon(Icons.Outlined.Tune, contentDescription = "Filter by Status", tint = Burgundy)
            }
            DropdownMenu(expanded = showFilterMenu, onDismissRequest = { showFilterMenu = false }) {
              DropdownMenuItem(
                text = { Text("All Statuses") },
                onClick = {
                  statusFilter = null
                  showFilterMenu = false
                },
              )
              ContentStatus.entries.forEach { st ->
                DropdownMenuItem(
                  text = { Text(st.label) },
                  onClick = {
                    statusFilter = st
                    showFilterMenu = false
                  },
                )
              }
            }
          }
        }
      }

      // Segmented Month / Week / List selector (Reference 2)
      item {
        Surface(
          shape = RoundedCornerShape(50),
          color = CreamSurfaceMuted,
          border = BorderStroke(1.dp, CreamOutline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(modifier = Modifier.padding(4.dp)) {
            CalendarViewMode.entries.forEach { mode ->
              val selected = viewMode == mode
              Surface(
                shape = RoundedCornerShape(50),
                color = if (selected) Burgundy else CreamSurfaceMuted,
                modifier =
                  Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .clickable { viewMode = mode }
                    .testTag("calendar_mode_${mode.name.lowercase()}"),
              ) {
                Text(
                  text = mode.label,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = if (selected) Cream else DarkChocolate,
                  textAlign = TextAlign.Center,
                  modifier = Modifier.padding(vertical = 10.dp),
                )
              }
            }
          }
        }
      }

      // Automatic Reminder Banner
      if (reminders.isNotEmpty()) {
        item {
          Surface(
            color = LightBlue.copy(alpha = 0.72f),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(14.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(
                imageVector = Icons.Outlined.NotificationsActive,
                contentDescription = null,
                tint = Burgundy,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Text(
                text = "${reminders.size} upcoming deadline or scheduled post reminder(s) within 48h.",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = DarkChocolate,
              )
            }
          }
        }
      }

      // Calendar Grid (Month or Week)
      if (viewMode == CalendarViewMode.MONTH) {
        item {
          CreatifiesCard {
            Column(modifier = Modifier.padding(16.dp)) {
              // Month Header
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                  Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Month", tint = DarkChocolate)
                }
                Text(
                  text = "${currentMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${currentMonth.year}",
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = DarkChocolate,
                )
                IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                  Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Month", tint = DarkChocolate)
                }
              }
              Spacer(modifier = Modifier.height(6.dp))
              // Weekday Headers
              Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat").forEach { day ->
                  Text(
                    text = day,
                    style = MaterialTheme.typography.labelSmall,
                    color = DarkChocolateMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                  )
                }
              }
              Spacer(modifier = Modifier.height(8.dp))

              val firstDay = currentMonth.atDay(1)
              val startOffset = firstDay.dayOfWeek.value % 7 // Sun=0..Sat=6
              val daysInMonth = currentMonth.lengthOfMonth()
              val totalCells = ((startOffset + daysInMonth + 6) / 7) * 7
              val rows = totalCells / 7

              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until rows) {
                  Row(modifier = Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                      val cellIndex = r * 7 + c
                      val dayNum = cellIndex - startOffset + 1
                      val inMonth = dayNum in 1..daysInMonth
                      val date =
                        when {
                          dayNum < 1 -> currentMonth.minusMonths(1).let {
                            it.atDay(it.lengthOfMonth() + dayNum)
                          }
                          dayNum > daysInMonth -> currentMonth.plusMonths(1).atDay(dayNum - daysInMonth)
                          else -> currentMonth.atDay(dayNum)
                        }
                      val dStr = date.format(dateFmt)
                      val dayItems = filteredContents.filter { it.publishDate == dStr }
                      val isSelected = date == selectedDate

                      Box(
                        modifier =
                          Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(CircleShape)
                            .background(if (isSelected) Burgundy else CreamSurfaceCard)
                            .clickable {
                              selectedDate = date
                              if (!inMonth) currentMonth = YearMonth.from(date)
                            },
                        contentAlignment = Alignment.Center,
                      ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                          Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color =
                              when {
                                isSelected -> Cream
                                inMonth -> DarkChocolate
                                else -> DarkChocolateMuted.copy(alpha = 0.45f)
                              },
                          )
                          if (dayItems.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                              dayItems.take(3).forEach { ci ->
                                val dotColor =
                                  when (ContentStatus.fromRaw(ci.status)) {
                                    ContentStatus.DRAFT -> LightBlue
                                    ContentStatus.SCHEDULED -> if (isSelected) Cream else Burgundy
                                    ContentStatus.PUBLISHED -> if (isSelected) Cream else DarkChocolate
                                    ContentStatus.NEEDS_REVISION -> BurgundySoft
                                  }
                                Box(
                                  modifier =
                                    Modifier
                                      .size(5.dp)
                                      .clip(CircleShape)
                                      .background(dotColor),
                                )
                              }
                            }
                          }
                        }
                      }
                    }
                  }
                }
              }

              Spacer(modifier = Modifier.height(10.dp))
              // Legend matching Reference 2
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
              ) {
                LegendDot("Draft", LightBlue)
                LegendDot("Scheduled", Burgundy)
                LegendDot("Published", DarkChocolate)
              }
            }
          }
        }
      } else if (viewMode == CalendarViewMode.WEEK) {
        item {
          val weekStart = selectedDate.with(DayOfWeek.SUNDAY).let {
            if (it.isAfter(selectedDate)) it.minusWeeks(1) else it
          }
          CreatifiesCard {
            Column(modifier = Modifier.padding(14.dp)) {
              Text(
                text = "Week of ${weekStart.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DarkChocolate,
              )
              Spacer(modifier = Modifier.height(10.dp))
              LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items((0..6).map { weekStart.plusDays(it.toLong()) }) { day ->
                  val isSel = day == selectedDate
                  val hasPosts = filteredContents.any { it.publishDate == day.format(dateFmt) }
                  Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSel) Burgundy else CreamSurfaceMuted,
                    modifier = Modifier.clickable { selectedDate = day },
                  ) {
                    Column(
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                      Text(
                        text = day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSel) Cream else DarkChocolateMuted,
                      )
                      Text(
                        text = day.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSel) Cream else DarkChocolate,
                      )
                      if (hasPosts) {
                        Box(
                          modifier =
                            Modifier
                              .padding(top = 4.dp)
                              .size(6.dp)
                              .clip(CircleShape)
                              .background(if (isSel) Cream else Burgundy),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Upcoming Content Heading
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (viewMode == CalendarViewMode.MONTH && filteredContents.any { it.publishDate == selectedDateStr }) {
              "Content on ${selectedDate.format(DateTimeFormatter.ofPattern("MMM d"))}"
            } else {
              "Upcoming Content"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = DarkChocolate,
          )
          if (statusFilter != null) {
            TextButton(onClick = { statusFilter = null }) {
              Text("Clear filter", color = Burgundy)
            }
          }
        }
      }

      if (visibleListContents.isEmpty()) {
        item {
          CreatifiesCard {
            Column(modifier = Modifier.padding(20.dp)) {
              Text(
                text = "No Scheduled Content Yet",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DarkChocolate,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Tap + Add Content below to schedule Instagram, TikTok, or YouTube posts for your campaigns.",
                style = MaterialTheme.typography.bodySmall,
                color = DarkChocolateMuted,
              )
            }
          }
        }
      } else {
        items(visibleListContents, key = { it.id }) { item ->
          ContentCalendarRow(
            item = item,
            onClick = {
              editingContent = item
              showEditor = true
            },
          )
        }
      }

      // + Add Content Button (Reference 2)
      item {
        Button(
          onClick = {
            editingContent =
              ContentItem(
                publishDate = selectedDateStr,
                publishTime = "10:00",
                platform = "Instagram",
                format = "Instagram Reels",
                status = ContentStatus.SCHEDULED.name,
              )
            showEditor = true
          },
          shape = RoundedCornerShape(50),
          colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
          modifier =
            Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("add_content_btn"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
          Spacer(modifier = Modifier.width(6.dp))
          Text("Add Content", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
      }

      item { Spacer(modifier = Modifier.height(14.dp)) }
    }
  }

  if (showEditor && editingContent != null) {
    ContentEditorDialog(
      initial = editingContent!!,
      campaigns = campaigns,
      kols = kols,
      onDismiss = { showEditor = false },
      onSave = { saved ->
        onSaveContent(saved)
        showEditor = false
      },
      onDelete = { id ->
        onDeleteContent(id)
        showEditor = false
      },
    )
  }
}

@Composable
private fun LegendDot(label: String, color: androidx.compose.ui.graphics.Color) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
    Spacer(modifier = Modifier.width(6.dp))
    Text(text = label, style = MaterialTheme.typography.labelSmall, color = DarkChocolateMuted)
  }
}

@Composable
private fun ContentCalendarRow(
  item: ContentItem,
  onClick: () -> Unit,
) {
  val status = ContentStatus.fromRaw(item.status)
  val badgeTone =
    when (status) {
      ContentStatus.SCHEDULED -> BadgeTone.BURGUNDY_FILLED
      ContentStatus.DRAFT -> BadgeTone.LIGHT_BLUE
      ContentStatus.PUBLISHED -> BadgeTone.DARK_CHOCOLATE
      ContentStatus.NEEDS_REVISION -> BadgeTone.BURGUNDY_SOFT
    }
  CreatifiesCard(
    modifier = Modifier.clickable(onClick = onClick).testTag("content_row_${item.id}"),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(LightBlue),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = item.platform.take(2).uppercase(),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = DarkChocolate,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.format.ifBlank { item.platform },
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = DarkChocolate,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${item.title} • ${item.publishDate}",
          style = MaterialTheme.typography.bodySmall,
          color = DarkChocolateMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      StatusPill(text = status.label, tone = badgeTone)
      Spacer(modifier = Modifier.width(4.dp))
      Icon(Icons.Default.ChevronRight, contentDescription = "Edit Content", tint = DarkChocolateMuted)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ContentEditorDialog(
  initial: ContentItem,
  campaigns: List<Campaign>,
  kols: List<KolCollaborator>,
  onDismiss: () -> Unit,
  onSave: (ContentItem) -> Unit,
  onDelete: (String) -> Unit,
) {
  val isNew = initial.id.isBlank()
  var title by remember { mutableStateOf(initial.title) }
  var description by remember { mutableStateOf(initial.description ?: "") }
  var platform by remember { mutableStateOf(initial.platform.ifBlank { "Instagram" }) }
  var format by remember { mutableStateOf(initial.format.ifBlank { "Instagram Reels" }) }
  var publishDate by remember { mutableStateOf(initial.publishDate) }
  var publishTime by remember { mutableStateOf(initial.publishTime) }
  var deadlineDate by remember { mutableStateOf(initial.deadlineDate ?: "") }
  var status by remember { mutableStateOf(ContentStatus.fromRaw(initial.status)) }
  var campaignId by remember { mutableStateOf(initial.campaignId ?: "") }
  var assignedKolId by remember { mutableStateOf(initial.assignedKolId ?: "") }

  // Actual post-publication metrics when READY / Published
  var reach by remember { mutableStateOf(initial.reach.takeIf { it > 0 }?.toString() ?: "") }
  var impressions by remember { mutableStateOf(initial.impressions.takeIf { it > 0 }?.toString() ?: "") }
  var likes by remember { mutableStateOf(initial.likes.takeIf { it > 0 }?.toString() ?: "") }
  var comments by remember { mutableStateOf(initial.comments.takeIf { it > 0 }?.toString() ?: "") }
  var shares by remember { mutableStateOf(initial.shares.takeIf { it > 0 }?.toString() ?: "") }
  var saves by remember { mutableStateOf(initial.saves.takeIf { it > 0 }?.toString() ?: "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Cream,
    title = {
      Text(
        text = if (isNew) "Schedule Content" else "Edit & Publish Content",
        fontFamily = PlayfairDisplayFamily,
        fontWeight = FontWeight.Bold,
        color = Burgundy,
      )
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = title,
          onValueChange = { title = it },
          label = { Text("Content Title *") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("content_title_input"),
        )
        OutlinedTextField(
          value = description,
          onValueChange = { description = it },
          label = { Text("Caption / Idea Notes") },
          modifier = Modifier.fillMaxWidth(),
        )
        Text("Platform", style = MaterialTheme.typography.labelMedium, color = DarkChocolate)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("Instagram", "TikTok", "YouTube", "LinkedIn").forEach { p ->
            FilterChip(
              selected = platform == p,
              onClick = { platform = p },
              label = { Text(p, style = MaterialTheme.typography.labelSmall) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Burgundy, selectedLabelColor = Cream),
            )
          }
        }
        OutlinedTextField(
          value = format,
          onValueChange = { format = it },
          label = { Text("Content Format *") },
          placeholder = { Text("e.g., Instagram Reels, TikTok Video") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = publishDate,
            onValueChange = { publishDate = it },
            label = { Text("Publish Date") },
            singleLine = true,
            modifier = Modifier.weight(1.3f),
          )
          OutlinedTextField(
            value = publishTime,
            onValueChange = { publishTime = it },
            label = { Text("Time") },
            singleLine = true,
            modifier = Modifier.weight(0.9f),
          )
        }
        OutlinedTextField(
          value = deadlineDate,
          onValueChange = { deadlineDate = it },
          label = { Text("Production Deadline (YYYY-MM-DD)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )

        if (campaigns.isNotEmpty()) {
          Text("Link to Campaign", style = MaterialTheme.typography.labelMedium, color = DarkChocolate)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            campaigns.take(4).forEach { c ->
              FilterChip(
                selected = campaignId == c.id,
                onClick = { campaignId = if (campaignId == c.id) "" else c.id },
                label = { Text(c.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LightBlue, selectedLabelColor = DarkChocolate),
              )
            }
          }
        }

        if (kols.isNotEmpty()) {
          Text("Assign Confirmed KOL (optional)", style = MaterialTheme.typography.labelMedium, color = DarkChocolate)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            kols.take(4).forEach { k ->
              FilterChip(
                selected = assignedKolId == k.id,
                onClick = { assignedKolId = if (assignedKolId == k.id) "" else k.id },
                label = { Text(k.name) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LightBlue, selectedLabelColor = DarkChocolate),
              )
            }
          }
        }

        Text("Publication Status", style = MaterialTheme.typography.labelMedium, color = DarkChocolate)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          ContentStatus.entries.forEach { st ->
            FilterChip(
              selected = status == st,
              onClick = { status = st },
              label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Burgundy, selectedLabelColor = Cream),
            )
          }
        }

        if (status == ContentStatus.PUBLISHED) {
          Text(
            text = "Post-Publication Metrics",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Burgundy,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = reach,
              onValueChange = { reach = it.filter(Char::isDigit) },
              label = { Text("Reach") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = impressions,
              onValueChange = { impressions = it.filter(Char::isDigit) },
              label = { Text("Impressions") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = likes,
              onValueChange = { likes = it.filter(Char::isDigit) },
              label = { Text("Likes") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = comments,
              onValueChange = { comments = it.filter(Char::isDigit) },
              label = { Text("Comments") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = shares,
              onValueChange = { shares = it.filter(Char::isDigit) },
              label = { Text("Shares") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
              value = saves,
              onValueChange = { saves = it.filter(Char::isDigit) },
              label = { Text("Saves") },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
          }
        }

        if (!isNew) {
          OutlinedButton(
            onClick = { onDelete(initial.id) },
            border = BorderStroke(1.dp, Burgundy),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text("Delete Content", color = Burgundy)
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val linkedCamp = campaigns.firstOrNull { it.id == campaignId }
          onSave(
            initial.copy(
              campaignId = campaignId.takeIf { it.isNotBlank() },
              campaignTitle = linkedCamp?.name,
              title = title.trim(),
              description = description.trim().takeIf { it.isNotEmpty() },
              platform = platform.trim(),
              format = format.trim(),
              publishDate = publishDate.trim(),
              publishTime = publishTime.trim(),
              deadlineDate = deadlineDate.trim().takeIf { it.isNotEmpty() },
              status = status.name,
              assignedKolId = assignedKolId.takeIf { it.isNotBlank() },
              reach = reach.toLongOrNull() ?: 0L,
              impressions = impressions.toLongOrNull() ?: 0L,
              likes = likes.toLongOrNull() ?: 0L,
              comments = comments.toLongOrNull() ?: 0L,
              shares = shares.toLongOrNull() ?: 0L,
              saves = saves.toLongOrNull() ?: 0L,
            )
          )
        },
        enabled = title.trim().isNotEmpty() && format.trim().isNotEmpty(),
        colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
        modifier = Modifier.testTag("save_content_btn"),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = DarkChocolate) }
    },
  )
}
