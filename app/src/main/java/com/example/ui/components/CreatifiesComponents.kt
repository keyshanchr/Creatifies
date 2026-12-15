package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Burgundy
import com.example.ui.theme.BurgundySoft
import com.example.ui.theme.Cream
import com.example.ui.theme.CreamOutline
import com.example.ui.theme.CreamSurfaceCard
import com.example.ui.theme.DarkChocolate
import com.example.ui.theme.DarkChocolateMuted
import com.example.ui.theme.LightBlue
import com.example.ui.theme.LightBlueDarkText
import com.example.ui.theme.PlayfairDisplayFamily

enum class MainNavTab(val route: String, val label: String) {
  HOME("home", "Home"),
  CALENDAR("calendar", "Calendar"),
  KOL("kol", "KOL"),
  ANALYTICS("analytics", "Analytics"),
}

@Composable
fun CreatifiesLogoMark(
  modifier: Modifier = Modifier,
  size: Dp = 36.dp,
  primaryColor: Color = Burgundy,
) {
  Canvas(modifier = modifier.size(size)) {
    val w = this.size.width
    val h = this.size.height
    val stroke = w * 0.24f
    val inset = stroke / 2f
    drawArc(
      color = primaryColor,
      startAngle = 36f,
      sweepAngle = 288f,
      useCenter = false,
      topLeft = Offset(inset, inset),
      size = Size(w - stroke, h - stroke),
      style = Stroke(width = stroke, cap = StrokeCap.Butt),
    )
    // 4-point sparkle star centered inside the C
    val cx = w * 0.50f
    val cy = h * 0.50f
    val rOuter = w * 0.17f
    val rInner = w * 0.055f
    val starPath =
      Path().apply {
        moveTo(cx, cy - rOuter)
        lineTo(cx + rInner, cy - rInner)
        lineTo(cx + rOuter, cy)
        lineTo(cx + rInner, cy + rInner)
        lineTo(cx, cy + rOuter)
        lineTo(cx - rInner, cy + rInner)
        lineTo(cx - rOuter, cy)
        lineTo(cx - rInner, cy - rInner)
        close()
      }
    drawPath(starPath, color = primaryColor)
  }
}

@Composable
fun CreatifiesDecorativeBackdrop(modifier: Modifier = Modifier) {
  Box(modifier = modifier.fillMaxSize().background(Cream)) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val w = size.width
      // Subtle top-right Light Blue organic circle matching reference screens
      drawCircle(
        color = LightBlue.copy(alpha = 0.68f),
        radius = w * 0.16f,
        center = Offset(w * 0.94f, w * 0.42f),
      )
      // Subtle Burgundy organic accent underneath
      drawCircle(
        color = Burgundy.copy(alpha = 0.88f),
        radius = w * 0.11f,
        center = Offset(w * 0.96f, w * 0.57f),
      )
    }
  }
}

@Composable
fun CreatifiesTopHeader(
  reminderCount: Int,
  onNotificationsClick: () -> Unit,
  onProfileClick: () -> Unit,
  onPlaybookClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 20.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      CreatifiesLogoMark(size = 34.dp)
      Spacer(modifier = Modifier.width(10.dp))
      Text(
        text = "Creatifies",
        fontFamily = PlayfairDisplayFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        color = DarkChocolate,
      )
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
      IconButton(
        onClick = onPlaybookClick,
        modifier = Modifier.testTag("header_playbook_button"),
      ) {
        Icon(
          imageVector = Icons.Outlined.Tune,
          contentDescription = "Campaign Playbook & Tools",
          tint = DarkChocolate,
        )
      }
      IconButton(
        onClick = onNotificationsClick,
        modifier = Modifier.testTag("header_notifications_button"),
      ) {
        BadgedBox(
          badge = {
            if (reminderCount > 0) {
              Badge(containerColor = Burgundy, contentColor = Cream) {
                Text(reminderCount.coerceAtMost(9).toString())
              }
            }
          }
        ) {
          Icon(
            imageVector = Icons.Outlined.Notifications,
            contentDescription = "Reminders and Notifications",
            tint = DarkChocolate,
          )
        }
      }
      IconButton(
        onClick = onProfileClick,
        modifier = Modifier.testTag("header_profile_button"),
      ) {
        Box(
          modifier =
            Modifier
              .size(32.dp)
              .clip(CircleShape)
              .background(LightBlue)
              .border(1.dp, DarkChocolate.copy(alpha = 0.2f), CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Outlined.Person,
            contentDescription = "User Profile and Settings",
            tint = DarkChocolate,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }
}

@Composable
fun CreatifiesBottomNavBar(
  currentRoute: String,
  onSelectTab: (MainNavTab) -> Unit,
) {
  Surface(
    color = CreamSurfaceCard,
    shadowElevation = 6.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(1.dp)
          .background(CreamOutline),
      )
      NavigationBar(
        containerColor = CreamSurfaceCard,
        tonalElevation = 0.dp,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
      ) {
        MainNavTab.entries.forEach { tab ->
          val selected = currentRoute == tab.route
          val icon =
            when (tab) {
              MainNavTab.HOME -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
              MainNavTab.CALENDAR -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
              MainNavTab.KOL -> if (selected) Icons.Filled.Groups else Icons.Outlined.Groups
              MainNavTab.ANALYTICS -> if (selected) Icons.Filled.Analytics else Icons.Outlined.Analytics
            }
          NavigationBarItem(
            selected = selected,
            onClick = { onSelectTab(tab) },
            modifier = Modifier.testTag("bottom_nav_${tab.route}"),
            icon = {
              Icon(
                imageVector = icon,
                contentDescription = tab.label,
              )
            },
            label = {
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            colors =
              NavigationBarItemDefaults.colors(
                selectedIconColor = Burgundy,
                selectedTextColor = Burgundy,
                indicatorColor = BurgundySoft.copy(alpha = 0.65f),
                unselectedIconColor = DarkChocolateMuted,
                unselectedTextColor = DarkChocolateMuted,
              ),
          )
        }
      }
    }
  }
}

@Composable
fun CreatifiesCard(
  modifier: Modifier = Modifier,
  containerColor: Color = CreamSurfaceCard,
  content: @Composable () -> Unit,
) {
  Surface(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    color = containerColor,
    tonalElevation = 1.dp,
    shadowElevation = 2.dp,
    border = androidx.compose.foundation.BorderStroke(1.dp, CreamOutline),
    content = content,
  )
}

enum class BadgeTone {
  BURGUNDY_FILLED,
  LIGHT_BLUE,
  DARK_CHOCOLATE,
  BURGUNDY_SOFT,
}

@Composable
fun StatusPill(
  text: String,
  tone: BadgeTone,
  modifier: Modifier = Modifier,
) {
  val (bg, fg) =
    when (tone) {
      BadgeTone.BURGUNDY_FILLED -> Burgundy to Cream
      BadgeTone.LIGHT_BLUE -> LightBlue to LightBlueDarkText
      BadgeTone.DARK_CHOCOLATE -> DarkChocolate to Cream
      BadgeTone.BURGUNDY_SOFT -> BurgundySoft to Burgundy
    }
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(50),
    color = bg,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      fontWeight = FontWeight.SemiBold,
      color = fg,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
    )
  }
}
