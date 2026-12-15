package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.AudienceSegment
import com.example.data.model.Campaign
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.KolCollaborator
import com.example.data.model.UserProfile
import com.example.data.repository.StrategyPlaybookEngine
import com.example.ui.UiState
import com.example.ui.components.BadgeTone
import com.example.ui.components.CreatifiesCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.Burgundy
import com.example.ui.theme.Cream
import com.example.ui.theme.CreamSurfaceMuted
import com.example.ui.theme.DarkChocolate
import com.example.ui.theme.DarkChocolateMuted
import com.example.ui.theme.LightBlue
import com.example.ui.theme.PlayfairDisplayFamily

@Composable
fun ProfileSettingsScreen(
  profileState: UiState<UserProfile?>,
  authDisplayName: String?,
  authEmail: String?,
  authPhotoUrl: String?,
  onBack: () -> Unit,
  onSaveProfile: (displayName: String, roleTitle: String?, remindersEnabled: Boolean, reminderHours: Long) -> Unit,
  onSeedSampleWorkspace: () -> Unit,
  onSignOut: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val profile = (profileState as? UiState.Success)?.data
  val initialName =
    profile?.displayName?.takeIf { it.isNotBlank() }
      ?: StrategyPlaybookEngine.extractFirstName(authDisplayName, authEmail)

  var displayName by remember(initialName) { mutableStateOf(initialName) }
  var roleTitle by remember(profile?.roleTitle) { mutableStateOf(profile?.roleTitle ?: "Campaign Manager") }
  var remindersEnabled by remember(profile?.remindersEnabled) { mutableStateOf(profile?.remindersEnabled ?: true) }
  var reminderHours by remember(profile?.reminderHoursBefore) { mutableStateOf((profile?.reminderHoursBefore ?: 24L).toString()) }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onBack, modifier = Modifier.testTag("profile_back_btn")) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DarkChocolate)
          }
          Text(
            text = "Profile & Settings",
            fontFamily = PlayfairDisplayFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            color = Burgundy,
          )
        }
      }

      item {
        CreatifiesCard {
          Row(
            modifier = Modifier.padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            if (!authPhotoUrl.isNullOrBlank()) {
              AsyncImage(
                model = authPhotoUrl,
                contentDescription = "Profile Picture",
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(60.dp).clip(CircleShape),
              )
            } else {
              Box(
                modifier = Modifier.size(60.dp).clip(CircleShape).background(LightBlue),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Outlined.Person, contentDescription = null, tint = DarkChocolate, modifier = Modifier.size(30.dp))
              }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
              Text(
                text = displayName.ifBlank { "Creator" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkChocolate,
              )
              if (!authEmail.isNullOrBlank()) {
                Text(authEmail, style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
              }
              Text(
                text = roleTitle.ifBlank { "Campaign Manager" },
                style = MaterialTheme.typography.labelMedium,
                color = Burgundy,
              )
            }
          }
        }
      }

      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
              text = "Account & Greeting Name",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = DarkChocolate,
            )
            OutlinedTextField(
              value = displayName,
              onValueChange = { displayName = it },
              label = { Text("Display Name") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("profile_name_input"),
            )
            OutlinedTextField(
              value = roleTitle,
              onValueChange = { roleTitle = it },
              label = { Text("Role Title") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Deadline & Publish Reminders", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text("Highlight upcoming content within lead time", style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
              }
              Switch(
                checked = remindersEnabled,
                onCheckedChange = { remindersEnabled = it },
                colors = SwitchDefaults.colors(checkedThumbColor = Cream, checkedTrackColor = Burgundy),
              )
            }
            if (remindersEnabled) {
              OutlinedTextField(
                value = reminderHours,
                onValueChange = { reminderHours = it.filter(Char::isDigit) },
                label = { Text("Reminder Lead Time (hours, 1-72)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
            }
            Button(
              onClick = {
                onSaveProfile(
                  displayName.trim(),
                  roleTitle.trim().takeIf { it.isNotEmpty() },
                  remindersEnabled,
                  reminderHours.toLongOrNull()?.coerceIn(1L, 72L) ?: 24L,
                )
              },
              enabled = displayName.trim().isNotEmpty(),
              shape = RoundedCornerShape(50),
              colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
              modifier = Modifier.fillMaxWidth().testTag("save_profile_btn"),
            ) {
              Text("Save Profile Changes")
            }
          }
        }
      }

      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = "Workspace Actions",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = DarkChocolate,
            )
            OutlinedButton(
              onClick = onSeedSampleWorkspace,
              shape = RoundedCornerShape(50),
              border = BorderStroke(1.dp, DarkChocolate),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("Load Sample Campaign Demo Data", color = DarkChocolate)
            }
            OutlinedButton(
              onClick = onSignOut,
              shape = RoundedCornerShape(50),
              border = BorderStroke(1.dp, Burgundy),
              modifier = Modifier.fillMaxWidth().testTag("sign_out_btn"),
            ) {
              Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, tint = Burgundy, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(8.dp))
              Text("Sign Out", color = Burgundy, fontWeight = FontWeight.Bold)
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
fun CampaignPlaybookScreen(
  campaignsState: UiState<List<Campaign>>,
  segmentsState: UiState<List<AudienceSegment>>,
  kolsState: UiState<List<KolCollaborator>>,
  contentsState: UiState<List<ContentItem>>,
  onBack: () -> Unit,
  onOpenCampaigns: () -> Unit,
  onOpenAudience: () -> Unit,
  onOpenKol: () -> Unit,
  onOpenCalendar: () -> Unit,
  onOpenAnalytics: () -> Unit,
) {
  BackHandler(onBack = onBack)

  val campaigns = (campaignsState as? UiState.Success)?.data.orEmpty()
  val segments = (segmentsState as? UiState.Success)?.data.orEmpty()
  val kols = (kolsState as? UiState.Success)?.data.orEmpty()
  val contents = (contentsState as? UiState.Success)?.data.orEmpty()

  val steps = listOf(
    Triple("1. Campaign Objective & KPI", campaigns.isNotEmpty(), onOpenCampaigns),
    Triple("2. Audience Segmentation & Persona", segments.isNotEmpty(), onOpenAudience),
    Triple("3. KOL Selection & Confirmation", kols.isNotEmpty() || campaigns.any { !it.needsKol }, onOpenKol),
    Triple("4. Content Planning & Schedule", contents.isNotEmpty(), onOpenCalendar),
    Triple("5. Publication & Metric Recording", contents.any { it.status == ContentStatus.PUBLISHED.name }, onOpenCalendar),
    Triple("6. Campaign Performance & Evaluation", contents.any { it.reach > 0L }, onOpenAnalytics),
  )

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(verticalAlignment = Alignment.CenterVertically) {
          IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DarkChocolate)
          }
          Column {
            Text(
              text = "Campaign Workflow",
              fontFamily = PlayfairDisplayFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 24.sp,
              color = Burgundy,
            )
            Text(
              text = "End-to-end guide from objectives to evaluation",
              style = MaterialTheme.typography.bodySmall,
              color = DarkChocolateMuted,
            )
          }
        }
      }

      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            steps.forEach { (title, completed, action) ->
              Surface(
                color = if (completed) LightBlue.copy(alpha = 0.55f) else CreamSurfaceMuted,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().clickable(onClick = action),
              ) {
                Row(
                  modifier = Modifier.padding(14.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                      imageVector = if (completed) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                      contentDescription = null,
                      tint = if (completed) Burgundy else DarkChocolateMuted,
                      modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = DarkChocolate)
                  }
                  StatusPill(if (completed) "Ready" else "Open", if (completed) BadgeTone.LIGHT_BLUE else BadgeTone.BURGUNDY_SOFT)
                }
              }
            }
          }
        }
      }

      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = "Quick Content & KPI Best Practices",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = Burgundy,
            )
            Text("• Awareness campaigns: prioritize Reels/TikTok hooks in the first 3 seconds and track Reach + Shares.", style = MaterialTheme.typography.bodySmall, color = DarkChocolate)
            Text("• Consideration campaigns: pair product tutorials with carousel comparisons and track Saves + Comments.", style = MaterialTheme.typography.bodySmall, color = DarkChocolate)
            Text("• KOL Collaborations: confirm creators whose audience demographics match your Audience Segment before assigning deliverables.", style = MaterialTheme.typography.bodySmall, color = DarkChocolate)
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
fun RemindersDialog(
  reminders: List<ContentItem>,
  onDismiss: () -> Unit,
  onOpenCalendar: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Cream,
    title = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = Burgundy)
        Spacer(modifier = Modifier.width(8.dp))
        Text("Reminders & Deadlines", fontFamily = PlayfairDisplayFamily, fontWeight = FontWeight.Bold, color = Burgundy)
      }
    },
    text = {
      if (reminders.isEmpty()) {
        Text(
          "You're all caught up! No urgent content deadlines or scheduled posts within the next 48 hours.",
          style = MaterialTheme.typography.bodySmall,
          color = DarkChocolateMuted,
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          reminders.forEach { item ->
            Surface(color = LightBlue.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(10.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall, color = DarkChocolate)
                Text(
                  text = "${item.format} • Publish: ${item.publishDate} ${item.publishTime} (${ContentStatus.fromRaw(item.status).label})",
                  style = MaterialTheme.typography.bodySmall,
                  color = DarkChocolateMuted,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onDismiss()
          onOpenCalendar()
        },
        colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
      ) {
        Text("Open Calendar")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Close", color = DarkChocolate) }
    },
  )
}
