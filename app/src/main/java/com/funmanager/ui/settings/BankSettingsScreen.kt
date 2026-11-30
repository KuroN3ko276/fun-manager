package com.funmanager.ui.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.funmanager.R
import com.funmanager.data.Wallet
import com.funmanager.ui.components.GlassCard
import com.funmanager.ui.components.WalletPicker
import com.funmanager.ui.theme.FunManagerTheme
import com.funmanager.ui.theme.IncomeColor
import com.funmanager.ui.theme.WarningColor

@Composable
fun BankSettingsRoute(onBack: () -> Unit, viewModel: BankSettingsViewModel = viewModel(factory = BankSettingsViewModel.Factory)) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    var listenerEnabled by remember { mutableStateOf(viewModel.listenerEnabled()) }
    var notificationsAllowed by remember { mutableStateOf(NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    // Quay lại từ cài đặt hệ thống thì đọc lại trạng thái quyền.
    LifecycleResumeEffect(Unit) {
        listenerEnabled = viewModel.listenerEnabled()
        notificationsAllowed = NotificationManagerCompat.from(context).areNotificationsEnabled()
        onPauseOrDispose {}
    }
    BankSettingsScreen(
        state = state,
        listenerEnabled = listenerEnabled,
        notificationsAllowed = notificationsAllowed,
        onBack = onBack,
        onOpenListenerSettings = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
        onOpenNotificationSettings = {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
            )
        },
        onWalletChange = viewModel::setWallet,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BankSettingsScreen(
    state: BankSettingsUiState,
    listenerEnabled: Boolean,
    notificationsAllowed: Boolean,
    onBack: () -> Unit,
    onOpenListenerSettings: () -> Unit,
    onOpenNotificationSettings: () -> Unit,
    onWalletChange: (Long) -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.bank_settings)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
                },
            )
        },
        contentWindowInsets = WindowInsets(0),
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(stringResource(R.string.bank_intro), style = MaterialTheme.typography.bodyMedium)
            GlassCard(Modifier.fillMaxWidth(), strong = !listenerEnabled) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (listenerEnabled) Icons.Filled.CheckCircle else Icons.Filled.Error,
                            contentDescription = null,
                            tint = if (listenerEnabled) IncomeColor else WarningColor,
                        )
                        Text(
                            stringResource(if (listenerEnabled) R.string.bank_access_on else R.string.bank_access_off),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.padding(start = 10.dp),
                        )
                    }
                    if (!listenerEnabled) {
                        Text(
                            stringResource(R.string.bank_access_howto),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(onClick = onOpenListenerSettings) {
                        Text(stringResource(if (listenerEnabled) R.string.bank_access_manage else R.string.bank_access_grant))
                    }
                }
            }
            if (listenerEnabled && !notificationsAllowed) {
                GlassCard(Modifier.fillMaxWidth(), strong = true) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(stringResource(R.string.bank_notifications_off), color = WarningColor)
                        OutlinedButton(onClick = onOpenNotificationSettings) { Text(stringResource(R.string.reminder_open_settings)) }
                    }
                }
            }
            GlassCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp)) {
                    WalletPicker(state.wallets, state.walletId, onWalletChange, title = stringResource(R.string.bank_wallet))
                }
            }
            Text(
                stringResource(R.string.bank_privacy_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun BankSettingsScreenPreview() {
    val wallets = listOf(
        Wallet(1, "Tiền mặt", "cash", 0xFF66BB6A),
        Wallet(2, "VietinBank", "bank", 0xFF1565C0),
    )
    FunManagerTheme {
        BankSettingsScreen(
            state = BankSettingsUiState(wallets, walletId = 2),
            listenerEnabled = false,
            notificationsAllowed = true,
            onBack = {},
            onOpenListenerSettings = {},
            onOpenNotificationSettings = {},
            onWalletChange = {},
        )
    }
}
