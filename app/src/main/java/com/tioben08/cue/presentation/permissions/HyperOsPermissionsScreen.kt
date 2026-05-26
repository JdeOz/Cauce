package com.tioben08.cue.presentation.permissions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tioben08.cue.domain.permissions.HyperOsPermissionsState
import com.tioben08.cue.domain.permissions.MissingPermission

@Composable
fun HyperOsPermissionsScreen(
    modifier: Modifier = Modifier,
    viewModel: HyperOsPermissionsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    HyperOsPermissionsContent(
        state = state,
        onGrantClick = { perm ->
            runCatching { context.startActivity(viewModel.deepLinkFor(perm)) }
        },
        onAcknowledgeClick = { perm -> viewModel.acknowledgeUnverifiable(perm) },
        modifier = modifier,
    )
}

/**
 * Composable puro testable: recibe estado + callbacks, sin ViewModel ni Context.
 * Útil para `createComposeRule()` tests sin Hilt instrumentation.
 */
@Composable
internal fun HyperOsPermissionsContent(
    state: HyperOsPermissionsState,
    onGrantClick: (MissingPermission) -> Unit,
    onAcknowledgeClick: (MissingPermission) -> Unit,
    modifier: Modifier = Modifier,
) {
    val missing = state.missingForOnboarding()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Configura los permisos",
                    style = MaterialTheme.typography.headlineMedium,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "HyperOS de Xiaomi es estricto con apps en background. Concede estos permisos antes de probar la alarma.",
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(16.dp))
            }
        }

        items(items = missing, key = { it.name }) { perm ->
            PermissionItem(
                permission = perm,
                onGrantClick = { onGrantClick(perm) },
                onAcknowledgeClick = { onAcknowledgeClick(perm) },
            )
        }
    }
}

@Composable
private fun PermissionItem(
    permission: MissingPermission,
    onGrantClick: () -> Unit,
    onAcknowledgeClick: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = permission.displayName,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = permission.reason,
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(Modifier.height(4.dp))
            val isUnverifiable = permission.severity == MissingPermission.Severity.CRITICAL_UNVERIFIABLE
            if (isUnverifiable) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onGrantClick,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Abrir Ajustes") }
                    OutlinedButton(
                        onClick = onAcknowledgeClick,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Ya lo hice") }
                }
            } else {
                Button(
                    onClick = onGrantClick,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Conceder") }
            }
        }
    }
}
