package com.song.framepick.feature.auth

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import framepick.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun Login(gate: Gate, model: SessionModel) {
    Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(32.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(Modifier.size(62.dp).rotate(45f), shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.primary) {
            Box(contentAlignment = Alignment.Center) {
                Text("F", Modifier.rotate(-45f), style = MaterialTheme.typography.headlineLarge)
            }
        }
        Spacer(Modifier.height(36.dp))
        Text(stringResource(Res.string.brand), style = MaterialTheme.typography.headlineLarge)
        Text(stringResource(Res.string.intro), Modifier.padding(vertical = 12.dp))
        Text(stringResource(Res.string.demo_data), style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(32.dp))
        when (gate) {
            Gate.Loading -> CircularProgressIndicator()
            is Gate.Retry -> {
                Text(stringResource(Res.string.login_failed))
                Button(onClick = model::retry) { Text(stringResource(Res.string.retry)) }
                TextButton(onClick = { model.logout() }) { Text(stringResource(Res.string.logout)) }
            }
            is Gate.Choose -> {
                fun cancel() = model.complete(gate.attempt, null)
                AlertDialog(onDismissRequest = ::cancel,
                    title = { Text(stringResource(Res.string.choose_account)) },
                    text = {
                        Column {
                            listOf("A", "B").forEach { account ->
                                FilledTonalButton(onClick = { model.complete(gate.attempt, account) },
                                    modifier = Modifier.fillMaxWidth()) { Text("Demo $account") }
                            }
                            TextButton(onClick = { model.complete(gate.attempt, "offline") }) {
                                Text(stringResource(Res.string.offline_demo))
                            }
                        }
                    }, confirmButton = { TextButton(onClick = ::cancel) { Text(stringResource(Res.string.cancel)) } })
            }
            is Gate.Login -> {
                if (gate.expired) Text(stringResource(Res.string.expired), color = MaterialTheme.colorScheme.error)
                Button(onClick = model::choose, modifier = Modifier.widthIn(min = 220.dp).heightIn(min = 52.dp)) {
                    Text(stringResource(Res.string.login))
                }
            }
            is Gate.Ready -> Unit
        }
    }
}
