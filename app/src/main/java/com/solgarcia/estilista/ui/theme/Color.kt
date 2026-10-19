package com.solgarcia.estilista.ui.theme

import androidx.compose.ui.graphics.Color

// ============================================================================
//  PALETA DE COLORES · Sol García Estilista
// ============================================================================
//
//  IMPORTANTE: este es el ÚNICO fichero del proyecto donde se escribe un
//  color a mano. Ninguna pantalla tiene colores propios: todas usan estos
//  nombres (o el esquema de Material, que también sale de aquí).
//
//  Para cambiar un color en TODA la aplicación, cambia su valor aquí abajo
//  una sola vez. No hay que tocar ninguna pantalla.
//
//  El nombre de cada color dice para qué se usa y si es del modo claro o del
//  oscuro, para no equivocarse al retocarlos.
// ============================================================================


// ------------------------------------------------------- Azules de fondo ---

/** Fondo de la aplicación en modo oscuro. */
val AzulProfundo = Color(0xFF07203D)

/** Azul de marca: cabecera del modo claro y fondos destacados. */
val AzulMarino = Color(0xFF0B2C55)

/** Cabecera de la aplicación en modo oscuro. */
val AzulBarraOscura = Color(0xFF0F3A68)

/** Azul brillante: cabeceras de fecha, elementos activos y acentos. */
val AzulVivo = Color(0xFF2E7BF6)

/** Azul claro: acento secundario del modo oscuro. */
val AzulCielo = Color(0xFF5AA6FB)

/** Relleno azul muy suave, para el modo claro. */
val AzulHielo = Color(0xFFD7E6FB)

/** Fondo de las tarjetas y de los campos en modo oscuro. */
val AzulSuperficieOscura = Color(0xFF164B85)

/** Zona algo más clara de las tarjetas, para separar bloques en modo oscuro. */
val AzulVarianteOscura = Color(0xFF1B5793)

/** Superficie elevada del modo oscuro (desplegables, menús). */
val AzulCampoOscuro = Color(0xFF1F62A6)

/** Contenedor primario del modo oscuro. */
val AzulContenedorOscuro = Color(0xFF12447A)

/** Contenedor secundario del modo oscuro. */
val AzulSecundarioOscuro = Color(0xFF194F8C)

/** Líneas y separadores suaves del modo oscuro. */
val AzulLineaOscura = Color(0xFF2A5C93)


// --------------------------------------------------------------- Platino ---
//
//  El acento cálido de la marca (sustituye al antiguo dorado). Es el color
//  de los títulos de las cabeceras y de los botones principales en modo
//  oscuro.

/** Platino base. */
val Platino = Color(0xFFDCD5C7)

/** Platino claro: el que mejor se lee sobre fondos oscuros. */
val PlatinoClaro = Color(0xFFEDE6DA)

/** Platino oscuro: el que mejor se lee sobre fondos claros. */
val PlatinoOscuro = Color(0xFF4A4E54)

/** Relleno perla suave para el modo claro. */
val Perla = Color(0xFFE9E5DE)

/** Relleno perla apagado para el modo oscuro. */
val PerlaOscura = Color(0xFF2E3A47)


// --------------------------------------------------- Neutros y superficies ---

val Blanco = Color(0xFFFFFFFF)

/** Fondo del modo claro, cálido, no del todo blanco. */
val Crema = Color(0xFFFBF7F1)

/** Superficie variante del modo claro (campos, huecos). */
val Arena = Color(0xFFEFE6D8)

/** Superficie elevada del modo claro (desplegables, menús). */
val ArenaClara = Color(0xFFF3ECE2)

/** Contornos y bordes del modo claro. */
val ContornoClaro = Color(0xFFC9BCA6)

/** Contornos muy suaves del modo claro. */
val ContornoSuaveClaro = Color(0xFFE3D9C9)


// ----------------------------------------------------------------- Textos ---

val TextoOscuro = Color(0xFF12202E)
val TextoTenueOscuro = Color(0xFF5A6472)
val TextoClaro = Color(0xFFEAF2FB)
val TextoTenueClaro = Color(0xFF9FC0E4)

/** Contornos y bordes del modo oscuro. */
val ContornoOscuro = Color(0xFF3E76AD)

/** Texto oscuro que va encima de un fondo platino (botones, pestañas). */
val SobrePlatino = Color(0xFF23272C)

/** Texto oscuro que va encima del relleno perla. */
val SobrePerla = Color(0xFF2A2E33)

/** Texto oscuro que va encima del relleno azul claro. */
val SobreAzulHielo = Color(0xFF06213F)

/** Texto claro que va encima de un contenedor azul oscuro. */
val SobreAzulCampo = Color(0xFFCFE3FF)

/** Texto oscuro que va encima del azul cielo. */
val SobreAzulCielo = Color(0xFF04203D)

/** Texto claro que va encima de un contenedor azul secundario. */
val SobreAzulSecundario = Color(0xFFDCEAFF)


// ------------------------------------------- Superficies por altura (oscuro) ---
//
//  Material pinta cada tipo de ventana con un tono distinto según su "altura":
//  las hojas que suben desde abajo, los menús, las ventanas de diálogo... Si
//  alguno no se define, Android usa su gris de serie y la ventana desentona.

/** El punto más hundido: detrás de todo. */
val AzulHundidoOscuro = Color(0xFF04182D)

/** Hoja inferior (la ficha de una cita que sube desde abajo). */
val AzulSuperficieBaja = Color(0xFF0C2B4E)

/** Menús y desplegables. */
val AzulSuperficieMedia = Color(0xFF103A66)

/** Ventanas de diálogo (elegir cliente, nuevo gasto, avisos). */
val AzulSuperficieAlta = Color(0xFF14477D)

/** Sombra de fondo de las ventanas. */
val AzulAtenuadoOscuro = Color(0xFF010A16)

/** Color claro que se usa sobre un fondo claro (avisos invertidos). */
val AzulInversoOscuro = Color(0xFFEAF2FB)


// --------------------------------------------- Superficies por altura (claro) ---

/** El punto más hundido en modo claro. */
val BlancoPuro = Color(0xFFFFFFFF)

/** Hoja inferior en modo claro. */
val ArenaMuyClara = Color(0xFFFAF5EE)

/** Menús y desplegables en modo claro. */
val ArenaMenu = Color(0xFFF7F2EA)

/** Ventanas de diálogo en modo claro. */
val ArenaDialogo = Color(0xFFF3ECE2)

/** Sombra de fondo de las ventanas en modo claro. */
val ArenaAtenuada = Color(0xFFE3D9C9)


// --------------------------------------------------- Estados de las citas ---
//
//  Cada cita lleva una pastilla con el color de su estado, pintada a color
//  lleno para que se vea de un vistazo en la agenda. De cada estado hay dos
//  colores: el del relleno y el de la letra que va encima.
//
//  Los nombres de la letra empiezan por [LetraEstado…] para no confundirlos.

/** Cita pendiente de realizar: todavía no ha llegado su hora. */
val EstadoPendiente = Color(0xFF1B6EF3)
val LetraEstadoPendiente = Color(0xFFFFFFFF)
val EstadoPendienteOscuro = Color(0xFF6FB2FF)
val LetraEstadoPendienteOscuro = Color(0xFF00203F)

/**
 * Cita pendiente que ya ha pasado de hora (su comienzo más su duración) y sigue
 * sin cerrarse. Va en rojo para que salte a la vista nada más abrir la agenda:
 * es una cita que se ha quedado sin marcar.
 */
val EstadoAtrasado = Color(0xFFDC2626)
val LetraEstadoAtrasado = Color(0xFFFFFFFF)
val EstadoAtrasadoOscuro = Color(0xFFFF7A7A)
val LetraEstadoAtrasadoOscuro = Color(0xFF3A0000)

/**
 * Cita pendiente de cobro: es la que reclama atención, así que lleva el color
 * más fuerte de todos, un ámbar que no se confunde con ningún otro estado.
 */
val EstadoPorCobrar = Color(0xFFF5A800)
val LetraEstadoPorCobrar = Color(0xFF3A2500)
val EstadoPorCobrarOscuro = Color(0xFFFFC64D)
val LetraEstadoPorCobrarOscuro = Color(0xFF3A2500)

/** Cita ya cobrada. */
val EstadoCobrado = Color(0xFF00A06A)
val LetraEstadoCobrado = Color(0xFFFFFFFF)
val EstadoCobradoOscuro = Color(0xFF43D9A3)
val LetraEstadoCobradoOscuro = Color(0xFF00301F)

/** Cita cancelada: apagada a propósito, para que no llame la atención. */
val EstadoCancelado = Color(0xFF98A2AE)
val LetraEstadoCancelado = Color(0xFF20262C)
val EstadoCanceladoOscuro = Color(0xFF8FA0B2)
val LetraEstadoCanceladoOscuro = Color(0xFF152029)


// ----------------------------------------------------------------- Avisos ---

/** Errores y avisos. */
val RojoAviso = Color(0xFFC0392B)
val RojoAvisoOscuro = Color(0xFFFFB4AB)

/** Fondo suave de un aviso. */
val AvisoSuave = Color(0xFFFFDAD5)

/** Texto sobre el fondo suave de un aviso. */
val AvisoTextoOscuro = Color(0xFF410E08)

/** Fondo de un aviso en modo oscuro. */
val AvisoContenedorOscuro = Color(0xFF7A1E14)

/** Texto que va encima del rojo de aviso en modo oscuro. */
val AvisoTextoClaro = Color(0xFF5A1008)


// ---------------------------------------------------- Verde azulado (teal) ---

/** Detalles secundarios. */
val Teal = Color(0xFF0E8F7E)
val TealClaro = Color(0xFF3FD0B6)

/** Fondo suave del verde azulado. */
val TealSuave = Color(0xFFC9F2EA)

/** Fondo del verde azulado en modo oscuro. */
val TealOscuro = Color(0xFF0B4A42)

/** Texto oscuro que va encima del verde azulado. */
val TealTextoOscuro = Color(0xFF00382F)


// ---------------------------------------------------------------- Cristal ---
//
//  Relleno, borde y letra del botón flotante con aspecto de cristal. Los
//  colores son translúcidos, así que el fondo real es la mezcla de este
//  relleno con lo que haya detrás. Están calculados para que la letra
//  siempre tenga al menos 4,5:1 de contraste (WCAG 2.1, 1.4.3) con
//  cualquiera de los fondos de la aplicación:
//
//    modo claro: azul marino al 70% con letra blanca  ->  peor caso 5,49:1
//    modo oscuro: platino al 70% con letra oscura       ->  peor caso 7,11:1

/** Relleno del cristal en modo claro: azul marino translúcido (al 70%). */
val CristalClaro = Color(0xB30B2C55)

/** Relleno del cristal en modo oscuro: platino translúcido (al 70%). */
val CristalOscuro = Color(0xB3EDE6DA)

/** Borde del cristal: el brillo que hace el canto (blanco al 30%). */
val CristalBorde = Color(0x4DFFFFFF)

/** Borde del cristal en modo oscuro: un poco más de brillo (blanco al 45%). */
val CristalBordeOscuro = Color(0x73FFFFFF)

/** Letra sobre el cristal en modo claro. */
val CristalLetraClara = Color(0xFFFFFFFF)

/** Letra sobre el cristal en modo oscuro. */
val CristalLetraOscura = Color(0xFF04203D)


// ------------------------------------------------------------------ Otros ---

/** Para quitar el fondo de un componente sin borrarlo. */
val Transparente = Color(0x00000000)
