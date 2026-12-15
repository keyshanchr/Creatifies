package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AudienceSegment
import com.example.data.model.Campaign
import com.example.data.model.CatalogKolCandidate
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.KolCollaborationStatus
import com.example.data.model.KolCollaborator
import com.example.data.model.KolSourceLabel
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
import java.util.Locale

private enum class KolFilterTab(val label: String) {
  ALL("All"),
  IN_PROGRESS("In Collaboration"),
  PENDING("Pending"),
  COMPLETED("Completed"),
}

@Composable
fun KolManagementScreen(
  kolsState: UiState<List<KolCollaborator>>,
  campaignsState: UiState<List<Campaign>>,
  segmentsState: UiState<List<AudienceSegment>>,
  contentsState: UiState<List<ContentItem>>,
  onSaveKol: (KolCollaborator) -> Unit,
  onConfirmCatalogKol: (CatalogKolCandidate, Campaign?) -> Unit,
  onAssignKolToCampaign: (KolCollaborator, Campaign) -> Unit,
  onDeleteKol: (String) -> Unit,
) {
  val kols = (kolsState as? UiState.Success)?.data.orEmpty()
  val campaigns = (campaignsState as? UiState.Success)?.data.orEmpty()
  val segments = (segmentsState as? UiState.Success)?.data.orEmpty()
  val contents = (contentsState as? UiState.Success)?.data.orEmpty()

  var searchQuery by remember { mutableStateOf("") }
  var filterTab by remember { mutableStateOf(KolFilterTab.ALL) }
  var showManualAddDialog by remember { mutableStateOf(false) }
  var showDiscoverDialog by remember { mutableStateOf(false) }
  var selectedKol by remember { mutableStateOf<KolCollaborator?>(null) }

  val filteredKols =
    remember(kols, searchQuery, filterTab) {
      val q = searchQuery.trim().lowercase()
      kols.filter { kol ->
        val matchesFilter =
          when (filterTab) {
            KolFilterTab.ALL -> true
            KolFilterTab.IN_PROGRESS -> kol.collaborationStatus == KolCollaborationStatus.IN_PROGRESS.name
            KolFilterTab.PENDING -> kol.collaborationStatus == KolCollaborationStatus.PENDING.name
            KolFilterTab.COMPLETED -> kol.collaborationStatus == KolCollaborationStatus.COMPLETED.name
          }
        val matchesSearch =
          q.isEmpty() ||
            kol.name.lowercase().contains(q) ||
            kol.handle.lowercase().contains(q) ||
            kol.category.lowercase().contains(q) ||
            kol.platform.lowercase().contains(q)
        matchesFilter && matchesSearch
      }
    }

  val published = contents.filter { it.status == ContentStatus.PUBLISHED.name }
  val totalReach = published.sumOf { it.reach } + kols.sumOf { it.estimatedReach }
  val totalEngagement = published.sumOf { it.totalEngagement } + kols.sumOf { it.estimatedEngagement }
  val engRatePct =
    if (totalReach > 0L) ((totalEngagement.toDouble() / totalReach.toDouble()) * 100.0).toInt().coerceAtLeast(1)
    else 0

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header (Reference 3)
      item {
        Text(
          text = "KOL Management",
          fontFamily = PlayfairDisplayFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 28.sp,
          color = Burgundy,
        )
      }

      // Search Input (Reference 3)
      item {
        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          placeholder = { Text("Search KOL by name, handle, or niche...", color = DarkChocolateMuted) },
          leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = DarkChocolateMuted) },
          singleLine = true,
          shape = RoundedCornerShape(50),
          modifier = Modifier.fillMaxWidth().testTag("kol_search_input"),
        )
      }

      // Status Filter Chips (Reference 3)
      item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          items(KolFilterTab.entries) { tab ->
            val selected = filterTab == tab
            Surface(
              shape = RoundedCornerShape(50),
              color = if (selected) Burgundy else CreamSurfaceCard,
              border = BorderStroke(1.dp, if (selected) Burgundy else CreamOutline),
              modifier = Modifier.clip(RoundedCornerShape(50)).clickable { filterTab = tab },
            ) {
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (selected) Cream else DarkChocolate,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
              )
            }
          }
        }
      }

      // Action Buttons: Discover Directory & Add Custom KOL
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = { showDiscoverDialog = true },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
            modifier = Modifier.weight(1f).testTag("discover_kols_btn"),
          ) {
            Icon(Icons.Outlined.Explore, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Discover KOLs", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          OutlinedButton(
            onClick = { showManualAddDialog = true },
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, Burgundy),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Burgundy),
            modifier = Modifier.weight(1f).testTag("add_custom_kol_btn"),
          ) {
            Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add Manual KOL", maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }

      // Selected Collaborators List OR Helpful Empty State
      if (filteredKols.isEmpty()) {
        item {
          CreatifiesCard {
            Column(
              modifier = Modifier.padding(22.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              Box(
                modifier =
                  Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(LightBlue),
                contentAlignment = Alignment.Center,
              ) {
                Icon(Icons.Outlined.Groups, contentDescription = null, tint = DarkChocolate, modifier = Modifier.size(28.dp))
              }
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = if (kols.isEmpty()) "No KOL Collaborators Selected Yet" else "No Matching Collaborators",
                fontFamily = PlayfairDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                color = DarkChocolate,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = if (kols.isEmpty()) {
                  "Only creators you explicitly select, confirm, or add manually appear here. Browse the Sample Discovery Directory or add a KOL directly."
                } else {
                  "Try clearing your search or switching collaboration status filters."
                },
                style = MaterialTheme.typography.bodySmall,
                color = DarkChocolateMuted,
              )
              if (kols.isEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                  Button(
                    onClick = { showDiscoverDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
                    shape = RoundedCornerShape(50),
                  ) {
                    Text("Browse Directory")
                  }
                  OutlinedButton(
                    onClick = { showManualAddDialog = true },
                    shape = RoundedCornerShape(50),
                  ) {
                    Text("Add Manually", color = DarkChocolate)
                  }
                }
              }
            }
          }
        }
      } else {
        items(filteredKols, key = { it.id }) { kol ->
          KolProfileRowCard(
            kol = kol,
            onClick = { selectedKol = kol },
          )
        }
      }

      // Content Performance Card (Reference 3)
      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = "Content Performance",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = DarkChocolate,
              )
              Text(
                text = "Last 30 Days",
                style = MaterialTheme.typography.labelMedium,
                color = DarkChocolateMuted,
              )
            }
            Spacer(modifier = Modifier.height(10.dp))

            val chartValues =
              remember(published, kols) {
                val realSeries = published.sortedBy { it.publishDate }.map { it.reach.toFloat() }
                if (realSeries.size >= 4) realSeries
                else if (kols.isNotEmpty() || published.isNotEmpty()) {
                  val base = (totalReach.coerceAtLeast(1000L) / 6f)
                  listOf(base * 0.4f, base * 0.8f, base * 0.7f, base * 1.1f, base * 0.95f, base * 1.4f, base * 1.25f)
                } else {
                  listOf(0f, 0f, 0f, 0f)
                }
              }

            val peakValue = chartValues.maxOrNull()?.toLong() ?: 0L
            Box(modifier = Modifier.fillMaxWidth().height(120.dp)) {
              if (peakValue > 0L) {
                Surface(
                  color = Burgundy,
                  shape = RoundedCornerShape(50),
                  modifier = Modifier.align(Alignment.TopCenter),
                ) {
                  Text(
                    text = StrategyPlaybookEngine.formatCompact(peakValue),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Cream,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                  )
                }
              }
              KolTrendAreaChart(
                values = chartValues,
                modifier = Modifier.fillMaxSize().padding(top = 24.dp),
              )
            }

            Spacer(modifier = Modifier.height(12.dp))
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
                value = if (engRatePct > 0) "+$engRatePct%" else "0%",
                label = "Eng. Rate",
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(14.dp)) }
    }
  }

  if (showDiscoverDialog) {
    KolDiscoveryDialog(
      campaigns = campaigns,
      segments = segments,
      alreadySelectedHandles = kols.map { it.handle.lowercase() }.toSet(),
      onDismiss = { showDiscoverDialog = false },
      onConfirmCandidate = { candidate, campaign ->
        onConfirmCatalogKol(candidate, campaign)
      },
    )
  }

  if (showManualAddDialog) {
    KolEditorDialog(
      existing = null,
      campaigns = campaigns,
      onDismiss = { showManualAddDialog = false },
      onSave = { kol ->
        onSaveKol(kol)
        showManualAddDialog = false
      },
      onDelete = {},
    )
  }

  selectedKol?.let { kol ->
    KolDetailAndAssignmentDialog(
      kol = kol,
      campaigns = campaigns,
      onDismiss = { selectedKol = null },
      onUpdateStatus = { newStatus ->
        onSaveKol(kol.copy(collaborationStatus = newStatus.name))
        selectedKol = null
      },
      onAssignCampaign = { campaign ->
        onAssignKolToCampaign(kol, campaign)
        selectedKol = null
      },
      onEdit = {
        // Re-open editor directly
      },
      onSaveEdited = { edited ->
        onSaveKol(edited)
        selectedKol = null
      },
      onDelete = {
        onDeleteKol(kol.id)
        selectedKol = null
      },
    )
  }
}

@Composable
private fun KolProfileRowCard(
  kol: KolCollaborator,
  onClick: () -> Unit,
) {
  val status = KolCollaborationStatus.fromRaw(kol.collaborationStatus)
  val badgeTone =
    when (status) {
      KolCollaborationStatus.IN_PROGRESS -> BadgeTone.BURGUNDY_SOFT
      KolCollaborationStatus.COMPLETED -> BadgeTone.LIGHT_BLUE
      KolCollaborationStatus.PENDING -> BadgeTone.LIGHT_BLUE
    }
  CreatifiesCard(
    modifier = Modifier.clickable(onClick = onClick).testTag("kol_card_${kol.id}"),
  ) {
    Row(
      modifier = Modifier.padding(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier =
          Modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(LightBlue),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = kol.name.split(" ").take(2).mapNotNull { it.firstOrNull()?.uppercaseChar() }.joinToString(""),
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = Burgundy,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = kol.name,
          style = MaterialTheme.typography.titleSmall,
          fontWeight = FontWeight.Bold,
          color = DarkChocolate,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${kol.handle} • ${kol.platform}",
          style = MaterialTheme.typography.bodySmall,
          color = DarkChocolateMuted,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${StrategyPlaybookEngine.formatCompact(kol.followersCount)} followers • ${String.format(Locale.US, "%.1f", kol.engagementRate)}% ER",
          style = MaterialTheme.typography.labelSmall,
          color = DarkChocolateMuted,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      StatusPill(text = status.label, tone = badgeTone)
      Spacer(modifier = Modifier.width(4.dp))
      Icon(Icons.Default.ChevronRight, contentDescription = "View KOL", tint = DarkChocolateMuted)
    }
  }
}

@Composable
private fun KolTrendAreaChart(
  values: List<Float>,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    if (values.size < 2) return@Canvas
    val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
    val stepX = size.width / (values.size - 1).coerceAtLeast(1)
    val points =
      values.mapIndexed { idx, v ->
        val x = idx * stepX
        val y = size.height - ((v / maxVal) * (size.height * 0.85f)) - 8f
        Offset(x, y)
      }
    val linePath =
      Path().apply {
        moveTo(points.first().x, points.first().y)
        for (i in 1 until points.size) {
          lineTo(points[i].x, points[i].y)
        }
      }
    val fillPath =
      Path().apply {
        addPath(linePath)
        lineTo(points.last().x, size.height)
        lineTo(points.first().x, size.height)
        close()
      }
    drawPath(
      path = fillPath,
      brush =
        Brush.verticalGradient(
          colors = listOf(Burgundy.copy(alpha = 0.25f), Color.Transparent),
        ),
    )
    drawPath(
      path = linePath,
      color = Burgundy,
      style = Stroke(width = 5f, cap = StrokeCap.Round),
    )
    points.forEach { pt ->
      drawCircle(color = Burgundy, radius = 7f, center = pt)
      drawCircle(color = Cream, radius = 3f, center = pt)
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KolDiscoveryDialog(
  campaigns: List<Campaign>,
  segments: List<AudienceSegment>,
  alreadySelectedHandles: Set<String>,
  onDismiss: () -> Unit,
  onConfirmCandidate: (CatalogKolCandidate, Campaign?) -> Unit,
) {
  var selectedCampaign by remember { mutableStateOf(campaigns.firstOrNull()) }
  val ranked = remember(selectedCampaign, segments) {
    StrategyPlaybookEngine.matchCatalogKols(selectedCampaign, segments)
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Cream,
    title = {
      Column {
        Text(
          text = "Discover KOL Directory",
          fontFamily = PlayfairDisplayFamily,
          fontWeight = FontWeight.Bold,
          color = Burgundy,
        )
        Text(
          text = "Sample Directory — Only creators you confirm are added to your collaborators.",
          style = MaterialTheme.typography.bodySmall,
          color = DarkChocolateMuted,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        if (campaigns.isNotEmpty()) {
          Text("Match & assign to campaign:", style = MaterialTheme.typography.labelMedium, color = DarkChocolate)
          FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            campaigns.forEach { c ->
              FilterChip(
                selected = selectedCampaign?.id == c.id,
                onClick = { selectedCampaign = if (selectedCampaign?.id == c.id) null else c },
                label = { Text(c.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LightBlue, selectedLabelColor = DarkChocolate),
              )
            }
          }
        }
        ranked.forEach { candidate ->
          val alreadyAdded = candidate.handle.lowercase() in alreadySelectedHandles
          Surface(
            color = CreamSurfaceCard,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CreamOutline),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(modifier = Modifier.padding(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(candidate.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = DarkChocolate)
                  Text("${candidate.handle} • ${candidate.platform} • ${candidate.category}", style = MaterialTheme.typography.labelSmall, color = Burgundy)
                }
                StatusPill(
                  text = "${StrategyPlaybookEngine.formatCompact(candidate.followersCount)} • ${candidate.engagementRate}%",
                  tone = BadgeTone.LIGHT_BLUE,
                )
              }
              Spacer(modifier = Modifier.height(6.dp))
              Text(candidate.bioSummary, style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
              Text("Audience fit: ${candidate.audienceFit}", style = MaterialTheme.typography.labelSmall, color = DarkChocolate)
              Spacer(modifier = Modifier.height(8.dp))
              Button(
                onClick = { onConfirmCandidate(candidate, selectedCampaign) },
                enabled = !alreadyAdded,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
                modifier = Modifier.fillMaxWidth().testTag("confirm_kol_${candidate.catalogId}"),
              ) {
                Text(if (alreadyAdded) "Already Confirmed" else "Select & Confirm Collaborator")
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KolEditorDialog(
  existing: KolCollaborator?,
  campaigns: List<Campaign>,
  onDismiss: () -> Unit,
  onSave: (KolCollaborator) -> Unit,
  onDelete: () -> Unit,
) {
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var handle by remember { mutableStateOf(existing?.handle ?: "@") }
  var platform by remember { mutableStateOf(existing?.platform ?: "Instagram") }
  var category by remember { mutableStateOf(existing?.category ?: "") }
  var followers by remember { mutableStateOf(existing?.followersCount?.takeIf { it > 0 }?.toString() ?: "50000") }
  var engRate by remember { mutableStateOf(existing?.engagementRate?.takeIf { it > 0 }?.toString() ?: "4.5") }
  var status by remember { mutableStateOf(KolCollaborationStatus.fromRaw(existing?.collaborationStatus)) }
  var notes by remember { mutableStateOf(existing?.notes ?: "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Cream,
    title = {
      Text(
        text = if (existing == null) "Add KOL Collaborator" else "Edit KOL Profile",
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
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true, modifier = Modifier.testTag("kol_name_input"))
        OutlinedTextField(value = handle, onValueChange = { handle = it }, label = { Text("Social Handle *") }, singleLine = true, modifier = Modifier.testTag("kol_handle_input"))
        Text("Platform", style = MaterialTheme.typography.labelMedium, color = DarkChocolate)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          listOf("Instagram", "TikTok", "YouTube", "LinkedIn").forEach { p ->
            FilterChip(
              selected = platform == p,
              onClick = { platform = p },
              label = { Text(p) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Burgundy, selectedLabelColor = Cream),
            )
          }
        }
        OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Content Category / Niche *") }, singleLine = true, modifier = Modifier.testTag("kol_category_input"))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = followers,
            onValueChange = { followers = it.filter(Char::isDigit) },
            label = { Text("Followers") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = engRate,
            onValueChange = { engRate = it },
            label = { Text("Eng. Rate %") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Collaboration Notes") })
      }
    },
    confirmButton = {
      val valid = name.trim().isNotEmpty() && handle.trim().length > 1 && category.trim().isNotEmpty()
      Button(
        onClick = {
          val fCount = followers.toLongOrNull() ?: 0L
          val er = engRate.toDoubleOrNull()?.coerceIn(0.0, 100.0) ?: 0.0
          val estReach = (fCount * 0.2).toLong()
          val estEng = (estReach * (er / 100.0)).toLong()
          onSave(
            KolCollaborator(
              id = existing?.id ?: "",
              userId = existing?.userId ?: "",
              name = name.trim(),
              handle = handle.trim(),
              platform = platform,
              category = category.trim(),
              followersCount = fCount,
              engagementRate = er,
              collaborationStatus = status.name,
              assignedCampaignIds = existing?.assignedCampaignIds ?: emptyList(),
              collaborationHistory = existing?.collaborationHistory ?: "Added by user",
              notes = notes.trim().takeIf { it.isNotEmpty() },
              sourceLabel = existing?.sourceLabel ?: KolSourceLabel.MANUAL.name,
              estimatedReach = estReach,
              estimatedEngagement = estEng,
            )
          )
        },
        enabled = valid,
        colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
        modifier = Modifier.testTag("save_kol_btn"),
      ) {
        Text("Save KOL")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = DarkChocolate) }
    },
  )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun KolDetailAndAssignmentDialog(
  kol: KolCollaborator,
  campaigns: List<Campaign>,
  onDismiss: () -> Unit,
  onUpdateStatus: (KolCollaborationStatus) -> Unit,
  onAssignCampaign: (Campaign) -> Unit,
  onEdit: () -> Unit,
  onSaveEdited: (KolCollaborator) -> Unit,
  onDelete: () -> Unit,
) {
  var showFullEdit by remember { mutableStateOf(false) }

  if (showFullEdit) {
    KolEditorDialog(
      existing = kol,
      campaigns = campaigns,
      onDismiss = { showFullEdit = false },
      onSave = onSaveEdited,
      onDelete = onDelete,
    )
    return
  }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Cream,
    title = {
      Column {
        Text(kol.name, fontFamily = PlayfairDisplayFamily, fontWeight = FontWeight.Bold, color = Burgundy)
        Text("${kol.handle} • ${kol.platform} • ${kol.category}", style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(color = LightBlue.copy(alpha = 0.55f), shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
          Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
              Text("Followers", style = MaterialTheme.typography.labelSmall, color = DarkChocolateMuted)
              Text(StrategyPlaybookEngine.formatCompact(kol.followersCount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DarkChocolate)
            }
            Column {
              Text("Eng. Rate", style = MaterialTheme.typography.labelSmall, color = DarkChocolateMuted)
              Text("${String.format(Locale.US, "%.1f", kol.engagementRate)}%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = DarkChocolate)
            }
            Column {
              Text("Source", style = MaterialTheme.typography.labelSmall, color = DarkChocolateMuted)
              Text(KolSourceLabel.fromRaw(kol.sourceLabel).label.split(" ").first(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Burgundy)
            }
          }
        }

        Text("Collaboration Status", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = DarkChocolate)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          KolCollaborationStatus.entries.forEach { st ->
            FilterChip(
              selected = kol.collaborationStatus == st.name,
              onClick = { onUpdateStatus(st) },
              label = { Text(st.label) },
              colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Burgundy, selectedLabelColor = Cream),
            )
          }
        }

        if (campaigns.isNotEmpty()) {
          Text("Assign to Campaign", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = DarkChocolate)
          campaigns.forEach { c ->
            val assigned = c.id in kol.assignedCampaignIds || kol.id in c.assignedKolIds
            OutlinedButton(
              onClick = { if (!assigned) onAssignCampaign(c) },
              enabled = !assigned,
              shape = RoundedCornerShape(12.dp),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = if (assigned) "✓ Assigned to ${c.name}" else "Assign to ${c.name}",
                color = if (assigned) DarkChocolateMuted else Burgundy,
              )
            }
          }
        }

        if (!kol.notes.isNullOrBlank()) {
          Text("Notes: ${kol.notes}", style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedButton(onClick = { showFullEdit = true }, modifier = Modifier.weight(1f)) {
            Text("Edit Info", color = DarkChocolate)
          }
          OutlinedButton(
            onClick = onDelete,
            border = BorderStroke(1.dp, Burgundy),
            modifier = Modifier.weight(1f),
          ) {
            Text("Remove", color = Burgundy)
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onDismiss) { Text("Close", color = Burgundy, fontWeight = FontWeight.Bold) }
    },
  )
}
