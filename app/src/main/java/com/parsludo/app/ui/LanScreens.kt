package com.parsludo.app.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.parsludo.app.R
import com.parsludo.app.game.LanUiState
import com.parsludo.app.game.LanViewModel
import com.parsludo.app.game.Screen
import com.parsludo.app.net.LanError
import com.parsludo.app.net.LanPlayer
import com.parsludo.app.net.LanRoom
import com.parsludo.app.ui.theme.Palette
import com.parsludo.core.PlayerColor
import kotlinx.coroutines.delay

@Composable
private fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = Palette.Cream,
    unfocusedTextColor = Palette.Cream,
    focusedBorderColor = Palette.Gold,
    unfocusedBorderColor = Palette.GoldDeep.copy(alpha = 0.6f),
    focusedLabelColor = Palette.GoldLight,
    unfocusedLabelColor = Palette.Muted,
    cursorColor = Palette.Gold,
    focusedContainerColor = Color.Black.copy(alpha = 0.18f),
    unfocusedContainerColor = Color.Black.copy(alpha = 0.14f)
)

/** Opens the system hotspot screen; Android gives no API to toggle it silently. */
fun openHotspotSettings(context: Context) {
    val candidates = listOf(
        "android.settings.TETHER_SETTINGS",
        Settings.ACTION_WIRELESS_SETTINGS
    )
    for (action in candidates) {
        try {
            context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return
        } catch (error: Exception) {
            // Try the next one.
        }
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }
}

@Composable
fun LanHomeScreen(lan: LanUiState, vm: LanViewModel, onBack: () -> Unit, onNavigate: (Screen) -> Unit) {
    FeltBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            ScreenHeader(title = stringResource(R.string.lan_title), onBack = onBack)

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
            ) {
                OrnatePlate(
                    title = stringResource(R.string.lan_offline_title),
                    subtitle = stringResource(R.string.lan_offline_sub)
                )

                Spacer(Modifier.height(18.dp))
                OutlinedTextField(
                    value = lan.myName,
                    onValueChange = vm::setMyName,
                    label = { Text(stringResource(R.string.lan_name)) },
                    singleLine = true,
                    colors = fieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(16.dp))
                WoodPanel {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.ic_wifi), null, tint = Palette.Gold, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.lan_no_internet),
                            style = MaterialTheme.typography.bodySmall,
                            color = Palette.Cream.copy(alpha = 0.85f)
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                GoldButton(
                    text = stringResource(R.string.lan_host),
                    onClick = { onNavigate(Screen.LAN_HOST) },
                    height = 62
                )
                Spacer(Modifier.height(12.dp))
                WoodButton(
                    text = stringResource(R.string.lan_join),
                    onClick = {
                        vm.startScan()
                        onNavigate(Screen.LAN_JOIN)
                    },
                    height = 62
                )

                Spacer(Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.lan_host_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.Muted
                )
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
fun HostLobbyScreen(lan: LanUiState, vm: LanViewModel, onBack: () -> Unit) {
    val context = LocalContext.current

    FeltBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            ScreenHeader(title = stringResource(R.string.lan_host_title), onBack = onBack)

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                OrnatePlate(
                    title = lan.roomName.ifBlank { stringResource(R.string.lan_room_default) },
                    subtitle = stringResource(R.string.lan_host_sub)
                )

                Spacer(Modifier.height(14.dp))
                if (!lan.hosting) {
                    SetupHostCard(lan, vm)
                } else {
                    RoomCard(lan, vm, onOpenSettings = { openHotspotSettings(context) })
                }

                Spacer(Modifier.height(14.dp))
                PlayersCard(lan)

                if (lan.devices.isNotEmpty() && lan.players.size < lan.seatCount) {
                    Spacer(Modifier.height(14.dp))
                    InviteCard(lan)
                }

                Spacer(Modifier.height(18.dp))
            }

            Column(Modifier.padding(horizontal = 16.dp)) {
                GoldButton(
                    text = if (lan.players.size >= 2) {
                        stringResource(R.string.lan_start)
                    } else {
                        stringResource(R.string.lan_waiting_players)
                    },
                    enabled = lan.hosting && (lan.players.size >= 2 || lan.fillBots) && lan.players.size >= 1,
                    onClick = vm::startGame
                )
                Spacer(Modifier.height(8.dp))
                WoodButton(
                    text = stringResource(R.string.lan_stop),
                    onClick = {
                        vm.stopHost()
                        onBack()
                    },
                    height = 48
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun SetupHostCard(lan: LanUiState, vm: LanViewModel) {
    WoodPanel {
        Column {
            Text(
                stringResource(R.string.lan_room_settings),
                style = MaterialTheme.typography.titleSmall,
                color = Palette.GoldLight
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = lan.roomName,
                onValueChange = vm::setRoomName,
                label = { Text(stringResource(R.string.lan_room_name)) },
                singleLine = true,
                colors = fieldColors(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.lan_seats),
                style = MaterialTheme.typography.labelMedium,
                color = Palette.Muted
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (2..4).forEach { count ->
                    SeatChip(
                        label = count.uiDigits(),
                        selected = lan.seatCount == count,
                        onClick = { vm.setSeatCount(count) }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.lan_pin_enabled),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.Cream
                    )
                    Text(
                        stringResource(R.string.lan_pin_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.Muted
                    )
                }
                Switch(
                    checked = lan.pinEnabled,
                    onCheckedChange = vm::setPinEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF2A1B05),
                        checkedTrackColor = Palette.Gold,
                        uncheckedThumbColor = Palette.Cream,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.12f)
                    )
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.lan_bots_fill),
                        style = MaterialTheme.typography.bodyMedium,
                        color = Palette.Cream
                    )
                    Text(
                        stringResource(R.string.lan_bots_fill_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.Muted
                    )
                }
                Switch(
                    checked = lan.fillBots,
                    onCheckedChange = vm::setFillBots,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color(0xFF2A1B05),
                        checkedTrackColor = Palette.Gold,
                        uncheckedThumbColor = Palette.Cream,
                        uncheckedTrackColor = Color.White.copy(alpha = 0.12f)
                    )
                )
            }
            Spacer(Modifier.height(6.dp))
            GoldButton(
                text = stringResource(R.string.lan_create_room),
                onClick = vm::host,
                height = 50
            )
        }
    }
}

@Composable
private fun RoomCard(lan: LanUiState, vm: LanViewModel, onOpenSettings: () -> Unit) {
    WoodPanel {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_wifi), null, tint = Palette.Gold, modifier = Modifier.size(22.dp))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.lan_hotspot_on),
                        style = MaterialTheme.typography.titleSmall,
                        color = Palette.GoldLight
                    )
                    Text(
                        lan.localAddress ?: stringResource(R.string.lan_address_unknown),
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.Muted
                    )
                }
                TextButton(onClick = onOpenSettings) {
                    Text(stringResource(R.string.lan_open_settings))
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Lock, null, tint = Palette.Gold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    stringResource(R.string.lan_pin_label),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Palette.Cream
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = if (lan.pin.isBlank()) "—" else lan.pin,
                    style = MaterialTheme.typography.titleLarge,
                    color = Palette.Gold,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 6.sp
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { vm.host() }) {
                    Icon(Icons.Filled.Refresh, null, tint = Palette.GoldLight)
                }
            }
            Text(
                stringResource(R.string.lan_pin_share),
                style = MaterialTheme.typography.bodySmall,
                color = Palette.Muted
            )

            if (lan.invite != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = Palette.Gold.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Person, null, tint = Palette.Gold, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.lan_joined, lan.invite ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = Palette.Cream,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = vm::dismissInvite) {
                            Text(stringResource(R.string.lan_close))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InviteCard(lan: LanUiState) {
    WoodPanel {
        Column {
            Text(
                stringResource(R.string.lan_devices_title),
                style = MaterialTheme.typography.titleSmall,
                color = Palette.GoldLight
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.lan_devices_body),
                style = MaterialTheme.typography.bodySmall,
                color = Palette.Muted
            )
            Spacer(Modifier.height(8.dp))
            lan.devices.take(4).forEach { device ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(8.dp)
                            .background(Palette.Green, RoundedCornerShape(50))
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = device,
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.Cream.copy(alpha = 0.9f)
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayersCard(lan: LanUiState) {
    WoodPanel {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.lan_players),
                    style = MaterialTheme.typography.titleSmall,
                    color = Palette.GoldLight,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${lan.players.size.uiDigits()}/${lan.seatCount.uiDigits()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Palette.Muted
                )
            }
            Spacer(Modifier.height(8.dp))
            lan.players.forEach { player ->
                PlayerRow(player)
                Spacer(Modifier.height(6.dp))
            }
            repeat(lan.seatCount - lan.players.size) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(22.dp)
                            .background(Color.White.copy(alpha = 0.07f), RoundedCornerShape(50))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        stringResource(R.string.lan_waiting_seat),
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.Muted
                    )
                }
            }
        }
    }
}

@Composable
private fun PlayerRow(player: LanPlayer) {
    val color = PlayerColor.of(player.colorIndex)
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ColorDot(color, 18)
        Spacer(Modifier.width(10.dp))
        Text(
            text = player.name,
            style = MaterialTheme.typography.bodyMedium,
            color = Palette.Cream,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = when {
                player.isHost -> stringResource(R.string.lan_badge_host)
                player.isBot -> stringResource(R.string.lan_badge_bot)
                else -> stringResource(R.string.lan_badge_guest)
            },
            style = MaterialTheme.typography.labelSmall,
            color = if (player.isBot) Palette.Muted else Palette.GoldLight
        )
    }
}

@Composable
private fun SeatChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) Palette.Gold else Color.White.copy(alpha = 0.08f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) Color(0xFF2A1B05) else Palette.Cream,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
        )
    }
}

@Composable
fun JoinScreen(lan: LanUiState, vm: LanViewModel, onBack: () -> Unit) {
    var showPin by remember { mutableStateOf(false) }

    LaunchedEffect(lan.pendingRoom) {
        showPin = lan.pendingRoom != null
    }

    FeltBackground {
        Column(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
        ) {
            ScreenHeader(
                title = stringResource(R.string.lan_join_title),
                onBack = {
                    vm.stopScan()
                    onBack()
                }
            )

            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp)
            ) {
                OrnatePlate(
                    title = stringResource(R.string.lan_nearby),
                    subtitle = stringResource(R.string.lan_nearby_sub)
                )

                Spacer(Modifier.height(12.dp))
                if (lan.connecting) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Palette.Gold
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.lan_connecting),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.Cream
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (lan.myColor != null && !lan.connecting) {
                    WoodPanel {
                        Text(
                            text = stringResource(R.string.lan_waiting_host),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.GoldLight
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }

                if (lan.rooms.isEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = Palette.Gold
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.lan_scanning),
                            style = MaterialTheme.typography.bodySmall,
                            color = Palette.Muted
                        )
                    }
                }

                lan.rooms.forEach { room ->
                    RoomRow(room) { vm.chooseRoom(room) }
                    Spacer(Modifier.height(10.dp))
                }

                Spacer(Modifier.height(14.dp))
                WoodPanel {
                    Column {
                        Text(
                            stringResource(R.string.lan_manual_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = Palette.GoldLight
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            stringResource(R.string.lan_manual_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = Palette.Muted
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = lan.manualIp,
                            onValueChange = vm::setManualIp,
                            label = { Text(stringResource(R.string.lan_manual_ip)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = fieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        GoldButton(
                            text = stringResource(R.string.lan_connect),
                            onClick = vm::connectManual,
                            height = 48
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                WoodButton(
                    text = stringResource(R.string.lan_rescan),
                    onClick = {
                        vm.stopScan()
                        vm.startScan()
                    },
                    height = 46
                )
                Spacer(Modifier.height(18.dp))
            }
        }
    }

    if (showPin) {
        AlertDialog(
            onDismissRequest = {
                showPin = false
                vm.cancelPendingRoom()
            },
            title = { Text(stringResource(R.string.lan_pin_dialog_title)) },
            text = {
                Column {
                    Text(stringResource(R.string.lan_pin_dialog_body))
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = lan.pin,
                        onValueChange = vm::setPin,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPin = false
                        vm.confirmPin()
                    },
                    enabled = lan.pin.length == 4
                ) { Text(stringResource(R.string.lan_join_room)) }
            },
            dismissButton = {
                TextButton(onClick = {
                    showPin = false
                    vm.cancelPendingRoom()
                }) { Text(stringResource(R.string.lan_cancel)) }
            }
        )
    }
}

@Composable
private fun RoomRow(room: LanRoom, onClick: () -> Unit) {
    Surface(
        color = Palette.PanelLight.copy(alpha = 0.9f),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .background(Palette.Gold.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Search, null, tint = Palette.Gold, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = room.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = Palette.Cream
                )
                Text(
                    text = room.hostAddress + " · " +
                        room.players.uiDigits() + "/" + room.maxPlayers.uiDigits(),
                    style = MaterialTheme.typography.bodySmall,
                    color = Palette.Muted
                )
            }
            if (room.pinRequired) {
                Icon(Icons.Filled.Lock, null, tint = Palette.GoldLight, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
fun LanErrorDialog(error: LanError?, onDismiss: () -> Unit) {
    if (error == null || error == LanError.NONE) return
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.lan_error_title)) },
        text = { Text(stringResource(lanErrorRes(error))) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.lan_close)) }
        }
    )
}

private fun lanErrorRes(error: LanError): Int = when (error) {
    LanError.ROOM_FULL -> R.string.lan_error_full
    LanError.WRONG_PIN -> R.string.lan_error_pin
    LanError.VERSION -> R.string.lan_error_version
    LanError.ALREADY_STARTED -> R.string.lan_error_started
    LanError.BAD_NAME -> R.string.lan_error_name
    LanError.CONNECTION_LOST -> R.string.lan_error_lost
    LanError.SERVER_STOPPED -> R.string.lan_error_server
    else -> R.string.lan_error_connect
}
