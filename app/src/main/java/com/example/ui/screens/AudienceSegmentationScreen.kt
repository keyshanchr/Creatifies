package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.AutoAwesomeMosaic
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.AudienceSegment
import com.example.data.model.Campaign
import com.example.data.repository.StrategyPlaybookEngine
import com.example.ui.UiState
import com.example.ui.components.BadgeTone
import com.example.ui.components.CreatifiesCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.Burgundy
import com.example.ui.theme.Cream
import com.example.ui.theme.DarkChocolate
import com.example.ui.theme.DarkChocolateMuted
import com.example.ui.theme.LightBlue
import com.example.ui.theme.PlayfairDisplayFamily

@Composable
fun AudienceSegmentationScreen(
  segmentsState: UiState<List<AudienceSegment>>,
  campaignsState: UiState<List<Campaign>>,
  onBack: () -> Unit,
  onSaveSegment: (AudienceSegment, Campaign?) -> Unit,
  onDeleteSegment: (String) -> Unit,
) {
  BackHandler(onBack = onBack)

  val segments = (segmentsState as? UiState.Success)?.data.orEmpty()
  val campaigns = (campaignsState as? UiState.Success)?.data.orEmpty()

  var editingSegment by remember { mutableStateOf<AudienceSegment?>(null) }
  var showEditor by remember { mutableStateOf(false) }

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
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("audience_back_btn")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = DarkChocolate)
            }
            Text(
              text = "Audience Segments",
              fontFamily = PlayfairDisplayFamily,
              fontWeight = FontWeight.Bold,
              fontSize = 24.sp,
              color = Burgundy,
            )
          }
          Button(
            onClick = {
              editingSegment = null
              showEditor = true
            },
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
            modifier = Modifier.testTag("new_segment_btn"),
          ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Add")
          }
        }
      }

      if (segments.isEmpty()) {
        item {
          CreatifiesCard {
            Column(modifier = Modifier.padding(22.dp)) {
              Text(
                text = "Define Your Target Audience",
                fontFamily = PlayfairDisplayFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                color = DarkChocolate,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Text(
                text = "Build clear audience personas with demographics, location, interests, and social media behavior to guide your content and KOL choices.",
                style = MaterialTheme.typography.bodyMedium,
                color = DarkChocolateMuted,
              )
              Spacer(modifier = Modifier.height(14.dp))
              Button(
                onClick = {
                  editingSegment = null
                  showEditor = true
                },
                colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
                shape = RoundedCornerShape(50),
              ) {
                Text("Create Audience Persona")
              }
            }
          }
        }
      } else {
        items(segments, key = { it.id }) { seg ->
          val linkedCamp = campaigns.firstOrNull { it.id == seg.linkedCampaignId }
          CreatifiesCard {
            Column(modifier = Modifier.padding(18.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = seg.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = DarkChocolate,
                  )
                  Text(
                    text = "${seg.ageRange} • ${seg.location}" + (seg.gender?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                    style = MaterialTheme.typography.labelMedium,
                    color = Burgundy,
                  )
                }
                Row {
                  IconButton(onClick = {
                    editingSegment = seg
                    showEditor = true
                  }) {
                    Icon(Icons.Outlined.Edit, contentDescription = "Edit Segment", tint = DarkChocolate)
                  }
                  IconButton(onClick = { onDeleteSegment(seg.id) }) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete Segment", tint = Burgundy)
                  }
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
              Surface(
                color = LightBlue.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Text(
                  text = seg.personaSummary,
                  style = MaterialTheme.typography.bodySmall,
                  color = DarkChocolate,
                  modifier = Modifier.padding(12.dp),
                )
              }
              Spacer(modifier = Modifier.height(8.dp))
              Text("Interests: ${seg.interests}", style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
              Text("Social Behavior: ${seg.socialBehavior}", style = MaterialTheme.typography.bodySmall, color = DarkChocolateMuted)
              if (linkedCamp != null) {
                Spacer(modifier = Modifier.height(8.dp))
                StatusPill("Linked: ${linkedCamp.name}", BadgeTone.LIGHT_BLUE)
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (showEditor) {
    AudienceEditorDialog(
      existing = editingSegment,
      campaigns = campaigns,
      onDismiss = { showEditor = false },
      onSave = { seg, linked ->
        onSaveSegment(seg, linked)
        showEditor = false
      },
    )
  }
}

@Composable
private fun AudienceEditorDialog(
  existing: AudienceSegment?,
  campaigns: List<Campaign>,
  onDismiss: () -> Unit,
  onSave: (AudienceSegment, Campaign?) -> Unit,
) {
  var name by remember { mutableStateOf(existing?.name ?: "") }
  var ageRange by remember { mutableStateOf(existing?.ageRange ?: "20-34") }
  var gender by remember { mutableStateOf(existing?.gender ?: "") }
  var location by remember { mutableStateOf(existing?.location ?: "") }
  var interests by remember { mutableStateOf(existing?.interests ?: "") }
  var socialBehavior by remember { mutableStateOf(existing?.socialBehavior ?: "") }
  var characteristics by remember { mutableStateOf(existing?.characteristics ?: "") }
  var personaSummary by remember { mutableStateOf(existing?.personaSummary ?: "") }
  var selectedCampaignId by remember { mutableStateOf(existing?.linkedCampaignId ?: "") }

  AlertDialog(
    onDismissRequest = onDismiss,
    containerColor = Cream,
    title = {
      Text(
        text = if (existing == null) "New Audience Segment" else "Edit Audience Segment",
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
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Segment Name *") }, singleLine = true)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = ageRange, onValueChange = { ageRange = it }, label = { Text("Age *") }, singleLine = true, modifier = Modifier.weight(1f))
          OutlinedTextField(value = gender, onValueChange = { gender = it }, label = { Text("Gender (opt)") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location *") }, singleLine = true)
        OutlinedTextField(value = interests, onValueChange = { interests = it }, label = { Text("Interests & Preferences *") })
        OutlinedTextField(value = socialBehavior, onValueChange = { socialBehavior = it }, label = { Text("Social Media Behavior *") })
        OutlinedTextField(value = characteristics, onValueChange = { characteristics = it }, label = { Text("Characteristics (opt)") })
        OutlinedButton(
          onClick = {
            personaSummary =
              StrategyPlaybookEngine.buildPersonaSummary(
                name = name.ifBlank { "Target Persona" },
                ageRange = ageRange.ifBlank { "18-35" },
                gender = gender,
                location = location.ifBlank { "Urban Areas" },
                interests = interests.ifBlank { "Lifestyle & digital trends" },
                socialBehavior = socialBehavior.ifBlank { "Active daily on Reels & TikTok" },
              )
          },
          shape = RoundedCornerShape(50),
        ) {
          Icon(Icons.Outlined.AutoAwesomeMosaic, contentDescription = null, modifier = Modifier.size(16.dp), tint = Burgundy)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Build Persona Summary", color = Burgundy)
        }
        OutlinedTextField(
          value = personaSummary,
          onValueChange = { personaSummary = it },
          label = { Text("Persona Summary *") },
        )
        if (campaigns.isNotEmpty()) {
          Text("Link to Campaign (optional)", style = MaterialTheme.typography.labelMedium, color = DarkChocolate)
          campaigns.take(4).forEach { c ->
            val selected = selectedCampaignId == c.id
            TextButton(onClick = { selectedCampaignId = if (selected) "" else c.id }) {
              Text(
                text = (if (selected) "✓ " else "") + c.name,
                color = if (selected) Burgundy else DarkChocolateMuted,
              )
            }
          }
        }
      }
    },
    confirmButton = {
      val valid =
        name.trim().isNotEmpty() &&
          ageRange.trim().isNotEmpty() &&
          location.trim().isNotEmpty() &&
          interests.trim().isNotEmpty() &&
          socialBehavior.trim().isNotEmpty() &&
          personaSummary.trim().isNotEmpty()
      Button(
        onClick = {
          val linked = campaigns.firstOrNull { it.id == selectedCampaignId }
          onSave(
            AudienceSegment(
              id = existing?.id ?: "",
              userId = existing?.userId ?: "",
              name = name.trim(),
              ageRange = ageRange.trim(),
              gender = gender.trim().takeIf { it.isNotEmpty() },
              location = location.trim(),
              interests = interests.trim(),
              socialBehavior = socialBehavior.trim(),
              characteristics = characteristics.trim().takeIf { it.isNotEmpty() },
              personaSummary = personaSummary.trim(),
              linkedCampaignId = selectedCampaignId.takeIf { it.isNotBlank() },
            ),
            linked,
          )
        },
        enabled = valid,
        colors = ButtonDefaults.buttonColors(containerColor = Burgundy, contentColor = Cream),
      ) {
        Text("Save")
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("Cancel", color = DarkChocolate) }
    },
  )
}
