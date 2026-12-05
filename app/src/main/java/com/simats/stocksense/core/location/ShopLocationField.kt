package com.simats.stocksense.core.location

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.simats.stocksense.core.theme.CardWhite
import com.simats.stocksense.core.theme.InkDark
import com.simats.stocksense.core.theme.MutedInk
import kotlinx.coroutines.launch

@Composable
fun ShopLocationFieldWithPicker(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    containerColor: Color = CardWhite
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showExplainDialog by remember { mutableStateOf(false) }
    var isDetecting by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    fun runLocationLookup() {
        isDetecting = true
        statusMessage = null
        scope.launch {
            val result = ShopLocationHelper.detectAreaAndCity(context)
            result.fold(
                onSuccess = { areaCity ->
                    onValueChange(areaCity)
                },
                onFailure = { err ->
                    statusMessage = err.message ?: "Could not detect location. Please type it manually."
                }
            )
            isDetecting = false
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            runLocationLookup()
        } else {
            statusMessage = "Location permission was denied. You can type your area and city manually."
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {
                onValueChange(it)
                statusMessage = null
            },
            label = label?.let { { Text(it) } },
            placeholder = {
                Text(
                    text = "Area, City",
                    color = MutedInk.copy(alpha = 0.65f),
                    fontSize = 14.sp
                )
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = containerColor,
                unfocusedContainerColor = containerColor,
                focusedBorderColor = InkDark,
                unfocusedBorderColor = InkDark,
                focusedTextColor = InkDark,
                unfocusedTextColor = InkDark,
                cursorColor = InkDark
            )
        )

        OutlinedButton(
            onClick = {
                statusMessage = null
                showExplainDialog = true
            },
            enabled = !isDetecting,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.5.dp, InkDark),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = containerColor,
                contentColor = InkDark
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isDetecting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = InkDark
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isDetecting) "Getting location..." else "Use my current location",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        statusMessage?.let { msg ->
            Text(
                text = msg,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp
            )
        }
    }

    if (showExplainDialog) {
        AlertDialog(
            onDismissRequest = { showExplainDialog = false },
            containerColor = CardWhite,
            title = {
                Text(
                    text = "Use approximate location?",
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            },
            text = {
                Text(
                    text = "StockSense will ask your device for your approximate location once, to fill in your area and city. Your coordinates are not saved.",
                    color = InkDark,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showExplainDialog = false
                        if (ShopLocationHelper.hasCoarsePermission(context)) {
                            runLocationLookup()
                        } else {
                            permissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    }
                ) {
                    Text("Allow", fontWeight = FontWeight.Bold, color = InkDark)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExplainDialog = false }) {
                    Text("Type manually", color = MutedInk)
                }
            }
        )
    }
}
