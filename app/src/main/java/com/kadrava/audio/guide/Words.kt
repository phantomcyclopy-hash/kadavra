package com.kadrava.audio.guide

import java.util.Locale

/**
 * 1.4.0: the app's words in Portuguese (Brazil) or Spanish, chosen in the gear (English by default); 1.5.3: Japanese too, and the
 * modules' settings, their values, the lists and the messages translated as well. Every word on screen
 * passes through [t] (by the UI's Lang, in AeroText and the canvases' stxt): what the table knows is translated, keeping its case (a
 * label in capitals stays in capitals); "+ ", "…", a number after it ("GAIN 3") and the pieces of "Gain · Pan · Volume"
 * are handled around the words. 1.5.3: the audio world's words as the localised studios name them (Ataque, Ataque, アタック),
 * the acronyms kept (LFO, ADSR, BPM, EQ); the modules' names and Kadavra's own words stay as they are, and so do names
 * (songs, channels, presets) and the manual. What TalkBack reads stays in English.
 */
object Words {
    /** The languages offered, as each names itself. */
    val NAMES = listOf("en" to "English", "pt" to "Português (Brasil)", "es" to "Español", "ja" to "日本語")

    private val caches = HashMap<String, HashMap<String, String>>()

    /** [s] in [c] ("pt", "es", "ja"; as it is in English or when the table has no word for it). */
    fun t(c: String, s: String): String {
        if (c == "en" || s.isEmpty()) return s
        val d = when (c) { "pt" -> PT; "es" -> ES; "ja" -> JA; else -> return s }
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
    private val JA: Map<String, String>

    init {
        val pt = HashMap<String, String>(); val es = HashMap<String, String>(); val ja = HashMap<String, String>()
        for (table in TABLES) for (line in table.lines()) {
            val l = line.trim()
            if (l.isEmpty() || l.startsWith("#")) continue
            val p = l.split('|')
            if (p.size != 4) continue
            val k = p[0].trim().lowercase(Locale.ROOT)
            if (p[1].isNotBlank()) pt[k] = p[1].trim()
            if (p[2].isNotBlank()) es[k] = p[2].trim()
            if (p[3].isNotBlank()) ja[k] = p[3].trim()
        }
        PT = pt; ES = es; JA = ja
    }

    /**
     * English | Portuguese (Brazil) | Spanish | Japanese — the words as they read in sentence case (capitals follow the
     * screen). 1.5.3: Japanese added; the table in pieces (a constant of the class file holds at most 64 KB).
     */
    private const val TABLE1 = """
# the studios' bars
projects|Projetos|Proyectos|プロジェクト
new|Novo|Nuevo|新規
jobs|Tarefas|Tareas|タスク
import|Importar|Importar|読み込み
eject|Ejetar|Expulsar|取り出し
remove|Remover|Quitar|削除
export|Exportar|Exportar|書き出し
export all|Exportar tudo|Exportar todo|すべて書き出し
export now|Exportar agora|Exportar ahora|今すぐ書き出し
export options|Opções de exportação|Opciones de exportación|書き出しオプション
export check|Checagem da exportação|Revisión de exportación|書き出しチェック
export every song|Exportar todas as músicas|Exportar todas las canciones|全曲を書き出し
export to kadavra|Exportar para o Kadavra|Exportar a Kadavra|Kadavraへ書き出し
cancel export|Cancelar exportação|Cancelar exportación|書き出しを中止
general|Geral|General|一般
manual|Manual|Manual|マニュアル
what to do|O que fazer|Qué hacer|使い方
# common keys
open|Abrir|Abrir|開く
close|Fechar|Cerrar|閉じる
done|Pronto|Listo|完了
cancel|Cancelar|Cancelar|キャンセル
save|Salvar|Guardar|保存
save as|Salvar como|Guardar como|名前を付けて保存
save here|Salvar aqui|Guardar aquí|ここに保存
save as template|Salvar como modelo|Guardar como plantilla|テンプレートとして保存
load|Carregar|Cargar|読み込み
delete|Excluir|Eliminar|削除
copy|Copiar|Copiar|コピー
copied|Copiado|Copiado|コピーしました
paste|Colar|Pegar|貼り付け
paste here|Colar aqui|Pegar aquí|ここに貼り付け
paste after it|Colar depois|Pegar después|後ろに貼り付け
paste at the cursor|Colar no cursor|Pegar en el cursor|カーソル位置に貼り付け
paste at the needle|Colar na agulha|Pegar en la aguja|再生位置に貼り付け
cut|Cortar|Cortar|切り取り
duplicate|Duplicar|Duplicar|複製
clone|Clonar|Clonar|クローン
rename|Renomear|Renombrar|名前を変更
reset|Redefinir|Restablecer|リセット
clear|Limpar|Borrar|クリア
undo|Desfazer|Deshacer|元に戻す
redo|Refazer|Rehacer|やり直す
more|Mais|Más|もっと
less|Menos|Menos|少なく
show more|Mostrar mais|Mostrar más|もっと見る
show less|Mostrar menos|Mostrar menos|表示を減らす
keep|Manter|Mantener|保持
keep it|Manter|Mantener|保持する
discard|Descartar|Descartar|破棄
dismiss|Dispensar|Descartar|閉じる
change|Trocar|Cambiar|変更
edit|Editar|Editar|編集
move|Mover|Mover|移動
move up|Subir|Subir|上へ
move down|Descer|Bajar|下へ
move to|Mover para|Mover a|移動先
merge|Juntar|Unir|結合
split|Dividir|Dividir|分割
select|Selecionar|Seleccionar|選択
select nothing|Nada selecionado|Nada seleccionado|選択なし
stop selecting|Parar seleção|Dejar de seleccionar|選択を終了
make|Criar|Crear|作成
add|Adicionar|Añadir|追加
add:|Adicionar:|Añadir:|追加:
none|Nenhum|Ninguno|なし
all|Tudo|Todo|すべて
both|Ambos|Ambos|両方
everything|Tudo|Todo|すべて
yes|Sim|Sí|はい
no|Não|No|いいえ
fit|Ajustar|Ajustar|フィット
snap|Ajustar|Ajustar|スナップ
search|Buscar|Buscar|検索
title|Título|Título|タイトル
type|Tipo|Tipo|種類
file|Arquivo|Archivo|ファイル
folder|Pasta|Carpeta|フォルダ
new folder|Nova pasta|Nueva carpeta|新規フォルダ
open the folder|Abrir a pasta|Abrir la carpeta|フォルダを開く
make the folder here|Criar a pasta aqui|Crear la carpeta aquí|ここにフォルダを作成
date|Data|Fecha|日付
image|Imagem|Imagen|画像
pick an image|Escolher imagem|Elegir imagen|画像を選ぶ
screen|Tela|Pantalla|画面
tools|Ferramentas|Herramientas|ツール
# the gear
landscape|Paisagem|Horizontal|横向き
islands|Ilhas|Islas|アイランド
status bar|Barra de status|Barra de estado|ステータスバー
light effects|Efeitos de luz|Efectos de luz|軽量エフェクト
boot sound|Som de abertura|Sonido de inicio|起動音
steady output|Saída estável|Salida estable|安定出力
diagnostics|Diagnóstico|Diagnóstico|診断
diagnostics of this phone|Diagnóstico deste celular|Diagnóstico de este teléfono|この端末の診断
measure this phone|Medir este celular|Medir este teléfono|この端末を測定
language|Idioma|Idioma|言語
scrub|Scrub|Scrub|スクラブ
sound in and out|Som: entrada e saída|Sonido: entrada y salida|サウンドの入出力
notes|Notas|Notas|ノート
tap twice|Dois toques|Dos toques|ダブルタップ
… marked notes too|… notas marcadas também|… también notas marcadas|… マークしたノートも
buzz|Vibrar|Vibrar|振動
vibrato gone|sem vibrato|sin vibrato|ビブラート解除
head|Cabeça|Cabeza|ヘッド
up/down|Cima/Baixo|Arriba/Abajo|上/下
left/right|Esq./Dir.|Izq./Der.|左/右
sample folders|Pastas de samples|Carpetas de samples|サンプルフォルダ
sample banks|Bancos de samples|Bancos de samples|サンプルバンク
sample bank|Banco de samples|Banco de samples|サンプルバンク
in the app|No app|En la app|アプリ内
# transport, mixer
play|Tocar|Reproducir|再生
pause|Pausar|Pausa|一時停止
stop|Parar|Detener|停止
forward|Avançar|Avanzar|前へ
loop|Loop|Bucle|ループ
result|Resultado|Resultado|結果
mixer|Mixer|Mezclador|ミキサー
meters|Medidores|Medidores|メーター
routing|Roteamento|Ruteo|ルーティング
gain|Ganho|Ganancia|ゲイン
volume|Volume|Volumen|ボリューム
mute|Mudo|Silenciar|ミュート
unmute|Tirar o mudo|Quitar silencio|ミュート解除
mute all|Silenciar tudo|Silenciar todo|すべてミュート
every channel|Todos os canais|Todos los canales|全チャンネル
reset (nothing muted, nothing soloed)|Redefinir (nada mudo, nada em solo)|Restablecer (nada silenciado, nada en solo)|リセット(ミュート・ソロなし)
master volume|Volume master|Volumen master|マスターボリューム
master pan|Pan master|Pan master|マスターパン
keys|Teclas|Teclas|鍵盤
vel soft|Vel suave|Vel suave|ベロシティ 弱
vel medium|Vel média|Vel media|ベロシティ 中
vel hard|Vel forte|Vel fuerte|ベロシティ 強
live|Ao vivo|En vivo|ライブ
stop live|Parar ao vivo|Detener en vivo|ライブを停止
process|Processar|Procesar|処理
preview|Prévia|Previa|プレビュー
ready|pronto|listo|準備完了
# tempo and scale
metre and tempo|Compasso e andamento|Compás y tempo|拍子とテンポ
metre|Compasso|Compás|拍子
project tempo|Tempo do projeto|Tempo del proyecto|プロジェクトのテンポ
tempo curve|Curva de tempo|Curva de tempo|テンポカーブ
project|Projeto|Proyecto|プロジェクト
the project's|O do projeto|El del proyecto|プロジェクトのもの
the project's metre|O compasso do projeto|El compás del proyecto|プロジェクトの拍子
scale|Escala|Escala|スケール
root|Tônica|Tónica|ルート
time signature|Fórmula de compasso|Compás|拍子記号
# the Tracker
grid|Grade|Rejilla|グリッド
block|Bloco|Bloque|ブロック
blocks|Blocos|Bloques|ブロック
channel|Canal|Canal|チャンネル
channels|Canais|Canales|チャンネル
new channel|Novo canal|Nuevo canal|新規チャンネル
empty channel|Canal vazio|Canal vacío|空のチャンネル
audio channel|Canal de áudio|Canal de audio|オーディオチャンネル
instrument (with a block at the playhead)|Instrumento (com um bloco na agulha)|Instrumento (con un bloque en el cabezal)|インストゥルメント(再生位置にブロック)
audio (record or bring audio)|Áudio (gravar ou trazer áudio)|Audio (grabar o traer audio)|オーディオ(録音または読み込み)
automation (a row for the master)|Automação (uma linha para o master)|Automatización (una fila para el master)|オートメーション(マスター用の行)
automate the master|Automatizar o master|Automatizar el master|マスターをオートメーション
another automation|Outra automação|Otra automatización|別のオートメーション
automation|Automação|Automatización|オートメーション
automate|Automatizar|Automatizar|オートメーション
automation row (tempo, effects)|Linha de automação (tempo, efeitos)|Fila de automatización (tempo, efectos)|オートメーション行(テンポ、エフェクト)
block here|Bloco aqui|Bloque aquí|ここにブロック
no block yet|Nenhum bloco ainda|Aún no hay bloques|ブロックはまだありません
song|Música|Canción|曲
new song|Nova música|Nueva canción|新しい曲
pattern|Padrão|Patrón|パターン
clone channel|Clonar canal|Clonar canal|チャンネルをクローン
delete channel|Excluir canal|Eliminar canal|チャンネルを削除
channel to the left|Canal à esquerda|Canal a la izquierda|左のチャンネル
channel to the right|Canal à direita|Canal a la derecha|右のチャンネル
# a channel's modules
add a module|Adicionar um módulo|Añadir un módulo|モジュールを追加
add to the master|Adicionar ao master|Añadir al master|マスターに追加
instrument|Instrumento|Instrumento|インストゥルメント
effects|Efeitos|Efectos|エフェクト
effect|Efeito|Efecto|エフェクト
audio|Áudio|Audio|オーディオ
layer|Camada|Capa|レイヤー
new layer|Nova camada|Nueva capa|新規レイヤー
remove this layer|Remover esta camada|Quitar esta capa|このレイヤーを削除
drum machine|Bateria eletrônica|Caja de ritmos|ドラムマシン
oscillator|Oscilador|Oscilador|オシレーター
arpeggiator|Arpejador|Arpegiador|アルペジエーター
modules|Módulos|Módulos|モジュール
module|Módulo|Módulo|モジュール
this module|Este módulo|Este módulo|このモジュール
copy module|Copiar módulo|Copiar módulo|モジュールをコピー
copy effects|Copiar efeitos|Copiar efectos|エフェクトをコピー
copy instrument|Copiar instrumento|Copiar instrumento|インストゥルメントをコピー
copy everything|Copiar tudo|Copiar todo|すべてコピー
paste effects|Colar efeitos|Pegar efectos|エフェクトを貼り付け
clear effects|Limpar efeitos|Borrar efectos|エフェクトをクリア
on: tap to bypass|Lig.: toque para desviar|On: toca para omitir|オン:タップでバイパス
bypassed: tap to turn on|Desviado: toque para ligar|Omitido: toca para activar|バイパス中:タップでオン
source|Fonte|Fuente|ソース
filter|Filtro|Filtro|フィルター
level|Nível|Nivel|レベル
voices|Vozes|Voces|ボイス
voice|Voz|Voz|ボイス
lfo to|LFO para|LFO a|LFOの送り先
lfo amount|LFO quantidade|LFO cantidad|LFO量
amount|Quantidade|Cantidad|量
octave|Oitava|Octava|オクターブ
semitone|Semitom|Semitono|半音
fine|Fino|Fino|微調整
sample|Sample|Sample|サンプル
samples|Samples|Samples|サンプル
slices|Fatias|Cortes|スライス
normalize|Normalizar|Normalizar|ノーマライズ
reverse|Inverter|Invertir|リバース
find note|Achar nota|Hallar nota|音程を検出
pitch|Afinação|Afinación|ピッチ
fade in|Fade in|Fade in|フェードイン
fade out|Fade out|Fade out|フェードアウト
loop fade|Fade do loop|Fade del bucle|ループフェード
while the key is held|enquanto a tecla é segurada|mientras se mantiene la tecla|キーを押している間
follows the keys|segue as teclas|sigue las teclas|鍵盤に追従
# the piano roll
piano roll|Piano roll|Piano roll|ピアノロール
slide|Slide|Slide|スライド
no slide|Sem slide|Sin slide|スライドなし
connect slide|Conectar slide|Conectar slide|スライドを接続
curves|Curvas|Curvas|カーブ
edit notes|Editar notas|Editar notas|ノートを編集
delete the selected notes|Excluir as notas selecionadas|Eliminar las notas seleccionadas|選択したノートを削除
copy the selected notes|Copiar as notas selecionadas|Copiar las notas seleccionadas|選択したノートをコピー
quantize to the grid|Quantizar na grade|Cuantizar a la rejilla|グリッドにクオンタイズ
octave up|Oitava acima|Octava arriba|オクターブ上
octave down|Oitava abaixo|Octava abajo|オクターブ下
up an octave|Uma oitava acima|Una octava arriba|1オクターブ上
down an octave|Uma oitava abaixo|Una octava abajo|1オクターブ下
up a semitone|Um semitom acima|Un semitono arriba|半音上
down a semitone|Um semitom abaixo|Un semitono abajo|半音下
velocity|Velocidade|Velocidad|ベロシティ
length|Duração|Duración|長さ
# sheets and lists
no jobs yet.|Nenhuma tarefa ainda.|Aún no hay tareas.|タスクはまだありません。
nothing here yet.|Nada aqui ainda.|Nada aquí todavía.|まだ何もありません。
open this project|Abrir este projeto|Abrir este proyecto|このプロジェクトを開く
rename this project|Renomear este projeto|Renombrar este proyecto|このプロジェクトの名前を変更
import songs|Importar músicas|Importar canciones|曲を読み込む
import a folder|Importar uma pasta|Importar una carpeta|フォルダを読み込む
import audio|Importar áudio|Importar audio|オーディオを読み込む
import zip|Importar ZIP|Importar ZIP|ZIPを読み込む
export zip|Exportar ZIP|Exportar ZIP|ZIPを書き出し
choose a bank|Escolher um banco|Elegir un banco|バンクを選ぶ
from a sample bank|De um banco de samples|De un banco de samples|サンプルバンクから
search the phone|Buscar no celular|Buscar en el teléfono|端末内を検索
presets|Presets|Presets|プリセット
tracker|Tracker|Tracker|トラッカー
timeline|Linha do tempo|Línea de tiempo|タイムライン
to module|Para o módulo|Al módulo|モジュールへ
track|Faixa|Pista|トラック
place|Lugar|Lugar|場所
spectrum|Espectro|Espectro|スペクトラム
spectrogram|Espectrograma|Espectrograma|スペクトログラム
# 1.5.3: the modules' settings, their values and the studios' keys
1 bar|1 compasso|1 compás|1小節
1 beat|1 tempo|1 tiempo|1拍
2 bars|2 compassos|2 compases|2小節
4 bars|4 compassos|4 compases|4小節
8 bars|8 compassos|8 compases|8小節
16 bars|16 compassos|16 compases|16小節
2 beats|2 tempos|2 tiempos|2拍
1/2 bar|1/2 compasso|1/2 compás|1/2小節
1/2 beat|1/2 tempo|1/2 tiempo|1/2拍
1/3 beat|1/3 tempo|1/3 tiempo|1/3拍
1/4 beat|1/4 tempo|1/4 tiempo|1/4拍
1/4 triplet|1/4 tercina|1/4 tresillo|1/4 3連
1/8 triplet|1/8 tercina|1/8 tresillo|1/8 3連
1/8 dotted|1/8 pontuada|1/8 con puntillo|付点1/8
1/16 triplet|1/16 tercina|1/16 tresillo|1/16 3連
1/16 triplets|1/16 tercinas|1/16 tresillos|1/16 3連
16 (clean)|16 (limpo)|16 (limpio)|16(クリーン)
a at b's loudness|A no volume de B|A al volumen de B|AをBの音量に
a grey · b colour|A cinza · B cor|A gris · B color|Aグレー · Bカラー
a modular patch|Um patch modular|Un patch modular|モジュラーパッチ
a preset|um preset|un preset|プリセット
a to b|A para B|A a B|AからB
a: before|A: antes|A: antes|A: 前
b: after|B: depois|B: después|B: 後
b to a|B para A|B a A|BからA
a wav…|Um WAV…|Un WAV…|WAV…
adsr|ADSR|ADSR|ADSR
adv|Av.|Av.|進む
after|depois|después|後
after (through the curve)|Depois (pela curva)|Después (por la curva)|後(カーブ通過後)
after it|depois dele|después|その後
after itself|logo depois|justo después|直後
album|Álbum|Álbum|アルバム
algorithmic|Algorítmico|Algorítmico|アルゴリズミック
all off|tudo desligado|todo inactivo|すべてオフ
alt|Alt.|Alt.|ALT
ambience|Ambiência|Ambiente|アンビエンス
amp delay|Atraso amp.|Retardo amp.|アンプディレイ
amp hold|Retenção amp.|Retención amp.|アンプホールド
analyse|Analisar|Analizar|解析
analyser|Analisador|Analizador|アナライザー
analyser behind the curve|Analisador atrás da curva|Analizador tras la curva|カーブの背後にアナライザー
analysis|Análise|Análisis|解析
another wave under this layer|Outra onda sob esta camada|Otra onda bajo esta capa|このレイヤーの下に別の波形
another wave, same envelopes|outra onda, mesmos envelopes|otra onda, mismas envolventes|別の波形、同じエンベロープ
any note can be drawn|qualquer nota pode ser desenhada|se puede dibujar cualquier nota|どのノートも描ける
arch|Arco|Arco|アーチ
arp|Arp|Arp|アルペジオ
arp gate|Gate do arp|Gate del arp|アルペジオゲート
arp latch|Trava do arp|Retención del arp|アルペジオラッチ
arp octaves|Oitavas do arp|Octavas del arp|アルペジオオクターブ
arp rate|Taxa do arp|Velocidad del arp|アルペジオレート
arp swing|Swing do arp|Swing del arp|アルペジオスイング
arpeggiator rate|Taxa do arpejador|Velocidad del arpegiador|アルペジエーターのレート
artist|Artista|Artista|アーティスト
as is|como está|tal cual|そのまま
as it lasts|enquanto dura|mientras dura|続く間
as played|como tocado|como se tocó|演奏どおり
as preset|como preset|como preset|プリセットとして
as recorded|como gravado|como se grabó|録音どおり
asym|Assim.|Asim.|非対称
at end|No fim|Al final|終端
at most|no máximo|como máximo|最大
at playhead|na agulha|en el cursor|再生位置
at start|No início|Al inicio|先頭
at the cursor|no cursor|en el cursor|カーソル位置
attack|Ataque|Ataque|アタック
attacks|Ataques|Ataques|アタック
attenuverter|Atenuversor|Atenuversor|アッテネーバーター
audio for channel|Áudio do canal|Audio del canal|チャンネルのオーディオ
audio only|Só áudio|Solo audio|オーディオのみ
auto|Auto|Auto|自動
auto m|Auto M|Auto M|自動M
automate (channel|Automatizar (canal|Automatizar (canal|オートメーション(チャンネル
automate channel|Automatizar canal|Automatizar canal|チャンネルをオートメーション
avg|Méd.|Prom.|平均
axis|Eixo|Eje|軸
b share|Parte de B|Parte de B|Bの割合
back|Voltar|Atrás|戻る
backward|Para trás|Hacia atrás|逆方向
balance|Balanço|Balance|バランス
band|Banda|Banda|バンド
band-pass|Passa-banda|Pasa banda|バンドパス
bank|Banco|Banco|バンク
bar|Compasso|Compás|小節
bars|Compassos|Compases|小節
basic voice|Voz básica|Voz básica|ベーシックボイス
bass|Baixo|Bajo|ベース
beat|Tempo|Tiempo|拍
beats|Tempos|Tiempos|拍
before|antes|antes|前
before (the track at the playhead)|Antes (a faixa na agulha)|Antes (la pista en el cursor)|前(再生位置のトラック)
before/after: preview an operation|antes/depois: prévia de uma operação|antes/después: vista previa de una operación|前/後:操作をプレビュー
bell|Sino|Campana|ベル
below|Abaixo|Debajo|下
between markers|entre marcadores|entre marcadores|マーカー間
between the markers|Entre os marcadores|Entre los marcadores|マーカーの間
bipolar|Bipolar|Bipolar|バイポーラ
bits|Bits|Bits|ビット
blackman-harris|Blackman-Harris|Blackman-Harris|Blackman-Harris
blend|Mistura|Mezcla|ブレンド
blue|Azul|Azul|ブルー
blues|blues|blues|ブルース
boost|Reforço|Realce|ブースト
bp|BP|BP|BP
bpm|BPM|BPM|BPM
bright|Brilhante|Brillante|ブライト
bright space|Espaço brilhante|Espacio brillante|明るい空間
brightness|Brilho|Brillo|明るさ
bring|Trazer|Traer|持ち込む
brown|Marrom|Marrón|ブラウン
bus|Bus|Bus|バス
byp|Desv.|Bypass|バイパス
cables|Cabos|Cables|ケーブル
cathedral|Catedral|Catedral|大聖堂
ceiling|Teto|Techo|シーリング
centre|Centro|Centro|センター
cents|Cents|Cents|セント
ch|can.|can.|ch
chamber|Câmara|Cámara|チェンバー
chance|Chance|Probabilidad|確率
chance a|Chance A|Probab. A|確率A
chance b|Chance B|Probab. B|確率B
changed|Alterado|Cambiado|変更済み
chaos|Caos|Caos|カオス
chaotic|caótico|caótico|カオス
charon presets|Presets do Charon|Presets de Charon|Charonのプリセット
choke|Corte mútuo|Corte mutuo|チョーク
choose|Escolher|Elegir|選択
choose a sample folder…|Escolher uma pasta de samples…|Elegir una carpeta de samples…|サンプルフォルダを選ぶ…
chord|Acorde|Acorde|コード
chorus|Chorus|Chorus|コーラス
chrom|Crom.|Crom.|半音階
chromatic|cromática|cromática|クロマチック
classic|Clássico|Clásico|クラシック
clear cuts|Limpar cortes|Borrar cortes|カットをクリア
clear env|Limpar env.|Borrar env.|エンベロープをクリア
clear its steps|Limpar seus passos|Borrar sus pasos|ステップをクリア
clear marks|Limpar marcas|Borrar marcas|マークをクリア
click|Clique|Clic|クリック
clip level|Nível de clip|Nivel de clip|クリップレベル
clock|Clock|Reloj|クロック
clock div|Divisor de clock|Divisor de reloj|クロック分周
cloud|nuvem|nube|クラウド
color|Cor|Color|カラー
colour|Cor|Color|カラー
colour from|Cor a partir de|Color según|カラーの元
comment|Comentário|Comentario|コメント
compressor|Compressor|Compresor|コンプレッサー
constant|Constante|Constante|一定
convolution|Convolução|Convolución|コンボリューション
convolver|Convolver|Convolucionador|コンボルバー
corr|Corr.|Corr.|相関
count|Contagem|Cantidad|数
course|Curso|Recorrido|コース
crop|Recortar|Recortar|クロップ
crush|esmagar|triturar|クラッシュ
crusher|Crusher|Crusher|クラッシャー
curve|Curva|Curva|カーブ
custom|personalizada|personalizada|カスタム
cut spread|Espalhar corte|Dispersión de corte|カット分散
cut when loud|cortar quando alto|cortar si es fuerte|大きい時にカット
cutoff|Corte|Corte|カットオフ
cuts|cortes|cortes|カット
cv|CV|CV|CV
cv amount|Quantidade de CV|Cantidad de CV|CV量
damp|Amortecimento|Amortiguación|ダンプ
dark space|Espaço escuro|Espacio oscuro|暗い空間
db/oct|dB/oit|dB/oct|dB/oct
de-esser|De-esser|De-esser|ディエッサー
decay|Decaimento|Caída|ディケイ
default|padrão|predeterminado|デフォルト
del|Excl.|Elim.|削除
del mark|Excl. marca|Elim. marca|マーク削除
del point|Excl. ponto|Elim. punto|ポイント削除
del pt|Excl. pt|Elim. pt|点を削除
delay|Delay|Delay|ディレイ
delay time|Tempo do delay|Tiempo de delay|ディレイタイム
delete which preset|Excluir qual preset|Eliminar qué preset|削除するプリセット
deleted|Excluído|Eliminado|削除済み
density|Densidade|Densidad|密度
depth|Profundidade|Profundidad|デプス
depth decay|Decaimento da prof.|Caída de prof.|デプスのディケイ
depth hold|Retenção da prof.|Retención de prof.|デプスのホールド
detect|Detectar|Detectar|検出
detune|Desafinação|Desafinación|デチューン
deviation|Desvio|Desviación|偏差
diffuse|Difusão|Difusión|拡散
dist|Dist.|Dist.|ディストーション
dither (16 and 24 bits)|Dither (16 e 24 bits)|Dither (16 y 24 bits)|ディザ(16/24ビット)
divide|Dividir|Dividir|分割
division|Divisão|División|分割数
dorian|dórico|dórico|ドリアン
dotted|pontuada|con puntillo|付点
down|baixo|abajo|下
drawn|Desenhado|Dibujado|描画
drive|Drive|Drive|ドライブ
drone|Drone|Drone|ドローン
drop|Queda|Caída|ドロップ
duck|Abaixar|Atenuar|ダック
dup|Dupl.|Dupl.|複製
duplicated:|duplicado:|duplicado:|複製しました:
dynamic eq|EQ dinâmico|EQ dinámico|ダイナミックEQ
dynamics|Dinâmica|Dinámica|ダイナミクス
each|Cada|Cada|各
early|Iniciais|Tempranas|初期反射
echo|Eco|Eco|エコー
edge in|Borda entrada|Borde entrada|エッジ入力
edge out|Borda saída|Borde salida|エッジ出力
edges|Bordas|Bordes|エッジ
edited|editado|editado|編集済み
else|senão|si no|それ以外
empty|vazio|vacío|空
end|Fim|Fin|終了
end to playhead|fim na agulha|fin al cursor|終了を再生位置へ
engines' speed only (about 1 min)|Só a velocidade dos motores (cerca de 1 min)|Solo velocidad de los motores (aprox. 1 min)|エンジン速度のみ(約1分)
ensemble|conjunto|conjunto|アンサンブル
env|Env.|Env.|エンベ
env amount|Quantidade do env.|Cantidad de env.|エンベロープ量
env cycles|Ciclos do env.|Ciclos de env.|エンベロープ周期
env depth|Prof. do env.|Prof. de env.|エンベロープデプス
env phase|Fase do env.|Fase de env.|エンベロープ位相
env shape|Forma do env.|Forma de env.|エンベロープ形状
env to|Env. para|Env. a|エンベロープ送り先
envelope|Envelope|Envolvente|エンベロープ
envelopes|envelopes|envolventes|エンベロープ
eq|EQ|EQ|EQ
equal|Igual|Igual|均等
equal power|potência igual|potencia igual|等パワー
euclid|Euclidiano|Euclidiano|ユークリッド
events from|Eventos a partir de|Eventos según|イベントの元
every|A cada|Cada|毎
every 2nd step|A cada 2 passos|Cada 2 pasos|2ステップごと
every 4th step (on the beat)|A cada 4 passos (no tempo)|Cada 4 pasos (en el tiempo)|4ステップごと(拍頭)
every 8th step|A cada 8 passos|Cada 8 pasos|8ステップごと
every step|Todo passo|Cada paso|毎ステップ
exciter|Excitador|Excitador|エキサイター
exponential|exponencial|exponencial|指数
export into|Exportar para|Exportar a|書き出し先
export… (choose the folder)|Exportar… (escolher a pasta)|Exportar… (elegir la carpeta)|書き出し…(フォルダを選択)
export… (choose where)|Exportar… (escolher onde)|Exportar… (elegir dónde)|書き出し…(場所を選択)
extreme|Extremo|Extremo|エクストリーム
factor|Fator|Factor|係数
fade|Fade|Fundido|フェード
fall|Queda|Caída|フォール
family|Família|Familia|ファミリー
fast|rápido|rápido|速い
fb drive|Drive do FB|Drive de FB|FBドライブ
fb high|FB agudos|FB agudos|FB高域
fb low|FB graves|FB graves|FB低域
feedback|Feedback|Feedback|フィードバック
feedback r|Feedback D|Feedback D|フィードバックR
feel|Sensação|Sensación|フィール
fft|FFT|FFT|FFT
fill pad|Preencher pad|Rellenar pad|パッドを埋める
filter delay|Atraso do filtro|Retardo del filtro|フィルターディレイ
filter hold|Retenção do filtro|Retención del filtro|フィルターホールド
filters|Filtros|Filtros|フィルター
fit the clip to|Ajustar o clipe a|Ajustar el clip a|クリップを合わせる
flat|Plano|Plano|フラット
flip|Inverter|Invertir|反転
flutter|Flutter|Flutter|フラッター
fm|FM|FM|FM
fm depth|Prof. de FM|Prof. de FM|FMデプス
fold|Dobra|Pliegue|フォールド
follow|Seguir|Seguir|追従
follower|Seguidor|Seguidor|フォロワー
forget|Esquecer|Olvidar|忘れる
fractal|fractal|fractal|フラクタル
frame|Quadro|Fotograma|フレーム
frames a second.|quadros por segundo.|fotogramas por segundo.|フレーム/秒。
frames missed|quadros perdidos|fotogramas perdidos|フレーム欠落
free|Livre|Libre|フリー
free (time in ms)|Livre (tempo em ms)|Libre (tiempo en ms)|フリー(時間ms)
freeze|Congelar|Congelar|フリーズ
freeze (playhead held still)|Congelar (agulha parada)|Congelar (cursor detenido)|フリーズ(再生位置を固定)
freeze at|Congelar em|Congelar en|フリーズ位置
freeze:|Congelar:|Congelar:|フリーズ:
freq|Freq.|Frec.|周波数
from|De|Desde|元
from a track|De uma faixa|De una pista|トラックから
from a track:|De uma faixa:|De una pista:|トラックから:
from bar|Do compasso|Desde compás|開始小節
frozen|Congelado|Congelado|フリーズ中
full|completo|completo|全体
full diagnostic — long (about 12 min: heat, slowing down, memory)|Diagnóstico completo — longo (cerca de 12 min: calor, lentidão, memória)|Diagnóstico completo — largo (aprox. 12 min: calor, ralentización, memoria)|完全診断 — 長時間(約12分:発熱、速度低下、メモリ)
full diagnostic — quick (about 4 min)|Diagnóstico completo — rápido (cerca de 4 min)|Diagnóstico completo — rápido (aprox. 4 min)|完全診断 — 短時間(約4分)
fx|FX|FX|FX
fx edit|Editar FX|Editar FX|FX編集
fx mix|Mix do FX|Mezcla FX|FXミックス
gain b|Ganho B|Ganancia B|ゲインB
gamma|Gama|Gamma|ガンマ
gap|Intervalo|Hueco|ギャップ
gate|Gate|Gate|ゲート
gate tool|Ferramenta de gate|Herramienta gate|ゲートツール
gauss|gauss|gauss|ガウス
glide|Glide|Glide|グライド
gliss|Gliss.|Gliss.|グリッサンド
glue:|Cola:|Pegado:|グルー:
grain|Grão|Grano|グレイン
grain pos|Pos. do grão|Pos. del grano|グレイン位置
grain size|Tamanho do grão|Tamaño del grano|グレインサイズ
grains|Grãos|Granos|グレイン
grainsize|Tam. grão|Tam. grano|グレインサイズ
granular|Granular|Granular|グラニュラー
granulation|Granulação|Granulación|グラニュレーション
green|Verde|Verde|グリーン
growth|Crescimento|Crecimiento|成長
haas|haas|haas|ハース
hall|Salão|Salón|ホール
hann|Hann|Hann|ハン
hard|forte|fuerte|ハード
hard clip|clip duro|clip duro|ハードクリップ
harmonic|harmônico|armónico|ハーモニック
harmonic minor|menor harmônica|menor armónica|和声的短音階
harmonics|Harmônicos|Armónicos|倍音
harmony|Harmonia|Armonía|ハーモニー
hidden|oculto|oculto|非表示
high|Agudos|Agudos|高域
high decay|Decaim. agudos|Caída agudos|高域ディケイ
high gain|Ganho agudos|Ganancia agudos|高域ゲイン
high shelf|Shelf agudo|Shelf agudos|ハイシェルフ
high thresh|Limiar agudos|Umbral agudos|高域スレッショルド
high-pass|Passa-alta|Pasa altos|ハイパス
history|Histórico|Historial|履歴
hits|Batidas|Golpes|ヒット
hold|Retenção|Retención|ホールド
how long|Duração|Duración|長さ
how the clip plays|Como o clipe toca|Cómo suena el clip|クリップの再生方法
hp|HP|HP|HP
hue|Matiz|Tono|色相
human|Humano|Humano|ヒューマン
hybrid|híbrido|híbrido|ハイブリッド
i (slow)|I (lento)|I (lento)|I(遅い)
i + ii (fast shimmer)|I + II (brilho rápido)|I + II (brillo rápido)|I + II(速いシマー)
ii (deeper)|II (mais fundo)|II (más profundo)|II(より深い)
impulse response|resposta ao impulso|respuesta al impulso|インパルス応答
in|Entrada|Entrada|入力
in curve|Curva de entrada|Curva de entrada|入力カーブ
in the bank|no banco|en el banco|バンク内
input|Entrada|Entrada|入力
insert|Insert|Insert|インサート
inserts (in order; the signal goes through each)|INSERTS (em ordem; o sinal passa por cada um)|INSERTS (en orden; la señal pasa por cada uno)|インサート(順番に信号が通過)
interference|interferência|interferencia|干渉
interval|Intervalo|Intervalo|インターバル
into notes|em notas|en notas|ノートに
inv|Inv.|Inv.|反転
invert|Inverter|Invertir|反転
inverter|Inversor|Inversor|インバーター
ir|IR|IR|IR
ir length|Duração do IR|Duración del IR|IRの長さ
ir reverse|IR invertido|IR invertido|IRリバース
ir start|Início do IR|Inicio del IR|IRの開始
is empty|está vazio|está vacío|は空です
is missing|está faltando|falta|が見つかりません
it lasts|Dura|Dura|長さ
item|item|elemento|項目
items|itens|elementos|項目
its own (soundfont or patch)|O próprio (SoundFont ou patch)|El propio (SoundFont o patch)|固有(SoundFontまたはパッチ)
its own on every key|o próprio em cada tecla|el propio en cada tecla|各キーに固有
jitter|Variação|Variación|ジッター
join|Unir|Unir|結合
joins|Uniões|Uniones|結合
kbit/s|kbit/s|kbit/s|kbit/s
keep in bank|Guardar no banco|Guardar en el banco|バンクに保存
keep on play|Manter ao tocar|Mantener al reproducir|再生時に保持
keep selection|manter seleção|mantener selección|選択を保持
key high|Tecla mais alta|Tecla más alta|最高キー
key low|Tecla mais baixa|Tecla más baja|最低キー
key track|Seguir teclas|Seguimiento de tecla|キートラック
key: self|Key: próprio|Key: propio|キー:自身
khz|kHz|kHz|kHz
kit level|Nível do kit|Nivel del kit|キットレベル
knee|Joelho|Rodilla|ニー
ladder|Ladder|Ladder|ラダー
latch|Trava|Retención|ラッチ
layer mix|Mix das camadas|Mezcla de capas|レイヤーミックス
layer pitch|Afinação da camada|Tono de la capa|レイヤーピッチ
learn|Aprender|Aprender|学習
left on both|esquerdo nos dois|izquierdo en ambos|両方に左
legato glide|Glide legato|Glide legato|レガートグライド
len|Dur.|Dur.|長さ
level a|Nível A|Nivel A|レベルA
level b|Nível B|Nivel B|レベルB
level from|Nível a partir de|Nivel según|レベルの元
levels|níveis|niveles|レベル
lfo|LFO|LFO|LFO
lfo delay|Atraso do LFO|Retardo del LFO|LFOディレイ
lfo depth|Prof. do LFO|Prof. del LFO|LFOデプス
lfo moves|O LFO move|El LFO mueve|LFOが動かす
lfo rate|Taxa do LFO|Velocidad del LFO|LFOレート
lfo shape|Forma do LFO|Forma del LFO|LFO形状
lfo sync|Sync do LFO|Sincr. del LFO|LFO同期
lfo wave|Onda do LFO|Onda del LFO|LFO波形
lift when loud|elevar quando alto|subir si es fuerte|大きい時に持ち上げ
lift when quiet|elevar quando baixo|subir si es suave|小さい時に持ち上げ
lightness|Luminosidade|Luminosidad|明度
limiter|Limitador|Limitador|リミッター
lin|Lin.|Lin.|リニア
lin depth|Prof. linear|Prof. lineal|リニアデプス
lin fm|FM linear|FM lineal|リニアFM
linear|linear|lineal|リニア
link|Vincular|Vincular|リンク
listen|Ouvir|Escuchar|試聴
lock|Travar|Bloquear|ロック
locrian|lócrio|locrio|ロクリアン
log|Log.|Log.|対数
logistic|Logística|Logística|ロジスティック
longer than|Maior que|Más largo que|より長い
longest|Mais longo|Más largo|最長
lookahead|Antecipação|Anticipación|ルックアヘッド
low|Graves|Graves|低域
low / mid|Graves / Médios|Graves / Medios|低域 / 中域
low decay|Decaim. graves|Caída graves|低域ディケイ
low gain|Ganho graves|Ganancia graves|低域ゲイン
low shelf|Shelf grave|Shelf graves|ローシェルフ
low thresh|Limiar graves|Umbral graves|低域スレッショルド
low-pass|Passa-baixa|Pasa bajos|ローパス
lp|LP|LP|LP
lufs|LUFS|LUFS|LUFS
lvl spread|Espalhar nível|Dispersión nivel|レベル分散
lydian|lídio|lidio|リディアン
m pan|Pan M|Pan M|MのPan
magic|Mágica|Magia|マジック
magnet|Ímã|Imán|マグネット
mains|Rede elétrica|Red eléctrica|電源ノイズ
major|maior|mayor|メジャー
major pentatonic|pentatônica maior|pentatónica mayor|メジャーペンタトニック
make one|criar uma|crear una|作成する
makeup|Compensação|Compensación|メイクアップ
mallet|Baqueta|Baqueta|マレット
map|Mapa|Mapa|マップ
mark|Marcar|Marcar|マーク
mark ▶|Marcar ▶|Marcar ▶|マーク ▶
◀ mark|◀ Marcar|◀ Marcar|◀ マーク
marks|Marcas|Marcas|マーク
master|Master|Master|マスター
master · tempo|Master · Tempo|Master · Tempo|マスター · テンポ
master · volume (the mix)|Master · Volume (a mixagem)|Master · Volumen (la mezcla)|マスター · ボリューム(ミックス)
mastering|Masterização|Masterización|マスタリング
match|Igualar|Igualar|マッチ
max length|Duração máx.|Duración máx.|最大長
measure|Medir|Medir|測定
melodic minor|menor melódica|menor melódica|旋律的短音階
metal|Metal|Metal|メタル
meters · master m|Medidores · master M|Medidores · máster M|メーター · マスターM
microfade|Microfade|Microfundido|マイクロフェード
mid / high|Médios / Agudos|Medios / Agudos|中域 / 高域
mid / side|Mid / Side|Mid / Side|ミッド / サイド
mid gain|Ganho médios|Ganancia medios|中域ゲイン
mid thresh|Limiar médios|Umbral medios|中域スレッショルド
midi|MIDI|MIDI|MIDI
min sil|Silêncio mín.|Silencio mín.|最小無音
minor|menor|menor|マイナー
minor pentatonic|pentatônica menor|pentatónica menor|マイナーペンタトニック
mix|Mix|Mezcla|ミックス
mixolydian|mixolídio|mixolidio|ミクソリディアン
mod|Mod.|Mod.|モジュ
mod depth|Prof. da mod.|Prof. de mod.|モジュレーションデプス
mod rate|Taxa da mod.|Velocidad de mod.|モジュレーションレート
mode|Modo|Modo|モード
mode default|Padrão do modo|Predeterminado del modo|モードの既定値
mode:|Modo:|Modo:|モード:
modes|Modos|Modos|モード
modulation|Modulação|Modulación|モジュレーション
mono|Mono|Mono|モノ
ms|ms|ms|ms
mst|Mst.|Mst.|マスター
multiband|Multibanda|Multibanda|マルチバンド
multiple|Múltiplo|Múltiple|乗算
nearest|mais próximo|más cercano|最も近い
new length|Nova duração|Nueva duración|新しい長さ
new project from a template|Novo projeto a partir de um modelo|Nuevo proyecto desde una plantilla|テンプレートから新規プロジェクト
next|próximo|siguiente|次へ
no cables yet|Nenhum cabo ainda|Aún no hay cables|ケーブルはまだありません
no clips yet|Nenhum clipe ainda|Aún no hay clips|クリップはまだありません
no image|sem imagem|sin imagen|画像なし
no inserts: add one below.|Nenhum insert: adicione um abaixo.|Sin inserts: añade uno abajo.|インサートなし:下で追加します。
no kadavra track has audio|Nenhuma faixa do Kadavra tem áudio|Ninguna pista de Kadavra tiene audio|Kadavraのトラックにオーディオがありません
no note selected: tap one in the tracker or the piano roll|Nenhuma nota selecionada: toque em uma no tracker ou no piano roll|Ninguna nota seleccionada: toca una en el tracker o el piano roll|ノート未選択:トラッカーかピアノロールでタップ
no points: the control's own value is used.|Sem pontos: usa-se o valor do próprio controle.|Sin puntos: se usa el valor del propio control.|ポイントなし:コントロール自体の値を使用します。
no problem found|nenhum problema encontrado|no se encontraron problemas|問題は見つかりません
no sample yet.|Nenhum sample ainda.|Aún no hay sample.|サンプルはまだありません。
no selection|sem seleção|sin selección|選択なし
no soundfont yet|nenhum SoundFont ainda|aún no hay SoundFont|SoundFontはまだありません
no spectrum yet|Nenhum espectro ainda|Aún no hay espectro|スペクトラムはまだありません
no track has audio|nenhuma faixa tem áudio|ninguna pista tiene audio|オーディオのあるトラックがありません
no video|Sem vídeo|Sin vídeo|ビデオなし
noise|Ruído|Ruido|ノイズ
noise profile|perfil de ruído|perfil de ruido|ノイズプロファイル
normal|Normal|Normal|ノーマル
normalise|Normalizar|Normalizar|ノーマライズ
notch|Notch|Notch|ノッチ
note|Nota|Nota|ノート
note bend|Bend da nota|Bend de nota|ノートベンド
note expr|Expr. da nota|Expr. de nota|ノート表情
notes drawn and played stay in the scale|notas desenhadas e tocadas ficam na escala|las notas dibujadas y tocadas quedan en la escala|描いたノートと弾いたノートはスケール内に収まる
nothing|nada|nada|なし
nothing between the markers|nada entre os marcadores|nada entre los marcadores|マーカー間に何もありません
nothing moves|nada se move|nada se mueve|何も動きません
nothing sounds in the mix|nada soa na mixagem|nada suena en la mezcla|ミックスで何も鳴っていません
nothing to export|nada para exportar|nada para exportar|書き出すものがありません
nothing to mix|nada para mixar|nada para mezclar|ミックスするものがありません
nothing to play|nada para tocar|nada para reproducir|再生するものがありません
nothing was recorded|nada foi gravado|no se grabó nada|何も録音されませんでした
now in kadavra|agora no Kadavra|ahora en Kadavra|Kadavraに移動しました
octaves|Oitavas|Octavas|オクターブ
of|de|de|/
of a bar|de compasso|de compás|小節の
off|Desligado|Inactivo|オフ
off (silent)|Desligado (mudo)|Inactivo (silencio)|オフ(無音)
off-beats (2nd of each pair)|Contratempos (2º de cada par)|Contratiempos (2º de cada par)|裏拍(各ペアの2つ目)
off: silence|Desligado: silêncio|Inactivo: silencio|オフ:無音
offset|Deslocamento|Desplazamiento|オフセット
ok|OK|OK|OK
old projects|projetos antigos|proyectos antiguos|古いプロジェクト
on|Ligado|Activo|オン
on (tracker, piano roll…)|ligado (tracker, piano roll…)|activo (tracker, piano roll…)|オン(トラッカー、ピアノロール…)
on track|na faixa|en la pista|トラック上
on: backwards|Ligado: de trás para frente|Activo: al revés|オン:逆再生
on: the cursor stays|Ligado: o cursor fica|Activo: el cursor se queda|オン:カーソルを保持
once, to its end|uma vez, até o fim|una vez, hasta el final|1回、最後まで
onsets|Ataques|Ataques|オンセット
open now|Abrir agora|Abrir ahora|今すぐ開く
operation|Operação|Operación|操作
order|Ordem|Orden|順序
orig|Orig.|Orig.|原音
original|Original|Original|オリジナル
out|Saída|Salida|出力
out curve|Curva de saída|Curva de salida|出力カーブ
output|Saída|Salida|出力
output and sends|SAÍDA E ENVIOS|SALIDA Y ENVÍOS|出力とセンド
output:|Saída:|Salida:|出力:
overlap|Sobreposição|Solapamiento|オーバーラップ
overwrite|sobrescrever|sobrescribir|上書き
ovl length|Duração sobrep.|Duración solap.|重なりの長さ
ovl limit|Limite sobrep.|Límite solap.|重なりの上限
pad|Pad|Pad|パッド
pan|Pan|Pan|パン
pan a|Pan A|Pan A|パンA
pan b|Pan B|Pan B|パンB
pan from|Pan a partir de|Pan según|パンの元
panic|Pânico|Pánico|パニック
panning|Panorâmica|Paneo|パンニング
patch|Patch|Patch|パッチ
peak|pico|pico|ピーク
pedal|Pedal|Pedal|ペダル
penta|Penta|Penta|ペンタ
per beat|Por tempo|Por tiempo|1拍あたり
perform|Tocar|Interpretar|演奏
phase|Fase|Fase|位相
phase dly|Atraso de fase|Retardo de fase|位相ディレイ
phrygian|frígio|frigio|フリジアン
pick a picture to turn into sound|Escolha uma imagem para virar som|Elige una imagen para convertir en sonido|音に変える画像を選ぶ
picture|imagem|imagen|画像
pieces|Pedaços|Trozos|ピース
ping|ping|ping|ピン
ping-rev|ping inv.|ping inv.|ピン逆
pink|Rosa|Rosa|ピンク
pitch hi|Afinação alta|Tono alto|ピッチ上限
pitch lo|Afinação baixa|Tono bajo|ピッチ下限
pitch rand|Afinação aleat.|Tono aleat.|ピッチランダム
plate|Placa|Placa|プレート
pluck|Pluck|Pulsado|プラック
plucked string|Corda dedilhada|Cuerda pulsada|撥弦
polarity|Polaridade|Polaridad|極性
poly ·|poli ·|poli ·|ポリ ·
position|Posição|Posición|位置
post|Pós|Post|ポスト
power|Potência|Potencia|パワー
pre|Pré|Pre|プリ
pre-delay|Pré-delay|Pre-delay|プリディレイ
pre-dly|Pré-dly|Pre-dly|プリディレイ
preset|Preset|Preset|プリセット
presets in this session|PRESETS NESTA SESSÃO|PRESETS EN ESTA SESIÓN|このセッションのプリセット
prev.|ant.|ant.|前
previous|anterior|anterior|前へ
print arp|Gravar arp|Imprimir arp|アルペジオを書き出す
print it into notes|Transformar em notas|Convertir en notas|ノートに書き出す
prob|Prob.|Prob.|確率
probability|Probabilidade|Probabilidad|確率
profile|perfil|perfil|プロファイル
project deleted|projeto excluído|proyecto eliminado|プロジェクトを削除しました
project exported|projeto exportado|proyecto exportado|プロジェクトを書き出しました
project imported:|projeto importado:|proyecto importado:|プロジェクトを読み込みました:
pulse|Pulso|Pulso|パルス
pulse width|Largura do pulso|Ancho de pulso|パルス幅
pulses|Pulsos|Pulsos|パルス
pump|Pump|Pump|ポンプ
pwm|PWM|PWM|PWM
quality|Qualidade|Calidad|品質
quant|Quant.|Cuant.|クオンタイズ
quantise|Quantizar|Cuantizar|クオンタイズ
quantize|Quantizar|Cuantizar|クオンタイズ
quantizer|Quantizador|Cuantizador|クオンタイザー
queued:|na fila:|en cola:|キュー:
r / side|D / Side|D / Side|R / サイド
r only|Só D|Solo D|Rのみ
l / mid|E / Mid|I / Mid|L / ミッド
l / mono|E / Mono|I / Mono|L / モノ
l only|Só E|Solo I|Lのみ
rack|Rack|Rack|ラック
ramp|Rampa|Rampa|ランプ
random|Aleatório|Aleatorio|ランダム
range|Faixa|Rango|範囲
ratchet|Ratchet|Ratchet|ラチェット
rate|Taxa|Velocidad|レート
rate mod|Mod. de taxa|Mod. de velocidad|レートモジュ
ratio|Razão|Relación|レシオ
raw noise|Ruído bruto|Ruido bruto|生ノイズ
reading…|lendo…|leyendo…|読み込み中…
rec|Gravar|Grabar|録音
recorded|gravado|grabado|録音済み
recorded the output:|saída gravada:|salida grabada:|出力を録音しました:
rect|Retang.|Rect.|矩形
rectify|retificar|rectificar|整流
red|Vermelho|Rojo|レッド
red−blue|Vermelho−azul|Rojo−azul|赤−青
reduce|Reduzir|Reducir|削減
region|Região|Región|リージョン
regions|regiões|regiones|リージョン
release|Liberação|Liberación|リリース
remove (songs keep their copy)|Remover (as músicas mantêm sua cópia)|Quitar (las canciones conservan su copia)|削除(曲は自身のコピーを保持)
remove bus|Remover bus|Quitar bus|バスを削除
render ch|Renderizar canal|Renderizar canal|チャンネルをレンダリング
replace|Substituir|Reemplazar|置き換え
res|Res.|Res.|レゾ
reset on play|Zerar ao tocar|Reiniciar al reproducir|再生時にリセット
reso|Resson.|Reson.|レゾ
reso damp|Amortec. resson.|Amortig. reson.|レゾダンプ
reso ratio|Razão resson.|Relación reson.|レゾ比
reso ring|Toque resson.|Resonancia anillo|レゾリング
reso tune|Afin. resson.|Afin. reson.|レゾチューン
resolution|Resolução|Resolución|解像度
"""

    private const val TABLE2 = """
resonance|Ressonância|Resonancia|レゾナンス
resonator|Ressonador|Resonador|レゾネーター
resonator ratio|Razão do ressonador|Relación del resonador|レゾネーター比
response|Resposta|Respuesta|応答
rest|Pausa|Silencio|休符
restore|Restaurar|Restaurar|修復
retrig|Redisparo|Redisparo|リトリガー
rev|Rev.|Rev.|リバース
reverb|Reverb|Reverb|リバーブ
right on both|direito nos dois|derecho en ambos|両方に右
ring|Ring|Ring|リング
ripple|Ripple|Ripple|リップル
rise|Subida|Subida|ライズ
rise-fall|Subida-queda|Subida-caída|上昇-下降
rms|RMS|RMS|RMS
rnd read|Leitura aleat.|Lectura aleat.|ランダム読み
roll pitch|Afinação do roll|Tono del roll|ロールピッチ
roll velocity|Velocidade do roll|Velocidad del roll|ロールベロシティ
room|Sala|Sala|ルーム
room (sets the decay, size and the rest it suggests)|Sala (define o decaimento, o tamanho e o resto que sugere)|Sala (fija la caída, el tamaño y lo demás que sugiere)|ルーム(ディケイ、サイズなどを設定)
rotate|Girar|Rotar|回転
route|Rota|Ruta|ルート
rows|Linhas|Filas|行
rows / beat|Linhas / tempo|Filas / tiempo|行 / 拍
rows per beat (the piano roll's grid)|Linhas por tempo (a grade do piano roll)|Filas por tiempo (la rejilla del piano roll)|1拍あたりの行(ピアノロールのグリッド)
rows/beat|Linhas/tempo|Filas/tiempo|行/拍
row…|Linha…|Fila…|行…
rt60|RT60|RT60|RT60
run|Executar|Ejecutar|実行
s-curve|Curva S|Curva S|Sカーブ
safo presets (the loop and length stay)|Presets do Safo (o loop e a duração ficam)|Presets de Safo (el bucle y la duración se mantienen)|Safoのプリセット(ループと長さは保持)
sample rate|Taxa de amostragem|Frecuencia de muestreo|サンプルレート
samples in the bank|SAMPLES NO BANCO|SAMPLES EN EL BANCO|バンク内のサンプル
saturation|Saturação|Saturación|サチュレーション
save here as…|Salvar aqui como…|Guardar aquí como…|ここに名前を付けて保存…
save preset|Salvar preset|Guardar preset|プリセットを保存
saw|Serra|Sierra|ノコギリ
scale lock|Trava de escala|Bloqueo de escala|スケールロック
scan|Varredura|Barrido|スキャン
scrub: off|Scrub: desligado|Scrub: inactivo|スクラブ:オフ
scrub: on|Scrub: ligado|Scrub: activo|スクラブ:オン
second source (another track)|Segunda fonte (outra faixa)|Segunda fuente (otra pista)|2つ目のソース(別トラック)
seed|Semente|Semilla|シード
seed's|da semente|de la semilla|シードの
select a region first|selecione uma região antes|selecciona una región primero|先にリージョンを選択
selection|seleção|selección|選択範囲
semitones|Semitons|Semitonos|半音
send to sapphire (a new audio channel)|Enviar para o Sapphire (um novo canal de áudio)|Enviar a Sapphire (un nuevo canal de audio)|Sapphireへ送る(新しいオーディオチャンネル)
send → b|Envio → B|Envío → B|センド → B
sends need a bus: + bus above.|Envios precisam de um bus: + Bus acima.|Los envíos necesitan un bus: + Bus arriba.|センドにはバスが必要:上の+ バス。
sens|Sens.|Sens.|感度
sensitivity|Sensibilidade|Sensibilidad|感度
sequence|Sequência|Secuencia|シーケンス
sequencing|Sequenciamento|Secuenciación|シーケンス
shape|Forma|Forma|形状
shape from this point|Forma a partir deste ponto|Forma desde este punto|このポイントからの形状
shape…|Forma…|Forma…|形状…
shift|Deslocar|Desplazar|シフト
shorten|Encurtar|Acortar|短縮
shortest|Mais curto|Más corto|最短
shown|visível|visible|表示
shuffle|Embaralhar|Mezclar|シャッフル
side|Side|Side|サイド
sil length|Duração silêncio|Duración silencio|無音の長さ
sil var|Var. silêncio|Var. silencio|無音の変化
silence|Silêncio|Silencio|無音
silences|silêncios|silencios|無音部分
silent|Mudo|Silencio|無音
sine|Senoide|Seno|サイン
size|Tamanho|Tamaño|サイズ
size var|Var. tamanho|Var. tamaño|サイズの変化
slew|Slew|Slew|スルー
slice|Fatia|Rebanada|スライス
slice a break: cut it|Fatiar um break: cortá-lo|Rebanar un break: cortarlo|ブレイクをスライス:カット
slice a break…|Fatiar um break…|Rebanar un break…|ブレイクをスライス…
slices a|Fatias A|Rebanadas A|スライスA
slices b|Fatias B|Rebanadas B|スライスB
slices from|fatias de|rebanadas de|スライス元
slope|Inclinação|Pendiente|スロープ
smear|Espalhar|Difuminar|スメア
smooth|Suave|Suave|スムーズ
soft|suave|suave|ソフト
soft clip|clip suave|clip suave|ソフトクリップ
solo|Solo|Solo|ソロ
sound|Som|Sonido|サウンド
soundfonts|SoundFonts|SoundFonts|SoundFont
soundfonts in the bank|SOUNDFONTS NO BANCO|SOUNDFONTS EN EL BANCO|バンク内のSoundFont
soundfont…|SoundFont…|SoundFont…|SoundFont…
sounds|Sons|Sonidos|サウンド
sources|Fontes|Fuentes|ソース
space|Espaço|Espacio|空間
spec|Espec.|Espec.|スペクトル
spectral|Espectral|Espectral|スペクトラル
spectral: the instant's spectrum sustained, a smooth pad|Espectral: o espectro do instante sustentado, um pad suave|Espectral: el espectro del instante sostenido, un pad suave|スペクトラル:瞬間のスペクトルを持続、滑らかなパッド
grain: a short grain repeated, like a stopped tape|Grão: um grão curto repetido, como uma fita parada|Grano: un grano corto repetido, como una cinta detenida|グレイン:短いグレインを反復、止めたテープのように
speech|fala|voz|音声
speed|Velocidade|Velocidad|速度
speed amt|Qtd. velocidade|Cant. velocidad|速度量
spiral|espiral|espiral|スパイラル
split (only the band)|separado (só a banda)|separado (solo la banda)|分離(バンドのみ)
split ch|Separar canal|Separar canal|チャンネル分割
spray|Dispersão|Dispersión|スプレー
spread|Abertura|Apertura|スプレッド
spring|Mola|Muelle|スプリング
square|Quadrada|Cuadrada|矩形
src|Fonte|Fuente|ソース
standard|padrão|estándar|標準
start|Início|Inicio|開始
start to playhead|início na agulha|inicio al cursor|開始を再生位置へ
step|Passo|Paso|ステップ
step length|Duração do passo|Duración del paso|ステップ長
step seq|Seq. de passos|Sec. de pasos|ステップシーケンサー
steps|Passos|Pasos|ステップ
steps of|passos de|pasos de|ステップ /
steps ›|passos ›|pasos ›|ステップ ›
‹ steps|‹ passos|‹ pasos|‹ ステップ
stereo|Estéreo|Estéreo|ステレオ
stereo mode|Modo estéreo|Modo estéreo|ステレオモード
straight|reto|recto|ストレート
strike|Golpe|Golpe|ストライク
strike lvl|Nível do golpe|Nivel del golpe|ストライクレベル
string|Corda|Cuerda|弦
studio|Estúdio|Estudio|スタジオ
stutter|Stutter|Stutter|スタッター
sub|Sub|Sub|サブ
sum|Soma|Suma|合計
sum on both|soma nos dois|suma en ambos|両方に合計
sustain|Sustentação|Sostenido|サステイン
swap|Trocar|Intercambiar|入れ替え
swell|Swell|Crescendo|スウェル
swing|Swing|Swing|スイング
symmetry|simetria|simetría|対称
sync|Sync|Sincr.|同期
system|Sistema|Sistema|システム
tags (empty: none written)|Tags (vazio: nenhuma gravada)|Etiquetas (vacío: ninguna escrita)|タグ(空:書き込まない)
tail|Cauda|Cola|テール
take it off|Tirar|Quitar|外す
tape|fita|cinta|テープ
tape delay|Delay de fita|Delay de cinta|テープディレイ
tape: its own speed; pitch moves the speed|Fita: velocidade própria; a afinação move a velocidade|Cinta: velocidad propia; el tono mueve la velocidad|テープ:固有の速度、ピッチで速度が変わる
taps|Taps|Taps|タップ
target|Alvo|Objetivo|ターゲット
template saved:|modelo salvo:|plantilla guardada:|テンプレートを保存しました:
template:|modelo:|plantilla:|テンプレート:
tempo|Tempo|Tempo|テンポ
tempo block|Bloco de tempo|Bloque de tempo|テンポブロック
the break|O break|El break|ブレイク
the clip|o clipe|el clip|クリップ
the soundfont's own|o do próprio SoundFont|el del propio SoundFont|SoundFont固有
the song's own · drag ↕ or type|o da própria música · arraste ↕ ou digite|el de la canción · arrastra ↕ o escribe|曲固有 · ↕ドラッグか入力
the project's · drag ↕ or type|o do projeto · arraste ↕ ou digite|el del proyecto · arrastra ↕ o escribe|プロジェクト · ↕ドラッグか入力
this engine is not available yet.|Este motor ainda não está disponível.|Este motor aún no está disponible.|このエンジンはまだ利用できません。
thresh|Limiar|Umbral|スレッショルド
threshold|Limiar|Umbral|スレッショルド
tilt|Inclinação|Inclinación|チルト
timbre|Timbre|Timbre|音色
time|Tempo|Tiempo|タイム
times|Vezes|Veces|回数
to|Para|A|へ
to bar|Até o compasso|Hasta compás|終了小節
to bars|em compassos|en compases|小節に
to clipboard|para a área de transferência|al portapapeles|クリップボードへ
to kadavra|Para o Kadavra|A Kadavra|Kadavraへ
to playhead|na agulha|al cursor|再生位置へ
to the rows|nas linhas|en las filas|行へ
to ▏|Para ▏|A ▏|▏へ
tone|Tom|Tono|トーン
tpdf: what every export used before. right for almost everything.|TPDF: o que toda exportação usava antes. Certo para quase tudo.|TPDF: lo que usaba toda exportación antes. Correcto para casi todo.|TPDF:従来の書き出しと同じ。ほぼすべてに適切。
transient|Transiente|Transitorio|トランジェント
transitions|Transições|Transiciones|トランジション
transport|transporte|transporte|トランスポート
transpose|Transpor|Transponer|移調
tremolo|tremolo|trémolo|トレモロ
tri|Tri.|Tri.|三角
triangle|Triangular|Triangular|三角
trig|Disparo|Disparo|トリガー
trim|Aparar|Recortar|トリム
triplet|tercina|tresillo|3連符
true peak|true peak|true peak|トゥルーピーク
tune|Afinação|Afinación|チューン
two new tracks|duas faixas novas|dos pistas nuevas|新しい2トラック
under the playhead|sob a agulha|bajo el cursor|再生位置の下
unison|Uníssono|Unísono|ユニゾン
up|cima|arriba|上
up-down|sobe-desce|sube-baja|上下
utilities|Utilitários|Utilidades|ユーティリティ
variation|Variação|Variación|変化
vary|Variar|Variar|変化
vast|Vasto|Vasto|広大
vca|VCA|VCA|VCA
vco|VCO|VCO|VCO
vel|Vel.|Vel.|ベロシティ
vel high|Vel. alta|Vel. alta|ベロシティ上限
vel low|Vel. baixa|Vel. baja|ベロシティ下限
vibrato|vibrato|vibrato|ビブラート
video · track|Vídeo · faixa|Vídeo · pista|ビデオ · トラック
view|Visualização|Vista|表示
violet|Violeta|Violeta|バイオレット
vocoder|Vocoder|Vocoder|ボコーダー
voice mode|Modo de voz|Modo de voz|ボイスモード
voice phase|Fase da voz|Fase de voz|ボイス位相
vowel|Vogal|Vocal|母音
walk|Passeio|Paseo|ウォーク
wall|Parede|Pared|ウォール
warp (tempo)|warp (tempo)|warp (tempo)|ワープ(テンポ)
warp: follows the tempo|warp: segue o tempo|warp: sigue el tempo|ワープ:テンポに追従
wave|Onda|Onda|波形
waveform|Forma de onda|Forma de onda|波形
wavetable|Wavetable|Wavetable|ウェーブテーブル
wet|Wet|Wet|ウェット
where|Onde|Dónde|場所
white|Branco|Blanco|ホワイト
whole|Inteiro|Entero|全体
whole tone|tons inteiros|tonos enteros|全音音階
whole track|faixa inteira|pista entera|トラック全体
wide (the whole sound)|amplo (o som todo)|amplio (todo el sonido)|ワイド(音全体)
width|Largura|Anchura|幅
window|Janela|Ventana|ウィンドウ
with the audio inside (opens on any phone)|Com o áudio dentro (abre em qualquer celular)|Con el audio dentro (se abre en cualquier teléfono)|オーディオを含める(どの端末でも開ける)
without audio (smaller: the sounds are looked for where it is opened)|Sem áudio (menor: os sons são procurados onde for aberto)|Sin audio (más pequeño: los sonidos se buscan donde se abra)|オーディオなし(小さい:開く端末で音を探す)
works on|funciona em|funciona en|対象
works with at most|funciona com no máximo|funciona con como máximo|最大で対応
wow|Wow|Wow|ワウ
wrap|Contornar|Envolver|折り返し
write|Gravar|Escribir|書き込み
xfade|Crossfade|Fundido cruzado|クロスフェード
· fixed|· fixo|· fijo|· 固定
· kit|· kit|· kit|· キット
· more edits|· mais edições|· más ediciones|· さらに編集
· reversed|· invertido|· invertido|· 反転
· row|· linha|· fila|· 行
· scan|· varredura|· barrido|· スキャン
· ● automation armed|· ● automação armada|· ● automatización armada|· ● オートメーション待機
‹ back|‹ Voltar|‹ Atrás|‹ 戻る
→ a lit input|→ uma entrada acesa|→ una entrada encendida|→ 点灯した入力
→ markers|→ marcadores|→ marcadores|→ マーカー
→ markers + tempo|→ marcadores + tempo|→ marcadores + tempo|→ マーカー + テンポ
▶ a before|▶ A antes|▶ A antes|▶ A 前
▶ b after|▶ B depois|▶ B después|▶ B 後
▶ video · track|▶ vídeo · faixa|▶ vídeo · pista|▶ ビデオ · トラック
○ metro|○ Metrônomo|○ Metrónomo|○ メトロノーム
● metro|● Metrônomo|● Metrónomo|● メトロノーム
● rec|● Grav.|● Grab.|● 録音
+db|+dB|+dB|+dB
−db|−dB|−dB|−dB
# 1.5.3: messages, sheets and lists
marker|Marcador|Marcador|マーカー
point|Ponto|Punto|ポイント
queue|Fila|Cola|キュー
send|Envio|Envío|センド
allow the projects folder|Permitir a pasta de projetos|Permitir la carpeta de proyectos|プロジェクトフォルダを許可
an older channel without instruments|Um canal antigo sem instrumentos|Un canal antiguo sin instrumentos|インストゥルメントのない古いチャンネル
automation mode|Modo de automação|Modo de automatización|オートメーションモード
b/a map|Mapa B/A|Mapa B/A|B/Aマップ
bent down|Curva para baixo|Curva hacia abajo|下にカーブ
bent up|Curva para cima|Curva hacia arriba|上にカーブ
cannot open the picker:|não foi possível abrir o seletor:|no se pudo abrir el selector:|ピッカーを開けません:
cannot write the recording:|não foi possível gravar a gravação:|no se pudo escribir la grabación:|録音を書き込めません:
copy this report and send it; it is what lets the problem be fixed. nothing leaves the device by itself.|Copie este relatório e envie; é ele que permite corrigir o problema. Nada sai do aparelho sozinho.|Copia este informe y envíalo; es lo que permite corregir el problema. Nada sale del dispositivo por sí solo.|このレポートをコピーして送ってください。問題の修正に役立ちます。端末から自動で送信されることはありません。
could not apply the result:|não foi possível aplicar o resultado:|no se pudo aplicar el resultado:|結果を適用できません:
could not be read|não pôde ser lido|no se pudo leer|読み込めませんでした
could not open the project:|não foi possível abrir o projeto:|no se pudo abrir el proyecto:|プロジェクトを開けません:
direction|Direção|Dirección|方向
engines' speed (about 1 min)|Velocidade dos motores (cerca de 1 min)|Velocidad de los motores (aprox. 1 min)|エンジン速度(約1分)
every master parameter has its row|todo parâmetro do master tem sua linha|cada parámetro del máster tiene su fila|マスターの各パラメーターに行があります
everything that sounds|tudo o que soa|todo lo que suena|鳴っているものすべて
no modules|sem módulos|sin módulos|モジュールなし
export project:|exportar projeto:|exportar proyecto:|プロジェクトを書き出し:
fft size|Tamanho da FFT|Tamaño de FFT|FFTサイズ
files|Arquivos|Archivos|ファイル
full diagnostic — long (about 12 min)|Diagnóstico completo — longo (cerca de 12 min)|Diagnóstico completo — largo (aprox. 12 min)|完全診断 — 長時間(約12分)
has no audio between the markers|não tem áudio entre os marcadores|no tiene audio entre los marcadores|マーカー間にオーディオがありません
import project:|importar projeto:|importar proyecto:|プロジェクトを読み込み:
internal recording failed:|a gravação interna falhou:|la grabación interna falló:|内部録音に失敗しました:
kadavra is full: choose a track for the mix|O Kadavra está cheio: escolha uma faixa para a mixagem|Kadavra está lleno: elige una pista para la mezcla|Kadavraが満杯です:ミックス用のトラックを選んでください
key: t|Key: T|Key: T|キー: T
left|esquerda|izquierda|左
right|direita|derecha|右
left / right|Esquerda / Direita|Izquierda / Derecha|左 / 右
live safo needs audio on the selected track (or use the microphone input)|o Safo ao vivo precisa de áudio na faixa selecionada (ou use a entrada do microfone)|Safo en vivo necesita audio en la pista seleccionada (o usa la entrada del micrófono)|ライブSafoには選択トラックのオーディオが必要です(またはマイク入力を使用)
loudness target|Alvo de loudness|Objetivo de sonoridad|ラウドネス目標
merge: choose track b (another track with audio)|merge: escolha a faixa B (outra faixa com áudio)|merge: elige la pista B (otra pista con audio)|merge: トラックBを選択(オーディオのある別トラック)
merge: no other free track with audio|merge: nenhuma outra faixa livre com áudio|merge: no hay otra pista libre con audio|merge: オーディオのある空きトラックが他にありません
merge: no other track with audio to add|merge: nenhuma outra faixa com áudio para adicionar|merge: no hay otra pista con audio para añadir|merge: 追加できるオーディオのあるトラックがありません
merge: put audio on another track to use it as b|merge: coloque áudio em outra faixa para usá-la como B|merge: pon audio en otra pista para usarla como B|merge: 別トラックにオーディオを入れてBとして使ってください
merge: seven sources at most|merge: no máximo sete fontes|merge: siete fuentes como máximo|merge: ソースは最大7つ
merge: track a (the selected track) needs audio|merge: a faixa A (a selecionada) precisa de áudio|merge: la pista A (la seleccionada) necesita audio|merge: トラックA(選択中)にオーディオが必要です
microphone could not be initialized|não foi possível iniciar o microfone|no se pudo iniciar el micrófono|マイクを初期化できません
new project:|novo projeto:|nuevo proyecto:|新規プロジェクト:
no dither: exact for audio that already is 16- or 24-bit; quiet fades may grain.|Sem dither: exato para áudio que já é de 16 ou 24 bits; fades suaves podem granular.|Sin dither: exacto para audio que ya es de 16 o 24 bits; los fundidos suaves pueden granular.|ディザなし:既に16/24ビットの音声には正確。静かなフェードは粒状になることがあります。
no presets in this session: save preset keeps the patch under its name.|Nenhum preset nesta sessão: SALVAR PRESET guarda o patch com seu nome.|No hay presets en esta sesión: GUARDAR PRESET guarda el patch con su nombre.|このセッションにプリセットはありません:「プリセットを保存」でパッチを名前付きで保存します。
no sample folder yet: choose folders of the phone with your sounds (wav, mp3, flac, ogg, m4a…).|Nenhuma pasta de samples ainda: escolha pastas do celular com seus sons (WAV, MP3, FLAC, OGG, M4A…).|Aún no hay carpeta de samples: elige carpetas del teléfono con tus sonidos (WAV, MP3, FLAC, OGG, M4A…).|サンプルフォルダはまだありません:音の入った端末のフォルダを選んでください(WAV、MP3、FLAC、OGG、M4A…)。
no track has audio between the markers|nenhuma faixa tem áudio entre os marcadores|ninguna pista tiene audio entre los marcadores|マーカー間にオーディオのあるトラックがありません
no track has video: import a video file first|nenhuma faixa tem vídeo: importe um arquivo de vídeo antes|ninguna pista tiene vídeo: importa un archivo de vídeo primero|ビデオのあるトラックがありません:先にビデオを読み込んでください
none yet. import a .sf2: it stays here for every song.|Nenhum ainda. Importe um .sf2: ele fica aqui para todas as músicas.|Ninguno aún. Importa un .sf2: queda aquí para todas las canciones.|まだありません。.sf2を読み込むと全曲で使えます。
none yet. import an audio file or take one from a track: it stays here for every song.|Nenhum ainda. Importe um arquivo de áudio ou pegue um de uma faixa: ele fica aqui para todas as músicas.|Ninguno aún. Importa un archivo de audio o toma uno de una pista: queda aquí para todas las canciones.|まだありません。オーディオを読み込むかトラックから取ると全曲で使えます。
not loaded:|não carregado:|no cargado:|未読み込み:
note length|Duração da nota|Duración de la nota|ノートの長さ
nothing of this module can be automated|nada deste módulo pode ser automatizado|nada de este módulo se puede automatizar|このモジュールはオートメーションできません
peak hold|Retenção de pico|Retención de pico|ピークホールド
playback error:|erro de reprodução:|error de reproducción:|再生エラー:
press delete again to remove this project and its audio for good|toque em Excluir de novo para remover este projeto e seu áudio de vez|pulsa Eliminar otra vez para quitar este proyecto y su audio para siempre|もう一度「削除」を押すとプロジェクトとオーディオを完全に削除します
recording failed:|a gravação falhou:|la grabación falló:|録音に失敗しました:
select a note (tracker or piano roll) to draw its curves|selecione uma nota (tracker ou piano roll) para desenhar suas curvas|selecciona una nota (tracker o piano roll) para dibujar sus curvas|カーブを描くにはノートを選択(トラッカーまたはピアノロール)
session rate|Taxa da sessão|Frecuencia de la sesión|セッションレート
shaped: about 16 db less noise below 5 khz, more above 12 khz. for 16-bit masters.|Modelado: cerca de 16 dB menos ruído abaixo de 5 kHz, mais acima de 12 kHz. Para masters de 16 bits.|Moldeado: unos 16 dB menos de ruido por debajo de 5 kHz, más por encima de 12 kHz. Para másters de 16 bits.|シェイプ:5kHz以下のノイズを約16dB低減、12kHz以上は増加。16ビットマスター向け。
show|Mostrar|Mostrar|表示
sidechain|Sidechain|Sidechain|サイドチェーン
slicer: the selected track needs audio|slicer: a faixa selecionada precisa de áudio|slicer: la pista seleccionada necesita audio|slicer: 選択トラックにオーディオが必要です
sound out|SAÍDA DE SOM|SALIDA DE SONIDO|サウンド出力
source b|Fonte B|Fuente B|ソースB
spectrum averaging|Média do espectro|Promedio del espectro|スペクトラム平均
split: the playhead is not over a region of the selected track|dividir: a agulha não está sobre uma região da faixa selecionada|dividir: el cursor no está sobre una región de la pista seleccionada|分割:再生位置が選択トラックのリージョン上にありません
stop playback-related tasks (recording, live, monitor, processing) to change the session rate|pare as tarefas de reprodução (gravação, ao vivo, monitor, processamento) para mudar a taxa da sessão|detén las tareas de reproducción (grabación, en vivo, monitor, procesado) para cambiar la frecuencia de la sesión|セッションレートを変えるには再生関連の作業(録音、ライブ、モニター、処理)を止めてください
stop the microphone recording first|pare a gravação do microfone antes|detén primero la grabación del micrófono|先にマイク録音を止めてください
stop the recording first|pare a gravação antes|detén primero la grabación|先に録音を止めてください
tap a region on the timeline first|toque em uma região na linha do tempo antes|toca primero una región en la línea de tiempo|先にタイムラインのリージョンをタップ
tap here to place the pattern being edited|toque aqui para colocar o padrão em edição|toca aquí para colocar el patrón en edición|ここをタップして編集中のパターンを配置
tempo curve on|curva de tempo ligada|curva de tempo activada|テンポカーブ オン
that result is gone|esse resultado não existe mais|ese resultado ya no existe|その結果はもうありません
the app's bank: in every song|O banco do app: em todas as músicas|El banco de la app: en todas las canciones|アプリのバンク:全曲で使用
the microphone permission was not granted: recording and live input need it|a permissão do microfone não foi concedida: a gravação e a entrada ao vivo precisam dela|no se concedió el permiso del micrófono: la grabación y la entrada en vivo lo necesitan|マイクの許可がありません:録音とライブ入力に必要です
the open project cannot be deleted: open another one first|o projeto aberto não pode ser excluído: abra outro antes|el proyecto abierto no se puede eliminar: abre otro primero|開いているプロジェクトは削除できません:先に別のものを開いてください
the project could not be deleted completely|não foi possível excluir o projeto por completo|no se pudo eliminar el proyecto por completo|プロジェクトを完全には削除できませんでした
the selected track has no audio|a faixa selecionada não tem áudio|la pista seleccionada no tiene audio|選択トラックにオーディオがありません
the session could not be saved:|não foi possível salvar a sessão:|no se pudo guardar la sesión:|セッションを保存できません:
the session is full: put the mix on (its audio is replaced)|A sessão está cheia: coloque a mixagem em (o áudio dela é substituído)|La sesión está llena: pon la mezcla en (su audio se reemplaza)|セッションが満杯です:ミックスの配置先(オーディオは置き換わります)
this engine needs audio on the selected track|este motor precisa de áudio na faixa selecionada|este motor necesita audio en la pista seleccionada|このエンジンには選択トラックのオーディオが必要です
track longer than about 3 min (stereo): live safo reads it from storage and may stutter|faixa com mais de cerca de 3 min (estéreo): o Safo ao vivo a lê do armazenamento e pode engasgar|pista de más de unos 3 min (estéreo): Safo en vivo la lee del almacenamiento y puede entrecortarse|約3分を超えるトラック(ステレオ):ライブSafoはストレージから読み込むため途切れることがあります
velazquez: pick an image first|velazquez: escolha uma imagem antes|velazquez: elige una imagen primero|velazquez: 先に画像を選んでください
wagner: import an impulse response (a wav) for convolution|wagner: importe uma resposta ao impulso (um WAV) para a convolução|wagner: importa una respuesta al impulso (un WAV) para la convolución|wagner: コンボリューション用のインパルス応答(WAV)を読み込んでください
wagner: mix 0, nothing to do|wagner: mix 0, nada a fazer|wagner: mezcla 0, nada que hacer|wagner: ミックス0、処理なし
heisenberg: mix 0 and shape off, nothing to do|heisenberg: mix 0 e forma desligada, nada a fazer|heisenberg: mezcla 0 y forma apagada, nada que hacer|heisenberg: ミックス0・シェイプオフ、処理なし
charon: nothing to change (every band flat or off)|charon: nada a mudar (todas as bandas planas ou desligadas)|charon: nada que cambiar (todas las bandas planas o apagadas)|charon: 変更なし(全バンドがフラットかオフ)
wait for the running job|aguarde a tarefa em andamento|espera a la tarea en curso|実行中のタスクを待ってください
wait for the running task (or stop the recording) first|aguarde a tarefa em andamento (ou pare a gravação) antes|espera a la tarea en curso (o detén la grabación) primero|先に実行中のタスクを待つ(または録音を止める)
wait for the running task first|aguarde a tarefa em andamento antes|espera primero a la tarea en curso|先に実行中のタスクを待ってください
wait for the running task to finish|aguarde a tarefa em andamento terminar|espera a que termine la tarea en curso|実行中のタスクの終了を待ってください
warp: stretched to the clip — follows the tempo, pitch apart|Warp: esticado ao clipe — segue o tempo, afinação à parte|Warp: estirado al clip — sigue el tempo, tono aparte|ワープ:クリップに合わせて伸縮 — テンポに追従、ピッチは別
apply, export or discard the waiting result first: the benchmark uses the processing slot|aplique, exporte ou descarte o resultado pendente antes: o benchmark usa o espaço de processamento|aplica, exporta o descarta primero el resultado pendiente: el benchmark usa el espacio de procesado|先に保留中の結果を適用・書き出し・破棄してください:ベンチマークは処理枠を使います
apply, export or discard the waiting result first: the diagnostic uses the processing slot|aplique, exporte ou descarte o resultado pendente antes: o diagnóstico usa o espaço de processamento|aplica, exporta o descarta primero el resultado pendiente: el diagnóstico usa el espacio de procesado|先に保留中の結果を適用・書き出し・破棄してください:診断は処理枠を使います
−14 lufs · streaming|−14 LUFS · streaming|−14 LUFS · streaming|−14 LUFS · ストリーミング
−16 lufs · podcasts|−16 LUFS · podcasts|−16 LUFS · pódcasts|−16 LUFS · ポッドキャスト
−23 lufs · broadcast|−23 LUFS · transmissão|−23 LUFS · emisión|−23 LUFS · 放送
−9 lufs · loud masters|−9 LUFS · masters altos|−9 LUFS · másters fuertes|−9 LUFS · 大音量マスター
# 1.5.3: TWILIGHT's operations
attacks → markers|Ataques → marcadores|Ataques → marcadores|アタック → マーカー
crossfade at the cut|Crossfade no corte|Fundido cruzado en el corte|カット位置でクロスフェード
de-click|Remover cliques|Quitar clics|デクリック
de-clip|Remover clipping|Quitar clipping|デクリップ
de-hum|Remover zumbido|Quitar zumbido|ハム除去
de-pop and impulsive noise|Remover estalos e ruído impulsivo|Quitar pops y ruido impulsivo|ポップ・インパルスノイズ除去
envelope point|Ponto do envelope|Punto de envolvente|エンベロープポイント
expander|Expansor|Expansor|エキスパンダー
fades|Fades|Fundidos|フェード
fit to duration|Ajustar à duração|Ajustar a la duración|長さに合わせる
join into one file|Unir em um arquivo|Unir en un archivo|1つのファイルに結合
mono → stereo|Mono → estéreo|Mono → estéreo|モノ → ステレオ
noise gate|Noise gate|Puerta de ruido|ノイズゲート
noise reduction|Redução de ruído|Reducción de ruido|ノイズリダクション
pitch (duration kept)|Afinação (duração mantida)|Tono (duración intacta)|ピッチ(長さ保持)
remove dc offset|Remover offset DC|Quitar offset DC|DCオフセット除去
repeat|Repetir|Repetir|リピート
rumble filter|Filtro de ronco|Filtro de retumbe|ランブルフィルター
speed and pitch (tape)|Velocidade e afinação (fita)|Velocidad y tono (cinta)|速度とピッチ(テープ)
stereo → mono file|Estéreo → arquivo mono|Estéreo → archivo mono|ステレオ → モノファイル
tempo (pitch kept)|Tempo (afinação mantida)|Tempo (tono intacto)|テンポ(ピッチ保持)
voice clean-up|Limpeza de voz|Limpieza de voz|音声クリーンアップ
expression|Expressão|Expresión|表情
stretch|Esticamento|Estiramiento|ストレッチ
"""
    private val TABLES: List<String> get() = listOf(TABLE1, TABLE2)

}
