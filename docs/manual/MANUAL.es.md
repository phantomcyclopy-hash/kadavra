# Kadavra — manual (v1.18.0)

Hecho a partir de las propias descripciones de la app sobre sus módulos, páginas y controles. En la app: ? en el panel de un módulo.

## Primeros pasos

- **Las pistas** están arriba: añade una (+) y elige su tipo — Kadavra (audio y sus módulos), Lambda (ruido, drones, imágenes), Sapphire (composición). La sesión de la pista seleccionada decide qué módulos ofrece el panel.
- **El arpegiador** (1.18.0): en un canal, **+ Añadir** → Arpegiador. Arriba, lo que toca en dos compases; **Empezar desde…** trae arpegios listos, **Sorpréndeme** crea uno al azar. **NOTAS**: el orden, la velocidad de los pasos, las octavas, la duración, cuándo recomienza. **PASOS**: un patrón de hasta 32 pasos — toca uno para elegirlo, otra vez para silenciarlo, dibuja sobre ellos para las velocidades; cada uno tiene su nota, octava, semitonos, redoble, azar y duración, o se liga al anterior. **RITMO**: golpes repartidos por igual en los pasos, azar, swing, redobles. **AFINACIÓN**: subida en cada ciclo, una segunda voz, la escala de la canción. **SENSACIÓN**: velocidades, acentos, rasgueo, tiempo suelto. El teclado lo toca en vivo mientras se mantienen las teclas; **≡ → Convertir en notas** lo escribe.
- **Canciones grandes** (1.18.0): los canales y efectos se preparan en segundo plano; cuando un sonido o un efecto no cabe en la memoria del teléfono, queda fuera y se avisa. Si Android cierra la app, el siguiente inicio dice por qué.
- **La aguja y el teclado** (1.17.2): toca o arrastra en los números de compás del Tracker para poner la aguja donde la canción debe empezar a sonar; en horizontal, el teclado del canal se pliega a su barra (⌨ Keys) y también aparece con un efecto abierto; una canción suena hasta el final aunque haya marcadores en la línea de tiempo de Kadavra.
- **Teclas y velocidad** (1.17.1): las teclas del piano roll, a la izquierda, se pueden tocar — una tecla suena mientras se mantiene, y al deslizar suenan las teclas que cruza el dedo; una nota dibujada conserva la velocidad de la última nota colocada, tocada o cambiada, igual que conserva su duración.
- **Los módulos** se eligen con ‹ › arriba. Todo queda a la vista (1.17): las pestañas de las páginas pasan a varias líneas, y una página muestra todos sus grupos, uno debajo de otro, con una línea fina entre ellos. El panel se desplaza cuando es más alto que la pantalla. Ningún consejo tapa la pantalla (0.75): ante la duda, el **?** — arriba de cada módulo y en la fila superior de Sapphire — abre este manual. Un doble toque en un deslizador lo vuelve a su valor por defecto y, mientras lo arrastras, su valor flota encima (con "fino" cuando el dedo se aleja del deslizador para pasos más finos).
- **La forma de onda** (0.77) es donde se edita el audio. **Toca**: el cursor de reproducción va ahí. **Arrastra** con un dedo: desplazar; con dos: zoom. **Mantén pulsada una región**: queda seleccionada — arrastra sus **bordes** para recortarla, sus **tiradores de fundido** redondos (esquinas superiores) para ajustar los fundidos, o **mantén pulsado y arrastra** su cuerpo para moverla; los bordes se ajustan a otros bordes, al cursor y a los marcadores. **Mantén pulsado y arrastra** en cualquier otro sitio: una selección de tiempo, cuyos **bordes** también se pueden arrastrar. Arrastrar un borde o un fundido con el dedo por encima o por debajo de la fila es más preciso (y no se ajusta). Los botones sobre la forma de onda siguen lo seleccionado — una región (dividir, duplicar, invertir, ganancia, eliminar…), una selección de tiempo (fundido de entrada, fundido de salida, silencio, recortar, ajustar, copiar, cortar, pegar, eliminar, bucle, normalizar; todo Twilight es su propio módulo) — y **⋯** muestra todos los botones. Deshacer ↶ y Rehacer ↷ siempre están ahí; el scrub se activa en el ⚙.
- **En Sapphire** (0.78) **Deshacer** ↶ y **Rehacer** ↷ están siempre en la fila superior: en el Tracker, el piano roll, un canal, el master. La pantalla de un canal tiene un **teclado** abajo (**⌨ Teclas** lo abre o lo pliega; se recuerda): varios dedos tocan acordes, un dedo deslizándose toca cada tecla por la que pasa; − y + cambian la octava, Vel la fuerza con que toca. Suena a través del instrumento, los efectos y el master del canal, así que cualquier cambio se oye al momento. En el piano roll, una nota seleccionada tiene su propio punto de duración; con varias, un punto abajo a la derecha de la selección muestra su duración común (o "mixta") y las cambia todas; el anillo de arriba a la derecha las estira en proporción.
- **Reproducción** (0.81): el botón junto al transporte indica cómo avanza — **→ Adelante** sigue más allá del final hasta que pares, **↺ Bucle** vuelve a donde empezó cuando termina el contenido (o el marcador de fin). ⟳ sigue repitiendo entre los marcadores.
- **Las cabeceras del Tracker** (0.81) tienen **S** (solo: solo suenan los canales en solo) y **M** (silencio) — desde la 0.86, dos botones redondos de vidrio esmerilado claro que se iluminan en su color al activarse; en horizontal, el osciloscopio ocupa la mitad inferior de la cabecera. La pantalla de un canal tiene S junto a M. En el piano roll, arrastrar en cualquier punto del recuadro de una selección mueve todas las notas seleccionadas.
- **La columna del master** (0.84) es la primera del Tracker — a la izquierda (en vertical) o arriba (en horizontal), tan ancha como un canal: su nombre y su osciloscopio; toca su cabecera para abrir su pantalla. No es un canal, así que no se puede mover ni quitar, y los canales que se arrastran sobre ella quedan justo después.
- **La automatización del master, en bloques** (0.85): la propia columna del master contiene los bloques de su volumen — la mezcla (0.86). Un toque en un hueco: + Bloque aquí (cuatro pulsos, al nivel de ese punto), o + Fila de automatización para el tempo o sus efectos, en filas (AUTO M) a su lado, como en un canal. Toca un bloque para seleccionarlo, otra vez para dibujarlo; arrástralo para moverlo; mantenlo pulsado para Editar, Duración, Eliminar. Los bloques de una fila no se solapan; fuera de ellos la curva se mantiene. Una canción con curvas de master antiguas recibe un bloque por curva, sobre sus puntos (el mismo sonido).
- **Una canción nueva empieza sin canales** (0.87): el **+** del Tracker añade lo que la canción necesita, una cosa a la vez — un bloque (en un canal de instrumento nuevo, en el cursor), audio (un canal de audio nuevo), un canal vacío, un bloque de mezcla en el master o una fila de automatización del master. Las cabeceras muestran un nombre corto: el del canal, o su número y lo que toca.
- **El master funciona como un canal** (0.87): un toque en un hueco suyo abre el mismo menú pequeño — + Bloque (la mezcla en su columna; el de la fila en una fila), + Automatización (el tempo, sus efectos), Pegar; mantener y mover marca sus bloques junto con los de los canales (se mueven, copian y eliminan juntos); un bloque seleccionado tiene un punto de duración al final.
- **La vista** (0.87): Más… → Vista: sigue a la aguja (solo mientras suena la canción; un dedo en la cuadrícula la pausa un momento) o se queda donde la dejes. Tocar un bloque, una selección o una edición nunca la mueve, ni en el Tracker ni en el piano roll. Los nombres cerca del borde continúan bajo el lado que se difumina en lugar de partirse en una columna de letras.
- **La columna de un canal es toda de sus bloques** (0.85): la franja estrecha de volumen de la derecha ya no está. El volumen de un canal se automatiza como cualquier otra cosa: + Automatización → Mezcla → Volumen, en su propia fila.
- **Añadir después / Añadir antes** (0.85): el menú de un canal (mantén pulsada su cabecera, o el ≡ de su pantalla) añade un canal vacío justo después (a su derecha, o debajo en horizontal) o justo antes.
- **Opciones de una nota** (0.85): Copiar, Eliminar, Ajustar, Más… aparecen al mantener pulsada una nota, o para un grupo de dos o más notas — no al dibujar o tocar una nota. Flotan apartadas del anillo de estiramiento y del punto de duración del grupo.
- **Marcar bloques** (0.84): mantén pulsado en la cuadrícula del Tracker y mueve el dedo: los bloques por los que pasa quedan marcados juntos (un bloque ya seleccionado se suma) y un recuadro claro los rodea. Arrastrar en cualquier punto de ese recuadro los mueve todos, en el tiempo y entre canales (los bloques de automatización mantienen su fila). Sus pastillas (0.86): **Copiar** (tal como están colocados), **Eliminar**, **Listo**; el menú rápido de un hueco tiene entonces **Pegar**: el primer bloque ahí, el canal más bajo en ese, los demás donde estaban. Un toque en un hueco los suelta; un toque en un bloque lo selecciona solo. Mantenido quieto y soltado, un bloque sigue abriendo su menú, y un hueco, su menú rápido.
- **Dibujar mientras suena** (0.84): mientras la canción suena, las notas dibujadas o movidas en el piano roll quedan en silencio (suenan cuando llega la aguja); en parada, suena una nota guía cada vez que una nota se arrastra arriba o abajo. **↺ Bucle** vuelve en cuanto termina el último bloque; si empieza en el silencio posterior, ese silencio se reproduce una vez primero.
- **Los canales de Sapphire** empiezan vacíos. Toca la cabecera de un canal en el Tracker para abrir su pantalla y usa **+ Añadir** para incluir módulos: instrumentos (Kadavra Console, oscilador, sintetizador FM, cuerda pulsada, sampler, SoundFont, caja de ritmos, patch modular), el arpegiador, efectos. Cada módulo se suma al sonido en su lugar, de arriba abajo, y nada se reemplaza: un efecto actúa sobre lo que va antes, así que en oscilador → Wagner → oscilador el segundo oscilador suena sin efecto. Arrastra una caja para reordenar; su ≡ la copia (pégala en cualquier canal con + Añadir), la duplica o la quita.
- **Kadavra Console** (0.63): + Añadir → Kadavra Console — el banco de sonidos propio de la app, redondo y suave, a los 32 kHz de una consola: los 128 instrumentos General MIDI por familia (piano, percusión cromática, órgano, guitarra, bajo, cuerdas, conjunto, metales, lengüeta, flautas, synth lead, pads y efectos, étnicos, percusivos, efectos de sonido), las voces Kadavra (Upright Piano, Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Spiccato Strings, Breathy Flute, Aero Pad, Sky Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle, Console Chirp) y tres kits en el mapa de batería General MIDI (Console; Bossa, con escobillas, aro y surdo; Aero, con gotas de agua y cristal). Suena como un módulo SoundFont (envolvente, tono, nivel). También aparece en la lista de SoundFonts del banco. Créditos: piano, Salamander Grand Piano V3 de Alexander Holm (CC-BY 3.0); cuerdas, metales, maderas y piano vertical, VSCO 2 Community Edition de Versilian Studios (CC0); láminas, arpa, clave, saxo, kalimba y percusión, VCSL (CC0); el resto lo sintetiza Kadavra.
- **Console Bank 2** (0.82): los instrumentos responden al toque. El piano tiene cuatro dinámicas grabadas, los instrumentos percutidos y pulsados un ataque más suave y oscuro, las grabaciones sus tomas suaves y fuertes: toca suave y cambia el sonido, no solo su nivel. Cuerdas, metales y maderas ahora son grabaciones. El teléfono suena mientras se mantiene la tecla; el antiguo es Console Chirp. A velocidad máxima, todos los demás instrumentos suenan como antes, y las canciones hechas con el primer banco lo conservan.
- **Canales de automatización** (0.64): en el Tracker, + Automatización (un toque en un hueco) añade un canal de automatización junto al canal, tan ancho como un canal, para uno de sus parámetros; su cabecera dice AUTO y lo que mueve, y una línea translúcida marca el valor por defecto del parámetro. Sus bloques muestran su curva; Editar la abre para dibujar: con **✎ Dibujar** activado, un dedo que pasa traza la curva, punto unido a punto con rectas (un zigzag que sigue al dedo, nunca escalones; lo que cubre se reemplaza), dos dedos mueven y hacen zoom; **✋ Mover** desplaza con un dedo como antes. Un toque añade un punto, arrastrar mueve uno, mantener pulsado cambia su forma (escalón, recta, curvas); el valor por defecto se ve como una línea translúcida. Desde la 0.83, un ajuste automatizado de delay o reverb se calcula junto a la reproducción, no dentro de ella, así que una línea en movimiento no arriesga un clic; un renderizado lo aplica igualmente en su sitio, siempre igual.
- **El Tracker en horizontal** (0.66; en General desde la 1.2.0): General (el ⚙ de la barra) → TRACKER **⇅ Vertical** / **⇆ Horizontal** — el tiempo de izquierda a derecha, los canales en filas, sus cabeceras a la izquierda, números de compás arriba, canales de automatización como filas bajo su canal; notas y curvas suben. Todo funciona igual, girado; la elección se recuerda.
- **Sonido de inicio** (0.67–0.75): al abrir la app, una vez cargada, suena el sonido de Kadavra y el logo cobra vida en menos de un segundo — sus puntos rellenitos y brillantes llegan desde todas partes con el golpe del sonido, cada uno con vida propia, giran alrededor de la esquina superior izquierda cada vez más rápido y luego se juntan en el logo con un leve rebote, apagándose su brillo, donde nace el logo; la pantalla de detrás se enfoca desde un desenfoque. Lo marca el propio sonido (no el giro de la pantalla). El botón **Sonido de inicio** del Manual lo desactiva o activa. Los puntos del logo son ligeramente nacarados, sin sombra (0.74).
- **El banco de sonidos**: los SoundFonts y samples que importas quedan en la app para todas las canciones (+ Añadir → SoundFont o Sampler los lista, con Importar). Un módulo SoundFont muestra su preset en grande (‹ ›, Presets… con búsqueda) y tiene su propia envolvente, tono y nivel; "Guardar en el banco" guarda un módulo con sus ajustes. Una canción copia lo que usa.
- **Otros formatos de instrumento** (0.61): Importar… en la lista de SoundFonts admite un .sf2, un **.sf3** (sus samples comprimidos decodificados) o un **.zip** (o .dslibrary) de instrumentos **SFZ** o **DecentSampler** con sus samples — cada uno se convierte en un preset de un SoundFont del banco: se conservan zonas de tecla y velocidad, notas raíz, afinación, volumen, panorama, bucles y la envolvente de volumen (no filtros, modulación, disparos de release ni keyswitches; de los round robin, el primero).
- **El sampler**: + Añadir → Sampler toma un sample del banco, cualquier archivo de audio (WAV, MP3, FLAC, OGG…) o una pista en el cursor. En SAMPLE, arrastra S y E para quedarte con un momento, L para hacer bucle; Normalizar, Hallar nota (ROOT afinado), Invertir, fundidos, Cortes (en los transitorios o iguales, uno por tecla), una vez o mientras se mantiene, con su propia altura o la de las teclas.
- **La caja de ritmos**: + Añadir → Caja de ritmos. PADS: 16 pads (toca uno para oírlo y editarlo), cada uno un golpe sintetizado (bombo, caja, palmada, charles, toms, aro, cencerro, platillo, clave, zap, ruido, gota de agua, shaker) o un sample (banco, una pista, cualquier archivo de audio), con afinación, caída, nivel y panorama; PAD: tono, chasquido, drive, grupo de corte (el charles cerrado corta al abierto), invertir, inicio y fin de un sample; KIT: Boom, Punch, Synthwave, Bossa (bombo de fieltro, aro, escobilla, shaker, surdo, agogó, triángulo, pandero; algo de swing), Aero (bombo redondo, chasquido, gotas de agua, burbuja, cristal, campanita, destello), Crushed, Lo-fi, Trap, Techno. PASOS: una cuadrícula de los pads sobre el bloque del canal (+ 1 compás crea uno): toca un paso para activarlo o desactivarlo, mantenlo pulsado para editarlo — velocidad, probabilidad, ratchet (el golpe repetido dentro del paso, con altura y velocidad variando), cuadrícula (1/8, 1/16, 1/32, tresillos), swing, rellenar un pad (cada paso, contratiempos, pulsos…). Los pasos son notas normales: el Tracker y el piano roll también los muestran. Un paso puede tocar su pad **al revés** (REVERSE; las teclas una octava y una tercera por encima de los pads, 52–67, los tocan al revés).
- **Breaks**: KIT → Cortar un break… — un loop (del banco, de una pista en el cursor o de cualquier archivo de audio) cortado en sus golpes o en 8 o 16 trozos iguales sobre los pads (se cortan entre sí), afinado para durar 1, 2 o 4 compases al tempo de la canción, y su propio orden escrito en un bloque nuevo, listo para reordenar, repetir e invertir.
- **Stutter** (+ Añadir → Breaks y suciedad): un beat repeat — cada pulso, 2 pulsos, compás…, desde DÓNDE y DURANTE CUÁNTO, se captura y repite un trozo de la CUADRÍCULA (1/4 a 1/64, tresillos), cada repetición con más FADE y PITCH, al revés si se pide, con una PROBABILIDAD decidida siempre igual. **Crusher**: drive hacia una forma (suave, dura, pliegue, rectificación), frecuencia de muestreo, bits, tono, salida. Ambos funcionan también en pistas, buses y el master, al pulso de la canción.
- **Synthwave** (0.62): + Añadir → **Sintetizador FM** (dos operadores: RATIO, DEPTH, DEPTH DECAY, DEPTH HOLD, FEEDBACK — pianos eléctricos, campanas, bajos), osciladores con hasta 7 voces al unísono (un supersaw); efectos **Chorus** (modos I, II, I+II o libre) y **Pump** (el nivel baja en cada pulso, 1/8, 1/2 o compás y vuelve siguiendo una curva: el bombeo de sidechain al ritmo de la canción).
- **Módulos más profundos, sin presets** (0.65): los sonidos se construyen, no se eligen — + Añadir ofrece solo módulos. **Cuerda pulsada** (Karplus–Strong): BRIGHTNESS (de fieltro a púa), RING (segundos hasta apagarse en el do central; las notas graves duran más), POSITION (cerca del puente fino, en el centro redondo); con la envolvente, el filtro, los LFO y la modulación de cualquier módulo — guitarras, arpas, kotos, bajos, campanas pulsadas. Todo módulo de oscilador, FM y cuerda tiene un modo de filtro **FORMANT** (tres resonancias vocálicas: el deslizador de corte pasa a ser VOWEL, u o a e i, y se mueve con la envolvente del filtro, los LFO y la modulación — bajos que hablan, coros, barridos de vocales) y **DRIVE** (saturación tras el filtro).
- **Todo a la vista** (1.17.0): se muestran todas las páginas y grupos de un módulo (sin Mostrar más); las envolventes y los LFO se dibujan como suenan, cada uno junto a sus controles, con el tiempo de cada etapa escrito debajo.
- **Más estable en el teléfono** (1.16.4): los hilos de audio le dicen a Android cuánto puede tardar cada bloque, para que el sistema los mantenga lo bastante rápidos (Android 12 o más nuevo); el diagnóstico muestra si lo hizo y qué tipo de build midió.
- **Organismo** (1.16.3): una fuente de modulación que siente lo que oye como Biology de Lambda — energía, brillo o actividad — frente a lo que ha oído hace poco, para seguir la mezcla; MOOD define cuán despacio, y respira un poco por sí mismo.
- **Una imagen como partitura** (1.16.2): toca un lugar vacío de un canal → Picture… → Steps (celdas encendidas como pasos en semicorcheas de una escala mayor, los graves abajo) o Chords (los colores como un acorde por compás): un nuevo bloque de notas, para tocar con cualquier instrumento y editar como cualquier otro.
- **Tomas** (1.16.1): TAKE en la página de la canción da otra interpretación de la misma canción — las probabilidades de las notas, los arpegios y el azar de cada modulador sorteados de nuevo; volver a 0 es la canción como se hizo.
- **Grabar (Bake)** (1.16.0): en la pestaña MOD de un efecto, Bake escribe lo que mueve un control en una fila de automatización a lo largo de toda la canción — los mismos valores que la modulación da al tocar — y quita la modulación, para poder dibujar a mano; solo se graba lo que no necesita sonido. Todo control que una modulación mueve ahora también se puede automatizar.
- **Listo antes de tocar** (1.15.1): unos segundos después de abrirse la app, cada efecto e instrumento se toca una vez en silencio, en copias, para que el teléfono ya haya compilado su código cuando los uses — sin tirones la primera vez; el benchmark muestra el bloque más lento de cada caso después del primer segundo.
- **Presión y timbre por nota** (1.15.0): dos fuentes de ruta del sintetizador de capas, de cada nota — presión (MPE, aftertouch) y timbre (CC 74 de MPE, deslizando por la tecla) — para que presionar o deslizar mueva solo el filtro, el nivel o la forma de esa nota.
- **Distorsión y sintetizador modular más rápidos** (1.14.1): la distorsión con sobremuestreo, las alturas de los instrumentos y el filtro modulado de CINDY usan mucho menos procesador — el mismo sonido, muestra por muestra.
- **Instrumentos más rápidos** (1.14.0): cada fuente del sintetizador de capas corre como su propia rutina compilada — el mismo sonido, una fracción del procesador; el benchmark en Settings → Diagnostics ahora mide también los efectos e instrumentos añadidos desde la 1.7.
- **Velazquez como instrumento** (1.13.5): + Add → Velazquez lee una imagen en una wavetable — cada franja vertical un ciclo, su luz a una altura el armónico de ahí (graves abajo), una franja negra en silencio — y la toca de izquierda a derecha y de vuelta bajo las teclas; en el editor de wavetable, Picture… llena los cuadros de una tabla del mismo modo.
- **Guglielmo como instrumento** (1.13.4): + Add → Guglielmo toca su ruido y drone desde las teclas — cada nota con su propio banco resonante en sus parciales (MODES, RESONANCE, STRETCH, COLOR) y su propia pared de osciladores desafinados (WALL, SPREAD), su propio caos curvando el banco (CHAOS, SPEED); el movimiento SHAPE mueve la resonancia.
- **Mouton como insert** (1.13.3): el estiramiento de Mouton mira muy adelante y no puede ir en vivo; + Add → Mouton es su forma en vivo — FREEZE retiene cada banda de lo que entra (su nivel y su propia altura) sin fin, SMEAR deja que las bandas se arrastren y crezcan, SCATTER deshace sus fases en el sonido estirado del modo Extreme, WIDTH separa los dos lados, WINDOW cambia nitidez en el tiempo por nitidez en la altura, BLEND lo mezcla con el canal.
- **Safo como insert** (1.13.2): + Add → Safo pone una nube granular en cualquier canal — granos de los últimos 4 s que entraron, retrasados por BACK, dispersos por SPRAY, afinados por PITCH ± SPREAD, algunos al revés (REVERSE), con paneo al azar; FEEDBACK hace granos de granos, FREEZE retiene los últimos 4 s, BLEND mezcla la nube con el canal.
- **Bandas dinámicas de Charon** (1.13.1): DYNAMIC hace que una banda bell, shelf o tilt mueva su ganancia con su propio nivel — hacia abajo para domar lo que sube (eses, retumbe), hacia arriba para realzar lo que suena — cuando la banda pasa de THRESH, toda 12 dB por encima.
- **El color de Wagner** (1.13.0): SHIMMER realimenta la cola afinada por INTERVAL, así que sube mientras se apaga; GATE corta la cola un tiempo después de que el sonido cae bajo GATE AT; LOW CUT y HIGH CUT moldean solo la cola.
- **Heisenberg espectral** (1.12.3): SPECTRAL retrasa cada banda de frecuencias por su cuenta. TILT hace que los graves o los agudos vuelvan al final (en el medio, todos juntos), SCATTER mueve un poco al azar el tiempo de cada banda; FEEDBACK realimenta cada banda, FREEZE las sostiene. Hasta 2 s.
- **Granos de Heisenberg** (1.12.2): GRAINS convierte las repeticiones en granos del sonido retrasado — GRAIN SIZE, DENSITY, SPRAY (qué tan lejos del tiempo del delay), GRAIN PITCH (con feedback, cada repetición sube otra vez) y REVERSE (la probabilidad de que un grano suene al revés). Con FREEZE, los granos leen lo que guarda el delay.
- **Heisenberg multibanda** (1.12.1): MULTIBAND divide la distorsión en graves, medios y agudos en SPLIT LOW y SPLIT HIGH, cada banda con su drive (DRIVE LOW, DRIVE MID, DRIVE HIGH): un medio sucio sobre un grave limpio, o un grave crujiente bajo agudos claros.
- **El bucle de Heisenberg** (1.12.0): FREQ SHIFT mueve cada repetición unos Hz (no semitonos), así que las repeticiones suben o bajan en espiral y se vuelven metálicas; DIFFUSION las difumina, de ecos limpios a un velo; con más de un tap, PATTERN los coloca por igual, acelerando, arrastrando o con swing.
- **Guías de onda: lengüeta soplada y cuerda frotada** (1.11.4): modelos físicos que suenan mientras se mantiene la tecla — un tubo soplado por una lengüeta (como un clarinete) o una cuerda frotada con arco. BREATH o BOW WEIGHT (el movimiento SHAPE lo mueve), NOISE (soplo o resina), TONE (el brillo con que reflejan los extremos) y, en la cuerda, POSITION (más cerca del puente es más brillante). Suenan afinados en todo el teclado.
- **Modal** (1.11.3): un cuerpo golpeado que resuena en sus propios modos. BODY: barra, marimba, campana, placa, tambor, vidrio o cuerda. RING fija cuánto resuena, DAMPING cuánto antes mueren los modos altos (el movimiento SHAPE lo mueve), HARDNESS la baqueta (de fieltro a metal; los golpes fuertes son más brillantes), POSITION dónde se golpea (el centro deja fuera los modos con un nodo allí). Un segundo golpe se suma a lo que aún resuena.
- **FM 4 operadores** (1.11.2): cuatro operadores senoidales conectados por uno de ocho algoritmos (ALGORITHM muestra cómo), el operador 4 realimentándose (FEEDBACK). OPERATOR pasa por ellos; cada uno tiene RATIO, LEVEL (el volumen de una portadora, la profundidad de un modulador), DETUNE y envolvente (ATTACK, DECAY, SUSTAIN). El movimiento SHAPE mueve todas las profundidades juntas. Las notas agudas quedan limpias: lo que pasaría del tope del espectro queda fuera.
- **Aditiva** (1.11.1): un instrumento o capa de hasta 32 parciales senoidales. TILT fija lo rápido que caen sus niveles (0 todos iguales, 1 una sierra, 2 un triángulo; el movimiento SHAPE lo mueve), ODD / EVEN conserva los impares o los pares, STRETCH los separa más a medida que suben (campanas, pianos), HIGHS FADE hace que los más altos mueran primero. El volumen se mantiene al cambiar la inclinación, y nada pasa de lo que permite la altura.
- **Distorsión de fase y plegador de onda** (1.11.0): dos fuentes de síntesis más, como instrumentos o capas. **La distorsión de fase** dobla la fase de un coseno en una sierra, un pulso o un pico resonante (WAVE), hasta donde diga SHAPE; **el plegador de onda** pliega un seno sobre sí mismo (FOLD), fuera del centro con SYMMETRY. El movimiento SHAPE mueve cualquiera de los dos (su envolvente da el ataque brillante). Ambos mantienen sus armónicos por debajo de lo que permite la altura, así que las notas agudas quedan limpias.
- **Fuente Curve** (1.10.3): una curva leída de una imagen (columna a columna) o de un vídeo (cuadro a cuadro) mueve cualquier control. Elige lo que lee — brillo, movimiento, saturación, tono, rojo, verde, azul, detalle o altura (dónde está la luz) — y su rango: tal como se mide, o estirada para llenar; la profundidad, el desplazamiento y la curva de la ruta la mapean sobre el control. Suena una vez por ciclo: al principio, la duración propia del vídeo; cualquier velocidad; o a tempo con la canción.
- **Instrumento Field** (1.10.2): + Add → Field toca el campo de una semilla como wavetable — ciclos leídos en círculo en el campo en momentos de su tiempo — con la posición barriendo despacio, de modo que el campo fluye bajo las teclas; todos los controles del sintetizador valen. Field… en cualquier capa wavetable toma sus cuadros del campo de una semilla nueva.
- **Fuente Field** (1.10.1): el Field de Lambda mueve cualquier control — el campo de la semilla leído a lo largo de su camino una vez por ciclo, libre o a tempo con la canción. Seed da un campo nuevo, FAMILY su tipo (el de la propia semilla o uno de los seis de Lambda); la misma semilla siempre se mueve igual.
- **Ecuación, Caos y Autómata** (1.10.0): tres fuentes más para cualquier modulación. **Ecuación**: una fórmula que escribes, de t (segundos), p (su fase 0..1, libre o a tempo), b (los tiempos de la canción), x (el nivel de lo que oye, 0..1) y r (un valor aleatorio en cada ciclo), con + − × / % ^, paréntesis, sin cos tan abs sqrt exp log floor ceil frac tanh sign tri min max pow atan2 step clamp, pi y e; el resultado se mantiene entre −1..1, y una fórmula que no se puede leer se pone roja y no se toma. **Caos**: un camino que nunca se repite (el sistema de Lorenz); CHAOS fija lo salvaje que es, y en 0 se calma. **Autómata**: una fila de 16 células que crece según una regla (0–255) en cada ciclo; sus células del medio dan un valor escalonado; Reglas lista las reglas que siguen creciendo.
- **MPE, pitch bend y aftertouch** (1.9.2): la rueda de pitch de un teclado MIDI (±2 semitonos) y el aftertouch llegan al sintetizador que tocan las teclas; desde un controlador MPE, cada nota tiene su propio bend (48 semitonos) y su presión (apretar más la hace crecer).
- **Duofónico y parafónico** (1.9.1): VOZ → MODO de un oscilador ofrece *duofónico* (dos voces; una nota tomada por una tercera vuelve cuando se suelta esa tecla) y *parafónico* (una nota tocada mientras otras se mantienen entra en su envolvente donde está, sin ataque propio).
- **El sintetizador oye los moduladores del canal** (1.9.0): en la sección MOD de un oscilador, la fuente de una ruta puede ser *modulador 1* a *modulador 4* — la caja Moduladores del canal. Un LFO del canal da a todas las voces el mismo vibrato o barrido de filtro; el nivel o los ataques de otro canal pueden cerrar un filtro en cada golpe.
- **Los moduladores del máster; anillos** (1.8.2): el máster también tiene + Añadir → *Modulador* — compartido por sus efectos ("LFO 1 · master") y bajando su VOLUMEN, oyendo toda la mezcla o un canal. Mientras suena la canción, cada control movido (∿) muestra un anillo en su deslizador: dónde lo tiene ahora la modulación.
- **Los moduladores de un canal** (1.8.1): + Añadir → *Modulador* da al canal una caja **Moduladores**. Cada modulador (un LFO, Aleatorio, Deriva, o el Nivel, los Transitorios o el Brillo de un sonido) puede bajar el **VOLUMEN** del canal (un trémolo, un duck) y mover su **PANEO**; los efectos del canal lo encuentran primero en *+ Modulación* de la pestaña MOD. ("LFO 1 · canal"), así un modulador mueve varios controles a la vez.
- **Modulación entre canales** (1.8.0): una fuente Nivel, Transitorios o Brillo en la pestaña MOD. tiene *Oye* — su propio sonido, o el de otro canal: el nivel, los ataques o el brillo de un canal mueven el efecto de otro. Charon (FREQ, REFUERZO y Q de cada banda, y la SALIDA) y Wagner (RT60, AMORT., DIFUSIÓN, MOD., ANCHO, MEZCLA, INICIAL) también pueden moverse; un control movido muestra ∿.
- **Modulación** (1.7.0): la pestaña **MOD.** de un efecto (Heisenberg, Chorus, Crusher, Delay de cinta, Pump). *+ Modulación* pregunta qué lo mueve — un LFO, Aleatorio, Deriva, o el Nivel, los Transitorios o el Brillo del sonido que entra — y qué control; PROFUNDIDAD fija cuánto (negativa: en sentido contrario). Un LFO, Aleatorio o Deriva va a su VELOCIDAD o, con SINCR., al tempo de la canción. Varias modulaciones sobre un mismo control se suman; Quitar devuelve el control a su valor.
- **La vista y la aguja** (1.6.1): el Tracker y el piano roll se quedan donde los dejas, incluso durante la reproducción. Para mantener la aguja a la vista mientras suena, activa ⚙ → Tracker → *Tracker: seguir la aguja* o *Piano roll: seguir la aguja* (o la tecla **Seguir** del piano roll); cada opción se recuerda.
- **Derechos y el Tracker** (1.6.0): ⚙ → **Acerca de** muestra © 2026 Numinal (todos los derechos reservados) y las fuentes y sonidos de terceros con sus licencias. El Tracker de Sapphire avanza **de izquierda a derecha** por defecto (⚙ → Tracker → Dirección: ⇆ Izq./Der. primero, ⇅ Arriba/Abajo).
- **El ID de la app** (1.5.9): com.kadavra — en un teléfono con un Kadavra anterior se instala como una app nueva; exporta tus proyectos desde la antigua e impórtalos aquí.
- **Todo traducido** (1.5.8): lo que hace cada módulo que se puede añadir, los mensajes y los pasos del historial, en todos los idiomas; los números de dB junto a la onda alineados.
- **Android 16** (1.5.7): Kadavra ahora apunta a Android 16, como pide Google Play; nada cambia en cómo se usa.
- **Temas y toque** (1.5.6): ⚙ → Pantalla → **Tema** — Kadavra, Negativo, Blanco, Celeste, Dorfic (los tres últimos conservan los colores de los puntos y de los medidores); cada toque ilumina la tecla que toca; con las **Animaciones** apagadas, todo cambia al instante.
- **Pantalla** (1.5.5): ⚙ → Pantalla → **Rotación** (Automático: gira con el teléfono; Vertical; Horizontal) y **Tema** (Negro, Gris oscuro, Claro). ⚙ → **Área segura**: espacio libre arriba, abajo y a los lados, el agujero de la cámara, el **Tamaño** de toda la app y sus **Esquinas**, más rectas o más redondeadas.
- **Once idiomas** (1.5.4): ⚙ → Idioma — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو. Toda la pantalla y este manual cambian con él. En los mezcladores, los canales se desvanecen suavemente bajo la fila de arriba.
- **El engranaje por páginas** (1.5.3): primero los ajustes del propio estudio, luego Pantalla, Idioma (English, Português, Español, 日本語), Sonido y Diagnóstico. Un botón con varios valores abre una pequeña lista con ellos.
- **Reproducción estable** (1.5.2): la salida arranca con el búfer que este teléfono necesita y lo recuerda, para que reproducir y reanudar no hagan clic; el limitador del master baja los picos antes de que lleguen, así que nada satura; los medidores caen a cero al parar. Si el teléfono aún hace clic: engranaje → **Salida estable**.
- **De borde a borde** (1.5.1): en horizontal la ventana ocupa toda la pantalla y sus filas de botones nunca se desplazan (en una pantalla estrecha se dibujan un poco más pequeñas). En Kadavra y Lambda cada lugar tiene su propio tiempo y no hay M. En el canal de Sapphire el teclado aparece mientras un instrumento o el arpegiador está abierto.
- **La ventana, ordenada** (1.5.0): en horizontal el estado va junto al logo y el mezclador ocupa toda la altura a la derecha. El Importar de Kadavra pasa a Expulsar cuando la pista ya tiene su audio. En Sapphire un canal se abre con una fila compacta (menú, nombre, su osciloscopio, cerrar) — su volumen y panorama están en el mezclador; la fila del master está arriba del mezclador. Con el Tracker de izquierda a derecha, el botón de la cuadrícula está en su esquina. El master tiene un limitador: las mezclas fuertes se bajan en vez de saturar.
- **La ventana horizontal** (1.4.0): en horizontal la app es una sola ventana — el mezclador de lado a la derecha, el teclado de un canal abajo; ⚙ → Islas para las columnas antiguas. ⚙ → Idioma: Português, Español. Slides: el punto es donde llega el glide (de lado y arriba o abajo); dos dedos de lado: el ataque del vibrato.
- **Slides** (1.3.0): en el piano roll, Slide en una nota y luego ∿ para darle forma — arrástralo, arrastra su punto, pellizca para el vibrato; mantén pulsada una segunda nota para conectar. Dos toques rápidos eliminan una nota (General → NOTAS). Pantalla completa: ⚙ → Barra de estado.
- **Un módulo a la vez** (1.2.0): en un canal de Sapphire toca el nombre de un módulo para abrirlo sobre todo el estudio; el ˅ de su cabecera (1.3.0) trae de vuelta el resto. El LFO 1 está bajo ENVELOPE, el LFO 2 bajo FILTER, cada dibujo junto a sus controles (1.17): las etapas de una envolvente tan anchas como piden sus tiempos, en una escala comprimida para que una corta aún se vea, cada tiempo escrito debajo, el sustain discontinuo (dura mientras se mantiene la tecla). Toca una nota para ver sus botones; mantén pulsado un hueco para marcar dónde pegar. La automatización dibuja con ✎ activado. **Horizontal** está en el ⚙.
- **Estudios independientes** (1.1.0): cada estudio reproduce y exporta por su cuenta. **⚙** en cada estudio: exportar, scrub, ajustes de la app y diagnóstico. **Procesar** pone el resultado en su sitio; **Vista previa** lo reproduce. **Qué hacer** está tras el ?. En Sapphire el teclado de un canal abierto está abajo, en el lugar del mezclador.
- **Kadavra 1.0** (1.0.0): la primera versión completa — todo lo anterior, junto.
- **Efectos** (0.99.5): **EQ dinámico** (+ Añadir → EQ), **Delay de cinta** y **Convolver** (+ Añadir → Espacio), y las salas Studio, Spring y Vast de Wagner. El convolver es el efecto más pesado: en un teléfono más lento mantén su LENGTH corto.
- **Más sonidos** (0.99.4): doce presets de instrumento nuevos (‹ › en un instrumento por capas), kits de batería Lo-fi, Trap y Techno, y VARIATION en un SoundFont (cada nota algo distinta, para que las notas repetidas suenen tocadas).
- **Herramientas de mezcla** (0.99.3): **Multibanda**, **De-esser** y **Transitorio** en + Añadir → Nivel. Un **Compresor** o **Gate** en un canal puede escuchar otro canal: toca **Clave: propia** en su caja para elegir (el bombo que hace ducking al bajo). En el piano roll, ⋯ → **Más ediciones…**: cuantizar (completo o a medias), swing, humanizar, crescendo, velocidades, invertir en el tiempo, invertir alturas, rasgueo.
- **Teclado y TalkBack** (0.99.2): con TalkBack, cada tecla del teclado de un canal se anuncia cuando el dedo la encuentra; un doble toque la toca.
- **Baja latencia** (0.99.1): lo que tocas se oye antes — el búfer de salida es tan pequeño como permite el teléfono. Si la reproducción hace clic en tu teléfono, activa **Salida estable** (botones del Manual): un búfer mayor, algo más de retardo.
- **Canciones como archivos .kdv** (0.99): Sapphire → **Proyectos** guarda cada canción como un .kdv en **Documents/Kadavra/Projects** (permítelo una vez): carpetas, guardar, abrir, renombrar, color, mover, duplicar, eliminar; **Importar** canciones o una carpeta de ellas; **Exportar** algunas o todas, con el audio dentro o sin él. Al abrir una, encuentra sus sonidos en la app, en tus carpetas de samples o en el teléfono. **Carpetas de samples** (General → Banco de samples…): cualquier carpeta del teléfono con sonidos, tantas como quieras.
- **Micrófono y bucle** (0.98): el icono de **micrófono** junto a grabar graba en el lugar seleccionado; el icono de **señal** de la barra te permite escucharlo. **Bucle** vuelve al inicio cuando termina el último compás.
- **Vídeo del campo** (0.97, Lambda): Exportar… → **Vídeo del campo** crea un MP4 del Campo — el campo moviéndose, el punto que lee su sonido y ese sonido.
- **Console Bank 3** (0.96): el Kadavra Console tiene seis familias propias más — **Experimental**, **Breakcore**, **Hyperpop**, **Dreamcore**, **Era de las consolas**, **Nostalgia** — y los kits **Breakcore**, **Hyperpop**, **Chip** y **Lo-fi**. Las canciones hechas antes conservan el banco con que se hicieron.
- **Hoja de exportación, balance del master** (0.95): el **Exportar…** de Kadavra y Lambda pregunta QUÉ, DÓNDE (el teléfono, Sapphire, un banco de samples), RANGO y CALIDAD, y luego **Exportar ahora**. En M, **M PAN** equilibra la mezcla del estudio (Sapphire: MASTER PAN en su mezclador). General → **CABECERAS DE CANAL**: Ganancia, Panorama, Volumen mostrados en las cabeceras del Tracker.
- **Wavetable** y **Granular** (0.94): + Añadir → **Wavetable** — hasta ocho cuadros, cada uno un ciclo dibujado con el dedo o con las barras de sus armónicos (aditivo); **POSITION** transforma uno en otro (MOD → ancho de pulso lo mueve); Forma…, Suavizar, Dibujado ↔ Armónicos, + Cuadro. + Añadir → **Granular** — un sample en granos: GRAIN POS (la línea sobre la forma de onda), GRAIN SIZE, DENSITY, SPRAY, SCAN (0 lo congela), PITCH RAND, WIDTH; MOD → inicio del sample mueve el lugar de los granos.
- **Field** y **Biology** (0.93, Lambda): Field convierte una semilla en un campo matemático, que se ve en su panel y se oye con una voz **armónica** o de **conjunto** — **libre** (se desliza durante su duración) o **al tempo** (BARS, y un STEP que lo lee y lo golpea en la cuadrícula). Biology hace crecer un organismo sonoro sobre la pista seleccionada: granos, criaturas resonantes y ecos que la escuchan, desde una fuerza AT START hasta otra AT END a lo largo de una CURVE.
- **Proyectos** (0.92): las canciones de Sapphire viven en carpetas del teléfono (Kadavra/Projects): **Guardar** (en su carpeta; también se guarda sola unos segundos después de cada cambio), **Guardar como nueva…**, **Abrir**, **Renombrar** (también la carpeta), **Color**, **+ Nueva canción**. Los clips de audio pueden durar hasta veinte minutos: a partir de dos se leen del almacenamiento mientras suenan.
- **El mezclador de Sapphire** (0.91): hasta 64 canales abajo mientras Sapphire está abierto — cada uno iluminado con su nivel, **M** y **S**; siete a la vez, los demás deslizándose bajo el master. Mantén pulsada una tira: **Silenciar todo** o **Restablecer**. La columna de la derecha es el volumen del canal seleccionado (o del master, con M elegido); **Ganancia · Panorama · Volumen** abre sus deslizadores. Los estudios se cambian con los botones bajo la cabecera (KADAVRA, SAPPHIRE, LAMBDA).
- **Tres estudios** (0.90): la cabecera es fija — Kadavra, Sapphire, Lambda — y un toque abre uno donde se dejó. Cada uno tiene sus siete lugares: los **1–7** del mezclador (un toque abre un lugar; los vacíos son más oscuros) y **M**, la mezcla del estudio con su propio master. El **Exportar…** de Kadavra y Lambda envía este audio, la mezcla o todos los audios al teléfono, a Sapphire (un canal de audio nuevo) o a un banco de samples. Sapphire guarda los proyectos.
- **General** (0.89): el ⚙ junto al Tracker — tempo de la canción, compás, filas por pulso y escala; **Exportar…** (la mezcla de la canción, cada canal o MIDI; los compases; a una carpeta del teléfono, a Kadavra o a un banco de samples; WAV 16, 24 o 32 bits flotante), **Importar…**, **Bancos de samples…**. Los canales nuevos salen del **+** tras el último canal y del **+** en la línea tras el seleccionado. Un bloque, un grupo o una nota arrastrados a un borde llevan la vista consigo.
- **Bancos de samples** (0.89): carpetas de sonidos en el teléfono, dentro de una carpeta de Kadavra elegida una vez. Cada uno tiene un nombre (el de su carpeta: renombrar uno renombra la carpeta) y un color. El + Audio de un canal de audio: **Importar audio** (directo), **Importar al banco de samples**, **Importar del banco de samples** (Nuevo trae un archivo y lo guarda ahí).
- **Movimiento** (0.88; su sección se fue en la 1.1.0 — los sonidos conservan sus movimientos, MOD mueve parámetros): la sección **MOTION** de una capa de oscilador, FM o cuerda tiene una pestaña por parámetro — VOL, CUT, RES, PITCH, PAN, PW, RESO — cada una con una **Envolvente** (retardo, ataque, hold, caída, sostenido, release, cantidad en las unidades del parámetro) y un **LFO** (forma — seno, triángulo, sierra, cuadrada, aleatoria, deriva, rampa — velocidad o tempo, retardo, ataque, cantidad, global: todas las notas en un LFO o cada una con el suyo). El gráfico lo dibuja en movimiento; un • marca las pestañas que se mueven. SOURCE → **+ Onda** pone hasta tres ondas más bajo la capa (forma, intervalo, ajuste fino, nivel), todas bajo sus envolventes y su filtro. FILTER → **RESONADOR**: un filtro peine afinado a la nota (relación, semitonos, resonancia, amortiguación). La cabecera del sonido tiene **+ Capa** para una capa con su propio esquema.
- **Canales de audio**: + Canal → Canal de audio (o + Añadir en un canal vacío → Canal de audio). Sus clips son audio, sin notas: **● Grabar** graba el micrófono desde el cursor mientras suena la canción (usa auriculares), o trae audio del banco, de una pista de Kadavra o de cualquier archivo (Importar…); en el Tracker, un hueco del canal ofrece + Audio ahí. Un clip se mueve y cambia de tamaño como un bloque. En la pantalla del canal: GAIN, PITCH, MODE — **cinta** (su propia velocidad; la altura la cambia) o **warp** (estirado al clip: sigue el tempo y la cuadrícula, altura aparte; FIT a 1–16 compases), LENGTH mientras dura, START en el archivo, fundidos, REVERSE, LOOP. Efectos y automatización como en cualquier canal.
- **Ratchets en cualquier nota**: RATCHET, ROLL PITCH y ROLL VELOCITY están en la página NOTE (y en el paso de la cuadrícula de batería).
- **Qué hacer** (tras el ?) enumera cosas que hacer ("estirar un sonido", "limpiar ruido", "hacer un drone", "escribir una canción") y abre el estudio y el módulo que las hacen.
- **Procesar** renderiza el módulo sobre la pista (o un rango) y pone el resultado en su sitio (Deshacer lo revierte); **Vista previa** reproduce un fragmento corto.
- **Importar/Exportar**: WAV, FLAC u Opus; frecuencia de muestreo, dither, mono, etiquetas y masterización en **Opciones**; toda exportación renderizada se mide y se vuelve a leer.
- **Cada lugar por su cuenta**: en Kadavra y Lambda cada lugar se oye y se ve en su propio tiempo (1.5.1: sin M); los medidores están en **Medidores**.
- **Privacidad**: Kadavra no accede a internet y no recopila nada; los proyectos y grabaciones se quedan en el teléfono.

## Mouton

Estiramiento espectral del tiempo: Extreme (nubes suaves, hasta 100x) o Vocoder (ataques conservados, congelación, difuminado, altura).

### ESTIRAMIENTO

El modo, cuánto más largo se vuelve el sonido y (Extreme) su ventana y semilla o (Vocoder) la altura.

### VOCODER

El análisis del vocoder (tamaño de FFT, solapamiento, ventana), el difuminado y la congelación espectral.

### CORTES (avanzado)

Corta la entrada en trozos y los reordena antes de que este módulo la procese (una etapa previa).

### Controles

- **ATAQUES**: Vocoder: los ataques se mantienen tal cual en lugar de difuminarse con el estiramiento.
- **FACTOR**: En cuántos trozos se corta la entrada antes de procesarla (2 a 512); se reordenan al azar (con semilla).
- **FFT**: Tamaño de análisis del Vocoder: mayor = afinación más fina, pads más suaves; menor = tiempo más preciso. Auto: según la frecuencia.
- **CONGELAR**: Vocoder: mantiene el sonido en CONGELAR EN durante este tiempo (0 = sin congelación); el resto suena estirado.
- **CONGELAR EN**: Dónde se mantiene la congelación espectral: 0 = el inicio, 1 = el final del material.
- **MODO**: Extreme: Paulstretch (nubes suaves, cualquier duración). Vocoder: un vocoder de fase que conserva ataques, congelación, difuminado y altura.
- **SOLAPAMIENTO**: Solapamiento del Vocoder: 8× es más suave en estiramientos largos, 4× es más ligero.
- **AFINACIÓN**: Vocoder: cambia la altura en semitonos conservando la duración.
- **SEMILLA**: La semilla aleatoria: la misma semilla con los mismos ajustes da siempre el mismo resultado; cámbiala para una variación nueva.
- **FORMA**: Ventana del Vocoder: Hann (por defecto) o Blackman-Harris (separa mejor los parciales cercanos).
- **CORTES**: Activa o desactiva la etapa previa de cortes. Desactivada: el módulo procesa la entrada tal cual.
- **DIFUMINAR**: Vocoder: difumina el espectro en el tiempo; más alto = más lavado, fantasmal.
- **ESTIRAMIENTO**: Factor de duración, de 1x a 100x. 8x convierte 10 s en 80 s. La altura no cambia; los ataques se disuelven en textura.
- **VARIACIÓN**: Cuánto difieren las duraciones de los cortes: 0 = cortes iguales, 1 = las duraciones varían hasta ±90%.
- **VENTANA**: Ventana de análisis, de 0,05 a 1 s. Las ventanas cortas conservan más ritmo pero suenan granuladas; las largas dan drones suaves y difusos.

## Safo

Síntesis granular avanzada: miles de granos diminutos leídos de una pista o del micrófono, sin conexión (Procesar) o en directo (En directo).

### GRANULACIÓN

Los granos en sí: su tamaño, cuántos por segundo, cuán dispersos en el tiempo, el espacio y la altura.

### FORMA DE ONDA

De qué parte de la fuente se leen los granos: la región del bucle, su velocidad de lectura, el modo de lectura y la duración de salida.

### ENV. (avanzado)

La forma de la envolvente de cada grano: cómo entra y sale.

### FX (avanzado)

Efectos tras los granos: efectos Magia, reverb y congelación.

### FORMA (avanzado)

Cada grano: su propio filtro, un nivel aleatorio, posiciones ajustadas a puntos, la probabilidad de sonar.

### MOD. (avanzado)

Un LFO y una envolvente a lo largo de la duración, cada uno moviendo posición, altura, tamaño, densidad, panorama o filtro.

### CAPA

Una segunda fuente mezclada (otra pista) y los presets de Safo: elegir, guardar, eliminar.

### INTERPRETAR

Controles grandes para tocar en directo: un pad (en horizontal: dónde lee; en vertical: altura) y CONGELAR.

### ENTRADA (avanzado)

En directo desde el micrófono: cuánto dura la ventana granulada y cuán atrás del audio más reciente termina.

### Controles

- **CANTIDAD**: Cuánto efecto Magia se aplica, de 0 a 1.
- **ATRÁS**: Micrófono: cuán atrás del audio más reciente termina la ventana, de 0 a 600 s; más de 1 min atrás requiere una grabación.
- **PROBABILIDAD**: La probabilidad de que suene cada grano: menor = texturas más escasas y rotas.
- **DISPERSIÓN DE CORTE**: La frecuencia del filtro de cada grano se mueve al azar hasta este número de octavas: una nube chispeante y variada.
- **CORTE**: La frecuencia del filtro de los granos.
- **CAÍDA**: Fundido exponencial a lo largo de cada grano: 0 = ninguno, 1 = fuerte (granos percusivos).
- **ELIMINAR**: Elimina uno de tus presets.
- **DENSIDAD**: Granos iniciados por segundo, de 1 a 500 Hz. Los valores bajos dan clics o notas separadas; los altos, una nube continua.
- **DESVIACIÓN**: Retardo aleatorio del inicio de cada grano (0 a 1 del tiempo entre granos): 0 = pulso regular, 1 = disperso.
- **FIN**: Final de la región del bucle en la fuente (tiempo).
- **ENV.**: Envolvente interna de cada grano: Hann (suave), triángulo, Gauss (suave y estrecha) o rectángulo (bordes duros, clics).
- **CICLOS DE ENV.**: Cuántas veces se repite la envolvente dentro de un grano: más ciclos = un trémolo dentro del grano.
- **PROF. DE ENV.**: Cuánto (y en qué sentido) mueve la envolvente su destino (0 = desactivado).
- **FASE DE ENV.**: Dónde empieza la envolvente del grano dentro de su ciclo (0 a 1).
- **FORMA DE ENV.**: La forma de la envolvente: subiendo, bajando, o subiendo y luego bajando.
- **ENV. A**: Qué mueve la envolvente a lo largo de toda la duración (en directo se repite).
- **FILTRO**: Cada grano pasa por su propio filtro: paso bajo (más oscuro), paso alto (más fino) o paso banda (una banda afinada).
- **ENFOQUE**: Modo PROB: cuánto se concentran los granos en las partes más fuertes (posiciones elegidas en proporción a nivel^(3 x ENFOQUE)).
- **CONGELAR**: En directo: mantiene la reverb y el material actuales mientras suena.
- **CONGELAR EN**: Sin conexión: congela la reverb en esta fracción del resultado y luego la deja sonar ('off' = nunca).
- **GLISS.**: Deslizamiento de altura a lo largo de cada grano, en semitonos del inicio al final.
- **GRANOS**: Patrón rítmico: suenan tantos granos y luego se saltan SILENCIO granos.
- **TAM. GRANO**: Duración de cada grano, de 5 ms a 1 s. Los granos cortos zumban y difuminan la altura; los largos mantienen reconocible la fuente.
- **VARIACIÓN**: Oscilación de altura rápida y aleatoria por grano, hasta ± este número de semitonos.
- **CAPA**: Una segunda fuente para Procesar/Vista previa: otra pista con audio, mezclada mediante MEZCLA DE CAPAS.
- **MEZCLA DE CAPAS**: Una segunda fuente (CAPA: otra pista) mezclada, con su propia semilla (Procesar/Vista previa).
- **TONO DE LA CAPA**: La altura de la segunda fuente, sumada a AFINACIÓN.
- **DURACIÓN**: Duración del resultado sin conexión en segundos (Procesar y Vista previa).
- **PROF. DEL LFO**: Cuánto mueve el LFO su destino (0 = desactivado). Se aplica al empezar cada grano: nunca un clic.
- **VELOCIDAD DEL LFO**: Lo rápido que se mueve el LFO.
- **LFO A**: Qué mueve el LFO: posición de lectura, altura, tamaño de grano, densidad, panorama o el filtro del grano.
- **ONDA DEL LFO**: La onda del LFO: seno, triángulo o un nivel aleatorio por ciclo.
- **BUCLE**: Modo nube: qué ocurre en los bordes del bucle: volver al inicio, ida y vuelta, o ida y vuelta con los granos leídos al revés a la vuelta.
- **DISPERSIÓN NIVEL**: El nivel de cada grano se baja al azar hasta esta cantidad: nubes irregulares y naturales.
- **MAGIA**: Un efecto sobre los granos: chorus, trémolo, ensanchamiento Haas, delay con fase o vibrato.
- **PANEO**: Posición izquierda/derecha aleatoria por grano: 0 = centrado, 1 = totalmente abierto.
- **AFINACIÓN**: Transposición de cada grano en semitonos, por remuestreo.
- **PRESET**: Puntos de partida (nube, brillo, lluvia, tartamudeo, pad congelado…) y los presets que guardaste; el bucle y la duración se mantienen.
- **CUANTIZAR**: Posiciones de lectura ajustadas a este número de puntos del bucle (0 = en cualquier sitio): granos rítmicos y repetidos.
- **RAMPA**: Inclina la envolvente del grano: negativo = ataque rápido y fundido largo, positivo = crecida lenta y final rápido.
- **RESON.**: La resonancia del filtro de los granos.
- **REVERB**: Cantidad de reverb en la nube de granos, de 0 a 1.
- **INVERTIR**: Probabilidad de que un grano se lea al revés, de 0 a 1.
- **LECTURA ALEAT.**: Desplazamiento aleatorio de dónde lee cada grano, como fracción del bucle: 0 = sigue al cursor, 1 = en cualquier punto del bucle.
- **S&H**: Sample & hold: los valores aleatorios (desplazamiento de lectura, panorama, altura) solo se vuelven a sortear cada N granos (1 = cada grano).
- **GUARDAR**: Guarda los ajustes de Safo como un preset de esta sesión (nuevo, o reemplazando uno tuyo).
- **SEMILLA**: La semilla aleatoria: la misma semilla con los mismos ajustes da siempre el mismo resultado; cámbiala para una variación nueva.
- **SILENCIO**: Patrón rítmico: granos que se saltan tras cada grupo de GRANOS. 0 = sin huecos.
- **SUAVE**: Filtro paso bajo en la salida (Hz); 'off' en 20 kHz. Suaviza nubes de granos ásperas o con clics.
- **FUENTE**: Dónde leen los granos: CLOUD recorre el bucle a la VELOCIDAD; PROB favorece las partes fuertes (ENFOQUE); FIELD deriva, moviendo lectura y altura (TURB).
- **VELOCIDAD**: Modo nube: lo rápido que la posición de lectura recorre el bucle (1 = velocidad original, 0 = congelado, negativo = al revés).
- **APERTURA**: Desplazamiento fijo y aleatorio de altura por grano, hasta ± este número de semitonos (una nube como un acorde).
- **INICIO**: Inicio de la región del bucle en la fuente (tiempo).
- **TURB**: Modo FIELD: velocidad y turbulencia del punto que guía la posición de lectura y la altura.
- **VENTANA**: Micrófono: duración del audio que leen los granos, de 2 a 120 s. Más de un minuto requiere una grabación en curso.

## Charon

Ecualizador paramétrico: ocho bandas (campanas, shelves, filtros de paso, notch, tilt) dibujadas como una curva, con analizador, M/S y L/R.

### BANDA

La banda abierta: activa, tipo, frecuencia, ganancia, Q, pendiente, lado y solo. Arrastra su punto en la curva.

### EQ

El ecualizador entero: modo estéreo, salida, comparación A/B, presets, el analizador, restablecer.

### CORTES (avanzado)

Corta la entrada en trozos y los reordena antes de que este módulo la procese (una etapa previa).

### Controles

- **A/B**: Alterna entre dos ajustes, A y B, para compararlos; el que no se oye se conserva.
- **ANALIZADOR**: El espectro detrás de la curva: la pista en el cursor antes de Charon, después, ambos o apagado.
- **CAMPANA**: Campana (pico): realza o atenúa una región alrededor de su frecuencia.
- **REALCE**: Realce (+) o corte (−) de la banda 1, ±24 dB: campanas, shelves y tilt. Los filtros de paso y el notch no tienen.
- **BP**: Paso banda: conserva solo una región alrededor de su frecuencia.
- **COPIAR**: Copia el ajuste que suena al otro (A a B, o B a A).
- **ELIMINAR**: Elimina uno de tus presets.
- **DYNAMIC**: La ganancia de la banda 1 sigue su propio nivel: cuánto se mueve cuando la banda está fuerte (− la baja, + la realza).
- **FACTOR**: En cuántos trozos se corta la entrada antes de procesarla (2 a 512); se reordenan al azar (con semilla).
- **FREC.**: Frecuencia de la banda 1, de 20 Hz a 20 kHz: el centro de una campana, notch o paso banda; el codo de un shelf o filtro de paso.
- **HI**: Shelf de agudos: realza o atenúa todo lo que está por encima de su frecuencia.
- **HP**: Paso alto: quita lo que está por debajo de su frecuencia (12 a 48 dB por octava).
- **LO**: Shelf de graves: realza o atenúa todo lo que está por debajo de su frecuencia.
- **LP**: Paso bajo: quita lo que está por encima de su frecuencia (12 a 48 dB por octava).
- **MODO**: Estéreo: cada banda en ambos canales. Izquierda/Derecha: bandas por canal. Mid/Side: bandas en el centro (L+R) o en los lados (L−R).
- **NOTCH**: Notch: quita una región estrecha (zumbido, un silbido, una resonancia).
- **ACTIVO**: Banda 1 activada o desactivada; desactivada no hace nada (sus ajustes se conservan).
- **SALIDA**: Nivel tras las bandas, ±24 dB: para igualar el volumen antes y después (A/B a oído, no por volumen).
- **PK**: Campana (pico): realza o atenúa una región alrededor de su frecuencia.
- **PRESET**: Puntos de partida (voz, corte de graves, aire, notch de zumbido, M/S…) y los presets que guardaste.
- **Q**: Anchura de la banda 1, de 0,1 a 18: bajo = ancho y suave, alto = estrecho (campanas, notch); en filtros de paso, por encima de 0,71 aparece un pico resonante.
- **RESTABLECER**: Todas las bandas vuelven a su valor por defecto (plano), modo Estéreo, salida 0 dB.
- **GUARDAR**: Guarda el ajuste que suena como un preset de esta sesión (nuevo, o reemplazando uno tuyo).
- **SIDE**: En modo Izquierda/Derecha o Mid/Side: la banda 1 actúa en ambos lados, solo en el izquierdo (o mid) o solo en el derecho (o side).
- **CORTES**: Activa o desactiva la etapa previa de cortes. Desactivada: el módulo procesa la entrada tal cual.
- **PENDIENTE**: La pendiente de la banda 1 como paso alto o paso bajo: 12, 24, 36 o 48 dB por octava.
- **SOLO**: Escucha una banda sola (su región como paso banda, o el propio filtro de paso) para encontrar qué cortar. Procesar lo ignora.
- **THRESH**: Qué tan fuerte debe estar la banda 1 para que empiece su dinámica; toda 12 dB por encima.
- **INCLINACIÓN**: Tilt: más brillante o más oscuro, girando todo el espectro alrededor de su frecuencia.
- **TIPO**: La forma de la banda 1: campana, shelf de graves o agudos, paso alto o paso bajo, paso banda, notch o tilt (inclina todo el espectro alrededor de su frecuencia).
- **VARIACIÓN**: Cuánto difieren las duraciones de los cortes: 0 = cortes iguales, 1 = las duraciones varían hasta ±90%.

## Wagner

Reverb: salas (sala, hall, plate, cámara, catedral, ambiente) o convolución con una respuesta al impulso en WAV.

### ESPACIO

El modo, la sala, su caída, tamaño, pre-delay, difusión, modulación, anchura y mezcla.

### COLOR

Reflexiones tempranas, caída de graves y agudos, amortiguación, atenuación, congelación y reversa.

### IR

Convolución: importa una respuesta al impulso en WAV, recórtala, normalízala o inviértela.

### CORTES (avanzado)

Corta la entrada en trozos y los reordena antes de que este módulo la procese (una etapa previa).

### Controles

- **AMORTIGUACIÓN**: Absorción de agudos, de 0 a 0,95: más alto = paredes más oscuras y blandas.
- **DIFUSIÓN**: Difusión del sonido inicial, de 0 a 1: baja = ecos distintos, alta = un velo suave.
- **ATENUAR**: Baja la reverb mientras el sonido seco está fuerte y la deja florecer en los huecos: palabras y ataques más claros.
- **TEMPRANAS**: Reflexiones tempranas frente a la reverb tardía: 0 = solo la cola, 1 = solo las primeras reflexiones (cercanía, las paredes de la sala).
- **FACTOR**: En cuántos trozos se corta la entrada antes de procesarla (2 a 512); se reordenan al azar (con semilla).
- **CONGELAR**: Mantiene la reverb tal cual, sin fin; lo que llega ya no entra. Un pad a partir de cualquier momento.
- **GATE**: Corta la cola ese tiempo después de que el sonido cae bajo el umbral del gate.
- **GATE AT**: Qué tan bajo debe caer el sonido para que el gate empiece a contar.
- **HIGH CUT**: Quita los agudos de la cola: una reverb más oscura, más lejana.
- **CAÍDA AGUDOS**: Cuánto suenan los agudos respecto al tiempo de caída: por debajo de ×1 la cola se oscurece al apagarse (por encima de 3 kHz), como en salas reales.
- **IMPORTAR**: Elige un WAV como respuesta al impulso (copiado al proyecto); el modo pasa a Convolución.
- **INTERVAL**: Cuánto sube cada pasada del brillo: una octava, una quinta, o hacia abajo.
- **DURACIÓN DEL IR**: Usa solo esta parte de la respuesta al impulso (off = toda, hasta 20 s): una cola más corta.
- **IR INVERTIDO**: Reproduce la respuesta al impulso al revés: el espacio crece en vez de apagarse.
- **INICIO DEL IR**: Salta el principio de la respuesta al impulso (el silencio previo o el sonido directo).
- **LOW CUT**: Quita los graves de la cola: una reverb más limpia bajo el bajo.
- **CAÍDA GRAVES**: Cuánto suenan los graves respecto al tiempo de caída: ×2 = el doble por debajo de 200 Hz (cálido), ×0,5 = la mitad (apretado).
- **MEZCLA**: Equilibrio entre seco y procesado, de 0 a 1.
- **MOD.**: Modulación lenta de las líneas de retardo, de 0 a 1: quita el zumbido metálico y añade un brillo parecido a un chorus.
- **MODO**: Algorítmico (las salas) o Convolución: el sonido de un espacio o aparato real a partir de una respuesta al impulso en WAV.
- **NORMALIZAR**: Lleva la respuesta al impulso a una energía estándar, para que su volumen no dependa de cómo se grabó.
- **PRE-DLY**: Pausa antes de que empiece la reverb, de 0 a 250 ms (separa el sonido seco de la sala).
- **INVERTIR**: Reverb invertida (solo Procesar): la cola crece hacia cada sonido en lugar de seguirlo.
- **SALA**: La sala: sus retardos y reflexiones tempranas. Elegir una también ajusta la caída, el tamaño, el pre-delay y lo demás que sugiere.
- **RT60**: Tiempo de caída: segundos que tarda la reverb en bajar 60 dB, de 0,1 a 30 s.
- **SHIMMER**: Realimenta la cola afinada hacia arriba: cada pasada sube de nuevo mientras se apaga.
- **TAMAÑO**: Tamaño de la sala, de 0,3 a 3: escala la longitud de los retardos (mayor = más espacioso y con densidad de ecos más lenta).
- **CORTES**: Activa o desactiva la etapa previa de cortes. Desactivada: el módulo procesa la entrada tal cual.
- **COLA**: Tiempo extra añadido tras la entrada para que la reverb termine de sonar, de 0 a 30 s.
- **VARIACIÓN**: Cuánto difieren las duraciones de los cortes: 0 = cortes iguales, 1 = las duraciones varían hasta ±90%.
- **ANCHURA**: Anchura estéreo de la reverb, de 0 (mono) a 1.

## Heisenberg

Delay y distorsión en uno: ecos que pueden filtrarse y cambiar de altura en cada repetición, más saturación, plegado de onda y reducción de bits.

### DELAY

Los ecos: tiempo (libre o sincronizado al tempo), feedback por lado, mezcla, ping-pong, taps.

### BUCLE

Qué ocurre en cada repetición: filtros, altura, saturación, vaivén; congelación; la cola.

### DIST.

Distorsión: forma, drive, mezcla, nivel, el bit crusher y sobremuestreo 2x/4x.

### CORTES (avanzado)

Corta la entrada en trozos y los reordena antes de que este módulo la procese (una etapa previa).

### Controles

- **BITS**: Resolución del bit crusher, de 1 a 16 bits (menos = más áspero).
- **BPM**: El tempo que siguen los delays sincronizados (el de la sesión, fijado al ejecutar).
- **DENSITY**: Cuántos granos por segundo.
- **DIFFUSION**: Difumina cada repetición: de ecos limpios a un velo cerca de una reverb.
- **DRIVE**: Con qué fuerza se empuja la señal contra la curva, de 0 a 1.
- **DRIVE HIGH**: Cuánto se satura la banda aguda.
- **DRIVE LOW**: Cuánto se satura la banda grave.
- **DRIVE MID**: Cuánto se satura la banda media.
- **FACTOR**: En cuántos trozos se corta la entrada antes de procesarla (2 a 512); se reordenan al azar (con semilla).
- **DRIVE DE FB**: Saturación dentro del bucle: cada repetición un poco más sucia y redonda.
- **FB AGUDOS**: Filtro paso alto en el bucle de eco (20 Hz a 2 kHz, 'off' en 20 Hz): cada repetición se vuelve más fina.
- **FB GRAVES**: Filtro paso bajo en el bucle de eco (200 Hz a 20 kHz, 'off' en 20 kHz): cada repetición se vuelve más oscura.
- **FEEDBACK**: Cuánto de cada eco vuelve: 0 = un solo eco, 0,95 = estelas muy largas.
- **FEEDBACK D**: El feedback del lado derecho cuando VINCULAR está desactivado: repeticiones que duran más en un lado.
- **SENSACIÓN**: Con SINCR.: normal, con puntillo (×1,5) o tresillo (×2/3).
- **CONGELAR**: Mantiene lo que hay en el delay y lo repite sin fin; la entrada deja de entrar.
- **FREQ SHIFT**: Mueve cada repetición tantos Hz, no semitonos: las repeticiones suben o bajan en espiral y se vuelven metálicas.
- **GRAIN PITCH**: La altura de los granos, en semitonos; con feedback, sube en cada repetición.
- **GRAIN SIZE**: Cuánto dura cada grano.
- **GRAINS**: Las repeticiones en granos: trozos cortos del sonido retrasado, dispersos, afinados, al revés.
- **NIVEL**: Nivel de salida tras la distorsión, de -24 a +12 dB.
- **VINCULAR**: Activado: ambos lados repiten con FEEDBACK. Desactivado: el lado derecho tiene su propia cantidad (FEEDBACK D).
- **MEZCLA**: Equilibrio entre seco y ecos, de 0 a 1.
- **PROF. DE MOD.**: Hace oscilar el tiempo del delay hasta esta cantidad: repeticiones tipo chorus o cinta.
- **VELOCIDAD DE MOD.**: Lo rápido que PROF. DE MOD. hace oscilar el tiempo.
- **MULTIBAND**: Distorsiona los graves, los medios y los agudos por separado, cada uno con su drive.
- **ORDEN**: Si la distorsión va antes (pre) o después (post) del delay.
- **PATTERN**: Dónde caen los taps: por igual, acelerando cada vez más juntos, arrastrando cada vez más separados, o con swing.
- **PING**: Ping-pong: los ecos alternan entre izquierda y derecha.
- **CALIDAD**: Ejecuta la distorsión a 2× o 4× la frecuencia: HARD y FOLD dejan de generar aliasing áspero. Algo más de CPU.
- **VELOCIDAD**: Retención de muestras del bit crusher, de 1 a 64 (más alto = frecuencia de muestreo efectiva más baja).
- **REVERSE**: La probabilidad de que un grano suene al revés.
- **SCATTER**: Mueve un poco al azar el tiempo de cada banda: las repeticiones centellean y se difuminan.
- **FORMA**: Curva de distorsión: recorte suave, recorte duro, asimétrica, plegado de onda o reducción de bits. Aún sin sobremuestreo: duro, plegado y reducción generan aliasing.
- **DESPLAZAR**: Cambio de altura aplicado de nuevo en cada repetición, de -12 a +12 semitonos (espirales que suben o bajan).
- **CORTES**: Activa o desactiva la etapa previa de cortes. Desactivada: el módulo procesa la entrada tal cual.
- **SPECTRAL**: Retrasa cada banda de frecuencias por su cuenta: las repeticiones se separan en sus colores.
- **SPLIT HIGH**: Dónde termina la banda media y empieza la aguda.
- **SPLIT LOW**: Dónde termina la banda grave y empieza la media.
- **SPRAY**: Qué tan lejos del tiempo del delay se toman los granos.
- **SINCR.**: El delay como valor de nota al tempo de la sesión (1/4 = un pulso). Libre: TIEMPO en ms.
- **COLA**: Tiempo extra añadido tras la entrada para que los ecos terminen de sonar, de 0 a 10 s.
- **TAPS**: De 1 a 4 ecos repartidos por igual en el tiempo, alternando lados, los últimos más fuertes: patrones rítmicos.
- **TILT**: Qué bandas vuelven al final: los graves a un lado, los agudos al otro, todas juntas en el medio.
- **TIEMPO**: Tiempo entre ecos, de 1 a 2000 ms.
- **VARIACIÓN**: Cuánto difieren las duraciones de los cortes: 0 = cortes iguales, 1 = las duraciones varían hasta ±90%.

## Guglielmo

Generador de ruido y drones (no necesita audio): un banco de filtros resonantes, una pared de microosciladores, caos y feedback.

### BANCO

El banco resonante: el ruido resuena en los parciales de una nota fundamental.

### PARED

Una pared de osciladores ligeramente desafinados alrededor de los armónicos.

### CAOS (avanzado)

Un movimiento caótico de las alturas (Lorenz, Rössler, Hénon, logístico), paseos aleatorios, un bucle de feedback.

### GOLPE

Cuerdas golpeadas, campanas o barras de metal sobre el drone: qué golpea, cada cuánto, cuánto resuenan.

### SALIDA

Duración, anchura estéreo, nivel, fundidos y semilla del resultado.

### Controles

- **BRILLANTE**: Más brillante: los parciales agudos duran más y suenan más fuerte.
- **CAOS**: Cuánto dobla las alturas el atractor de Lorenz, de 0 a 1 (hasta unos ±3 semitonos).
- **COLOR**: Color de ese ruido, de 0 = blanco (brillante) a 1 = marrón (oscuro).
- **COLOR**: El color del ruido: blanco (plano), rosa (−3 dB/oct), marrón (−6), azul (+3), violeta (+6); Mezcla = la mezcla de COLOR como antes.
- **CANTIDAD**: Número de microosciladores en la pared, de 0 a 128.
- **EXCITADOR**: Qué los golpea: un punteo (seco), una ráfaga de ruido (soplada) o una maza (suave).
- **FUNDIDO**: Fundido de entrada y de salida, en segundos.
- **FEEDBACK**: Un bucle de realimentación cruzada que satura, de 0 a 1: añade aullido y aspereza.
- **GOLPES**: Aproximadamente cuántos golpes por segundo (espaciados al azar).
- **DURACIÓN**: Duración del resultado en segundos.
- **NIVEL**: Nivel de la pared de microosciladores, de 0 a 1.
- **MODOS**: Cuántos parciales de la fundamental resuenan, de 1 a 16.
- **RUIDO**: Nivel del ruido que excita el banco, de 0 a 1.
- **Q**: Resonancia del banco, de 5 a 1000: más alto = tonos más puros, más silbantes.
- **VELOCIDAD**: Velocidad del movimiento caótico, de 0,01 a 10 (1 = velocidad natural).
- **RUIDO BRUTO**: El ruido coloreado directo a la salida (no solo a través del banco resonante).
- **VIBRACIÓN**: Cuánto resuena cada golpe, en segundos (hasta −60 dB).
- **TÓNICA**: Fundamental del drone, de 20 a 2000 Hz.
- **SEMILLA**: La semilla aleatoria: la misma semilla con los mismos ajustes da siempre el mismo resultado; cámbiala para una variación nueva.
- **APERTURA**: Desafinación de los osciladores de la pared, hasta este número de cents (batido, grosor).
- **ESTIRAMIENTO**: Inarmonicidad, de 0 a 1: 0 = armónicos puros, más alto = parciales estirados, como de campana.
- **GOLPE**: Resonadores golpeados sobre el drone: una cuerda pulsada, una campana o una barra de metal, en la TÓNICA y sus armónicos.
- **NIVEL DEL GOLPE**: El nivel de los golpes.
- **SISTEMA**: El sistema caótico que dobla el banco: Lorenz, Rössler (espirales lentas), Hénon o el mapa logístico (más a saltos).
- **PASEO**: Cada parcial deriva en un paseo aleatorio lento (browniano), hasta ±2 semitonos: un drone vivo e inestable.
- **ANCHURA**: Anchura estéreo, de 0 a 1.

## Velazquez

Convierte una imagen en sonido (no necesita audio). Cuatro modos leen luz, color y contraste como altura, volumen, ritmo y espacio.

### IMAGEN

Cómo se lee la imagen: el modo, la dirección, la duración, la respuesta a la luminosidad y la semilla.

### MAPA (avanzado)

Qué rasgo de la imagen guía el volumen, el panorama, los eventos y el peso del color; con qué detalle se lee.

### GRANO

Modo GRAIN: la nube de granos moldeada por la imagen.

### PASO

Modo STEP: la imagen como secuenciador por pasos.

### ARMONÍA

Modo HARMONY: los colores de una ventana que recorre la imagen, como un acorde.

### AFINACIÓN (avanzado)

El eje de altura: frecuencia más grave y más aguda, filas, tipo de eje, tónica y octavas.

### SONIDO (avanzado)

Anchura estéreo, armónicos, nivel y fundidos.

### Controles

- **EJE**: LOG: pasos musicales iguales entre filas. LIN: pasos iguales en Hz.
- **BPM**: Tempo de los pasos.
- **COLOR SEGÚN**: Qué fija la duración del grano en GRAIN, la de la nota en STEP y el peso en HARMONY: la saturación, como antes.
- **DENSIDAD**: Cantidad de granos por segundo para una columna bien iluminada.
- **DESAFINACIÓN**: Desafinación entre los dos osciladores de cada nota, en cents (un chorus).
- **BORDES**: Cuánto añade granos el contraste local (bordes, textura), de 0 a 4.
- **EVENTOS SEGÚN**: GRAIN: qué añade granos además del nivel: los bordes, como antes, u otro rasgo.
- **FUNDIDO**: Fundido de entrada y de salida, en segundos.
- **GAMMA**: Respuesta a la luminosidad, de 0,25 a 4: por encima de 1 solo suenan las partes más claras; por debajo de 1 aparecen los medios tonos.
- **GATE**: Luminosidad que necesita una celda para tocar una nota, de 0 a 1.
- **GLIDE**: Con qué suavidad cambia el acorde, en segundos.
- **GRANO**: Duración base del grano (ms); los colores vivos dan granos más cortos; los grises, más largos.
- **AGUDOS**: La altura más aguda (fila superior), en Hz.
- **HUMANO**: Desplazamiento aleatorio en el tiempo de cada nota, hasta 10 ms.
- **INVERTIR**: Lo oscuro suena fuerte y lo claro queda en silencio.
- **VARIACIÓN**: Desafinación aleatoria de cada grano, en cents.
- **DURACIÓN**: Duración del resultado, de 1 a 300 s; la imagen se estira sobre ella (STEP repite su patrón).
- **NIVEL**: Nivel de salida en dB.
- **NIVEL SEGÚN**: Qué rasgo de la imagen da el volumen (y las notas de STEP): la luminosidad, como antes, o el color, los bordes…
- **GRAVES**: La altura más grave (fila inferior), en Hz.
- **MODO**: SPECTRAL: la imagen como espectrograma. GRAIN: nube de granos. STEP: secuenciador por pasos. HARMONY: colores como acorde.
- **OCTAVAS**: Extensión de STEP y HARMONY en octavas, de 1 a 6.
- **PAN SEGÚN**: Qué sitúa cada sonido entre izquierda y derecha: lo propio del modo (color; STEP: altura), luminosidad, calidez (rojo−azul)…
- **POR TIEMPO**: Pasos por pulso: 4 = semicorcheas.
- **RESOLUCIÓN**: Cuántas columnas de tiempo se leen de la imagen: menos = más suave y tosco; auto = según el modo.
- **TÓNICA**: Nota tónica de STEP y HARMONY, en Hz.
- **FILAS**: En cuántas filas de altura se divide la imagen, de 4 a 128.
- **ESCALA**: Las notas que corresponden a las filas: cromática, mayor, menor, pentatónica o de tonos enteros.
- **BARRIDO**: Dirección de lectura del tiempo: de izquierda a derecha, de derecha a izquierda, de arriba abajo o de abajo arriba.
- **SEMILLA**: La semilla aleatoria: la misma semilla con los mismos ajustes da siempre el mismo resultado; cámbiala para una variación nueva.
- **PASOS**: En cuántas columnas (pasos) se corta la imagen, de 2 a 64.
- **SWING**: Retrasa uno de cada dos pasos en esta fracción de paso.
- **TIMBRE**: Añade el 2.º y 3.er armónicos a los senos puros, de 0 a 1.
- **VOCES**: Cuántas notas del acorde suenan a la vez, de 1 a 12.
- **ANCHURA**: Cuánto abren los colores el sonido en estéreo, de 0 (mono) a 1.
- **VENTANA**: Anchura de la ventana que recorre la imagen, como fracción de su ancho.

## Field

El campo matemático de una semilla, oído y visto (no necesita audio): libre y deslizante, o al tempo, en la cuadrícula.

### FIELD

La semilla, el tipo de campo, la voz que lo lee y el nivel.

### TIEMPO

Libre (una duración en segundos) o al tempo: compases, pasos, tempo y compás.

### Controles

- **COMPASES**: Al tempo: cuántos compases dura, de 1 a 256.
- **TIEMPOS**: Al tempo: pulsos por compás, de 1 a 32; 0 = el compás del proyecto.
- **BPM**: Al tempo: pulsos por minuto, de 20 a 400; proyecto = el tempo del proyecto.
- **FAMILIA**: El tipo de campo: el de la propia semilla, o fractal, espiral, rejilla, interferencia, caótico, híbrido.
- **DURACIÓN**: Libre: su duración, de 1 a 600 s; de la semilla = la de la propia semilla (30 a 180 s).
- **NIVEL**: Nivel de salida del resultado, en dB.
- **SEMILLA**: La semilla aleatoria: la misma semilla con los mismos ajustes da siempre el mismo resultado; cámbiala para una variación nueva.
- **PASO**: Al tempo: continuo, o leído y golpeado cada negra, corchea, tresillo de corchea o semicorchea.
- **TIEMPO**: Libre: dura la DURACIÓN y se desliza. Tempo: dura los COMPASES al tempo y cae en la cuadrícula.
- **VOZ**: Armónica: una voz y sus armónicos. Conjunto: fundamental, parciales, sub y ruido granulado. O la de la semilla.

## Biology

Hace crecer un organismo sonoro sobre la pista seleccionada: granos, criaturas resonantes y una nube de ecos que la escuchan.

### CRECIMIENTO

Cuánto organismo, cuánto del original debajo de él, y la semilla.

### RECORRIDO

Su fuerza al inicio y al final del audio, y la curva entre ambos.

### Controles

- **AL FINAL**: Su fuerza al final del audio, de 0 a 1.
- **AL INICIO**: La fuerza del organismo al inicio del audio, de 0 a 1.
- **CURVA**: Cómo pasa de una fuerza a la otra: por debajo de 1, pronto; por encima de 1, tarde.
- **DENSIDAD**: Cuánto crece el organismo: granos, criaturas y ecos, de 0 a 1.
- **ORIGINAL**: Cuánto del audio original queda debajo del organismo, de 0 a 1.
- **SEMILLA**: La semilla aleatoria: la misma semilla con los mismos ajustes da siempre el mismo resultado; cámbiala para una variación nueva.

## Slicer

Corta la pista seleccionada en trozos (iguales, en los ataques, en los silencios, en la cuadrícula del tempo o a mano), los edita y los reordena. La pista no se modifica.

### CORTAR

Dónde caen los cortes, las divisiones, y cómo se reordenan e invierten los trozos.

### CORTE

Un trozo cada vez (tócalo en la onda): nivel, silencio, invertir, eliminar, repetir; exportar todos los trozos como archivos.

### UNIONES

Cómo se unen los trozos: fundido cruzado y su curva, microfundidos, separación y si se conservan los trozos en silencio.

### ESPACIO (avanzado)

Silencios aleatorios entre trozos, y trozos que se solapan con el siguiente y suenan juntos.

### VARIAR (avanzado)

Altura aleatoria (en semitonos, conservando la duración) y velocidad aleatoria (conservando la altura) para algunos trozos.

### Controles

- **BORRAR**: Quita todas las ediciones por trozo (nivel, silencio, invertir, eliminar, repetir).
- **BORRAR CORTES**: Quita todos los cortes hechos a mano (MANUAL pasa a tocar la pista como un solo trozo).
- **ELIMINAR**: Este trozo queda fuera del resultado y de la exportación.
- **DIVIDIR**: Cada trozo se vuelve a cortar en este número de partes iguales (1 = tal como se encontró): redobles y tartamudeos a partir de los golpes.
- **EXPORTAR**: Guarda cada trozo como su propio WAV en una carpeta que elijas, en orden, con su nivel e inversión; los trozos sin tocar quedan exactos.
- **INVERTIR**: Este trozo siempre suena al revés (sea cual sea el sorteo de INVERTIR).
- **HUECO**: Silencio insertado entre trozos, de 0 a 2000 ms (con hueco, el fundido cruzado se vuelve fundido de entrada y salida).
- **REJILLA**: GRID: un trozo por paso al tempo de la sesión, desde el inicio del audio (compases o partes de un pulso).
- **NIVEL**: El nivel de este trozo, de −48 a +12 dB.
- **MICROFUNDIDO**: Un fundido corto en cada borde de trozo, también en los exportados: sin clics en los cortes secos (0 = las muestras exactas).
- **SILENCIO MÍN.**: SILENCE: el tramo silencioso más corto que separa dos sonidos; las pausas más cortas quedan dentro de un trozo.
- **MODO**: Dónde caen los cortes: trozos iguales, en los ataques, alrededor de los silencios, en la rejilla del tempo o a mano (mantén pulsada la onda).
- **SILENCIAR**: Este trozo conserva su lugar pero queda en silencio.
- **ORDEN**: ORIG conserva el orden, SHUFFLE lo mezcla (con semilla), BACKWARD toca los trozos del último al primero.
- **SOLAPAMIENTO**: Probabilidad de que un trozo se solape con el siguiente: el siguiente empieza antes de que este acabe y suenan juntos.
- **DURACIÓN SOLAP.**: Cuánto tiempo suenan juntos los dos trozos, de 1 a 4000 ms.
- **LÍMITE SOLAP.**: Lo máximo del trozo más corto que puede cubrir un solapamiento, de 5% a 100%, para que los trozos cortos no queden tapados.
- **AFINACIÓN**: Probabilidad de que un trozo se transponga (se conserva su duración).
- **TONO ALTO**: Transposición máxima, en semitonos (-24 a +24). Cada trozo elegido recibe un número entero de semitonos entre el mínimo y el máximo.
- **TONO BAJO**: Transposición mínima, en semitonos (-24 a +24).
- **REPETIR**: Este trozo suena este número de veces más, uno tras otro (antes de cualquier reordenación).
- **INVERTIR**: Probabilidad de que cada trozo suene al revés.
- **SEMILLA**: La semilla aleatoria: la misma semilla con los mismos ajustes da siempre el mismo resultado; cámbiala para una variación nueva.
- **SENS.**: ONSETS: lo pequeño que puede ser un ataque y aun así cortar. Bajo = solo golpes fuertes, alto = cualquier cambio pequeño.
- **FORMA**: La curva del fundido cruzado: igual potencia (por defecto), lineal o curva en S (ambas mantienen el nivel del material que continúa).
- **DURACIÓN SILENCIO**: Duración de esos silencios, de 1 a 4000 ms.
- **VAR. SILENCIO**: Cuánto se acorta al azar cada silencio: 0% = siempre DURACIÓN SILENCIO, 100% = cualquier valor de 0 hasta ella.
- **SILENCIO**: Probabilidad de un silencio tras cada trozo (además del HUECO).
- **SILENCIO**: KEEP conserva todos los trozos; DROP descarta los más bajos que el UMBRAL.
- **VAR. TAMAÑO**: Cuánto difieren las duraciones de los trozos: 0% = iguales, 100% = varían hasta ±90%.
- **CORTE**: El trozo que se edita, por su número en el corte (también: tócalo en la onda).
- **CORTES**: En cuántos trozos se corta la pista, de 2 a 512.
- **VELOCIDAD**: Probabilidad de que un trozo suene más rápido o más lento (se conserva su altura).
- **CANT. VELOCIDAD**: Hasta dónde puede llegar la velocidad: 50% = de 0,5x a 2x, 100% = de 0,25x a 4x.
- **TEMPO**: El tempo y el compás de la sesión que sigue la REJILLA (cámbialos en los ajustes del proyecto).
- **UMBRAL**: Nivel por debajo del cual un trozo cuenta como silencio, en dB RMS.
- **FUNDIDO CRUZADO**: Fundido cruzado de igual potencia en cada unión, de 0 a 200 ms (0 = cortes secos).

## Merge

Fusiona hasta siete pistas trozo a trozo en un sonido nuevo: A es la pista seleccionada; de B a G se eligen aquí. Una secuencia de cortes, nunca una suma.

### FUENTES

A y B, la parte de B, en cuántos trozos se corta cada una, cuántas piezas; AÑADIR trae más pistas.

### MEZCLA

Una fuente cada vez (SRC): su nivel, posición y probabilidad de sonar; de C a G también pista, peso y trozos.

### ORDEN

Cómo se alternan, mezclan e invierten las fuentes.

### TRANSICIONES

Fundido cruzado y su curva, hueco, la envolvente de cada pieza y la duración del resultado.

### Controles

- **A**: Fuente A: la pista seleccionada (selecciona otra pista para cambiarla).
- **AÑADIR**: Añade otra pista con audio como fuente (C, D… hasta siete en total) y la muestra en MEZCLA.
- **B**: Fuente B: toca para recorrer las otras pistas que tienen audio.
- **PARTE DE B**: Parte de las piezas tomadas de B: 0% = solo A, 100% = solo B.
- **PROBABILIDAD**: La probabilidad de que suene cada pieza de esta fuente; las demás conservan su lugar en silencio.
- **PROBAB. A**: La probabilidad de que suene cada pieza de A; las demás conservan su lugar en silencio (con semilla): patrones rotos y escasos.
- **PROBAB. B**: La probabilidad de que suene cada pieza de B; las demás conservan su lugar en silencio (con semilla).
- **PROF. DE ENV.**: Cuánto baja la ENVOLVENTE: 100 % desde el silencio, 50 % solo hasta la mitad.
- **ENVOLVENTE**: El nivel de cada pieza a lo largo de su duración: plano, creciente, decreciente o en arco. Da forma a cada transición.
- **HUECO**: Silencio entre piezas, de 0 a 2000 ms.
- **NIVEL**: El nivel de esta fuente en el resultado.
- **NIVEL A**: El nivel de A en el resultado (solo en sus piezas).
- **NIVEL B**: El nivel de B en el resultado (solo en sus piezas).
- **PAN**: Dónde se sitúan las piezas de esta fuente entre izquierda y derecha (un resultado estéreo).
- **PAN A**: Dónde se sitúan las piezas de A entre izquierda y derecha (un resultado estéreo).
- **PAN B**: Dónde se sitúan las piezas de B entre izquierda y derecha (un resultado estéreo).
- **PATRÓN**: ALT intercala A y B por igual, RANDOM elige al azar, A>B pone A primero, B>A pone B primero.
- **TROZOS**: Cuántas piezas tiene el resultado, de 2 a 1024 (las fuentes se repiten si hace falta).
- **QUITAR**: Saca esta fuente de la fusión (la pista no se toca).
- **INVERTIR**: Probabilidad de que cada pieza suene al revés.
- **SEMILLA**: La semilla aleatoria: la misma semilla con los mismos ajustes da siempre el mismo resultado; cámbiala para una variación nueva.
- **FORMA**: La curva del fundido cruzado entre piezas: igual potencia (por defecto), lineal o curva en S.
- **MEZCLAR**: NONE conserva el orden de cada fuente, EACH mezcla cada fuente por separado, ALL mezcla todas las piezas juntas.
- **VAR. TAMAÑO**: Cuánto difieren las duraciones de los trozos dentro de cada fuente.
- **CORTES**: En cuántos trozos se corta esta fuente.
- **CORTES A**: En cuántos trozos se corta A, de 2 a 256.
- **CORTES B**: En cuántos trozos se corta B, de 2 a 256.
- **FUENTE**: Qué fuente muestra MEZCLA: toca para pasar por A, B, C…
- **SINCR.**: FREE: TROZOS piezas. A, LONGEST, SHORTEST: tan largo como esa fuente; se añaden piezas hasta alcanzarla.
- **PISTA**: La pista que lee esta fuente: toca para ir a la siguiente pista libre con audio.
- **PESO**: Con qué frecuencia se usa esta fuente, en la escala de A (1 − PARTE DE B) y B (PARTE DE B).
- **FUNDIDO CRUZADO**: Fundido cruzado de igual potencia en cada unión, de 0 a 200 ms.

## Twilight

Edición precisa y restauración de la pista seleccionada. Selecciona en la línea de tiempo (mantén pulsado y arrastra); Procesar aplica la operación elegida.

### EDITAR

Selección, portapapeles, arreglo y pegado, todo sobre regiones: exacto a la muestra, deshecho al instante.

### NIVEL

Ganancia, normalización, fundidos de entrada y salida con sus duraciones y curvas, envolventes, DC, recorte suave, medición.

### DINÁMICA

Gate, expansor, compresor y limitador de true peak sobre la selección.

### TIEMPO

Tempo conservando la altura, altura conservando la duración, velocidad de cinta, ajustar a una duración, de BPM a BPM.

### RESTAURAR

Reducción de ruido, eliminación de zumbido, clics, pops y saturación, rumble, limpieza de voz y silencios.

### ANÁLISIS

Cómo muestra la pista la línea de tiempo (onda, espectrograma, espectro), medición y el mapa antes/después.

### CANALES (avanzado)

Intercambiar, mono, un solo lado, polaridad, balance, separar en pistas, archivos mono y estéreo.

### MARCAS (avanzado)

Marcadores: añadir, saltar entre ellos, quitar; ataques y pulsos encontrados en el audio.

### HISTORIAL (avanzado)

Cada paso que puede deshacerse, del más reciente al más antiguo: vuelve a cualquiera de ellos.

### Controles

- **+ MARCADOR**: Un marcador en el cursor.
- **TODO**: Selecciona toda la pista.
- **ANALIZAR**: Espectro medio de la selección y su frecuencia más fuerte (se muestra en la vista Espectro).
- **ATAQUES**: Un marcador en cada ataque encontrado en la selección (o en la pista).
- **MAPA B/A**: Muestra u oculta el pequeño mapa antes/después en la esquina inferior derecha de la línea de tiempo.
- **ATRÁS**: Vuelve a antes de este paso (él y todo lo posterior se deshace).
- **TIEMPOS**: Mide el tempo del audio, marca los pulsos y pone el tempo en FROM de BPM → BPM.
- **CANALES**: Canales sobre los que actúan las operaciones de renderizado y la polaridad: ambos, solo el izquierdo o solo el derecho.
- **BORRAR**: Quita la selección.
- **BORRAR ENV.**: Quita las envolventes de volumen de las regiones que toca la selección.
- **BORRAR MARCAS**: Quita todos los marcadores.
- **COPIAR**: Guarda la selección en el portapapeles (no se copia audio: las regiones apuntan a los mismos archivos).
- **RECORTAR**: Conserva solo la selección de toda la pista.
- **CORTAR**: Quita la selección y la guarda en el portapapeles.
- **ELIM. MARCA**: Quita el marcador más cercano al cursor.
- **ELIMINAR**: Quita la selección; con ripple, lo que sigue cierra el hueco.
- **DUPL.**: Pone una copia de la selección justo después de ella.
- **BORDE ENTRADA**: Lleva el inicio de la región más cercana al cursor hasta el cursor.
- **BORDE SALIDA**: Lleva el final de la región más cercana al cursor hasta el cursor.
- **FIN**: Final de la selección en segundos: escríbelo o ajústalo de 10 en 10 ms.
- **OLVIDAR**: Olvida el perfil; la reducción de ruido lo estima entonces a partir de los pasajes más silenciosos.
- **INSERTAR**: Inserta al inicio de la selección un silencio tan largo como ella.
- **UNIR**: Une regiones que se continúan; las demás se renderizan en un solo archivo.
- **SOLO I**: El lado izquierdo en ambos.
- **APRENDER**: Aprende el perfil de ruido a partir de la selección: selecciona una pausa que solo tenga ruido.
- **DURACIÓN**: Duración de la selección en segundos (el inicio se mantiene).
- **BUCLE**: Pone los marcadores de bucle en la selección y activa el bucle.
- **MARCAR**: Un marcador en cada silencio encontrado con los ajustes de SILENCIOS.
- **MARCAR ▶**: Lleva el cursor al marcador siguiente.
- **IGUALAR**: A/B reproduce el original al volumen del resultado (comparación justa), o tal cual.
- **MEDIR**: Pico, true peak, RMS, DC, sonoridad (LUFS) y muestras saturadas de la selección.
- **MONO**: Izquierdo y derecho promediados, en ambos lados.
- **MOVER**: Mueve la selección al cursor.
- **NORMAL**: Canales tal como se grabaron.
- **PEGAR**: Pega en el inicio de la selección o en el cursor; el modo lo fija la operación PEGAR (insertar, sobrescribir, mezclar).
- **POLARIDAD**: Invierte la polaridad de la selección, en los canales elegidos en CANALES.
- **SOLO D**: El lado derecho en ambos.
- **REHACER**: Rehace el paso que acabas de deshacer.
- **REGIÓN**: Selecciona la región bajo el cursor.
- **QUITAR**: Quita los silencios (lo que sigue se adelanta).
- **INVERTIR**: Reproduce la selección al revés, con exactitud.
- **RIPPLE**: Activado: eliminar o insertar mueve lo que sigue. Desactivado: el resto se queda en su sitio.
- **ACORTAR**: Acorta cada silencio hasta la duración que se conserva.
- **SILENCIO**: Silencia la selección; nada se mueve.
- **DIVIDIR**: Corta las regiones en el cursor.
- **SEPARAR CANAL**: Pone izquierdo y derecho en dos pistas nuevas.
- **INICIO**: Inicio de la selección en segundos: escríbelo o ajústalo de 10 en 10 ms.
- **INTERCAMBIAR**: Intercambia izquierdo y derecho en la selección.
- **S–E**: Selecciona entre los marcadores de inicio y fin del transporte.
- **RECORTAR**: Recorta hasta la selección las regiones que toca.
- **DESHACER**: Deshace el último paso.
- **VISTA**: Cómo muestra la línea de tiempo la pista seleccionada: forma de onda, espectrograma o el espectro de la selección.
- **◀ MARCAR**: Lleva el cursor al marcador anterior.

## Sapphire

Compón en esta pista de Sapphire: un instrumento modular o SoundFonts, tocados con las teclas, MIDI, secuenciadores o el tracker; Procesar lo renderiza.

### CANCIÓN

La canción del tracker: sus instrumentos (patches modulares o presets de SoundFont), canales, filas por pulso, velocidad.

### PATRÓN

El patrón que muestra el tracker, su duración, patrones nuevos o clonados y el orden en que suenan.

### RACK

Los módulos del patch. Conecta con dos toques: una salida y luego una entrada iluminada. Toca el nombre de un módulo para ver sus controles.

### CABLES (avanzado)

Cada conexión, de salida a entrada; ✕ quita una. Los cables 'late' cierran un bucle un subbloque después.

### VOZ

Cómo las notas se vuelven voces: mono, legato o poli, unísono, desafinación, apertura estéreo, portamento.

### TECLAS

Toca con varios dedos; GRABAR guarda las notas tocadas mientras corre el transporte.

### PATCH

Un instrumento nuevo, los cuatro ejemplos y los presets guardados en la sesión.

### Controles

- **ARP**: El arpegiador del canal: apagado, arriba, abajo, arriba-abajo, orden (como se toca), aleatorio, acorde. Las notas mantenidas se vuelven un patrón en la cuadrícula de VELOCIDAD DEL ARP.
- **GATE DEL ARP**: Cuánto dura cada nota arpegiada, como parte de su paso.
- **RETENCIÓN DEL ARP**: Activado: el último acorde sigue sonando tras soltar las teclas, hasta un acorde nuevo.
- **OCTAVAS DEL ARP**: Cuántas octavas sube el arpegio (1 a 4).
- **VELOCIDAD DEL ARP**: Duración de cada paso del arpegiador: 1/4, 1/8, 1/16, 1/32 o tresillos.
- **SWING DEL ARP**: Retrasa uno de cada dos pasos, hasta medio paso.
- **ATAQUE**: Cuánto tarda una nota en llegar a su nivel máximo.
- **BAJO**: Ejemplo: bajo mono, sierra y sub a través de un ladder con su envolvente, glide legato.
- **TIEMPOS**: Duración del patrón en edición, en pulsos.
- **CANAL**: El canal que ajusta la página CANAL (el canal del cursor del tracker).
- **CANALES**: Canales del tracker (7 a 16); cada uno toca una nota a la vez con el instrumento que indican sus notas.
- **ACORDE**: Activado: el cursor se queda tras una nota, así que las siguientes forman un acorde.
- **CLONAR**: Añade a la canción una copia del patrón mostrado (y al final del orden).
- **CORTE**: Dónde empieza a actuar el filtro.
- **CAÍDA**: Cuánto tarda luego en bajar hasta el SOSTENIDO.
- **DELAY**: Retrasa la nota dentro de su fila.
- **DESAFINACIÓN**: Cuánto se desafinan las voces al unísono, en cents (las voces exteriores).
- **DRONE**: Ejemplo: sierra grave, quinta y ruido rosa a través de un ladder resonante que se mueve lentamente; mantén una tecla.
- **DESCARTAR**: Quita el patrón en edición (y sus clips en el arreglo).
- **CANTIDAD DE ENV.**: Cuántas octavas abre (o cierra) el corte la envolvente del filtro.
- **ENVOLVENTE**: La envolvente de un módulo SoundFont: la del propio archivo, o personalizada (ATAQUE, CAÍDA, SOSTENIDO, LIBERACIÓN para todas las notas, a partir de la del preset).
- **FADE IN**: Un fundido al inicio de la parte que se conserva, para que no haga clic.
- **FADE OUT**: Un fundido al final de la parte que se conserva.
- **FILTRO**: El filtro de un módulo SoundFont: apagado, paso bajo, paso alto, paso banda o notch, moldeado por CORTE y RESONANCIA.
- **FINO**: Afinación fina en cents: de las notas seleccionadas, o del sonido entero en una capa o un módulo SoundFont.
- **FX 1**: El primer efecto del canal (EQ Charon, Heisenberg, Wagner, compresor, gate, limitador) con sus ajustes por defecto; tócalo para cambiarlo.
- **FX 1 MIX**: Del canal seco (0 %) a solo el efecto (100 %).
- **FX 2**: El segundo efecto del canal, después del primero.
- **FX 2 MIX**: Del canal seco (0 %) a solo el efecto (100 %).
- **EDITAR FX**: Cuál de los dos efectos del canal cambian los deslizadores de abajo.
- **MEZCLA FX**: Del canal seco (0 %) a solo el efecto (100 %).
- **GANANCIA**: La ganancia propia del sample, en dB (Normalizar la ajusta para que la parte conservada llegue a 0 dB de pico).
- **GATE**: Cuánto de su duración suena la nota (el resto es silencio hasta la siguiente).
- **GLIDE**: Portamento: tiempo que tarda la altura en ir a una nota nueva.
- **INSTRUMENTO**: El instrumento que tocan las notas seleccionadas.
- **SEGUIMIENTO DE TECLA**: Cuánto sigue el corte a la tecla tocada.
- **GLIDE LEGATO**: Activado: solo se desliza de una nota mantenida a la siguiente. Desactivado: todas las notas se deslizan.
- **DURACIÓN**: Cuánto duran las notas seleccionadas, en filas.
- **NIVEL**: El nivel de una capa o de un módulo SoundFont, en dB.
- **FADE DEL BUCLE**: Un fundido cruzado del final del bucle a su inicio, para que el bucle no haga clic.
- **MIDI**: Dispositivos MIDI conectados (USB o Bluetooth): sus notas tocan la pista de instrumento seleccionada.
- **MODO**: mono: una nota, cada una redispara; legato: una nota, las mantenidas se deslizan sin redisparar; poli: una voz por nota.
- **NUEVO**: PATCH: convierte la pista vacía en instrumento, o recarga la voz básica. PATRÓN: añade un patrón vacío a la canción.
- **NUEVA DURACIÓN**: Cuánto dura una nota escrita, en filas.
- **NOTAS**: Las notas grabadas en la pista: suenan con el transporte y entran en Procesar y en las exportaciones; tócalo para borrarlas.
- **OCTAVA**: El do más grave del teclado.
- **PAD**: Ejemplo: pad poli, dos sierras por voz, unísono 2, LFO de filtro lento, envolvente larga.
- **PAN**: Izquierda o derecha (en un módulo SoundFont, sumado al lugar propio de cada sample).
- **PÁNICO**: Silencia todos los instrumentos (una nota colgada).
- **PATRÓN**: El patrón que se muestra y edita en el tracker.
- **PEDAL**: El pedal de sostenido del canal en el cursor: pisado, suelto, ninguno. Mientras está pisado, los finales de nota lo esperan.
- **AFINACIÓN**: Sigue las teclas (ROOT lo toca tal cual), o su propia altura en todas las teclas. Los cortes siempre conservan su propia altura.
- **REPRODUCIR**: Un sample que suena mientras se mantiene la tecla (con su release), o una vez hasta el final haga lo que haga la tecla (batería, golpes).
- **IMPRIMIR ARP**: Escribe como notas en el patrón lo que toca el arpegiador del canal, y apaga el arpegiador.
- **PROBABILIDAD**: Probabilidad de que la nota suene cada vez (decidida por la semilla de la canción: un renderizado suena como se oyó).
- **CUANTIZAR**: Lleva las notas seleccionadas a las filas.
- **GRABAR**: Activado: las notas tocadas mientras corre el transporte quedan en la pista (Parar las guarda; Deshacer las quita).
- **LIBERACIÓN**: Cuánto tarda la nota en apagarse al soltar la tecla.
- **QUITAR**: Devuelve la pista a pista vacía (deshacer recupera el instrumento).
- **RENDERIZAR CANAL**: Renderiza solo este canal de la canción (con su arpegiador y efectos) en una nueva pista de audio para Kadavra.
- **RESONANCIA**: Cuánto resuena el filtro en su punto de corte.
- **TÓNICA**: La tecla en la que el sample suena a su propia altura (o la primera nota de la escala en CANCIÓN).
- **FILAS**: Duración del patrón mostrado, en filas (1 a 256).
- **FILAS/TIEMPO**: Filas por pulso del tempo de la sesión: 4 hace que cada fila sea una semicorchea en 4/4.
- **GUARDAR PRESET**: Guarda este patch en la sesión con su nombre, para cargarlo en cualquier pista de instrumento.
- **ESCALA**: La escala de la canción (14 incluidas). Con BLOQUEO DE ESCALA activado, las notas escritas caen en ella.
- **BLOQUEO DE ESCALA**: Activado: una nota escrita fuera de la escala se escribe en la nota más cercana de la escala (los empates van hacia abajo).
- **SECUENCIA**: Ejemplo: una melodía de 8 pasos y un charles euclidiano que suenan con el transporte (pulsa Reproducir).
- **CANCIÓN**: Crea una canción de notas para esta pista (tracker, piano roll, curvas, arreglo).
- **VELOCIDAD**: Ticks por fila: con qué finura se mueven slides, vibrato, retardos y redisparos (Axx la cambia en la canción).
- **APERTURA**: Cuánto se abren las voces al unísono a izquierda y derecha.
- **INICIO**: Dónde empiezan las notas dentro del sample.
- **PASO**: Cuántas filas avanza el cursor tras una nota escrita.
- **SOSTENIDO**: El nivel que se mantiene mientras la tecla está pulsada.
- **TAKE**: Otra interpretación de la misma canción: las probabilidades de las notas, los arpegios y el azar de cada modulador sorteados de nuevo. 0 es la canción como se hizo.
- **TRACKER**: Activado: el instrumento se vuelve una canción de tracker (su patch es el instrumento 01). Desactivado: vuelve al patch único (Deshacer recupera la canción).
- **TRANSPONER**: Mueve las notas seleccionadas en semitonos; en un módulo SoundFont, el preset entero (±24).
- **UNÍSONO**: Osciladores por voz, desafinados (DESAFINACIÓN) y repartidos en el campo estéreo.
- **VELOCIDAD**: Con qué fuerza tocan las teclas en pantalla. En una capa o un módulo SoundFont: cuánto cambia el nivel la velocidad (0 %: siempre al máximo).
- **VISTA**: Qué muestra el área de vista en Sapphire: la línea de tiempo o el tracker.
- **VOCES**: Notas simultáneas en modo poli (con unísono, notas × unísono es como máximo 16). En un módulo SoundFont: 1 a 32 (un sample estéreo usa dos).
- **VOLUMEN**: Nivel del instrumento antes del fader de la pista.
- **ONDA**: La forma del oscilador: sierra, cuadrada (con ANCHO DE PULSO), triángulo, seno, ruido.
