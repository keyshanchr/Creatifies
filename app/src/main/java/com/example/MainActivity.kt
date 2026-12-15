package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.repository.CreatifiesRepository
import com.example.data.repository.StrategyPlaybookEngine
import com.example.ui.CreatifiesViewModel
import com.example.ui.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.SplashScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOut
import com.example.ui.components.CreatifiesBottomNavBar
import com.example.ui.components.CreatifiesDecorativeBackdrop
import com.example.ui.components.CreatifiesTopHeader
import com.example.ui.components.MainNavTab
import com.example.ui.screens.AnalyticsAndEvaluationScreen
import com.example.ui.screens.AudienceSegmentationScreen
import com.example.ui.screens.CampaignPlaybookScreen
import com.example.ui.screens.CampaignsScreen
import com.example.ui.screens.ContentCalendarScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.KolManagementScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.RemindersDialog
import com.example.ui.theme.CreatifiesTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      CreatifiesTheme {
        CreatifiesRoot()
      }
    }
  }
}

private enum class SubScreen {
  NONE,
  CAMPAIGNS,
  AUDIENCE,
  PROFILE,
  PLAYBOOK,
}

@Composable
private fun CreatifiesRoot() {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  var splashActive by remember { mutableStateOf(true) }

  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = { currentUser = Firebase.auth.currentUser },
      onUnauthenticated = {},
      scope = scope,
    )
    delay(900L)
    splashActive = false
  }

  when {
    splashActive -> SplashScreen()
    currentUser == null -> {
      AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    }
    else -> {
      val user = currentUser!!
      val uid = user.uid
      key(uid) {
        val viewModel: CreatifiesViewModel =
          viewModel(
            key = uid,
            factory =
              viewModelFactory {
                initializer {
                  val app = checkNotNull(this[APPLICATION_KEY])
                  val dbId = app.getString(R.string.firestore_database_id)
                  val db = FirebaseFirestore.getInstance(dbId)
                  CreatifiesViewModel(CreatifiesRepository(db), uid)
                }
              },
          )
        CreatifiesMainShell(
          viewModel = viewModel,
          authDisplayName = user.displayName,
          authEmail = user.email,
          authPhotoUrl = user.photoUrl?.toString(),
          onSignOut = {
            signOut(credentialManager = credentialManager, scope = scope)
          },
        )
      }
    }
  }
}

@Composable
private fun CreatifiesMainShell(
  viewModel: CreatifiesViewModel,
  authDisplayName: String?,
  authEmail: String?,
  authPhotoUrl: String?,
  onSignOut: () -> Unit,
) {
  val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
  val campaignsState by viewModel.campaigns.collectAsStateWithLifecycle()
  val segmentsState by viewModel.audienceSegments.collectAsStateWithLifecycle()
  val kolsState by viewModel.kols.collectAsStateWithLifecycle()
  val contentsState by viewModel.contents.collectAsStateWithLifecycle()
  val tasksState by viewModel.tasks.collectAsStateWithLifecycle()
  val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
  val selectedCampaignId by viewModel.selectedCampaignId.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(viewModel) {
    viewModel.feedback.collect { message ->
      snackbarHostState.showSnackbar(message)
    }
  }

  var activeTab by remember { mutableStateOf(MainNavTab.HOME) }
  var activeSubScreen by remember { mutableStateOf(SubScreen.NONE) }
  var detailCampaignId by remember { mutableStateOf<String?>(null) }
  var showRemindersDialog by remember { mutableStateOf(false) }

  val contents = (contentsState as? UiState.Success)?.data.orEmpty()
  val reminders = remember(contents) { StrategyPlaybookEngine.upcomingReminders(contents) }

  Scaffold(
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      CreatifiesTopHeader(
        reminderCount = reminders.size,
        onNotificationsClick = { showRemindersDialog = true },
        onProfileClick = { activeSubScreen = SubScreen.PROFILE },
        onPlaybookClick = { activeSubScreen = SubScreen.PLAYBOOK },
      )
    },
    bottomBar = {
      if (activeSubScreen == SubScreen.NONE) {
        CreatifiesBottomNavBar(
          currentRoute = activeTab.route,
          onSelectTab = { tab ->
            activeSubScreen = SubScreen.NONE
            activeTab = tab
          },
        )
      }
    },
  ) { innerPadding ->
    Box(modifier = Modifier.fillMaxSize()) {
      CreatifiesDecorativeBackdrop()
      Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
        when (activeSubScreen) {
          SubScreen.CAMPAIGNS -> {
            CampaignsScreen(
              campaignsState = campaignsState,
              segmentsState = segmentsState,
              kolsState = kolsState,
              contentsState = contentsState,
              initialCampaignId = detailCampaignId,
              onBack = {
                detailCampaignId = null
                activeSubScreen = SubScreen.NONE
              },
              onSaveCampaign = viewModel::saveCampaign,
              onDeleteCampaign = viewModel::deleteCampaign,
              onOpenAudience = { activeSubScreen = SubScreen.AUDIENCE },
              onOpenKol = {
                activeSubScreen = SubScreen.NONE
                activeTab = MainNavTab.KOL
              },
              onOpenCalendar = {
                activeSubScreen = SubScreen.NONE
                activeTab = MainNavTab.CALENDAR
              },
              onOpenAnalyticsForCampaign = { campId ->
                viewModel.selectCampaign(campId)
                activeSubScreen = SubScreen.NONE
                activeTab = MainNavTab.ANALYTICS
              },
            )
          }

          SubScreen.AUDIENCE -> {
            AudienceSegmentationScreen(
              segmentsState = segmentsState,
              campaignsState = campaignsState,
              onBack = { activeSubScreen = SubScreen.NONE },
              onSaveSegment = { seg, linkedCamp ->
                viewModel.saveAudienceSegment(seg, linkedCamp)
              },
              onDeleteSegment = viewModel::deleteAudienceSegment,
            )
          }

          SubScreen.PROFILE -> {
            ProfileSettingsScreen(
              profileState = profileState,
              authDisplayName = authDisplayName,
              authEmail = authEmail,
              authPhotoUrl = authPhotoUrl,
              onBack = { activeSubScreen = SubScreen.NONE },
              onSaveProfile = viewModel::updateUserProfile,
              onSeedSampleWorkspace = {
                viewModel.seedSampleWorkspace()
                activeSubScreen = SubScreen.NONE
              },
              onSignOut = onSignOut,
            )
          }

          SubScreen.PLAYBOOK -> {
            CampaignPlaybookScreen(
              campaignsState = campaignsState,
              segmentsState = segmentsState,
              kolsState = kolsState,
              contentsState = contentsState,
              onBack = { activeSubScreen = SubScreen.NONE },
              onOpenCampaigns = { activeSubScreen = SubScreen.CAMPAIGNS },
              onOpenAudience = { activeSubScreen = SubScreen.AUDIENCE },
              onOpenKol = {
                activeSubScreen = SubScreen.NONE
                activeTab = MainNavTab.KOL
              },
              onOpenCalendar = {
                activeSubScreen = SubScreen.NONE
                activeTab = MainNavTab.CALENDAR
              },
              onOpenAnalytics = {
                activeSubScreen = SubScreen.NONE
                activeTab = MainNavTab.ANALYTICS
              },
            )
          }

          SubScreen.NONE -> {
            when (activeTab) {
              MainNavTab.HOME -> {
                HomeDashboardScreen(
                  profileState = profileState,
                  authDisplayName = authDisplayName,
                  authEmail = authEmail,
                  campaignsState = campaignsState,
                  contentsState = contentsState,
                  tasksState = tasksState,
                  isBusy = isBusy,
                  onNavigateToCalendar = { activeTab = MainNavTab.CALENDAR },
                  onNavigateToCampaigns = {
                    detailCampaignId = null
                    activeSubScreen = SubScreen.CAMPAIGNS
                  },
                  onNavigateToAudience = { activeSubScreen = SubScreen.AUDIENCE },
                  onNavigateToKol = { activeTab = MainNavTab.KOL },
                  onNavigateToPlaybook = { activeSubScreen = SubScreen.PLAYBOOK },
                  onOpenCampaignDetail = { campId ->
                    detailCampaignId = campId
                    activeSubScreen = SubScreen.CAMPAIGNS
                  },
                  onToggleTask = viewModel::toggleTask,
                  onAddTask = { title -> viewModel.addTask(title) },
                  onDeleteTask = viewModel::deleteTask,
                  onSeedSampleWorkspace = viewModel::seedSampleWorkspace,
                )
              }

              MainNavTab.CALENDAR -> {
                ContentCalendarScreen(
                  contentsState = contentsState,
                  campaignsState = campaignsState,
                  kolsState = kolsState,
                  onSaveContent = { item -> viewModel.saveContentItem(item) },
                  onDeleteContent = viewModel::deleteContentItem,
                )
              }

              MainNavTab.KOL -> {
                KolManagementScreen(
                  kolsState = kolsState,
                  campaignsState = campaignsState,
                  segmentsState = segmentsState,
                  contentsState = contentsState,
                  onSaveKol = { kol -> viewModel.saveKol(kol) },
                  onConfirmCatalogKol = { cand, camp ->
                    viewModel.confirmCatalogKol(cand, camp)
                  },
                  onAssignKolToCampaign = viewModel::assignKolToCampaign,
                  onDeleteKol = viewModel::deleteKol,
                )
              }

              MainNavTab.ANALYTICS -> {
                AnalyticsAndEvaluationScreen(
                  campaignsState = campaignsState,
                  contentsState = contentsState,
                  kolsState = kolsState,
                  initialCampaignId = selectedCampaignId,
                  onNavigateToCalendar = { activeTab = MainNavTab.CALENDAR },
                )
              }
            }
          }
        }
      }
    }
  }

  if (showRemindersDialog) {
    RemindersDialog(
      reminders = reminders,
      onDismiss = { showRemindersDialog = false },
      onOpenCalendar = {
        activeSubScreen = SubScreen.NONE
        activeTab = MainNavTab.CALENDAR
      },
    )
  }
}
