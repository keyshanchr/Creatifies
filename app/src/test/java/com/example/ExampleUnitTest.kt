package com.example

import com.example.data.model.Campaign
import com.example.data.model.CampaignStatus
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.repository.StrategyPlaybookEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class ExampleUnitTest {
  @Test
  fun greetingAdjustsByLocalTimeRanges() {
    assertEquals("Good Morning", StrategyPlaybookEngine.greetingForTime(LocalTime.of(5, 0)))
    assertEquals("Good Morning", StrategyPlaybookEngine.greetingForTime(LocalTime.of(11, 59)))
    assertEquals("Good Afternoon", StrategyPlaybookEngine.greetingForTime(LocalTime.of(12, 0)))
    assertEquals("Good Afternoon", StrategyPlaybookEngine.greetingForTime(LocalTime.of(17, 59)))
    assertEquals("Good Evening", StrategyPlaybookEngine.greetingForTime(LocalTime.of(18, 0)))
    assertEquals("Good Evening", StrategyPlaybookEngine.greetingForTime(LocalTime.of(4, 59)))
  }

  @Test
  fun firstNameExtractsFromProfileOrEmailFallback() {
    assertEquals("Nadia", StrategyPlaybookEngine.extractFirstName("Nadia Putri", "nadia@example.com"))
    assertEquals("Bluenuarys", StrategyPlaybookEngine.extractFirstName(null, "bluenuarys@gmail.com"))
    assertEquals("Riko", StrategyPlaybookEngine.extractFirstName("", "riko.pratama@agency.io"))
  }

  @Test
  fun campaignEvaluationComparesActualsWithKpiTargets() {
    val campaign =
      Campaign(
        id = "c1",
        name = "Launch",
        objectives = "Awareness",
        platforms = listOf("Instagram"),
        kpiReachTarget = 10_000L,
        kpiEngagementTarget = 2_000L,
        status = CampaignStatus.ACTIVE.name,
      )
    val contents =
      listOf(
        ContentItem(
          id = "cnt1",
          campaignId = "c1",
          title = "Hero Reel",
          format = "Instagram Reels",
          status = ContentStatus.PUBLISHED.name,
          reach = 12_500L,
          likes = 1_800L,
          comments = 250L,
          shares = 150L,
          saves = 300L,
        )
      )
    val report = StrategyPlaybookEngine.evaluateCampaign(campaign, contents, emptyList())
    assertEquals(12_500L, report.totalReach)
    assertEquals(2_500L, report.totalEngagement)
    assertEquals(2, report.achievedTargets.size)
    assertTrue(report.unachievedTargets.isEmpty())
  }
}
