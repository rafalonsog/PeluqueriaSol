package com.solgarcia.estilista.ui.ajustes

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solgarcia.estilista.R
import com.solgarcia.estilista.datos.Exportador
import com.solgarcia.estilista.datos.ResultadoImportacion
import com.solgarcia.estilista.datos.ResumenMes
import com.solgarcia.estilista.ui.componentes.BarraSuperior
import com.solgarcia.estilista.ui.componentes.CampoSelector
import com.solgarcia.estilista.ui.componentes.DialogoApp
import com.solgarcia.estilista.ui.componentes.DialogoHora
import com.solgarcia.estilista.ui.componentes.IconoHora
import com.solgarcia.estilista.ui.componentes.TituloSeccion
import com.solgarcia.estilista.util.FORMATO_FECHA_HORA
import com.solgarcia.estilista.util.euros
import com.solgarcia.estilista.util.minutosAHora
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import kotlinx.coroutines.launch

@Composable
fun AjustesScreen(
    vm: AjustesViewModel,
    onVolver: () -> Unit,
    onIrAServicios: () -> Unit,
) {
    val horaAviso by vm.horaAviso.collectAsStateWithLifecycle()
    val horaRecordatorios by vm.horaRecordatorios.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val alcance = rememberCoroutineScope()
    var elegirHora by remember { mutableStateOf(false) }
    var elegirHoraRecordatorios by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }
    var mensajeRecordatorios by remember { mutableStateOf<String?>(null) }
    var mensajeCopia by remember { mutableStateOf<String?>(null) }
    var ultimoFallo by remember { mutableStateOf(vm.ultimoFallo()) }
    var registroVida by remember { mutableStateOf(vm.registroDeVida()) }

    val copiaActiva by vm.copiaActiva.collectAsStateWithLifecycle()
    val carpetaDeCopia by vm.carpetaDeCopia.collectAsStateWithLifecycle()
    val nombreCarpeta by vm.nombreCarpetaDeCopia.collectAsStateWithLifecycle()
    val ultimaCopia by vm.ultimaCopia.collectAsStateWithLifecycle()

    // Deja elegir la plantilla de facturación desde el almacenamiento del móvil.
    val elegirArchivo = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { archivo -> if (archivo != null) vm.importar(archivo) }

    // Deja elegir la carpeta de Drive donde se guarda la copia de cada día.
    val elegirCarpetaDrive = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { carpeta ->
        if (carpeta != null) {
            mensajeCopia = "Copiando el archivo en Drive…"
            alcance.launch { mensajeCopia = vm.guardarCarpetaDeCopia(carpeta) }
        }
    }

    val sinRestricciones = sinRestriccionesDeBateria(contexto)
    val sinSonido = vm.motivoAvisoSinSonido()

    Scaffold(
        topBar = {
            BarraSuperior(titulo = "Ajustes", onVolver = onVolver)
        },
    ) { relleno ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(relleno)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
        ) {
            TituloSeccion("Aviso diario")
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Todos los días, a la hora que elijas, la app comprueba si te han " +
                            "quedado citas sin marcar, las que siguen en «Pendiente». " ,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    CampoSelector(
                        etiqueta = "Hora del aviso",
                        valor = minutosAHora(horaAviso),
                        icono = IconoHora,
                        onClick = { elegirHora = true },
                    )

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            mensaje = if (vm.probarAviso()) {
                                "Aviso enviado. Debería aparecerte ahora mismo en la barra de arriba."
                            } else {
                                "No se ha podido enviar el aviso. Revisa que las notificaciones " +
                                    "de la app estén permitidas en los ajustes del móvil."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Notifications, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Probar el aviso ahora")
                    }

                    sinSonido?.let { motivo ->
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.width(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = motivo,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (!sinRestricciones) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                abrirAjustesDeBateria(contexto)
                                mensaje = "Busca «Sol García Estilista» y elige «Sin restricciones»."
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Filled.BatterySaver, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Permitir avisos sin restricciones")
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.width(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Algunos móviles (sobre todo Samsung) duermen las apps y " +
                                    "retrasan los avisos. Con este permiso llegan a su hora.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.width(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Los avisos no tienen restricciones de batería.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    mensaje?.let { texto ->
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = texto,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            TituloSeccion("Recordatorios de citas")
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Un día antes, a la hora que elijas, la app te avisa de las citas " +
                            "de mañana que siguen en «Pendiente». Desde ese aviso, o desde el " +
                            "icono de chat de la agenda, puedes enviar el recordatorio por " +
                            "WhatsApp a cada clienta.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    CampoSelector(
                        etiqueta = "Hora del recordatorio",
                        valor = minutosAHora(horaRecordatorios),
                        icono = IconoHora,
                        onClick = { elegirHoraRecordatorios = true },
                    )

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = {
                            alcance.launch {
                                mensajeRecordatorios = when (vm.probarRecordatorio()) {
                                    ResultadoPruebaRecordatorio.SIN_CITAS ->
                                        "No hay citas pendientes por recordar para mañana, " +
                                            "así que no se envía el aviso."
                                    ResultadoPruebaRecordatorio.ENVIADO ->
                                        "Aviso enviado. Tócalo para abrir la lista de citas " +
                                            "de mañana."
                                    ResultadoPruebaRecordatorio.SIN_PERMISO ->
                                        "No se ha podido enviar el aviso. Revisa que las " +
                                            "notificaciones de la app estén permitidas en los " +
                                            "ajustes del móvil."
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_whatsapp),
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Probar el aviso de citas")
                    }

                    mensajeRecordatorios?.let { texto ->
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = texto,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            TituloSeccion("Catálogo")
            OutlinedButton(onClick = onIrAServicios, modifier = Modifier.fillMaxWidth()) {
                Text("Gestionar servicios y precios")
            }

            Spacer(Modifier.height(20.dp))
            TituloSeccion("Copia de seguridad y exportación")
            Button(
                onClick = {
                    vm.marcarExportando(true)
                    mensaje = null
                    alcance.launch {
                        try {
                            val hojas = Exportador.construirHojas(vm.repositorioDeDatos)
                            val archivo = Exportador.escribir(contexto, hojas)
                            Exportador.compartir(contexto, archivo)
                            mensaje = "Excel preparado: elige dónde guardarlo o a quién enviarlo."
                        } catch (e: Exception) {
                            mensaje = "No se ha podido crear el Excel: ${e.message}"
                        } finally {
                            vm.marcarExportando(false)
                        }
                    }
                },
                enabled = !vm.exportando,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.FileUpload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (vm.exportando) "Preparando el Excel…" else "Exportar a Excel")
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "El archivo incluye todas las citas, ingresos, gastos y clientes. " +
                    "Guárdalo donde quieras o envíalo por correo si algún día lo necesitas.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(12.dp))
            OutlinedButton(
                onClick = {
                    mensaje = null
                    elegirArchivo.launch(
                        arrayOf(
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            "application/octet-stream",
                        )
                    )
                },
                enabled = !vm.importando,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.FileDownload, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(if (vm.importando) "Leyendo el Excel…" else "Importar desde Excel")
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Lee tu plantilla de facturación: cada pestaña es un mes y cada fila, " +
                    "un servicio ya cobrado. Entran como citas pagadas, con su clienta y su día. " +
                    "Lo que ya esté importado no se duplica. El gasto no se importa.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(Modifier.height(20.dp))
            TituloSeccion("Copia diaria en Google Drive")
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = "Cada día, a las 00:00, la app actualiza sola un archivo de Excel " +
                            "en la carpeta de Drive que elijas. Dentro va todo, con una pestaña " +
                            "por mes, igual que tu plantilla de facturación. Siempre es el mismo " +
                            "archivo: se va actualizando, no se llena Drive de copias.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Copia automática",
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (copiaActiva) {
                                    "Activada: todos los días a las 00:00."
                                } else {
                                    "Desactivada."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = copiaActiva,
                            onCheckedChange = { activa ->
                                if (activa && carpetaDeCopia == null) {
                                    mensajeCopia = "Primero elige la carpeta de Drive."
                                    elegirCarpetaDrive.launch(null)
                                } else {
                                    alcance.launch {
                                        vm.cambiarCopiaAutomatica(activa)
                                        mensajeCopia = if (activa) {
                                            "Listo: la copia se hará todos los días a las 00:00."
                                        } else {
                                            "Copia automática desactivada."
                                        }
                                    }
                                }
                            },
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    CampoSelector(
                        etiqueta = "Carpeta de Drive",
                        valor = nombreCarpeta
                            ?: if (carpetaDeCopia != null) "Carpeta de Drive elegida" else "Ninguna elegida",
                        icono = Icons.Filled.Folder,
                        onClick = {
                            mensajeCopia = null
                            elegirCarpetaDrive.launch(null)
                        },
                        textoAccion = if (nombreCarpeta == null) "Elegir" else "Cambiar",
                    )

                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (ultimaCopia > 0) {
                            "Última copia: " + Instant.ofEpochMilli(ultimaCopia)
                                .atZone(ZoneId.systemDefault())
                                .format(FORMATO_FECHA_HORA) + "."
                        } else {
                            "Todavía no se ha copiado nada."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            mensajeCopia = "Copiando el archivo en Drive…"
                            alcance.launch { mensajeCopia = vm.copiarAhora() }
                        },
                        enabled = !vm.copiando && carpetaDeCopia != null,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Filled.Folder, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (vm.copiando) "Copiando a Drive…" else "Copiar ahora")
                    }

                    mensajeCopia?.let { texto ->
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = texto,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            TituloSeccion("Acerca de")
            Row {
                Icon(
                    Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.width(8.dp))
                Column {
                    Text("Sol García Estilista", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "Versión 1.0 · Uso personal y privado.\n" +
                            "Los datos se guardan solo en este móvil.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Solo aparece si alguna vez se ha cerrado la app sola. Sirve para
            // saber qué ha pasado sin tener que conectar el móvil.
            ultimoFallo?.let { traza ->
                Spacer(Modifier.height(20.dp))
                TituloSeccion("Último error registrado")
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = traza.take(1200),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Spacer(Modifier.height(8.dp))
                        TextButton(
                            onClick = {
                                vm.borrarUltimoFallo()
                                ultimoFallo = null
                            }
                        ) {
                            Text("Borrar este aviso")
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            TituloSeccion("Registro de la app")
            Text(
                text = "Aquí queda apuntado cuándo se abre y se cierra la app. Si alguna vez " +
                    "se cierra sola, esto dirá si la ha cerrado el sistema (por ejemplo, por " +
                    "falta de memoria) o si se ha salido de ella.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = registroVida?.takeLast(1600) ?: "Todavía no hay nada apuntado.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if (registroVida != null) {
                        Spacer(Modifier.height(4.dp))
                        TextButton(
                            onClick = {
                                vm.borrarRegistroDeVida()
                                registroVida = vm.registroDeVida()
                            }
                        ) {
                            Text("Borrar el registro")
                        }
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    if (elegirHora) {
        DialogoHora(
            minutosIniciales = horaAviso,
            onCancelar = { elegirHora = false },
            onAceptar = { minutos ->
                elegirHora = false
                alcance.launch {
                    vm.guardarHoraAviso(minutos)
                    val ahora = LocalTime.now().let { it.hour * 60 + it.minute }
                    mensaje = if (minutos <= ahora) {
                        "Listo. Hoy esa hora ya ha pasado, así que el próximo aviso será " +
                            "mañana a las ${minutosAHora(minutos)}."
                    } else {
                        "Listo. El próximo aviso será hoy a las ${minutosAHora(minutos)}."
                    }
                }
            },
        )
    }

    if (elegirHoraRecordatorios) {
        DialogoHora(
            minutosIniciales = horaRecordatorios,
            onCancelar = { elegirHoraRecordatorios = false },
            onAceptar = { minutos ->
                elegirHoraRecordatorios = false
                alcance.launch {
                    vm.guardarHoraRecordatorios(minutos)
                    mensajeRecordatorios =
                        "Listo. El aviso de las citas de mañana será a las ${minutosAHora(minutos)}."
                }
            },
        )
    }

    vm.resultadoImportacion?.let { resultado ->
        DialogoImportacion(resultado = resultado, onCerrar = { vm.cerrarResultadoImportacion() })
    }
}

/** Indica si la app está excluida de las restricciones de batería del sistema. */
private fun sinRestriccionesDeBateria(context: Context): Boolean {
    val gestor = context.getSystemService(PowerManager::class.java) ?: return false
    return gestor.isIgnoringBatteryOptimizations(context.packageName)
}

/** Abre los ajustes del móvil para dejar que la app avise sin restricciones. */
private fun abrirAjustesDeBateria(context: Context) {
    val propuestas = listOf(
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        },
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        },
    )
    for (intento in propuestas) {
        try {
            context.startActivity(intento)
            return
        } catch (_: Exception) {
            // Se prueba con la siguiente opción.
        }
    }
}

/**
 * Resumen de lo que se ha cargado del Excel: cuántos servicios entraron en cada
 * mes, las clientas que hubo que crear y los avisos de lo que se ha saltado.
 */
@Composable
private fun DialogoImportacion(
    resultado: ResultadoImportacion,
    onCerrar: () -> Unit,
) {
    val error = resultado.error
    DialogoApp(
        titulo = if (error != null) "No se ha podido importar" else "Importación terminada",
        onCerrar = onCerrar,
        botonPrincipal = { Button(onClick = onCerrar) { Text("Entendido") } },
        botonSecundario = null,
    ) {
        if (error != null) {
            Text(text = error, style = MaterialTheme.typography.bodyMedium)
        } else {
            if (resultado.meses.isEmpty()) {
                Text(
                    text = "No se ha encontrado ningún servicio que importar. Comprueba que " +
                        "el archivo sea tu plantilla de facturación.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                resultado.meses.forEachIndexed { indice, mes ->
                    if (indice > 0) Spacer(Modifier.height(10.dp))
                    Text(mes.etiqueta, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = resumenDeMes(mes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (resultado.meses.size > 1) {
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "En total: ${resultado.importados} servicios · " +
                            euros(resultado.totalCentimos),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
            }

            if (resultado.clientesNuevos.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Clientas nuevas: ${resultado.clientesNuevos.size}",
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = resultado.clientesNuevos.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (resultado.vacias > 0) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${resultado.vacias} pestañas estaban vacías.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (resultado.otras > 0) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "${resultado.otras} pestañas no eran de la plantilla y se han ignorado.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (resultado.avisos.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Text("Avisos", style = MaterialTheme.typography.titleSmall)
                resultado.avisos.forEach { aviso ->
                    Text(
                        text = "· $aviso",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

/** Una línea con lo que ha pasado en un mes: leídos, importados y repetidos. */
private fun resumenDeMes(mes: ResumenMes): String {
    val partes = mutableListOf("${mes.leidos} leídos", "${mes.importados} importados")
    if (mes.repetidos > 0) partes += "${mes.repetidos} ya estaban"
    partes += euros(mes.totalCentimos)
    return partes.joinToString(" · ")
}
