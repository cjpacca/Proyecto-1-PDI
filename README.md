# Tarea 1 — Procesamiento Digital de Imágenes (UCV)

Interfaz gráfica simple en **Kotlin + JavaFX 21** (estilo nativo Modena, sin CSS complejos) organizada en **MVC**, lista para conectar los requerimientos del enunciado `pdi-tarea1-2026-2.pdf` (01–17 obligatorios + Opcionales 19 y 22).

## Cómo ejecutar en IntelliJ IDEA

1. **File → Open...** y selecciona la carpeta `PROYECTO 1`.
2. Ejecuta desde el panel **Gradle** → `pdi-proyecto-1` → `Tasks` → `application` → **`run`**.

## Estructura actual (Frontend MVC)

```text
src/main/kotlin/com/ucv/pdi/
├── MainApp.kt                            # Punto de entrada JavaFX
├── model/
│   └── UiState.kt                        # Estado observable de la interfaz
├── controller/
│   └── FrontendController.kt             # Métodos para actualizar UI y eventos de controles
└── view/
    ├── MainView.kt                       # Ventana principal (Menú, ToolBar, 3 paneles, Barra de estado)
    └── components/
        ├── OperationsPane.kt             # Panel izquierdo: Color, Geom., Filtros, Lógica (Req. 22)
        ├── ImageViewport.kt              # Visor central 1:1 con línea de perfil (Req. 15)
        ├── LayersPane.kt                 # Panel derecho (pestaña Capas - Req. 17)
        ├── AnalysisPane.kt               # Panel derecho (pestaña Análisis - Req. 02, 04, 05, 15)
        ├── SimpleCharts.kt               # Gráficas Canvas (Histograma, Curva Tonal, Perfil)
        └── KernelEditorDialog.kt         # Diálogo de kernel arbitrario (Req. 19)
```

Consulta **[task.md](task.md)** para el plan de acción modulado paso a paso.
