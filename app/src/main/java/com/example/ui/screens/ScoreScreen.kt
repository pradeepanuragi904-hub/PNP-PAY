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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.PnpUiState
import com.example.model.ScoreRecord
import com.example.ui.components.DemoBadge
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpTopBar
import com.example.ui.components.formatInr
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizeRuntimeMessage
import com.example.ui.i18n.t
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpCardInset
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpGreenLight
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpSuccess
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary
import com.example.ui.theme.PnpWhite

@Composable
fun ScoreScreen(
  state: PnpUiState,
  onChangeScoreTier: (String, Double) -> Unit,
  onRollOutScore: (Double) -> Unit,
  onBack: () -> Unit,
) {
  var selectedMonth by remember { mutableStateOf("All") }
  var showIntroDialog by remember { mutableStateOf(false) }
  var showChangeDialog by remember { mutableStateOf(false) }
  var showRollOutDialog by remember { mutableStateOf(false) }

  val months = remember(state.scoreHistory) {
    listOf("All") + state.scoreHistory.map { it.monthTag }.distinct()
  }

  val filteredHistory =
    remember(state.scoreHistory, selectedMonth) {
      if (selectedMonth == "All") state.scoreHistory
      else state.scoreHistory.filter { it.monthTag == selectedMonth }
    }

  val monthlyEarned =
    remember(filteredHistory) {
      filteredHistory.filter { !it.isRollOut }.sumOf { it.pointsDelta }
    }
  val monthlyRolledOut =
    remember(filteredHistory) {
      filteredHistory.filter { it.isRollOut }.sumOf { kotlin.math.abs(it.pointsDelta) }
    }

  Column(modifier = Modifier.fillMaxSize().background(PnpBackground)) {
    PnpTopBar(title = t("Score", "स्कोर"), onBack = onBack)

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Current Score Hero Card with Change, Intro, Roll Out
      item {
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = Color.Transparent,
          border = BorderStroke(1.dp, PnpGreenDark.copy(alpha = 0.25f)),
          shadowElevation = 4.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(PnpGreen, PnpGreenDark)))
                .padding(18.dp)
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Icon(
                    imageVector = Icons.Default.Stars,
                    contentDescription = null,
                    tint = PnpGreenLight,
                    modifier = Modifier.size(20.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = t("Current Score", "वर्तमान स्कोर"),
                    style = MaterialTheme.typography.titleSmall,
                    color = PnpWhite,
                  )
                }
              }

              Text(
                text = "${String.format("%,.2f", state.currentScore)} ${t("pts", "अंक")}",
                style =
                  MaterialTheme.typography.headlineLarge.copy(
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                  ),
                color = PnpWhite,
              )
              Text(
                text = "${t("Active Mode", "सक्रिय मोड")}: ${state.scoreTier}",
                style = MaterialTheme.typography.bodySmall,
                color = PnpWhite.copy(alpha = 0.88f),
              )

              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedButton(
                  onClick = { showChangeDialog = true },
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, PnpWhite.copy(alpha = 0.75f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpWhite),
                  modifier = Modifier.weight(1f).height(44.dp).testTag("score_change_button"),
                  contentPadding = PaddingValues(horizontal = 6.dp),
                ) {
                  Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(15.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(t("Change", "बदलें"), style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                  onClick = { showIntroDialog = true },
                  shape = RoundedCornerShape(12.dp),
                  border = BorderStroke(1.dp, PnpWhite.copy(alpha = 0.75f)),
                  colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpWhite),
                  modifier = Modifier.weight(1f).height(44.dp).testTag("score_intro_button"),
                  contentPadding = PaddingValues(horizontal = 6.dp),
                ) {
                  Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.size(15.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(t("Intro", "परिचय"), style = MaterialTheme.typography.labelMedium)
                }

                Button(
                  onClick = { showRollOutDialog = true },
                  shape = RoundedCornerShape(12.dp),
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = PnpCardWhite,
                      contentColor = PnpGreenDark,
                    ),
                  modifier = Modifier.weight(1.1f).height(44.dp).testTag("score_roll_out_button"),
                  contentPadding = PaddingValues(horizontal = 6.dp),
                ) {
                  Icon(Icons.Default.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(modifier = Modifier.width(4.dp))
                  Text(t("Roll Out", "रोल आउट"), style = MaterialTheme.typography.labelMedium)
                }
              }
            }
          }
        }
      }

      // Monthly Records Summary
      item {
        PnpCard {
          Text(
            text = t("Monthly Records", "मासिक रिकॉर्ड"),
            style = MaterialTheme.typography.titleMedium,
            color = PnpTextPrimary,
          )
          Spacer(modifier = Modifier.height(8.dp))
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(months) { month ->
              FilterChip(
                selected = selectedMonth == month,
                onClick = { selectedMonth = month },
                label = { Text(if (month == "All") t("All", "सभी") else month) },
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selectedMonth == month,
                    borderColor = PnpGreenBorder,
                    selectedBorderColor = PnpGreen,
                  ),
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = PnpCardWhite,
                    labelColor = PnpTextSecondary,
                    selectedContainerColor = PnpGreen,
                    selectedLabelColor = PnpWhite,
                  ),
              )
            }
          }
          Spacer(modifier = Modifier.height(10.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
              color = PnpGreenSoft,
              border = BorderStroke(1.dp, PnpGreenBorder),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(t("Earned", "अर्जित"), style = MaterialTheme.typography.labelSmall, color = PnpGreenDark)
                Text(
                  text = "+${String.format("%,.2f", monthlyEarned)} ${t("pts", "अंक")}",
                  style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                  color = PnpGreenDark,
                )
              }
            }
            Surface(
              modifier = Modifier.weight(1f),
              shape = RoundedCornerShape(12.dp),
              color = PnpCardInset,
              border = BorderStroke(1.dp, PnpGreenBorder),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(
                  t("Rolled Out", "रोल आउट"),
                  style = MaterialTheme.typography.labelSmall,
                  color = PnpTextSecondary,
                )
                Text(
                  text = "${String.format("%,.2f", monthlyRolledOut)} ${t("pts", "अंक")}",
                  style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                  color = PnpTextPrimary,
                )
              }
            }
          }
        }
      }

      // Score History List
      item {
        Text(
          text = t("Score History", "स्कोर इतिहास"),
          style = MaterialTheme.typography.titleMedium,
          color = PnpTextPrimary,
        )
      }

      items(filteredHistory, key = { it.id }) { record ->
        ScoreHistoryCard(record = record)
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (showIntroDialog) {
    AlertDialog(
      onDismissRequest = { showIntroDialog = false },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      textContentColor = PnpTextSecondary,
      title = { Text(t("Score Program Intro", "स्कोर प्रोग्राम परिचय")) },
      text = {
        Text(
          t(
            "• Track score points and monthly activity records.\n" +
              "• Use 'Change' to switch your preferred conversion tier.\n" +
              "• Use 'Roll Out' to log a roll out request. Actual payouts require an authorized backend.",
            "• स्कोर अंक और मासिक गतिविधि रिकॉर्ड ट्रैक करें।\n" +
              "• अपना पसंदीदा रूपांतरण स्तर बदलने के लिए 'बदलें' का उपयोग करें।\n" +
              "• रोल आउट अनुरोध लॉग करने के लिए 'रोल आउट' का उपयोग करें। वास्तविक पेआउट के लिए अधिकृत बैकएंड आवश्यक है।",
          ),
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        Button(
          onClick = { showIntroDialog = false },
          colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = PnpWhite),
        ) {
          Text(t("Close", "बंद करें"))
        }
      },
    )
  }

  if (showChangeDialog) {
    val options =
      listOf(
        "Tier A (1 pt = ₹1.00)" to 1.0,
        "Tier B (1 pt = ₹1.10)" to 1.1,
        "VIP Tier (1 pt = ₹1.25)" to 1.25,
      )
    var picked by remember { mutableStateOf(state.scoreTier to state.scoreConversionRate) }

    AlertDialog(
      onDismissRequest = { showChangeDialog = false },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      textContentColor = PnpTextSecondary,
      title = { Text(t("Change Score Tier", "स्कोर स्तर बदलें")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          options.forEach { option ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = picked.first == option.first,
                onClick = { picked = option },
                colors =
                  RadioButtonDefaults.colors(
                    selectedColor = PnpGreen,
                    unselectedColor = PnpTextSecondary,
                  ),
              )
              Text(
                text = option.first,
                style = MaterialTheme.typography.bodyMedium,
                color = PnpTextPrimary,
              )
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onChangeScoreTier(picked.first, picked.second)
            showChangeDialog = false
          },
          colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = PnpWhite),
        ) {
          Text(t("Apply", "लागू करें"))
        }
      },
      dismissButton = {
        TextButton(onClick = { showChangeDialog = false }) {
          Text(t("Cancel", "रद्द करें"), color = PnpGreenDark)
        }
      },
    )
  }

  if (showRollOutDialog) {
    var pointsInput by remember { mutableStateOf("200") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showRollOutDialog = false },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      textContentColor = PnpTextSecondary,
      title = { Text(t("Roll Out Score", "स्कोर रोल आउट करें")) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            t(
              "Available: ${String.format("%,.2f", state.currentScore)} pts (${state.scoreTier})",
              "उपलब्ध: ${String.format("%,.2f", state.currentScore)} अंक (${state.scoreTier})",
            ),
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = pointsInput,
            onValueChange = {
              pointsInput = it
              errorText = null
            },
            label = { Text(t("Points to Roll Out", "रोल आउट करने के लिए अंक")) },
            singleLine = true,
            keyboardOptions =
              androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = KeyboardType.Number
              ),
            isError = errorText != null,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PnpGreen,
                unfocusedBorderColor = PnpGreenBorder,
                focusedLabelColor = PnpGreen,
                unfocusedLabelColor = PnpTextSecondary,
                focusedTextColor = PnpTextPrimary,
                unfocusedTextColor = PnpTextPrimary,
                cursorColor = PnpGreen,
              ),
            modifier = Modifier.fillMaxWidth(),
          )
          val previewVal = pointsInput.toDoubleOrNull()
          if (previewVal != null && previewVal > 0) {
            Text(
              text =
                t(
                  "Estimated Conversion: ${formatInr(previewVal * state.scoreConversionRate)} (Backend settlement required)",
                  "अनुमानित रूपांतरण: ${formatInr(previewVal * state.scoreConversionRate)} (बैकएंड निपटान आवश्यक)",
                ),
              style = MaterialTheme.typography.labelLarge,
              color = PnpGreenDark,
            )
          }
          if (errorText != null) {
            Text(
              localizeRuntimeMessage(errorText!!, LocalAppLanguage.current),
              color = PnpError,
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val pts = pointsInput.toDoubleOrNull()
            when {
              pts == null || pts <= 0.0 -> errorText = "Enter a valid positive point amount."
              pts > state.currentScore -> errorText = "Exceeds current score."
              else -> {
                showRollOutDialog = false
                onRollOutScore(pts)
              }
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = PnpWhite),
        ) {
          Text(t("Log Roll Out", "रोल आउट लॉग करें"))
        }
      },
      dismissButton = {
        TextButton(onClick = { showRollOutDialog = false }) {
          Text(t("Cancel", "रद्द करें"), color = PnpGreenDark)
        }
      },
    )
  }
}

@Composable
private fun ScoreHistoryCard(record: ScoreRecord) {
  PnpCard {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = localizeRuntimeMessage(record.title, LocalAppLanguage.current),
          style = MaterialTheme.typography.titleSmall,
          color = PnpTextPrimary,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = "${t("Date", "दिनांक")}: ${record.date}",
          style = MaterialTheme.typography.bodySmall,
          color = PnpTextSecondary,
        )
        Text(
          text = "${t("Ref", "संदर्भ")}: ${record.reference}",
          style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMono),
          color = PnpTextSecondary,
        )
      }
      Text(
        text =
          if (record.pointsDelta >= 0) "+${String.format("%,.2f", record.pointsDelta)} ${t("pts", "अंक")}"
          else "${String.format("%,.2f", record.pointsDelta)} ${t("pts", "अंक")}",
        style =
          MaterialTheme.typography.titleSmall.copy(
            fontFamily = JetBrainsMono,
            fontWeight = FontWeight.Bold,
          ),
        color = if (record.pointsDelta >= 0) PnpSuccess else PnpError,
      )
    }
  }
}
