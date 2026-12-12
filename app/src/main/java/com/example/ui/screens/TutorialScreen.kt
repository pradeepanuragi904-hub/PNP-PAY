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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.PnpUiState
import com.example.model.TutorialItem
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpTopBar
import com.example.ui.i18n.localizedDuration
import com.example.ui.i18n.localizedSteps
import com.example.ui.i18n.localizedSubtitle
import com.example.ui.i18n.localizedTitle
import com.example.ui.i18n.t
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpCardInset
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary
import com.example.ui.theme.PnpWhite

@Composable
fun TutorialScreen(
  state: PnpUiState,
  onBack: () -> Unit,
) {
  var activeTutorial by remember { mutableStateOf<TutorialItem?>(null) }

  Column(modifier = Modifier.fillMaxSize().background(PnpBackground)) {
    PnpTopBar(title = t("Tutorials", "ट्यूटोरियल"), onBack = onBack)

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      items(state.tutorials, key = { it.id }) { tutorial ->
        PnpCard(onClick = { activeTutorial = tutorial }) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier =
                Modifier
                  .size(48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(PnpGreenSoft)
                  .border(1.dp, PnpGreenBorder, RoundedCornerShape(14.dp)),
              contentAlignment = Alignment.Center,
            ) {
              Icon(
                imageVector = Icons.Default.MenuBook,
                contentDescription = tutorial.localizedTitle(),
                tint = PnpGreen,
                modifier = Modifier.size(24.dp),
              )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = tutorial.localizedTitle(),
                style = MaterialTheme.typography.titleMedium,
                color = PnpTextPrimary,
              )
              Spacer(modifier = Modifier.height(2.dp))
              Text(
                text = tutorial.localizedSubtitle(),
                style = MaterialTheme.typography.bodySmall,
                color = PnpTextSecondary,
              )
              Spacer(modifier = Modifier.height(6.dp))
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(50),
                  color = PnpCardInset,
                  border = BorderStroke(1.dp, PnpGreenBorder),
                ) {
                  Text(
                    text = tutorial.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = PnpTextSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                  )
                }
                Text(
                  text = tutorial.localizedDuration(),
                  style = MaterialTheme.typography.labelSmall,
                  color = PnpGreen,
                )
              }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = { activeTutorial = tutorial },
              shape = RoundedCornerShape(12.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = PnpGreen,
                  contentColor = PnpWhite,
                ),
              modifier = Modifier.height(42.dp).testTag("tutorial_check_${tutorial.id}"),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
            ) {
              Icon(
                imageVector = Icons.Default.PlayCircleOutline,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
              )
              Spacer(modifier = Modifier.width(4.dp))
              Text(t("Check", "देखें"), style = MaterialTheme.typography.labelMedium)
            }
          }
        }
      }
    }
  }

  if (activeTutorial != null) {
    val tut = activeTutorial!!
    AlertDialog(
      onDismissRequest = { activeTutorial = null },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      textContentColor = PnpTextSecondary,
      title = { Text(tut.localizedTitle()) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            text = t("Published ${tut.date} • ${tut.localizedDuration()}", "प्रकाशित ${tut.date} • ${tut.localizedDuration()}"),
            style = MaterialTheme.typography.labelSmall,
            color = PnpGreen,
          )
          tut.localizedSteps().forEach { step ->
            Surface(
              shape = RoundedCornerShape(10.dp),
              color = PnpCardInset,
              border = BorderStroke(1.dp, PnpGreenBorder),
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = step,
                style = MaterialTheme.typography.bodySmall,
                color = PnpTextPrimary,
                modifier = Modifier.padding(10.dp),
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = { activeTutorial = null },
          colors =
            ButtonDefaults.buttonColors(
              containerColor = PnpGreen,
              contentColor = PnpWhite,
            ),
        ) {
          Text(t("Done", "पूर्ण"))
        }
      },
    )
  }
}
