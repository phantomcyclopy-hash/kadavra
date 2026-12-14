package com.kadrava.audio.guide

import java.util.Locale

/**
 * 1.4.0: the app's words in Portuguese (Brazil) or Spanish, chosen in the gear (English by default). Every word on screen
 * passes through [t] (by the UI's Lang, in AeroText and the canvases' stxt): what the table knows is translated, keeping its case (a
 * label in capitals stays in capitals); "+ ", "…", a number after it ("GAIN 3") and the pieces of "Gain · Pan · Volume"
 * are handled around the words. The audio world's own words stay as they are everywhere — Master, Envelope, LFO, Pan,
 * Solo, Tracker, SoundFont, the parameters' short names — and so do names (songs, channels, presets) and the manual. What
 * TalkBack reads stays in English.
 */
object Words {
    /** The languages offered, as each names itself. */
    val NAMES = listOf("en" to "English", "pt" to "Português (Brasil)", "es" to "Español")

    private val caches = HashMap<String, HashMap<String, String>>()

    /** [s] in [c] ("pt", "es"; as it is in English or when the table has no word for it). */
    fun t(c: String, s: String): String {
        if (c == "en" || s.isEmpty()) return s
        val d = when (c) { "pt" -> PT; "es" -> ES; else -> return s }
        val cache = synchronized(caches) { caches.getOrPut(c) { HashMap() } }
        synchronized(cache) { cache[s] }?.let { return it }
        val r = translate(s, d) ?: s
        synchronized(cache) { if (cache.size < 6000) cache[s] = r }
        return r
    }

    private fun translate(s: String, d: Map<String, String>): String? {
        exact(s, d)?.let { return it }
        // what is around the words: "+ " or "⇅ " before, "…", ":", " 3" after
        val lead = s.takeWhile { !it.isLetter() }
        val trail = s.takeLastWhile { !it.isLetter() && it != ')' }
        if ((lead.isNotEmpty() || trail.isNotEmpty()) && lead.length + trail.length < s.length) {
            val core = s.substring(lead.length, s.length - trail.length)
            translate(core, d)?.let { return lead + it + trail }
        }
        for (sep in listOf(" · ", ": ", " / ")) {
            if (!s.contains(sep)) continue
            val parts = s.split(sep)
            val out = parts.map { p -> if (p.isEmpty()) p else (translate(p, d) ?: p) }
            if (out != parts) return out.joinToString(sep)
        }
        return null
    }

    private fun exact(s: String, d: Map<String, String>): String? {
        val v = d[s.lowercase(Locale.ROOT)] ?: return null
        val letters = s.filter { it.isLetter() }
        return when {
            letters.length > 1 && letters.all { it.isUpperCase() } -> v.uppercase(Locale.ROOT)
            s.firstOrNull()?.isUpperCase() == true -> v.replaceFirstChar { it.uppercaseChar() }
            // in lower case on screen, the word too (unless it opens with capitals, as LFO)
            s.firstOrNull()?.isLowerCase() == true && v.getOrNull(1)?.isUpperCase() != true -> v.replaceFirstChar { it.lowercaseChar() }
            else -> v
        }
    }

    private val PT: Map<String, String>
    private val ES: Map<String, String>

    init {
        val pt = HashMap<String, String>(); val es = HashMap<String, String>()
        for (line in TABLE.lines()) {
            val l = line.trim()
            if (l.isEmpty() || l.startsWith("#")) continue
            val p = l.split('|')
            if (p.size != 3) continue
            val k = p[0].trim().lowercase(Locale.ROOT)
            if (p[1].isNotBlank()) pt[k] = p[1].trim()
            if (p[2].isNotBlank()) es[k] = p[2].trim()
        }
        PT = pt; ES = es
    }

    /** English | Portuguese (Brazil) | Spanish — the words as they read in sentence case (capitals follow the screen). */
    private const val TABLE = """
# the studios' bars
projects|Projetos|Proyectos
new|Novo|Nuevo
jobs|Tarefas|Tareas
import|Importar|Importar
eject|Ejetar|Expulsar
remove|Remover|Quitar
export|Exportar|Exportar
export all|Exportar tudo|Exportar todo
export now|Exportar agora|Exportar ahora
export options|Opções de exportação|Opciones de exportación
export check|Checagem da exportação|Revisión de exportación
export every song|Exportar todas as músicas|Exportar todas las canciones
export to kadavra|Exportar para o Kadavra|Exportar a Kadavra
cancel export|Cancelar exportação|Cancelar exportación
general|Geral|General
manual|Manual|Manual
what to do|O que fazer|Qué hacer
# common keys
open|Abrir|Abrir
close|Fechar|Cerrar
done|Pronto|Listo
cancel|Cancelar|Cancelar
save|Salvar|Guardar
save as|Salvar como|Guardar como
save here|Salvar aqui|Guardar aquí
save as template|Salvar como modelo|Guardar como plantilla
load|Carregar|Cargar
delete|Excluir|Eliminar
copy|Copiar|Copiar
copied|Copiado|Copiado
paste|Colar|Pegar
paste here|Colar aqui|Pegar aquí
paste after it|Colar depois|Pegar después
paste at the cursor|Colar no cursor|Pegar en el cursor
paste at the needle|Colar na agulha|Pegar en la aguja
cut|Cortar|Cortar
duplicate|Duplicar|Duplicar
clone|Clonar|Clonar
rename|Renomear|Renombrar
reset|Redefinir|Restablecer
clear|Limpar|Borrar
undo|Desfazer|Deshacer
redo|Refazer|Rehacer
more|Mais|Más
less|Menos|Menos
show more|Mostrar mais|Mostrar más
show less|Mostrar menos|Mostrar menos
keep|Manter|Mantener
keep it|Manter|Mantener
discard|Descartar|Descartar
dismiss|Dispensar|Descartar
change|Trocar|Cambiar
edit|Editar|Editar
move|Mover|Mover
move up|Subir|Subir
move down|Descer|Bajar
move to|Mover para|Mover a
merge|Juntar|Unir
split|Dividir|Dividir
select|Selecionar|Seleccionar
select nothing|Nada selecionado|Nada seleccionado
stop selecting|Parar seleção|Dejar de seleccionar
make|Criar|Crear
add|Adicionar|Añadir
add:|Adicionar:|Añadir:
none|Nenhum|Ninguno
all|Tudo|Todo
both|Ambos|Ambos
everything|Tudo|Todo
yes|Sim|Sí
no|Não|No
fit|Ajustar|Ajustar
snap|Ajustar|Ajustar
search|Buscar|Buscar
title|Título|Título
type|Tipo|Tipo
file|Arquivo|Archivo
folder|Pasta|Carpeta
new folder|Nova pasta|Nueva carpeta
open the folder|Abrir a pasta|Abrir la carpeta
make the folder here|Criar a pasta aqui|Crear la carpeta aquí
date|Data|Fecha
image|Imagem|Imagen
pick an image|Escolher imagem|Elegir imagen
screen|Tela|Pantalla
tools|Ferramentas|Herramientas
# the gear
landscape|Paisagem|Horizontal
islands|Ilhas|Islas
status bar|Barra de status|Barra de estado
light effects|Efeitos de luz|Efectos de luz
boot sound|Som de abertura|Sonido de inicio
steady output|Saída estável|Salida estable
diagnostics|Diagnóstico|Diagnóstico
diagnostics of this phone|Diagnóstico deste celular|Diagnóstico de este teléfono
measure this phone|Medir este celular|Medir este teléfono
language|Idioma|Idioma
scrub|Scrub|Scrub
sound in and out|Som: entrada e saída|Sonido: entrada y salida
notes|Notas|Notas
tap twice|Dois toques|Dos toques
… marked notes too|… notas marcadas também|… también notas marcadas
buzz|Vibrar|Vibrar
vibrato gone|sem vibrato|sin vibrato
head|Cabeça|Cabeza
up/down|Cima/Baixo|Arriba/Abajo
left/right|Esq./Dir.|Izq./Der.
sample folders|Pastas de samples|Carpetas de samples
sample banks|Bancos de samples|Bancos de samples
sample bank|Banco de samples|Banco de samples
in the app|No app|En la app
# transport, mixer
play|Tocar|Reproducir
pause|Pausar|Pausa
stop|Parar|Detener
forward|Avançar|Avanzar
loop|Loop|Bucle
result|Resultado|Resultado
mixer|Mixer|Mezclador
meters|Medidores|Medidores
routing|Roteamento|Ruteo
gain|Ganho|Ganancia
volume|Volume|Volumen
mute|Mudo|Silenciar
unmute|Tirar o mudo|Quitar silencio
mute all|Silenciar tudo|Silenciar todo
every channel|Todos os canais|Todos los canales
reset (nothing muted, nothing soloed)|Redefinir (nada mudo, nada em solo)|Restablecer (nada silenciado, nada en solo)
master volume|Volume master|Volumen master
master pan|Pan master|Pan master
keys|Teclas|Teclas
vel soft|Vel suave|Vel suave
vel medium|Vel média|Vel media
vel hard|Vel forte|Vel fuerte
live|Ao vivo|En vivo
stop live|Parar ao vivo|Detener en vivo
process|Processar|Procesar
preview|Prévia|Previa
ready|pronto|listo
# tempo and scale
metre and tempo|Compasso e andamento|Compás y tempo
metre|Compasso|Compás
project tempo|Tempo do projeto|Tempo del proyecto
tempo curve|Curva de tempo|Curva de tempo
project|Projeto|Proyecto
the project's|O do projeto|El del proyecto
the project's metre|O compasso do projeto|El compás del proyecto
scale|Escala|Escala
root|Tônica|Tónica
time signature|Fórmula de compasso|Compás
# the Tracker
grid|Grade|Rejilla
block|Bloco|Bloque
blocks|Blocos|Bloques
channel|Canal|Canal
channels|Canais|Canales
new channel|Novo canal|Nuevo canal
empty channel|Canal vazio|Canal vacío
audio channel|Canal de áudio|Canal de audio
instrument (with a block at the playhead)|Instrumento (com um bloco na agulha)|Instrumento (con un bloque en el cabezal)
audio (record or bring audio)|Áudio (gravar ou trazer áudio)|Audio (grabar o traer audio)
automation (a row for the master)|Automação (uma linha para o master)|Automatización (una fila para el master)
automate the master|Automatizar o master|Automatizar el master
another automation|Outra automação|Otra automatización
automation|Automação|Automatización
automate|Automatizar|Automatizar
automation row (tempo, effects)|Linha de automação (tempo, efeitos)|Fila de automatización (tempo, efectos)
block here|Bloco aqui|Bloque aquí
no block yet|Nenhum bloco ainda|Aún no hay bloques
song|Música|Canción
new song|Nova música|Nueva canción
pattern|Padrão|Patrón
clone channel|Clonar canal|Clonar canal
delete channel|Excluir canal|Eliminar canal
channel to the left|Canal à esquerda|Canal a la izquierda
channel to the right|Canal à direita|Canal a la derecha
# a channel's modules
add a module|Adicionar um módulo|Añadir un módulo
add to the master|Adicionar ao master|Añadir al master
instrument|Instrumento|Instrumento
effects|Efeitos|Efectos
effect|Efeito|Efecto
audio|Áudio|Audio
layer|Camada|Capa
new layer|Nova camada|Nueva capa
remove this layer|Remover esta camada|Quitar esta capa
drum machine|Bateria eletrônica|Caja de ritmos
oscillator|Oscilador|Oscilador
arpeggiator|Arpejador|Arpegiador
modules|Módulos|Módulos
module|Módulo|Módulo
this module|Este módulo|Este módulo
copy module|Copiar módulo|Copiar módulo
copy effects|Copiar efeitos|Copiar efectos
copy instrument|Copiar instrumento|Copiar instrumento
copy everything|Copiar tudo|Copiar todo
paste effects|Colar efeitos|Pegar efectos
clear effects|Limpar efeitos|Borrar efectos
on: tap to bypass|Lig.: toque para desviar|On: toca para omitir
bypassed: tap to turn on|Desviado: toque para ligar|Omitido: toca para activar
source|Fonte|Fuente
filter|Filtro|Filtro
level|Nível|Nivel
voices|Vozes|Voces
voice|Voz|Voz
lfo to|LFO para|LFO a
lfo amount|LFO quantidade|LFO cantidad
amount|Quantidade|Cantidad
octave|Oitava|Octava
semitone|Semitom|Semitono
fine|Fino|Fino
sample|Sample|Sample
samples|Samples|Samples
slices|Fatias|Cortes
normalize|Normalizar|Normalizar
reverse|Inverter|Invertir
find note|Achar nota|Hallar nota
pitch|Afinação|Afinación
fade in|Fade in|Fade in
fade out|Fade out|Fade out
loop fade|Fade do loop|Fade del bucle
while the key is held|enquanto a tecla é segurada|mientras se mantiene la tecla
follows the keys|segue as teclas|sigue las teclas
# the piano roll
piano roll|Piano roll|Piano roll
slide|Slide|Slide
no slide|Sem slide|Sin slide
connect slide|Conectar slide|Conectar slide
curves|Curvas|Curvas
edit notes|Editar notas|Editar notas
delete the selected notes|Excluir as notas selecionadas|Eliminar las notas seleccionadas
copy the selected notes|Copiar as notas selecionadas|Copiar las notas seleccionadas
quantize to the grid|Quantizar na grade|Cuantizar a la rejilla
octave up|Oitava acima|Octava arriba
octave down|Oitava abaixo|Octava abajo
up an octave|Uma oitava acima|Una octava arriba
down an octave|Uma oitava abaixo|Una octava abajo
up a semitone|Um semitom acima|Un semitono arriba
down a semitone|Um semitom abaixo|Un semitono abajo
velocity|Velocidade|Velocidad
length|Duração|Duración
# sheets and lists
no jobs yet.|Nenhuma tarefa ainda.|Aún no hay tareas.
nothing here yet.|Nada aqui ainda.|Nada aquí todavía.
open this project|Abrir este projeto|Abrir este proyecto
rename this project|Renomear este projeto|Renombrar este proyecto
import songs|Importar músicas|Importar canciones
import a folder|Importar uma pasta|Importar una carpeta
import audio|Importar áudio|Importar audio
import zip|Importar ZIP|Importar ZIP
export zip|Exportar ZIP|Exportar ZIP
choose a bank|Escolher um banco|Elegir un banco
from a sample bank|De um banco de samples|De un banco de samples
search the phone|Buscar no celular|Buscar en el teléfono
presets|Presets|Presets
tracker|Tracker|Tracker
timeline|Linha do tempo|Línea de tiempo
to module|Para o módulo|Al módulo
track|Faixa|Pista
place|Lugar|Lugar
spectrum|Espectro|Espectro
spectrogram|Espectrograma|Espectrograma
"""
}
