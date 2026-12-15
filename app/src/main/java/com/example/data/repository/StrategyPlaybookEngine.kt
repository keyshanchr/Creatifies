package com.example.data.repository

import com.example.data.model.AudienceSegment
import com.example.data.model.Campaign
import com.example.data.model.CatalogKolCandidate
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.KolCollaborator
import com.example.data.model.SampleKolDirectory
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

data class CampaignEvaluationReport(
  val campaign: Campaign,
  val totalReach: Long,
  val totalImpressions: Long,
  val totalEngagement: Long,
  val engagementRate: Double,
  val reachTargetProgress: Float,
  val engagementTargetProgress: Float,
  val achievedTargets: List<String>,
  val unachievedTargets: List<String>,
  val strengths: List<String>,
  val weaknesses: List<String>,
  val recommendations: List<String>,
  val topContentTitle: String?,
  val kolCount: Int,
)

/**
 * Deterministic, rule-based campaign strategy, persona builder, KOL matcher, and KPI evaluation engine.
 * Runs completely locally with zero external LLM or Gemini API calls.
 */
object StrategyPlaybookEngine {

  fun greetingForTime(now: LocalTime = LocalTime.now()): String {
    val hour = now.hour
    return when {
      hour in 5..11 -> "Good Morning"
      hour in 12..17 -> "Good Afternoon"
      else -> "Good Evening"
    }
  }

  fun extractFirstName(displayName: String?, email: String?): String {
    val cleanDisplay = displayName?.trim()?.takeIf { it.isNotEmpty() }
    if (cleanDisplay != null) {
      return cleanDisplay.split(Regex("\\s+")).firstOrNull()?.takeIf { it.isNotEmpty() } ?: "Creator"
    }
    val localPart = email?.trim()?.substringBefore("@")?.takeIf { it.isNotEmpty() }
    if (localPart != null) {
      val token = localPart.split(".", "_", "-", "+").firstOrNull { it.isNotBlank() } ?: localPart
      return token.replaceFirstChar {
        if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
      }
    }
    return "Creator"
  }

  fun buildPersonaSummary(
    name: String,
    ageRange: String,
    gender: String?,
    location: String,
    interests: String,
    socialBehavior: String,
  ): String {
    val genderSegment = gender?.trim()?.takeIf { it.isNotEmpty() } ?: "All audiences"
    return "$name ($ageRange, $genderSegment) based in $location. Interested in $interests. " +
      "Social behavior: $socialBehavior."
  }

  fun matchCatalogKols(
    campaign: Campaign?,
    segments: List<AudienceSegment>,
  ): List<CatalogKolCandidate> {
    if (campaign == null) return SampleKolDirectory.candidates
    val targetPlatforms = campaign.platforms.map { it.lowercase() }
    val segmentText = segments.firstOrNull { it.id == campaign.audienceSegmentId }
      ?.let { "${it.interests} ${it.personaSummary} ${it.name}" }
      ?: campaign.audienceSummary.orEmpty()
    val contextKeywords = "${campaign.name} ${campaign.objectives} $segmentText".lowercase()

    return SampleKolDirectory.candidates.sortedByDescending { candidate ->
      var score = candidate.engagementRate * 10.0
      if (targetPlatforms.any { candidate.platform.lowercase().contains(it) }) score += 30.0
      val catWords = candidate.category.lowercase().split("&", " ", ",").filter { it.length > 3 }
      score += catWords.count { contextKeywords.contains(it) } * 20.0
      score
    }
  }

  fun evaluateCampaign(
    campaign: Campaign,
    contents: List<ContentItem>,
    kols: List<KolCollaborator>,
  ): CampaignEvaluationReport {
    val campaignContents = contents.filter { it.campaignId == campaign.id }
    val published = campaignContents.filter { it.status == ContentStatus.PUBLISHED.name }
    val totalReach = published.sumOf { it.reach }
    val totalImpressions = published.sumOf { it.impressions }
    val totalEngagement = published.sumOf { it.totalEngagement }
    val engagementRate =
      if (totalReach > 0L) (totalEngagement.toDouble() / totalReach.toDouble()) * 100.0 else 0.0

    val reachProgress =
      if (campaign.kpiReachTarget > 0L) (totalReach.toFloat() / campaign.kpiReachTarget.toFloat()).coerceIn(0f, 1.5f)
      else if (totalReach > 0L) 1f else 0f
    val engProgress =
      if (campaign.kpiEngagementTarget > 0L) (totalEngagement.toFloat() / campaign.kpiEngagementTarget.toFloat()).coerceIn(0f, 1.5f)
      else if (totalEngagement > 0L) 1f else 0f

    val achieved = mutableListOf<String>()
    val unachieved = mutableListOf<String>()

    if (campaign.kpiReachTarget > 0L) {
      if (totalReach >= campaign.kpiReachTarget) {
        achieved += "Reach target achieved (${formatCompact(totalReach)} / ${formatCompact(campaign.kpiReachTarget)})"
      } else {
        unachieved += "Reach below target (${formatCompact(totalReach)} / ${formatCompact(campaign.kpiReachTarget)})"
      }
    }
    if (campaign.kpiEngagementTarget > 0L) {
      if (totalEngagement >= campaign.kpiEngagementTarget) {
        achieved += "Engagement target achieved (${formatCompact(totalEngagement)} / ${formatCompact(campaign.kpiEngagementTarget)})"
      } else {
        unachieved += "Engagement below target (${formatCompact(totalEngagement)} / ${formatCompact(campaign.kpiEngagementTarget)})"
      }
    }

    val assignedKols = kols.filter {
      it.id in campaign.assignedKolIds || campaign.id in it.assignedCampaignIds
    }

    val strengths = mutableListOf<String>()
    val weaknesses = mutableListOf<String>()
    val recommendations = mutableListOf<String>()

    if (engagementRate >= 4.0) {
      strengths += "Strong audience resonance with ${String.format(Locale.US, "%.1f", engagementRate)}% engagement rate."
    } else if (published.isNotEmpty()) {
      weaknesses += "Engagement rate (${String.format(Locale.US, "%.1f", engagementRate)}%) has room to grow."
    }

    if (published.isEmpty()) {
      weaknesses += "No published posts with recorded metrics yet."
      recommendations += "Mark scheduled posts as Published and record actual reach, likes, comments, shares, and saves."
    }

    val topContent = published.maxByOrNull { it.totalEngagement }
    if (topContent != null) {
      strengths += "Top-performing asset: \"${topContent.title}\" (${topContent.format}) drove ${formatCompact(topContent.totalEngagement)} interactions."
    }

    if (campaign.needsKol && assignedKols.isEmpty()) {
      weaknesses += "Campaign marked for KOL collaboration, but no confirmed KOLs are assigned."
      recommendations += "Open KOL Management to select & confirm creators aligned with your target segment."
    } else if (assignedKols.isNotEmpty()) {
      strengths += "${assignedKols.size} confirmed KOL collaborator(s) actively linked to this campaign."
    }

    val revisions = campaignContents.count { it.status == ContentStatus.NEEDS_REVISION.name }
    if (revisions > 0) {
      weaknesses += "$revisions content item(s) currently flagged for revision."
      recommendations += "Prioritize revising flagged content in the Content Calendar before upcoming deadlines."
    }

    if (unachieved.isNotEmpty()) {
      recommendations += "Double down on high-retention short-form formats (${campaign.platforms.firstOrNull() ?: "Reels/TikTok"}) and add clear CTA prompts."
    }
    if (recommendations.isEmpty()) {
      recommendations += "Maintain consistent posting cadence and replicate top-performing content hooks for the next campaign cycle."
    }

    return CampaignEvaluationReport(
      campaign = campaign,
      totalReach = totalReach,
      totalImpressions = totalImpressions,
      totalEngagement = totalEngagement,
      engagementRate = engagementRate,
      reachTargetProgress = reachProgress,
      engagementTargetProgress = engProgress,
      achievedTargets = achieved,
      unachievedTargets = unachieved,
      strengths = strengths,
      weaknesses = weaknesses,
      recommendations = recommendations,
      topContentTitle = topContent?.title,
      kolCount = assignedKols.size,
    )
  }

  fun upcomingReminders(contents: List<ContentItem>): List<ContentItem> {
    val today = LocalDate.now()
    val tomorrow = today.plusDays(2)
    val fmt = DateTimeFormatter.ISO_LOCAL_DATE
    return contents.filter { item ->
      if (item.status == ContentStatus.PUBLISHED.name) return@filter false
      val pub = runCatching { LocalDate.parse(item.publishDate, fmt) }.getOrNull()
      val dl = item.deadlineDate?.takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it, fmt) }.getOrNull() }
      val pubSoon = pub != null && !pub.isBefore(today) && !pub.isAfter(tomorrow)
      val dlSoon = dl != null && !dl.isBefore(today) && !dl.isAfter(tomorrow)
      pubSoon || dlSoon || item.status == ContentStatus.NEEDS_REVISION.name
    }.sortedBy { it.publishDate }
  }

  fun formatCompact(value: Long): String =
    when {
      value >= 1_000_000L -> String.format(Locale.US, "%.1fM", value / 1_000_000.0)
      value >= 1_000L -> String.format(Locale.US, "%.1fK", value / 1_000.0)
      else -> value.toString()
    }
}
