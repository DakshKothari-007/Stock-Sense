package com.simats.stocksense.feature.dashboard.ui

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simats.stocksense.core.components.*
import com.simats.stocksense.core.theme.*
import com.simats.stocksense.core.util.ResponsiveContainer
import com.simats.stocksense.core.util.rememberWindowSizeInfo
import com.simats.stocksense.data.model.StaffAccount
import com.simats.stocksense.feature.dashboard.viewmodel.StaffViewModel

@Composable
fun StaffScreen(
    viewModel: StaffViewModel = viewModel(),
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    var showAddDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<StaffAccount?>(null) }
    var resetPinTarget by remember { mutableStateOf<StaffAccount?>(null) }
    var disableConfirmTarget by remember { mutableStateOf<StaffAccount?>(null) }
    var deleteConfirmTarget by remember { mutableStateOf<StaffAccount?>(null) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.loadStaff(isRefresh = true)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = CreamBackground
    ) {
        val windowInfo = rememberWindowSizeInfo()

        ResponsiveContainer(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
            maxWidth = 640.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = windowInfo.horizontalPadding)
            ) {
                Spacer(modifier = Modifier.height(12.dp))

                BoldTopBar(
                    title = "Staff",
                    subtitle = "${uiState.staffList.size} of ${uiState.maxStaff} accounts",
                    onBackClick = onBackClick,
                    actions = {
                        if (!uiState.isForbidden) {
                            BoldButton(
                                text = "+ Add Staff",
                                onClick = { showAddDialog = true },
                                enabled = uiState.staffList.size < uiState.maxStaff && !uiState.isMutating,
                                containerColor = MainBlue,
                                contentColor = CardWhite,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Info banner
                BoldCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = SoftLightBlue,
                    borderColor = InkDark,
                    borderWidth = 1.5.dp,
                    shadowOffset = 2.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = OnPastelIcon,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Staff sign in on the web app with username and PIN.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = OnPastelInk,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when {
                    uiState.isLoading && uiState.staffList.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = MainBlue,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    uiState.isForbidden -> {
                        BoldCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = SoftPeach,
                            borderColor = InkDark,
                            borderWidth = 2.dp,
                            shadowOffset = 3.dp,
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = null,
                                    tint = OnPastelIcon,
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Only the owner can manage staff.",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = OnPastelInk
                                )
                            }
                        }
                    }

                    uiState.errorMessage != null && uiState.staffList.isEmpty() -> {
                        BoldCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = CardWhite,
                            borderColor = InkDark,
                            borderWidth = 2.dp,
                            shadowOffset = 3.dp,
                            contentPadding = PaddingValues(20.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = uiState.errorMessage ?: "Failed to load staff.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DangerRed
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                BoldButton(
                                    text = "Retry",
                                    onClick = { viewModel.loadStaff(isRefresh = false) },
                                    containerColor = MainBlue,
                                    contentColor = CardWhite
                                )
                            }
                        }
                    }

                    uiState.staffList.isEmpty() -> {
                        BoldCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = CardWhite,
                            borderColor = InkDark,
                            borderWidth = 2.dp,
                            shadowOffset = 3.dp,
                            contentPadding = PaddingValues(24.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(SoftLightBlue)
                                        .border(1.5.dp, InkDark, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Group,
                                        contentDescription = null,
                                        tint = OnPastelIcon,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "No staff yet. Staff can sign in on the web app.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = InkDark
                                )
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(uiState.staffList, key = { it.id }) { member ->
                                StaffMemberCard(
                                    member = member,
                                    enabled = !uiState.isMutating,
                                    onRenameClick = { renameTarget = member },
                                    onResetPinClick = { resetPinTarget = member },
                                    onToggleStatusClick = {
                                        if (member.isActive) {
                                            disableConfirmTarget = member
                                        } else {
                                            viewModel.toggleStaffStatus(
                                                staff = member,
                                                onSuccess = {
                                                    Toast.makeText(
                                                        context,
                                                        "${member.name} enabled",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                },
                                                onError = { err ->
                                                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                                }
                                            )
                                        }
                                    },
                                    onDeleteClick = { deleteConfirmTarget = member }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddStaffDialog(
            isBusy = uiState.isMutating,
            onDismiss = { showAddDialog = false },
            onSubmit = { name, username, pin, onClearAndClose, onError ->
                viewModel.createStaff(
                    rawName = name,
                    rawUsername = username,
                    pin = pin,
                    onSuccess = { created ->
                        onClearAndClose()
                        showAddDialog = false
                        Toast.makeText(
                            context,
                            "${created.name} added",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onError = onError
                )
            }
        )
    }

    renameTarget?.let { target ->
        RenameStaffDialog(
            member = target,
            isBusy = uiState.isMutating,
            onDismiss = { renameTarget = null },
            onSubmit = { newName, onError ->
                viewModel.renameStaff(
                    staffId = target.id,
                    rawName = newName,
                    onSuccess = {
                        renameTarget = null
                        Toast.makeText(context, "Staff renamed", Toast.LENGTH_SHORT).show()
                    },
                    onError = onError
                )
            }
        )
    }

    resetPinTarget?.let { target ->
        ResetStaffPinDialog(
            member = target,
            isBusy = uiState.isMutating,
            onDismiss = { resetPinTarget = null },
            onSubmit = { newPin, onClear, onError ->
                viewModel.resetStaffPin(
                    staffId = target.id,
                    newPin = newPin,
                    onSuccess = {
                        onClear()
                        resetPinTarget = null
                        Toast.makeText(
                            context,
                            "PIN updated for ${target.name}",
                            Toast.LENGTH_SHORT
                        ).show()
                    },
                    onError = onError
                )
            }
        )
    }

    disableConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!uiState.isMutating) disableConfirmTarget = null },
            containerColor = CardWhite,
            title = {
                Text(
                    text = "Disable ${target.name}?",
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            },
            text = {
                Text(
                    text = "@${target.username} will be signed out immediately and cannot log in on the web app until re-enabled.",
                    color = MutedInk
                )
            },
            confirmButton = {
                BoldButton(
                    text = if (uiState.isMutating) "Disabling..." else "Disable",
                    onClick = {
                        viewModel.toggleStaffStatus(
                            staff = target,
                            onSuccess = {
                                disableConfirmTarget = null
                                Toast.makeText(
                                    context,
                                    "${target.name} disabled",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onError = { err ->
                                disableConfirmTarget = null
                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    enabled = !uiState.isMutating,
                    containerColor = DangerRed,
                    contentColor = CardWhite
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { disableConfirmTarget = null },
                    enabled = !uiState.isMutating
                ) {
                    Text("Cancel", color = InkDark, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    deleteConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!uiState.isMutating) deleteConfirmTarget = null },
            containerColor = CardWhite,
            title = {
                Text(
                    text = "Delete ${target.name}?",
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            },
            text = {
                Text(
                    text = "Delete ${target.name}? They will be signed out and cannot log in again. Their past bills will show 'Billed by Owner'. To keep the history, use Disable instead.",
                    color = MutedInk
                )
            },
            confirmButton = {
                BoldButton(
                    text = if (uiState.isMutating) "Deleting..." else "Delete",
                    onClick = {
                        viewModel.deleteStaff(
                            staffId = target.id,
                            onSuccess = {
                                deleteConfirmTarget = null
                                Toast.makeText(
                                    context,
                                    "${target.name} deleted",
                                    Toast.LENGTH_SHORT
                                ).show()
                            },
                            onError = { err ->
                                deleteConfirmTarget = null
                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    enabled = !uiState.isMutating,
                    containerColor = DangerRed,
                    contentColor = CardWhite
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteConfirmTarget = null },
                    enabled = !uiState.isMutating
                ) {
                    Text("Cancel", color = InkDark, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun StaffMemberCard(
    member: StaffAccount,
    enabled: Boolean,
    onRenameClick: () -> Unit,
    onResetPinClick: () -> Unit,
    onToggleStatusClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val badgeBg = if (member.isActive) SoftLightBlue else SoftPeach
    val badgeText = if (member.isActive) "Active" else "Disabled"

    BoldCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = CardWhite,
        borderColor = InkDark,
        borderWidth = 2.dp,
        shadowOffset = 3.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "@${member.username}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MutedInk
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(badgeBg)
                        .border(1.5.dp, InkDark, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = OnPastelInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Last login: ${member.lastLoginAt?.takeIf { it.isNotBlank() } ?: "Never"}",
                style = MaterialTheme.typography.bodySmall,
                color = MutedInk,
                fontSize = 12.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onRenameClick,
                    enabled = enabled,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, InkDark),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        tint = InkDark,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Rename",
                        color = InkDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onResetPinClick,
                    enabled = enabled,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, InkDark),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Key,
                        contentDescription = null,
                        tint = InkDark,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Reset PIN",
                        color = InkDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                OutlinedButton(
                    onClick = onToggleStatusClick,
                    enabled = enabled,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, if (member.isActive) DangerRed else InkDark),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = if (member.isActive) "Disable" else "Enable",
                        color = if (member.isActive) DangerRed else InkDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onDeleteClick,
                enabled = enabled,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.5.dp, DangerRed),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = DangerRed,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Delete",
                    color = DangerRed,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun AddStaffDialog(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        username: String,
        pin: String,
        onClearAndClose: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var pin by remember { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = {
            if (!isBusy) {
                pin = ""
                onDismiss()
            }
        },
        containerColor = CardWhite,
        title = {
            Text(
                text = "Add Staff Member",
                fontWeight = FontWeight.Bold,
                color = InkDark
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("Full Name") },
                    singleLine = true,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { raw ->
                        username = raw.lowercase().filter { c ->
                            c in 'a'..'z' || c in '0'..'9' || c == '.' || c == '_'
                        }.take(20)
                        errorMsg = null
                    },
                    label = { Text("Username (3-20 chars: a-z, 0-9, . or _)") },
                    singleLine = true,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        pin = raw.filter { it.isDigit() }.take(6)
                        errorMsg = null
                    },
                    label = { Text("6-Digit PIN") },
                    singleLine = true,
                    enabled = !isBusy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                imageVector = if (showPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPin) "Hide PIN" else "Show PIN"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        color = DangerRed,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            BoldButton(
                text = if (isBusy) "Saving..." else "Create",
                onClick = {
                    onSubmit(
                        name,
                        username,
                        pin,
                        {
                            name = ""
                            username = ""
                            pin = ""
                        },
                        { err -> errorMsg = err }
                    )
                },
                enabled = !isBusy,
                containerColor = MainBlue,
                contentColor = CardWhite
            )
        },
        dismissButton = {
            TextButton(
                onClick = {
                    pin = ""
                    onDismiss()
                },
                enabled = !isBusy
            ) {
                Text("Cancel", color = InkDark, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun RenameStaffDialog(
    member: StaffAccount,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (newName: String, onError: (String) -> Unit) -> Unit
) {
    var name by remember(member.id) { mutableStateOf(member.name) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        containerColor = CardWhite,
        title = {
            Text(
                text = "Rename @${member.username}",
                fontWeight = FontWeight.Bold,
                color = InkDark
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        errorMsg = null
                    },
                    label = { Text("Staff Name") },
                    singleLine = true,
                    enabled = !isBusy,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        color = DangerRed,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            BoldButton(
                text = if (isBusy) "Saving..." else "Save",
                onClick = { onSubmit(name) { err -> errorMsg = err } },
                enabled = !isBusy,
                containerColor = MainBlue,
                contentColor = CardWhite
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isBusy) {
                Text("Cancel", color = InkDark, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun ResetStaffPinDialog(
    member: StaffAccount,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (newPin: String, onClear: () -> Unit, onError: (String) -> Unit) -> Unit
) {
    var pin by remember(member.id) { mutableStateOf("") }
    var showPin by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = {
            if (!isBusy) {
                pin = ""
                onDismiss()
            }
        },
        containerColor = CardWhite,
        title = {
            Text(
                text = "Reset PIN for ${member.name}",
                fontWeight = FontWeight.Bold,
                color = InkDark
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        pin = raw.filter { it.isDigit() }.take(6)
                        errorMsg = null
                    },
                    label = { Text("New 6-Digit PIN") },
                    singleLine = true,
                    enabled = !isBusy,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    visualTransformation = if (showPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPin = !showPin }) {
                            Icon(
                                imageVector = if (showPin) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPin) "Hide PIN" else "Show PIN"
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        color = DangerRed,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            BoldButton(
                text = if (isBusy) "Saving..." else "Reset PIN",
                onClick = {
                    onSubmit(
                        pin,
                        { pin = "" },
                        { err -> errorMsg = err }
                    )
                },
                enabled = !isBusy,
                containerColor = MainBlue,
                contentColor = CardWhite
            )
        },
        dismissButton = {
            TextButton(
                onClick = {
                    pin = ""
                    onDismiss()
                },
                enabled = !isBusy
            ) {
                Text("Cancel", color = InkDark, fontWeight = FontWeight.Bold)
            }
        }
    )
}
