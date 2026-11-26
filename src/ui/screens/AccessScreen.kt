package com.myhub.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myhub.app.R
import com.myhub.app.data.model.AccessoPc
import com.myhub.app.data.repository.AgenteDatiRepository
import com.myhub.app.data.repository.DesktopRepository
import com.myhub.app.ui.components.dati.formattaData
import com.myhub.app.ui.components.dati.formattaOra
import com.myhub.app.ui.components.dati.formattaUptime
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessScreen(
    onOpenDrawer: () -> Unit = {},
    onVaiPreferenze: () -> Unit = {}
) {
    val contesto = LocalContext.current
    val repositoryDesktop = remember { DesktopRepository.getInstance(contesto) }
    val repositoryDati = remember { AgenteDatiRepository() }

    val viewModel: DatiViewModel = viewModel(
        factory = remember(repositoryDati, repositoryDesktop) {
            DatiViewModelFactory(repositoryDati, repositoryDesktop.activeServerFlow)
        }
    )
    val stato by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleStartEffect(viewModel) {
        viewModel.onVisibile()
        onStopOrDispose { viewModel.onNonVisibile() }
    }

    // Uptime: avanza ogni secondo, si risincronizza quando arriva quello del server.
    val uptimeServer = stato.uptimeSecondi
    var secondiExtra by remember(uptimeServer) { mutableIntStateOf(0) }
    LaunchedEffect(uptimeServer) {
        secondiExtra = 0
        while (true) {
            delay(1000)
            secondiExtra++
        }
    }

    var accessoSelezionato by remember { mutableStateOf<AccessoPc?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    // Colori e forme dell'app (tema invariato).
    val colori = MaterialTheme.colorScheme
    val contour = MaterialTheme.colorScheme.outline

    Column(modifier = Modifier.fillMaxSize().background(colori.background)) {
        // Intestazione con il logo dell'app.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 4.dp, end = 16.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onOpenDrawer) {
                Icon(
                    painter = painterResource(id = R.drawable.logo),
                    contentDescription = stringResource(R.string.menu),
                    modifier = Modifier.size(36.dp)
                )
            }
            Text(
                text = stringResource(R.string.access),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            Text(
                formattaUptime(uptimeServer + secondiExtra),
                fontFamily = FontFamily.Monospace,
                style = MaterialTheme.typography.titleMedium,
                color = colori.primary
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (stato.fase) {
                FaseDati.SENZA_SERVER -> MessaggioCentrato(
                    stringResource(R.string.dati_nessun_server),
                    onVaiPreferenze
                )
                FaseDati.CARICAMENTO -> Box(
                    Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
                FaseDati.ERRORE -> MessaggioCentrato(
                    stringResource(messaggioErrore(stato.errore)),
                    viewModel::riprova
                )
                FaseDati.PRONTO -> ContenutoAccess(
                    stato = stato,
                    onAccessoClick = { accessoSelezionato = it }
                )
            }
        }
    }

    if (accessoSelezionato != null) {
        ModalBottomSheet(
            onDismissRequest = { accessoSelezionato = null },
            sheetState = sheetState
        ) {
            DettaglioAccesso(accessoSelezionato!!)
        }
    }
}

@Composable
private fun MessaggioCentrato(testo: String, onAzione: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            testo,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onAzione) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
private fun ContenutoAccess(
    stato: DatiUiState,
    onAccessoClick: (AccessoPc) -> Unit
) {
    val colori = MaterialTheme.colorScheme
    val coloreLettura = colori.primary
    val coloreScrittura = colori.tertiary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        val lettura = stato.campioniIo.map { it.letturaMbS.toFloat() }
        val scrittura = stato.campioniIo.map { it.scritturaMbS.toFloat() }

        GraficoCard("Lettura", lettura, coloreLettura, "MB/s", stato.ioNonDisponibile)
        Spacer(Modifier.height(12.dp))
        GraficoCard("Scrittura", scrittura, coloreScrittura, "MB/s", stato.ioNonDisponibile)
        Spacer(Modifier.height(20.dp))

        Text(
            stringResource(R.string.dati_accessi_titolo),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(10.dp))

        if (stato.accessi.isEmpty()) {
            Text(
                stringResource(R.string.dati_nessun_accesso),
                style = MaterialTheme.typography.bodyMedium,
                color = colori.onSurfaceVariant
            )
        } else {
            for (accesso in stato.accessi) {
                RigaAccesso(accesso, onAccessoClick)
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun GraficoCard(
    titolo: String,
    valori: List<Float>,
    colore: androidx.compose.ui.graphics.Color,
    unita: String,
    nonDisponibile: Boolean
) {
    val testoValore = if (valori.isNotEmpty() && !nonDisponibile) {
        "${valori.last().toInt()} $unita"
    } else {
        stringResource(R.string.dati_non_disponibile)
    }
    val coloreGriglia = MaterialTheme.colorScheme.outlineVariant

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(titolo, style = MaterialTheme.typography.titleSmall)
                Text(
                    testoValore,
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.titleSmall,
                    color = colore
                )
            }
            Spacer(Modifier.height(6.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(100.dp)) {
                val w = size.width
                val h = size.height
                for (fy in listOf(0.2f, 0.55f, 0.9f)) {
                    drawLine(coloreGriglia, Offset(0f, h * fy), Offset(w, h * fy), strokeWidth = 1.dp.toPx())
                }
                if (valori.size >= 2 && !nonDisponibile) {
                    val min = valori.min()
                    val max = valori.max()
                    val range = (max - min).coerceAtLeast(0.001f)
                    val passo = w / (valori.size - 1)
                    val percorso = Path()
                    var ultimo = Offset(0f, 0f)
                    valori.forEachIndexed { i, v ->
                        val x = i * passo
                        val y = h - 0.08f * h - ((v - min) / range) * (0.84f * h)
                        if (i == 0) percorso.moveTo(x, y) else percorso.lineTo(x, y)
                        ultimo = Offset(x, y)
                    }
                    drawPath(
                        percorso,
                        colore,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    drawCircle(colore, radius = 4.dp.toPx(), center = ultimo)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("-30 min", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("ora", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RigaAccesso(accesso: AccessoPc, onClick: (AccessoPc) -> Unit) {
    val data = formattaData(accesso.ts, "--/--/----")
    val ora = formattaOra(accesso.ts, "--:--:--")
    val riuscito = accesso.riuscito
    val colori = MaterialTheme.colorScheme

    Card(modifier = Modifier.fillMaxWidth().clickable { onClick(accesso) }) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    accesso.ip ?: "—",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    "${accesso.metodo ?: "—"} · ${accesso.utente ?: "—"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colori.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(data, style = MaterialTheme.typography.bodyMedium)
                Text(ora, style = MaterialTheme.typography.bodySmall, color = colori.onSurfaceVariant)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                if (riuscito) stringResource(R.string.dati_esito_ok) else stringResource(R.string.dati_esito_fallito),
                style = MaterialTheme.typography.labelSmall,
                color = if (riuscito) colori.primary else colori.error
            )
        }
    }
}

@Composable
private fun DettaglioAccesso(accesso: AccessoPc) {
    val data = formattaData(accesso.ts, "--/--/----")
    val ora = formattaOra(accesso.ts, "--:--:--")
    val riuscito = accesso.riuscito
    val colori = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    accesso.ip ?: "—",
                    fontFamily = FontFamily.Monospace,
                    style = MaterialTheme.typography.titleLarge
                )
                Text(
                    "$data · $ora",
                    style = MaterialTheme.typography.bodySmall,
                    color = colori.onSurfaceVariant
                )
            }
            Text(
                if (riuscito) stringResource(R.string.dati_esito_ok) else stringResource(R.string.dati_esito_fallito),
                style = MaterialTheme.typography.labelMedium,
                color = if (riuscito) colori.primary else colori.error
            )
        }
        Spacer(Modifier.height(14.dp))
        Kv(stringResource(R.string.dati_metodo), accesso.metodo ?: "—")
        Kv(stringResource(R.string.dati_utente), accesso.utente ?: "—")

        Etichetta(stringResource(R.string.dati_posizione))
        Text(accesso.posizione ?: stringResource(R.string.dati_non_disponibile), style = MaterialTheme.typography.bodyMedium)

        Etichetta(stringResource(R.string.dati_tracciamento))
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            if (accesso.tracciamento.isEmpty()) {
                Text(stringResource(R.string.dati_non_disponibile), style = MaterialTheme.typography.bodySmall, color = colori.onSurfaceVariant)
            } else {
                for (evento in accesso.tracciamento) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 4.dp)
                    ) {
                        Text(
                            formattaOra(evento.ts, "--:--:--"),
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.labelSmall,
                            color = colori.onSurfaceVariant
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(evento.evento ?: "—", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Etichetta(stringResource(R.string.dati_cosa_ha_fatto))
        Text(
            if (accesso.azioni.isEmpty()) stringResource(R.string.dati_non_disponibile)
            else accesso.azioni.joinToString(", ") { it.evento ?: "" },
            style = MaterialTheme.typography.bodyMedium,
            color = colori.onSurfaceVariant
        )

        Spacer(Modifier.height(26.dp))
        Button(onClick = {}, modifier = Modifier.fillMaxWidth().height(48.dp)) {
            Text("Blocca IP")
        }
    }
}

@Composable
private fun Etichetta(testo: String) {
    Text(
        testo.uppercase(),
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 18.dp, bottom = 8.dp)
    )
}

@Composable
private fun Kv(chiave: String, valore: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(chiave, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valore, style = MaterialTheme.typography.bodyMedium)
    }
}

private fun messaggioErrore(errore: ErroreDati?): Int = when (errore) {
    ErroreDati.TOKEN -> R.string.dati_errore_token
    ErroreDati.RETE -> R.string.dati_errore_rete
    ErroreDati.GENERICO -> R.string.dati_errore_generico
    null -> R.string.dati_errore_generico
}
