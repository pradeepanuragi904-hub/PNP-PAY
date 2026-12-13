package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.IndianBankCategory
import com.example.model.IndianBankEntry
import com.example.model.searchIndianBanks
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.localizeRuntimeMessage
import com.example.ui.i18n.localizedLabel
import com.example.ui.i18n.t
import com.example.ui.theme.BlackCard
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpWhite
import com.example.ui.theme.RedBorder
import com.example.ui.theme.TurqBorder
import com.example.ui.theme.TurqCardWhite
import com.example.ui.theme.TurqDeep
import com.example.ui.theme.TurqPrimary
import com.example.ui.theme.TurqSoft
import com.example.ui.theme.TurqTextPrimary
import com.example.ui.theme.TurqTextSecondary

@Composable
fun IndianBankPickerDialog(
  title: String,
  currentBankName: String,
  customBankNames: List<String>,
  allowSelection: Boolean,
  allowAddNewBank: Boolean,
  onSelectBank: (bankName: String, isNewCustomBank: Boolean, categoryLabel: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var searchQuery by remember { mutableStateOf("") }
  var selectedCategory by remember { mutableStateOf<IndianBankCategory?>(null) }
  var showAddBankForm by remember { mutableStateOf(false) }
  var newBankInput by remember { mutableStateOf("") }
  var newBankCategory by remember { mutableStateOf(IndianBankCategory.COOPERATIVE) }
  var addBankError by remember { mutableStateOf<String?>(null) }

  val results =
    remember(searchQuery, customBankNames, selectedCategory) {
      searchIndianBanks(
        query = searchQuery,
        customBankNames = customBankNames,
        categoryFilter = selectedCategory,
      )
    }

  Dialog(
    onDismissRequest = onDismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      shape = RoundedCornerShape(20.dp),
      color = Color.White,
      border = BorderStroke(1.dp, TurqBorder),
      shadowElevation = 8.dp,
      modifier = Modifier.fillMaxWidth(0.94f).heightIn(max = 640.dp),
    ) {
      Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f),
          ) {
            Icon(
              imageVector = Icons.Default.AccountBalance,
              contentDescription = null,
              tint = TurqPrimary,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = title,
              style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              color = TurqTextPrimary,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(48.dp).testTag("bank_picker_close_button"),
          ) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = t("Close bank search", "बैंक खोज बंद करें"),
              tint = TurqTextSecondary,
            )
          }
        }

        if (currentBankName.isNotBlank()) {
          Text(
            text = t("Current Bank: $currentBankName", "वर्तमान बैंक: $currentBankName"),
            style = MaterialTheme.typography.labelMedium,
            color = TurqDeep,
            modifier = Modifier.padding(bottom = 8.dp),
          )
        }

        OutlinedTextField(
          value = searchQuery,
          onValueChange = { searchQuery = it },
          label = { Text(t("Search Indian Bank (e.g. SBI, PNB, UPGB, AU, Saraswat)", "भारतीय बैंक खोजें (जैसे SBI, PNB, UPGB, AU, सारस्वत)")) },
          leadingIcon = {
            Icon(
              imageVector = Icons.Default.Search,
              contentDescription = t("Search banks", "बैंक खोजें"),
              tint = TurqPrimary,
            )
          },
          trailingIcon = {
            if (searchQuery.isNotEmpty()) {
              IconButton(onClick = { searchQuery = "" }) {
                Icon(Icons.Default.Close, contentDescription = t("Clear search", "खोज साफ़ करें"), tint = TurqTextSecondary)
              }
            }
          },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("bank_picker_search_input"),
          colors =
            OutlinedTextFieldDefaults.colors(
              focusedBorderColor = TurqPrimary,
              unfocusedBorderColor = TurqBorder,
              focusedTextColor = TurqTextPrimary,
              unfocusedTextColor = TurqTextPrimary,
            ),
        )

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          contentPadding = PaddingValues(vertical = 2.dp),
        ) {
          item {
            FilterChip(
              selected = selectedCategory == null,
              onClick = { selectedCategory = null },
              label = { Text(t("All Banks", "सभी बैंक")) },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = TurqCardWhite,
                  selectedContainerColor = TurqPrimary,
                  labelColor = TurqTextPrimary,
                  selectedLabelColor = PnpWhite,
                ),
            )
          }
          items(IndianBankCategory.entries) { cat ->
            val selected = selectedCategory == cat
            FilterChip(
              selected = selected,
              onClick = { selectedCategory = if (selected) null else cat },
              label = { Text(cat.localizedLabel()) },
              colors =
                FilterChipDefaults.filterChipColors(
                  containerColor = TurqCardWhite,
                  selectedContainerColor = TurqPrimary,
                  labelColor = TurqTextPrimary,
                  selectedLabelColor = PnpWhite,
                ),
            )
          }
        }

        if (allowAddNewBank) {
          Spacer(modifier = Modifier.height(6.dp))
          if (!showAddBankForm) {
            OutlinedButton(
              onClick = {
                showAddBankForm = true
                if (newBankInput.isBlank() && searchQuery.trim().length >= 2) {
                  newBankInput = searchQuery.trim()
                }
                addBankError = null
              },
              border = BorderStroke(1.2.dp, RedBorder),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = BlackCard,
                  contentColor = Color.White,
                ),
              modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("admin_add_new_bank_toggle"),
            ) {
              Icon(Icons.Default.Add, contentDescription = t("Add New Bank", "नया बैंक जोड़ें"), modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(t("Add New Bank", "नया बैंक जोड़ें"), fontWeight = FontWeight.SemiBold)
            }
          } else {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = TurqSoft,
              border = BorderStroke(1.dp, TurqBorder),
              modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                  text = t("Authorized Admin: Add New Bank", "अधिकृत एडमिन: नया बैंक जोड़ें"),
                  style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                  color = TurqDeep,
                )
                OutlinedTextField(
                  value = newBankInput,
                  onValueChange = {
                    newBankInput = it
                    addBankError = null
                  },
                  label = { Text(t("Official Bank Name", "आधिकारिक बैंक का नाम")) },
                  singleLine = true,
                  modifier = Modifier.fillMaxWidth().testTag("admin_new_bank_name_input"),
                  colors =
                    OutlinedTextFieldDefaults.colors(
                      focusedBorderColor = TurqPrimary,
                      unfocusedBorderColor = TurqBorder,
                    ),
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                  items(IndianBankCategory.entries) { cat ->
                    FilterChip(
                      selected = newBankCategory == cat,
                      onClick = { newBankCategory = cat },
                      label = { Text(cat.localizedLabel()) },
                      colors =
                        FilterChipDefaults.filterChipColors(
                          containerColor = Color.White,
                          selectedContainerColor = TurqPrimary,
                          labelColor = TurqTextPrimary,
                          selectedLabelColor = PnpWhite,
                        ),
                    )
                  }
                }
                addBankError?.let { err ->
                  Text(text = localizeRuntimeMessage(err, LocalAppLanguage.current), style = MaterialTheme.typography.bodySmall, color = PnpError)
                }
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  OutlinedButton(
                    onClick = { showAddBankForm = false },
                    border = BorderStroke(1.2.dp, RedBorder),
                    colors =
                      ButtonDefaults.outlinedButtonColors(
                        containerColor = BlackCard,
                        contentColor = Color.White,
                      ),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                  ) {
                    Text(t("Cancel", "रद्द करें"))
                  }
                  Button(
                    onClick = {
                      val clean = newBankInput.trim()
                      if (clean.length < 2) {
                        addBankError = "Enter a valid Indian bank name (minimum 2 characters)."
                      } else {
                        onSelectBank(clean, true, newBankCategory.label)
                      }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TurqPrimary, contentColor = PnpWhite),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("admin_save_new_bank_button"),
                  ) {
                    Text(t("Save & Select", "सहेजें और चुनें"))
                  }
                }
              }
            }
          }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = TurqBorder)
        Spacer(modifier = Modifier.height(6.dp))

        if (results.isEmpty()) {
          Box(
            modifier =
              Modifier
                .fillMaxWidth()
                .height(160.dp)
                .testTag("bank_picker_empty_state"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = t("No bank found", "कोई बैंक नहीं मिला"),
              style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
              color = TurqTextSecondary,
            )
          }
        } else {
          LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            items(results, key = { "${it.category.name}_${it.name}" }) { entry ->
              BankDirectoryRow(
                entry = entry,
                isSelected = entry.name.equals(currentBankName.trim(), ignoreCase = true),
                allowSelection = allowSelection,
                onClick = {
                  if (allowSelection) {
                    onSelectBank(entry.name, false, entry.category.label)
                  }
                },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun BankDirectoryRow(
  entry: IndianBankEntry,
  isSelected: Boolean,
  allowSelection: Boolean,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = if (isSelected) TurqSoft else TurqCardWhite,
    border = BorderStroke(1.dp, if (isSelected) TurqPrimary else TurqBorder),
    modifier =
      Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
        .then(if (allowSelection) Modifier.clickable(onClick = onClick) else Modifier)
        .testTag("bank_directory_item_${entry.name}"),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = entry.name,
          style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
          color = if (isSelected) TurqDeep else TurqTextPrimary,
        )
        Text(
          text = entry.category.localizedLabel(),
          style = MaterialTheme.typography.labelSmall,
          color = TurqTextSecondary,
        )
      }
      if (isSelected) {
        Icon(
          imageVector = Icons.Default.CheckCircle,
          contentDescription = t("Selected bank", "चयनित बैंक"),
          tint = TurqPrimary,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }
}
