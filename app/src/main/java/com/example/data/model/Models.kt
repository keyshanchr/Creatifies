package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class CampaignStatus(val label: String) {
  PLANNING("Planning"),
  ACTIVE("Active"),
  COMPLETED("Completed"),
  PAUSED("Paused");

  companion object {
    fun fromRaw(raw: String?): CampaignStatus =
      entries.firstOrNull { it.name == raw } ?: PLANNING
  }
}

enum class KolCollaborationStatus(val label: String) {
  PENDING("Pending"),
  IN_PROGRESS("In Progress"),
  COMPLETED("Completed");

  companion object {
    fun fromRaw(raw: String?): KolCollaborationStatus =
      entries.firstOrNull { it.name == raw } ?: PENDING
  }
}

enum class KolSourceLabel(val label: String) {
  MANUAL("Manual Entry"),
  CATALOG_CONFIRMED("Confirmed from Directory");

  companion object {
    fun fromRaw(raw: String?): KolSourceLabel =
      entries.firstOrNull { it.name == raw } ?: MANUAL
  }
}

enum class ContentStatus(val label: String) {
  DRAFT("Draft"),
  SCHEDULED("Scheduled"),
  PUBLISHED("Published"),
  NEEDS_REVISION("Needs Revision");

  companion object {
    fun fromRaw(raw: String?): ContentStatus =
      entries.firstOrNull { it.name == raw } ?: DRAFT
  }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "",
  val email: String? = null,
  val roleTitle: String? = null,
  val remindersEnabled: Boolean = true,
  val reminderHoursBefore: Long = 24L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Campaign(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val description: String? = null,
  val objectives: String = "",
  val platforms: List<String> = emptyList(),
  val startDate: String = "",
  val endDate: String = "",
  val budget: String? = null,
  val kpiReachTarget: Long = 0L,
  val kpiEngagementTarget: Long = 0L,
  val kpiGrowthTarget: Long = 0L,
  val status: String = CampaignStatus.PLANNING.name,
  val needsKol: Boolean = false,
  val audienceSegmentId: String? = null,
  val audienceSummary: String? = null,
  val assignedKolIds: List<String> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AudienceSegment(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val ageRange: String = "",
  val gender: String? = null,
  val location: String = "",
  val interests: String = "",
  val socialBehavior: String = "",
  val characteristics: String? = null,
  val personaSummary: String = "",
  val linkedCampaignId: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class KolCollaborator(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val handle: String = "",
  val platform: String = "",
  val category: String = "",
  val followersCount: Long = 0L,
  val engagementRate: Double = 0.0,
  val collaborationStatus: String = KolCollaborationStatus.PENDING.name,
  val assignedCampaignIds: List<String> = emptyList(),
  val collaborationHistory: String? = null,
  val notes: String? = null,
  val sourceLabel: String = KolSourceLabel.MANUAL.name,
  val estimatedReach: Long = 0L,
  val estimatedEngagement: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ContentItem(
  @DocumentId val id: String = "",
  val userId: String = "",
  val campaignId: String? = null,
  val campaignTitle: String? = null,
  val title: String = "",
  val description: String? = null,
  val platform: String = "",
  val format: String = "",
  val publishDate: String = "",
  val publishTime: String = "10:00",
  val deadlineDate: String? = null,
  val status: String = ContentStatus.DRAFT.name,
  val assignedKolId: String? = null,
  val reach: Long = 0L,
  val impressions: Long = 0L,
  val likes: Long = 0L,
  val comments: Long = 0L,
  val shares: Long = 0L,
  val saves: Long = 0L,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val totalEngagement: Long
    get() = likes + comments + shares + saves
}

@Keep
@IgnoreExtraProperties
data class CampaignTask(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val completed: Boolean = false,
  val campaignId: String? = null,
  val dueDate: String? = null,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CatalogKolCandidate(
  val catalogId: String,
  val name: String,
  val handle: String,
  val platform: String,
  val category: String,
  val followersCount: Long,
  val engagementRate: Double,
  val bioSummary: String,
  val audienceFit: String,
  val estimatedReach: Long,
  val estimatedEngagement: Long,
)

object SampleKolDirectory {
  val candidates: List<CatalogKolCandidate> = listOf(
    CatalogKolCandidate(
      catalogId = "cat_1",
      name = "Maya Lestari",
      handle = "@mayalestari",
      platform = "Instagram",
      category = "Beauty & Skincare",
      followersCount = 245_000L,
      engagementRate = 5.4,
      bioSummary = "Skincare educator focusing on minimalist routines and honest ingredient breakdowns.",
      audienceFit = "Gen Z & Millennial urban women (18-34)",
      estimatedReach = 48_000L,
      estimatedEngagement = 3_900L,
    ),
    CatalogKolCandidate(
      catalogId = "cat_2",
      name = "Daniel Hartono",
      handle = "@danielhartono",
      platform = "TikTok",
      category = "Tech & Productivity",
      followersCount = 310_000L,
      engagementRate = 6.1,
      bioSummary = "Short-form gadget reviews, workspace setups, and creator workflow tips.",
      audienceFit = "Young professionals & students (20-35)",
      estimatedReach = 62_000L,
      estimatedEngagement = 4_800L,
    ),
    CatalogKolCandidate(
      catalogId = "cat_3",
      name = "Alya Pratiwi",
      handle = "@alyapratiwi",
      platform = "Instagram",
      category = "Lifestyle & Cafe",
      followersCount = 148_000L,
      engagementRate = 4.9,
      bioSummary = "Aesthetic visual storyteller covering slow mornings, coffee culture, and boutique brands.",
      audienceFit = "Creative urbanites & lifestyle enthusiasts (22-36)",
      estimatedReach = 29_500L,
      estimatedEngagement = 2_300L,
    ),
    CatalogKolCandidate(
      catalogId = "cat_4",
      name = "Farhan Malik",
      handle = "@farhanmalik",
      platform = "YouTube",
      category = "Fitness & Wellness",
      followersCount = 195_000L,
      engagementRate = 4.3,
      bioSummary = "Practical nutrition, home workouts, and sustainable wellness habits.",
      audienceFit = "Active adults & wellness seekers (24-40)",
      estimatedReach = 35_000L,
      estimatedEngagement = 2_750L,
    ),
    CatalogKolCandidate(
      catalogId = "cat_5",
      name = "Chloe Tanoto",
      handle = "@chloetanoto",
      platform = "TikTok",
      category = "Fashion & Retail",
      followersCount = 420_000L,
      engagementRate = 5.8,
      bioSummary = "Capsule wardrobe styling, lookbooks, and seasonal brand launches.",
      audienceFit = "Style-conscious shoppers (18-32)",
      estimatedReach = 74_000L,
      estimatedEngagement = 5_900L,
    ),
    CatalogKolCandidate(
      catalogId = "cat_6",
      name = "Riko Pratama",
      handle = "@rikopratama",
      platform = "Instagram",
      category = "Food & Culinary",
      followersCount = 162_000L,
      engagementRate = 5.1,
      bioSummary = "Artisanal food reviews, recipe reels, and brand launch tastings.",
      audienceFit = "Foodies & weekend explorers (21-38)",
      estimatedReach = 31_000L,
      estimatedEngagement = 2_450L,
    ),
  )
}
