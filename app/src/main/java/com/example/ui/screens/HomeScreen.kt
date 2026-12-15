package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Campaign
import com.example.data.model.CampaignStatus
import com.example.data.model.CampaignTask
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.UserProfile
import com.example.data.repository.StrategyPlaybookEngine
import com.example.ui.UiState
import com.example.ui.components.BadgeTone
import com.example.ui.components.CreatifiesCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.Burgundy
import com.example.ui.theme.BurgundySoft
import com.example.ui.theme.Cream
import com.example.ui.theme.CreamOutline
import com.example.ui.theme.CreamSurfaceMuted
import com.example.ui.theme.DarkChocolate
import com.example.ui.theme.DarkChocolateMuted
import com.example.ui.theme.LightBlue
import com.example.ui.theme.PlayfairDisplayFamily
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun HomeDashboardScreen(
  profileState: UiState<UserProfile?>,
  authDisplayName: String?,
  authEmail: String?,
  campaignsState: UiState<List<Campaign>>,
  contentsState: UiState<List<ContentItem>>,
  tasksState: UiState<List<CampaignTask>>,
  isBusy: Boolean,
  onNavigateToCalendar: () -> Unit,
  onNavigateToCampaigns: () -> Unit,
  onNavigateToAudience: () -> Unit,
  onNavigateToKol: () -> Unit,
  onNavigateToPlaybook: () -> Unit,
  onOpenCampaignDetail: (String) -> Unit,
  onToggleTask: (CampaignTask) -> Unit,
  onAddTask: (String) -> Unit,
  onDeleteTask: (String) -> Unit,
  onSeedSampleWorkspace: () -> Unit,
) {
  val profile = (profileState as? UiState.Success)?.data
  val campaigns = (campaignsState as? UiState.Success)?.data.orEmpty()
  val contents = (contentsState as? UiState.Success)?.data.orEmpty()
  val tasks = (tasksState as? UiState.Success)?.data.orEmpty()

  val firstName =
    remember(profile?.displayName, authDisplayName, authEmail) {
      StrategyPlaybookEngine.extractFirstName(
        displayName = profile?.displayName?.takeIf { it.isNotBlank() } ?: authDisplayName,
        email = profile?.email ?: authEmail,
      )
    }
  val greeting = remember { StrategyPlaybookEngine.greetingForTime() }

  var showAddTaskDialog by remember { mutableStateOf(false) }
  var showAllTasksDialog by remember { mutableStateOf(false) }
  var timeframeFilter by remember { mutableStateOf("This Week") }
  var showTimeframeMenu by remember { mutableStateOf(false) }

  val todayStr = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
  val todaysItems =
    remember(contents, todayStr) {
      val exactToday = contents.filter { it.publishDate == todayStr }
      if (exactToday.isNotEmpty()) exactToday
      else contents.filter { it.status == ContentStatus.SCHEDULED.name || it.status == ContentStatus.DRAFT.name }
        .sortedBy { it.publishDate }
        .take(2)
    }

  val publishedContents =
    remember(contents, timeframeFilter) {
      val today = LocalDate.now()
      val pub = contents.filter { it.status == ContentStatus.PUBLISHED.name }
      when (timeframeFilter) {
        "This Week" ->
          pub.filter { item ->
            val d = runCatching { LocalDate.parse(item.publishDate) }.getOrNull()
            d == null || !d.isBefore(today.minusDays(7))
          }
        "This Month" ->
          pub.filter { item ->
            val d = runCatching { LocalDate.parse(item.publishDate) }.getOrNull()
            d == null || !d.isBefore(today.minusDays(30))
          }
        else -> pub
      }
    }

  val totalReach = publishedContents.sumOf { it.reach }
  val totalEngagement = publishedContents.sumOf { it.totalEngagement }
  val avgGrowthRate =
    if (totalReach > 0L) {
      ((totalEngagement.toDouble() / totalReach.toDouble()) * 100.0).toInt().coerceAtLeast(1)
    } else 0

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Dynamic Greeting Header
      item {
        Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
          Text(
            text = "$greeting,\n$firstName!",
            fontFamily = PlayfairDisplayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            color = Burgundy,
            modifier = Modifier.testTag("dashboard_greeting"),
          )
          Spacer(modifier = Modifier.height(6.dp))
          Text(
            text = "Plan Your Content, Track Your Impact.",
            style = MaterialTheme.typography.bodyMedium,
            color = DarkChocolateMuted,
          )
        }
      }

      // Quick Workflow Shortcuts
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          item {
            QuickActionChip(
              icon = Icons.Outlined.Campaign,
              label = "Campaigns (${campaigns.size})",
              onClick = onNavigateToCampaigns,
              modifier = Modifier.testTag("quick_campaigns_chip"),
            )
          }
          item {
            QuickActionChip(
              icon = Icons.Outlined.Diversity3,
              label = "Audience",
              onClick = onNavigateToAudience,
              modifier = Modifier.testTag("quick_audience_chip"),
            )
          }
          item {
            QuickActionChip(
              icon = Icons.Outlined.Groups,
              label = "KOLs",
              onClick = onNavigateToKol,
              modifier = Modifier.testTag("quick_kol_chip"),
            )
          }
          item {
            QuickActionChip(
              icon = Icons.Outlined.MenuBook,
              label = "Playbook",
              onClick = onNavigateToPlaybook,
              modifier = Modifier.testTag("quick_playbook_chip"),
            )
          }
        }
      }

      // Onboarding / Empty Workspace Starter Banner (only when workspace is completely fresh)
      if (campaignsState is UiState.Success && campaigns.isEmpty() && contents.isEmpty()) {
        item {
          CreatifiesCard(containerColor = LightBlue.copy(alpha = 0.72f)) {
            Column(modifier = Modifier.padding(18.dp)) {
              Text(
                text = "Start Your First Campaign",
                fontFamily = PlayfairDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = DarkChocolate,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                text = "Follow the guided workflow: set objectives & KPIs, define audience segments, choose KOLs, and schedule content.",
                style = MaterialTheme.typography.bodySmall,
                color = DarkChocolate,
              )
              Spacer(modifier = Modifier.height(12.dp))
              Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                  onClick = onNavigateToCampaigns,
                  colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.testTag("empty_create_campaign_btn"),
                ) {
                  Text("Create Campaign")
                }
                OutlinedButton(
                  onClick = onSeedSampleWorkspace,
                  enabled = !isBusy,
                  shape = RoundedCornerShape(50),
                  border = BorderStroke(1.dp, DarkChocolate),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = DarkChocolate),
                  modifier = Modifier.testTag("load_sample_workspace_btn"),
                ) {
                  if (isBusy) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = DarkChocolate)
                  } else {
                    Text("Load Sample Demo")
                  }
                }
              }
            }
          }
        }
      }

      // Active Campaign Banner (if campaigns exist)
      if (campaigns.isNotEmpty()) {
        item {
          val activeCampaign =
            campaigns.firstOrNull { it.status == CampaignStatus.ACTIVE.name } ?: campaigns.first()
          CreatifiesCard(
            modifier =
              Modifier
                .clickable { onOpenCampaignDetail(activeCampaign.id) }
                .testTag("active_campaign_card"),
          ) {
            Row(
              modifier = Modifier.padding(16.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "ACTIVE CAMPAIGN",
                  style = MaterialTheme.typography.labelSmall,
                  color = Burgundy,
                  fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = activeCampaign.name,
                  style = MaterialTheme.typography.titleMedium,
                  color = DarkChocolate,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = "${activeCampaign.platforms.joinToString(" • ")}  |  ${activeCampaign.startDate} to ${activeCampaign.endDate}",
                  style = MaterialTheme.typography.bodySmall,
                  color = DarkChocolateMuted,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Spacer(modifier = Modifier.width(8.dp))
              StatusPill(
                text = CampaignStatus.fromRaw(activeCampaign.status).label,
                tone = BadgeTone.LIGHT_BLUE,
              )
            }
          }
        }
      }

      // Today's Schedule Card (Reference 1)
      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Today's Schedule",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkChocolate,
              )
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier =
                  Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onNavigateToCalendar() }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("see_all_schedule_btn"),
              ) {
                Text(
                  text = "See all",
                  style = MaterialTheme.typography.labelMedium,
                  color = DarkChocolate,
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                  contentDescription = "See all schedule",
                  tint = DarkChocolate,
                  modifier = Modifier.size(16.dp),
                )
              }
            }
            Spacer(modifier = Modifier.height(12.dp))
            when {
              contentsState is UiState.Loading -> {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator(Modifier.size(24.dp), color = Burgundy)
                }
              }
              todaysItems.isEmpty() -> {
                Surface(
                  color = CreamSurfaceMuted.copy(alpha = 0.55f),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = "No content scheduled yet. Plan a post in Content Calendar.",
                      style = MaterialTheme.typography.bodySmall,
                      color = DarkChocolateMuted,
                      modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onNavigateToCalendar) {
                      Text("Schedule", color = Burgundy, fontWeight = FontWeight.Bold)
                    }
                  }
                }
              }
              else -> {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                  todaysItems.forEach { item ->
                    SchedulePreviewRow(item = item, onClick = onNavigateToCalendar)
                  }
                }
              }
            }
          }
        }
      }

      // Your Tasks Card (Reference 1)
      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Your Tasks",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkChocolate,
              )
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                  onClick = { showAddTaskDialog = true },
                  modifier = Modifier.size(36.dp).testTag("add_task_button"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Task",
                    tint = Burgundy,
                  )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier =
                    Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .clickable { showAllTasksDialog = true }
                      .padding(horizontal = 6.dp, vertical = 4.dp)
                      .testTag("see_all_tasks_btn"),
                ) {
                  Text(
                    text = "See all",
                    style = MaterialTheme.typography.labelMedium,
                    color = DarkChocolate,
                  )
                  Spacer(modifier = Modifier.width(4.dp))
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Manage all tasks",
                    tint = DarkChocolate,
                    modifier = Modifier.size(16.dp),
                  )
                }
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (tasks.isEmpty()) {
              Text(
                text = "No tasks yet. Tap + to add campaign preparation tasks.",
                style = MaterialTheme.typography.bodySmall,
                color = DarkChocolateMuted,
                modifier = Modifier.padding(vertical = 8.dp),
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tasks.take(4).forEach { task ->
                  TaskCheckRow(
                    task = task,
                    onToggle = { onToggleTask(task) },
                  )
                }
              }
            }
          }
        }
      }

      // Performance Overview Card (Reference 1)
      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Performance Overview",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkChocolate,
              )
              Box {
                Text(
                  text = "$timeframeFilter ⌄",
                  style = MaterialTheme.typography.labelMedium,
                  color = DarkChocolate,
                  modifier =
                    Modifier
                      .clip(RoundedCornerShape(8.dp))
                      .clickable { showTimeframeMenu = true }
                      .padding(horizontal = 8.dp, vertical = 4.dp)
                      .testTag("performance_timeframe_btn"),
                )
                DropdownMenu(
                  expanded = showTimeframeMenu,
                  onDismissRequest = { showTimeframeMenu = false },
                ) {
                  listOf("This Week", "This Month", "All Time").forEach { option ->
                    DropdownMenuItem(
                      text = { Text(option) },
                      onClick = {
                        timeframeFilter = option
                        showTimeframeMenu = false
                      },
                    )
                  }
                }
              }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              MetricBlueTile(
                icon = Icons.Outlined.BarChart,
                value = StrategyPlaybookEngine.formatCompact(totalReach),
                label = "Reach",
                modifier = Modifier.weight(1f),
              )
              MetricBlueTile(
                icon = Icons.Outlined.Groups,
                value = StrategyPlaybookEngine.formatCompact(totalEngagement),
                label = "Engagement",
                modifier = Modifier.weight(1f),
              )
              MetricBlueTile(
                icon = Icons.AutoMirrored.Outlined.TrendingUp,
                value = if (avgGrowthRate > 0) "+$avgGrowthRate%" else "0%",
                label = "Eng. Rate",
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }

  if (showAddTaskDialog) {
    AddTaskDialog(
      onDismiss = { showAddTaskDialog = false },
      onConfirm = { title ->
        onAddTask(title)
        showAddTaskDialog = false
      },
    )
  }

  if (showAllTasksDialog) {
    AllTasksDialog(
      tasks = tasks,
      onDismiss = { showAllTasksDialog = false },
      onToggleTask = onToggleTask,
      onDeleteTask = onDeleteTask,
      onAddTask = onAddTask,
    )
  }
}

@Composable
private fun QuickActionChip(
  icon: ImageVector,
  label: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick),
    shape = RoundedCornerShape(50),
    color = CreamSurfaceMuted,
    border = BorderStroke(1.dp, CreamOutline),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(icon, contentDescription = null, tint = Burgundy, modifier = Modifier.size(16.dp))
      Spacer(modifier = Modifier.width(6.dp))
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = DarkChocolate,
      )
    }
  }
}

@Composable
private fun SchedulePreviewRow(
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
  Surface(
    color = CreamSurfaceMuted.copy(alpha = 0.55f),
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
  ) {
    Row(
      modifier = Modifier.padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(52.dp)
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
          text = item.title,
          style = MaterialTheme.typography.bodySmall,
          color = DarkChocolateMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
          Icon(
            imageVector = Icons.Outlined.Schedule,
            contentDescription = null,
            tint = DarkChocolateMuted,
            modifier = Modifier.size(14.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "${item.publishTime} • ${item.publishDate}",
            style = MaterialTheme.typography.labelSmall,
            color = DarkChocolateMuted,
          )
        }
      }
      Spacer(modifier = Modifier.width(8.dp))
      StatusPill(text = status.label, tone = badgeTone)
    }
  }
}

@Composable
private fun TaskCheckRow(
  task: CampaignTask,
  onToggle: () -> Unit,
) {
  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .clickable(onClick = onToggle)
        .padding(vertical = 6.dp, horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier
          .size(22.dp)
          .clip(CircleShape)
          .background(if (task.completed) Burgundy else Cream)
          .border(
            width = 1.5.dp,
            color = if (task.completed) Burgundy else DarkChocolateMuted,
            shape = CircleShape,
          ),
      contentAlignment = Alignment.Center,
    ) {
      if (task.completed) {
        Icon(
          imageVector = Icons.Default.Check,
          contentDescription = "Completed",
          tint = Cream,
          modifier = Modifier.size(14.dp),
        )
      }
    }
    Spacer(modifier = Modifier.width(12.dp))
    Text(
      text = task.title,
      style = MaterialTheme.typography.bodyMedium,
      color = if (task.completed) DarkChocolateMuted else DarkChocolate,
      textDecoration = if (task.completed) TextDecoration.LineThrough else TextDecoration.None,
      modifier = Modifier.weight(1f),
    )
  }
}

@Composable
fun MetricBlueTile(
  icon: ImageVector,
  value: String,
  label: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    color = LightBlue.copy(alpha = 0.72f),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = DarkChocolate,
        modifier = Modifier.size(20.dp),
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = DarkChocolate,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = DarkChocolateMuted,
      )
    }
  }
}

@Composable
private fun AddTaskDialog(
  onDismiss: () -> Unit,
  onConfirm: (String) -> Unit,
) {
  var title by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Cream,
    title = {
      Text(
        "New Campaign Task",
        fontFamily = PlayfairDisplayFamily,
        fontWeight = FontWeight.Bold,
        color = Burgundy,
      )
    },
    text = {
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        label = { Text("Task description") },
        placeholder = { Text("e.g., Review KOL proposal") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth().testTag("task_title_input"),
      )
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(title) },
        enabled = title.trim().isNotEmpty(),
        colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
        modifier = Modifier.testTag("save_task_button"),
      ) {
        Text("Add Task")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text("Cancel", color = DarkChocolate)
      }
    },
  )
}

@Composable
private fun AllTasksDialog(
  tasks: List<CampaignTask>,
  onDismiss: () -> Unit,
  onToggleTask: (CampaignTask) -> Unit,
  onDeleteTask: (String) -> Unit,
  onAddTask: (String) -> Unit,
) {
  var newTaskTitle by remember { mutableStateOf("") }
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Cream,
    title = {
      Text(
        "Your Tasks Checklist",
        fontFamily = PlayfairDisplayFamily,
        fontWeight = FontWeight.Bold,
        color = Burgundy,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          OutlinedTextField(
            value = newTaskTitle,
            onValueChange = { newTaskTitle = it },
            placeholder = { Text("Add a task...") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              onAddTask(newTaskTitle)
              newTaskTitle = ""
            },
            enabled = newTaskTitle.trim().isNotEmpty(),
            colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
          ) {
            Text("Add")
          }
        }
        Spacer(modifier = Modifier.height(4.dp))
        if (tasks.isEmpty()) {
          Text("No tasks yet.", style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
        } else {
          LazyColumn(modifier = Modifier.height(240.dp)) {
            items(tasks, key = { it.id }) { task ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
              ) {
                Box(modifier = Modifier.weight(1f)) {
                  TaskCheckRow(task = task, onToggle = { onToggleTask(task) })
                }
                IconButton(onClick = { onDeleteTask(task.id) }) {
                  Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete task",
                    tint = Burgundy,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) {
        Text("Done", color = Burgundy, fontWeight = FontWeight.Bold)
      }
    },
  )
}
