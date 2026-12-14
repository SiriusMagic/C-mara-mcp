# Cámara 0.9.1: estados y errores

- **Cámara que no abre:** si otra app tiene la cámara o falla al abrirse, sale «No se pudo abrir la cámara» con «Reintentar» y «Volver» (antes, pantalla negra).
- **Foto o video que no se guarda:** lo dice sobre la imagen («No se pudo guardar la foto. Prueba otra vez.») hasta el siguiente disparo (antes, nada).
- «Video dual» que no abre y «No hay una app para esto» se dicen sobre la imagen en vez de un aviso que se va solo.
- **Permiso negado para siempre:** la tarjeta lo explica y «Abrir permisos» lleva a los permisos de Cámara (antes, «Permitir» no hacía nada).
- Sin herramienta MCP ni intención en Arka: son avisos de la pantalla, no funciones nuevas.

# Cámara 0.9.0: .6, enfoque con sol y ajustes en vidrio líquido

- **Zoom .6:** el botón de gran angular aparece también cuando la cámara llega a 0.6× (antes solo se ofrecía 0.5×) y,
  en teléfonos que entregan la gran angular como cámara aparte, Cámara la busca y la usa (pasa entre .6, 1×, 2× y 5×).
- **Tocar para enfocar con exposición:** al tocar la imagen sale un anillo (enfoca y mide la luz ahí) y un sol; desliza
  arriba o abajo para aclarar u oscurecer ese punto. El anillo se apaga solo a los pocos segundos. El pellizco para
  hacer zoom sigue funcionando. No sale en «Video dual» y en Pro manda su propio dial de exposición.
- **Ajustes rápidos con deslizar:** desliza hacia arriba sobre la imagen para abrirlos y hacia abajo para cerrarlos
  (también con ˅). Sus botones, el selector de zoom y la flecha del flash pasan a vidrio líquido.
- Sin herramienta MCP ni intención en Arka: la IA nunca maneja la cámara en vivo; es solo cómo se toca la imagen.

# Cámara 0.8.0: conexión IPC con Gateway Hub

- **Sin Modo MCP, relay ni tokens:** las herramientas de Cámara solo llegan a **Arka (Gateway Hub)** por IPC nativo de
  Android firmado (`FAMILIA.md` §3): solo el paquete oficial de Arka con la misma firma, cada petición firmada con
  HMAC-SHA256 por sesión y sin puertos ni enlace público.
- **Ajustes › «Conexión IPC con Gateway Hub»:** un interruptor (apagado de fábrica), «Ir al Hub» y las últimas llamadas
  (cuándo, qué herramienta, resultado; nunca argumentos ni respuestas). Si Arka deja de llegar a Cámara, enciéndelo.
- Se borran del teléfono el token y la clave del relay que guardaba la versión anterior.
- **Sin permiso de internet:** Cámara ya no lo necesita.

# Cámara 0.7.0

- **Historial de accesos del Modo MCP:** cada petición que llega por el enlace público, o desde otra app del
  teléfono, queda anotada: cuándo, desde qué dirección, la respuesta (401 token equivocado, 429 demasiadas…) y qué
  herramienta se pidió; nunca el token ni los argumentos. Las últimas 200, solo en el teléfono y fuera de copias.
  Solo Arka (misma firma) lo lee y lo muestra en MCP › Puertos, con aviso si alguien insiste. Esta app no abre
  ningún puerto: solo el hub, con su token, llega a ella por el relay.

# Cámara 0.6.0

- **Ajustes de Stone, compartidos por toda la familia** (módulo `familia`, el mismo código en todas las apps): Ajustes
  suma **Personalización** (Temas y personalización, **Pantalla inmersiva**, Idioma), **Sistema** (Modo MCP, que abre Arka) y **Ayuda y
  acerca de Cámara** (**Opiniones y sugerencias**, **Sobre Cámara**).
- **Temas y personalización** en su propia página, como en Stone: vista previa en vivo, tema, color de acento con la
  paleta y el mezclador **«Mío»** (cualquier color), **tamaño de letra**, icono de la app y «Restablecer personalización».
- **Nueva: Pantalla inmersiva**: oculta las barras del sistema en toda la app (apagada de fábrica). Android las muestra
  un instante al deslizar desde el borde.
- **Nuevo: Idioma** dentro de la app (Español o English); se abre de nuevo en el elegido.
- **Nueva: Opiniones y sugerencias** (de Stone): reportar error (con categoría), sugerir función o enviar opinión, hasta
  4 capturas y, si quieres, versión, Android y pantalla. Nada se envía solo: eliges la app para compartirlo.
- **Nuevo: Agitar para reportar** (encendido de fábrica, se apaga en Opiniones y sugerencias): una sacudida deliberada
  abre «Reportar error» con la captura de lo que estabas viendo ya adjunta (queda en la memoria temporal de la app).
- **Nueva: Sobre Cámara**: icono, versión, Calificarnos (GitHub), Política de privacidad, Términos de servicio y Licencias
  de código abierto.

