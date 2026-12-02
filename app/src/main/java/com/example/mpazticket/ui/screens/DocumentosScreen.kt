package com.example.mpazticket.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.mpazticket.model.Document
import com.example.mpazticket.ui.AppViewModel
import com.example.mpazticket.ui.components.EmptyText
import com.example.mpazticket.ui.components.fileTypeLabel
import com.example.mpazticket.ui.components.isPdfOrWord
import com.example.mpazticket.ui.components.openFile
import com.example.mpazticket.ui.components.pdfWordTypes
import com.example.mpazticket.ui.components.rememberFilePicker

// ARCHIVOS: cargar, ver y eliminar documentos pdf o word (informes, cotizaciones, actas)
@Composable
fun DocumentosScreen(vm: AppViewModel, show: (String) -> Unit) {
    val context = LocalContext.current
    val user = vm.currentUser ?: return
    val mine = vm.documents.filter { it.owner == user.email }.sortedByDescending { it.id }
    var toDelete by remember { mutableStateOf<Document?>(null) }

    // CARGAR: abre el selector nativo y solo acepta PDF o Word
    val pickFile = rememberFilePicker(pdfWordTypes) { file ->
        if (!isPdfOrWord(file.type)) {
            show("Solo se permiten archivos PDF o Word.")
        } else {
            vm.addDocument(Document(System.currentTimeMillis(), "", file.name, file.type, file.uri))
            show("Archivo cargado.")
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = pickFile,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Cargar archivo") }
            )
        }
    ) { inner ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(inner),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Text("Archivos PDF y Word", style = MaterialTheme.typography.titleMedium) }
            if (mine.isEmpty()) {
                item { EmptyText("Aún no has cargado archivos.") }
            }
            items(mine, key = { it.id }) { doc ->
                ElevatedCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(doc.name, style = MaterialTheme.typography.titleSmall)
                            Text(fileTypeLabel(doc.type), style = MaterialTheme.typography.bodySmall)
                        }
                        // VISUALIZAR: abre el archivo con la app del telefono
                        TextButton(onClick = {
                            if (!openFile(context, doc.uri, doc.type)) {
                                show("No hay una aplicación para abrir este archivo.")
                            }
                        }) {
                            Text("Ver")
                        }
                        // ELIMINAR: pide confirmacion antes de borrar
                        IconButton(onClick = { toDelete = doc }) {
                            Icon(Icons.Default.Delete, contentDescription = "Eliminar")
                        }
                    }
                }
            }
        }
    }

    val pending = toDelete
    if (pending != null) {
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Eliminar archivo") },
            text = { Text("¿Quieres eliminar \"${pending.name}\"?") },
            confirmButton = {
                TextButton(onClick = {
                    vm.removeDocument(pending.id)
                    toDelete = null
                    show("Archivo eliminado.")
                }) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
