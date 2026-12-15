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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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
import com.example.ui.theme.CreamSurfaceMuted
import com.example.ui.theme.DarkChocolate
import com.example.ui.theme.DarkChocolateMuted
import com.example.ui.theme.LightBlue
import com.example.ui.theme.PlayfairDisplayFamily
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsAndEvaluationScreen(
  campaignsState: UiState<List<Campaign>>,
  contentsState: UiState<List<ContentItem>>,
  kolsState: UiState<List<KolCollaborator>>,
  initialCampaignId: String? = null,
  onNavigateToCalendar: () -> Unit,
) {
  val campaigns = (campaignsState as? UiState.Success)?.data.orEmpty()
  val contents = (contentsState as? UiState.Success)?.data.orEmpty()
  val kols = (kolsState as? UiState.Success)?.data.orEmpty()

  var selectedCampaignId by remember(initialCampaignId) { mutableStateOf(initialCampaignId ?: "") }
  var selectedPlatform by remember { mutableStateOf("All") }
  var selectedRange by remember { mutableStateOf("All Time") }

  val filteredPublished =
    remember(contents, selectedCampaignId, selectedPlatform, selectedRange) {
      val today = LocalDate.now()
      contents.filter { item ->
        item.status == ContentStatus.PUBLISHED.name &&
          (selectedCampaignId.isEmpty() || item.campaignId == selectedCampaignId) &&
          (selectedPlatform == "All" || item.platform.equals(selectedPlatform, ignoreCase = true)) &&
          when (selectedRange) {
            "Last 7 Days" -> {
              val d = runCatching { LocalDate.parse(item.publishDate) }.getOrNull()
              d == null || !d.isBefore(today.minusDays(7))
            }
            "Last 30 Days" -> {
              val d = runCatching { LocalDate.parse(item.publishDate) }.getOrNull()
              d == null || !d.isBefore(today.minusDays(30))
            }
            else -> true
          }
      }
    }

  val totalReach = filteredPublished.sumOf { it.reach }
  val totalImpressions = filteredPublished.sumOf { it.impressions }
  val totalLikes = filteredPublished.sumOf { it.likes }
  val totalComments = filteredPublished.sumOf { it.comments }
  val totalShares = filteredPublished.sumOf { it.shares }
  val totalSaves = filteredPublished.sumOf { it.saves }
  val totalEngagement = totalLikes + totalComments + totalShares + totalSaves
  val engagementRate =
    if (totalReach > 0L) (totalEngagement.toDouble() / totalReach.toDouble()) * 100.0 else 0.0

  val evaluatedCampaign =
    remember(campaigns, selectedCampaignId) {
      if (selectedCampaignId.isNotEmpty()) campaigns.firstOrNull { it.id == selectedCampaignId }
      else campaigns.firstOrNull()
    }
  val evaluationReport =
    remember(evaluatedCampaign, contents, kols) {
      evaluatedCampaign?.let { StrategyPlaybookEngine.evaluateCampaign(it, contents, kols) }
    }

  Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.fillMaxSize().widthIn(max = 640.dp),
      contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        Text(
          text = "Analytics & Evaluation",
          fontFamily = PlayfairDisplayFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 26.sp,
          color = Burgundy,
        )
      }

      // Filters: Campaign, Platform, Date Range
      item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          if (campaigns.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              item {
                FilterChip(
                  selected = selectedCampaignId.isEmpty(),
                  onClick = { selectedCampaignId = "" },
                  label = { Text("All Campaigns") },
                  colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Burgundy, selectedLabelColor = Cream),
                )
              }
              items(campaigns, key = { it.id }) { c ->
                FilterChip(
                  selected = selectedCampaignId == c.id,
                  onClick = { selectedCampaignId = c.id },
                  label = { Text(c.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                  colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Burgundy, selectedLabelColor = Cream),
                )
              }
            }
          }
          FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("All", "Instagram", "TikTok", "YouTube").forEach { p ->
              FilterChip(
                selected = selectedPlatform == p,
                onClick = { selectedPlatform = p },
                label = { Text(p, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = LightBlue, selectedLabelColor = DarkChocolate),
              )
            }
            listOf("Last 7 Days", "Last 30 Days", "All Time").forEach { r ->
              FilterChip(
                selected = selectedRange == r,
                onClick = { selectedRange = r },
                label = { Text(r, style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DarkChocolate, selectedLabelColor = Cream),
              )
            }
          }
        }
      }

      // Key Metrics Grid
      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "Campaign Performance Summary",
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = DarkChocolate,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              MetricBlueTile(
                icon = Icons.Outlined.BarChart,
                value = StrategyPlaybookEngine.formatCompact(totalReach),
                label = "Reach",
                modifier = Modifier.weight(1f),
              )
              MetricBlueTile(
                icon = Icons.Outlined.Visibility,
                value = StrategyPlaybookEngine.formatCompact(totalImpressions),
                label = "Impressions",
                modifier = Modifier.weight(1f),
              )
              MetricBlueTile(
                icon = Icons.AutoMirrored.Outlined.TrendingUp,
                value = String.format(Locale.US, "%.1f%%", engagementRate),
                label = "Eng. Rate",
                modifier = Modifier.weight(1f),
              )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
              MetricBlueTile(
                icon = Icons.Outlined.FavoriteBorder,
                value = StrategyPlaybookEngine.formatCompact(totalLikes),
                label = "Likes",
                modifier = Modifier.weight(1f),
              )
              MetricBlueTile(
                icon = Icons.Outlined.Groups,
                value = StrategyPlaybookEngine.formatCompact(totalComments + totalShares),
                label = "Comm. & Shares",
                modifier = Modifier.weight(1f),
              )
              MetricBlueTile(
                icon = Icons.Outlined.BookmarkBorder,
                value = StrategyPlaybookEngine.formatCompact(totalSaves),
                label = "Saves",
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }

      // Engagement Breakdown Chart
      item {
        CreatifiesCard {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = "Engagement Breakdown",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = DarkChocolate,
            )
            Spacer(modifier = Modifier.height(12.dp))
            if (totalEngagement == 0L) {
              Text(
                text = "No published post metrics recorded for this filter yet. Mark a post as Published in the Calendar and enter its post-publication metrics.",
                style = MaterialTheme.typography.bodySmall,
                color = DarkChocolateMuted,
              )
              Spacer(modifier = Modifier.height(10.dp))
              Button(
                onClick = onNavigateToCalendar,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
              ) {
                Text("Go to Content Calendar")
              }
            } else {
              val metrics = listOf(
                "Likes" to totalLikes.toFloat(),
                "Comments" to totalComments.toFloat(),
                "Shares" to totalShares.toFloat(),
                "Saves" to totalSaves.toFloat(),
              )
              EngagementBarChart(metrics = metrics, modifier = Modifier.fillMaxWidth().height(130.dp))
            }
          }
        }
      }

      // Integrated Campaign Evaluation Report
      if (evaluationReport != null) {
        item {
          CreatifiesCard {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "CAMPAIGN EVALUATION REPORT",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = Burgundy,
                  )
                  Text(
                    text = evaluationReport.campaign.name,
                    fontFamily = PlayfairDisplayFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = DarkChocolate,
                  )
                }
                StatusPill(
                  text = "${evaluationReport.kolCount} KOL(s)",
                  tone = BadgeTone.LIGHT_BLUE,
                )
              }

              // KPI Target Progress Bars
              Text(
                text = "Reach vs KPI (${StrategyPlaybookEngine.formatCompact(evaluationReport.totalReach)} / ${StrategyPlaybookEngine.formatCompact(evaluationReport.campaign.kpiReachTarget)})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = DarkChocolate,
              )
              LinearProgressIndicator(
                progress = { evaluationReport.reachTargetProgress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = Burgundy,
                trackColor = LightBlue,
              )

              Text(
                text = "Engagement vs KPI (${StrategyPlaybookEngine.formatCompact(evaluationReport.totalEngagement)} / ${StrategyPlaybookEngine.formatCompact(evaluationReport.campaign.kpiEngagementTarget)})",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = DarkChocolate,
              )
              LinearProgressIndicator(
                progress = { evaluationReport.engagementTargetProgress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = DarkChocolate,
                trackColor = LightBlue,
              )

              // Achieved & Unachieved Targets
              evaluationReport.achievedTargets.forEach { msg ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = DarkChocolate, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(msg, style = MaterialTheme.typography.bodySmall, color = DarkChocolate)
                }
              }
              evaluationReport.unachievedTargets.forEach { msg ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = Burgundy, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(msg, style = MaterialTheme.typography.bodySmall, color = Burgundy)
                }
              }

              // Strengths & Weaknesses
              if (evaluationReport.strengths.isNotEmpty()) {
                Surface(color = LightBlue.copy(alpha = 0.55f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(12.dp)) {
                    Text("Strengths", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = DarkChocolate)
                    evaluationReport.strengths.forEach { s ->
                      Text("• $s", style = MaterialTheme.typography.bodySmall, color = DarkChocolate)
                    }
                  }
                }
              }

              if (evaluationReport.weaknesses.isNotEmpty()) {
                Surface(color = BurgundySoft.copy(alpha = 0.6f), shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                  Column(modifier = Modifier.padding(12.dp)) {
                    Text("Areas to Improve", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Burgundy)
                    evaluationReport.weaknesses.forEach { w ->
                      Text("• $w", style = MaterialTheme.typography.bodySmall, color = DarkChocolate)
                    }
                  }
                }
              }

              // Recommendations for future campaigns
              Surface(
                color = CreamSurfaceMuted,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, CreamOutline),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = Burgundy, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Recommendations for Next Campaign", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Burgundy)
                  }
                  Spacer(modifier = Modifier.height(4.dp))
                  evaluationReport.recommendations.forEach { rec ->
                    Text("• $rec", style = MaterialTheme.typography.bodySmall, color = DarkChocolate)
                  }
                }
              }
            }
          }
        }
      }

      // Top Content Performance List
      if (filteredPublished.isNotEmpty()) {
        item {
          CreatifiesCard {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
              Text(
                text = "Content Performance Ranking",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = DarkChocolate,
              )
              filteredPublished.sortedByDescending { it.reach }.forEach { item ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, color = DarkChocolate)
                    Text("${item.format} • ${item.publishDate}", style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
                  }
                  Column(horizontalAlignment = Alignment.End) {
                    Text("${StrategyPlaybookEngine.formatCompact(item.reach)} reach", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Burgundy)
                    Text("${StrategyPlaybookEngine.formatCompact(item.totalEngagement)} eng.", style = MaterialTheme.typography.labelSmall, color = DarkChocolateMuted)
                  }
                }
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(14.dp)) }
    }
  }
}

@Composable
private fun EngagementBarChart(
  metrics: List<Pair<String, Float>>,
  modifier: Modifier = Modifier,
) {
  Column(modifier = modifier) {
    val maxVal = (metrics.maxOfOrNull { it.second } ?: 1f).coerceAtLeast(1f)
    Canvas(modifier = Modifier.fillMaxWidth().weight(1f)) {
      val barWidth = size.width / (metrics.size * 2f)
      metrics.forEachIndexed { idx, (_, value) ->
        val left = (idx * 2f + 0.5f) * barWidth
        val barHeight = (value / maxVal) * (size.height * 0.88f)
        val top = size.height - barHeight
        val color = if (idx % 2 == 0) Burgundy else DarkChocolate
        drawRoundRect(
          color = color,
          topLeft = Offset(left, top),
          size = Size(barWidth, barHeight.coerceAtLeast(6f)),
          cornerRadius = CornerRadius(14f, 14f),
        )
      }
    }
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
      metrics.forEach { (label, valFloat) ->
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(StrategyPlaybookEngine.formatCompact(valFloat.toLong()), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = DarkChocolate)
          Text(label, style = MaterialTheme.typography.labelSmall, color = DarkChocolateMuted)
        }
      }
    }
  }
}
