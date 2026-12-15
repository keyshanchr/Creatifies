package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.ui.components.CreatifiesCard
import com.example.ui.components.CreatifiesDecorativeBackdrop
import com.example.ui.components.CreatifiesLogoMark
import com.example.ui.theme.Burgundy
import com.example.ui.theme.BurgundySoft
import com.example.ui.theme.Cream
import com.example.ui.theme.DarkChocolate
import com.example.ui.theme.DarkChocolateMuted
import com.example.ui.theme.LightBlue
import com.example.ui.theme.PlayfairDisplayFamily

@Composable
fun SplashScreen() {
  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Cream),
    contentAlignment = Alignment.Center,
  ) {
    CreatifiesDecorativeBackdrop()
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      modifier = Modifier.padding(32.dp),
    ) {
      CreatifiesLogoMark(size = 84.dp)
      Spacer(modifier = Modifier.height(20.dp))
      Text(
        text = "Creatifies",
        fontFamily = PlayfairDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 36.sp,
        color = DarkChocolate,
      )
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = "Plan Your Content, Track Your Impact.",
        style = MaterialTheme.typography.bodyLarge,
        color = DarkChocolateMuted,
        textAlign = TextAlign.Center,
      )
      Spacer(modifier = Modifier.height(28.dp))
      CircularProgressIndicator(
        modifier = Modifier.size(28.dp),
        color = Burgundy,
        strokeWidth = 2.5.dp,
      )
    }
  }
}

@Composable
fun AuthScreen(
  onAuthSuccess: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isLoading by remember { mutableStateOf(false) }
  var errorMessage by remember { mutableStateOf<String?>(null) }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .background(Cream)
      .statusBarsPadding()
      .navigationBarsPadding(),
  ) {
    CreatifiesDecorativeBackdrop()
    Column(
      modifier =
        Modifier
          .fillMaxSize()
          .padding(horizontal = 24.dp, vertical = 28.dp)
          .widthIn(max = 520.dp)
          .align(Alignment.Center),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(top = 24.dp),
      ) {
        CreatifiesLogoMark(size = 64.dp)
        Spacer(modifier = Modifier.height(14.dp))
        Text(
          text = "Creatifies",
          fontFamily = PlayfairDisplayFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 34.sp,
          color = DarkChocolate,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = "Plan Your Content, Track Your Impact.",
          style = MaterialTheme.typography.bodyLarge,
          color = DarkChocolateMuted,
          textAlign = TextAlign.Center,
        )
      }

      CreatifiesCard {
        Column(modifier = Modifier.padding(20.dp)) {
          Text(
            text = "Integrated Campaign Workspace",
            fontFamily = PlayfairDisplayFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 20.sp,
            color = Burgundy,
          )
          Spacer(modifier = Modifier.height(14.dp))
          AuthFeatureRow(
            icon = Icons.Outlined.Campaign,
            title = "Campaigns & Audience Personas",
            subtitle = "Set measurable KPIs and define target audience segments.",
          )
          Spacer(modifier = Modifier.height(10.dp))
          AuthFeatureRow(
            icon = Icons.Outlined.Groups,
            title = "Curated KOL Collaboration",
            subtitle = "Review, select, and assign creators you choose to work with.",
          )
          Spacer(modifier = Modifier.height(10.dp))
          AuthFeatureRow(
            icon = Icons.Outlined.CalendarMonth,
            title = "Content Calendar & Reminders",
            subtitle = "Schedule Month, Week, and List views connected to tasks.",
          )
          Spacer(modifier = Modifier.height(10.dp))
          AuthFeatureRow(
            icon = Icons.Outlined.Insights,
            title = "Analytics & Evaluation",
            subtitle = "Compare real post performance against your campaign goals.",
          )
        }
      }

      Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        AnimatedVisibility(
          visible = errorMessage != null,
          enter = fadeIn(),
          exit = fadeOut(),
        ) {
          Surface(
            color = BurgundySoft,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, Burgundy.copy(alpha = 0.35f)),
            modifier = Modifier
              .fillMaxWidth()
              .padding(bottom = 12.dp),
          ) {
            Text(
              text = errorMessage.orEmpty(),
              style = MaterialTheme.typography.bodySmall,
              color = Burgundy,
              modifier = Modifier.padding(12.dp),
            )
          }
        }

        Button(
          onClick = {
            errorMessage = null
            isLoading = true
            onGoogleSignInClicked(
              context = context,
              credentialManager = credentialManager,
              onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
              },
              onAuthError = { msg ->
                isLoading = false
                errorMessage = msg
              },
              scope = scope,
              onAuthCancelled = {
                isLoading = false
              },
            )
          },
          enabled = !isLoading,
          shape = RoundedCornerShape(50),
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Burgundy,
              contentColor = Cream,
            ),
          modifier =
            Modifier
              .fillMaxWidth()
              .height(54.dp)
              .testTag("google_sign_in_button"),
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(22.dp),
              color = Cream,
              strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text("Signing in...", style = MaterialTheme.typography.labelLarge)
          } else {
            Text(
              text = "Sign in with Google",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = "Your account name and campaigns sync securely to your Creatifies workspace.",
          style = MaterialTheme.typography.bodySmall,
          color = DarkChocolateMuted,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun AuthFeatureRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    Box(
      modifier =
        Modifier
          .size(38.dp)
          .background(LightBlue, RoundedCornerShape(10.dp)),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = DarkChocolate,
        modifier = Modifier.size(20.dp),
      )
    }
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = DarkChocolate,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = DarkChocolateMuted,
      )
    }
  }
}
