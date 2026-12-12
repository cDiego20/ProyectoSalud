# Pulso Diario

Aplicación Android para guardar tomas de presión arterial, saturación de oxígeno y glucosa. Cada registro contiene las tres mediciones, fecha, hora y una nota opcional. Los datos se guardan en SQLite en el teléfono.

## Lo que se muestra en clase

| Pizarrón y notas | Dónde se comprueba |
| --- | --- |
| Splash e icono | Abre la app desde el icono del pulso. El mismo símbolo aparece en la pantalla de arranque. |
| Onboarding | La bienvenida tiene dos pasos. Explica qué registra la app y cómo consultar las tomas. Al entrar por primera vez al panel, un recorrido resalta **Nueva medición**, **Promedios** e **Historial**. Ambos se pueden abrir desde **Ayuda**. |
| Home | La portada abre **Panel** mediante **Entrar al panel**. El panel muestra la última toma, los promedios y el acceso a **Nueva medición**. La pestaña **Historial** abre la lista completa. Tras guardar dos tomas, aparece una tarjeta con cuánto cambió cada medición de la anterior a la última. |
| All | **Historial → Todas las mediciones** lista las tomas de la más reciente a la más antigua. Desliza una fila a la izquierda o derecha para abrir la confirmación. La papelera de la fila abre la misma opción. **Todas** muestra la lista completa. También se puede filtrar a los últimos 7 o 30 días de calendario, incluido hoy. |
| Add | **Nueva medición** abre el formulario. Captura presión en mmHg, oxigenación en porcentaje y glucosa en mg/dL. Incluye fecha, hora y una nota opcional que también se lee en el historial. |
| Edit | Toca una toma para abrirla con sus datos. **Guardar cambios** actualiza ese registro y recalcula el panel. |
| Propuesta | **Evolución** grafica hasta siete tomas recientes. Toca un promedio para abrir su gráfica y un punto para leer el valor y la fecha exactos. La presión se grafica con líneas sistólica y diastólica. Desde el historial, **Guardar CSV** guarda las tomas del filtro activo en la ubicación que se elija en Android. |

## Modelo y carpetas

El proyecto usa MVVM, Java y diseños XML. El código está dentro de `app/src/main`.

| Carpeta | Responsabilidad |
| --- | --- |
| `java/mx/pulsodiario/app/model` | `Reading` representa una toma, `ReadingStore` la guarda o consulta en SQLite, `Summary` calcula los promedios y `ReadingPeriod` selecciona las tomas del periodo elegido. |
| `java/mx/pulsodiario/app/view` | `HomeScreen`, `HomeTour`, `HistoryScreen` y `OnboardingScreen` controlan sus vistas. `ReadingForm` se reutiliza en alta y edición. |
| `java/mx/pulsodiario/app/viewmodel` | `HealthViewModel` llama al almacenamiento en un hilo de trabajo y publica el estado de las mediciones. |
| `res/layout` | Vistas XML de bienvenida, panel, historial y formulario, además de las filas. |
| `res/values`, `res/drawable` y `res/mipmap-anydpi-v26` | Textos, tema, fondo, símbolos e icono de la app. |

Al tocar **Guardar**, la vista valida el formato y entrega la toma al ViewModel. El modelo escribe el registro y devuelve la lista ordenada. Si ya había tomas de la versión anterior, SQLite les agrega la nota vacía durante la actualización. Con esa lista se actualizan el historial, los promedios y la gráfica.

## Ejecutar

Descomprime el ZIP y abre **AppSalud** en Android Studio. Selecciona el módulo `app` y un teléfono o emulador con Android 8.0 o posterior. Si Gradle solicita componentes, utiliza Android SDK 37 y JDK 17 o 21. En macOS también puedes compilar desde esa carpeta con `./gradlew assembleDebug`.

## Prueba para exponer

1. Abre la app. En la bienvenida pulsa **Siguiente** y después **Comenzar**. En la portada pulsa **Entrar al panel** y sigue los tres pasos del recorrido o pulsa **Saltar**. El botón **?** del Panel permite mostrar el recorrido o la bienvenida durante la exposición.
2. Registra las dos tomas de la tabla. Puedes poner la primera en un día anterior. Anota «Antes de desayunar» en la primera o cualquier texto de prueba.
3. Vuelve a **Panel** y verifica los promedios. En la comparación deben aparecer +10 mg/dL de glucosa, +10 / +4 mmHg de presión y −2 puntos porcentuales de SpO₂. Toca **Glucosa** para ir a su gráfica y alterna entre las tomas con los puntos o las flechas. En **Historial** selecciona un filtro y prueba **Guardar CSV**. Abre el archivo y comprueba que están las filas del periodo y sus notas. Vuelve a **Todas**.
4. En **Historial**, toca la toma más reciente y cambia la glucosa de 105 a 115. Deben seguir apareciendo dos tomas y el promedio de glucosa debe subir a 105 mg/dL.
5. Abre **Todas las mediciones**. Recórrela en vertical. Luego desliza la toma editada hacia un lado hasta revelar la papelera y suéltala. Elige **Cancelar** para comprobar que se conserva.
6. Toca la papelera de esa toma y confirma **Eliminar**. Debe quedar una toma en Historial y el panel debe mostrar sus valores. Cierra y vuelve a abrir la app para verificar que la toma restante sigue guardada.

| Toma | Presión (mmHg) | SpO₂ (%) | Glucosa (mg/dL) |
| --- | --- | --- | --- |
| Primera | 120/80 | 98 | 95 |
| Segunda | 130/84 | 96 | 105 |
| Promedio antes de editar | 125/82 | 97 | 100 |

## Diseño y paleta

El tema sigue el modo claro u oscuro de Android. Usa ciruela para las acciones, superficies cálidas, turquesa para oxigenación, violeta para presión y terracota para glucosa. Las pantallas muestran además el nombre y la unidad de cada medición.

Los tonos se asignan por función en `res/values/colors.xml` y `res/values-night/colors.xml`. Tomé como referencia los roles de color de Material 3. Las parejas principales de texto y fondo se revisaron contra una relación de contraste de 4.5:1.

## Pruebas

Con `./gradlew testDebugUnitTest` se prueban el deslizamiento, los límites de los filtros por fecha y la escritura del CSV con notas.

## Referencias

- [Arquitectura de aplicaciones Android](https://developer.android.com/topic/architecture)
- [Splash screen en Android](https://developer.android.com/develop/ui/views/launch/splash-screen)
- [Iconos de aplicaciones](https://developer.android.com/studio/views/create-app-icons-views)
- [Material Theme Builder](https://m3.material.io/theme-builder/)
- [Roles de color de Material 3](https://m3.material.io/styles/color/the-color-system/)
- [Contraste mínimo del texto](https://www.w3.org/WAI/WCAG22/Understanding/contrast-minimum.html)
