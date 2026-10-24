package com.solgarcia.estilista.datos

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import com.solgarcia.estilista.util.Excel
import java.io.File

/** Cómo ha ido una copia del libro en Drive. */
sealed class ResultadoCopia {

    /** Se ha guardado bien. [cuando] es el momento de la copia. */
    data class Hecha(val cuando: Long) : ResultadoCopia()

    /** No se ha podido guardar, con el motivo ya escrito para el usuario. */
    data class Fallo(val motivo: String) : ResultadoCopia()
}

/**
 * Guarda el libro de Excel en una carpeta de Google Drive.
 *
 * No se conecta a la API de Google ni pide contraseñas: se aprovecha la carpeta
 * de Drive que el usuario elige una vez desde el móvil. Android da permiso de
 * escritura sobre esa carpeta y Google Drive se encarga de subir el archivo.
 *
 * Siempre es el mismo archivo ([NOMBRE_ARCHIVO]), que se va actualizando: dentro
 * lleva una pestaña por mes, como la plantilla de facturación.
 */
object CopiaDrive {

    /** El archivo de la copia: siempre el mismo, se sobrescribe cada día. */
    const val NOMBRE_ARCHIVO = "SolGarciaEstilista.xlsx"

    private const val TIPO =
        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

    /** ¿Hay una carpeta elegida y la app conserva permiso para escribir en ella? */
    fun carpetaLista(contexto: Context, carpeta: String?): Boolean {
        val uri = carpeta?.takeIf { it.isNotBlank() }?.let(Uri::parse) ?: return false
        return tienePermiso(contexto, uri)
    }

    /**
     * Intenta recuperar el permiso de la carpeta guardada sin volver a pedirle
     * nada al usuario.
     *
     * Android conserva estos permisos al actualizar la app. Si alguna vez la
     * lista de permisos aparece vacía pero el sistema todavía recuerda la
     * concesión, volver a llamar a `takePersistableUriPermission` con la misma
     * URI la deja otra vez en vigor. Si la concesión ya no existe (por ejemplo,
     * porque se desinstaló la app), devuelve false y no rompe nada.
     */
    fun asegurarPermiso(contexto: Context, carpeta: String?): Boolean {
        val uri = carpeta?.takeIf { it.isNotBlank() }?.let(Uri::parse) ?: return false
        if (tienePermiso(contexto, uri)) return true
        return try {
            contexto.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
            tienePermiso(contexto, uri)
        } catch (e: Exception) {
            false
        }
    }

    private fun tienePermiso(contexto: Context, uri: Uri): Boolean = try {
        contexto.contentResolver.persistedUriPermissions.any { permiso ->
            mismoUri(permiso.uri, uri) &&
                permiso.isReadPermission &&
                permiso.isWritePermission
        }
    } catch (e: Exception) {
        false
    }

    /**
     * Algunos proveedores devuelven la misma carpeta con una barra final
     * distinta. Comparamos el texto sin esa barra para no confundirla con una
     * carpeta distinta.
     */
    private fun mismoUri(primera: Uri, segunda: Uri): Boolean =
        primera.toString().trimEnd('/') == segunda.toString().trimEnd('/')

    /** Nombre de la carpeta, para poder enseñarlo en Ajustes. */
    fun nombreDeCarpeta(contexto: Context, carpeta: String): String? = try {
        val arbol = Uri.parse(carpeta)
        val documento = DocumentsContract.buildDocumentUriUsingTree(
            arbol,
            DocumentsContract.getTreeDocumentId(arbol),
        )
        contexto.contentResolver.query(
            documento,
            arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
            null,
            null,
            null,
        )?.use { fila -> if (fila.moveToFirst()) fila.getString(0) else null }
    } catch (e: Exception) {
        null
    }

    /**
     * Escribe el libro en la carpeta de Drive elegida. Si el archivo ya estaba,
     * se actualiza sin cambiar de nombre, para que Drive conserve su historial.
     */
    suspend fun copiar(contexto: Context, repositorio: Repositorio): ResultadoCopia {
        val carpeta = repositorio.carpetaDeCopia()
            ?: return ResultadoCopia.Fallo("Todavía no has elegido la carpeta de Drive.")

        if (!asegurarPermiso(contexto, carpeta)) {
            return ResultadoCopia.Fallo(
                "La app ya no tiene permiso sobre la carpeta de Drive. " +
                    "Vuelve a elegirla en Ajustes.",
            )
        }

        return try {
            val libro = escribirElLibro(contexto, repositorio)
            val arbol = Uri.parse(carpeta)
            val idCarpeta = DocumentsContract.getTreeDocumentId(arbol)
            val hijos = DocumentsContract.buildChildDocumentsUriUsingTree(arbol, idCarpeta)

            val existente = buscarArchivo(contexto, hijos)
            val destino = existente ?: DocumentsContract.createDocument(
                contexto.contentResolver,
                DocumentsContract.buildDocumentUriUsingTree(arbol, idCarpeta),
                TIPO,
                NOMBRE_ARCHIVO,
            ) ?: return ResultadoCopia.Fallo(
                "No se ha podido crear el archivo en la carpeta de Drive.",
            )

            if (!escribirEnDestino(contexto, destino, libro)) {
                return ResultadoCopia.Fallo("No se ha podido escribir el archivo en Drive.")
            }

            repositorio.marcarCopiaHecha()
            ResultadoCopia.Hecha(repositorio.ultimaCopia())
        } catch (e: Exception) {
            ResultadoCopia.Fallo(
                "No se ha podido copiar a Drive: " + (e.message ?: "error desconocido"),
            )
        }
    }

    /**
     * Vuelca el libro sobre el archivo de Drive. Se intenta primero con «wt»
     * (que vacía el archivo antes de escribir); si el proveedor no lo admite,
     * se escribe en modo «w».
     */
    private fun escribirEnDestino(contexto: Context, destino: Uri, libro: File): Boolean {
        val modos = listOf("wt", "w")
        for (modo in modos) {
            try {
                contexto.contentResolver.openOutputStream(destino, modo)?.use { salida ->
                    libro.inputStream().use { entrada -> entrada.copyTo(salida) }
                } ?: continue
                return true
            } catch (e: Exception) {
                // Se prueba con el siguiente modo.
            }
        }
        return false
    }

    /** Busca el archivo de la copia dentro de la carpeta. */
    private fun buscarArchivo(contexto: Context, hijos: Uri): Uri? = try {
        contexto.contentResolver.query(
            hijos,
            arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            ),
            null,
            null,
            null,
        )?.use { fila ->
            var encontrado: Uri? = null
            while (fila.moveToNext()) {
                if (fila.getString(1) == NOMBRE_ARCHIVO) {
                    encontrado = DocumentsContract.buildDocumentUriUsingTree(hijos, fila.getString(0))
                }
            }
            encontrado
        }
    } catch (e: Exception) {
        null
    }

    /** Monta el libro de Excel igual que la exportación manual. */
    private suspend fun escribirElLibro(contexto: Context, repositorio: Repositorio): File {
        val hojas = Exportador.construirHojas(repositorio)
        val carpeta = File(contexto.cacheDir, "exportaciones").apply { mkdirs() }
        val archivo = File(carpeta, NOMBRE_ARCHIVO)
        Excel.escribir(archivo, hojas)
        return archivo
    }
}
