# Cámara (cámara MCP): reglas para agentes

- Lee `ARQUITECTURA.md` (y, para los Ajustes compartidos, la sección «Ajustes compartidos de la familia» de `ARQUITECTURA.md` en Arka, `gateway-hub-mcp`) y abre solo los archivos que necesites.
- Pruebas: `cd android && ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease` (debe pasar todo).
  Nunca desactives ni saltes una prueba. Lint sin avisos nuevos.
- Cada versión: sube `versionCode` y `versionName`, copia el APK a `android/Camara-<versión>.apk` (borra el anterior)
  y anótalo en `CHANGELOG.md`.
- Reglas puras (zoom, nombres de archivo, reloj de grabación, lista de fotos, ajustes) en `data/`, con pruebas. Las
  pantallas solo pintan y avisan. Todo lo de CameraX vive en `Camera.kt`.
- La IA **nunca** hace fotos ni graba: no existe ni existirá una herramienta MCP para eso. La única excepción es la voz
  del propio usuario: el asistente de Arka (misma firma) pregunta «¿hago la foto?» y, con su «sí», abre Cámara con una
  cuenta atrás visible de 3 s que un toque cancela (`CamaraState.voiceCapture`, orden `CAPTURE` con permiso `ACT`). Por MCP solo salen ajustes, nombres
  y horas; nunca imágenes ni rutas (`uri`).
- Privacidad: fotos y videos van a la galería del teléfono (DCIM/Camera). Nada sale salvo a Arka por IPC firmado (`familia` › hub, `FAMILIA.md` §3) con el interruptor que la persona enciende; sin permiso de internet.
- Cada herramienta MCP nueva lleva su prueba en `McpTest`: lista de herramientas, llamada correcta, argumentos malos y
  «no encontrado». Las que cambian algo exigen acceso de escritura (`READ_ONLY` si no).
- Prohibido: `eval`, motores de scripts, SQL concatenado.
- Firma: la de depuración del entorno, igual que el resto de la familia.
- Cada función nueva llega con **su herramienta MCP y su intención en Arka** (o el motivo de no tenerla), con su motivo escrito (el mapa `MCP-MAPA.md` y `FAMILIA.md` vivían en Inicio, que ya no existe).
