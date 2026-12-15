package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Diversity3
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AudienceSegment
import com.example.data.model.Campaign
import com.example.data.model.CampaignStatus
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
import com.example.ui.theme.CreamSurfaceMuted
import com.example.ui.theme.DarkChocolate
import com.example.ui.theme.DarkChocolateMuted
import com.example.ui.theme.LightBlue
import com.example.ui.theme.PlayfairDisplayFamily
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun CampaignsScreen(
  campaignsState: UiState<List<Campaign>>,
  segmentsState: UiState<List<AudienceSegment>>,
  kolsState: UiState<List<KolCollaborator>>,
  contentsState: UiState<List<ContentItem>>,
  initialCampaignId: String? = null,
  onBack: () -> Unit,
  onSaveCampaign: (Campaign, (String) -> Unit) -> Unit,
  onDeleteCampaign: (String) -> Unit,
  onOpenAudience: () -> Unit,
  onOpenKol: () -> Unit,
  onOpenCalendar: () -> Unit,
  onOpenAnalyticsForCampaign: (String) -> Unit,
) {
  BackHandler(onBack = onBack)

  val campaigns = (campaignsState as? UiState.Success)?.data.orEmpty()
  val segments = (segmentsState as? UiState.Success)?.data.orEmpty()
  val kols = (kolsState as? UiState.Success)?.data.orEmpty()
  val contents = (contentsState as? UiState.Success)?.data.orEmpty()

  var activeDetailId by remember(initialCampaignId) { mutableStateOf(initialCampaignId) }
  var editingCampaign by remember { mutableStateOf<Campaign?>(null) }
  var showWizard by remember { mutableStateOf(false) }

  val detailCampaign = campaigns.firstOrNull { it.id == activeDetailId }

  if (showWizard) {
    CampaignWizardScreen(
      existing = editingCampaign,
      segments = segments,
      confirmedKols = kols,
      onCancel = {
        showWizard = false
        editingCampaign = null
      },
      onSave = { saved ->
        onSaveCampaign(saved) { newId ->
          showWizard = false
          editingCampaign = null
          activeDetailId = newId
        }
      },
      onGoToKolDirectory = {
        showWizard = false
        onOpenKol()
      },
    )
    return
  }

  if (detailCampaign != null) {
    CampaignDetailScreen(
      campaign = detailCampaign,
      segments = segments,
      kols = kols,
      contents = contents,
      onBack = { activeDetailId = null },
      onEdit = {
        editingCampaign = detailCampaign
        showWizard = true
      },
      onDelete = {
        onDeleteCampaign(detailCampaign.id)
        activeDetailId = null
      },
      onStatusChange = { status ->
        onSaveCampaign(detailCampaign.copy(status = status.name)) {}
      },
      onOpenKol = onOpenKol,
      onOpenCalendar = onOpenCalendar,
      onOpenAnalytics = { onOpenAnalyticsForCampaign(detailCampaign.id) },
    )
    return
  }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("campaigns_back_btn")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DarkChocolate)
            }
            Text(
              text = "Campaigns",
              fontFamily = PlayfairDisplayFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 26.sp,
              color = Burgundy,
            )
          }
          Button(
            onClick = {
              editingCampaign = null
              showWizard = true
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
            modifier = Modifier.testTag("new_campaign_btn"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("New")
          }
        }
      }

      if (campaigns.isEmpty()) {
        item {
          CreatifiesCard {
            Column(
              modifier = Modifier.padding(24.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Text(
                text = "No Campaigns Yet",
                fontFamily = PlayfairDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = DarkChocolate,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Create your first campaign to define objectives, KPIs, target audience segments, and KOL collaborators.",
                style = MaterialTheme.typography.bodyMedium,
                color = DarkChocolateMuted,
              )
              Spacer(modifier = Modifier.height(14.dp))
              Button(
                onClick = {
                  editingCampaign = null
                  showWizard = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
                shape = RoundedCornerShape(50),
              ) {
                Text("Create Campaign")
              }
            }
          }
        }
      } else {
        items(campaigns, key = { it.id }) { campaign ->
          val campContents = contents.filter { it.campaignId == campaign.id }
          val publishedCount = campContents.count { it.status == ContentStatus.PUBLISHED.name }
          val totalReach = campContents.filter { it.status == ContentStatus.PUBLISHED.name }.sumOf { it.reach }
          val progress =
            if (campContents.isEmpty()) 0f
            else publishedCount.toFloat() / campContents.size.toFloat()

          CreatifiesCard(
            modifier =
              Modifier
                .clickable { activeDetailId = campaign.id }
                .testTag("campaign_card_${campaign.id}"),
          ) {
            Column(modifier = Modifier.padding(18.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = campaign.name,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = DarkChocolate,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.width(8.dp))
                val st = CampaignStatus.fromRaw(campaign.status)
                StatusPill(
                  text = st.label,
                  tone =
                    when (st) {
                      CampaignStatus.ACTIVE -> BadgeTone.BURGUNDY_FILLED
                      CampaignStatus.COMPLETED -> BadgeTone.DARK_CHOCOLATE
                      CampaignStatus.PLANNING -> BadgeTone.LIGHT_BLUE
                      CampaignStatus.PAUSED -> BadgeTone.BURGUNDY_SOFT
                    },
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = campaign.objectives,
                style = MaterialTheme.typography.bodySmall,
                color = DarkChocolateMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
              Spacer(modifier = Modifier.height(10.dp))
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Text(
                  text = campaign.platforms.joinToString(", "),
                  style = MaterialTheme.typography.labelSmall,
                  color = Burgundy,
                )
                Text(
                  text = "Reach: ${StrategyPlaybookEngine.formatCompact(totalReach)} / ${StrategyPlaybookEngine.formatCompact(campaign.kpiReachTarget)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = DarkChocolate,
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(6.dp),
                color = Burgundy,
                trackColor = CreamSurfaceMuted,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "$publishedCount/${campContents.size} posts published  •  ${campaign.assignedKolIds.size} KOL(s)",
                style = MaterialTheme.typography.labelSmall,
                color = DarkChocolateMuted,
              )
            }
          }
        }
      }

      item {
        OutlinedButton(
          onClick = onOpenAudience,
          shape = RoundedCornerShape(50),
          border = BorderStroke(1.dp, Burgundy),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = Burgundy),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(Icons.Outlined.Diversity3, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(modifier = Modifier.width(8.dp))
          Text("Manage Audience Segments & Personas")
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}

@Composable
private fun CampaignDetailScreen(
  campaign: Campaign,
  segments: List<AudienceSegment>,
  kols: List<KolCollaborator>,
  contents: List<ContentItem>,
  onBack: () -> Unit,
  onEdit: () -> Unit,
  onDelete: () -> Unit,
  onStatusChange: (CampaignStatus) -> Unit,
  onOpenKol: () -> Unit,
  onOpenCalendar: () -> Unit,
  onOpenAnalytics: () -> Unit,
) {
  BackHandler(onBack = onBack)

  var showDeleteConfirm by remember { mutableStateOf(false) }
  val linkedSegment = segments.firstOrNull { it.id == campaign.audienceSegmentId }
  val assignedKols =
    kols.filter { it.id in campaign.assignedKolIds || campaign.id in it.assignedCampaignIds }
  val campaignContents = contents.filter { it.campaignId == campaign.id }
  val publishedContents = campaignContents.filter { it.status == ContentStatus.PUBLISHED.name }
  val actualReach = publishedContents.sumOf { it.reach }
  val actualEngagement = publishedContents.sumOf { it.totalEngagement }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            IconButton(onClick = onBack) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DarkChocolate)
            }
            Text(
              text = campaign.name,
              fontFamily = PlayfairDisplayFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 22.sp,
              color = Burgundy,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Row {
            IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_campaign_btn")) {
              Icon(Icons.Outlined.Edit, contentDescription = "Edit Campaign", tint = DarkChocolate)
            }
            IconButton(onClick = { showDeleteConfirm = true }) {
              Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Campaign", tint = Burgundy)
            }
          }
        }
      }

      // Status & Overview
      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "Campaign Status",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = DarkChocolate,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CampaignStatus.entries.forEach { st ->
                val selected = campaign.status == st.name
                FilterChip(
                  selected = selected,
                  onClick = { onStatusChange(st) },
                  label = { Text(st.label, style = MaterialTheme.typography.labelSmall) },
                  colors =
                    FilterChipDefaults.filterChipColors(
                      selectedContainerColor = Burgundy,
                      selectedLabelColor = Cream,
                    ),
                )
              }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("Objectives", style = MaterialTheme.typography.labelMedium, color = Burgundy, fontWeight = FontWeight.Bold)
            Text(campaign.objectives, style = MaterialTheme.typography.bodyMedium, color = DarkChocolate)
            if (!campaign.description.isNullOrBlank()) {
              Spacer(modifier = Modifier.height(8.dp))
              Text(campaign.description, style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
              text = "Timeline: ${campaign.startDate} → ${campaign.endDate}" +
                (campaign.budget?.takeIf { it.isNotBlank() }?.let { "  •  Budget: $it" } ?: ""),
              style = MaterialTheme.typography.labelMedium,
              color = DarkChocolateMuted,
            )
          }
        }
      }

      // KPIs & Metrics
      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "KPI Targets vs Actuals",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DarkChocolate,
              )
              TextButton(onClick = onOpenAnalytics) {
                Icon(Icons.Outlined.Analytics, contentDescription = null, tint = Burgundy, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Evaluation", color = Burgundy)
              }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
              text = "Reach: ${StrategyPlaybookEngine.formatCompact(actualReach)} / ${StrategyPlaybookEngine.formatCompact(campaign.kpiReachTarget)}",
              style = MaterialTheme.typography.bodySmall,
              color = DarkChocolate,
            )
            LinearProgressIndicator(
              progress = {
                if (campaign.kpiReachTarget > 0L) (actualReach.toFloat() / campaign.kpiReachTarget.toFloat()).coerceIn(0f, 1f)
                else 0f
              },
              modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(7.dp),
              color = Burgundy,
              trackColor = LightBlue,
            )
            Text(
              text = "Engagement: ${StrategyPlaybookEngine.formatCompact(actualEngagement)} / ${StrategyPlaybookEngine.formatCompact(campaign.kpiEngagementTarget)}",
              style = MaterialTheme.typography.bodySmall,
              color = DarkChocolate,
            )
            LinearProgressIndicator(
              progress = {
                if (campaign.kpiEngagementTarget > 0L) (actualEngagement.toFloat() / campaign.kpiEngagementTarget.toFloat()).coerceIn(0f, 1f)
                else 0f
              },
              modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).height(7.dp),
              color = DarkChocolate,
              trackColor = LightBlue,
            )
          }
        }
      }

      // Target Audience
      item {
        CreatifiesCard(containerColor = LightBlue.copy(alpha = 0.45f)) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "Target Audience Persona",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = DarkChocolate,
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (linkedSegment != null) {
              Text(linkedSegment.name, style = MaterialTheme.typography.titleMedium, color = Burgundy)
              Text(linkedSegment.personaSummary, style = MaterialTheme.typography.bodySmall, color = DarkChocolate)
              Spacer(modifier = Modifier.height(4.dp))
              Text(
                "Age: ${linkedSegment.ageRange} • ${linkedSegment.location}",
                style = MaterialTheme.typography.labelSmall,
                color = DarkChocolateMuted,
              )
            } else if (!campaign.audienceSummary.isNullOrBlank()) {
              Text(campaign.audienceSummary, style = MaterialTheme.typography.bodySmall, color = DarkChocolate)
            } else {
              Text(
                "No audience segment linked yet. Edit campaign to connect a persona.",
                style = MaterialTheme.typography.bodySmall,
                color = DarkChocolateMuted,
              )
            }
          }
        }
      }

      // Confirmed KOLs
      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Assigned KOL Collaborators (${assignedKols.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DarkChocolate,
              )
              TextButton(onClick = onOpenKol) {
                Icon(Icons.Outlined.Groups, contentDescription = null, tint = Burgundy, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Manage", color = Burgundy)
              }
            }
            if (!campaign.needsKol && assignedKols.isEmpty()) {
              Text(
                "Direct brand content campaign (no KOL collaboration required).",
                style = MaterialTheme.typography.bodySmall,
                color = DarkChocolateMuted,
              )
            } else if (assignedKols.isEmpty()) {
              Text(
                "No confirmed KOLs assigned yet. Select and confirm KOLs in KOL Management.",
                style = MaterialTheme.typography.bodySmall,
                color = DarkChocolateMuted,
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                assignedKols.forEach { kol ->
                  Surface(
                    color = CreamSurfaceMuted.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                  ) {
                    Row(
                      modifier = Modifier.padding(12.dp),
                      horizontalArrangement = Arrangement.SpaceBetween,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Column {
                        Text(kol.name, style = MaterialTheme.typography.titleSmall, color = DarkChocolate)
                        Text("${kol.handle} • ${kol.platform} • ${StrategyPlaybookEngine.formatCompact(kol.followersCount)} followers", style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
                      }
                      StatusPill(kol.collaborationStatus.replace("_", " "), BadgeTone.LIGHT_BLUE)
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Content Schedules
      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Content Schedule (${campaignContents.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DarkChocolate,
              )
              TextButton(onClick = onOpenCalendar) {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = Burgundy, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Calendar", color = Burgundy)
              }
            }
            if (campaignContents.isEmpty()) {
              Text(
                "No content scheduled for this campaign yet.",
                style = MaterialTheme.typography.bodySmall,
                color = DarkChocolateMuted,
              )
            } else {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                campaignContents.forEach { item ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = DarkChocolate)
                      Text("${item.format} • ${item.publishDate} ${item.publishTime}", style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
                    }
                    StatusPill(ContentStatus.fromRaw(item.status).label, BadgeTone.BURGUNDY_SOFT)
                  }
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (showDeleteConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteConfirm = false },
      containerColor = Cream,
      title = { Text("Delete Campaign?", fontFamily = PlayfairDisplayFamily, color = Burgundy) },
      text = { Text("Remove \"${campaign.name}\" from your workspace?", color = DarkChocolate) },
      confirmButton = {
        Button(
          onClick = {
            showDeleteConfirm = false
            onDelete()
          },
          colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
        ) {
          Text("Delete")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = DarkChocolate) }
      },
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CampaignWizardScreen(
  existing: Campaign?,
  segments: List<AudienceSegment>,
  confirmedKols: List<KolCollaborator>,
  onCancel: () -> Unit,
  onSave: (Campaign) -> Unit,
  onGoToKolDirectory: () -> Unit,
) {
  BackHandler(onBack = onCancel)

  val todayStr = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
  val defaultEndStr = remember { LocalDate.now().plusDays(21).format(DateTimeFormatter.ISO_LOCAL_DATE) }

  var step by remember { mutableIntStateOf(1) }
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var description by remember { mutableStateOf(existing?.description ?: "") }
  var objectives by remember { mutableStateOf(existing?.objectives ?: "") }
  var startDate by remember { mutableStateOf(existing?.startDate?.ifBlank { todayStr } ?: todayStr) }
  var endDate by remember { mutableStateOf(existing?.endDate?.ifBlank { defaultEndStr } ?: defaultEndStr) }
  var budget by remember { mutableStateOf(existing?.budget ?: "") }
  var reachTarget by remember { mutableStateOf(existing?.kpiReachTarget?.takeIf { it > 0 }?.toString() ?: "25000") }
  var engTarget by remember { mutableStateOf(existing?.kpiEngagementTarget?.takeIf { it > 0 }?.toString() ?: "5000") }
  var growthTarget by remember { mutableStateOf(existing?.kpiGrowthTarget?.takeIf { it > 0 }?.toString() ?: "15") }

  val allPlatforms = listOf("Instagram", "TikTok", "YouTube", "LinkedIn", "X")
  val selectedPlatforms = remember {
    mutableStateListOf<String>().apply {
      addAll(existing?.platforms?.takeIf { it.isNotEmpty() } ?: listOf("Instagram"))
    }
  }

  var selectedSegmentId by remember { mutableStateOf(existing?.audienceSegmentId ?: "") }
  var customAudienceSummary by remember { mutableStateOf(existing?.audienceSummary ?: "") }

  var needsKol by remember { mutableStateOf(existing?.needsKol ?: false) }
  val selectedKolIds = remember {
    mutableStateListOf<String>().apply { addAll(existing?.assignedKolIds.orEmpty()) }
  }

  Column(
    modifier =
      Modifier
        .fillMaxSize()
        .padding(horizontal = 20.dp, vertical = 10.dp)
        .verticalScroll(rememberScrollState()),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(onClick = onCancel) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Cancel", tint = DarkChocolate)
      }
      Column {
        Text(
          text = if (existing == null) "Create Campaign" else "Edit Campaign",
          fontFamily = PlayfairDisplayFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 24.sp,
          color = Burgundy,
        )
        Text(
          text = "Step $step of 3 — " + when (step) {
            1 -> "Objectives & KPIs"
            2 -> "Audience Segmentation"
            else -> "KOL Selection Decision"
          },
          style = MaterialTheme.typography.bodySmall,
          color = DarkChocolateMuted,
        )
      }
    }

    Spacer(modifier = Modifier.height(10.dp))
    LinearProgressIndicator(
      progress = { step / 3f },
      modifier = Modifier.fillMaxWidth().height(6.dp),
      color = Burgundy,
      trackColor = CreamSurfaceMuted,
    )
    Spacer(modifier = Modifier.height(16.dp))

    CreatifiesCard {
      Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (step) {
          1 -> {
            OutlinedTextField(
              value = name,
              onValueChange = { name = it },
              label = { Text("Campaign Name *") },
              placeholder = { Text("e.g., Summer Glow Launch") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("campaign_name_input"),
            )
            OutlinedTextField(
              value = objectives,
              onValueChange = { objectives = it },
              label = { Text("Campaign Objective *") },
              placeholder = { Text("e.g., Drive 25K reach & product awareness") },
              modifier = Modifier.fillMaxWidth().testTag("campaign_objectives_input"),
            )
            OutlinedTextField(
              value = description,
              onValueChange = { description = it },
              label = { Text("Description (optional)") },
              modifier = Modifier.fillMaxWidth(),
            )
            Text("Social Media Platforms *", style = MaterialTheme.typography.labelLarge, color = DarkChocolate)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              allPlatforms.forEach { platform ->
                val active = platform in selectedPlatforms
                FilterChip(
                  selected = active,
                  onClick = {
                    if (active && selectedPlatforms.size > 1) selectedPlatforms.remove(platform)
                    else if (!active) selectedPlatforms.add(platform)
                  },
                  label = { Text(platform) },
                  colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Burgundy, selectedLabelColor = Cream),
                )
              }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              OutlinedTextField(
                value = startDate,
                onValueChange = { startDate = it },
                label = { Text("Start Date") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = endDate,
                onValueChange = { endDate = it },
                label = { Text("End Date") },
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
            OutlinedTextField(
              value = budget,
              onValueChange = { budget = it },
              label = { Text("Budget (optional)") },
              placeholder = { Text("e.g., $2,000") },
              singleLine = true,
              modifier = Modifier.fillMaxWidth(),
            )
            Text("Measurable KPI Targets", style = MaterialTheme.typography.labelLarge, color = DarkChocolate)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedTextField(
                value = reachTarget,
                onValueChange = { reachTarget = it.filter(Char::isDigit) },
                label = { Text("Reach") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = engTarget,
                onValueChange = { engTarget = it.filter(Char::isDigit) },
                label = { Text("Engagement") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
              OutlinedTextField(
                value = growthTarget,
                onValueChange = { growthTarget = it.filter(Char::isDigit) },
                label = { Text("Growth %") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f),
              )
            }
          }

          2 -> {
            Text(
              text = "Connect Target Audience Segment",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = DarkChocolate,
            )
            if (segments.isNotEmpty()) {
              Text(
                text = "Select an existing audience persona:",
                style = MaterialTheme.typography.bodySmall,
                color = DarkChocolateMuted,
              )
              segments.forEach { seg ->
                val isSelected = selectedSegmentId == seg.id
                Surface(
                  color = if (isSelected) BurgundySoft else CreamSurfaceMuted.copy(alpha = 0.5f),
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, if (isSelected) Burgundy else CreamOutline),
                  modifier =
                    Modifier
                      .fillMaxWidth()
                      .clickable {
                        selectedSegmentId = if (isSelected) "" else seg.id
                        if (!isSelected) customAudienceSummary = "${seg.name} (${seg.ageRange}) — ${seg.location}"
                      },
                ) {
                  Column(modifier = Modifier.padding(12.dp)) {
                    Text(seg.name, style = MaterialTheme.typography.titleSmall, color = DarkChocolate)
                    Text(seg.personaSummary, style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
                  }
                }
              }
            }
            OutlinedTextField(
              value = customAudienceSummary,
              onValueChange = { customAudienceSummary = it },
              label = { Text("Target Audience Summary") },
              placeholder = { Text("e.g., Urban creators 22-34 interested in lifestyle & design") },
              modifier = Modifier.fillMaxWidth(),
            )
          }

          3 -> {
            Text(
              text = "KOL Collaboration Decision",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = DarkChocolate,
            )
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Does this campaign require KOLs?", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                Text(
                  if (needsKol) "Yes — attach confirmed KOL collaborators below." else "No — proceed directly to content planning.",
                  style = MaterialTheme.typography.bodySmall,
                  color = DarkChocolateMuted,
                )
              }
              Switch(
                checked = needsKol,
                onCheckedChange = { needsKol = it },
                colors = SwitchDefaults.colors(checkedThumbColor = Cream, checkedTrackColor = Burgundy),
              )
            }
            if (needsKol) {
              if (confirmedKols.isEmpty()) {
                Surface(
                  color = LightBlue.copy(alpha = 0.55f),
                  shape = RoundedCornerShape(14.dp),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                      "You haven't selected any KOL collaborators yet.",
                      style = MaterialTheme.typography.bodySmall,
                      color = DarkChocolate,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = onGoToKolDirectory) {
                      Text("Discover or Add KOLs", color = Burgundy)
                    }
                  }
                }
              } else {
                Text("Select confirmed KOLs to assign:", style = MaterialTheme.typography.labelMedium, color = DarkChocolate)
                confirmedKols.forEach { kol ->
                  val checked = kol.id in selectedKolIds
                  Row(
                    modifier =
                      Modifier
                        .fillMaxWidth()
                        .clickable {
                          if (checked) selectedKolIds.remove(kol.id) else selectedKolIds.add(kol.id)
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                  ) {
                    Checkbox(
                      checked = checked,
                      onCheckedChange = {
                        if (checked) selectedKolIds.remove(kol.id) else selectedKolIds.add(kol.id)
                      },
                      colors = CheckboxDefaults.colors(checkedColor = Burgundy),
                    )
                    Column {
                      Text(kol.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                      Text("${kol.handle} • ${kol.platform} • ${kol.category}", style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
                    }
                  }
                }
              }
            }
          }
        }
      }
    }

    Spacer(modifier = Modifier.height(16.dp))
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (step > 1) {
        OutlinedButton(
          onClick = { step -= 1 },
          shape = RoundedCornerShape(50),
          modifier = Modifier.weight(1f),
        ) {
          Text("Back", color = DarkChocolate)
        }
      }
      Button(
        onClick = {
          if (step < 3) {
            step += 1
          } else {
            val saved =
              Campaign(
                id = existing?.id ?: "",
                userId = existing?.userId ?: "",
                name = name.trim(),
                description = description.trim().takeIf { it.isNotEmpty() },
                objectives = objectives.trim(),
                platforms = selectedPlatforms.toList(),
                startDate = startDate.trim(),
                endDate = endDate.trim(),
                budget = budget.trim().takeIf { it.isNotEmpty() },
                kpiReachTarget = reachTarget.toLongOrNull() ?: 0L,
                kpiEngagementTarget = engTarget.toLongOrNull() ?: 0L,
                kpiGrowthTarget = growthTarget.toLongOrNull() ?: 0L,
                status = existing?.status ?: CampaignStatus.ACTIVE.name,
                needsKol = needsKol,
                audienceSegmentId = selectedSegmentId.takeIf { it.isNotBlank() },
                audienceSummary = customAudienceSummary.trim().takeIf { it.isNotEmpty() },
                assignedKolIds = if (needsKol) selectedKolIds.toList() else emptyList(),
              )
            onSave(saved)
          }
        },
        enabled = if (step == 1) name.trim().isNotEmpty() && objectives.trim().isNotEmpty() else true,
        shape = RoundedCornerShape(50),
        colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
        modifier = Modifier.weight(1f).testTag("campaign_wizard_next_save"),
      ) {
        Text(if (step < 3) "Next" else "Save Campaign")
      }
    }
    Spacer(modifier = Modifier.height(24.dp))
  }
}
