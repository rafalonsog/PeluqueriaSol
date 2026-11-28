# Sol García Estilista

Aplicación de Android para llevar la agenda, los ingresos y los gastos del día a día
de una peluquera autónoma. Es de uso personal: todo se guarda **en el propio móvil**,
sin cuentas de ningún tipo. Solo sale a internet para buscar direcciones y, si se
activa, para la copia diaria en Google Drive, que hace el propio sistema Android.

## Cómo se ve

Capturas con datos de ejemplo inventados.

| Agenda | Clientes | Ingresos | Informes |
| --- | --- | --- | --- |
| <img src="docs/capturas/agenda.png" width="200" alt="Agenda del día"> | <img src="docs/capturas/clientes.png" width="200" alt="Lista de clientas"> | <img src="docs/capturas/ingresos.png" width="200" alt="Ingresos del mes"> | <img src="docs/capturas/informes.png" width="200" alt="Informes del mes"> |

### Crear una cita

El botón «Nuevo» de la agenda ofrece una cita de trabajo o una actividad personal.
La cita de trabajo se monta eligiendo servicios del catálogo y, si se quiere, una
clienta; la dirección se copia de su ficha y se puede cambiar.

| Botón «Nuevo» | Formulario | Elegir servicios | Elegir cliente | Guardar |
| --- | --- | --- | --- | --- |
| <img src="docs/capturas/nueva-menu.png" width="160" alt="Menú del botón Nuevo"> | <img src="docs/capturas/nueva-cita.png" width="160" alt="Formulario de nueva cita"> | <img src="docs/capturas/nueva-servicios.png" width="160" alt="Diálogo para elegir servicios"> | <img src="docs/capturas/nueva-clientes.png" width="160" alt="Diálogo para elegir cliente"> | <img src="docs/capturas/nueva-cita-final.png" width="160" alt="Final del formulario, con Repetir y Guardar"> |

## Cómo instalarla en el móvil

La app no está en Google Play: se instala con el APK.

1. Copia el APK al teléfono (por cable, correo, Drive…).
2. Ábrelo desde el móvil. Android pedirá permiso para instalar aplicaciones de
   origen desconocido: acéptalo solo para esta instalación.
3. Lista. Aparecerá en el cajón de aplicaciones como **Sol García Estilista**.

Al compilar, los APK quedan en estas rutas. El de release va firmado con la clave
propia:

```
app\build\outputs\apk\release\app-release.apk
```

APK de debug, para pruebas:

```
app\build\outputs\apk\debug\app-debug.apk
```

> La app instalada con la firma debug no se puede actualizar con el APK de release:
> Android exige la misma firma. Para pasar de debug a release hay que desinstalar la
> debug (se pierden los datos locales) e instalar la release.

## Firma de la app

La clave de release está en `keystore/estilista-release.jks` y sus datos en
`keystore.properties`. Los dos están excluidos de Git. Guarda una copia de ambos en
un sitio seguro: sin ellos no se podrán publicar actualizaciones que se instalen
encima de la app existente.

Para generar el APK firmado:

```powershell
.\gradlew.bat :app:assembleRelease
```

## Cómo abrirla en Android Studio

1. Clona el repositorio:

   ```
   git clone https://github.com/rafalonsog/PeluqueriaSol.git
   ```

2. Abre Android Studio → **Open** → elige la carpeta `PeluqueriaSol`.
3. Deja que sincronice. La primera vez descargará Gradle, el SDK y las dependencias.
4. Pulsa **Run** y se instalará directamente en el emulador o en el móvil conectado
   por USB.

El proyecto ya trae el *wrapper* de Gradle, así que no hay que configurar nada a mano.
Si Android Studio se queja del SDK, ve a `File → Project Structure → SDK Location` y
elige la carpeta donde tengas instalado el SDK de Android.

## Si Android Studio se queja del Java

Puede aparecer este aviso:

> Incompatible Gradle JVM version — The project's Gradle version 8.11.1 is incompatible
> with the Gradle JVM version 25 currently selected to run Gradle build.

Ocurre porque Android Studio trae su propio Java 25 y Gradle 8.11.1 solo admite hasta
Java 23. Hay que indicarle a Gradle un JDK entre el 17 y el 23. Hay dos formas:

1. **En Android Studio:** `File → Settings → Build, Execution, Deployment →
   Build Tools → Gradle → Gradle JDK` y elegir un JDK de la versión 17 a la 23.
2. **A mano:** añadir esta línea en `.gradle/config.properties`, dentro de la
   carpeta del proyecto, con la ruta de tu JDK:

   ```
   java.home=<ruta del JDK>
   ```

   Esa carpeta no está en Git, así que cada equipo pone la suya.

**La solución de verdad** sería actualizar Gradle y Android Gradle Plugin a versiones
que admitan Java 25 (Gradle 9.6 y AGP 9). Eso obliga además a subir la versión de
compilación a la API 36 y a descargar unos cientos de megas. Queda pendiente para
cuando haga falta.

## Qué hace la aplicación

### Agenda
- Vista de **día**, **semana** y **mes**.
- Se pueden poner **dos citas a la vez**: no hay horas bloqueadas, la agenda es libre.
- Cada cita tiene un estado, y cada estado va con su color para verlo de un vistazo:
  *Pendiente* (azul) → *Sin pagar* (ámbar) → *Pagado* (verde), o *Cancelado* (gris).
- Si una cita sigue en *Pendiente* **cuando ya ha pasado su hora más su duración**, se
  pone **roja**, la etiqueta y la franja de la tarjeta. Es el aviso de «esta se ha
  quedado sin marcar». También salen rojas las de días anteriores que no se cerraron.
- Al cobrar se elige la forma de pago: **efectivo, tarjeta o Bizum**.
- Los ingresos cuentan en la **fecha de la cita**, no en la del cobro.
- **Resumen del día** con el total cobrado y lo que queda sin cobrar.

### Actividades personales
Además de las citas de trabajo, la agenda acepta **actividades personales**: médico,
recados, formación, gestiones… Se crean con **Nuevo → Otra actividad** y se mezclan con
las citas en una **lista única ordenada**: primero lo de todo el día y después por hora.

- Título, categoría (**Salud, Personal, Recados, Formación u Otra**), fecha, hora y
  duración, o **todo el día**.
- Lugar con **sugerencias de direcciones** (las mismas que en las citas) y notas
  opcionales. La dirección se puede tocar en la hoja de detalle para abrirla en
  **Google Maps**.
- Se editan y se borran desde su hoja de detalle, como las citas, pero sin cliente,
  importe ni estado de cobro.
- Al guardar una cita o una actividad, si se cruza con otra entrada de ese día se
  muestra un aviso con las entradas afectadas y su hora. Se puede cancelar o guardar
  igualmente.
- No afectan a ingresos, informes, historial de clientas ni al aviso diario.

### Citas repetidas
Al crear una cita se puede marcar «Repetir esta cita» (por ejemplo, cada 4 semanas
durante 20 citas). Al editar o borrar una de ellas, la app pregunta qué hacer:
- Solo esta cita
- Esta y las siguientes
- Toda la serie

### Clientes
Ficha con **nombre, teléfono, dirección y notas**, más el historial de citas, el total
cobrado y lo que tiene pendiente de pagar.

Al escribir una dirección van saliendo sugerencias mientras el campo está seleccionado
(los datos vienen de *OpenStreetMap*). Si no hay internet, funciona como un campo de
texto normal.

La dirección de una cita se puede tocar para abrirla en **Google Maps** y ver cómo
llegar. Si la cita es en tu casa, se marca «En mi casa» y ahí no aparece el mapa.

### Catálogo de servicios
Nombre, precio y duración. Al elegir un servicio en una cita, se rellenan solos el
importe y la duración (que luego se pueden cambiar).

### Ingresos
- Los cobros de las citas aparecen aquí solos cuando se marcan como pagadas.
- Botón **«Ingreso rápido»** para apuntar un cobro suelto sin cita (venta de un
  champú, un peinado para una boda…): concepto, importe, fecha y forma de pago.

### Gastos
Solo productos: **nombre** (qué producto se ha comprado), importe, fecha y una nota
opcional. Nada de facturas ni temas fiscales. En la lista, el nombre es lo que sale
en grande y debajo la fecha y la nota.

### Informes
Por mes: ingresos, gastos, beneficio y lo que queda sin cobrar. Además:
- **Cómo se ha cobrado**: cuánto por efectivo, por tarjeta y por Bizum.
- **Por servicio**: qué servicios han dejado más dinero.
- **Comparación del beneficio con los meses anteriores**: se comparan los beneficios,
  no los ingresos. Si un mes sale en negativo, la cifra se muestra en rojo.
- **Resumen anual** del año del mes que estés viendo.

Colores: el **beneficio** va en verde y los **ingresos** en platino. La rayita de
color que va al lado de cada título lleva el mismo color que sus barras.

### Aviso diario
A la hora que elijas (por defecto las 21:00), la app mira si te han quedado citas
**sin marcar**, es decir, las que siguen en *Pendiente*. Las de *Sin pagar* no cuentan.
Si hay alguna, manda una notificación diciendo cuántas son.

- Salta **a esa hora exacta**, ni antes ni después, y una sola vez al día. La hora se
  cambia en Ajustes.
- Va con **la alarma exacta del sistema**, así que no depende de que la app esté abierta.
- Si reinicias el móvil, cambias la hora o se actualiza la app, el aviso se vuelve a
  programar solo.
- Si el móvil tiene la app en «apps en reposo» o con ahorro de batería agresivo, el
  aviso puede no llegar. En **Ajustes** hay un botón para permitir los avisos sin
  restricciones de batería.
- En Ajustes también hay un botón para **probar el aviso**, y un aviso cuando el sonido
  de las notificaciones se ha quedado en silencio.

### Exportar a Excel
Desde **Informes** o desde **Ajustes** se genera un único archivo `.xlsx`.

Delante van las pestañas de la **plantilla de facturación**, una por cada mes con
cobros (`fac septiembre 26`), con el mismo formato de siempre: el día del mes, el
nombre, Bizum, Tarjeta, Efectivo, el total y una fila «TOTAL MES». Son las que se
pueden volver a importar. Después van las pestañas de detalle:

| Pestaña | Contenido |
|---|---|
| Citas | Todas las citas con su estado y sus importes |
| Actividades | Actividades personales de la agenda |
| Ingresos | Cobros procedentes de citas |
| Ingresos rápidos | Cobros sueltos |
| Gastos | Gastos de productos |
| Clientes | Fichas y totales por cliente |
| Servicios | Catálogo con precios y duraciones |
| Resumen | Ingresos, gastos y beneficio mes a mes |

Al pulsar el botón se abre el menú de Android para guardarlo en el móvil, subirlo a
**Google Drive** o enviarlo por donde quieras. Es la forma de tener copia de seguridad:
conviene hacerlo de vez en cuando.

### Importar desde Excel

En **Ajustes → Copia de seguridad y exportación → Importar desde Excel** se cargan los
servicios apuntados en la plantilla de facturación:

- Cada pestaña del libro es un mes, y su nombre tiene que decir cuál (`fac septiembre 26`).
- Cada fila es un servicio ya cobrado: el día del mes, el nombre de la clienta y el
  importe en la columna de su forma de pago (Bizum, Tarjeta o Efectivo). La fila
  «TOTAL MES» se salta sola.
- Cada servicio entra como una **cita ya pagada** de ese día, con su clienta y su
  importe. Como el Excel no guarda ni la hora ni el servicio, la cita queda a las 00:00
  y con el concepto «Importado».
- Si la clienta no existía, se crea; si ya existía, se reutiliza su ficha (dando igual
  mayúsculas y tildes).
- Lo que ya estuviera importado no se duplica: se puede volver a importar el mismo
  archivo sin miedo a repetir.
- Las pestañas que no son de la plantilla (Citas, Actividades, Ingresos, Gastos…) se ignoran.
- El gasto y el beneficio neto del Excel no se importan.

Al terminar aparece un resumen con lo que ha entrado en cada mes, las clientas nuevas y
los avisos de lo que se haya saltado.

### Copia diaria en Google Drive

En **Ajustes → Copia diaria en Google Drive** la app actualiza sola, **todos los días a
las 00:00**, un archivo de Excel en tu Drive:

- La primera vez, al activar el interruptor, se elige la carpeta de Drive (por ejemplo
  una carpeta «Backup peluquería»). El móvil pide permiso solo esa vez y a partir de
  ahí la copia se hace sola.
- El archivo es siempre el mismo, `SolGarciaEstilista.xlsx`, y **se va actualizando**:
  no se llena Drive de copias. Dentro lleva las pestañas de la plantilla de facturación,
  una por mes, y detrás las de detalle.
- En Ajustes se ve **cuándo se copió por última vez** y hay un botón **«Copiar ahora»**
  para hacerlo a mano y comprobar que funciona.
- La subida la hace el sistema en segundo plano: si el móvil no tiene internet, espera
  y reintenta. Solo si falla varias veces seguidas te avisa con una notificación.
- Si el móvil estaba apagado a medianoche, la copia se hace en cuanto se abre la app o
  se enciende el móvil.

### Sonido de las interacciones
Cada toque suena: botones, pestañas, listas, interruptores y diálogos. Es el mismo
«clic» que hacen los botones del propio móvil, así que:
- Si en **Ajustes del móvil → Sonidos y vibración → Sonidos de la interfaz** están
  apagados, la app también calla (es lo que se espera).
- Deslizar una lista no suena: solo los toques.

### Vibraciones
Hay dos intensidades, para que se note qué ha pasado sin mirar la pantalla:
- **Ligera** (un toque corto) al elegir una opción de un selector: una sugerencia de
  dirección, una clienta, una cita, un servicio, la forma de pago, o una opción de los
  diálogos.
- **Ligera** también al tocar una tarjeta: de cita (en la agenda y en la vista de
  semana), de clienta, de servicio, de gasto o de cobro.
- **Normal** (un toque más marcado) al confirmar que se ha creado o guardado algo: el
  botón de guardar de la clienta, de la cita, del gasto, del ingreso, del servicio y
  del importe cobrado. Ojo: vibra el botón que **confirma**, no el que te lleva a la
  pantalla de creación.

Las vibraciones respetan los ajustes del móvil: si tiene apagada la vibración del
sistema, la app no vibra.

### Botones de cristal
Los botones flotantes de «Nuevo» (en la agenda), «Ingreso rápido», «Nuevo gasto»,
«Nuevo cliente» y «Nuevo servicio» tienen aspecto de cristal **de verdad**: la pantalla graba lo que hay
detrás y el botón lo muestra **desenfocado**, como el cristal de las ventanas de los
sistemas modernos. Encima lleva un velo translúcido (blanco al 55% en modo claro y platino
al 55% en modo oscuro), un borde de 1 dp semitransparente y una sombra suave.

- El desenfoque de verdad lo hace el sistema y solo funciona en **Android 12 o superior**
  (en el móvil de la app, Android 16, funciona ✓). En versiones anteriores el botón se
  queda con el velo liso, sin romperse nada.
- Como el velo es translúcido, el color real es la mezcla del velo con el fondo que se ve
  detrás. Por eso los colores están calculados para que la letra **siempre** tenga al
  menos **4,5:1** de contraste (WCAG 2.1, norma 1.4.3) con cualquiera de los fondos de la
  app, no solo con el más habitual:

| Modo | Velo | Letra | Peor caso | Contraste |
|---|---|---|---|---|
| Claro | Blanco al 55% | Oscura | Negro puro (extremo) | **4,91:1** |
| Oscuro | Platino al 55% | Oscura | Fondo de la app | **4,86:1** |

Se comprobaron también los fondos más dispares (la barra azul marino, el azul vivo, las
pastillas de estado en ámbar, verde y rojo, y blanco y negro puros): todos pasan.

## Decisiones técnicas

La app **no usa ninguna librería de terceros**: todo lo que no es AndroidX está
escrito a mano. Estas son las decisiones que más condicionan el proyecto.

| Decisión | Alternativa descartada | Por qué |
|---|---|---|
| Solo AndroidX: Compose, Room y WorkManager | Librería de gráficas, de Excel, de geocodificación | APK pequeño y menos piezas que se queden sin mantenimiento. Las gráficas se dibujan con `Canvas` de Compose y el `.xlsx` se genera a mano |
| Copia en Drive por SAF: la carpeta se elige una vez | API de Google Drive con OAuth | No hay credenciales ni contraseñas dentro de la app. El permiso lo concede Android y la subida la hace el sistema, con reintentos |
| Excel propio en OOXML | Apache POI | POI pesa decenas de MB y no está pensado para Android. Lo que necesito son cuatro XML dentro de un zip, y así controlo el formato exacto |
| Room con los esquemas exportados y migraciones | SQLite a pelo o migración destructiva | La app se actualiza en el móvil de la clienta: una migración mal hecha le borra los datos sin avisar |
| Photon y Nominatim para las direcciones | Google Places | Sin clave de API ni tarjeta. Se usa de forma responsable: identificando la app en las peticiones y sin pasar de una petición por segundo |
| Distribución por APK firmado | Play Store | Es un usuario único: la revisión de la tienda no aporta y retrasa las actualizaciones. La firma es lo que permite actualizar sin perder datos |
| WorkManager y alarmas exactas para el aviso diario y la copia de las 00:00 | Servicio en primer plano | Deja que el sistema decida cuándo hay margen, sin mantener un proceso vivo todo el día |

## Cómo está hecho

| Pieza | Elección |
|---|---|
| Lenguaje | Kotlin |
| Interfaz | Jetpack Compose con Material 3 |
| Base de datos | Room (SQLite) |
| Navegación | Navigation Compose |
| Avisos | Alarmas exactas del sistema (`AlarmManager`) |
| Direcciones | OpenStreetMap para las sugerencias y Google Maps para abrirlas |
| Excel | Generador y lector propios de `.xlsx` (sin librerías externas) |
| Arquitectura | Capa de datos (Room + repositorio) y pantallas con ViewModel |

Colores de la marca: azul marino `#0B2C55`, platino `#DCD5C7` y fondo crema `#FBF7F1`.
Los colores están **todos en un único fichero**, `ui/theme/Color.kt`, y los márgenes en
`ui/componentes/Medidas.kt`: se cambian una vez y cambian en toda la app.
La app se adapta sola al modo claro u oscuro del móvil.

### Estructura de carpetas

```
app/src/main/java/com/solgarcia/estilista/
├── datos/                 Base de datos, repositorio y exportación
│   ├── Entidades.kt       Tablas (clientes, servicios, citas, actividades, series…)
│   ├── Daos.kt            Consultas
│   ├── BaseDatos.kt       Configuración de Room
│   ├── Repositorio.kt     Lógica de negocio (series, estados, ajustes…)
│   └── Exportador.kt      Preparación del libro de Excel
├── modelo/                Estados de cita, formas de pago y categorías de actividad
├── notificaciones/        Aviso diario
├── ui/
│   ├── agenda/            Día, semana, mes y hoja de acciones de la cita
│   ├── actividad/         Formulario y hoja de detalle de actividades
│   ├── cita/              Formulario de crear y editar citas
│   ├── clientes/          Listado y ficha del cliente
│   ├── servicios/         Catálogo
│   ├── movimientos/       Ingresos y gastos
│   ├── informes/          Informes mensuales y anuales
│   ├── ajustes/           Aviso diario, catálogo, copia de seguridad y exportación
│   ├── navegacion/        Rutas y barra inferior
│   ├── componentes/       Piezas reutilizables de interfaz
│   └── theme/             Colores y tipografía
└── util/                  Fechas, dinero, direcciones y generador de Excel
```

## Notas técnicas

- Android 8.0 o superior (API 26). Compila contra la API 35.
- Identificador de la aplicación: `com.solgarcia.estilista`.
- Versión de Gradle 8.11.1, Android Gradle Plugin 8.7.3, Kotlin 2.0.21.
- Los importes se guardan en céntimos (números enteros) para evitar errores de
  redondeo.
- Permisos que pide la app: internet (para las sugerencias de direcciones),
  notificaciones, alarmas exactas y volver a programar el aviso al reiniciar el móvil.
