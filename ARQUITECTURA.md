# Arquitectura de Cámara

Carpeta = package (`android/app/src/main/java/com/zirakusa/camara/`):

| Carpeta | Qué hay |
|---|---|
| `data/` | Lógica pura, con pruebas. `Shots`: `Mode`, `Flash`, `Timer`, `Ratio`, `Quality`; `Lens` (botones de zoom según la cámara, con .6 y la gran angular aparte), `Focus` (exposición del punto, deslizar), etiqueta, pellizco, nombres `IMG_`/`VID_`, reloj de grabación); `Shot` y `Shots` (las últimas 100, sin imágenes); `Settings` y `KeyValues`. `Scenes`: `Scene` (modos), `ColorStyle`, `Pixels` (color, documento, cuadrado, marca de agua), `Pro`, `Balance`, `Portrait`. |
| `ui/` | `CamaraState` (único dueño del estado: modo, cámara, zoom, cuenta atrás, grabación, última foto y ajustes; el botón grande `press`) y `CamaraApp` (`AppActions` con la vista previa). |
| `ui/screens/` | `FocusLayer` (tocar para enfocar con el sol de exposición, pellizco y deslizar para los ajustes rápidos), `LiquidGlass`, `CameraScreen` (imagen con su formato, tercios y marco de documento, zoom o 24/35/50 mm, miniatura, disparador, cambiar cámara), `CameraBars` (barra de arriba, ajustes rápidos, flash), `CameraModes` (modos, «Más» en cuadrícula o lista con iconos, qué hace cada modo y Ajustes, Pro), `SettingsScreen`, `Parts`, `Chrome` y `SettingsParts`. |
| `ui/theme/` | `Theme`: `ThemeMode` y `Accent` (amarillo de fábrica). |
| `mcp/` | Herramientas para Arka por IPC firmado (`HubLinkProvider` sobre `familia` › hub, `FAMILIA.md` §3; `McpMode` las responde): `Tokens` (`cam_…`), `CameraTools` (`camera_settings`, `camera_recent`, `camera_shot`; con escritura `camera_settings_set`; a través de `CameraData`), `McpHandler`, `McpMode` (`LiveData`) y `HubLinkProvider` (módulo `camera_`). |
| `Camera.kt` | CameraX `LifecycleCameraController` y, para «Video dual», `ProcessCameraProvider` con dos cámaras a la vez (`ConcurrentCamera` + `CompositionSettings`: una imagen y un video con las dos; reglas en `data/Dual.kt`): lente, Extensions (Retrato, Noche, HDR), Camera2 (Pro, estabilización), flash y linterna, formato, calidad, zoom, foto y video a MediaStore DCIM/Camera, sonidos del sistema. |
| `PhotoLook.kt` | Lo que se hace a la foto en memoria antes de guardarla: girar, espejo frontal, cuadrado, estilo de color o documento, marca de agua. |
| `Summary.kt` | `SummaryLines` (pura) y `SummaryProvider`: fotos y videos de hoy para Inicio. |
| `MainActivity.kt` | Crea estado y cámara, pide permisos, sigue los ajustes, botones de volumen, miniatura de la última (`thumbnail`: la de Android, o una foto reducida o un fotograma), abre la última en Luma e «Ir al Hub». |

## Ajustes compartidos (módulo `familia/`)
`android/familia` trae los Ajustes que toda la familia copia de Stone: Temas y personalización (`LookPage`: vista previa,
tema, acento con «Mío», tamaño de letra, icono), Pantalla inmersiva, Idioma, Conexión IPC con Gateway Hub, Opiniones y sugerencias (con
«Agitar para reportar» y captura) y «Sobre Cámara». El tema de la app lo envuelve con `FamiliaHost` y le pasa sus colores;
Ajustes pinta `FamiliaSettingsRows` y abre `FamiliaPageScreen`. **No se edita aquí**: el original vive en Inicio
(`laucher-mcp/android/familia`) y se copia con `python3 tools/sync_familia.py`. Sus pruebas corren con
`:app:testDebugUnitTest`.
