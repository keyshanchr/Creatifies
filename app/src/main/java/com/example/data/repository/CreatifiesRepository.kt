package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.AudienceSegment
import com.example.data.model.Campaign
import com.example.data.model.CampaignStatus
import com.example.data.model.CampaignTask
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.KolCollaborator
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class CreatifiesRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  private fun <T> observeUserCollection(
    userId: String,
    collectionName: String,
    clazz: Class<T>,
  ): Flow<List<T>> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user changed; refusing cross-user read." }
    val path = "users/$uid/$collectionName"
    emitAll(
      db.collection("users")
        .document(uid)
        .collection(collectionName)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    check(uid == userId) { "Signed-in user changed; refusing cross-user profile read." }
    val path = "users/$uid"
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { snapshot ->
          if (snapshot.exists()) {
            snapshot.toObject(
              UserProfile::class.java,
              DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
            )
          } else {
            null
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeCampaigns(userId: String): Flow<List<Campaign>> =
    observeUserCollection(userId, "campaigns", Campaign::class.java)

  fun observeAudienceSegments(userId: String): Flow<List<AudienceSegment>> =
    observeUserCollection(userId, "audienceSegments", AudienceSegment::class.java)

  fun observeKols(userId: String): Flow<List<KolCollaborator>> =
    observeUserCollection(userId, "kols", KolCollaborator::class.java)

  fun observeContents(userId: String): Flow<List<ContentItem>> =
    observeUserCollection(userId, "contents", ContentItem::class.java)

  fun observeTasks(userId: String): Flow<List<CampaignTask>> =
    observeUserCollection(userId, "tasks", CampaignTask::class.java)

  suspend fun ensureUserProfile(
    userId: String,
    resolvedName: String,
    email: String?,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch." }
      val docRef = db.collection("users").document(uid)
      val existing = docRef.get().await()
      if (!existing.exists()) {
        val safeName = resolvedName.trim().ifBlank { "Creator" }.take(80)
        val payload =
          mapOf<String, Any?>(
            "userId" to uid,
            "displayName" to safeName,
            "email" to email?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
            "roleTitle" to "Campaign Manager",
            "remindersEnabled" to true,
            "reminderHoursBefore" to 24L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateUserProfile(
    userId: String,
    displayName: String,
    roleTitle: String?,
    remindersEnabled: Boolean,
    reminderHoursBefore: Long,
  ): Result<Unit> {
    val path = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user mismatch." }
      val cleanName = displayName.trim().take(80)
      require(cleanName.isNotEmpty()) { "Display name is required." }
      val hours = reminderHoursBefore.coerceIn(1L, 72L)
      val payload =
        mapOf<String, Any?>(
          "displayName" to cleanName,
          "roleTitle" to roleTitle?.trim()?.take(80).orEmpty(),
          "remindersEnabled" to remindersEnabled,
          "reminderHoursBefore" to hours,
          "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
      db.collection("users").document(uid).update(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun saveCampaign(campaign: Campaign): Result<String> {
    val isNew = campaign.id.isBlank()
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/unauthenticated/campaigns")
      return Result.failure(e)
    }
    val colRef = db.collection("users").document(uid).collection("campaigns")
    val docRef = if (isNew) colRef.document() else colRef.document(campaign.id)
    return try {
      val cleanName = campaign.name.trim().take(120)
      val cleanObjectives = campaign.objectives.trim().take(300)
      require(cleanName.isNotEmpty()) { "Campaign name is required." }
      require(cleanObjectives.isNotEmpty()) { "Campaign objective is required." }
      val cleanPlatforms = campaign.platforms.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
      require(cleanPlatforms.isNotEmpty()) { "Select at least one platform." }
      val cleanStart = campaign.startDate.trim().take(20).ifEmpty { LocalDate.now().toString() }
      val cleanEnd = campaign.endDate.trim().take(20).ifEmpty { LocalDate.now().plusDays(14).toString() }

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "userId" to uid,
            "name" to cleanName,
            "description" to campaign.description?.trim()?.take(600)?.takeIf { it.isNotEmpty() },
            "objectives" to cleanObjectives,
            "platforms" to cleanPlatforms,
            "startDate" to cleanStart,
            "endDate" to cleanEnd,
            "budget" to campaign.budget?.trim()?.take(60)?.takeIf { it.isNotEmpty() },
            "kpiReachTarget" to campaign.kpiReachTarget.coerceAtLeast(0L),
            "kpiEngagementTarget" to campaign.kpiEngagementTarget.coerceAtLeast(0L),
            "kpiGrowthTarget" to campaign.kpiGrowthTarget.coerceAtLeast(0L),
            "status" to CampaignStatus.fromRaw(campaign.status).name,
            "needsKol" to campaign.needsKol,
            "audienceSegmentId" to campaign.audienceSegmentId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
            "audienceSummary" to campaign.audienceSummary?.trim()?.take(400)?.takeIf { it.isNotEmpty() },
            "assignedKolIds" to campaign.assignedKolIds.take(50),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
      } else {
        val payload =
          mapOf<String, Any?>(
            "name" to cleanName,
            "description" to (campaign.description?.trim()?.take(600) ?: ""),
            "objectives" to cleanObjectives,
            "platforms" to cleanPlatforms,
            "startDate" to cleanStart,
            "endDate" to cleanEnd,
            "budget" to (campaign.budget?.trim()?.take(60) ?: ""),
            "kpiReachTarget" to campaign.kpiReachTarget.coerceAtLeast(0L),
            "kpiEngagementTarget" to campaign.kpiEngagementTarget.coerceAtLeast(0L),
            "kpiGrowthTarget" to campaign.kpiGrowthTarget.coerceAtLeast(0L),
            "status" to CampaignStatus.fromRaw(campaign.status).name,
            "needsKol" to campaign.needsKol,
            "audienceSegmentId" to (campaign.audienceSegmentId?.trim()?.take(128) ?: ""),
            "audienceSummary" to (campaign.audienceSummary?.trim()?.take(400) ?: ""),
            "assignedKolIds" to campaign.assignedKolIds.take(50),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.update(payload).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteCampaign(campaignId: String): Result<Unit> {
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val docRef = db.collection("users").document(uid).collection("campaigns").document(campaignId)
    return try {
      require(campaignId.isNotBlank())
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun saveAudienceSegment(segment: AudienceSegment): Result<String> {
    val isNew = segment.id.isBlank()
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val colRef = db.collection("users").document(uid).collection("audienceSegments")
    val docRef = if (isNew) colRef.document() else colRef.document(segment.id)
    return try {
      val cleanName = segment.name.trim().take(120)
      val cleanAge = segment.ageRange.trim().take(40)
      val cleanLocation = segment.location.trim().take(100)
      val cleanInterests = segment.interests.trim().take(300)
      val cleanBehavior = segment.socialBehavior.trim().take(300)
      val cleanSummary = segment.personaSummary.trim().take(500)
      require(cleanName.isNotEmpty() && cleanAge.isNotEmpty() && cleanLocation.isNotEmpty()) {
        "Segment name, age range, and location are required."
      }
      require(cleanInterests.isNotEmpty() && cleanBehavior.isNotEmpty() && cleanSummary.isNotEmpty()) {
        "Interests, social behavior, and persona summary are required."
      }

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "userId" to uid,
            "name" to cleanName,
            "ageRange" to cleanAge,
            "gender" to segment.gender?.trim()?.take(40)?.takeIf { it.isNotEmpty() },
            "location" to cleanLocation,
            "interests" to cleanInterests,
            "socialBehavior" to cleanBehavior,
            "characteristics" to segment.characteristics?.trim()?.take(300)?.takeIf { it.isNotEmpty() },
            "personaSummary" to cleanSummary,
            "linkedCampaignId" to segment.linkedCampaignId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
      } else {
        val payload =
          mapOf<String, Any?>(
            "name" to cleanName,
            "ageRange" to cleanAge,
            "gender" to (segment.gender?.trim()?.take(40) ?: ""),
            "location" to cleanLocation,
            "interests" to cleanInterests,
            "socialBehavior" to cleanBehavior,
            "characteristics" to (segment.characteristics?.trim()?.take(300) ?: ""),
            "personaSummary" to cleanSummary,
            "linkedCampaignId" to (segment.linkedCampaignId?.trim()?.take(128) ?: ""),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.update(payload).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteAudienceSegment(segmentId: String): Result<Unit> {
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val docRef = db.collection("users").document(uid).collection("audienceSegments").document(segmentId)
    return try {
      require(segmentId.isNotBlank())
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun saveKol(kol: KolCollaborator): Result<String> {
    val isNew = kol.id.isBlank()
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val colRef = db.collection("users").document(uid).collection("kols")
    val docRef = if (isNew) colRef.document() else colRef.document(kol.id)
    return try {
      val cleanName = kol.name.trim().take(100)
      val cleanHandle = kol.handle.trim().take(60).let { if (it.startsWith("@")) it else "@$it" }
      val cleanPlatform = kol.platform.trim().take(40)
      val cleanCategory = kol.category.trim().take(60)
      require(cleanName.isNotEmpty() && cleanHandle.length > 1) { "KOL name and handle are required." }
      require(cleanPlatform.isNotEmpty() && cleanCategory.isNotEmpty()) { "Platform and niche category are required." }
      val engRate = kol.engagementRate.coerceIn(0.0, 100.0)
      val status = kol.collaborationStatus.takeIf { it in listOf("PENDING", "IN_PROGRESS", "COMPLETED") } ?: "PENDING"
      val source = kol.sourceLabel.takeIf { it in listOf("MANUAL", "CATALOG_CONFIRMED") } ?: "MANUAL"

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "userId" to uid,
            "name" to cleanName,
            "handle" to cleanHandle,
            "platform" to cleanPlatform,
            "category" to cleanCategory,
            "followersCount" to kol.followersCount.coerceAtLeast(0L),
            "engagementRate" to engRate,
            "collaborationStatus" to status,
            "assignedCampaignIds" to kol.assignedCampaignIds.take(30),
            "collaborationHistory" to kol.collaborationHistory?.trim()?.take(400)?.takeIf { it.isNotEmpty() },
            "notes" to kol.notes?.trim()?.take(400)?.takeIf { it.isNotEmpty() },
            "sourceLabel" to source,
            "estimatedReach" to kol.estimatedReach.coerceAtLeast(0L),
            "estimatedEngagement" to kol.estimatedEngagement.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
      } else {
        val payload =
          mapOf<String, Any?>(
            "name" to cleanName,
            "handle" to cleanHandle,
            "platform" to cleanPlatform,
            "category" to cleanCategory,
            "followersCount" to kol.followersCount.coerceAtLeast(0L),
            "engagementRate" to engRate,
            "collaborationStatus" to status,
            "assignedCampaignIds" to kol.assignedCampaignIds.take(30),
            "collaborationHistory" to (kol.collaborationHistory?.trim()?.take(400) ?: ""),
            "notes" to (kol.notes?.trim()?.take(400) ?: ""),
            "sourceLabel" to source,
            "estimatedReach" to kol.estimatedReach.coerceAtLeast(0L),
            "estimatedEngagement" to kol.estimatedEngagement.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.update(payload).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteKol(kolId: String): Result<Unit> {
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val docRef = db.collection("users").document(uid).collection("kols").document(kolId)
    return try {
      require(kolId.isNotBlank())
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun saveContentItem(content: ContentItem): Result<String> {
    val isNew = content.id.isBlank()
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val colRef = db.collection("users").document(uid).collection("contents")
    val docRef = if (isNew) colRef.document() else colRef.document(content.id)
    return try {
      val cleanTitle = content.title.trim().take(140)
      val cleanPlatform = content.platform.trim().take(40)
      val cleanFormat = content.format.trim().take(40)
      val cleanDate = content.publishDate.trim().take(20).ifEmpty { LocalDate.now().toString() }
      val cleanTime = content.publishTime.trim().take(10).ifEmpty { "10:00" }
      require(cleanTitle.isNotEmpty() && cleanPlatform.isNotEmpty() && cleanFormat.isNotEmpty()) {
        "Content title, platform, and format are required."
      }
      val cleanStatus = ContentStatus.fromRaw(content.status).name

      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "userId" to uid,
            "campaignId" to content.campaignId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
            "campaignTitle" to content.campaignTitle?.trim()?.take(120)?.takeIf { it.isNotEmpty() },
            "title" to cleanTitle,
            "description" to content.description?.trim()?.take(600)?.takeIf { it.isNotEmpty() },
            "platform" to cleanPlatform,
            "format" to cleanFormat,
            "publishDate" to cleanDate,
            "publishTime" to cleanTime,
            "deadlineDate" to content.deadlineDate?.trim()?.take(20)?.takeIf { it.isNotEmpty() },
            "status" to cleanStatus,
            "assignedKolId" to content.assignedKolId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
            "reach" to content.reach.coerceAtLeast(0L),
            "impressions" to content.impressions.coerceAtLeast(0L),
            "likes" to content.likes.coerceAtLeast(0L),
            "comments" to content.comments.coerceAtLeast(0L),
            "shares" to content.shares.coerceAtLeast(0L),
            "saves" to content.saves.coerceAtLeast(0L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
      } else {
        val payload =
          mapOf<String, Any?>(
            "campaignId" to (content.campaignId?.trim()?.take(128) ?: ""),
            "campaignTitle" to (content.campaignTitle?.trim()?.take(120) ?: ""),
            "title" to cleanTitle,
            "description" to (content.description?.trim()?.take(600) ?: ""),
            "platform" to cleanPlatform,
            "format" to cleanFormat,
            "publishDate" to cleanDate,
            "publishTime" to cleanTime,
            "deadlineDate" to (content.deadlineDate?.trim()?.take(20) ?: ""),
            "status" to cleanStatus,
            "assignedKolId" to (content.assignedKolId?.trim()?.take(128) ?: ""),
            "reach" to content.reach.coerceAtLeast(0L),
            "impressions" to content.impressions.coerceAtLeast(0L),
            "likes" to content.likes.coerceAtLeast(0L),
            "comments" to content.comments.coerceAtLeast(0L),
            "shares" to content.shares.coerceAtLeast(0L),
            "saves" to content.saves.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.update(payload).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteContentItem(contentId: String): Result<Unit> {
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val docRef = db.collection("users").document(uid).collection("contents").document(contentId)
    return try {
      require(contentId.isNotBlank())
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun saveTask(task: CampaignTask): Result<String> {
    val isNew = task.id.isBlank()
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val colRef = db.collection("users").document(uid).collection("tasks")
    val docRef = if (isNew) colRef.document() else colRef.document(task.id)
    return try {
      val cleanTitle = task.title.trim().take(160)
      require(cleanTitle.isNotEmpty()) { "Task title is required." }
      if (isNew) {
        val payload =
          mapOf<String, Any?>(
            "userId" to uid,
            "title" to cleanTitle,
            "completed" to task.completed,
            "campaignId" to task.campaignId?.trim()?.take(128)?.takeIf { it.isNotEmpty() },
            "dueDate" to task.dueDate?.trim()?.take(20)?.takeIf { it.isNotEmpty() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.set(payload).await()
      } else {
        val payload =
          mapOf<String, Any?>(
            "title" to cleanTitle,
            "completed" to task.completed,
            "campaignId" to (task.campaignId?.trim()?.take(128) ?: ""),
            "dueDate" to (task.dueDate?.trim()?.take(20) ?: ""),
            "updatedAt" to FieldValue.serverTimestamp(),
          ).filterValues { it != null } as Map<String, Any>
        docRef.update(payload).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun toggleTask(taskId: String, completed: Boolean): Result<Unit> {
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
    return try {
      require(taskId.isNotBlank())
      docRef.update(
        mapOf(
          "completed" to completed,
          "updatedAt" to FieldValue.serverTimestamp(),
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun deleteTask(taskId: String): Result<Unit> {
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    val docRef = db.collection("users").document(uid).collection("tasks").document(taskId)
    return try {
      require(taskId.isNotBlank())
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docRef.path)
      Result.failure(e)
    }
  }

  /**
   * Optional user-triggered sample campaign seeding for prototype exploration.
   * Note: Does NOT populate KOL collaborators automatically so users remain in full control of KOL selection.
   */
  suspend fun seedSampleCampaignWorkspace(): Result<Unit> {
    val uid = try {
      requireUserId()
    } catch (e: Exception) {
      return Result.failure(e)
    }
    return try {
      val today = LocalDate.now()
      val fmt = DateTimeFormatter.ISO_LOCAL_DATE

      val segResult = saveAudienceSegment(
        AudienceSegment(
          userId = uid,
          name = "Urban Creative Professionals (Sample)",
          ageRange = "22-34",
          gender = "All Genders",
          location = "Jakarta, Bandung & Surabaya",
          interests = "Specialty Coffee, Minimalist Design, Productivity",
          socialBehavior = "Engages with short-form Reels and carousels during morning commute & evening wind-down",
          characteristics = "Values authenticity, behind-the-scenes storytelling, and practical tips",
          personaSummary = "Sample Persona: Young creative professionals aged 22-34 in metro hubs who discover lifestyle brands via Instagram Reels and TikTok tutorials.",
        )
      )
      val segId = segResult.getOrNull()

      val campResult = saveCampaign(
        Campaign(
          userId = uid,
          name = "Spring Brand Story Launch (Sample)",
          description = "Sample campaign demonstrating end-to-end planning, content scheduling, and KPI evaluation.",
          objectives = "Increase brand awareness & product consideration among urban creatives",
          platforms = listOf("Instagram", "TikTok"),
          startDate = today.minusDays(5).format(fmt),
          endDate = today.plusDays(25).format(fmt),
          budget = "$2,400",
          kpiReachTarget = 25_000L,
          kpiEngagementTarget = 10_000L,
          kpiGrowthTarget = 15L,
          status = CampaignStatus.ACTIVE.name,
          needsKol = true,
          audienceSegmentId = segId,
          audienceSummary = "Urban Creative Professionals (22-34)",
          assignedKolIds = emptyList(),
        )
      )
      val campId = campResult.getOrNull()

      saveContentItem(
        ContentItem(
          userId = uid,
          campaignId = campId,
          campaignTitle = "Spring Brand Story Launch (Sample)",
          title = "New Campaign Launch",
          description = "Morning workspace carousel introducing the seasonal collection.",
          platform = "Instagram",
          format = "Instagram Post",
          publishDate = today.format(fmt),
          publishTime = "10:00",
          deadlineDate = today.format(fmt),
          status = ContentStatus.SCHEDULED.name,
        )
      )
      saveContentItem(
        ContentItem(
          userId = uid,
          campaignId = campId,
          campaignTitle = "Spring Brand Story Launch (Sample)",
          title = "Product Introduction",
          description = "30-second vertical reel highlighting key product benefits.",
          platform = "Instagram",
          format = "Instagram Reels",
          publishDate = today.plusDays(2).format(fmt),
          publishTime = "18:00",
          deadlineDate = today.plusDays(1).format(fmt),
          status = ContentStatus.SCHEDULED.name,
        )
      )
      saveContentItem(
        ContentItem(
          userId = uid,
          campaignId = campId,
          campaignTitle = "Spring Brand Story Launch (Sample)",
          title = "Campaign Teaser",
          description = "Interactive story poll teasing upcoming launch drops.",
          platform = "Instagram",
          format = "Instagram Story",
          publishDate = today.plusDays(4).format(fmt),
          publishTime = "12:30",
          deadlineDate = today.plusDays(3).format(fmt),
          status = ContentStatus.DRAFT.name,
        )
      )
      saveContentItem(
        ContentItem(
          userId = uid,
          campaignId = campId,
          campaignTitle = "Spring Brand Story Launch (Sample)",
          title = "Behind The Scene",
          description = "Studio preparation clip with founder voiceover.",
          platform = "TikTok",
          format = "TikTok Video",
          publishDate = today.minusDays(2).format(fmt),
          publishTime = "19:00",
          deadlineDate = today.minusDays(3).format(fmt),
          status = ContentStatus.PUBLISHED.name,
          reach = 12_500L,
          impressions = 18_400L,
          likes = 5_400L,
          comments = 620L,
          shares = 890L,
          saves = 1_290L,
        )
      )

      saveTask(
        CampaignTask(
          userId = uid,
          title = "Review KOL proposal & shortlist creators",
          completed = false,
          campaignId = campId,
          dueDate = today.plusDays(1).format(fmt),
        )
      )
      saveTask(
        CampaignTask(
          userId = uid,
          title = "Prepare Instagram launch carousel",
          completed = false,
          campaignId = campId,
          dueDate = today.format(fmt),
        )
      )
      saveTask(
        CampaignTask(
          userId = uid,
          title = "Check campaign progress & KPI targets",
          completed = true,
          campaignId = campId,
          dueDate = today.format(fmt),
        )
      )

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}
