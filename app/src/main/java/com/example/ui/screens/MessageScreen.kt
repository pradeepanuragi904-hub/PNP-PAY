package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.DemoMessage
import com.example.model.MessageTab
import com.example.model.PnpUiState
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpTopBar
import com.example.ui.i18n.localizedBody
import com.example.ui.i18n.localizedCategory
import com.example.ui.i18n.localizedPreview
import com.example.ui.i18n.localizedTimestamp
import com.example.ui.i18n.localizedTitle
import com.example.ui.i18n.t
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpGreenLight
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary
import com.example.ui.theme.PnpWhite

@Composable
fun MessageScreen(
  state: PnpUiState,
  onMarkRead: (String) -> Unit,
  onMarkAllRead: () -> Unit,
  onBack: () -> Unit,
) {
  var selectedTab by remember { mutableStateOf(MessageTab.UNREAD) }
  var openedMessage by remember { mutableStateOf<DemoMessage?>(null) }

  val displayedMessages =
    remember(state.messages, selectedTab) {
      if (selectedTab == MessageTab.UNREAD) state.messages.filter { it.isUnread }
      else state.messages
    }

  Column(modifier = Modifier.fillMaxSize().background(PnpBackground)) {
    PnpTopBar(
      title = t("Message", "संदेश"),
      onBack = onBack,
      actions = {
        if (state.unreadMessageCount > 0) {
          TextButton(
            onClick = onMarkAllRead,
            modifier = Modifier.testTag("message_mark_all_read"),
          ) {
            Icon(
              imageVector = Icons.Default.DoneAll,
              contentDescription = null,
              tint = Color.White,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(t("Read All", "सभी पढ़ें"), color = Color.White)
          }
        }
      },
    )

    TabRow(
      selectedTabIndex = selectedTab.ordinal,
      containerColor = PnpCardWhite,
      contentColor = PnpGreen,
      divider = { HorizontalDivider(color = PnpGreenBorder) },
      indicator = { tabPositions ->
        TabRowDefaults.SecondaryIndicator(
          modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab.ordinal]),
          color = PnpGreen,
        )
      },
    ) {
      Tab(
        selected = selectedTab == MessageTab.UNREAD,
        onClick = { selectedTab = MessageTab.UNREAD },
        text = {
          Text(
            text = t("Unread (${state.unreadMessageCount})", "अपठित (${state.unreadMessageCount})"),
            fontWeight = FontWeight.SemiBold,
          )
        },
        selectedContentColor = PnpGreen,
        unselectedContentColor = PnpTextSecondary,
        modifier = Modifier.testTag("message_tab_unread"),
      )
      Tab(
        selected = selectedTab == MessageTab.ALL,
        onClick = { selectedTab = MessageTab.ALL },
        text = { Text(t("All (${state.messages.size})", "सभी (${state.messages.size})"), fontWeight = FontWeight.SemiBold) },
        selectedContentColor = PnpGreen,
        unselectedContentColor = PnpTextSecondary,
        modifier = Modifier.testTag("message_tab_all"),
      )
    }

    if (displayedMessages.isEmpty()) {
      Box(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(PnpGreenLight)
                .border(1.dp, PnpGreenBorder, CircleShape),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Default.MarkEmailRead,
              contentDescription = t("No unread messages", "कोई अपठित संदेश नहीं"),
              tint = PnpGreenDark,
              modifier = Modifier.size(42.dp),
            )
          }
          Text(
            text = t("You're All Caught Up", "आपने सभी संदेश पढ़ लिए हैं"),
            style = MaterialTheme.typography.titleLarge,
            color = PnpTextPrimary,
          )
          Text(
            text =
              if (selectedTab == MessageTab.UNREAD) {
                t(
                  "There are no unread notifications right now. Switch to the All tab to review earlier updates.",
                  "अभी कोई अपठित सूचना नहीं है। पिछले अपडेट देखने के लिए 'सभी' टैब पर जाएं।",
                )
              } else {
                t("No messages available in your inbox.", "आपके इनबॉक्स में कोई संदेश उपलब्ध नहीं है।")
              },
            style = MaterialTheme.typography.bodyMedium,
            color = PnpTextSecondary,
            textAlign = TextAlign.Center,
          )
          if (selectedTab == MessageTab.UNREAD) {
            Button(
              onClick = { selectedTab = MessageTab.ALL },
              shape = RoundedCornerShape(12.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = PnpGreen,
                  contentColor = PnpWhite,
                ),
              modifier = Modifier.testTag("message_empty_view_all"),
            ) {
              Text(t("View All Messages", "सभी संदेश देखें"))
            }
          }
        }
      }
    } else {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        items(displayedMessages, key = { it.id }) { msg ->
          MessageItemCard(
            msg = msg,
            onClick = {
              onMarkRead(msg.id)
              openedMessage = msg.copy(isUnread = false)
            },
          )
        }
      }
    }
  }

  if (openedMessage != null) {
    val msg = openedMessage!!
    AlertDialog(
      onDismissRequest = { openedMessage = null },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      textContentColor = PnpTextSecondary,
      title = { Text(msg.localizedTitle()) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = "${msg.localizedCategory()} • ${msg.localizedTimestamp()}",
            style = MaterialTheme.typography.labelSmall,
            color = PnpGreen,
          )
          Text(text = msg.localizedBody(), style = MaterialTheme.typography.bodyMedium)
        }
      },
      confirmButton = {
        Button(
          onClick = { openedMessage = null },
          colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = PnpWhite),
        ) {
          Text(t("Done", "पूर्ण"))
        }
      },
    )
  }
}

@Composable
private fun MessageItemCard(
  msg: DemoMessage,
  onClick: () -> Unit,
) {
  PnpCard(onClick = onClick) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.Top,
    ) {
      Box(
        modifier =
          Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(PnpGreenSoft)
            .border(1.dp, PnpGreenBorder, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.NotificationsNone,
          contentDescription = null,
          tint = PnpGreen,
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(50),
            color = PnpGreenSoft,
            border = BorderStroke(1.dp, PnpGreenBorder),
          ) {
            Text(
              text = msg.localizedCategory(),
              style = MaterialTheme.typography.labelSmall,
              color = PnpGreenDark,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            if (msg.isUnread) {
              Box(
                modifier = Modifier.size(8.dp).clip(CircleShape).background(PnpError)
              )
              Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
              text = msg.localizedTimestamp(),
              style = MaterialTheme.typography.labelSmall,
              color = PnpTextSecondary,
            )
          }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = msg.localizedTitle(),
          style = MaterialTheme.typography.titleSmall,
          fontWeight = if (msg.isUnread) FontWeight.Bold else FontWeight.SemiBold,
          color = PnpTextPrimary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = msg.localizedPreview(),
          style = MaterialTheme.typography.bodySmall,
          color = PnpTextSecondary,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}
