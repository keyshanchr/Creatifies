package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AudienceSegment
import com.example.data.model.Campaign
import com.example.data.model.CampaignStatus
import com.example.data.model.CampaignTask
import com.example.data.model.CatalogKolCandidate
import com.example.data.model.ContentItem
import com.example.data.model.ContentStatus
import com.example.data.model.KolCollaborationStatus
import com.example.data.model.KolCollaborator
import com.example.data.model.KolSourceLabel
import com.example.data.model.UserProfile
import com.example.data.repository.CreatifiesRepository
import com.example.data.repository.StrategyPlaybookEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

class CreatifiesViewModel(
  private val repository: CreatifiesRepository,
  val currentUserId: String,
) : ViewModel() {

  private val _feedback = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val feedback: SharedFlow<String> = _feedback.asSharedFlow()

  private val _isBusy = MutableStateFlow(false)
  val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

  private val _selectedCampaignId = MutableStateFlow<String?>(null)
  val selectedCampaignId: StateFlow<String?> = _selectedCampaignId.asStateFlow()

  val userProfile: StateFlow<UiState<UserProfile?>> =
    repository.observeUserProfile(currentUserId)
      .toUiState("profile")

  val campaigns: StateFlow<UiState<List<Campaign>>> =
    repository.observeCampaigns(currentUserId)
      .toUiState("campaigns")

  val audienceSegments: StateFlow<UiState<List<AudienceSegment>>> =
    repository.observeAudienceSegments(currentUserId)
      .toUiState("audience segments")

  val kols: StateFlow<UiState<List<KolCollaborator>>> =
    repository.observeKols(currentUserId)
      .toUiState("KOL collaborators")

  val contents: StateFlow<UiState<List<ContentItem>>> =
    repository.observeContents(currentUserId)
      .toUiState("content items")

  val tasks: StateFlow<UiState<List<CampaignTask>>> =
    repository.observeTasks(currentUserId)
      .toUiState("tasks")

  init {
    viewModelScope.launch {
      val authUser = Firebase.auth.currentUser
      val resolvedName =
        StrategyPlaybookEngine.extractFirstName(
          displayName = authUser?.displayName,
          email = authUser?.email,
        )
      repository.ensureUserProfile(
        userId = currentUserId,
        resolvedName = resolvedName,
        email = authUser?.email,
      )
    }
  }

  private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
      }
      .stateIn(
        scope = viewModelScope,
        started = kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  fun selectCampaign(campaignId: String?) {
    _selectedCampaignId.value = campaignId
  }

  fun updateUserProfile(
    displayName: String,
    roleTitle: String?,
    remindersEnabled: Boolean,
    reminderHoursBefore: Long,
  ) {
    launchMutation("Profile updated") {
      repository.updateUserProfile(
        userId = currentUserId,
        displayName = displayName,
        roleTitle = roleTitle,
        remindersEnabled = remindersEnabled,
        reminderHoursBefore = reminderHoursBefore,
      )
    }
  }

  fun saveCampaign(campaign: Campaign, onSaved: (String) -> Unit = {}) {
    launchMutationWithId(
      successMessage = if (campaign.id.isBlank()) "Campaign created" else "Campaign updated",
      onSuccess = onSaved,
    ) {
      repository.saveCampaign(campaign.copy(userId = currentUserId))
    }
  }

  fun updateCampaignStatus(campaign: Campaign, status: CampaignStatus) {
    saveCampaign(campaign.copy(status = status.name))
  }

  fun deleteCampaign(campaignId: String) {
    launchMutation("Campaign deleted") {
      repository.deleteCampaign(campaignId)
    }
  }

  fun saveAudienceSegment(segment: AudienceSegment, linkToCampaign: Campaign? = null, onSaved: (String) -> Unit = {}) {
    viewModelScope.launch {
      _isBusy.value = true
      val res = repository.saveAudienceSegment(segment.copy(userId = currentUserId))
      res.fold(
        onSuccess = { segId ->
          if (linkToCampaign != null) {
            repository.saveCampaign(
              linkToCampaign.copy(
                userId = currentUserId,
                audienceSegmentId = segId,
                audienceSummary = "${segment.name} (${segment.ageRange})",
              )
            )
          }
          _feedback.tryEmit("Audience segment saved")
          onSaved(segId)
        },
        onFailure = { err ->
          _feedback.tryEmit(err.localizedMessage ?: "Could not save audience segment")
        },
      )
      _isBusy.value = false
    }
  }

  fun deleteAudienceSegment(segmentId: String) {
    launchMutation("Audience segment deleted") {
      repository.deleteAudienceSegment(segmentId)
    }
  }

  fun confirmCatalogKol(
    candidate: CatalogKolCandidate,
    campaignToAssign: Campaign? = null,
    onConfirmed: (String) -> Unit = {},
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      val assignedIds = if (campaignToAssign != null) listOf(campaignToAssign.id) else emptyList()
      val newKol =
        KolCollaborator(
          userId = currentUserId,
          name = candidate.name,
          handle = candidate.handle,
          platform = candidate.platform,
          category = candidate.category,
          followersCount = candidate.followersCount,
          engagementRate = candidate.engagementRate,
          collaborationStatus = KolCollaborationStatus.PENDING.name,
          assignedCampaignIds = assignedIds,
          collaborationHistory = "Selected from Discovery Directory",
          notes = candidate.bioSummary,
          sourceLabel = KolSourceLabel.CATALOG_CONFIRMED.name,
          estimatedReach = candidate.estimatedReach,
          estimatedEngagement = candidate.estimatedEngagement,
        )
      val res = repository.saveKol(newKol)
      res.fold(
        onSuccess = { kolId ->
          if (campaignToAssign != null) {
            val updatedIds = (campaignToAssign.assignedKolIds + kolId).distinct()
            repository.saveCampaign(
              campaignToAssign.copy(
                userId = currentUserId,
                needsKol = true,
                assignedKolIds = updatedIds,
              )
            )
          }
          _feedback.tryEmit("${candidate.name} confirmed as collaborator")
          onConfirmed(kolId)
        },
        onFailure = { err ->
          _feedback.tryEmit(err.localizedMessage ?: "Could not confirm KOL")
        },
      )
      _isBusy.value = false
    }
  }

  fun saveKol(kol: KolCollaborator, onSaved: (String) -> Unit = {}) {
    launchMutationWithId(
      successMessage = if (kol.id.isBlank()) "KOL collaborator added" else "KOL profile updated",
      onSuccess = onSaved,
    ) {
      repository.saveKol(kol.copy(userId = currentUserId))
    }
  }

  fun assignKolToCampaign(kol: KolCollaborator, campaign: Campaign) {
    viewModelScope.launch {
      _isBusy.value = true
      val updatedKolCampaigns = (kol.assignedCampaignIds + campaign.id).distinct()
      val updatedCampKols = (campaign.assignedKolIds + kol.id).distinct()
      val r1 = repository.saveKol(kol.copy(userId = currentUserId, assignedCampaignIds = updatedKolCampaigns))
      val r2 = repository.saveCampaign(campaign.copy(userId = currentUserId, needsKol = true, assignedKolIds = updatedCampKols))
      if (r1.isSuccess && r2.isSuccess) {
        _feedback.tryEmit("Assigned ${kol.name} to ${campaign.name}")
      } else {
        _feedback.tryEmit("Failed to update campaign assignment")
      }
      _isBusy.value = false
    }
  }

  fun deleteKol(kolId: String) {
    launchMutation("KOL removed") {
      repository.deleteKol(kolId)
    }
  }

  fun saveContentItem(content: ContentItem, onSaved: (String) -> Unit = {}) {
    launchMutationWithId(
      successMessage = if (content.id.isBlank()) "Content scheduled" else "Content updated",
      onSuccess = onSaved,
    ) {
      repository.saveContentItem(content.copy(userId = currentUserId))
    }
  }

  fun updateContentStatus(content: ContentItem, newStatus: ContentStatus) {
    saveContentItem(content.copy(status = newStatus.name))
  }

  fun deleteContentItem(contentId: String) {
    launchMutation("Content deleted") {
      repository.deleteContentItem(contentId)
    }
  }

  fun addTask(title: String, campaignId: String? = null, dueDate: String? = null) {
    if (title.isBlank()) return
    launchMutation("Task added") {
      repository.saveTask(
        CampaignTask(
          userId = currentUserId,
          title = title.trim(),
          completed = false,
          campaignId = campaignId,
          dueDate = dueDate,
        )
      )
    }
  }

  fun toggleTask(task: CampaignTask) {
    viewModelScope.launch {
      val res = repository.toggleTask(task.id, !task.completed)
      res.onFailure { err ->
        _feedback.tryEmit(err.localizedMessage ?: "Could not update task")
      }
    }
  }

  fun deleteTask(taskId: String) {
    launchMutation("Task deleted") {
      repository.deleteTask(taskId)
    }
  }

  fun seedSampleWorkspace() {
    launchMutation("Sample campaign loaded! Select KOLs anytime in the KOL tab.") {
      repository.seedSampleCampaignWorkspace()
    }
  }

  private fun launchMutation(successMessage: String, block: suspend () -> Result<Any>) {
    viewModelScope.launch {
      _isBusy.value = true
      block().fold(
        onSuccess = { _feedback.tryEmit(successMessage) },
        onFailure = { err -> _feedback.tryEmit(err.localizedMessage ?: "Operation failed") },
      )
      _isBusy.value = false
    }
  }

  private fun launchMutationWithId(
    successMessage: String,
    onSuccess: (String) -> Unit,
    block: suspend () -> Result<String>,
  ) {
    viewModelScope.launch {
      _isBusy.value = true
      block().fold(
        onSuccess = { id ->
          _feedback.tryEmit(successMessage)
          onSuccess(id)
        },
        onFailure = { err ->
          _feedback.tryEmit(err.localizedMessage ?: "Operation failed")
        },
      )
      _isBusy.value = false
    }
  }

  private companion object {
    const val TAG = "CreatifiesVM"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
