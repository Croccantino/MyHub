package com.myhub.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack

import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.myhub.app.R
import com.myhub.app.data.FakeData
import com.myhub.app.data.NodoAlbero
import com.myhub.app.data.model.DiscoInfo
import com.myhub.app.data.repository.AgenteDatiRepository
import com.myhub.app.data.repository.DesktopRepository
import kotlinx.coroutines.delay

@Composable
fun DatiScreen(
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

    var discoAttivo by remember { mutableStateOf<String?>(null) }
    var path by remember { mutableStateOf<List<String>>(emptyList()) }
    var espanso by remember { mutableStateOf<Set<List<String>>>(emptySet()) }
    var toast by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(toast) {
        if (toast != null) {
            delay(1600)
            toast = null
        }
    }

    val onIndietro: () -> Unit = {
        if (path.isNotEmpty()) {
            path = path.dropLast(1)
        } else if (discoAttivo != null) {
            discoAttivo = null
        }
    }

    val pathTesto = if (discoAttivo != null) {
        val nome = discoAttivo!!.trimEnd('\\')
        if (path.isEmpty()) nome
        else nome + "/" + path.joinToString("/")
    } else ""

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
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
                text = stringResource(R.string.dati),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.clickable { onIndietro() }
            )
            if (pathTesto.isNotEmpty()) {
                Text(
                    text = pathTesto,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (stato.fase) {
                FaseDati.SENZA_SERVER -> MessaggioSenzaServer(
                    onVaiPreferenze
                )
                FaseDati.CARICAMENTO -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
                FaseDati.ERRORE -> MessaggioErrore(
                    errore = stato.errore,
                    onRiprova = viewModel::riprova
                )
                FaseDati.PRONTO -> ContenutoDisco(
                    stato = stato,
                    discoAttivo = discoAttivo,
                    path = path,
                    espanso = espanso,
                    onApriDisco = { discoAttivo = it },
                    onToggleNodo = { p ->
                        val nuovo = espanso.toMutableSet()
                        if (p in nuovo) nuovo.remove(p) else nuovo.add(p)
                        espanso = nuovo
                    },
                    onApriNodo = { p -> path = p },
                    onFileClick = { testo -> toast = testo },
                    onIndietro = onIndietro
                )
            }

            if (discoAttivo != null) {
                // Freccia in basso a sinistra per tornare indietro.
                IconButton(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 16.dp, bottom = 16.dp),
                    onClick = onIndietro
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.menu)
                    )
                }
            }
        }
    }

    toast?.let { testo ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 96.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            Text(
                text = testo,
                style = MaterialTheme.typography.labelMedium,
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

@Composable
private fun MessaggioSenzaServer(onVaiPreferenze: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.dati_nessun_server),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onVaiPreferenze) {
            Text(stringResource(R.string.dati_vai_preferenze))
        }
    }
}

@Composable
private fun MessaggioErrore(errore: ErroreDati?, onRiprova: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(messaggioErrore(errore)),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(onClick = onRiprova) {
            Text(stringResource(R.string.retry))
        }
    }
}

@Composable
private fun ContenutoDisco(
    stato: DatiUiState,
    discoAttivo: String?,
    path: List<String>,
    espanso: Set<List<String>>,
    onApriDisco: (String) -> Unit,
    onToggleNodo: (List<String>) -> Unit,
    onApriNodo: (List<String>) -> Unit,
    onFileClick: (String) -> Unit,
    onIndietro: () -> Unit
) {
    if (discoAttivo == null) {
        VistaDischi(
            dischi = stato.dischi,
            onApriDisco = onApriDisco
        )
        return
    }
    val albero = FakeData.alberiDisco[discoAttivo]
        ?: FakeData.alberiDisco.entries.firstOrNull { it.key.trimEnd('\\') == discoAttivo.trimEnd('\\') }?.value
    if (albero == null) {
        Text(stringResource(R.string.dati_non_disponibile))
        return
    }
    if (path.isEmpty()) {
        VistaAlbero(
            albero = albero,
            espanso = espanso,
            onToggleNodo = onToggleNodo,
            onApriNodo = onApriNodo
        )
    } else {
        VistaGriglie(
            albero = albero,
            path = path,
            onApriNodo = onApriNodo,
            onFileClick = onFileClick
        )
    }
}

@Composable
private fun VistaDischi(
    dischi: List<DiscoInfo>,
    onApriDisco: (String) -> Unit
) {
    if (dischi.isEmpty()) {
        Text(
            text = stringResource(R.string.dati_nessun_altro_disco),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        for (disco in dischi) {
            RigaDisco(
                disco = disco,
                onClick = { onApriDisco(disco.dispositivo) }
            )
        }
    }
}

@Composable
private fun RigaDisco(
    disco: DiscoInfo,
    onClick: () -> Unit
) {
    val colore = when {
        disco.percentuale < 70f -> MaterialTheme.colorScheme.primary
        disco.percentuale < 90f -> Color(0xFFF9A825)
        else -> MaterialTheme.colorScheme.error
    }
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Computer,
                        contentDescription = null,
                        tint = colore,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = disco.dispositivo,
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            text = disco.filesystem,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "${formattaGb(disco.usatoGb)} GB / ${formattaGb(disco.totaleGb)} GB",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = colore
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Barra di utilizzo
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.CenterStart
            ) {
                val frazione = (disco.percentuale / 100.0).coerceIn(0.0, 1.0).toFloat()
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction = frazione)
                        .height(8.dp)
                        .background(colore)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Libero: ${formattaGb(disco.liberoGb)} GB",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${if (disco.totaleGb > 0) ((disco.totaleGb - disco.usatoGb) / disco.totaleGb * 100).toInt() else 0}%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun VistaAlbero(
    albero: NodoAlbero?,
    espanso: Set<List<String>>,
    onToggleNodo: (List<String>) -> Unit,
    onApriNodo: (List<String>) -> Unit
) {
    if (albero == null) {
        Text(stringResource(R.string.dati_non_disponibile))
        return
    }
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Computer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = albero.nome,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
            )
        }
        AlberoRicorsivo(
            nodi = albero.figli,
            percorso = emptyList(),
            espanso = espanso,
            onToggleNodo = onToggleNodo,
            onApriNodo = onApriNodo
        )
    }
}

@Composable
private fun AlberoRicorsivo(
    nodi: List<NodoAlbero>,
    percorso: List<String>,
    espanso: Set<List<String>>,
    onToggleNodo: (List<String>) -> Unit,
    onApriNodo: (List<String>) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (n in nodi) {
            RigaNodoAlbero(
                nodo = n,
                percorso = percorso + listOf(n.nome),
                depth = (percorso + listOf(n.nome)).size,
                espanso = espanso,
                onToggleNodo = onToggleNodo,
                onApriNodo = onApriNodo
            )
            if (n.cartella && (percorso + listOf(n.nome)) in espanso) {
                AlberoRicorsivo(
                    nodi = n.figli,
                    percorso = percorso + listOf(n.nome),
                    espanso = espanso,
                    onToggleNodo = onToggleNodo,
                    onApriNodo = onApriNodo
                )
            }
        }
    }
}

@Composable
private fun RigaNodoAlbero(
    nodo: NodoAlbero,
    percorso: List<String>,
    depth: Int,
    espanso: Set<List<String>>,
    onToggleNodo: (List<String>) -> Unit,
    onApriNodo: (List<String>) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleNodo(percorso) }
            .padding(start = 16.dp * (depth - 1)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (nodo.cartella) Icons.Filled.Folder else Icons.Filled.Description,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp).padding(start = 8.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = nodo.nome,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        if (nodo.cartella) {
            Text(
                text = "apri ›",
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.clickable { onApriNodo(percorso) }
            )
        }
    }
}

@Composable
private fun VistaGriglie(
    albero: NodoAlbero?,
    path: List<String>,
    onApriNodo: (List<String>) -> Unit,
    onFileClick: (String) -> Unit
) {
    val nodi = figliInPath(albero, path)
    if (nodi.isEmpty()) {
        Text(
            text = stringResource(R.string.dati_cartella_vuota),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (n in nodi) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable {
                    if (n.cartella) {
                        onApriNodo(path + listOf(n.nome))
                    } else {
                        onFileClick("${n.nome} · ${formattaDimensione(n.dimensioniGb)}")
                    }
                },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (n.cartella) Icons.Filled.Folder else Icons.Filled.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = n.nome,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                if (!n.cartella) {
                    Text(
                        text = formattaDimensione(n.dimensioniGb),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// Helper per trovare un nodo all'interno dell'albero fittizio.
private fun nodoInPath(albero: NodoAlbero?, path: List<String>): NodoAlbero? {
    var nodo = albero ?: return null
    for (nome in path) {
        val figli = nodo.figli
        val next = figli.firstOrNull { it.nome == nome } ?: return null
        nodo = next
    }
    return nodo
}

private fun figliInPath(albero: NodoAlbero?, path: List<String>): List<NodoAlbero> {
    val nodo = nodoInPath(albero, path) ?: return emptyList()
    return nodo.figli
}

private fun formattaGb(gb: Double): String {
    if (gb < 10) return gb.toInt().toString()
    return String.format("%.1f", gb)
}

private fun formattaDimensione(gb: Double?): String {
    if (gb == null) return ""
    // Converti da GB a KB/MB per visualizzazioni leggibili.
    val kb = gb * 1024.0 * 1024.0
    if (kb < 1024.0) {
        return if (kb < 10.0) String.format("%.1f", kb) + " KB" else kb.toInt().toString() + " KB"
    }
    val mb = gb * 1024.0
    if (mb < 100.0) {
        return String.format("%.1f", mb) + " MB"
    }
    return String.format("%.1f", gb) + " GB"
}

private fun messaggioErrore(errore: ErroreDati?): Int = when (errore) {
    ErroreDati.TOKEN -> R.string.dati_errore_token
    ErroreDati.RETE -> R.string.dati_errore_rete
    ErroreDati.GENERICO -> R.string.dati_errore_generico
    null -> R.string.dati_errore_generico
}
