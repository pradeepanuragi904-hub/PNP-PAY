package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.OrderStatus
import com.example.model.PnpUiState
import com.example.ui.components.CopyableFieldRow
import com.example.ui.components.DemoBadge
import com.example.ui.components.OrderStatusPill
import com.example.ui.components.PnpCard
import com.example.ui.components.PnpConfirmDialog
import com.example.ui.components.PnpTopBar
import com.example.ui.components.formatCountdown
import com.example.ui.components.formatInr
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.PnpBackground
import com.example.ui.theme.PnpBackgroundSecondary
import com.example.ui.theme.PnpCardWhite
import com.example.ui.theme.PnpError
import com.example.ui.theme.PnpGreen
import com.example.ui.theme.PnpGreenBorder
import com.example.ui.theme.PnpGreenDark
import com.example.ui.theme.PnpGreenLight
import com.example.ui.theme.PnpGreenSoft
import com.example.ui.theme.PnpSuccess
import com.example.ui.theme.PnpSuccessBg
import com.example.ui.theme.PnpTextPrimary
import com.example.ui.theme.PnpTextSecondary

@Composable
fun OrderScreen(
  state: PnpUiState,
  onSelectOrder: (Int) -> Unit,
  onCreateOrder: (Double) -> Unit,
  onAttachReceipt: (String, String?, Boolean) -> Unit,
  onCancelOrder: (String) -> Unit,
  onContinueOrder: (String) -> Unit,
  onShowMessage: (String) -> Unit,
  onBack: (() -> Unit)? = null,
) {
  val order = state.activeOrder
  var showCreateOrderDialog by remember { mutableStateOf(false) }
  var showCancelDialog by remember { mutableStateOf(false) }
  var showContinueDialog by remember { mutableStateOf(false) }
  var showReceiptChooser by remember { mutableStateOf(false) }

  val photoPickerLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
      if (uri != null && order != null) {
        onAttachReceipt(order.orderCode, uri.toString(), true)
        onShowMessage("Preview receipt attached")
      }
    }

  Column(modifier = Modifier.fillMaxSize().background(PnpBackground)) {
    PnpTopBar(
      title = "Order",
      onBack = onBack,
      actions = {
        OutlinedButton(
          onClick = { showCreateOrderDialog = true },
          shape = RoundedCornerShape(10.dp),
          border = BorderStroke(1.dp, PnpGreen),
          colors =
            ButtonDefaults.outlinedButtonColors(
              containerColor = PnpCardWhite,
              contentColor = PnpGreen,
            ),
          modifier = Modifier.height(38.dp).testTag("order_create_new_button"),
          contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
          Spacer(modifier = Modifier.width(4.dp))
          Text("New Order", style = MaterialTheme.typography.labelSmall)
        }
      },
    )

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      if (state.orders.isNotEmpty()) {
        item {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(state.orders) { index, item ->
              val selected = index == state.activeOrderIndex
              FilterChip(
                selected = selected,
                onClick = { onSelectOrder(index) },
                label = { Text(item.orderCode, fontFamily = JetBrainsMono) },
                colors =
                  FilterChipDefaults.filterChipColors(
                    containerColor = PnpCardWhite,
                    labelColor = PnpTextSecondary,
                    selectedContainerColor = PnpGreen,
                    selectedLabelColor = Color.White,
                  ),
                border =
                  FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = PnpGreenBorder,
                    selectedBorderColor = PnpGreen,
                  ),
              )
            }
          }
        }
      }

      if (order == null) {
        item {
          PnpCard {
            Text(
              "No preview orders available.",
              style = MaterialTheme.typography.titleMedium,
              color = PnpTextPrimary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
              onClick = { showCreateOrderDialog = true },
              colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = Color.White),
            ) {
              Text("Create Preview Order")
            }
          }
        }
      } else {
        // Order Hero Card — Green Gradient
        item {
          Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .background(Brush.linearGradient(listOf(PnpGreen, PnpGreenDark)))
                  .padding(18.dp)
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  DemoBadge(text = "PREVIEW ORDER", darkBackdrop = true)
                  Surface(shape = RoundedCornerShape(50), color = PnpCardWhite) {
                    Text(
                      text = order.status.label,
                      style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                      color = PnpGreenDark,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }
                }

                Column {
                  Text(
                    text = "Order Amount",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.88f),
                  )
                  Text(
                    text = formatInr(order.inrAmount),
                    style =
                      MaterialTheme.typography.headlineLarge.copy(
                        fontFamily = JetBrainsMono,
                        fontWeight = FontWeight.Bold,
                      ),
                    color = Color.White,
                  )
                  Text(
                    text = "Ref: ${order.orderCode} • Date: ${order.createdAt}",
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                    color = Color.White.copy(alpha = 0.9f),
                  )
                }

                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = Color.White.copy(alpha = 0.16f),
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                      )
                      Spacer(modifier = Modifier.width(6.dp))
                      Text(
                        text = "Countdown",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                      )
                    }
                    Text(
                      text = formatCountdown(order.expirySecondsRemaining),
                      style =
                        MaterialTheme.typography.titleMedium.copy(
                          fontFamily = JetBrainsMono,
                          fontWeight = FontWeight.Bold,
                        ),
                      color = PnpGreenLight,
                    )
                  }
                }
              }
            }
          }
        }

        // Payment Instructions Card — Soft Green
        item {
          PnpCard(
            containerColor = PnpGreenSoft,
            borderColor = PnpGreenBorder,
          ) {
            Row(verticalAlignment = Alignment.Top) {
              Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = PnpGreenDark,
                modifier = Modifier.size(20.dp),
              )
              Spacer(modifier = Modifier.width(10.dp))
              Column {
                Text(
                  text = "Payment Instructions (Preview Only)",
                  style = MaterialTheme.typography.titleSmall,
                  color = PnpTextPrimary,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = order.instructions,
                  style = MaterialTheme.typography.bodySmall,
                  color = PnpTextSecondary,
                )
              }
            }
          }
        }

        // Payment Method & Payout Information with Copy Buttons
        item {
          PnpCard {
            Text(
              text = "Payment Method & Payout Information",
              style = MaterialTheme.typography.titleMedium,
              color = PnpTextPrimary,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
              CopyableFieldRow(
                label = "Order Reference",
                value = order.orderCode,
                testTag = "copy_order_reference",
                onCopied = onShowMessage,
              )
              CopyableFieldRow(
                label = "Payment Method",
                value = order.paymentType,
                testTag = "copy_payment_type",
                onCopied = onShowMessage,
              )
              CopyableFieldRow(
                label = "Preview Payee Reference",
                value = order.payeeAccount,
                testTag = "copy_payee_account",
                onCopied = onShowMessage,
              )
              CopyableFieldRow(
                label = "Payee Desk",
                value = order.payeeName,
                testTag = "copy_payee_name",
                onCopied = onShowMessage,
              )
              CopyableFieldRow(
                label = "Payout Wallet",
                value = order.payoutWallet,
                testTag = "copy_payout_wallet",
                onCopied = onShowMessage,
              )
              CopyableFieldRow(
                label = "Payout UPI",
                value = order.payoutUpi,
                testTag = "copy_payout_upi",
                onCopied = onShowMessage,
              )
              Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Payment Status",
                  style = MaterialTheme.typography.labelLarge,
                  color = PnpTextSecondary,
                )
                OrderStatusPill(status = order.status)
              }
            }
          }
        }

        // Upload Receipt Interface
        item {
          PnpCard {
            Text(
              text = "Upload Receipt",
              style = MaterialTheme.typography.titleMedium,
              color = PnpTextPrimary,
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (order.voucherUri != null) {
              AsyncImage(
                model = order.voucherUri,
                contentDescription = "Selected receipt image preview",
                contentScale = ContentScale.Crop,
                modifier =
                  Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp)),
              )
              Spacer(modifier = Modifier.height(8.dp))
            } else if (order.hasSampleVoucher) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = PnpSuccessBg,
                border = BorderStroke(1.dp, PnpGreenBorder),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Row(
                  modifier = Modifier.padding(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = PnpSuccess,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                  Text(
                    text = "Sample receipt attached for ${order.orderCode}",
                    style = MaterialTheme.typography.bodySmall,
                    color = PnpGreenDark,
                  )
                }
              }
              Spacer(modifier = Modifier.height(8.dp))
            }

            OutlinedButton(
              onClick = { showReceiptChooser = true },
              enabled =
                order.status != OrderStatus.CANCELLED && order.status != OrderStatus.COMPLETED,
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, PnpGreen),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = PnpCardWhite,
                  contentColor = PnpGreen,
                ),
              modifier = Modifier.fillMaxWidth().height(48.dp).testTag("order_upload_voucher_button"),
            ) {
              Icon(Icons.Default.CloudUpload, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text("Upload Receipt")
            }
          }
        }

        // Cancel & Continue Action Buttons
        item {
          val isTerminal =
            order.status == OrderStatus.CANCELLED || order.status == OrderStatus.COMPLETED
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            OutlinedButton(
              onClick = { showCancelDialog = true },
              enabled = !isTerminal,
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, if (isTerminal) PnpGreenBorder else PnpGreen),
              colors =
                ButtonDefaults.outlinedButtonColors(
                  containerColor = PnpCardWhite,
                  contentColor = PnpGreen,
                ),
              modifier = Modifier.weight(1f).height(50.dp).testTag("order_cancel_button"),
            ) {
              Text("Cancel", style = MaterialTheme.typography.labelLarge)
            }

            Button(
              onClick = { showContinueDialog = true },
              enabled = !isTerminal,
              shape = RoundedCornerShape(14.dp),
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = PnpGreen,
                  contentColor = Color.White,
                ),
              modifier = Modifier.weight(1.4f).height(50.dp).testTag("order_continue_button"),
            ) {
              Text("Continue", style = MaterialTheme.typography.labelLarge)
              Spacer(modifier = Modifier.width(6.dp))
              Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }

  if (showReceiptChooser && order != null) {
    AlertDialog(
      onDismissRequest = { showReceiptChooser = false },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      textContentColor = PnpTextSecondary,
      title = { Text("Upload Preview Receipt") },
      text = {
        Text(
          "Pick an image from your device using Android Photo Picker, or attach a built-in sample preview receipt.",
          style = MaterialTheme.typography.bodySmall,
        )
      },
      confirmButton = {
        Button(
          onClick = {
            showReceiptChooser = false
            photoPickerLauncher.launch(
              PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
          },
          colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = Color.White),
        ) {
          Text("Choose Photo")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = {
            showReceiptChooser = false
            onAttachReceipt(order.orderCode, null, true)
            onShowMessage("Attached sample preview receipt")
          },
          border = BorderStroke(1.dp, PnpGreen),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpGreen),
        ) {
          Text("Use Sample Receipt")
        }
      },
    )
  }

  if (showCancelDialog && order != null) {
    PnpConfirmDialog(
      title = "Cancel Preview Order?",
      message = "Cancel preview order ${order.orderCode} for ${formatInr(order.inrAmount)}?",
      confirmLabel = "Cancel Order",
      isDestructive = true,
      onConfirm = {
        showCancelDialog = false
        onCancelOrder(order.orderCode)
      },
      onDismiss = { showCancelDialog = false },
    )
  }

  if (showContinueDialog && order != null) {
    PnpConfirmDialog(
      title = "Continue to Backend Review",
      message =
        "Move order ${order.orderCode} (${formatInr(order.inrAmount)}) to Pending Backend Review. Actual payment verification requires an authorized payment provider.",
      confirmLabel = "Continue",
      onConfirm = {
        showContinueDialog = false
        onContinueOrder(order.orderCode)
      },
      onDismiss = { showContinueDialog = false },
    )
  }

  if (showCreateOrderDialog) {
    var amountInput by remember { mutableStateOf("200") }
    var inputError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
      onDismissRequest = { showCreateOrderDialog = false },
      containerColor = PnpCardWhite,
      titleContentColor = PnpTextPrimary,
      textContentColor = PnpTextSecondary,
      title = { Text("Create Preview Order") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text(
            "Generate a new preview order with a live 15-minute countdown.",
            style = MaterialTheme.typography.bodySmall,
          )
          OutlinedTextField(
            value = amountInput,
            onValueChange = {
              amountInput = it
              inputError = null
            },
            label = { Text("Order Amount (INR)") },
            singleLine = true,
            colors =
              OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PnpGreen,
                unfocusedBorderColor = PnpGreenBorder,
                focusedContainerColor = PnpBackgroundSecondary,
                unfocusedContainerColor = PnpBackgroundSecondary,
              ),
            keyboardOptions =
              androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = KeyboardType.Number
              ),
            isError = inputError != null,
            modifier = Modifier.fillMaxWidth(),
          )
          if (inputError != null) {
            Text(inputError!!, color = PnpError, style = MaterialTheme.typography.bodySmall)
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val parsed = amountInput.toDoubleOrNull()
            if (parsed == null || parsed < 100.0 || parsed > 50000.0) {
              inputError = "Enter an amount between ₹100 and ₹50,000."
            } else {
              showCreateOrderDialog = false
              onCreateOrder(parsed)
            }
          },
          colors = ButtonDefaults.buttonColors(containerColor = PnpGreen, contentColor = Color.White),
        ) {
          Text("Create")
        }
      },
      dismissButton = {
        OutlinedButton(
          onClick = { showCreateOrderDialog = false },
          border = BorderStroke(1.dp, PnpGreen),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = PnpGreen),
        ) {
          Text("Cancel")
        }
      },
    )
  }
}
