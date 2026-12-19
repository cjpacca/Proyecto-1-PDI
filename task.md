# Plan de Acción Modulado — Tarea #1 PDI (UCV 2026-2)

Alineado al enunciado oficial **[pdi-tarea1-2026-2.pdf](pdi-tarea1-2026-2.pdf)** — **Modalidad Individual**:
- **Obligatorios:** Requerimientos **01 al 17** (incluyendo **Req. 17: Sistema de Composición por Capas**).
- **Opcionales elegidos (mínimo 2):** **Req. 19** (*Kernel arbitrario*) y **Req. 22** (*Operaciones lógicas bit a bit y enmascaramiento binario*).
- **Condiciones clave:** Algoritmos 100% propios (sin usar `ImageView` para zoom/rotaciones, sin OpenCV), incluir **`README.txt`** en la raíz, y entregar `Tarea1-CEDULA-NombreApellido.zip` antes del **viernes 13/01/2027 11:59:59 am (GMT-4)** a `pdiucv@gmail.com`.

> **Paquetes sugeridos para tu backend (bajo `src/main/kotlin/com/ucv/pdi/`):**
> - `model/` → tus clases `Imagen` (`imagen[fila][columna]`), `Capa`, `DocumentoCapas` e `Historial` (junto a `UiState.kt`).
> - `io/` → lectores/escritores BMP, PNG, Netpbm ASCII y detector de profundidad mínima.
> - `processing/` → `compositing/`, `analysis/`, `color/`, `geometry/`, `filters/`, `logic/`.
> - `controller/FrontendController.kt` → puente único ya conectado a todos los controles.
> - `src/test/kotlin/com/ucv/pdi/` → pruebas JUnit 5.

---

## Módulo 0 — Verificación del Frontend Simple *(Completado)*

- [x] **Ejecutar en IntelliJ IDEA (`Gradle → application → run`)**
  - Comprobar la ventana nativa con los paneles: izquierdo (`Color`, `Geom.`, `Filtros`, `Lógica`), central (`ImageViewport` 1:1), derecho (`Capas` y `Análisis`) y barra inferior.
- **API ya existente en `FrontendController.kt` para actualizar la pantalla:**
  - `showImage(image, metadata)`, `updateMetadata(metadata)`, `updateHistogram(data)`, `updateTonalCurve(curve)`, `updateLineProfile(profile)`, `setLayers(items, activeId)`, `setSecondaryMaskName(name)`, `setHistoryFlags(canUndo, canRedo)`, `setStatus(message)`.

---

## Módulo 1 — Núcleo de Datos: Imagen, Capas e Historial (`model/`) *(Completado)*

> Diseñar las capas desde el principio evita reescribir todas las operaciones cuando implementes el Req. 17: cada filtro o ajuste simplemente opera sobre `documento.capaActiva`.

- [x] **1.1 Crear `Imagen.kt` con acceso `imagen[fila][columna]`**
  - **Archivo creado:** `src/main/kotlin/com/ucv/pdi/model/Imagen.kt`
  - **Implementado:**
    - `val imgMatriz: Array<IntArray> = Array(alto) { IntArray(ancho) }` en ARGB (`0xAARRGGBB`) + `operator fun get(fila: Int): IntArray = imgMatriz[fila]`.
    - `bitsPixel`, `nombreArchivo`, `formatoOrigen`.
    - Helpers inline `argb(r, g, b, a = 255)`, `alfa(p)`, `rojo(p)`, `verde(p)`, `azul(p)`, `clampByte(v)`, `luminancia(p)` y fábrica `Imagen.vacia(...)`.
    - `copy()` (copia profunda fila por fila) y `toFxImage(): WritableImage` usando `PixelWriter.setPixels(...)` por fila.
- [x] **1.2 Crear `Capa.kt` y `DocumentoCapas.kt` (base del Req. 17)**
  - **Archivos creados:** `src/main/kotlin/com/ucv/pdi/model/Capa.kt` y `src/main/kotlin/com/ucv/pdi/model/DocumentoCapas.kt`
  - **Implementado:** `Capa(id, nombre, imagen, visible, opacity, blendMode, dx, dy, scale)` con `copy()` y `toViewItem()`; `DocumentoCapas` con pila ordenada (`0` = superior), `capaActiva`, `imagenOriginal`, `mascaraSecundaria`, operaciones de pila y `DocumentoSnapshot` (`crearSnapshot` / `restaurarSnapshot`).
- [x] **1.3 Crear `Historial.kt` (Undo / Redo) y helpers en `FrontendController.kt`**
  - **Archivo creado:** `src/main/kotlin/com/ucv/pdi/model/Historial.kt`
  - **Conectado en `FrontendController.kt`:** `documento`, `historial`, `sincronizarUi()`, `editarCapaActiva(...)`, `onUndo()`, `onRedo()` y `onResetOriginal()`.

---

## Módulo 2 — Carga de Imágenes: BMP, PNG y Netpbm (`io/`) *(Completado)*

- [x] **2.1 Lector Netpbm (`P1`–`P6`)**
  - **Archivo creado:** `NetPMB.kt` (`package com.ucv.pdi.io`) — soporta ASCII (`P1`–`P3`), binario (`P4`–`P6`), comentarios `#` y escalado por `maxVal`.
- [x] **2.2 Lectores BMP y PNG conservando `bpp` real**
  - **Archivos creados:** `BMP.kt` (lee `biBitCount` en offset `28` Little-Endian), `PNG.kt` (`ImageIO` + `colorModel.pixelSize`) y `LoadImage.kt` (despachador por extensión).
- [x] **2.3 Conectar carga en `FrontendController.kt`**
  - Conectados `elegirArchivoImagen`, `onOpenFile` y `onLayerAddFromFile`.

---

## Módulo 3 — Análisis y Gráficas (Req. 02, 04, 05 y 15 — `processing/`) *(Completado)*

- [x] **3.1 Información de la imagen (Req. 02)**
  - **Archivo creado:** `src/main/kotlin/com/ucv/pdi/processing/imgAnalysis.kt` (`GeneralInfo`, `Colors` con `BitSet(1 shl 24)`).
  - **Conectado en `FrontendController.kt`:** `onRefreshInfo()` → `updateMetadata(...)`.
- [x] **3.2 Histograma (Req. 05) y Curva Tonal (Req. 04)**
  - **Implementado:** `Histograma` (`red`, `green`, `blue`, `lum`) y `CrearTonal(s, F)` (`TonalCurveSeries`).
  - **Conectado en `FrontendController.kt`:** `updateHistogram(...)` y `updateTonalCurve(...)`.
- [x] **3.3 Curva de Perfil de Línea (Req. 15)**
  - **Implementado:** `perfilDeLinea` (`HORIZONTAL`, `VERTICAL` y `SEGMENT` con Bresenham).
  - **Conectado en `FrontendController.kt`:** `onProfileLineSelected(selection)` y recálculo automático en `onRefreshInfo()`.
  - **Nota / Repaso pendiente:** Hablar más adelante en profundidad sobre el modo por segmento (algoritmo de **Bresenham**).

---

## Módulo 4 — Color, Puntuales y Geometría (Req. 01, 03, 06, 07, 08 y 09 — `processing/`) *(Completado)*

> Aplicar siempre mediante `editarCapaActiva(...)` para que funcione de inmediato con una imagen y automáticamente con múltiples capas al llegar al Módulo 8.

- [x] **4.1 Color (Req. 01 y 03)**
  - **Archivo creado:** `src/main/kotlin/com/ucv/pdi/processing/ColorTransform.kt` (`EscalaGrises`, `EscalaColor`, `Negativo`).
  - **Conectado en `FrontendController.kt`:** `onGrayscale`, `onColorScale`, `onNegative` (+ Curva Tonal `255 - r`).
- [x] **4.2 Umbralización sencilla y múltiple (Req. 07)**
  - **Implementado en `ColorTransform.kt`:** `UmbralSencillo`, `nivelUmbral`, `UmbralMultiple`.
  - **Conectado en `FrontendController.kt`:** `onSingleThreshold`, `onMultipleThreshold` (+ Curva Tonal escalonada).
- [x] **4.3 Brillo y Contraste (Req. 06)**
  - **Implementado en `ColorTransform.kt`:** `crearCurvaBrilloContraste`, `BrilloContraste` (LUT de 256 entradas).
  - **Conectado en `FrontendController.kt`:** `onBrightnessContrast(brightness, contrast)` (+ `updateTonalCurve`).
- [x] **4.4 Zoom propio y Rotaciones/Espejos (Req. 08 y 09)**
  - **Archivo creado:** `src/main/kotlin/com/ucv/pdi/processing/GeometryTransform.kt` (`RotarGrados`, `Rotar`, `pixelOrigen`, `interpolarCanal`, `Zoom` con Vecino Más Próximo e Interpolación Bilineal).
  - **Conectado en `FrontendController.kt`:** `onZoom`, `onRotate`, `onFlip`.
  - **Nota / Repaso pendiente:** Hablar más adelante en profundidad sobre la **Interpolación Bilineal** (Req. 08).

---

## Módulo 5 — Filtros Espaciales, Bordes, Gradiente, Perfilado y Kernel Arbitrario (Req. 10–14 y Opcional 19 — `processing/filters/`)

- [ ] **5.1 Convolución genérica `2×1`/`1×2` hasta `7×7` (Req. 14)**
  - **Dónde crear:** `src/main/kotlin/com/ucv/pdi/processing/filters/SpatialFilters.kt`
  - **Funciones sugeridas:** `convolve(img, rows, cols, weights, divisor, offset, absResult = false)` con `anchorR = rows / 2`, `anchorC = cols / 2` y borde clamped (`coerceIn`).
- [ ] **5.2 Promedio, Mediana y Gaussiano (Req. 10)**
  - **Conectar en `FrontendController.kt`:** `onMeanFilter(rows, cols)`, `onMedianFilter(rows, cols)`, `onGaussianFilter(rows, cols, sigma)`.
- [ ] **5.3 Sobel, Prewitt, Roberts, Gradiente y Perfilado (Req. 11, 12 y 13)**
  - **Conectar en `FrontendController.kt`:** `onEdgeFilter(operator, rows, cols)`, `onGradientFilter(rows, cols)`, `onSharpenFilter(rows, cols, strength)`.
- [ ] **5.4 Kernel arbitrario (Requerimiento Opcional 19)**
  - **Conectar en `FrontendController.kt`:** `onCustomKernel(kernel: KernelInput)` ajustando el escalado/valor absoluto según `kernel.goal` (`"Suavizado"`, `"Perfilado"`, `"Detección de bordes"`).

---

## Módulo 6 — Operaciones Lógicas Bit a Bit y Enmascaramiento Binario (Requerimiento Opcional 22 — `processing/logic/`)

- [ ] **6.1 Carga de 2da imagen/máscara y generador binario**
  - **Dónde crear:** `src/main/kotlin/com/ucv/pdi/processing/logic/LogicAndMasking.kt`
  - **Funciones sugeridas:** `generateBinaryMask(w, h, shape, sizePercent, inverted)` y `alignImages(a, b, sizePolicy)` (`"Recortar al mínimo"`, `"Rellenar con 0"`, `"Reescalar máscara"`).
  - **Conectar en `FrontendController.kt`:** `onLoadSecondaryMask(owner)`, `onGenerateBinaryMask(shape, sizePercent, inverted)`, `onClearSecondaryMask()`, llamando `setSecondaryMaskName(...)`.
- [ ] **6.2 Bitwise (`AND`, `OR`, `XOR`, `NOT`, `NAND`, `NOR`) y Enmascaramiento**
  - **Conectar en `FrontendController.kt`:** `onBitwiseOp(operator, sizePolicy)` y `onApplyBinaryMask(sizePolicy)`.

---

## Módulo 7 — Guardado sin Desperdicio (Req. 16 — `io/`)

- [ ] **7.1 Detector de profundidad mínima de bits (Req. 16)**
  - **Dónde crear:** `src/main/kotlin/com/ucv/pdi/io/DepthAnalyzer.kt`
  - **Regla:** `1 bpp` si solo hay `{0, 255}` en gris, `8 bpp` si todos cumplen `R == G == B`, `24 bpp` en otro caso.
- [ ] **7.2 Escritura óptima en Netpbm ASCII, BMP y PNG (Req. 16)**
  - **Dónde crear:** en `NetPMB.kt` (`P1`/`P2`/`P3` ASCII), `BMP.kt` (1 bpp paleta B/N, 8 bpp paleta gris, 24 bpp BGR + padding a 4 bytes) y `PNG.kt` (`TYPE_BYTE_BINARY`, `TYPE_BYTE_GRAY`, `TYPE_3BYTE_BGR`).
  - **Conectar en `FrontendController.kt`:** `onSaveFile(owner)`.
  - **Verificación:** comprobar en terminal con `file salida.bmp` y `file salida.png` que reporten `1-bit`, `8-bit` o `24-bit` reales.

---

## Módulo 8 — Sistema de Composición por Capas (Req. 17 Obligatorio) y Entrega Oficial

- [ ] **8.1 Parte 1 — Conectar gestión completa de la pila de capas en `FrontendController.kt`**
  - Conectar a `documento` + `historial` + `sincronizarUi()`: `onLayerSelected`, `onLayerAddEmpty`, `onLayerDuplicate`, `onLayerDelete`, `onLayerMoveUp`, `onLayerMoveDown`, `onLayerRename`, `onLayerVisibility`.
- [ ] **8.2 Parte 2 — Transformación independiente por capa (`dx`, `dy`, `scale`)**
  - **Dónde crear:** `src/main/kotlin/com/ucv/pdi/processing/compositing/LayerCompositor.kt`
  - **Conectar en `FrontendController.kt`:** `onLayerTransform(layerId, dx, dy, scale)`.
  - **Recomendación:** Reutilizar tu lógica de muestreo inverso / interpolación del Módulo 4: `lx = (cx - dx) / scale`, `ly = (cy - dy) / scale`.
- [ ] **8.3 Parte 3 — Opacidad ($\alpha \in [0, 1]$) y Modos de Fusión (mínimo 5, incluyendo `Normal`)**
  - **Dónde crear:** `src/main/kotlin/com/ucv/pdi/processing/compositing/BlendModes.kt`
  - **Modos ya listados en `LayersPane.kt` (elige al menos 5, `Normal` obligatorio):**
    - `Normal`: $S$
    - `Multiplicar`: $B \cdot S$
    - `Trama`: $1 - (1 - B)(1 - S)$
    - `Superponer`: $2BS$ si $B < 0.5$, si no $1 - 2(1-B)(1-S)$
    - `Diferencia`: $|B - S|$
    - `Oscurecer`: $\min(B, S)$ · `Aclarar`: $\max(B, S)$
    - Referencia oficial: [W3C Compositing 1](https://www.w3.org/TR/compositing-1/#blending).
  - **Conectar en `FrontendController.kt`:** `onLayerOpacity(layerId, opacity)` y `onLayerBlendMode(layerId, blendMode)`.
- [ ] **8.4 Compositor en tiempo real y Acoplar (`Flatten`) + Exportación**
  - Cambiar 1 línea en `sincronizarUi()` para renderizar `LayerCompositor.compose(documento)` en vez de solo `capaActiva.imagen`.
  - Conectar `onFlattenLayers()` y asegurar que `onSaveFile` exporta la composición acoplada sin desperdicio de bits.
- [ ] **8.5 Archivo obligatorio `README.txt` y `.zip` final**
  - Crear `README.txt` en la raíz indicando: nombre/cédula, los **5+ modos de fusión** implementados (Req. 17), los opcionales implementados (**19 y 22**), y el **criterio de diferencia de tamaño** usado en el Req. 22.
  - Empaquetar como **`Tarea1-CEDULA-NombreApellido.zip`** y enviar a `pdiucv@gmail.com`.
