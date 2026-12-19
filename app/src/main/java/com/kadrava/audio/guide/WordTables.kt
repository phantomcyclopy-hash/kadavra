package com.kadrava.audio.guide

/**
 * 1.5.4: the words and the manual in every language, as text — made by tools/words/build.py from the text files beside it
 * (edit those and run it; not this file). "en": "id|English"; a language: "id|translation"; "manual-<code>":
 * "crc|translation" of the manual's blocks.
 */
internal object WordTables {
    val CODES = listOf("pt", "es", "ja", "zh", "hi", "fr", "ar", "ru", "bn", "ko", "ur")

    /** The table [name] ("en", a language's code, or "manual-" and a code) as text; empty when there is none. */
    fun text(name: String): String = when (name) {
        "en" -> EN_1
        "pt" -> PT_1
        "manual-pt" -> MANUAL_PT_1 + "\n" + MANUAL_PT_2 + "\n" + MANUAL_PT_3
        "es" -> ES_1
        "manual-es" -> MANUAL_ES_1 + "\n" + MANUAL_ES_2 + "\n" + MANUAL_ES_3
        "ja" -> JA_1
        "manual-ja" -> MANUAL_JA_1 + "\n" + MANUAL_JA_2 + "\n" + MANUAL_JA_3
        "zh" -> ZH_1
        "manual-zh" -> MANUAL_ZH_1 + "\n" + MANUAL_ZH_2
        "hi" -> HI_1 + "\n" + HI_2
        "manual-hi" -> MANUAL_HI_1 + "\n" + MANUAL_HI_2 + "\n" + MANUAL_HI_3 + "\n" + MANUAL_HI_4 + "\n" + MANUAL_HI_5
        "fr" -> FR_1
        "manual-fr" -> MANUAL_FR_1 + "\n" + MANUAL_FR_2 + "\n" + MANUAL_FR_3
        "ar" -> AR_1
        "manual-ar" -> MANUAL_AR_1 + "\n" + MANUAL_AR_2 + "\n" + MANUAL_AR_3
        "ru" -> RU_1
        "manual-ru" -> MANUAL_RU_1 + "\n" + MANUAL_RU_2 + "\n" + MANUAL_RU_3 + "\n" + MANUAL_RU_4
        "bn" -> BN_1 + "\n" + BN_2
        "manual-bn" -> MANUAL_BN_1 + "\n" + MANUAL_BN_2 + "\n" + MANUAL_BN_3 + "\n" + MANUAL_BN_4 + "\n" + MANUAL_BN_5
        "ko" -> KO_1
        "manual-ko" -> MANUAL_KO_1 + "\n" + MANUAL_KO_2 + "\n" + MANUAL_KO_3
        "ur" -> UR_1
        "manual-ur" -> MANUAL_UR_1 + "\n" + MANUAL_UR_2 + "\n" + MANUAL_UR_3
        else -> ""
    }

    private const val EN_1 = """
1|projects
2|new
3|jobs
4|import
5|eject
6|remove
7|export
8|export all
9|export now
10|export options
11|export check
12|export every song
13|export to kadavra
14|cancel export
15|general
16|manual
17|what to do
18|open
19|close
20|done
21|cancel
22|save
23|save as
24|save here
25|save as template
26|load
27|delete
28|copy
29|copied
30|paste
31|paste here
32|paste after it
33|paste at the cursor
34|paste at the needle
35|cut
36|duplicate
37|clone
38|rename
39|reset
40|clear
41|undo
42|redo
43|more
44|less
45|show more
46|show less
47|keep
48|keep it
49|discard
50|dismiss
51|change
52|edit
53|move
54|move up
55|move down
56|move to
57|merge
58|split
59|select
60|select nothing
61|stop selecting
62|make
63|add
64|add:
65|none
66|all
67|both
68|everything
69|yes
70|no
71|fit
72|snap
73|search
74|title
75|type
76|file
77|folder
78|new folder
79|open the folder
80|make the folder here
81|date
82|image
83|pick an image
84|screen
85|tools
86|landscape
87|islands
88|status bar
89|light effects
90|boot sound
91|steady output
92|diagnostics
93|diagnostics of this phone
94|measure this phone
95|language
96|scrub
97|sound in and out
98|notes
99|tap twice
100|… marked notes too
101|buzz
102|vibrato gone
103|head
104|up/down
105|left/right
106|sample folders
107|sample banks
108|sample bank
109|in the app
110|play
111|pause
112|stop
113|forward
114|loop
115|result
116|mixer
117|meters
118|routing
119|gain
120|volume
121|mute
122|unmute
123|mute all
124|every channel
125|reset (nothing muted, nothing soloed)
126|master volume
127|master pan
128|keys
129|vel soft
130|vel medium
131|vel hard
132|live
133|stop live
134|process
135|preview
136|ready
137|metre and tempo
138|metre
139|project tempo
140|tempo curve
141|project
142|the project's
143|the project's metre
144|scale
145|root
146|time signature
147|grid
148|block
149|blocks
150|channel
151|channels
152|new channel
153|empty channel
154|audio channel
155|instrument (with a block at the playhead)
156|audio (record or bring audio)
157|automation (a row for the master)
158|automate the master
159|another automation
160|automation
161|automate
162|automation row (tempo, effects)
163|block here
164|no block yet
165|song
166|new song
167|pattern
168|clone channel
169|delete channel
170|channel to the left
171|channel to the right
172|add a module
173|add to the master
174|instrument
175|effects
176|effect
177|audio
178|layer
179|new layer
180|remove this layer
181|drum machine
182|oscillator
183|arpeggiator
184|modules
185|module
186|this module
187|copy module
188|copy effects
189|copy instrument
190|copy everything
191|paste effects
192|clear effects
193|on: tap to bypass
194|bypassed: tap to turn on
195|source
196|filter
197|level
198|voices
199|voice
200|lfo to
201|lfo amount
202|amount
203|octave
204|semitone
205|fine
206|sample
207|samples
208|slices
209|normalize
210|reverse
211|find note
212|pitch
213|fade in
214|fade out
215|loop fade
216|while the key is held
217|follows the keys
218|piano roll
219|slide
220|no slide
221|connect slide
222|curves
223|edit notes
224|delete the selected notes
225|copy the selected notes
226|quantize to the grid
227|octave up
228|octave down
229|up an octave
230|down an octave
231|up a semitone
232|down a semitone
233|velocity
234|length
235|no jobs yet.
236|nothing here yet.
237|open this project
238|rename this project
239|import songs
240|import a folder
241|import audio
242|import zip
243|export zip
244|choose a bank
245|from a sample bank
246|search the phone
247|presets
248|tracker
249|timeline
250|to module
251|track
252|place
253|spectrum
254|spectrogram
255|1 bar
256|1 beat
257|2 bars
258|4 bars
259|8 bars
260|16 bars
261|2 beats
262|1/2 bar
263|1/2 beat
264|1/3 beat
265|1/4 beat
266|1/4 triplet
267|1/8 triplet
268|1/8 dotted
269|1/16 triplet
270|1/16 triplets
271|16 (clean)
272|a at b's loudness
273|a grey · b colour
274|a modular patch
275|a preset
276|a to b
277|a: before
278|b: after
279|b to a
280|a wav…
281|adsr
282|adv
283|after
284|after (through the curve)
285|after it
286|after itself
287|album
288|algorithmic
289|all off
290|alt
291|ambience
292|amp delay
293|amp hold
294|analyse
295|analyser
296|analyser behind the curve
297|analysis
298|another wave under this layer
299|another wave, same envelopes
300|any note can be drawn
301|arch
302|arp
303|arp gate
304|arp latch
305|arp octaves
306|arp rate
307|arp swing
308|arpeggiator rate
309|artist
310|as is
311|as it lasts
312|as played
313|as preset
314|as recorded
315|asym
316|at end
317|at most
318|at playhead
319|at start
320|at the cursor
321|attack
322|attacks
323|attenuverter
324|audio for channel
325|audio only
326|auto
327|auto m
328|automate (channel
329|automate channel
330|avg
331|axis
332|b share
333|back
334|backward
335|balance
336|band
337|band-pass
338|bank
339|bar
340|bars
341|basic voice
342|bass
343|beat
344|beats
345|before
346|before (the track at the playhead)
347|before/after: preview an operation
348|bell
349|below
350|between markers
351|between the markers
352|bipolar
353|bits
354|blackman-harris
355|blend
356|blue
357|blues
358|boost
359|bp
360|bpm
361|bright
362|bright space
363|brightness
364|bring
365|brown
366|bus
367|byp
368|cables
369|cathedral
370|ceiling
371|centre
372|cents
373|ch
374|chamber
375|chance
376|chance a
377|chance b
378|changed
379|chaos
380|chaotic
381|charon presets
382|choke
383|choose
384|choose a sample folder…
385|chord
386|chorus
387|chrom
388|chromatic
389|classic
390|clear cuts
391|clear env
392|clear its steps
393|clear marks
394|click
395|clip level
396|clock
397|clock div
398|cloud
399|color
400|colour
401|colour from
402|comment
403|compressor
404|constant
405|convolution
406|convolver
407|corr
408|count
409|course
410|crop
411|crush
412|crusher
413|curve
414|custom
415|cut spread
416|cut when loud
417|cutoff
418|cuts
419|cv
420|cv amount
421|damp
422|dark space
423|db/oct
424|de-esser
425|decay
426|default
427|del
428|del mark
429|del point
430|del pt
431|delay
432|delay time
433|delete which preset
434|deleted
435|density
436|depth
437|depth decay
438|depth hold
439|detect
440|detune
441|deviation
442|diffuse
443|dist
444|dither (16 and 24 bits)
445|divide
446|division
447|dorian
448|dotted
449|down
450|drawn
451|drive
452|drone
453|drop
454|duck
455|dup
456|duplicated:
457|dynamic eq
458|dynamics
459|each
460|early
461|echo
462|edge in
463|edge out
464|edges
465|edited
466|else
467|empty
468|end
469|end to playhead
470|engines' speed only (about 1 min)
471|ensemble
472|env
473|env amount
474|env cycles
475|env depth
476|env phase
477|env shape
478|env to
479|envelope
480|envelopes
481|eq
482|equal
483|equal power
484|euclid
485|events from
486|every
487|every 2nd step
488|every 4th step (on the beat)
489|every 8th step
490|every step
491|exciter
492|exponential
493|export into
494|export… (choose the folder)
495|export… (choose where)
496|extreme
497|factor
498|fade
499|fall
500|family
501|fast
502|fb drive
503|fb high
504|fb low
505|feedback
506|feedback r
507|feel
508|fft
509|fill pad
510|filter delay
511|filter hold
512|filters
513|fit the clip to
514|flat
515|flip
516|flutter
517|fm
518|fm depth
519|fold
520|follow
521|follower
522|forget
523|fractal
524|frame
525|frames a second.
526|frames missed
527|free
528|free (time in ms)
529|freeze
530|freeze (playhead held still)
531|freeze at
532|freeze:
533|freq
534|from
535|from a track
536|from a track:
537|from bar
538|frozen
539|full
540|full diagnostic — long (about 12 min: heat, slowing down, memory)
541|full diagnostic — quick (about 4 min)
542|fx
543|fx edit
544|fx mix
545|gain b
546|gamma
547|gap
548|gate
549|gate tool
550|gauss
551|glide
552|gliss
553|glue:
554|grain
555|grain pos
556|grain size
557|grains
558|grainsize
559|granular
560|granulation
561|green
562|growth
563|haas
564|hall
565|hann
566|hard
567|hard clip
568|harmonic
569|harmonic minor
570|harmonics
571|harmony
572|hidden
573|high
574|high decay
575|high gain
576|high shelf
577|high thresh
578|high-pass
579|history
580|hits
581|hold
582|how long
583|how the clip plays
584|hp
585|hue
586|human
587|hybrid
588|i (slow)
589|i + ii (fast shimmer)
590|ii (deeper)
591|impulse response
592|in
593|in curve
594|in the bank
595|input
596|insert
597|inserts (in order; the signal goes through each)
598|interference
599|interval
600|into notes
601|inv
602|invert
603|inverter
604|ir
605|ir length
606|ir reverse
607|ir start
608|is empty
609|is missing
610|it lasts
611|item
612|items
613|its own (soundfont or patch)
614|its own on every key
615|jitter
616|join
617|joins
618|kbit/s
619|keep in bank
620|keep on play
621|keep selection
622|key high
623|key low
624|key track
625|key: self
626|khz
627|kit level
628|knee
629|ladder
630|latch
631|layer mix
632|layer pitch
633|learn
634|left on both
635|legato glide
636|len
637|level a
638|level b
639|level from
640|levels
641|lfo
642|lfo delay
643|lfo depth
644|lfo moves
645|lfo rate
646|lfo shape
647|lfo sync
648|lfo wave
649|lift when loud
650|lift when quiet
651|lightness
652|limiter
653|lin
654|lin depth
655|lin fm
656|linear
657|link
658|listen
659|lock
660|locrian
661|log
662|logistic
663|longer than
664|longest
665|lookahead
666|low
667|low / mid
668|low decay
669|low gain
670|low shelf
671|low thresh
672|low-pass
673|lp
674|lufs
675|lvl spread
676|lydian
677|m pan
678|magic
679|magnet
680|mains
681|major
682|major pentatonic
683|make one
684|makeup
685|mallet
686|map
687|mark
688|mark ▶
689|◀ mark
690|marks
691|master
692|master · tempo
693|master · volume (the mix)
694|mastering
695|match
696|max length
697|measure
698|melodic minor
699|metal
700|meters · master m
701|microfade
702|mid / high
703|mid / side
704|mid gain
705|mid thresh
706|midi
707|min sil
708|minor
709|minor pentatonic
710|mix
711|mixolydian
712|mod
713|mod depth
714|mod rate
715|mode
716|mode default
717|mode:
718|modes
719|modulation
720|mono
721|ms
722|mst
723|multiband
724|multiple
725|nearest
726|new length
727|new project from a template
728|next
729|no cables yet
730|no clips yet
731|no image
732|no inserts: add one below.
733|no kadavra track has audio
734|no note selected: tap one in the tracker or the piano roll
735|no points: the control's own value is used.
736|no problem found
737|no sample yet.
738|no selection
739|no soundfont yet
740|no spectrum yet
741|no track has audio
742|no video
743|noise
744|noise profile
745|normal
746|normalise
747|notch
748|note
749|note bend
750|note expr
751|notes drawn and played stay in the scale
752|nothing
753|nothing between the markers
754|nothing moves
755|nothing sounds in the mix
756|nothing to export
757|nothing to mix
758|nothing to play
759|nothing was recorded
760|now in kadavra
761|octaves
762|of
763|of a bar
764|off
765|off (silent)
766|off-beats (2nd of each pair)
767|off: silence
768|offset
769|ok
770|old projects
771|on
772|on (tracker, piano roll…)
773|on track
774|on: backwards
775|on: the cursor stays
776|once, to its end
777|onsets
778|open now
779|operation
780|order
781|orig
782|original
783|out
784|out curve
785|output
786|output and sends
787|output:
788|overlap
789|overwrite
790|ovl length
791|ovl limit
792|pad
793|pan
794|pan a
795|pan b
796|pan from
797|panic
798|panning
799|patch
800|peak
801|pedal
802|penta
803|per beat
804|perform
805|phase
806|phase dly
807|phrygian
808|pick a picture to turn into sound
809|picture
810|pieces
811|ping
812|ping-rev
813|pink
814|pitch hi
815|pitch lo
816|pitch rand
817|plate
818|pluck
819|plucked string
820|polarity
821|poly ·
822|position
823|post
824|power
825|pre
826|pre-delay
827|pre-dly
828|preset
829|presets in this session
830|prev.
831|previous
832|print arp
833|print it into notes
834|prob
835|probability
836|profile
837|project deleted
838|project exported
839|project imported:
840|pulse
841|pulse width
842|pulses
843|pump
844|pwm
845|quality
846|quant
847|quantise
848|quantize
849|quantizer
850|queued:
851|r / side
852|r only
853|l / mid
854|l / mono
855|l only
856|rack
857|ramp
858|random
859|range
860|ratchet
861|rate
862|rate mod
863|ratio
864|raw noise
865|reading…
866|rec
867|recorded
868|recorded the output:
869|rect
870|rectify
871|red
872|red−blue
873|reduce
874|region
875|regions
876|release
877|remove (songs keep their copy)
878|remove bus
879|render ch
880|replace
881|res
882|reset on play
883|reso
884|reso damp
885|reso ratio
886|reso ring
887|reso tune
888|resolution
889|resonance
890|resonator
891|resonator ratio
892|response
893|rest
894|restore
895|retrig
896|rev
897|reverb
898|right on both
899|ring
900|ripple
901|rise
902|rise-fall
903|rms
904|rnd read
905|roll pitch
906|roll velocity
907|room
908|room (sets the decay, size and the rest it suggests)
909|rotate
910|route
911|rows
912|rows / beat
913|rows per beat (the piano roll's grid)
914|rows/beat
915|row…
916|rt60
917|run
918|s-curve
919|safo presets (the loop and length stay)
920|sample rate
921|samples in the bank
922|saturation
923|save here as…
924|save preset
925|saw
926|scale lock
927|scan
928|scrub: off
929|scrub: on
930|second source (another track)
931|seed
932|seed's
933|select a region first
934|selection
935|semitones
936|send to sapphire (a new audio channel)
937|send → b
938|sends need a bus: + bus above.
939|sens
940|sensitivity
941|sequence
942|sequencing
943|shape
944|shape from this point
945|shape…
946|shift
947|shorten
948|shortest
949|shown
950|shuffle
951|side
952|sil length
953|sil var
954|silence
955|silences
956|silent
957|sine
958|size
959|size var
960|slew
961|slice
962|slice a break: cut it
963|slice a break…
964|slices a
965|slices b
966|slices from
967|slope
968|smear
969|smooth
970|soft
971|soft clip
972|solo
973|sound
974|soundfonts
975|soundfonts in the bank
976|soundfont…
977|sounds
978|sources
979|space
980|spec
981|spectral
982|spectral: the instant's spectrum sustained, a smooth pad
983|grain: a short grain repeated, like a stopped tape
984|speech
985|speed
986|speed amt
987|spiral
988|split (only the band)
989|split ch
990|spray
991|spread
992|spring
993|square
994|src
995|standard
996|start
997|start to playhead
998|step
999|step length
1000|step seq
1001|steps
1002|steps of
1003|steps ›
1004|‹ steps
1005|stereo
1006|stereo mode
1007|straight
1008|strike
1009|strike lvl
1010|string
1011|studio
1012|stutter
1013|sub
1014|sum
1015|sum on both
1016|sustain
1017|swap
1018|swell
1019|swing
1020|symmetry
1021|sync
1022|system
1023|tags (empty: none written)
1024|tail
1025|take it off
1026|tape
1027|tape delay
1028|tape: its own speed; pitch moves the speed
1029|taps
1030|target
1031|template saved:
1032|template:
1033|tempo
1034|tempo block
1035|the break
1036|the clip
1037|the soundfont's own
1038|the song's own · drag ↕ or type
1039|the project's · drag ↕ or type
1040|this engine is not available yet.
1041|thresh
1042|threshold
1043|tilt
1044|timbre
1045|time
1046|times
1047|to
1048|to bar
1049|to bars
1050|to clipboard
1051|to kadavra
1052|to playhead
1053|to the rows
1054|to ▏
1055|tone
1056|tpdf: what every export used before. right for almost everything.
1057|transient
1058|transitions
1059|transport
1060|transpose
1061|tremolo
1062|tri
1063|triangle
1064|trig
1065|trim
1066|triplet
1067|true peak
1068|tune
1069|two new tracks
1070|under the playhead
1071|unison
1072|up
1073|up-down
1074|utilities
1075|variation
1076|vary
1077|vast
1078|vca
1079|vco
1080|vel
1081|vel high
1082|vel low
1083|vibrato
1084|video · track
1085|view
1086|violet
1087|vocoder
1088|voice mode
1089|voice phase
1090|vowel
1091|walk
1092|wall
1093|warp (tempo)
1094|warp: follows the tempo
1095|wave
1096|waveform
1097|wavetable
1098|wet
1099|where
1100|white
1101|whole
1102|whole tone
1103|whole track
1104|wide (the whole sound)
1105|width
1106|window
1107|with the audio inside (opens on any phone)
1108|without audio (smaller: the sounds are looked for where it is opened)
1109|works on
1110|works with at most
1111|wow
1112|wrap
1113|write
1114|xfade
1115|· fixed
1116|· kit
1117|· more edits
1118|· reversed
1119|· row
1120|· scan
1121|· ● automation armed
1122|‹ back
1123|→ a lit input
1124|→ markers
1125|→ markers + tempo
1126|▶ a before
1127|▶ b after
1128|▶ video · track
1129|○ metro
1130|● metro
1131|● rec
1132|+db
1133|−db
1134|marker
1135|point
1136|queue
1137|send
1138|allow the projects folder
1139|an older channel without instruments
1140|automation mode
1141|b/a map
1142|bent down
1143|bent up
1144|cannot open the picker:
1145|cannot write the recording:
1146|copy this report and send it; it is what lets the problem be fixed. nothing leaves the device by itself.
1147|could not apply the result:
1148|could not be read
1149|could not open the project:
1150|direction
1151|engines' speed (about 1 min)
1152|every master parameter has its row
1153|everything that sounds
1154|no modules
1155|export project:
1156|fft size
1157|files
1158|full diagnostic — long (about 12 min)
1159|has no audio between the markers
1160|import project:
1161|internal recording failed:
1162|kadavra is full: choose a track for the mix
1163|key: t
1164|left
1165|right
1166|left / right
1167|live safo needs audio on the selected track (or use the microphone input)
1168|loudness target
1169|merge: choose track b (another track with audio)
1170|merge: no other free track with audio
1171|merge: no other track with audio to add
1172|merge: put audio on another track to use it as b
1173|merge: seven sources at most
1174|merge: track a (the selected track) needs audio
1175|microphone could not be initialized
1176|new project:
1177|no dither: exact for audio that already is 16- or 24-bit; quiet fades may grain.
1178|no presets in this session: save preset keeps the patch under its name.
1179|no sample folder yet: choose folders of the phone with your sounds (wav, mp3, flac, ogg, m4a…).
1180|no track has audio between the markers
1181|no track has video: import a video file first
1182|none yet. import a .sf2: it stays here for every song.
1183|none yet. import an audio file or take one from a track: it stays here for every song.
1184|not loaded:
1185|note length
1186|nothing of this module can be automated
1187|peak hold
1188|playback error:
1189|press delete again to remove this project and its audio for good
1190|recording failed:
1191|select a note (tracker or piano roll) to draw its curves
1192|session rate
1193|shaped: about 16 db less noise below 5 khz, more above 12 khz. for 16-bit masters.
1194|show
1195|sidechain
1196|slicer: the selected track needs audio
1197|sound out
1198|source b
1199|spectrum averaging
1200|split: the playhead is not over a region of the selected track
1201|stop playback-related tasks (recording, live, monitor, processing) to change the session rate
1202|stop the microphone recording first
1203|stop the recording first
1204|tap a region on the timeline first
1205|tap here to place the pattern being edited
1206|tempo curve on
1207|that result is gone
1208|the app's bank: in every song
1209|the microphone permission was not granted: recording and live input need it
1210|the open project cannot be deleted: open another one first
1211|the project could not be deleted completely
1212|the selected track has no audio
1213|the session could not be saved:
1214|the session is full: put the mix on (its audio is replaced)
1215|this engine needs audio on the selected track
1216|track longer than about 3 min (stereo): live safo reads it from storage and may stutter
1217|velazquez: pick an image first
1218|wagner: import an impulse response (a wav) for convolution
1219|wagner: mix 0, nothing to do
1220|heisenberg: mix 0 and shape off, nothing to do
1221|charon: nothing to change (every band flat or off)
1222|wait for the running job
1223|wait for the running task (or stop the recording) first
1224|wait for the running task first
1225|wait for the running task to finish
1226|warp: stretched to the clip — follows the tempo, pitch apart
1227|apply, export or discard the waiting result first: the benchmark uses the processing slot
1228|apply, export or discard the waiting result first: the diagnostic uses the processing slot
1229|−14 lufs · streaming
1230|−16 lufs · podcasts
1231|−23 lufs · broadcast
1232|−9 lufs · loud masters
1233|attacks → markers
1234|crossfade at the cut
1235|de-click
1236|de-clip
1237|de-hum
1238|de-pop and impulsive noise
1239|envelope point
1240|expander
1241|fades
1242|fit to duration
1243|join into one file
1244|mono → stereo
1245|noise gate
1246|noise reduction
1247|pitch (duration kept)
1248|remove dc offset
1249|repeat
1250|rumble filter
1251|speed and pitch (tape)
1252|stereo → mono file
1253|tempo (pitch kept)
1254|voice clean-up
1255|expression
1256|stretch
"""

    private const val PT_1 = """
1|Projetos
2|Novo
3|Tarefas
4|Importar
5|Ejetar
6|Remover
7|Exportar
8|Exportar tudo
9|Exportar agora
10|Opções de exportação
11|Checagem da exportação
12|Exportar todas as músicas
13|Exportar para o Kadavra
14|Cancelar exportação
15|Geral
16|Manual
17|O que fazer
18|Abrir
19|Fechar
20|Pronto
21|Cancelar
22|Salvar
23|Salvar como
24|Salvar aqui
25|Salvar como modelo
26|Carregar
27|Excluir
28|Copiar
29|Copiado
30|Colar
31|Colar aqui
32|Colar depois
33|Colar no cursor
34|Colar na agulha
35|Cortar
36|Duplicar
37|Clonar
38|Renomear
39|Redefinir
40|Limpar
41|Desfazer
42|Refazer
43|Mais
44|Menos
45|Mostrar mais
46|Mostrar menos
47|Manter
48|Manter
49|Descartar
50|Dispensar
51|Trocar
52|Editar
53|Mover
54|Subir
55|Descer
56|Mover para
57|Juntar
58|Dividir
59|Selecionar
60|Nada selecionado
61|Parar seleção
62|Criar
63|Adicionar
64|Adicionar:
65|Nenhum
66|Tudo
67|Ambos
68|Tudo
69|Sim
70|Não
71|Ajustar
72|Encaixar
73|Buscar
74|Título
75|Tipo
76|Arquivo
77|Pasta
78|Nova pasta
79|Abrir a pasta
80|Criar a pasta aqui
81|Data
82|Imagem
83|Escolher imagem
84|Tela
85|Ferramentas
86|Paisagem
87|Ilhas
88|Barra de status
89|Efeitos de luz
90|Som de abertura
91|Saída estável
92|Diagnóstico
93|Diagnóstico deste celular
94|Medir este celular
95|Idioma
96|Scrub
97|Som: entrada e saída
98|Notas
99|Dois toques
100|… notas marcadas também
101|Vibrar
102|sem vibrato
103|Cabeçalho
104|Cima/Baixo
105|Esq./Dir.
106|Pastas de samples
107|Bancos de samples
108|Banco de samples
109|No app
110|Tocar
111|Pausar
112|Parar
113|Avançar
114|Loop
115|Resultado
116|Mixer
117|Medidores
118|Roteamento
119|Ganho
120|Volume
121|Mudo
122|Ativar som
123|Silenciar tudo
124|Todos os canais
125|Redefinir (nada mudo, nada em solo)
126|Volume master
127|Pan master
128|Teclas
129|Vel suave
130|Vel média
131|Vel forte
132|Ao vivo
133|Parar ao vivo
134|Processar
135|Prévia
136|pronto
137|Compasso e andamento
138|Compasso
139|Tempo do projeto
140|Curva de tempo
141|Projeto
142|O do projeto
143|O compasso do projeto
144|Escala
145|Tônica
146|Fórmula de compasso
147|Grade
148|Bloco
149|Blocos
150|Canal
151|Canais
152|Novo canal
153|Canal vazio
154|Canal de áudio
155|Instrumento (com um bloco na agulha)
156|Áudio (gravar ou trazer áudio)
157|Automação (uma linha para o master)
158|Automatizar o master
159|Outra automação
160|Automação
161|Automatizar
162|Linha de automação (tempo, efeitos)
163|Bloco aqui
164|Nenhum bloco ainda
165|Música
166|Nova música
167|Padrão
168|Clonar canal
169|Excluir canal
170|Canal à esquerda
171|Canal à direita
172|Adicionar um módulo
173|Adicionar ao master
174|Instrumento
175|Efeitos
176|Efeito
177|Áudio
178|Camada
179|Nova camada
180|Remover esta camada
181|Bateria eletrônica
182|Oscilador
183|Arpejador
184|Módulos
185|Módulo
186|Este módulo
187|Copiar módulo
188|Copiar efeitos
189|Copiar instrumento
190|Copiar tudo
191|Colar efeitos
192|Limpar efeitos
193|Ligado: toque para bypass
194|Em bypass: toque para ligar
195|Fonte
196|Filtro
197|Nível
198|Vozes
199|Voz
200|LFO para
201|Quantidade do LFO
202|Quantidade
203|Oitava
204|Semitom
205|Fino
206|Sample
207|Samples
208|Fatias
209|Normalizar
210|Inverter
211|Detectar nota
212|Afinação
213|Fade in
214|Fade out
215|Fade do loop
216|enquanto a tecla é segurada
217|segue as teclas
218|Piano roll
219|Slide
220|Sem slide
221|Conectar slide
222|Curvas
223|Editar notas
224|Excluir as notas selecionadas
225|Copiar as notas selecionadas
226|Quantizar na grade
227|Oitava acima
228|Oitava abaixo
229|Uma oitava acima
230|Uma oitava abaixo
231|Um semitom acima
232|Um semitom abaixo
233|Velocidade
234|Duração
235|Nenhuma tarefa ainda.
236|Nada aqui ainda.
237|Abrir este projeto
238|Renomear este projeto
239|Importar músicas
240|Importar uma pasta
241|Importar áudio
242|Importar ZIP
243|Exportar ZIP
244|Escolher um banco
245|De um banco de samples
246|Buscar no celular
247|Presets
248|Tracker
249|Linha do tempo
250|Para o módulo
251|Faixa
252|Lugar
253|Espectro
254|Espectrograma
255|1 compasso
256|1 tempo
257|2 compassos
258|4 compassos
259|8 compassos
260|16 compassos
261|2 tempos
262|1/2 compasso
263|1/2 tempo
264|1/3 tempo
265|1/4 tempo
266|1/4 tercina
267|1/8 tercina
268|1/8 pontuada
269|1/16 tercina
270|1/16 tercinas
271|16 (limpo)
272|A no volume de B
273|A cinza · B cor
274|Um patch modular
275|um preset
276|A para B
277|A: antes
278|B: depois
279|B para A
280|Um WAV…
281|ADSR
282|Avançar
283|depois
284|Depois (pela curva)
285|depois dele
286|logo depois
287|Álbum
288|Algorítmico
289|tudo desligado
290|Alt.
291|Ambiência
292|Atraso amp.
293|Hold amp.
294|Analisar
295|Analisador
296|Analisador atrás da curva
297|Análise
298|Outra onda sob esta camada
299|outra onda, mesmos envelopes
300|qualquer nota pode ser desenhada
301|Arco
302|Arp
303|Gate do arp
304|Trava do arp
305|Oitavas do arp
306|Taxa do arp
307|Swing do arp
308|Taxa do arpejador
309|Artista
310|como está
311|enquanto dura
312|como tocado
313|como preset
314|como gravado
315|Assimétr.
316|No fim
317|no máximo
318|na agulha
319|No início
320|no cursor
321|Ataque
322|Ataques
323|Atenuversor
324|Áudio do canal
325|Só áudio
326|Auto
327|Auto M
328|Automatizar (canal
329|Automatizar canal
330|Méd.
331|Eixo
332|Parte de B
333|Voltar
334|Para trás
335|Balanço
336|Banda
337|Passa-banda
338|Banco
339|Compasso
340|Compassos
341|Voz básica
342|Baixo
343|Tempo
344|Tempos
345|antes
346|Antes (a faixa na agulha)
347|antes/depois: prévia de uma operação
348|Sino
349|Abaixo
350|entre marcadores
351|Entre os marcadores
352|Bipolar
353|Bits
354|Blackman-Harris
355|Mistura
356|Azul
357|blues
358|Realce
359|BP
360|BPM
361|Brilhante
362|Espaço brilhante
363|Brilho
364|Trazer
365|Marrom
366|Bus
367|Bypass
368|Cabos
369|Catedral
370|Teto
371|Centro
372|Cents
373|Can.
374|Câmara
375|Chance
376|Chance A
377|Chance B
378|Alterado
379|Caos
380|caótico
381|Presets do Charon
382|Corte mútuo
383|Escolher
384|Escolher uma pasta de samples…
385|Acorde
386|Chorus
387|Crom.
388|cromática
389|Clássico
390|Limpar cortes
391|Limpar env.
392|Limpar seus passos
393|Limpar marcas
394|Clique
395|Nível de clip
396|Clock
397|Divisor de clock
398|nuvem
399|Cor
400|Cor
401|Cor a partir de
402|Comentário
403|Compressor
404|Constante
405|Convolução
406|Convolver
407|Corr.
408|Contagem
409|Percurso
410|Recortar
411|esmagar
412|Crusher
413|Curva
414|personalizada
415|Dispersão do corte
416|cortar quando alto
417|Corte
418|cortes
419|CV
420|Quantidade de CV
421|Amortecimento
422|Espaço escuro
423|dB/oit
424|De-esser
425|Decaimento
426|padrão
427|Excl.
428|Excl. marca
429|Excl. ponto
430|Excluir ponto
431|Delay
432|Tempo do delay
433|Excluir qual preset
434|Excluído
435|Densidade
436|Profundidade
437|Decaimento da prof.
438|Hold da prof.
439|Detectar
440|Desafinação
441|Desvio
442|Difusão
443|Dist.
444|Dither (16 e 24 bits)
445|Dividir
446|Divisão
447|dórico
448|pontuada
449|baixo
450|Desenhado
451|Drive
452|Drone
453|Descartar
454|Ducking
455|Dupl.
456|duplicado:
457|EQ dinâmico
458|Dinâmica
459|Cada
460|Refl. iniciais
461|Eco
462|Borda entrada
463|Borda saída
464|Bordas
465|editado
466|senão
467|vazio
468|Fim
469|fim na agulha
470|Só a velocidade dos motores (cerca de 1 min)
471|conjunto
472|Env.
473|Quantidade do env.
474|Ciclos do env.
475|Prof. do env.
476|Fase do env.
477|Forma do env.
478|Env. para
479|Envelope
480|envelopes
481|EQ
482|Igual
483|potência igual
484|Euclidiano
485|Eventos a partir de
486|A cada
487|A cada 2 passos
488|A cada 4 passos (no tempo)
489|A cada 8 passos
490|Todo passo
491|Excitador
492|exponencial
493|Exportar para
494|Exportar… (escolher a pasta)
495|Exportar… (escolher onde)
496|Extremo
497|Fator
498|Fade
499|Queda
500|Família
501|rápido
502|Drive do FB
503|FB agudos
504|FB graves
505|Feedback
506|Feedback D
507|Levada
508|FFT
509|Preencher pad
510|Atraso do filtro
511|Hold do filtro
512|Filtros
513|Ajustar o clipe a
514|Plano
515|Inverter
516|Flutter
517|FM
518|Prof. de FM
519|Dobra
520|Seguir
521|Seguidor
522|Esquecer
523|fractal
524|Quadro
525|quadros por segundo.
526|quadros perdidos
527|Livre
528|Livre (tempo em ms)
529|Congelar
530|Congelar (agulha parada)
531|Congelar em
532|Congelar:
533|Freq.
534|De
535|De uma faixa
536|De uma faixa:
537|Do compasso
538|Congelado
539|completo
540|Diagnóstico completo — longo (cerca de 12 min: calor, lentidão, memória)
541|Diagnóstico completo — rápido (cerca de 4 min)
542|FX
543|Editar FX
544|Mix do FX
545|Ganho B
546|Gama
547|Intervalo
548|Gate
549|Ferramenta de gate
550|gauss
551|Glide
552|Gliss.
553|Cola:
554|Grão
555|Pos. do grão
556|Tamanho do grão
557|Grãos
558|Tam. grão
559|Granular
560|Granulação
561|Verde
562|Crescimento
563|haas
564|Hall
565|Hann
566|forte
567|clip duro
568|harmônico
569|menor harmônica
570|Harmônicos
571|Harmonia
572|oculto
573|Agudos
574|Decaim. agudos
575|Ganho agudos
576|Shelf agudo
577|Limiar agudos
578|Passa-alta
579|Histórico
580|Batidas
581|Hold
582|Duração
583|Como o clipe toca
584|HP
585|Matiz
586|Humano
587|híbrido
588|I (lento)
589|I + II (brilho rápido)
590|II (mais fundo)
591|resposta ao impulso
592|Entrada
593|Curva de entrada
594|no banco
595|Entrada
596|Inserir
597|INSERTS (em ordem; o sinal passa por cada um)
598|interferência
599|Intervalo
600|em notas
601|Inv.
602|Inverter
603|Inversor
604|IR
605|Duração do IR
606|IR invertido
607|Início do IR
608|está vazio
609|está faltando
610|Dura
611|item
612|itens
613|O próprio (SoundFont ou patch)
614|o próprio em cada tecla
615|Variação
616|Unir
617|Uniões
618|kbit/s
619|Guardar no banco
620|Manter ao tocar
621|manter seleção
622|Tecla mais alta
623|Tecla mais baixa
624|Seguir teclado
625|Key: próprio
626|kHz
627|Nível do kit
628|Joelho
629|Ladder
630|Trava
631|Mix das camadas
632|Afinação da camada
633|Aprender
634|esquerdo nos dois
635|Glide legato
636|Dur.
637|Nível A
638|Nível B
639|Nível a partir de
640|níveis
641|LFO
642|Atraso do LFO
643|Prof. do LFO
644|O LFO move
645|Taxa do LFO
646|Forma do LFO
647|Sync do LFO
648|Onda do LFO
649|elevar quando alto
650|elevar quando baixo
651|Luminosidade
652|Limitador
653|Lin.
654|Prof. linear
655|FM linear
656|linear
657|Vincular
658|Ouvir
659|Travar
660|lócrio
661|Log.
662|Logística
663|Maior que
664|Mais longo
665|Antecipação
666|Graves
667|Graves / Médios
668|Decaim. graves
669|Ganho graves
670|Shelf grave
671|Limiar graves
672|Passa-baixa
673|LP
674|LUFS
675|Dispersão do nível
676|lídio
677|Pan M
678|Mágica
679|Ímã
680|Rede elétrica
681|maior
682|pentatônica maior
683|criar uma
684|Compensação
685|Baqueta
686|Mapa
687|Marcar
688|Marcar ▶
689|◀ Marcar
690|Marcas
691|Master
692|Master · Tempo
693|Master · Volume (a mixagem)
694|Masterização
695|Igualar
696|Duração máx.
697|Medir
698|menor melódica
699|Metal
700|Medidores · master M
701|Microfade
702|Médios / Agudos
703|Mid / Side
704|Ganho médios
705|Limiar médios
706|MIDI
707|Silêncio mín.
708|menor
709|pentatônica menor
710|Mix
711|mixolídio
712|Mod.
713|Prof. da mod.
714|Taxa da mod.
715|Modo
716|Padrão do modo
717|Modo:
718|Modos
719|Modulação
720|Mono
721|ms
722|Master
723|Multibanda
724|Múltiplo
725|mais próximo
726|Nova duração
727|Novo projeto a partir de um modelo
728|próximo
729|Nenhum cabo ainda
730|Nenhum clipe ainda
731|sem imagem
732|Nenhum insert: adicione um abaixo.
733|Nenhuma faixa do Kadavra tem áudio
734|Nenhuma nota selecionada: toque em uma no tracker ou no piano roll
735|Sem pontos: usa-se o valor do próprio controle.
736|nenhum problema encontrado
737|Nenhum sample ainda.
738|sem seleção
739|nenhum SoundFont ainda
740|Nenhum espectro ainda
741|nenhuma faixa tem áudio
742|Sem vídeo
743|Ruído
744|perfil de ruído
745|Normal
746|Normalizar
747|Notch
748|Nota
749|Bend da nota
750|Expr. da nota
751|notas desenhadas e tocadas ficam na escala
752|nada
753|nada entre os marcadores
754|nada se move
755|nada soa na mixagem
756|nada para exportar
757|nada para mixar
758|nada para tocar
759|nada foi gravado
760|agora no Kadavra
761|Oitavas
762|de
763|de compasso
764|Desligado
765|Desligado (mudo)
766|Contratempos (2º de cada par)
767|Desligado: silêncio
768|Deslocamento
769|OK
770|projetos antigos
771|Ligado
772|ligado (tracker, piano roll…)
773|na faixa
774|Ligado: de trás para frente
775|Ligado: o cursor fica
776|uma vez, até o fim
777|Ataques
778|Abrir agora
779|Operação
780|Ordem
781|Orig.
782|Original
783|Saída
784|Curva de saída
785|Saída
786|SAÍDA E ENVIOS
787|Saída:
788|Sobreposição
789|sobrescrever
790|Duração sobrep.
791|Limite sobrep.
792|Pad
793|Pan
794|Pan A
795|Pan B
796|Pan a partir de
797|Pânico
798|Panorama
799|Patch
800|pico
801|Pedal
802|Penta
803|Por tempo
804|Tocar
805|Fase
806|Atraso de fase
807|frígio
808|Escolha uma imagem para virar som
809|imagem
810|Pedaços
811|ping
812|ping inv.
813|Rosa
814|Afinação alta
815|Afinação baixa
816|Afinação aleat.
817|Plate
818|Pluck
819|Corda dedilhada
820|Polaridade
821|poli ·
822|Posição
823|Pós
824|Potência
825|Pré
826|Pré-delay
827|Pré-dly
828|Preset
829|PRESETS NESTA SESSÃO
830|ant.
831|anterior
832|Gravar arp em notas
833|Transformar em notas
834|Prob.
835|Probabilidade
836|perfil
837|projeto excluído
838|projeto exportado
839|projeto importado:
840|Pulso
841|Largura do pulso
842|Pulsos
843|Pump
844|PWM
845|Qualidade
846|Quant.
847|Quantizar
848|Quantizar
849|Quantizador
850|na fila:
851|D / Side
852|Só D
853|E / Mid
854|E / Mono
855|Só E
856|Rack
857|Rampa
858|Aleatório
859|Faixa
860|Ratchet
861|Taxa
862|Mod. de taxa
863|Razão
864|Ruído bruto
865|lendo…
866|Gravar
867|gravado
868|saída gravada:
869|Retang.
870|retificar
871|Vermelho
872|Vermelho−azul
873|Reduzir
874|Região
875|regiões
876|Liberação
877|Remover (as músicas mantêm sua cópia)
878|Remover bus
879|Renderizar canal
880|Substituir
881|Res.
882|Zerar ao tocar
883|Resson.
884|Amortec. resson.
885|Razão resson.
886|Duração resson.
887|Afin. resson.
888|Resolução
889|Ressonância
890|Ressonador
891|Razão do ressonador
892|Resposta
893|Pausa
894|Restaurar
895|Redisparo
896|Rev.
897|Reverb
898|direito nos dois
899|Vibração
900|Ripple
901|Subida
902|Subida-queda
903|RMS
904|Leitura aleat.
905|Afinação do roll
906|Velocidade do roll
907|Sala
908|Sala (define o decaimento, o tamanho e o resto que sugere)
909|Girar
910|Rota
911|Linhas
912|Linhas / tempo
913|Linhas por tempo (a grade do piano roll)
914|Linhas/tempo
915|Linha…
916|RT60
917|Executar
918|Curva S
919|Presets do Safo (o loop e a duração ficam)
920|Taxa de amostragem
921|SAMPLES NO BANCO
922|Saturação
923|Salvar aqui como…
924|Salvar preset
925|Serra
926|Trava de escala
927|Varredura
928|Scrub: desligado
929|Scrub: ligado
930|Segunda fonte (outra faixa)
931|Semente
932|da semente
933|selecione uma região antes
934|seleção
935|Semitons
936|Enviar para o Sapphire (um novo canal de áudio)
937|Envio → B
938|Envios precisam de um bus: + Bus acima.
939|Sens.
940|Sensibilidade
941|Sequência
942|Sequenciamento
943|Forma
944|Forma a partir deste ponto
945|Forma…
946|Deslocar
947|Encurtar
948|Mais curto
949|visível
950|Embaralhar
951|Side
952|Duração silêncio
953|Var. silêncio
954|Silêncio
955|silêncios
956|Mudo
957|Senoide
958|Tamanho
959|Var. tamanho
960|Slew
961|Fatia
962|Fatiar um break: cortá-lo
963|Fatiar um break…
964|Fatias A
965|Fatias B
966|fatias de
967|Inclinação
968|Espalhamento
969|Suave
970|suave
971|clip suave
972|Solo
973|Som
974|SoundFonts
975|SOUNDFONTS NO BANCO
976|SoundFont…
977|Sons
978|Fontes
979|Espaço
980|Espec.
981|Espectral
982|Espectral: o espectro do instante sustentado, um pad suave
983|Grão: um grão curto repetido, como uma fita parada
984|fala
985|Velocidade
986|Qtd. velocidade
987|espiral
988|separado (só a banda)
989|Separar canal
990|Dispersão
991|Abertura
992|Spring
993|Quadrada
994|Fonte
995|padrão
996|Início
997|início na agulha
998|Passo
999|Duração do passo
1000|Seq. de passos
1001|Passos
1002|passos de
1003|passos ›
1004|‹ passos
1005|Estéreo
1006|Modo estéreo
1007|reto
1008|Batida
1009|Nível da batida
1010|Corda
1011|Estúdio
1012|Stutter
1013|Sub
1014|Soma
1015|soma nos dois
1016|Sustentação
1017|Trocar
1018|Swell
1019|Swing
1020|simetria
1021|Sync
1022|Sistema
1023|Tags (vazio: nenhuma gravada)
1024|Cauda
1025|Tirar
1026|fita
1027|Delay de fita
1028|Fita: velocidade própria; a afinação move a velocidade
1029|Taps
1030|Alvo
1031|modelo salvo:
1032|modelo:
1033|Tempo
1034|Bloco de tempo
1035|O break
1036|o clipe
1037|o do próprio SoundFont
1038|o da própria música · arraste ↕ ou digite
1039|o do projeto · arraste ↕ ou digite
1040|Este motor ainda não está disponível.
1041|Limiar
1042|Limiar
1043|Inclinação
1044|Timbre
1045|Tempo
1046|Vezes
1047|Para
1048|Até o compasso
1049|em compassos
1050|para a área de transferência
1051|Para o Kadavra
1052|na agulha
1053|nas linhas
1054|Para ▏
1055|Tom
1056|TPDF: o que toda exportação usava antes. Certo para quase tudo.
1057|Transiente
1058|Transições
1059|transporte
1060|Transpor
1061|tremolo
1062|Tri.
1063|Triangular
1064|Disparo
1065|Aparar
1066|tercina
1067|true peak
1068|Afinação
1069|duas faixas novas
1070|sob a agulha
1071|Uníssono
1072|cima
1073|sobe-desce
1074|Utilitários
1075|Variação
1076|Variar
1077|Vasto
1078|VCA
1079|VCO
1080|Vel.
1081|Vel. alta
1082|Vel. baixa
1083|vibrato
1084|Vídeo · faixa
1085|Visualização
1086|Violeta
1087|Vocoder
1088|Modo de voz
1089|Fase da voz
1090|Vogal
1091|Passeio
1092|Parede
1093|warp (tempo)
1094|warp: segue o tempo
1095|Onda
1096|Forma de onda
1097|Wavetable
1098|Wet
1099|Onde
1100|Branco
1101|Inteiro
1102|tons inteiros
1103|faixa inteira
1104|amplo (o som todo)
1105|Largura
1106|Janela
1107|Com o áudio dentro (abre em qualquer celular)
1108|Sem áudio (menor: os sons são procurados onde for aberto)
1109|funciona em
1110|funciona com no máximo
1111|Wow
1112|Volta
1113|Gravar
1114|Crossfade
1115|· fixo
1116|· kit
1117|· mais edições
1118|· invertido
1119|· linha
1120|· varredura
1121|· ● automação armada
1122|‹ Voltar
1123|→ uma entrada acesa
1124|→ marcadores
1125|→ marcadores + tempo
1126|▶ A antes
1127|▶ B depois
1128|▶ vídeo · faixa
1129|○ Metrônomo
1130|● Metrônomo
1131|● Grav.
1132|+dB
1133|−dB
1134|Marcador
1135|Ponto
1136|Fila
1137|Envio
1138|Permitir a pasta de projetos
1139|Um canal antigo sem instrumentos
1140|Modo de automação
1141|Mapa B/A
1142|Curva para baixo
1143|Curva para cima
1144|não foi possível abrir o seletor:
1145|não foi possível gravar a gravação:
1146|Copie este relatório e envie; é ele que permite corrigir o problema. Nada sai do aparelho sozinho.
1147|não foi possível aplicar o resultado:
1148|não pôde ser lido
1149|não foi possível abrir o projeto:
1150|Direção
1151|Velocidade dos motores (cerca de 1 min)
1152|todo parâmetro do master tem sua linha
1153|tudo o que soa
1154|sem módulos
1155|exportar projeto:
1156|Tamanho da FFT
1157|Arquivos
1158|Diagnóstico completo — longo (cerca de 12 min)
1159|não tem áudio entre os marcadores
1160|importar projeto:
1161|a gravação interna falhou:
1162|O Kadavra está cheio: escolha uma faixa para a mixagem
1163|Key: T
1164|esquerda
1165|direita
1166|Esquerda / Direita
1167|o Safo ao vivo precisa de áudio na faixa selecionada (ou use a entrada do microfone)
1168|Alvo de loudness
1169|merge: escolha a faixa B (outra faixa com áudio)
1170|merge: nenhuma outra faixa livre com áudio
1171|merge: nenhuma outra faixa com áudio para adicionar
1172|merge: coloque áudio em outra faixa para usá-la como B
1173|merge: no máximo sete fontes
1174|merge: a faixa A (a selecionada) precisa de áudio
1175|não foi possível iniciar o microfone
1176|novo projeto:
1177|Sem dither: exato para áudio que já é de 16 ou 24 bits; fades suaves podem granular.
1178|Nenhum preset nesta sessão: SALVAR PRESET guarda o patch com seu nome.
1179|Nenhuma pasta de samples ainda: escolha pastas do celular com seus sons (WAV, MP3, FLAC, OGG, M4A…).
1180|nenhuma faixa tem áudio entre os marcadores
1181|nenhuma faixa tem vídeo: importe um arquivo de vídeo antes
1182|Nenhum ainda. Importe um .sf2: ele fica aqui para todas as músicas.
1183|Nenhum ainda. Importe um arquivo de áudio ou pegue um de uma faixa: ele fica aqui para todas as músicas.
1184|não carregado:
1185|Duração da nota
1186|nada deste módulo pode ser automatizado
1187|Retenção de pico
1188|erro de reprodução:
1189|toque em Excluir de novo para remover este projeto e seu áudio de vez
1190|a gravação falhou:
1191|selecione uma nota (tracker ou piano roll) para desenhar suas curvas
1192|Taxa da sessão
1193|Modelado: cerca de 16 dB menos ruído abaixo de 5 kHz, mais acima de 12 kHz. Para masters de 16 bits.
1194|Mostrar
1195|Sidechain
1196|slicer: a faixa selecionada precisa de áudio
1197|SAÍDA DE SOM
1198|Fonte B
1199|Média do espectro
1200|dividir: a agulha não está sobre uma região da faixa selecionada
1201|pare as tarefas de reprodução (gravação, ao vivo, monitor, processamento) para mudar a taxa da sessão
1202|pare a gravação do microfone antes
1203|pare a gravação antes
1204|toque em uma região na linha do tempo antes
1205|toque aqui para colocar o padrão em edição
1206|curva de tempo ligada
1207|esse resultado não existe mais
1208|O banco do app: em todas as músicas
1209|a permissão do microfone não foi concedida: a gravação e a entrada ao vivo precisam dela
1210|o projeto aberto não pode ser excluído: abra outro antes
1211|não foi possível excluir o projeto por completo
1212|a faixa selecionada não tem áudio
1213|não foi possível salvar a sessão:
1214|A sessão está cheia: coloque a mixagem em (o áudio dela é substituído)
1215|este motor precisa de áudio na faixa selecionada
1216|faixa com mais de cerca de 3 min (estéreo): o Safo ao vivo a lê do armazenamento e pode engasgar
1217|velazquez: escolha uma imagem antes
1218|wagner: importe uma resposta ao impulso (um WAV) para a convolução
1219|wagner: mix 0, nada a fazer
1220|heisenberg: mix 0 e forma desligada, nada a fazer
1221|charon: nada a mudar (todas as bandas planas ou desligadas)
1222|aguarde a tarefa em andamento
1223|aguarde a tarefa em andamento (ou pare a gravação) antes
1224|aguarde a tarefa em andamento antes
1225|aguarde a tarefa em andamento terminar
1226|Warp: esticado ao clipe — segue o tempo, afinação à parte
1227|aplique, exporte ou descarte o resultado pendente antes: o benchmark usa o espaço de processamento
1228|aplique, exporte ou descarte o resultado pendente antes: o diagnóstico usa o espaço de processamento
1229|−14 LUFS · streaming
1230|−16 LUFS · podcasts
1231|−23 LUFS · transmissão
1232|−9 LUFS · masters altos
1233|Ataques → marcadores
1234|Crossfade no corte
1235|Remover cliques
1236|Remover clipping
1237|Remover zumbido
1238|Remover estalos e ruído impulsivo
1239|Ponto do envelope
1240|Expansor
1241|Fades
1242|Ajustar à duração
1243|Unir em um arquivo
1244|Mono → estéreo
1245|Noise gate
1246|Redução de ruído
1247|Afinação (duração mantida)
1248|Remover offset DC
1249|Repetir
1250|Filtro de ronco
1251|Velocidade e afinação (fita)
1252|Estéreo → arquivo mono
1253|Tempo (afinação mantida)
1254|Limpeza de voz
1255|Expressão
1256|Alongamento
"""

    private const val MANUAL_PT_1 = """
473a0aae|# Kadavra — manual (v{v})
f8e07987|Feito a partir das próprias descrições do app sobre seus módulos, páginas e controles. No app: ? no painel de um módulo.
305fe230|## Primeiros passos
dce3f13d|- **Faixas** ficam no topo: adicione uma (+) e escolha o tipo — Kadavra (áudio e seus módulos), Lambda (ruído, drones, imagens), Sapphire (composição). A sessão da faixa selecionada define quais módulos o painel oferece.
53cd9d57|- **Módulos** são escolhidos com ‹ › no topo. Cada um tem páginas (abas) e mostra primeiro seus controles principais; **Mostrar mais**, logo abaixo, abre todas as páginas, grupos e controles (**Mostrar menos** fecha; fica guardado por módulo). O painel rola quando é mais alto que a tela. Nenhuma dica cobre a tela (0.75): na dúvida, o **?** — no topo de cada módulo e na linha de cima do Sapphire — abre este manual. Um toque duplo num controle deslizante o volta ao padrão e, enquanto você arrasta, o valor aparece flutuando acima dele (com "fino" quando o dedo se afasta do controle para passos mais finos).
10610aa1|- **A forma de onda** (0.77) é onde o áudio é editado. **Toque**: o cursor de reprodução vai até ali. **Arraste** com um dedo: desloca; com dois dedos: zoom. **Toque longo numa região**: ela é selecionada — arraste suas **bordas** para aparar, suas **alças de fade** redondas (cantos de cima) para ajustar os fades, ou **toque longo e arraste** o corpo para movê-la; as bordas se encaixam em outras bordas, no cursor e nos marcadores. **Toque longo e arraste** em qualquer outro lugar: uma seleção de tempo, cujas **bordas** também podem ser arrastadas. Arrastar uma borda ou um fade com o dedo acima ou abaixo da linha dá mais precisão (e não encaixa). Os botões acima da forma de onda acompanham o que está selecionado — uma região (dividir, duplicar, inverter, ganho, excluir…), uma seleção de tempo (fade in, fade out, silêncio, recortar, aparar, copiar, recortar, colar, excluir, loop, normalizar; o Twilight inteiro é um módulo próprio) — e **⋯** mostra todos os botões. Desfazer ↶ e Refazer ↷ estão sempre ali; o scrub é ligado na ⚙.
0ea89635|- **No Sapphire** (0.78) **Desfazer** ↶ e **Refazer** ↷ ficam sempre na linha de cima: no Tracker, no piano roll, num canal, no master. A tela de um canal tem um **teclado** embaixo (**⌨ Teclas** abre ou recolhe; fica lembrado): vários dedos tocam acordes, um dedo deslizando toca cada tecla por onde passa; − e + mudam a oitava, Vel a força do toque. Ele toca pelo instrumento, efeitos e master do canal, então qualquer mudança é ouvida na hora. No piano roll, uma nota selecionada tem seu próprio ponto de duração; com várias, um ponto no canto inferior direito da seleção mostra a duração em comum (ou "misto") e muda todas; o anel no canto superior direito as alonga em proporção.
af654300|- **Reprodução** (0.81): o botão ao lado do transporte diz como a reprodução segue — **→ Avançar** continua depois do fim até você parar, **↺ Loop** volta para onde a reprodução começou quando o conteúdo (ou o marcador de fim) acaba. ⟳ continua repetindo entre os marcadores.
06dedf82|- **Os cabeçalhos do Tracker** (0.81) têm **S** (solo: só os canais em solo tocam) e **M** (mudo) — desde a 0.86, dois botões redondos de vidro fosco claro, acesos na sua cor quando ligados; na horizontal, o osciloscópio ocupa a metade de baixo do cabeçalho. A tela de um canal tem S ao lado de M. No piano roll, arrastar em qualquer ponto da caixa de uma seleção move todas as notas selecionadas.
b75fb84b|- **A coluna do master** (0.84) é a primeira do Tracker — à esquerda (na vertical) ou no topo (na horizontal), da largura de um canal: seu nome e seu osciloscópio; toque no cabeçalho para abrir sua tela. Não é um canal, então não pode ser movida nem removida, e canais arrastados para cima dela vão parar logo depois dela.
f147978e|- **A automação do master, em blocos** (0.85): a própria coluna do master guarda os blocos do seu volume — o mix (0.86). Um toque num lugar vazio dela: + Bloco aqui (quatro tempos, no nível daquele ponto), ou + Linha de automação para o tempo ou seus efeitos, em linhas (AUTO M) ao lado, como num canal. Toque num bloco para selecioná-lo, de novo para desenhá-lo; arraste para movê-lo; segure para Editar, Duração, Excluir. Blocos de uma linha não se sobrepõem; fora deles a curva se mantém. Uma música com curvas de master antigas ganha um bloco por curva, sobre seus pontos (o mesmo som).
d617af01|- **Uma música nova começa sem canais** (0.87): o **+** do Tracker adiciona o que a música precisa, uma coisa por vez — um bloco (num novo canal de instrumento, no cursor), áudio (um novo canal de áudio), um canal vazio, um bloco de mix no master ou uma linha de automação do master. Os cabeçalhos mostram um nome curto: o do próprio canal, ou seu número e o que ele toca.
88450121|- **O master funciona como um canal** (0.87): um toque num lugar vazio dele abre o mesmo menu pequeno — + Bloco (o mix na sua coluna; o da linha numa linha), + Automação (o tempo, seus efeitos), Colar; segurar e mover marca seus blocos junto com os dos canais (movidos, copiados e excluídos juntos); um bloco selecionado tem um ponto de duração no fim.
2c5593c9|- **A visualização** (0.87): Mais… → Visualização: acompanha a agulha (só enquanto a música toca; um dedo na grade a pausa por um instante) ou fica onde você deixar. Tocar num bloco, numa seleção ou numa edição nunca a move, no Tracker ou no piano roll. Nomes perto da borda continuam por baixo do lado que se dissolve em vez de quebrar numa coluna de letras.
2c942752|- **A coluna de um canal é toda dos seus blocos** (0.85): a faixa estreita de volume à direita saiu. O volume de um canal é automatizado como qualquer outra coisa: + Automação → Mix → Volume, na sua própria linha.
9c0723b4|- **Adicionar depois / Adicionar antes** (0.85): o menu de um canal (segure o cabeçalho, ou o ≡ da sua tela) adiciona um canal vazio logo depois dele (à direita, ou abaixo na horizontal) ou logo antes.
9e8a5ed6|- **Opções de uma nota** (0.85): Copiar, Excluir, Encaixar, Mais… aparecem quando uma nota é segurada, ou para um grupo de duas ou mais notas — não quando uma nota é desenhada ou tocada. Elas flutuam longe do anel de alongamento e do ponto de duração do grupo.
90cf1f6a|- **Marcar blocos** (0.84): segure na grade do Tracker e mova o dedo: os blocos por onde ele passa são marcados juntos (um bloco já selecionado entra no grupo) e uma caixa clara os envolve. Arrastar em qualquer ponto dessa caixa move todos, no tempo e entre canais (blocos de automação ficam na sua linha). Suas pílulas (0.86): **Copiar** (como estão posicionados), **Excluir**, **Pronto**; o menu rápido de um lugar vazio passa a ter **Colar**: o primeiro bloco ali, o canal mais baixo naquele, os outros onde estavam. Um toque num lugar vazio os solta; um toque num bloco seleciona só ele. Segurado parado e solto, um bloco ainda abre seu menu, e um lugar vazio, seu menu rápido.
4ddf678e|- **Desenhar enquanto toca** (0.84): enquanto a música toca, notas desenhadas ou movidas no piano roll ficam em silêncio (soam quando a agulha chega nelas); parado, uma nota-guia soa por vez enquanto uma nota é arrastada para cima ou para baixo. **↺ Loop** volta assim que o último bloco termina; se começar no silêncio depois dele, esse silêncio é tocado uma vez antes.
5a8b65d0|- **Canais do Sapphire** começam vazios. Toque no cabeçalho de um canal no Tracker para abrir sua tela e use **+ Adicionar** para incluir módulos: instrumentos (Kadavra Console, oscilador, sintetizador FM, corda dedilhada, sampler, SoundFont, bateria eletrônica, patch modular), o arpejador, efeitos. Cada módulo entra no som na sua posição, de cima para baixo, e nada é substituído: um efeito age sobre o que vem antes dele, então em oscilador → Wagner → oscilador o segundo oscilador sai sem efeito. Arraste uma caixa para reordenar; o ≡ dela copia (cole em qualquer canal com + Adicionar), duplica ou remove.
89461f34|- **Kadavra Console** (0.63): + Adicionar → Kadavra Console — o banco de sons do próprio app, redondo e suave, nos 32 kHz de um console: os 128 instrumentos General MIDI por família (piano, percussão cromática, órgão, violão e guitarra, baixo, cordas, conjunto, metais, palhetas, flautas, synth lead, pads e efeitos, étnicos, percussivos, efeitos sonoros), as vozes Kadavra (Upright Piano, Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Spiccato Strings, Breathy Flute, Aero Pad, Sky Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle, Console Chirp) e três kits no mapa de bateria General MIDI (Console; Bossa, com vassourinhas, aro e surdo; Aero, com gotas d'água e vidro). Ele toca como um módulo SoundFont (envelope, timbre, nível). Também aparece na lista de SoundFonts do banco. Créditos: piano, Salamander Grand Piano V3 de Alexander Holm (CC-BY 3.0); cordas, metais, madeiras e piano de armário, VSCO 2 Community Edition da Versilian Studios (CC0); teclados de percussão, harpa, cravo, sax, kalimba e percussão, VCSL (CC0); o resto é sintetizado pelo Kadavra.
c93b8052|- **Console Bank 2** (0.82): os instrumentos respondem ao toque. O piano tem quatro dinâmicas gravadas, os instrumentos percutidos e dedilhados um ataque mais suave e escuro, as gravações suas tomadas suaves e fortes: toque de leve e o som muda, não só o volume. Cordas, metais e madeiras agora são gravações. O telefone toca enquanto a tecla é segurada; o antigo é o Console Chirp. Na velocidade máxima, todos os outros instrumentos soam como antes, e músicas feitas com o primeiro banco continuam com ele.
8fdfb3d1|- **Canais de automação** (0.64): no Tracker, + Automação (um toque num lugar vazio) adiciona um canal de automação ao lado do canal, da largura de um canal, para um dos seus parâmetros; o cabeçalho diz AUTO e o que ele move, e uma linha translúcida marca o valor padrão do parâmetro. Seus blocos mostram a curva; Editar a abre para desenhar: com **✎ Desenhar** ligado, um dedo passando cria a curva, ponto ligado a ponto por retas (um zigue-zague que segue o dedo, nunca degraus; o que ele cobre é substituído), dois dedos movem e dão zoom; **✋ Mover** rola com um dedo como antes. Um toque adiciona um ponto, arrastar move um, segurar muda sua forma (degrau, reta, curvas); o valor padrão aparece como uma linha translúcida atravessando. Desde a 0.83, um ajuste automatizado de delay ou reverb é calculado ao lado da reprodução, não dentro dela, então uma linha em movimento não corre risco de estalo; uma renderização ainda o aplica no lugar, sempre igual.
2299af3f|- **O Tracker na horizontal** (0.66; em Geral desde a 1.2.0): Geral (a ⚙ na barra) → TRACKER **⇅ Vertical** / **⇆ Horizontal** — o tempo da esquerda para a direita, os canais em linhas, seus cabeçalhos à esquerda, números de compasso em cima, canais de automação como linhas abaixo do seu canal; notas e curvas sobem. Tudo funciona igual, só que girado; a escolha fica guardada.
5cf17098|- **Som de abertura** (0.67–0.75): quando o app abre, depois de carregar, o som do Kadavra toca e o logo ganha vida em menos de um segundo — seus pontos gordinhos e brilhantes chegam de todos os lados na batida do som, cada um vivo por conta própria, giram em volta do canto superior esquerdo cada vez mais rápido e depois se juntam no logo com um leve recuo, o brilho se apagando, onde o logo nasce; a tela de trás sai de um desfoque. O tempo é marcado pelo próprio som (não por quando a tela gira). O botão **Som de abertura** do Manual o desliga ou liga. Os pontos do logo são levemente perolados, sem sombra (0.74).
a7d84768|- **O banco de sons**: SoundFonts e samples que você importa ficam no app para todas as músicas (+ Adicionar → SoundFont ou Sampler os lista, com Importar). Um módulo SoundFont mostra seu preset em destaque (‹ ›, Presets… com busca) e tem seu próprio envelope, timbre e nível; "Manter no banco" guarda um módulo com seus ajustes. Uma música copia o que usa.
debb07de|- **Outros formatos de instrumento** (0.61): Importar… na lista de SoundFonts aceita um .sf2, um **.sf3** (com os samples comprimidos decodificados) ou um **.zip** (ou .dslibrary) de instrumentos **SFZ** ou **DecentSampler** com seus samples — cada um vira um preset de um SoundFont no banco: zonas de tecla e velocidade, notas-raiz, afinação, volume, pan, loops e o envelope de volume são mantidos (não filtros, modulação, gatilhos de release nem keyswitches; de round robins, o primeiro).
6df584d1|- **O sampler**: + Adicionar → Sampler pega um sample do banco, qualquer arquivo de áudio (WAV, MP3, FLAC, OGG…) ou uma faixa no cursor. Em SAMPLE, arraste S e E para guardar um trecho, L para fazer loop; Normalizar, Detectar nota (ROOT afinado), Inverter, fades, Fatias (nos transientes ou iguais, uma por tecla), uma vez ou enquanto segura, com a própria altura ou a das teclas.
3f572e80|- **A bateria eletrônica**: + Adicionar → Bateria eletrônica. PADS: 16 pads (toque num para ouvir e editar), cada um uma batida sintetizada (bumbo, caixa, palma, chimbais, tons, aro, cowbell, prato, clave, zap, ruído, gota d'água, chocalho) ou um sample (banco, uma faixa, qualquer arquivo de áudio), com afinação, decaimento, nível e pan; PAD: timbre, estalo, drive, grupo de corte (o chimbal fechado corta o aberto), inverter, início e fim de um sample; KIT: Boom, Punch, Synthwave, Bossa (bumbo de feltro, aro, vassourinha, chocalho, surdo, agogô, triângulo, pandeiro; um pouco de swing), Aero (bumbo redondo, estalo, gotas d'água, bolha, vidro, sino, brilho), Crushed, Lo-fi, Trap, Techno. PASSOS: uma grade dos pads sobre o bloco do canal (+ 1 compasso cria um): toque num passo para ligar ou desligar, segure para editar — velocidade, chance, ratchet (a batida repetida dentro do passo, com altura e velocidade variando), grade (1/8, 1/16, 1/32, tercinas), swing, preencher um pad (todo passo, contratempos, tempos…). Os passos são notas comuns: o Tracker e o piano roll também os mostram. Um passo pode tocar seu pad **ao contrário** (REVERSE; as teclas uma oitava e uma terça acima dos pads, 52–67, os tocam ao contrário).
2278eb03|- **Breaks**: KIT → Fatiar um break… — um loop (do banco, de uma faixa no cursor ou de qualquer arquivo de áudio) cortado nas batidas ou em 8 ou 16 fatias iguais nos pads (uma corta a outra), afinado para durar 1, 2 ou 4 compassos no tempo da música, e sua própria ordem escrita num novo bloco, pronto para ser rearranjado, repetido e invertido.
83a59278|- **Stutter** (+ Adicionar → Breaks e sujeira): um beat repeat — a cada tempo, 2 tempos, compasso…, a partir de ONDE e POR QUANTO TEMPO, uma fatia da GRADE (1/4 a 1/64, tercinas) é capturada e repetida, cada repetição com mais FADE e PITCH, ao contrário se pedido, com uma CHANCE decidida sempre do mesmo jeito. **Crusher**: drive numa forma (suave, dura, dobra, retificação), taxa de amostragem, bits, timbre, saída. Os dois funcionam também em faixas, buses e no master, no tempo da música.
56ed95eb|- **Synthwave** (0.62): + Adicionar → **Sintetizador FM** (dois operadores: RATIO, DEPTH, DEPTH DECAY, DEPTH HOLD, FEEDBACK — pianos elétricos, sinos, baixos), osciladores com até 7 vozes em uníssono (um supersaw); efeitos **Chorus** (modos I, II, I+II ou livre) e **Pump** (o nível abaixa a cada tempo, 1/8, 1/2 ou compasso e volta por uma curva: o "bombeamento" de sidechain no tempo da música).
76ff0a08|- **Módulos mais profundos, sem presets** (0.65): sons são construídos, não escolhidos — + Adicionar oferece só módulos. **Corda dedilhada** (Karplus–Strong): BRIGHTNESS (de feltro a palheta), RING (segundos até sumir no dó central; notas graves soam mais), POSITION (perto do cavalete, fino; no meio, redondo); com o envelope, filtro, LFOs e modulação de qualquer módulo — violões, harpas, kotos, baixos, sinos dedilhados. Todo módulo de oscilador, FM e corda tem um modo de filtro **FORMANT** (três ressonâncias de vogal: o controle de corte vira VOWEL, u o a e i, e se move com o envelope do filtro, LFOs e modulação — baixos que falam, coros, varreduras de vogal) e **DRIVE** (saturação depois do filtro).
b02c1284|- **A engrenagem por páginas** (1.5.3): primeiro os ajustes do próprio estúdio, depois Tela, Idioma (English, Português, Español, 日本語), Som e Diagnóstico. Um botão com vários valores abre uma pequena lista com eles.
b156528d|- **Reprodução estável** (1.5.2): a saída começa com o buffer de que este celular precisa e o guarda, para que tocar e retomar não estalem; o limitador do master abaixa os picos antes que cheguem, então nada distorce; os medidores caem a zero ao parar. Se o celular ainda estala: engrenagem → **Saída estável**.
a2492671|- **De ponta a ponta** (1.5.1): na horizontal a janela ocupa a tela inteira e suas fileiras de botões nunca deslizam (numa tela estreita são desenhadas um pouco menores). No Kadavra e no Lambda cada lugar tem seu próprio tempo e não existe M. No canal do Sapphire o teclado aparece enquanto um instrumento ou o arpejador está aberto.
510906e3|- **A janela arrumada** (1.5.0): na horizontal o status fica ao lado do logo e o mixer ocupa toda a altura à direita. O Importar do Kadavra vira Ejetar quando a faixa já tem seu áudio. No Sapphire, um canal abre com uma linha compacta (menu, nome, seu osciloscópio, fechar) — volume e pan ficam no mixer; a linha do master fica no topo do mixer. Com o Tracker da esquerda para a direita, o botão da grade fica no canto. O master tem um limitador: mixes altos são abaixados em vez de distorcer.
b7b672c3|- **A janela horizontal** (1.4.0): na horizontal o app é uma janela só — o mixer de lado à direita, o teclado de um canal embaixo; ⚙ → Ilhas para as colunas antigas. ⚙ → Idioma: Português, Español. Slides: o ponto é onde o glide chega (para o lado e para cima ou baixo); dois dedos para o lado: o ataque do vibrato.
99d5d6ca|- **Slides** (1.3.0): no piano roll, Slide numa nota e depois ∿ para moldá-lo — arraste-o, arraste seu ponto, faça pinça para o vibrato; segure uma segunda nota para conectar. Dois toques rápidos excluem uma nota (Geral → NOTAS). Tela cheia: ⚙ → Barra de status.
5e3e23f4|- **Um módulo por vez** (1.2.0): num canal do Sapphire, toque no nome de um módulo para abri-lo sobre o estúdio inteiro; o ˅ no cabeçalho dele (1.3.0) traz o resto de volta. O LFO 1 fica em ENVELOPE, o LFO 2 em FILTER. Toque numa nota para ver seus botões; segure num espaço vazio para marcar onde colar. A automação desenha com ✎ ligado. **Horizontal** fica na ⚙.
955e26ec|- **Estúdios independentes** (1.1.0): cada estúdio toca e exporta sozinho. **⚙** em todo estúdio: exportar, scrub, ajustes do app e diagnóstico. **Processar** coloca o resultado no lugar; **Prévia** o toca. **O que fazer** fica atrás do ?. No Sapphire, o teclado de um canal aberto fica embaixo, no lugar do mixer.
071af147|- **Kadavra 1.0** (1.0.0): a primeira versão completa — tudo o que está acima, junto.
f5336e78|- **Efeitos** (0.99.5): **EQ dinâmico** (+ Adicionar → EQ), **Delay de fita** e **Convolver** (+ Adicionar → Espaço), e as salas Studio, Spring e Vast do Wagner. O convolver é o efeito mais pesado: num celular mais lento, mantenha seu LENGTH curto.
5210faa2|- **Mais sons** (0.99.4): doze novos presets de instrumento (‹ › num instrumento em camadas), kits de bateria Lo-fi, Trap e Techno, e VARIATION num SoundFont (cada nota um pouco diferente, para notas repetidas que soam tocadas de verdade).
5ea2835e|- **Ferramentas de mixagem** (0.99.3): **Multibanda**, **De-esser** e **Transiente** em + Adicionar → Nível. Um **Compressor** ou **Gate** num canal pode ouvir outro canal: toque em **Chave: própria** na caixa dele para escolher (o bumbo abaixando o baixo). No piano roll, ⋯ → **Mais edições…**: quantizar (total ou pela metade), swing, humanizar, crescendo, velocidades, inverter no tempo, inverter alturas, strum.
662170e1|- **Teclado e TalkBack** (0.99.2): com o TalkBack, cada tecla do teclado de um canal é anunciada quando o dedo a encontra; um toque duplo a toca.
76b312c2|- **Baixa latência** (0.99.1): o que você toca é ouvido mais cedo — o buffer de saída é o menor que o celular permite. Se a reprodução estalar no seu celular, ligue **Saída estável** (botões do Manual): um buffer maior, um pouco mais de atraso.
24a56641|- **Músicas como arquivos .kdv** (0.99): Sapphire → **Projetos** guarda cada música como um .kdv em **Documents/Kadavra/Projects** (permita uma vez): pastas, salvar, abrir, renomear, cor, mover, duplicar, excluir; **Importar** músicas ou uma pasta delas; **Exportar** algumas ou todas, com o áudio dentro ou sem. Ao abrir uma, ela encontra seus sons no app, nas suas pastas de samples ou no celular. **Pastas de samples** (Geral → Banco de samples…): quaisquer pastas do celular com sons, quantas quiser.
716f0eec|- **Microfone e loop** (0.98): o ícone de **microfone** ao lado de gravar grava no lugar selecionado; o ícone de **sinal** na barra deixa você ouvir. **Loop** volta ao início quando o último compasso termina.
9a34b39e|- **Vídeo do campo** (0.97, Lambda): Exportar… → **Vídeo do campo** cria um MP4 do Campo — o campo se movendo, o ponto que seu som lê e esse som.
fc160249|- **Console Bank 3** (0.96): o Kadavra Console ganha mais seis famílias próprias — **Experimental**, **Breakcore**, **Hyperpop**, **Dreamcore**, **Era dos consoles**, **Nostalgia** — e os kits **Breakcore**, **Hyperpop**, **Chip** e **Lo-fi**. Músicas feitas antes mantêm o banco com que foram feitas.
28ad6150|- **Folha de exportação, balanço do master** (0.95): o **Exportar…** do Kadavra e do Lambda pergunta O QUÊ, ONDE (o celular, o Sapphire, um banco de samples), INTERVALO e QUALIDADE, e depois **Exportar agora**. Em M, **M PAN** equilibra o mix do estúdio (Sapphire: MASTER PAN no mixer). Geral → **CABEÇALHOS DOS CANAIS**: Ganho, Pan, Volume mostrados nos cabeçalhos do Tracker.
933dfba1|- **Wavetable** e **Granular** (0.94): + Adicionar → **Wavetable** — até oito quadros, cada um um ciclo desenhado com o dedo ou pelas barras dos seus harmônicos (aditivo); **POSITION** transforma um no outro (MOD → largura de pulso o move); Forma…, Suavizar, Desenhado ↔ Harmônicos, + Quadro. + Adicionar → **Granular** — um sample em grãos: GRAIN POS (a linha na forma de onda), GRAIN SIZE, DENSITY, SPRAY, SCAN (0 o congela), PITCH RAND, WIDTH; MOD → início do sample move o lugar dos grãos.
cbe00748|- **Field** e **Biology** (0.93, Lambda): o Field transforma uma semente num campo matemático, mostrado no seu painel e ouvido com uma voz **harmônica** ou de **conjunto** — **livre** (desliza pela sua duração) ou **no tempo** (BARS, e um STEP que o lê e o toca na grade). O Biology cultiva um organismo sonoro sobre a faixa selecionada: grãos, criaturas ressonantes e ecos que a escutam, de uma força AT START a uma AT END ao longo de uma CURVE.
7df51e75|- **Projetos** (0.92): as músicas do Sapphire vivem em pastas no celular (Kadavra/Projects): **Salvar** (na sua pasta; também se salva sozinha alguns segundos depois de cada mudança), **Salvar como nova…**, **Abrir**, **Renomear** (a pasta também), **Cor**, **+ Nova música**. Clipes de áudio podem ter até vinte minutos: acima de dois, são lidos do armazenamento enquanto tocam.
f68650c0|- **O mixer do Sapphire** (0.91): até 64 canais embaixo enquanto o Sapphire está aberto — cada um aceso com seu nível, **M** e **S**; sete por vez, os outros deslizando por baixo do master. Segure uma faixa: **Silenciar tudo** ou **Redefinir**. A coluna da direita é o volume do canal selecionado (ou do master, com M escolhido); **Ganho · Pan · Volume** abre seus controles deslizantes. Os estúdios são trocados pelos botões abaixo do cabeçalho (KADAVRA, SAPPHIRE, LAMBDA).
8b0f0a2c|- **Três estúdios** (0.90): o cabeçalho é fixo — Kadavra, Sapphire, Lambda — e um toque abre um deles onde foi deixado. Cada um tem seus sete lugares: os **1–7** do mixer (um toque abre um lugar; os vazios são mais escuros) e **M**, o mix do estúdio com seu próprio master. O **Exportar…** do Kadavra e do Lambda envia este áudio, o mix ou todos os áudios para o celular, para o Sapphire (um novo canal de áudio) ou para um banco de samples. O Sapphire guarda os projetos.
5fd0dd58|- **Geral** (0.89): a ⚙ junto ao Tracker — tempo da música, compasso, linhas por tempo e escala; **Exportar…** (o mix da música, cada canal ou MIDI; os compassos; para uma pasta do celular, para o Kadavra ou para um banco de samples; WAV 16, 24 ou 32 bits float), **Importar…**, **Bancos de samples…**. Novos canais vêm do **+** depois do último canal e do **+** na linha depois do selecionado. Um bloco, um grupo ou uma nota arrastados até uma borda levam a visualização junto.
6c00903e|- **Bancos de samples** (0.89): pastas de sons no celular, dentro de uma pasta do Kadavra escolhida uma vez. Cada um tem um nome (o da sua pasta: renomear um renomeia a pasta) e uma cor. O + Áudio de um canal de áudio: **Importar áudio** (direto), **Importar para o banco de samples**, **Importar do banco de samples** (Novo traz um arquivo e o guarda lá).
bd2a8b21|- **Movimento** (0.88; sua seção saiu na 1.1.0 — os sons mantêm seus movimentos, MOD move parâmetros): a seção **MOTION** de uma camada de oscilador, FM ou corda tem uma aba por parâmetro — VOL, CUT, RES, PITCH, PAN, PW, RESO — cada uma com um **Envelope** (atraso, ataque, hold, decaimento, sustentação, release, quantidade nas unidades do parâmetro) e um **LFO** (forma — senoide, triângulo, dente de serra, quadrada, aleatória, deriva, rampa — velocidade ou tempo, atraso, ataque, quantidade, global: todas as notas num LFO só, ou cada uma com o seu). O gráfico o desenha se movendo; um • marca as abas que se movem. SOURCE → **+ Onda** coloca até mais três ondas sob a camada (forma, intervalo, ajuste fino, nível), todas sob seus envelopes e filtro. FILTER → **RESSONADOR**: um filtro pente afinado na nota (razão, semitons, ressonância, amortecimento). O cabeçalho do som tem **+ Camada** para uma camada com esquema próprio.
28140fa5|- **Canais de áudio**: + Canal → Canal de áudio (ou + Adicionar num canal vazio → Canal de áudio). Seus clipes são áudio, sem notas: **● Gravar** grava o microfone a partir do cursor enquanto a música toca (use fones), ou traga áudio do banco, de uma faixa do Kadavra ou de qualquer arquivo (Importar…); no Tracker, um lugar vazio do canal oferece + Áudio ali. Um clipe se move e muda de tamanho como um bloco. Na tela do canal: GAIN, PITCH, MODE — **fita** (velocidade própria; a altura a muda) ou **warp** (esticado no clipe: segue o tempo e a grade, altura à parte; FIT para 1–16 compassos), LENGTH enquanto dura, START no arquivo, fades, REVERSE, LOOP. Efeitos e automação como em qualquer canal.
5e82ebb9|- **Ratchets em qualquer nota**: RATCHET, ROLL PITCH e ROLL VELOCITY ficam na página NOTE (e no passo da grade de bateria).
5ddf729e|- **O que fazer** (atrás do ?) lista coisas a fazer ("alongar um som", "limpar ruído", "fazer um drone", "compor uma música") e abre o estúdio e o módulo que as fazem.
22e721ff|- **Processar** renderiza o módulo sobre a faixa (ou um trecho) e coloca o resultado no lugar (Desfazer o retira); **Prévia** toca um trecho curto.
7ff308cb|- **Importar/Exportar**: WAV, FLAC ou Opus; taxa de amostragem, dither, mono, tags e masterização em **Opções**; toda exportação renderizada é medida e lida de volta.
c892db9c|- **Cada lugar por si**: no Kadavra e no Lambda cada lugar é ouvido e visto no seu próprio tempo (1.5.1: sem M); os medidores ficam em **Medidores**.
e9a1d0a5|- **Privacidade**: o Kadavra não acessa a internet e não coleta nada; projetos e gravações ficam no celular.
0ae3a4da|## Mouton
c3184fc5|Alongamento espectral do tempo: Extreme (nuvens suaves, até 100x) ou Vocoder (ataques preservados, congelamento, espalhamento, altura).
3144e2be|### ALONGAMENTO
15ff8b0d|O modo, quanto o som fica mais longo e (Extreme) sua janela e semente ou (Vocoder) a altura.
8f4e9c9b|### VOCODER
9bd4e913|A análise do vocoder (tamanho de FFT, sobreposição, janela), o espalhamento e o congelamento espectral.
b1c5c1c1|### FATIAS (avançado)
b604dee9|Corta a entrada em fatias e as reordena antes de este módulo processá-la (um pré-estágio).
4b262dc1|### Controles
fbe8b9fe|- **ATAQUES**: Vocoder: os ataques são mantidos como estão em vez de serem espalhados pelo alongamento.
106a7694|- **FATOR**: Em quantas fatias a entrada é cortada antes do processamento (2 a 512); elas são reordenadas ao acaso (com semente).
47358db3|- **FFT**: Tamanho da análise do Vocoder: maior = altura mais precisa, pads mais suaves; menor = tempo mais nítido. Auto: conforme a taxa.
00fe1d85|- **CONGELAR**: Vocoder: segura o som em CONGELAR EM por esse tempo (0 = sem congelamento); o resto toca alongado.
d01c4911|- **CONGELAR EM**: Onde o congelamento espectral segura: 0 = o início, 1 = o fim do material.
7dbf3732|- **MODO**: Extreme: Paulstretch (nuvens suaves, qualquer duração). Vocoder: um vocoder de fase que preserva ataques, congelamento, espalhamento e altura.
06e708cd|- **SOBREPOSIÇÃO**: Sobreposição do Vocoder: 8× é mais suave em alongamentos longos, 4× é mais leve.
9a6c82a8|- **AFINAÇÃO**: Vocoder: muda a altura em semitons mantendo a duração.
c44bf98c|- **SEMENTE**: A semente aleatória: a mesma semente com os mesmos ajustes sempre dá o mesmo resultado; mude-a para uma nova variação.
d45965fc|- **FORMA**: Janela do Vocoder: Hann (padrão) ou Blackman-Harris (separa melhor parciais próximos).
d80cecf0|- **FATIAS**: Liga ou desliga o pré-estágio de fatias. Desligado: o módulo processa a entrada como ela é.
d118e6c9|- **ESPALHAMENTO**: Vocoder: espalha o espectro no tempo; mais alto = mais lavado, fantasmagórico.
f647d032|- **ALONGAMENTO**: Fator de duração, de 1x a 100x. 8x transforma 10 s em 80 s. A altura não muda; os ataques se dissolvem em textura.
9fcbded2|- **VARIAÇÃO**: Quanto as durações das fatias diferem: 0 = fatias iguais, 1 = durações variam até ±90%.
2d4867b0|- **JANELA**: Janela de análise, de 0,05 a 1 s. Janelas curtas mantêm mais ritmo mas soam granuladas; janelas longas dão drones suaves e borrados.
5dc71550|## Safo
e7c359db|Síntese granular avançada: milhares de grãos minúsculos lidos de uma faixa ou do microfone, offline (Processar) ou ao vivo (Ao vivo).
efc2075b|### GRANULAÇÃO
5d73b5f2|Os próprios grãos: seu tamanho, quantos por segundo, quão espalhados no tempo, no espaço e na altura.
9f9d6be7|### FORMA DE ONDA
7ae1b479|De onde na fonte os grãos são lidos: a região de loop, sua velocidade de leitura, o modo de leitura e a duração da saída.
c1f6a965|### ENV. (avançado)
4ac5e508|A forma do envelope de cada grão: como ele entra e sai.
72f37989|### FX (avançado)
e0d88d00|Efeitos depois dos grãos: efeitos Mágica, reverb e congelamento.
b43f6b5d|### FORMA (avançado)
e035d2de|Cada grão: seu próprio filtro, um nível aleatório, posições encaixadas em pontos, a chance de tocar.
cf1a1db5|### MOD. (avançado)
5ad0ae27|Um LFO e um envelope ao longo da duração, cada um movendo posição, altura, tamanho, densidade, pan ou filtro.
06d8fdfd|### CAMADA
380aae55|Uma segunda fonte misturada (outra faixa) e os presets do Safo: escolher, salvar, excluir.
e9531dfd|### TOCAR
2767b25f|Controles grandes para tocar ao vivo: um pad (na horizontal: onde lê; na vertical: altura) e CONGELAR.
f57ef487|### ENTRADA (avançado)
919d3d86|Ao vivo pelo microfone: qual a duração da janela granulada e quão atrás do áudio mais recente ela termina.
c94e34a8|- **QUANTIDADE**: Quanto do efeito Mágica é aplicado, de 0 a 1.
6455612a|- **VOLTAR**: Microfone: quão atrás do áudio mais recente a janela termina, de 0 a 600 s; mais de 1 min atrás exige uma gravação.
319d1913|- **CHANCE**: A chance de cada grão tocar: menor = texturas mais esparsas e quebradas.
fa695b61|- **DISPERSÃO DO CORTE**: A frequência do filtro de cada grão é movida ao acaso por até esse número de oitavas: uma nuvem cintilante e variada.
6598e4b5|- **CORTE**: A frequência do filtro dos grãos.
cede8f83|- **DECAIMENTO**: Fade exponencial ao longo de cada grão: 0 = nenhum, 1 = forte (grãos percussivos).
b216b330|- **EXCLUIR**: Exclui um dos seus presets.
23f20213|- **DENSIDADE**: Grãos iniciados por segundo, de 1 a 500 Hz. Valores baixos dão cliques ou notas separadas; valores altos, uma nuvem contínua.
fbf12d48|- **DESVIO**: Atraso aleatório no início de cada grão (0 a 1 do tempo entre grãos): 0 = pulso regular, 1 = espalhado.
876e7dea|- **FIM**: Fim da região de loop na fonte (tempo).
b70d2c3c|- **ENV.**: Envelope interno de cada grão: Hann (suave), triângulo, Gauss (macio e estreito) ou retângulo (bordas duras, cliques).
4c5c4f8c|- **CICLOS DO ENV.**: Quantas vezes o envelope se repete dentro de um grão: mais ciclos = um tremolo dentro do grão.
cd538a33|- **PROF. DO ENV.**: Quanto (e em que direção) o envelope move seu alvo (0 = desligado).
4e2025ce|- **FASE DO ENV.**: Onde o envelope do grão começa dentro do seu ciclo (0 a 1).
2577f02c|- **FORMA DO ENV.**: A forma do envelope: subindo, descendo, ou subindo e depois descendo.
2b438e17|- **ENV. PARA**: O que o envelope ao longo de toda a duração move (ao vivo ele se repete).
67e0afe5|- **FILTRO**: Cada grão passa pelo seu próprio filtro: passa-baixa (mais escuro), passa-alta (mais fino) ou passa-banda (uma faixa com altura definida).
0537e2c5|- **FOCO**: Modo PROB: quanto os grãos se concentram nas partes mais altas (posições sorteadas em proporção a nível^(3 x FOCO)).
1ba1a1fd|- **CONGELAR**: Ao vivo: segura o reverb e o material atuais enquanto toca.
7c676c70|- **CONGELAR EM**: Offline: congela o reverb nesta fração do resultado e depois o deixa soar ('desligado' = nunca).
682ac787|- **GLISS.**: Deslize de altura ao longo de cada grão, em semitons do início ao fim.
a74b94ad|- **GRÃOS**: Padrão rítmico: toca esse número de grãos e depois pula SILÊNCIO grãos.
ecda96f5|- **TAM. GRÃO**: Duração de cada grão, de 5 ms a 1 s. Grãos curtos zumbem e borram a altura; grãos longos mantêm a fonte reconhecível.
07dd5742|- **VARIAÇÃO**: Oscilação aleatória e rápida de altura por grão, até ± esse número de semitons.
4104916c|- **CAMADA**: Uma segunda fonte para Processar/Prévia: outra faixa com áudio, misturada pelo MIX DAS CAMADAS.
a3e1e28a|- **MIX DAS CAMADAS**: Uma segunda fonte (CAMADA: outra faixa) misturada, com semente própria (Processar/Prévia).
4c79ae96|- **AFINAÇÃO DA CAMADA**: A altura da segunda fonte, somada à AFINAÇÃO.
1a3ca691|- **DURAÇÃO**: Duração do resultado offline em segundos (Processar e Prévia).
b31674d3|- **PROF. DO LFO**: Quanto o LFO move seu alvo (0 = desligado). Aplicado quando cada grão começa: nunca dá clique.
fedca71c|- **TAXA DO LFO**: A velocidade do LFO.
5293fc32|- **LFO PARA**: O que o LFO move: posição de leitura, altura, tamanho do grão, densidade, pan ou o filtro do grão.
ba839998|- **ONDA DO LFO**: A onda do LFO: senoide, triângulo ou um nível aleatório por ciclo.
94c10732|- **LOOP**: Modo nuvem: o que acontece nas bordas do loop: volta ao início, vaivém, ou vaivém com os grãos lidos ao contrário na volta.
d89d58d3|- **DISPERSÃO DO NÍVEL**: O nível de cada grão é abaixado ao acaso em até esse tanto: nuvens irregulares e naturais.
5fe545c3|- **MÁGICA**: Um efeito nos grãos: chorus, tremolo, alargamento Haas, delay com fase ou vibrato.
4833673b|- **PANORAMA**: Posição esquerda/direita aleatória por grão: 0 = centralizado, 1 = totalmente espalhado.
e27805d5|- **AFINAÇÃO**: Transposição de cada grão em semitons, por reamostragem.
83c8cd48|- **PRESET**: Pontos de partida (nuvem, brilho, chuva, gagueira, pad congelado…) e os presets que você salvou; o loop e a duração ficam.
5b1573a2|- **QUANTIZAR**: Posições de leitura encaixadas nesse número de pontos do loop (0 = em qualquer lugar): grãos rítmicos e repetidos.
ffda2483|- **RAMPA**: Inclina o envelope do grão: negativo = ataque rápido e fade longo, positivo = crescimento lento e fim rápido.
931428d8|- **RESSON.**: A ressonância do filtro dos grãos.
11974120|- **REVERB**: Quantidade de reverb na nuvem de grãos, de 0 a 1.
9082b556|- **INVERTER**: Probabilidade de um grão ser lido ao contrário, de 0 a 1.
10124af1|- **LEITURA ALEAT.**: Deslocamento aleatório de onde cada grão lê, como fração do loop: 0 = segue o cursor, 1 = em qualquer ponto do loop.
e5cf9821|- **S&H**: Sample & hold: valores aleatórios (deslocamento de leitura, pan, altura) só são sorteados de novo a cada N grãos (1 = todo grão).
1c11b00f|- **SALVAR**: Salva os ajustes do Safo como um preset desta sessão (novo, ou substituindo um dos seus).
a5035023|- **SILÊNCIO**: Padrão rítmico: grãos pulados depois de cada grupo de GRÃOS. 0 = sem pausas.
5b303b91|- **SUAVE**: Filtro passa-baixa na saída (Hz); 'desligado' em 20 kHz. Suaviza nuvens de grãos ásperas ou com cliques.
c03556e8|- **FONTE**: De onde os grãos leem: CLOUD percorre o loop na VELOCIDADE; PROB favorece as partes altas (FOCO); FIELD deriva, movendo leitura e altura (TURB).
eb87938f|- **VELOCIDADE**: Modo nuvem: quão rápido a posição de leitura percorre o loop (1 = velocidade original, 0 = congelado, negativo = ao contrário).
b7affdb3|- **ABERTURA**: Deslocamento fixo e aleatório de altura por grão, até ± esse número de semitons (uma nuvem como um acorde).
7be466e0|- **INÍCIO**: Início da região de loop na fonte (tempo).
a376673f|- **TURB**: Modo FIELD: velocidade e turbulência do ponto que conduz a posição de leitura e a altura.
4a33a9af|- **JANELA**: Microfone: duração do áudio que os grãos leem, de 2 a 120 s. Acima de um minuto, precisa de uma gravação em andamento.
593fa5c0|## Charon
ea638533|Equalizador paramétrico: oito bandas (sinos, shelves, filtros de passagem, notch, tilt) desenhadas como uma curva, com analisador, M/S e L/R.
f3795102|### BANDA
080b6e97|A banda aberta: ligada, tipo, frequência, ganho, Q, inclinação, lado e solo. Arraste seu ponto na curva.
ad331ffd|### EQ
bb22e283|O equalizador inteiro: modo estéreo, saída, comparação A/B, presets, o analisador, redefinir.
3ea65873|- **A/B**: Alterna entre dois ajustes, A e B, para compará-los; o que não está sendo ouvido fica guardado.
d08e5e36|- **ANALISADOR**: O espectro atrás da curva: a faixa no cursor antes do Charon, depois dele, os dois ou desligado.
7ea7f920|- **SINO**: Sino (pico): realça ou atenua uma região em volta da sua frequência.
b888567c|- **REALCE**: Realce (+) ou corte (−) da banda 1, ±24 dB: sinos, shelves e tilt. Os filtros de passagem e o notch não têm.
130ed3fc|- **BP**: Passa-banda: mantém só uma região em volta da sua frequência.
58b4c046|- **COPIAR**: Copia o ajuste que está tocando para o outro (A para B, ou B para A).
c1ce2ef9|- **FREQ.**: Frequência da banda 1, de 20 Hz a 20 kHz: o centro de um sino, notch ou passa-banda; o ponto de virada de um shelf ou filtro de passagem.
eb6e7153|- **HI**: Shelf de agudos: realça ou atenua tudo acima da sua frequência.
ac8019b3|- **HP**: Passa-alta: remove o que está abaixo da sua frequência (12 a 48 dB por oitava).
0024387f|- **LO**: Shelf de graves: realça ou atenua tudo abaixo da sua frequência.
fcb3ef9b|- **LP**: Passa-baixa: remove o que está acima da sua frequência (12 a 48 dB por oitava).
"""

    private const val MANUAL_PT_2 = """
1b200a7a|- **MODO**: Estéreo: toda banda nos dois canais. Esquerda/Direita: bandas por canal. Mid/Side: bandas no centro (L+R) ou nas laterais (L−R).
06c0cb80|- **NOTCH**: Notch: remove uma região estreita (zumbido, um apito, uma ressonância).
fda7999e|- **LIGADO**: Banda 1 ligada ou desligada; desligada, não faz nada (seus ajustes ficam guardados).
3b674b71|- **SAÍDA**: Nível depois das bandas, ±24 dB: para igualar o volume antes e depois (A/B pelo ouvido, não pelo volume).
6ac9b22a|- **PK**: Sino (pico): realça ou atenua uma região em volta da sua frequência.
54889451|- **PRESET**: Pontos de partida (voz, corte de graves, ar, notch de zumbido, M/S…) e os presets que você salvou.
4324a72f|- **Q**: Largura da banda 1, de 0,1 a 18: baixo = largo e suave, alto = estreito (sinos, notch); em filtros de passagem, acima de 0,71 forma um pico ressonante.
1270783e|- **REDEFINIR**: Todas as bandas voltam ao padrão (plano), modo Estéreo, saída 0 dB.
e55dc738|- **SALVAR**: Salva o ajuste que está tocando como um preset desta sessão (novo, ou substituindo um dos seus).
d543855b|- **SIDE**: Nos modos Esquerda/Direita ou Mid/Side: a banda 1 age nos dois lados, só na esquerda (ou mid) ou só na direita (ou side).
9b0e5165|- **INCLINAÇÃO**: A inclinação da banda 1 como passa-alta ou passa-baixa: 12, 24, 36 ou 48 dB por oitava.
db0d9234|- **SOLO**: Ouça uma banda sozinha (sua região como passa-banda, ou o próprio filtro de passagem) para achar o que cortar. Processar ignora isso.
e73de0f2|- **INCLINAÇÃO**: Tilt: mais brilhante ou mais escuro, girando o espectro inteiro em torno da sua frequência.
88310cc6|- **TIPO**: A forma da banda 1: sino, shelf de graves ou agudos, passa-alta ou passa-baixa, passa-banda, notch ou tilt (inclina o espectro inteiro em torno da sua frequência).
12d13631|## Wagner
7d7953cc|Reverb: salas (sala, hall, plate, câmara, catedral, ambiência) ou convolução com uma resposta ao impulso em WAV.
cb711ddd|### ESPAÇO
f1048ced|O modo, a sala, seu decaimento, tamanho, pré-delay, difusão, modulação, largura e mix.
ff1a3101|### COR
eb8d9db3|Reflexões iniciais, decaimento de graves e agudos, amortecimento, ducking, congelamento e inversão.
988f014b|### IR
96a7827a|Convolução: importe uma resposta ao impulso em WAV, apare, normalize ou inverta.
d43aa4c2|- **AMORTECIMENTO**: Absorção dos agudos, de 0 a 0,95: mais alto = paredes mais escuras e macias.
297cc61b|- **DIFUSÃO**: Difusão do som inicial, de 0 a 1: baixa = ecos distintos, alta = um véu liso.
b98bba25|- **DUCKING**: Abaixa o reverb enquanto o som seco está alto e o deixa florescer nas pausas: palavras e ataques mais claros.
b374f9ff|- **REFL. INICIAIS**: Reflexões iniciais contra o reverb tardio: 0 = só a cauda, 1 = só as primeiras reflexões (proximidade, as paredes da sala).
d71ea7fd|- **CONGELAR**: Segura o reverb como está, sem fim; o que chega depois não entra mais. Um pad a partir de qualquer momento.
28afa8a6|- **DECAIM. AGUDOS**: Quanto tempo os agudos soam em relação ao tempo de decaimento: abaixo de ×1 a cauda escurece enquanto some (acima de 3 kHz), como em salas reais.
a29d4aa0|- **IMPORTAR**: Escolhe um WAV como resposta ao impulso (copiado para o projeto); o modo passa para Convolução.
d8a1bc3c|- **DURAÇÃO DO IR**: Usa só esse tanto da resposta ao impulso (desligado = tudo, até 20 s): uma cauda mais curta.
16321f9f|- **IR INVERTIDO**: Toca a resposta ao impulso ao contrário: o espaço cresce em vez de morrer.
ce385702|- **INÍCIO DO IR**: Pula o começo da resposta ao impulso (o silêncio antes dela, ou o som direto).
876cbbac|- **DECAIM. GRAVES**: Quanto tempo os graves soam em relação ao tempo de decaimento: ×2 = o dobro abaixo de 200 Hz (quente), ×0,5 = metade (seco).
4477999c|- **MIX**: Equilíbrio entre som seco e processado, de 0 a 1.
d722ada8|- **MOD.**: Modulação lenta das linhas de atraso, de 0 a 1: tira o zumbido metálico e acrescenta um brilho parecido com chorus.
bc8b994d|- **MODO**: Algorítmico (as salas) ou Convolução: o som de um espaço ou aparelho real a partir de uma resposta ao impulso em WAV.
2a40904c|- **NORMALIZAR**: Leva a resposta ao impulso a uma energia padrão, para que o volume não dependa de como ela foi gravada.
bc43655e|- **PRÉ-DLY**: Intervalo antes de o reverb começar, de 0 a 250 ms (separa o som seco da sala).
d344e049|- **INVERTER**: Reverb invertido (só em Processar): a cauda cresce até cada som em vez de vir depois dele.
c06ba83c|- **SALA**: A sala: seus atrasos e reflexões iniciais. Escolher uma também define o decaimento, tamanho, pré-delay e o resto que ela sugere.
b28737a7|- **RT60**: Tempo de decaimento: segundos para o reverb cair 60 dB, de 0,1 a 30 s.
2ad85713|- **TAMANHO**: Tamanho da sala, de 0,3 a 3: escala as durações dos atrasos (maior = mais espaçoso e com densidade de ecos mais lenta).
a1f2aac5|- **CAUDA**: Tempo extra acrescentado depois da entrada para o reverb terminar de soar, de 0 a 30 s.
2c530e2a|- **LARGURA**: Largura estéreo do reverb, de 0 (mono) a 1.
0e999bf6|## Heisenberg
c8b50b95|Delay e distorção num só: ecos que podem ser filtrados e mudar de altura a cada repetição, mais saturação, dobra de onda e redução de bits.
50995c7c|### DELAY
9fe26897|Os ecos: tempo (livre ou sincronizado ao andamento), feedback por lado, mix, pingue-pongue, taps.
1af9ee07|### LOOP
bbe30979|O que acontece a cada repetição: filtros, altura, saturação, oscilação; congelamento; a cauda.
3ada231e|### DIST.
c81e36fa|Distorção: forma, drive, mix, nível, o bit crusher e superamostragem 2x/4x.
bd2639d6|- **BITS**: Resolução do bit crusher, de 1 a 16 bits (menos = mais áspero).
9af4f2f3|- **BPM**: O andamento que os delays sincronizados seguem (o da sessão, definido na hora de rodar).
ef742271|- **DRIVE**: Com que força o sinal é empurrado para a curva, de 0 a 1.
94d434b2|- **DRIVE DO FB**: Saturação dentro do loop: cada repetição um pouco mais suja e arredondada.
ede45d0a|- **FB AGUDOS**: Filtro passa-alta no loop de eco (20 Hz a 2 kHz, 'desligado' em 20 Hz): cada repetição fica mais fina.
ce26c5f2|- **FB GRAVES**: Filtro passa-baixa no loop de eco (200 Hz a 20 kHz, 'desligado' em 20 kHz): cada repetição fica mais escura.
90c60836|- **FEEDBACK**: Quanto de cada eco volta: 0 = um único eco, 0,95 = rastros muito longos.
09fad644|- **FEEDBACK D**: O feedback do lado direito quando VINCULAR está desligado: repetições que duram mais de um lado.
a6b738fc|- **LEVADA**: Com SYNC: normal, pontuado (×1,5) ou tercina (×2/3).
16ef66a7|- **CONGELAR**: Segura o que está no delay e repete sem fim; a entrada para de entrar.
4f9110bc|- **NÍVEL**: Nível de saída depois da distorção, de -24 a +12 dB.
e22c0879|- **VINCULAR**: Ligado: os dois lados repetem com FEEDBACK. Desligado: o lado direito tem sua própria quantidade (FEEDBACK D).
4d61c835|- **MIX**: Equilíbrio entre seco e ecos, de 0 a 1.
cfb0abd0|- **PROF. DA MOD.**: Faz o tempo do delay oscilar até esse tanto: repetições como chorus ou fita.
f71ba03c|- **TAXA DA MOD.**: A velocidade com que a PROF. DA MOD. faz o tempo oscilar.
cbd78e06|- **ORDEM**: Se a distorção vem antes (pré) ou depois (pós) do delay.
5574ee19|- **PING**: Pingue-pongue: os ecos alternam entre esquerda e direita.
91e583fd|- **QUALIDADE**: Roda a distorção a 2× ou 4× a taxa: HARD e FOLD deixam de gerar aliasing áspero. Um pouco mais de CPU.
c5ee89b6|- **TAXA**: Retenção de amostras do bit crusher, de 1 a 64 (mais alto = taxa de amostragem efetiva menor).
346c8aa1|- **FORMA**: Curva da distorção: clip suave, clip duro, assimétrica, dobra de onda ou redução de bits. Ainda sem superamostragem: duro, dobra e redução geram aliasing.
2d4f039f|- **DESLOCAR**: Mudança de altura aplicada de novo a cada repetição, de -12 a +12 semitons (espirais que sobem ou descem).
b6a31242|- **SYNC**: O delay como valor de nota no andamento da sessão (1/4 = um tempo). Livre: TEMPO em ms.
e2e63e62|- **CAUDA**: Tempo extra acrescentado depois da entrada para os ecos terminarem de soar, de 0 a 10 s.
36ccd732|- **TAPS**: De 1 a 4 ecos espalhados por igual no tempo, alternando lados, os últimos mais altos: padrões rítmicos.
d344d8cb|- **TEMPO**: Tempo entre ecos, de 1 a 2000 ms.
ff74207b|## Guglielmo
acc79453|Gerador de ruído e drones (não precisa de áudio): um banco de filtros ressonantes, uma parede de micro-osciladores, caos e feedback.
63c64c93|### BANCO
1133c353|O banco ressonante: o ruído ressoa nos parciais de uma nota fundamental.
a8531c1f|### PAREDE
b25014da|Uma parede de osciladores levemente desafinados em volta dos harmônicos.
224a6e30|### CAOS (avançado)
40d5637c|Um movimento caótico das alturas (Lorenz, Rössler, Hénon, logístico), passeios aleatórios, um loop de feedback.
0825730f|### BATIDA
007cc859|Cordas percutidas, sinos ou barras de metal sobre o drone: o que golpeia, com que frequência, quanto tempo soam.
145e870c|### SAÍDA
384b4e44|Duração, largura estéreo, nível, fades e semente do resultado.
e329438f|- **BRILHANTE**: Mais brilhante: os parciais agudos duram mais e soam mais alto.
16dfc229|- **CAOS**: Quanto o atrator de Lorenz entorta as alturas, de 0 a 1 (até cerca de ±3 semitons).
273f7de3|- **COR**: Cor desse ruído, de 0 = branco (brilhante) a 1 = marrom (escuro).
e4950aa4|- **COR**: A cor do ruído: branco (plano), rosa (−3 dB/oit.), marrom (−6), azul (+3), violeta (+6); Mistura = a mescla de COR como antes.
ae795fb4|- **CONTAGEM**: Número de micro-osciladores na parede, de 0 a 128.
1a1e99f4|- **EXCITADOR**: O que os golpeia: um dedilhado (seco), um sopro de ruído (soprado) ou uma baqueta (macia).
fd798f77|- **FADE**: Fade de entrada e de saída, em segundos.
1cb5fbe4|- **FEEDBACK**: Um loop de feedback cruzado que satura, de 0 a 1: acrescenta uivo e aspereza.
c4778422|- **BATIDAS**: Mais ou menos quantas batidas por segundo (espaçadas ao acaso).
6fb09a89|- **DURAÇÃO**: Duração do resultado em segundos.
3d8b4138|- **NÍVEL**: Nível da parede de micro-osciladores, de 0 a 1.
98af5eb2|- **MODOS**: Quantos parciais da fundamental ressoam, de 1 a 16.
b0afe9de|- **RUÍDO**: Nível do ruído que excita o banco, de 0 a 1.
30c4eda2|- **Q**: Ressonância do banco, de 5 a 1000: mais alto = tons mais puros, mais assobiados.
cf43b9fa|- **TAXA**: Velocidade do movimento caótico, de 0,01 a 10 (1 = velocidade natural).
4fd8da1b|- **RUÍDO BRUTO**: O ruído colorido direto na saída (não só pelo banco ressonante).
3ba53cab|- **VIBRAÇÃO**: Quanto tempo cada batida soa, em segundos (até −60 dB).
6c764736|- **TÔNICA**: Fundamental do drone, de 20 a 2000 Hz.
bbc4c41d|- **ABERTURA**: Desafinação dos osciladores da parede, até esse número de cents (batimento, espessura).
61a0c4b5|- **ALONGAMENTO**: Inarmonicidade, de 0 a 1: 0 = harmônicos puros, mais alto = parciais alongados, como de sino.
e5f6edb1|- **BATIDA**: Ressonadores percutidos sobre o drone: uma corda dedilhada, um sino ou uma barra de metal, na TÔNICA e nos seus harmônicos.
a9464042|- **NÍVEL DA BATIDA**: O nível das batidas.
6765b6fa|- **SISTEMA**: O sistema caótico que entorta o banco: Lorenz, Rössler (espirais lentas), Hénon ou o mapa logístico (mais saltitante).
8a8fa2e8|- **PASSEIO**: Cada parcial deriva num passeio aleatório lento (browniano), até ±2 semitons: um drone vivo e instável.
837c4aa7|- **LARGURA**: Largura estéreo, de 0 a 1.
c825dbc0|## Velazquez
7b9b29e1|Transforma uma imagem em som (não precisa de áudio). Quatro modos leem luz, cor e contraste como altura, volume, ritmo e espaço.
273ed8b8|### IMAGEM
5fec040f|Como a imagem é lida: o modo, a direção, a duração, a resposta à luminosidade e a semente.
3ae2c786|### MAPA (avançado)
05f777d3|Qual característica da imagem conduz o volume, o pan, os eventos e o peso da cor; com que detalhe ela é lida.
9925d516|### GRÃO
dac6fa5b|Modo GRAIN: a nuvem de grãos moldada pela imagem.
f81f0dd5|### PASSO
cbc9f841|Modo STEP: a imagem como sequenciador de passos.
0d5f8363|### HARMONIA
9d7fd12a|Modo HARMONY: as cores de uma janela que percorre a imagem, tocadas como acorde.
517f9dbc|### AFINAÇÃO (avançado)
10fe3723|O eixo da altura: frequência mais grave e mais aguda, linhas, tipo de eixo, tônica e oitavas.
85643135|### SOM (avançado)
3b1c84f0|Largura estéreo, harmônicos, nível e fades.
58ad589c|- **EIXO**: LOG: passos musicais iguais entre as linhas. LIN: passos iguais em Hz.
77536ced|- **BPM**: Andamento dos passos.
1db4b36d|- **COR A PARTIR DE**: O que define a duração do grão no GRAIN, a duração da nota no STEP e o peso no HARMONY: a saturação, como antes.
30cb2d6c|- **DENSIDADE**: Quantidade de grãos por segundo para uma coluna bem iluminada.
c9a388c2|- **DESAFINAÇÃO**: Desafinação entre os dois osciladores de cada nota, em cents (um chorus).
f77690be|- **BORDAS**: Quanto o contraste local (bordas, textura) acrescenta grãos, de 0 a 4.
25c64807|- **EVENTOS A PARTIR DE**: GRAIN: o que acrescenta grãos além do nível: as bordas, como antes, ou outra característica.
92244f64|- **GAMA**: Resposta à luminosidade, de 0,25 a 4: acima de 1 só as partes mais claras soam; abaixo de 1 os meios-tons aparecem.
ced0809a|- **GATE**: Luminosidade que uma célula precisa para tocar uma nota, de 0 a 1.
ac288222|- **GLIDE**: Com que suavidade o acorde muda, em segundos.
ebcc451c|- **GRÃO**: Duração básica do grão (ms); cores vivas fazem grãos mais curtos, cinzas mais longos.
76351688|- **AGUDOS**: A altura mais aguda (linha de cima), em Hz.
50e8ba1f|- **HUMANO**: Deslocamento aleatório no tempo de cada nota, até 10 ms.
21a22ba8|- **INVERTER**: O escuro vira som forte e o claro vira silêncio.
c9a8204b|- **VARIAÇÃO**: Desafinação aleatória de cada grão, em cents.
c740048f|- **DURAÇÃO**: Duração do resultado, de 1 a 300 s; a imagem é esticada sobre ela (o STEP repete seu padrão).
82cb99da|- **NÍVEL**: Nível de saída em dB.
5ba71719|- **NÍVEL A PARTIR DE**: Qual característica da imagem gera o volume (e as notas do STEP): a luminosidade, como antes, ou a cor, as bordas…
ddb566b8|- **GRAVES**: A altura mais grave (linha de baixo), em Hz.
e50d1635|- **MODO**: SPECTRAL: a imagem como espectrograma. GRAIN: nuvem de grãos. STEP: sequenciador de passos. HARMONY: cores como acorde.
11f7e904|- **OITAVAS**: Extensão do STEP e do HARMONY em oitavas, de 1 a 6.
5661605d|- **PAN A PARTIR DE**: O que posiciona cada som entre esquerda e direita: o padrão do modo (cor; STEP: altura), luminosidade, temperatura (vermelho−azul)…
231245be|- **POR TEMPO**: Passos por tempo: 4 = semicolcheias.
fae1557a|- **RESOLUÇÃO**: Quantas colunas de tempo são lidas da imagem: menos = mais suave e grosseiro; auto = conforme o modo.
8dfeb6d0|- **TÔNICA**: Nota fundamental do STEP e do HARMONY, em Hz.
34108387|- **LINHAS**: Em quantas linhas de altura a imagem é dividida, de 4 a 128.
ced7315e|- **ESCALA**: As notas a que as linhas correspondem: cromática, maior, menor, pentatônica ou de tons inteiros.
20cb490b|- **VARREDURA**: Direção de leitura do tempo: da esquerda para a direita, da direita para a esquerda, de cima para baixo ou de baixo para cima.
890476f9|- **PASSOS**: Em quantas colunas (passos) a imagem é cortada, de 2 a 64.
b605578c|- **SWING**: Atrasa cada segundo passo nessa fração de um passo.
fcef6e66|- **TIMBRE**: Acrescenta o 2º e o 3º harmônicos às senoides puras, de 0 a 1.
a2553d94|- **VOZES**: Quantas notas do acorde soam ao mesmo tempo, de 1 a 12.
bfc3ecfe|- **LARGURA**: O quanto as cores espalham o som no estéreo, de 0 (mono) a 1.
2110a1d9|- **JANELA**: Largura da janela que percorre a imagem, como fração da largura dela.
b73401aa|## Field
f97e7480|O campo matemático de uma semente, ouvido e visto (não precisa de áudio): livre e deslizante, ou no tempo, na grade.
b9f699bf|### FIELD
2d48039d|A semente, o tipo de campo, a voz que o lê e o nível.
d4326bac|### TEMPO
e8e12993|Livre (uma duração em segundos) ou no andamento: compassos, passos, andamento e fórmula de compasso.
0c6cb846|- **COMPASSOS**: No andamento: quantos compassos dura, de 1 a 256.
13efc23f|- **TEMPOS**: No andamento: tempos por compasso, de 1 a 32; 0 = a fórmula de compasso do projeto.
0f0185ba|- **BPM**: No andamento: batidas por minuto, de 20 a 400; projeto = o andamento do projeto.
6706bb02|- **FAMÍLIA**: O tipo de campo: o da própria semente, ou fractal, espiral, grade, interferência, caótico, híbrido.
ee3c57d4|- **DURAÇÃO**: Livre: sua duração, de 1 a 600 s; da semente = a da própria semente (30 a 180 s).
d32dcd46|- **NÍVEL**: Nível de saída do resultado, em dB.
c8439ccd|- **PASSO**: No andamento: contínuo, ou lido e tocado a cada semínima, colcheia, tercina de colcheia ou semicolcheia.
62460b60|- **TEMPO**: Livre: dura a DURAÇÃO e desliza. Andamento: dura os COMPASSOS no andamento e cai na grade.
785e948d|- **VOZ**: Harmônica: uma voz e seus harmônicos. Conjunto: fundamental, parciais, sub e ruído granulado. Ou a da semente.
d3f92695|## Biology
452f97eb|Cultiva um organismo sonoro sobre a faixa selecionada: grãos, criaturas ressonantes e uma nuvem de ecos que a escutam.
1802b539|### CRESCIMENTO
f2c53956|Quanto organismo, quanto do original por baixo dele, e a semente.
137c3b76|### PERCURSO
abe9d7ee|Sua força no início e no fim do áudio, e a curva entre elas.
ce7e9b78|- **NO FIM**: Sua força no fim do áudio, de 0 a 1.
37284a0c|- **NO INÍCIO**: A força do organismo no início do áudio, de 0 a 1.
fda72352|- **CURVA**: Como ele vai de uma força à outra: abaixo de 1, cedo; acima de 1, tarde.
07e576ee|- **DENSIDADE**: Quanto do organismo cresce: grãos, criaturas e ecos, de 0 a 1.
8af6f116|- **ORIGINAL**: Quanto do áudio original fica por baixo do organismo, de 0 a 1.
99d754f6|## Slicer
012c1571|Corta a faixa selecionada em fatias (iguais, nos ataques, nos silêncios, na grade do tempo ou à mão), edita e as rearranja. A faixa não é alterada.
1d447e68|### CORTAR
fb60add2|Onde caem os cortes, as divisões, e como as fatias são reordenadas e invertidas.
dfada442|### FATIA
0be41e4c|Uma fatia por vez (toque nela na onda): nível, mudo, inverter, excluir, repetir; exportar todas as fatias como arquivos.
e1923543|### UNIÕES
5b68f7a0|Como as fatias são unidas: crossfade e sua curva, microfades, intervalo e se as fatias silenciosas são mantidas.
3619f281|### ESPAÇO (avançado)
331ef3a3|Silêncios aleatórios entre as fatias, e fatias que se sobrepõem à seguinte e soam juntas.
b1dcea1d|### VARIAR (avançado)
75a64999|Altura aleatória (em semitons, mantendo a duração) e velocidade aleatória (mantendo a altura) para algumas fatias.
cfda0965|- **LIMPAR**: Remove todas as edições por fatia (nível, mudo, inverter, excluir, repetir).
b8145ccc|- **LIMPAR CORTES**: Remove todos os cortes feitos à mão (MANUAL passa a tocar a faixa como uma fatia só).
a3d44b61|- **EXCLUIR**: Esta fatia fica de fora do resultado e da exportação.
dd12c599|- **DIVIDIR**: Cada fatia é cortada de novo nesse número de partes iguais (1 = como encontrada): rolls e gagueiras a partir das batidas.
56afec1e|- **EXPORTAR**: Salva cada fatia como um WAV próprio numa pasta que você escolhe, em ordem, com seu nível e inversão; fatias não mexidas ficam exatas.
338ee30c|- **INVERTER**: Esta fatia sempre toca ao contrário (independente do sorteio de INVERTER).
942679ca|- **INTERVALO**: Silêncio inserido entre as fatias, de 0 a 2000 ms (com intervalo, o crossfade vira fade in/out).
2aee53ed|- **GRADE**: GRID: uma fatia por passo no andamento da sessão, desde o início do áudio (compassos ou partes de um tempo).
c59e93fc|- **NÍVEL**: O nível desta fatia, de −48 a +12 dB.
bc5de88a|- **MICROFADE**: Um fade curto em cada borda de fatia, também nas fatias exportadas: sem cliques nos cortes secos (0 = as amostras exatas).
948ed872|- **SILÊNCIO MÍN.**: SILENCE: o menor trecho quieto que separa dois sons; pausas menores ficam dentro de uma fatia.
e44e62de|- **MODO**: Onde caem os cortes: fatias iguais, nos ataques, em volta dos silêncios, na grade do andamento ou à mão (toque longo na onda).
bf1ed057|- **MUDO**: Esta fatia mantém seu lugar, mas fica em silêncio.
48f4a0f8|- **ORDEM**: ORIG mantém a ordem, SHUFFLE embaralha (com semente), BACKWARD toca as fatias da última para a primeira.
345cbeef|- **SOBREPOSIÇÃO**: Chance de uma fatia se sobrepor à seguinte: a próxima começa antes desta terminar e as duas soam juntas.
c6297f46|- **DURAÇÃO SOBREP.**: Por quanto tempo as duas fatias soam juntas, de 1 a 4000 ms.
2ce30cf1|- **LIMITE SOBREP.**: O máximo da fatia mais curta que uma sobreposição pode cobrir, de 5% a 100%, para que fatias curtas não sejam engolidas.
7d66492c|- **AFINAÇÃO**: Chance de uma fatia ser transposta (a duração é mantida).
3fdfa7be|- **AFINAÇÃO ALTA**: Maior transposição, em semitons (-24 a +24). Cada fatia escolhida recebe um número inteiro de semitons entre o mínimo e o máximo.
1c6a124c|- **AFINAÇÃO BAIXA**: Menor transposição, em semitons (-24 a +24).
f271adf9|- **REPETIR**: Esta fatia toca esse número de vezes a mais, uma depois da outra (antes de qualquer reordenação).
ab4f60c7|- **INVERTER**: Chance de cada fatia tocar ao contrário.
ea02fffc|- **SENS.**: ONSETS: quão pequeno pode ser um ataque e ainda cortar. Baixo = só batidas fortes, alto = qualquer mudança pequena.
7f24648d|- **FORMA**: A curva do crossfade: potência igual (padrão), linear ou curva em S (as duas mantêm o nível do material que continua).
61bdcf53|- **DURAÇÃO SILÊNCIO**: Duração desses silêncios, de 1 a 4000 ms.
292c0c1a|- **VAR. SILÊNCIO**: Quanto cada silêncio é encurtado ao acaso: 0% = sempre a DURAÇÃO SILÊNCIO, 100% = qualquer valor de 0 até ela.
0729dd2b|- **SILÊNCIO**: Chance de um silêncio depois de cada fatia (além do INTERVALO).
3a3a8396|- **MUDO**: KEEP mantém todas as fatias; DROP descarta as fatias mais baixas que o LIMIAR.
da251869|- **VAR. TAMANHO**: Quanto as durações das fatias diferem: 0% = iguais, 100% = variam até ±90%.
40506122|- **FATIA**: A fatia em edição, pelo seu número no corte (ou toque nela na onda).
346c0243|- **FATIAS**: Em quantas fatias a faixa é cortada, de 2 a 512.
c46dfd58|- **VELOCIDADE**: Chance de uma fatia tocar mais rápido ou mais devagar (a altura é mantida).
d98957f3|- **QTD. VELOCIDADE**: Até onde a velocidade pode ir: 50% = 0,5x a 2x, 100% = 0,25x a 4x.
a35dff0f|- **TEMPO**: O andamento e a fórmula de compasso da sessão que a GRADE segue (mude nas configurações do projeto).
990271e7|- **LIMIAR**: Nível abaixo do qual uma fatia conta como silenciosa, em dB RMS.
8065aec6|- **CROSSFADE**: Crossfade de potência igual em cada junção, de 0 a 200 ms (0 = cortes secos).
07a8d3ab|## Merge
8014c9b7|Mescla até sete faixas, fatia por fatia, num som novo: A é a faixa selecionada, B a G são escolhidas aqui. Uma sequência de cortes, nunca uma soma.
e2ed784f|### FONTES
09be1dec|A e B, a parte de B, em quantas fatias cada uma é cortada, quantos pedaços; ADICIONAR traz mais faixas.
f81b4214|### MIX
c617530f|Uma fonte por vez (SRC): seu nível, posição e chance de soar; de C a G também faixa, peso e fatias.
172a4f7f|### ORDEM
cfdc2070|Como as fontes se alternam, se embaralham e se invertem.
9f28b782|### TRANSIÇÕES
0a415931|Crossfade e sua curva, intervalo, o envelope de cada pedaço e a duração do resultado.
f48940b1|- **A**: Fonte A: a faixa selecionada (selecione outra faixa para trocá-la).
86cded13|- **ADICIONAR**: Adiciona outra faixa com áudio como fonte (C, D… até sete no total) e a mostra em MIX.
5d01f746|- **B**: Fonte B: toque para passar pelas outras faixas que têm áudio.
c137a9ca|- **PARTE DE B**: Parte dos pedaços tirada de B: 0% = só A, 100% = só B.
395466f5|- **CHANCE**: A chance de cada pedaço desta fonte soar; os outros mantêm seu lugar em silêncio.
58107a2e|- **CHANCE A**: A chance de cada pedaço de A soar; os outros mantêm seu lugar em silêncio (com semente): padrões quebrados e esparsos.
4007c862|- **CHANCE B**: A chance de cada pedaço de B soar; os outros mantêm seu lugar em silêncio (com semente).
376138bd|- **PROF. DO ENV.**: O quanto o ENVELOPE afunda: 100% a partir do silêncio, 50% só até a metade.
93d5a5f8|- **ENVELOPE**: O nível de cada pedaço ao longo da sua duração: plano, crescendo, decaindo ou em arco. Molda cada transição.
a9a3d8d1|- **INTERVALO**: Silêncio entre os pedaços, de 0 a 2000 ms.
1a30f469|- **NÍVEL**: O nível desta fonte no resultado.
9b1e7eb2|- **NÍVEL A**: O nível de A no resultado (só nos pedaços dela).
18aee86e|- **NÍVEL B**: O nível de B no resultado (só nos pedaços dela).
fca61a14|- **PAN**: Onde os pedaços desta fonte ficam entre esquerda e direita (um resultado estéreo).
f58f2f06|- **PAN A**: Onde os pedaços de A ficam entre esquerda e direita (um resultado estéreo).
5c2af51f|- **PAN B**: Onde os pedaços de B ficam entre esquerda e direita (um resultado estéreo).
c734c87c|- **PADRÃO**: ALT intercala A e B por igual, RANDOM escolhe ao acaso, A>B põe A primeiro, B>A põe B primeiro.
9505ce63|- **PEDAÇOS**: Quantas fatias o resultado tem, de 2 a 1024 (as fontes se repetem se preciso).
df5e9029|- **REMOVER**: Tira esta fonte da mescla (a faixa não é alterada).
cc227749|- **INVERTER**: Chance de cada pedaço tocar ao contrário.
0bac5bc9|- **FORMA**: A curva do crossfade entre os pedaços: potência igual (padrão), linear ou curva em S.
b439c87b|- **EMBARALHAR**: NONE mantém a ordem de cada fonte, EACH embaralha cada fonte separadamente, ALL embaralha todos os pedaços juntos.
aef422da|- **VAR. TAMANHO**: Quanto as durações das fatias diferem dentro de cada fonte.
a9ec92d7|- **FATIAS**: Em quantas fatias esta fonte é cortada.
5161ebeb|- **FATIAS A**: Em quantas fatias A é cortada, de 2 a 256.
36b43c56|- **FATIAS B**: Em quantas fatias B é cortada, de 2 a 256.
b3bb8332|- **FONTE**: Qual fonte o MIX mostra: toque para passar por A, B, C…
36523a24|- **SYNC**: FREE: PEDAÇOS pedaços. A, LONGEST, SHORTEST: tão longo quanto essa fonte; pedaços são acrescentados até alcançá-la.
f1e38932|- **FAIXA**: A faixa que esta fonte lê: toque para ir à próxima faixa livre com áudio.
088f559b|- **PESO**: Com que frequência esta fonte é usada, na escala de A (1 − PARTE DE B) e B (PARTE DE B).
fb1ad0dd|- **CROSSFADE**: Crossfade de potência igual em cada junção, de 0 a 200 ms.
280284ab|## Twilight
81976f84|Edição precisa e restauração da faixa selecionada. Selecione na linha do tempo (toque longo e arraste); Processar aplica a operação escolhida.
3a932df3|### EDITAR
1e5d292a|Seleção, área de transferência, arranjo e colagem, tudo em regiões: exato até a amostra, desfeito na hora.
78e910f4|### NÍVEL
f64eaf25|Ganho, normalização, fade in e fade out com suas durações e curvas, envelopes, DC, soft clip, medição.
59c74c70|### DINÂMICA
c185f361|Gate, expansor, compressor e limitador de true peak sobre a seleção.
766351cd|Andamento mantendo a altura, altura mantendo a duração, velocidade de fita, encaixar numa duração, de BPM para BPM.
b7673242|### RESTAURAR
051f73e4|Redução de ruído, remoção de zumbido, de cliques, de estalos e de clipping, rumble, limpeza de voz e silêncios.
8ebd98d4|### ANÁLISE
c4542c26|Como a linha do tempo mostra a faixa (onda, espectrograma, espectro), medição e o mapa antes/depois.
d3a2f91f|### CANAIS (avançado)
08260f36|Trocar, mono, um lado só, polaridade, balanço, separar em faixas, arquivos mono e estéreo.
aed0fcd5|### MARCAS (avançado)
186fdd67|Marcadores: adicionar, ir de um a outro, remover; ataques e tempos encontrados no áudio.
46a941d1|### HISTÓRICO (avançado)
324c99dd|Cada passo que pode ser desfeito, do mais recente ao mais antigo: volte a qualquer um deles.
9ef08406|- **+ MARCADOR**: Um marcador no cursor.
cb2489db|- **TUDO**: Seleciona a faixa inteira.
47192ed9|- **ANALISAR**: Espectro médio da seleção e sua frequência mais forte (mostrado na visualização Espectro).
0b76c88d|- **ATAQUES**: Um marcador em cada ataque encontrado na seleção (ou na faixa).
76e7057a|- **MAPA B/A**: Mostra ou esconde o pequeno mapa antes/depois no canto inferior direito da linha do tempo.
c7e0871d|- **VOLTAR**: Volta para antes deste passo (ele e tudo o que veio depois são desfeitos).
2a8cf5ab|- **TEMPOS**: Mede o andamento do áudio, marca os tempos e coloca o andamento em FROM de BPM → BPM.
9c6f705d|- **CANAIS**: Canais em que as operações de renderização e a polaridade agem: os dois, só o esquerdo ou só o direito.
1957a6c0|- **LIMPAR**: Remove a seleção.
be000995|- **LIMPAR ENV.**: Remove os envelopes de volume das regiões que a seleção toca.
af93c694|- **LIMPAR MARCAS**: Remove todos os marcadores.
de1666da|- **COPIAR**: Guarda a seleção na área de transferência (nenhum áudio é copiado: as regiões apontam para os mesmos arquivos).
1983cd56|- **RECORTAR**: Mantém só a seleção, da faixa inteira.
922b0430|- **CORTAR**: Remove a seleção e a guarda na área de transferência.
9acd70b5|- **EXCL. MARCA**: Remove o marcador mais próximo do cursor.
08f78cfe|- **EXCLUIR**: Remove a seleção; com ripple, o que vem depois fecha o buraco.
64ec1be3|- **DUPL.**: Coloca uma cópia da seleção logo depois dela.
a77fa3dc|- **BORDA ENTRADA**: Leva o início da região mais próxima do cursor até o cursor.
b87265d6|- **BORDA SAÍDA**: Leva o fim da região mais próxima do cursor até o cursor.
4b21179f|- **FIM**: Fim da seleção em segundos: digite, ou ajuste de 10 em 10 ms.
b1817674|- **ESQUECER**: Esquece o perfil; a redução de ruído passa a estimá-lo pelos trechos mais quietos.
58d190ed|- **INSERIR**: Insere, no início da seleção, um silêncio tão longo quanto ela.
68a72baa|- **UNIR**: Une regiões que continuam uma à outra; as demais são renderizadas num único arquivo.
78f63a8d|- **SÓ E**: O lado esquerdo nos dois.
d1e29a94|- **APRENDER**: Aprende o perfil do ruído a partir da seleção: selecione uma pausa que tenha só o ruído.
f9762bf0|- **DURAÇÃO**: Duração da seleção em segundos (o início fica).
f7318fd0|- **LOOP**: Põe os marcadores de loop na seleção e liga o loop.
13f6051f|- **MARCAR**: Um marcador em cada silêncio encontrado com os ajustes de SILÊNCIOS.
0148eb7b|- **MARCAR ▶**: Leva o cursor ao próximo marcador.
7de776f9|- **IGUALAR**: O A/B toca o original no volume do resultado (comparação justa), ou como ele é.
802ce5bb|- **MEDIR**: Pico, true peak, RMS, DC, loudness (LUFS) e amostras clipadas da seleção.
15c7e801|- **MONO**: Esquerdo e direito em média, nos dois lados.
95147768|- **MOVER**: Move a seleção para o cursor.
bc4090b1|- **NORMAL**: Canais como foram gravados.
bca076d5|- **COLAR**: Cola no início da seleção ou no cursor; o modo é definido pela operação COLAR (inserir, sobrescrever, mixar).
7e5d1c72|- **POLARIDADE**: Inverte a polaridade da seleção, nos canais escolhidos em CANAIS.
62160bb5|- **SÓ D**: O lado direito nos dois.
3f436a45|- **REFAZER**: Refaz o passo que acabou de ser desfeito.
8c39b94b|- **REGIÃO**: Seleciona a região sob o cursor.
4f87c8c0|- **REMOVER**: Remove os silêncios (o que vem depois sobe).
f4823e01|- **INVERTER**: Toca a seleção ao contrário, exatamente.
903fa46b|- **RIPPLE**: Ligado: excluir ou inserir move o que vem depois. Desligado: o resto fica no lugar.
a3679c5a|- **ENCURTAR**: Encurta cada silêncio até a duração a manter.
5daf9a3c|- **SILÊNCIO**: Silencia a seleção; nada se move.
b0b5ea91|- **DIVIDIR**: Corta as regiões no cursor.
ba6e2f67|- **SEPARAR CANAL**: Coloca esquerdo e direito em duas faixas novas.
4959ba09|- **INÍCIO**: Início da seleção em segundos: digite, ou ajuste de 10 em 10 ms.
e24d10db|- **TROCAR**: Troca esquerdo e direito da seleção.
f6b7dc8a|- **S–E**: Seleciona entre os marcadores de início e fim do transporte.
15dc9404|- **APARAR**: Apara até a seleção as regiões que ela toca.
7474c77c|- **DESFAZER**: Desfaz o último passo.
b4300238|- **VISUALIZAÇÃO**: Como a linha do tempo mostra a faixa selecionada: forma de onda, espectrograma ou o espectro da seleção.
4bfd20d6|- **◀ MARCAR**: Leva o cursor ao marcador anterior.
cfbf9dd0|## Sapphire
9da32d11|Componha nesta faixa do Sapphire: um instrumento modular ou SoundFonts, tocados pelas teclas, MIDI, sequenciadores ou pelo tracker; Processar o renderiza.
884b1d48|### MÚSICA
e3b71941|A música do tracker: seus instrumentos (patches modulares ou presets de SoundFont), canais, linhas por tempo, velocidade.
930ce133|### PADRÃO
859dca45|O padrão mostrado no tracker, sua duração, padrões novos ou clonados e a ordem em que tocam.
86716541|### RACK
91179cd2|Os módulos do patch. Conecte com dois toques: uma saída, depois uma entrada acesa. Toque no nome de um módulo para ver seus controles.
27be08ed|### CABOS (avançado)
83ca60a7|Cada conexão, da saída para a entrada; ✕ remove uma. Cabos 'late' fecham um loop um sub-bloco depois.
05f884dc|### VOZ
5a682abd|Como as notas viram vozes: mono, legato ou poli, uníssono, desafinação, abertura estéreo, portamento.
0f28b705|### TECLAS
d0d57c70|Toque com vários dedos; GRAVAR guarda as notas tocadas enquanto o transporte roda.
00284ad1|### PATCH
c550416c|Um instrumento novo, os quatro exemplos e os presets guardados na sessão.
ba44861c|- **ARP**: O arpejador do canal: desligado, subindo, descendo, sobe-desce, ordem (como tocado), aleatório, acorde. As notas seguradas viram um padrão na grade da TAXA DO ARP.
c2b912fe|- **GATE DO ARP**: Quanto dura cada nota arpejada, como parte do seu passo.
0306e3ef|- **TRAVA DO ARP**: Ligado: o último acorde continua tocando depois que as teclas são soltas, até um acorde novo.
648dab0c|- **OITAVAS DO ARP**: Quantas oitavas o arpejo sobe (1 a 4).
0ef03fe0|- **TAXA DO ARP**: Duração de cada passo do arpejador: 1/4, 1/8, 1/16, 1/32 ou tercinas.
9d73f9fa|- **SWING DO ARP**: Atrasa um passo a cada dois, até meio passo.
366d499a|- **ATAQUE**: Quanto tempo a nota leva para chegar ao nível máximo.
43aa86a7|- **BAIXO**: Exemplo: baixo mono, dente de serra e sub passando por um ladder com seu envelope, glide legato.
bd3fdac7|- **TEMPOS**: Duração do padrão em edição, em tempos.
97dbb69c|- **CANAL**: O canal que a página CANAL ajusta (o canal do cursor do tracker).
ddff89ed|- **CANAIS**: Canais do tracker (7 a 16); cada um toca uma nota por vez com o instrumento que suas notas indicam.
ef23c5b6|- **ACORDE**: Ligado: o cursor fica parado depois de uma nota, então as próximas formam um acorde.
0e2e1e07|- **CLONAR**: Acrescenta uma cópia do padrão mostrado à música (e ao fim da ordem).
6d21c644|- **CORTE**: Onde o filtro começa a agir.
abb961be|- **DECAIMENTO**: Quanto tempo a nota leva, depois, para cair até a SUSTENTAÇÃO.
164a7048|- **DELAY**: Atrasa a nota dentro da sua linha.
e59e5ed2|- **DESAFINAÇÃO**: Quanto as vozes em uníssono são desafinadas, em cents (as vozes de fora).
932fcb78|- **DRONE**: Exemplo: dente de serra grave, quinta e ruído rosa por um ladder ressonante que se move devagar; segure uma tecla.
67c73b4c|- **DESCARTAR**: Remove o padrão em edição (e seus clipes no arranjo).
0f3b2df9|- **QUANTIDADE DO ENV.**: Quantas oitavas o envelope do filtro abre (ou fecha) o corte.
45570afe|- **ENVELOPE**: O envelope de um módulo SoundFont: o do próprio arquivo, ou personalizado (ATAQUE, DECAIMENTO, SUSTENTAÇÃO, LIBERAÇÃO para todas as notas, a partir do próprio preset).
61e03f17|- **FADE IN**: Um fade no início do trecho mantido, para não dar clique.
ba288975|- **FADE OUT**: Um fade no fim do trecho mantido.
cb6f7547|- **FILTRO**: O filtro de um módulo SoundFont: desligado, passa-baixa, passa-alta, passa-banda ou notch, moldado por CORTE e RESSONÂNCIA.
8e764f2f|- **FINO**: Afinação fina em cents: das notas selecionadas, ou do som inteiro numa camada ou num módulo SoundFont.
c0c24c1a|- **FX 1**: O primeiro efeito do canal (EQ Charon, Heisenberg, Wagner, compressor, gate, limitador) com seus ajustes padrão; toque para trocá-lo.
d12007e9|- **FX 1 MIX**: Do canal seco (0 %) até só o efeito (100 %).
6c09df61|- **FX 2**: O segundo efeito do canal, depois do primeiro.
20f5b88d|- **FX 2 MIX**: Do canal seco (0 %) até só o efeito (100 %).
9e60daed|- **EDITAR FX**: Qual dos dois efeitos do canal os controles abaixo alteram.
3a179e08|- **MIX DO FX**: Do canal seco (0 %) até só o efeito (100 %).
30a642c8|- **GANHO**: O ganho próprio do sample, em dB (Normalizar o ajusta para que o trecho mantido chegue a 0 dB de pico).
fd914c5f|- **GATE**: Quanto da sua duração a nota soa (o resto é silêncio até a próxima).
c6077d26|- **GLIDE**: Portamento: tempo para a altura ir até uma nota nova.
7118b304|- **INSTRUMENTO**: O instrumento que as notas selecionadas tocam.
e476dae5|- **SEGUIR TECLADO**: Quanto o corte acompanha a tecla tocada.
f91e4373|- **GLIDE LEGATO**: Ligado: só desliza de uma nota segurada para a próxima. Desligado: toda nota desliza.
1c8c05c2|- **DURAÇÃO**: Quanto duram as notas selecionadas, em linhas.
caadb1b2|- **NÍVEL**: O nível de uma camada ou de um módulo SoundFont, em dB.
57d8e17d|- **FADE DO LOOP**: Um crossfade do fim do loop para o seu início, para o loop não dar clique.
9e258c13|- **MIDI**: Dispositivos MIDI conectados (USB ou Bluetooth): suas notas tocam a faixa de instrumento selecionada.
80e77958|- **MODO**: mono: uma nota, cada uma redispara; legato: uma nota, notas seguradas deslizam sem redisparar; poli: uma voz por nota.
75db9429|- **NOVO**: PATCH: transforma a faixa vazia num instrumento, ou recarrega a voz básica. PADRÃO: acrescenta um padrão vazio à música.
160477b4|- **NOVA DURAÇÃO**: Quanto dura uma nota digitada, em linhas.
c3271ab3|- **NOTAS**: As notas gravadas na faixa: tocam com o transporte e entram no Processar e nas exportações; toque para limpar.
f0cc32d7|- **OITAVA**: O dó mais grave do teclado.
74a31536|- **PAD**: Exemplo: pad poli, dois dentes de serra por voz, uníssono 2, LFO lento no filtro, envelope longo.
d936304f|- **PAN**: Esquerda ou direita (num módulo SoundFont, somado ao lugar próprio de cada sample).
734f5aa5|- **PÂNICO**: Silencia todos os instrumentos (uma nota presa).
ac882857|- **PADRÃO**: O padrão mostrado e editado no tracker.
5e0ecc73|- **PEDAL**: O pedal de sustentação do canal no cursor: pressionado, solto, nenhum. Enquanto pressionado, o fim das notas espera por ele.
75a7a64f|- **AFINAÇÃO**: Segue as teclas (ROOT o toca como é), ou a própria altura em todas as teclas. Fatias sempre mantêm a própria altura.
41c0a167|- **TOCAR**: Um sample tocado enquanto a tecla é segurada (com seu release), ou uma vez até o fim, não importa o que a tecla faça (bateria, golpes).
a271f1f7|- **GRAVAR ARP EM NOTAS**: Escreve o que o arpejador do canal toca como notas no padrão e desliga o arpejador.
24c1335b|- **PROBABILIDADE**: A chance de a nota tocar a cada vez (decidida pela semente da música: uma renderização soa como foi ouvida).
6ebe624c|- **QUANTIZAR**: Leva as notas selecionadas para as linhas.
8eb6c393|- **GRAVAR**: Ligado: as notas tocadas enquanto o transporte roda ficam na faixa (Parar as guarda; Desfazer as remove).
709c1141|- **LIBERAÇÃO**: Quanto tempo a nota leva para sumir depois que a tecla é solta.
b0b2c636|- **REMOVER**: Volta a faixa a ser uma faixa vazia (desfazer traz o instrumento de volta).
2ac494c0|- **RENDERIZAR CANAL**: Renderiza só este canal da música (com seu arpejador e efeitos) numa nova faixa de áudio para o Kadavra.
4cbe40db|- **RESSONÂNCIA**: Quanto o filtro ressoa no seu ponto de corte.
bb290659|- **TÔNICA**: A tecla em que o sample toca na própria altura (ou a primeira nota da escala em MÚSICA).
04fc54c3|- **LINHAS**: Duração do padrão mostrado, em linhas (1 a 256).
16cd81d5|- **LINHAS/TEMPO**: Linhas por tempo do andamento da sessão: 4 faz cada linha valer uma semicolcheia em 4/4.
"""

    private const val MANUAL_PT_3 = """
3cae10d6|- **SALVAR PRESET**: Guarda este patch na sessão com o nome dele, para carregar em qualquer faixa de instrumento.
ff9e8536|- **ESCALA**: A escala da música (14 embutidas). Com TRAVA DE ESCALA ligada, as notas digitadas caem nela.
ba68328d|- **TRAVA DE ESCALA**: Ligado: uma nota digitada fora da escala é escrita na nota mais próxima da escala (empates vão para baixo).
924320a6|- **SEQUÊNCIA**: Exemplo: uma melodia de 8 passos e um chimbal euclidiano que tocam com o transporte (aperte Tocar).
090b07f9|- **MÚSICA**: Cria uma música de notas para esta faixa (tracker, piano roll, curvas, arranjo).
e5faf274|- **VELOCIDADE**: Ticks por linha: com que finura slides, vibrato, atrasos e redisparos se movem (Axx a muda na música).
12ff7ec0|- **ABERTURA**: O quanto as vozes em uníssono se abrem para a esquerda e a direita.
3d833932|- **INÍCIO**: Onde, no sample, as notas começam.
fa4ade62|- **PASSO**: Quantas linhas o cursor anda depois de uma nota digitada.
2d8bd2b7|- **SUSTENTAÇÃO**: O nível mantido enquanto a tecla está pressionada.
553ed9e7|- **TRACKER**: Ligado: o instrumento vira uma música de tracker (seu patch é o instrumento 01). Desligado: volta ao patch único (Desfazer restaura a música).
2794c945|- **TRANSPOR**: Move as notas selecionadas em semitons; num módulo SoundFont, o preset inteiro (±24).
9e73d9d6|- **UNÍSSONO**: Osciladores por voz, desafinados (DESAFINAÇÃO) e abertos no campo estéreo.
9fbb84dd|- **VELOCIDADE**: A força com que as teclas na tela tocam. Numa camada ou módulo SoundFont: quanto a velocidade muda o nível (0 %: sempre no máximo).
c4f8e026|- **VISUALIZAÇÃO**: O que a área de visualização mostra no Sapphire: a linha do tempo ou o tracker.
e4bac32e|- **VOZES**: Notas ao mesmo tempo no modo poli (com uníssono, notas × uníssono é no máximo 16). Num módulo SoundFont: 1 a 32 (um sample estéreo usa duas).
5861bcbb|- **VOLUME**: Nível do instrumento antes do fader da faixa.
b96c2cee|- **ONDA**: A forma do oscilador: dente de serra, quadrada (com LARGURA DE PULSO), triângulo, senoide, ruído.
64c25603|- **Onze idiomas** (1.5.4): ⚙ → Idioma — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو. A tela inteira e este manual mudam junto. Nos mixers, os canais somem suavemente sob a fileira de cima.
"""

    private const val ES_1 = """
1|Proyectos
2|Nuevo
3|Tareas
4|Importar
5|Expulsar
6|Quitar
7|Exportar
8|Exportar todo
9|Exportar ahora
10|Opciones de exportación
11|Revisión de exportación
12|Exportar todas las canciones
13|Exportar a Kadavra
14|Cancelar exportación
15|General
16|Manual
17|Qué hacer
18|Abrir
19|Cerrar
20|Listo
21|Cancelar
22|Guardar
23|Guardar como
24|Guardar aquí
25|Guardar como plantilla
26|Cargar
27|Eliminar
28|Copiar
29|Copiado
30|Pegar
31|Pegar aquí
32|Pegar después
33|Pegar en el cursor
34|Pegar en la aguja
35|Cortar
36|Duplicar
37|Clonar
38|Renombrar
39|Restablecer
40|Borrar
41|Deshacer
42|Rehacer
43|Más
44|Menos
45|Mostrar más
46|Mostrar menos
47|Mantener
48|Mantener
49|Descartar
50|Descartar
51|Cambiar
52|Editar
53|Mover
54|Subir
55|Bajar
56|Mover a
57|Unir
58|Dividir
59|Seleccionar
60|Nada seleccionado
61|Dejar de seleccionar
62|Crear
63|Añadir
64|Añadir:
65|Ninguno
66|Todo
67|Ambos
68|Todo
69|Sí
70|No
71|Ajustar
72|Ajustar
73|Buscar
74|Título
75|Tipo
76|Archivo
77|Carpeta
78|Nueva carpeta
79|Abrir la carpeta
80|Crear la carpeta aquí
81|Fecha
82|Imagen
83|Elegir imagen
84|Pantalla
85|Herramientas
86|Horizontal
87|Islas
88|Barra de estado
89|Efectos de luz
90|Sonido de inicio
91|Salida estable
92|Diagnóstico
93|Diagnóstico de este teléfono
94|Medir este teléfono
95|Idioma
96|Scrub
97|Sonido: entrada y salida
98|Notas
99|Dos toques
100|… también notas marcadas
101|Vibrar
102|sin vibrato
103|Cabeza
104|Arriba/Abajo
105|Izq./Der.
106|Carpetas de samples
107|Bancos de samples
108|Banco de samples
109|En la app
110|Reproducir
111|Pausa
112|Detener
113|Avanzar
114|Bucle
115|Resultado
116|Mezclador
117|Medidores
118|Ruteo
119|Ganancia
120|Volumen
121|Silenciar
122|Quitar silencio
123|Silenciar todo
124|Todos los canales
125|Restablecer (nada silenciado, nada en solo)
126|Volumen master
127|Pan master
128|Teclas
129|Vel suave
130|Vel media
131|Vel fuerte
132|En vivo
133|Detener en vivo
134|Procesar
135|Previa
136|listo
137|Compás y tempo
138|Compás
139|Tempo del proyecto
140|Curva de tempo
141|Proyecto
142|El del proyecto
143|El compás del proyecto
144|Escala
145|Tónica
146|Compás
147|Rejilla
148|Bloque
149|Bloques
150|Canal
151|Canales
152|Nuevo canal
153|Canal vacío
154|Canal de audio
155|Instrumento (con un bloque en el cabezal)
156|Audio (grabar o traer audio)
157|Automatización (una fila para el master)
158|Automatizar el master
159|Otra automatización
160|Automatización
161|Automatizar
162|Fila de automatización (tempo, efectos)
163|Bloque aquí
164|Aún no hay bloques
165|Canción
166|Nueva canción
167|Patrón
168|Clonar canal
169|Eliminar canal
170|Canal a la izquierda
171|Canal a la derecha
172|Añadir un módulo
173|Añadir al master
174|Instrumento
175|Efectos
176|Efecto
177|Audio
178|Capa
179|Nueva capa
180|Quitar esta capa
181|Caja de ritmos
182|Oscilador
183|Arpegiador
184|Módulos
185|Módulo
186|Este módulo
187|Copiar módulo
188|Copiar efectos
189|Copiar instrumento
190|Copiar todo
191|Pegar efectos
192|Borrar efectos
193|On: toca para omitir
194|Omitido: toca para activar
195|Fuente
196|Filtro
197|Nivel
198|Voces
199|Voz
200|LFO a
201|LFO cantidad
202|Cantidad
203|Octava
204|Semitono
205|Fino
206|Sample
207|Samples
208|Cortes
209|Normalizar
210|Invertir
211|Hallar nota
212|Afinación
213|Fade in
214|Fade out
215|Fade del bucle
216|mientras se mantiene la tecla
217|sigue las teclas
218|Piano roll
219|Slide
220|Sin slide
221|Conectar slide
222|Curvas
223|Editar notas
224|Eliminar las notas seleccionadas
225|Copiar las notas seleccionadas
226|Cuantizar a la rejilla
227|Octava arriba
228|Octava abajo
229|Una octava arriba
230|Una octava abajo
231|Un semitono arriba
232|Un semitono abajo
233|Velocidad
234|Duración
235|Aún no hay tareas.
236|Nada aquí todavía.
237|Abrir este proyecto
238|Renombrar este proyecto
239|Importar canciones
240|Importar una carpeta
241|Importar audio
242|Importar ZIP
243|Exportar ZIP
244|Elegir un banco
245|De un banco de samples
246|Buscar en el teléfono
247|Presets
248|Tracker
249|Línea de tiempo
250|Al módulo
251|Pista
252|Lugar
253|Espectro
254|Espectrograma
255|1 compás
256|1 tiempo
257|2 compases
258|4 compases
259|8 compases
260|16 compases
261|2 tiempos
262|1/2 compás
263|1/2 tiempo
264|1/3 tiempo
265|1/4 tiempo
266|1/4 tresillo
267|1/8 tresillo
268|1/8 con puntillo
269|1/16 tresillo
270|1/16 tresillos
271|16 (limpio)
272|A al volumen de B
273|A gris · B color
274|Un patch modular
275|un preset
276|A a B
277|A: antes
278|B: después
279|B a A
280|Un WAV…
281|ADSR
282|Av.
283|después
284|Después (por la curva)
285|después
286|justo después
287|Álbum
288|Algorítmico
289|todo inactivo
290|Alt.
291|Ambiente
292|Retardo amp.
293|Retención amp.
294|Analizar
295|Analizador
296|Analizador tras la curva
297|Análisis
298|Otra onda bajo esta capa
299|otra onda, mismas envolventes
300|se puede dibujar cualquier nota
301|Arco
302|Arp
303|Gate del arp
304|Retención del arp
305|Octavas del arp
306|Velocidad del arp
307|Swing del arp
308|Velocidad del arpegiador
309|Artista
310|tal cual
311|mientras dura
312|como se tocó
313|como preset
314|como se grabó
315|Asim.
316|Al final
317|como máximo
318|en el cursor
319|Al inicio
320|en el cursor
321|Ataque
322|Ataques
323|Atenuversor
324|Audio del canal
325|Solo audio
326|Auto
327|Auto M
328|Automatizar (canal
329|Automatizar canal
330|Prom.
331|Eje
332|Parte de B
333|Atrás
334|Hacia atrás
335|Balance
336|Banda
337|Pasa banda
338|Banco
339|Compás
340|Compases
341|Voz básica
342|Bajo
343|Tiempo
344|Tiempos
345|antes
346|Antes (la pista en el cursor)
347|antes/después: vista previa de una operación
348|Campana
349|Debajo
350|entre marcadores
351|Entre los marcadores
352|Bipolar
353|Bits
354|Blackman-Harris
355|Mezcla
356|Azul
357|blues
358|Realce
359|BP
360|BPM
361|Brillante
362|Espacio brillante
363|Brillo
364|Traer
365|Marrón
366|Bus
367|Bypass
368|Cables
369|Catedral
370|Techo
371|Centro
372|Cents
373|can.
374|Cámara
375|Probabilidad
376|Probab. A
377|Probab. B
378|Cambiado
379|Caos
380|caótico
381|Presets de Charon
382|Corte mutuo
383|Elegir
384|Elegir una carpeta de samples…
385|Acorde
386|Chorus
387|Crom.
388|cromática
389|Clásico
390|Borrar cortes
391|Borrar env.
392|Borrar sus pasos
393|Borrar marcas
394|Clic
395|Nivel de clip
396|Reloj
397|Divisor de reloj
398|nube
399|Color
400|Color
401|Color según
402|Comentario
403|Compresor
404|Constante
405|Convolución
406|Convolucionador
407|Corr.
408|Cantidad
409|Recorrido
410|Recortar
411|triturar
412|Crusher
413|Curva
414|personalizada
415|Dispersión de corte
416|cortar si es fuerte
417|Corte
418|cortes
419|CV
420|Cantidad de CV
421|Amortiguación
422|Espacio oscuro
423|dB/oct
424|De-esser
425|Caída
426|predeterminado
427|Elim.
428|Elim. marca
429|Elim. punto
430|Elim. pt
431|Delay
432|Tiempo de delay
433|Eliminar qué preset
434|Eliminado
435|Densidad
436|Profundidad
437|Caída de prof.
438|Retención de prof.
439|Detectar
440|Desafinación
441|Desviación
442|Difusión
443|Dist.
444|Dither (16 y 24 bits)
445|Dividir
446|División
447|dórico
448|con puntillo
449|abajo
450|Dibujado
451|Drive
452|Drone
453|Descartar
454|Atenuar
455|Dupl.
456|duplicado:
457|EQ dinámico
458|Dinámica
459|Cada
460|Tempranas
461|Eco
462|Borde entrada
463|Borde salida
464|Bordes
465|editado
466|si no
467|vacío
468|Fin
469|fin al cursor
470|Solo velocidad de los motores (aprox. 1 min)
471|conjunto
472|Env.
473|Cantidad de env.
474|Ciclos de env.
475|Prof. de env.
476|Fase de env.
477|Forma de env.
478|Env. a
479|Envolvente
480|envolventes
481|EQ
482|Igual
483|potencia igual
484|Euclidiano
485|Eventos según
486|Cada
487|Cada 2 pasos
488|Cada 4 pasos (en el tiempo)
489|Cada 8 pasos
490|Cada paso
491|Excitador
492|exponencial
493|Exportar a
494|Exportar… (elegir la carpeta)
495|Exportar… (elegir dónde)
496|Extremo
497|Factor
498|Fundido
499|Caída
500|Familia
501|rápido
502|Drive de FB
503|FB agudos
504|FB graves
505|Feedback
506|Feedback D
507|Sensación
508|FFT
509|Rellenar pad
510|Retardo del filtro
511|Retención del filtro
512|Filtros
513|Ajustar el clip a
514|Plano
515|Invertir
516|Flutter
517|FM
518|Prof. de FM
519|Pliegue
520|Seguir
521|Seguidor
522|Olvidar
523|fractal
524|Fotograma
525|fotogramas por segundo.
526|fotogramas perdidos
527|Libre
528|Libre (tiempo en ms)
529|Congelar
530|Congelar (cursor detenido)
531|Congelar en
532|Congelar:
533|Frec.
534|Desde
535|De una pista
536|De una pista:
537|Desde compás
538|Congelado
539|completo
540|Diagnóstico completo — largo (aprox. 12 min: calor, ralentización, memoria)
541|Diagnóstico completo — rápido (aprox. 4 min)
542|FX
543|Editar FX
544|Mezcla FX
545|Ganancia B
546|Gamma
547|Hueco
548|Gate
549|Herramienta gate
550|gauss
551|Glide
552|Gliss.
553|Pegado:
554|Grano
555|Pos. del grano
556|Tamaño del grano
557|Granos
558|Tam. grano
559|Granular
560|Granulación
561|Verde
562|Crecimiento
563|haas
564|Salón
565|Hann
566|fuerte
567|clip duro
568|armónico
569|menor armónica
570|Armónicos
571|Armonía
572|oculto
573|Agudos
574|Caída agudos
575|Ganancia agudos
576|Shelf agudos
577|Umbral agudos
578|Pasa altos
579|Historial
580|Golpes
581|Retención
582|Duración
583|Cómo suena el clip
584|HP
585|Tono
586|Humano
587|híbrido
588|I (lento)
589|I + II (brillo rápido)
590|II (más profundo)
591|respuesta al impulso
592|Entrada
593|Curva de entrada
594|en el banco
595|Entrada
596|Insertar
597|INSERTS (en orden; la señal pasa por cada uno)
598|interferencia
599|Intervalo
600|en notas
601|Inv.
602|Invertir
603|Inversor
604|IR
605|Duración del IR
606|IR invertido
607|Inicio del IR
608|está vacío
609|falta
610|Dura
611|elemento
612|elementos
613|El propio (SoundFont o patch)
614|el propio en cada tecla
615|Variación
616|Unir
617|Uniones
618|kbit/s
619|Guardar en el banco
620|Mantener al reproducir
621|mantener selección
622|Tecla más alta
623|Tecla más baja
624|Seguimiento de tecla
625|Key: propio
626|kHz
627|Nivel del kit
628|Codo
629|Ladder
630|Retención
631|Mezcla de capas
632|Tono de la capa
633|Aprender
634|izquierdo en ambos
635|Glide legato
636|Dur.
637|Nivel A
638|Nivel B
639|Nivel según
640|niveles
641|LFO
642|Retardo del LFO
643|Prof. del LFO
644|El LFO mueve
645|Velocidad del LFO
646|Forma del LFO
647|Sincr. del LFO
648|Onda del LFO
649|subir si es fuerte
650|subir si es suave
651|Luminosidad
652|Limitador
653|Lin.
654|Prof. lineal
655|FM lineal
656|lineal
657|Vincular
658|Escuchar
659|Bloquear
660|locrio
661|Log.
662|Logística
663|Más largo que
664|Más largo
665|Anticipación
666|Graves
667|Graves / Medios
668|Caída graves
669|Ganancia graves
670|Shelf graves
671|Umbral graves
672|Pasa bajos
673|LP
674|LUFS
675|Dispersión nivel
676|lidio
677|Pan M
678|Magia
679|Imán
680|Red eléctrica
681|mayor
682|pentatónica mayor
683|crear una
684|Compensación
685|Baqueta
686|Mapa
687|Marcar
688|Marcar ▶
689|◀ Marcar
690|Marcas
691|Master
692|Master · Tempo
693|Master · Volumen (la mezcla)
694|Masterización
695|Igualar
696|Duración máx.
697|Medir
698|menor melódica
699|Metal
700|Medidores · máster M
701|Microfundido
702|Medios / Agudos
703|Mid / Side
704|Ganancia medios
705|Umbral medios
706|MIDI
707|Silencio mín.
708|menor
709|pentatónica menor
710|Mezcla
711|mixolidio
712|Mod.
713|Prof. de mod.
714|Velocidad de mod.
715|Modo
716|Predeterminado del modo
717|Modo:
718|Modos
719|Modulación
720|Mono
721|ms
722|Mst.
723|Multibanda
724|Múltiple
725|más cercano
726|Nueva duración
727|Nuevo proyecto desde una plantilla
728|siguiente
729|Aún no hay cables
730|Aún no hay clips
731|sin imagen
732|Sin inserts: añade uno abajo.
733|Ninguna pista de Kadavra tiene audio
734|Ninguna nota seleccionada: toca una en el tracker o el piano roll
735|Sin puntos: se usa el valor del propio control.
736|no se encontraron problemas
737|Aún no hay sample.
738|sin selección
739|aún no hay SoundFont
740|Aún no hay espectro
741|ninguna pista tiene audio
742|Sin vídeo
743|Ruido
744|perfil de ruido
745|Normal
746|Normalizar
747|Notch
748|Nota
749|Bend de nota
750|Expr. de nota
751|las notas dibujadas y tocadas quedan en la escala
752|nada
753|nada entre los marcadores
754|nada se mueve
755|nada suena en la mezcla
756|nada para exportar
757|nada para mezclar
758|nada para reproducir
759|no se grabó nada
760|ahora en Kadavra
761|Octavas
762|de
763|de compás
764|Inactivo
765|Inactivo (silencio)
766|Contratiempos (2º de cada par)
767|Inactivo: silencio
768|Desplazamiento
769|OK
770|proyectos antiguos
771|Activo
772|activo (tracker, piano roll…)
773|en la pista
774|Activo: al revés
775|Activo: el cursor se queda
776|una vez, hasta el final
777|Ataques
778|Abrir ahora
779|Operación
780|Orden
781|Orig.
782|Original
783|Salida
784|Curva de salida
785|Salida
786|SALIDA Y ENVÍOS
787|Salida:
788|Solapamiento
789|sobrescribir
790|Duración solap.
791|Límite solap.
792|Pad
793|Pan
794|Pan A
795|Pan B
796|Pan según
797|Pánico
798|Paneo
799|Patch
800|pico
801|Pedal
802|Penta
803|Por tiempo
804|Interpretar
805|Fase
806|Retardo de fase
807|frigio
808|Elige una imagen para convertir en sonido
809|imagen
810|Trozos
811|ping
812|ping inv.
813|Rosa
814|Tono alto
815|Tono bajo
816|Tono aleat.
817|Placa
818|Pulsado
819|Cuerda pulsada
820|Polaridad
821|poli ·
822|Posición
823|Post
824|Potencia
825|Pre
826|Pre-delay
827|Pre-dly
828|Preset
829|PRESETS EN ESTA SESIÓN
830|ant.
831|anterior
832|Imprimir arp
833|Convertir en notas
834|Prob.
835|Probabilidad
836|perfil
837|proyecto eliminado
838|proyecto exportado
839|proyecto importado:
840|Pulso
841|Ancho de pulso
842|Pulsos
843|Pump
844|PWM
845|Calidad
846|Cuant.
847|Cuantizar
848|Cuantizar
849|Cuantizador
850|en cola:
851|D / Side
852|Solo D
853|I / Mid
854|I / Mono
855|Solo I
856|Rack
857|Rampa
858|Aleatorio
859|Rango
860|Ratchet
861|Velocidad
862|Mod. de velocidad
863|Relación
864|Ruido bruto
865|leyendo…
866|Grabar
867|grabado
868|salida grabada:
869|Rect.
870|rectificar
871|Rojo
872|Rojo−azul
873|Reducir
874|Región
875|regiones
876|Liberación
877|Quitar (las canciones conservan su copia)
878|Quitar bus
879|Renderizar canal
880|Reemplazar
881|Res.
882|Reiniciar al reproducir
883|Reson.
884|Amortig. reson.
885|Relación reson.
886|Resonancia anillo
887|Afin. reson.
888|Resolución
889|Resonancia
890|Resonador
891|Relación del resonador
892|Respuesta
893|Silencio
894|Restaurar
895|Redisparo
896|Rev.
897|Reverb
898|derecho en ambos
899|Vibración
900|Ripple
901|Subida
902|Subida-caída
903|RMS
904|Lectura aleat.
905|Tono del roll
906|Velocidad del roll
907|Sala
908|Sala (fija la caída, el tamaño y lo demás que sugiere)
909|Rotar
910|Ruta
911|Filas
912|Filas / tiempo
913|Filas por tiempo (la rejilla del piano roll)
914|Filas/tiempo
915|Fila…
916|RT60
917|Ejecutar
918|Curva S
919|Presets de Safo (el bucle y la duración se mantienen)
920|Frecuencia de muestreo
921|SAMPLES EN EL BANCO
922|Saturación
923|Guardar aquí como…
924|Guardar preset
925|Sierra
926|Bloqueo de escala
927|Barrido
928|Scrub: inactivo
929|Scrub: activo
930|Segunda fuente (otra pista)
931|Semilla
932|de la semilla
933|selecciona una región primero
934|selección
935|Semitonos
936|Enviar a Sapphire (un nuevo canal de audio)
937|Envío → B
938|Los envíos necesitan un bus: + Bus arriba.
939|Sens.
940|Sensibilidad
941|Secuencia
942|Secuenciación
943|Forma
944|Forma desde este punto
945|Forma…
946|Desplazar
947|Acortar
948|Más corto
949|visible
950|Mezclar
951|Side
952|Duración silencio
953|Var. silencio
954|Silencio
955|silencios
956|Silencio
957|Seno
958|Tamaño
959|Var. tamaño
960|Slew
961|Corte
962|Rebanar un break: cortarlo
963|Rebanar un break…
964|Cortes A
965|Cortes B
966|rebanadas de
967|Pendiente
968|Difuminar
969|Suave
970|suave
971|clip suave
972|Solo
973|Sonido
974|SoundFonts
975|SOUNDFONTS EN EL BANCO
976|SoundFont…
977|Sonidos
978|Fuentes
979|Espacio
980|Espec.
981|Espectral
982|Espectral: el espectro del instante sostenido, un pad suave
983|Grano: un grano corto repetido, como una cinta detenida
984|voz
985|Velocidad
986|Cant. velocidad
987|espiral
988|separado (solo la banda)
989|Separar canal
990|Dispersión
991|Apertura
992|Muelle
993|Cuadrada
994|Fuente
995|estándar
996|Inicio
997|inicio al cursor
998|Paso
999|Duración del paso
1000|Sec. de pasos
1001|Pasos
1002|pasos de
1003|pasos ›
1004|‹ pasos
1005|Estéreo
1006|Modo estéreo
1007|recto
1008|Golpe
1009|Nivel del golpe
1010|Cuerda
1011|Estudio
1012|Stutter
1013|Sub
1014|Suma
1015|suma en ambos
1016|Sostenido
1017|Intercambiar
1018|Crescendo
1019|Swing
1020|simetría
1021|Sincr.
1022|Sistema
1023|Etiquetas (vacío: ninguna escrita)
1024|Cola
1025|Quitar
1026|cinta
1027|Delay de cinta
1028|Cinta: velocidad propia; el tono mueve la velocidad
1029|Taps
1030|Objetivo
1031|plantilla guardada:
1032|plantilla:
1033|Tempo
1034|Bloque de tempo
1035|El break
1036|el clip
1037|el del propio SoundFont
1038|el de la canción · arrastra ↕ o escribe
1039|el del proyecto · arrastra ↕ o escribe
1040|Este motor aún no está disponible.
1041|Umbral
1042|Umbral
1043|Inclinación
1044|Timbre
1045|Tiempo
1046|Veces
1047|A
1048|Hasta compás
1049|en compases
1050|al portapapeles
1051|A Kadavra
1052|al cursor
1053|en las filas
1054|A ▏
1055|Tono
1056|TPDF: lo que usaba toda exportación antes. Correcto para casi todo.
1057|Transitorio
1058|Transiciones
1059|transporte
1060|Transponer
1061|trémolo
1062|Tri.
1063|Triangular
1064|Disparo
1065|Recortar
1066|tresillo
1067|true peak
1068|Afinación
1069|dos pistas nuevas
1070|bajo el cursor
1071|Unísono
1072|arriba
1073|sube-baja
1074|Utilidades
1075|Variación
1076|Variar
1077|Vasto
1078|VCA
1079|VCO
1080|Vel.
1081|Vel. alta
1082|Vel. baja
1083|vibrato
1084|Vídeo · pista
1085|Vista
1086|Violeta
1087|Vocoder
1088|Modo de voz
1089|Fase de voz
1090|Vocal
1091|Paseo
1092|Pared
1093|warp (tempo)
1094|warp: sigue el tempo
1095|Onda
1096|Forma de onda
1097|Wavetable
1098|Wet
1099|Dónde
1100|Blanco
1101|Entero
1102|tonos enteros
1103|pista entera
1104|amplio (todo el sonido)
1105|Anchura
1106|Ventana
1107|Con el audio dentro (se abre en cualquier teléfono)
1108|Sin audio (más pequeño: los sonidos se buscan donde se abra)
1109|funciona en
1110|funciona con como máximo
1111|Wow
1112|Envolver
1113|Escribir
1114|Fundido cruzado
1115|· fijo
1116|· kit
1117|· más ediciones
1118|· invertido
1119|· fila
1120|· barrido
1121|· ● automatización armada
1122|‹ Atrás
1123|→ una entrada encendida
1124|→ marcadores
1125|→ marcadores + tempo
1126|▶ A antes
1127|▶ B después
1128|▶ vídeo · pista
1129|○ Metrónomo
1130|● Metrónomo
1131|● Grab.
1132|+dB
1133|−dB
1134|Marcador
1135|Punto
1136|Cola
1137|Envío
1138|Permitir la carpeta de proyectos
1139|Un canal antiguo sin instrumentos
1140|Modo de automatización
1141|Mapa B/A
1142|Curva hacia abajo
1143|Curva hacia arriba
1144|no se pudo abrir el selector:
1145|no se pudo escribir la grabación:
1146|Copia este informe y envíalo; es lo que permite corregir el problema. Nada sale del dispositivo por sí solo.
1147|no se pudo aplicar el resultado:
1148|no se pudo leer
1149|no se pudo abrir el proyecto:
1150|Dirección
1151|Velocidad de los motores (aprox. 1 min)
1152|cada parámetro del máster tiene su fila
1153|todo lo que suena
1154|sin módulos
1155|exportar proyecto:
1156|Tamaño de FFT
1157|Archivos
1158|Diagnóstico completo — largo (aprox. 12 min)
1159|no tiene audio entre los marcadores
1160|importar proyecto:
1161|la grabación interna falló:
1162|Kadavra está lleno: elige una pista para la mezcla
1163|Key: T
1164|izquierda
1165|derecha
1166|Izquierda / Derecha
1167|Safo en vivo necesita audio en la pista seleccionada (o usa la entrada del micrófono)
1168|Objetivo de sonoridad
1169|merge: elige la pista B (otra pista con audio)
1170|merge: no hay otra pista libre con audio
1171|merge: no hay otra pista con audio para añadir
1172|merge: pon audio en otra pista para usarla como B
1173|merge: siete fuentes como máximo
1174|merge: la pista A (la seleccionada) necesita audio
1175|no se pudo iniciar el micrófono
1176|nuevo proyecto:
1177|Sin dither: exacto para audio que ya es de 16 o 24 bits; los fundidos suaves pueden granular.
1178|No hay presets en esta sesión: GUARDAR PRESET guarda el patch con su nombre.
1179|Aún no hay carpeta de samples: elige carpetas del teléfono con tus sonidos (WAV, MP3, FLAC, OGG, M4A…).
1180|ninguna pista tiene audio entre los marcadores
1181|ninguna pista tiene vídeo: importa un archivo de vídeo primero
1182|Ninguno aún. Importa un .sf2: queda aquí para todas las canciones.
1183|Ninguno aún. Importa un archivo de audio o toma uno de una pista: queda aquí para todas las canciones.
1184|no cargado:
1185|Duración de la nota
1186|nada de este módulo se puede automatizar
1187|Retención de pico
1188|error de reproducción:
1189|pulsa Eliminar otra vez para quitar este proyecto y su audio para siempre
1190|la grabación falló:
1191|selecciona una nota (tracker o piano roll) para dibujar sus curvas
1192|Frecuencia de la sesión
1193|Moldeado: unos 16 dB menos de ruido por debajo de 5 kHz, más por encima de 12 kHz. Para másters de 16 bits.
1194|Mostrar
1195|Sidechain
1196|slicer: la pista seleccionada necesita audio
1197|SALIDA DE SONIDO
1198|Fuente B
1199|Promedio del espectro
1200|dividir: el cursor no está sobre una región de la pista seleccionada
1201|detén las tareas de reproducción (grabación, en vivo, monitor, procesado) para cambiar la frecuencia de la sesión
1202|detén primero la grabación del micrófono
1203|detén primero la grabación
1204|toca primero una región en la línea de tiempo
1205|toca aquí para colocar el patrón en edición
1206|curva de tempo activada
1207|ese resultado ya no existe
1208|El banco de la app: en todas las canciones
1209|no se concedió el permiso del micrófono: la grabación y la entrada en vivo lo necesitan
1210|el proyecto abierto no se puede eliminar: abre otro primero
1211|no se pudo eliminar el proyecto por completo
1212|la pista seleccionada no tiene audio
1213|no se pudo guardar la sesión:
1214|La sesión está llena: pon la mezcla en (su audio se reemplaza)
1215|este motor necesita audio en la pista seleccionada
1216|pista de más de unos 3 min (estéreo): Safo en vivo la lee del almacenamiento y puede entrecortarse
1217|velazquez: elige una imagen primero
1218|wagner: importa una respuesta al impulso (un WAV) para la convolución
1219|wagner: mezcla 0, nada que hacer
1220|heisenberg: mezcla 0 y forma apagada, nada que hacer
1221|charon: nada que cambiar (todas las bandas planas o apagadas)
1222|espera a la tarea en curso
1223|espera a la tarea en curso (o detén la grabación) primero
1224|espera primero a la tarea en curso
1225|espera a que termine la tarea en curso
1226|Warp: estirado al clip — sigue el tempo, tono aparte
1227|aplica, exporta o descarta primero el resultado pendiente: el benchmark usa el espacio de procesado
1228|aplica, exporta o descarta primero el resultado pendiente: el diagnóstico usa el espacio de procesado
1229|−14 LUFS · streaming
1230|−16 LUFS · pódcasts
1231|−23 LUFS · emisión
1232|−9 LUFS · másters fuertes
1233|Ataques → marcadores
1234|Fundido cruzado en el corte
1235|Quitar clics
1236|Quitar clipping
1237|Quitar zumbido
1238|Quitar pops y ruido impulsivo
1239|Punto de envolvente
1240|Expansor
1241|Fundidos
1242|Ajustar a la duración
1243|Unir en un archivo
1244|Mono → estéreo
1245|Puerta de ruido
1246|Reducción de ruido
1247|Tono (duración intacta)
1248|Quitar offset DC
1249|Repetir
1250|Filtro de retumbe
1251|Velocidad y tono (cinta)
1252|Estéreo → archivo mono
1253|Tempo (tono intacto)
1254|Limpieza de voz
1255|Expresión
1256|Estiramiento
"""

    private const val MANUAL_ES_1 = """
473a0aae|# Kadavra — manual (v{v})
f8e07987|Hecho a partir de las propias descripciones de la app sobre sus módulos, páginas y controles. En la app: ? en el panel de un módulo.
305fe230|## Primeros pasos
dce3f13d|- **Las pistas** están arriba: añade una (+) y elige su tipo — Kadavra (audio y sus módulos), Lambda (ruido, drones, imágenes), Sapphire (composición). La sesión de la pista seleccionada decide qué módulos ofrece el panel.
53cd9d57|- **Los módulos** se eligen con ‹ › arriba. Cada uno tiene páginas (pestañas) y muestra primero sus controles principales; **Mostrar más**, debajo, abre todas las páginas, grupos y controles (**Mostrar menos** los cierra; se recuerda por módulo). El panel se desplaza cuando es más alto que la pantalla. Ningún consejo tapa la pantalla (0.75): ante la duda, el **?** — arriba de cada módulo y en la fila superior de Sapphire — abre este manual. Un doble toque en un deslizador lo vuelve a su valor por defecto y, mientras lo arrastras, su valor flota encima (con "fino" cuando el dedo se aleja del deslizador para pasos más finos).
10610aa1|- **La forma de onda** (0.77) es donde se edita el audio. **Toca**: el cursor de reproducción va ahí. **Arrastra** con un dedo: desplazar; con dos: zoom. **Mantén pulsada una región**: queda seleccionada — arrastra sus **bordes** para recortarla, sus **tiradores de fundido** redondos (esquinas superiores) para ajustar los fundidos, o **mantén pulsado y arrastra** su cuerpo para moverla; los bordes se ajustan a otros bordes, al cursor y a los marcadores. **Mantén pulsado y arrastra** en cualquier otro sitio: una selección de tiempo, cuyos **bordes** también se pueden arrastrar. Arrastrar un borde o un fundido con el dedo por encima o por debajo de la fila es más preciso (y no se ajusta). Los botones sobre la forma de onda siguen lo seleccionado — una región (dividir, duplicar, invertir, ganancia, eliminar…), una selección de tiempo (fundido de entrada, fundido de salida, silencio, recortar, ajustar, copiar, cortar, pegar, eliminar, bucle, normalizar; todo Twilight es su propio módulo) — y **⋯** muestra todos los botones. Deshacer ↶ y Rehacer ↷ siempre están ahí; el scrub se activa en el ⚙.
0ea89635|- **En Sapphire** (0.78) **Deshacer** ↶ y **Rehacer** ↷ están siempre en la fila superior: en el Tracker, el piano roll, un canal, el master. La pantalla de un canal tiene un **teclado** abajo (**⌨ Teclas** lo abre o lo pliega; se recuerda): varios dedos tocan acordes, un dedo deslizándose toca cada tecla por la que pasa; − y + cambian la octava, Vel la fuerza con que toca. Suena a través del instrumento, los efectos y el master del canal, así que cualquier cambio se oye al momento. En el piano roll, una nota seleccionada tiene su propio punto de duración; con varias, un punto abajo a la derecha de la selección muestra su duración común (o "mixta") y las cambia todas; el anillo de arriba a la derecha las estira en proporción.
af654300|- **Reproducción** (0.81): el botón junto al transporte indica cómo avanza — **→ Adelante** sigue más allá del final hasta que pares, **↺ Bucle** vuelve a donde empezó cuando termina el contenido (o el marcador de fin). ⟳ sigue repitiendo entre los marcadores.
06dedf82|- **Las cabeceras del Tracker** (0.81) tienen **S** (solo: solo suenan los canales en solo) y **M** (silencio) — desde la 0.86, dos botones redondos de vidrio esmerilado claro que se iluminan en su color al activarse; en horizontal, el osciloscopio ocupa la mitad inferior de la cabecera. La pantalla de un canal tiene S junto a M. En el piano roll, arrastrar en cualquier punto del recuadro de una selección mueve todas las notas seleccionadas.
b75fb84b|- **La columna del master** (0.84) es la primera del Tracker — a la izquierda (en vertical) o arriba (en horizontal), tan ancha como un canal: su nombre y su osciloscopio; toca su cabecera para abrir su pantalla. No es un canal, así que no se puede mover ni quitar, y los canales que se arrastran sobre ella quedan justo después.
f147978e|- **La automatización del master, en bloques** (0.85): la propia columna del master contiene los bloques de su volumen — la mezcla (0.86). Un toque en un hueco: + Bloque aquí (cuatro pulsos, al nivel de ese punto), o + Fila de automatización para el tempo o sus efectos, en filas (AUTO M) a su lado, como en un canal. Toca un bloque para seleccionarlo, otra vez para dibujarlo; arrástralo para moverlo; mantenlo pulsado para Editar, Duración, Eliminar. Los bloques de una fila no se solapan; fuera de ellos la curva se mantiene. Una canción con curvas de master antiguas recibe un bloque por curva, sobre sus puntos (el mismo sonido).
d617af01|- **Una canción nueva empieza sin canales** (0.87): el **+** del Tracker añade lo que la canción necesita, una cosa a la vez — un bloque (en un canal de instrumento nuevo, en el cursor), audio (un canal de audio nuevo), un canal vacío, un bloque de mezcla en el master o una fila de automatización del master. Las cabeceras muestran un nombre corto: el del canal, o su número y lo que toca.
88450121|- **El master funciona como un canal** (0.87): un toque en un hueco suyo abre el mismo menú pequeño — + Bloque (la mezcla en su columna; el de la fila en una fila), + Automatización (el tempo, sus efectos), Pegar; mantener y mover marca sus bloques junto con los de los canales (se mueven, copian y eliminan juntos); un bloque seleccionado tiene un punto de duración al final.
2c5593c9|- **La vista** (0.87): Más… → Vista: sigue a la aguja (solo mientras suena la canción; un dedo en la cuadrícula la pausa un momento) o se queda donde la dejes. Tocar un bloque, una selección o una edición nunca la mueve, ni en el Tracker ni en el piano roll. Los nombres cerca del borde continúan bajo el lado que se difumina en lugar de partirse en una columna de letras.
2c942752|- **La columna de un canal es toda de sus bloques** (0.85): la franja estrecha de volumen de la derecha ya no está. El volumen de un canal se automatiza como cualquier otra cosa: + Automatización → Mezcla → Volumen, en su propia fila.
9c0723b4|- **Añadir después / Añadir antes** (0.85): el menú de un canal (mantén pulsada su cabecera, o el ≡ de su pantalla) añade un canal vacío justo después (a su derecha, o debajo en horizontal) o justo antes.
9e8a5ed6|- **Opciones de una nota** (0.85): Copiar, Eliminar, Ajustar, Más… aparecen al mantener pulsada una nota, o para un grupo de dos o más notas — no al dibujar o tocar una nota. Flotan apartadas del anillo de estiramiento y del punto de duración del grupo.
90cf1f6a|- **Marcar bloques** (0.84): mantén pulsado en la cuadrícula del Tracker y mueve el dedo: los bloques por los que pasa quedan marcados juntos (un bloque ya seleccionado se suma) y un recuadro claro los rodea. Arrastrar en cualquier punto de ese recuadro los mueve todos, en el tiempo y entre canales (los bloques de automatización mantienen su fila). Sus pastillas (0.86): **Copiar** (tal como están colocados), **Eliminar**, **Listo**; el menú rápido de un hueco tiene entonces **Pegar**: el primer bloque ahí, el canal más bajo en ese, los demás donde estaban. Un toque en un hueco los suelta; un toque en un bloque lo selecciona solo. Mantenido quieto y soltado, un bloque sigue abriendo su menú, y un hueco, su menú rápido.
4ddf678e|- **Dibujar mientras suena** (0.84): mientras la canción suena, las notas dibujadas o movidas en el piano roll quedan en silencio (suenan cuando llega la aguja); en parada, suena una nota guía cada vez que una nota se arrastra arriba o abajo. **↺ Bucle** vuelve en cuanto termina el último bloque; si empieza en el silencio posterior, ese silencio se reproduce una vez primero.
5a8b65d0|- **Los canales de Sapphire** empiezan vacíos. Toca la cabecera de un canal en el Tracker para abrir su pantalla y usa **+ Añadir** para incluir módulos: instrumentos (Kadavra Console, oscilador, sintetizador FM, cuerda pulsada, sampler, SoundFont, caja de ritmos, patch modular), el arpegiador, efectos. Cada módulo se suma al sonido en su lugar, de arriba abajo, y nada se reemplaza: un efecto actúa sobre lo que va antes, así que en oscilador → Wagner → oscilador el segundo oscilador suena sin efecto. Arrastra una caja para reordenar; su ≡ la copia (pégala en cualquier canal con + Añadir), la duplica o la quita.
89461f34|- **Kadavra Console** (0.63): + Añadir → Kadavra Console — el banco de sonidos propio de la app, redondo y suave, a los 32 kHz de una consola: los 128 instrumentos General MIDI por familia (piano, percusión cromática, órgano, guitarra, bajo, cuerdas, conjunto, metales, lengüeta, flautas, synth lead, pads y efectos, étnicos, percusivos, efectos de sonido), las voces Kadavra (Upright Piano, Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Spiccato Strings, Breathy Flute, Aero Pad, Sky Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle, Console Chirp) y tres kits en el mapa de batería General MIDI (Console; Bossa, con escobillas, aro y surdo; Aero, con gotas de agua y cristal). Suena como un módulo SoundFont (envolvente, tono, nivel). También aparece en la lista de SoundFonts del banco. Créditos: piano, Salamander Grand Piano V3 de Alexander Holm (CC-BY 3.0); cuerdas, metales, maderas y piano vertical, VSCO 2 Community Edition de Versilian Studios (CC0); láminas, arpa, clave, saxo, kalimba y percusión, VCSL (CC0); el resto lo sintetiza Kadavra.
c93b8052|- **Console Bank 2** (0.82): los instrumentos responden al toque. El piano tiene cuatro dinámicas grabadas, los instrumentos percutidos y pulsados un ataque más suave y oscuro, las grabaciones sus tomas suaves y fuertes: toca suave y cambia el sonido, no solo su nivel. Cuerdas, metales y maderas ahora son grabaciones. El teléfono suena mientras se mantiene la tecla; el antiguo es Console Chirp. A velocidad máxima, todos los demás instrumentos suenan como antes, y las canciones hechas con el primer banco lo conservan.
8fdfb3d1|- **Canales de automatización** (0.64): en el Tracker, + Automatización (un toque en un hueco) añade un canal de automatización junto al canal, tan ancho como un canal, para uno de sus parámetros; su cabecera dice AUTO y lo que mueve, y una línea translúcida marca el valor por defecto del parámetro. Sus bloques muestran su curva; Editar la abre para dibujar: con **✎ Dibujar** activado, un dedo que pasa traza la curva, punto unido a punto con rectas (un zigzag que sigue al dedo, nunca escalones; lo que cubre se reemplaza), dos dedos mueven y hacen zoom; **✋ Mover** desplaza con un dedo como antes. Un toque añade un punto, arrastrar mueve uno, mantener pulsado cambia su forma (escalón, recta, curvas); el valor por defecto se ve como una línea translúcida. Desde la 0.83, un ajuste automatizado de delay o reverb se calcula junto a la reproducción, no dentro de ella, así que una línea en movimiento no arriesga un clic; un renderizado lo aplica igualmente en su sitio, siempre igual.
2299af3f|- **El Tracker en horizontal** (0.66; en General desde la 1.2.0): General (el ⚙ de la barra) → TRACKER **⇅ Vertical** / **⇆ Horizontal** — el tiempo de izquierda a derecha, los canales en filas, sus cabeceras a la izquierda, números de compás arriba, canales de automatización como filas bajo su canal; notas y curvas suben. Todo funciona igual, girado; la elección se recuerda.
5cf17098|- **Sonido de inicio** (0.67–0.75): al abrir la app, una vez cargada, suena el sonido de Kadavra y el logo cobra vida en menos de un segundo — sus puntos rellenitos y brillantes llegan desde todas partes con el golpe del sonido, cada uno con vida propia, giran alrededor de la esquina superior izquierda cada vez más rápido y luego se juntan en el logo con un leve rebote, apagándose su brillo, donde nace el logo; la pantalla de detrás se enfoca desde un desenfoque. Lo marca el propio sonido (no el giro de la pantalla). El botón **Sonido de inicio** del Manual lo desactiva o activa. Los puntos del logo son ligeramente nacarados, sin sombra (0.74).
a7d84768|- **El banco de sonidos**: los SoundFonts y samples que importas quedan en la app para todas las canciones (+ Añadir → SoundFont o Sampler los lista, con Importar). Un módulo SoundFont muestra su preset en grande (‹ ›, Presets… con búsqueda) y tiene su propia envolvente, tono y nivel; "Guardar en el banco" guarda un módulo con sus ajustes. Una canción copia lo que usa.
debb07de|- **Otros formatos de instrumento** (0.61): Importar… en la lista de SoundFonts admite un .sf2, un **.sf3** (sus samples comprimidos decodificados) o un **.zip** (o .dslibrary) de instrumentos **SFZ** o **DecentSampler** con sus samples — cada uno se convierte en un preset de un SoundFont del banco: se conservan zonas de tecla y velocidad, notas raíz, afinación, volumen, panorama, bucles y la envolvente de volumen (no filtros, modulación, disparos de release ni keyswitches; de los round robin, el primero).
6df584d1|- **El sampler**: + Añadir → Sampler toma un sample del banco, cualquier archivo de audio (WAV, MP3, FLAC, OGG…) o una pista en el cursor. En SAMPLE, arrastra S y E para quedarte con un momento, L para hacer bucle; Normalizar, Hallar nota (ROOT afinado), Invertir, fundidos, Cortes (en los transitorios o iguales, uno por tecla), una vez o mientras se mantiene, con su propia altura o la de las teclas.
3f572e80|- **La caja de ritmos**: + Añadir → Caja de ritmos. PADS: 16 pads (toca uno para oírlo y editarlo), cada uno un golpe sintetizado (bombo, caja, palmada, charles, toms, aro, cencerro, platillo, clave, zap, ruido, gota de agua, shaker) o un sample (banco, una pista, cualquier archivo de audio), con afinación, caída, nivel y panorama; PAD: tono, chasquido, drive, grupo de corte (el charles cerrado corta al abierto), invertir, inicio y fin de un sample; KIT: Boom, Punch, Synthwave, Bossa (bombo de fieltro, aro, escobilla, shaker, surdo, agogó, triángulo, pandero; algo de swing), Aero (bombo redondo, chasquido, gotas de agua, burbuja, cristal, campanita, destello), Crushed, Lo-fi, Trap, Techno. PASOS: una cuadrícula de los pads sobre el bloque del canal (+ 1 compás crea uno): toca un paso para activarlo o desactivarlo, mantenlo pulsado para editarlo — velocidad, probabilidad, ratchet (el golpe repetido dentro del paso, con altura y velocidad variando), cuadrícula (1/8, 1/16, 1/32, tresillos), swing, rellenar un pad (cada paso, contratiempos, pulsos…). Los pasos son notas normales: el Tracker y el piano roll también los muestran. Un paso puede tocar su pad **al revés** (REVERSE; las teclas una octava y una tercera por encima de los pads, 52–67, los tocan al revés).
2278eb03|- **Breaks**: KIT → Cortar un break… — un loop (del banco, de una pista en el cursor o de cualquier archivo de audio) cortado en sus golpes o en 8 o 16 trozos iguales sobre los pads (se cortan entre sí), afinado para durar 1, 2 o 4 compases al tempo de la canción, y su propio orden escrito en un bloque nuevo, listo para reordenar, repetir e invertir.
83a59278|- **Stutter** (+ Añadir → Breaks y suciedad): un beat repeat — cada pulso, 2 pulsos, compás…, desde DÓNDE y DURANTE CUÁNTO, se captura y repite un trozo de la CUADRÍCULA (1/4 a 1/64, tresillos), cada repetición con más FADE y PITCH, al revés si se pide, con una PROBABILIDAD decidida siempre igual. **Crusher**: drive hacia una forma (suave, dura, pliegue, rectificación), frecuencia de muestreo, bits, tono, salida. Ambos funcionan también en pistas, buses y el master, al pulso de la canción.
56ed95eb|- **Synthwave** (0.62): + Añadir → **Sintetizador FM** (dos operadores: RATIO, DEPTH, DEPTH DECAY, DEPTH HOLD, FEEDBACK — pianos eléctricos, campanas, bajos), osciladores con hasta 7 voces al unísono (un supersaw); efectos **Chorus** (modos I, II, I+II o libre) y **Pump** (el nivel baja en cada pulso, 1/8, 1/2 o compás y vuelve siguiendo una curva: el bombeo de sidechain al ritmo de la canción).
76ff0a08|- **Módulos más profundos, sin presets** (0.65): los sonidos se construyen, no se eligen — + Añadir ofrece solo módulos. **Cuerda pulsada** (Karplus–Strong): BRIGHTNESS (de fieltro a púa), RING (segundos hasta apagarse en el do central; las notas graves duran más), POSITION (cerca del puente fino, en el centro redondo); con la envolvente, el filtro, los LFO y la modulación de cualquier módulo — guitarras, arpas, kotos, bajos, campanas pulsadas. Todo módulo de oscilador, FM y cuerda tiene un modo de filtro **FORMANT** (tres resonancias vocálicas: el deslizador de corte pasa a ser VOWEL, u o a e i, y se mueve con la envolvente del filtro, los LFO y la modulación — bajos que hablan, coros, barridos de vocales) y **DRIVE** (saturación tras el filtro).
b02c1284|- **El engranaje por páginas** (1.5.3): primero los ajustes del propio estudio, luego Pantalla, Idioma (English, Português, Español, 日本語), Sonido y Diagnóstico. Un botón con varios valores abre una pequeña lista con ellos.
b156528d|- **Reproducción estable** (1.5.2): la salida arranca con el búfer que este teléfono necesita y lo recuerda, para que reproducir y reanudar no hagan clic; el limitador del master baja los picos antes de que lleguen, así que nada satura; los medidores caen a cero al parar. Si el teléfono aún hace clic: engranaje → **Salida estable**.
a2492671|- **De borde a borde** (1.5.1): en horizontal la ventana ocupa toda la pantalla y sus filas de botones nunca se desplazan (en una pantalla estrecha se dibujan un poco más pequeñas). En Kadavra y Lambda cada lugar tiene su propio tiempo y no hay M. En el canal de Sapphire el teclado aparece mientras un instrumento o el arpegiador está abierto.
510906e3|- **La ventana, ordenada** (1.5.0): en horizontal el estado va junto al logo y el mezclador ocupa toda la altura a la derecha. El Importar de Kadavra pasa a Expulsar cuando la pista ya tiene su audio. En Sapphire un canal se abre con una fila compacta (menú, nombre, su osciloscopio, cerrar) — su volumen y panorama están en el mezclador; la fila del master está arriba del mezclador. Con el Tracker de izquierda a derecha, el botón de la cuadrícula está en su esquina. El master tiene un limitador: las mezclas fuertes se bajan en vez de saturar.
b7b672c3|- **La ventana horizontal** (1.4.0): en horizontal la app es una sola ventana — el mezclador de lado a la derecha, el teclado de un canal abajo; ⚙ → Islas para las columnas antiguas. ⚙ → Idioma: Português, Español. Slides: el punto es donde llega el glide (de lado y arriba o abajo); dos dedos de lado: el ataque del vibrato.
99d5d6ca|- **Slides** (1.3.0): en el piano roll, Slide en una nota y luego ∿ para darle forma — arrástralo, arrastra su punto, pellizca para el vibrato; mantén pulsada una segunda nota para conectar. Dos toques rápidos eliminan una nota (General → NOTAS). Pantalla completa: ⚙ → Barra de estado.
5e3e23f4|- **Un módulo a la vez** (1.2.0): en un canal de Sapphire toca el nombre de un módulo para abrirlo sobre todo el estudio; el ˅ de su cabecera (1.3.0) trae de vuelta el resto. El LFO 1 está bajo ENVELOPE, el LFO 2 bajo FILTER. Toca una nota para ver sus botones; mantén pulsado un hueco para marcar dónde pegar. La automatización dibuja con ✎ activado. **Horizontal** está en el ⚙.
955e26ec|- **Estudios independientes** (1.1.0): cada estudio reproduce y exporta por su cuenta. **⚙** en cada estudio: exportar, scrub, ajustes de la app y diagnóstico. **Procesar** pone el resultado en su sitio; **Vista previa** lo reproduce. **Qué hacer** está tras el ?. En Sapphire el teclado de un canal abierto está abajo, en el lugar del mezclador.
071af147|- **Kadavra 1.0** (1.0.0): la primera versión completa — todo lo anterior, junto.
f5336e78|- **Efectos** (0.99.5): **EQ dinámico** (+ Añadir → EQ), **Delay de cinta** y **Convolver** (+ Añadir → Espacio), y las salas Studio, Spring y Vast de Wagner. El convolver es el efecto más pesado: en un teléfono más lento mantén su LENGTH corto.
5210faa2|- **Más sonidos** (0.99.4): doce presets de instrumento nuevos (‹ › en un instrumento por capas), kits de batería Lo-fi, Trap y Techno, y VARIATION en un SoundFont (cada nota algo distinta, para que las notas repetidas suenen tocadas).
5ea2835e|- **Herramientas de mezcla** (0.99.3): **Multibanda**, **De-esser** y **Transitorio** en + Añadir → Nivel. Un **Compresor** o **Gate** en un canal puede escuchar otro canal: toca **Clave: propia** en su caja para elegir (el bombo que hace ducking al bajo). En el piano roll, ⋯ → **Más ediciones…**: cuantizar (completo o a medias), swing, humanizar, crescendo, velocidades, invertir en el tiempo, invertir alturas, rasgueo.
662170e1|- **Teclado y TalkBack** (0.99.2): con TalkBack, cada tecla del teclado de un canal se anuncia cuando el dedo la encuentra; un doble toque la toca.
76b312c2|- **Baja latencia** (0.99.1): lo que tocas se oye antes — el búfer de salida es tan pequeño como permite el teléfono. Si la reproducción hace clic en tu teléfono, activa **Salida estable** (botones del Manual): un búfer mayor, algo más de retardo.
24a56641|- **Canciones como archivos .kdv** (0.99): Sapphire → **Proyectos** guarda cada canción como un .kdv en **Documents/Kadavra/Projects** (permítelo una vez): carpetas, guardar, abrir, renombrar, color, mover, duplicar, eliminar; **Importar** canciones o una carpeta de ellas; **Exportar** algunas o todas, con el audio dentro o sin él. Al abrir una, encuentra sus sonidos en la app, en tus carpetas de samples o en el teléfono. **Carpetas de samples** (General → Banco de samples…): cualquier carpeta del teléfono con sonidos, tantas como quieras.
716f0eec|- **Micrófono y bucle** (0.98): el icono de **micrófono** junto a grabar graba en el lugar seleccionado; el icono de **señal** de la barra te permite escucharlo. **Bucle** vuelve al inicio cuando termina el último compás.
9a34b39e|- **Vídeo del campo** (0.97, Lambda): Exportar… → **Vídeo del campo** crea un MP4 del Campo — el campo moviéndose, el punto que lee su sonido y ese sonido.
fc160249|- **Console Bank 3** (0.96): el Kadavra Console tiene seis familias propias más — **Experimental**, **Breakcore**, **Hyperpop**, **Dreamcore**, **Era de las consolas**, **Nostalgia** — y los kits **Breakcore**, **Hyperpop**, **Chip** y **Lo-fi**. Las canciones hechas antes conservan el banco con que se hicieron.
28ad6150|- **Hoja de exportación, balance del master** (0.95): el **Exportar…** de Kadavra y Lambda pregunta QUÉ, DÓNDE (el teléfono, Sapphire, un banco de samples), RANGO y CALIDAD, y luego **Exportar ahora**. En M, **M PAN** equilibra la mezcla del estudio (Sapphire: MASTER PAN en su mezclador). General → **CABECERAS DE CANAL**: Ganancia, Panorama, Volumen mostrados en las cabeceras del Tracker.
933dfba1|- **Wavetable** y **Granular** (0.94): + Añadir → **Wavetable** — hasta ocho cuadros, cada uno un ciclo dibujado con el dedo o con las barras de sus armónicos (aditivo); **POSITION** transforma uno en otro (MOD → ancho de pulso lo mueve); Forma…, Suavizar, Dibujado ↔ Armónicos, + Cuadro. + Añadir → **Granular** — un sample en granos: GRAIN POS (la línea sobre la forma de onda), GRAIN SIZE, DENSITY, SPRAY, SCAN (0 lo congela), PITCH RAND, WIDTH; MOD → inicio del sample mueve el lugar de los granos.
cbe00748|- **Field** y **Biology** (0.93, Lambda): Field convierte una semilla en un campo matemático, que se ve en su panel y se oye con una voz **armónica** o de **conjunto** — **libre** (se desliza durante su duración) o **al tempo** (BARS, y un STEP que lo lee y lo golpea en la cuadrícula). Biology hace crecer un organismo sonoro sobre la pista seleccionada: granos, criaturas resonantes y ecos que la escuchan, desde una fuerza AT START hasta otra AT END a lo largo de una CURVE.
7df51e75|- **Proyectos** (0.92): las canciones de Sapphire viven en carpetas del teléfono (Kadavra/Projects): **Guardar** (en su carpeta; también se guarda sola unos segundos después de cada cambio), **Guardar como nueva…**, **Abrir**, **Renombrar** (también la carpeta), **Color**, **+ Nueva canción**. Los clips de audio pueden durar hasta veinte minutos: a partir de dos se leen del almacenamiento mientras suenan.
f68650c0|- **El mezclador de Sapphire** (0.91): hasta 64 canales abajo mientras Sapphire está abierto — cada uno iluminado con su nivel, **M** y **S**; siete a la vez, los demás deslizándose bajo el master. Mantén pulsada una tira: **Silenciar todo** o **Restablecer**. La columna de la derecha es el volumen del canal seleccionado (o del master, con M elegido); **Ganancia · Panorama · Volumen** abre sus deslizadores. Los estudios se cambian con los botones bajo la cabecera (KADAVRA, SAPPHIRE, LAMBDA).
8b0f0a2c|- **Tres estudios** (0.90): la cabecera es fija — Kadavra, Sapphire, Lambda — y un toque abre uno donde se dejó. Cada uno tiene sus siete lugares: los **1–7** del mezclador (un toque abre un lugar; los vacíos son más oscuros) y **M**, la mezcla del estudio con su propio master. El **Exportar…** de Kadavra y Lambda envía este audio, la mezcla o todos los audios al teléfono, a Sapphire (un canal de audio nuevo) o a un banco de samples. Sapphire guarda los proyectos.
5fd0dd58|- **General** (0.89): el ⚙ junto al Tracker — tempo de la canción, compás, filas por pulso y escala; **Exportar…** (la mezcla de la canción, cada canal o MIDI; los compases; a una carpeta del teléfono, a Kadavra o a un banco de samples; WAV 16, 24 o 32 bits flotante), **Importar…**, **Bancos de samples…**. Los canales nuevos salen del **+** tras el último canal y del **+** en la línea tras el seleccionado. Un bloque, un grupo o una nota arrastrados a un borde llevan la vista consigo.
6c00903e|- **Bancos de samples** (0.89): carpetas de sonidos en el teléfono, dentro de una carpeta de Kadavra elegida una vez. Cada uno tiene un nombre (el de su carpeta: renombrar uno renombra la carpeta) y un color. El + Audio de un canal de audio: **Importar audio** (directo), **Importar al banco de samples**, **Importar del banco de samples** (Nuevo trae un archivo y lo guarda ahí).
bd2a8b21|- **Movimiento** (0.88; su sección se fue en la 1.1.0 — los sonidos conservan sus movimientos, MOD mueve parámetros): la sección **MOTION** de una capa de oscilador, FM o cuerda tiene una pestaña por parámetro — VOL, CUT, RES, PITCH, PAN, PW, RESO — cada una con una **Envolvente** (retardo, ataque, hold, caída, sostenido, release, cantidad en las unidades del parámetro) y un **LFO** (forma — seno, triángulo, sierra, cuadrada, aleatoria, deriva, rampa — velocidad o tempo, retardo, ataque, cantidad, global: todas las notas en un LFO o cada una con el suyo). El gráfico lo dibuja en movimiento; un • marca las pestañas que se mueven. SOURCE → **+ Onda** pone hasta tres ondas más bajo la capa (forma, intervalo, ajuste fino, nivel), todas bajo sus envolventes y su filtro. FILTER → **RESONADOR**: un filtro peine afinado a la nota (relación, semitonos, resonancia, amortiguación). La cabecera del sonido tiene **+ Capa** para una capa con su propio esquema.
28140fa5|- **Canales de audio**: + Canal → Canal de audio (o + Añadir en un canal vacío → Canal de audio). Sus clips son audio, sin notas: **● Grabar** graba el micrófono desde el cursor mientras suena la canción (usa auriculares), o trae audio del banco, de una pista de Kadavra o de cualquier archivo (Importar…); en el Tracker, un hueco del canal ofrece + Audio ahí. Un clip se mueve y cambia de tamaño como un bloque. En la pantalla del canal: GAIN, PITCH, MODE — **cinta** (su propia velocidad; la altura la cambia) o **warp** (estirado al clip: sigue el tempo y la cuadrícula, altura aparte; FIT a 1–16 compases), LENGTH mientras dura, START en el archivo, fundidos, REVERSE, LOOP. Efectos y automatización como en cualquier canal.
5e82ebb9|- **Ratchets en cualquier nota**: RATCHET, ROLL PITCH y ROLL VELOCITY están en la página NOTE (y en el paso de la cuadrícula de batería).
5ddf729e|- **Qué hacer** (tras el ?) enumera cosas que hacer ("estirar un sonido", "limpiar ruido", "hacer un drone", "escribir una canción") y abre el estudio y el módulo que las hacen.
22e721ff|- **Procesar** renderiza el módulo sobre la pista (o un rango) y pone el resultado en su sitio (Deshacer lo revierte); **Vista previa** reproduce un fragmento corto.
7ff308cb|- **Importar/Exportar**: WAV, FLAC u Opus; frecuencia de muestreo, dither, mono, etiquetas y masterización en **Opciones**; toda exportación renderizada se mide y se vuelve a leer.
c892db9c|- **Cada lugar por su cuenta**: en Kadavra y Lambda cada lugar se oye y se ve en su propio tiempo (1.5.1: sin M); los medidores están en **Medidores**.
e9a1d0a5|- **Privacidad**: Kadavra no accede a internet y no recopila nada; los proyectos y grabaciones se quedan en el teléfono.
0ae3a4da|## Mouton
c3184fc5|Estiramiento espectral del tiempo: Extreme (nubes suaves, hasta 100x) o Vocoder (ataques conservados, congelación, difuminado, altura).
3144e2be|### ESTIRAMIENTO
15ff8b0d|El modo, cuánto más largo se vuelve el sonido y (Extreme) su ventana y semilla o (Vocoder) la altura.
8f4e9c9b|### VOCODER
9bd4e913|El análisis del vocoder (tamaño de FFT, solapamiento, ventana), el difuminado y la congelación espectral.
b1c5c1c1|### CORTES (avanzado)
b604dee9|Corta la entrada en trozos y los reordena antes de que este módulo la procese (una etapa previa).
4b262dc1|### Controles
fbe8b9fe|- **ATAQUES**: Vocoder: los ataques se mantienen tal cual en lugar de difuminarse con el estiramiento.
106a7694|- **FACTOR**: En cuántos trozos se corta la entrada antes de procesarla (2 a 512); se reordenan al azar (con semilla).
47358db3|- **FFT**: Tamaño de análisis del Vocoder: mayor = afinación más fina, pads más suaves; menor = tiempo más preciso. Auto: según la frecuencia.
00fe1d85|- **CONGELAR**: Vocoder: mantiene el sonido en CONGELAR EN durante este tiempo (0 = sin congelación); el resto suena estirado.
d01c4911|- **CONGELAR EN**: Dónde se mantiene la congelación espectral: 0 = el inicio, 1 = el final del material.
7dbf3732|- **MODO**: Extreme: Paulstretch (nubes suaves, cualquier duración). Vocoder: un vocoder de fase que conserva ataques, congelación, difuminado y altura.
06e708cd|- **SOLAPAMIENTO**: Solapamiento del Vocoder: 8× es más suave en estiramientos largos, 4× es más ligero.
9a6c82a8|- **AFINACIÓN**: Vocoder: cambia la altura en semitonos conservando la duración.
c44bf98c|- **SEMILLA**: La semilla aleatoria: la misma semilla con los mismos ajustes da siempre el mismo resultado; cámbiala para una variación nueva.
d45965fc|- **FORMA**: Ventana del Vocoder: Hann (por defecto) o Blackman-Harris (separa mejor los parciales cercanos).
d80cecf0|- **CORTES**: Activa o desactiva la etapa previa de cortes. Desactivada: el módulo procesa la entrada tal cual.
d118e6c9|- **DIFUMINAR**: Vocoder: difumina el espectro en el tiempo; más alto = más lavado, fantasmal.
f647d032|- **ESTIRAMIENTO**: Factor de duración, de 1x a 100x. 8x convierte 10 s en 80 s. La altura no cambia; los ataques se disuelven en textura.
9fcbded2|- **VARIACIÓN**: Cuánto difieren las duraciones de los cortes: 0 = cortes iguales, 1 = las duraciones varían hasta ±90%.
2d4867b0|- **VENTANA**: Ventana de análisis, de 0,05 a 1 s. Las ventanas cortas conservan más ritmo pero suenan granuladas; las largas dan drones suaves y difusos.
5dc71550|## Safo
e7c359db|Síntesis granular avanzada: miles de granos diminutos leídos de una pista o del micrófono, sin conexión (Procesar) o en directo (En directo).
efc2075b|### GRANULACIÓN
5d73b5f2|Los granos en sí: su tamaño, cuántos por segundo, cuán dispersos en el tiempo, el espacio y la altura.
9f9d6be7|### FORMA DE ONDA
7ae1b479|De qué parte de la fuente se leen los granos: la región del bucle, su velocidad de lectura, el modo de lectura y la duración de salida.
c1f6a965|### ENV. (avanzado)
4ac5e508|La forma de la envolvente de cada grano: cómo entra y sale.
72f37989|### FX (avanzado)
e0d88d00|Efectos tras los granos: efectos Magia, reverb y congelación.
b43f6b5d|### FORMA (avanzado)
e035d2de|Cada grano: su propio filtro, un nivel aleatorio, posiciones ajustadas a puntos, la probabilidad de sonar.
cf1a1db5|### MOD. (avanzado)
5ad0ae27|Un LFO y una envolvente a lo largo de la duración, cada uno moviendo posición, altura, tamaño, densidad, panorama o filtro.
06d8fdfd|### CAPA
380aae55|Una segunda fuente mezclada (otra pista) y los presets de Safo: elegir, guardar, eliminar.
e9531dfd|### INTERPRETAR
2767b25f|Controles grandes para tocar en directo: un pad (en horizontal: dónde lee; en vertical: altura) y CONGELAR.
f57ef487|### ENTRADA (avanzado)
919d3d86|En directo desde el micrófono: cuánto dura la ventana granulada y cuán atrás del audio más reciente termina.
c94e34a8|- **CANTIDAD**: Cuánto efecto Magia se aplica, de 0 a 1.
6455612a|- **ATRÁS**: Micrófono: cuán atrás del audio más reciente termina la ventana, de 0 a 600 s; más de 1 min atrás requiere una grabación.
319d1913|- **PROBABILIDAD**: La probabilidad de que suene cada grano: menor = texturas más escasas y rotas.
fa695b61|- **DISPERSIÓN DE CORTE**: La frecuencia del filtro de cada grano se mueve al azar hasta este número de octavas: una nube chispeante y variada.
6598e4b5|- **CORTE**: La frecuencia del filtro de los granos.
cede8f83|- **CAÍDA**: Fundido exponencial a lo largo de cada grano: 0 = ninguno, 1 = fuerte (granos percusivos).
b216b330|- **ELIMINAR**: Elimina uno de tus presets.
23f20213|- **DENSIDAD**: Granos iniciados por segundo, de 1 a 500 Hz. Los valores bajos dan clics o notas separadas; los altos, una nube continua.
fbf12d48|- **DESVIACIÓN**: Retardo aleatorio del inicio de cada grano (0 a 1 del tiempo entre granos): 0 = pulso regular, 1 = disperso.
876e7dea|- **FIN**: Final de la región del bucle en la fuente (tiempo).
b70d2c3c|- **ENV.**: Envolvente interna de cada grano: Hann (suave), triángulo, Gauss (suave y estrecha) o rectángulo (bordes duros, clics).
4c5c4f8c|- **CICLOS DE ENV.**: Cuántas veces se repite la envolvente dentro de un grano: más ciclos = un trémolo dentro del grano.
cd538a33|- **PROF. DE ENV.**: Cuánto (y en qué sentido) mueve la envolvente su destino (0 = desactivado).
4e2025ce|- **FASE DE ENV.**: Dónde empieza la envolvente del grano dentro de su ciclo (0 a 1).
2577f02c|- **FORMA DE ENV.**: La forma de la envolvente: subiendo, bajando, o subiendo y luego bajando.
2b438e17|- **ENV. A**: Qué mueve la envolvente a lo largo de toda la duración (en directo se repite).
67e0afe5|- **FILTRO**: Cada grano pasa por su propio filtro: paso bajo (más oscuro), paso alto (más fino) o paso banda (una banda afinada).
0537e2c5|- **ENFOQUE**: Modo PROB: cuánto se concentran los granos en las partes más fuertes (posiciones elegidas en proporción a nivel^(3 x ENFOQUE)).
1ba1a1fd|- **CONGELAR**: En directo: mantiene la reverb y el material actuales mientras suena.
7c676c70|- **CONGELAR EN**: Sin conexión: congela la reverb en esta fracción del resultado y luego la deja sonar ('off' = nunca).
682ac787|- **GLISS.**: Deslizamiento de altura a lo largo de cada grano, en semitonos del inicio al final.
a74b94ad|- **GRANOS**: Patrón rítmico: suenan tantos granos y luego se saltan SILENCIO granos.
ecda96f5|- **TAM. GRANO**: Duración de cada grano, de 5 ms a 1 s. Los granos cortos zumban y difuminan la altura; los largos mantienen reconocible la fuente.
07dd5742|- **VARIACIÓN**: Oscilación de altura rápida y aleatoria por grano, hasta ± este número de semitonos.
4104916c|- **CAPA**: Una segunda fuente para Procesar/Vista previa: otra pista con audio, mezclada mediante MEZCLA DE CAPAS.
a3e1e28a|- **MEZCLA DE CAPAS**: Una segunda fuente (CAPA: otra pista) mezclada, con su propia semilla (Procesar/Vista previa).
4c79ae96|- **TONO DE LA CAPA**: La altura de la segunda fuente, sumada a AFINACIÓN.
1a3ca691|- **DURACIÓN**: Duración del resultado sin conexión en segundos (Procesar y Vista previa).
b31674d3|- **PROF. DEL LFO**: Cuánto mueve el LFO su destino (0 = desactivado). Se aplica al empezar cada grano: nunca un clic.
fedca71c|- **VELOCIDAD DEL LFO**: Lo rápido que se mueve el LFO.
5293fc32|- **LFO A**: Qué mueve el LFO: posición de lectura, altura, tamaño de grano, densidad, panorama o el filtro del grano.
ba839998|- **ONDA DEL LFO**: La onda del LFO: seno, triángulo o un nivel aleatorio por ciclo.
94c10732|- **BUCLE**: Modo nube: qué ocurre en los bordes del bucle: volver al inicio, ida y vuelta, o ida y vuelta con los granos leídos al revés a la vuelta.
d89d58d3|- **DISPERSIÓN NIVEL**: El nivel de cada grano se baja al azar hasta esta cantidad: nubes irregulares y naturales.
5fe545c3|- **MAGIA**: Un efecto sobre los granos: chorus, trémolo, ensanchamiento Haas, delay con fase o vibrato.
4833673b|- **PANEO**: Posición izquierda/derecha aleatoria por grano: 0 = centrado, 1 = totalmente abierto.
e27805d5|- **AFINACIÓN**: Transposición de cada grano en semitonos, por remuestreo.
83c8cd48|- **PRESET**: Puntos de partida (nube, brillo, lluvia, tartamudeo, pad congelado…) y los presets que guardaste; el bucle y la duración se mantienen.
5b1573a2|- **CUANTIZAR**: Posiciones de lectura ajustadas a este número de puntos del bucle (0 = en cualquier sitio): granos rítmicos y repetidos.
ffda2483|- **RAMPA**: Inclina la envolvente del grano: negativo = ataque rápido y fundido largo, positivo = crecida lenta y final rápido.
931428d8|- **RESON.**: La resonancia del filtro de los granos.
11974120|- **REVERB**: Cantidad de reverb en la nube de granos, de 0 a 1.
9082b556|- **INVERTIR**: Probabilidad de que un grano se lea al revés, de 0 a 1.
10124af1|- **LECTURA ALEAT.**: Desplazamiento aleatorio de dónde lee cada grano, como fracción del bucle: 0 = sigue al cursor, 1 = en cualquier punto del bucle.
e5cf9821|- **S&H**: Sample & hold: los valores aleatorios (desplazamiento de lectura, panorama, altura) solo se vuelven a sortear cada N granos (1 = cada grano).
1c11b00f|- **GUARDAR**: Guarda los ajustes de Safo como un preset de esta sesión (nuevo, o reemplazando uno tuyo).
a5035023|- **SILENCIO**: Patrón rítmico: granos que se saltan tras cada grupo de GRANOS. 0 = sin huecos.
5b303b91|- **SUAVE**: Filtro paso bajo en la salida (Hz); 'off' en 20 kHz. Suaviza nubes de granos ásperas o con clics.
c03556e8|- **FUENTE**: Dónde leen los granos: CLOUD recorre el bucle a la VELOCIDAD; PROB favorece las partes fuertes (ENFOQUE); FIELD deriva, moviendo lectura y altura (TURB).
eb87938f|- **VELOCIDAD**: Modo nube: lo rápido que la posición de lectura recorre el bucle (1 = velocidad original, 0 = congelado, negativo = al revés).
b7affdb3|- **APERTURA**: Desplazamiento fijo y aleatorio de altura por grano, hasta ± este número de semitonos (una nube como un acorde).
7be466e0|- **INICIO**: Inicio de la región del bucle en la fuente (tiempo).
a376673f|- **TURB**: Modo FIELD: velocidad y turbulencia del punto que guía la posición de lectura y la altura.
4a33a9af|- **VENTANA**: Micrófono: duración del audio que leen los granos, de 2 a 120 s. Más de un minuto requiere una grabación en curso.
593fa5c0|## Charon
ea638533|Ecualizador paramétrico: ocho bandas (campanas, shelves, filtros de paso, notch, tilt) dibujadas como una curva, con analizador, M/S y L/R.
f3795102|### BANDA
080b6e97|La banda abierta: activa, tipo, frecuencia, ganancia, Q, pendiente, lado y solo. Arrastra su punto en la curva.
ad331ffd|### EQ
bb22e283|El ecualizador entero: modo estéreo, salida, comparación A/B, presets, el analizador, restablecer.
"""

    private const val MANUAL_ES_2 = """
3ea65873|- **A/B**: Alterna entre dos ajustes, A y B, para compararlos; el que no se oye se conserva.
d08e5e36|- **ANALIZADOR**: El espectro detrás de la curva: la pista en el cursor antes de Charon, después, ambos o apagado.
7ea7f920|- **CAMPANA**: Campana (pico): realza o atenúa una región alrededor de su frecuencia.
b888567c|- **REALCE**: Realce (+) o corte (−) de la banda 1, ±24 dB: campanas, shelves y tilt. Los filtros de paso y el notch no tienen.
130ed3fc|- **BP**: Paso banda: conserva solo una región alrededor de su frecuencia.
58b4c046|- **COPIAR**: Copia el ajuste que suena al otro (A a B, o B a A).
c1ce2ef9|- **FREC.**: Frecuencia de la banda 1, de 20 Hz a 20 kHz: el centro de una campana, notch o paso banda; el codo de un shelf o filtro de paso.
eb6e7153|- **HI**: Shelf de agudos: realza o atenúa todo lo que está por encima de su frecuencia.
ac8019b3|- **HP**: Paso alto: quita lo que está por debajo de su frecuencia (12 a 48 dB por octava).
0024387f|- **LO**: Shelf de graves: realza o atenúa todo lo que está por debajo de su frecuencia.
fcb3ef9b|- **LP**: Paso bajo: quita lo que está por encima de su frecuencia (12 a 48 dB por octava).
1b200a7a|- **MODO**: Estéreo: cada banda en ambos canales. Izquierda/Derecha: bandas por canal. Mid/Side: bandas en el centro (L+R) o en los lados (L−R).
06c0cb80|- **NOTCH**: Notch: quita una región estrecha (zumbido, un silbido, una resonancia).
fda7999e|- **ACTIVO**: Banda 1 activada o desactivada; desactivada no hace nada (sus ajustes se conservan).
3b674b71|- **SALIDA**: Nivel tras las bandas, ±24 dB: para igualar el volumen antes y después (A/B a oído, no por volumen).
6ac9b22a|- **PK**: Campana (pico): realza o atenúa una región alrededor de su frecuencia.
54889451|- **PRESET**: Puntos de partida (voz, corte de graves, aire, notch de zumbido, M/S…) y los presets que guardaste.
4324a72f|- **Q**: Anchura de la banda 1, de 0,1 a 18: bajo = ancho y suave, alto = estrecho (campanas, notch); en filtros de paso, por encima de 0,71 aparece un pico resonante.
1270783e|- **RESTABLECER**: Todas las bandas vuelven a su valor por defecto (plano), modo Estéreo, salida 0 dB.
e55dc738|- **GUARDAR**: Guarda el ajuste que suena como un preset de esta sesión (nuevo, o reemplazando uno tuyo).
d543855b|- **SIDE**: En modo Izquierda/Derecha o Mid/Side: la banda 1 actúa en ambos lados, solo en el izquierdo (o mid) o solo en el derecho (o side).
9b0e5165|- **PENDIENTE**: La pendiente de la banda 1 como paso alto o paso bajo: 12, 24, 36 o 48 dB por octava.
db0d9234|- **SOLO**: Escucha una banda sola (su región como paso banda, o el propio filtro de paso) para encontrar qué cortar. Procesar lo ignora.
e73de0f2|- **INCLINACIÓN**: Tilt: más brillante o más oscuro, girando todo el espectro alrededor de su frecuencia.
88310cc6|- **TIPO**: La forma de la banda 1: campana, shelf de graves o agudos, paso alto o paso bajo, paso banda, notch o tilt (inclina todo el espectro alrededor de su frecuencia).
12d13631|## Wagner
7d7953cc|Reverb: salas (sala, hall, plate, cámara, catedral, ambiente) o convolución con una respuesta al impulso en WAV.
cb711ddd|### ESPACIO
f1048ced|El modo, la sala, su caída, tamaño, pre-delay, difusión, modulación, anchura y mezcla.
ff1a3101|### COLOR
eb8d9db3|Reflexiones tempranas, caída de graves y agudos, amortiguación, atenuación, congelación y reversa.
988f014b|### IR
96a7827a|Convolución: importa una respuesta al impulso en WAV, recórtala, normalízala o inviértela.
d43aa4c2|- **AMORTIGUACIÓN**: Absorción de agudos, de 0 a 0,95: más alto = paredes más oscuras y blandas.
297cc61b|- **DIFUSIÓN**: Difusión del sonido inicial, de 0 a 1: baja = ecos distintos, alta = un velo suave.
b98bba25|- **ATENUAR**: Baja la reverb mientras el sonido seco está fuerte y la deja florecer en los huecos: palabras y ataques más claros.
b374f9ff|- **TEMPRANAS**: Reflexiones tempranas frente a la reverb tardía: 0 = solo la cola, 1 = solo las primeras reflexiones (cercanía, las paredes de la sala).
d71ea7fd|- **CONGELAR**: Mantiene la reverb tal cual, sin fin; lo que llega ya no entra. Un pad a partir de cualquier momento.
28afa8a6|- **CAÍDA AGUDOS**: Cuánto suenan los agudos respecto al tiempo de caída: por debajo de ×1 la cola se oscurece al apagarse (por encima de 3 kHz), como en salas reales.
a29d4aa0|- **IMPORTAR**: Elige un WAV como respuesta al impulso (copiado al proyecto); el modo pasa a Convolución.
d8a1bc3c|- **DURACIÓN DEL IR**: Usa solo esta parte de la respuesta al impulso (off = toda, hasta 20 s): una cola más corta.
16321f9f|- **IR INVERTIDO**: Reproduce la respuesta al impulso al revés: el espacio crece en vez de apagarse.
ce385702|- **INICIO DEL IR**: Salta el principio de la respuesta al impulso (el silencio previo o el sonido directo).
876cbbac|- **CAÍDA GRAVES**: Cuánto suenan los graves respecto al tiempo de caída: ×2 = el doble por debajo de 200 Hz (cálido), ×0,5 = la mitad (apretado).
4477999c|- **MEZCLA**: Equilibrio entre seco y procesado, de 0 a 1.
d722ada8|- **MOD.**: Modulación lenta de las líneas de retardo, de 0 a 1: quita el zumbido metálico y añade un brillo parecido a un chorus.
bc8b994d|- **MODO**: Algorítmico (las salas) o Convolución: el sonido de un espacio o aparato real a partir de una respuesta al impulso en WAV.
2a40904c|- **NORMALIZAR**: Lleva la respuesta al impulso a una energía estándar, para que su volumen no dependa de cómo se grabó.
bc43655e|- **PRE-DLY**: Pausa antes de que empiece la reverb, de 0 a 250 ms (separa el sonido seco de la sala).
d344e049|- **INVERTIR**: Reverb invertida (solo Procesar): la cola crece hacia cada sonido en lugar de seguirlo.
c06ba83c|- **SALA**: La sala: sus retardos y reflexiones tempranas. Elegir una también ajusta la caída, el tamaño, el pre-delay y lo demás que sugiere.
b28737a7|- **RT60**: Tiempo de caída: segundos que tarda la reverb en bajar 60 dB, de 0,1 a 30 s.
2ad85713|- **TAMAÑO**: Tamaño de la sala, de 0,3 a 3: escala la longitud de los retardos (mayor = más espacioso y con densidad de ecos más lenta).
a1f2aac5|- **COLA**: Tiempo extra añadido tras la entrada para que la reverb termine de sonar, de 0 a 30 s.
2c530e2a|- **ANCHURA**: Anchura estéreo de la reverb, de 0 (mono) a 1.
0e999bf6|## Heisenberg
c8b50b95|Delay y distorsión en uno: ecos que pueden filtrarse y cambiar de altura en cada repetición, más saturación, plegado de onda y reducción de bits.
50995c7c|### DELAY
9fe26897|Los ecos: tiempo (libre o sincronizado al tempo), feedback por lado, mezcla, ping-pong, taps.
1af9ee07|### BUCLE
bbe30979|Qué ocurre en cada repetición: filtros, altura, saturación, vaivén; congelación; la cola.
3ada231e|### DIST.
c81e36fa|Distorsión: forma, drive, mezcla, nivel, el bit crusher y sobremuestreo 2x/4x.
bd2639d6|- **BITS**: Resolución del bit crusher, de 1 a 16 bits (menos = más áspero).
9af4f2f3|- **BPM**: El tempo que siguen los delays sincronizados (el de la sesión, fijado al ejecutar).
ef742271|- **DRIVE**: Con qué fuerza se empuja la señal contra la curva, de 0 a 1.
94d434b2|- **DRIVE DE FB**: Saturación dentro del bucle: cada repetición un poco más sucia y redonda.
ede45d0a|- **FB AGUDOS**: Filtro paso alto en el bucle de eco (20 Hz a 2 kHz, 'off' en 20 Hz): cada repetición se vuelve más fina.
ce26c5f2|- **FB GRAVES**: Filtro paso bajo en el bucle de eco (200 Hz a 20 kHz, 'off' en 20 kHz): cada repetición se vuelve más oscura.
90c60836|- **FEEDBACK**: Cuánto de cada eco vuelve: 0 = un solo eco, 0,95 = estelas muy largas.
09fad644|- **FEEDBACK D**: El feedback del lado derecho cuando VINCULAR está desactivado: repeticiones que duran más en un lado.
a6b738fc|- **SENSACIÓN**: Con SINCR.: normal, con puntillo (×1,5) o tresillo (×2/3).
16ef66a7|- **CONGELAR**: Mantiene lo que hay en el delay y lo repite sin fin; la entrada deja de entrar.
4f9110bc|- **NIVEL**: Nivel de salida tras la distorsión, de -24 a +12 dB.
e22c0879|- **VINCULAR**: Activado: ambos lados repiten con FEEDBACK. Desactivado: el lado derecho tiene su propia cantidad (FEEDBACK D).
4d61c835|- **MEZCLA**: Equilibrio entre seco y ecos, de 0 a 1.
cfb0abd0|- **PROF. DE MOD.**: Hace oscilar el tiempo del delay hasta esta cantidad: repeticiones tipo chorus o cinta.
f71ba03c|- **VELOCIDAD DE MOD.**: Lo rápido que PROF. DE MOD. hace oscilar el tiempo.
cbd78e06|- **ORDEN**: Si la distorsión va antes (pre) o después (post) del delay.
5574ee19|- **PING**: Ping-pong: los ecos alternan entre izquierda y derecha.
91e583fd|- **CALIDAD**: Ejecuta la distorsión a 2× o 4× la frecuencia: HARD y FOLD dejan de generar aliasing áspero. Algo más de CPU.
c5ee89b6|- **VELOCIDAD**: Retención de muestras del bit crusher, de 1 a 64 (más alto = frecuencia de muestreo efectiva más baja).
346c8aa1|- **FORMA**: Curva de distorsión: recorte suave, recorte duro, asimétrica, plegado de onda o reducción de bits. Aún sin sobremuestreo: duro, plegado y reducción generan aliasing.
2d4f039f|- **DESPLAZAR**: Cambio de altura aplicado de nuevo en cada repetición, de -12 a +12 semitonos (espirales que suben o bajan).
b6a31242|- **SINCR.**: El delay como valor de nota al tempo de la sesión (1/4 = un pulso). Libre: TIEMPO en ms.
e2e63e62|- **COLA**: Tiempo extra añadido tras la entrada para que los ecos terminen de sonar, de 0 a 10 s.
36ccd732|- **TAPS**: De 1 a 4 ecos repartidos por igual en el tiempo, alternando lados, los últimos más fuertes: patrones rítmicos.
d344d8cb|- **TIEMPO**: Tiempo entre ecos, de 1 a 2000 ms.
ff74207b|## Guglielmo
acc79453|Generador de ruido y drones (no necesita audio): un banco de filtros resonantes, una pared de microosciladores, caos y feedback.
63c64c93|### BANCO
1133c353|El banco resonante: el ruido resuena en los parciales de una nota fundamental.
a8531c1f|### PARED
b25014da|Una pared de osciladores ligeramente desafinados alrededor de los armónicos.
224a6e30|### CAOS (avanzado)
40d5637c|Un movimiento caótico de las alturas (Lorenz, Rössler, Hénon, logístico), paseos aleatorios, un bucle de feedback.
0825730f|### GOLPE
007cc859|Cuerdas golpeadas, campanas o barras de metal sobre el drone: qué golpea, cada cuánto, cuánto resuenan.
145e870c|### SALIDA
384b4e44|Duración, anchura estéreo, nivel, fundidos y semilla del resultado.
e329438f|- **BRILLANTE**: Más brillante: los parciales agudos duran más y suenan más fuerte.
16dfc229|- **CAOS**: Cuánto dobla las alturas el atractor de Lorenz, de 0 a 1 (hasta unos ±3 semitonos).
273f7de3|- **COLOR**: Color de ese ruido, de 0 = blanco (brillante) a 1 = marrón (oscuro).
e4950aa4|- **COLOR**: El color del ruido: blanco (plano), rosa (−3 dB/oct), marrón (−6), azul (+3), violeta (+6); Mezcla = la mezcla de COLOR como antes.
ae795fb4|- **CANTIDAD**: Número de microosciladores en la pared, de 0 a 128.
1a1e99f4|- **EXCITADOR**: Qué los golpea: un punteo (seco), una ráfaga de ruido (soplada) o una maza (suave).
fd798f77|- **FUNDIDO**: Fundido de entrada y de salida, en segundos.
1cb5fbe4|- **FEEDBACK**: Un bucle de realimentación cruzada que satura, de 0 a 1: añade aullido y aspereza.
c4778422|- **GOLPES**: Aproximadamente cuántos golpes por segundo (espaciados al azar).
6fb09a89|- **DURACIÓN**: Duración del resultado en segundos.
3d8b4138|- **NIVEL**: Nivel de la pared de microosciladores, de 0 a 1.
98af5eb2|- **MODOS**: Cuántos parciales de la fundamental resuenan, de 1 a 16.
b0afe9de|- **RUIDO**: Nivel del ruido que excita el banco, de 0 a 1.
30c4eda2|- **Q**: Resonancia del banco, de 5 a 1000: más alto = tonos más puros, más silbantes.
cf43b9fa|- **VELOCIDAD**: Velocidad del movimiento caótico, de 0,01 a 10 (1 = velocidad natural).
4fd8da1b|- **RUIDO BRUTO**: El ruido coloreado directo a la salida (no solo a través del banco resonante).
3ba53cab|- **VIBRACIÓN**: Cuánto resuena cada golpe, en segundos (hasta −60 dB).
6c764736|- **TÓNICA**: Fundamental del drone, de 20 a 2000 Hz.
bbc4c41d|- **APERTURA**: Desafinación de los osciladores de la pared, hasta este número de cents (batido, grosor).
61a0c4b5|- **ESTIRAMIENTO**: Inarmonicidad, de 0 a 1: 0 = armónicos puros, más alto = parciales estirados, como de campana.
e5f6edb1|- **GOLPE**: Resonadores golpeados sobre el drone: una cuerda pulsada, una campana o una barra de metal, en la TÓNICA y sus armónicos.
a9464042|- **NIVEL DEL GOLPE**: El nivel de los golpes.
6765b6fa|- **SISTEMA**: El sistema caótico que dobla el banco: Lorenz, Rössler (espirales lentas), Hénon o el mapa logístico (más a saltos).
8a8fa2e8|- **PASEO**: Cada parcial deriva en un paseo aleatorio lento (browniano), hasta ±2 semitonos: un drone vivo e inestable.
837c4aa7|- **ANCHURA**: Anchura estéreo, de 0 a 1.
c825dbc0|## Velazquez
7b9b29e1|Convierte una imagen en sonido (no necesita audio). Cuatro modos leen luz, color y contraste como altura, volumen, ritmo y espacio.
273ed8b8|### IMAGEN
5fec040f|Cómo se lee la imagen: el modo, la dirección, la duración, la respuesta a la luminosidad y la semilla.
3ae2c786|### MAPA (avanzado)
05f777d3|Qué rasgo de la imagen guía el volumen, el panorama, los eventos y el peso del color; con qué detalle se lee.
9925d516|### GRANO
dac6fa5b|Modo GRAIN: la nube de granos moldeada por la imagen.
f81f0dd5|### PASO
cbc9f841|Modo STEP: la imagen como secuenciador por pasos.
0d5f8363|### ARMONÍA
9d7fd12a|Modo HARMONY: los colores de una ventana que recorre la imagen, como un acorde.
517f9dbc|### AFINACIÓN (avanzado)
10fe3723|El eje de altura: frecuencia más grave y más aguda, filas, tipo de eje, tónica y octavas.
85643135|### SONIDO (avanzado)
3b1c84f0|Anchura estéreo, armónicos, nivel y fundidos.
58ad589c|- **EJE**: LOG: pasos musicales iguales entre filas. LIN: pasos iguales en Hz.
77536ced|- **BPM**: Tempo de los pasos.
1db4b36d|- **COLOR SEGÚN**: Qué fija la duración del grano en GRAIN, la de la nota en STEP y el peso en HARMONY: la saturación, como antes.
30cb2d6c|- **DENSIDAD**: Cantidad de granos por segundo para una columna bien iluminada.
c9a388c2|- **DESAFINACIÓN**: Desafinación entre los dos osciladores de cada nota, en cents (un chorus).
f77690be|- **BORDES**: Cuánto añade granos el contraste local (bordes, textura), de 0 a 4.
25c64807|- **EVENTOS SEGÚN**: GRAIN: qué añade granos además del nivel: los bordes, como antes, u otro rasgo.
92244f64|- **GAMMA**: Respuesta a la luminosidad, de 0,25 a 4: por encima de 1 solo suenan las partes más claras; por debajo de 1 aparecen los medios tonos.
ced0809a|- **GATE**: Luminosidad que necesita una celda para tocar una nota, de 0 a 1.
ac288222|- **GLIDE**: Con qué suavidad cambia el acorde, en segundos.
ebcc451c|- **GRANO**: Duración base del grano (ms); los colores vivos dan granos más cortos; los grises, más largos.
76351688|- **AGUDOS**: La altura más aguda (fila superior), en Hz.
50e8ba1f|- **HUMANO**: Desplazamiento aleatorio en el tiempo de cada nota, hasta 10 ms.
21a22ba8|- **INVERTIR**: Lo oscuro suena fuerte y lo claro queda en silencio.
c9a8204b|- **VARIACIÓN**: Desafinación aleatoria de cada grano, en cents.
c740048f|- **DURACIÓN**: Duración del resultado, de 1 a 300 s; la imagen se estira sobre ella (STEP repite su patrón).
82cb99da|- **NIVEL**: Nivel de salida en dB.
5ba71719|- **NIVEL SEGÚN**: Qué rasgo de la imagen da el volumen (y las notas de STEP): la luminosidad, como antes, o el color, los bordes…
ddb566b8|- **GRAVES**: La altura más grave (fila inferior), en Hz.
e50d1635|- **MODO**: SPECTRAL: la imagen como espectrograma. GRAIN: nube de granos. STEP: secuenciador por pasos. HARMONY: colores como acorde.
11f7e904|- **OCTAVAS**: Extensión de STEP y HARMONY en octavas, de 1 a 6.
5661605d|- **PAN SEGÚN**: Qué sitúa cada sonido entre izquierda y derecha: lo propio del modo (color; STEP: altura), luminosidad, calidez (rojo−azul)…
231245be|- **POR TIEMPO**: Pasos por pulso: 4 = semicorcheas.
fae1557a|- **RESOLUCIÓN**: Cuántas columnas de tiempo se leen de la imagen: menos = más suave y tosco; auto = según el modo.
8dfeb6d0|- **TÓNICA**: Nota tónica de STEP y HARMONY, en Hz.
34108387|- **FILAS**: En cuántas filas de altura se divide la imagen, de 4 a 128.
ced7315e|- **ESCALA**: Las notas que corresponden a las filas: cromática, mayor, menor, pentatónica o de tonos enteros.
20cb490b|- **BARRIDO**: Dirección de lectura del tiempo: de izquierda a derecha, de derecha a izquierda, de arriba abajo o de abajo arriba.
890476f9|- **PASOS**: En cuántas columnas (pasos) se corta la imagen, de 2 a 64.
b605578c|- **SWING**: Retrasa uno de cada dos pasos en esta fracción de paso.
fcef6e66|- **TIMBRE**: Añade el 2.º y 3.er armónicos a los senos puros, de 0 a 1.
a2553d94|- **VOCES**: Cuántas notas del acorde suenan a la vez, de 1 a 12.
bfc3ecfe|- **ANCHURA**: Cuánto abren los colores el sonido en estéreo, de 0 (mono) a 1.
2110a1d9|- **VENTANA**: Anchura de la ventana que recorre la imagen, como fracción de su ancho.
b73401aa|## Field
f97e7480|El campo matemático de una semilla, oído y visto (no necesita audio): libre y deslizante, o al tempo, en la cuadrícula.
b9f699bf|### FIELD
2d48039d|La semilla, el tipo de campo, la voz que lo lee y el nivel.
d4326bac|### TIEMPO
e8e12993|Libre (una duración en segundos) o al tempo: compases, pasos, tempo y compás.
0c6cb846|- **COMPASES**: Al tempo: cuántos compases dura, de 1 a 256.
13efc23f|- **TIEMPOS**: Al tempo: pulsos por compás, de 1 a 32; 0 = el compás del proyecto.
0f0185ba|- **BPM**: Al tempo: pulsos por minuto, de 20 a 400; proyecto = el tempo del proyecto.
6706bb02|- **FAMILIA**: El tipo de campo: el de la propia semilla, o fractal, espiral, rejilla, interferencia, caótico, híbrido.
ee3c57d4|- **DURACIÓN**: Libre: su duración, de 1 a 600 s; de la semilla = la de la propia semilla (30 a 180 s).
d32dcd46|- **NIVEL**: Nivel de salida del resultado, en dB.
c8439ccd|- **PASO**: Al tempo: continuo, o leído y golpeado cada negra, corchea, tresillo de corchea o semicorchea.
62460b60|- **TIEMPO**: Libre: dura la DURACIÓN y se desliza. Tempo: dura los COMPASES al tempo y cae en la cuadrícula.
785e948d|- **VOZ**: Armónica: una voz y sus armónicos. Conjunto: fundamental, parciales, sub y ruido granulado. O la de la semilla.
d3f92695|## Biology
452f97eb|Hace crecer un organismo sonoro sobre la pista seleccionada: granos, criaturas resonantes y una nube de ecos que la escuchan.
1802b539|### CRECIMIENTO
f2c53956|Cuánto organismo, cuánto del original debajo de él, y la semilla.
137c3b76|### RECORRIDO
abe9d7ee|Su fuerza al inicio y al final del audio, y la curva entre ambos.
ce7e9b78|- **AL FINAL**: Su fuerza al final del audio, de 0 a 1.
37284a0c|- **AL INICIO**: La fuerza del organismo al inicio del audio, de 0 a 1.
fda72352|- **CURVA**: Cómo pasa de una fuerza a la otra: por debajo de 1, pronto; por encima de 1, tarde.
07e576ee|- **DENSIDAD**: Cuánto crece el organismo: granos, criaturas y ecos, de 0 a 1.
8af6f116|- **ORIGINAL**: Cuánto del audio original queda debajo del organismo, de 0 a 1.
99d754f6|## Slicer
012c1571|Corta la pista seleccionada en trozos (iguales, en los ataques, en los silencios, en la cuadrícula del tempo o a mano), los edita y los reordena. La pista no se modifica.
1d447e68|### CORTAR
fb60add2|Dónde caen los cortes, las divisiones, y cómo se reordenan e invierten los trozos.
dfada442|### CORTE
0be41e4c|Un trozo cada vez (tócalo en la onda): nivel, silencio, invertir, eliminar, repetir; exportar todos los trozos como archivos.
e1923543|### UNIONES
5b68f7a0|Cómo se unen los trozos: fundido cruzado y su curva, microfundidos, separación y si se conservan los trozos en silencio.
3619f281|### ESPACIO (avanzado)
331ef3a3|Silencios aleatorios entre trozos, y trozos que se solapan con el siguiente y suenan juntos.
b1dcea1d|### VARIAR (avanzado)
75a64999|Altura aleatoria (en semitonos, conservando la duración) y velocidad aleatoria (conservando la altura) para algunos trozos.
cfda0965|- **BORRAR**: Quita todas las ediciones por trozo (nivel, silencio, invertir, eliminar, repetir).
b8145ccc|- **BORRAR CORTES**: Quita todos los cortes hechos a mano (MANUAL pasa a tocar la pista como un solo trozo).
a3d44b61|- **ELIMINAR**: Este trozo queda fuera del resultado y de la exportación.
dd12c599|- **DIVIDIR**: Cada trozo se vuelve a cortar en este número de partes iguales (1 = tal como se encontró): redobles y tartamudeos a partir de los golpes.
56afec1e|- **EXPORTAR**: Guarda cada trozo como su propio WAV en una carpeta que elijas, en orden, con su nivel e inversión; los trozos sin tocar quedan exactos.
338ee30c|- **INVERTIR**: Este trozo siempre suena al revés (sea cual sea el sorteo de INVERTIR).
942679ca|- **HUECO**: Silencio insertado entre trozos, de 0 a 2000 ms (con hueco, el fundido cruzado se vuelve fundido de entrada y salida).
2aee53ed|- **REJILLA**: GRID: un trozo por paso al tempo de la sesión, desde el inicio del audio (compases o partes de un pulso).
c59e93fc|- **NIVEL**: El nivel de este trozo, de −48 a +12 dB.
bc5de88a|- **MICROFUNDIDO**: Un fundido corto en cada borde de trozo, también en los exportados: sin clics en los cortes secos (0 = las muestras exactas).
948ed872|- **SILENCIO MÍN.**: SILENCE: el tramo silencioso más corto que separa dos sonidos; las pausas más cortas quedan dentro de un trozo.
e44e62de|- **MODO**: Dónde caen los cortes: trozos iguales, en los ataques, alrededor de los silencios, en la rejilla del tempo o a mano (mantén pulsada la onda).
bf1ed057|- **SILENCIAR**: Este trozo conserva su lugar pero queda en silencio.
48f4a0f8|- **ORDEN**: ORIG conserva el orden, SHUFFLE lo mezcla (con semilla), BACKWARD toca los trozos del último al primero.
345cbeef|- **SOLAPAMIENTO**: Probabilidad de que un trozo se solape con el siguiente: el siguiente empieza antes de que este acabe y suenan juntos.
c6297f46|- **DURACIÓN SOLAP.**: Cuánto tiempo suenan juntos los dos trozos, de 1 a 4000 ms.
2ce30cf1|- **LÍMITE SOLAP.**: Lo máximo del trozo más corto que puede cubrir un solapamiento, de 5% a 100%, para que los trozos cortos no queden tapados.
7d66492c|- **AFINACIÓN**: Probabilidad de que un trozo se transponga (se conserva su duración).
3fdfa7be|- **TONO ALTO**: Transposición máxima, en semitonos (-24 a +24). Cada trozo elegido recibe un número entero de semitonos entre el mínimo y el máximo.
1c6a124c|- **TONO BAJO**: Transposición mínima, en semitonos (-24 a +24).
f271adf9|- **REPETIR**: Este trozo suena este número de veces más, uno tras otro (antes de cualquier reordenación).
ab4f60c7|- **INVERTIR**: Probabilidad de que cada trozo suene al revés.
ea02fffc|- **SENS.**: ONSETS: lo pequeño que puede ser un ataque y aun así cortar. Bajo = solo golpes fuertes, alto = cualquier cambio pequeño.
7f24648d|- **FORMA**: La curva del fundido cruzado: igual potencia (por defecto), lineal o curva en S (ambas mantienen el nivel del material que continúa).
61bdcf53|- **DURACIÓN SILENCIO**: Duración de esos silencios, de 1 a 4000 ms.
292c0c1a|- **VAR. SILENCIO**: Cuánto se acorta al azar cada silencio: 0% = siempre DURACIÓN SILENCIO, 100% = cualquier valor de 0 hasta ella.
0729dd2b|- **SILENCIO**: Probabilidad de un silencio tras cada trozo (además del HUECO).
3a3a8396|- **SILENCIO**: KEEP conserva todos los trozos; DROP descarta los más bajos que el UMBRAL.
da251869|- **VAR. TAMAÑO**: Cuánto difieren las duraciones de los trozos: 0% = iguales, 100% = varían hasta ±90%.
40506122|- **CORTE**: El trozo que se edita, por su número en el corte (también: tócalo en la onda).
346c0243|- **CORTES**: En cuántos trozos se corta la pista, de 2 a 512.
c46dfd58|- **VELOCIDAD**: Probabilidad de que un trozo suene más rápido o más lento (se conserva su altura).
d98957f3|- **CANT. VELOCIDAD**: Hasta dónde puede llegar la velocidad: 50% = de 0,5x a 2x, 100% = de 0,25x a 4x.
a35dff0f|- **TEMPO**: El tempo y el compás de la sesión que sigue la REJILLA (cámbialos en los ajustes del proyecto).
990271e7|- **UMBRAL**: Nivel por debajo del cual un trozo cuenta como silencio, en dB RMS.
8065aec6|- **FUNDIDO CRUZADO**: Fundido cruzado de igual potencia en cada unión, de 0 a 200 ms (0 = cortes secos).
07a8d3ab|## Merge
8014c9b7|Fusiona hasta siete pistas trozo a trozo en un sonido nuevo: A es la pista seleccionada; de B a G se eligen aquí. Una secuencia de cortes, nunca una suma.
e2ed784f|### FUENTES
09be1dec|A y B, la parte de B, en cuántos trozos se corta cada una, cuántas piezas; AÑADIR trae más pistas.
f81b4214|### MEZCLA
c617530f|Una fuente cada vez (SRC): su nivel, posición y probabilidad de sonar; de C a G también pista, peso y trozos.
172a4f7f|### ORDEN
cfdc2070|Cómo se alternan, mezclan e invierten las fuentes.
9f28b782|### TRANSICIONES
0a415931|Fundido cruzado y su curva, hueco, la envolvente de cada pieza y la duración del resultado.
f48940b1|- **A**: Fuente A: la pista seleccionada (selecciona otra pista para cambiarla).
86cded13|- **AÑADIR**: Añade otra pista con audio como fuente (C, D… hasta siete en total) y la muestra en MEZCLA.
5d01f746|- **B**: Fuente B: toca para recorrer las otras pistas que tienen audio.
c137a9ca|- **PARTE DE B**: Parte de las piezas tomadas de B: 0% = solo A, 100% = solo B.
395466f5|- **PROBABILIDAD**: La probabilidad de que suene cada pieza de esta fuente; las demás conservan su lugar en silencio.
58107a2e|- **PROBAB. A**: La probabilidad de que suene cada pieza de A; las demás conservan su lugar en silencio (con semilla): patrones rotos y escasos.
4007c862|- **PROBAB. B**: La probabilidad de que suene cada pieza de B; las demás conservan su lugar en silencio (con semilla).
376138bd|- **PROF. DE ENV.**: Cuánto baja la ENVOLVENTE: 100 % desde el silencio, 50 % solo hasta la mitad.
93d5a5f8|- **ENVOLVENTE**: El nivel de cada pieza a lo largo de su duración: plano, creciente, decreciente o en arco. Da forma a cada transición.
a9a3d8d1|- **HUECO**: Silencio entre piezas, de 0 a 2000 ms.
1a30f469|- **NIVEL**: El nivel de esta fuente en el resultado.
9b1e7eb2|- **NIVEL A**: El nivel de A en el resultado (solo en sus piezas).
18aee86e|- **NIVEL B**: El nivel de B en el resultado (solo en sus piezas).
fca61a14|- **PAN**: Dónde se sitúan las piezas de esta fuente entre izquierda y derecha (un resultado estéreo).
f58f2f06|- **PAN A**: Dónde se sitúan las piezas de A entre izquierda y derecha (un resultado estéreo).
5c2af51f|- **PAN B**: Dónde se sitúan las piezas de B entre izquierda y derecha (un resultado estéreo).
c734c87c|- **PATRÓN**: ALT intercala A y B por igual, RANDOM elige al azar, A>B pone A primero, B>A pone B primero.
9505ce63|- **TROZOS**: Cuántas piezas tiene el resultado, de 2 a 1024 (las fuentes se repiten si hace falta).
df5e9029|- **QUITAR**: Saca esta fuente de la fusión (la pista no se toca).
cc227749|- **INVERTIR**: Probabilidad de que cada pieza suene al revés.
0bac5bc9|- **FORMA**: La curva del fundido cruzado entre piezas: igual potencia (por defecto), lineal o curva en S.
b439c87b|- **MEZCLAR**: NONE conserva el orden de cada fuente, EACH mezcla cada fuente por separado, ALL mezcla todas las piezas juntas.
aef422da|- **VAR. TAMAÑO**: Cuánto difieren las duraciones de los trozos dentro de cada fuente.
a9ec92d7|- **CORTES**: En cuántos trozos se corta esta fuente.
5161ebeb|- **CORTES A**: En cuántos trozos se corta A, de 2 a 256.
36b43c56|- **CORTES B**: En cuántos trozos se corta B, de 2 a 256.
b3bb8332|- **FUENTE**: Qué fuente muestra MEZCLA: toca para pasar por A, B, C…
36523a24|- **SINCR.**: FREE: TROZOS piezas. A, LONGEST, SHORTEST: tan largo como esa fuente; se añaden piezas hasta alcanzarla.
f1e38932|- **PISTA**: La pista que lee esta fuente: toca para ir a la siguiente pista libre con audio.
088f559b|- **PESO**: Con qué frecuencia se usa esta fuente, en la escala de A (1 − PARTE DE B) y B (PARTE DE B).
fb1ad0dd|- **FUNDIDO CRUZADO**: Fundido cruzado de igual potencia en cada unión, de 0 a 200 ms.
280284ab|## Twilight
81976f84|Edición precisa y restauración de la pista seleccionada. Selecciona en la línea de tiempo (mantén pulsado y arrastra); Procesar aplica la operación elegida.
3a932df3|### EDITAR
1e5d292a|Selección, portapapeles, arreglo y pegado, todo sobre regiones: exacto a la muestra, deshecho al instante.
78e910f4|### NIVEL
f64eaf25|Ganancia, normalización, fundidos de entrada y salida con sus duraciones y curvas, envolventes, DC, recorte suave, medición.
59c74c70|### DINÁMICA
c185f361|Gate, expansor, compresor y limitador de true peak sobre la selección.
766351cd|Tempo conservando la altura, altura conservando la duración, velocidad de cinta, ajustar a una duración, de BPM a BPM.
b7673242|### RESTAURAR
051f73e4|Reducción de ruido, eliminación de zumbido, clics, pops y saturación, rumble, limpieza de voz y silencios.
8ebd98d4|### ANÁLISIS
c4542c26|Cómo muestra la pista la línea de tiempo (onda, espectrograma, espectro), medición y el mapa antes/después.
d3a2f91f|### CANALES (avanzado)
08260f36|Intercambiar, mono, un solo lado, polaridad, balance, separar en pistas, archivos mono y estéreo.
aed0fcd5|### MARCAS (avanzado)
186fdd67|Marcadores: añadir, saltar entre ellos, quitar; ataques y pulsos encontrados en el audio.
46a941d1|### HISTORIAL (avanzado)
324c99dd|Cada paso que puede deshacerse, del más reciente al más antiguo: vuelve a cualquiera de ellos.
9ef08406|- **+ MARCADOR**: Un marcador en el cursor.
cb2489db|- **TODO**: Selecciona toda la pista.
47192ed9|- **ANALIZAR**: Espectro medio de la selección y su frecuencia más fuerte (se muestra en la vista Espectro).
0b76c88d|- **ATAQUES**: Un marcador en cada ataque encontrado en la selección (o en la pista).
76e7057a|- **MAPA B/A**: Muestra u oculta el pequeño mapa antes/después en la esquina inferior derecha de la línea de tiempo.
c7e0871d|- **ATRÁS**: Vuelve a antes de este paso (él y todo lo posterior se deshace).
2a8cf5ab|- **TIEMPOS**: Mide el tempo del audio, marca los pulsos y pone el tempo en FROM de BPM → BPM.
9c6f705d|- **CANALES**: Canales sobre los que actúan las operaciones de renderizado y la polaridad: ambos, solo el izquierdo o solo el derecho.
1957a6c0|- **BORRAR**: Quita la selección.
be000995|- **BORRAR ENV.**: Quita las envolventes de volumen de las regiones que toca la selección.
af93c694|- **BORRAR MARCAS**: Quita todos los marcadores.
de1666da|- **COPIAR**: Guarda la selección en el portapapeles (no se copia audio: las regiones apuntan a los mismos archivos).
1983cd56|- **RECORTAR**: Conserva solo la selección de toda la pista.
922b0430|- **CORTAR**: Quita la selección y la guarda en el portapapeles.
9acd70b5|- **ELIM. MARCA**: Quita el marcador más cercano al cursor.
08f78cfe|- **ELIMINAR**: Quita la selección; con ripple, lo que sigue cierra el hueco.
64ec1be3|- **DUPL.**: Pone una copia de la selección justo después de ella.
a77fa3dc|- **BORDE ENTRADA**: Lleva el inicio de la región más cercana al cursor hasta el cursor.
b87265d6|- **BORDE SALIDA**: Lleva el final de la región más cercana al cursor hasta el cursor.
4b21179f|- **FIN**: Final de la selección en segundos: escríbelo o ajústalo de 10 en 10 ms.
b1817674|- **OLVIDAR**: Olvida el perfil; la reducción de ruido lo estima entonces a partir de los pasajes más silenciosos.
58d190ed|- **INSERTAR**: Inserta al inicio de la selección un silencio tan largo como ella.
68a72baa|- **UNIR**: Une regiones que se continúan; las demás se renderizan en un solo archivo.
78f63a8d|- **SOLO I**: El lado izquierdo en ambos.
d1e29a94|- **APRENDER**: Aprende el perfil de ruido a partir de la selección: selecciona una pausa que solo tenga ruido.
f9762bf0|- **DURACIÓN**: Duración de la selección en segundos (el inicio se mantiene).
f7318fd0|- **BUCLE**: Pone los marcadores de bucle en la selección y activa el bucle.
13f6051f|- **MARCAR**: Un marcador en cada silencio encontrado con los ajustes de SILENCIOS.
0148eb7b|- **MARCAR ▶**: Lleva el cursor al marcador siguiente.
7de776f9|- **IGUALAR**: A/B reproduce el original al volumen del resultado (comparación justa), o tal cual.
802ce5bb|- **MEDIR**: Pico, true peak, RMS, DC, sonoridad (LUFS) y muestras saturadas de la selección.
15c7e801|- **MONO**: Izquierdo y derecho promediados, en ambos lados.
95147768|- **MOVER**: Mueve la selección al cursor.
bc4090b1|- **NORMAL**: Canales tal como se grabaron.
bca076d5|- **PEGAR**: Pega en el inicio de la selección o en el cursor; el modo lo fija la operación PEGAR (insertar, sobrescribir, mezclar).
7e5d1c72|- **POLARIDAD**: Invierte la polaridad de la selección, en los canales elegidos en CANALES.
62160bb5|- **SOLO D**: El lado derecho en ambos.
3f436a45|- **REHACER**: Rehace el paso que acabas de deshacer.
8c39b94b|- **REGIÓN**: Selecciona la región bajo el cursor.
4f87c8c0|- **QUITAR**: Quita los silencios (lo que sigue se adelanta).
f4823e01|- **INVERTIR**: Reproduce la selección al revés, con exactitud.
903fa46b|- **RIPPLE**: Activado: eliminar o insertar mueve lo que sigue. Desactivado: el resto se queda en su sitio.
a3679c5a|- **ACORTAR**: Acorta cada silencio hasta la duración que se conserva.
5daf9a3c|- **SILENCIO**: Silencia la selección; nada se mueve.
b0b5ea91|- **DIVIDIR**: Corta las regiones en el cursor.
ba6e2f67|- **SEPARAR CANAL**: Pone izquierdo y derecho en dos pistas nuevas.
4959ba09|- **INICIO**: Inicio de la selección en segundos: escríbelo o ajústalo de 10 en 10 ms.
e24d10db|- **INTERCAMBIAR**: Intercambia izquierdo y derecho en la selección.
f6b7dc8a|- **S–E**: Selecciona entre los marcadores de inicio y fin del transporte.
15dc9404|- **RECORTAR**: Recorta hasta la selección las regiones que toca.
7474c77c|- **DESHACER**: Deshace el último paso.
b4300238|- **VISTA**: Cómo muestra la línea de tiempo la pista seleccionada: forma de onda, espectrograma o el espectro de la selección.
4bfd20d6|- **◀ MARCAR**: Lleva el cursor al marcador anterior.
cfbf9dd0|## Sapphire
9da32d11|Compón en esta pista de Sapphire: un instrumento modular o SoundFonts, tocados con las teclas, MIDI, secuenciadores o el tracker; Procesar lo renderiza.
884b1d48|### CANCIÓN
e3b71941|La canción del tracker: sus instrumentos (patches modulares o presets de SoundFont), canales, filas por pulso, velocidad.
930ce133|### PATRÓN
859dca45|El patrón que muestra el tracker, su duración, patrones nuevos o clonados y el orden en que suenan.
86716541|### RACK
91179cd2|Los módulos del patch. Conecta con dos toques: una salida y luego una entrada iluminada. Toca el nombre de un módulo para ver sus controles.
27be08ed|### CABLES (avanzado)
83ca60a7|Cada conexión, de salida a entrada; ✕ quita una. Los cables 'late' cierran un bucle un subbloque después.
05f884dc|### VOZ
5a682abd|Cómo las notas se vuelven voces: mono, legato o poli, unísono, desafinación, apertura estéreo, portamento.
0f28b705|### TECLAS
d0d57c70|Toca con varios dedos; GRABAR guarda las notas tocadas mientras corre el transporte.
00284ad1|### PATCH
c550416c|Un instrumento nuevo, los cuatro ejemplos y los presets guardados en la sesión.
ba44861c|- **ARP**: El arpegiador del canal: apagado, arriba, abajo, arriba-abajo, orden (como se toca), aleatorio, acorde. Las notas mantenidas se vuelven un patrón en la cuadrícula de VELOCIDAD DEL ARP.
c2b912fe|- **GATE DEL ARP**: Cuánto dura cada nota arpegiada, como parte de su paso.
0306e3ef|- **RETENCIÓN DEL ARP**: Activado: el último acorde sigue sonando tras soltar las teclas, hasta un acorde nuevo.
648dab0c|- **OCTAVAS DEL ARP**: Cuántas octavas sube el arpegio (1 a 4).
0ef03fe0|- **VELOCIDAD DEL ARP**: Duración de cada paso del arpegiador: 1/4, 1/8, 1/16, 1/32 o tresillos.
9d73f9fa|- **SWING DEL ARP**: Retrasa uno de cada dos pasos, hasta medio paso.
366d499a|- **ATAQUE**: Cuánto tarda una nota en llegar a su nivel máximo.
43aa86a7|- **BAJO**: Ejemplo: bajo mono, sierra y sub a través de un ladder con su envolvente, glide legato.
bd3fdac7|- **TIEMPOS**: Duración del patrón en edición, en pulsos.
97dbb69c|- **CANAL**: El canal que ajusta la página CANAL (el canal del cursor del tracker).
ddff89ed|- **CANALES**: Canales del tracker (7 a 16); cada uno toca una nota a la vez con el instrumento que indican sus notas.
ef23c5b6|- **ACORDE**: Activado: el cursor se queda tras una nota, así que las siguientes forman un acorde.
0e2e1e07|- **CLONAR**: Añade a la canción una copia del patrón mostrado (y al final del orden).
6d21c644|- **CORTE**: Dónde empieza a actuar el filtro.
abb961be|- **CAÍDA**: Cuánto tarda luego en bajar hasta el SOSTENIDO.
164a7048|- **DELAY**: Retrasa la nota dentro de su fila.
e59e5ed2|- **DESAFINACIÓN**: Cuánto se desafinan las voces al unísono, en cents (las voces exteriores).
932fcb78|- **DRONE**: Ejemplo: sierra grave, quinta y ruido rosa a través de un ladder resonante que se mueve lentamente; mantén una tecla.
67c73b4c|- **DESCARTAR**: Quita el patrón en edición (y sus clips en el arreglo).
0f3b2df9|- **CANTIDAD DE ENV.**: Cuántas octavas abre (o cierra) el corte la envolvente del filtro.
45570afe|- **ENVOLVENTE**: La envolvente de un módulo SoundFont: la del propio archivo, o personalizada (ATAQUE, CAÍDA, SOSTENIDO, LIBERACIÓN para todas las notas, a partir de la del preset).
61e03f17|- **FADE IN**: Un fundido al inicio de la parte que se conserva, para que no haga clic.
ba288975|- **FADE OUT**: Un fundido al final de la parte que se conserva.
cb6f7547|- **FILTRO**: El filtro de un módulo SoundFont: apagado, paso bajo, paso alto, paso banda o notch, moldeado por CORTE y RESONANCIA.
8e764f2f|- **FINO**: Afinación fina en cents: de las notas seleccionadas, o del sonido entero en una capa o un módulo SoundFont.
c0c24c1a|- **FX 1**: El primer efecto del canal (EQ Charon, Heisenberg, Wagner, compresor, gate, limitador) con sus ajustes por defecto; tócalo para cambiarlo.
d12007e9|- **FX 1 MIX**: Del canal seco (0 %) a solo el efecto (100 %).
6c09df61|- **FX 2**: El segundo efecto del canal, después del primero.
20f5b88d|- **FX 2 MIX**: Del canal seco (0 %) a solo el efecto (100 %).
9e60daed|- **EDITAR FX**: Cuál de los dos efectos del canal cambian los deslizadores de abajo.
3a179e08|- **MEZCLA FX**: Del canal seco (0 %) a solo el efecto (100 %).
30a642c8|- **GANANCIA**: La ganancia propia del sample, en dB (Normalizar la ajusta para que la parte conservada llegue a 0 dB de pico).
fd914c5f|- **GATE**: Cuánto de su duración suena la nota (el resto es silencio hasta la siguiente).
c6077d26|- **GLIDE**: Portamento: tiempo que tarda la altura en ir a una nota nueva.
7118b304|- **INSTRUMENTO**: El instrumento que tocan las notas seleccionadas.
e476dae5|- **SEGUIMIENTO DE TECLA**: Cuánto sigue el corte a la tecla tocada.
f91e4373|- **GLIDE LEGATO**: Activado: solo se desliza de una nota mantenida a la siguiente. Desactivado: todas las notas se deslizan.
1c8c05c2|- **DURACIÓN**: Cuánto duran las notas seleccionadas, en filas.
caadb1b2|- **NIVEL**: El nivel de una capa o de un módulo SoundFont, en dB.
57d8e17d|- **FADE DEL BUCLE**: Un fundido cruzado del final del bucle a su inicio, para que el bucle no haga clic.
9e258c13|- **MIDI**: Dispositivos MIDI conectados (USB o Bluetooth): sus notas tocan la pista de instrumento seleccionada.
80e77958|- **MODO**: mono: una nota, cada una redispara; legato: una nota, las mantenidas se deslizan sin redisparar; poli: una voz por nota.
75db9429|- **NUEVO**: PATCH: convierte la pista vacía en instrumento, o recarga la voz básica. PATRÓN: añade un patrón vacío a la canción.
160477b4|- **NUEVA DURACIÓN**: Cuánto dura una nota escrita, en filas.
c3271ab3|- **NOTAS**: Las notas grabadas en la pista: suenan con el transporte y entran en Procesar y en las exportaciones; tócalo para borrarlas.
f0cc32d7|- **OCTAVA**: El do más grave del teclado.
74a31536|- **PAD**: Ejemplo: pad poli, dos sierras por voz, unísono 2, LFO de filtro lento, envolvente larga.
"""

    private const val MANUAL_ES_3 = """
d936304f|- **PAN**: Izquierda o derecha (en un módulo SoundFont, sumado al lugar propio de cada sample).
734f5aa5|- **PÁNICO**: Silencia todos los instrumentos (una nota colgada).
ac882857|- **PATRÓN**: El patrón que se muestra y edita en el tracker.
5e0ecc73|- **PEDAL**: El pedal de sostenido del canal en el cursor: pisado, suelto, ninguno. Mientras está pisado, los finales de nota lo esperan.
75a7a64f|- **AFINACIÓN**: Sigue las teclas (ROOT lo toca tal cual), o su propia altura en todas las teclas. Los cortes siempre conservan su propia altura.
41c0a167|- **REPRODUCIR**: Un sample que suena mientras se mantiene la tecla (con su release), o una vez hasta el final haga lo que haga la tecla (batería, golpes).
a271f1f7|- **IMPRIMIR ARP**: Escribe como notas en el patrón lo que toca el arpegiador del canal, y apaga el arpegiador.
24c1335b|- **PROBABILIDAD**: Probabilidad de que la nota suene cada vez (decidida por la semilla de la canción: un renderizado suena como se oyó).
6ebe624c|- **CUANTIZAR**: Lleva las notas seleccionadas a las filas.
8eb6c393|- **GRABAR**: Activado: las notas tocadas mientras corre el transporte quedan en la pista (Parar las guarda; Deshacer las quita).
709c1141|- **LIBERACIÓN**: Cuánto tarda la nota en apagarse al soltar la tecla.
b0b2c636|- **QUITAR**: Devuelve la pista a pista vacía (deshacer recupera el instrumento).
2ac494c0|- **RENDERIZAR CANAL**: Renderiza solo este canal de la canción (con su arpegiador y efectos) en una nueva pista de audio para Kadavra.
4cbe40db|- **RESONANCIA**: Cuánto resuena el filtro en su punto de corte.
bb290659|- **TÓNICA**: La tecla en la que el sample suena a su propia altura (o la primera nota de la escala en CANCIÓN).
04fc54c3|- **FILAS**: Duración del patrón mostrado, en filas (1 a 256).
16cd81d5|- **FILAS/TIEMPO**: Filas por pulso del tempo de la sesión: 4 hace que cada fila sea una semicorchea en 4/4.
3cae10d6|- **GUARDAR PRESET**: Guarda este patch en la sesión con su nombre, para cargarlo en cualquier pista de instrumento.
ff9e8536|- **ESCALA**: La escala de la canción (14 incluidas). Con BLOQUEO DE ESCALA activado, las notas escritas caen en ella.
ba68328d|- **BLOQUEO DE ESCALA**: Activado: una nota escrita fuera de la escala se escribe en la nota más cercana de la escala (los empates van hacia abajo).
924320a6|- **SECUENCIA**: Ejemplo: una melodía de 8 pasos y un charles euclidiano que suenan con el transporte (pulsa Reproducir).
090b07f9|- **CANCIÓN**: Crea una canción de notas para esta pista (tracker, piano roll, curvas, arreglo).
e5faf274|- **VELOCIDAD**: Ticks por fila: con qué finura se mueven slides, vibrato, retardos y redisparos (Axx la cambia en la canción).
12ff7ec0|- **APERTURA**: Cuánto se abren las voces al unísono a izquierda y derecha.
3d833932|- **INICIO**: Dónde empiezan las notas dentro del sample.
fa4ade62|- **PASO**: Cuántas filas avanza el cursor tras una nota escrita.
2d8bd2b7|- **SOSTENIDO**: El nivel que se mantiene mientras la tecla está pulsada.
553ed9e7|- **TRACKER**: Activado: el instrumento se vuelve una canción de tracker (su patch es el instrumento 01). Desactivado: vuelve al patch único (Deshacer recupera la canción).
2794c945|- **TRANSPONER**: Mueve las notas seleccionadas en semitonos; en un módulo SoundFont, el preset entero (±24).
9e73d9d6|- **UNÍSONO**: Osciladores por voz, desafinados (DESAFINACIÓN) y repartidos en el campo estéreo.
9fbb84dd|- **VELOCIDAD**: Con qué fuerza tocan las teclas en pantalla. En una capa o un módulo SoundFont: cuánto cambia el nivel la velocidad (0 %: siempre al máximo).
c4f8e026|- **VISTA**: Qué muestra el área de vista en Sapphire: la línea de tiempo o el tracker.
e4bac32e|- **VOCES**: Notas simultáneas en modo poli (con unísono, notas × unísono es como máximo 16). En un módulo SoundFont: 1 a 32 (un sample estéreo usa dos).
5861bcbb|- **VOLUMEN**: Nivel del instrumento antes del fader de la pista.
b96c2cee|- **ONDA**: La forma del oscilador: sierra, cuadrada (con ANCHO DE PULSO), triángulo, seno, ruido.
64c25603|- **Once idiomas** (1.5.4): ⚙ → Idioma — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو. Toda la pantalla y este manual cambian con él. En los mezcladores, los canales se desvanecen suavemente bajo la fila de arriba.
"""

    private const val JA_1 = """
1|プロジェクト
2|新規
3|タスク
4|読み込み
5|取り出し
6|削除
7|書き出し
8|すべて書き出し
9|今すぐ書き出し
10|書き出しオプション
11|書き出しチェック
12|全曲を書き出し
13|Kadavraへ書き出し
14|書き出しを中止
15|一般
16|マニュアル
17|使い方
18|開く
19|閉じる
20|完了
21|キャンセル
22|保存
23|名前を付けて保存
24|ここに保存
25|テンプレートとして保存
26|読み込み
27|削除
28|コピー
29|コピーしました
30|貼り付け
31|ここに貼り付け
32|後ろに貼り付け
33|カーソル位置に貼り付け
34|再生位置に貼り付け
35|切り取り
36|複製
37|クローン
38|名前を変更
39|リセット
40|クリア
41|元に戻す
42|やり直す
43|もっと
44|少なく
45|もっと見る
46|表示を減らす
47|保持
48|保持する
49|破棄
50|閉じる
51|変更
52|編集
53|移動
54|上へ
55|下へ
56|移動先
57|結合
58|分割
59|選択
60|選択なし
61|選択を終了
62|作成
63|追加
64|追加:
65|なし
66|すべて
67|両方
68|すべて
69|はい
70|いいえ
71|フィット
72|スナップ
73|検索
74|タイトル
75|種類
76|ファイル
77|フォルダ
78|新規フォルダ
79|フォルダを開く
80|ここにフォルダを作成
81|日付
82|画像
83|画像を選ぶ
84|画面
85|ツール
86|横向き
87|アイランド
88|ステータスバー
89|軽量エフェクト
90|起動音
91|安定出力
92|診断
93|この端末の診断
94|この端末を測定
95|言語
96|スクラブ
97|サウンドの入出力
98|ノート
99|ダブルタップ
100|… マークしたノートも
101|振動
102|ビブラート解除
103|ヘッド
104|上/下
105|左/右
106|サンプルフォルダ
107|サンプルバンク
108|サンプルバンク
109|アプリ内
110|再生
111|一時停止
112|停止
113|前へ
114|ループ
115|結果
116|ミキサー
117|メーター
118|ルーティング
119|ゲイン
120|ボリューム
121|ミュート
122|ミュート解除
123|すべてミュート
124|全チャンネル
125|リセット(ミュート・ソロなし)
126|マスターボリューム
127|マスターパン
128|鍵盤
129|ベロシティ 弱
130|ベロシティ 中
131|ベロシティ 強
132|ライブ
133|ライブを停止
134|処理
135|プレビュー
136|準備完了
137|拍子とテンポ
138|拍子
139|プロジェクトのテンポ
140|テンポカーブ
141|プロジェクト
142|プロジェクトのもの
143|プロジェクトの拍子
144|スケール
145|ルート
146|拍子記号
147|グリッド
148|ブロック
149|ブロック
150|チャンネル
151|チャンネル
152|新規チャンネル
153|空のチャンネル
154|オーディオチャンネル
155|インストゥルメント(再生位置にブロック)
156|オーディオ(録音または読み込み)
157|オートメーション(マスター用の行)
158|マスターをオートメーション
159|別のオートメーション
160|オートメーション
161|オートメーション
162|オートメーション行(テンポ、エフェクト)
163|ここにブロック
164|ブロックはまだありません
165|曲
166|新しい曲
167|パターン
168|チャンネルをクローン
169|チャンネルを削除
170|左のチャンネル
171|右のチャンネル
172|モジュールを追加
173|マスターに追加
174|インストゥルメント
175|エフェクト
176|エフェクト
177|オーディオ
178|レイヤー
179|新規レイヤー
180|このレイヤーを削除
181|ドラムマシン
182|オシレーター
183|アルペジエーター
184|モジュール
185|モジュール
186|このモジュール
187|モジュールをコピー
188|エフェクトをコピー
189|インストゥルメントをコピー
190|すべてコピー
191|エフェクトを貼り付け
192|エフェクトをクリア
193|オン:タップでバイパス
194|バイパス中:タップでオン
195|ソース
196|フィルター
197|レベル
198|ボイス
199|ボイス
200|LFOの送り先
201|LFO量
202|量
203|オクターブ
204|半音
205|微調整
206|サンプル
207|サンプル
208|スライス
209|ノーマライズ
210|リバース
211|音程を検出
212|ピッチ
213|フェードイン
214|フェードアウト
215|ループフェード
216|キーを押している間
217|鍵盤に追従
218|ピアノロール
219|スライド
220|スライドなし
221|スライドを接続
222|カーブ
223|ノートを編集
224|選択したノートを削除
225|選択したノートをコピー
226|グリッドにクオンタイズ
227|オクターブ上
228|オクターブ下
229|1オクターブ上
230|1オクターブ下
231|半音上
232|半音下
233|ベロシティ
234|長さ
235|タスクはまだありません。
236|まだ何もありません。
237|このプロジェクトを開く
238|このプロジェクトの名前を変更
239|曲を読み込む
240|フォルダを読み込む
241|オーディオを読み込む
242|ZIPを読み込む
243|ZIPを書き出し
244|バンクを選ぶ
245|サンプルバンクから
246|端末内を検索
247|プリセット
248|トラッカー
249|タイムライン
250|モジュールへ
251|トラック
252|場所
253|スペクトラム
254|スペクトログラム
255|1小節
256|1拍
257|2小節
258|4小節
259|8小節
260|16小節
261|2拍
262|1/2小節
263|1/2拍
264|1/3拍
265|1/4拍
266|1/4 3連
267|1/8 3連
268|付点1/8
269|1/16 3連
270|1/16 3連
271|16(クリーン)
272|AをBの音量に
273|Aグレー · Bカラー
274|モジュラーパッチ
275|プリセット
276|AからB
277|A: 前
278|B: 後
279|BからA
280|WAV…
281|ADSR
282|進む
283|後
284|後(カーブ通過後)
285|その後
286|直後
287|アルバム
288|アルゴリズミック
289|すべてオフ
290|ALT
291|アンビエンス
292|アンプディレイ
293|アンプホールド
294|解析
295|アナライザー
296|カーブの背後にアナライザー
297|解析
298|このレイヤーの下に別の波形
299|別の波形、同じエンベロープ
300|どのノートも描ける
301|アーチ
302|アルペジオ
303|アルペジオゲート
304|アルペジオラッチ
305|アルペジオオクターブ
306|アルペジオレート
307|アルペジオスイング
308|アルペジエーターのレート
309|アーティスト
310|そのまま
311|続く間
312|演奏どおり
313|プリセットとして
314|録音どおり
315|非対称
316|終端
317|最大
318|再生位置
319|先頭
320|カーソル位置
321|アタック
322|アタック
323|アッテネーバーター
324|チャンネルのオーディオ
325|オーディオのみ
326|自動
327|自動M
328|オートメーション(チャンネル
329|チャンネルをオートメーション
330|平均
331|軸
332|Bの割合
333|戻る
334|逆方向
335|バランス
336|バンド
337|バンドパス
338|バンク
339|小節
340|小節
341|ベーシックボイス
342|ベース
343|拍
344|拍
345|前
346|前(再生位置のトラック)
347|前/後:操作をプレビュー
348|ベル
349|下
350|マーカー間
351|マーカーの間
352|バイポーラ
353|ビット
354|Blackman-Harris
355|ブレンド
356|ブルー
357|ブルース
358|ブースト
359|BP
360|BPM
361|ブライト
362|明るい空間
363|明るさ
364|持ち込む
365|ブラウン
366|バス
367|バイパス
368|ケーブル
369|大聖堂
370|シーリング
371|センター
372|セント
373|ch
374|チェンバー
375|確率
376|確率A
377|確率B
378|変更済み
379|カオス
380|カオス
381|Charonのプリセット
382|チョーク
383|選択
384|サンプルフォルダを選ぶ…
385|コード
386|コーラス
387|半音階
388|クロマチック
389|クラシック
390|カットをクリア
391|エンベロープをクリア
392|ステップをクリア
393|マークをクリア
394|クリック
395|クリップレベル
396|クロック
397|クロック分周
398|クラウド
399|カラー
400|カラー
401|カラーの元
402|コメント
403|コンプレッサー
404|一定
405|コンボリューション
406|コンボルバー
407|相関
408|数
409|推移
410|クロップ
411|クラッシュ
412|クラッシャー
413|カーブ
414|カスタム
415|カット分散
416|大きい時にカット
417|カットオフ
418|カット
419|CV
420|CV量
421|ダンプ
422|暗い空間
423|dB/oct
424|ディエッサー
425|ディケイ
426|デフォルト
427|削除
428|マーク削除
429|ポイント削除
430|点を削除
431|ディレイ
432|ディレイタイム
433|削除するプリセット
434|削除済み
435|密度
436|デプス
437|デプスのディケイ
438|デプスのホールド
439|検出
440|デチューン
441|偏差
442|拡散
443|ディストーション
444|ディザ(16/24ビット)
445|分割
446|分割数
447|ドリアン
448|付点
449|下
450|描画
451|ドライブ
452|ドローン
453|破棄
454|ダック
455|複製
456|複製しました:
457|ダイナミックEQ
458|ダイナミクス
459|各
460|初期反射
461|エコー
462|エッジ入力
463|エッジ出力
464|エッジ
465|編集済み
466|それ以外
467|空
468|終了
469|終了を再生位置へ
470|エンジン速度のみ(約1分)
471|アンサンブル
472|エンベ
473|エンベロープ量
474|エンベロープ周期
475|エンベロープデプス
476|エンベロープ位相
477|エンベロープ形状
478|エンベロープ送り先
479|エンベロープ
480|エンベロープ
481|EQ
482|均等
483|等パワー
484|ユークリッド
485|イベントの元
486|毎
487|2ステップごと
488|4ステップごと(拍頭)
489|8ステップごと
490|毎ステップ
491|エキサイター
492|指数
493|書き出し先
494|書き出し…(フォルダを選択)
495|書き出し…(場所を選択)
496|エクストリーム
497|係数
498|フェード
499|フォール
500|ファミリー
501|速い
502|FBドライブ
503|FB高域
504|FB低域
505|フィードバック
506|フィードバックR
507|フィール
508|FFT
509|パッドを埋める
510|フィルターディレイ
511|フィルターホールド
512|フィルター
513|クリップを合わせる
514|フラット
515|反転
516|フラッター
517|FM
518|FMデプス
519|フォールド
520|追従
521|フォロワー
522|忘れる
523|フラクタル
524|フレーム
525|フレーム/秒。
526|フレーム欠落
527|フリー
528|フリー(時間ms)
529|フリーズ
530|フリーズ(再生位置を固定)
531|フリーズ位置
532|フリーズ:
533|周波数
534|元
535|トラックから
536|トラックから:
537|開始小節
538|フリーズ中
539|全体
540|完全診断 — 長時間(約12分:発熱、速度低下、メモリ)
541|完全診断 — 短時間(約4分)
542|FX
543|FX編集
544|FXミックス
545|ゲインB
546|ガンマ
547|ギャップ
548|ゲート
549|ゲートツール
550|ガウス
551|グライド
552|グリッサンド
553|グルー:
554|グレイン
555|グレイン位置
556|グレインサイズ
557|グレイン
558|グレインサイズ
559|グラニュラー
560|グラニュレーション
561|グリーン
562|成長
563|ハース
564|ホール
565|ハン
566|ハード
567|ハードクリップ
568|ハーモニック
569|和声的短音階
570|倍音
571|ハーモニー
572|非表示
573|高域
574|高域ディケイ
575|高域ゲイン
576|ハイシェルフ
577|高域スレッショルド
578|ハイパス
579|履歴
580|ヒット
581|ホールド
582|長さ
583|クリップの再生方法
584|HP
585|色相
586|ヒューマン
587|ハイブリッド
588|I(遅い)
589|I + II(速いシマー)
590|II(より深い)
591|インパルス応答
592|入力
593|入力カーブ
594|バンク内
595|入力
596|挿入
597|インサート(順番に信号が通過)
598|干渉
599|インターバル
600|ノートに
601|反転
602|反転
603|インバーター
604|IR
605|IRの長さ
606|IRリバース
607|IRの開始
608|は空です
609|が見つかりません
610|長さ
611|項目
612|項目
613|固有(SoundFontまたはパッチ)
614|各キーに固有
615|ジッター
616|結合
617|結合
618|kbit/s
619|バンクに保存
620|再生時に保持
621|選択を保持
622|最高キー
623|最低キー
624|キートラック
625|キー:自身
626|kHz
627|キットレベル
628|ニー
629|ラダー
630|ラッチ
631|レイヤーミックス
632|レイヤーピッチ
633|学習
634|両方に左
635|レガートグライド
636|長さ
637|レベルA
638|レベルB
639|レベルの元
640|レベル
641|LFO
642|LFOディレイ
643|LFOデプス
644|LFOが動かす
645|LFOレート
646|LFO形状
647|LFO同期
648|LFO波形
649|大きい時に持ち上げ
650|小さい時に持ち上げ
651|明度
652|リミッター
653|リニア
654|リニアデプス
655|リニアFM
656|リニア
657|リンク
658|試聴
659|ロック
660|ロクリアン
661|対数
662|ロジスティック
663|より長い
664|最長
665|ルックアヘッド
666|低域
667|低域 / 中域
668|低域ディケイ
669|低域ゲイン
670|ローシェルフ
671|低域スレッショルド
672|ローパス
673|LP
674|LUFS
675|レベル分散
676|リディアン
677|MのPan
678|マジック
679|マグネット
680|電源ノイズ
681|メジャー
682|メジャーペンタトニック
683|作成する
684|メイクアップ
685|マレット
686|マップ
687|マーク
688|マーク ▶
689|◀ マーク
690|マーク
691|マスター
692|マスター · テンポ
693|マスター · ボリューム(ミックス)
694|マスタリング
695|マッチ
696|最大長
697|測定
698|旋律的短音階
699|メタル
700|メーター · マスターM
701|マイクロフェード
702|中域 / 高域
703|ミッド / サイド
704|中域ゲイン
705|中域スレッショルド
706|MIDI
707|最小無音
708|マイナー
709|マイナーペンタトニック
710|ミックス
711|ミクソリディアン
712|モジュ
713|モジュレーションデプス
714|モジュレーションレート
715|モード
716|モードの既定値
717|モード:
718|モード
719|モジュレーション
720|モノ
721|ms
722|マスター
723|マルチバンド
724|乗算
725|最も近い
726|新しい長さ
727|テンプレートから新規プロジェクト
728|次へ
729|ケーブルはまだありません
730|クリップはまだありません
731|画像なし
732|インサートなし:下で追加します。
733|Kadavraのトラックにオーディオがありません
734|ノート未選択:トラッカーかピアノロールでタップ
735|ポイントなし:コントロール自体の値を使用します。
736|問題は見つかりません
737|サンプルはまだありません。
738|選択なし
739|SoundFontはまだありません
740|スペクトラムはまだありません
741|オーディオのあるトラックがありません
742|ビデオなし
743|ノイズ
744|ノイズプロファイル
745|ノーマル
746|ノーマライズ
747|ノッチ
748|ノート
749|ノートベンド
750|ノート表情
751|描いたノートと弾いたノートはスケール内に収まる
752|なし
753|マーカー間に何もありません
754|何も動きません
755|ミックスで何も鳴っていません
756|書き出すものがありません
757|ミックスするものがありません
758|再生するものがありません
759|何も録音されませんでした
760|Kadavraに移動しました
761|オクターブ
762|/
763|小節の
764|オフ
765|オフ(無音)
766|裏拍(各ペアの2つ目)
767|オフ:無音
768|オフセット
769|OK
770|古いプロジェクト
771|オン
772|オン(トラッカー、ピアノロール…)
773|トラック上
774|オン:逆再生
775|オン:カーソルを保持
776|1回、最後まで
777|オンセット
778|今すぐ開く
779|操作
780|順序
781|原音
782|オリジナル
783|出力
784|出力カーブ
785|出力
786|出力とセンド
787|出力:
788|オーバーラップ
789|上書き
790|重なりの長さ
791|重なりの上限
792|パッド
793|パン
794|パンA
795|パンB
796|パンの元
797|パニック
798|パンニング
799|パッチ
800|ピーク
801|ペダル
802|ペンタ
803|1拍あたり
804|演奏
805|位相
806|位相ディレイ
807|フリジアン
808|音に変える画像を選ぶ
809|画像
810|ピース
811|ピン
812|ピン逆
813|ピンク
814|ピッチ上限
815|ピッチ下限
816|ピッチランダム
817|プレート
818|プラック
819|撥弦
820|極性
821|ポリ ·
822|位置
823|ポスト
824|パワー
825|プリ
826|プリディレイ
827|プリディレイ
828|プリセット
829|このセッションのプリセット
830|前
831|前へ
832|アルペジオを書き出す
833|ノートに書き出す
834|確率
835|確率
836|プロファイル
837|プロジェクトを削除しました
838|プロジェクトを書き出しました
839|プロジェクトを読み込みました:
840|パルス
841|パルス幅
842|パルス
843|ポンプ
844|PWM
845|品質
846|クオンタイズ
847|クオンタイズ
848|クオンタイズ
849|クオンタイザー
850|キュー:
851|R / サイド
852|Rのみ
853|L / ミッド
854|L / モノ
855|Lのみ
856|ラック
857|ランプ
858|ランダム
859|範囲
860|ラチェット
861|レート
862|レートモジュ
863|レシオ
864|生ノイズ
865|読み込み中…
866|録音
867|録音済み
868|出力を録音しました:
869|矩形
870|整流
871|レッド
872|赤−青
873|削減
874|リージョン
875|リージョン
876|リリース
877|削除(曲は自身のコピーを保持)
878|バスを削除
879|チャンネルをレンダリング
880|置き換え
881|レゾ
882|再生時にリセット
883|レゾ
884|レゾダンプ
885|レゾ比
886|レゾリング
887|レゾチューン
888|解像度
889|レゾナンス
890|レゾネーター
891|レゾネーター比
892|応答
893|休符
894|修復
895|リトリガー
896|リバース
897|リバーブ
898|両方に右
899|響き
900|リップル
901|ライズ
902|上昇-下降
903|RMS
904|ランダム読み
905|ロールピッチ
906|ロールベロシティ
907|ルーム
908|ルーム(ディケイ、サイズなどを設定)
909|回転
910|ルート
911|行
912|行 / 拍
913|1拍あたりの行(ピアノロールのグリッド)
914|行/拍
915|行…
916|RT60
917|実行
918|Sカーブ
919|Safoのプリセット(ループと長さは保持)
920|サンプルレート
921|バンク内のサンプル
922|サチュレーション
923|ここに名前を付けて保存…
924|プリセットを保存
925|ノコギリ
926|スケールロック
927|スキャン
928|スクラブ:オフ
929|スクラブ:オン
930|2つ目のソース(別トラック)
931|シード
932|シードの
933|先にリージョンを選択
934|選択範囲
935|半音
936|Sapphireへ送る(新しいオーディオチャンネル)
937|センド → B
938|センドにはバスが必要:上の+ バス。
939|感度
940|感度
941|シーケンス
942|シーケンス
943|形状
944|このポイントからの形状
945|形状…
946|シフト
947|短縮
948|最短
949|表示
950|シャッフル
951|サイド
952|無音の長さ
953|無音の変化
954|無音
955|無音部分
956|無音
957|サイン
958|サイズ
959|サイズの変化
960|スルー
961|スライス
962|ブレイクをスライス:カット
963|ブレイクをスライス…
964|スライスA
965|スライスB
966|スライス元
967|スロープ
968|スメア
969|スムーズ
970|ソフト
971|ソフトクリップ
972|ソロ
973|サウンド
974|SoundFont
975|バンク内のSoundFont
976|SoundFont…
977|サウンド
978|ソース
979|空間
980|スペクトル
981|スペクトラル
982|スペクトラル:瞬間のスペクトルを持続、滑らかなパッド
983|グレイン:短いグレインを反復、止めたテープのように
984|音声
985|速度
986|速度量
987|スパイラル
988|分離(バンドのみ)
989|チャンネル分割
990|スプレー
991|スプレッド
992|スプリング
993|矩形
994|ソース
995|標準
996|開始
997|開始を再生位置へ
998|ステップ
999|ステップ長
1000|ステップシーケンサー
1001|ステップ
1002|ステップ /
1003|ステップ ›
1004|‹ ステップ
1005|ステレオ
1006|ステレオモード
1007|ストレート
1008|ストライク
1009|ストライクレベル
1010|弦
1011|スタジオ
1012|スタッター
1013|サブ
1014|合計
1015|両方に合計
1016|サステイン
1017|入れ替え
1018|スウェル
1019|スイング
1020|対称
1021|同期
1022|システム
1023|タグ(空:書き込まない)
1024|テール
1025|外す
1026|テープ
1027|テープディレイ
1028|テープ:固有の速度、ピッチで速度が変わる
1029|タップ
1030|ターゲット
1031|テンプレートを保存しました:
1032|テンプレート:
1033|テンポ
1034|テンポブロック
1035|ブレイク
1036|クリップ
1037|SoundFont固有
1038|曲固有 · ↕ドラッグか入力
1039|プロジェクト · ↕ドラッグか入力
1040|このエンジンはまだ利用できません。
1041|スレッショルド
1042|スレッショルド
1043|チルト
1044|音色
1045|タイム
1046|回数
1047|へ
1048|終了小節
1049|小節に
1050|クリップボードへ
1051|Kadavraへ
1052|再生位置へ
1053|行へ
1054|▏へ
1055|トーン
1056|TPDF:従来の書き出しと同じ。ほぼすべてに適切。
1057|トランジェント
1058|トランジション
1059|トランスポート
1060|移調
1061|トレモロ
1062|三角
1063|三角
1064|トリガー
1065|トリム
1066|3連符
1067|トゥルーピーク
1068|チューン
1069|新しい2トラック
1070|再生位置の下
1071|ユニゾン
1072|上
1073|上下
1074|ユーティリティ
1075|変化
1076|変化
1077|広大
1078|VCA
1079|VCO
1080|ベロシティ
1081|ベロシティ上限
1082|ベロシティ下限
1083|ビブラート
1084|ビデオ · トラック
1085|表示
1086|バイオレット
1087|ボコーダー
1088|ボイスモード
1089|ボイス位相
1090|母音
1091|ウォーク
1092|ウォール
1093|ワープ(テンポ)
1094|ワープ:テンポに追従
1095|波形
1096|波形
1097|ウェーブテーブル
1098|ウェット
1099|場所
1100|ホワイト
1101|全体
1102|全音音階
1103|トラック全体
1104|ワイド(音全体)
1105|幅
1106|ウィンドウ
1107|オーディオを含める(どの端末でも開ける)
1108|オーディオなし(小さい:開く端末で音を探す)
1109|対象
1110|最大で対応
1111|ワウ
1112|折り返し
1113|書き込み
1114|クロスフェード
1115|· 固定
1116|· キット
1117|· さらに編集
1118|· 反転
1119|· 行
1120|· スキャン
1121|· ● オートメーション待機
1122|‹ 戻る
1123|→ 点灯した入力
1124|→ マーカー
1125|→ マーカー + テンポ
1126|▶ A 前
1127|▶ B 後
1128|▶ ビデオ · トラック
1129|○ メトロノーム
1130|● メトロノーム
1131|● 録音
1132|+dB
1133|−dB
1134|マーカー
1135|ポイント
1136|キュー
1137|センド
1138|プロジェクトフォルダを許可
1139|インストゥルメントのない古いチャンネル
1140|オートメーションモード
1141|B/Aマップ
1142|下にカーブ
1143|上にカーブ
1144|ピッカーを開けません:
1145|録音を書き込めません:
1146|このレポートをコピーして送ってください。問題の修正に役立ちます。端末から自動で送信されることはありません。
1147|結果を適用できません:
1148|読み込めませんでした
1149|プロジェクトを開けません:
1150|方向
1151|エンジン速度(約1分)
1152|マスターの各パラメーターに行があります
1153|鳴っているものすべて
1154|モジュールなし
1155|プロジェクトを書き出し:
1156|FFTサイズ
1157|ファイル
1158|完全診断 — 長時間(約12分)
1159|マーカー間にオーディオがありません
1160|プロジェクトを読み込み:
1161|内部録音に失敗しました:
1162|Kadavraが満杯です:ミックス用のトラックを選んでください
1163|キー: T
1164|左
1165|右
1166|左 / 右
1167|ライブSafoには選択トラックのオーディオが必要です(またはマイク入力を使用)
1168|ラウドネス目標
1169|merge: トラックBを選択(オーディオのある別トラック)
1170|merge: オーディオのある空きトラックが他にありません
1171|merge: 追加できるオーディオのあるトラックがありません
1172|merge: 別トラックにオーディオを入れてBとして使ってください
1173|merge: ソースは最大7つ
1174|merge: トラックA(選択中)にオーディオが必要です
1175|マイクを初期化できません
1176|新規プロジェクト:
1177|ディザなし:既に16/24ビットの音声には正確。静かなフェードは粒状になることがあります。
1178|このセッションにプリセットはありません:「プリセットを保存」でパッチを名前付きで保存します。
1179|サンプルフォルダはまだありません:音の入った端末のフォルダを選んでください(WAV、MP3、FLAC、OGG、M4A…)。
1180|マーカー間にオーディオのあるトラックがありません
1181|ビデオのあるトラックがありません:先にビデオを読み込んでください
1182|まだありません。.sf2を読み込むと全曲で使えます。
1183|まだありません。オーディオを読み込むかトラックから取ると全曲で使えます。
1184|未読み込み:
1185|ノートの長さ
1186|このモジュールはオートメーションできません
1187|ピークホールド
1188|再生エラー:
1189|もう一度「削除」を押すとプロジェクトとオーディオを完全に削除します
1190|録音に失敗しました:
1191|カーブを描くにはノートを選択(トラッカーまたはピアノロール)
1192|セッションレート
1193|シェイプ:5kHz以下のノイズを約16dB低減、12kHz以上は増加。16ビットマスター向け。
1194|表示
1195|サイドチェーン
1196|slicer: 選択トラックにオーディオが必要です
1197|サウンド出力
1198|ソースB
1199|スペクトラム平均
1200|分割:再生位置が選択トラックのリージョン上にありません
1201|セッションレートを変えるには再生関連の作業(録音、ライブ、モニター、処理)を止めてください
1202|先にマイク録音を止めてください
1203|先に録音を止めてください
1204|先にタイムラインのリージョンをタップ
1205|ここをタップして編集中のパターンを配置
1206|テンポカーブ オン
1207|その結果はもうありません
1208|アプリのバンク:全曲で使用
1209|マイクの許可がありません:録音とライブ入力に必要です
1210|開いているプロジェクトは削除できません:先に別のものを開いてください
1211|プロジェクトを完全には削除できませんでした
1212|選択トラックにオーディオがありません
1213|セッションを保存できません:
1214|セッションが満杯です:ミックスの配置先(オーディオは置き換わります)
1215|このエンジンには選択トラックのオーディオが必要です
1216|約3分を超えるトラック(ステレオ):ライブSafoはストレージから読み込むため途切れることがあります
1217|velazquez: 先に画像を選んでください
1218|wagner: コンボリューション用のインパルス応答(WAV)を読み込んでください
1219|wagner: ミックス0、処理なし
1220|heisenberg: ミックス0・シェイプオフ、処理なし
1221|charon: 変更なし(全バンドがフラットかオフ)
1222|実行中のタスクを待ってください
1223|先に実行中のタスクを待つ(または録音を止める)
1224|先に実行中のタスクを待ってください
1225|実行中のタスクの終了を待ってください
1226|ワープ:クリップに合わせて伸縮 — テンポに追従、ピッチは別
1227|先に保留中の結果を適用・書き出し・破棄してください:ベンチマークは処理枠を使います
1228|先に保留中の結果を適用・書き出し・破棄してください:診断は処理枠を使います
1229|−14 LUFS · ストリーミング
1230|−16 LUFS · ポッドキャスト
1231|−23 LUFS · 放送
1232|−9 LUFS · 大音量マスター
1233|アタック → マーカー
1234|カット位置でクロスフェード
1235|デクリック
1236|デクリップ
1237|ハム除去
1238|ポップ・インパルスノイズ除去
1239|エンベロープポイント
1240|エキスパンダー
1241|フェード
1242|長さに合わせる
1243|1つのファイルに結合
1244|モノ → ステレオ
1245|ノイズゲート
1246|ノイズリダクション
1247|ピッチ(長さ保持)
1248|DCオフセット除去
1249|リピート
1250|ランブルフィルター
1251|速度とピッチ(テープ)
1252|ステレオ → モノファイル
1253|テンポ(ピッチ保持)
1254|音声クリーンアップ
1255|表情
1256|ストレッチ
"""

    private const val MANUAL_JA_1 = """
473a0aae|# Kadavra — マニュアル (v{v})
f8e07987|アプリ自身が持つモジュール・ページ・コントロールの説明から作られています。アプリ内では、モジュールのパネルの ? から開けます。
305fe230|## 基本操作
dce3f13d|- **トラック**は上部に並びます。(+) で追加し、種類を選びます — Kadavra(オーディオとそのモジュール)、Lambda(ノイズ、ドローン、画像)、Sapphire(作曲)。選択中のトラックのセッションによって、パネルに出るモジュールが決まります。
53cd9d57|- **モジュール**は上部の ‹ › で選びます。それぞれにページ(タブ)があり、まず主なコントロールが表示されます。その下の **もっと見る** で全ページ・グループ・コントロールが開きます(**表示を減らす** で閉じます。モジュールごとに記憶)。画面より高いときはパネルがスクロールします。画面を覆うヒントはありません (0.75)。迷ったら、各モジュールの上部と Sapphire の上段にある **?** でこのマニュアルが開きます。スライダーをダブルタップすると初期値に戻り、ドラッグ中は値が上に浮かんで表示されます(指をスライダーから離すと細かい刻みになり「微調整」と表示)。
10610aa1|- **波形** (0.77) はオーディオを編集する場所です。**タップ**:再生位置がそこへ移動。**ドラッグ**:1本指でスクロール、2本指でズーム。**リージョンを長押し**:選択されます — **端**をドラッグしてトリム、丸い **フェードハンドル**(上の角)でフェードを設定、本体を **長押ししてドラッグ** で移動。端はほかの端、再生位置、マーカーにスナップします。それ以外の場所で **長押ししてドラッグ**:時間範囲の選択になり、その **端** もドラッグできます。端やフェードを、指を行の上か下にずらしてドラッグすると、より細かく動きます(スナップなし)。波形の上のボタンは選択に応じて変わります — リージョン(分割、複製、反転、ゲイン、削除…)、時間範囲(フェードイン、フェードアウト、無音化、切り抜き、トリム、コピー、カット、貼り付け、削除、ループ、ノーマライズ。Twilight 全体は独立したモジュール)— **⋯** ですべてのボタンを表示。元に戻す ↶ とやり直す ↷ は常にあります。スクラブは ⚙ で切り替えます。
0ea89635|- **Sapphire では** (0.78) **元に戻す** ↶ と **やり直す** ↷ が常に上段にあります:トラッカー、ピアノロール、チャンネル、マスターのどこでも。チャンネル画面の下には **鍵盤** があります(**⌨ 鍵盤** で開閉。状態は記憶)。複数の指で和音、指を滑らせると通過した鍵盤を順に鳴らします。− と + でオクターブ、Vel で強さを変えます。音はチャンネルの楽器・エフェクト・マスターを通るので、変更はすぐに聞こえます。ピアノロールでは、選択した1音に専用の長さドットがあります。複数のときは選択範囲の右下に1つのドットが共通の長さ(または「混在」)を示し、すべてをまとめて変えます。右上のリングは比率を保って伸縮します。
af654300|- **再生** (0.81):トランスポートの横のボタンが再生の進み方を示します — **→ 先へ** は終わりを過ぎても停止するまで進み、**↺ ループ** は内容(または終了マーカー)が終わると再生開始位置へ戻ります。⟳ はこれまでどおりマーカー間をループします。
06dedf82|- **トラッカーのヘッダー** (0.81) には **S**(ソロ:ソロのチャンネルだけが鳴る)と **M**(ミュート)があります — 0.86 からは明るいすりガラスの丸いボタン2つで、オンのときは各自の色に光ります。横向きでは、スコープがヘッダーの下半分を占めます。チャンネル画面では S が M の隣にあります。ピアノロールでは、選択枠の中のどこをドラッグしても選択中の全ノートが動きます。
b75fb84b|- **マスターの列** (0.84) はトラッカーの先頭です — 左(縦)または上(横)にあり、幅はチャンネルと同じ:名前とスコープ。ヘッダーをタップするとマスター画面が開きます。チャンネルではないので移動や削除はできず、その上にドラッグしたチャンネルはマスターのすぐ後ろに入ります。
f147978e|- **マスターのオートメーションはブロックで** (0.85):マスター自身の列には音量のブロック — ミックス (0.86) — が入ります。空いた場所をタップ:+ ここにブロック(4拍、その位置のレベルで)、または + オートメーション行(テンポやエフェクト用、チャンネルと同じく横に並ぶ行 AUTO M)。ブロックをタップで選択、もう一度で描画。ドラッグで移動、長押しで 編集・長さ・削除。同じ行のブロックは重なりません。ブロックの外ではカーブは値を保ちます。以前のマスターカーブを持つ曲は、カーブごとに点を覆う1つのブロックになります(音は同じ)。
d617af01|- **新しい曲はチャンネルなしで始まります** (0.87):トラッカーの **+** で曲に必要なものを1つずつ追加します — ブロック(新しい楽器チャンネルの再生位置に)、オーディオ(新しいオーディオチャンネル)、空のチャンネル、マスターのミックスブロック、マスターのオートメーション行。ヘッダーには短い名前が出ます:チャンネル自身の名前、または番号と鳴らしているもの。
88450121|- **マスターはチャンネルと同じように使えます** (0.87):空いた場所をタップすると同じ小さなメニュー — + ブロック(列ならミックス、行ならその行のもの)、+ オートメーション(テンポ、エフェクト)、貼り付け。長押しして動かすと、チャンネルのブロックと一緒にマークされます(一緒に移動・コピー・削除)。選択したブロックの終端には長さドットがあります。
2c5593c9|- **表示** (0.87):もっと… → 表示:針に追従する(再生中のみ。グリッドに指を置くと一瞬止まる)か、置いた位置にとどまります。ブロックや選択をタップしても、編集しても、トラッカーでもピアノロールでも表示は動きません。端に近い名前は、1文字ずつ縦に折り返さず、消えていく端の下へそのまま続きます。
2c942752|- **チャンネルの列はすべてブロック用に** (0.85):右側の細い音量ストリップはなくなりました。チャンネルの音量はほかと同じくオートメーションで:+ オートメーション → ミックス → ボリューム(専用の行)。
9c0723b4|- **後ろに追加 / 前に追加** (0.85):チャンネルのメニュー(ヘッダーを長押し、またはチャンネル画面の ≡)で、そのすぐ後ろ(右側、横向きなら下)かすぐ前に空のチャンネルを追加します。
9e8a5ed6|- **ノートのオプション** (0.85):コピー、削除、スナップ、もっと… は、ノートを長押ししたとき、または2つ以上のノートのグループで表示されます — ノートを描いたりタップしたときは出ません。グループの伸縮リングや長さドットから離れて浮かびます。
90cf1f6a|- **ブロックのマーク** (0.84):トラッカーのグリッドを長押しして指を動かすと、通過したブロックがまとめてマークされ(すでに選択中のブロックも加わります)、明るい枠で囲まれます。枠の中のどこをドラッグしても、時間方向にもチャンネル間にもまとめて動きます(オートメーションブロックは自分の行のまま)。ボタン (0.86):**コピー**(配置のまま)、**削除**、**完了**。その後、空いた場所のクイックメニューに **貼り付け** が出ます:最初のブロックをそこへ、いちばん下のチャンネルをそのチャンネルへ、ほかは元の並びどおりに。空いた場所をタップで解除、ブロックをタップでそのブロックだけを選択。動かさずに長押しして離すと、ブロックならそのメニュー、空いた場所ならクイックメニューが開きます。
4ddf678e|- **再生中の描画** (0.84):曲の再生中、ピアノロールで描いたり動かしたりしたノートは鳴りません(針が届いたときに鳴ります)。停止中は、ノートを上下にドラッグするたびにガイド音が1つ鳴ります。**↺ ループ** は最後のブロックが終わるとすぐ戻ります。その後の無音から再生を始めた場合は、まずその無音を1回再生します。
5a8b65d0|- **Sapphire のチャンネル**は最初は空です。トラッカーでチャンネルのヘッダーをタップして画面を開き、**+ 追加** でモジュールを入れます:楽器(Kadavra Console、オシレーター、FM シンセ、撥弦、サンプラー、SoundFont、ドラムマシン、モジュラーパッチ)、アルペジエーター、エフェクト。各モジュールは上から順にその位置で音に加わり、何も置き換えられません。エフェクトはその前にあるものにかかるので、オシレーター → Wagner → オシレーター では2つ目のオシレーターは素の音です。枠をドラッグして並べ替え、≡ でコピー(+ 追加 でどのチャンネルにも貼り付け)、複製、削除ができます。
89461f34|- **Kadavra Console** (0.63):+ 追加 → Kadavra Console — アプリ独自の音色バンク。丸くやわらかい、ゲーム機のような 32 kHz の音です:General MIDI の128音色をファミリー別に(ピアノ、クロマチックパーカッション、オルガン、ギター、ベース、ストリングス、アンサンブル、ブラス、リード、パイプ、シンセリード、パッドとエフェクト、民族楽器、打楽器、効果音)、Kadavra ボイス(Upright Piano、Glossy EP、Aqua Vibes、Bossa Nylon、Bossa Upright、Spiccato Strings、Breathy Flute、Aero Pad、Sky Choir、Glass Bell、Bubbles、Water Kalimba、Sparkle、Console Chirp)、General MIDI ドラム配置の3キット(Console、ブラシ・クロススティック・スルドの Bossa、水滴とガラスの Aero)。SoundFont モジュールとして鳴ります(エンベロープ、音色、レベル)。バンクの SoundFont 一覧にもあります。クレジット:ピアノは Alexander Holm 作 Salamander Grand Piano V3(CC-BY 3.0)、ストリングス・ブラス・木管・アップライトピアノは Versilian Studios の VSCO 2 Community Edition(CC0)、鍵盤打楽器・ハープ・チェンバロ・サックス・カリンバ・パーカッションは VCSL(CC0)、残りは Kadavra による合成です。
c93b8052|- **Console Bank 2** (0.82):楽器がタッチに反応します。ピアノは4段階の強弱を収録、打弦・撥弦楽器は弱く弾くとやわらかく暗いアタックに、録音された楽器は弱い・強いテイクを持ちます。そっと弾けば音量だけでなく音そのものが変わります。ストリングス、ブラス、木管は録音になりました。電話は押している間鳴り続けます。旧音色は Console Chirp です。最大ベロシティでは他の楽器はすべて以前と同じ音で、最初のバンクで作った曲はそのバンクのままです。
8fdfb3d1|- **オートメーションチャンネル** (0.64):トラッカーで + オートメーション(空いた場所をタップ)を選ぶと、チャンネルの横にチャンネルと同じ幅のオートメーションチャンネルが追加され、パラメーターの1つを担当します。ヘッダーには AUTO と動かす対象が表示され、半透明の線がパラメーターの初期値を示します。ブロックにはカーブが表示されます。編集 で開いて描きます:**✎ 描画** がオンなら、指でなぞるとカーブになり、点と点が直線で結ばれます(指を追うジグザグで、階段にはなりません。なぞった部分は置き換え)。2本指で移動とズーム。**✋ 移動** では従来どおり1本指でスクロール。タップで点を追加、ドラッグで移動、長押しで形(ステップ、直線、カーブ)を変更。初期値は横切る半透明の線で表示されます。0.83 からは、ディレイやリバーブの自動化された設定は再生処理の中ではなく横で計算されるので、動くレーンでもクリックノイズの心配がありません。書き出し時はその場で適用され、毎回同じ結果になります。
2299af3f|- **横向きのトラッカー** (0.66、1.2.0 から 一般 に):一般(バーの ⚙)→ TRACKER **⇅ 縦** / **⇆ 横** — 時間は左から右、チャンネルは行に、ヘッダーは左、小節番号は上、オートメーションチャンネルは自分のチャンネルの下の行に。ノートとカーブは上方向に伸びます。向きが変わるだけで動作は同じ。選択は記憶されます。
5cf17098|- **起動音** (0.67–0.75):アプリが開いて読み込みが終わると、Kadavra のサウンドが鳴り、ロゴが1秒足らずで動き出します — ふっくら光るドットが音のアタックに合わせて四方から集まり、それぞれ思い思いに動きながら左上のまわりをだんだん速く回り、軽く弾むようにロゴへまとまって、光が消えたところでロゴが生まれます。背景の画面はぼかしからくっきりと戻ります。タイミングは画面の回転ではなく音そのものが決めます。マニュアルの **起動音** ボタンでオン/オフできます。ロゴのドットはほんのり真珠色で、影はありません (0.74)。
a7d84768|- **サウンドバンク**:読み込んだ SoundFont やサンプルは、すべての曲で使えるようにアプリ内に残ります(+ 追加 → SoundFont または サンプラー に、読み込み とともに一覧表示)。SoundFont モジュールはプリセットを大きく表示し(‹ ›、検索付きの プリセット…)、独自のエンベロープ・音色・レベルを持ちます。「バンクに保存」でモジュールを設定ごと保存できます。曲は使っているものをコピーして持ちます。
debb07de|- **ほかの楽器フォーマット** (0.61):SoundFont 一覧の 読み込み… は .sf2、**.sf3**(圧縮サンプルを展開)、または **SFZ** や **DecentSampler** の楽器をサンプルごと収めた **.zip**(または .dslibrary)を受け付けます — それぞれがバンク内の1つの SoundFont のプリセットになります:キーとベロシティのゾーン、ルートキー、チューニング、音量、パン、ループ、音量エンベロープは保持されます(フィルター、モジュレーション、リリーストリガー、キースイッチは対象外。ラウンドロビンは最初の1つ)。
6df584d1|- **サンプラー**:+ 追加 → サンプラー で、バンクのサンプル、任意のオーディオファイル(WAV、MP3、FLAC、OGG…)、または再生位置のトラックを取り込みます。SAMPLE で S と E をドラッグして使う部分を決め、L でループ。ノーマライズ、音程を検出(ROOT を合わせる)、反転、フェード、スライス(トランジェントごと、または均等に、キーごとに1つ)、1回再生か押している間、自身のピッチか鍵盤のピッチか。
3f572e80|- **ドラムマシン**:+ 追加 → ドラムマシン。PADS:16個のパッド(タップで試聴・編集)。それぞれ合成ドラム(キック、スネア、クラップ、ハイハット、タム、リム、カウベル、シンバル、クラーベ、ザップ、ノイズ、水滴、シェイカー)かサンプル(バンク、トラック、任意のオーディオファイル)で、チューン、ディケイ、レベル、パンを持ちます。PAD:音色、スナップ、ドライブ、チョークグループ(クローズドハイハットがオープンを止める)、反転、サンプルの開始と終了。KIT:Boom、Punch、Synthwave、Bossa(フェルトキック、クロススティック、ブラシ、シェイカー、スルド、アゴゴ、トライアングル、パンデイロ、軽いスウィング)、Aero(丸いキック、スナップ、水滴、泡、ガラス、チャイム、きらめき)、Crushed、Lo-fi、Trap、Techno。STEPS:チャンネルのブロック上のパッドのグリッド(+ 1小節 で作成)。ステップをタップでオン/オフ、長押しで編集 — ベロシティ、確率、ラチェット(ステップ内で打音を繰り返し、ピッチとベロシティが変化)、グリッド(1/8、1/16、1/32、3連符)、スウィング、パッドを埋める(全ステップ、裏拍、表拍…)。ステップは普通のノートなので、トラッカーとピアノロールにも表示されます。ステップはパッドを **逆再生** できます(REVERSE。パッドの1オクターブと3度上の鍵盤 52–67 で逆再生)。
2278eb03|- **ブレイク**:KIT → ブレイクをスライス… — ループ(バンク、再生位置のトラック、任意のオーディオファイル)をアタックごと、または8か16の均等なスライスに切ってパッドに並べ(互いに音を止め合います)、曲のテンポで1、2、4小節になるようチューニングし、元の並びを新しいブロックに書き込みます。そのまま並べ替え、連打、反転ができます。
83a59278|- **Stutter**(+ 追加 → ブレイクと汚し):ビートリピート — 1拍、2拍、1小節…ごとに、WHERE から HOW LONG の間、GRID(1/4〜1/64、3連符)の一片をつかんで繰り返します。繰り返すたびに FADE と PITCH が進み、指定すれば逆再生。CHANCE は毎回同じように決まります。**Crusher**:形状(ソフト、ハード、フォールド、整流)へのドライブ、サンプルレート、ビット、音色、出力。どちらもトラック、バス、マスターでも、曲のビートに合わせて動きます。
56ed95eb|- **Synthwave** (0.62):+ 追加 → **FM シンセ**(2オペレーター:RATIO、DEPTH、DEPTH DECAY、DEPTH HOLD、FEEDBACK — エレピ、ベル、ベース)、最大7ボイスのユニゾンを持つオシレーター(スーパーソウ)。エフェクトは **Chorus**(モード I、II、I+II、フリー)と **Pump**(拍、1/8、1/2、小節ごとにレベルが沈み、カーブに沿って戻る:曲に合わせたサイドチェインのうねり)。
76ff0a08|- **より深いモジュール、プリセットなし** (0.65):音は選ぶのではなく作るもの — + 追加 はモジュールだけを提示します。**撥弦**(Karplus–Strong):BRIGHTNESS(フェルトからピックまで)、RING(中央のドで消えるまでの秒数。低音ほど長く響く)、POSITION(ブリッジ寄りは細く、中央は丸く)。どのモジュールとも同じエンベロープ、フィルター、LFO、モジュレーション付き — ギター、ハープ、琴、ベース、撥弦ベル。オシレーター、FM、撥弦のすべてのモジュールに **FORMANT** フィルターモード(3つの母音共鳴:カットオフのスライダーが VOWEL(u o a e i)になり、フィルターエンベロープ、LFO、モジュレーションで動く — しゃべるベース、クワイア、母音スイープ)と **DRIVE**(フィルター後の飽和)があります。
b02c1284|- **ページ分けされた設定** (1.5.3):まずスタジオ自身の設定、次に 画面、言語(English、Português、Español、日本語)、サウンド、診断。複数の値を持つボタンは、小さな一覧を開きます。
b156528d|- **安定した再生** (1.5.2):出力はこの端末に必要なバッファで始まり、それを記憶するので、再生や再開でクリックしません。マスターのリミッターがピークを事前に下げるので、何も歪みません。停止するとメーターはゼロまで下がります。それでもクリックする端末は:歯車 → **安定出力**。
a2492671|- **端から端まで** (1.5.1):横向きではウィンドウが画面全体を使い、ボタンの列が横にずれることはありません(狭い画面では少し小さく描かれます)。Kadavra と Lambda では各場所がそれぞれの時間を持ち、M はありません。Sapphire のチャンネルでは、楽器かアルペジエーターを開いている間、鍵盤が表示されます。
510906e3|- **ウィンドウの整理** (1.5.0):横向きでは、ステータスがロゴの横に、ミキサーが右側に全高で並びます。Kadavra の 読み込み は、トラックにオーディオが入ると 取り出し に変わります。Sapphire ではチャンネルがコンパクトな1行(メニュー、名前、スコープ、閉じる)で開き、音量とパンはミキサーにあります。マスターの行はミキサーの上端。トラッカーが左から右のとき、グリッドのボタンは隅にあります。マスターにはリミッターがあり、大きすぎるミックスは歪む代わりに下げられます。
b7b672c3|- **横向きウィンドウ** (1.4.0):横向きではアプリが1つのウィンドウに — 右側にミキサー、下にチャンネルの鍵盤。昔の列表示は ⚙ → アイランド。⚙ → 言語:Português、Español。スライド:ドットはグライドの到達点(横方向と上下)。2本指で横に:ビブラートのかかり始め。
99d5d6ca|- **スライド** (1.3.0):ピアノロールでノートに スライド をかけ、∿ で形を作ります — スライド自体やそのドットをドラッグ、ピンチでビブラート。2つ目のノートを長押ししてつなげます。素早く2回タップでノートを削除(一般 → ノート)。全画面:⚙ → ステータスバー。
5e3e23f4|- **1度に1モジュール** (1.2.0):Sapphire のチャンネルでモジュール名をタップすると、スタジオ全体の上に開きます。ヘッダーの ˅ (1.3.0) で残りが戻ります。LFO 1 は ENVELOPE の下、LFO 2 は FILTER の下。ノートをタップでそのボタン、空いた場所を長押しで貼り付け位置をマーク。オートメーションは ✎ オンで描きます。**横向き** は ⚙ にあります。
955e26ec|- **独立したスタジオ** (1.1.0):各スタジオは単独で再生・書き出しします。どのスタジオにも **⚙**:書き出し、スクラブ、アプリの設定、診断。**処理** は結果をその場に置き、**プレビュー** で再生します。**やること** は ? の奥。Sapphire では、開いたチャンネルの鍵盤がミキサーの位置、下側に出ます。
071af147|- **Kadavra 1.0** (1.0.0):初めての完全版 — ここまでのすべてをひとつに。
f5336e78|- **エフェクト** (0.99.5):**ダイナミック EQ**(+ 追加 → EQ)、**テープディレイ** と **Convolver**(+ 追加 → 空間)、そして Wagner のルーム Studio、Spring、Vast。Convolver はいちばん重いエフェクトなので、遅めの端末では LENGTH を短めに。
5210faa2|- **音色の追加** (0.99.4):新しい楽器プリセット12個(レイヤー楽器の ‹ ›)、ドラムキット Lo-fi、Trap、Techno、そして SoundFont の VARIATION(ノートごとにわずかに変化し、連打が生演奏らしく聞こえます)。
5ea2835e|- **ミックスツール** (0.99.3):+ 追加 → レベル に **マルチバンド**、**ディエッサー**、**トランジェント**。チャンネルの **コンプレッサー** や **ゲート** は別のチャンネルを聞けます:枠の **キー: 自身** をタップして選択(キックでベースを下げるなど)。ピアノロールの ⋯ → **その他の編集…**:クオンタイズ(完全または半分)、スウィング、ヒューマナイズ、クレッシェンド、ベロシティ、逆行、反転、ストラム。
662170e1|- **鍵盤と TalkBack** (0.99.2):TalkBack 使用時は、チャンネルの鍵盤のキーを指が探り当てるたびに読み上げ、ダブルタップで鳴らします。
76b312c2|- **低レイテンシー** (0.99.1):弾いた音がより早く聞こえます — 出力バッファは端末が許す限り小さくなっています。再生がクリックする端末では **安定出力**(マニュアルのボタン)をオンに。バッファが大きくなり、遅れが少し増えます。
24a56641|- **曲を .kdv ファイルに** (0.99):Sapphire → **プロジェクト** は各曲を **Documents/Kadavra/Projects** に .kdv として保存します(最初に一度許可):フォルダー、保存、開く、名前変更、色、移動、複製、削除。曲やフォルダーごとの **読み込み**、一部または全部の **書き出し**(オーディオ込みかなしか)。開くと、アプリ内、サンプルフォルダー、端末内から音を見つけます。**サンプルフォルダー**(一般 → サンプルバンク…):音の入った端末のフォルダーを好きなだけ。
716f0eec|- **マイクとループ** (0.98):録音の横の **マイク** アイコンで選択中の場所に録音、バーの **信号** アイコンでモニターします。**ループ** は最後の小節が終わると先頭に戻ります。
9a34b39e|- **フィールド動画** (0.97、Lambda):書き出し… → **フィールド動画** で、フィールドの MP4 を作ります — 動くフィールド、音が読む点、そしてその音。
fc160249|- **Console Bank 3** (0.96):Kadavra Console に独自のファミリーが6つ増えました — **Experimental**、**Breakcore**、**Hyperpop**、**Dreamcore**、**ゲーム機の時代**、**ノスタルジア** — さらに **Breakcore**、**Hyperpop**、**Chip**、**Lo-fi** キット。以前に作った曲は、作ったときのバンクのままです。
28ad6150|- **書き出しシートとマスターバランス** (0.95):Kadavra と Lambda の **書き出し…** は、何を、どこへ(端末、Sapphire、サンプルバンク)、範囲、品質 を尋ね、**今すぐ書き出す** で実行します。M では **M PAN** でスタジオのミックスの左右バランスを調整します(Sapphire はミキサーの MASTER PAN)。一般 → **チャンネルヘッダー**:トラッカーのヘッダーにゲイン、パン、ボリュームを表示。
933dfba1|- **Wavetable** と **Granular** (0.94):+ 追加 → **Wavetable** — 最大8フレーム。それぞれ指で描いた1周期、または倍音のバー(加算合成)。**POSITION** でフレーム間をモーフィング(MOD → パルス幅で動かせます)。形状…、スムーズ、描画 ↔ 倍音、+ フレーム。+ 追加 → **Granular** — サンプルを粒に:GRAIN POS(波形上の線)、GRAIN SIZE、DENSITY、SPRAY、SCAN(0 で静止)、PITCH RAND、WIDTH。MOD → サンプル開始位置で粒の位置を動かします。
cbe00748|- **Field** と **Biology** (0.93、Lambda):Field はシードを数学的な場に変え、パネルに表示し、**ハーモニック** か **アンサンブル** の声で鳴らします — **フリー**(長さいっぱいに滑らかに)または **テンポに合わせて**(BARS と、グリッド上で読み取って打つ STEP)。Biology は選択中のトラックの上に音の生命体を育てます:トラックを聞いて反応する粒、共鳴する生き物、エコーが、CURVE に沿って AT START の強さから AT END の強さへ。
7df51e75|- **プロジェクト** (0.92):Sapphire の曲は端末のフォルダー(Kadavra/Projects)に保存されます:**保存**(そのフォルダーへ。変更のたびに数秒後に自動保存も)、**新規として保存…**、**開く**、**名前変更**(フォルダーも)、**色**、**+ 新しい曲**。オーディオクリップは最長20分。2分を超えるものは再生しながらストレージから読み込みます。
f68650c0|- **Sapphire のミキサー** (0.91):Sapphire を開いている間、下部に最大64チャンネル — それぞれレベルで光り、**M** と **S** 付き。一度に7つ表示され、残りはマスターの下へスライドします。ストリップを長押し:**すべてミュート** か **リセット**。右の列は選択中のチャンネル(M を選ぶとマスター)の音量で、**ゲイン · パン · ボリューム** でスライダーが開きます。スタジオはヘッダー下のボタン(KADAVRA、SAPPHIRE、LAMBDA)で切り替えます。
8b0f0a2c|- **3つのスタジオ** (0.90):ヘッダーは固定 — Kadavra、Sapphire、Lambda — タップすると前回の状態で開きます。それぞれに7つの場所:ミキサーの **1–7**(タップで開く、空の場所は暗め)と、スタジオのミックスと専用マスターの **M**。Kadavra と Lambda の **書き出し…** は、このオーディオ、ミックス、または全オーディオを端末、Sapphire(新しいオーディオチャンネル)、サンプルバンクへ送ります。プロジェクトは Sapphire が管理します。
5fd0dd58|- **一般** (0.89):トラッカー横の ⚙ — 曲のテンポ、拍子、1拍あたりの行数、スケール。**書き出し…**(曲のミックス、各チャンネル、または MIDI。小節範囲。端末のフォルダー、Kadavra、サンプルバンクへ。WAV 16、24、32ビット浮動小数点)、**読み込み…**、**サンプルバンク…**。新しいチャンネルは最後のチャンネルの後の **+** と、選択中のチャンネルの次の行の **+** から。ブロック、グループ、ノートを端までドラッグすると表示も一緒に動きます。
6c00903e|- **サンプルバンク** (0.89):端末内の音のフォルダーで、一度選んだ Kadavra フォルダーの中にあります。それぞれ名前(フォルダー名。名前を変えるとフォルダー名も変わる)と色を持ちます。オーディオチャンネルの + オーディオ:**オーディオを読み込む**(直接)、**サンプルバンクへ読み込む**、**サンプルバンクから読み込む**(新規 でファイルを取り込んでそこに保存)。
bd2a8b21|- **モーション** (0.88。セクションは 1.1.0 で廃止 — 音は動きを保ち、MOD がパラメーターを動かします):オシレーター、FM、撥弦レイヤーの **MOTION** セクションにはパラメーターごとのタブ — VOL、CUT、RES、PITCH、PAN、PW、RESO — があり、それぞれ **エンベロープ**(ディレイ、アタック、ホールド、ディケイ、サステイン、リリース、パラメーター単位の量)と **LFO**(形状 — サイン、三角、ノコギリ、矩形、ランダム、ドリフト、ランプ — 速さかテンポ、ディレイ、アタック、量、グローバル:全ノートで1つの LFO か、ノートごとか)を持ちます。グラフが動きを描き、• は動きのあるタブの印です。SOURCE → **+ ウェーブ** でレイヤーの下に最大3つの波(形状、音程、微調整、レベル)を追加でき、すべてエンベロープとフィルターを通ります。FILTER → **レゾネーター**:ノートに合わせたコムフィルター(比率、半音、響き、ダンプ)。音のヘッダーの **+ レイヤー** で独自構成のレイヤーを追加します。
28140fa5|- **オーディオチャンネル**:+ チャンネル → オーディオチャンネル(または空のチャンネルで + 追加 → オーディオチャンネル)。クリップはノートではなくオーディオ:**● 録音** は曲の再生中に再生位置からマイクを録音(ヘッドホン推奨)。またはバンク、Kadavra のトラック、任意のファイル(読み込み…)から取り込みます。トラッカーでは、チャンネルの空いた場所に + ここにオーディオ が出ます。クリップはブロックと同じように移動・伸縮できます。チャンネル画面:GAIN、PITCH、MODE — **テープ**(独自の速度。ピッチで速度も変わる)か **ワープ**(クリップに合わせて伸縮:テンポとグリッドに追従、ピッチは独立。FIT で1–16小節)、LENGTH は長さ、START はファイル内の開始位置、フェード、REVERSE、LOOP。エフェクトとオートメーションは他のチャンネルと同じです。
5e82ebb9|- **どのノートにもラチェット**:RATCHET、ROLL PITCH、ROLL VELOCITY は NOTE ページ(とドラムグリッドのステップ)にあります。
5ddf729e|- **やること**(? の奥)は、やりたいこと(「音を伸ばす」「ノイズを消す」「ドローンを作る」「曲を書く」)を一覧にし、それを行うスタジオとモジュールを開きます。
22e721ff|- **処理** はモジュールをトラック(または範囲)にかけて結果をその場に置きます(元に戻す で取り消し)。**プレビュー** は短い部分を再生します。
7ff308cb|- **読み込み/書き出し**:WAV、FLAC、Opus。サンプルレート、ディザー、モノ、タグ、マスタリングは **オプション** に。書き出したファイルはすべて測定し、読み戻して確認します。
c892db9c|- **場所ごとに独立**:Kadavra と Lambda では各場所がそれぞれの時間で聞こえ、表示されます(1.5.1:M なし)。メーターは **メーター** にあります。
e9a1d0a5|- **プライバシー**:Kadavra はインターネットにアクセスせず、何も収集しません。プロジェクトと録音は端末に残ります。
0ae3a4da|## Mouton
c3184fc5|スペクトル・タイムストレッチ:Extreme(なめらかな雲、最大100倍)または Vocoder(アタック保持、フリーズ、スミア、ピッチ)。
3144e2be|### ストレッチ
15ff8b0d|モード、音をどれだけ長くするか、そして(Extreme)窓とシード、または(Vocoder)ピッチ。
8f4e9c9b|### ボコーダー
9bd4e913|ボコーダーの解析(FFT サイズ、オーバーラップ、窓)、スミア、スペクトルフリーズ。
b1c5c1c1|### スライス(詳細)
b604dee9|このモジュールで処理する前に、入力をスライスに切って並べ替えます(前段の処理)。
4b262dc1|### コントロール
fbe8b9fe|- **アタック**:Vocoder:ストレッチでにじませず、アタックをそのまま保ちます。
106a7694|- **係数**:処理前に入力をいくつのスライスに切るか(2〜512)。シードに基づいてランダムに並べ替えます。
47358db3|- **FFT**:Vocoder の解析サイズ。大きいほどピッチが細かく、パッドがなめらか。小さいほどタイミングが鋭くなります。Auto:レートに応じて自動。
00fe1d85|- **フリーズ**:Vocoder:フリーズ位置 で音をこの長さだけ保持します(0 = フリーズなし)。残りはストレッチされて再生されます。
d01c4911|- **フリーズ位置**:スペクトルフリーズで保持する場所:0 = 素材の先頭、1 = 末尾。
7dbf3732|- **モード**:Extreme:Paulstretch(なめらかな雲、どんな長さでも)。Vocoder:アタック保持、フリーズ、スミア、ピッチを備えたフェーズボコーダー。
06e708cd|- **オーバーラップ**:Vocoder のオーバーラップ:8× は長いストレッチでなめらか、4× は軽い。
9a6c82a8|- **ピッチ**:Vocoder:長さを保ったまま半音単位でピッチを変えます。
c44bf98c|- **シード**:乱数のシード。同じシードと設定なら常に同じ結果。変えると新しいバリエーションになります。
d45965fc|- **形状**:Vocoder の窓:Hann(初期値)または Blackman-Harris(近い倍音をきれいに分離)。
d80cecf0|- **スライス**:スライスの前段処理をオン/オフ。オフ:入力をそのまま処理します。
d118e6c9|- **スメア**:Vocoder:スペクトルを時間方向ににじませます。大きいほどぼやけて幽玄に。
f647d032|- **ストレッチ**:長さの倍率、1x〜100x。8x なら 10 秒が 80 秒に。ピッチは変わらず、アタックはテクスチャに溶けます。
9fcbded2|- **変化**:スライスの長さのばらつき:0 = 均等、1 = 最大 ±90% まで変化。
2d4867b0|- **ウィンドウ**:解析窓、0.05〜1 秒。短い窓はリズムを残すが粒っぽく、長い窓はなめらかでぼやけたドローンになります。
5dc71550|## Safo
e7c359db|高度なグラニュラー合成:トラックやマイクから読み取った何千もの小さな粒を、オフライン(処理)またはリアルタイム(ライブ)で。
efc2075b|### グラニュレーション
5d73b5f2|粒そのもの:大きさ、1秒あたりの数、時間・空間・ピッチ方向の散らばり。
9f9d6be7|### 波形
7ae1b479|ソースのどこから粒を読むか:ループ範囲、その再生速度、読み取りモード、出力の長さ。
c1f6a965|### エンベ(詳細)
4ac5e508|各粒のエンベロープの形:どうフェードイン・アウトするか。
72f37989|### FX(詳細)
e0d88d00|粒の後段のエフェクト:マジックエフェクト、リバーブ、フリーズ。
b43f6b5d|### 形状(詳細)
e035d2de|各粒:専用フィルター、ランダムなレベル、位置のスナップ、鳴る確率。
cf1a1db5|### モジュ(詳細)
5ad0ae27|全長にかかる LFO とエンベロープ。それぞれ位置、ピッチ、サイズ、密度、パン、フィルターを動かします。
06d8fdfd|### レイヤー
380aae55|混ぜる2つ目のソース(別トラック)と Safo のプリセット:選択、保存、削除。
e9531dfd|### 演奏
2767b25f|ライブ演奏用の大きなコントロール:パッド(横:読む位置、縦:ピッチ)とフリーズ。
f57ef487|### 入力(詳細)
919d3d86|マイクからのライブ:グラニュレートする窓の長さと、最新の音からどれだけ前で終わるか。
c94e34a8|- **量**:マジックエフェクトのかかり具合、0〜1。
6455612a|- **戻る**:マイク:窓が最新の音からどれだけ前で終わるか、0〜600 秒。1分より前は録音が必要です。
319d1913|- **確率**:各粒が鳴る確率。低いほどまばらで途切れたテクスチャに。
fa695b61|- **カット分散**:各粒のフィルター周波数を最大この オクターブ数だけランダムにずらします:きらめく多彩な雲に。
6598e4b5|- **カットオフ**:粒のフィルター周波数。
"""

    private const val MANUAL_JA_2 = """
cede8f83|- **ディケイ**:各粒にかかる指数フェード:0 = なし、1 = 強い(打楽器的な粒)。
b216b330|- **削除**:保存したプリセットを1つ削除します。
23f20213|- **密度**:1秒あたりに始まる粒の数、1〜500 Hz。低いと別々のクリックや音、高いと途切れない雲になります。
fbf12d48|- **偏差**:各粒の開始をランダムに遅らせる量(粒間隔の 0〜1):0 = 規則的なパルス、1 = ばらばら。
876e7dea|- **終了**:ソース内のループ範囲の終わり(時間)。
b70d2c3c|- **エンベ**:各粒の内部エンベロープ:Hann(なめらか)、三角、Gauss(やわらかく細い)、矩形(硬い縁、クリック)。
4c5c4f8c|- **エンベロープ周期**:1つの粒の中でエンベロープを繰り返す回数。多いほど粒の中にトレモロがかかります。
cd538a33|- **エンベロープデプス**:エンベロープが対象をどれだけ(どちら向きに)動かすか(0 = オフ)。
4e2025ce|- **エンベロープ位相**:粒のエンベロープが周期のどこから始まるか(0〜1)。
2577f02c|- **エンベロープ形状**:エンベロープの形:上昇、下降、または上昇してから下降。
2b438e17|- **エンベロープ送り先**:全長にかかるエンベロープが動かすもの(ライブでは繰り返し)。
67e0afe5|- **フィルター**:各粒に専用フィルター:ローパス(暗く)、ハイパス(細く)、バンドパス(音程のある帯域)。
0537e2c5|- **フォーカス**:PROB モード:粒が最も大きい部分にどれだけ集まるか(位置は レベル^(3 x フォーカス) に比例して選ばれます)。
1ba1a1fd|- **フリーズ**:ライブ:演奏中、現在のリバーブと素材を保持します。
7c676c70|- **フリーズ位置**:オフライン:結果のこの割合の位置でリバーブをフリーズし、その後鳴らし続けます('off' = しない)。
682ac787|- **グリッサンド**:各粒の中でのピッチの滑り、始めから終わりまでの半音数。
a74b94ad|- **グレイン**:リズムパターン:この数の粒を鳴らし、続く SILENCE 個の粒を飛ばします。
ecda96f5|- **グレインサイズ**:各粒の長さ、5 ms〜1 秒。短い粒はうなってピッチがぼやけ、長い粒は元の音がわかります。
07dd5742|- **ジッター**:粒ごとの速くランダムなピッチの揺れ、最大 ± この半音数。
4104916c|- **レイヤー**:処理/プレビュー用の2つ目のソース:オーディオのある別トラックを、レイヤーミックス で混ぜます。
a3e1e28a|- **レイヤーミックス**:混ぜる2つ目のソース(レイヤー:別トラック)。独自のシード付き(処理/プレビュー)。
4c79ae96|- **レイヤーピッチ**:2つ目のソースのピッチ。ピッチ に加算されます。
1a3ca691|- **長さ**:オフライン結果の長さ(秒)(処理とプレビュー)。
b31674d3|- **LFOデプス**:LFO が対象をどれだけ動かすか(0 = オフ)。各粒の開始時に適用されるので、クリックは出ません。
fedca71c|- **LFOレート**:LFO の速さ。
5293fc32|- **LFOの送り先**:LFO が動かすもの:読み取り位置、ピッチ、粒のサイズ、密度、パン、粒のフィルター。
ba839998|- **LFO波形**:LFO の波形:サイン、三角、または周期ごとのランダムなレベル。
94c10732|- **ループ**:クラウドモード:ループの端での動き:先頭へ戻る、往復、または戻りで粒を逆再生する往復。
d89d58d3|- **レベル分散**:各粒のレベルを最大この量だけランダムに下げます:ムラのある自然な雲に。
5fe545c3|- **マジック**:粒にかけるエフェクト:コーラス、トレモロ、ハース効果による広がり、位相ディレイ、ビブラート。
4833673b|- **パンニング**:粒ごとのランダムな左右位置:0 = 中央、1 = 全体に広がる。
e27805d5|- **ピッチ**:各粒をリサンプリングで半音単位に移調します。
83c8cd48|- **プリセット**:出発点(雲、きらめき、雨、スタッター、凍ったパッド…)と保存したプリセット。ループと長さはそのまま。
5b1573a2|- **クオンタイズ**:読み取り位置をループのこの数の地点にスナップ(0 = どこでも):リズミカルに繰り返す粒に。
ffda2483|- **ランプ**:粒のエンベロープを傾けます:マイナス = 速いアタックと長いフェード、プラス = ゆっくりふくらんで素早く終わる。
931428d8|- **レゾ**:粒のフィルターのレゾナンス。
11974120|- **リバーブ**:粒の雲にかけるリバーブ量、0〜1。
9082b556|- **リバース**:粒が逆に読まれる確率、0〜1。
10124af1|- **ランダム読み**:各粒の読み取り位置のランダムなずれ(ループに対する割合):0 = 再生位置に追従、1 = ループ内のどこでも。
e5cf9821|- **S&H**:サンプル&ホールド:ランダム値(読み取りのずれ、パン、ピッチ)を N 粒ごとにだけ引き直します(1 = 毎粒)。
1c11b00f|- **保存**:Safo の設定をこのセッションのプリセットとして保存(新規、または自分のプリセットを置き換え)。
a5035023|- **無音**:リズムパターン:グレイン 個の粒の後に飛ばす粒の数。0 = すき間なし。
5b303b91|- **スムーズ**:出力のローパスフィルター(Hz)。20 kHz で 'off'。耳障りな粒やクリックの多い雲をやわらげます。
c03556e8|- **ソース**:粒の読み取り方:CLOUD は 速度 でループを進む。PROB は大きい部分を優先(フォーカス)。FIELD は漂いながら読み取りとピッチを動かす(TURB)。
eb87938f|- **速度**:クラウドモード:読み取り位置がループを進む速さ(1 = 元の速さ、0 = 静止、マイナス = 逆方向)。
b7affdb3|- **スプレッド**:粒ごとの固定のランダムなピッチずれ、最大 ± この半音数(和音のような雲)。
7be466e0|- **開始**:ソース内のループ範囲の始まり(時間)。
a376673f|- **TURB**:FIELD モード:読み取り位置とピッチを動かす点の速さと乱れ。
4a33a9af|- **ウィンドウ**:マイク:粒が読むオーディオの長さ、2〜120 秒。1分を超えると録音中である必要があります。
593fa5c0|## Charon
ea638533|パラメトリック EQ:8バンド(ベル、シェルフ、パスフィルター、ノッチ、チルト)をカーブで表示。アナライザー、M/S、L/R 付き。
f3795102|### バンド
080b6e97|開いているバンド:オン、種類、周波数、ゲイン、Q、スロープ、サイド、ソロ。カーブ上の点をドラッグします。
ad331ffd|### EQ
bb22e283|EQ 全体:ステレオモード、出力、A/B 比較、プリセット、アナライザー、リセット。
3ea65873|- **A/B**:2つの設定 A と B を切り替えて比べます。聞いていない方は保持されます。
d08e5e36|- **アナライザー**:カーブの背後のスペクトル:再生位置のトラックを Charon の前、後、両方、またはオフ。
7ea7f920|- **ベル**:ベル(ピーク):周波数のまわりの帯域を持ち上げる/下げる。
b888567c|- **ブースト**:バンド1のブースト(+)またはカット(−)、±24 dB:ベル、シェルフ、チルト。パスフィルターとノッチにはありません。
130ed3fc|- **BP**:バンドパス:周波数のまわりの帯域だけを残します。
58b4c046|- **コピー**:聞いている設定をもう一方にコピー(A から B、または B から A)。
c1ce2ef9|- **周波数**:バンド1の周波数、20 Hz〜20 kHz:ベル、ノッチ、バンドパスの中心。シェルフやパスフィルターの折れ点。
eb6e7153|- **HI**:ハイシェルフ:周波数より上をすべて持ち上げる/下げる。
ac8019b3|- **HP**:ハイパス:周波数より下を取り除きます(オクターブあたり 12〜48 dB)。
0024387f|- **LO**:ローシェルフ:周波数より下をすべて持ち上げる/下げる。
fcb3ef9b|- **LP**:ローパス:周波数より上を取り除きます(オクターブあたり 12〜48 dB)。
1b200a7a|- **モード**:ステレオ:全バンドを両チャンネルに。左/右:チャンネルごとのバンド。Mid/Side:中央(L+R)またはサイド(L−R)にかけるバンド。
06c0cb80|- **ノッチ**:ノッチ:狭い帯域を取り除きます(ハム、ピー音、共鳴)。
fda7999e|- **オン**:バンド1のオン/オフ。オフでは何もしません(設定は保持)。
3b674b71|- **出力**:バンド後のレベル、±24 dB:前後の音量をそろえるために(A/B は音量ではなく耳で)。
6ac9b22a|- **PK**:ベル(ピーク):周波数のまわりの帯域を持ち上げる/下げる。
54889451|- **プリセット**:出発点(ボーカル、ローカット、空気感、ハム用ノッチ、M/S…)と保存したプリセット。
4324a72f|- **Q**:バンド1の幅、0.1〜18:低いと広くなだらか、高いと狭い(ベル、ノッチ)。パスフィルターでは 0.71 を超えると共振ピークになります。
1270783e|- **リセット**:全バンドを初期値(フラット)、ステレオモード、出力 0 dB に戻します。
e55dc738|- **保存**:聞いている設定をこのセッションのプリセットとして保存(新規、または自分のプリセットを置き換え)。
d543855b|- **サイド**:左/右 または Mid/Side モードで:バンド1を両側、左(または Mid)だけ、右(または Side)だけにかけます。
9b0e5165|- **スロープ**:ハイパス/ローパスとしてのバンド1の傾き:オクターブあたり 12、24、36、48 dB。
db0d9234|- **ソロ**:1つのバンドだけを聞きます(その帯域をバンドパスで、またはパスフィルターそのもの)。削るべき所を探すために。処理 では無視されます。
e73de0f2|- **チルト**:チルト:周波数を軸にスペクトル全体を傾け、明るく、または暗くします。
88310cc6|- **種類**:バンド1の形:ベル、ロー/ハイシェルフ、ハイパス/ローパス、バンドパス、ノッチ、チルト(周波数を軸にスペクトル全体を傾ける)。
12d13631|## Wagner
7d7953cc|リバーブ:ルーム(ルーム、ホール、プレート、チャンバー、大聖堂、アンビエンス)またはインパルス応答 WAV による畳み込み。
cb711ddd|### 空間
f1048ced|モード、ルーム、そのディケイ、サイズ、プリディレイ、拡散、モジュレーション、幅、ミックス。
ff1a3101|### カラー
eb8d9db3|初期反射、低域と高域のディケイ、ダンプ、ダッキング、フリーズ、リバース。
988f014b|### IR
96a7827a|畳み込み:インパルス応答の WAV を読み込み、トリム、ノーマライズ、反転します。
d43aa4c2|- **ダンプ**:高域の吸収、0〜0.95:高いほど暗く、やわらかい壁に。
297cc61b|- **拡散**:初期音の拡散、0〜1:低いとはっきりしたエコー、高いとなめらかな響き。
b98bba25|- **ダック**:原音が大きい間はリバーブを下げ、すき間で広がらせます:言葉やアタックがはっきりします。
b374f9ff|- **初期反射**:初期反射と後期残響のバランス:0 = 残響の尾だけ、1 = 最初の反射だけ(近さ、部屋の壁)。
d71ea7fd|- **フリーズ**:リバーブを今のまま終わりなく保持します。新しく入る音は入りません。どの瞬間からでもパッドに。
28afa8a6|- **高域ディケイ**:ディケイ時間に対する高域の響きの長さ:×1 未満では消えていくにつれ尾が暗くなります(3 kHz 以上)。本物の部屋のように。
a29d4aa0|- **読み込み**:インパルス応答にする WAV を選びます(プロジェクトにコピー)。モードは畳み込みに変わります。
d8a1bc3c|- **IRの長さ**:インパルス応答のこの長さだけを使います(off = 全部、最大 20 秒):尾が短くなります。
16321f9f|- **IRリバース**:インパルス応答を逆再生:空間が消えていく代わりにふくらんでいきます。
ce385702|- **IRの開始**:インパルス応答の先頭(前の無音、または直接音)を飛ばします。
876cbbac|- **低域ディケイ**:ディケイ時間に対する低域の響きの長さ:×2 = 200 Hz 以下で2倍(温かい)、×0.5 = 半分(締まる)。
4477999c|- **ミックス**:原音と処理音のバランス、0〜1。
d722ada8|- **モジュ**:ディレイラインのゆっくりした変調、0〜1:金属的な響きを消し、コーラスのようなきらめきを加えます。
bc8b994d|- **モード**:アルゴリズム(ルーム)または畳み込み:インパルス応答 WAV から、実在の空間や機材の響きを再現します。
2a40904c|- **ノーマライズ**:インパルス応答を標準のエネルギーにそろえ、録り方によって音量が変わらないようにします。
bc43655e|- **プリディレイ**:リバーブが始まるまでの間、0〜250 ms(原音と部屋の響きを分けます)。
d344e049|- **リバース**:リバースリバーブ(処理 のみ):残響が音の後に続くのではなく、各音に向かってふくらみます。
c06ba83c|- **ルーム**:部屋:その遅延と初期反射。選ぶと、ディケイ、サイズ、プリディレイなど推奨値も設定されます。
b28737a7|- **RT60**:ディケイ時間:リバーブが 60 dB 下がるまでの秒数、0.1〜30 秒。
2ad85713|- **サイズ**:部屋の大きさ、0.3〜3:遅延の長さを伸縮します(大きいほど広々として、エコー密度がゆっくりに)。
a1f2aac5|- **テール**:入力の後に足す時間。リバーブが鳴り終わるまで、0〜30 秒。
2c530e2a|- **幅**:リバーブのステレオ幅、0(モノ)〜1。
0e999bf6|## Heisenberg
c8b50b95|ディレイとディストーションをひとつに:繰り返すたびにフィルターやピッチシフトをかけられるエコーに、サチュレーション、ウェーブフォールド、ビットクラッシュ。
50995c7c|### ディレイ
9fe26897|エコー:タイム(フリーまたはテンポ同期)、左右ごとのフィードバック、ミックス、ピンポン、タップ。
1af9ee07|### ループ
bbe30979|繰り返しごとに起きること:フィルター、ピッチ、サチュレーション、揺れ。フリーズ。テール。
3ada231e|### ディストーション
c81e36fa|ディストーション:形状、ドライブ、ミックス、レベル、ビットクラッシャー、2x/4x オーバーサンプリング。
bd2639d6|- **ビット**:ビットクラッシャーの分解能、1〜16 ビット(少ないほど荒く)。
9af4f2f3|- **BPM**:同期ディレイが従うテンポ(セッションのテンポ。実行時に設定)。
ef742271|- **ドライブ**:信号をカーブにどれだけ強く押し込むか、0〜1。
94d434b2|- **FBドライブ**:ループ内のサチュレーション:繰り返すたびに少しずつ汚れて丸くなります。
ede45d0a|- **FB高域**:エコーループ内のハイパスフィルター(20 Hz〜2 kHz、20 Hz で 'off'):繰り返すたびに細くなります。
ce26c5f2|- **FB低域**:エコーループ内のローパスフィルター(200 Hz〜20 kHz、20 kHz で 'off'):繰り返すたびに暗くなります。
90c60836|- **フィードバック**:各エコーがどれだけ戻るか:0 = エコー1回、0.95 = とても長い余韻。
09fad644|- **フィードバックR**:リンク がオフのときの右側のフィードバック:片側だけ長く続く繰り返し。
a6b738fc|- **フィール**:同期 時:イーブン、付点(×1.5)、3連符(×2/3)。
16ef66a7|- **フリーズ**:ディレイ内の音を保持して終わりなく繰り返します。入力はもう入りません。
4f9110bc|- **レベル**:ディストーション後の出力レベル、-24〜+12 dB。
e22c0879|- **リンク**:オン:両側とも フィードバック で繰り返す。オフ:右側は独自の量(フィードバックR)。
4d61c835|- **ミックス**:原音とエコーのバランス、0〜1。
cfb0abd0|- **モジュレーションデプス**:ディレイタイムを最大この量だけ揺らします:コーラスやテープのような繰り返しに。
f71ba03c|- **モジュレーションレート**:モジュレーションデプス がタイムを揺らす速さ。
cbd78e06|- **順序**:ディストーションをディレイの前(pre)にするか後(post)にするか。
5574ee19|- **ピン**:ピンポン:エコーが左右交互に鳴ります。
91e583fd|- **品質**:ディストーションを 2 倍または 4 倍のレートで処理:HARD と FOLD の耳障りなエイリアシングがなくなります。CPU 負荷は少し増えます。
c5ee89b6|- **レート**:ビットクラッシャーのサンプルホールド、1〜64(大きいほど実効サンプルレートが下がる)。
346c8aa1|- **形状**:ディストーションのカーブ:ソフトクリップ、ハードクリップ、非対称、ウェーブフォールド、ビットクラッシュ。まだオーバーサンプリングなし:ハード、フォールド、クラッシュはエイリアシングが出ます。
2d4f039f|- **シフト**:繰り返しごとに重ねてかかるピッチシフト、-12〜+12 半音(上昇・下降するスパイラル)。
b6a31242|- **同期**:ディレイをセッションのテンポの音価で(1/4 = 1拍)。フリー:タイム を ms で。
e2e63e62|- **テール**:入力の後に足す時間。エコーが鳴り終わるまで、0〜10 秒。
36ccd732|- **タップ**:1〜4 個のエコーを時間内に均等に配置し、左右交互、後のものほど大きく:リズムパターンに。
d344d8cb|- **タイム**:エコーの間隔、1〜2000 ms。
ff74207b|## Guglielmo
acc79453|ノイズとドローンのジェネレーター(オーディオ不要):共鳴フィルターバンク、マイクロオシレーターの壁、カオスとフィードバック。
63c64c93|### バンク
1133c353|共鳴バンク:ノイズがルート音の倍音で鳴り響きます。
a8531c1f|### ウォール
b25014da|倍音のまわりにわずかにデチューンしたオシレーターの壁。
224a6e30|### カオス(詳細)
40d5637c|ピッチのカオス的な動き(Lorenz、Rössler、Hénon、ロジスティック)、ランダムウォーク、フィードバックループ。
0825730f|### ストライク
007cc859|ドローンの上で打つ弦、ベル、金属バー:何で打つか、どれくらいの頻度か、どれくらい響くか。
145e870c|### 出力
384b4e44|結果の長さ、ステレオ幅、レベル、フェード、シード。
e329438f|- **ブライト**:明るく:高い倍音ほど長く大きく響きます。
16dfc229|- **カオス**:ローレンツアトラクターがピッチをどれだけ曲げるか、0〜1(最大約 ±3 半音)。
273f7de3|- **カラー**:ノイズの色、0 = ホワイト(明るい)〜1 = ブラウン(暗い)。
e4950aa4|- **カラー**:ノイズの色:ホワイト(フラット)、ピンク(−3 dB/oct)、ブラウン(−6)、ブルー(+3)、バイオレット(+6)。Blend = 以前どおり カラー の混ぜ具合。
ae795fb4|- **数**:壁のマイクロオシレーターの数、0〜128。
1a1e99f4|- **エキサイター**:何で打つか:はじき(鋭い)、ノイズのバースト(息っぽい)、マレット(やわらかい)。
fd798f77|- **フェード**:フェードイン・アウト、秒単位。
1cb5fbe4|- **フィードバック**:飽和するクロスフィードバックループ、0〜1:うなりとざらつきを加えます。
c4778422|- **ヒット**:1秒あたりのおおよその打数(間隔はランダム)。
6fb09a89|- **長さ**:結果の長さ(秒)。
3d8b4138|- **レベル**:マイクロオシレーターの壁のレベル、0〜1。
98af5eb2|- **モード**:ルート音の倍音をいくつ鳴らすか、1〜16。
b0afe9de|- **ノイズ**:バンクを励起するノイズのレベル、0〜1。
30c4eda2|- **Q**:バンクの共鳴、5〜1000:高いほど澄んだ、口笛のような音に。
cf43b9fa|- **レート**:カオス的な動きの速さ、0.01〜10(1 = 自然な速さ)。
4fd8da1b|- **生ノイズ**:色付きノイズを(共鳴バンクを通すだけでなく)直接出力へ。
3ba53cab|- **響き**:各打撃が響く長さ、秒単位(−60 dB まで)。
6c764736|- **ルート**:ドローンの基音、20〜2000 Hz。
bbc4c41d|- **スプレッド**:壁のオシレーターのデチューン、最大このセント数(うなり、厚み)。
61a0c4b5|- **ストレッチ**:非整数倍音性、0〜1:0 = 純粋な倍音、高いほどベルのように引き伸ばされた倍音。
e5f6edb1|- **ストライク**:ドローンの上で打つ共鳴体:撥弦、ベル、金属バーを ルート とその倍音で。
a9464042|- **ストライクレベル**:打撃のレベル。
6765b6fa|- **システム**:バンクを曲げるカオス系:Lorenz、Rössler(ゆっくりした渦)、Hénon、ロジスティック写像(より跳ねる動き)。
8a8fa2e8|- **ウォーク**:各倍音がゆっくりしたランダムウォーク(ブラウン運動)で最大 ±2 半音漂います:生きた、不安定なドローンに。
837c4aa7|- **幅**:ステレオ幅、0〜1。
c825dbc0|## Velazquez
7b9b29e1|画像を音に変えます(オーディオ不要)。4つのモードで、光・色・コントラストをピッチ、音量、リズム、空間として読み取ります。
273ed8b8|### 画像
5fec040f|画像の読み方:モード、方向、長さ、明るさの反応カーブ、シード。
3ae2c786|### マップ(詳細)
05f777d3|画像のどの特徴が音量、パン、イベント、色の重みを決めるか。どれだけ細かく読むか。
9925d516|### グレイン
dac6fa5b|GRAIN モード:画像で形づくられる粒の雲。
f81f0dd5|### ステップ
cbc9f841|STEP モード:画像をステップシーケンサーとして。
0d5f8363|### ハーモニー
9d7fd12a|HARMONY モード:画像上を移動する窓の色を和音として。
517f9dbc|### ピッチ(詳細)
10fe3723|ピッチ軸:最低・最高周波数、行数、軸の種類、ルート、オクターブ。
85643135|### サウンド(詳細)
3b1c84f0|ステレオ幅、倍音、レベル、フェード。
58ad589c|- **軸**:LOG:行の間が音楽的に等間隔。LIN:Hz で等間隔。
77536ced|- **BPM**:ステップのテンポ。
1db4b36d|- **カラーの元**:GRAIN の粒の長さ、STEP の音の長さ、HARMONY の重みを決めるもの:以前どおり彩度。
30cb2d6c|- **密度**:明るい列での1秒あたりの粒の量。
c9a388c2|- **デチューン**:各音の2つのオシレーター間のデチューン、セント単位(コーラス)。
f77690be|- **エッジ**:局所的なコントラスト(輪郭、質感)がどれだけ粒を増やすか、0〜4。
25c64807|- **イベントの元**:GRAIN:レベル以外に粒を増やすもの:以前どおりエッジ、またはほかの特徴。
92244f64|- **ガンマ**:明るさの反応、0.25〜4:1 より上では最も明るい部分だけが鳴り、1 より下では中間調も出てきます。
ced0809a|- **ゲート**:セルが音を鳴らすのに必要な明るさ、0〜1。
ac288222|- **グライド**:和音がどれだけなめらかに変わるか、秒単位。
ebcc451c|- **グレイン**:粒の基本の長さ(ms)。鮮やかな色ほど粒は短く、灰色ほど長くなります。
76351688|- **高域**:最高音(一番上の行)、Hz。
50e8ba1f|- **ヒューマン**:各音のタイミングのランダムなずれ、最大 10 ms。
21a22ba8|- **反転**:暗い部分が大きく鳴り、明るい部分が無音になります。
c9a8204b|- **ジッター**:各粒のランダムなデチューン、セント単位。
c740048f|- **長さ**:結果の長さ、1〜300 秒。画像はこの長さに引き伸ばされます(STEP はパターンを繰り返します)。
82cb99da|- **レベル**:出力レベル(dB)。
5ba71719|- **レベルの元**:画像のどの特徴が音量(と STEP の音)になるか:以前どおり明るさ、または色、エッジ…
ddb566b8|- **低域**:最低音(一番下の行)、Hz。
e50d1635|- **モード**:SPECTRAL:画像をスペクトログラムとして。GRAIN:粒の雲。STEP:ステップシーケンサー。HARMONY:色を和音として。
11f7e904|- **オクターブ**:STEP と HARMONY の音域(オクターブ)、1〜6。
5661605d|- **パンの元**:各音の左右の位置を決めるもの:モードの既定(色。STEP はピッチ)、明るさ、暖かさ(赤−青)…
231245be|- **1拍あたり**:1拍あたりのステップ数:4 = 16分音符。
fae1557a|- **解像度**:画像から読む時間方向の列数:少ないほどなめらかで粗く。auto = モードに応じて。
8dfeb6d0|- **ルート**:STEP と HARMONY のルート音、Hz。
34108387|- **行**:画像をいくつのピッチ行に分けるか、4〜128。
ced7315e|- **スケール**:行に割り当てる音:クロマチック、メジャー、マイナー、ペンタトニック、全音音階。
20cb490b|- **スキャン**:時間の読み取り方向:左から右、右から左、上から下、下から上。
890476f9|- **ステップ**:画像をいくつの列(ステップ)に切るか、2〜64。
b605578c|- **スイング**:2つ目ごとのステップを、ステップのこの割合だけ遅らせます。
fcef6e66|- **音色**:純粋なサイン波に第2・第3倍音を加えます、0〜1。
a2553d94|- **ボイス**:和音の何音を同時に鳴らすか、1〜12。
bfc3ecfe|- **幅**:色がステレオでどれだけ音を広げるか、0(モノ)〜1。
2110a1d9|- **ウィンドウ**:画像上を移動する窓の幅(画像の幅に対する割合)。
b73401aa|## Field
f97e7480|シードから生まれる数学的な場を、聞いて見る(オーディオ不要):自由に滑るか、テンポに合わせてグリッド上で。
b9f699bf|### FIELD
2d48039d|シード、場の種類、それを読む声、レベル。
d4326bac|### タイム
e8e12993|フリー(秒単位の長さ)またはテンポに合わせて:小節、ステップ、テンポ、拍子。
0c6cb846|- **小節**:テンポ時:何小節続くか、1〜256。
13efc23f|- **拍**:テンポ時:1小節あたりの拍数、1〜32。0 = プロジェクトの拍子。
0f0185ba|- **BPM**:テンポ時:1分あたりの拍数、20〜400。project = プロジェクトのテンポ。
6706bb02|- **ファミリー**:場の種類:シード固有、またはフラクタル、スパイラル、グリッド、干渉、カオス、ハイブリッド。
ee3c57d4|- **長さ**:フリー時:長さ、1〜600 秒。seed's = シード固有の長さ(30〜180 秒)。
d32dcd46|- **レベル**:結果の出力レベル、dB。
c8439ccd|- **ステップ**:テンポ時:なめらかに、または4分、8分、8分3連、16分ごとに読んで打ちます。
62460b60|- **タイム**:フリー:長さ の間、滑らかに続きます。テンポ:テンポで 小節 の間続き、グリッドに乗ります。
785e948d|- **ボイス**:ハーモニック:1つの声とその倍音。アンサンブル:基音、倍音、サブ、粒状ノイズ。またはシード固有の声。
d3f92695|## Biology
452f97eb|選択中のトラックの上に音の生命体を育てます:トラックを聞いて反応する粒、共鳴する生き物、エコーの雲。
1802b539|### 成長
f2c53956|生命体の量、その下に残す原音の量、シード。
137c3b76|### 推移
abe9d7ee|オーディオの最初と最後での強さと、その間のカーブ。
ce7e9b78|- **終端**:オーディオの最後での強さ、0〜1。
37284a0c|- **先頭**:オーディオの最初での生命体の強さ、0〜1。
fda72352|- **カーブ**:一方の強さからもう一方へどう移るか:1 未満で早め、1 より上で遅め。
07e576ee|- **密度**:生命体がどれだけ育つか:粒、生き物、エコー、0〜1。
8af6f116|- **オリジナル**:生命体の下に原音をどれだけ残すか、0〜1。
99d754f6|## Slicer
012c1571|選択中のトラックをスライス(均等、アタック、無音、テンポグリッド、手動)に切り、編集して並べ替えます。トラック自体は変わりません。
1d447e68|### 切り取り
fb60add2|切れ目の位置、分割、スライスの並べ替えと反転。
dfada442|### スライス
0be41e4c|スライスを1つずつ(波形上でタップ):レベル、ミュート、反転、削除、リピート。全スライスをファイルに書き出し。
e1923543|### 結合
5b68f7a0|スライスのつなぎ方:クロスフェードとそのカーブ、マイクロフェード、すき間、無音のスライスを残すかどうか。
3619f281|### 空間(詳細)
331ef3a3|スライス間のランダムな無音と、次のスライスに重なって一緒に鳴るスライス。
b1dcea1d|### 変化(詳細)
75a64999|一部のスライスにランダムなピッチ(半音単位、長さは保持)と速度(ピッチは保持)。
cfda0965|- **クリア**:スライスごとの編集(レベル、ミュート、反転、削除、リピート)をすべて消します。
b8145ccc|- **カットをクリア**:手で入れたカットをすべて消します(MANUAL ではトラック全体が1スライスになります)。
a3d44b61|- **削除**:このスライスを結果と書き出しから外します。
dd12c599|- **分割**:各スライスをさらにこの数の均等な部分に切ります(1 = そのまま):打撃からロールやスタッターを作ります。
56afec1e|- **書き出し**:各スライスを、選んだフォルダーに個別の WAV として順番に、レベルと反転込みで保存します。手を加えていないスライスは元のままです。
338ee30c|- **反転**:このスライスは常に逆再生されます(リバース の抽選に関係なく)。
942679ca|- **ギャップ**:スライス間に入れる無音、0〜2000 ms(ギャップがあるとクロスフェードはフェードイン/アウトになります)。
2aee53ed|- **グリッド**:GRID:オーディオの先頭から、セッションのテンポでステップごとに1スライス(小節または拍の分割)。
c59e93fc|- **レベル**:このスライスのレベル、−48〜+12 dB。
bc5de88a|- **マイクロフェード**:各スライスの端にかける短いフェード(書き出したスライスにも):硬いカットでもクリックしません(0 = サンプルそのまま)。
948ed872|- **最小無音**:SILENCE:2つの音を分ける最短の静かな区間。それより短い間はスライスの中に残ります。
e44e62de|- **モード**:カットの位置:均等、アタック、無音の前後、テンポグリッド、手動(波形を長押し)。
bf1ed057|- **ミュート**:このスライスは位置を保ったまま無音になります。
48f4a0f8|- **順序**:ORIG は順序を保持、SHUFFLE は(シードに基づいて)混ぜ、BACKWARD は最後のスライスから最初へ再生します。
345cbeef|- **オーバーラップ**:スライスが次と重なる確率:次のスライスがこのスライスの終わる前に始まり、両方が一緒に鳴ります。
c6297f46|- **重なりの長さ**:2つのスライスが一緒に鳴る長さ、1〜4000 ms。
2ce30cf1|- **重なりの上限**:重なりが短い方のスライスを覆える最大割合、5%〜100%。短いスライスが飲み込まれないように。
7d66492c|- **ピッチ**:スライスが移調される確率(長さは保持)。
3fdfa7be|- **ピッチ上限**:最大の移調量、半音単位(-24〜+24)。選ばれたスライスには下限と上限の間の整数半音が割り当てられます。
1c6a124c|- **ピッチ下限**:最小の移調量、半音単位(-24〜+24)。
f271adf9|- **リピート**:このスライスをこの回数だけ続けて追加で鳴らします(並べ替えの前に)。
ab4f60c7|- **リバース**:各スライスが逆再生される確率。
ea02fffc|- **感度**:ONSETS:どれだけ小さなアタックでもカットするか。低い = 強い打撃だけ、高い = 小さな変化すべて。
7f24648d|- **形状**:クロスフェードのカーブ:等パワー(初期値)、リニア、S カーブ(どちらも続く素材のレベルを保ちます)。
61bdcf53|- **無音の長さ**:その無音の長さ、1〜4000 ms。
292c0c1a|- **無音の変化**:各無音をランダムにどれだけ短くするか:0% = 常に 無音の長さ、100% = 0 からその長さまでのどこか。
0729dd2b|- **無音**:各スライスの後に無音が入る確率(ギャップ に加えて)。
3a3a8396|- **無音**:KEEP は全スライスを残し、DROP は スレッショルド より小さいスライスを外します。
da251869|- **サイズの変化**:スライスの長さのばらつき:0% = 均等、100% = 最大 ±90%。
40506122|- **スライス**:編集中のスライス(カット内の番号で。波形上でタップしても選べます)。
346c0243|- **スライス**:トラックをいくつのスライスに切るか、2〜512。
c46dfd58|- **速度**:スライスが速くまたは遅く再生される確率(ピッチは保持)。
d98957f3|- **速度量**:速度の変化幅:50% = 0.5x〜2x、100% = 0.25x〜4x。
a35dff0f|- **テンポ**:グリッド が従うセッションのテンポと拍子(プロジェクト設定で変更)。
990271e7|- **スレッショルド**:スライスを無音とみなすレベル、dB RMS。
8065aec6|- **クロスフェード**:各つなぎ目の等パワークロスフェード、0〜200 ms(0 = 硬いカット)。
07a8d3ab|## Merge
8014c9b7|最大7トラックをスライス単位で新しい音にまとめます:A は選択中のトラック、B〜G はここで選びます。カットの連続であって、足し合わせではありません。
e2ed784f|### ソース
09be1dec|A と B、B の割合、それぞれを切るスライス数、ピース数。追加 でトラックを増やします。
f81b4214|### ミックス
c617530f|ソースを1つずつ(SRC):レベル、位置、鳴る確率。C〜G ではトラック、重み、スライスも。
172a4f7f|### 順序
cfdc2070|ソースの交互の仕方、シャッフル、反転。
9f28b782|### トランジション
0a415931|クロスフェードとそのカーブ、ギャップ、各ピースのエンベロープ、結果の長さ。
f48940b1|- **A**:ソース A:選択中のトラック(変えるには別のトラックを選択)。
86cded13|- **追加**:オーディオのある別トラックをソースとして追加し(C、D…合計7つまで)、ミックス に表示します。
5d01f746|- **B**:ソース B:タップでオーディオのある他のトラックを順に切り替えます。
c137a9ca|- **Bの割合**:B から取るピースの割合:0% = A だけ、100% = B だけ。
395466f5|- **確率**:このソースの各ピースが鳴る確率。鳴らないピースは位置を保ったまま無音になります。
58107a2e|- **確率A**:A の各ピースが鳴る確率。鳴らないピースは位置を保ったまま無音に(シードに基づく):途切れたまばらなパターンに。
4007c862|- **確率B**:B の各ピースが鳴る確率。鳴らないピースは位置を保ったまま無音に(シードに基づく)。
376138bd|- **エンベロープデプス**:エンベロープ の落ち込みの深さ:100% は無音から、50% は半分まで。
93d5a5f8|- **エンベロープ**:各ピースの長さにわたるレベル:フラット、ふくらむ、減衰、アーチ。すべてのトランジションを形づくります。
a9a3d8d1|- **ギャップ**:ピース間の無音、0〜2000 ms。
1a30f469|- **レベル**:結果の中でのこのソースのレベル。
9b1e7eb2|- **レベルA**:結果の中での A のレベル(A のピースだけ)。
18aee86e|- **レベルB**:結果の中での B のレベル(B のピースだけ)。
fca61a14|- **パン**:このソースのピースの左右の位置(ステレオの結果)。
f58f2f06|- **パンA**:A のピースの左右の位置(ステレオの結果)。
5c2af51f|- **パンB**:B のピースの左右の位置(ステレオの結果)。
c734c87c|- **パターン**:ALT は A と B を均等に交互、RANDOM はランダム、A>B は A を先に、B>A は B を先に。
9505ce63|- **ピース**:結果のスライス数、2〜1024(必要ならソースを繰り返します)。
df5e9029|- **削除**:このソースを結合から外します(トラックはそのまま)。
cc227749|- **リバース**:各ピースが逆再生される確率。
0bac5bc9|- **形状**:ピース間のクロスフェードのカーブ:等パワー(初期値)、リニア、S カーブ。
b439c87b|- **シャッフル**:NONE は各ソースの順序を保持、EACH は各ソースを個別にシャッフル、ALL は全ピースをまとめてシャッフル。
aef422da|- **サイズの変化**:各ソース内でのスライスの長さのばらつき。
a9ec92d7|- **スライス**:このソースをいくつのスライスに切るか。
5161ebeb|- **スライスA**:A をいくつのスライスに切るか、2〜256。
36b43c56|- **スライスB**:B をいくつのスライスに切るか、2〜256。
b3bb8332|- **ソース**:ミックス に表示するソース:タップで A、B、C…と切り替え。
36523a24|- **同期**:FREE:ピース の数だけ。A、LONGEST、SHORTEST:そのソースと同じ長さ。届くまでピースを追加します。
f1e38932|- **トラック**:このソースが読むトラック:タップでオーディオのある次の空きトラックへ。
088f559b|- **重み**:このソースを使う頻度。A(1 − Bの割合)と B(Bの割合)の尺度で。
fb1ad0dd|- **クロスフェード**:各つなぎ目の等パワークロスフェード、0〜200 ms。
280284ab|## Twilight
81976f84|選択中のトラックの精密な編集と修復。タイムライン上で選択し(長押ししてドラッグ)、処理 で選んだ操作を適用します。
3a932df3|### 編集
1e5d292a|選択、クリップボード、配置、貼り付け。すべてリージョン上で:サンプル単位で正確、すぐに取り消せます。
78e910f4|### レベル
f64eaf25|ゲイン、ノーマライズ、フェードイン・アウト(長さとカーブ)、エンベロープ、DC、ソフトクリップ、測定。
59c74c70|### ダイナミクス
c185f361|選択範囲にかけるゲート、エキスパンダー、コンプレッサー、トゥルーピークリミッター。
766351cd|ピッチを保ったままテンポ変更、長さを保ったままピッチ変更、テープ速度、指定の長さに合わせる、BPM から BPM へ。
b7673242|### 修復
051f73e4|ノイズ除去、ハム除去、クリック除去、ポップ除去、クリップ修復、ランブル、声のクリーンアップ、無音処理。
8ebd98d4|### 解析
c4542c26|タイムラインでのトラックの表示(波形、スペクトログラム、スペクトル)、測定、ビフォー/アフターマップ。
d3a2f91f|### チャンネル(詳細)
08260f36|左右入れ替え、モノ、片側のみ、極性、バランス、トラックへの分割、モノ/ステレオファイル。
aed0fcd5|### マーク(詳細)
186fdd67|マーカー:追加、移動、削除。オーディオから見つけたアタックと拍。
"""

    private const val MANUAL_JA_3 = """
46a941d1|### 履歴(詳細)
324c99dd|取り消せるすべてのステップ(新しい順):どこへでも戻れます。
9ef08406|- **+ マーカー**:再生位置にマーカー。
cb2489db|- **すべて**:トラック全体を選択。
47192ed9|- **解析**:選択範囲の平均スペクトルと最も強い周波数(スペクトル表示に表示)。
0b76c88d|- **アタック**:選択範囲(またはトラック)で見つかったアタックごとにマーカー。
76e7057a|- **B/Aマップ**:タイムライン右下の小さなビフォー/アフターマップを表示/非表示。
c7e0871d|- **戻る**:このステップの前に戻ります(このステップとそれ以降はすべて取り消し)。
2a8cf5ab|- **拍**:オーディオのテンポを測り、拍にマークを付け、BPM → BPM の FROM にテンポを入れます。
9c6f705d|- **チャンネル**:レンダリング操作と極性を適用するチャンネル:両方、左のみ、右のみ。
1957a6c0|- **クリア**:選択を解除します。
be000995|- **エンベロープをクリア**:選択範囲に触れるリージョンの音量エンベロープを消します。
af93c694|- **マークをクリア**:マーカーをすべて消します。
de1666da|- **コピー**:選択範囲をクリップボードに保持(オーディオはコピーされず、リージョンは同じファイルを参照)。
1983cd56|- **クロップ**:トラック全体のうち選択範囲だけを残します。
922b0430|- **切り取り**:選択範囲を取り除いてクリップボードに保持します。
9acd70b5|- **マーク削除**:再生位置に最も近いマーカーを削除。
08f78cfe|- **削除**:選択範囲を取り除きます。リップルがオンなら後ろが詰まります。
64ec1be3|- **複製**:選択範囲のコピーをすぐ後ろに置きます。
a77fa3dc|- **エッジ入力**:再生位置に最も近いリージョンの始まりを再生位置へ。
b87265d6|- **エッジ出力**:再生位置に最も近いリージョンの終わりを再生位置へ。
4b21179f|- **終了**:選択範囲の終わり(秒):入力するか、10 ms ずつ動かします。
b1817674|- **忘れる**:プロファイルを消去。ノイズ除去は最も静かな部分から推定するようになります。
58d190ed|- **挿入**:選択範囲の先頭に、選択範囲と同じ長さの無音を挿入。
68a72baa|- **結合**:つながっているリージョンを結合。それ以外は1つのファイルにレンダリング。
78f63a8d|- **Lのみ**:左チャンネルを両側に。
d1e29a94|- **学習**:選択範囲からノイズのプロファイルを学習:ノイズだけの間を選んでください。
f9762bf0|- **長さ**:選択範囲の長さ(秒)(開始位置はそのまま)。
f7318fd0|- **ループ**:選択範囲にループマーカーを置き、ループをオンに。
13f6051f|- **マーク**:無音 の設定で見つかった無音ごとにマーカー。
0148eb7b|- **マーク ▶**:再生位置を次のマーカーへ。
7de776f9|- **マッチ**:A/B で原音を結果と同じ音量で(公平な比較)、またはそのまま再生。
802ce5bb|- **測定**:選択範囲のピーク、トゥルーピーク、RMS、DC、ラウドネス(LUFS)、クリップしたサンプル。
15c7e801|- **モノ**:左右を平均して両側に。
95147768|- **移動**:選択範囲を再生位置へ移動。
bc4090b1|- **ノーマル**:録音されたままのチャンネル。
bca076d5|- **貼り付け**:選択範囲の先頭か再生位置に貼り付け。方法は 貼り付け 操作で設定(挿入、上書き、ミックス)。
7e5d1c72|- **極性**:チャンネル で選んだチャンネルについて、選択範囲の極性を反転。
62160bb5|- **Rのみ**:右チャンネルを両側に。
3f436a45|- **やり直す**:取り消したばかりのステップをやり直します。
8c39b94b|- **リージョン**:再生位置の下のリージョンを選択。
4f87c8c0|- **削除**:無音を取り除きます(後ろが詰まります)。
f4823e01|- **リバース**:選択範囲を正確に逆再生。
903fa46b|- **リップル**:オン:削除や挿入で後ろが動きます。オフ:ほかはそのまま。
a3679c5a|- **短縮**:各無音を残す長さまで短くします。
5daf9a3c|- **無音**:選択範囲を無音に。何も動きません。
b0b5ea91|- **分割**:再生位置でリージョンを切ります。
ba6e2f67|- **チャンネル分割**:左右を2つの新しいトラックに。
4959ba09|- **開始**:選択範囲の始まり(秒):入力するか、10 ms ずつ動かします。
e24d10db|- **入れ替え**:選択範囲の左右を入れ替え。
f6b7dc8a|- **S–E**:トランスポートの開始・終了マーカーの間を選択。
15dc9404|- **トリム**:選択範囲に触れるリージョンを選択範囲に合わせてトリム。
7474c77c|- **元に戻す**:直前のステップを取り消します。
b4300238|- **表示**:選択中のトラックのタイムライン表示:波形、スペクトログラム、選択範囲のスペクトル。
4bfd20d6|- **◀ マーク**:再生位置を前のマーカーへ。
cfbf9dd0|## Sapphire
9da32d11|この Sapphire トラックで作曲:モジュラー楽器や SoundFont を、鍵盤、MIDI、シーケンサー、トラッカーで演奏。処理 でレンダリングします。
884b1d48|### 曲
e3b71941|トラッカーの曲:楽器(モジュラーパッチまたは SoundFont プリセット)、チャンネル、1拍あたりの行数、速度。
930ce133|### パターン
859dca45|トラッカーに表示中のパターン、その長さ、新規・複製パターン、再生する順序。
86716541|### ラック
91179cd2|パッチのモジュール。2回のタップで接続:出力、次に光っている入力。モジュール名をタップするとコントロールが開きます。
27be08ed|### ケーブル(詳細)
83ca60a7|出力から入力へのすべての接続。✕ で1本削除。'late' ケーブルは1サブブロック遅れてループを閉じます。
05f884dc|### ボイス
5a682abd|ノートがボイスになる方法:モノ、レガート、ポリ、ユニゾン、デチューン、ステレオの広がり、ポルタメント。
0f28b705|### 鍵盤
d0d57c70|複数の指で演奏。録音 はトランスポート動作中に弾いたノートを残します。
00284ad1|### パッチ
c550416c|新しい楽器、4つの例、セッションに保存したプリセット。
ba44861c|- **アルペジオ**:チャンネルのアルペジエーター:オフ、上昇、下降、上下、順番(弾いた順)、ランダム、和音。押さえたノートが アルペジオレート のグリッド上のパターンになります。
c2b912fe|- **アルペジオゲート**:各アルペジオ音の長さ(ステップに対する割合)。
0306e3ef|- **アルペジオラッチ**:オン:鍵盤を離しても最後の和音が次の和音まで鳴り続けます。
648dab0c|- **アルペジオオクターブ**:アルペジオが上がるオクターブ数(1〜4)。
0ef03fe0|- **アルペジオレート**:アルペジエーターの1ステップの長さ:1/4、1/8、1/16、1/32、3連符。
9d73f9fa|- **アルペジオスイング**:2つ目ごとのステップを最大半ステップ遅らせます。
366d499a|- **アタック**:ノートが最大レベルに達するまでの時間。
43aa86a7|- **ベース**:例:モノベース。ノコギリ波とサブをエンベロープ付きのラダーフィルターに通し、レガートグライド。
bd3fdac7|- **拍**:編集中のパターンの長さ(拍)。
97dbb69c|- **チャンネル**:チャンネル ページが設定するチャンネル(トラッカーのカーソルがあるチャンネル)。
ddff89ed|- **チャンネル**:トラッカーのチャンネル数(7〜16)。各チャンネルは、ノートが指定する楽器で一度に1音を鳴らします。
ef23c5b6|- **コード**:オン:ノートの後もカーソルが動かず、続くノートが和音になります。
0e2e1e07|- **クローン**:表示中のパターンのコピーを曲(と順序の最後)に追加。
6d21c644|- **カットオフ**:フィルターがかかり始める位置。
abb961be|- **ディケイ**:その後 サステイン まで下がるのにかかる時間。
164a7048|- **ディレイ**:行の中でノートを後ろにずらします。
e59e5ed2|- **デチューン**:ユニゾンのボイスをどれだけデチューンするか、セント単位(外側のボイス)。
932fcb78|- **ドローン**:例:低いノコギリ波、5度、ピンクノイズを、ゆっくり動く共振ラダーに通します。鍵盤を押さえたままに。
67c73b4c|- **破棄**:編集中のパターンを削除(アレンジ内のクリップも)。
0f3b2df9|- **エンベロープ量**:フィルターエンベロープがカットオフを何オクターブ開く(閉じる)か。
45570afe|- **エンベロープ**:SoundFont モジュールのエンベロープ:ファイル本来のもの、またはカスタム(全ノートに アタック、ディケイ、サステイン、リリース。プリセット本来の値から)。
61e03f17|- **フェードイン**:残す部分の始まりのフェード。クリックを防ぎます。
ba288975|- **フェードアウト**:残す部分の終わりのフェード。
cb6f7547|- **フィルター**:SoundFont モジュールのフィルター:オフ、ローパス、ハイパス、バンドパス、ノッチ。カットオフ と レゾナンス で形づくります。
8e764f2f|- **微調整**:セント単位の微調整:選択したノート、またはレイヤーや SoundFont モジュールの音全体。
c0c24c1a|- **FX 1**:チャンネルの1つ目のエフェクト(Charon EQ、Heisenberg、Wagner、コンプレッサー、ゲート、リミッター)。初期設定で入ります。タップで変更。
d12007e9|- **FX 1 MIX**:原音のチャンネル(0 %)からエフェクトだけ(100 %)まで。
6c09df61|- **FX 2**:チャンネルの2つ目のエフェクト。1つ目の後にかかります。
20f5b88d|- **FX 2 MIX**:原音のチャンネル(0 %)からエフェクトだけ(100 %)まで。
9e60daed|- **FX編集**:下のスライダーがチャンネルの2つのエフェクトのどちらを変えるか。
3a179e08|- **FXミックス**:原音のチャンネル(0 %)からエフェクトだけ(100 %)まで。
30a642c8|- **ゲイン**:サンプル自体のゲイン(dB)。ノーマライズ は残す部分のピークが 0 dB になるよう設定します。
fd914c5f|- **ゲート**:ノートが長さのどれだけ鳴るか(残りは次のノートまで無音)。
c6077d26|- **グライド**:ポルタメント:ピッチが新しい音へ移る時間。
7118b304|- **インストゥルメント**:選択したノートが鳴らす楽器。
e476dae5|- **キートラック**:カットオフが弾いた鍵盤にどれだけ追従するか。
f91e4373|- **レガートグライド**:オン:押さえた音から次の音へのときだけ滑ります。オフ:すべての音が滑ります。
1c8c05c2|- **長さ**:選択したノートの長さ(行数)。
caadb1b2|- **レベル**:レイヤーまたは SoundFont モジュールのレベル(dB)。
57d8e17d|- **ループフェード**:ループの終わりから始まりへのクロスフェード。ループのクリックを防ぎます。
9e258c13|- **MIDI**:接続した MIDI 機器(USB または Bluetooth):そのノートが選択中の楽器トラックを鳴らします。
80e77958|- **モード**:mono:1音、毎回再トリガー。legato:1音、押さえたままの音は再トリガーせずに滑る。poly:ノートごとに1ボイス。
75db9429|- **新規**:パッチ:空のトラックを楽器にする、または基本の音を読み込み直す。パターン:曲に空のパターンを追加。
160477b4|- **新しい長さ**:入力したノートの長さ(行数)。
c3271ab3|- **ノート**:トラックに録音したノート:トランスポートと一緒に鳴り、処理 と書き出しに含まれます。タップで消去。
f0cc32d7|- **オクターブ**:鍵盤のいちばん低いド。
74a31536|- **パッド**:例:ポリパッド。ボイスごとにノコギリ波2つ、ユニゾン2、ゆっくりしたフィルター LFO、長いエンベロープ。
d936304f|- **パン**:左右の位置(SoundFont モジュールでは、各サンプル本来の位置に加算)。
734f5aa5|- **パニック**:すべての楽器を止めます(鳴りっぱなしの音に)。
ac882857|- **パターン**:トラッカーで表示・編集するパターン。
5e0ecc73|- **ペダル**:カーソル位置のチャンネルのサステインペダル:踏む、離す、なし。踏んでいる間、ノートの終わりはペダルを待ちます。
75a7a64f|- **ピッチ**:鍵盤に追従(ROOT でそのまま鳴る)、またはどの鍵盤でも元のピッチ。スライスは常に元のピッチです。
41c0a167|- **再生**:鍵盤を押している間だけ鳴らす(リリース付き)か、鍵盤に関係なく1回最後まで鳴らす(ドラム、ヒット)。
a271f1f7|- **アルペジオを書き出す**:チャンネルのアルペジエーターが鳴らす音をパターンにノートとして書き込み、アルペジエーターをオフにします。
24c1335b|- **確率**:ノートが毎回鳴る確率(曲のシードで決まるので、レンダリングは聞いたとおりの音になります)。
6ebe624c|- **クオンタイズ**:選択したノートを行に合わせます。
8eb6c393|- **録音**:オン:トランスポート動作中に弾いたノートをトラックに残します(停止 で確定、元に戻す で削除)。
709c1141|- **リリース**:鍵盤を離してからノートが消えるまでの時間。
b0b2c636|- **削除**:トラックを空のトラックに戻します(元に戻す で楽器が戻ります)。
2ac494c0|- **チャンネルをレンダリング**:曲のこのチャンネルだけ(アルペジエーターとエフェクト込み)を、Kadavra 用の新しいオーディオトラックにレンダリング。
4cbe40db|- **レゾナンス**:カットオフでフィルターがどれだけ響くか。
bb290659|- **ルート**:サンプルが元のピッチで鳴る鍵盤(曲 ページではスケールの最初の音)。
04fc54c3|- **行**:表示中のパターンの長さ(行数、1〜256)。
16cd81d5|- **行/拍**:セッションのテンポでの1拍あたりの行数:4 なら 4/4 で各行が16分音符。
3cae10d6|- **プリセットを保存**:このパッチをその名前でセッションに保存し、どの楽器トラックでも読み込めるようにします。
ff9e8536|- **スケール**:曲のスケール(内蔵14種)。スケールロック がオンなら、入力した音はスケールに収まります。
ba68328d|- **スケールロック**:オン:スケール外で入力した音を、スケールの最も近い音に書き込みます(同距離なら下へ)。
924320a6|- **シーケンス**:例:8ステップのメロディーとユークリッドリズムのハイハット。トランスポートと一緒に鳴ります(再生を押してください)。
090b07f9|- **曲**:このトラック用にノートの曲を作ります(トラッカー、ピアノロール、カーブ、アレンジ)。
e5faf274|- **速度**:1行あたりのティック数:スライド、ビブラート、ディレイ、リトリガーの細かさ(曲中の Axx で変更)。
12ff7ec0|- **スプレッド**:ユニゾンのボイスを左右にどれだけ広げるか。
3d833932|- **開始**:サンプルのどこから音を始めるか。
fa4ade62|- **ステップ**:ノートを入力した後にカーソルが進む行数。
2d8bd2b7|- **サステイン**:鍵盤を押している間保たれるレベル。
553ed9e7|- **トラッカー**:オン:楽器がトラッカーの曲になります(パッチは楽器 01)。オフ:単一のパッチに戻ります(元に戻す で曲が戻ります)。
2794c945|- **移調**:選択したノートを半音単位で動かします。SoundFont モジュールではプリセット全体(±24)。
9e73d9d6|- **ユニゾン**:ボイスあたりのオシレーター数。デチューン(デチューン)してステレオに広げます。
9fbb84dd|- **ベロシティ**:画面上の鍵盤の強さ。レイヤーや SoundFont モジュールでは、ベロシティがレベルをどれだけ変えるか(0 %:常に最大)。
c4f8e026|- **表示**:Sapphire の表示エリアに出すもの:タイムラインまたはトラッカー。
e4bac32e|- **ボイス**:ポリモードでの同時発音数(ユニゾン使用時、音数 × ユニゾンは最大16)。SoundFont モジュールでは 1〜32(ステレオサンプルは2つ使用)。
5861bcbb|- **ボリューム**:トラックのフェーダーより前の楽器のレベル。
b96c2cee|- **波形**:オシレーターの形:ノコギリ、矩形(パルス幅 付き)、三角、サイン、ノイズ。
64c25603|- **11の言語** (1.5.4):⚙ → 言語 — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو。画面全体とこのマニュアルが切り替わります。ミキサーでは、チャンネルが上の列の下でやわらかく消えていきます。
"""

    private const val ZH_1 = """
1|项目
2|新建
3|任务
4|导入
5|弹出
6|移除
7|导出
8|全部导出
9|立即导出
10|导出选项
11|导出检查
12|导出所有歌曲
13|导出到 Kadavra
14|取消导出
15|常规
16|手册
17|怎么做
18|打开
19|关闭
20|完成
21|取消
22|保存
23|另存为
24|保存到这里
25|保存为模板
26|载入
27|删除
28|复制
29|已复制
30|粘贴
31|粘贴到这里
32|粘贴到后面
33|粘贴到光标处
34|粘贴到播放头
35|剪切
36|复制一份
37|克隆
38|重命名
39|重置
40|清除
41|撤销
42|重做
43|更多
44|更少
45|显示更多
46|显示更少
47|保留
48|保留
49|丢弃
50|关闭
51|更改
52|编辑
53|移动
54|上移
55|下移
56|移动到
57|合并
58|分割
59|选择
60|不选择
61|停止选择
62|创建
63|添加
64|添加：
65|无
66|全部
67|两者
68|全部
69|是
70|否
71|适应
72|吸附
73|搜索
74|标题
75|类型
76|文件
77|文件夹
78|新建文件夹
79|打开文件夹
80|在此创建文件夹
81|日期
82|图片
83|选择图片
84|屏幕
85|工具
86|横屏
87|分岛
88|状态栏
89|轻量效果
90|启动音
91|稳定输出
92|诊断
93|本机诊断
94|测量本机
95|语言
96|拖动试听
97|声音输入与输出
98|音符
99|双击
100|… 标记的音符也是
101|振动
102|颤音已移除
103|通道头
104|上/下
105|左/右
106|采样文件夹
107|采样库
108|采样库
109|应用内
110|播放
111|暂停
112|停止
113|向前
114|循环
115|结果
116|混音台
117|电平表
118|路由
119|增益
120|音量
121|静音
122|取消静音
123|全部静音
124|所有通道
125|重置（无静音、无独奏）
126|主音量
127|主声像
128|键盘
129|力度 轻
130|力度 中
131|力度 重
132|实时
133|停止实时
134|处理
135|预览
136|就绪
137|拍号与速度
138|拍号
139|项目速度
140|速度曲线
141|项目
142|项目的
143|项目的拍号
144|音阶
145|主音
146|拍号
147|网格
148|片段
149|片段
150|通道
151|通道
152|新通道
153|空通道
154|音频通道
155|乐器（在播放头处放一个片段）
156|音频（录制或导入音频）
157|自动化（主输出的一行）
158|自动化主输出
159|另一条自动化
160|自动化
161|自动化
162|自动化行（速度、效果）
163|在此放片段
164|还没有片段
165|歌曲
166|新歌曲
167|样式
168|克隆通道
169|删除通道
170|左边的通道
171|右边的通道
172|添加模块
173|添加到主输出
174|乐器
175|效果
176|效果
177|音频
178|层
179|新层
180|移除此层
181|鼓机
182|振荡器
183|琶音器
184|模块
185|模块
186|此模块
187|复制模块
188|复制效果
189|复制乐器
190|全部复制
191|粘贴效果
192|清除效果
193|开启：点按旁通
194|已旁通：点按开启
195|音源
196|滤波器
197|电平
198|复音数
199|声部
200|LFO 目标
201|LFO 量
202|量
203|八度
204|半音
205|微调
206|采样
207|采样
208|切片
209|标准化
210|反转
211|检测音高
212|音高
213|淡入
214|淡出
215|循环淡变
216|按住琴键时
217|跟随琴键
218|钢琴卷帘
219|滑音
220|无滑音
221|连接滑音
222|曲线
223|编辑音符
224|删除所选音符
225|复制所选音符
226|量化到网格
227|升八度
228|降八度
229|升一个八度
230|降一个八度
231|升一个半音
232|降一个半音
233|力度
234|时长
235|暂无任务。
236|这里还没有内容。
237|打开此项目
238|重命名此项目
239|导入歌曲
240|导入文件夹
241|导入音频
242|导入 ZIP
243|导出 ZIP
244|选择采样库
245|来自采样库
246|在手机中搜索
247|预设
248|音轨编辑器
249|时间线
250|送到模块
251|音轨
252|位置
253|频谱
254|声谱图
255|1 小节
256|1 拍
257|2 小节
258|4 小节
259|8 小节
260|16 小节
261|2 拍
262|1/2 小节
263|1/2 拍
264|1/3 拍
265|1/4 拍
266|1/4 三连音
267|1/8 三连音
268|附点 1/8
269|1/16 三连音
270|1/16 三连音
271|16（干净）
272|A 调到 B 的响度
273|A 灰色 · B 彩色
274|模块化音色
275|一个预设
276|A 到 B
277|A：之前
278|B：之后
279|B 到 A
280|一个 WAV…
282|前进
283|之后
284|之后（经过曲线）
285|其后
286|紧随其后
287|专辑
288|算法
289|全部关闭
290|ALT
291|环境
292|放大延迟
293|放大保持
294|分析
295|分析器
296|曲线后方显示分析器
297|分析
298|此层下的另一个波形
299|另一个波形，相同包络
300|可绘制任意音符
301|拱形
302|琶音
303|琶音门限
304|琶音锁定
305|琶音八度
306|琶音速率
307|琶音摇摆
308|琶音器速率
309|艺术家
310|保持原样
311|持续期间
312|按演奏
313|作为预设
314|按录制
315|非对称
316|结尾
317|最多
318|在播放头
319|开头
320|在光标处
321|起音
322|起音点
323|衰减反相器
324|通道的音频
325|仅音频
326|自动
327|自动 M
328|自动化（通道
329|自动化通道
330|平均
331|轴
332|B 的比例
333|返回
334|向后
335|平衡
336|频段
337|带通
338|采样库
339|小节
340|小节
341|基本声部
342|贝斯
343|拍
344|拍
345|之前
346|之前（播放头处的音轨）
347|之前/之后：预览一个操作
348|钟形
349|下方
350|标记之间
351|标记之间
352|双极
353|位
355|混合
356|蓝色
357|布鲁斯
358|增强
360|BPM
361|明亮
362|明亮空间
363|亮度
364|带入
365|棕色
366|总线
367|旁通
368|连线
369|大教堂
370|上限
371|中心
372|音分
373|通道
374|房间混响
375|概率
376|概率 A
377|概率 B
378|已更改
379|混沌
380|混沌
381|Charon 预设
382|互斥
383|选择
384|选择采样文件夹…
385|和弦
386|合唱
387|半音阶
388|半音阶
389|经典
390|清除切点
391|清除包络
392|清除其步进
393|清除标记
394|节拍器声
395|削波电平
396|时钟
397|时钟分频
398|云
399|颜色
400|颜色
401|颜色来自
402|备注
403|压缩器
404|恒定
405|卷积
406|卷积器
407|相关
408|数量
409|进程
410|裁切
411|粉碎
412|降采样器
413|曲线
414|自定义
415|切点散布
416|响时切掉
417|截止频率
418|切点
420|CV 量
421|阻尼
422|暗色空间
423|dB/倍频程
424|齿音消除
425|衰减
426|默认
427|删
428|删除标记
429|删除点
430|删除点
431|延迟
432|延迟时间
433|删除哪个预设
434|已删除
435|密度
436|深度
437|深度衰减
438|深度保持
439|检测
440|失谐
441|偏差
442|扩散
443|失真
444|抖动（16 和 24 位）
445|分割
446|划分
447|多利亚
448|附点
449|下
450|已绘制
451|驱动
452|持续音
453|丢弃
454|闪避
455|复制
456|已复制：
457|动态均衡
458|动态
459|每个
460|早期反射
461|回声
462|边缘输入
463|边缘输出
464|边缘
465|已编辑
466|否则
467|空
468|结束
469|结束点到播放头
470|仅引擎速度（约 1 分钟）
471|合奏
472|包络
473|包络量
474|包络循环
475|包络深度
476|包络相位
477|包络形状
478|包络目标
479|包络
480|包络
481|均衡
482|均等
483|等功率
484|欧几里得
485|事件来自
486|每隔
487|每 2 步
488|每 4 步（正拍）
489|每 8 步
490|每一步
491|激励器
492|指数
493|导出到
494|导出…（选择文件夹）
495|导出…（选择位置）
496|极端
497|系数
498|淡变
499|下落
500|系列
501|快
502|反馈驱动
503|反馈高频
504|反馈低频
505|反馈
506|右反馈
507|律动
509|填充打击垫
510|滤波延迟
511|滤波保持
512|滤波器
513|将片段适配到
514|平坦
515|翻转
516|颤动
518|FM 深度
519|折叠
520|跟随
521|跟随器
522|遗忘
523|分形
524|帧
525|帧每秒。
526|丢帧
527|自由
528|自由（时间单位 ms）
529|冻结
530|冻结（播放头静止）
531|冻结于
532|冻结：
533|频率
534|从
535|来自音轨
536|来自音轨：
537|起始小节
538|已冻结
539|完整
540|完整诊断 — 长（约 12 分钟：发热、降速、内存）
541|完整诊断 — 快速（约 4 分钟）
542|效果
543|编辑效果
544|效果混合
545|增益 B
546|伽马
547|间隙
548|门限
549|门限工具
550|高斯
551|滑音
552|刮奏
553|粘合：
554|颗粒
555|颗粒位置
556|颗粒大小
557|颗粒
558|颗粒大小
559|颗粒合成
560|颗粒化
561|绿色
562|生长
563|哈斯
564|大厅
565|汉宁
566|硬
567|硬削波
568|谐波
569|和声小调
570|泛音
571|和声
572|隐藏
573|高频
574|高频衰减
575|高频增益
576|高频搁架
577|高频阈值
578|高通
579|历史
580|击打
581|保持
582|时长
583|片段播放方式
584|高通
585|色相
586|人性化
587|混合
588|I（慢）
589|I + II（快速闪烁）
590|II（更深）
591|脉冲响应
592|输入
593|输入曲线
594|在库中
595|输入
596|插入
597|插入效果（按顺序，信号依次通过）
598|干涉
599|间隔
600|成为音符
601|反相
602|反相
603|反相器
604|脉冲响应
605|脉冲响应长度
606|脉冲响应反转
607|脉冲响应起点
608|为空
609|缺失
610|时长
611|项
612|项
613|自带（SoundFont 或音色）
614|每个琴键自带
615|抖动
616|拼接
617|拼接点
618|kbit/s
619|保存到库
620|播放时保留
621|保留选区
622|最高键
623|最低键
624|键盘跟随
625|侧链：自身
626|kHz
627|鼓组电平
628|拐点
629|梯形
630|锁定
631|层混合
632|层音高
633|学习
634|两边都用左声道
635|连奏滑音
636|时长
637|电平 A
638|电平 B
639|电平来自
640|电平
641|LFO
642|LFO 延迟
643|LFO 深度
644|LFO 调制
645|LFO 速率
646|LFO 形状
647|LFO 同步
648|LFO 波形
649|响时提升
650|轻时提升
651|明度
652|限制器
653|线性
654|线性深度
655|线性 FM
656|线性
657|联动
658|试听
659|锁定
660|洛克里亚
661|对数
662|逻辑斯蒂
663|长于
664|最长
665|前瞻
666|低频
667|低频 / 中频
668|低频衰减
669|低频增益
670|低频搁架
671|低频阈值
672|低通
673|低通
674|LUFS
675|电平散布
676|利底亚
677|M 声像
678|魔法
679|磁吸
680|电源干扰
681|大调
682|大调五声
683|新建一个
684|补偿增益
685|琴槌
686|映射
687|标记
688|标记 ▶
689|◀ 标记
690|标记
691|主输出
692|主输出 · 速度
693|主输出 · 音量（混音）
694|母带处理
695|匹配
696|最大长度
697|测量
698|旋律小调
699|金属
700|电平表 · 主输出 M
701|微淡变
702|中频 / 高频
703|中 / 侧
704|中频增益
705|中频阈值
706|MIDI
707|最短静音
708|小调
709|小调五声
710|混合
711|混合利底亚
712|调制
713|调制深度
714|调制速率
715|模式
716|模式默认
717|模式：
718|模式
719|调制
720|单声道
721|ms
722|主输出
723|多段
724|倍增
725|最近
726|新长度
727|从模板新建项目
728|下一个
729|还没有连线
730|还没有片段
731|无图片
732|没有插入效果：在下方添加。
733|没有 Kadavra 音轨含有音频
734|未选择音符：在音轨编辑器或钢琴卷帘中点一个
735|没有点：使用控件本身的值。
736|未发现问题
737|还没有采样。
738|无选区
739|还没有 SoundFont
740|还没有频谱
741|没有音轨含有音频
742|无视频
743|噪声
744|噪声样本
745|正常
746|标准化
747|陷波
748|音符
749|音符弯音
750|音符表情
751|绘制和演奏的音符保持在音阶内
752|无
753|标记之间没有内容
754|没有变化
755|混音中没有声音
756|没有可导出的内容
757|没有可混音的内容
758|没有可播放的内容
759|没有录到任何内容
760|已在 Kadavra 中
761|八度
762|/
763|小节的
764|关
765|关（静音）
766|反拍（每对中的第 2 个）
767|关：静音
768|偏移
769|确定
770|旧项目
771|开
772|开（音轨编辑器、钢琴卷帘…）
773|在音轨上
774|开：倒放
775|开：光标停留
776|一次，播到结尾
777|起音点
778|立即打开
779|操作
780|顺序
781|原始
782|原始
783|输出
784|输出曲线
785|输出
786|输出与发送
787|输出：
788|重叠
789|覆盖
790|重叠长度
791|重叠上限
792|铺底
793|声像
794|声像 A
795|声像 B
796|声像来自
797|紧急停止
798|声像
799|音色
800|峰值
801|踏板
802|五声
803|每拍
804|演奏
805|相位
806|相位延迟
807|弗里几亚
808|选择一张图片变成声音
809|图片
810|片段数
811|乒乓
812|反向乒乓
813|粉红
814|音高上限
815|音高下限
816|音高随机
817|板式
818|拨弦
819|拨弦
820|极性
821|复音 ·
822|位置
823|推子后
824|功率
825|推子前
826|预延迟
827|预延迟
828|预设
829|本会话的预设
830|上一个
831|上一个
832|将琶音写成音符
833|写成音符
834|概率
835|概率
836|样本
837|项目已删除
838|项目已导出
839|项目已导入：
840|脉冲
841|脉宽
842|脉冲数
843|泵感
844|PWM
845|质量
846|量化
847|量化
848|量化
849|量化器
850|已排队：
851|右 / 侧
852|仅右
853|左 / 中
854|左 / 单声道
855|仅左
856|机架
857|斜坡
858|随机
859|范围
860|连击
861|速率
862|速率调制
863|比率
864|原始噪声
865|读取中…
866|录音
867|已录制
868|已录制输出：
869|矩形
870|整流
871|红色
872|红−蓝
873|减少
874|区段
875|区段
876|释放
877|移除（歌曲保留各自的副本）
878|移除总线
879|渲染通道
880|替换
881|共振
882|播放时重置
883|共振
884|共振阻尼
885|共振比
886|共振延音
887|共振调音
888|分辨率
889|共振
890|共振器
891|共振器比
892|响应
893|休止
894|修复
895|重触发
896|反转
897|混响
898|两边都用右声道
899|余响
900|波纹编辑
901|上升
902|起伏
903|RMS
904|随机读取
905|滚奏音高
906|滚奏力度
907|房间
908|房间（设定衰减、大小及其他参数）
909|旋转
910|路由
911|行
912|行 / 拍
913|每拍行数（钢琴卷帘的网格）
914|行/拍
915|行…
916|RT60
917|运行
918|S 曲线
919|Safo 预设（循环和长度不变）
920|采样率
921|库中的采样
922|饱和
923|另存到这里…
924|保存预设
925|锯齿波
926|音阶锁定
927|扫描
928|拖动试听：关
929|拖动试听：开
930|第二个音源（另一条音轨）
931|种子
932|种子的
933|请先选择一个区段
934|选区
935|半音
936|发送到 Sapphire（新音频通道）
937|发送 → B
938|发送需要总线：上方的 + 总线。
939|灵敏
940|灵敏度
941|序列
942|音序
943|形状
944|从此点起的形状
945|形状…
946|移位
947|缩短
948|最短
949|显示
950|随机排序
951|侧
952|静音长度
953|静音变化
954|静音
955|静音段
956|静音
957|正弦波
958|大小
959|大小变化
960|平滑过渡
961|切片
962|切分 Break：切开它
963|切分 Break…
964|切片 A
965|切片 B
966|切片来自
967|斜率
968|涂抹
969|平滑
970|轻
971|软削波
972|独奏
973|声音
974|SoundFont
975|库中的 SoundFont
976|SoundFont…
977|声音
978|音源
979|空间
980|频谱
981|频谱
982|频谱：保持此刻的频谱，形成柔和的铺底
983|颗粒：重复一小段颗粒，像停住的磁带
984|语音
985|速度
986|速度量
987|螺旋
988|分离（仅该频段）
989|拆分通道
990|喷洒
991|扩展
992|弹簧
993|方波
994|音源
995|标准
996|开始
997|起点到播放头
998|步进
999|步长
1000|步进音序器
1001|步数
1002|步，共
1003|步 ›
1004|‹ 步
1005|立体声
1006|立体声模式
1007|直线
1008|敲击
1009|敲击电平
1010|弦
1011|工作室
1012|断续
1013|次低频
1014|求和
1015|两边求和
1016|延音
1017|交换
1018|渐强
1019|摇摆
1020|对称
1021|同步
1022|系统
1023|标签（为空则不写入）
1024|尾音
1025|取下
1026|磁带
1027|磁带延迟
1028|磁带：自有速度，音高随速度变化
1029|抽头
1030|目标
1031|模板已保存：
1032|模板：
1033|速度
1034|速度片段
1035|这段 Break
1036|片段
1037|SoundFont 自带
1038|歌曲自己的 · 上下拖动或输入
1039|项目的 · 上下拖动或输入
1040|此引擎尚不可用。
1041|阈值
1042|阈值
1043|倾斜
1044|音色
1045|时间
1046|次数
1047|到
1048|到小节
1049|变为小节
1050|到剪贴板
1051|到 Kadavra
1052|到播放头
1053|到各行
1054|到 ▏
1055|音调
1056|TPDF：以前每次导出都用它，几乎都适用。
1057|瞬态
1058|过渡
1059|走带控制
1060|移调
1061|震音
1062|三角
1063|三角波
1064|触发
1065|修剪
1066|三连音
1067|真峰值
1068|调音
1069|两条新音轨
1070|播放头下方
1071|齐奏
1072|上
1073|上下
1074|实用工具
1075|变化
1076|变化
1077|宽广
1078|VCA
1079|VCO
1080|力度
1081|力度上限
1082|力度下限
1083|颤音
1084|视频 · 音轨
1085|视图
1086|紫色
1087|声码器
1088|声部模式
1089|声部相位
1090|元音
1091|随机游走
1092|墙
1093|弯曲（速度）
1094|弯曲：跟随速度
1095|波形
1096|波形
1097|波表
1098|湿声
1099|位置
1100|白色
1101|整体
1102|全音阶
1103|整条音轨
1104|宽（整个声音）
1105|宽度
1106|窗口
1107|包含音频（可在任何手机上打开）
1108|不含音频（更小：在打开处查找声音）
1109|作用于
1110|最多可用
1111|抖晃
1112|回绕
1113|写入
1114|交叉淡变
1115|· 固定
1116|· 鼓组
1117|· 更多编辑
1118|· 已反转
1119|· 行
1120|· 扫描
1121|· ● 自动化已就绪
1122|‹ 返回
1123|→ 点亮的输入
1124|→ 标记
1125|→ 标记 + 速度
1126|▶ A 之前
1127|▶ B 之后
1128|▶ 视频 · 音轨
1129|○ 节拍器
1130|● 节拍器
1131|● 录音
1132|+dB
1133|−dB
1134|标记
1135|点
1136|队列
1137|发送
1138|允许项目文件夹
1139|没有乐器的旧通道
1140|自动化模式
1141|B/A 图
1142|向下弯
1143|向上弯
1144|无法打开选择器：
1145|无法写入录音：
1146|复制此报告并发送；这样才能修复问题。任何内容都不会自行离开设备。
1147|无法应用结果：
1148|无法读取
1149|无法打开项目：
1150|方向
1151|引擎速度（约 1 分钟）
1152|主输出的每个参数都有一行
1153|所有发声的内容
1154|无模块
1155|导出项目：
1156|FFT 大小
1157|文件
1158|完整诊断 — 长（约 12 分钟）
1159|标记之间没有音频
1160|导入项目：
1161|内部录音失败：
1162|Kadavra 已满：为混音选择一条音轨
1163|侧链：音轨
1164|左
1165|右
1166|左 / 右
1167|实时 Safo 需要所选音轨有音频（或使用麦克风输入）
1168|响度目标
1169|merge：选择音轨 B（另一条有音频的音轨）
1170|merge：没有其他空闲的音频音轨
1171|merge：没有其他音频音轨可添加
1172|merge：在另一条音轨放入音频以用作 B
1173|merge：最多七个音源
1174|merge：音轨 A（所选音轨）需要音频
1175|无法初始化麦克风
1176|新项目：
1177|无抖动：适用于已是 16 或 24 位的音频；轻柔的淡变可能出现颗粒感。
1178|本会话没有预设：“保存预设”会用名称保存音色。
1179|还没有采样文件夹：选择手机里存放声音的文件夹（WAV、MP3、FLAC、OGG、M4A…）。
1180|标记之间没有音轨含有音频
1181|没有音轨含有视频：请先导入视频文件
1182|还没有。导入 .sf2：它会留在这里供所有歌曲使用。
1183|还没有。导入音频文件或从音轨取一个：它会留在这里供所有歌曲使用。
1184|未载入：
1185|音符时长
1186|此模块没有可自动化的内容
1187|峰值保持
1188|播放错误：
1189|再按一次“删除”将永久移除此项目及其音频
1190|录音失败：
1191|选择一个音符（音轨编辑器或钢琴卷帘）以绘制其曲线
1192|会话采样率
1193|整形：5 kHz 以下噪声约低 16 dB，12 kHz 以上更多。适用于 16 位母带。
1194|显示
1195|侧链
1196|slicer：所选音轨需要音频
1197|声音输出
1198|音源 B
1199|频谱平均
1200|分割：播放头不在所选音轨的区段上
1201|请停止与播放相关的任务（录音、实时、监听、处理）后再更改会话采样率
1202|请先停止麦克风录音
1203|请先停止录音
1204|请先点按时间线上的一个区段
1205|点按此处放置正在编辑的样式
1206|速度曲线已开启
1207|该结果已不存在
1208|应用的库：所有歌曲可用
1209|未授予麦克风权限：录音和实时输入需要它
1210|无法删除已打开的项目：请先打开另一个
1211|无法完全删除项目
1212|所选音轨没有音频
1213|无法保存会话：
1214|会话已满：把混音放到（其音频会被替换）
1215|此引擎需要所选音轨有音频
1216|音轨超过约 3 分钟（立体声）：实时 Safo 从存储读取，可能会卡顿
1217|velazquez：请先选择一张图片
1218|wagner：导入一个脉冲响应（WAV）用于卷积
1219|wagner：混合为 0，无需处理
1220|heisenberg：混合为 0 且形状关闭，无需处理
1221|charon：没有可更改的（所有频段平坦或关闭）
1222|请等待正在运行的任务
1223|请先等待正在运行的任务（或停止录音）
1224|请先等待正在运行的任务
1225|请等待正在运行的任务结束
1226|弯曲：拉伸到片段 — 跟随速度，音高独立
1227|请先应用、导出或丢弃待处理的结果：基准测试会占用处理位
1228|请先应用、导出或丢弃待处理的结果：诊断会占用处理位
1229|−14 LUFS · 流媒体
1230|−16 LUFS · 播客
1231|−23 LUFS · 广播
1232|−9 LUFS · 响亮母带
1233|起音点 → 标记
1234|切口处交叉淡变
1235|去爆音
1236|去削波
1237|去嗡声
1238|去爆破音和脉冲噪声
1239|包络点
1240|扩展器
1241|淡变
1242|适配时长
1243|合并为一个文件
1244|单声道 → 立体声
1245|噪声门
1246|降噪
1247|音高（保持时长）
1248|去除直流偏移
1249|重复
1250|隆隆声滤波
1251|速度与音高（磁带）
1252|立体声 → 单声道文件
1253|速度（保持音高）
1254|人声清理
1255|表情
1256|拉伸
"""

    private const val MANUAL_ZH_1 = """
473a0aae|# Kadavra — 使用手册 (v{v})
f8e07987|根据应用自身对模块、页面和控件的描述生成。在应用中：点模块面板上的 ?。
305fe230|## 基本操作
dce3f13d|- **轨道**在顶部：点 (+) 添加一条并选择类型 — Kadavra（音频及其模块）、Lambda（噪声、持续音、图片）、Sapphire（作曲）。所选轨道的会话决定面板中提供哪些模块。
53cd9d57|- **模块**用顶部的 ‹ › 选择。每个模块有若干页面（标签页），先显示主要控件；下方的 **显示更多** 会展开所有页面、分组和控件（**显示更少** 收起；按模块分别记住）。面板高于屏幕时可以滚动。屏幕上不会弹出提示 (0.75)：有疑问时，点 **?** — 在每个模块顶部，以及 Sapphire 的顶行 — 即可打开本手册。双击滑块可恢复默认值；拖动时数值会浮在滑块上方（手指移离滑块以更细步进调节时显示“精细”）。
10610aa1|- **波形** (0.77) 是编辑音频的地方。**点按**：播放头移到该处。**拖动**：单指平移，双指缩放。**长按一个区域**：将其选中 — 拖动它的 **边缘** 进行修剪，拖动圆形的 **淡变手柄**（上方两角）设置淡入淡出，或 **长按并拖动** 区域本身来移动；边缘会吸附到其他边缘、播放头和标记。在其他位置 **长按并拖动**：创建时间选区，它的 **边缘** 也可以拖动。拖动边缘或淡变时把手指移到该行上方或下方，调节更精细（且不吸附）。波形上方的按键随选中内容变化 — 区域（分割、复制一份、反转、增益、删除…）、时间选区（淡入、淡出、静音、裁剪、修剪、复制、剪切、粘贴、删除、循环、标准化；完整的 Twilight 是单独的模块）— **⋯** 显示全部按键。撤销 ↶ 和重做 ↷ 始终可用；拖动试听在 ⚙ 中开关。
0ea89635|- **在 Sapphire 中** (0.78)，**撤销** ↶ 和 **重做** ↷ 始终在顶行：音轨编辑器、钢琴卷帘、通道、主输出中都是如此。通道界面底部有 **键盘**（**⌨ 键盘** 打开或收起，状态会记住）：多指弹和弦，手指滑过会依次弹响经过的每个键；− 和 + 切换八度，Vel 调节力度。声音经过该通道的乐器、效果和主输出，所以任何改动都能立刻听到。在钢琴卷帘中，选中单个音符时它有自己的时长圆点；选中多个时，选区右下角的一个圆点显示共同时长（或“混合”）并统一修改；右上角的圆环按比例拉伸它们。
af654300|- **播放** (0.81)：走带控制旁的按键表示播放方式 — **→ 向前** 越过结尾继续播放，直到你停止；**↺ 循环** 在内容（或结束标记）结束时回到开始播放的位置。⟳ 仍在标记之间循环。
06dedf82|- **音轨编辑器的表头** (0.81) 有 **S**（独奏：只有独奏的通道发声）和 **M**（静音）— 从 0.86 起是两个浅色磨砂玻璃圆键，开启时亮起各自的颜色；横向时，示波器占据表头下半部分。通道界面中 S 在 M 旁边。在钢琴卷帘中，在选区框内任意位置拖动都会移动所有选中的音符。
b75fb84b|- **主输出列** (0.84) 是音轨编辑器的第一列 — 位于左侧（纵向）或顶部（横向），宽度与通道相同：显示名称和示波器；点它的表头打开主输出界面。它不是通道，因此不能移动或删除，拖到它上面的通道会排在它之后的第一个位置。
f147978e|- **主输出的自动化以片段表示** (0.85)：主输出自己的列存放音量片段 — 即混合 (0.86)。点其中的空白处：+ 在此添加片段（四拍，取该处的电平），或 + 自动化行，用于速度或效果，以行 (AUTO M) 的形式排在旁边，与通道相同。点片段将其选中，再点一次进行绘制；拖动可移动；长按可编辑、调整时长、删除。同一行的片段不能重叠；片段之外曲线保持数值。带有旧版主输出曲线的歌曲会为每条曲线生成一个覆盖其各点的片段（声音不变）。
d617af01|- **新歌曲从零个通道开始** (0.87)：音轨编辑器的 **+** 按需逐个添加 — 片段（在新的乐器通道上，位于播放头处）、音频（新的音频通道）、空通道、主输出上的混合片段，或主输出自动化行。表头显示简短名称：通道自己的名字，或其编号和所演奏的内容。
88450121|- **主输出的用法与通道相同** (0.87)：点其空白处会出现同样的小菜单 — + 片段（列中为混合；行中为该行的片段）、+ 自动化（速度、效果）、粘贴；长按并移动会把它的片段和通道的片段一起标记（一起移动、复制、删除）；选中的片段末端有时长圆点。
2c5593c9|- **视图** (0.87)：更多… → 视图：跟随播放指针（仅在歌曲播放时；手指放在网格上会让它暂停片刻），或停留在你放置的位置。点片段、选区或进行编辑都不会移动视图，在音轨编辑器和钢琴卷帘中都一样。靠近边缘的名称会延伸到渐隐的边缘下方，而不会被拆成一列竖排的字母。
2c942752|- **通道的列全部用于它的片段** (0.85)：右侧那条窄的音量条已移除。通道音量和其他参数一样用自动化控制：+ 自动化 → 混合 → 音量，位于单独的一行。
9c0723b4|- **向后添加 / 向前添加** (0.85)：通道菜单（长按其表头，或其界面的 ≡）可在它紧后方（右侧，横向时为下方）或紧前方添加一个空通道。
9e8a5ed6|- **音符选项** (0.85)：长按音符时，或选中两个及以上音符组成的组时，会出现 复制、删除、吸附、更多…；绘制或点按音符时不出现。它们浮在组的拉伸圆环和时长圆点之外。
90cf1f6a|- **标记片段** (0.84)：在音轨编辑器的网格上长按并移动手指：经过的片段会一起被标记（已选中的片段也会加入），并被一个浅色框围住。在框内任意位置拖动，会把它们整体移动，可沿时间移动也可跨通道（自动化片段保持在自己的行）。它们的按钮 (0.86)：**复制**（按原有排列）、**删除**、**完成**；之后空白处的快捷菜单会出现 **粘贴**：第一个片段放在该处，最低的通道放在那个通道，其余保持原来的相对位置。点空白处取消标记；点某个片段则只选中它。按住不动再松开，片段仍会打开它的菜单，空白处仍会打开快捷菜单。
4ddf678e|- **播放时绘制** (0.84)：歌曲播放时，在钢琴卷帘中绘制或移动的音符不发声（播放指针到达时才发声）；停止时，上下拖动音符时每次会响一个引导音。**↺ 循环** 在最后一个片段结束时立即返回；如果从其后的静音处开始播放，会先把这段静音播放一次。
5a8b65d0|- **Sapphire 通道**一开始是空的。在音轨编辑器中点通道的表头打开其界面，用 **+ 添加** 加入模块：乐器（Kadavra Console、振荡器、FM 合成器、拨弦、采样器、SoundFont、鼓机、模块化连线）、琶音器、效果。每个模块按自上而下的位置加入声音，不会替换任何东西：效果作用于它前面的内容，所以在 振荡器 → Wagner → 振荡器 中，第二个振荡器是干声。拖动方框可调整顺序；它的 ≡ 可复制（在任意通道用 + 添加 粘贴）、复制一份或移除。
89461f34|- **Kadavra Console** (0.63)：+ 添加 → Kadavra Console — 应用自带的音色库，圆润柔和，采用游戏机式的 32 kHz：按类别排列的 128 个 General MIDI 乐器（钢琴、有音高打击乐、风琴、吉他、贝斯、弦乐、合奏、铜管、簧片、笛类、合成主音、合成铺底与效果、民族乐器、打击乐、音效），Kadavra 音色（Upright Piano、Glossy EP、Aqua Vibes、Bossa Nylon、Bossa Upright、Spiccato Strings、Breathy Flute、Aero Pad、Sky Choir、Glass Bell、Bubbles、Water Kalimba、Sparkle、Console Chirp），以及三套按 General MIDI 鼓位排列的鼓组（Console；Bossa，含鼓刷、敲鼓边和苏尔多鼓；Aero，含水滴和玻璃声）。它以 SoundFont 模块的方式演奏（包络、音色、电平），也出现在音色库的 SoundFont 列表中。致谢：钢琴来自 Alexander Holm 的 Salamander Grand Piano V3（CC-BY 3.0）；弦乐、铜管、木管和立式钢琴来自 Versilian Studios 的 VSCO 2 Community Edition（CC0）；键盘打击乐、竖琴、羽管键琴、萨克斯、卡林巴和打击乐来自 VCSL（CC0）；其余由 Kadavra 合成。
c93b8052|- **Console Bank 2** (0.82)：乐器会响应触键力度。钢琴录有四档力度，击弦和拨弦乐器轻弹时起音更柔和、更暗，录音乐器有轻、重两种录音：轻轻弹奏，改变的是声音本身，而不只是音量。弦乐、铜管和木管现在都是录音。电话铃声在按住时持续响；旧版音色叫 Console Chirp。在最大力度下，其他乐器的声音与以前相同，用第一版音色库制作的歌曲会继续使用它。
8fdfb3d1|- **自动化通道** (0.64)：在音轨编辑器中，+ 自动化（点空白处）会在通道旁添加一个与通道同宽的自动化通道，控制它的一个参数；表头显示 AUTO 和所控制的对象，一条半透明线标出该参数的默认值。它的片段显示曲线；编辑 打开后可以绘制：开启 **✎ 绘制** 时，手指划过即画出曲线，点与点之间用直线相连（跟随手指的折线，不会成阶梯；划过的部分被替换），双指移动和缩放；**✋ 移动** 仍用单指滚动。点按添加一个点，拖动移动点，长按改变其形状（阶梯、直线、曲线）；默认值显示为横贯的半透明线。从 0.83 起，延迟或混响的自动化设置在播放流程之外并行计算，而不是在其中计算，因此移动中的曲线不会产生咔嗒声；渲染时仍在原处应用，每次结果相同。
2299af3f|- **横向音轨编辑器** (0.66；1.2.0 起位于 通用)：通用（工具栏上的 ⚙）→ TRACKER **⇅ 纵向** / **⇆ 横向** — 时间从左到右，通道按行排列，表头在左侧，小节号在上方，自动化通道作为行排在所属通道下方；音符和曲线向上延伸。所有功能相同，只是旋转了方向；选择会被记住。
5cf17098|- **启动音** (0.67–0.75)：应用打开并加载完成后，会播放 Kadavra 的声音，标志在一秒内活起来 — 圆润发亮的小点随着声音的重拍从四面八方涌来，各自灵动，绕着左上角越转越快，然后轻轻一弹聚成标志，光芒渐渐褪去，标志就此诞生；后面的画面从模糊变得清晰。节奏由声音本身决定（而非屏幕旋转的时间）。手册里的 **启动音** 按键可关闭或开启它。标志的小点带有淡淡的珍珠光泽，没有阴影 (0.74)。
a7d84768|- **音色库**：你导入的 SoundFont 和采样会保留在应用中，供所有歌曲使用（+ 添加 → SoundFont 或 采样器 会列出它们，并带有 导入）。SoundFont 模块以大字显示当前预设（‹ ›、可搜索的 预设…），并有自己的包络、音色和电平；“保留在音色库”会连同设置保存一个模块。歌曲会复制它所用到的内容。
debb07de|- **其他乐器格式** (0.61)：SoundFont 列表中的 导入… 支持 .sf2、**.sf3**（解码其压缩采样），或包含 **SFZ** 或 **DecentSampler** 乐器及其采样的 **.zip**（或 .dslibrary）— 每个都会成为音色库中某个 SoundFont 的一个预设：保留键位和力度分区、根音、调音、音量、声像、循环和音量包络（不包括滤波器、调制、释放触发和键位切换；轮替采样只取第一个）。
6df584d1|- **采样器**：+ 添加 → 采样器 可载入音色库中的采样、任意音频文件（WAV、MP3、FLAC、OGG…）或播放头处的轨道。在 SAMPLE 页拖动 S 和 E 保留其中一段，拖动 L 设置循环；标准化、检测音高（使 ROOT 准确）、反转、淡入淡出、切片（按瞬态或等分，每个键一片）、单次播放或按住播放、使用自身音高或按键音高。
3f572e80|- **鼓机**：+ 添加 → 鼓机。PADS：16 个打击垫（点一下可试听和编辑），每个是合成鼓声（底鼓、军鼓、拍手、踩镲、通鼓、鼓边、牛铃、镲片、响棒、电子音、噪声、水滴、沙锤）或采样（音色库、轨道、任意音频文件），带有调音、衰减、电平和声像；PAD：音色、清脆度、驱动、阻断组（闭镲会切断开镲）、反转、采样的起点和终点；KIT：Boom、Punch、Synthwave、Bossa（毛毡底鼓、敲鼓边、鼓刷、沙锤、苏尔多鼓、阿哥哥铃、三角铁、潘德罗手鼓；略带摇摆）、Aero（圆润底鼓、清脆声、水滴、气泡、玻璃、风铃、闪光）、Crushed、Lo-fi、Trap、Techno。STEPS：覆盖在通道片段上的打击垫网格（+ 1 小节 可创建一个）：点步进可开关，长按可编辑 — 力度、概率、连击（在步进内重复敲击，音高和力度逐渐变化）、网格（1/8、1/16、1/32、三连音）、摇摆、填充打击垫（每一步、反拍、正拍…）。步进就是普通音符：音轨编辑器和钢琴卷帘中也会显示。步进可以 **倒放** 打击垫（REVERSE；比打击垫高一个八度加三度的键 52–67 会倒放它们）。
2278eb03|- **Break 切片**：KIT → 切分 break… — 将一段循环（来自音色库、播放头处的轨道或任意音频文件）按敲击点切开，或等分为 8 或 16 片放到打击垫上（彼此互相切断），调整到在歌曲速度下正好 1、2 或 4 小节，并把原有顺序写入一个新片段，随时可以重新排列、连击和反转。
83a59278|- **Stutter**（+ 添加 → 切片与失真）：节拍重复 — 每一拍、每两拍、每小节……从 WHERE 开始、持续 HOW LONG，截取 GRID（1/4 到 1/64，三连音）中的一小段并重复，每次重复的 FADE 和 PITCH 逐步加深，可按需倒放，CHANCE 每次都以相同方式决定。**Crusher**：驱动进入某种波形（柔和、硬削、折叠、整流）、采样率、位数、音色、输出。两者也可用于轨道、总线和主输出，跟随歌曲的节拍。
56ed95eb|- **Synthwave** (0.62)：+ 添加 → **FM 合成器**（两个算子：RATIO、DEPTH、DEPTH DECAY、DEPTH HOLD、FEEDBACK — 电钢琴、钟声、贝斯），最多 7 个齐奏声部的振荡器（超级锯齿波）；效果 **Chorus**（模式 I、II、I+II 或自由）和 **Pump**（电平在每拍、1/8、1/2 或每小节下沉，再沿曲线回升：与歌曲同步的侧链泵感）。
76ff0a08|- **更深入的模块，没有预设** (0.65)：声音是搭建出来的，而不是挑出来的 — + 添加 只提供模块。**拨弦**（Karplus–Strong）：BRIGHTNESS（从毛毡到拨片）、RING（中央 C 衰减所需秒数；低音延续更久）、POSITION（靠近琴码偏细，居中偏圆润）；并具备任何模块都有的包络、滤波器、LFO 和调制 — 吉他、竖琴、古筝、贝斯、拨奏钟声。所有振荡器、FM 和拨弦模块都有 **FORMANT** 滤波模式（三个元音共振峰：截止频率滑块变为 VOWEL，u o a e i，并随滤波包络、LFO 和调制移动 — 会说话的贝斯、合唱、元音扫频）以及 **DRIVE**（滤波器后的饱和）。
b02c1284|- **分页的设置** (1.5.3)：先是工作室自己的设置，然后是 屏幕、语言（English、Português、Español、日本語）、声音和诊断。有多个取值的按键会弹出一个小列表。
b156528d|- **稳定播放** (1.5.2)：输出一开始就使用本机所需的缓冲并记住它，因此播放和继续播放都不会有咔嗒声；主输出的限制器会提前压低峰值，所以不会削波；停止时电平表降到零。如果手机仍有咔嗒声：齿轮 → **稳定输出**。
a2492671|- **全屏铺满** (1.5.1)：横屏时窗口占满整个屏幕，按键行永远不会滑动（窄屏上会画得稍小一些）。在 Kadavra 和 Lambda 中，每个位置都有自己的时间，没有 M。在 Sapphire 的通道中，打开乐器或琶音器时会显示键盘。
510906e3|- **整理后的窗口** (1.5.0)：横屏时状态显示在标志旁边，混音台占据右侧整个高度。当轨道已有音频时，Kadavra 的 导入 会变为 弹出。在 Sapphire 中，通道以一行紧凑的栏打开（菜单、名称、示波器、关闭）— 音量和声像在混音台中；主输出的那一行在混音台顶部。音轨编辑器从左到右排列时，网格按键在其角落。主输出带有限制器：过响的混音会被压低而不是削波。
b7b672c3|- **横屏窗口** (1.4.0)：横屏时应用是一个整体窗口 — 混音台侧放在右边，通道的键盘在底部；⚙ → 分区 可切回旧的分栏。⚙ → 语言：Português、Español。滑音：圆点表示滑音到达的位置（横向和上下）；双指横向：颤音的起始。
99d5d6ca|- **滑音** (1.3.0)：在钢琴卷帘中，对音符使用 滑音，然后用 ∿ 塑形 — 拖动它或它的圆点，捏合调节颤音；长按第二个音符将两者连接。快速点两下删除音符（通用 → 音符）。全屏：⚙ → 状态栏。
5e3e23f4|- **一次一个模块** (1.2.0)：在 Sapphire 通道中，点模块名称即可在整个工作室上方打开它；其表头的 ˅ (1.3.0) 会让其他内容回来。LFO 1 在 ENVELOPE 下，LFO 2 在 FILTER 下。点音符显示它的按键；长按空白处标记粘贴位置。开启 ✎ 时绘制自动化。**横屏** 在 ⚙ 中。
955e26ec|- **各自独立的工作室** (1.1.0)：每个工作室独立播放和导出。每个工作室都有 **⚙**：导出、拖动试听、应用设置和诊断。**处理** 把结果放到原位；**预览** 播放它。**怎么做** 在 ? 后面。在 Sapphire 中，打开的通道的键盘位于底部，即混音台的位置。
071af147|- **Kadavra 1.0** (1.0.0)：第一个完整版本 — 以上所有内容的集合。
f5336e78|- **效果** (0.99.5)：**动态 EQ**（+ 添加 → EQ）、**磁带延迟** 和 **Convolver**（+ 添加 → 空间），以及 Wagner 的房间 Studio、Spring 和 Vast。Convolver 是最耗资源的效果：在较慢的手机上请把它的 LENGTH 设短一些。
5210faa2|- **更多音色** (0.99.4)：十二个新的乐器预设（分层乐器上的 ‹ ›）、Lo-fi、Trap 和 Techno 鼓组，以及 SoundFont 上的 VARIATION（每个音符略有不同，让重复音符听起来像真人演奏）。
5ea2835e|- **混音工具** (0.99.3)：+ 添加 → 电平 中的 **多频段**、**齿音消除** 和 **瞬态**。通道上的 **压缩器** 或 **门限** 可以监听另一个通道：点其方框上的 **键控：自身** 来选择（例如底鼓压低贝斯）。在钢琴卷帘中，⋯ → **更多编辑…**：量化（完全或一半）、摇摆、人性化、渐强、力度、逆行、倒影、扫弦。
662170e1|- **键盘与 TalkBack** (0.99.2)：开启 TalkBack 时，手指摸到通道键盘的每个键都会朗读其名称；双击即可弹奏。
76b312c2|- **低延迟** (0.99.1)：你弹奏的声音能更早听到 — 输出缓冲是手机允许的最小值。如果你的手机播放时有咔嗒声，请打开 **稳定输出**（手册中的按键）：缓冲更大，延迟略高。
24a56641|- **歌曲保存为 .kdv 文件** (0.99)：Sapphire → **项目** 把每首歌保存为 **Documents/Kadavra/Projects** 中的 .kdv（需授权一次）：文件夹、保存、打开、重命名、颜色、移动、复制一份、删除；**导入** 歌曲或整个文件夹；**导出** 部分或全部，可含音频或不含。打开时会在应用、你的采样文件夹或手机中找到所需声音。**采样文件夹**（通用 → 采样库…）：手机中任何存放声音的文件夹，数量不限。
716f0eec|- **麦克风与循环** (0.98)：录音旁的 **麦克风** 图标录制到所选位置；工具栏中的 **信号** 图标让你监听。**循环** 在最后一小节结束时回到开头。
9a34b39e|- **场域视频** (0.97，Lambda)：导出… → **场域视频** 生成一个场域的 MP4 — 运动的场、声音读取的点，以及那个声音。
fc160249|- **Console Bank 3** (0.96)：Kadavra Console 新增六个专属类别 — **Experimental**、**Breakcore**、**Hyperpop**、**Dreamcore**、**游戏机时代**、**怀旧** — 以及 **Breakcore**、**Hyperpop**、**Chip** 和 **Lo-fi** 鼓组。之前制作的歌曲保留制作时使用的音色库。
28ad6150|- **导出面板与主输出平衡** (0.95)：Kadavra 和 Lambda 的 **导出…** 会询问 内容、位置（手机、Sapphire、采样库）、范围和质量，然后点 **立即导出**。在 M 中，**M PAN** 调节工作室混音的左右平衡（Sapphire：混音台中的 MASTER PAN）。通用 → **通道表头**：在音轨编辑器的表头中显示增益、声像、音量。
933dfba1|- **Wavetable** 和 **Granular** (0.94)：+ 添加 → **Wavetable** — 最多八帧，每帧是一个用手指画出或用谐波柱（加法合成）构成的周期；**POSITION** 在帧之间渐变（MOD → 脉宽可移动它）；形状…、平滑、手绘 ↔ 谐波、+ 帧。+ 添加 → **Granular** — 把采样拆成颗粒：GRAIN POS（波形上的线）、GRAIN SIZE、DENSITY、SPRAY、SCAN（0 时定格）、PITCH RAND、WIDTH；MOD → 采样起点可移动颗粒的位置。
cbe00748|- **Field** 和 **Biology** (0.93，Lambda)：Field 把一个种子变成数学场，在其面板中显示，并以 **谐波** 或 **合奏** 音色发声 — **自由**（在整个时长中滑动）或 **跟随速度**（BARS，以及在网格上读取并敲击它的 STEP）。Biology 在所选轨道上培育一个声音生命体：会聆听轨道的颗粒、共鸣生物和回声，沿着 CURVE 从 AT START 的强度变化到 AT END 的强度。
7df51e75|- **项目** (0.92)：Sapphire 的歌曲保存在手机的文件夹中（Kadavra/Projects）：**保存**（保存到其文件夹；每次修改后几秒也会自动保存）、**另存为新歌曲…**、**打开**、**重命名**（文件夹也一起改）、**颜色**、**+ 新歌曲**。音频片段最长可达二十分钟：超过两分钟的会在播放时从存储中读取。
f68650c0|- **Sapphire 的混音台** (0.91)：Sapphire 打开时，底部最多显示 64 个通道 — 每个都随电平亮起，带 **M** 和 **S**；一次显示七个，其余滑到主输出下方。长按一个通道条：**全部静音** 或 **重置**。右侧的列是所选通道（选 M 时为主输出）的音量；**增益 · 声像 · 音量** 会打开它的滑块。通过表头下方的按键（KADAVRA、SAPPHIRE、LAMBDA）切换工作室。
8b0f0a2c|- **三个工作室** (0.90)：表头固定为 Kadavra、Sapphire、Lambda，点一下就会在上次离开的位置打开。每个工作室有自己的七个位置：混音台的 **1–7**（点一下打开该位置；空位置颜色更暗）和 **M**，即带有自己主输出的工作室混音。Kadavra 和 Lambda 的 **导出…** 可将此音频、混音或全部音频发送到手机、Sapphire（新的音频通道）或采样库。项目由 Sapphire 保存。
5fd0dd58|- **通用** (0.89)：音轨编辑器旁的 ⚙ — 歌曲的速度、拍号、每拍行数和音阶；**导出…**（歌曲混音、每个通道或 MIDI；小节范围；导出到手机文件夹、Kadavra 或采样库；WAV 16、24 或 32 位浮点）、**导入…**、**采样库…**。新通道可通过最后一个通道后的 **+** 以及所选通道下一行的 **+** 添加。把片段、组或音符拖到边缘时，视图会跟着移动。
6c00903e|- **采样库** (0.89)：手机中的声音文件夹，位于一次选定的 Kadavra 文件夹中。每个都有名称（即其文件夹名：重命名会同时重命名文件夹）和颜色。音频通道的 + 音频：**导入音频**（直接导入）、**导入到采样库**、**从采样库导入**（新建 会导入一个文件并保存在那里）。
bd2a8b21|- **运动** (0.88；该部分在 1.1.0 移除 — 声音保留其运动，由 MOD 驱动参数)：振荡器、FM 或拨弦层的 **MOTION** 部分为每个参数提供一个标签页 — VOL、CUT、RES、PITCH、PAN、PW、RESO — 每个都有 **包络**（延迟、起音、保持、衰减、延音、释放，以参数单位表示的量）和 **LFO**（波形 — 正弦、三角、锯齿、方波、随机、漂移、斜坡 — 速度或速度同步、延迟、起音、量、全局：所有音符共用一个 LFO 或各用各的）。图形会画出它的运动；• 标记有运动的标签页。SOURCE → **+ 波形** 可在层下再加最多三个波形（形状、音程、微调、电平），全部经过该层的包络和滤波器。FILTER → **共振器**：按音符调谐的梳状滤波器（比例、半音、余响、阻尼）。声音的表头有 **+ 层**，用于添加自有结构的层。
28140fa5|- **音频通道**：+ 通道 → 音频通道（或在空通道上 + 添加 → 音频通道）。它的片段是音频而不是音符：**● 录音** 在歌曲播放时从播放头处录制麦克风（请戴耳机），也可从音色库、Kadavra 轨道或任意文件（导入…）导入音频；在音轨编辑器中，通道的空白处会提供 + 此处添加音频。片段可像片段一样移动和调整大小。在通道界面中：GAIN、PITCH、MODE — **磁带**（自身速度；音高会改变速度）或 **变速**（拉伸到片段长度：跟随速度和网格，音高独立；FIT 可设为 1–16 小节）、LENGTH 为持续时长、START 为文件中的起点、淡入淡出、REVERSE、LOOP。效果和自动化与其他通道相同。
5e82ebb9|- **任何音符都可连击**：RATCHET、ROLL PITCH 和 ROLL VELOCITY 位于 NOTE 页面（以及鼓机网格的步进中）。
5ddf729e|- **怎么做**（在 ? 后面）列出要做的事（“拉伸声音”“清除噪声”“制作持续音”“写一首歌”），并打开能完成它们的工作室和模块。
22e721ff|- **处理** 会在轨道（或某个范围）上渲染该模块并把结果放到原位（撤销 可恢复）；**预览** 播放一小段。
7ff308cb|- **导入/导出**：WAV、FLAC 或 Opus；采样率、抖动、单声道、标签和母带处理在 **选项** 中；每次渲染导出都会测量并回读校验。
c892db9c|- **各位置相互独立**：在 Kadavra 和 Lambda 中，每个位置以自己的时间被听到和显示（1.5.1：没有 M）；电平表在 **电平表** 中。
e9a1d0a5|- **隐私**：Kadavra 不访问网络，也不收集任何信息；项目和录音都保存在手机上。
0ae3a4da|## Mouton
c3184fc5|频谱时间拉伸：Extreme（平滑的声音云，最多 100 倍）或 Vocoder（保留起音、冻结、模糊、音高）。
3144e2be|### 拉伸
15ff8b0d|模式、声音变长多少，以及（Extreme）它的窗口和种子，或（Vocoder）音高。
8f4e9c9b|### 声码器
9bd4e913|声码器的分析（FFT 大小、重叠、窗口）、模糊和频谱冻结。
b1c5c1c1|### 切片（高级）
b604dee9|在本模块处理之前，把输入切成片段并重新排序（前置处理）。
4b262dc1|### 控件
fbe8b9fe|- **起音点**：Vocoder：起音保持原样，不会被拉伸模糊。
106a7694|- **系数**：处理前把输入切成多少片（2 到 512）；它们会被随机重排（按种子）。
47358db3|- **FFT**：Vocoder 的分析大小：越大音高越精细、铺底越平滑；越小时间越清晰。Auto：按采样率自动选择。
00fe1d85|- **冻结**：Vocoder：在 冻结于 的位置把声音保持这么长时间（0 = 不冻结）；其余部分按拉伸播放。
d01c4911|- **冻结于**：频谱冻结保持的位置：0 = 素材开头，1 = 素材结尾。
7dbf3732|- **模式**：Extreme：Paulstretch（平滑的声音云，任意时长）。Vocoder：保留起音的相位声码器，带冻结、模糊和音高。
06e708cd|- **重叠**：Vocoder 的重叠：8× 在长拉伸时更平滑，4× 更省资源。
9a6c82a8|- **音高**：Vocoder：按半音移调，保持时长不变。
c44bf98c|- **种子**：随机种子：相同的种子和设置总是得到相同结果；换一个可得到新的变化。
d45965fc|- **形状**：Vocoder 窗口：Hann（默认）或 Blackman-Harris（更干净地分离相近的泛音）。
d80cecf0|- **切片**：开启或关闭切片前置处理。关闭时，模块按原样处理输入。
d118e6c9|- **涂抹**：Vocoder：在时间上涂抹频谱；越高越朦胧、越空灵。
f647d032|- **拉伸**：时长倍数，1x 到 100x。8x 会把 10 秒变成 80 秒。音高不变；起音溶解为纹理。
9fcbded2|- **变化**：切片长度的差异程度：0 = 等长，1 = 长度最多相差 ±90%。
2d4867b0|- **窗口**：分析窗口，0.05 到 1 秒。短窗口保留更多节奏但有颗粒感；长窗口产生平滑、朦胧的持续音。
5dc71550|## Safo
e7c359db|高级颗粒合成：从轨道或麦克风读取成千上万个微小颗粒，可离线（处理）或实时（实时）进行。
efc2075b|### 颗粒化
5d73b5f2|颗粒本身：大小、每秒数量，以及在时间、空间和音高上的分散程度。
9f9d6be7|### 波形
7ae1b479|从声源的哪里读取颗粒：循环区域、其播放速度、读取模式和输出时长。
c1f6a965|### 包络（高级）
4ac5e508|每个颗粒的包络形状：如何淡入淡出。
72f37989|### 效果（高级）
e0d88d00|颗粒之后的效果：魔法效果、混响和冻结。
b43f6b5d|### 形状（高级）
e035d2de|每个颗粒：各自的滤波器、随机电平、吸附到特定位置的读取点、发声概率。
cf1a1db5|### 调制（高级）
5ad0ae27|覆盖整个时长的 LFO 和包络，各自驱动位置、音高、大小、密度、声像或滤波器。
06d8fdfd|### 层
380aae55|混入的第二个声源（另一条轨道），以及 Safo 的预设：选择、保存、删除。
e9531dfd|### 演奏
2767b25f|用于实时演奏的大控件：一个触摸板（横向：读取位置，纵向：音高）和 冻结。
f57ef487|### 输入（高级）
919d3d86|来自麦克风的实时输入：颗粒化窗口有多长，以及它结束在最新音频之前多远。
c94e34a8|- **量**：魔法效果的应用量，0 到 1。
6455612a|- **返回**：麦克风：窗口结束在最新音频之前多远，0 到 600 秒；超过 1 分钟需要录音。
319d1913|- **概率**：每个颗粒发声的概率：越低纹理越稀疏、越破碎。
fa695b61|- **切点散布**：每个颗粒的滤波频率随机偏移最多这么多个八度：闪烁多变的声音云。
6598e4b5|- **截止频率**：颗粒的滤波频率。
cede8f83|- **衰减**：每个颗粒上的指数淡出：0 = 无，1 = 强（打击感颗粒）。
b216b330|- **删除**：删除你的一个预设。
23f20213|- **密度**：每秒启动的颗粒数，1 到 500 Hz。低值产生分开的咔嗒声或音符，高值形成连续的声音云。
fbf12d48|- **偏差**：每个颗粒起点的随机延迟（颗粒间隔的 0 到 1）：0 = 规则脉冲，1 = 分散。
876e7dea|- **结束**：声源中循环区域的终点（时间）。
b70d2c3c|- **包络**：每个颗粒的内部包络：Hann（平滑）、三角、Gauss（柔和且窄）或矩形（硬边，有咔嗒声）。
4c5c4f8c|- **包络循环**：包络在一个颗粒内重复的次数：次数越多，颗粒内部就有颤音效果。
cd538a33|- **包络深度**：包络对目标的影响量（及方向）（0 = 关闭）。
4e2025ce|- **包络相位**：颗粒包络在其周期中的起点（0 到 1）。
2577f02c|- **包络形状**：包络的形状：上升、下降，或先升后降。
2b438e17|- **包络目标**：覆盖整个时长的包络所驱动的对象（实时时会重复）。
67e0afe5|- **滤波器**：每个颗粒经过各自的滤波器：低通（更暗）、高通（更薄）或带通（有音高的频带）。
0537e2c5|- **聚焦**：PROB 模式：颗粒向最响部分集中的程度（位置按 电平^(3 x 聚焦) 的比例抽取）。
1ba1a1fd|- **冻结**：实时：演奏时保持当前的混响和素材。
7c676c70|- **冻结于**：离线：在结果的这个比例处冻结混响，然后让它继续回响（'off' = 从不）。
682ac787|- **刮奏**：每个颗粒内的音高滑动，从开始到结束的半音数。
a74b94ad|- **颗粒**：节奏型：播放这么多颗粒，然后跳过 SILENCE 个颗粒。
ecda96f5|- **颗粒大小**：每个颗粒的长度，5 毫秒到 1 秒。短颗粒嗡嗡作响、音高模糊；长颗粒能听出原声。
07dd5742|- **抖动**：每个颗粒快速随机的音高晃动，最多 ± 这么多半音。
4104916c|- **层**：用于处理/预览的第二个声源：另一条有音频的轨道，按 层混合 混入。
a3e1e28a|- **层混合**：混入的第二个声源（层：另一条轨道），有自己的种子（处理/预览）。
4c79ae96|- **层音高**：第二个声源的音高，叠加在 音高 上。
1a3ca691|- **时长**：离线结果的时长（秒）（处理和预览）。
b31674d3|- **LFO 深度**：LFO 对目标的影响量（0 = 关闭）。在每个颗粒开始时应用：不会有咔嗒声。
fedca71c|- **LFO 速率**：LFO 的速度。
5293fc32|- **LFO 目标**：LFO 驱动的对象：读取位置、音高、颗粒大小、密度、声像或颗粒滤波器。
ba839998|- **LFO 波形**：LFO 的波形：正弦、三角，或每个周期一个随机电平。
94c10732|- **循环**：云模式：循环边缘的行为：回到开头、往返，或往返且返回时倒读颗粒。
d89d58d3|- **电平散布**：每个颗粒的电平随机降低最多这么多：不均匀、自然的声音云。
5fe545c3|- **魔法**：作用于颗粒的效果：合唱、颤音、哈斯展宽、相位延迟或揉音。
4833673b|- **声像**：每个颗粒随机的左右位置：0 = 居中，1 = 完全展开。
e27805d5|- **音高**：通过重采样对每个颗粒按半音移调。
83c8cd48|- **预设**：起点（声音云、微光、雨、断续、冻结铺底…）和你保存的预设；循环和时长保持不变。
5b1573a2|- **量化**：读取位置吸附到循环中这么多个点上（0 = 任意位置）：有节奏、重复的颗粒。
ffda2483|- **斜坡**：倾斜颗粒包络：负值 = 起音快、淡出长，正值 = 缓慢膨胀、结束快。
931428d8|- **共振**：颗粒滤波器的共振。
11974120|- **混响**：颗粒云上的混响量，0 到 1。
9082b556|- **反转**：颗粒被倒读的概率，0 到 1。
10124af1|- **随机读取**：每个颗粒读取位置的随机偏移，以循环长度的比例表示：0 = 跟随播放头，1 = 循环内任意位置。
e5cf9821|- **S&H**：采样保持：随机值（读取偏移、声像、音高）每隔 N 个颗粒才重新抽取（1 = 每个颗粒）。
1c11b00f|- **保存**：把 Safo 的设置保存为本会话的预设（新建，或替换你的某个预设）。
a5035023|- **静音**：节奏型：每组 颗粒 之后跳过的颗粒数。0 = 无间隙。
5b303b91|- **平滑**：输出端的低通滤波器（Hz）；20 kHz 时为 'off'。柔化刺耳或有咔嗒声的颗粒云。
c03556e8|- **音源**：颗粒的读取方式：CLOUD 以 速度 穿过循环；PROB 偏向响亮部分（聚焦）；FIELD 漂移，同时移动读取位置和音高（TURB）。
eb87938f|- **速度**：云模式：读取位置在循环中移动的快慢（1 = 原速，0 = 冻结，负值 = 倒退）。
b7affdb3|- **扩展**：每个颗粒固定的随机音高偏移，最多 ± 这么多半音（像和弦一样的声音云）。
7be466e0|- **开始**：声源中循环区域的起点（时间）。
a376673f|- **TURB**：FIELD 模式：驱动读取位置和音高的那个点的速度与湍流程度。
4a33a9af|- **窗口**：麦克风：颗粒读取的音频长度，2 到 120 秒。超过一分钟需要正在录音。
593fa5c0|## Charon
ea638533|参数均衡器：八个频段（钟形、搁架、通滤波、陷波、倾斜）以曲线显示，带分析器、M/S 和 L/R。
f3795102|### 频段
080b6e97|当前打开的频段：开关、类型、频率、增益、Q、斜率、声道侧和独奏。拖动它在曲线上的点。
ad331ffd|### 均衡
bb22e283|整个均衡器：立体声模式、输出、A/B 对比、预设、分析器、重置。
3ea65873|- **A/B**：在 A 和 B 两套设置之间切换以作比较；未在播放的那套会保留。
d08e5e36|- **分析器**：曲线后面的频谱：播放头处的轨道在 Charon 之前、之后、两者，或关闭。
7ea7f920|- **钟形**：钟形（峰值）：提升或衰减其频率附近的区域。
b888567c|- **增强**：频段 1 的提升（+）或衰减（−），±24 dB：钟形、搁架和倾斜。通滤波和陷波没有此项。
130ed3fc|- **BP**：带通：只保留其频率附近的区域。
58b4c046|- **复制**：把正在听的设置复制到另一套（A 到 B，或 B 到 A）。
c1ce2ef9|- **频率**：频段 1 的频率，20 Hz 到 20 kHz：钟形、陷波或带通的中心；搁架或通滤波的转折点。
eb6e7153|- **HI**：高频搁架：提升或衰减其频率以上的所有内容。
ac8019b3|- **高通**：高通：去除其频率以下的内容（每八度 12 到 48 dB）。
0024387f|- **LO**：低频搁架：提升或衰减其频率以下的所有内容。
fcb3ef9b|- **低通**：低通：去除其频率以上的内容（每八度 12 到 48 dB）。
1b200a7a|- **模式**：立体声：每个频段作用于两个声道。左/右：按声道分频段。Mid/Side：频段作用于中间（L+R）或两侧（L−R）。
06c0cb80|- **陷波**：陷波：去除一段很窄的区域（嗡声、哨声、共振）。
fda7999e|- **开**：频段 1 开或关；关闭时不起作用（设置保留）。
3b674b71|- **输出**：频段之后的电平，±24 dB：用来让处理前后的响度一致（A/B 凭耳朵而非音量比较）。
6ac9b22a|- **PK**：钟形（峰值）：提升或衰减其频率附近的区域。
54889451|- **预设**：起点（人声、低切、空气感、去嗡陷波、M/S…）和你保存的预设。
4324a72f|- **Q**：频段 1 的宽度，0.1 到 18：低 = 宽而平缓，高 = 窄（钟形、陷波）；对通滤波，超过 0.71 会出现共振峰。
1270783e|- **重置**：所有频段恢复默认（平直），立体声模式，输出 0 dB。
e55dc738|- **保存**：把正在听的设置保存为本会话的预设（新建，或替换你的某个预设）。
d543855b|- **侧**：在 左/右 或 Mid/Side 模式下：频段 1 作用于两侧、只作用于左（或 Mid），或只作用于右（或 Side）。
9b0e5165|- **斜率**：频段 1 作为高通或低通时的陡度：每八度 12、24、36 或 48 dB。
db0d9234|- **独奏**：单独听一个频段（其区域以带通呈现，或通滤波本身），以找出要切掉什么。处理 时会忽略它。
e73de0f2|- **倾斜**：倾斜：以其频率为轴转动整个频谱，使声音更亮或更暗。
88310cc6|- **类型**：频段 1 的形状：钟形、低频或高频搁架、高通或低通、带通、陷波或倾斜（以其频率为轴倾斜整个频谱）。
12d13631|## Wagner
7d7953cc|混响：房间类（房间、大厅、板式、腔室、大教堂、环境）或用脉冲响应 WAV 进行卷积。
cb711ddd|### 空间
f1048ced|模式、房间、衰减、大小、预延迟、扩散、调制、宽度和混合。
ff1a3101|### 颜色
eb8d9db3|早期反射、低频和高频衰减、阻尼、闪避、冻结和反转。
988f014b|### 脉冲响应
96a7827a|卷积：导入脉冲响应 WAV，修剪、标准化或反转它。
"""

    private const val MANUAL_ZH_2 = """
d43aa4c2|- **阻尼**：高频吸收，0 到 0.95：越高墙面越暗、越柔软。
297cc61b|- **扩散**：早期声音的扩散，0 到 1：低 = 清晰分开的回声，高 = 平滑的混响铺底。
b98bba25|- **闪避**：干声响亮时降低混响，在间隙中让它展开：词句和起音更清晰。
b374f9ff|- **早期反射**：早期反射与后期混响的比例：0 = 只有尾音，1 = 只有最初的反射（距离感、房间的墙壁）。
d71ea7fd|- **冻结**：把混响原样无限保持；之后进入的声音不再进入。从任意时刻生成一个铺底。
28afa8a6|- **高频衰减**：高频相对于衰减时间的持续长度：低于 ×1 时尾音在消失过程中变暗（3 kHz 以上），就像真实房间。
a29d4aa0|- **导入**：选择一个 WAV 作为脉冲响应（复制到项目中）；模式切换为卷积。
d8a1bc3c|- **脉冲响应长度**：只使用脉冲响应的这么长（off = 全部，最长 20 秒）：尾音更短。
16321f9f|- **脉冲响应反转**：倒放脉冲响应：空间逐渐涌起，而不是消逝。
ce385702|- **脉冲响应起点**：跳过脉冲响应的开头（之前的静音，或直达声）。
876cbbac|- **低频衰减**：低频相对于衰减时间的持续长度：×2 = 200 Hz 以下延长一倍（温暖），×0.5 = 缩短一半（紧实）。
4477999c|- **混合**：干声与湿声的平衡，0 到 1。
d722ada8|- **调制**：延迟线的缓慢调制，0 到 1：去除金属般的振鸣，增加类似合唱的微光。
bc8b994d|- **模式**：算法（各种房间）或卷积：用脉冲响应 WAV 重现真实空间或设备的声音。
2a40904c|- **标准化**：把脉冲响应调整到标准能量，使其响度不取决于录制方式。
bc43655e|- **预延迟**：混响开始前的间隔，0 到 250 毫秒（把干声和房间声分开）。
d344e049|- **反转**：反向混响（仅限处理）：尾音在每个声音之前涌起，而不是跟在后面。
c06ba83c|- **房间**：房间：它的延迟和早期反射。选择房间也会设置它建议的衰减、大小、预延迟等。
b28737a7|- **RT60**：衰减时间：混响下降 60 dB 所需的秒数，0.1 到 30 秒。
2ad85713|- **大小**：房间大小，0.3 到 3：缩放延迟长度（越大越宽敞，回声密度越慢）。
a1f2aac5|- **尾音**：输入之后额外加的时间，让混响自然消失，0 到 30 秒。
2c530e2a|- **宽度**：混响的立体声宽度，0（单声道）到 1。
0e999bf6|## Heisenberg
c8b50b95|延迟与失真合一：每次重复都可滤波和移调的回声，外加饱和、波形折叠和降位。
50995c7c|### 延迟
9fe26897|回声：时间（自由或同步速度）、各侧反馈、混合、乒乓、抽头。
1af9ee07|### 循环
bbe30979|每次重复会发生什么：滤波、音高、饱和、摇晃；冻结；尾音。
3ada231e|### 失真
c81e36fa|失真：形状、驱动、混合、电平、降位器，以及 2x/4x 过采样。
bd2639d6|- **位**：降位器的分辨率，1 到 16 位（越少越粗糙）。
9af4f2f3|- **BPM**：同步延迟所跟随的速度（会话速度，运行时设定）。
ef742271|- **驱动**：信号被推入曲线的力度，0 到 1。
94d434b2|- **反馈驱动**：反馈回路内的饱和：每次重复都更脏、更圆润一点。
ede45d0a|- **反馈高频**：回声回路中的高通滤波（20 Hz 到 2 kHz，20 Hz 时为 'off'）：每次重复都更薄。
ce26c5f2|- **反馈低频**：回声回路中的低通滤波（200 Hz 到 20 kHz，20 kHz 时为 'off'）：每次重复都更暗。
90c60836|- **反馈**：每个回声返回的量：0 = 只有一次回声，0.95 = 非常长的拖尾。
09fad644|- **右反馈**：联动 关闭时右侧的反馈：一侧重复得更久。
a6b738fc|- **律动**：配合 同步：普通、附点（×1.5）或三连音（×2/3）。
16ef66a7|- **冻结**：保持延迟中的内容并无限重复；输入不再进入。
4f9110bc|- **电平**：失真后的输出电平，-24 到 +12 dB。
e22c0879|- **联动**：开：两侧都按 反馈 重复。关：右侧有自己的量（右反馈）。
4d61c835|- **混合**：干声与回声的平衡，0 到 1。
cfb0abd0|- **调制深度**：让延迟时间最多摇晃这么多：类似合唱或磁带的重复。
f71ba03c|- **调制速率**：调制深度 摇晃时间的快慢。
cbd78e06|- **顺序**：失真在延迟之前（pre）还是之后（post）。
5574ee19|- **乒乓**：乒乓：回声在左右之间交替。
91e583fd|- **质量**：以 2 倍或 4 倍采样率运行失真：HARD 和 FOLD 不再产生刺耳的混叠。CPU 占用略增。
c5ee89b6|- **速率**：降位器的采样保持，1 到 64（越高有效采样率越低）。
346c8aa1|- **形状**：失真曲线：软削波、硬削波、不对称、波形折叠或降位。尚无过采样：硬削波、折叠和降位会产生混叠。
2d4f039f|- **移位**：每次重复都会再次应用的移调，-12 到 +12 半音（上升或下降的螺旋）。
b6a31242|- **同步**：按会话速度以音符时值设定延迟（1/4 = 一拍）。自由：时间 以毫秒计。
e2e63e62|- **尾音**：输入之后额外加的时间，让回声自然消失，0 到 10 秒。
36ccd732|- **抽头**：1 到 4 个回声在时间内均匀分布，左右交替，越后越响：形成节奏型。
d344d8cb|- **时间**：回声之间的时间，1 到 2000 毫秒。
ff74207b|## Guglielmo
acc79453|噪声与持续音生成器（无需音频）：共振滤波器组、一堵微型振荡器墙、混沌与反馈。
63c64c93|### 滤波器组
1133c353|共振滤波器组：噪声在根音的泛音上鸣响。
a8531c1f|### 墙
b25014da|一堵在谐波周围略微失谐的振荡器墙。
224a6e30|### 混沌（高级）
40d5637c|音高的混沌运动（Lorenz、Rössler、Hénon、逻辑斯谛）、随机游走、反馈回路。
0825730f|### 敲击
007cc859|在持续音之上敲击的弦、钟或金属棒：用什么敲、多频繁、余响多长。
145e870c|### 输出
384b4e44|结果的时长、立体声宽度、电平、淡入淡出和种子。
e329438f|- **明亮**：更明亮：高次泛音持续更久、更响。
16dfc229|- **混沌**：洛伦兹吸引子弯曲音高的程度，0 到 1（最多约 ±3 半音）。
273f7de3|- **颜色**：该噪声的颜色，0 = 白噪声（明亮）到 1 = 棕噪声（暗）。
e4950aa4|- **颜色**：噪声的颜色：白（平直）、粉（−3 dB/倍频程）、棕（−6）、蓝（+3）、紫（+6）；Blend = 与以前一样按 颜色 混合。
ae795fb4|- **数量**：墙中微型振荡器的数量，0 到 128。
1a1e99f4|- **激励器**：用什么激发它们：拨弦（清脆）、噪声脉冲（气声）或槌（柔和）。
fd798f77|- **淡变**：淡入和淡出，以秒计。
1cb5fbe4|- **反馈**：会饱和的交叉反馈回路，0 到 1：增加啸叫和粗粝感。
c4778422|- **击打**：大约每秒多少次敲击（随机间隔）。
6fb09a89|- **时长**：结果的时长（秒）。
3d8b4138|- **电平**：微型振荡器墙的电平，0 到 1。
98af5eb2|- **模式**：根音有多少个泛音鸣响，1 到 16。
b0afe9de|- **噪声**：激发滤波器组的噪声电平，0 到 1。
30c4eda2|- **Q**：滤波器组的共振，5 到 1000：越高音色越纯、越像口哨。
cf43b9fa|- **速率**：混沌运动的速度，0.01 到 10（1 = 自然速度）。
4fd8da1b|- **原始噪声**：把有色噪声直接送到输出（而不只是经过共振滤波器组）。
3ba53cab|- **余响**：每次敲击的余响时长，以秒计（至 −60 dB）。
6c764736|- **主音**：持续音的基频，20 到 2000 Hz。
bbc4c41d|- **扩展**：墙中振荡器的失谐量，最多这么多音分（拍音、厚度）。
61a0c4b5|- **拉伸**：非谐性，0 到 1：0 = 纯谐波，越高泛音越被拉伸，像钟声一样。
e5f6edb1|- **敲击**：持续音之上的敲击共振体：拨弦、钟或金属棒，在 主音 及其谐波上。
a9464042|- **敲击电平**：敲击的电平。
6765b6fa|- **系统**：弯曲滤波器组的混沌系统：Lorenz、Rössler（缓慢的螺旋）、Hénon 或逻辑斯谛映射（跳跃感更强）。
8a8fa2e8|- **随机游走**：每个泛音以缓慢的随机游走（布朗运动）漂移，最多 ±2 半音：鲜活而不稳定的持续音。
837c4aa7|- **宽度**：立体声宽度，0 到 1。
c825dbc0|## Velazquez
7b9b29e1|把图片变成声音（无需音频）。四种模式把光线、颜色和对比度读作音高、响度、节奏和空间。
273ed8b8|### 图片
5fec040f|图片的读取方式：模式、方向、时长、亮度响应和种子。
3ae2c786|### 映射（高级）
05f777d3|图片的哪种特征驱动响度、声像、事件和颜色权重；读取得多精细。
9925d516|### 颗粒
dac6fa5b|GRAIN 模式：由图片塑造的颗粒云。
f81f0dd5|### 步进
cbc9f841|STEP 模式：把图片当作步进音序器。
0d5f8363|### 和声
9d7fd12a|HARMONY 模式：在图片上移动的窗口中的颜色，作为和弦。
517f9dbc|### 音高（高级）
10fe3723|音高轴：最低和最高频率、行数、轴类型、主音和八度。
85643135|### 声音（高级）
3b1c84f0|立体声宽度、谐波、电平和淡入淡出。
58ad589c|- **轴**：LOG：行与行之间是相等的音乐音程。LIN：以 Hz 等距。
77536ced|- **BPM**：步进的速度。
1db4b36d|- **颜色来自**：决定 GRAIN 的颗粒长度、STEP 的音符长度和 HARMONY 的权重的因素：与以前一样为饱和度。
30cb2d6c|- **密度**：明亮的一列每秒可用的颗粒量。
c9a388c2|- **失谐**：每个音符两个振荡器之间的失谐，以音分计（合唱效果）。
f77690be|- **边缘**：局部对比度（边缘、纹理）增加颗粒的程度，0 到 4。
25c64807|- **事件来自**：GRAIN：除电平外还有什么会增加颗粒：与以前一样为边缘，或其他特征。
92244f64|- **伽马**：亮度响应，0.25 到 4：大于 1 时只有最亮的部分发声，小于 1 时中间调也会出现。
ced0809a|- **门限**：一个格子演奏音符所需的亮度，0 到 1。
ac288222|- **滑音**：和弦变化的平滑程度，以秒计。
ebcc451c|- **颗粒**：颗粒的基本长度（毫秒）；鲜艳的颜色让颗粒更短，灰色让颗粒更长。
76351688|- **高频**：最高音（最上面一行），Hz。
50e8ba1f|- **人性化**：每个音符随机的时间偏移，最多 10 毫秒。
21a22ba8|- **反相**：暗处变响，亮处变为静音。
c9a8204b|- **抖动**：每个颗粒随机的失谐，以音分计。
c740048f|- **时长**：结果的时长，1 到 300 秒；图片会被拉伸到这个时长（STEP 会重复其图案）。
82cb99da|- **电平**：输出电平（dB）。
5ba71719|- **电平来自**：图片的哪种特征决定响度（以及 STEP 的音符）：与以前一样为亮度，或颜色、边缘…
ddb566b8|- **低频**：最低音（最下面一行），Hz。
e50d1635|- **模式**：SPECTRAL：图片作为频谱图。GRAIN：颗粒云。STEP：步进音序器。HARMONY：颜色作为和弦。
11f7e904|- **八度**：STEP 和 HARMONY 的音域（八度），1 到 6。
5661605d|- **声像来自**：决定每个声音左右位置的因素：模式默认值（颜色；STEP：音高）、亮度、冷暖（红−蓝）…
231245be|- **每拍**：每拍的步数：4 = 十六分音符。
fae1557a|- **分辨率**：从图片读取多少个时间列：越少越平滑、越粗糙；auto = 按模式决定。
8dfeb6d0|- **主音**：STEP 和 HARMONY 的主音，Hz。
34108387|- **行**：图片被分成多少个音高行，4 到 128。
ced7315e|- **音阶**：各行对应的音：半音阶、大调、小调、五声音阶或全音阶。
20cb490b|- **扫描**：时间的读取方向：从左到右、从右到左、从上到下或从下到上。
890476f9|- **步数**：图片被切成多少列（步），2 到 64。
b605578c|- **摇摆**：把每第二步延迟一步的这个比例。
fcef6e66|- **音色**：在纯正弦波上加入第 2 和第 3 谐波，0 到 1。
a2553d94|- **复音数**：和弦中同时发声的音数，1 到 12。
bfc3ecfe|- **宽度**：颜色在立体声中展开声音的程度，0（单声道）到 1。
2110a1d9|- **窗口**：在图片上移动的窗口宽度，以图片宽度的比例表示。
b73401aa|## Field
f97e7480|由种子生成的数学场，可听可看（无需音频）：自由滑动，或跟随速度落在网格上。
b9f699bf|### FIELD
2d48039d|种子、场的类型、读取它的音色以及电平。
d4326bac|### 时间
e8e12993|自由（以秒计的时长）或跟随速度：小节、步进、速度和拍号。
0c6cb846|- **小节**：跟随速度：持续多少小节，1 到 256。
13efc23f|- **拍**：跟随速度：每小节拍数，1 到 32；0 = 项目的拍号。
0f0185ba|- **BPM**：跟随速度：每分钟拍数，20 到 400；project = 项目速度。
6706bb02|- **系列**：场的类型：种子自身的类型，或分形、螺旋、网格、干涉、混沌、混合。
ee3c57d4|- **时长**：自由：时长，1 到 600 秒；seed's = 种子自身的时长（30 到 180 秒）。
d32dcd46|- **电平**：结果的输出电平，dB。
c8439ccd|- **步进**：跟随速度：平滑，或按四分音符、八分音符、八分三连音或十六分音符读取并敲击。
62460b60|- **时间**：自由：持续 时长 并平滑滑动。速度：按速度持续 小节 并落在网格上。
785e948d|- **声部**：谐波：一个声部及其谐波。合奏：基音、泛音、次低音和颗粒噪声。或种子自身的。
d3f92695|## Biology
452f97eb|在所选轨道上培育一个声音生命体：会聆听轨道的颗粒、共鸣生物和回声云。
1802b539|### 生长
f2c53956|生命体的多少、其下保留多少原声，以及种子。
137c3b76|### 进程
abe9d7ee|它在音频开头和结尾的强度，以及两者之间的曲线。
ce7e9b78|- **结尾**：它在音频结尾的强度，0 到 1。
37284a0c|- **开头**：生命体在音频开头的强度，0 到 1。
fda72352|- **曲线**：它如何从一个强度过渡到另一个：小于 1 变化较早，大于 1 变化较晚。
07e576ee|- **密度**：生命体生长的多少：颗粒、生物和回声，0 到 1。
8af6f116|- **原始**：生命体下面保留多少原始音频，0 到 1。
99d754f6|## Slicer
012c1571|把所选轨道切成片段（等分、按起音、按静音、按速度网格或手动），编辑并重新排列。轨道本身不会被修改。
1d447e68|### 剪切
fb60add2|切点的位置、分割数，以及片段如何重新排序和反转。
dfada442|### 切片
0be41e4c|一次处理一个切片（在波形上点它）：电平、静音、翻转、删除、重复；把所有切片导出为文件。
e1923543|### 拼接点
5b68f7a0|切片如何拼接：交叉淡化及其曲线、微淡化、间隙，以及是否保留静音切片。
3619f281|### 空间（高级）
331ef3a3|切片之间的随机静音，以及与下一片重叠、同时发声的切片。
b1dcea1d|### 变化（高级）
75a64999|为部分切片随机改变音高（按半音，保持时长）和速度（保持音高）。
cfda0965|- **清除**：清除所有针对单个切片的编辑（电平、静音、翻转、删除、重复）。
b8145ccc|- **清除切点**：清除所有手动切点（MANUAL 模式下整条轨道变为一个切片）。
a3d44b61|- **删除**：此切片不会出现在结果和导出中。
dd12c599|- **分割**：每个切片再等分为这么多份（1 = 保持原样）：从击打中做出滚奏和断续效果。
56afec1e|- **导出**：把每个切片按顺序保存为单独的 WAV，放到你选择的文件夹中，带上其电平和翻转设置；未改动的切片保持原样。
338ee30c|- **翻转**：此切片总是倒放（无论 反转 的随机结果如何）。
942679ca|- **间隙**：切片之间插入的静音，0 到 2000 毫秒（有间隙时，交叉淡变会变成淡入/淡出）。
2aee53ed|- **网格**：GRID：从音频开头起，按会话速度每一步一个切片（小节或拍的细分）。
c59e93fc|- **电平**：此切片的电平，−48 到 +12 dB。
bc5de88a|- **微淡变**：在每个切片边缘加一个短淡变（导出的切片也有）：硬切处不会有咔嗒声（0 = 原始采样）。
948ed872|- **最短静音**：SILENCE：分隔两个声音所需的最短安静段；更短的停顿留在切片内部。
e44e62de|- **模式**：切点的位置：等分、按起音、围绕静音、按速度网格，或手动（长按波形）。
bf1ed057|- **静音**：此切片保留位置，但不发声。
48f4a0f8|- **顺序**：ORIG 保持顺序，SHUFFLE 打乱（按种子），BACKWARD 从最后一片倒着播放到第一片。
345cbeef|- **重叠**：切片与下一片重叠的概率：下一片在这一片结束前开始，两者同时发声。
c6297f46|- **重叠长度**：两个切片同时发声的时长，1 到 4000 毫秒。
2ce30cf1|- **重叠上限**：重叠最多可覆盖较短切片的比例，5% 到 100%，以免短切片被吞没。
7d66492c|- **音高**：切片被移调的概率（保持时长）。
3fdfa7be|- **音高上限**：最大移调量，以半音计（-24 到 +24）。被选中的切片会得到下限与上限之间的整数半音。
1c6a124c|- **音高下限**：最小移调量，以半音计（-24 到 +24）。
f271adf9|- **重复**：此切片额外连续播放这么多次（在任何重排之前）。
ab4f60c7|- **反转**：每个切片倒放的概率。
ea02fffc|- **灵敏**：ONSETS：多小的起音仍会产生切点。低 = 只有强击打，高 = 每个细小变化。
7f24648d|- **形状**：交叉淡变曲线：等功率（默认）、线性或 S 曲线（两者都会保持延续素材的电平）。
61bdcf53|- **静音长度**：这些静音的长度，1 到 4000 毫秒。
292c0c1a|- **静音变化**：每段静音被随机缩短的程度：0% = 总是 静音长度，100% = 从 0 到该长度之间任意值。
0729dd2b|- **静音**：每个切片之后出现静音的概率（在 间隙 之外）。
3a3a8396|- **静音**：KEEP 保留所有切片，DROP 去掉比 阈值 更安静的切片。
da251869|- **大小变化**：切片长度的差异：0% = 等长，100% = 最多相差 ±90%。
40506122|- **切片**：正在编辑的切片，按其在切分中的编号（也可在波形上点它）。
346c0243|- **切片**：轨道被切成多少片，2 到 512。
c46dfd58|- **速度**：切片变快或变慢播放的概率（保持音高）。
d98957f3|- **速度量**：速度可变化的范围：50% = 0.5x 到 2x，100% = 0.25x 到 4x。
a35dff0f|- **速度**：网格 所遵循的会话速度和拍号（在项目设置中修改）。
990271e7|- **阈值**：低于此电平的切片视为静音，以 dB RMS 计。
8065aec6|- **交叉淡变**：每个拼接点的等功率交叉淡变，0 到 200 毫秒（0 = 硬切）。
07a8d3ab|## Merge
8014c9b7|把最多七条轨道逐片合并成一个新声音：A 是所选轨道，B 到 G 在这里选择。它是一串切片的连接，而不是叠加。
e2ed784f|### 音源
09be1dec|A 和 B、B 的比例、每个切成多少片、多少段；添加 可加入更多轨道。
f81b4214|### 混合
c617530f|一次一个音源（SRC）：其电平、位置和发声概率；C 到 G 还有轨道、权重和切片数。
172a4f7f|### 顺序
cfdc2070|音源如何交替、打乱和反转。
9f28b782|### 过渡
0a415931|交叉淡变及其曲线、间隙、每段的包络，以及结果的时长。
f48940b1|- **A**：音源 A：所选轨道（选择另一条轨道即可更换）。
86cded13|- **添加**：把另一条有音频的轨道加为音源（C、D…总共最多七个），并在 混合 中显示。
5d01f746|- **B**：音源 B：点按可在其他有音频的轨道之间切换。
c137a9ca|- **B 的比例**：取自 B 的片段比例：0% = 只有 A，100% = 只有 B。
395466f5|- **概率**：此音源每个片段发声的概率；其余片段保留位置但静音。
58107a2e|- **概率 A**：A 的每个片段发声的概率；其余保留位置但静音（按种子）：破碎、稀疏的图案。
4007c862|- **概率 B**：B 的每个片段发声的概率；其余保留位置但静音（按种子）。
376138bd|- **包络深度**：包络 下凹的深度：100% 从静音开始，50% 只降到一半。
93d5a5f8|- **包络**：每段在其时长内的电平：平直、渐强、渐弱或拱形。塑造每一次过渡。
a9a3d8d1|- **间隙**：片段之间的静音，0 到 2000 毫秒。
1a30f469|- **电平**：此音源在结果中的电平。
9b1e7eb2|- **电平 A**：A 在结果中的电平（仅限其片段）。
18aee86e|- **电平 B**：B 在结果中的电平（仅限其片段）。
fca61a14|- **声像**：此音源片段的左右位置（立体声结果）。
f58f2f06|- **声像 A**：A 的片段的左右位置（立体声结果）。
5c2af51f|- **声像 B**：B 的片段的左右位置（立体声结果）。
c734c87c|- **样式**：ALT 均匀交替 A 和 B，RANDOM 随机挑选，A>B 让 A 在前，B>A 让 B 在前。
9505ce63|- **片段数**：结果包含多少片，2 到 1024（必要时音源会重复）。
df5e9029|- **移除**：把此音源移出合并（轨道本身不受影响）。
cc227749|- **反转**：每段倒放的概率。
0bac5bc9|- **形状**：片段之间的交叉淡变曲线：等功率（默认）、线性或 S 曲线。
b439c87b|- **随机排序**：NONE 保持各音源的顺序，EACH 分别打乱每个音源，ALL 把所有片段一起打乱。
aef422da|- **大小变化**：每个音源内部切片长度的差异。
a9ec92d7|- **切片**：此音源被切成多少片。
5161ebeb|- **切片 A**：A 被切成多少片，2 到 256。
36b43c56|- **切片 B**：B 被切成多少片，2 到 256。
b3bb8332|- **音源**：混合 显示哪个音源：点按依次切换 A、B、C…
36523a24|- **同步**：FREE：按 片段数 生成。A、LONGEST、SHORTEST：与该音源一样长；不断添加片段直到达到这个长度。
f1e38932|- **音轨**：此音源读取的轨道：点按切换到下一个有音频的空闲轨道。
088f559b|- **权重**：此音源被使用的频率，与 A（1 − B 的比例）和 B（B 的比例）同一尺度。
fb1ad0dd|- **交叉淡变**：每个拼接点的等功率交叉淡变，0 到 200 毫秒。
280284ab|## Twilight
81976f84|对所选轨道进行精确编辑和修复。在时间线上选择（长按并拖动）；处理 会应用所选操作。
3a932df3|### 编辑
1e5d292a|选择、剪贴板、编排和粘贴，全部作用于区段：精确到采样，可立即撤销。
78e910f4|### 电平
f64eaf25|增益、标准化、淡入淡出（含时长和曲线）、包络、直流、软削波、测量。
59c74c70|### 动态
c185f361|作用于选区的门限、扩展器、压缩器和真峰值限制器。
766351cd|保持音高改速度、保持时长改音高、磁带变速、适配到指定时长、从一个 BPM 到另一个 BPM。
b7673242|### 修复
051f73e4|降噪、去嗡声、去咔嗒声、去爆音、修复削波、去隆隆声、人声清理和静音处理。
8ebd98d4|### 分析
c4542c26|时间线如何显示轨道（波形、频谱图、频谱）、测量以及前后对比图。
d3a2f91f|### 通道（高级）
08260f36|左右互换、单声道、只用一侧、极性、平衡、拆分到轨道、单声道和立体声文件。
aed0fcd5|### 标记（高级）
186fdd67|标记点：添加、跳转、移除；在音频中找到的起音和节拍。
46a941d1|### 历史（高级）
324c99dd|所有可撤销的步骤，最新的在前：可以回到其中任何一步。
9ef08406|- **+ 标记**：在播放头处添加一个标记。
cb2489db|- **全部**：选中整条轨道。
47192ed9|- **分析**：选区的平均频谱及其最强频率（在频谱视图中显示）。
0b76c88d|- **起音点**：在选区（或轨道）中找到的每个起音处放一个标记。
76e7057a|- **B/A 图**：显示或隐藏时间线右下角的小型前后对比图。
c7e0871d|- **返回**：回到这一步之前（这一步及其之后的都会被撤销）。
2a8cf5ab|- **拍**：测量音频的速度，标记节拍，并把速度填入 BPM → BPM 的 FROM。
9c6f705d|- **通道**：渲染操作和极性作用的通道：两侧、仅左或仅右。
1957a6c0|- **清除**：取消选区。
be000995|- **清除包络**：移除选区所涉及区段的音量包络。
af93c694|- **清除标记**：移除所有标记。
de1666da|- **复制**：把选区放入剪贴板（不复制音频：区段指向同样的文件）。
1983cd56|- **裁切**：整条轨道只保留选区。
922b0430|- **剪切**：移除选区并放入剪贴板。
9acd70b5|- **删除标记**：移除离播放头最近的标记。
08f78cfe|- **删除**：移除选区；开启波纹编辑时，后面的内容会补上空隙。
64ec1be3|- **复制**：在选区后紧接着放一个副本。
a77fa3dc|- **边缘输入**：把离播放头最近的区段起点移到播放头处。
b87265d6|- **边缘输出**：把离播放头最近的区段终点移到播放头处。
4b21179f|- **结束**：选区终点（秒）：直接输入，或以 10 毫秒步进微调。
b1817674|- **遗忘**：忘掉噪声样本；降噪会改为从最安静的段落估计噪声。
58d190ed|- **插入**：在选区开头插入与选区等长的静音。
68a72baa|- **拼接**：拼接首尾相连的区段；其余的渲染成一个文件。
78f63a8d|- **仅左**：两侧都用左声道。
d1e29a94|- **学习**：从选区学习噪声样本：请选择一段只有噪声的停顿。
f9762bf0|- **时长**：选区的时长（秒）（起点不变）。
f7318fd0|- **循环**：把循环标记放在选区上并开启循环。
13f6051f|- **标记**：按 静音 设置找到的每处静音放一个标记。
0148eb7b|- **标记 ▶**：把播放头移到下一个标记。
7de776f9|- **匹配**：A/B 以结果的响度播放原声（公平比较），或按原样播放。
802ce5bb|- **测量**：选区的峰值、真峰值、RMS、直流、响度（LUFS）和削波采样数。
15c7e801|- **单声道**：左右平均后送到两侧。
95147768|- **移动**：把选区移到播放头处。
bc4090b1|- **正常**：保持录音时的声道。
bca076d5|- **粘贴**：粘贴到选区起点或播放头处；方式由 粘贴 操作决定（插入、覆盖、混合）。
7e5d1c72|- **极性**：在 通道 所选的声道上反转选区的极性。
62160bb5|- **仅右**：两侧都用右声道。
3f436a45|- **重做**：重做刚刚撤销的步骤。
8c39b94b|- **区段**：选中播放头下的区段。
4f87c8c0|- **移除**：移除静音（后面的内容前移）。
f4823e01|- **反转**：精确地倒放选区。
903fa46b|- **波纹编辑**：开：删除或插入会移动后面的内容。关：其余内容保持原位。
a3679c5a|- **缩短**：把每段静音缩短到要保留的长度。
5daf9a3c|- **静音**：把选区变为静音；内容不移动。
b0b5ea91|- **分割**：在播放头处切开区段。
ba6e2f67|- **拆分通道**：把左右声道放到两条新轨道上。
4959ba09|- **开始**：选区起点（秒）：直接输入，或以 10 毫秒步进微调。
e24d10db|- **交换**：交换选区的左右声道。
f6b7dc8a|- **S–E**：选中走带控制的起点和终点标记之间的范围。
15dc9404|- **修剪**：把选区涉及的区段修剪到选区。
7474c77c|- **撤销**：撤销上一步。
b4300238|- **视图**：时间线如何显示所选轨道：波形、频谱图或选区的频谱。
4bfd20d6|- **◀ 标记**：把播放头移到上一个标记。
cfbf9dd0|## Sapphire
9da32d11|在这条 Sapphire 轨道上作曲：模块化乐器或 SoundFont，用键盘、MIDI、音序器或音轨编辑器演奏；处理 进行渲染。
884b1d48|### 歌曲
e3b71941|音轨编辑器中的歌曲：乐器（模块化连线或 SoundFont 预设）、通道、每拍行数、速度。
930ce133|### 样式
859dca45|音轨编辑器中显示的样式、其长度、新建或克隆的样式，以及播放顺序。
86716541|### 机架
91179cd2|连线中的模块。点两下即可连接：先点一个输出，再点一个亮起的输入。点模块名称可查看其控件。
27be08ed|### 连线（高级）
83ca60a7|所有连接，从输出到输入；✕ 移除一条。'late' 连线会晚一个子块闭合回路。
05f884dc|### 声部
5a682abd|音符如何成为声部：单音、连奏或复音、齐奏、失谐、立体声展开、滑音。
0f28b705|### 键盘
d0d57c70|用多个手指演奏；录音 会保留走带运行时弹奏的音符。
00284ad1|### 音色
c550416c|新乐器、四个示例，以及保存在会话中的预设。
ba44861c|- **琶音**：通道的琶音器：关、上行、下行、上下行、顺序（按弹奏顺序）、随机、和弦。按住的音符会在 琶音速率 的网格上形成图案。
c2b912fe|- **琶音门限**：每个琶音音符的时长，以其步长的比例表示。
0306e3ef|- **琶音锁定**：开：松开琴键后最后一个和弦继续演奏，直到弹下新的和弦。
648dab0c|- **琶音八度**：琶音上行的八度数（1 到 4）。
0ef03fe0|- **琶音速率**：每个琶音步的长度：1/4、1/8、1/16、1/32 或三连音。
9d73f9fa|- **琶音摇摆**：每第二步延后，最多半步。
366d499a|- **起音**：音符达到最大电平所需的时间。
43aa86a7|- **贝斯**：示例：单音贝斯，锯齿波和次低音经过带包络的梯形滤波器，连奏滑音。
bd3fdac7|- **拍**：正在编辑的样式长度，以拍计。
97dbb69c|- **通道**：通道 页面设置的通道（音轨编辑器光标所在通道）。
ddff89ed|- **通道**：音轨编辑器的通道数（7 到 16）；每个通道一次演奏一个音符，使用其音符指定的乐器。
ef23c5b6|- **和弦**：开：输入音符后光标不移动，接下来的音符组成和弦。
0e2e1e07|- **克隆**：把当前样式的副本加入歌曲（并加到顺序末尾）。
6d21c644|- **截止频率**：滤波器开始起作用的位置。
abb961be|- **衰减**：之后降到 延音 所需的时间。
164a7048|- **延迟**：把音符在所在行内往后移。
e59e5ed2|- **失谐**：齐奏声部失谐的程度，以音分计（外侧声部）。
932fcb78|- **持续音**：示例：低音锯齿波、五度和粉红噪声经过缓慢变化的共振梯形滤波器；按住一个键。
67c73b4c|- **丢弃**：移除正在编辑的样式（及其在编排中的片段）。
0f3b2df9|- **包络量**：滤波包络把截止频率打开（或关闭）多少个八度。
45570afe|- **包络**：SoundFont 模块的包络：文件自带的，或自定义（为所有音符设置 起音、衰减、延音、释放，以预设自身的值为起点）。
61e03f17|- **淡入**：在保留部分开头加淡入，避免咔嗒声。
ba288975|- **淡出**：在保留部分末尾加淡出。
cb6f7547|- **滤波器**：SoundFont 模块的滤波器：关、低通、高通、带通或陷波，由 截止频率 和 共振 塑形。
8e764f2f|- **微调**：以音分计的微调：作用于所选音符，或某一层或某个 SoundFont 模块的整体声音。
c0c24c1a|- **FX 1**：通道的第一个效果（Charon EQ、Heisenberg、Wagner、压缩器、门限、限制器），使用默认设置；点按可更换。
d12007e9|- **FX 1 MIX**：从干声通道（0 %）到只有效果（100 %）。
6c09df61|- **FX 2**：通道的第二个效果，位于第一个之后。
20f5b88d|- **FX 2 MIX**：从干声通道（0 %）到只有效果（100 %）。
9e60daed|- **编辑效果**：下面的滑块调整通道两个效果中的哪一个。
3a179e08|- **效果混合**：从干声通道（0 %）到只有效果（100 %）。
30a642c8|- **增益**：采样自身的增益，以 dB 计（标准化 会把它设为让保留部分峰值达到 0 dB）。
fd914c5f|- **门限**：音符在其时长中发声的比例（其余为静音，直到下一个音符）。
c6077d26|- **滑音**：滑音（portamento）：音高移到新音符所需的时间。
7118b304|- **乐器**：所选音符所用的乐器。
e476dae5|- **键盘跟随**：截止频率跟随所弹琴键的程度。
f91e4373|- **连奏滑音**：开：只在按住的音符到下一个音符之间滑音。关：每个音符都滑音。
1c8c05c2|- **时长**：所选音符的时长，以行计。
caadb1b2|- **电平**：某一层或某个 SoundFont 模块的电平，以 dB 计。
57d8e17d|- **循环淡变**：从循环结尾到开头的交叉淡变，避免循环时出现咔嗒声。
9e258c13|- **MIDI**：已连接的 MIDI 设备（USB 或蓝牙）：它们的音符演奏所选的乐器轨道。
80e77958|- **模式**：mono：单音，每个音都重新触发；legato：单音，按住的音符滑音而不重新触发；poly：每个音符一个声部。
75db9429|- **新建**：音色：把空轨道变成乐器，或重新载入基础音色。样式：向歌曲添加一个空样式。
160477b4|- **新长度**：输入的音符时长，以行计。
c3271ab3|- **音符**：录在轨道上的音符：随走带播放，并包含在 处理 和导出中；点按可清除。
f0cc32d7|- **八度**：键盘最低的 C。
74a31536|- **铺底**：示例：复音铺底，每个声部两个锯齿波，齐奏 2，缓慢的滤波 LFO，长包络。
d936304f|- **声像**：左或右（在 SoundFont 模块上，会叠加到每个采样自身的位置）。
734f5aa5|- **紧急停止**：让所有乐器静音（音符卡住时）。
ac882857|- **样式**：在音轨编辑器中显示和编辑的样式。
5e0ecc73|- **踏板**：光标所在通道的延音踏板：踩下、抬起、无。踩下时，音符结束会等待踏板。
75a7a64f|- **音高**：跟随琴键（ROOT 处按原样播放），或在每个键上都用自身音高。切片始终保持自身音高。
41c0a167|- **播放**：按住琴键时播放采样（带释放），或无论琴键如何都播放一次到结尾（鼓、打击声）。
a271f1f7|- **将琶音写成音符**：把通道琶音器演奏的内容写成样式中的音符，并关闭琶音器。
24c1335b|- **概率**：音符每次被演奏的可能性（由歌曲的种子决定：渲染结果与所听到的一致）。
6ebe624c|- **量化**：把所选音符对齐到行上。
8eb6c393|- **录音**：开：走带运行时弹奏的音符会留在轨道上（停止 保存，撤销 移除）。
709c1141|- **释放**：松开琴键后音符消失所需的时间。
b0b2c636|- **移除**：把轨道变回空轨道（撤销可恢复乐器）。
2ac494c0|- **渲染通道**：只把歌曲的这个通道（含琶音器和效果）渲染成供 Kadavra 使用的新音频轨道。
4cbe40db|- **共振**：滤波器在截止频率处的鸣响程度。
bb290659|- **主音**：采样以自身音高播放的琴键（在 歌曲 页面中为音阶的第一个音）。
04fc54c3|- **行**：当前样式的长度，以行计（1 到 256）。
16cd81d5|- **行/拍**：会话速度下每拍的行数：设为 4 时，在 4/4 拍中每行为一个十六分音符。
3cae10d6|- **保存预设**：以其名称把这个音色保存在会话中，可在任何乐器轨道上载入。
ff9e8536|- **音阶**：歌曲的音阶（内置 14 种）。开启 音阶锁定 时，输入的音符会落在音阶上。
ba68328d|- **音阶锁定**：开：输入的音阶外音符会写到音阶中最近的音上（距离相同时取下方）。
924320a6|- **序列**：示例：一段 8 步旋律和一个欧几里得节奏的踩镲，随走带演奏（按播放）。
090b07f9|- **歌曲**：为这条轨道创建一首由音符组成的歌曲（音轨编辑器、钢琴卷帘、曲线、编排）。
e5faf274|- **速度**：每行的 tick 数：滑音、颤音、延迟和重触发的精细程度（歌曲中的 Axx 可修改它）。
12ff7ec0|- **扩展**：齐奏声部向左右展开的程度。
3d833932|- **开始**：音符从采样的哪个位置开始。
fa4ade62|- **步进**：输入音符后光标移动的行数。
2d8bd2b7|- **延音**：按住琴键时保持的电平。
553ed9e7|- **音轨编辑器**：开：乐器变成一首音轨编辑器歌曲（其音色为乐器 01）。关：恢复为单一音色（撤销可恢复歌曲）。
2794c945|- **移调**：把所选音符按半音移动；在 SoundFont 模块上移动整个预设（±24）。
9e73d9d6|- **齐奏**：每个声部的振荡器数量，彼此失谐（失谐）并在立体声场中展开。
9fbb84dd|- **力度**：屏幕琴键的演奏力度。在层或 SoundFont 模块上：力度对电平的影响程度（0 %：始终最大）。
c4f8e026|- **视图**：Sapphire 视图区域显示的内容：时间线或音轨编辑器。
e4bac32e|- **复音数**：复音模式下同时发声的音符数（使用齐奏时，音符数 × 齐奏数最多 16）。在 SoundFont 模块上：1 到 32（立体声采样占两个）。
5861bcbb|- **音量**：乐器在轨道推子之前的电平。
b96c2cee|- **波形**：振荡器的波形：锯齿、方波（配合 脉宽）、三角、正弦、噪声。
64c25603|- **十一种语言** (1.5.4)：⚙ → 语言 — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو。整个界面和本手册都会随之切换。在混音台中，通道会在上方一排下面柔和地淡出。
"""

    private const val HI_1 = """
1|प्रोजेक्ट
2|नया
3|काम
4|इंपोर्ट
5|निकालें
6|हटाएं
7|एक्सपोर्ट
8|सब एक्सपोर्ट करें
9|अभी एक्सपोर्ट करें
10|एक्सपोर्ट विकल्प
11|एक्सपोर्ट जांच
12|सभी गाने एक्सपोर्ट करें
13|Kadavra में एक्सपोर्ट करें
14|एक्सपोर्ट रद्द करें
15|सामान्य
16|मैनुअल
17|क्या करें
18|खोलें
19|बंद करें
20|हो गया
21|रद्द करें
22|सेव करें
23|इस नाम से सेव करें
24|यहां सेव करें
25|टेम्पलेट के रूप में सेव करें
26|लोड करें
27|डिलीट करें
28|कॉपी करें
29|कॉपी हो गया
30|पेस्ट करें
31|यहां पेस्ट करें
32|इसके बाद पेस्ट करें
33|कर्सर पर पेस्ट करें
34|प्लेहेड पर पेस्ट करें
35|कट करें
36|डुप्लिकेट
37|क्लोन
38|नाम बदलें
39|रीसेट
40|साफ़ करें
41|पूर्ववत करें
42|फिर से करें
43|और
44|कम
45|और दिखाएं
46|कम दिखाएं
47|रखें
48|इसे रखें
49|छोड़ दें
50|हटा दें
51|बदलें
52|एडिट करें
53|ले जाएं
54|ऊपर ले जाएं
55|नीचे ले जाएं
56|यहां ले जाएं
57|मिलाएं
58|बांटें
59|चुनें
60|कुछ नहीं चुना
61|चुनना बंद करें
62|बनाएं
63|जोड़ें
64|जोड़ें:
65|कोई नहीं
66|सभी
67|दोनों
68|सब कुछ
69|हां
70|नहीं
71|फ़िट करें
72|स्नैप
73|खोजें
74|शीर्षक
75|प्रकार
76|फ़ाइल
77|फ़ोल्डर
78|नया फ़ोल्डर
79|फ़ोल्डर खोलें
80|यहां फ़ोल्डर बनाएं
81|तारीख
82|इमेज
83|इमेज चुनें
84|स्क्रीन
85|टूल
86|लैंडस्केप
87|आइलैंड
88|स्टेटस बार
89|हल्के इफ़ेक्ट
90|शुरुआती आवाज़
91|स्थिर आउटपुट
92|जांच
93|इस फ़ोन की जांच
94|इस फ़ोन को मापें
95|भाषा
96|स्क्रब
97|आवाज़: इनपुट और आउटपुट
98|नोट
99|दो बार टैप
100|… चिह्नित नोट भी
101|वाइब्रेट
102|वाइब्रेटो हटा
103|हेड
104|ऊपर/नीचे
105|बाएं/दाएं
106|सैंपल फ़ोल्डर
107|सैंपल बैंक
108|सैंपल बैंक
109|ऐप में
110|चलाएं
111|रोकें
112|बंद करें
113|आगे
114|लूप
115|नतीजा
116|मिक्सर
117|मीटर
118|रूटिंग
119|गेन
120|वॉल्यूम
121|म्यूट
122|अनम्यूट
123|सब म्यूट करें
124|हर चैनल
125|रीसेट (न म्यूट, न सोलो)
126|मास्टर वॉल्यूम
127|मास्टर पैन
128|कीज़
129|वेलोसिटी धीमी
130|वेलोसिटी मध्यम
131|वेलोसिटी तेज़
132|लाइव
133|लाइव बंद करें
134|प्रोसेस करें
135|प्रीव्यू
136|तैयार
137|ताल और टेम्पो
138|ताल
139|प्रोजेक्ट टेम्पो
140|टेम्पो कर्व
141|प्रोजेक्ट
142|प्रोजेक्ट वाला
143|प्रोजेक्ट की ताल
144|स्केल
145|मूल स्वर
146|टाइम सिग्नेचर
147|ग्रिड
148|ब्लॉक
149|ब्लॉक
150|चैनल
151|चैनल
152|नया चैनल
153|खाली चैनल
154|ऑडियो चैनल
155|इंस्ट्रूमेंट (प्लेहेड पर एक ब्लॉक के साथ)
156|ऑडियो (रिकॉर्ड करें या लाएं)
157|ऑटोमेशन (मास्टर के लिए एक लाइन)
158|मास्टर को ऑटोमेट करें
159|दूसरा ऑटोमेशन
160|ऑटोमेशन
161|ऑटोमेट करें
162|ऑटोमेशन लाइन (टेम्पो, इफ़ेक्ट)
163|यहां ब्लॉक
164|अभी कोई ब्लॉक नहीं
165|गाना
166|नया गाना
167|पैटर्न
168|चैनल क्लोन करें
169|चैनल डिलीट करें
170|बाईं ओर का चैनल
171|दाईं ओर का चैनल
172|मॉड्यूल जोड़ें
173|मास्टर में जोड़ें
174|इंस्ट्रूमेंट
175|इफ़ेक्ट
176|इफ़ेक्ट
177|ऑडियो
178|लेयर
179|नई लेयर
180|यह लेयर हटाएं
181|ड्रम मशीन
182|ऑसिलेटर
183|आर्पेजिएटर
184|मॉड्यूल
185|मॉड्यूल
186|यह मॉड्यूल
187|मॉड्यूल कॉपी करें
188|इफ़ेक्ट कॉपी करें
189|इंस्ट्रूमेंट कॉपी करें
190|सब कॉपी करें
191|इफ़ेक्ट पेस्ट करें
192|इफ़ेक्ट साफ़ करें
193|चालू: बायपास के लिए टैप करें
194|बायपास: चालू करने के लिए टैप करें
195|सोर्स
196|फ़िल्टर
197|लेवल
198|वॉइस
199|वॉइस
200|LFO किस पर
201|LFO मात्रा
202|मात्रा
203|सप्तक
204|सेमीटोन
205|बारीक
206|सैंपल
207|सैंपल
208|स्लाइस
209|नॉर्मलाइज़
210|उल्टा
211|नोट पहचानें
212|पिच
213|फ़ेड इन
214|फ़ेड आउट
215|लूप फ़ेड
216|जब तक की दबी रहे
217|कीज़ के साथ चलता है
218|पियानो रोल
219|स्लाइड
220|स्लाइड नहीं
221|स्लाइड जोड़ें
222|कर्व
223|नोट एडिट करें
224|चुने हुए नोट डिलीट करें
225|चुने हुए नोट कॉपी करें
226|ग्रिड पर क्वांटाइज़ करें
227|सप्तक ऊपर
228|सप्तक नीचे
229|एक सप्तक ऊपर
230|एक सप्तक नीचे
231|एक सेमीटोन ऊपर
232|एक सेमीटोन नीचे
233|वेलोसिटी
234|लंबाई
235|अभी कोई काम नहीं।
236|अभी यहां कुछ नहीं।
237|यह प्रोजेक्ट खोलें
238|इस प्रोजेक्ट का नाम बदलें
239|गाने इंपोर्ट करें
240|फ़ोल्डर इंपोर्ट करें
241|ऑडियो इंपोर्ट करें
242|ZIP इंपोर्ट करें
243|ZIP एक्सपोर्ट करें
244|बैंक चुनें
245|सैंपल बैंक से
246|फ़ोन में खोजें
247|प्रीसेट
248|ट्रैकर
249|टाइमलाइन
250|मॉड्यूल में
251|ट्रैक
252|जगह
253|स्पेक्ट्रम
254|स्पेक्ट्रोग्राम
255|1 बार
256|1 बीट
257|2 बार
258|4 बार
259|8 बार
260|16 बार
261|2 बीट
262|1/2 बार
263|1/2 बीट
264|1/3 बीट
265|1/4 बीट
266|1/4 ट्रिपलेट
267|1/8 ट्रिपलेट
268|1/8 डॉटेड
269|1/16 ट्रिपलेट
270|1/16 ट्रिपलेट
271|16 (साफ़)
272|A को B की लाउडनेस पर
273|A ग्रे · B रंगीन
274|एक मॉड्यूलर पैच
275|एक प्रीसेट
276|A से B
277|A: पहले
278|B: बाद में
279|B से A
280|एक WAV…
282|आगे
283|बाद में
284|बाद में (कर्व से होकर)
285|इसके बाद
286|ठीक इसके बाद
287|एल्बम
288|एल्गोरिदमिक
289|सब बंद
290|ALT
291|माहौल
292|एम्प डिले
293|एम्प होल्ड
294|विश्लेषण करें
295|एनालाइज़र
296|कर्व के पीछे एनालाइज़र
297|विश्लेषण
298|इस लेयर के नीचे दूसरी वेव
299|दूसरी वेव, वही एन्वेलप
300|कोई भी नोट बनाया जा सकता है
301|आर्च
302|आर्प
303|आर्प गेट
304|आर्प लैच
305|आर्प सप्तक
306|आर्प रेट
307|आर्प स्विंग
308|आर्पेजिएटर रेट
309|कलाकार
310|जैसा है
311|जब तक चले
312|जैसा बजाया
313|प्रीसेट के रूप में
314|जैसा रिकॉर्ड हुआ
315|असममित
316|अंत में
317|ज़्यादा से ज़्यादा
318|प्लेहेड पर
319|शुरुआत में
320|कर्सर पर
321|अटैक
322|अटैक
323|अटेन्यूवर्टर
324|चैनल का ऑडियो
325|सिर्फ़ ऑडियो
326|ऑटो
327|ऑटो M
328|ऑटोमेट करें (चैनल
329|चैनल ऑटोमेट करें
330|औसत
331|अक्ष
332|B का हिस्सा
333|वापस
334|पीछे की ओर
335|बैलेंस
336|बैंड
337|बैंड-पास
338|बैंक
339|बार
340|बार
341|बेसिक वॉइस
342|बेस
343|बीट
344|बीट
345|पहले
346|पहले (प्लेहेड पर ट्रैक)
347|पहले/बाद: किसी ऑपरेशन का प्रीव्यू
348|बेल
349|नीचे
350|मार्करों के बीच
351|मार्करों के बीच
352|बाइपोलर
353|बिट
355|मिश्रण
356|नीला
357|ब्लूज़
358|बूस्ट
360|BPM
361|चमकीला
362|चमकीली जगह
363|चमक
364|लाएं
365|भूरा
366|बस
367|बायपास
368|केबल
369|कैथेड्रल
370|सीलिंग
371|बीच
372|सेंट
373|चैनल
374|चैंबर
375|संभावना
376|संभावना A
377|संभावना B
378|बदला गया
379|अराजकता
380|अव्यवस्थित
381|Charon प्रीसेट
382|चोक
383|चुनें
384|सैंपल फ़ोल्डर चुनें…
385|कॉर्ड
386|कोरस
387|क्रोम.
388|क्रोमैटिक
389|क्लासिक
390|कट साफ़ करें
391|एन्वेलप साफ़ करें
392|इसके स्टेप साफ़ करें
393|निशान साफ़ करें
394|क्लिक
395|क्लिप लेवल
396|क्लॉक
397|क्लॉक डिवाइडर
398|बादल
399|रंग
400|रंग
401|रंग किससे
402|टिप्पणी
403|कंप्रेसर
404|स्थिर
405|कनवोल्यूशन
406|कनवॉल्वर
407|सहसंबंध
408|गिनती
409|प्रगति
410|क्रॉप
411|कुचलें
412|क्रशर
413|कर्व
414|कस्टम
415|कट फैलाव
416|तेज़ होने पर काटें
417|कटऑफ़
418|कट
420|CV मात्रा
421|डैम्पिंग
422|गहरी जगह
423|dB/ऑक्ट
424|डी-एसर
425|डिके
426|डिफ़ॉल्ट
427|डिलीट
428|निशान डिलीट
429|पॉइंट डिलीट
430|पॉइंट डिलीट
431|डिले
432|डिले टाइम
433|कौन सा प्रीसेट डिलीट करें
434|डिलीट हुआ
435|घनत्व
436|गहराई
437|गहराई डिके
438|गहराई होल्ड
439|पहचानें
440|डिट्यून
441|विचलन
442|फैलाव
443|डिस्टॉर्शन
444|डिथर (16 और 24 बिट)
445|बांटें
446|विभाजन
447|डोरियन
448|डॉटेड
449|नीचे
450|बनाया गया
451|ड्राइव
452|ड्रोन
453|हटाएं
454|डकिंग
455|डुप्लिकेट
456|डुप्लिकेट हुआ:
457|डायनेमिक EQ
458|डायनेमिक्स
459|हर एक
460|शुरुआती रिफ़्लेक्शन
461|गूंज
462|किनारा इन
463|किनारा आउट
464|किनारे
465|एडिट हुआ
466|वरना
467|खाली
468|अंत
469|अंत प्लेहेड पर
470|सिर्फ़ इंजन की स्पीड (लगभग 1 मिनट)
471|समूह
472|एन्व.
473|एन्वेलप मात्रा
474|एन्वेलप चक्र
475|एन्वेलप गहराई
476|एन्वेलप फ़ेज़
477|एन्वेलप आकार
478|एन्वेलप किस पर
479|एन्वेलप
480|एन्वेलप
481|EQ
482|बराबर
483|बराबर पावर
484|यूक्लिडियन
485|इवेंट किससे
486|हर
487|हर 2 स्टेप
488|हर 4 स्टेप (बीट पर)
489|हर 8 स्टेप
490|हर स्टेप
491|एक्साइटर
492|घातांकी
493|यहां एक्सपोर्ट करें
494|एक्सपोर्ट… (फ़ोल्डर चुनें)
495|एक्सपोर्ट… (जगह चुनें)
496|एक्सट्रीम
497|गुणक
498|फ़ेड
499|गिरावट
500|परिवार
501|तेज़
502|FB ड्राइव
503|FB ऊंचा
504|FB नीचा
505|फ़ीडबैक
506|फ़ीडबैक R
507|ग्रूव
509|पैड भरें
510|फ़िल्टर डिले
511|फ़िल्टर होल्ड
512|फ़िल्टर
513|क्लिप को फ़िट करें
514|सपाट
515|पलटें
516|फ़्लटर
518|FM गहराई
519|फ़ोल्ड
520|फ़ॉलो करें
521|फ़ॉलोअर
522|भूल जाएं
523|फ़्रैक्टल
524|फ़्रेम
525|फ़्रेम प्रति सेकंड।
526|छूटे फ़्रेम
527|मुक्त
528|मुक्त (समय ms में)
529|फ़्रीज़
530|फ़्रीज़ (प्लेहेड रुका हुआ)
531|यहां फ़्रीज़
532|फ़्रीज़:
533|फ़्रीक्वेंसी
534|से
535|एक ट्रैक से
536|एक ट्रैक से:
537|बार से
538|फ़्रीज़ हुआ
539|पूरा
540|पूरी जांच — लंबी (लगभग 12 मिनट: गर्मी, धीमापन, मेमोरी)
541|पूरी जांच — जल्दी (लगभग 4 मिनट)
542|FX
543|FX एडिट
544|FX मिक्स
545|गेन B
546|गामा
547|गैप
548|गेट
549|गेट टूल
550|गॉस
551|ग्लाइड
552|ग्लिस.
553|ग्लू:
554|ग्रेन
555|ग्रेन पोज़िशन
556|ग्रेन साइज़
557|ग्रेन
558|ग्रेन साइज़
559|ग्रैन्युलर
560|ग्रैन्युलेशन
561|हरा
562|बढ़त
563|हास
564|हॉल
565|हैन
566|तेज़
567|हार्ड क्लिप
568|हार्मोनिक
569|हार्मोनिक माइनर
570|हार्मोनिक्स
571|हार्मनी
572|छिपा हुआ
573|ऊंचा
574|ऊंचा डिके
575|ऊंचा गेन
576|हाई शेल्फ़
577|ऊंचा थ्रेशोल्ड
578|हाई-पास
579|इतिहास
580|हिट
581|होल्ड
582|कितनी देर
583|क्लिप कैसे बजे
584|HP
585|रंगत
586|ह्यूमन
587|हाइब्रिड
588|I (धीमा)
589|I + II (तेज़ चमक)
590|II (गहरा)
591|इम्पल्स रिस्पॉन्स
592|इन
593|इन कर्व
594|बैंक में
595|इनपुट
596|डालें
597|इंसर्ट (क्रम में; सिग्नल हर एक से गुज़रता है)
598|व्यतिकरण
599|अंतराल
600|नोट में
601|उल्टा
602|उल्टा करें
603|इन्वर्टर
604|IR
605|IR लंबाई
606|IR उल्टा
607|IR शुरुआत
608|खाली है
609|नहीं मिला
610|अवधि
611|आइटम
612|आइटम
613|अपना (साउंडफ़ॉन्ट या पैच)
614|हर की पर अपना
615|जिटर
616|जोड़ें
617|जोड़
618|kbit/s
619|बैंक में रखें
620|चलाने पर रखें
621|चुनाव रखें
622|ऊंची की
623|नीची की
624|की ट्रैक
625|की: खुद
626|kHz
627|किट लेवल
628|नी
629|लैडर
630|लैच
631|लेयर मिक्स
632|लेयर पिच
633|सीखें
634|दोनों पर बायां
635|लेगाटो ग्लाइड
636|लंबाई
637|लेवल A
638|लेवल B
639|लेवल किससे
640|लेवल
641|LFO
642|LFO डिले
643|LFO गहराई
644|LFO बदलता है
645|LFO रेट
646|LFO आकार
647|LFO सिंक
648|LFO वेव
649|तेज़ होने पर उठाएं
650|धीमा होने पर उठाएं
651|हल्कापन
652|लिमिटर
653|लीनियर
654|लीनियर गहराई
655|लीनियर FM
656|लीनियर
657|लिंक
658|सुनें
659|लॉक
660|लोक्रियन
661|लॉग
662|लॉजिस्टिक
663|इससे लंबा
664|सबसे लंबा
665|लुकअहेड
666|नीचा
667|नीचा / मध्य
668|नीचा डिके
669|नीचा गेन
670|लो शेल्फ़
671|नीचा थ्रेशोल्ड
672|लो-पास
673|LP
674|LUFS
675|लेवल फैलाव
676|लिडियन
677|M पैन
678|जादू
679|मैग्नेट
680|बिजली की गूंज
681|मेजर
682|मेजर पेंटाटोनिक
683|एक बनाएं
684|मेकअप
685|मैलेट
686|मैप
687|निशान लगाएं
688|निशान ▶
689|◀ निशान
690|निशान
691|मास्टर
692|मास्टर · टेम्पो
693|मास्टर · वॉल्यूम (मिक्स)
694|मास्टरिंग
695|मिलाएं
696|अधिकतम लंबाई
697|मापें
698|मेलोडिक माइनर
699|मेटल
700|मीटर · मास्टर M
701|माइक्रोफ़ेड
702|मध्य / ऊंचा
703|मिड / साइड
704|मध्य गेन
705|मध्य थ्रेशोल्ड
706|MIDI
707|न्यूनतम चुप्पी
708|माइनर
709|माइनर पेंटाटोनिक
710|मिक्स
711|मिक्सोलिडियन
712|मॉड
713|मॉड गहराई
714|मॉड रेट
715|मोड
716|मोड डिफ़ॉल्ट
717|मोड:
718|मोड
719|मॉड्यूलेशन
720|मोनो
721|ms
722|मास्टर
723|मल्टीबैंड
724|गुणा
725|सबसे पास
726|नई लंबाई
727|टेम्पलेट से नया प्रोजेक्ट
728|अगला
729|अभी कोई केबल नहीं
730|अभी कोई क्लिप नहीं
731|कोई इमेज नहीं
732|कोई इंसर्ट नहीं: नीचे एक जोड़ें।
733|किसी Kadavra ट्रैक में ऑडियो नहीं है
734|कोई नोट नहीं चुना: ट्रैकर या पियानो रोल में एक पर टैप करें
735|कोई पॉइंट नहीं: कंट्रोल का अपना मान इस्तेमाल होता है।
736|कोई समस्या नहीं मिली
737|अभी कोई सैंपल नहीं।
738|कुछ नहीं चुना
739|अभी कोई साउंडफ़ॉन्ट नहीं
740|अभी कोई स्पेक्ट्रम नहीं
741|किसी ट्रैक में ऑडियो नहीं है
742|कोई वीडियो नहीं
743|नॉइज़
744|नॉइज़ प्रोफ़ाइल
745|सामान्य
746|नॉर्मलाइज़
747|नॉच
748|नोट
749|नोट बेंड
750|नोट एक्सप्रेशन
751|बनाए और बजाए गए नोट स्केल में रहते हैं
752|कुछ नहीं
753|मार्करों के बीच कुछ नहीं
754|कुछ नहीं बदलता
755|मिक्स में कुछ नहीं बज रहा
756|एक्सपोर्ट करने को कुछ नहीं
757|मिक्स करने को कुछ नहीं
758|बजाने को कुछ नहीं
759|कुछ रिकॉर्ड नहीं हुआ
760|अब Kadavra में
761|सप्तक
762|में से
763|बार का
764|बंद
765|बंद (चुप)
766|ऑफ़-बीट (हर जोड़ी का दूसरा)
767|बंद: चुप्पी
768|ऑफ़सेट
769|ठीक है
770|पुराने प्रोजेक्ट
771|चालू
772|चालू (ट्रैकर, पियानो रोल…)
773|ट्रैक पर
774|चालू: उल्टा
775|चालू: कर्सर वहीं रहता है
776|एक बार, अंत तक
777|ऑनसेट
778|अभी खोलें
779|ऑपरेशन
780|क्रम
781|मूल
782|मूल
783|आउट
784|आउट कर्व
785|आउटपुट
786|आउटपुट और सेंड
787|आउटपुट:
788|ओवरलैप
789|ओवरराइट
790|ओवरलैप लंबाई
791|ओवरलैप सीमा
792|पैड
793|पैन
794|पैन A
795|पैन B
796|पैन किससे
797|पैनिक
798|पैनिंग
799|पैच
800|पीक
801|पेडल
802|पेंटा
803|प्रति बीट
804|बजाएं
805|फ़ेज़
806|फ़ेज़ डिले
807|फ़्रीजियन
808|आवाज़ में बदलने के लिए एक तस्वीर चुनें
809|तस्वीर
810|टुकड़े
811|पिंग
812|पिंग उल्टा
813|गुलाबी
814|पिच ऊपर
815|पिच नीचे
816|पिच रैंडम
817|प्लेट
818|प्लक
819|छेड़ा गया तार
820|पोलैरिटी
821|पॉली ·
822|पोज़िशन
823|पोस्ट
824|पावर
825|प्री
826|प्री-डिले
827|प्री-डिले
828|प्रीसेट
829|इस सेशन के प्रीसेट
830|पिछला
831|पिछला
832|आर्प को नोट में लिखें
833|इसे नोट में बदलें
834|संभा.
835|संभावना
836|प्रोफ़ाइल
837|प्रोजेक्ट डिलीट हुआ
838|प्रोजेक्ट एक्सपोर्ट हुआ
839|प्रोजेक्ट इंपोर्ट हुआ:
840|पल्स
841|पल्स चौड़ाई
842|पल्स
843|पंप
844|PWM
845|क्वालिटी
846|क्वांट.
847|क्वांटाइज़
848|क्वांटाइज़
849|क्वांटाइज़र
850|कतार में:
851|R / साइड
852|सिर्फ़ R
853|L / मिड
854|L / मोनो
855|सिर्फ़ L
856|रैक
857|रैम्प
858|रैंडम
859|रेंज
860|रैचेट
861|रेट
862|रेट मॉड
863|रेशियो
864|कच्चा नॉइज़
865|पढ़ रहा है…
866|रिकॉर्ड
867|रिकॉर्ड हुआ
868|आउटपुट रिकॉर्ड हुआ:
869|आयत
870|रेक्टिफ़ाई
871|लाल
872|लाल−नीला
873|घटाएं
874|रीजन
875|रीजन
876|रिलीज़
877|हटाएं (गानों में उनकी कॉपी रहती है)
878|बस हटाएं
879|चैनल रेंडर करें
880|बदलें
881|रेज़ो
882|चलाने पर रीसेट
883|रेज़ो
884|रेज़ो डैम्प
885|रेज़ो रेशियो
886|रेज़ो गूंज
887|रेज़ो ट्यून
888|रिज़ॉल्यूशन
889|रेज़ोनेंस
890|रेज़ोनेटर
891|रेज़ोनेटर रेशियो
892|रिस्पॉन्स
893|विराम
894|ठीक करें
895|रीट्रिगर
896|उल्टा
897|रिवर्ब
898|दोनों पर दायां
899|गूंज
900|रिपल
901|उठान
902|उठान-गिरावट
903|RMS
904|रैंडम पढ़ना
905|रोल पिच
906|रोल वेलोसिटी
907|रूम
908|रूम (डिके, साइज़ और बाकी सेट करता है)
909|घुमाएं
910|रूट
911|पंक्तियां
912|पंक्ति / बीट
913|प्रति बीट पंक्तियां (पियानो रोल का ग्रिड)
914|पंक्ति/बीट
915|पंक्ति…
916|RT60
917|चलाएं
918|S-कर्व
919|Safo प्रीसेट (लूप और लंबाई वही रहती है)
920|सैंपल रेट
921|बैंक के सैंपल
922|सैचुरेशन
923|यहां इस नाम से सेव करें…
924|प्रीसेट सेव करें
925|सॉ
926|स्केल लॉक
927|स्कैन
928|स्क्रब: बंद
929|स्क्रब: चालू
930|दूसरा सोर्स (दूसरा ट्रैक)
931|सीड
932|सीड का
933|पहले एक रीजन चुनें
934|चुनाव
935|सेमीटोन
936|Sapphire को भेजें (नया ऑडियो चैनल)
937|सेंड → B
938|सेंड के लिए बस चाहिए: ऊपर + बस।
939|सेंस
940|संवेदनशीलता
941|सीक्वेंस
942|सीक्वेंसिंग
943|आकार
944|इस पॉइंट से आकार
945|आकार…
946|खिसकाएं
947|छोटा करें
948|सबसे छोटा
949|दिख रहा
950|शफ़ल
951|साइड
952|चुप्पी लंबाई
953|चुप्पी बदलाव
954|चुप्पी
955|चुप हिस्से
956|चुप
957|साइन
958|साइज़
959|साइज़ बदलाव
960|स्ल्यू
961|स्लाइस
962|ब्रेक काटें: इसे काटें
963|ब्रेक काटें…
964|स्लाइस A
965|स्लाइस B
966|स्लाइस किससे
967|ढलान
968|स्मियर
969|स्मूद
970|धीमा
971|सॉफ़्ट क्लिप
972|सोलो
973|आवाज़
974|साउंडफ़ॉन्ट
975|बैंक के साउंडफ़ॉन्ट
976|साउंडफ़ॉन्ट…
977|आवाज़ें
978|सोर्स
979|जगह
980|स्पेक.
981|स्पेक्ट्रल
982|स्पेक्ट्रल: उस पल का स्पेक्ट्रम थमा हुआ, एक नरम पैड
983|ग्रेन: एक छोटा ग्रेन दोहराया, जैसे रुका हुआ टेप
984|बोली
985|स्पीड
986|स्पीड मात्रा
987|सर्पिल
988|अलग (सिर्फ़ बैंड)
989|चैनल अलग करें
990|स्प्रे
991|फैलाव
992|स्प्रिंग
993|स्क्वेयर
994|सोर्स
995|मानक
996|शुरुआत
997|शुरुआत प्लेहेड पर
998|स्टेप
999|स्टेप लंबाई
1000|स्टेप सीक्वेंसर
1001|स्टेप
1002|स्टेप में से
1003|स्टेप ›
1004|‹ स्टेप
1005|स्टीरियो
1006|स्टीरियो मोड
1007|सीधा
1008|चोट
1009|चोट लेवल
1010|तार
1011|स्टूडियो
1012|स्टटर
1013|सब
1014|जोड़
1015|दोनों पर जोड़
1016|सस्टेन
1017|अदला-बदली
1018|स्वेल
1019|स्विंग
1020|समरूपता
1021|सिंक
1022|सिस्टम
1023|टैग (खाली: कुछ नहीं लिखा)
1024|टेल
1025|हटाएं
1026|टेप
1027|टेप डिले
1028|टेप: अपनी स्पीड; पिच से स्पीड बदलती है
1029|टैप
1030|लक्ष्य
1031|टेम्पलेट सेव हुआ:
1032|टेम्पलेट:
1033|टेम्पो
1034|टेम्पो ब्लॉक
1035|ब्रेक
1036|क्लिप
1037|साउंडफ़ॉन्ट का अपना
1038|गाने का अपना · ↕ खींचें या टाइप करें
1039|प्रोजेक्ट का · ↕ खींचें या टाइप करें
1040|यह इंजन अभी उपलब्ध नहीं है।
1041|थ्रेशोल्ड
1042|थ्रेशोल्ड
1043|झुकाव
1044|टिम्बर
1045|समय
1046|बार
1047|तक
1048|बार तक
1049|बार में
1050|क्लिपबोर्ड पर
1051|Kadavra में
1052|प्लेहेड पर
1053|पंक्तियों में
1054|▏ पर
1055|टोन
1056|TPDF: पहले हर एक्सपोर्ट यही इस्तेमाल करता था। लगभग हर चीज़ के लिए सही।
1057|ट्रांज़िएंट
1058|ट्रांज़िशन
1059|ट्रांसपोर्ट
1060|ट्रांसपोज़
1061|ट्रेमोलो
1062|त्रिकोण
1063|त्रिकोण
1064|ट्रिगर
1065|ट्रिम
1066|ट्रिपलेट
1067|ट्रू पीक
1068|ट्यून
1069|दो नए ट्रैक
1070|प्लेहेड के नीचे
1071|यूनिसन
1072|ऊपर
1073|ऊपर-नीचे
1074|उपयोगिताएं
1075|बदलाव
1076|बदलें
1077|विशाल
1078|VCA
1079|VCO
1080|वेल.
1081|वेलोसिटी ऊपर
1082|वेलोसिटी नीचे
1083|वाइब्रेटो
1084|वीडियो · ट्रैक
1085|व्यू
1086|बैंगनी
1087|वोकोडर
1088|वॉइस मोड
1089|वॉइस फ़ेज़
1090|स्वर
1091|रैंडम वॉक
1092|दीवार
1093|वार्प (टेम्पो)
1094|वार्प: टेम्पो के साथ चलता है
1095|वेव
1096|वेवफ़ॉर्म
1097|वेवटेबल
1098|वेट
1099|कहां
1100|सफ़ेद
1101|पूरा
1102|होल टोन
1103|पूरा ट्रैक
1104|चौड़ा (पूरी आवाज़)
1105|चौड़ाई
1106|विंडो
1107|ऑडियो के साथ (किसी भी फ़ोन पर खुलता है)
1108|बिना ऑडियो (छोटा: जहां खोला जाए वहां आवाज़ें खोजी जाती हैं)
1109|किस पर काम करता है
1110|ज़्यादा से ज़्यादा
1111|वाउ
1112|रैप
1113|लिखें
1114|क्रॉसफ़ेड
1115|· तय
1116|· किट
1117|· और एडिट
1118|· उल्टा
1119|· पंक्ति
1120|· स्कैन
1121|· ● ऑटोमेशन तैयार
1122|‹ वापस
1123|→ जलता इनपुट
1124|→ मार्कर
1125|→ मार्कर + टेम्पो
1126|▶ A पहले
1127|▶ B बाद में
1128|▶ वीडियो · ट्रैक
1129|○ मेट्रोनोम
1130|● मेट्रोनोम
1131|● रिकॉर्ड
1132|+dB
1133|−dB
1134|मार्कर
1135|पॉइंट
1136|कतार
1137|सेंड
1138|प्रोजेक्ट फ़ोल्डर की अनुमति दें
1139|बिना इंस्ट्रूमेंट वाला पुराना चैनल
1140|ऑटोमेशन मोड
1141|B/A मैप
1142|नीचे की ओर मुड़ा
1143|ऊपर की ओर मुड़ा
1144|चुनने वाला नहीं खुल सका:
1145|रिकॉर्डिंग नहीं लिखी जा सकी:
1146|यह रिपोर्ट कॉपी करके भेजें; इसी से समस्या ठीक हो पाती है। डिवाइस से अपने आप कुछ नहीं जाता।
1147|नतीजा लागू नहीं हो सका:
1148|पढ़ा नहीं जा सका
1149|प्रोजेक्ट नहीं खुल सका:
1150|दिशा
1151|इंजन की स्पीड (लगभग 1 मिनट)
1152|मास्टर के हर पैरामीटर की अपनी लाइन है
1153|जो कुछ भी बजता है
1154|कोई मॉड्यूल नहीं
1155|प्रोजेक्ट एक्सपोर्ट:
1156|FFT साइज़
1157|फ़ाइलें
1158|पूरी जांच — लंबी (लगभग 12 मिनट)
1159|मार्करों के बीच कोई ऑडियो नहीं
1160|प्रोजेक्ट इंपोर्ट:
1161|अंदरूनी रिकॉर्डिंग नहीं हो सकी:
1162|Kadavra भरा है: मिक्स के लिए एक ट्रैक चुनें
1163|की: T
1164|बायां
1165|दायां
1166|बायां / दायां
1167|लाइव Safo को चुने हुए ट्रैक पर ऑडियो चाहिए (या माइक्रोफ़ोन इनपुट इस्तेमाल करें)
1168|लाउडनेस लक्ष्य
1169|merge: ट्रैक B चुनें (ऑडियो वाला दूसरा ट्रैक)
1170|merge: ऑडियो वाला कोई और खाली ट्रैक नहीं
1171|merge: जोड़ने के लिए ऑडियो वाला कोई और ट्रैक नहीं
1172|merge: B बनाने के लिए दूसरे ट्रैक पर ऑडियो डालें
1173|merge: ज़्यादा से ज़्यादा सात सोर्स
1174|merge: ट्रैक A (चुना हुआ) पर ऑडियो चाहिए
1175|माइक्रोफ़ोन शुरू नहीं हो सका
1176|नया प्रोजेक्ट:
1177|डिथर नहीं: पहले से 16 या 24 बिट ऑडियो के लिए सटीक; धीमे फ़ेड में दाने आ सकते हैं।
1178|इस सेशन में कोई प्रीसेट नहीं: प्रीसेट सेव करें से पैच उसके नाम से रखा जाता है।
1179|अभी कोई सैंपल फ़ोल्डर नहीं: अपनी आवाज़ों वाले फ़ोन के फ़ोल्डर चुनें (WAV, MP3, FLAC, OGG, M4A…)।
1180|मार्करों के बीच किसी ट्रैक में ऑडियो नहीं
1181|किसी ट्रैक में वीडियो नहीं: पहले एक वीडियो फ़ाइल इंपोर्ट करें
1182|अभी कुछ नहीं। एक .sf2 इंपोर्ट करें: यह हर गाने के लिए यहीं रहेगा।
1183|अभी कुछ नहीं। एक ऑडियो फ़ाइल इंपोर्ट करें या किसी ट्रैक से लें: यह हर गाने के लिए यहीं रहेगी।
1184|लोड नहीं हुआ:
1185|नोट की लंबाई
1186|इस मॉड्यूल में कुछ भी ऑटोमेट नहीं हो सकता
1187|पीक होल्ड
1188|चलाने में गड़बड़ी:
1189|इस प्रोजेक्ट और इसके ऑडियो को हमेशा के लिए हटाने के लिए फिर से डिलीट दबाएं
"""

    private const val HI_2 = """
1190|रिकॉर्डिंग नहीं हो सकी:
1191|कर्व बनाने के लिए एक नोट चुनें (ट्रैकर या पियानो रोल)
1192|सेशन रेट
1193|शेप्ड: 5 kHz से नीचे लगभग 16 dB कम नॉइज़, 12 kHz से ऊपर ज़्यादा। 16-बिट मास्टर के लिए।
1194|दिखाएं
1195|साइडचेन
1196|slicer: चुने हुए ट्रैक पर ऑडियो चाहिए
1197|आवाज़ आउटपुट
1198|सोर्स B
1199|स्पेक्ट्रम औसत
1200|बांटें: प्लेहेड चुने हुए ट्रैक के किसी रीजन पर नहीं है
1201|सेशन रेट बदलने के लिए चलाने से जुड़े काम (रिकॉर्डिंग, लाइव, मॉनिटर, प्रोसेसिंग) रोकें
1202|पहले माइक्रोफ़ोन रिकॉर्डिंग रोकें
1203|पहले रिकॉर्डिंग रोकें
1204|पहले टाइमलाइन पर एक रीजन पर टैप करें
1205|एडिट हो रहा पैटर्न रखने के लिए यहां टैप करें
1206|टेम्पो कर्व चालू
1207|वह नतीजा अब नहीं है
1208|ऐप का बैंक: हर गाने में
1209|माइक्रोफ़ोन की अनुमति नहीं मिली: रिकॉर्डिंग और लाइव इनपुट को इसकी ज़रूरत है
1210|खुला प्रोजेक्ट डिलीट नहीं हो सकता: पहले कोई और खोलें
1211|प्रोजेक्ट पूरी तरह डिलीट नहीं हो सका
1212|चुने हुए ट्रैक पर ऑडियो नहीं है
1213|सेशन सेव नहीं हो सका:
1214|सेशन भरा है: मिक्स यहां रखें (इसका ऑडियो बदल जाएगा)
1215|इस इंजन को चुने हुए ट्रैक पर ऑडियो चाहिए
1216|लगभग 3 मिनट से लंबा ट्रैक (स्टीरियो): लाइव Safo इसे स्टोरेज से पढ़ता है और अटक सकता है
1217|velazquez: पहले एक इमेज चुनें
1218|wagner: कनवोल्यूशन के लिए एक इम्पल्स रिस्पॉन्स (WAV) इंपोर्ट करें
1219|wagner: मिक्स 0, करने को कुछ नहीं
1220|heisenberg: मिक्स 0 और शेप बंद, करने को कुछ नहीं
1221|charon: बदलने को कुछ नहीं (सब बैंड सपाट या बंद)
1222|चल रहे काम का इंतज़ार करें
1223|पहले चल रहे काम का इंतज़ार करें (या रिकॉर्डिंग रोकें)
1224|पहले चल रहे काम का इंतज़ार करें
1225|चल रहा काम खत्म होने तक इंतज़ार करें
1226|वार्प: क्लिप तक खींचा गया — टेम्पो के साथ, पिच अलग
1227|पहले रुका हुआ नतीजा लागू, एक्सपोर्ट या छोड़ें: बेंचमार्क प्रोसेसिंग की जगह लेता है
1228|पहले रुका हुआ नतीजा लागू, एक्सपोर्ट या छोड़ें: जांच प्रोसेसिंग की जगह लेती है
1229|−14 LUFS · स्ट्रीमिंग
1230|−16 LUFS · पॉडकास्ट
1231|−23 LUFS · प्रसारण
1232|−9 LUFS · तेज़ मास्टर
1233|अटैक → मार्कर
1234|कट पर क्रॉसफ़ेड
1235|क्लिक हटाएं
1236|क्लिपिंग ठीक करें
1237|हम हटाएं
1238|पॉप और झटकेदार नॉइज़ हटाएं
1239|एन्वेलप पॉइंट
1240|एक्सपैंडर
1241|फ़ेड
1242|अवधि में फ़िट करें
1243|एक फ़ाइल में जोड़ें
1244|मोनो → स्टीरियो
1245|नॉइज़ गेट
1246|नॉइज़ कम करें
1247|पिच (अवधि वही)
1248|DC ऑफ़सेट हटाएं
1249|दोहराएं
1250|रंबल फ़िल्टर
1251|स्पीड और पिच (टेप)
1252|स्टीरियो → मोनो फ़ाइल
1253|टेम्पो (पिच वही)
1254|आवाज़ की सफ़ाई
1255|एक्सप्रेशन
1256|स्ट्रेच
"""

    private const val MANUAL_HI_1 = """
473a0aae|# Kadavra — मैनुअल (v{v})
f8e07987|यह ऐप के अपने मॉड्यूल, पेज और कंट्रोल के विवरण से बना है। ऐप में: किसी मॉड्यूल के पैनल में ? दबाएं।
305fe230|## शुरुआत
dce3f13d|- **ट्रैक** सबसे ऊपर होते हैं: (+) से एक जोड़ें और उसका प्रकार चुनें — Kadavra (ऑडियो और उसके मॉड्यूल), Lambda (नॉइज़, ड्रोन, तस्वीरें), Sapphire (कंपोज़िशन)। चुने गए ट्रैक का सेशन तय करता है कि पैनल में कौन-से मॉड्यूल मिलेंगे।
53cd9d57|- **मॉड्यूल** ऊपर ‹ › से चुने जाते हैं। हर मॉड्यूल में पेज (टैब) होते हैं और पहले उसके मुख्य कंट्रोल दिखते हैं; उनके नीचे **और दिखाएं** हर पेज, ग्रुप और कंट्रोल खोल देता है (**कम दिखाएं** उन्हें बंद करता है; हर मॉड्यूल के लिए याद रहता है)। पैनल स्क्रीन से लंबा हो तो स्क्रॉल होता है। स्क्रीन पर कोई टिप नहीं आती (0.75): जब शक हो, तो **?** — हर मॉड्यूल के ऊपर और Sapphire की ऊपरी पंक्ति में — यह मैनुअल खोलता है। स्लाइडर पर डबल टैप करने से वह अपनी डिफ़ॉल्ट वैल्यू पर लौट आता है, और खींचते समय उसकी वैल्यू ऊपर तैरती दिखती है (उंगली स्लाइडर से दूर ले जाने पर बारीक कदमों के लिए "बारीक" लिखा आता है)।
10610aa1|- **वेवफ़ॉर्म** (0.77) वह जगह है जहां ऑडियो एडिट होता है। **टैप**: प्लेहेड वहां चला जाता है। एक उंगली से **खींचें**: आगे-पीछे जाएं; दो उंगलियों से: ज़ूम। **किसी रीजन को देर तक दबाएं**: वह चुन लिया जाता है — उसके **किनारे** खींचकर ट्रिम करें, उसके गोल **फ़ेड हैंडल** (ऊपरी कोने) से फ़ेड सेट करें, या उसे **देर तक दबाकर खींचें** ताकि वह खिसके; किनारे दूसरे किनारों, प्लेहेड और मार्करों से चिपक जाते हैं। कहीं और **देर तक दबाकर खींचें**: समय का एक चुनाव बनता है, जिसके **किनारे** भी खींचे जा सकते हैं। उंगली को पंक्ति से ऊपर या नीचे रखकर किनारा या फ़ेड खींचने से ज़्यादा बारीकी मिलती है (और चिपकता नहीं)। वेवफ़ॉर्म के ऊपर के बटन चुनी हुई चीज़ के हिसाब से बदलते हैं — रीजन (बांटें, डुप्लिकेट, उल्टा, गेन, डिलीट…), समय का चुनाव (फ़ेड इन, फ़ेड आउट, साइलेंस, क्रॉप, ट्रिम, कॉपी, कट, पेस्ट, डिलीट, लूप, नॉर्मलाइज़; पूरा Twilight अपना अलग मॉड्यूल है) — और **⋯** हर बटन दिखाता है। पूर्ववत ↶ और फिर से करें ↷ हमेशा वहीं रहते हैं; स्क्रबिंग ⚙ में चालू होती है।
0ea89635|- **Sapphire में** (0.78) **पूर्ववत** ↶ और **फिर से करें** ↷ हमेशा ऊपरी पंक्ति में रहते हैं: ट्रैकर, पियानो रोल, चैनल और मास्टर में। चैनल की स्क्रीन पर नीचे एक **कीबोर्ड** है (**⌨ कीज़** उसे खोलता या समेटता है; याद रहता है): कई उंगलियों से कॉर्ड बजते हैं, उंगली फिसलाने पर रास्ते की हर की बजती है; − और + ऑक्टेव बदलते हैं, Vel बताता है कितनी ज़ोर से बजे। आवाज़ चैनल के इंस्ट्रूमेंट, इफ़ेक्ट और मास्टर से होकर आती है, इसलिए हर बदलाव तुरंत सुनाई देता है। पियानो रोल में एक चुने गए नोट का अपना लंबाई वाला बिंदु होता है; कई नोट हों तो चुनाव के निचले दाएं कोने का एक बिंदु उनकी साझा लंबाई (या "मिली-जुली") दिखाता है और सबको बदलता है; ऊपरी दाएं कोने का छल्ला उन्हें अनुपात में खींचता है।
af654300|- **प्लेबैक** (0.81): ट्रांसपोर्ट के पास वाला बटन बताता है कि प्लेबैक कैसे चलेगा — **→ आगे** अंत के बाद भी चलता रहता है जब तक आप रोकें नहीं, **↺ लूप** कंटेंट (या एंड मार्कर) खत्म होने पर वहीं लौटता है जहां से प्ले शुरू हुआ था। ⟳ पहले की तरह मार्करों के बीच लूप करता है।
06dedf82|- **ट्रैकर के हेडर** (0.81) में **S** (सोलो: सिर्फ़ सोलो वाले चैनल बजते हैं) और **M** (म्यूट) हैं — 0.86 से ये हल्के धुंधले कांच के दो गोल बटन हैं, जो चालू होने पर अपने रंग में चमकते हैं; आड़े लेआउट में स्कोप हेडर का निचला आधा हिस्सा भरता है। चैनल की स्क्रीन पर S, M के बगल में है। पियानो रोल में चुनाव के बॉक्स में कहीं भी खींचने से सारे चुने हुए नोट खिसकते हैं।
b75fb84b|- **मास्टर का कॉलम** (0.84) ट्रैकर का पहला कॉलम है — बाईं ओर (खड़े लेआउट में) या ऊपर (आड़े लेआउट में), एक चैनल जितना चौड़ा: उसका नाम और स्कोप; उसकी स्क्रीन के लिए हेडर पर टैप करें। यह चैनल नहीं है, इसलिए इसे न खिसकाया जा सकता है न हटाया, और इस पर खींचे गए चैनल इसके ठीक बाद पहुंचते हैं।
f147978e|- **मास्टर का ऑटोमेशन, ब्लॉक में** (0.85): मास्टर का अपना कॉलम उसके वॉल्यूम के ब्लॉक रखता है — यानी मिक्स (0.86)। उसकी किसी खाली जगह पर टैप: + यहां ब्लॉक (चार बीट, उस जगह के लेवल पर), या टेम्पो या इफ़ेक्ट के लिए + ऑटोमेशन पंक्ति, बगल में पंक्तियों (AUTO M) में, चैनल की तरह। ब्लॉक चुनने के लिए टैप करें, ड्रॉ करने के लिए फिर टैप करें; खिसकाने के लिए खींचें; एडिट, लंबाई, डिलीट के लिए दबाए रखें। एक पंक्ति के ब्लॉक एक-दूसरे पर नहीं चढ़ते; उनके बाहर कर्व अपनी वैल्यू पर टिका रहता है। पुराने मास्टर कर्व वाले गाने को हर कर्व के लिए एक ब्लॉक मिलता है, उसके पॉइंट्स के ऊपर (आवाज़ वही)।
d617af01|- **नया गाना बिना चैनल के शुरू होता है** (0.87): ट्रैकर का **+** गाने की ज़रूरत की चीज़ें एक-एक करके जोड़ता है — ब्लॉक (नए इंस्ट्रूमेंट चैनल पर, प्लेहेड पर), ऑडियो (नया ऑडियो चैनल), खाली चैनल, मास्टर पर मिक्स ब्लॉक, या मास्टर ऑटोमेशन पंक्ति। हेडर छोटा नाम दिखाते हैं: चैनल का अपना नाम, या उसका नंबर और वह क्या बजाता है।
88450121|- **मास्टर भी चैनल की तरह काम करता है** (0.87): उसकी खाली जगह पर टैप करने से वही छोटा मेन्यू आता है — + ब्लॉक (कॉलम में मिक्स; पंक्ति में उस पंक्ति का), + ऑटोमेशन (टेम्पो, इफ़ेक्ट), पेस्ट; दबाकर खिसकाने से उसके ब्लॉक चैनलों के ब्लॉकों के साथ मार्क होते हैं (साथ में खिसकते, कॉपी और डिलीट होते हैं); चुने गए ब्लॉक के आखिर में लंबाई वाला बिंदु होता है।
2c5593c9|- **व्यू** (0.87): और… → व्यू: सुई के साथ चलता है (सिर्फ़ गाना बजते समय; ग्रिड पर उंगली रखने से पल भर रुकता है) या वहीं रहता है जहां आप छोड़ें। ब्लॉक, चुनाव या एडिट पर टैप करने से व्यू कभी नहीं खिसकता, न ट्रैकर में न पियानो रोल में। किनारे के पास के नाम अक्षरों के कॉलम में टूटने के बजाय धुंधलाते किनारे के नीचे आगे चलते हैं।
2c942752|- **चैनल का कॉलम पूरा उसके ब्लॉकों का है** (0.85): दाईं ओर की पतली वॉल्यूम पट्टी हट गई है। चैनल का वॉल्यूम बाकी चीज़ों की तरह ऑटोमेट होता है: + ऑटोमेशन → मिक्स → वॉल्यूम, अपनी अलग पंक्ति में।
9c0723b4|- **बाद में जोड़ें / पहले जोड़ें** (0.85): चैनल का मेन्यू (उसका हेडर दबाए रखें, या उसकी स्क्रीन का ≡) उसके ठीक बाद (दाईं ओर, या आड़े लेआउट में नीचे) या ठीक पहले एक खाली चैनल जोड़ता है।
9e8a5ed6|- **नोट के विकल्प** (0.85): कॉपी, डिलीट, स्नैप, और… तब दिखते हैं जब कोई नोट दबाए रखा जाए, या दो या ज़्यादा नोटों के ग्रुप के लिए — नोट ड्रॉ करने या टैप करने पर नहीं। ये ग्रुप के स्ट्रेच छल्ले और लंबाई वाले बिंदु से हटकर तैरते हैं।
90cf1f6a|- **ब्लॉक मार्क करना** (0.84): ट्रैकर की ग्रिड पर दबाए रखें और उंगली चलाएं: जिन ब्लॉकों के ऊपर से वह गुज़रती है वे साथ में मार्क होते हैं (पहले से चुना ब्लॉक भी जुड़ जाता है) और एक हल्का बॉक्स उन्हें घेर लेता है। उस बॉक्स में कहीं भी खींचने से सब साथ खिसकते हैं, समय में और चैनलों के बीच (ऑटोमेशन ब्लॉक अपनी पंक्ति में रहते हैं)। उनके बटन (0.86): **कॉपी** (जैसे रखे हैं), **डिलीट**, **हो गया**; फिर खाली जगह के क्विक मेन्यू में **पेस्ट** आता है: पहला ब्लॉक वहां, सबसे निचला चैनल उस चैनल में, बाकी अपनी पुरानी जगह के हिसाब से। खाली जगह पर टैप उन्हें छोड़ देता है; किसी ब्लॉक पर टैप सिर्फ़ उसे चुनता है। बिना हिलाए दबाकर छोड़ने पर ब्लॉक अब भी अपना मेन्यू खोलता है, और खाली जगह अपना क्विक मेन्यू।
4ddf678e|- **बजते समय ड्रॉ करना** (0.84): गाना बजते समय पियानो रोल में ड्रॉ या खिसकाए गए नोट चुप रहते हैं (सुई पहुंचने पर बजते हैं); रुके होने पर, नोट ऊपर-नीचे खींचते समय हर बार एक गाइड नोट बजता है। **↺ लूप** आखिरी ब्लॉक खत्म होते ही लौट आता है; अगर उसके बाद की खामोशी में शुरू किया गया हो, तो वह खामोशी पहले एक बार बजती है।
5a8b65d0|- **Sapphire के चैनल** खाली शुरू होते हैं। ट्रैकर में चैनल के हेडर पर टैप करके उसकी स्क्रीन खोलें और **+ जोड़ें** से मॉड्यूल डालें: इंस्ट्रूमेंट (Kadavra Console, ऑसिलेटर, FM सिंथ, छेड़ा गया तार, सैंपलर, SoundFont, ड्रम मशीन, मॉड्यूलर पैच), आर्पेजिएटर, इफ़ेक्ट। हर मॉड्यूल ऊपर से नीचे अपनी जगह पर आवाज़ में जुड़ता है, कुछ भी बदला नहीं जाता: इफ़ेक्ट सिर्फ़ अपने से पहले वाली चीज़ पर लगता है, इसलिए ऑसिलेटर → Wagner → ऑसिलेटर में दूसरा ऑसिलेटर बिना इफ़ेक्ट के बजता है। क्रम बदलने के लिए बॉक्स खींचें; उसका ≡ कॉपी करता है (किसी भी चैनल पर + जोड़ें से पेस्ट करें), डुप्लिकेट करता है या हटाता है।
89461f34|- **Kadavra Console** (0.63): + जोड़ें → Kadavra Console — ऐप का अपना साउंड बैंक, गोल और मुलायम, गेम कंसोल जैसे 32 kHz पर: परिवार के हिसाब से 128 General MIDI इंस्ट्रूमेंट (पियानो, क्रोमैटिक परकशन, ऑर्गन, गिटार, बेस, स्ट्रिंग्स, एन्सेम्बल, ब्रास, रीड, पाइप, सिंथ लीड, पैड और इफ़ेक्ट, लोक वाद्य, परकसिव, साउंड इफ़ेक्ट), Kadavra की आवाज़ें (Upright Piano, Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Spiccato Strings, Breathy Flute, Aero Pad, Sky Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle, Console Chirp) और General MIDI ड्रम मैप पर तीन किट (Console; Bossa, ब्रश, क्रॉस-स्टिक और सुर्दू के साथ; Aero, पानी की बूंदों और कांच के साथ)। यह SoundFont मॉड्यूल की तरह बजता है (एनवेलप, टोन, लेवल)। यह बैंक की SoundFont सूची में भी है। श्रेय: पियानो, Alexander Holm का Salamander Grand Piano V3 (CC-BY 3.0); स्ट्रिंग्स, ब्रास, वुडविंड और अपराइट पियानो, Versilian Studios का VSCO 2 Community Edition (CC0); मैलेट, हार्प, हार्प्सीकॉर्ड, सैक्स, कलिम्बा और परकशन, VCSL (CC0); बाकी सब Kadavra ने सिंथेसाइज़ किया है।
c93b8052|- **Console Bank 2** (0.82): इंस्ट्रूमेंट छूने के अंदाज़ पर जवाब देते हैं। पियानो में चार रिकॉर्ड की गई डायनैमिक्स हैं, ठोके और छेड़े जाने वाले इंस्ट्रूमेंट में हल्की और गहरी चोट, रिकॉर्डिंग में धीमे और तेज़ टेक: धीरे बजाएं तो सिर्फ़ आवाज़ का लेवल नहीं, आवाज़ ही बदल जाती है। स्ट्रिंग्स, ब्रास और वुडविंड अब रिकॉर्डिंग हैं। टेलीफ़ोन दबाए रखने तक बजता है; पुराना वाला Console Chirp है। पूरी वेलोसिटी पर बाकी सारे इंस्ट्रूमेंट पहले जैसे बजते हैं, और पहले बैंक से बने गाने उसी को रखते हैं।
8fdfb3d1|- **ऑटोमेशन चैनल** (0.64): ट्रैकर में + ऑटोमेशन (खाली जगह पर टैप) चैनल के बगल में एक चैनल जितना चौड़ा ऑटोमेशन चैनल जोड़ता है, उसके किसी एक पैरामीटर के लिए; उसके हेडर पर AUTO और वह क्या बदलता है लिखा होता है, और एक पारदर्शी रेखा पैरामीटर की डिफ़ॉल्ट वैल्यू दिखाती है। उसके ब्लॉक अपना कर्व दिखाते हैं; एडिट उसे ड्रॉ करने के लिए खोलता है: **✎ ड्रॉ** चालू हो तो उंगली फिराने से कर्व बनता है, पॉइंट सीधी रेखाओं से जुड़ते हैं (उंगली के पीछे चलता ज़िगज़ैग, कभी सीढ़ी नहीं; जिस पर से गुज़रे वह बदल जाता है), दो उंगलियां खिसकाती और ज़ूम करती हैं; **✋ खिसकाएं** पहले की तरह एक उंगली से स्क्रॉल करता है। टैप से पॉइंट जुड़ता है, खींचने से खिसकता है, दबाए रखने से उसका आकार बदलता है (सीढ़ी, रेखा, कर्व); डिफ़ॉल्ट वैल्यू आर-पार पारदर्शी रेखा के रूप में दिखती है। 0.83 से, डिले या रिवर्ब की ऑटोमेट की गई सेटिंग प्लेबैक के अंदर नहीं, उसके बगल में गिनी जाती है, इसलिए चलती लेन से क्लिक का खतरा नहीं; रेंडर फिर भी उसे वहीं लगाता है, हर बार एक जैसा।
2299af3f|- **आड़ा ट्रैकर** (0.66; 1.2.0 से सामान्य में): सामान्य (बार पर ⚙) → TRACKER **⇅ खड़ा** / **⇆ आड़ा** — समय बाएं से दाएं, चैनल पंक्तियों में, उनके हेडर बाईं ओर, बार नंबर ऊपर, ऑटोमेशन चैनल अपने चैनल के नीचे पंक्तियों में; नोट और कर्व ऊपर की ओर उठते हैं। सब कुछ वैसे ही काम करता है, बस घुमा हुआ; चुनाव याद रहता है।
5cf17098|- **शुरुआती आवाज़** (0.67–0.75): ऐप खुलने और लोड होने पर Kadavra की आवाज़ बजती है और लोगो एक सेकंड से कम में जी उठता है — उसके गोल-मटोल चमकदार बिंदु आवाज़ की चोट पर चारों ओर से आते हैं, हर एक अपनी मर्ज़ी से, ऊपरी बाएं कोने के चारों ओर तेज़ी से घूमते हैं, फिर हल्के झटके के साथ लोगो में जुड़ जाते हैं, उनकी चमक वहीं धीमी पड़ती है जहां लोगो जन्म लेता है; पीछे की स्क्रीन धुंधलेपन से साफ़ होती है। समय आवाज़ खुद तय करती है (स्क्रीन घूमने का समय नहीं)। मैनुअल का **शुरुआती आवाज़** बटन इसे बंद या चालू करता है। लोगो के बिंदु हल्के मोती जैसे हैं, बिना छाया के (0.74)।
a7d84768|- **साउंड बैंक**: आप जो SoundFont और सैंपल इंपोर्ट करते हैं वे हर गाने के लिए ऐप में रहते हैं (+ जोड़ें → SoundFont या सैंपलर उनकी सूची इंपोर्ट के साथ दिखाता है)। SoundFont मॉड्यूल अपना प्रीसेट बड़ा दिखाता है (‹ ›, खोज के साथ प्रीसेट…) और उसका अपना एनवेलप, टोन और लेवल होता है; "बैंक में रखें" मॉड्यूल को उसकी सेटिंग के साथ रख लेता है। गाना जो इस्तेमाल करता है उसकी कॉपी रखता है।
debb07de|- **दूसरे इंस्ट्रूमेंट फ़ॉर्मेट** (0.61): SoundFont सूची में इंपोर्ट… .sf2, **.sf3** (उसके कंप्रेस्ड सैंपल डिकोड करके) या **SFZ** या **DecentSampler** इंस्ट्रूमेंट और उनके सैंपल वाली **.zip** (या .dslibrary) लेता है — हर एक बैंक में एक SoundFont का प्रीसेट बन जाता है: की और वेलोसिटी ज़ोन, रूट की, ट्यूनिंग, वॉल्यूम, पैन, लूप और वॉल्यूम एनवेलप रखे जाते हैं (फ़िल्टर, मॉड्यूलेशन, रिलीज़ ट्रिगर या कीस्विच नहीं; राउंड रॉबिन में से पहला)।
6df584d1|- **सैंपलर**: + जोड़ें → सैंपलर बैंक का सैंपल, कोई भी ऑडियो फ़ाइल (WAV, MP3, FLAC, OGG…) या प्लेहेड पर का ट्रैक लेता है। SAMPLE पर S और E खींचकर उसका एक हिस्सा रखें, L से लूप करें; नॉर्मलाइज़, नोट पहचानें (ROOT सुर में), उल्टा, फ़ेड, स्लाइस (ट्रांज़िएंट पर या बराबर, हर की के लिए एक), एक बार या दबाए रखने तक, अपनी पिच या कीज़ की पिच।
3f572e80|- **ड्रम मशीन**: + जोड़ें → ड्रम मशीन। PADS: 16 पैड (सुनने और एडिट करने के लिए किसी पर टैप करें), हर एक सिंथेसाइज़्ड ड्रम (किक, स्नेयर, क्लैप, हाई-हैट, टॉम, रिम, काउबेल, सिम्बल, क्लेव, ज़ैप, नॉइज़, पानी की बूंद, शेकर) या सैंपल (बैंक, ट्रैक, कोई भी ऑडियो फ़ाइल), ट्यून, डिके, लेवल और पैन के साथ; PAD: टोन, स्नैप, ड्राइव, चोक ग्रुप (बंद हाई-हैट खुले को काट देता है), उल्टा, सैंपल का शुरू और अंत; KIT: Boom, Punch, Synthwave, Bossa (फ़ेल्ट किक, क्रॉस-स्टिक, ब्रश, शेकर, सुर्दू, अगोगो, ट्राएंगल, पांडेइरो; थोड़ा स्विंग), Aero (गोल किक, स्नैप, पानी की बूंदें, बुलबुला, कांच, घंटी, झिलमिल), Crushed, Lo-fi, Trap, Techno। STEPS: चैनल के ब्लॉक के ऊपर पैड की ग्रिड (+ 1 बार एक बनाता है): किसी स्टेप पर टैप करके चालू या बंद करें, एडिट करने के लिए दबाए रखें — वेलोसिटी, संभावना, रैचेट (स्टेप के अंदर चोट दोहराई जाती है, पिच और वेलोसिटी बदलती हुई), ग्रिड (1/8, 1/16, 1/32, ट्रिपलेट), स्विंग, पैड भरें (हर स्टेप, ऑफ़-बीट, बीट…)। स्टेप साधारण नोट हैं: ट्रैकर और पियानो रोल भी उन्हें दिखाते हैं। कोई स्टेप अपना पैड **उल्टा** बजा सकता है (REVERSE; पैड से एक ऑक्टेव और एक तिहाई ऊपर की कीज़, 52–67, उन्हें उल्टा बजाती हैं)।
2278eb03|- **ब्रेक**: KIT → ब्रेक काटें… — एक लूप (बैंक से, प्लेहेड पर के ट्रैक से या किसी भी ऑडियो फ़ाइल से) उसकी चोटों पर या 8 या 16 बराबर टुकड़ों में काटकर पैड पर रखा जाता है (वे एक-दूसरे को काटते हैं), गाने के टेम्पो पर 1, 2 या 4 बार चलने के लिए ट्यून किया जाता है, और उसका अपना क्रम एक नए ब्लॉक में लिखा जाता है, फिर से सजाने, रोल करने और उल्टा करने के लिए तैयार।
83a59278|- **Stutter** (+ जोड़ें → ब्रेक और खुरदरापन): बीट रिपीट — हर बीट, 2 बीट, बार…, WHERE से HOW LONG तक, GRID (1/4 से 1/64, ट्रिपलेट) का एक टुकड़ा पकड़कर दोहराया जाता है, हर दोहराव में FADE और PITCH थोड़ा और, चाहें तो उल्टा, और CHANCE हर बार एक ही तरह से तय होता है। **Crusher**: किसी आकार में ड्राइव (सॉफ़्ट, हार्ड, फ़ोल्ड, रेक्टिफ़ाई), सैंपल रेट, बिट्स, टोन, आउटपुट। दोनों ट्रैक, बस और मास्टर पर भी, गाने की बीट पर काम करते हैं।
56ed95eb|- **Synthwave** (0.62): + जोड़ें → **FM सिंथ** (दो ऑपरेटर: RATIO, DEPTH, DEPTH DECAY, DEPTH HOLD, FEEDBACK — इलेक्ट्रिक पियानो, घंटियां, बेस), 7 तक यूनिसन आवाज़ों वाले ऑसिलेटर (सुपरसॉ); इफ़ेक्ट **Chorus** (मोड I, II, I+II या फ़्री) और **Pump** (लेवल हर बीट, 1/8, 1/2 या बार पर नीचे जाता है और एक कर्व के साथ लौटता है: गाने की ताल पर साइडचेन पंपिंग)।
76ff0a08|- **गहरे मॉड्यूल, कोई प्रीसेट नहीं** (0.65): आवाज़ें बनाई जाती हैं, चुनी नहीं जातीं — + जोड़ें सिर्फ़ मॉड्यूल देता है। **छेड़ा गया तार** (Karplus–Strong): BRIGHTNESS (फ़ेल्ट से पिक तक), RING (मिडिल C पर फीका पड़ने में सेकंड; नीचे के नोट ज़्यादा देर गूंजते हैं), POSITION (ब्रिज के पास पतला, बीच में गोल); हर मॉड्यूल जैसा एनवेलप, फ़िल्टर, LFO और मॉड्यूलेशन — गिटार, हार्प, कोटो, बेस, छेड़ी गई घंटियां। हर ऑसिलेटर, FM और तार वाले मॉड्यूल में **FORMANT** फ़िल्टर मोड है (तीन स्वर-अनुनाद: कटऑफ़ स्लाइडर VOWEL बन जाता है, u o a e i, और फ़िल्टर एनवेलप, LFO और मॉड्यूलेशन के साथ चलता है — बोलते बेस, कोरस, स्वर स्वीप) और **DRIVE** (फ़िल्टर के बाद सैचुरेशन)।
b02c1284|- **पेजों में सेटिंग्स** (1.5.3): पहले स्टूडियो की अपनी सेटिंग्स, फिर स्क्रीन, भाषा (English, Português, Español, 日本語), साउंड और डायग्नोस्टिक्स। कई वैल्यू वाला बटन उनकी एक छोटी सूची खोलता है।
b156528d|- **स्थिर प्लेबैक** (1.5.2): आउटपुट इस फ़ोन की ज़रूरत वाले बफ़र से शुरू होता है और उसे याद रखता है, ताकि प्ले और रिज़्यूम पर क्लिक न हो; मास्टर का लिमिटर पीक को पहुंचने से पहले ही नीचे कर देता है, इसलिए कुछ भी क्लिप नहीं होता; रुकने पर मीटर शून्य पर आ जाते हैं। अगर फ़ोन अब भी क्लिक करे: गियर → **स्थिर आउटपुट**।
a2492671|- **किनारे से किनारे तक** (1.5.1): आड़े में विंडो पूरी स्क्रीन लेती है और बटनों की पंक्तियां कभी खिसकती नहीं (संकरी स्क्रीन पर थोड़ी छोटी बनती हैं)। Kadavra और Lambda में हर जगह का अपना समय है और M नहीं है। Sapphire के चैनल में कीबोर्ड तब दिखता है जब कोई इंस्ट्रूमेंट या आर्पेजिएटर खुला हो।
510906e3|- **सजी हुई विंडो** (1.5.0): आड़े में स्टेटस लोगो के बगल में रहता है और मिक्सर दाईं ओर पूरी ऊंचाई में चलता है। ट्रैक में ऑडियो आने पर Kadavra का इंपोर्ट, निकालें बन जाता है। Sapphire में चैनल एक छोटी-सी पंक्ति के साथ खुलता है (मेन्यू, नाम, स्कोप, बंद करें) — उसका वॉल्यूम और पैन मिक्सर में हैं; मास्टर की पंक्ति मिक्सर के सबसे ऊपर है। ट्रैकर बाएं से दाएं हो तो ग्रिड का बटन उसके कोने में है। मास्टर में लिमिटर है: तेज़ मिक्स क्लिप होने के बजाय धीमे कर दिए जाते हैं।
b7b672c3|- **आड़ी विंडो** (1.4.0): आड़े में ऐप एक ही विंडो है — मिक्सर दाईं ओर, चैनल का कीबोर्ड नीचे; पुराने कॉलम के लिए ⚙ → आइलैंड। ⚙ → भाषा: Português, Español। स्लाइड: बिंदु वह जगह है जहां ग्लाइड पहुंचता है (बगल में और ऊपर या नीचे); दो उंगलियां बगल में: वाइब्रेटो का अटैक।
99d5d6ca|- **स्लाइड** (1.3.0): पियानो रोल में किसी नोट पर स्लाइड, फिर ∿ से उसे आकार दें — उसे खींचें, उसका बिंदु खींचें, वाइब्रेटो के लिए पिंच करें; जोड़ने के लिए दूसरा नोट दबाए रखें। दो तेज़ टैप नोट डिलीट करते हैं (सामान्य → नोट्स)। पूरी स्क्रीन: ⚙ → स्टेटस बार।
5e3e23f4|- **एक बार में एक मॉड्यूल** (1.2.0): Sapphire चैनल में मॉड्यूल के नाम पर टैप करें, वह पूरे स्टूडियो के ऊपर खुलेगा; उसके हेडर का ˅ (1.3.0) बाकी को वापस लाता है। LFO 1, ENVELOPE के नीचे है, LFO 2, FILTER के नीचे। नोट के बटन के लिए उस पर टैप करें; पेस्ट की जगह मार्क करने के लिए खाली जगह दबाए रखें। ऑटोमेशन ✎ चालू होने पर ड्रॉ होता है। **आड़ा लेआउट** ⚙ में है।
"""

    private const val MANUAL_HI_2 = """
955e26ec|- **अपने-आप में पूरे स्टूडियो** (1.1.0): हर स्टूडियो खुद बजाता और एक्सपोर्ट करता है। हर स्टूडियो में **⚙**: एक्सपोर्ट, स्क्रबिंग, ऐप की सेटिंग्स और डायग्नोस्टिक्स। **प्रोसेस करें** नतीजा उसी जगह रखता है; **प्रीव्यू** उसे बजाता है। **क्या करें** ? के पीछे है। Sapphire में खुले चैनल का कीबोर्ड नीचे, मिक्सर की जगह होता है।
071af147|- **Kadavra 1.0** (1.0.0): पहला पूरा वर्ज़न — ऊपर का सब कुछ, एक साथ।
f5336e78|- **इफ़ेक्ट** (0.99.5): **डायनैमिक EQ** (+ जोड़ें → EQ), **टेप डिले** और **Convolver** (+ जोड़ें → स्पेस), और Wagner के कमरे Studio, Spring और Vast। Convolver सबसे भारी इफ़ेक्ट है: धीमे फ़ोन पर उसकी LENGTH छोटी रखें।
5210faa2|- **और आवाज़ें** (0.99.4): बारह नए इंस्ट्रूमेंट प्रीसेट (लेयर वाले इंस्ट्रूमेंट पर ‹ ›), ड्रम किट Lo-fi, Trap और Techno, और SoundFont पर VARIATION (हर नोट थोड़ा अलग, ताकि दोहराए गए नोट असली बजाए हुए लगें)।
5ea2835e|- **मिक्सिंग टूल** (0.99.3): + जोड़ें → लेवल में **मल्टीबैंड**, **डी-एसर** और **ट्रांज़िएंट**। किसी चैनल का **कंप्रेसर** या **गेट** दूसरे चैनल को सुन सकता है: चुनने के लिए उसके बॉक्स पर **की: खुद** टैप करें (किक से बेस दबाना)। पियानो रोल में ⋯ → **और एडिट…**: क्वांटाइज़ (पूरा या आधा), स्विंग, ह्यूमनाइज़, क्रेसेंडो, वेलोसिटी, उल्टा क्रम, उल्टी पिच, स्ट्रम।
662170e1|- **कीबोर्ड और TalkBack** (0.99.2): TalkBack के साथ, चैनल के कीबोर्ड की हर की का नाम तब बोला जाता है जब उंगली उसे ढूंढती है; डबल टैप उसे बजाता है।
76b312c2|- **कम लेटेंसी** (0.99.1): आप जो बजाते हैं वह जल्दी सुनाई देता है — आउटपुट बफ़र उतना छोटा है जितना फ़ोन इजाज़त दे। अगर आपके फ़ोन पर प्लेबैक क्लिक करे, तो **स्थिर आउटपुट** चालू करें (मैनुअल के बटन): बड़ा बफ़र, थोड़ी ज़्यादा देरी।
24a56641|- **.kdv फ़ाइलों में गाने** (0.99): Sapphire → **प्रोजेक्ट** हर गाने को **Documents/Kadavra/Projects** में .kdv के रूप में रखता है (एक बार इजाज़त दें): फ़ोल्डर, सेव, खोलें, नाम बदलें, रंग, खिसकाएं, डुप्लिकेट, डिलीट; गाने या उनका फ़ोल्डर **इंपोर्ट** करें; कुछ या सब **एक्सपोर्ट** करें, ऑडियो के साथ या बिना। खोलने पर गाना अपनी आवाज़ें ऐप में, आपके सैंपल फ़ोल्डरों में या फ़ोन में ढूंढता है। **सैंपल फ़ोल्डर** (सामान्य → सैंपल बैंक…): फ़ोन के कोई भी फ़ोल्डर जिनमें आवाज़ें हों, जितने चाहें।
716f0eec|- **माइक्रोफ़ोन और लूप** (0.98): रिकॉर्ड के पास का **माइक्रोफ़ोन** आइकन चुनी हुई जगह में रिकॉर्ड करता है; बार का **सिग्नल** आइकन आपको उसे सुनने देता है। **लूप** आखिरी बार खत्म होने पर शुरुआत पर लौटता है।
9a34b39e|- **फ़ील्ड वीडियो** (0.97, Lambda): एक्सपोर्ट… → **फ़ील्ड वीडियो** फ़ील्ड का MP4 बनाता है — चलता हुआ फ़ील्ड, वह बिंदु जिसे उसकी आवाज़ पढ़ती है, और वह आवाज़।
fc160249|- **Console Bank 3** (0.96): Kadavra Console में छह और अपने परिवार — **Experimental**, **Breakcore**, **Hyperpop**, **Dreamcore**, **कंसोल का दौर**, **पुरानी यादें** — और **Breakcore**, **Hyperpop**, **Chip** और **Lo-fi** किट। पहले बने गाने वही बैंक रखते हैं जिससे वे बने थे।
28ad6150|- **एक्सपोर्ट शीट, मास्टर बैलेंस** (0.95): Kadavra और Lambda का **एक्सपोर्ट…** पूछता है क्या, कहां (फ़ोन, Sapphire, सैंपल बैंक), रेंज और क्वालिटी, फिर **अभी एक्सपोर्ट करें**। M में **M PAN** स्टूडियो के मिक्स का संतुलन बनाता है (Sapphire: उसके मिक्सर में MASTER PAN)। सामान्य → **चैनल हेडर**: ट्रैकर के हेडर में गेन, पैन, वॉल्यूम दिखते हैं।
933dfba1|- **Wavetable** और **Granular** (0.94): + जोड़ें → **Wavetable** — आठ तक फ़्रेम, हर एक उंगली से बनाया गया एक चक्र या उसके हार्मोनिक्स की पट्टियां (एडिटिव); **POSITION** उनके बीच धीरे-धीरे बदलता है (MOD → पल्स विड्थ उसे चलाता है); आकार…, स्मूद, ड्रॉ ↔ हार्मोनिक्स, + फ़्रेम। + जोड़ें → **Granular** — सैंपल को दानों में: GRAIN POS (वेवफ़ॉर्म पर रेखा), GRAIN SIZE, DENSITY, SPRAY, SCAN (0 पर जम जाता है), PITCH RAND, WIDTH; MOD → सैंपल स्टार्ट दानों की जगह खिसकाता है।
cbe00748|- **Field** और **Biology** (0.93, Lambda): Field एक सीड को गणितीय फ़ील्ड में बदलता है, जो उसके पैनल में दिखता है और **हार्मोनिक** या **एन्सेम्बल** आवाज़ में सुनाई देता है — **फ़्री** (अपनी पूरी लंबाई तक ग्लाइड करता है) या **टेम्पो पर** (BARS, और एक STEP जो उसे ग्रिड पर पढ़ता और बजाता है)। Biology चुने हुए ट्रैक के ऊपर एक साउंड जीव उगाता है: दाने, गूंजने वाले जीव और प्रतिध्वनियां जो ट्रैक को सुनती हैं, CURVE के साथ AT START की ताकत से AT END की ताकत तक।
7df51e75|- **प्रोजेक्ट** (0.92): Sapphire के गाने फ़ोन के फ़ोल्डरों में रहते हैं (Kadavra/Projects): **सेव** (उसके फ़ोल्डर में; हर बदलाव के कुछ सेकंड बाद खुद भी सेव होता है), **नए के रूप में सेव करें…**, **खोलें**, **नाम बदलें** (फ़ोल्डर का भी), **रंग**, **+ नया गाना**। ऑडियो क्लिप बीस मिनट तक हो सकते हैं: दो मिनट से लंबे क्लिप बजते समय स्टोरेज से पढ़े जाते हैं।
f68650c0|- **Sapphire का मिक्सर** (0.91): Sapphire खुला हो तो नीचे 64 तक चैनल — हर एक अपने लेवल से जगमगाता, **M** और **S** के साथ; एक बार में सात, बाकी मास्टर के नीचे खिसकते हैं। किसी स्ट्रिप को दबाए रखें: **सब म्यूट करें** या **रीसेट**। दाईं ओर का कॉलम चुने गए चैनल का वॉल्यूम है (या M चुनने पर मास्टर का); **गेन · पैन · वॉल्यूम** उसके स्लाइडर खोलता है। स्टूडियो हेडर के नीचे के बटनों (KADAVRA, SAPPHIRE, LAMBDA) से बदले जाते हैं।
8b0f0a2c|- **तीन स्टूडियो** (0.90): हेडर स्थिर है — Kadavra, Sapphire, Lambda — और टैप करने पर स्टूडियो वहीं खुलता है जहां छोड़ा था। हर एक की अपनी सात जगहें हैं: मिक्सर के **1–7** (टैप से जगह खुलती है; खाली वाली गहरी दिखती हैं) और **M**, यानी स्टूडियो का मिक्स उसके अपने मास्टर के साथ। Kadavra और Lambda का **एक्सपोर्ट…** यह ऑडियो, मिक्स या सारा ऑडियो फ़ोन पर, Sapphire में (नया ऑडियो चैनल) या सैंपल बैंक में भेजता है। प्रोजेक्ट Sapphire रखता है।
5fd0dd58|- **सामान्य** (0.89): ट्रैकर के पास का ⚙ — गाने का टेम्पो, ताल, प्रति बीट पंक्तियां और स्केल; **एक्सपोर्ट…** (गाने का मिक्स, हर चैनल, या MIDI; बार; फ़ोन के फ़ोल्डर, Kadavra या सैंपल बैंक में; WAV 16, 24 या 32-बिट फ़्लोट), **इंपोर्ट…**, **सैंपल बैंक…**। नए चैनल आखिरी चैनल के बाद वाले **+** से और चुने गए चैनल के बाद की पंक्ति वाले **+** से आते हैं। किनारे तक खींचा गया ब्लॉक, ग्रुप या नोट व्यू को साथ ले चलता है।
6c00903e|- **सैंपल बैंक** (0.89): फ़ोन पर आवाज़ों के फ़ोल्डर, एक बार चुने गए Kadavra फ़ोल्डर के अंदर। हर एक का नाम (उसके फ़ोल्डर का: नाम बदलने से फ़ोल्डर का नाम भी बदलता है) और रंग होता है। ऑडियो चैनल का + ऑडियो: **ऑडियो इंपोर्ट करें** (सीधे), **सैंपल बैंक में इंपोर्ट करें**, **सैंपल बैंक से इंपोर्ट करें** (नया एक फ़ाइल लाकर वहीं रखता है)।
bd2a8b21|- **मोशन** (0.88; इसका सेक्शन 1.1.0 में हटा — आवाज़ें अपनी हरकतें रखती हैं, MOD पैरामीटर चलाता है): ऑसिलेटर, FM या तार वाली लेयर के **MOTION** सेक्शन में हर पैरामीटर का एक टैब है — VOL, CUT, RES, PITCH, PAN, PW, RESO — हर एक में **एनवेलप** (डिले, अटैक, होल्ड, डिके, सस्टेन, रिलीज़, पैरामीटर की इकाई में मात्रा) और **LFO** (आकार — साइन, त्रिकोण, सॉ, स्क्वेयर, रैंडम, ड्रिफ़्ट, रैंप — स्पीड या टेम्पो, डिले, अटैक, मात्रा, ग्लोबल: सारे नोट एक LFO पर, या हर नोट का अपना)। ग्राफ़ उसे चलता हुआ दिखाता है; • उन टैब को मार्क करता है जो हिलते हैं। SOURCE → **+ वेव** लेयर के नीचे तीन तक और वेव जोड़ता है (आकार, अंतराल, बारीक, लेवल), सब उसके एनवेलप और फ़िल्टर के नीचे। FILTER → **रेज़ोनेटर**: नोट पर ट्यून किया गया कॉम्ब फ़िल्टर (अनुपात, सेमीटोन, गूंज, डैम्प)। आवाज़ के हेडर में **+ लेयर** अपनी अलग बनावट वाली लेयर के लिए है।
28140fa5|- **ऑडियो चैनल**: + चैनल → ऑडियो चैनल (या खाली चैनल पर + जोड़ें → ऑडियो चैनल)। इसके क्लिप ऑडियो हैं, नोट नहीं: **● रिकॉर्ड** गाना बजते समय प्लेहेड से माइक्रोफ़ोन रिकॉर्ड करता है (हेडफ़ोन लगाएं), या बैंक, किसी Kadavra ट्रैक या किसी भी फ़ाइल (इंपोर्ट…) से ऑडियो लाएं; ट्रैकर में चैनल की खाली जगह पर + यहां ऑडियो मिलता है। क्लिप ब्लॉक की तरह खिसकता और छोटा-बड़ा होता है। चैनल की स्क्रीन पर: GAIN, PITCH, MODE — **टेप** (अपनी रफ़्तार; पिच उसे बदलती है) या **वार्प** (क्लिप पर खिंचा हुआ: टेम्पो और ग्रिड के साथ चलता है, पिच अलग; FIT 1–16 बार तक), LENGTH जितना चलता है, START फ़ाइल में, फ़ेड, REVERSE, LOOP। इफ़ेक्ट और ऑटोमेशन किसी भी चैनल जैसे।
5e82ebb9|- **किसी भी नोट पर रैचेट**: RATCHET, ROLL PITCH और ROLL VELOCITY, NOTE पेज पर हैं (और ड्रम ग्रिड के स्टेप में)।
5ddf729e|- **क्या करें** (? के पीछे) करने लायक चीज़ों की सूची देता है ("आवाज़ खींचें", "शोर साफ़ करें", "ड्रोन बनाएं", "गाना लिखें") और वह स्टूडियो और मॉड्यूल खोलता है जो उन्हें करते हैं।
22e721ff|- **प्रोसेस करें** मॉड्यूल को ट्रैक (या किसी रेंज) पर रेंडर करके नतीजा उसी जगह रखता है (पूर्ववत उसे वापस लेता है); **प्रीव्यू** छोटा हिस्सा बजाता है।
7ff308cb|- **इंपोर्ट/एक्सपोर्ट**: WAV, FLAC या Opus; सैंपल रेट, डिथर, मोनो, टैग और मास्टरिंग **विकल्प** में; हर रेंडर किया गया एक्सपोर्ट नापा और वापस पढ़ा जाता है।
c892db9c|- **हर जगह अपने आप में**: Kadavra और Lambda में हर जगह अपने समय पर सुनी और दिखाई जाती है (1.5.1: M नहीं); मीटर **मीटर** में हैं।
e9a1d0a5|- **प्राइवेसी**: Kadavra इंटरनेट इस्तेमाल नहीं करता और कुछ भी इकट्ठा नहीं करता; प्रोजेक्ट और रिकॉर्डिंग फ़ोन पर ही रहते हैं।
0ae3a4da|## Mouton
c3184fc5|स्पेक्ट्रल टाइम स्ट्रेच: Extreme (मुलायम बादल, 100x तक) या Vocoder (अटैक बरकरार, फ़्रीज़, स्मियर, पिच)।
3144e2be|### स्ट्रेच
15ff8b0d|मोड, आवाज़ कितनी लंबी होगी, और (Extreme) उसकी विंडो और सीड या (Vocoder) पिच।
8f4e9c9b|### वोकोडर
9bd4e913|वोकोडर का विश्लेषण (FFT साइज़, ओवरलैप, विंडो), स्मियर और स्पेक्ट्रल फ़्रीज़।
b1c5c1c1|### स्लाइस (एडवांस्ड)
b604dee9|यह मॉड्यूल प्रोसेस करे उससे पहले इनपुट को टुकड़ों में काटकर उनका क्रम बदलता है (एक पहला चरण)।
4b262dc1|### कंट्रोल
fbe8b9fe|- **अटैक**: Vocoder: स्ट्रेच से धुंधले होने के बजाय अटैक जैसे हैं वैसे ही रखे जाते हैं।
106a7694|- **गुणक**: प्रोसेसिंग से पहले इनपुट कितने टुकड़ों में कटे (2 से 512); उनका क्रम रैंडम बदलता है (सीड के साथ)।
47358db3|- **FFT**: Vocoder के विश्लेषण का साइज़: बड़ा = पिच ज़्यादा बारीक, पैड ज़्यादा मुलायम; छोटा = टाइमिंग ज़्यादा साफ़। Auto: रेट के हिसाब से।
00fe1d85|- **फ़्रीज़**: Vocoder: आवाज़ को यहां फ़्रीज़ वाली जगह पर इतनी देर रोके रखता है (0 = फ़्रीज़ नहीं); बाकी खिंचा हुआ बजता है।
d01c4911|- **यहां फ़्रीज़**: स्पेक्ट्रल फ़्रीज़ कहां रुके: 0 = सामग्री की शुरुआत, 1 = अंत।
7dbf3732|- **मोड**: Extreme: Paulstretch (मुलायम बादल, कोई भी लंबाई)। Vocoder: फ़ेज़ वोकोडर जो अटैक बचाए रखता है, फ़्रीज़, स्मियर और पिच के साथ।
06e708cd|- **ओवरलैप**: Vocoder ओवरलैप: लंबे स्ट्रेच पर 8× ज़्यादा मुलायम, 4× हल्का।
9a6c82a8|- **पिच**: Vocoder: लंबाई वही रखते हुए पिच को सेमीटोन में बदलता है।
c44bf98c|- **सीड**: रैंडम सीड: वही सीड और वही सेटिंग्स हमेशा वही नतीजा देती हैं; नए बदलाव के लिए इसे बदलें।
d45965fc|- **आकार**: Vocoder विंडो: Hann (डिफ़ॉल्ट) या Blackman-Harris (पास-पास के पार्शियल को ज़्यादा साफ़ अलग करता है)।
d80cecf0|- **स्लाइस**: स्लाइस वाला पहला चरण चालू या बंद करता है। बंद: मॉड्यूल इनपुट को जैसा है वैसा प्रोसेस करता है।
d118e6c9|- **स्मियर**: Vocoder: स्पेक्ट्रम को समय में फैलाता है; ज़्यादा = ज़्यादा धुला-धुला, भूतिया।
f647d032|- **स्ट्रेच**: लंबाई का गुणक, 1x से 100x। 8x से 10 सेकंड 80 सेकंड हो जाते हैं। पिच वही रहती है; अटैक टेक्सचर में घुल जाते हैं।
9fcbded2|- **बदलाव**: स्लाइस की लंबाइयां कितनी अलग हों: 0 = बराबर स्लाइस, 1 = लंबाई ±90% तक बदलती है।
2d4867b0|- **विंडो**: विश्लेषण विंडो, 0.05 से 1 सेकंड। छोटी विंडो ज़्यादा रिदम बचाती है पर दानेदार लगती है; लंबी विंडो मुलायम, धुंधले ड्रोन देती है।
5dc71550|## Safo
e7c359db|एडवांस्ड ग्रैन्युलर सिंथेसिस: ट्रैक या माइक्रोफ़ोन से पढ़े गए हज़ारों छोटे-छोटे दाने, ऑफ़लाइन (प्रोसेस करें) या लाइव (लाइव)।
efc2075b|### ग्रैन्युलेशन
5d73b5f2|दाने खुद: उनका साइज़, प्रति सेकंड कितने, और समय, जगह और पिच में कितने बिखरे हुए।
9f9d6be7|### वेवफ़ॉर्म
7ae1b479|सोर्स में दाने कहां से पढ़े जाएं: लूप रीजन, उसकी प्लेबैक स्पीड, पढ़ने का मोड और आउटपुट की लंबाई।
c1f6a965|### एन्व. (एडवांस्ड)
4ac5e508|हर दाने के एनवेलप का आकार: वह कैसे उभरता और ढलता है।
72f37989|### FX (एडवांस्ड)
e0d88d00|दानों के बाद के इफ़ेक्ट: जादू इफ़ेक्ट, रिवर्ब और फ़्रीज़।
b43f6b5d|### आकार (एडवांस्ड)
e035d2de|हर दाना: उसका अपना फ़िल्टर, रैंडम लेवल, तय जगहों पर चिपकी पोज़ीशन, बजने की संभावना।
cf1a1db5|### मॉड (एडवांस्ड)
5ad0ae27|पूरी लंबाई पर एक LFO और एक एनवेलप, हर एक पोज़ीशन, पिच, साइज़, घनत्व, पैन या फ़िल्टर चलाता है।
06d8fdfd|### लेयर
380aae55|मिलाया गया दूसरा सोर्स (दूसरा ट्रैक), और Safo के प्रीसेट: चुनें, सेव करें, डिलीट करें।
e9531dfd|### बजाएं
2767b25f|लाइव बजाने के लिए बड़े कंट्रोल: एक पैड (आड़े: कहां से पढ़े, ऊपर: पिच) और फ़्रीज़।
f57ef487|### इनपुट (एडवांस्ड)
919d3d86|माइक्रोफ़ोन से लाइव: ग्रैन्युलेट होने वाली विंडो कितनी लंबी है और सबसे नए ऑडियो से कितना पीछे खत्म होती है।
c94e34a8|- **मात्रा**: जादू इफ़ेक्ट कितना लगे, 0 से 1।
6455612a|- **वापस**: माइक्रोफ़ोन: विंडो सबसे नए ऑडियो से कितना पीछे खत्म हो, 0 से 600 सेकंड; 1 मिनट से पुराने के लिए रिकॉर्डिंग चाहिए।
319d1913|- **संभावना**: हर दाने के बजने की संभावना: कम = ज़्यादा बिखरे, टूटे टेक्सचर।
fa695b61|- **कट फैलाव**: हर दाने के फ़िल्टर की फ़्रीक्वेंसी इतने ऑक्टेव तक रैंडम खिसकती है: चमकता, तरह-तरह का बादल।
6598e4b5|- **कटऑफ़**: दानों के फ़िल्टर की फ़्रीक्वेंसी।
cede8f83|- **डिके**: हर दाने पर घातांकी फ़ेड: 0 = कोई नहीं, 1 = तेज़ (परकसिव दाने)।
b216b330|- **डिलीट करें**: आपका एक प्रीसेट डिलीट करता है।
23f20213|- **घनत्व**: प्रति सेकंड शुरू होने वाले दाने, 1 से 500 Hz। कम वैल्यू अलग-अलग क्लिक या नोट देती है, ज़्यादा वैल्यू लगातार बादल।
fbf12d48|- **विचलन**: हर दाने की शुरुआत में रैंडम देरी (दानों के बीच के समय का 0 से 1): 0 = नियमित पल्स, 1 = बिखरा हुआ।
876e7dea|- **अंत**: सोर्स में लूप रीजन का अंत (समय)।
b70d2c3c|- **एन्व.**: हर दाने का अंदरूनी एनवेलप: Hann (मुलायम), त्रिकोण, Gauss (नरम और पतला) या आयत (सख्त किनारे, क्लिक)।
4c5c4f8c|- **एन्वेलप चक्र**: एक दाने के अंदर एनवेलप कितनी बार दोहराता है: ज़्यादा चक्र = दाने के अंदर ट्रेमोलो।
cd538a33|- **एन्वेलप गहराई**: एनवेलप अपने लक्ष्य को कितना (और किस दिशा में) चलाता है (0 = बंद)।
4e2025ce|- **एन्वेलप फ़ेज़**: दाने का एनवेलप अपने चक्र में कहां से शुरू हो (0 से 1)।
2577f02c|- **एन्वेलप आकार**: एनवेलप का आकार: चढ़ता, उतरता, या चढ़कर फिर उतरता।
2b438e17|- **एन्वेलप किस पर**: पूरी लंबाई वाला एनवेलप क्या चलाता है (लाइव में यह दोहराता है)।
67e0afe5|- **फ़िल्टर**: हर दाना अपने फ़िल्टर से गुज़रता है: लो-पास (गहरा), हाई-पास (पतला) या बैंड-पास (सुर वाला बैंड)।
0537e2c5|- **फ़ोकस**: PROB मोड: दाने सबसे तेज़ हिस्सों पर कितना इकट्ठा हों (पोज़ीशन लेवल^(3 x फ़ोकस) के अनुपात में चुनी जाती हैं)।
1ba1a1fd|- **फ़्रीज़**: लाइव: बजते समय मौजूदा रिवर्ब और सामग्री को रोके रखता है।
7c676c70|- **यहां फ़्रीज़**: ऑफ़लाइन: नतीजे के इस हिस्से पर रिवर्ब फ़्रीज़ करता है, फिर उसे गूंजने देता है ('off' = कभी नहीं)।
682ac787|- **ग्लिस.**: हर दाने में पिच का फिसलना, शुरू से अंत तक सेमीटोन में।
a74b94ad|- **ग्रेन**: रिदम पैटर्न: इतने दाने बजाएं, फिर SILENCE दाने छोड़ दें।
ecda96f5|- **ग्रेन साइज़**: हर दाने की लंबाई, 5 ms से 1 सेकंड। छोटे दाने भिनभिनाते और पिच धुंधली करते हैं; लंबे दाने सोर्स को पहचानने लायक रखते हैं।
07dd5742|- **जिटर**: हर दाने में पिच का तेज़ रैंडम कांपना, ± इतने सेमीटोन तक।
4104916c|- **लेयर**: प्रोसेस/प्रीव्यू के लिए दूसरा सोर्स: ऑडियो वाला दूसरा ट्रैक, लेयर मिक्स से मिलाया गया।
a3e1e28a|- **लेयर मिक्स**: मिलाया गया दूसरा सोर्स (लेयर: दूसरा ट्रैक), अपने सीड के साथ (प्रोसेस/प्रीव्यू)।
4c79ae96|- **लेयर पिच**: दूसरे सोर्स की पिच, पिच में जोड़ी जाती है।
1a3ca691|- **लंबाई**: ऑफ़लाइन नतीजे की लंबाई सेकंड में (प्रोसेस और प्रीव्यू)।
b31674d3|- **LFO गहराई**: LFO अपने लक्ष्य को कितना चलाता है (0 = बंद)। हर दाने के शुरू होते ही लगता है: कभी क्लिक नहीं।
fedca71c|- **LFO रेट**: LFO कितनी तेज़ी से चलता है।
5293fc32|- **LFO किस पर**: LFO क्या चलाता है: पढ़ने की पोज़ीशन, पिच, दाने का साइज़, घनत्व, पैन या दाने का फ़िल्टर।
ba839998|- **LFO वेव**: LFO की वेव: साइन, त्रिकोण या हर चक्र में एक रैंडम लेवल।
94c10732|- **लूप**: क्लाउड मोड: लूप के किनारों पर क्या हो: शुरुआत पर लौटे, आगे-पीछे, या लौटते समय दाने उल्टे पढ़ते हुए आगे-पीछे।
d89d58d3|- **लेवल फैलाव**: हर दाने का लेवल इतना तक रैंडम घटता है: असमान, कुदरती बादल।
5fe545c3|- **जादू**: दानों पर एक इफ़ेक्ट: कोरस, ट्रेमोलो, Haas चौड़ाई, फ़ेज़्ड डिले या वाइब्रेटो।
4833673b|- **पैनिंग**: हर दाने की रैंडम बाएं/दाएं पोज़ीशन: 0 = बीच में, 1 = पूरा फैला हुआ।
e27805d5|- **पिच**: हर दाने का सेमीटोन में ट्रांसपोज़, रीसैंपलिंग से।
83c8cd48|- **प्रीसेट**: शुरुआती बिंदु (बादल, झिलमिल, बारिश, हकलाहट, जमा हुआ पैड…) और आपके सेव किए प्रीसेट; लूप और लंबाई वही रहते हैं।
5b1573a2|- **क्वांटाइज़**: पढ़ने की पोज़ीशन लूप की इतनी जगहों पर चिपकती है (0 = कहीं भी): रिदम वाले, दोहराते दाने।
ffda2483|- **रैम्प**: दाने के एनवेलप को झुकाता है: नेगेटिव = तेज़ अटैक और लंबा फ़ेड, पॉज़िटिव = धीमी उठान और तेज़ अंत।
931428d8|- **रेज़ो**: दानों के फ़िल्टर का रेज़ोनेंस।
11974120|- **रिवर्ब**: दानों के बादल पर रिवर्ब की मात्रा, 0 से 1।
9082b556|- **उल्टा**: किसी दाने के उल्टा पढ़े जाने की संभावना, 0 से 1।
10124af1|- **रैंडम पढ़ना**: हर दाने के पढ़ने की जगह में रैंडम खिसकाव, लूप के हिस्से के रूप में: 0 = प्लेहेड के साथ, 1 = लूप में कहीं भी।
e5cf9821|- **S&H**: सैंपल एंड होल्ड: रैंडम वैल्यू (पढ़ने का खिसकाव, पैन, पिच) सिर्फ़ हर N दानों पर दोबारा चुनी जाती हैं (1 = हर दाना)।
1c11b00f|- **सेव करें**: Safo की सेटिंग्स को इस सेशन के प्रीसेट के रूप में सेव करता है (नया, या आपके किसी प्रीसेट की जगह)।
a5035023|- **चुप्पी**: रिदम पैटर्न: ग्रेन के हर ग्रुप के बाद छोड़े गए दाने। 0 = कोई खाली जगह नहीं।
5b303b91|- **स्मूद**: आउटपुट पर लो-पास फ़िल्टर (Hz); 20 kHz पर 'off'। कर्कश या क्लिक वाले दानों के बादल को नरम करता है।
c03556e8|- **सोर्स**: दाने कहां से पढ़ें: CLOUD स्पीड पर लूप में आगे बढ़ता है; PROB तेज़ हिस्सों को तरजीह देता है (फ़ोकस); FIELD बहता है, पढ़ने की जगह और पिच हिलाता है (TURB)।
eb87938f|- **स्पीड**: क्लाउड मोड: पढ़ने की पोज़ीशन लूप में कितनी तेज़ी से चलती है (1 = असली स्पीड, 0 = जमा हुआ, नेगेटिव = उल्टा)।
b7affdb3|- **फैलाव**: हर दाने में पिच का तय रैंडम खिसकाव, ± इतने सेमीटोन तक (कॉर्ड जैसा बादल)।
7be466e0|- **शुरुआत**: सोर्स में लूप रीजन की शुरुआत (समय)।
a376673f|- **TURB**: FIELD मोड: उस बिंदु की स्पीड और हलचल जो पढ़ने की पोज़ीशन और पिच चलाता है।
4a33a9af|- **विंडो**: माइक्रोफ़ोन: दाने जितना ऑडियो पढ़ते हैं उसकी लंबाई, 2 से 120 सेकंड। एक मिनट से ज़्यादा के लिए रिकॉर्डिंग चलती होनी चाहिए।
593fa5c0|## Charon
ea638533|पैरामीट्रिक इक्वलाइज़र: आठ बैंड (बेल, शेल्फ़, पास फ़िल्टर, नॉच, टिल्ट) कर्व के रूप में, एनालाइज़र, M/S और L/R के साथ।
f3795102|### बैंड
080b6e97|खुला बैंड: चालू, प्रकार, फ़्रीक्वेंसी, गेन, Q, ढलान, साइड और सोलो। कर्व पर उसका बिंदु खींचें।
ad331ffd|### EQ
bb22e283|पूरा इक्वलाइज़र: स्टीरियो मोड, आउटपुट, A/B तुलना, प्रीसेट, एनालाइज़र, रीसेट।
3ea65873|- **A/B**: तुलना के लिए दो सेटिंग्स, A और B, के बीच बदलता है; जो नहीं सुनी जा रही वह रखी रहती है।
d08e5e36|- **एनालाइज़र**: कर्व के पीछे का स्पेक्ट्रम: प्लेहेड पर का ट्रैक Charon से पहले, बाद में, दोनों, या बंद।
7ea7f920|- **बेल**: बेल (पीक): अपनी फ़्रीक्वेंसी के आसपास का हिस्सा बढ़ाता या घटाता है।
b888567c|- **बूस्ट**: बैंड 1 का बूस्ट (+) या कट (−), ±24 dB: बेल, शेल्फ़ और टिल्ट। पास फ़िल्टर और नॉच में यह नहीं है।
130ed3fc|- **BP**: बैंड-पास: अपनी फ़्रीक्वेंसी के आसपास का हिस्सा ही रखता है।
"""

    private const val MANUAL_HI_3 = """
58b4c046|- **कॉपी करें**: सुनी जा रही सेटिंग को दूसरी में कॉपी करता है (A से B, या B से A)।
c1ce2ef9|- **फ़्रीक्वेंसी**: बैंड 1 की फ़्रीक्वेंसी, 20 Hz से 20 kHz: बेल, नॉच या बैंड-पास का केंद्र; शेल्फ़ या पास फ़िल्टर का मोड़।
eb6e7153|- **HI**: हाई शेल्फ़: अपनी फ़्रीक्वेंसी से ऊपर का सब कुछ बढ़ाता या घटाता है।
ac8019b3|- **HP**: हाई-पास: अपनी फ़्रीक्वेंसी से नीचे का हटाता है (12 से 48 dB प्रति ऑक्टेव)।
0024387f|- **LO**: लो शेल्फ़: अपनी फ़्रीक्वेंसी से नीचे का सब कुछ बढ़ाता या घटाता है।
fcb3ef9b|- **LP**: लो-पास: अपनी फ़्रीक्वेंसी से ऊपर का हटाता है (12 से 48 dB प्रति ऑक्टेव)।
1b200a7a|- **मोड**: स्टीरियो: हर बैंड दोनों चैनलों पर। बायां/दायां: हर चैनल के अलग बैंड। Mid/Side: बैंड बीच (L+R) पर या किनारों (L−R) पर।
06c0cb80|- **नॉच**: नॉच: एक पतला हिस्सा हटाता है (हम, सीटी, कोई गूंज)।
fda7999e|- **चालू**: बैंड 1 चालू या बंद; बंद होने पर कुछ नहीं करता (उसकी सेटिंग्स रखी रहती हैं)।
3b674b71|- **आउटपुट**: बैंड के बाद का लेवल, ±24 dB: पहले और बाद की आवाज़ बराबर करने के लिए (A/B कान से, वॉल्यूम से नहीं)।
6ac9b22a|- **PK**: बेल (पीक): अपनी फ़्रीक्वेंसी के आसपास का हिस्सा बढ़ाता या घटाता है।
54889451|- **प्रीसेट**: शुरुआती बिंदु (वोकल, लो कट, हवा, हम नॉच, M/S…) और आपके सेव किए प्रीसेट।
4324a72f|- **Q**: बैंड 1 की चौड़ाई, 0.1 से 18: कम = चौड़ा और कोमल, ज़्यादा = पतला (बेल, नॉच); पास फ़िल्टर में 0.71 से ऊपर एक गूंजती चोटी।
1270783e|- **रीसेट**: हर बैंड अपनी डिफ़ॉल्ट पर (सपाट), स्टीरियो मोड, आउटपुट 0 dB।
e55dc738|- **सेव करें**: सुनी जा रही सेटिंग को इस सेशन के प्रीसेट के रूप में सेव करता है (नया, या आपके किसी प्रीसेट की जगह)।
d543855b|- **साइड**: बायां/दायां या Mid/Side मोड में: बैंड 1 दोनों तरफ़, सिर्फ़ बाईं (या mid) पर, या सिर्फ़ दाईं (या side) पर काम करता है।
9b0e5165|- **ढलान**: हाई-पास या लो-पास के रूप में बैंड 1 की ढलान: 12, 24, 36 या 48 dB प्रति ऑक्टेव।
db0d9234|- **सोलो**: एक बैंड अकेले सुनें (उसका हिस्सा बैंड-पास की तरह, या पास फ़िल्टर खुद), ताकि पता चले क्या काटना है। प्रोसेस करें इसे नज़रअंदाज़ करता है।
e73de0f2|- **झुकाव**: टिल्ट: पूरे स्पेक्ट्रम को अपनी फ़्रीक्वेंसी पर घुमाकर आवाज़ ज़्यादा चमकदार या गहरी।
88310cc6|- **प्रकार**: बैंड 1 का आकार: बेल, लो या हाई शेल्फ़, हाई-पास या लो-पास, बैंड-पास, नॉच, या टिल्ट (पूरे स्पेक्ट्रम को अपनी फ़्रीक्वेंसी पर झुकाता है)।
12d13631|## Wagner
7d7953cc|रिवर्ब: कमरे (रूम, हॉल, प्लेट, चैंबर, कैथेड्रल, एम्बिएंस) या इंपल्स रिस्पॉन्स WAV से कन्वोल्यूशन।
cb711ddd|### जगह
f1048ced|मोड, कमरा, उसका डिके, साइज़, प्री-डिले, फैलाव, मॉड्यूलेशन, चौड़ाई और मिक्स।
ff1a3101|### रंग
eb8d9db3|शुरुआती रिफ़्लेक्शन, नीचे और ऊपर का डिके, डैम्पिंग, डकिंग, फ़्रीज़ और उल्टा।
988f014b|### IR
96a7827a|कन्वोल्यूशन: इंपल्स रिस्पॉन्स WAV इंपोर्ट करें, ट्रिम करें, नॉर्मलाइज़ करें या उल्टा करें।
d43aa4c2|- **डैम्पिंग**: ऊंची फ़्रीक्वेंसी का सोखना, 0 से 0.95: ज़्यादा = गहरी, नरम दीवारें।
297cc61b|- **फैलाव**: शुरुआती आवाज़ का फैलाव, 0 से 1: कम = अलग-अलग गूंज, ज़्यादा = चिकनी परत।
b98bba25|- **डकिंग**: सूखी आवाज़ तेज़ हो तो रिवर्ब कम करता है और खाली जगहों में उसे खिलने देता है: शब्द और अटैक ज़्यादा साफ़।
b374f9ff|- **शुरुआती रिफ़्लेक्शन**: शुरुआती रिफ़्लेक्शन बनाम बाद का रिवर्ब: 0 = सिर्फ़ पूंछ, 1 = सिर्फ़ पहले रिफ़्लेक्शन (नज़दीकी, कमरे की दीवारें)।
d71ea7fd|- **फ़्रीज़**: रिवर्ब को जैसा है वैसा अनंत तक रोके रखता है; जो आता है वह अब अंदर नहीं जाता। किसी भी पल से एक पैड।
28afa8a6|- **ऊंचा डिके**: डिके टाइम की तुलना में ऊंची आवाज़ें कितनी देर गूंजें: ×1 से कम पर पूंछ ढलते हुए गहरी होती है (3 kHz से ऊपर), असली कमरों की तरह।
a29d4aa0|- **इंपोर्ट**: इंपल्स रिस्पॉन्स के लिए एक WAV चुनता है (प्रोजेक्ट में कॉपी होती है); मोड कन्वोल्यूशन हो जाता है।
d8a1bc3c|- **IR लंबाई**: इंपल्स रिस्पॉन्स का सिर्फ़ इतना हिस्सा इस्तेमाल करता है (off = पूरा, 20 सेकंड तक): छोटी पूंछ।
16321f9f|- **IR उल्टा**: इंपल्स रिस्पॉन्स उल्टा बजाता है: जगह मरने के बजाय उभरती है।
ce385702|- **IR शुरुआत**: इंपल्स रिस्पॉन्स की शुरुआत छोड़ देता है (उससे पहले की चुप्पी, या सीधी आवाज़)।
876cbbac|- **नीचा डिके**: डिके टाइम की तुलना में नीची आवाज़ें कितनी देर गूंजें: ×2 = 200 Hz से नीचे दोगुना (गर्म), ×0.5 = आधा (कसा हुआ)।
4477999c|- **मिक्स**: सूखी और प्रोसेस की गई आवाज़ का संतुलन, 0 से 1।
d722ada8|- **मॉड**: डिले लाइनों का धीमा मॉड्यूलेशन, 0 से 1: धातु जैसी झनझनाहट हटाता है, कोरस जैसी झिलमिल जोड़ता है।
bc8b994d|- **मोड**: एल्गोरिदमिक (कमरे) या कन्वोल्यूशन: इंपल्स रिस्पॉन्स WAV से किसी असली जगह या उपकरण की आवाज़।
2a40904c|- **नॉर्मलाइज़**: इंपल्स रिस्पॉन्स को एक मानक ऊर्जा पर लाता है, ताकि उसकी आवाज़ इस पर निर्भर न रहे कि वह कैसे रिकॉर्ड हुआ।
bc43655e|- **प्री-डिले**: रिवर्ब शुरू होने से पहले का अंतर, 0 से 250 ms (सूखी आवाज़ को कमरे से अलग करता है)।
d344e049|- **उल्टा**: उल्टा रिवर्ब (सिर्फ़ प्रोसेस करें): पूंछ हर आवाज़ के पीछे आने के बजाय उसकी ओर उभरती है।
c06ba83c|- **रूम**: कमरा: उसकी देरी और शुरुआती रिफ़्लेक्शन। एक चुनने पर उसके सुझाए डिके, साइज़, प्री-डिले और बाकी भी सेट हो जाते हैं।
b28737a7|- **RT60**: डिके टाइम: रिवर्ब को 60 dB गिरने में लगने वाले सेकंड, 0.1 से 30 सेकंड।
2ad85713|- **साइज़**: कमरे का साइज़, 0.3 से 3: देरी की लंबाइयों को बढ़ाता-घटाता है (बड़ा = ज़्यादा खुला और गूंज धीमी)।
a1f2aac5|- **टेल**: इनपुट के बाद जोड़ा गया अतिरिक्त समय, ताकि रिवर्ब पूरा गूंज सके, 0 से 30 सेकंड।
2c530e2a|- **चौड़ाई**: रिवर्ब की स्टीरियो चौड़ाई, 0 (मोनो) से 1।
0e999bf6|## Heisenberg
c8b50b95|डिले और डिस्टॉर्शन एक साथ: ऐसी गूंज जिसे हर दोहराव पर फ़िल्टर और पिच-शिफ़्ट किया जा सकता है, साथ में सैचुरेशन, वेव फ़ोल्डिंग और बिट क्रशिंग।
50995c7c|### डिले
9fe26897|गूंज: समय (फ़्री या टेम्पो से सिंक), हर तरफ़ का फ़ीडबैक, मिक्स, पिंग-पोंग, टैप।
1af9ee07|### लूप
bbe30979|हर दोहराव के साथ क्या होता है: फ़िल्टर, पिच, सैचुरेशन, डगमगाहट; फ़्रीज़; टेल।
3ada231e|### डिस्टॉर्शन
c81e36fa|डिस्टॉर्शन: आकार, ड्राइव, मिक्स, लेवल, बिट क्रशर, और 2x/4x ओवरसैंपलिंग।
bd2639d6|- **बिट**: बिट क्रशर का रिज़ॉल्यूशन, 1 से 16 बिट (कम = ज़्यादा खुरदरा)।
9af4f2f3|- **BPM**: वह टेम्पो जिसे सिंक वाले डिले मानते हैं (सेशन का, चलते समय सेट होता है)।
ef742271|- **ड्राइव**: सिग्नल को कर्व में कितनी ज़ोर से धकेला जाए, 0 से 1।
94d434b2|- **FB ड्राइव**: लूप के अंदर सैचुरेशन: हर दोहराव थोड़ा ज़्यादा गंदा और गोल।
ede45d0a|- **FB ऊंचा**: गूंज के लूप में हाई-पास फ़िल्टर (20 Hz से 2 kHz, 20 Hz पर 'off'): हर दोहराव पतला होता जाता है।
ce26c5f2|- **FB नीचा**: गूंज के लूप में लो-पास फ़िल्टर (200 Hz से 20 kHz, 20 kHz पर 'off'): हर दोहराव गहरा होता जाता है।
90c60836|- **फ़ीडबैक**: हर गूंज का कितना हिस्सा लौटे: 0 = एक ही गूंज, 0.95 = बहुत लंबी लकीरें।
09fad644|- **फ़ीडबैक R**: लिंक बंद होने पर दाईं ओर का फ़ीडबैक: एक तरफ़ ज़्यादा देर चलने वाले दोहराव।
a6b738fc|- **ग्रूव**: सिंक के साथ: सीधा, डॉटेड (×1.5) या ट्रिपलेट (×2/3)।
16ef66a7|- **फ़्रीज़**: डिले में जो है उसे रोककर अनंत तक दोहराता है; इनपुट अंदर जाना बंद हो जाता है।
4f9110bc|- **लेवल**: डिस्टॉर्शन के बाद आउटपुट लेवल, -24 से +12 dB।
e22c0879|- **लिंक**: चालू: दोनों तरफ़ फ़ीडबैक से दोहराती हैं। बंद: दाईं ओर की अपनी मात्रा (फ़ीडबैक R)।
4d61c835|- **मिक्स**: सूखी आवाज़ और गूंज का संतुलन, 0 से 1।
cfb0abd0|- **मॉड गहराई**: डिले टाइम को इतना तक डगमगाता है: कोरस या टेप जैसे दोहराव।
f71ba03c|- **मॉड रेट**: मॉड गहराई समय को कितनी तेज़ी से डगमगाती है।
cbd78e06|- **क्रम**: डिस्टॉर्शन डिले से पहले (pre) आए या बाद (post)।
5574ee19|- **पिंग**: पिंग-पोंग: गूंज बाएं और दाएं के बीच बारी-बारी आती है।
91e583fd|- **क्वालिटी**: डिस्टॉर्शन को 2× या 4× रेट पर चलाता है: HARD और FOLD कर्कश एलियासिंग बनाना बंद कर देते हैं। थोड़ा ज़्यादा CPU।
c5ee89b6|- **रेट**: बिट क्रशर का सैंपल होल्ड, 1 से 64 (ज़्यादा = कम असरदार सैंपल रेट)।
346c8aa1|- **आकार**: डिस्टॉर्शन कर्व: सॉफ़्ट क्लिप, हार्ड क्लिप, असमान, वेव फ़ोल्ड या बिट क्रश। अभी ओवरसैंपलिंग नहीं: हार्ड, फ़ोल्ड और क्रश में एलियासिंग होती है।
2d4f039f|- **खिसकाएं**: हर दोहराव पर फिर से लगने वाला पिच शिफ़्ट, -12 से +12 सेमीटोन (चढ़ते या उतरते घुमाव)।
b6a31242|- **सिंक**: सेशन के टेम्पो पर नोट वैल्यू के रूप में डिले (1/4 = एक बीट)। फ़्री: समय ms में।
e2e63e62|- **टेल**: इनपुट के बाद जोड़ा गया अतिरिक्त समय, ताकि गूंज पूरी हो सके, 0 से 10 सेकंड।
36ccd732|- **टैप**: 1 से 4 गूंज समय में बराबर बंटी, बारी-बारी से दोनों तरफ़, बाद वाली ज़्यादा तेज़: रिदम पैटर्न।
d344d8cb|- **समय**: गूंजों के बीच का समय, 1 से 2000 ms।
ff74207b|## Guglielmo
acc79453|नॉइज़ और ड्रोन जनरेटर (ऑडियो की ज़रूरत नहीं): गूंजने वाले फ़िल्टरों का बैंक, माइक्रो-ऑसिलेटरों की दीवार, अराजकता और फ़ीडबैक।
63c64c93|### बैंक
1133c353|गूंजने वाला बैंक: नॉइज़ एक मूल स्वर के पार्शियल पर गूंजता है।
a8531c1f|### दीवार
b25014da|हार्मोनिक्स के आसपास हल्के से बेसुरे ऑसिलेटरों की दीवार।
224a6e30|### अराजकता (एडवांस्ड)
40d5637c|पिचों की अराजक हरकत (Lorenz, Rössler, Hénon, लॉजिस्टिक), रैंडम चाल, फ़ीडबैक लूप।
0825730f|### चोट
007cc859|ड्रोन के ऊपर ठोके गए तार, घंटियां या धातु की छड़ें: क्या ठोकता है, कितनी बार, कितनी देर गूंजती हैं।
145e870c|### आउट
384b4e44|नतीजे की लंबाई, स्टीरियो चौड़ाई, लेवल, फ़ेड और सीड।
e329438f|- **चमकीला**: ज़्यादा चमकदार: ऊंचे पार्शियल ज़्यादा देर चलते और तेज़ सुनाई देते हैं।
16dfc229|- **अराजकता**: Lorenz आकर्षक पिचों को कितना मोड़े, 0 से 1 (लगभग ±3 सेमीटोन तक)।
273f7de3|- **रंग**: उस नॉइज़ का रंग, 0 = सफ़ेद (चमकीला) से 1 = भूरा (गहरा)।
e4950aa4|- **रंग**: नॉइज़ का रंग: सफ़ेद (सपाट), गुलाबी (−3 dB/ऑक्टेव), भूरा (−6), नीला (+3), बैंगनी (+6); Blend = पहले की तरह रंग का मिश्रण।
ae795fb4|- **गिनती**: दीवार में माइक्रो-ऑसिलेटरों की संख्या, 0 से 128।
1a1e99f4|- **एक्साइटर**: उन्हें क्या ठोकता है: छेड़ (तीखा), नॉइज़ का झोंका (सांस जैसा) या मैलेट (नरम)।
fd798f77|- **फ़ेड**: फ़ेड इन और आउट, सेकंड में।
1cb5fbe4|- **फ़ीडबैक**: सैचुरेट होने वाला क्रॉस-फ़ीडबैक लूप, 0 से 1: हुंकार और खुरदरापन जोड़ता है।
c4778422|- **हिट**: लगभग प्रति सेकंड कितनी चोटें (रैंडम अंतराल पर)।
6fb09a89|- **लंबाई**: नतीजे की लंबाई सेकंड में।
3d8b4138|- **लेवल**: माइक्रो-ऑसिलेटरों की दीवार का लेवल, 0 से 1।
98af5eb2|- **मोड**: मूल स्वर के कितने पार्शियल गूंजें, 1 से 16।
b0afe9de|- **नॉइज़**: बैंक को उत्तेजित करने वाले नॉइज़ का लेवल, 0 से 1।
30c4eda2|- **Q**: बैंक का रेज़ोनेंस, 5 से 1000: ज़्यादा = ज़्यादा शुद्ध, सीटी जैसे सुर।
cf43b9fa|- **रेट**: अराजक हरकत की स्पीड, 0.01 से 10 (1 = कुदरती स्पीड)।
4fd8da1b|- **कच्चा नॉइज़**: रंगीन नॉइज़ सीधे आउटपुट में (सिर्फ़ गूंजने वाले बैंक से होकर नहीं)।
3ba53cab|- **गूंज**: हर चोट कितनी देर गूंजे, सेकंड में (−60 dB तक)।
6c764736|- **मूल स्वर**: ड्रोन का मूल सुर, 20 से 2000 Hz।
bbc4c41d|- **फैलाव**: दीवार के ऑसिलेटरों का बेसुरापन, इतने सेंट तक (धड़कन, मोटाई)।
61a0c4b5|- **स्ट्रेच**: इनहार्मोनिसिटी, 0 से 1: 0 = शुद्ध हार्मोनिक्स, ज़्यादा = घंटी जैसे खिंचे पार्शियल।
e5f6edb1|- **चोट**: ड्रोन के ऊपर ठोके जाने वाले रेज़ोनेटर: छेड़ा गया तार, घंटी या धातु की छड़, मूल स्वर और उसके हार्मोनिक्स पर।
a9464042|- **चोट लेवल**: चोटों का लेवल।
6765b6fa|- **सिस्टम**: बैंक को मोड़ने वाला अराजक सिस्टम: Lorenz, Rössler (धीमे घुमाव), Hénon या लॉजिस्टिक मैप (ज़्यादा उछलता हुआ)।
8a8fa2e8|- **रैंडम वॉक**: हर पार्शियल धीमी रैंडम चाल (ब्राउनियन) में बहता है, ±2 सेमीटोन तक: एक जीवंत, अस्थिर ड्रोन।
837c4aa7|- **चौड़ाई**: स्टीरियो चौड़ाई, 0 से 1।
c825dbc0|## Velazquez
7b9b29e1|तस्वीर को आवाज़ में बदलता है (ऑडियो की ज़रूरत नहीं)। चार मोड रोशनी, रंग और कंट्रास्ट को पिच, आवाज़ की ऊंचाई, रिदम और जगह की तरह पढ़ते हैं।
273ed8b8|### इमेज
5fec040f|तस्वीर कैसे पढ़ी जाए: मोड, दिशा, लंबाई, रोशनी का रिस्पॉन्स और सीड।
3ae2c786|### मैप (एडवांस्ड)
05f777d3|तस्वीर की कौन-सी खूबी आवाज़, पैन, इवेंट और रंग के वज़न को चलाती है; उसे कितनी बारीकी से पढ़ा जाए।
9925d516|### ग्रेन
dac6fa5b|GRAIN मोड: तस्वीर से बना दानों का बादल।
f81f0dd5|### स्टेप
cbc9f841|STEP मोड: तस्वीर एक स्टेप सीक्वेंसर की तरह।
0d5f8363|### हार्मनी
9d7fd12a|HARMONY मोड: तस्वीर पर चलती खिड़की के रंग, एक कॉर्ड की तरह।
517f9dbc|### पिच (एडवांस्ड)
10fe3723|पिच का अक्ष: सबसे नीची और सबसे ऊंची फ़्रीक्वेंसी, पंक्तियां, अक्ष का प्रकार, मूल स्वर और सप्तक।
85643135|### आवाज़ (एडवांस्ड)
3b1c84f0|स्टीरियो चौड़ाई, हार्मोनिक्स, लेवल और फ़ेड।
58ad589c|- **अक्ष**: LOG: पंक्तियों के बीच बराबर संगीतमय दूरी। LIN: Hz में बराबर दूरी।
77536ced|- **BPM**: स्टेप का टेम्पो।
1db4b36d|- **रंग किससे**: GRAIN में दाने की लंबाई, STEP में नोट की लंबाई और HARMONY में वज़न क्या तय करे: पहले की तरह सैचुरेशन।
30cb2d6c|- **घनत्व**: अच्छी रोशनी वाले कॉलम के लिए प्रति सेकंड दानों की मात्रा।
c9a388c2|- **डिट्यून**: हर नोट के दो ऑसिलेटरों के बीच डिट्यून, सेंट में (एक कोरस)।
f77690be|- **किनारे**: लोकल कंट्रास्ट (किनारे, बनावट) कितने दाने जोड़े, 0 से 4।
25c64807|- **इवेंट किससे**: GRAIN: लेवल के अलावा क्या दाने जोड़े: पहले की तरह किनारे, या कोई और खूबी।
92244f64|- **गामा**: रोशनी का रिस्पॉन्स, 0.25 से 4: 1 से ऊपर सिर्फ़ सबसे चमकीले हिस्से बजते हैं, 1 से नीचे मध्यम टोन उभरते हैं।
ced0809a|- **गेट**: किसी खाने को नोट बजाने के लिए कितनी रोशनी चाहिए, 0 से 1।
ac288222|- **ग्लाइड**: कॉर्ड कितनी नरमी से बदले, सेकंड में।
ebcc451c|- **ग्रेन**: दाने की बुनियादी लंबाई (ms); चटक रंग छोटे दाने बनाते हैं, स्लेटी रंग लंबे।
76351688|- **ऊंचा**: सबसे ऊंची पिच (ऊपरी पंक्ति), Hz में।
50e8ba1f|- **ह्यूमन**: हर नोट की टाइमिंग में रैंडम खिसकाव, 10 ms तक।
21a22ba8|- **उल्टा करें**: अंधेरा तेज़ बजता है और रोशनी चुप हो जाती है।
c9a8204b|- **जिटर**: हर दाने का रैंडम डिट्यून, सेंट में।
c740048f|- **लंबाई**: नतीजे की लंबाई, 1 से 300 सेकंड; तस्वीर उस पर खिंचती है (STEP अपना पैटर्न दोहराता है)।
82cb99da|- **लेवल**: आउटपुट लेवल dB में।
5ba71719|- **लेवल किससे**: तस्वीर की कौन-सी खूबी आवाज़ की ऊंचाई (और STEP के नोट) बनाती है: पहले की तरह रोशनी, या रंग, किनारे…
ddb566b8|- **नीचा**: सबसे नीची पिच (निचली पंक्ति), Hz में।
e50d1635|- **मोड**: SPECTRAL: तस्वीर स्पेक्ट्रोग्राम की तरह। GRAIN: दानों का बादल। STEP: स्टेप सीक्वेंसर। HARMONY: रंग कॉर्ड की तरह।
11f7e904|- **सप्तक**: STEP और HARMONY की रेंज सप्तकों में, 1 से 6।
5661605d|- **पैन किससे**: हर आवाज़ को बाएं-दाएं क्या रखे: मोड का डिफ़ॉल्ट (रंग; STEP: पिच), रोशनी, गर्माहट (लाल−नीला)…
231245be|- **प्रति बीट**: प्रति बीट स्टेप: 4 = सोलहवें नोट।
fae1557a|- **रिज़ॉल्यूशन**: तस्वीर से समय के कितने कॉलम पढ़े जाएं: कम = ज़्यादा मुलायम और मोटा; auto = मोड के हिसाब से।
8dfeb6d0|- **मूल स्वर**: STEP और HARMONY का मूल स्वर, Hz में।
34108387|- **पंक्तियां**: तस्वीर कितनी पिच पंक्तियों में बंटे, 4 से 128।
ced7315e|- **स्केल**: पंक्तियां किन नोटों से जुड़ें: क्रोमैटिक, मेजर, माइनर, पेंटाटोनिक या होल टोन।
20cb490b|- **स्कैन**: समय पढ़ने की दिशा: बाएं से दाएं, दाएं से बाएं, ऊपर से नीचे या नीचे से ऊपर।
890476f9|- **स्टेप**: तस्वीर कितने कॉलम (स्टेप) में कटे, 2 से 64।
b605578c|- **स्विंग**: हर दूसरे स्टेप को स्टेप के इतने हिस्से से देर करता है।
fcef6e66|- **टिम्बर**: शुद्ध साइन में दूसरा और तीसरा हार्मोनिक जोड़ता है, 0 से 1।
a2553d94|- **वॉइस**: कॉर्ड के कितने नोट एक साथ बजें, 1 से 12।
bfc3ecfe|- **चौड़ाई**: रंग आवाज़ को स्टीरियो में कितना फैलाएं, 0 (मोनो) से 1।
2110a1d9|- **विंडो**: तस्वीर पर चलने वाली खिड़की की चौड़ाई, तस्वीर की चौड़ाई के हिस्से के रूप में।
b73401aa|## Field
f97e7480|किसी सीड का गणितीय फ़ील्ड, सुना और देखा हुआ (ऑडियो की ज़रूरत नहीं): फ़्री और ग्लाइड करता, या टेम्पो पर, ग्रिड पर।
b9f699bf|### FIELD
2d48039d|सीड, फ़ील्ड का प्रकार, उसे पढ़ने वाली आवाज़ और लेवल।
d4326bac|### समय
e8e12993|फ़्री (सेकंड में लंबाई) या टेम्पो पर: बार, स्टेप, टेम्पो और ताल।
0c6cb846|- **बार**: टेम्पो पर: कितने बार चले, 1 से 256।
13efc23f|- **बीट**: टेम्पो पर: प्रति बार बीट, 1 से 32; 0 = प्रोजेक्ट की ताल।
0f0185ba|- **BPM**: टेम्पो पर: प्रति मिनट बीट, 20 से 400; project = प्रोजेक्ट का टेम्पो।
6706bb02|- **परिवार**: फ़ील्ड का प्रकार: सीड का अपना, या फ़्रैक्टल, सर्पिल, ग्रिड, इंटरफ़ेरेंस, अराजक, हाइब्रिड।
ee3c57d4|- **लंबाई**: फ़्री: उसकी लंबाई, 1 से 600 सेकंड; seed's = सीड की अपनी (30 से 180 सेकंड)।
d32dcd46|- **लेवल**: नतीजे का आउटपुट लेवल, dB में।
c8439ccd|- **स्टेप**: टेम्पो पर: मुलायम, या हर क्वार्टर, एट्थ, एट्थ ट्रिपलेट या सोलहवें पर पढ़ा और बजाया गया।
62460b60|- **समय**: फ़्री: लंबाई जितना चलता है और ग्लाइड करता है। टेम्पो: टेम्पो पर बार जितना चलता है और ग्रिड पर गिरता है।
785e948d|- **वॉइस**: हार्मोनिक: एक आवाज़ और उसके हार्मोनिक्स। एन्सेम्बल: मूल सुर, पार्शियल, सब और दानेदार नॉइज़। या सीड की अपनी।
d3f92695|## Biology
452f97eb|चुने गए ट्रैक के ऊपर एक साउंड जीव उगाता है: दाने, गूंजते जीव और प्रतिध्वनियों का बादल जो ट्रैक को सुनते हैं।
1802b539|### बढ़त
f2c53956|जीव कितना, उसके नीचे मूल कितना, और सीड।
137c3b76|### प्रगति
abe9d7ee|ऑडियो की शुरुआत और अंत में उसकी ताकत, और बीच का कर्व।
ce7e9b78|- **अंत में**: ऑडियो के अंत में उसकी ताकत, 0 से 1।
37284a0c|- **शुरुआत में**: ऑडियो की शुरुआत में जीव की ताकत, 0 से 1।
fda72352|- **कर्व**: एक ताकत से दूसरी तक कैसे जाए: 1 से कम पर जल्दी, 1 से ज़्यादा पर देर से।
07e576ee|- **घनत्व**: जीव कितना बढ़े: दाने, जीव और प्रतिध्वनियां, 0 से 1।
8af6f116|- **मूल**: जीव के नीचे मूल ऑडियो कितना रहे, 0 से 1।
99d754f6|## Slicer
012c1571|चुने गए ट्रैक को टुकड़ों में काटता है (बराबर, अटैक पर, चुप्पी पर, टेम्पो ग्रिड पर या हाथ से), उन्हें एडिट और फिर से सजाता है। ट्रैक नहीं बदलता।
1d447e68|### कट करें
fb60add2|कट कहां पड़ें, बंटवारे, और टुकड़ों का क्रम कैसे बदले और उल्टा हो।
dfada442|### स्लाइस
0be41e4c|एक बार में एक टुकड़ा (वेव पर उस पर टैप करें): लेवल, म्यूट, पलटें, डिलीट, दोहराएं; सारे टुकड़े फ़ाइलों के रूप में एक्सपोर्ट करें।
e1923543|### जोड़
5b68f7a0|टुकड़े कैसे जुड़ें: क्रॉसफ़ेड और उसका कर्व, माइक्रोफ़ेड, अंतर, और क्या चुप टुकड़े रखे जाएं।
3619f281|### जगह (एडवांस्ड)
331ef3a3|टुकड़ों के बीच रैंडम चुप्पी, और ऐसे टुकड़े जो अगले पर चढ़कर साथ बजते हैं।
b1dcea1d|### बदलें (एडवांस्ड)
75a64999|कुछ टुकड़ों के लिए रैंडम पिच (सेमीटोन में, लंबाई वही) और स्पीड (पिच वही)।
cfda0965|- **साफ़ करें**: हर टुकड़े की सारी एडिटिंग हटाता है (लेवल, म्यूट, पलटना, डिलीट, दोहराना)।
b8145ccc|- **कट साफ़ करें**: हाथ से किए सारे कट हटाता है (MANUAL तब पूरे ट्रैक को एक टुकड़े की तरह बजाता है)।
a3d44b61|- **डिलीट करें**: यह टुकड़ा नतीजे और एक्सपोर्ट से बाहर रहता है।
dd12c599|- **बांटें**: हर टुकड़ा फिर से इतने बराबर हिस्सों में कटता है (1 = जैसा मिला): चोटों से रोल और हकलाहट।
56afec1e|- **एक्सपोर्ट**: हर टुकड़े को आपके चुने फ़ोल्डर में अलग WAV के रूप में क्रम से सेव करता है, उसके लेवल और पलटाव के साथ; अनछुए टुकड़े बिल्कुल वैसे ही रहते हैं।
338ee30c|- **पलटें**: यह टुकड़ा हमेशा उल्टा बजता है (उल्टा का रैंडम नतीजा जो भी हो)।
942679ca|- **गैप**: टुकड़ों के बीच डाली गई चुप्पी, 0 से 2000 ms (गैप होने पर क्रॉसफ़ेड फ़ेड इन/आउट बन जाता है)।
2aee53ed|- **ग्रिड**: GRID: ऑडियो की शुरुआत से, सेशन के टेम्पो पर हर स्टेप का एक टुकड़ा (बार या बीट के हिस्से)।
c59e93fc|- **लेवल**: इस टुकड़े का लेवल, −48 से +12 dB।
bc5de88a|- **माइक्रोफ़ेड**: हर टुकड़े के किनारे पर छोटा फ़ेड, एक्सपोर्ट किए टुकड़ों पर भी: सख्त कट पर क्लिक नहीं (0 = बिल्कुल वही सैंपल)।
948ed872|- **न्यूनतम चुप्पी**: SILENCE: दो आवाज़ों को अलग करने वाला सबसे छोटा शांत हिस्सा; इससे छोटे ठहराव टुकड़े के अंदर रहते हैं।
e44e62de|- **मोड**: कट कहां पड़ें: बराबर टुकड़े, अटैक पर, चुप्पी के आसपास, टेम्पो ग्रिड पर, या हाथ से (वेव को देर तक दबाएं)।
"""

    private const val MANUAL_HI_4 = """
bf1ed057|- **म्यूट**: यह टुकड़ा अपनी जगह रखता है पर चुप रहता है।
48f4a0f8|- **क्रम**: ORIG क्रम रखता है, SHUFFLE उसे मिलाता है (सीड के साथ), BACKWARD टुकड़ों को आखिरी से पहले तक बजाता है।
345cbeef|- **ओवरलैप**: किसी टुकड़े के अगले पर चढ़ने की संभावना: अगला इसके खत्म होने से पहले शुरू होता है और दोनों साथ बजते हैं।
c6297f46|- **ओवरलैप लंबाई**: दोनों टुकड़े कितनी देर साथ बजें, 1 से 4000 ms।
2ce30cf1|- **ओवरलैप सीमा**: छोटे टुकड़े का ज़्यादा से ज़्यादा कितना हिस्सा ओवरलैप ढक सकता है, 5% से 100%, ताकि छोटे टुकड़े दब न जाएं।
7d66492c|- **पिच**: किसी टुकड़े के ट्रांसपोज़ होने की संभावना (लंबाई वही रहती है)।
3fdfa7be|- **पिच ऊपर**: सबसे ऊंचा ट्रांसपोज़, सेमीटोन में (-24 से +24)। हर चुने टुकड़े को नीचे और ऊपर की सीमा के बीच पूरे सेमीटोन मिलते हैं।
1c6a124c|- **पिच नीचे**: सबसे नीचा ट्रांसपोज़, सेमीटोन में (-24 से +24)।
f271adf9|- **दोहराएं**: यह टुकड़ा इतनी बार और, एक के बाद एक बजता है (किसी भी क्रम बदलाव से पहले)।
ab4f60c7|- **उल्टा**: हर टुकड़े के उल्टा बजने की संभावना।
ea02fffc|- **सेंस**: ONSETS: कितना छोटा अटैक भी कट करे। कम = सिर्फ़ तेज़ चोटें, ज़्यादा = हर छोटा बदलाव।
7f24648d|- **आकार**: क्रॉसफ़ेड कर्व: बराबर पावर (डिफ़ॉल्ट), लीनियर या S-कर्व (दोनों आगे चलती सामग्री का लेवल बनाए रखते हैं)।
61bdcf53|- **चुप्पी लंबाई**: उन चुप्पियों की लंबाई, 1 से 4000 ms।
292c0c1a|- **चुप्पी बदलाव**: हर चुप्पी कितनी रैंडम छोटी हो: 0% = हमेशा चुप्पी लंबाई, 100% = 0 से उस तक कुछ भी।
0729dd2b|- **चुप्पी**: हर टुकड़े के बाद चुप्पी की संभावना (गैप के अलावा)।
3a3a8396|- **चुप**: KEEP सारे टुकड़े रखता है, DROP थ्रेशोल्ड से धीमे टुकड़े हटाता है।
da251869|- **साइज़ बदलाव**: टुकड़ों की लंबाई कितनी अलग हो: 0% = बराबर, 100% = ±90% तक बदलाव।
40506122|- **स्लाइस**: एडिट हो रहा टुकड़ा, कट में उसके नंबर से (या वेव पर उस पर टैप करें)।
346c0243|- **स्लाइस**: ट्रैक कितने टुकड़ों में कटे, 2 से 512।
c46dfd58|- **स्पीड**: किसी टुकड़े के तेज़ या धीमा बजने की संभावना (पिच वही रहती है)।
d98957f3|- **स्पीड मात्रा**: स्पीड कितनी बदल सकती है: 50% = 0.5x से 2x, 100% = 0.25x से 4x।
a35dff0f|- **टेम्पो**: सेशन का टेम्पो और ताल जिसे ग्रिड मानता है (प्रोजेक्ट सेटिंग्स में बदलें)।
990271e7|- **थ्रेशोल्ड**: वह लेवल जिसके नीचे टुकड़ा चुप माना जाता है, dB RMS में।
8065aec6|- **क्रॉसफ़ेड**: हर जोड़ पर बराबर पावर वाला क्रॉसफ़ेड, 0 से 200 ms (0 = सख्त कट)।
07a8d3ab|## Merge
8014c9b7|सात तक ट्रैकों को टुकड़ा-टुकड़ा करके एक नई आवाज़ में मिलाता है: A चुना हुआ ट्रैक है, B से G यहां चुने जाते हैं। यह कटों का सिलसिला है, जोड़ नहीं।
e2ed784f|### सोर्स
09be1dec|A और B, B का हिस्सा, हर एक कितने टुकड़ों में कटे, कितने टुकड़े; जोड़ें और ट्रैक लाता है।
f81b4214|### मिक्स
c617530f|एक बार में एक सोर्स (SRC): उसका लेवल, जगह और बजने की संभावना; C से G के लिए ट्रैक, वज़न और टुकड़े भी।
172a4f7f|### क्रम
cfdc2070|सोर्स कैसे बारी-बारी आएं, मिलें और उल्टे हों।
9f28b782|### ट्रांज़िशन
0a415931|क्रॉसफ़ेड और उसका कर्व, गैप, हर टुकड़े का एनवेलप, और नतीजा कितना लंबा हो।
f48940b1|- **A**: सोर्स A: चुना हुआ ट्रैक (बदलने के लिए दूसरा ट्रैक चुनें)।
86cded13|- **जोड़ें**: ऑडियो वाला एक और ट्रैक सोर्स के रूप में जोड़ता है (C, D… कुल सात तक) और उसे मिक्स में दिखाता है।
5d01f746|- **B**: सोर्स B: ऑडियो वाले दूसरे ट्रैकों के बीच बदलने के लिए टैप करें।
c137a9ca|- **B का हिस्सा**: B से लिए गए टुकड़ों का हिस्सा: 0% = सिर्फ़ A, 100% = सिर्फ़ B।
395466f5|- **संभावना**: इस सोर्स के हर टुकड़े के बजने की संभावना; बाकी अपनी जगह चुप रहते हैं।
58107a2e|- **संभावना A**: A के हर टुकड़े के बजने की संभावना; बाकी अपनी जगह चुप रहते हैं (सीड के साथ): टूटे, बिखरे पैटर्न।
4007c862|- **संभावना B**: B के हर टुकड़े के बजने की संभावना; बाकी अपनी जगह चुप रहते हैं (सीड के साथ)।
376138bd|- **एन्वेलप गहराई**: एन्वेलप कितना गहरा गिरे: 100% चुप्पी से, 50% सिर्फ़ आधे तक।
93d5a5f8|- **एन्वेलप**: हर टुकड़े का उसकी लंबाई पर लेवल: सपाट, उठता, गिरता या मेहराबदार। हर ट्रांज़िशन को आकार देता है।
a9a3d8d1|- **गैप**: टुकड़ों के बीच चुप्पी, 0 से 2000 ms।
1a30f469|- **लेवल**: नतीजे में इस सोर्स का लेवल।
9b1e7eb2|- **लेवल A**: नतीजे में A का लेवल (सिर्फ़ उसके टुकड़ों पर)।
18aee86e|- **लेवल B**: नतीजे में B का लेवल (सिर्फ़ उसके टुकड़ों पर)।
fca61a14|- **पैन**: इस सोर्स के टुकड़े बाएं-दाएं कहां बैठें (स्टीरियो नतीजा)।
f58f2f06|- **पैन A**: A के टुकड़े बाएं-दाएं कहां बैठें (स्टीरियो नतीजा)।
5c2af51f|- **पैन B**: B के टुकड़े बाएं-दाएं कहां बैठें (स्टीरियो नतीजा)।
c734c87c|- **पैटर्न**: ALT A और B को बराबर बारी-बारी रखता है, RANDOM रैंडम चुनता है, A>B पहले A, B>A पहले B।
9505ce63|- **टुकड़े**: नतीजे में कितने टुकड़े हों, 2 से 1024 (ज़रूरत हो तो सोर्स दोहराते हैं)।
df5e9029|- **हटाएं**: इस सोर्स को मर्ज से निकालता है (ट्रैक को छुआ नहीं जाता)।
cc227749|- **उल्टा**: हर टुकड़े के उल्टा बजने की संभावना।
0bac5bc9|- **आकार**: टुकड़ों के बीच क्रॉसफ़ेड कर्व: बराबर पावर (डिफ़ॉल्ट), लीनियर या S-कर्व।
b439c87b|- **शफ़ल**: NONE हर सोर्स का क्रम रखता है, EACH हर सोर्स को अलग से मिलाता है, ALL सारे टुकड़े एक साथ मिलाता है।
aef422da|- **साइज़ बदलाव**: हर सोर्स के अंदर टुकड़ों की लंबाई कितनी अलग हो।
a9ec92d7|- **स्लाइस**: यह सोर्स कितने टुकड़ों में कटे।
5161ebeb|- **स्लाइस A**: A कितने टुकड़ों में कटे, 2 से 256।
36b43c56|- **स्लाइस B**: B कितने टुकड़ों में कटे, 2 से 256।
b3bb8332|- **सोर्स**: मिक्स कौन-सा सोर्स दिखाए: A, B, C… में से गुज़रने के लिए टैप करें।
36523a24|- **सिंक**: FREE: टुकड़े जितने टुकड़े। A, LONGEST, SHORTEST: उस सोर्स जितना लंबा; उस तक पहुंचने तक टुकड़े जुड़ते हैं।
f1e38932|- **ट्रैक**: वह ट्रैक जिसे यह सोर्स पढ़ता है: ऑडियो वाले अगले खाली ट्रैक के लिए टैप करें।
088f559b|- **वज़न**: यह सोर्स कितनी बार इस्तेमाल हो, A (1 − B का हिस्सा) और B (B का हिस्सा) के पैमाने पर।
fb1ad0dd|- **क्रॉसफ़ेड**: हर जोड़ पर बराबर पावर क्रॉसफ़ेड, 0 से 200 ms।
280284ab|## Twilight
81976f84|चुने गए ट्रैक की सटीक एडिटिंग और रिस्टोरेशन। टाइमलाइन पर चुनें (देर तक दबाकर खींचें); प्रोसेस करें चुना हुआ ऑपरेशन लगाता है।
3a932df3|### एडिट करें
1e5d292a|चुनाव, क्लिपबोर्ड, सजावट और पेस्ट, सब रीजन पर: सैंपल तक सटीक, तुरंत पूर्ववत।
78e910f4|### लेवल
f64eaf25|गेन, नॉर्मलाइज़, लंबाई और कर्व के साथ फ़ेड इन और फ़ेड आउट, एनवेलप, DC, सॉफ़्ट क्लिप, माप।
59c74c70|### डायनेमिक्स
c185f361|चुनाव पर गेट, एक्सपैंडर, कंप्रेसर और ट्रू-पीक लिमिटर।
766351cd|पिच वही रखकर टेम्पो, लंबाई वही रखकर पिच, टेप स्पीड, किसी लंबाई में फ़िट, एक BPM से दूसरे BPM तक।
b7673242|### ठीक करें
051f73e4|नॉइज़ कम करना, हम हटाना, क्लिक हटाना, पॉप हटाना, क्लिपिंग ठीक करना, रंबल, आवाज़ की सफ़ाई और चुप्पियां।
8ebd98d4|### विश्लेषण
c4542c26|टाइमलाइन ट्रैक को कैसे दिखाए (वेव, स्पेक्ट्रोग्राम, स्पेक्ट्रम), माप और पहले/बाद का मैप।
d3a2f91f|### चैनल (एडवांस्ड)
08260f36|अदला-बदली, मोनो, एक तरफ़, पोलैरिटी, बैलेंस, ट्रैकों में बांटना, मोनो और स्टीरियो फ़ाइलें।
aed0fcd5|### निशान (एडवांस्ड)
186fdd67|मार्कर: जोड़ें, उनके बीच जाएं, हटाएं; ऑडियो में मिले अटैक और बीट।
46a941d1|### इतिहास (एडवांस्ड)
324c99dd|हर कदम जो पूर्ववत हो सकता है, नया पहले: किसी पर भी वापस जाएं।
9ef08406|- **+ मार्कर**: प्लेहेड पर एक मार्कर।
cb2489db|- **सभी**: पूरा ट्रैक चुनता है।
47192ed9|- **विश्लेषण करें**: चुनाव का औसत स्पेक्ट्रम और उसकी सबसे तेज़ फ़्रीक्वेंसी (स्पेक्ट्रम व्यू में दिखती है)।
0b76c88d|- **अटैक**: चुनाव (या ट्रैक) में मिले हर अटैक पर एक मार्कर।
76e7057a|- **B/A मैप**: टाइमलाइन के निचले दाएं कोने में छोटा पहले/बाद मैप दिखाता या छिपाता है।
c7e0871d|- **वापस**: इस कदम से पहले पर लौटता है (यह और इसके बाद का सब पूर्ववत हो जाता है)।
2a8cf5ab|- **बीट**: ऑडियो का टेम्पो नापता है, बीट मार्क करता है और टेम्पो को BPM → BPM के FROM में रखता है।
9c6f705d|- **चैनल**: रेंडरिंग ऑपरेशन और पोलैरिटी किन चैनलों पर लगें: दोनों, सिर्फ़ बायां या सिर्फ़ दायां।
1957a6c0|- **साफ़ करें**: चुनाव हटाता है।
be000995|- **एन्वेलप साफ़ करें**: चुनाव जिन रीजन को छूता है उनके वॉल्यूम एनवेलप हटाता है।
af93c694|- **निशान साफ़ करें**: सारे मार्कर हटाता है।
de1666da|- **कॉपी करें**: चुनाव को क्लिपबोर्ड में रखता है (कोई ऑडियो कॉपी नहीं होता: रीजन उन्हीं फ़ाइलों की ओर इशारा करते हैं)।
1983cd56|- **क्रॉप**: पूरे ट्रैक में से सिर्फ़ चुनाव रखता है।
922b0430|- **कट करें**: चुनाव हटाकर क्लिपबोर्ड में रखता है।
9acd70b5|- **निशान डिलीट**: प्लेहेड के सबसे पास वाला मार्कर हटाता है।
08f78cfe|- **डिलीट करें**: चुनाव हटाता है; रिपल के साथ बाद वाला हिस्सा खाली जगह भर देता है।
64ec1be3|- **डुप्लिकेट**: चुनाव की कॉपी उसके ठीक बाद रखता है।
a77fa3dc|- **किनारा इन**: प्लेहेड के सबसे पास वाले रीजन की शुरुआत प्लेहेड पर ले आता है।
b87265d6|- **किनारा आउट**: प्लेहेड के सबसे पास वाले रीजन का अंत प्लेहेड पर ले आता है।
4b21179f|- **अंत**: चुनाव का अंत सेकंड में: टाइप करें, या 10 ms से खिसकाएं।
b1817674|- **भूल जाएं**: प्रोफ़ाइल भूल जाता है; तब नॉइज़ कम करना उसे सबसे शांत हिस्सों से अंदाज़ा लगाता है।
58d190ed|- **डालें**: चुनाव की शुरुआत पर उतनी ही लंबी चुप्पी डालता है।
68a72baa|- **जोड़ें**: एक-दूसरे को आगे बढ़ाने वाले रीजन जोड़ता है; बाकी एक फ़ाइल में रेंडर होते हैं।
78f63a8d|- **सिर्फ़ L**: दोनों तरफ़ बायां हिस्सा।
d1e29a94|- **सीखें**: चुनाव से नॉइज़ प्रोफ़ाइल सीखता है: ऐसा ठहराव चुनें जिसमें सिर्फ़ नॉइज़ हो।
f9762bf0|- **लंबाई**: चुनाव की लंबाई सेकंड में (शुरुआत वहीं रहती है)।
f7318fd0|- **लूप**: चुनाव पर लूप मार्कर लगाता है और लूप चालू करता है।
13f6051f|- **निशान लगाएं**: चुप्पी की सेटिंग्स से मिली हर चुप्पी पर एक मार्कर।
0148eb7b|- **निशान ▶**: प्लेहेड को अगले मार्कर पर ले जाता है।
7de776f9|- **मिलाएं**: A/B मूल को नतीजे जितनी आवाज़ पर बजाता है (निष्पक्ष तुलना), या जैसा है वैसा।
802ce5bb|- **मापें**: चुनाव का पीक, ट्रू पीक, RMS, DC, लाउडनेस (LUFS) और क्लिप हुए सैंपल।
15c7e801|- **मोनो**: बाएं और दाएं का औसत, दोनों तरफ़।
95147768|- **ले जाएं**: चुनाव को प्लेहेड पर ले जाता है।
bc4090b1|- **सामान्य**: चैनल जैसे रिकॉर्ड हुए।
bca076d5|- **पेस्ट करें**: चुनाव की शुरुआत या प्लेहेड पर पेस्ट करता है; कैसे, यह पेस्ट ऑपरेशन तय करता है (डालें, ओवरराइट, मिक्स)।
7e5d1c72|- **पोलैरिटी**: चैनल में चुने गए चैनलों पर चुनाव की पोलैरिटी उलटता है।
62160bb5|- **सिर्फ़ R**: दोनों तरफ़ दायां हिस्सा।
3f436a45|- **फिर से करें**: अभी पूर्ववत किया गया कदम फिर से करता है।
8c39b94b|- **रीजन**: प्लेहेड के नीचे का रीजन चुनता है।
4f87c8c0|- **हटाएं**: चुप्पियां हटाता है (बाद वाला हिस्सा आगे खिसकता है)।
f4823e01|- **उल्टा**: चुनाव को बिल्कुल सटीक उल्टा बजाता है।
903fa46b|- **रिपल**: चालू: डिलीट करने या डालने से बाद वाला हिस्सा खिसकता है। बंद: बाकी अपनी जगह रहता है।
a3679c5a|- **छोटा करें**: हर चुप्पी को रखी जाने वाली लंबाई तक छोटा करता है।
5daf9a3c|- **चुप्पी**: चुनाव को चुप कर देता है; कुछ नहीं खिसकता।
b0b5ea91|- **बांटें**: प्लेहेड पर रीजन काटता है।
ba6e2f67|- **चैनल अलग करें**: बाएं और दाएं को दो नए ट्रैकों पर रखता है।
4959ba09|- **शुरुआत**: चुनाव की शुरुआत सेकंड में: टाइप करें, या 10 ms से खिसकाएं।
e24d10db|- **अदला-बदली**: चुनाव में बाएं और दाएं को बदलता है।
f6b7dc8a|- **S–E**: ट्रांसपोर्ट के शुरुआती और आखिरी मार्कर के बीच चुनता है।
15dc9404|- **ट्रिम**: चुनाव जिन रीजन को छूता है उन्हें चुनाव तक ट्रिम करता है।
7474c77c|- **पूर्ववत करें**: आखिरी कदम पूर्ववत करता है।
b4300238|- **व्यू**: टाइमलाइन चुने गए ट्रैक को कैसे दिखाए: वेवफ़ॉर्म, स्पेक्ट्रोग्राम, या चुनाव का स्पेक्ट्रम।
4bfd20d6|- **◀ निशान**: प्लेहेड को पिछले मार्कर पर ले जाता है।
cfbf9dd0|## Sapphire
9da32d11|इस Sapphire ट्रैक पर कंपोज़ करें: एक मॉड्यूलर इंस्ट्रूमेंट या SoundFont, कीज़, MIDI, सीक्वेंसर या ट्रैकर से बजाए गए; प्रोसेस करें उसे रेंडर करता है।
884b1d48|### गाना
e3b71941|ट्रैकर का गाना: उसके इंस्ट्रूमेंट (मॉड्यूलर पैच या SoundFont प्रीसेट), चैनल, प्रति बीट पंक्तियां, स्पीड।
930ce133|### पैटर्न
859dca45|ट्रैकर में दिख रहा पैटर्न, उसकी लंबाई, नए या क्लोन पैटर्न, और वे किस क्रम में बजते हैं।
86716541|### रैक
91179cd2|पैच के मॉड्यूल। दो टैप से जोड़ें: एक आउटपुट, फिर एक जलता हुआ इनपुट। कंट्रोल के लिए मॉड्यूल के नाम पर टैप करें।
27be08ed|### केबल (एडवांस्ड)
83ca60a7|हर कनेक्शन, आउटपुट से इनपुट तक; ✕ एक हटाता है। 'late' केबल एक सब-ब्लॉक बाद लूप बंद करती हैं।
05f884dc|### वॉइस
5a682abd|नोट आवाज़ें कैसे बनते हैं: मोनो, लेगाटो या पॉली, यूनिसन, डिट्यून, स्टीरियो फैलाव, पोर्टामेंटो।
0f28b705|### कीज़
d0d57c70|कई उंगलियों से बजाएं; रिकॉर्ड ट्रांसपोर्ट चलते समय बजाए गए नोट रखता है।
00284ad1|### पैच
c550416c|नया इंस्ट्रूमेंट, चार उदाहरण, और सेशन में रखे प्रीसेट।
ba44861c|- **आर्प**: चैनल का आर्पेजिएटर: बंद, ऊपर, नीचे, ऊपर-नीचे, क्रम (जैसा बजाया), रैंडम, कॉर्ड। दबाए हुए नोट आर्प रेट की ग्रिड पर एक पैटर्न बन जाते हैं।
c2b912fe|- **आर्प गेट**: हर आर्पेजियो नोट कितना चले, उसके स्टेप के हिस्से के रूप में।
0306e3ef|- **आर्प लैच**: चालू: कीज़ छोड़ने के बाद भी आखिरी कॉर्ड बजता रहता है, नए कॉर्ड तक।
648dab0c|- **आर्प सप्तक**: आर्पेजियो कितने सप्तक चढ़े (1 से 4)।
0ef03fe0|- **आर्प रेट**: आर्पेजिएटर के हर स्टेप की लंबाई: 1/4, 1/8, 1/16, 1/32 या ट्रिपलेट।
9d73f9fa|- **आर्प स्विंग**: हर दूसरे स्टेप को आधे स्टेप तक देर करता है।
366d499a|- **अटैक**: नोट को पूरे लेवल तक पहुंचने में कितना समय लगे।
43aa86a7|- **बेस**: उदाहरण: मोनो बेस, सॉ और सब एक लैडर फ़िल्टर से उसके एनवेलप के साथ, लेगाटो ग्लाइड।
bd3fdac7|- **बीट**: एडिट हो रहे पैटर्न की लंबाई, बीट में।
97dbb69c|- **चैनल**: वह चैनल जिसे चैनल पेज सेट करता है (ट्रैकर कर्सर वाला चैनल)।
ddff89ed|- **चैनल**: ट्रैकर के चैनल (7 से 16); हर एक एक बार में एक नोट बजाता है, उस इंस्ट्रूमेंट से जो उसके नोट बताते हैं।
ef23c5b6|- **कॉर्ड**: चालू: नोट के बाद कर्सर वहीं रहता है, इसलिए अगले नोट कॉर्ड बनाते हैं।
0e2e1e07|- **क्लोन**: दिख रहे पैटर्न की कॉपी गाने में (और क्रम के आखिर में) जोड़ता है।
6d21c644|- **कटऑफ़**: फ़िल्टर कहां से काम करना शुरू करे।
abb961be|- **डिके**: फिर सस्टेन तक गिरने में कितना समय लगे।
164a7048|- **डिले**: नोट को उसकी पंक्ति के अंदर थोड़ा बाद में खिसकाता है।
e59e5ed2|- **डिट्यून**: यूनिसन आवाज़ें कितनी बेसुरी हों, सेंट में (बाहरी आवाज़ें)।
932fcb78|- **ड्रोन**: उदाहरण: नीचा सॉ, पंचम और गुलाबी नॉइज़ धीरे चलते गूंजने वाले लैडर से; एक की दबाए रखें।
67c73b4c|- **हटाएं**: एडिट हो रहा पैटर्न हटाता है (और अरेंजमेंट में उसके क्लिप भी)।
0f3b2df9|- **एन्वेलप मात्रा**: फ़िल्टर एनवेलप कटऑफ़ को कितने सप्तक खोले (या बंद करे)।
45570afe|- **एन्वेलप**: SoundFont मॉड्यूल का एनवेलप: फ़ाइल का अपना, या कस्टम (हर नोट के लिए अटैक, डिके, सस्टेन, रिलीज़, प्रीसेट के अपने से शुरू)।
61e03f17|- **फ़ेड इन**: रखे गए हिस्से की शुरुआत में फ़ेड, ताकि क्लिक न हो।
ba288975|- **फ़ेड आउट**: रखे गए हिस्से के आखिर में फ़ेड।
cb6f7547|- **फ़िल्टर**: SoundFont मॉड्यूल का फ़िल्टर: बंद, लो-पास, हाई-पास, बैंड-पास या नॉच, कटऑफ़ और रेज़ोनेंस से आकार लेता हुआ।
8e764f2f|- **बारीक**: सेंट में बारीक ट्यूनिंग: चुने गए नोटों की, या किसी लेयर या SoundFont मॉड्यूल की पूरी आवाज़ की।
c0c24c1a|- **FX 1**: चैनल का पहला इफ़ेक्ट (Charon EQ, Heisenberg, Wagner, कंप्रेसर, गेट, लिमिटर) अपनी डिफ़ॉल्ट सेटिंग्स के साथ; बदलने के लिए टैप करें।
d12007e9|- **FX 1 MIX**: सूखे चैनल (0 %) से सिर्फ़ इफ़ेक्ट (100 %) तक।
6c09df61|- **FX 2**: चैनल का दूसरा इफ़ेक्ट, पहले के बाद।
20f5b88d|- **FX 2 MIX**: सूखे चैनल (0 %) से सिर्फ़ इफ़ेक्ट (100 %) तक।
9e60daed|- **FX एडिट**: नीचे के स्लाइडर चैनल के दो इफ़ेक्ट में से किसे बदलें।
3a179e08|- **FX मिक्स**: सूखे चैनल (0 %) से सिर्फ़ इफ़ेक्ट (100 %) तक।
30a642c8|- **गेन**: सैंपल का अपना गेन, dB में (नॉर्मलाइज़ इसे ऐसे सेट करता है कि रखे गए हिस्से का पीक 0 dB हो)।
fd914c5f|- **गेट**: नोट अपनी लंबाई का कितना हिस्सा बजे (बाकी अगले नोट तक चुप्पी)।
c6077d26|- **ग्लाइड**: पोर्टामेंटो: पिच को नए नोट तक पहुंचने में लगने वाला समय।
7118b304|- **इंस्ट्रूमेंट**: वह इंस्ट्रूमेंट जो चुने गए नोट बजाते हैं।
e476dae5|- **की ट्रैक**: कटऑफ़ बजाई गई की के साथ कितना चले।
f91e4373|- **लेगाटो ग्लाइड**: चालू: सिर्फ़ दबाए हुए नोट से अगले तक फिसलता है। बंद: हर नोट फिसलता है।
1c8c05c2|- **लंबाई**: चुने गए नोट कितने चलें, पंक्तियों में।
caadb1b2|- **लेवल**: किसी लेयर या SoundFont मॉड्यूल का लेवल, dB में।
57d8e17d|- **लूप फ़ेड**: लूप के अंत से उसकी शुरुआत तक क्रॉसफ़ेड, ताकि लूप में क्लिक न हो।
9e258c13|- **MIDI**: जुड़े हुए MIDI डिवाइस (USB या ब्लूटूथ): उनके नोट चुने गए इंस्ट्रूमेंट ट्रैक को बजाते हैं।
80e77958|- **मोड**: mono: एक नोट, हर नोट फिर से शुरू होता है; legato: एक नोट, दबाए हुए नोट बिना फिर शुरू हुए फिसलते हैं; poly: हर नोट की एक आवाज़।
75db9429|- **नया**: पैच: खाली ट्रैक को इंस्ट्रूमेंट बनाता है, या बुनियादी आवाज़ फिर से लोड करता है। पैटर्न: गाने में खाली पैटर्न जोड़ता है।
160477b4|- **नई लंबाई**: टाइप किया गया नोट कितना चले, पंक्तियों में।
c3271ab3|- **नोट्स**: ट्रैक पर रिकॉर्ड हुए नोट: ट्रांसपोर्ट के साथ बजते हैं और प्रोसेस और एक्सपोर्ट में जाते हैं; साफ़ करने के लिए टैप करें।
f0cc32d7|- **सप्तक**: कीबोर्ड का सबसे नीचा C।
74a31536|- **पैड**: उदाहरण: पॉली पैड, हर आवाज़ में दो सॉ, यूनिसन 2, धीमा फ़िल्टर LFO, लंबा एनवेलप।
d936304f|- **पैन**: बाएं या दाएं (SoundFont मॉड्यूल पर हर सैंपल की अपनी जगह में जुड़ता है)।
734f5aa5|- **पैनिक**: हर इंस्ट्रूमेंट को चुप करता है (अटका हुआ नोट)।
ac882857|- **पैटर्न**: ट्रैकर में दिख रहा और एडिट हो रहा पैटर्न।
5e0ecc73|- **पेडल**: कर्सर वाले चैनल का सस्टेन पेडल: दबा, उठा, कोई नहीं। दबा रहने तक नोट का अंत उसका इंतज़ार करता है।
75a7a64f|- **पिच**: कीज़ के साथ चलता है (ROOT पर वैसा ही बजता है), या हर की पर अपनी पिच। स्लाइस हमेशा अपनी पिच रखते हैं।
41c0a167|- **चलाएं**: की दबाए रखने तक बजने वाला सैंपल (अपने रिलीज़ के साथ), या की कुछ भी करे, एक बार अंत तक (ड्रम, हिट)।
a271f1f7|- **आर्प को नोट में लिखें**: चैनल का आर्पेजिएटर जो बजाता है उसे पैटर्न में नोट के रूप में लिखता है, और आर्पेजिएटर बंद करता है।
24c1335b|- **संभावना**: नोट के हर बार बजने की संभावना (गाने के सीड से तय: रेंडर वैसा ही सुनाई देता है जैसा सुना)।
6ebe624c|- **क्वांटाइज़**: चुने गए नोट पंक्तियों पर ले आता है।
8eb6c393|- **रिकॉर्ड**: चालू: ट्रांसपोर्ट चलते समय बजाए गए नोट ट्रैक पर रहते हैं (रोकें उन्हें रख लेता है; पूर्ववत उन्हें हटाता है)।
709c1141|- **रिलीज़**: की छोड़ने के बाद नोट कितनी देर में ढले।
b0b2c636|- **हटाएं**: ट्रैक को फिर से खाली ट्रैक बनाता है (पूर्ववत इंस्ट्रूमेंट वापस लाता है)।
2ac494c0|- **चैनल रेंडर करें**: गाने का सिर्फ़ यह चैनल (उसके आर्पेजिएटर और इफ़ेक्ट समेत) Kadavra के लिए एक नए ऑडियो ट्रैक में रेंडर करता है।
4cbe40db|- **रेज़ोनेंस**: फ़िल्टर अपने कटऑफ़ पर कितना गूंजे।
bb290659|- **मूल स्वर**: वह की जिस पर सैंपल अपनी पिच पर बजता है (या गाना पेज पर स्केल का पहला नोट)।
04fc54c3|- **पंक्तियां**: दिख रहे पैटर्न की लंबाई पंक्तियों में (1 से 256)।
16cd81d5|- **पंक्ति/बीट**: सेशन टेम्पो की प्रति बीट पंक्तियां: 4 पर 4/4 में हर पंक्ति सोलहवां नोट होती है।
3cae10d6|- **प्रीसेट सेव करें**: इस पैच को उसके नाम से सेशन में रखता है, ताकि किसी भी इंस्ट्रूमेंट ट्रैक पर लोड हो सके।
ff9e8536|- **स्केल**: गाने का स्केल (14 पहले से मौजूद)। स्केल लॉक चालू हो तो टाइप किए नोट उसी पर पड़ते हैं।
ba68328d|- **स्केल लॉक**: चालू: स्केल से बाहर टाइप किया नोट स्केल के सबसे पास वाले नोट पर लिखा जाता है (बराबरी पर नीचे की ओर)।
924320a6|- **सीक्वेंस**: उदाहरण: 8 स्टेप की धुन और यूक्लिडियन हाई-हैट जो ट्रांसपोर्ट के साथ बजते हैं (चलाएं दबाएं)।
"""

    private const val MANUAL_HI_5 = """
090b07f9|- **गाना**: इस ट्रैक के लिए नोट्स का गाना बनाता है (ट्रैकर, पियानो रोल, कर्व, अरेंजमेंट)।
e5faf274|- **स्पीड**: प्रति पंक्ति टिक: स्लाइड, वाइब्रेटो, डिले और रीट्रिगर कितनी बारीकी से चलें (गाने में Axx इसे बदलता है)।
12ff7ec0|- **फैलाव**: यूनिसन आवाज़ें बाएं-दाएं कितनी फैलें।
3d833932|- **शुरुआत**: सैंपल में नोट कहां से शुरू हों।
fa4ade62|- **स्टेप**: नोट टाइप करने के बाद कर्सर कितनी पंक्तियां आगे बढ़े।
2d8bd2b7|- **सस्टेन**: की दबी रहने तक बना रहने वाला लेवल।
553ed9e7|- **ट्रैकर**: चालू: इंस्ट्रूमेंट एक ट्रैकर गाना बन जाता है (उसका पैच इंस्ट्रूमेंट 01 है)। बंद: अकेले पैच पर वापस (पूर्ववत गाना लौटाता है)।
2794c945|- **ट्रांसपोज़**: चुने गए नोटों को सेमीटोन में खिसकाता है; SoundFont मॉड्यूल पर पूरा प्रीसेट (±24)।
9e73d9d6|- **यूनिसन**: हर आवाज़ में ऑसिलेटर, डिट्यून (डिट्यून) किए और स्टीरियो में फैलाए गए।
9fbb84dd|- **वेलोसिटी**: स्क्रीन की कीज़ कितनी ज़ोर से बजें। लेयर या SoundFont मॉड्यूल पर: वेलोसिटी लेवल को कितना बदले (0 %: हमेशा पूरा)।
c4f8e026|- **व्यू**: Sapphire में व्यू वाले हिस्से में क्या दिखे: टाइमलाइन या ट्रैकर।
e4bac32e|- **वॉइस**: पॉली मोड में एक साथ बजने वाले नोट (यूनिसन के साथ नोट × यूनिसन ज़्यादा से ज़्यादा 16)। SoundFont मॉड्यूल पर: 1 से 32 (स्टीरियो सैंपल दो लेता है)।
5861bcbb|- **वॉल्यूम**: ट्रैक के फ़ेडर से पहले इंस्ट्रूमेंट का लेवल।
b96c2cee|- **वेव**: ऑसिलेटर का आकार: सॉ, स्क्वेयर (पल्स विड्थ के साथ), त्रिकोण, साइन, नॉइज़।
64c25603|- **ग्यारह भाषाएं** (1.5.4): ⚙ → भाषा — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو। पूरी स्क्रीन और यह मैनुअल साथ में बदल जाते हैं। मिक्सर में चैनल ऊपर वाली पंक्ति के नीचे धीरे-धीरे धुंधले होकर ओझल होते हैं।
"""

    private const val FR_1 = """
1|Projets
2|Nouveau
3|Tâches
4|Importer
5|Éjecter
6|Retirer
7|Exporter
8|Tout exporter
9|Exporter maintenant
10|Options d'export
11|Vérification de l'export
12|Exporter tous les morceaux
13|Exporter vers Kadavra
14|Annuler l'export
15|Général
16|Manuel
17|Que faire
18|Ouvrir
19|Fermer
20|Terminé
21|Annuler
22|Enregistrer
23|Enregistrer sous
24|Enregistrer ici
25|Enregistrer comme modèle
26|Charger
27|Supprimer
28|Copier
29|Copié
30|Coller
31|Coller ici
32|Coller après
33|Coller au curseur
34|Coller à la tête de lecture
35|Couper
36|Dupliquer
37|Cloner
38|Renommer
39|Réinitialiser
40|Effacer
41|Annuler
42|Rétablir
43|Plus
44|Moins
45|Afficher plus
46|Afficher moins
47|Garder
48|Le garder
49|Abandonner
50|Ignorer
51|Changer
52|Modifier
53|Déplacer
54|Monter
55|Descendre
56|Déplacer vers
57|Fusionner
58|Scinder
59|Sélectionner
60|Aucune sélection
61|Arrêter la sélection
62|Créer
63|Ajouter
64|Ajouter :
65|Aucun
66|Tout
67|Les deux
68|Tout
69|Oui
70|Non
71|Ajuster
72|Magnétisme
73|Rechercher
74|Titre
75|Type
76|Fichier
77|Dossier
78|Nouveau dossier
79|Ouvrir le dossier
80|Créer le dossier ici
81|Date
82|Image
83|Choisir une image
84|Écran
85|Outils
86|Paysage
87|Îlots
88|Barre d'état
89|Effets allégés
90|Son de démarrage
91|Sortie stable
92|Diagnostic
93|Diagnostic de ce téléphone
94|Mesurer ce téléphone
95|Langue
96|Scrub
97|Son : entrée et sortie
98|Notes
99|Double appui
100|… notes marquées aussi
101|Vibrer
102|vibrato retiré
103|En-tête
104|Haut/Bas
105|Gauche/Droite
106|Dossiers d'échantillons
107|Banques d'échantillons
108|Banque d'échantillons
109|Dans l'appli
110|Lecture
111|Pause
112|Arrêt
113|Avancer
114|Boucle
115|Résultat
116|Mixeur
117|Indicateurs
118|Routage
119|Gain
120|Volume
121|Muet
122|Rétablir le son
123|Tout couper
124|Tous les canaux
125|Réinitialiser (rien en muet, rien en solo)
126|Volume master
127|Panoramique master
128|Clavier
129|Vél. douce
130|Vél. moyenne
131|Vél. forte
132|Direct
133|Arrêter le direct
134|Traiter
135|Aperçu
136|prêt
137|Mesure et tempo
138|Mesure
139|Tempo du projet
140|Courbe de tempo
141|Projet
142|Celui du projet
143|La mesure du projet
144|Gamme
145|Tonique
146|Signature rythmique
147|Grille
148|Bloc
149|Blocs
150|Canal
151|Canaux
152|Nouveau canal
153|Canal vide
154|Canal audio
155|Instrument (avec un bloc à la tête de lecture)
156|Audio (enregistrer ou apporter de l'audio)
157|Automation (une ligne pour le master)
158|Automatiser le master
159|Autre automation
160|Automation
161|Automatiser
162|Ligne d'automation (tempo, effets)
163|Bloc ici
164|Pas encore de bloc
165|Morceau
166|Nouveau morceau
167|Motif
168|Cloner le canal
169|Supprimer le canal
170|Canal à gauche
171|Canal à droite
172|Ajouter un module
173|Ajouter au master
174|Instrument
175|Effets
176|Effet
177|Audio
178|Couche
179|Nouvelle couche
180|Retirer cette couche
181|Boîte à rythmes
182|Oscillateur
183|Arpégiateur
184|Modules
185|Module
186|Ce module
187|Copier le module
188|Copier les effets
189|Copier l'instrument
190|Tout copier
191|Coller les effets
192|Effacer les effets
193|Actif : touchez pour le bypass
194|En bypass : touchez pour activer
195|Source
196|Filtre
197|Niveau
198|Voix
199|Voix
200|LFO vers
201|Quantité de LFO
202|Quantité
203|Octave
204|Demi-ton
205|Fin
206|Échantillon
207|Échantillons
208|Tranches
209|Normaliser
210|Inverser
211|Détecter la note
212|Hauteur
213|Fondu d'entrée
214|Fondu de sortie
215|Fondu de boucle
216|tant que la touche est tenue
217|suit le clavier
218|Piano roll
219|Glissé
220|Sans glissé
221|Relier le glissé
222|Courbes
223|Modifier les notes
224|Supprimer les notes sélectionnées
225|Copier les notes sélectionnées
226|Quantifier sur la grille
227|Octave au-dessus
228|Octave en dessous
229|Une octave plus haut
230|Une octave plus bas
231|Un demi-ton plus haut
232|Un demi-ton plus bas
233|Vélocité
234|Durée
235|Aucune tâche pour l'instant.
236|Rien ici pour l'instant.
237|Ouvrir ce projet
238|Renommer ce projet
239|Importer des morceaux
240|Importer un dossier
241|Importer de l'audio
242|Importer un ZIP
243|Exporter un ZIP
244|Choisir une banque
245|Depuis une banque d'échantillons
246|Chercher dans le téléphone
247|Préréglages
248|Tracker
249|Timeline
250|Vers le module
251|Piste
252|Emplacement
253|Spectre
254|Spectrogramme
255|1 mesure
256|1 temps
257|2 mesures
258|4 mesures
259|8 mesures
260|16 mesures
261|2 temps
262|1/2 mesure
263|1/2 temps
264|1/3 temps
265|1/4 temps
266|1/4 triolet
267|1/8 triolet
268|1/8 pointée
269|1/16 triolet
270|1/16 triolets
271|16 (propre)
272|A au volume de B
273|A gris · B couleur
274|Un patch modulaire
275|un préréglage
276|A vers B
277|A : avant
278|B : après
279|B vers A
280|Un WAV…
282|Avancer
283|après
284|Après (par la courbe)
285|après lui
286|juste après
287|Album
288|Algorithmique
289|tout désactivé
290|Alt.
291|Ambiance
292|Délai ampli
293|Maintien ampli
294|Analyser
295|Analyseur
296|Analyseur derrière la courbe
297|Analyse
298|Une autre onde sous cette couche
299|une autre onde, mêmes enveloppes
300|toute note peut être dessinée
301|Arche
302|Arp
303|Gate de l'arp
304|Verrou de l'arp
305|Octaves de l'arp
306|Vitesse de l'arp
307|Swing de l'arp
308|Vitesse de l'arpégiateur
309|Artiste
310|tel quel
311|tant qu'il dure
312|comme joué
313|comme préréglage
314|comme enregistré
315|Asymétr.
316|À la fin
317|au plus
318|à la tête de lecture
319|Au début
320|au curseur
321|Attaque
322|Attaques
323|Atténuverseur
324|Audio du canal
325|Audio seul
326|Auto
327|Auto M
328|Automatiser (canal
329|Automatiser le canal
330|Moy.
331|Axe
332|Part de B
333|Retour
334|En arrière
335|Balance
336|Bande
337|Passe-bande
338|Banque
339|Mesure
340|Mesures
341|Voix de base
342|Basse
343|Temps
344|Temps
345|avant
346|Avant (la piste à la tête de lecture)
347|avant/après : aperçu d'une opération
348|Cloche
349|Dessous
350|entre les marqueurs
351|Entre les marqueurs
352|Bipolaire
353|Bits
355|Mélange
356|Bleu
357|blues
358|Accentuation
360|BPM
361|Brillant
362|Espace brillant
363|Luminosité
364|Apporter
365|Brun
366|Bus
367|Bypass
368|Câbles
369|Cathédrale
370|Plafond
371|Centre
372|Cents
373|Can.
374|Chambre
375|Probabilité
376|Probabilité A
377|Probabilité B
378|Modifié
379|Chaos
380|chaotique
381|Préréglages de Charon
382|Étouffement
383|Choisir
384|Choisir un dossier d'échantillons…
385|Accord
386|Chorus
387|Chrom.
388|chromatique
389|Classique
390|Effacer les coupes
391|Effacer l'env.
392|Effacer ses pas
393|Effacer les marques
394|Clic
395|Niveau d'écrêtage
396|Horloge
397|Diviseur d'horloge
398|nuage
399|Couleur
400|Couleur
401|Couleur selon
402|Commentaire
403|Compresseur
404|Constante
405|Convolution
406|Convolueur
407|Corr.
408|Nombre
409|Parcours
410|Recadrer
411|écraser
412|Crusher
413|Courbe
414|personnalisée
415|Dispersion de coupe
416|couper si fort
417|Coupure
418|coupes
420|Quantité de CV
421|Amortissement
422|Espace sombre
423|dB/oct
424|De-esser
425|Déclin
426|par défaut
427|Suppr.
428|Suppr. marque
429|Suppr. point
430|Suppr. point
431|Délai
432|Temps de délai
433|Supprimer quel préréglage
434|Supprimé
435|Densité
436|Profondeur
437|Déclin de prof.
438|Maintien de prof.
439|Détecter
440|Désaccord
441|Écart
442|Diffusion
443|Dist.
444|Dither (16 et 24 bits)
445|Diviser
446|Division
447|dorien
448|pointée
449|bas
450|Dessiné
451|Saturation
452|Drone
453|Retirer
454|Ducking
455|Dupl.
456|dupliqué :
457|EQ dynamique
458|Dynamique
459|Chaque
460|Réfl. précoces
461|Écho
462|Bord entrée
463|Bord sortie
464|Contours
465|modifié
466|sinon
467|vide
468|Fin
469|fin à la tête de lecture
470|Vitesse des moteurs seule (environ 1 min)
471|ensemble
472|Env.
473|Quantité d'env.
474|Cycles d'env.
475|Prof. d'env.
476|Phase d'env.
477|Forme d'env.
478|Env. vers
479|Enveloppe
480|enveloppes
481|EQ
482|Égal
483|puissance égale
484|Euclidien
485|Événements selon
486|Tous les
487|Tous les 2 pas
488|Tous les 4 pas (sur le temps)
489|Tous les 8 pas
490|Chaque pas
491|Excitateur
492|exponentielle
493|Exporter dans
494|Exporter… (choisir le dossier)
495|Exporter… (choisir où)
496|Extrême
497|Facteur
498|Fondu
499|Chute
500|Famille
501|rapide
502|Saturation FB
503|FB aigus
504|FB graves
505|Réinjection
506|Réinjection D
507|Groove
509|Remplir le pad
510|Délai du filtre
511|Maintien du filtre
512|Filtres
513|Ajuster le clip à
514|Plat
515|Inverser
516|Flutter
518|Prof. FM
519|Repli
520|Suivre
521|Suiveur
522|Oublier
523|fractal
524|Image
525|images par seconde.
526|images perdues
527|Libre
528|Libre (temps en ms)
529|Figer
530|Figer (tête de lecture immobile)
531|Figer à
532|Figer :
533|Fréq.
534|De
535|D'une piste
536|D'une piste :
537|Depuis la mesure
538|Figé
539|complet
540|Diagnostic complet — long (environ 12 min : chauffe, ralentissement, mémoire)
541|Diagnostic complet — rapide (environ 4 min)
542|FX
543|Modifier FX
544|Mix FX
545|Gain B
546|Gamma
547|Écart
548|Gate
549|Outil gate
550|gauss
551|Glide
552|Gliss.
553|Collage :
554|Grain
555|Pos. du grain
556|Taille du grain
557|Grains
558|Taille grain
559|Granulaire
560|Granulation
561|Vert
562|Croissance
563|haas
564|Hall
565|Hann
566|fort
567|écrêtage dur
568|harmonique
569|mineur harmonique
570|Harmoniques
571|Harmonie
572|masqué
573|Aigus
574|Déclin aigus
575|Gain aigus
576|Plateau aigu
577|Seuil aigus
578|Passe-haut
579|Historique
580|Frappes
581|Maintien
582|Durée
583|Lecture du clip
584|HP
585|Teinte
586|Humain
587|hybride
588|I (lent)
589|I + II (miroitement rapide)
590|II (plus profond)
591|réponse impulsionnelle
592|Entrée
593|Courbe d'entrée
594|dans la banque
595|Entrée
596|Insérer
597|INSERTS (dans l'ordre ; le signal traverse chacun)
598|interférence
599|Intervalle
600|en notes
601|Inv.
602|Inverser
603|Inverseur
604|RI
605|Durée de la RI
606|RI inversée
607|Début de la RI
608|est vide
609|est introuvable
610|Durée
611|élément
612|éléments
613|Le sien (SoundFont ou patch)
614|le sien sur chaque touche
615|Variation
616|Joindre
617|Jonctions
618|kbit/s
619|Garder dans la banque
620|Garder à la lecture
621|garder la sélection
622|Touche haute
623|Touche basse
624|Suivi du clavier
625|Clé : soi-même
626|kHz
627|Niveau du kit
628|Coude
629|Ladder
630|Verrou
631|Mix des couches
632|Hauteur de la couche
633|Apprendre
634|gauche sur les deux
635|Glide legato
636|Durée
637|Niveau A
638|Niveau B
639|Niveau selon
640|niveaux
641|LFO
642|Délai du LFO
643|Prof. du LFO
644|Le LFO module
645|Vitesse du LFO
646|Forme du LFO
647|Sync du LFO
648|Onde du LFO
649|monter si fort
650|monter si faible
651|Clarté
652|Limiteur
653|Lin.
654|Prof. linéaire
655|FM linéaire
656|linéaire
657|Lier
658|Écouter
659|Verrouiller
660|locrien
661|Log.
662|Logistique
663|Plus long que
664|Le plus long
665|Anticipation
666|Graves
667|Graves / Médiums
668|Déclin graves
669|Gain graves
670|Plateau grave
671|Seuil graves
672|Passe-bas
673|LP
674|LUFS
675|Dispersion du niveau
676|lydien
677|Pan M
678|Magie
679|Aimant
680|Secteur
681|majeur
682|pentatonique majeure
683|en créer une
684|Compensation
685|Mailloche
686|Carte
687|Marquer
688|Marquer ▶
689|◀ Marquer
690|Marques
691|Master
692|Master · Tempo
693|Master · Volume (le mix)
694|Mastering
695|Égaliser
696|Durée max.
697|Mesurer
698|mineur mélodique
699|Métal
700|Indicateurs · master M
701|Microfondu
702|Médiums / Aigus
703|Mid / Side
704|Gain médiums
705|Seuil médiums
706|MIDI
707|Silence min.
708|mineur
709|pentatonique mineure
710|Mix
711|mixolydien
712|Mod.
713|Prof. de mod.
714|Vitesse de mod.
715|Mode
716|Défaut du mode
717|Mode :
718|Modes
719|Modulation
720|Mono
721|ms
722|Master
723|Multibande
724|Multiplicateur
725|le plus proche
726|Nouvelle durée
727|Nouveau projet à partir d'un modèle
728|suivant
729|Pas encore de câble
730|Pas encore de clip
731|pas d'image
732|Aucun insert : ajoutez-en un ci-dessous.
733|Aucune piste de Kadavra n'a d'audio
734|Aucune note sélectionnée : touchez-en une dans le tracker ou le piano roll
735|Aucun point : la valeur propre du contrôle est utilisée.
736|aucun problème trouvé
737|Pas encore d'échantillon.
738|aucune sélection
739|pas encore de SoundFont
740|Pas encore de spectre
741|aucune piste n'a d'audio
742|Pas de vidéo
743|Bruit
744|profil de bruit
745|Normal
746|Normaliser
747|Coupe-bande
748|Note
749|Bend de la note
750|Expr. de la note
751|les notes dessinées et jouées restent dans la gamme
752|rien
753|rien entre les marqueurs
754|rien ne bouge
755|rien ne sonne dans le mix
756|rien à exporter
757|rien à mixer
758|rien à jouer
759|rien n'a été enregistré
760|maintenant dans Kadavra
761|Octaves
762|de
763|de mesure
764|Désactivé
765|Désactivé (muet)
766|Contretemps (2e de chaque paire)
767|Désactivé : silence
768|Décalage
769|OK
770|anciens projets
771|Activé
772|activé (tracker, piano roll…)
773|sur la piste
774|Activé : à l'envers
775|Activé : le curseur reste
776|une fois, jusqu'au bout
777|Attaques
778|Ouvrir maintenant
779|Opération
780|Ordre
781|Orig.
782|Original
783|Sortie
784|Courbe de sortie
785|Sortie
786|SORTIE ET ENVOIS
787|Sortie :
788|Chevauchement
789|écraser
790|Durée chevauch.
791|Limite chevauch.
792|Pad
793|Pan
794|Pan A
795|Pan B
796|Pan selon
797|Panique
798|Panoramique
799|Patch
800|crête
801|Pédale
802|Penta
803|Par temps
804|Jouer
805|Phase
806|Délai de phase
807|phrygien
808|Choisissez une image à transformer en son
809|image
810|Morceaux
811|ping
812|ping inv.
813|Rose
814|Hauteur haute
815|Hauteur basse
816|Hauteur aléat.
817|Plaque
818|Pincé
819|Corde pincée
820|Polarité
821|poly ·
822|Position
823|Post
824|Puissance
825|Pré
826|Pré-délai
827|Pré-délai
828|Préréglage
829|PRÉRÉGLAGES DE CETTE SESSION
830|préc.
831|précédent
832|Écrire l'arp en notes
833|Le transformer en notes
834|Prob.
835|Probabilité
836|profil
837|projet supprimé
838|projet exporté
839|projet importé :
840|Impulsion
841|Largeur d'impulsion
842|Impulsions
843|Pompe
844|PWM
845|Qualité
846|Quant.
847|Quantifier
848|Quantifier
849|Quantificateur
850|en file :
851|D / Side
852|D seul
853|G / Mid
854|G / Mono
855|G seul
856|Rack
857|Rampe
858|Aléatoire
859|Plage
860|Ratchet
861|Vitesse
862|Mod. de vitesse
863|Taux
864|Bruit brut
865|lecture…
866|Enreg.
867|enregistré
868|sortie enregistrée :
869|Rect.
870|redresser
871|Rouge
872|Rouge−bleu
873|Réduire
874|Région
875|régions
876|Relâchement
877|Retirer (les morceaux gardent leur copie)
878|Retirer le bus
879|Rendre le canal
880|Remplacer
881|Rés.
882|Remise à zéro à la lecture
883|Réso.
884|Amortiss. réso.
885|Rapport réso.
886|Tenue réso.
887|Accord réso.
888|Résolution
889|Résonance
890|Résonateur
891|Rapport du résonateur
892|Réponse
893|Silence
894|Restaurer
895|Redéclench.
896|Inv.
897|Réverb
898|droite sur les deux
899|Tenue
900|Décalage auto
901|Montée
902|Montée-descente
903|RMS
904|Lecture aléat.
905|Hauteur du roll
906|Vélocité du roll
907|Pièce
908|Pièce (règle le déclin, la taille et le reste qu'elle suggère)
909|Pivoter
910|Route
911|Lignes
912|Lignes / temps
913|Lignes par temps (la grille du piano roll)
914|Lignes/temps
915|Ligne…
916|RT60
917|Exécuter
918|Courbe en S
919|Préréglages de Safo (la boucle et la durée restent)
920|Fréquence d'échantillonnage
921|ÉCHANTILLONS DE LA BANQUE
922|Saturation
923|Enregistrer ici sous…
924|Enregistrer le préréglage
925|Dent de scie
926|Verrou de gamme
927|Balayage
928|Scrub : désactivé
929|Scrub : activé
930|Deuxième source (une autre piste)
931|Graine
932|de la graine
933|sélectionnez d'abord une région
934|sélection
935|Demi-tons
936|Envoyer vers Sapphire (un nouveau canal audio)
937|Envoi → B
938|Les envois ont besoin d'un bus : + Bus ci-dessus.
939|Sens.
940|Sensibilité
941|Séquence
942|Séquençage
943|Forme
944|Forme à partir de ce point
945|Forme…
946|Décaler
947|Raccourcir
948|Le plus court
949|affiché
950|Mélanger
951|Side
952|Durée silence
953|Var. silence
954|Silence
955|silences
956|Muet
957|Sinus
958|Taille
959|Var. taille
960|Slew
961|Tranche
962|Découper un break : le couper
963|Découper un break…
964|Tranches A
965|Tranches B
966|tranches de
967|Pente
968|Étalement
969|Doux
970|douce
971|écrêtage doux
972|Solo
973|Son
974|SoundFonts
975|SOUNDFONTS DE LA BANQUE
976|SoundFont…
977|Sons
978|Sources
979|Espace
980|Spectre
981|Spectral
982|Spectral : le spectre de l'instant tenu, une nappe douce
983|Grain : un grain court répété, comme une bande arrêtée
984|parole
985|Vitesse
986|Qté vitesse
987|spirale
988|séparé (seulement la bande)
989|Séparer le canal
990|Dispersion
991|Étendue
992|Ressort
993|Carrée
994|Source
995|standard
996|Début
997|début à la tête de lecture
998|Pas
999|Durée du pas
1000|Séq. à pas
1001|Pas
1002|pas de
1003|pas ›
1004|‹ pas
1005|Stéréo
1006|Mode stéréo
1007|droit
1008|Frappe
1009|Niveau de frappe
1010|Corde
1011|Studio
1012|Stutter
1013|Sub
1014|Somme
1015|somme sur les deux
1016|Maintien
1017|Échanger
1018|Crescendo
1019|Swing
1020|symétrie
1021|Sync
1022|Système
1023|Tags (vide : aucun écrit)
1024|Queue
1025|Retirer
1026|bande
1027|Délai à bande
1028|Bande : sa propre vitesse ; la hauteur change la vitesse
1029|Répétitions
1030|Cible
1031|modèle enregistré :
1032|modèle :
1033|Tempo
1034|Bloc de tempo
1035|Le break
1036|le clip
1037|celui du SoundFont
1038|celui du morceau · glisser ↕ ou saisir
1039|celui du projet · glisser ↕ ou saisir
1040|Ce moteur n'est pas encore disponible.
1041|Seuil
1042|Seuil
1043|Inclinaison
1044|Timbre
1045|Temps
1046|Fois
1047|Vers
1048|Jusqu'à la mesure
1049|en mesures
1050|vers le presse-papiers
1051|Vers Kadavra
1052|à la tête de lecture
1053|dans les lignes
1054|Vers ▏
1055|Ton
1056|TPDF : ce qu'utilisait chaque export avant. Convient à presque tout.
1057|Transitoire
1058|Transitions
1059|transport
1060|Transposer
1061|trémolo
1062|Tri.
1063|Triangle
1064|Déclench.
1065|Rogner
1066|triolet
1067|true peak
1068|Accord
1069|deux nouvelles pistes
1070|sous la tête de lecture
1071|Unisson
1072|haut
1073|monte-descend
1074|Utilitaires
1075|Variation
1076|Varier
1077|Vaste
1078|VCA
1079|VCO
1080|Vél.
1081|Vél. haute
1082|Vél. basse
1083|vibrato
1084|Vidéo · piste
1085|Vue
1086|Violet
1087|Vocodeur
1088|Mode de voix
1089|Phase de voix
1090|Voyelle
1091|Marche
1092|Mur
1093|warp (tempo)
1094|warp : suit le tempo
1095|Onde
1096|Forme d'onde
1097|Table d'ondes
1098|Wet
1099|Où
1100|Blanc
1101|Entier
1102|par tons
1103|piste entière
1104|large (tout le son)
1105|Largeur
1106|Fenêtre
1107|Avec l'audio dedans (s'ouvre sur n'importe quel téléphone)
1108|Sans audio (plus léger : les sons sont cherchés là où il est ouvert)
1109|agit sur
1110|fonctionne avec au plus
1111|Wow
1112|Rebouclage
1113|Écriture
1114|Fondu enchaîné
1115|· fixe
1116|· kit
1117|· plus de modifications
1118|· inversé
1119|· ligne
1120|· balayage
1121|· ● automation armée
1122|‹ Retour
1123|→ une entrée allumée
1124|→ marqueurs
1125|→ marqueurs + tempo
1126|▶ A avant
1127|▶ B après
1128|▶ vidéo · piste
1129|○ Métronome
1130|● Métronome
1131|● Enr.
1132|+dB
1133|−dB
1134|Marqueur
1135|Point
1136|File
1137|Envoi
1138|Autoriser le dossier des projets
1139|Un ancien canal sans instruments
1140|Mode d'automation
1141|Carte B/A
1142|Courbe vers le bas
1143|Courbe vers le haut
1144|impossible d'ouvrir le sélecteur :
1145|impossible d'écrire l'enregistrement :
1146|Copiez ce rapport et envoyez-le : c'est ce qui permet de corriger le problème. Rien ne quitte l'appareil de lui-même.
1147|impossible d'appliquer le résultat :
1148|n'a pas pu être lu
1149|impossible d'ouvrir le projet :
1150|Direction
1151|Vitesse des moteurs (environ 1 min)
1152|chaque paramètre du master a sa ligne
1153|tout ce qui sonne
1154|aucun module
1155|exporter le projet :
1156|Taille de la FFT
1157|Fichiers
1158|Diagnostic complet — long (environ 12 min)
1159|n'a pas d'audio entre les marqueurs
1160|importer le projet :
1161|l'enregistrement interne a échoué :
1162|Kadavra est plein : choisissez une piste pour le mix
1163|Clé : P
1164|gauche
1165|droite
1166|Gauche / Droite
1167|Safo en direct a besoin d'audio sur la piste sélectionnée (ou utilisez l'entrée micro)
1168|Cible de loudness
1169|merge : choisissez la piste B (une autre piste avec de l'audio)
1170|merge : aucune autre piste libre avec de l'audio
1171|merge : aucune autre piste avec de l'audio à ajouter
1172|merge : mettez de l'audio sur une autre piste pour l'utiliser comme B
1173|merge : sept sources au plus
1174|merge : la piste A (la sélectionnée) a besoin d'audio
1175|le micro n'a pas pu être initialisé
1176|nouveau projet :
1177|Sans dither : exact pour un audio déjà en 16 ou 24 bits ; les fondus discrets peuvent granuler.
1178|Aucun préréglage dans cette session : ENREGISTRER LE PRÉRÉGLAGE garde le patch sous son nom.
1179|Pas encore de dossier d'échantillons : choisissez des dossiers du téléphone avec vos sons (WAV, MP3, FLAC, OGG, M4A…).
1180|aucune piste n'a d'audio entre les marqueurs
1181|aucune piste n'a de vidéo : importez d'abord un fichier vidéo
1182|Aucun pour l'instant. Importez un .sf2 : il reste ici pour tous les morceaux.
1183|Aucun pour l'instant. Importez un fichier audio ou prenez-en un d'une piste : il reste ici pour tous les morceaux.
1184|non chargé :
1185|Durée de la note
1186|rien de ce module ne peut être automatisé
1187|Maintien de crête
1188|erreur de lecture :
1189|appuyez de nouveau sur Supprimer pour effacer définitivement ce projet et son audio
1190|l'enregistrement a échoué :
1191|sélectionnez une note (tracker ou piano roll) pour dessiner ses courbes
1192|Fréquence de la session
1193|Mis en forme : environ 16 dB de bruit en moins sous 5 kHz, plus au-dessus de 12 kHz. Pour les masters 16 bits.
1194|Afficher
1195|Sidechain
1196|slicer : la piste sélectionnée a besoin d'audio
1197|SORTIE DU SON
1198|Source B
1199|Moyenne du spectre
1200|scinder : la tête de lecture n'est pas sur une région de la piste sélectionnée
1201|arrêtez les tâches liées à la lecture (enregistrement, direct, écoute, traitement) pour changer la fréquence de la session
1202|arrêtez d'abord l'enregistrement du micro
1203|arrêtez d'abord l'enregistrement
1204|touchez d'abord une région sur la timeline
1205|touchez ici pour placer le motif en cours
1206|courbe de tempo active
1207|ce résultat n'existe plus
1208|La banque de l'appli : dans tous les morceaux
1209|l'autorisation du micro n'a pas été accordée : l'enregistrement et l'entrée en direct en ont besoin
1210|le projet ouvert ne peut pas être supprimé : ouvrez-en d'abord un autre
1211|le projet n'a pas pu être entièrement supprimé
1212|la piste sélectionnée n'a pas d'audio
1213|la session n'a pas pu être enregistrée :
1214|La session est pleine : placer le mix sur (son audio est remplacé)
1215|ce moteur a besoin d'audio sur la piste sélectionnée
1216|piste de plus de 3 min environ (stéréo) : Safo en direct la lit depuis le stockage et peut saccader
1217|velazquez : choisissez d'abord une image
1218|wagner : importez une réponse impulsionnelle (un WAV) pour la convolution
1219|wagner : mix à 0, rien à faire
1220|heisenberg : mix à 0 et forme désactivée, rien à faire
1221|charon : rien à changer (toutes les bandes plates ou désactivées)
1222|attendez la tâche en cours
1223|attendez d'abord la tâche en cours (ou arrêtez l'enregistrement)
1224|attendez d'abord la tâche en cours
1225|attendez la fin de la tâche en cours
1226|Warp : étiré sur le clip — suit le tempo, la hauteur à part
1227|appliquez, exportez ou abandonnez d'abord le résultat en attente : le benchmark utilise l'emplacement de traitement
1228|appliquez, exportez ou abandonnez d'abord le résultat en attente : le diagnostic utilise l'emplacement de traitement
1229|−14 LUFS · streaming
1230|−16 LUFS · podcasts
1231|−23 LUFS · diffusion
1232|−9 LUFS · masters forts
1233|Attaques → marqueurs
1234|Fondu enchaîné à la coupe
1235|Suppression des clics
1236|Suppression de l'écrêtage
1237|Suppression du ronflement
1238|Suppression des pops et bruits impulsifs
1239|Point d'enveloppe
1240|Expandeur
1241|Fondus
1242|Ajuster à la durée
1243|Joindre en un fichier
1244|Mono → stéréo
1245|Noise gate
1246|Réduction de bruit
1247|Hauteur (durée gardée)
1248|Supprimer l'offset DC
1249|Répéter
1250|Filtre anti-grondement
1251|Vitesse et hauteur (bande)
1252|Stéréo → fichier mono
1253|Tempo (hauteur gardée)
1254|Nettoyage de la voix
1255|Expression
1256|Étirement
"""

    private const val MANUAL_FR_1 = """
473a0aae|# Kadavra — manuel (v{v})
f8e07987|Rédigé à partir des propres descriptions de l'app : ses modules, ses pages et ses commandes. Dans l'app : ? dans le panneau d'un module.
305fe230|## Prise en main
dce3f13d|- **Les pistes** sont en haut : ajoutez-en une (+) et choisissez son type — Kadavra (audio et ses modules), Lambda (bruit, drones, images), Sapphire (composition). La session de la piste sélectionnée détermine les modules proposés par le panneau.
53cd9d57|- **Les modules** se choisissent avec ‹ › en haut. Chacun a des pages (onglets) et affiche d'abord ses commandes principales ; **Afficher plus**, juste en dessous, ouvre toutes les pages, groupes et commandes (**Afficher moins** les referme ; mémorisé par module). Le panneau défile quand il dépasse la hauteur de l'écran. Aucune astuce ne recouvre l'écran (0.75) : en cas de doute, le **?** — en haut de chaque module et dans la rangée du haut de Sapphire — ouvre ce manuel. Un double appui sur un curseur le remet à sa valeur par défaut, et pendant qu'on le fait glisser, sa valeur flotte au-dessus (avec « fin » quand le doigt s'écarte du curseur pour des pas plus fins).
10610aa1|- **La forme d'onde** (0.77) est l'endroit où l'on édite l'audio. **Appui** : la tête de lecture y va. **Glisser** à un doigt : défilement ; à deux doigts : zoom. **Appui long sur une région** : elle est sélectionnée — faites glisser ses **bords** pour la rogner, ses **poignées de fondu** rondes (coins du haut) pour régler ses fondus, ou faites un **appui long puis glissez** son corps pour la déplacer ; les bords s'aimantent aux autres bords, à la tête de lecture et aux marqueurs. **Appui long puis glisser** ailleurs : une sélection temporelle, dont les **bords** se déplacent aussi. Faire glisser un bord ou un fondu avec le doigt au-dessus ou en dessous de la rangée est plus précis (et sans aimantation). Les touches au-dessus de la forme d'onde suivent la sélection — une région (scinder, dupliquer, inverser, gain, supprimer…), une sélection temporelle (fondu d'entrée, fondu de sortie, silence, rogner, ajuster, copier, couper, coller, supprimer, boucle, normaliser ; tout Twilight est un module à part) — et **⋯** affiche toutes les touches. Annuler ↶ et Rétablir ↷ sont toujours là ; le scrub s'active dans le ⚙.
0ea89635|- **Dans Sapphire** (0.78) **Annuler** ↶ et **Rétablir** ↷ sont toujours dans la rangée du haut : dans le Tracker, le piano roll, un canal, le master. L'écran d'un canal a un **clavier** en bas (**⌨ Clavier** l'ouvre ou le replie ; mémorisé) : plusieurs doigts jouent des accords, un doigt qui glisse joue chaque touche qu'il traverse ; − et + changent l'octave, Vel la force de jeu. Le son passe par l'instrument, les effets et le master du canal : tout changement s'entend aussitôt. Dans le piano roll, une note sélectionnée a son propre point de durée ; avec plusieurs, un point en bas à droite de la sélection indique leur durée commune (ou « mixte ») et les modifie toutes ; l'anneau en haut à droite les étire proportionnellement.
af654300|- **Lecture** (0.81) : la touche à côté du transport indique comment la lecture se poursuit — **→ Avancer** continue après la fin jusqu'à l'arrêt, **↺ Boucle** revient au point de départ quand le contenu (ou le marqueur de fin) se termine. ⟳ boucle toujours entre les marqueurs.
06dedf82|- **Les en-têtes du Tracker** (0.81) ont **S** (solo : seuls les canaux en solo jouent) et **M** (muet) — depuis la 0.86, deux touches rondes en verre dépoli clair, allumées de leur couleur quand elles sont actives ; à l'horizontale, l'oscilloscope remplit la moitié basse de l'en-tête. L'écran d'un canal a S à côté de M. Dans le piano roll, glisser n'importe où dans le cadre d'une sélection déplace toutes les notes sélectionnées.
b75fb84b|- **La colonne du master** (0.84) est la première du Tracker — à gauche (en vertical) ou en haut (en horizontal), aussi large qu'un canal : son nom et son oscilloscope ; appuyez sur son en-tête pour ouvrir son écran. Ce n'est pas un canal : on ne peut ni la déplacer ni la supprimer, et les canaux glissés dessus se placent juste après elle.
f147978e|- **L'automation du master, en blocs** (0.85) : la colonne du master contient les blocs de son volume — le mix (0.86). Un appui sur un emplacement vide : + Bloc ici (quatre temps, au niveau de cet endroit), ou + Ligne d'automation pour le tempo ou ses effets, en lignes (AUTO M) à côté, comme pour un canal. Appuyez sur un bloc pour le sélectionner, à nouveau pour le dessiner ; faites-le glisser pour le déplacer ; maintenez-le pour Modifier, Durée, Supprimer. Les blocs d'une ligne ne se chevauchent pas ; en dehors, la courbe garde sa valeur. Un morceau avec d'anciennes courbes de master reçoit un bloc par courbe, sur ses points (même son).
d617af01|- **Un nouveau morceau commence sans canaux** (0.87) : le **+** du Tracker ajoute ce dont le morceau a besoin, un élément à la fois — un bloc (sur un nouveau canal d'instrument, à la tête de lecture), de l'audio (un nouveau canal audio), un canal vide, un bloc de mix sur le master ou une ligne d'automation du master. Les en-têtes affichent un nom court : celui du canal, ou son numéro et ce qu'il joue.
88450121|- **Le master fonctionne comme un canal** (0.87) : un appui sur un emplacement vide ouvre le même petit menu — + Bloc (le mix dans sa colonne ; celui de la ligne dans une ligne), + Automation (le tempo, ses effets), Coller ; maintenir puis déplacer marque ses blocs avec ceux des canaux (déplacés, copiés, supprimés ensemble) ; un bloc sélectionné a un point de durée à sa fin.
2c5593c9|- **La vue** (0.87) : Plus… → Vue : suit l'aiguille (seulement pendant la lecture ; un doigt sur la grille la met en pause un instant) ou reste là où vous la laissez. Un appui sur un bloc, une sélection ou une modification ne la déplace jamais, dans le Tracker comme dans le piano roll. Les noms près du bord continuent sous le côté qui s'estompe au lieu de se casser en colonne de lettres.
2c942752|- **La colonne d'un canal est entièrement à ses blocs** (0.85) : l'étroite bande de volume à droite a disparu. Le volume d'un canal s'automatise comme le reste : + Automation → Mix → Volume, dans sa propre ligne.
9c0723b4|- **Ajouter après / Ajouter avant** (0.85) : le menu d'un canal (maintenez son en-tête, ou le ≡ de son écran) ajoute un canal vide juste après lui (à sa droite, ou en dessous en horizontal) ou juste avant.
9e8a5ed6|- **Les options d'une note** (0.85) : Copier, Supprimer, Magnétisme, Plus… apparaissent quand une note est maintenue, ou pour un groupe de deux notes ou plus — pas quand une note est dessinée ou touchée. Elles flottent à l'écart de l'anneau d'étirement et du point de durée du groupe.
90cf1f6a|- **Marquer des blocs** (0.84) : maintenez le doigt sur la grille du Tracker et déplacez-le : les blocs qu'il survole sont marqués ensemble (un bloc déjà sélectionné les rejoint) et un cadre clair les entoure. Glisser n'importe où dans ce cadre les déplace tous, dans le temps et entre les canaux (les blocs d'automation gardent leur ligne). Leurs pastilles (0.86) : **Copier** (tels qu'ils sont placés), **Supprimer**, **Terminé** ; le menu rapide d'un emplacement vide propose alors **Coller** : le premier bloc à cet endroit, le canal le plus bas dans celui-ci, les autres là où ils étaient. Un appui sur un emplacement vide les relâche ; un appui sur un bloc le sélectionne seul. Maintenu immobile puis relâché, un bloc ouvre toujours son menu, et un emplacement vide son menu rapide.
4ddf678e|- **Dessiner pendant la lecture** (0.84) : pendant la lecture, les notes dessinées ou déplacées dans le piano roll restent muettes (elles sonnent quand l'aiguille les atteint) ; à l'arrêt, une note guide sonne à chaque fois qu'une note est déplacée vers le haut ou le bas. **↺ Boucle** revient dès que le dernier bloc se termine ; si la lecture démarre dans le silence qui suit, ce silence est d'abord joué une fois.
5a8b65d0|- **Les canaux de Sapphire** démarrent vides. Appuyez sur l'en-tête d'un canal dans le Tracker pour ouvrir son écran, puis **+ Ajouter** des modules : instruments (Kadavra Console, oscillateur, synthé FM, corde pincée, sampler, SoundFont, boîte à rythmes, patch modulaire), l'arpégiateur, des effets. Chaque module s'ajoute au son à sa place, de haut en bas, et rien n'est remplacé : un effet agit sur ce qui le précède, donc dans oscillateur → Wagner → oscillateur, le second oscillateur sonne sans effet. Faites glisser un cadre pour réordonner ; son ≡ le copie (à coller sur n'importe quel canal avec + Ajouter), le duplique ou le retire.
89461f34|- **Kadavra Console** (0.63) : + Ajouter → Kadavra Console — la banque de sons propre à l'app, ronde et douce, aux 32 kHz d'une console : les 128 instruments General MIDI par famille (piano, percussions chromatiques, orgue, guitare, basse, cordes, ensemble, cuivres, anches, flûtes, synth lead, pads et effets, instruments du monde, percussifs, effets sonores), les voix Kadavra (Upright Piano, Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Spiccato Strings, Breathy Flute, Aero Pad, Sky Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle, Console Chirp) et trois kits sur la table de batterie General MIDI (Console ; Bossa, avec balais, rimshot et surdo ; Aero, avec gouttes d'eau et verre). Il joue comme un module SoundFont (enveloppe, timbre, niveau). Il figure aussi dans la liste des SoundFonts de la banque. Crédits : piano, Salamander Grand Piano V3 d'Alexander Holm (CC-BY 3.0) ; cordes, cuivres, bois et piano droit, VSCO 2 Community Edition de Versilian Studios (CC0) ; claviers à lames, harpe, clavecin, saxo, kalimba et percussions, VCSL (CC0) ; le reste est synthétisé par Kadavra.
c93b8052|- **Console Bank 2** (0.82) : les instruments répondent au toucher. Le piano a quatre nuances enregistrées, les instruments frappés et pincés une attaque plus douce et plus sombre, les enregistrements leurs prises douces et fortes : jouez doucement et le son change, pas seulement son niveau. Les cordes, les cuivres et les bois sont désormais des enregistrements. Le téléphone sonne tant que la touche est tenue ; l'ancien s'appelle Console Chirp. À vélocité maximale, tous les autres instruments sonnent comme avant, et les morceaux faits avec la première banque la conservent.
8fdfb3d1|- **Canaux d'automation** (0.64) : dans le Tracker, + Automation (un appui sur un emplacement vide) ajoute un canal d'automation à côté du canal, de la largeur d'un canal, pour l'un de ses paramètres ; son en-tête indique AUTO et ce qu'il fait varier, et une ligne translucide marque la valeur par défaut du paramètre. Ses blocs affichent leur courbe ; Modifier l'ouvre pour la dessiner : avec **✎ Dessiner** activé, un doigt qui passe trace la courbe, point relié à point par des droites (un zigzag qui suit le doigt, jamais en escalier ; ce qu'il recouvre est remplacé), deux doigts déplacent et zooment ; **✋ Déplacer** fait défiler à un doigt comme avant. Un appui ajoute un point, un glissé en déplace un, un appui long change sa forme (palier, droite, courbes) ; la valeur par défaut apparaît en ligne translucide. Depuis la 0.83, un réglage automatisé de délai ou de réverbération est calculé à côté de la lecture, pas à l'intérieur, si bien qu'une ligne en mouvement ne risque pas de clic ; un rendu l'applique quand même sur place, toujours à l'identique.
2299af3f|- **Le Tracker à l'horizontale** (0.66 ; dans Général depuis la 1.2.0) : Général (le ⚙ de la barre) → TRACKER **⇅ Vertical** / **⇆ Horizontal** — le temps de gauche à droite, les canaux en lignes, leurs en-têtes à gauche, les numéros de mesure en haut, les canaux d'automation en lignes sous leur canal ; notes et courbes montent. Tout fonctionne de la même façon, tourné ; le choix est mémorisé.
5cf17098|- **Son de démarrage** (0.67–0.75) : à l'ouverture de l'app, une fois chargée, le son de Kadavra retentit et le logo s'anime en moins d'une seconde — ses points dodus et brillants arrivent de partout sur l'attaque du son, chacun vivant à sa façon, tournent autour du coin supérieur gauche de plus en plus vite, puis se rassemblent dans le logo avec un léger rebond, leur éclat s'estompant là où le logo naît ; l'écran derrière passe du flou au net. C'est le son lui-même qui donne le tempo (pas la rotation de l'écran). La touche **Son de démarrage** du Manuel le coupe ou le rétablit. Les points du logo sont légèrement nacrés, sans ombre (0.74).
a7d84768|- **La banque de sons** : les SoundFonts et samples que vous importez restent dans l'app pour tous les morceaux (+ Ajouter → SoundFont ou Sampler les liste, avec Importer). Un module SoundFont affiche son preset en grand (‹ ›, Presets… avec recherche) et a sa propre enveloppe, son timbre et son niveau ; « Garder dans la banque » conserve un module avec ses réglages. Un morceau copie ce qu'il utilise.
debb07de|- **Autres formats d'instrument** (0.61) : Importer… dans la liste des SoundFonts accepte un .sf2, un **.sf3** (ses samples compressés décodés) ou un **.zip** (ou .dslibrary) d'instruments **SFZ** ou **DecentSampler** avec leurs samples — chacun devient un preset d'un SoundFont de la banque : zones de touches et de vélocité, notes fondamentales, accord, volume, panoramique, boucles et enveloppe de volume sont conservés (pas les filtres, la modulation, les déclenchements au relâchement ni les keyswitches ; des round robins, le premier).
6df584d1|- **Le sampler** : + Ajouter → Sampler prend un sample de la banque, n'importe quel fichier audio (WAV, MP3, FLAC, OGG…) ou une piste à la tête de lecture. Dans SAMPLE, faites glisser S et E pour garder un passage, L pour le mettre en boucle ; Normaliser, Détecter la note (ROOT accordé), Inverser, fondus, Tranches (aux transitoires ou égales, une par touche), une fois ou tant que la touche est tenue, à sa propre hauteur ou à celle des touches.
3f572e80|- **La boîte à rythmes** : + Ajouter → Boîte à rythmes. PADS : 16 pads (appuyez sur l'un pour l'écouter et le modifier), chacun un son de batterie synthétisé (grosse caisse, caisse claire, clap, charleys, toms, rimshot, cloche, cymbale, claves, zap, bruit, goutte d'eau, shaker) ou un sample (banque, une piste, n'importe quel fichier audio), avec accord, déclin, niveau et panoramique ; PAD : timbre, claquement, saturation, groupe d'étouffement (le charley fermé coupe l'ouvert), inversion, début et fin d'un sample ; KIT : Boom, Punch, Synthwave, Bossa (grosse caisse feutrée, rimshot, balai, shaker, surdo, agogô, triangle, pandeiro ; un peu de swing), Aero (grosse caisse ronde, claquement, gouttes d'eau, bulle, verre, carillon, scintillement), Crushed, Lo-fi, Trap, Techno. PAS : une grille des pads sur le bloc du canal (+ 1 mesure en crée un) : appuyez sur un pas pour l'activer ou le désactiver, maintenez-le pour le modifier — vélocité, probabilité, ratchet (le coup répété dans le pas, sa hauteur et sa vélocité qui évoluent), grille (1/8, 1/16, 1/32, triolets), swing, remplir un pad (chaque pas, contretemps, temps…). Les pas sont des notes ordinaires : le Tracker et le piano roll les affichent aussi. Un pas peut jouer son pad **à l'envers** (REVERSE ; les touches une octave et une tierce au-dessus des pads, 52–67, les jouent à l'envers).
2278eb03|- **Breaks** : KIT → Découper un break… — une boucle (de la banque, d'une piste à la tête de lecture ou de n'importe quel fichier audio) découpée sur ses frappes ou en 8 ou 16 tranches égales sur les pads (elles se coupent entre elles), accordée pour durer 1, 2 ou 4 mesures au tempo du morceau, et son ordre d'origine écrit dans un nouveau bloc, prêt à être réarrangé, répété et inversé.
83a59278|- **Stutter** (+ Ajouter → Breaks et saleté) : un beat repeat — à chaque temps, 2 temps, mesure…, depuis OÙ et pendant COMBIEN DE TEMPS, une tranche de la GRILLE (1/4 à 1/64, triolets) est capturée et répétée, chaque répétition avec plus de FADE et de PITCH, à l'envers si demandé, avec une PROBABILITÉ décidée chaque fois de la même façon. **Crusher** : saturation vers une forme (douce, dure, repli, redressement), fréquence d'échantillonnage, bits, timbre, sortie. Les deux fonctionnent aussi sur les pistes, les bus et le master, au tempo du morceau.
56ed95eb|- **Synthwave** (0.62) : + Ajouter → **Synthé FM** (deux opérateurs : RATIO, DEPTH, DEPTH DECAY, DEPTH HOLD, FEEDBACK — pianos électriques, cloches, basses), oscillateurs jusqu'à 7 voix à l'unisson (un supersaw) ; effets **Chorus** (modes I, II, I+II ou libre) et **Pump** (le niveau baisse à chaque temps, 1/8, 1/2 ou mesure et revient selon une courbe : le pompage de sidechain au tempo du morceau).
76ff0a08|- **Des modules plus poussés, sans presets** (0.65) : les sons se construisent, ils ne se choisissent pas — + Ajouter ne propose que des modules. **Corde pincée** (Karplus–Strong) : BRIGHTNESS (du feutre au médiator), RING (secondes avant extinction au do central ; les notes graves résonnent plus longtemps), POSITION (près du chevalet, mince ; au milieu, rond) ; avec l'enveloppe, le filtre, les LFO et la modulation de n'importe quel module — guitares, harpes, kotos, basses, cloches pincées. Chaque module d'oscillateur, FM et corde a un mode de filtre **FORMANT** (trois résonances de voyelle : le curseur de coupure devient VOWEL, u o a e i, et suit l'enveloppe du filtre, les LFO et la modulation — basses qui parlent, chœurs, balayages de voyelles) et **DRIVE** (saturation après le filtre).
b02c1284|- **Les réglages par pages** (1.5.3) : d'abord les réglages propres au studio, puis Écran, Langue (English, Português, Español, 日本語), Son et Diagnostic. Une touche à plusieurs valeurs ouvre une petite liste de ces valeurs.
b156528d|- **Lecture stable** (1.5.2) : la sortie démarre avec la mémoire tampon dont ce téléphone a besoin et s'en souvient, pour que lecture et reprise ne claquent pas ; le limiteur du master baisse les crêtes avant qu'elles n'arrivent, donc rien ne sature ; les vumètres retombent à zéro à l'arrêt. Si le téléphone claque encore : roue dentée → **Sortie stable**.
a2492671|- **D'un bord à l'autre** (1.5.1) : à l'horizontale, la fenêtre occupe tout l'écran et ses rangées de touches ne glissent jamais (sur un écran étroit, elles sont un peu plus petites). Dans Kadavra et Lambda, chaque emplacement a son propre temps et il n'y a pas de M. Dans le canal de Sapphire, le clavier s'affiche quand un instrument ou l'arpégiateur est ouvert.
510906e3|- **La fenêtre, rangée** (1.5.0) : à l'horizontale, l'état est à côté du logo et la table de mixage occupe toute la hauteur à droite. L'Importer de Kadavra devient Éjecter quand la piste a son audio. Dans Sapphire, un canal s'ouvre avec une seule rangée compacte (menu, nom, son oscilloscope, fermer) — son volume et son panoramique sont dans la table de mixage ; la rangée du master est en haut de celle-ci. Avec le Tracker de gauche à droite, la touche de la grille est dans son coin. Le master a un limiteur : les mix trop forts sont baissés au lieu de saturer.
b7b672c3|- **La fenêtre en paysage** (1.4.0) : à l'horizontale, l'app tient en une fenêtre — la table de mixage sur le côté droit, le clavier d'un canal en bas ; ⚙ → Îlots pour les anciennes colonnes. ⚙ → Langue : Português, Español. Glissés : le point marque où le glissement arrive (sur le côté, et vers le haut ou le bas) ; deux doigts sur le côté : l'attaque du vibrato.
99d5d6ca|- **Glissés** (1.3.0) : dans le piano roll, Glissé sur une note, puis ∿ pour le façonner — faites-le glisser, son point aussi, pincez pour le vibrato ; maintenez une seconde note pour les relier. Deux appuis rapides suppriment une note (Général → NOTES). Plein écran : ⚙ → Barre d'état.
5e3e23f4|- **Un module à la fois** (1.2.0) : dans un canal de Sapphire, appuyez sur le nom d'un module pour l'ouvrir par-dessus tout le studio ; le ˅ de son en-tête (1.3.0) ramène le reste. Le LFO 1 est sous ENVELOPE, le LFO 2 sous FILTER. Appuyez sur une note pour ses touches ; maintenez un espace vide pour marquer où coller. L'automation se dessine avec ✎ activé. **Paysage** est dans le ⚙.
955e26ec|- **Des studios autonomes** (1.1.0) : chaque studio joue et exporte de lui-même. **⚙** dans chaque studio : export, scrub, réglages de l'app et diagnostic. **Traiter** met le résultat en place ; **Aperçu** le joue. **Que faire** se trouve derrière le ?. Dans Sapphire, le clavier d'un canal ouvert est en bas, à la place de la table de mixage.
071af147|- **Kadavra 1.0** (1.0.0) : la première version complète — tout ce qui précède, réuni.
f5336e78|- **Effets** (0.99.5) : **EQ dynamique** (+ Ajouter → EQ), **Délai à bande** et **Convolver** (+ Ajouter → Espace), et les salles Studio, Spring et Vast de Wagner. Le convolver est l'effet le plus lourd : sur un téléphone plus lent, gardez son LENGTH court.
5210faa2|- **Plus de sons** (0.99.4) : douze nouveaux presets d'instrument (‹ › sur un instrument à couches), les kits de batterie Lo-fi, Trap et Techno, et VARIATION sur un SoundFont (chaque note légèrement différente, pour des notes répétées qui sonnent jouées).
5ea2835e|- **Outils de mixage** (0.99.3) : **Multibande**, **De-esser** et **Transitoire** dans + Ajouter → Niveau. Un **Compresseur** ou un **Gate** sur un canal peut écouter un autre canal : appuyez sur **Clé : soi-même** sur son cadre pour choisir (la grosse caisse qui fait baisser la basse). Dans le piano roll, ⋯ → **Plus de modifications…** : quantifier (entièrement ou à moitié), swing, humaniser, crescendo, vélocités, rétrograder, inverser les hauteurs, gratter.
662170e1|- **Clavier et TalkBack** (0.99.2) : avec TalkBack, chaque touche du clavier d'un canal est annoncée quand le doigt la trouve ; un double appui la joue.
76b312c2|- **Faible latence** (0.99.1) : ce que vous jouez s'entend plus tôt — la mémoire tampon de sortie est aussi petite que le téléphone le permet. Si la lecture claque sur votre téléphone, activez **Sortie stable** (touches du Manuel) : un tampon plus grand, un peu plus de délai.
24a56641|- **Les morceaux en fichiers .kdv** (0.99) : Sapphire → **Projets** garde chaque morceau en .kdv dans **Documents/Kadavra/Projects** (autorisez-le une fois) : dossiers, enregistrer, ouvrir, renommer, couleur, déplacer, dupliquer, supprimer ; **Importer** des morceaux ou un dossier entier ; **Exporter** certains ou tous, avec ou sans l'audio. À l'ouverture, un morceau retrouve ses sons dans l'app, dans vos dossiers de samples ou sur le téléphone. **Dossiers de samples** (Général → Banque de samples…) : n'importe quels dossiers du téléphone contenant des sons, autant que vous voulez.
716f0eec|- **Micro et boucle** (0.98) : l'icône **micro** à côté de l'enregistrement enregistre dans l'emplacement sélectionné ; l'icône **signal** de la barre vous permet de l'écouter. **Boucle** revient au début quand la dernière mesure se termine.
9a34b39e|- **Vidéo du champ** (0.97, Lambda) : Exporter… → **Vidéo du champ** crée un MP4 du Champ — le champ en mouvement, le point que lit son son, et ce son.
fc160249|- **Console Bank 3** (0.96) : le Kadavra Console gagne six familles bien à lui — **Experimental**, **Breakcore**, **Hyperpop**, **Dreamcore**, **L'ère des consoles**, **Nostalgie** — et les kits **Breakcore**, **Hyperpop**, **Chip** et **Lo-fi**. Les morceaux faits avant gardent la banque avec laquelle ils ont été faits.
28ad6150|- **Feuille d'export, balance du master** (0.95) : l'**Exporter…** de Kadavra et de Lambda demande QUOI, OÙ (le téléphone, Sapphire, une banque de samples), PLAGE et QUALITÉ, puis **Exporter maintenant**. Dans M, **M PAN** équilibre le mix du studio (Sapphire : MASTER PAN dans sa table de mixage). Général → **EN-TÊTES DE CANAL** : Gain, Pan, Volume affichés dans les en-têtes du Tracker.
933dfba1|- **Wavetable** et **Granular** (0.94) : + Ajouter → **Wavetable** — jusqu'à huit trames, chacune un cycle dessiné au doigt ou par les barres de ses harmoniques (additif) ; **POSITION** passe de l'une à l'autre (MOD → largeur d'impulsion la déplace) ; Forme…, Lisser, Dessiné ↔ Harmoniques, + Trame. + Ajouter → **Granular** — un sample en grains : GRAIN POS (la ligne sur la forme d'onde), GRAIN SIZE, DENSITY, SPRAY, SCAN (0 le fige), PITCH RAND, WIDTH ; MOD → début du sample déplace l'endroit des grains.
cbe00748|- **Field** et **Biology** (0.93, Lambda) : Field transforme une graine en champ mathématique, affiché dans son panneau et entendu avec une voix **harmonique** ou d'**ensemble** — **libre** (il glisse sur toute sa durée) ou **au tempo** (BARS, et un STEP qui le lit et le frappe sur la grille). Biology fait pousser un organisme sonore sur la piste sélectionnée : grains, créatures résonantes et échos qui l'écoutent, d'une intensité AT START à une intensité AT END le long d'une CURVE.
7df51e75|- **Projets** (0.92) : les morceaux de Sapphire vivent dans des dossiers du téléphone (Kadavra/Projects) : **Enregistrer** (dans son dossier ; il s'enregistre aussi tout seul quelques secondes après chaque modification), **Enregistrer comme nouveau…**, **Ouvrir**, **Renommer** (le dossier aussi), **Couleur**, **+ Nouveau morceau**. Les clips audio peuvent durer jusqu'à vingt minutes : au-delà de deux, ils sont lus depuis le stockage pendant la lecture.
f68650c0|- **La table de mixage de Sapphire** (0.91) : jusqu'à 64 canaux en bas tant que Sapphire est ouvert — chacun allumé selon son niveau, avec **M** et **S** ; sept à la fois, les autres glissant sous le master. Maintenez une tranche : **Tout couper** ou **Réinitialiser**. La colonne de droite est le volume du canal sélectionné (ou du master, avec M choisi) ; **Gain · Pan · Volume** ouvre ses curseurs. On change de studio avec les touches sous l'en-tête (KADAVRA, SAPPHIRE, LAMBDA).
8b0f0a2c|- **Trois studios** (0.90) : l'en-tête est fixe — Kadavra, Sapphire, Lambda — et un appui en ouvre un là où on l'a laissé. Chacun a ses sept emplacements : les **1–7** de la table de mixage (un appui ouvre un emplacement ; les vides sont plus sombres) et **M**, le mix du studio avec son propre master. L'**Exporter…** de Kadavra et de Lambda envoie cet audio, le mix ou tous les audios vers le téléphone, vers Sapphire (un nouveau canal audio) ou vers une banque de samples. Sapphire garde les projets.
5fd0dd58|- **Général** (0.89) : le ⚙ près du Tracker — tempo du morceau, mesure, lignes par temps et gamme ; **Exporter…** (le mix du morceau, chaque canal ou le MIDI ; les mesures ; vers un dossier du téléphone, vers Kadavra ou vers une banque de samples ; WAV 16, 24 ou 32 bits flottant), **Importer…**, **Banques de samples…**. Les nouveaux canaux viennent du **+** après le dernier canal et du **+** sur la ligne après celui sélectionné. Un bloc, un groupe ou une note glissé vers un bord entraîne la vue avec lui.
6c00903e|- **Banques de samples** (0.89) : des dossiers de sons sur le téléphone, dans un dossier Kadavra choisi une fois. Chacune a un nom (celui de son dossier : renommer l'une renomme le dossier) et une couleur. Le + Audio d'un canal audio : **Importer de l'audio** (directement), **Importer dans la banque de samples**, **Importer depuis la banque de samples** (Nouveau y ajoute un fichier et l'y garde).
bd2a8b21|- **Mouvement** (0.88 ; sa section a disparu en 1.1.0 — les sons gardent leurs mouvements, MOD fait varier les paramètres) : la section **MOTION** d'une couche d'oscillateur, FM ou corde a un onglet par paramètre — VOL, CUT, RES, PITCH, PAN, PW, RESO — chacun avec une **Enveloppe** (délai, attaque, maintien, déclin, soutien, relâchement, quantité dans les unités du paramètre) et un **LFO** (forme — sinus, triangle, dent de scie, carré, aléatoire, dérive, rampe — vitesse ou tempo, délai, attaque, quantité, global : toutes les notes sur un seul LFO, ou chacune le sien). Le graphique le dessine en mouvement ; un • marque les onglets qui bougent. SOURCE → **+ Onde** ajoute jusqu'à trois ondes sous la couche (forme, intervalle, réglage fin, niveau), toutes sous ses enveloppes et son filtre. FILTER → **RÉSONATEUR** : un filtre en peigne accordé sur la note (rapport, demi-tons, résonance, amortissement). L'en-tête du son a **+ Couche** pour une couche à son propre schéma.
28140fa5|- **Canaux audio** : + Canal → Canal audio (ou + Ajouter sur un canal vide → Canal audio). Ses clips sont de l'audio, pas des notes : **● Enreg.** enregistre le micro depuis la tête de lecture pendant la lecture du morceau (utilisez un casque), ou apportez de l'audio de la banque, d'une piste Kadavra ou de n'importe quel fichier (Importer…) ; dans le Tracker, un emplacement vide du canal propose + Audio ici. Un clip se déplace et se redimensionne comme un bloc. Sur l'écran du canal : GAIN, PITCH, MODE — **bande** (sa propre vitesse ; la hauteur la change) ou **warp** (étiré sur le clip : il suit le tempo et la grille, hauteur à part ; FIT sur 1–16 mesures), LENGTH pendant qu'il dure, START dans le fichier, fondus, REVERSE, LOOP. Effets et automation comme sur n'importe quel canal.
5e82ebb9|- **Ratchets sur n'importe quelle note** : RATCHET, ROLL PITCH et ROLL VELOCITY sont sur la page NOTE (et sur le pas de la grille de batterie).
5ddf729e|- **Que faire** (derrière le ?) liste des choses à faire (« étirer un son », « nettoyer un bruit », « faire un drone », « écrire un morceau ») et ouvre le studio et le module qui les font.
22e721ff|- **Traiter** applique le module sur la piste (ou une plage) et met le résultat en place (Annuler le retire) ; **Aperçu** joue un court passage.
7ff308cb|- **Import/Export** : WAV, FLAC ou Opus ; fréquence d'échantillonnage, dither, mono, tags et mastering dans **Options** ; chaque export rendu est mesuré et relu.
c892db9c|- **Chaque emplacement à part** : dans Kadavra et Lambda, chaque emplacement s'entend et se voit sur son propre temps (1.5.1 : pas de M) ; les vumètres sont dans **Vumètres**.
e9a1d0a5|- **Confidentialité** : Kadavra n'a pas accès à Internet et ne collecte rien ; projets et enregistrements restent sur le téléphone.
0ae3a4da|## Mouton
c3184fc5|Étirement temporel spectral : Extreme (nuages doux, jusqu'à 100x) ou Vocoder (attaques conservées, gel, étalement, hauteur).
3144e2be|### ÉTIREMENT
15ff8b0d|Le mode, de combien le son s'allonge, et (Extreme) sa fenêtre et sa graine ou (Vocoder) la hauteur.
8f4e9c9b|### VOCODEUR
9bd4e913|L'analyse du vocodeur (taille de FFT, recouvrement, fenêtre), l'étalement et le gel spectral.
b1c5c1c1|### TRANCHES (avancé)
b604dee9|Découpe l'entrée en tranches et les réordonne avant que ce module ne la traite (un pré-traitement).
4b262dc1|### Commandes
fbe8b9fe|- **ATTAQUES** : Vocoder : les attaques sont gardées telles quelles au lieu d'être étalées par l'étirement.
106a7694|- **FACTEUR** : En combien de tranches l'entrée est découpée avant le traitement (2 à 512) ; elles sont réordonnées au hasard (avec graine).
47358db3|- **FFT** : Taille d'analyse du Vocoder : plus grande = hauteur plus fine, nappes plus douces ; plus petite = timing plus net. Auto : selon la fréquence.
00fe1d85|- **FIGER** : Vocoder : maintient le son à FIGER À pendant cette durée (0 = pas de gel) ; le reste est joué étiré.
d01c4911|- **FIGER À** : Où le gel spectral se maintient : 0 = le début, 1 = la fin du matériau.
7dbf3732|- **MODE** : Extreme : Paulstretch (nuages doux, toute durée). Vocoder : un vocodeur de phase qui garde les attaques, le gel, l'étalement et la hauteur.
06e708cd|- **CHEVAUCHEMENT** : Recouvrement du Vocoder : 8× est plus doux sur les longs étirements, 4× est plus léger.
9a6c82a8|- **HAUTEUR** : Vocoder : transpose en demi-tons en gardant la durée.
c44bf98c|- **GRAINE** : La graine aléatoire : même graine et mêmes réglages donnent toujours le même résultat ; changez-la pour une nouvelle variation.
d45965fc|- **FORME** : Fenêtre du Vocoder : Hann (par défaut) ou Blackman-Harris (sépare mieux les partiels proches).
d80cecf0|- **TRANCHES** : Active ou désactive le pré-traitement en tranches. Désactivé : le module traite l'entrée telle quelle.
d118e6c9|- **ÉTALEMENT** : Vocoder : étale le spectre dans le temps ; plus haut = plus délavé, fantomatique.
f647d032|- **ÉTIREMENT** : Facteur de durée, de 1x à 100x. 8x transforme 10 s en 80 s. La hauteur ne change pas ; les attaques se fondent en texture.
9fcbded2|- **VARIATION** : À quel point les longueurs des tranches diffèrent : 0 = tranches égales, 1 = longueurs variant jusqu'à ±90 %.
2d4867b0|- **FENÊTRE** : Fenêtre d'analyse, de 0,05 à 1 s. Les fenêtres courtes gardent plus de rythme mais sonnent granuleuses ; les longues donnent des drones doux et flous.
5dc71550|## Safo
e7c359db|Synthèse granulaire avancée : des milliers de grains minuscules lus depuis une piste ou le micro, hors ligne (Traiter) ou en direct (Direct).
efc2075b|### GRANULATION
5d73b5f2|Les grains eux-mêmes : leur taille, combien par seconde, à quel point ils sont dispersés dans le temps, l'espace et la hauteur.
9f9d6be7|### FORME D'ONDE
7ae1b479|Où les grains sont lus dans la source : la région de boucle, sa vitesse de lecture, le mode de lecture et la durée de sortie.
c1f6a965|### ENV. (avancé)
4ac5e508|La forme de l'enveloppe de chaque grain : comment il apparaît et disparaît.
72f37989|### FX (avancé)
e0d88d00|Effets après les grains : effets Magie, réverbération et gel.
b43f6b5d|### FORME (avancé)
e035d2de|Chaque grain : son propre filtre, un niveau aléatoire, des positions calées sur des points, sa probabilité de jouer.
cf1a1db5|### MOD. (avancé)
5ad0ae27|Un LFO et une enveloppe sur toute la durée, chacun faisant varier position, hauteur, taille, densité, panoramique ou filtre.
06d8fdfd|### COUCHE
380aae55|Une seconde source mélangée (une autre piste) et les presets de Safo : choisir, enregistrer, supprimer.
e9531dfd|### JOUER
2767b25f|De grandes commandes pour jouer en direct : un pad (horizontal : où il lit ; vertical : hauteur) et FIGER.
f57ef487|### ENTRÉE (avancé)
919d3d86|En direct depuis le micro : la durée de la fenêtre granulée et à quelle distance derrière l'audio le plus récent elle se termine.
c94e34a8|- **QUANTITÉ** : Dose d'effet Magie appliquée, de 0 à 1.
6455612a|- **RETOUR** : Micro : à quelle distance derrière l'audio le plus récent la fenêtre se termine, de 0 à 600 s ; au-delà d'1 min, il faut un enregistrement.
319d1913|- **PROBABILITÉ** : La probabilité que chaque grain joue : plus bas = textures plus clairsemées, brisées.
fa695b61|- **DISPERSION DE COUPE** : La fréquence du filtre de chaque grain est déplacée au hasard jusqu'à ce nombre d'octaves : un nuage scintillant et varié.
6598e4b5|- **COUPURE** : La fréquence du filtre des grains.
cede8f83|- **DÉCLIN** : Fondu exponentiel sur chaque grain : 0 = aucun, 1 = fort (grains percussifs).
b216b330|- **SUPPRIMER** : Supprime l'un de vos presets.
23f20213|- **DENSITÉ** : Grains lancés par seconde, de 1 à 500 Hz. Des valeurs basses donnent des clics ou notes séparés, des valeurs hautes un nuage continu.
fbf12d48|- **ÉCART** : Retard aléatoire du début de chaque grain (0 à 1 du temps entre grains) : 0 = pulsation régulière, 1 = dispersé.
876e7dea|- **FIN** : Fin de la région de boucle dans la source (temps).
b70d2c3c|- **ENV.** : Enveloppe interne de chaque grain : Hann (douce), triangle, Gauss (douce et étroite) ou rectangle (bords nets, clics).
4c5c4f8c|- **CYCLES D'ENV.** : Combien de fois l'enveloppe se répète dans un grain : plus de cycles = un trémolo dans le grain.
cd538a33|- **PROF. D'ENV.** : De combien (et dans quel sens) l'enveloppe fait varier sa cible (0 = désactivé).
4e2025ce|- **PHASE D'ENV.** : Où l'enveloppe du grain commence dans son cycle (0 à 1).
2577f02c|- **FORME D'ENV.** : La forme de l'enveloppe : montante, descendante, ou montante puis descendante.
2b438e17|- **ENV. VERS** : Ce que l'enveloppe sur toute la durée fait varier (en direct, elle se répète).
67e0afe5|- **FILTRE** : Chaque grain passe par son propre filtre : passe-bas (plus sombre), passe-haut (plus fin) ou passe-bande (une bande accordée).
0537e2c5|- **FOCUS** : Mode PROB : à quel point les grains se concentrent sur les passages les plus forts (positions tirées en proportion de niveau^(3 x FOCUS)).
1ba1a1fd|- **FIGER** : Direct : maintient la réverbération et le matériau actuels pendant la lecture.
7c676c70|- **FIGER À** : Hors ligne : fige la réverbération à cette fraction du résultat, puis la laisse résonner (« off » = jamais).
682ac787|- **GLISS.** : Glissement de hauteur sur chaque grain, en demi-tons du début à la fin.
a74b94ad|- **GRAINS** : Motif rythmique : jouer ce nombre de grains, puis sauter SILENCE grains.
ecda96f5|- **TAILLE GRAIN** : Durée de chaque grain, de 5 ms à 1 s. Les grains courts bourdonnent et brouillent la hauteur ; les longs gardent la source reconnaissable.
07dd5742|- **VARIATION** : Oscillation rapide et aléatoire de hauteur par grain, jusqu'à ± ce nombre de demi-tons.
4104916c|- **COUCHE** : Une seconde source pour Traiter/Aperçu : une autre piste avec de l'audio, mélangée via MIX DES COUCHES.
a3e1e28a|- **MIX DES COUCHES** : Une seconde source (COUCHE : une autre piste) mélangée, avec sa propre graine (Traiter/Aperçu).
4c79ae96|- **HAUTEUR DE LA COUCHE** : La hauteur de la seconde source, ajoutée à HAUTEUR.
1a3ca691|- **DURÉE** : Durée du résultat hors ligne en secondes (Traiter et Aperçu).
b31674d3|- **PROF. DU LFO** : De combien le LFO fait varier sa cible (0 = désactivé). Appliqué au départ de chaque grain : jamais de clic.
fedca71c|- **VITESSE DU LFO** : La vitesse du LFO.
5293fc32|- **LFO VERS** : Ce que le LFO fait varier : position de lecture, hauteur, taille de grain, densité, panoramique ou filtre du grain.
ba839998|- **ONDE DU LFO** : L'onde du LFO : sinus, triangle ou un niveau aléatoire par cycle.
94c10732|- **BOUCLE** : Mode nuage : ce qui se passe aux bords de la boucle : retour au début, aller-retour, ou aller-retour avec des grains lus à l'envers au retour.
d89d58d3|- **DISPERSION DU NIVEAU** : Le niveau de chaque grain est baissé au hasard jusqu'à cette valeur : des nuages irréguliers et naturels.
5fe545c3|- **MAGIE** : Un effet sur les grains : chorus, trémolo, élargissement Haas, délai déphasé ou vibrato.
4833673b|- **PANORAMIQUE** : Position gauche/droite aléatoire par grain : 0 = au centre, 1 = totalement écarté.
e27805d5|- **HAUTEUR** : Transposition de chaque grain en demi-tons, par rééchantillonnage.
83c8cd48|- **PRÉRÉGLAGE** : Points de départ (nuage, scintillement, pluie, bégaiement, nappe figée…) et vos presets enregistrés ; la boucle et la durée restent.
5b1573a2|- **QUANTIFIER** : Positions de lecture calées sur ce nombre de points de la boucle (0 = n'importe où) : des grains rythmiques et répétés.
ffda2483|- **RAMPE** : Incline l'enveloppe du grain : négatif = attaque rapide et long fondu, positif = montée lente et fin rapide.
931428d8|- **RÉSO.** : La résonance du filtre des grains.
11974120|- **RÉVERB** : Dose de réverbération sur le nuage de grains, de 0 à 1.
9082b556|- **INVERSER** : Probabilité qu'un grain soit lu à l'envers, de 0 à 1.
"""

    private const val MANUAL_FR_2 = """
10124af1|- **LECTURE ALÉAT.** : Décalage aléatoire de l'endroit où chaque grain lit, en fraction de la boucle : 0 = suit la tête de lecture, 1 = n'importe où dans la boucle.
e5cf9821|- **S&H** : Sample & hold : les valeurs aléatoires (décalage de lecture, panoramique, hauteur) ne sont retirées que tous les N grains (1 = à chaque grain).
1c11b00f|- **ENREGISTRER** : Enregistre les réglages de Safo comme preset de cette session (nouveau, ou en remplaçant l'un des vôtres).
a5035023|- **SILENCE** : Motif rythmique : grains sautés après chaque groupe de GRAINS. 0 = sans trous.
5b303b91|- **DOUX** : Filtre passe-bas en sortie (Hz) ; « off » à 20 kHz. Adoucit les nuages de grains durs ou qui cliquent.
c03556e8|- **SOURCE** : Où lisent les grains : CLOUD parcourt la boucle à la VITESSE ; PROB privilégie les passages forts (FOCUS) ; FIELD dérive, en déplaçant lecture et hauteur (TURB).
eb87938f|- **VITESSE** : Mode nuage : vitesse à laquelle la position de lecture parcourt la boucle (1 = vitesse d'origine, 0 = figé, négatif = à l'envers).
b7affdb3|- **ÉTENDUE** : Décalage de hauteur fixe et aléatoire par grain, jusqu'à ± ce nombre de demi-tons (un nuage qui sonne comme un accord).
7be466e0|- **DÉBUT** : Début de la région de boucle dans la source (temps).
a376673f|- **TURB** : Mode FIELD : vitesse et turbulence du point qui guide la position de lecture et la hauteur.
4a33a9af|- **FENÊTRE** : Micro : durée de l'audio que lisent les grains, de 2 à 120 s. Au-delà d'une minute, il faut un enregistrement en cours.
593fa5c0|## Charon
ea638533|Égaliseur paramétrique : huit bandes (cloches, plateaux, filtres passe, coupe-bande, inclinaison) dessinées en courbe, avec analyseur, M/S et G/D.
f3795102|### BANDE
080b6e97|La bande ouverte : activée, type, fréquence, gain, Q, pente, côté et solo. Faites glisser son point sur la courbe.
ad331ffd|### EQ
bb22e283|L'égaliseur entier : mode stéréo, sortie, comparaison A/B, presets, l'analyseur, réinitialisation.
3ea65873|- **A/B** : Bascule entre deux réglages, A et B, pour les comparer ; celui qu'on n'entend pas est conservé.
d08e5e36|- **ANALYSEUR** : Le spectre derrière la courbe : la piste à la tête de lecture avant Charon, après, les deux, ou désactivé.
7ea7f920|- **CLOCHE** : Cloche (pic) : renforce ou atténue une zone autour de sa fréquence.
b888567c|- **ACCENTUATION** : Accentuation (+) ou atténuation (−) de la bande 1, ±24 dB : cloches, plateaux et inclinaison. Les filtres passe et le coupe-bande n'en ont pas.
130ed3fc|- **BP** : Passe-bande : ne garde qu'une zone autour de sa fréquence.
58b4c046|- **COPIER** : Copie le réglage entendu dans l'autre (A vers B, ou B vers A).
c1ce2ef9|- **FRÉQ.** : Fréquence de la bande 1, de 20 Hz à 20 kHz : le centre d'une cloche, d'un coupe-bande ou d'un passe-bande ; le coude d'un plateau ou d'un filtre passe.
eb6e7153|- **HI** : Plateau aigu : renforce ou atténue tout ce qui est au-dessus de sa fréquence.
ac8019b3|- **HP** : Passe-haut : retire ce qui est sous sa fréquence (12 à 48 dB par octave).
0024387f|- **LO** : Plateau grave : renforce ou atténue tout ce qui est sous sa fréquence.
fcb3ef9b|- **LP** : Passe-bas : retire ce qui est au-dessus de sa fréquence (12 à 48 dB par octave).
1b200a7a|- **MODE** : Stéréo : chaque bande sur les deux canaux. Gauche/Droite : bandes par canal. Mid/Side : bandes au centre (G+D) ou sur les côtés (G−D).
06c0cb80|- **COUPE-BANDE** : Coupe-bande : retire une zone étroite (ronflement, sifflement, résonance).
fda7999e|- **ACTIVÉ** : Bande 1 activée ou non ; désactivée, elle ne fait rien (ses réglages sont gardés).
3b674b71|- **SORTIE** : Niveau après les bandes, ±24 dB : pour égaliser le volume avant et après (A/B à l'oreille, pas au volume).
6ac9b22a|- **PK** : Cloche (pic) : renforce ou atténue une zone autour de sa fréquence.
54889451|- **PRÉRÉGLAGE** : Points de départ (voix, coupe-bas, air, coupe-bande anti-ronflement, M/S…) et vos presets enregistrés.
4324a72f|- **Q** : Largeur de la bande 1, de 0,1 à 18 : bas = large et doux, haut = étroit (cloches, coupe-bande) ; pour les filtres passe, au-dessus de 0,71, un pic résonant.
1270783e|- **RÉINITIALISER** : Toutes les bandes reviennent par défaut (plat), mode Stéréo, sortie 0 dB.
e55dc738|- **ENREGISTRER** : Enregistre le réglage entendu comme preset de cette session (nouveau, ou en remplaçant l'un des vôtres).
d543855b|- **SIDE** : En mode Gauche/Droite ou Mid/Side : la bande 1 agit des deux côtés, seulement à gauche (ou mid), ou seulement à droite (ou side).
9b0e5165|- **PENTE** : La raideur de la bande 1 en passe-haut ou passe-bas : 12, 24, 36 ou 48 dB par octave.
db0d9234|- **SOLO** : Écoutez une bande seule (sa zone en passe-bande, ou le filtre passe lui-même) pour trouver quoi couper. Traiter l'ignore.
e73de0f2|- **INCLINAISON** : Inclinaison : plus brillant ou plus sombre, en faisant pivoter tout le spectre autour de sa fréquence.
88310cc6|- **TYPE** : La forme de la bande 1 : cloche, plateau grave ou aigu, passe-haut ou passe-bas, passe-bande, coupe-bande ou inclinaison (fait pivoter tout le spectre autour de sa fréquence).
12d13631|## Wagner
7d7953cc|Réverbération : salles (pièce, hall, plaque, chambre, cathédrale, ambiance) ou convolution avec une réponse impulsionnelle en WAV.
cb711ddd|### ESPACE
f1048ced|Le mode, la salle, son déclin, sa taille, le pré-délai, la diffusion, la modulation, la largeur et le mix.
ff1a3101|### COULEUR
eb8d9db3|Réflexions précoces, déclin des graves et des aigus, amortissement, ducking, gel et inversion.
988f014b|### RI
96a7827a|Convolution : importez une réponse impulsionnelle en WAV, rognez-la, normalisez-la ou inversez-la.
d43aa4c2|- **AMORTISSEMENT** : Absorption des aigus, de 0 à 0,95 : plus haut = murs plus sombres et plus doux.
297cc61b|- **DIFFUSION** : Diffusion du son initial, de 0 à 1 : basse = échos distincts, haute = un voile lisse.
b98bba25|- **DUCKING** : Baisse la réverbération quand le son direct est fort et la laisse s'épanouir dans les silences : paroles et attaques plus nettes.
b374f9ff|- **RÉFL. PRÉCOCES** : Réflexions précoces par rapport à la réverbération tardive : 0 = seulement la queue, 1 = seulement les premières réflexions (proximité, les murs de la salle).
d71ea7fd|- **FIGER** : Maintient la réverbération telle quelle, sans fin ; ce qui arrive n'y entre plus. Une nappe à partir de n'importe quel instant.
28afa8a6|- **DÉCLIN AIGUS** : Durée de résonance des aigus par rapport au temps de déclin : sous ×1, la queue s'assombrit en s'éteignant (au-dessus de 3 kHz), comme dans les vraies salles.
a29d4aa0|- **IMPORTER** : Choisit un WAV comme réponse impulsionnelle (copié dans le projet) ; le mode passe en Convolution.
d8a1bc3c|- **DURÉE DE LA RI** : N'utilise que cette part de la réponse impulsionnelle (off = toute, jusqu'à 20 s) : une queue plus courte.
16321f9f|- **RI INVERSÉE** : Joue la réponse impulsionnelle à l'envers : l'espace enfle au lieu de s'éteindre.
ce385702|- **DÉBUT DE LA RI** : Saute le début de la réponse impulsionnelle (le silence qui précède, ou le son direct).
876cbbac|- **DÉCLIN GRAVES** : Durée de résonance des graves par rapport au temps de déclin : ×2 = deux fois plus long sous 200 Hz (chaleureux), ×0,5 = moitié (serré).
4477999c|- **MIX** : Équilibre entre son direct et traité, de 0 à 1.
d722ada8|- **MOD.** : Modulation lente des lignes de retard, de 0 à 1 : supprime la résonance métallique et ajoute un miroitement façon chorus.
bc8b994d|- **MODE** : Algorithmique (les salles) ou Convolution : le son d'un espace ou d'un appareil réel d'après une réponse impulsionnelle en WAV.
2a40904c|- **NORMALISER** : Ramène la réponse impulsionnelle à une énergie standard, pour que son volume ne dépende pas de sa façon d'être enregistrée.
bc43655e|- **PRÉ-DÉLAI** : Écart avant le début de la réverbération, de 0 à 250 ms (sépare le son direct de la salle).
d344e049|- **INVERSER** : Réverbération inversée (Traiter seulement) : la queue enfle jusqu'à chaque son au lieu de le suivre.
c06ba83c|- **PIÈCE** : La salle : ses retards et ses réflexions précoces. En choisir une règle aussi le déclin, la taille, le pré-délai et le reste qu'elle suggère.
b28737a7|- **RT60** : Temps de déclin : secondes pour que la réverbération baisse de 60 dB, de 0,1 à 30 s.
2ad85713|- **TAILLE** : Taille de la salle, de 0,3 à 3 : met à l'échelle la longueur des retards (plus grand = plus spacieux, densité d'échos plus lente).
a1f2aac5|- **QUEUE** : Temps ajouté après l'entrée pour laisser la réverbération s'éteindre, de 0 à 30 s.
2c530e2a|- **LARGEUR** : Largeur stéréo de la réverbération, de 0 (mono) à 1.
0e999bf6|## Heisenberg
c8b50b95|Délai et distorsion réunis : des échos filtrables et transposables à chaque répétition, plus saturation, repli d'onde et réduction de bits.
50995c7c|### DÉLAI
9fe26897|Les échos : temps (libre ou calé sur le tempo), réinjection par côté, mix, ping-pong, répétitions.
1af9ee07|### BOUCLE
bbe30979|Ce qui arrive à chaque répétition : filtres, hauteur, saturation, ondulation ; gel ; la queue.
3ada231e|### DIST.
c81e36fa|Distorsion : forme, saturation, mix, niveau, le bit crusher et le suréchantillonnage 2x/4x.
bd2639d6|- **BITS** : Résolution du bit crusher, de 1 à 16 bits (moins = plus rêche).
9af4f2f3|- **BPM** : Le tempo que suivent les délais synchronisés (celui de la session, fixé à l'exécution).
ef742271|- **SATURATION** : Avec quelle force le signal est poussé dans la courbe, de 0 à 1.
94d434b2|- **SATURATION FB** : Saturation dans la boucle : chaque répétition un peu plus sale et plus ronde.
ede45d0a|- **FB AIGUS** : Filtre passe-haut dans la boucle d'écho (20 Hz à 2 kHz, « off » à 20 Hz) : chaque répétition s'amincit.
ce26c5f2|- **FB GRAVES** : Filtre passe-bas dans la boucle d'écho (200 Hz à 20 kHz, « off » à 20 kHz) : chaque répétition s'assombrit.
90c60836|- **RÉINJECTION** : Part de chaque écho qui revient : 0 = un seul écho, 0,95 = des traînées très longues.
09fad644|- **RÉINJECTION D** : La réinjection du côté droit quand LIER est désactivé : des répétitions qui durent plus d'un côté.
a6b738fc|- **GROOVE** : Avec SYNC : normal, pointé (×1,5) ou triolet (×2/3).
16ef66a7|- **FIGER** : Maintient ce qui est dans le délai et le répète sans fin ; l'entrée n'y entre plus.
4f9110bc|- **NIVEAU** : Niveau de sortie après la distorsion, de -24 à +12 dB.
e22c0879|- **LIER** : Activé : les deux côtés répètent avec RÉINJECTION. Désactivé : le côté droit a sa propre valeur (RÉINJECTION D).
4d61c835|- **MIX** : Équilibre entre son direct et échos, de 0 à 1.
cfb0abd0|- **PROF. DE MOD.** : Fait onduler le temps de délai jusqu'à cette valeur : des répétitions façon chorus ou bande.
f71ba03c|- **VITESSE DE MOD.** : La vitesse à laquelle PROF. DE MOD. fait onduler le temps.
cbd78e06|- **ORDRE** : Si la distorsion vient avant (pré) ou après (post) le délai.
5574ee19|- **PING** : Ping-pong : les échos alternent entre gauche et droite.
91e583fd|- **QUALITÉ** : Fait tourner la distorsion à 2× ou 4× la fréquence : HARD et FOLD cessent de créer un repliement rêche. Un peu plus de CPU.
c5ee89b6|- **VITESSE** : Maintien d'échantillon du bit crusher, de 1 à 64 (plus haut = fréquence d'échantillonnage effective plus basse).
346c8aa1|- **FORME** : Courbe de distorsion : écrêtage doux, écrêtage dur, asymétrique, repli d'onde ou réduction de bits. Pas encore de suréchantillonnage : dur, repli et réduction créent du repliement.
2d4f039f|- **DÉCALER** : Transposition réappliquée à chaque répétition, de -12 à +12 demi-tons (spirales montantes ou descendantes).
b6a31242|- **SYNC** : Le délai en valeur de note au tempo de la session (1/4 = un temps). Libre : TEMPS en ms.
e2e63e62|- **QUEUE** : Temps ajouté après l'entrée pour laisser les échos s'éteindre, de 0 à 10 s.
36ccd732|- **RÉPÉTITIONS** : De 1 à 4 échos répartis également dans le temps, en alternant les côtés, les derniers plus forts : des motifs rythmiques.
d344d8cb|- **TEMPS** : Temps entre les échos, de 1 à 2000 ms.
ff74207b|## Guglielmo
acc79453|Générateur de bruit et de drones (n'a pas besoin d'audio) : une banque de filtres résonants, un mur de micro-oscillateurs, chaos et réinjection.
63c64c93|### BANQUE
1133c353|La banque résonante : le bruit résonne sur les partiels d'une note fondamentale.
a8531c1f|### MUR
b25014da|Un mur d'oscillateurs légèrement désaccordés autour des harmoniques.
224a6e30|### CHAOS (avancé)
40d5637c|Un mouvement chaotique des hauteurs (Lorenz, Rössler, Hénon, logistique), des marches aléatoires, une boucle de réinjection.
0825730f|### FRAPPE
007cc859|Cordes frappées, cloches ou barres de métal sur le drone : ce qui frappe, à quelle fréquence, combien de temps ça résonne.
145e870c|### SORTIE
384b4e44|Durée, largeur stéréo, niveau, fondus et graine du résultat.
e329438f|- **BRILLANT** : Plus brillant : les partiels aigus durent plus longtemps et sonnent plus fort.
16dfc229|- **CHAOS** : De combien l'attracteur de Lorenz courbe les hauteurs, de 0 à 1 (jusqu'à environ ±3 demi-tons).
273f7de3|- **COULEUR** : Couleur de ce bruit, de 0 = blanc (brillant) à 1 = brun (sombre).
e4950aa4|- **COULEUR** : La couleur du bruit : blanc (plat), rose (−3 dB/oct), brun (−6), bleu (+3), violet (+6) ; Mélange = le mélange de COULEUR comme avant.
ae795fb4|- **NOMBRE** : Nombre de micro-oscillateurs dans le mur, de 0 à 128.
1a1e99f4|- **EXCITATEUR** : Ce qui les frappe : un pincement (net), une bouffée de bruit (soufflée) ou une mailloche (douce).
fd798f77|- **FONDU** : Fondu d'entrée et de sortie, en secondes.
1cb5fbe4|- **RÉINJECTION** : Une boucle de réinjection croisée saturante, de 0 à 1 : ajoute hurlement et grain.
c4778422|- **FRAPPES** : Environ combien de frappes par seconde (espacées au hasard).
6fb09a89|- **DURÉE** : Durée du résultat en secondes.
3d8b4138|- **NIVEAU** : Niveau du mur de micro-oscillateurs, de 0 à 1.
98af5eb2|- **MODES** : Combien de partiels de la fondamentale résonnent, de 1 à 16.
b0afe9de|- **BRUIT** : Niveau du bruit qui excite la banque, de 0 à 1.
30c4eda2|- **Q** : Résonance de la banque, de 5 à 1000 : plus haut = sons plus purs, plus sifflants.
cf43b9fa|- **VITESSE** : Vitesse du mouvement chaotique, de 0,01 à 10 (1 = vitesse naturelle).
4fd8da1b|- **BRUIT BRUT** : Le bruit coloré directement en sortie (pas seulement à travers la banque résonante).
3ba53cab|- **TENUE** : Combien de temps chaque frappe résonne, en secondes (jusqu'à −60 dB).
6c764736|- **TONIQUE** : Fondamentale du drone, de 20 à 2000 Hz.
bbc4c41d|- **ÉTENDUE** : Désaccord des oscillateurs du mur, jusqu'à ce nombre de cents (battements, épaisseur).
61a0c4b5|- **ÉTIREMENT** : Inharmonicité, de 0 à 1 : 0 = harmoniques pures, plus haut = partiels étirés, comme une cloche.
e5f6edb1|- **FRAPPE** : Résonateurs frappés sur le drone : une corde pincée, une cloche ou une barre de métal, sur la TONIQUE et ses harmoniques.
a9464042|- **NIVEAU DE FRAPPE** : Le niveau des frappes.
6765b6fa|- **SYSTÈME** : Le système chaotique qui courbe la banque : Lorenz, Rössler (spirales lentes), Hénon ou la suite logistique (plus saccadée).
8a8fa2e8|- **MARCHE** : Chaque partiel dérive selon une marche aléatoire lente (brownienne), jusqu'à ±2 demi-tons : un drone vivant et instable.
837c4aa7|- **LARGEUR** : Largeur stéréo, de 0 à 1.
c825dbc0|## Velazquez
7b9b29e1|Transforme une image en son (n'a pas besoin d'audio). Quatre modes lisent la lumière, la couleur et le contraste comme hauteur, volume, rythme et espace.
273ed8b8|### IMAGE
5fec040f|Comment l'image est lue : le mode, la direction, la durée, la réponse à la luminosité et la graine.
3ae2c786|### CARTE (avancé)
05f777d3|Quelle caractéristique de l'image pilote le volume, le panoramique, les événements et le poids des couleurs ; avec quelle finesse elle est lue.
9925d516|### GRAIN
dac6fa5b|Mode GRAIN : le nuage de grains façonné par l'image.
f81f0dd5|### PAS
cbc9f841|Mode STEP : l'image comme séquenceur pas à pas.
0d5f8363|### HARMONIE
9d7fd12a|Mode HARMONY : les couleurs d'une fenêtre qui parcourt l'image, jouées en accord.
517f9dbc|### HAUTEUR (avancé)
10fe3723|L'axe des hauteurs : fréquence la plus grave et la plus aiguë, lignes, type d'axe, tonique et octaves.
85643135|### SON (avancé)
3b1c84f0|Largeur stéréo, harmoniques, niveau et fondus.
58ad589c|- **AXE** : LOG : pas musicaux égaux entre les lignes. LIN : pas égaux en Hz.
77536ced|- **BPM** : Tempo des pas.
1db4b36d|- **COULEUR SELON** : Ce qui fixe la durée du grain en GRAIN, celle de la note en STEP et le poids en HARMONY : la saturation, comme avant.
30cb2d6c|- **DENSITÉ** : Quantité de grains par seconde pour une colonne bien éclairée.
c9a388c2|- **DÉSACCORD** : Désaccord entre les deux oscillateurs de chaque note, en cents (un chorus).
f77690be|- **CONTOURS** : Combien le contraste local (contours, texture) ajoute de grains, de 0 à 4.
25c64807|- **ÉVÉNEMENTS SELON** : GRAIN : ce qui ajoute des grains en plus du niveau : les contours, comme avant, ou une autre caractéristique.
92244f64|- **GAMMA** : Réponse à la luminosité, de 0,25 à 4 : au-dessus de 1, seules les parties les plus claires sonnent ; en dessous, les demi-teintes ressortent.
ced0809a|- **GATE** : Luminosité dont une cellule a besoin pour jouer une note, de 0 à 1.
ac288222|- **GLIDE** : Douceur avec laquelle l'accord change, en secondes.
ebcc451c|- **GRAIN** : Durée de base du grain (ms) ; les couleurs vives donnent des grains plus courts, les gris des plus longs.
76351688|- **AIGUS** : Hauteur la plus aiguë (ligne du haut), en Hz.
50e8ba1f|- **HUMAIN** : Décalage temporel aléatoire de chaque note, jusqu'à 10 ms.
21a22ba8|- **INVERSER** : Le sombre devient fort et le clair devient silencieux.
c9a8204b|- **VARIATION** : Désaccord aléatoire de chaque grain, en cents.
c740048f|- **DURÉE** : Durée du résultat, de 1 à 300 s ; l'image est étirée dessus (STEP répète son motif).
82cb99da|- **NIVEAU** : Niveau de sortie en dB.
5ba71719|- **NIVEAU SELON** : Quelle caractéristique de l'image fait le volume (et les notes de STEP) : la luminosité, comme avant, ou la couleur, les contours…
ddb566b8|- **GRAVES** : Hauteur la plus grave (ligne du bas), en Hz.
e50d1635|- **MODE** : SPECTRAL : l'image comme spectrogramme. GRAIN : nuage de grains. STEP : séquenceur pas à pas. HARMONY : couleurs en accord.
11f7e904|- **OCTAVES** : Étendue de STEP et HARMONY en octaves, de 1 à 6.
5661605d|- **PAN SELON** : Ce qui place chaque son entre gauche et droite : le choix du mode (couleur ; STEP : hauteur), luminosité, chaleur (rouge−bleu)…
231245be|- **PAR TEMPS** : Pas par temps : 4 = doubles croches.
fae1557a|- **RÉSOLUTION** : Combien de colonnes de temps sont lues dans l'image : moins = plus doux et plus grossier ; auto = selon le mode.
8dfeb6d0|- **TONIQUE** : Note de base de STEP et HARMONY, en Hz.
34108387|- **LIGNES** : En combien de lignes de hauteur l'image est divisée, de 4 à 128.
ced7315e|- **GAMME** : Les notes associées aux lignes : chromatique, majeure, mineure, pentatonique ou par tons.
20cb490b|- **BALAYAGE** : Sens de lecture du temps : de gauche à droite, de droite à gauche, de haut en bas ou de bas en haut.
890476f9|- **PAS** : En combien de colonnes (pas) l'image est découpée, de 2 à 64.
b605578c|- **SWING** : Retarde un pas sur deux de cette fraction de pas.
fcef6e66|- **TIMBRE** : Ajoute les 2e et 3e harmoniques aux sinus purs, de 0 à 1.
a2553d94|- **VOIX** : Combien de notes de l'accord sonnent à la fois, de 1 à 12.
bfc3ecfe|- **LARGEUR** : À quel point les couleurs écartent le son en stéréo, de 0 (mono) à 1.
2110a1d9|- **FENÊTRE** : Largeur de la fenêtre qui parcourt l'image, en fraction de sa largeur.
b73401aa|## Field
f97e7480|Le champ mathématique d'une graine, entendu et vu (n'a pas besoin d'audio) : libre et glissant, ou au tempo, sur la grille.
b9f699bf|### FIELD
2d48039d|La graine, le type de champ, la voix qui le lit et le niveau.
d4326bac|### TEMPS
e8e12993|Libre (une durée en secondes) ou au tempo : mesures, pas, tempo et métrique.
0c6cb846|- **MESURES** : Au tempo : combien de mesures il dure, de 1 à 256.
13efc23f|- **TEMPS** : Au tempo : temps par mesure, de 1 à 32 ; 0 = la métrique du projet.
0f0185ba|- **BPM** : Au tempo : battements par minute, de 20 à 400 ; projet = le tempo du projet.
6706bb02|- **FAMILLE** : Le type de champ : celui de la graine, ou fractal, spirale, grille, interférence, chaotique, hybride.
ee3c57d4|- **DURÉE** : Libre : sa durée, de 1 à 600 s ; celle de la graine = la durée propre à la graine (30 à 180 s).
d32dcd46|- **NIVEAU** : Niveau de sortie du résultat, en dB.
c8439ccd|- **PAS** : Au tempo : continu, ou lu et frappé à chaque noire, croche, triolet de croches ou double croche.
62460b60|- **TEMPS** : Libre : il dure la DURÉE et glisse. Tempo : il dure les MESURES au tempo et tombe sur la grille.
785e948d|- **VOIX** : Harmonique : une voix et ses harmoniques. Ensemble : fondamentale, partiels, sub et bruit granuleux. Ou celle de la graine.
d3f92695|## Biology
452f97eb|Fait pousser un organisme sonore sur la piste sélectionnée : grains, créatures résonantes et un nuage d'échos qui l'écoutent.
1802b539|### CROISSANCE
f2c53956|Quelle part d'organisme, quelle part de l'original dessous, et la graine.
137c3b76|### PARCOURS
abe9d7ee|Son intensité au début et à la fin de l'audio, et la courbe entre les deux.
ce7e9b78|- **À LA FIN** : Son intensité à la fin de l'audio, de 0 à 1.
37284a0c|- **AU DÉBUT** : L'intensité de l'organisme au début de l'audio, de 0 à 1.
fda72352|- **COURBE** : Comment il passe d'une intensité à l'autre : en dessous de 1, tôt ; au-dessus de 1, tard.
07e576ee|- **DENSITÉ** : Quelle part de l'organisme pousse : grains, créatures et échos, de 0 à 1.
8af6f116|- **ORIGINAL** : Quelle part de l'audio original reste sous l'organisme, de 0 à 1.
99d754f6|## Slicer
012c1571|Découpe la piste sélectionnée en tranches (égales, aux attaques, aux silences, sur la grille du tempo ou à la main), les modifie et les réarrange. La piste n'est pas modifiée.
1d447e68|### COUPER
fb60add2|Où tombent les coupes, les divisions, et comment les tranches sont réordonnées et inversées.
dfada442|### TRANCHE
0be41e4c|Une tranche à la fois (appuyez dessus sur l'onde) : niveau, muet, inverser, supprimer, répéter ; exporter toutes les tranches en fichiers.
e1923543|### JONCTIONS
5b68f7a0|Comment les tranches sont jointes : fondu enchaîné et sa courbe, micro-fondus, écart, et si les tranches silencieuses sont gardées.
3619f281|### ESPACE (avancé)
331ef3a3|Des silences aléatoires entre les tranches, et des tranches qui chevauchent la suivante et sonnent ensemble.
b1dcea1d|### VARIER (avancé)
75a64999|Hauteur aléatoire (en demi-tons, durée conservée) et vitesse aléatoire (hauteur conservée) pour certaines tranches.
cfda0965|- **EFFACER** : Retire toutes les modifications par tranche (niveau, muet, inversion, suppression, répétition).
b8145ccc|- **EFFACER LES COUPES** : Retire toutes les coupes faites à la main (MANUAL joue alors la piste comme une seule tranche).
a3d44b61|- **SUPPRIMER** : Cette tranche est exclue du résultat et de l'export.
dd12c599|- **DIVISER** : Chaque tranche est redécoupée en ce nombre de parts égales (1 = telle quelle) : roulements et bégaiements à partir des frappes.
56afec1e|- **EXPORTER** : Enregistre chaque tranche dans son propre WAV, dans un dossier que vous choisissez, dans l'ordre, avec son niveau et son inversion ; les tranches non touchées restent exactes.
338ee30c|- **INVERSER** : Cette tranche joue toujours à l'envers (quel que soit le tirage d'INVERSER).
942679ca|- **ÉCART** : Silence inséré entre les tranches, de 0 à 2000 ms (avec un écart, le fondu enchaîné devient un fondu d'entrée/sortie).
2aee53ed|- **GRILLE** : GRID : une tranche par pas au tempo de la session, depuis le début de l'audio (mesures ou fractions de temps).
c59e93fc|- **NIVEAU** : Le niveau de cette tranche, de −48 à +12 dB.
bc5de88a|- **MICROFONDU** : Un court fondu à chaque bord de tranche, aussi sur les tranches exportées : pas de clic aux coupes franches (0 = les échantillons exacts).
948ed872|- **SILENCE MIN.** : SILENCE : le plus court passage calme qui sépare deux sons ; les pauses plus courtes restent dans une tranche.
e44e62de|- **MODE** : Où tombent les coupes : tranches égales, aux attaques, autour des silences, sur la grille du tempo, ou à la main (appui long sur l'onde).
bf1ed057|- **MUET** : Cette tranche garde sa place mais reste silencieuse.
48f4a0f8|- **ORDRE** : ORIG garde l'ordre, SHUFFLE le mélange (avec graine), BACKWARD joue les tranches de la dernière à la première.
345cbeef|- **CHEVAUCHEMENT** : Probabilité qu'une tranche chevauche la suivante : celle-ci commence avant la fin de la précédente et les deux sonnent ensemble.
c6297f46|- **DURÉE CHEVAUCH.** : Combien de temps les deux tranches sonnent ensemble, de 1 à 4000 ms.
2ce30cf1|- **LIMITE CHEVAUCH.** : La part maximale de la tranche la plus courte qu'un chevauchement peut couvrir, de 5 % à 100 %, pour que les tranches courtes ne soient pas englouties.
7d66492c|- **HAUTEUR** : Probabilité qu'une tranche soit transposée (sa durée est conservée).
3fdfa7be|- **HAUTEUR HAUTE** : Transposition maximale, en demi-tons (-24 à +24). Chaque tranche choisie reçoit un nombre entier de demi-tons entre le minimum et le maximum.
1c6a124c|- **HAUTEUR BASSE** : Transposition minimale, en demi-tons (-24 à +24).
f271adf9|- **RÉPÉTER** : Cette tranche joue ce nombre de fois en plus, l'une après l'autre (avant tout réordonnancement).
ab4f60c7|- **INVERSER** : Probabilité que chaque tranche joue à l'envers.
ea02fffc|- **SENS.** : ONSETS : à quel point une attaque peut être faible et encore couper. Bas = seulement les frappes fortes, haut = le moindre changement.
7f24648d|- **FORME** : La courbe du fondu enchaîné : puissance égale (par défaut), linéaire ou en S (les deux gardent le niveau du matériau qui continue).
61bdcf53|- **DURÉE SILENCE** : Durée de ces silences, de 1 à 4000 ms.
292c0c1a|- **VAR. SILENCE** : De combien chaque silence est raccourci au hasard : 0 % = toujours DURÉE SILENCE, 100 % = n'importe où entre 0 et elle.
0729dd2b|- **SILENCE** : Probabilité d'un silence après chaque tranche (en plus de l'ÉCART).
3a3a8396|- **MUET** : KEEP garde toutes les tranches ; DROP retire celles plus faibles que le SEUIL.
da251869|- **VAR. TAILLE** : À quel point les durées des tranches diffèrent : 0 % = égales, 100 % = jusqu'à ±90 %.
40506122|- **TRANCHE** : La tranche en cours de modification, par son numéro dans la découpe (ou appuyez dessus sur l'onde).
346c0243|- **TRANCHES** : En combien de tranches la piste est découpée, de 2 à 512.
c46dfd58|- **VITESSE** : Probabilité qu'une tranche joue plus vite ou plus lentement (sa hauteur est conservée).
d98957f3|- **QTÉ VITESSE** : Jusqu'où la vitesse peut aller : 50 % = de 0,5x à 2x, 100 % = de 0,25x à 4x.
a35dff0f|- **TEMPO** : Le tempo et la métrique de la session que suit la GRILLE (à changer dans les réglages du projet).
990271e7|- **SEUIL** : Niveau sous lequel une tranche compte comme silencieuse, en dB RMS.
8065aec6|- **FONDU ENCHAÎNÉ** : Fondu enchaîné à puissance égale à chaque jonction, de 0 à 200 ms (0 = coupes franches).
07a8d3ab|## Merge
8014c9b7|Fusionne jusqu'à sept pistes tranche par tranche en un nouveau son : A est la piste sélectionnée, B à G se choisissent ici. Une suite de coupes, jamais une somme.
e2ed784f|### SOURCES
09be1dec|A et B, la part de B, en combien de tranches chacune est découpée, combien de morceaux ; AJOUTER apporte d'autres pistes.
f81b4214|### MIX
c617530f|Une source à la fois (SRC) : son niveau, sa place et sa probabilité de sonner ; pour C à G aussi la piste, le poids et les tranches.
172a4f7f|### ORDRE
cfdc2070|Comment les sources alternent, se mélangent et s'inversent.
9f28b782|### TRANSITIONS
0a415931|Fondu enchaîné et sa courbe, écart, l'enveloppe de chaque morceau et la durée du résultat.
f48940b1|- **A** : Source A : la piste sélectionnée (sélectionnez une autre piste pour la changer).
86cded13|- **AJOUTER** : Ajoute une autre piste avec de l'audio comme source (C, D… jusqu'à sept en tout) et l'affiche dans MIX.
5d01f746|- **B** : Source B : appuyez pour passer d'une piste avec audio à l'autre.
c137a9ca|- **PART DE B** : Part des morceaux pris dans B : 0 % = seulement A, 100 % = seulement B.
395466f5|- **PROBABILITÉ** : La probabilité que chaque morceau de cette source sonne ; les autres gardent leur place en silence.
58107a2e|- **PROBABILITÉ A** : La probabilité que chaque morceau de A sonne ; les autres gardent leur place en silence (avec graine) : motifs brisés et clairsemés.
4007c862|- **PROBABILITÉ B** : La probabilité que chaque morceau de B sonne ; les autres gardent leur place en silence (avec graine).
376138bd|- **PROF. D'ENV.** : De combien l'ENVELOPPE plonge : 100 % depuis le silence, 50 % seulement jusqu'à la moitié.
93d5a5f8|- **ENVELOPPE** : Le niveau de chaque morceau sur sa durée : plat, montant, descendant ou en arche. Façonne chaque transition.
a9a3d8d1|- **ÉCART** : Silence entre les morceaux, de 0 à 2000 ms.
1a30f469|- **NIVEAU** : Le niveau de cette source dans le résultat.
9b1e7eb2|- **NIVEAU A** : Le niveau de A dans le résultat (sur ses morceaux seulement).
18aee86e|- **NIVEAU B** : Le niveau de B dans le résultat (sur ses morceaux seulement).
fca61a14|- **PAN** : Où se placent les morceaux de cette source entre gauche et droite (un résultat stéréo).
f58f2f06|- **PAN A** : Où se placent les morceaux de A entre gauche et droite (un résultat stéréo).
5c2af51f|- **PAN B** : Où se placent les morceaux de B entre gauche et droite (un résultat stéréo).
c734c87c|- **MOTIF** : ALT alterne A et B régulièrement, RANDOM choisit au hasard, A>B met A d'abord, B>A met B d'abord.
9505ce63|- **MORCEAUX** : Combien de tranches compte le résultat, de 2 à 1024 (les sources se répètent si besoin).
df5e9029|- **RETIRER** : Retire cette source de la fusion (la piste n'est pas touchée).
cc227749|- **INVERSER** : Probabilité que chaque morceau joue à l'envers.
0bac5bc9|- **FORME** : La courbe du fondu enchaîné entre les morceaux : puissance égale (par défaut), linéaire ou en S.
b439c87b|- **MÉLANGER** : NONE garde l'ordre de chaque source, EACH mélange chaque source séparément, ALL mélange tous les morceaux ensemble.
aef422da|- **VAR. TAILLE** : À quel point les durées des tranches diffèrent au sein de chaque source.
a9ec92d7|- **TRANCHES** : En combien de tranches cette source est découpée.
5161ebeb|- **TRANCHES A** : En combien de tranches A est découpée, de 2 à 256.
36b43c56|- **TRANCHES B** : En combien de tranches B est découpée, de 2 à 256.
b3bb8332|- **SOURCE** : Quelle source MIX affiche : appuyez pour passer par A, B, C…
36523a24|- **SYNC** : FREE : MORCEAUX morceaux. A, LONGEST, SHORTEST : aussi long que cette source ; des morceaux sont ajoutés jusqu'à l'atteindre.
f1e38932|- **PISTE** : La piste que lit cette source : appuyez pour la prochaine piste libre avec de l'audio.
088f559b|- **POIDS** : À quelle fréquence cette source est utilisée, à l'échelle de A (1 − PART DE B) et B (PART DE B).
fb1ad0dd|- **FONDU ENCHAÎNÉ** : Fondu enchaîné à puissance égale à chaque jonction, de 0 à 200 ms.
280284ab|## Twilight
81976f84|Édition précise et restauration de la piste sélectionnée. Sélectionnez sur la timeline (appui long puis glisser) ; Traiter applique l'opération choisie.
3a932df3|### MODIFIER
1e5d292a|Sélection, presse-papiers, arrangement et collage, le tout sur des régions : exact à l'échantillon près, annulable aussitôt.
78e910f4|### NIVEAU
f64eaf25|Gain, normalisation, fondu d'entrée et de sortie avec leurs durées et courbes, enveloppes, DC, écrêtage doux, mesure.
59c74c70|### DYNAMIQUE
c185f361|Gate, expandeur, compresseur et limiteur true peak sur la sélection.
766351cd|Tempo à hauteur constante, hauteur à durée constante, vitesse de bande, ajuster à une durée, d'un BPM à un autre.
b7673242|### RESTAURER
051f73e4|Réduction de bruit, suppression de ronflement, de clics, de pops et d'écrêtage, grondement, nettoyage de voix et silences.
8ebd98d4|### ANALYSE
c4542c26|Comment la timeline affiche la piste (onde, spectrogramme, spectre), la mesure et la carte avant/après.
d3a2f91f|### CANAUX (avancé)
08260f36|Inverser, mono, un seul côté, polarité, balance, séparer en pistes, fichiers mono et stéréo.
aed0fcd5|### MARQUES (avancé)
186fdd67|Marqueurs : ajouter, naviguer, retirer ; attaques et temps détectés dans l'audio.
46a941d1|### HISTORIQUE (avancé)
324c99dd|Chaque étape annulable, de la plus récente à la plus ancienne : revenez à n'importe laquelle.
9ef08406|- **+ MARQUEUR** : Un marqueur à la tête de lecture.
cb2489db|- **TOUT** : Sélectionne toute la piste.
47192ed9|- **ANALYSER** : Spectre moyen de la sélection et sa fréquence la plus forte (affiché dans la vue Spectre).
0b76c88d|- **ATTAQUES** : Un marqueur à chaque attaque détectée dans la sélection (ou la piste).
76e7057a|- **CARTE B/A** : Affiche ou masque la petite carte avant/après dans le coin inférieur droit de la timeline.
c7e0871d|- **RETOUR** : Revient avant cette étape (elle et tout ce qui suit sont annulés).
2a8cf5ab|- **TEMPS** : Mesure le tempo de l'audio, marque les temps et place le tempo dans FROM de BPM → BPM.
9c6f705d|- **CANAUX** : Canaux sur lesquels agissent les opérations de rendu et la polarité : les deux, gauche seul ou droite seul.
1957a6c0|- **EFFACER** : Retire la sélection.
be000995|- **EFFACER L'ENV.** : Retire les enveloppes de volume des régions touchées par la sélection.
af93c694|- **EFFACER LES MARQUES** : Retire tous les marqueurs.
de1666da|- **COPIER** : Garde la sélection dans le presse-papiers (aucun audio n'est copié : les régions pointent vers les mêmes fichiers).
1983cd56|- **RECADRER** : Ne garde que la sélection de toute la piste.
922b0430|- **COUPER** : Retire la sélection et la garde dans le presse-papiers.
9acd70b5|- **SUPPR. MARQUE** : Retire le marqueur le plus proche de la tête de lecture.
08f78cfe|- **SUPPRIMER** : Retire la sélection ; avec le décalage auto, ce qui suit referme le trou.
64ec1be3|- **DUPL.** : Place une copie de la sélection juste après elle.
a77fa3dc|- **BORD ENTRÉE** : Amène le début de la région la plus proche de la tête de lecture à la tête de lecture.
b87265d6|- **BORD SORTIE** : Amène la fin de la région la plus proche de la tête de lecture à la tête de lecture.
4b21179f|- **FIN** : Fin de la sélection en secondes : saisissez-la ou décalez-la par pas de 10 ms.
b1817674|- **OUBLIER** : Oublie le profil ; la réduction de bruit l'estime alors d'après les passages les plus calmes.
58d190ed|- **INSÉRER** : Insère au début de la sélection un silence aussi long qu'elle.
68a72baa|- **JOINDRE** : Joint les régions qui se suivent ; les autres sont rendues en un seul fichier.
78f63a8d|- **G SEUL** : Le côté gauche sur les deux.
d1e29a94|- **APPRENDRE** : Apprend le profil de bruit à partir de la sélection : sélectionnez une pause qui ne contient que le bruit.
f9762bf0|- **DURÉE** : Durée de la sélection en secondes (le début reste).
f7318fd0|- **BOUCLE** : Place les marqueurs de boucle sur la sélection et active la boucle.
13f6051f|- **MARQUER** : Un marqueur à chaque silence trouvé avec les réglages de SILENCES.
0148eb7b|- **MARQUER ▶** : Amène la tête de lecture au marqueur suivant.
7de776f9|- **ÉGALISER** : A/B joue l'original au volume du résultat (comparaison équitable), ou tel quel.
802ce5bb|- **MESURER** : Crête, true peak, RMS, DC, loudness (LUFS) et échantillons écrêtés de la sélection.
15c7e801|- **MONO** : Gauche et droite moyennés, des deux côtés.
95147768|- **DÉPLACER** : Déplace la sélection à la tête de lecture.
bc4090b1|- **NORMAL** : Canaux tels qu'enregistrés.
bca076d5|- **COLLER** : Colle au début de la sélection ou à la tête de lecture ; le mode est fixé par l'opération COLLER (insérer, écraser, mixer).
7e5d1c72|- **POLARITÉ** : Inverse la polarité de la sélection, sur les canaux choisis dans CANAUX.
62160bb5|- **D SEUL** : Le côté droit sur les deux.
3f436a45|- **RÉTABLIR** : Rétablit l'étape qui vient d'être annulée.
8c39b94b|- **RÉGION** : Sélectionne la région sous la tête de lecture.
4f87c8c0|- **RETIRER** : Retire les silences (ce qui suit remonte).
f4823e01|- **INVERSER** : Joue la sélection à l'envers, exactement.
903fa46b|- **DÉCALAGE AUTO** : Activé : supprimer ou insérer déplace ce qui suit. Désactivé : le reste ne bouge pas.
a3679c5a|- **RACCOURCIR** : Raccourcit chaque silence à la durée à garder.
5daf9a3c|- **SILENCE** : Rend la sélection silencieuse ; rien ne bouge.
b0b5ea91|- **SCINDER** : Coupe les régions à la tête de lecture.
ba6e2f67|- **SÉPARER LE CANAL** : Place gauche et droite sur deux nouvelles pistes.
4959ba09|- **DÉBUT** : Début de la sélection en secondes : saisissez-le ou décalez-le par pas de 10 ms.
e24d10db|- **ÉCHANGER** : Échange gauche et droite dans la sélection.
f6b7dc8a|- **S–E** : Sélectionne entre les marqueurs de début et de fin du transport.
15dc9404|- **ROGNER** : Rogne à la sélection les régions qu'elle touche.
7474c77c|- **ANNULER** : Annule la dernière étape.
b4300238|- **VUE** : Comment la timeline affiche la piste sélectionnée : forme d'onde, spectrogramme ou spectre de la sélection.
4bfd20d6|- **◀ MARQUER** : Amène la tête de lecture au marqueur précédent.
cfbf9dd0|## Sapphire
9da32d11|Composez sur cette piste Sapphire : un instrument modulaire ou des SoundFonts, joués au clavier, en MIDI, par séquenceurs ou dans le tracker ; Traiter en fait le rendu.
884b1d48|### MORCEAU
e3b71941|Le morceau du tracker : ses instruments (patchs modulaires ou presets SoundFont), canaux, lignes par temps, vitesse.
930ce133|### MOTIF
859dca45|Le motif affiché dans le tracker, sa durée, motifs nouveaux ou clonés, et l'ordre dans lequel ils jouent.
86716541|### RACK
91179cd2|Les modules du patch. Connectez en deux appuis : une sortie, puis une entrée allumée. Appuyez sur le nom d'un module pour ses commandes.
27be08ed|### CÂBLES (avancé)
83ca60a7|Chaque connexion, de la sortie à l'entrée ; ✕ en retire une. Les câbles « late » ferment une boucle un sous-bloc plus tard.
05f884dc|### VOIX
5a682abd|Comment les notes deviennent des voix : mono, legato ou poly, unisson, désaccord, écartement stéréo, portamento.
0f28b705|### CLAVIER
d0d57c70|Jouez à plusieurs doigts ; ENREG. garde les notes jouées pendant que le transport tourne.
00284ad1|### PATCH
c550416c|Un nouvel instrument, les quatre exemples et les presets gardés dans la session.
ba44861c|- **ARP** : L'arpégiateur du canal : désactivé, montant, descendant, montant-descendant, ordre (tel que joué), aléatoire, accord. Les notes tenues deviennent un motif sur la grille de VITESSE DE L'ARP.
c2b912fe|- **GATE DE L'ARP** : Durée de chaque note arpégée, en part de son pas.
0306e3ef|- **VERROU DE L'ARP** : Activé : le dernier accord continue après qu'on a lâché les touches, jusqu'à un nouvel accord.
648dab0c|- **OCTAVES DE L'ARP** : Combien d'octaves l'arpège monte (1 à 4).
0ef03fe0|- **VITESSE DE L'ARP** : Durée de chaque pas de l'arpégiateur : 1/4, 1/8, 1/16, 1/32 ou triolets.
9d73f9fa|- **SWING DE L'ARP** : Retarde un pas sur deux, jusqu'à un demi-pas.
"""

    private const val MANUAL_FR_3 = """
366d499a|- **ATTAQUE** : Le temps que met une note à atteindre son niveau maximal.
43aa86a7|- **BASSE** : Exemple : basse mono, dent de scie et sub à travers un ladder avec son enveloppe, glide legato.
bd3fdac7|- **TEMPS** : Durée du motif en cours de modification, en temps.
97dbb69c|- **CANAL** : Le canal que règle la page CANAL (celui du curseur du tracker).
ddff89ed|- **CANAUX** : Canaux du tracker (7 à 16) ; chacun joue une note à la fois avec l'instrument que ses notes indiquent.
ef23c5b6|- **ACCORD** : Activé : le curseur reste en place après une note, donc les notes suivantes forment un accord.
0e2e1e07|- **CLONER** : Ajoute au morceau une copie du motif affiché (et à la fin de l'ordre).
6d21c644|- **COUPURE** : Où le filtre commence à agir.
abb961be|- **DÉCLIN** : Le temps qu'il faut ensuite pour descendre jusqu'au MAINTIEN.
164a7048|- **DÉLAI** : Décale la note plus tard dans sa ligne.
e59e5ed2|- **DÉSACCORD** : De combien les voix à l'unisson sont désaccordées, en cents (voix extérieures).
932fcb78|- **DRONE** : Exemple : dent de scie grave, quinte et bruit rose à travers un ladder résonant qui bouge lentement ; tenez une touche.
67c73b4c|- **RETIRER** : Retire le motif en cours de modification (et ses clips dans l'arrangement).
0f3b2df9|- **QUANTITÉ D'ENV.** : De combien d'octaves l'enveloppe du filtre ouvre (ou ferme) la coupure.
45570afe|- **ENVELOPPE** : L'enveloppe d'un module SoundFont : celle du fichier, ou personnalisée (ATTAQUE, DÉCLIN, MAINTIEN, RELÂCHEMENT pour toutes les notes, à partir de celle du preset).
61e03f17|- **FONDU D'ENTRÉE** : Un fondu au début du passage gardé, pour éviter un clic.
ba288975|- **FONDU DE SORTIE** : Un fondu à la fin du passage gardé.
cb6f7547|- **FILTRE** : Le filtre d'un module SoundFont : désactivé, passe-bas, passe-haut, passe-bande ou coupe-bande, façonné par COUPURE et RÉSONANCE.
8e764f2f|- **FIN** : Accord fin en cents : des notes sélectionnées, ou du son entier sur une couche ou un module SoundFont.
c0c24c1a|- **FX 1** : Le premier effet du canal (EQ Charon, Heisenberg, Wagner, compresseur, gate, limiteur) avec ses réglages par défaut ; appuyez pour le changer.
d12007e9|- **FX 1 MIX** : Du canal sec (0 %) à l'effet seul (100 %).
6c09df61|- **FX 2** : Le second effet du canal, après le premier.
20f5b88d|- **FX 2 MIX** : Du canal sec (0 %) à l'effet seul (100 %).
9e60daed|- **MODIFIER FX** : Lequel des deux effets du canal les curseurs ci-dessous modifient.
3a179e08|- **MIX FX** : Du canal sec (0 %) à l'effet seul (100 %).
30a642c8|- **GAIN** : Le gain propre du sample, en dB (Normaliser le règle pour que le passage gardé atteigne 0 dB en crête).
fd914c5f|- **GATE** : Quelle part de sa durée la note sonne (le reste est silence jusqu'à la suivante).
c6077d26|- **GLIDE** : Portamento : temps que met la hauteur pour rejoindre une nouvelle note.
7118b304|- **INSTRUMENT** : L'instrument que jouent les notes sélectionnées.
e476dae5|- **SUIVI DU CLAVIER** : À quel point la coupure suit la touche jouée.
f91e4373|- **GLIDE LEGATO** : Activé : glisse seulement d'une note tenue à la suivante. Désactivé : chaque note glisse.
1c8c05c2|- **DURÉE** : Durée des notes sélectionnées, en lignes.
caadb1b2|- **NIVEAU** : Le niveau d'une couche ou d'un module SoundFont, en dB.
57d8e17d|- **FONDU DE BOUCLE** : Un fondu enchaîné de la fin de la boucle vers son début, pour que la boucle ne claque pas.
9e258c13|- **MIDI** : Appareils MIDI connectés (USB ou Bluetooth) : leurs notes jouent la piste d'instrument sélectionnée.
80e77958|- **MODE** : mono : une note, chacune redéclenche ; legato : une note, les notes tenues glissent sans redéclencher ; poly : une voix par note.
75db9429|- **NOUVEAU** : PATCH : transforme la piste vide en instrument, ou recharge la voix de base. MOTIF : ajoute un motif vide au morceau.
160477b4|- **NOUVELLE DURÉE** : Durée d'une note saisie, en lignes.
c3271ab3|- **NOTES** : Les notes enregistrées sur la piste : elles jouent avec le transport et entrent dans Traiter et les exports ; appuyez pour les effacer.
f0cc32d7|- **OCTAVE** : Le do le plus grave du clavier.
74a31536|- **PAD** : Exemple : nappe poly, deux dents de scie par voix, unisson 2, LFO de filtre lent, longue enveloppe.
d936304f|- **PAN** : Gauche ou droite (sur un module SoundFont, ajouté à la place propre de chaque sample).
734f5aa5|- **PANIQUE** : Coupe tous les instruments (une note bloquée).
ac882857|- **MOTIF** : Le motif affiché et modifié dans le tracker.
5e0ecc73|- **PÉDALE** : La pédale de sustain du canal au curseur : enfoncée, relevée, aucune. Tant qu'elle est enfoncée, les fins de notes l'attendent.
75a7a64f|- **HAUTEUR** : Suit les touches (ROOT le joue tel quel), ou garde sa propre hauteur sur toutes les touches. Les tranches gardent toujours leur hauteur.
41c0a167|- **LECTURE** : Un sample joué tant que la touche est tenue (avec son relâchement), ou une fois jusqu'au bout quoi que fasse la touche (batterie, impacts).
a271f1f7|- **ÉCRIRE L'ARP EN NOTES** : Écrit en notes dans le motif ce que joue l'arpégiateur du canal, puis le désactive.
24c1335b|- **PROBABILITÉ** : La probabilité que la note joue à chaque fois (décidée par la graine du morceau : un rendu sonne comme entendu).
6ebe624c|- **QUANTIFIER** : Ramène les notes sélectionnées sur les lignes.
8eb6c393|- **ENREG.** : Activé : les notes jouées pendant que le transport tourne restent sur la piste (Arrêt les garde ; Annuler les retire).
709c1141|- **RELÂCHEMENT** : Le temps que met la note à s'éteindre une fois la touche lâchée.
b0b2c636|- **RETIRER** : Remet la piste à l'état de piste vide (annuler ramène l'instrument).
2ac494c0|- **RENDRE LE CANAL** : Rend seulement ce canal du morceau (avec son arpégiateur et ses effets) dans une nouvelle piste audio pour Kadavra.
4cbe40db|- **RÉSONANCE** : À quel point le filtre résonne à sa fréquence de coupure.
bb290659|- **TONIQUE** : La touche où le sample joue à sa propre hauteur (ou la première note de la gamme dans MORCEAU).
04fc54c3|- **LIGNES** : Durée du motif affiché, en lignes (1 à 256).
16cd81d5|- **LIGNES/TEMPS** : Lignes par temps du tempo de la session : 4 fait de chaque ligne une double croche en 4/4.
3cae10d6|- **ENREGISTRER LE PRÉRÉGLAGE** : Garde ce patch dans la session sous son nom, à charger sur n'importe quelle piste d'instrument.
ff9e8536|- **GAMME** : La gamme du morceau (14 intégrées). Avec VERROU DE GAMME activé, les notes saisies s'y placent.
ba68328d|- **VERROU DE GAMME** : Activé : une note saisie hors gamme est écrite sur la note la plus proche de la gamme (en cas d'égalité, vers le bas).
924320a6|- **SÉQUENCE** : Exemple : une mélodie de 8 pas et un charley euclidien qui jouent avec le transport (appuyez sur Lecture).
090b07f9|- **MORCEAU** : Crée un morceau de notes pour cette piste (tracker, piano roll, courbes, arrangement).
e5faf274|- **VITESSE** : Ticks par ligne : la finesse avec laquelle glissés, vibrato, délais et redéclenchements bougent (Axx la change dans le morceau).
12ff7ec0|- **ÉTENDUE** : À quel point les voix à l'unisson s'écartent à gauche et à droite.
3d833932|- **DÉBUT** : Où commencent les notes dans le sample.
fa4ade62|- **PAS** : De combien de lignes le curseur avance après une note saisie.
2d8bd2b7|- **MAINTIEN** : Le niveau tenu tant que la touche est enfoncée.
553ed9e7|- **TRACKER** : Activé : l'instrument devient un morceau de tracker (son patch est l'instrument 01). Désactivé : retour au patch unique (Annuler restaure le morceau).
2794c945|- **TRANSPOSER** : Décale les notes sélectionnées en demi-tons ; sur un module SoundFont, tout le preset (±24).
9e73d9d6|- **UNISSON** : Oscillateurs par voix, désaccordés (DÉSACCORD) et répartis dans le champ stéréo.
9fbb84dd|- **VÉLOCITÉ** : La force avec laquelle jouent les touches à l'écran. Sur une couche ou un module SoundFont : de combien la vélocité change le niveau (0 % : toujours au maximum).
c4f8e026|- **VUE** : Ce que la zone de vue affiche dans Sapphire : la timeline ou le tracker.
e4bac32e|- **VOIX** : Notes simultanées en mode poly (avec unisson, notes × unisson vaut au plus 16). Sur un module SoundFont : 1 à 32 (un sample stéréo en utilise deux).
5861bcbb|- **VOLUME** : Niveau de l'instrument avant le fader de la piste.
b96c2cee|- **ONDE** : La forme de l'oscillateur : dent de scie, carré (avec LARGEUR D'IMPULSION), triangle, sinus, bruit.
64c25603|- **Onze langues** (1.5.4) : ⚙ → Langue — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو. Tout l'écran et ce manuel changent avec elle. Dans les mélangeurs, les canaux s'estompent en douceur sous la rangée du dessus.
"""

    private const val AR_1 = """
1|المشاريع
2|جديد
3|المهام
4|استيراد
5|إخراج
6|إزالة
7|تصدير
8|تصدير الكل
9|تصدير الآن
10|خيارات التصدير
11|فحص التصدير
12|تصدير كل الأغاني
13|تصدير إلى Kadavra
14|إلغاء التصدير
15|عام
16|الدليل
17|ماذا أفعل
18|فتح
19|إغلاق
20|تم
21|إلغاء
22|حفظ
23|حفظ باسم
24|حفظ هنا
25|حفظ كقالب
26|تحميل
27|حذف
28|نسخ
29|تم النسخ
30|لصق
31|لصق هنا
32|لصق بعده
33|لصق عند المؤشر
34|لصق عند رأس التشغيل
35|قص
36|تكرار
37|استنساخ
38|إعادة تسمية
39|إعادة ضبط
40|مسح
41|تراجع
42|إعادة
43|المزيد
44|أقل
45|عرض المزيد
46|عرض أقل
47|إبقاء
48|إبقاؤه
49|تجاهل
50|إخفاء
51|تغيير
52|تحرير
53|نقل
54|نقل لأعلى
55|نقل لأسفل
56|نقل إلى
57|دمج
58|تقسيم
59|تحديد
60|لا تحديد
61|إنهاء التحديد
62|إنشاء
63|إضافة
64|إضافة:
65|لا شيء
66|الكل
67|كلاهما
68|كل شيء
69|نعم
70|لا
71|ملاءمة
72|التقاط
73|بحث
74|العنوان
75|النوع
76|ملف
77|مجلد
78|مجلد جديد
79|فتح المجلد
80|إنشاء المجلد هنا
81|التاريخ
82|صورة
83|اختيار صورة
84|الشاشة
85|الأدوات
86|أفقي
87|جزر
88|شريط الحالة
89|تأثيرات خفيفة
90|صوت البدء
91|خرج ثابت
92|التشخيص
93|تشخيص هذا الهاتف
94|قياس هذا الهاتف
95|اللغة
96|التمرير الصوتي
97|الصوت: دخل وخرج
98|النوتات
99|نقرتان
100|… والنوتات المعلَّمة أيضًا
101|اهتزاز
102|أُزيل الفيبراتو
103|الرأس
104|أعلى/أسفل
105|يسار/يمين
106|مجلدات العينات
107|بنوك العينات
108|بنك العينات
109|في التطبيق
110|تشغيل
111|إيقاف مؤقت
112|إيقاف
113|للأمام
114|حلقة
115|النتيجة
116|المازج
117|المقاييس
118|التوجيه
119|الكسب
120|مستوى الصوت
121|كتم
122|إلغاء الكتم
123|كتم الكل
124|كل القنوات
125|إعادة ضبط (بلا كتم ولا عزف منفرد)
126|صوت الماستر
127|توزيع الماستر
128|المفاتيح
129|قوة خفيفة
130|قوة متوسطة
131|قوة شديدة
132|مباشر
133|إيقاف المباشر
134|معالجة
135|معاينة
136|جاهز
137|الميزان والإيقاع
138|الميزان
139|إيقاع المشروع
140|منحنى الإيقاع
141|المشروع
142|الخاص بالمشروع
143|ميزان المشروع
144|السلّم
145|القرار
146|الميزان الموسيقي
147|الشبكة
148|كتلة
149|كتل
150|قناة
151|القنوات
152|قناة جديدة
153|قناة فارغة
154|قناة صوت
155|آلة (مع كتلة عند رأس التشغيل)
156|صوت (تسجيل أو إحضار صوت)
157|أتمتة (صف للماستر)
158|أتمتة الماستر
159|أتمتة أخرى
160|الأتمتة
161|أتمتة
162|صف أتمتة (إيقاع، تأثيرات)
163|كتلة هنا
164|لا كتل بعد
165|أغنية
166|أغنية جديدة
167|نمط
168|استنساخ القناة
169|حذف القناة
170|القناة إلى اليسار
171|القناة إلى اليمين
172|إضافة وحدة
173|إضافة إلى الماستر
174|آلة
175|التأثيرات
176|تأثير
177|صوت
178|طبقة
179|طبقة جديدة
180|إزالة هذه الطبقة
181|آلة إيقاع
182|مذبذب
183|مُنتِج الأربيجيو
184|الوحدات
185|وحدة
186|هذه الوحدة
187|نسخ الوحدة
188|نسخ التأثيرات
189|نسخ الآلة
190|نسخ الكل
191|لصق التأثيرات
192|مسح التأثيرات
193|يعمل: انقر للتجاوز
194|متجاوَز: انقر للتشغيل
195|المصدر
196|المرشّح
197|المستوى
198|الأصوات
199|صوت
200|LFO إلى
201|مقدار LFO
202|المقدار
203|الأوكتاف
204|نصف تون
205|دقيق
206|عيّنة
207|عيّنات
208|شرائح
209|تسوية المستوى
210|عكس
211|إيجاد النوتة
212|طبقة الصوت
213|تلاشٍ داخلي
214|تلاشٍ خارجي
215|تلاشي الحلقة
216|طالما المفتاح مضغوط
217|يتبع المفاتيح
218|بيانو رول
219|انزلاق
220|بلا انزلاق
221|وصل الانزلاق
222|المنحنيات
223|تحرير النوتات
224|حذف النوتات المحددة
225|نسخ النوتات المحددة
226|محاذاة على الشبكة
227|أوكتاف لأعلى
228|أوكتاف لأسفل
229|أوكتاف واحد لأعلى
230|أوكتاف واحد لأسفل
231|نصف تون لأعلى
232|نصف تون لأسفل
233|قوة النقر
234|الطول
235|لا مهام بعد.
236|لا شيء هنا بعد.
237|فتح هذا المشروع
238|إعادة تسمية هذا المشروع
239|استيراد أغانٍ
240|استيراد مجلد
241|استيراد صوت
242|استيراد ZIP
243|تصدير ZIP
244|اختيار بنك
245|من بنك عينات
246|البحث في الهاتف
247|الإعدادات المسبقة
248|المتتبِّع
249|الخط الزمني
250|إلى الوحدة
251|مسار
252|موضع
253|الطيف
254|مخطط الطيف
255|مازورة واحدة
256|نبضة واحدة
257|مازورتان
258|4 مازورات
259|8 مازورات
260|16 مازورة
261|نبضتان
262|1/2 مازورة
263|1/2 نبضة
264|1/3 نبضة
265|1/4 نبضة
266|1/4 ثلاثية
267|1/8 ثلاثية
268|1/8 منقوطة
269|1/16 ثلاثية
270|1/16 ثلاثيات
271|16 (نظيف)
272|A بعلوّ B
273|A رمادي · B ملوّن
274|رقعة معيارية
275|إعداد مسبق
276|من A إلى B
277|A: قبل
278|B: بعد
279|من B إلى A
280|ملف WAV…
282|تقدّم
283|بعد
284|بعد (عبر المنحنى)
285|بعده
286|بعده مباشرة
287|الألبوم
288|خوارزمي
289|إيقاف الكل
290|بديل
291|أجواء
292|تأخير المضخّم
293|ثبات المضخّم
294|تحليل
295|المحلِّل
296|محلِّل خلف المنحنى
297|التحليل
298|موجة أخرى تحت هذه الطبقة
299|موجة أخرى، الأغلفة نفسها
300|يمكن رسم أي نوتة
301|قوس
302|أربيجيو
303|بوابة الأربيجيو
304|تثبيت الأربيجيو
305|أوكتافات الأربيجيو
306|سرعة الأربيجيو
307|سوينغ الأربيجيو
308|سرعة الأربيجيو
309|الفنان
310|كما هو
311|طوال مدته
312|كما عُزف
313|كإعداد مسبق
314|كما سُجّل
315|غير متماثل
316|في النهاية
317|على الأكثر
318|عند رأس التشغيل
319|في البداية
320|عند المؤشر
321|الهجوم
322|الهجمات
323|مُخفِّف-عاكس
324|صوت القناة
325|صوت فقط
326|تلقائي
327|تلقائي M
328|أتمتة (القناة
329|أتمتة القناة
330|متوسط
331|المحور
332|حصة B
333|رجوع
334|للخلف
335|التوازن
336|نطاق
337|تمرير النطاق
338|البنك
339|مازورة
340|مازورات
341|صوت أساسي
342|باص
343|نبضة
344|نبضات
345|قبل
346|قبل (المسار عند رأس التشغيل)
347|قبل/بعد: معاينة عملية
348|جرس
349|أسفل
350|بين العلامتين
351|بين العلامتين
352|ثنائي القطب
353|بت
355|مزج
356|أزرق
357|بلوز
358|تعزيز
360|BPM
361|ساطع
362|فضاء ساطع
363|السطوع
364|إحضار
365|بني
366|ناقل
367|تجاوز
368|الكابلات
369|كاتدرائية
370|السقف
371|الوسط
372|سنت
373|قناة
374|حجرة
375|الاحتمال
376|احتمال A
377|احتمال B
378|تغيّر
379|فوضى
380|فوضوي
381|إعدادات Charon المسبقة
382|خنق
383|اختيار
384|اختيار مجلد عينات…
385|كورد
386|كورس
387|كروم.
388|كروماتي
389|كلاسيكي
390|مسح القطع
391|مسح الغلاف
392|مسح خطواته
393|مسح العلامات
394|نقرة
395|مستوى القصّ
396|الساعة
397|مقسّم الساعة
398|سحابة
399|اللون
400|اللون
401|اللون حسب
402|تعليق
403|ضاغط
404|ثابت
405|التلافيف
406|مُلفِّف
407|ارتباط
408|العدد
409|المسار
410|اقتصاص
411|سحق
412|ساحق
413|منحنى
414|مخصّص
415|انتشار القطع
416|قطع عند العلوّ
417|تردد القطع
418|القطع
420|مقدار CV
421|التخميد
422|فضاء داكن
423|dB/أوكتاف
424|مزيل الصفير
425|الاضمحلال
426|افتراضي
427|حذف
428|حذف العلامة
429|حذف النقطة
430|حذف النقطة
431|تأخير
432|زمن التأخير
433|أي إعداد مسبق تحذف
434|حُذف
435|الكثافة
436|العمق
437|اضمحلال العمق
438|ثبات العمق
439|كشف
440|إزاحة النغمة
441|الانحراف
442|انتشار
443|تشويه
444|التنعيم (16 و24 بت)
445|تقسيم
446|التقسيم
447|دوري
448|منقوطة
449|أسفل
450|مرسوم
451|الدفع
452|صوت ممتد
453|استبعاد
454|خفض تلقائي
455|تكرار
456|تم التكرار:
457|معادل ديناميكي
458|الديناميكيات
459|كل
460|انعكاسات مبكرة
461|صدى
462|حافة الدخول
463|حافة الخروج
464|الحواف
465|معدّل
466|وإلا
467|فارغ
468|النهاية
469|النهاية إلى رأس التشغيل
470|سرعة المحركات فقط (نحو دقيقة)
471|مجموعة
472|غلاف
473|مقدار الغلاف
474|دورات الغلاف
475|عمق الغلاف
476|طور الغلاف
477|شكل الغلاف
478|الغلاف إلى
479|الغلاف
480|الأغلفة
481|المعادل
482|متساوٍ
483|قدرة متساوية
484|إقليدي
485|الأحداث حسب
486|كل
487|كل خطوتين
488|كل 4 خطوات (على النبضة)
489|كل 8 خطوات
490|كل خطوة
491|مُثير
492|أُسّي
493|تصدير إلى
494|تصدير… (اختر المجلد)
495|تصدير… (اختر المكان)
496|متطرّف
497|المعامل
498|تلاشٍ
499|سقوط
500|العائلة
501|سريع
502|دفع الارتداد
503|ارتداد حاد
504|ارتداد غليظ
505|الارتداد
506|ارتداد يمين
507|الإحساس
509|ملء اللوح
510|تأخير المرشّح
511|ثبات المرشّح
512|المرشّحات
513|ملاءمة المقطع مع
514|مسطّح
515|قلب
516|رفرفة
518|عمق FM
519|طيّ
520|اتباع
521|متتبِّع المستوى
522|نسيان
523|كسوري
524|إطار
525|إطار في الثانية.
526|إطارات فائتة
527|حر
528|حر (الزمن بالملّي ثانية)
529|تجميد
530|تجميد (رأس التشغيل ثابت)
531|تجميد عند
532|تجميد:
533|التردد
534|من
535|من مسار
536|من مسار:
537|من المازورة
538|مجمَّد
539|كامل
540|تشخيص كامل — طويل (نحو 12 دقيقة: حرارة، تباطؤ، ذاكرة)
541|تشخيص كامل — سريع (نحو 4 دقائق)
542|التأثيرات
543|تحرير التأثير
544|مزج التأثير
545|كسب B
546|غاما
547|فجوة
548|بوابة
549|أداة البوابة
550|غاوس
551|انزلاق
552|غليساندو
553|لصق:
554|حبيبة
555|موضع الحبيبة
556|حجم الحبيبة
557|حبيبات
558|حجم الحبيبة
559|حُبيبي
560|التحبيب
561|أخضر
562|النمو
563|هاس
564|قاعة
565|هان
566|قوي
567|قصّ حاد
568|توافقي
569|صغير هارموني
570|التوافقيات
571|التناغم
572|مخفي
573|الحاد
574|اضمحلال الحاد
575|كسب الحاد
576|رف حاد
577|عتبة الحاد
578|تمرير عالٍ
579|السجل
580|ضربات
581|ثبات
582|المدة
583|طريقة تشغيل المقطع
584|تمرير عالٍ
585|درجة اللون
586|بشري
587|هجين
588|I (بطيء)
589|I + II (لمعان سريع)
590|II (أعمق)
591|استجابة نبضية
592|دخل
593|منحنى الدخل
594|في البنك
595|الدخل
596|إدراج
597|الإدراجات (بالترتيب؛ تمر الإشارة بكل منها)
598|تداخل
599|الفاصل
600|إلى نوتات
601|عكس
602|عكس
603|عاكس
604|IR
605|طول IR
606|IR معكوس
607|بداية IR
608|فارغ
609|مفقود
610|يدوم
611|عنصر
612|عناصر
613|الخاص به (SoundFont أو رقعة)
614|خاص بكل مفتاح
615|ارتجاف
616|وصل
617|الوصلات
618|kbit/s
619|حفظ في البنك
620|إبقاء عند التشغيل
621|إبقاء التحديد
622|أعلى مفتاح
623|أدنى مفتاح
624|تتبّع المفاتيح
625|المفتاح: ذاته
626|kHz
627|مستوى الطقم
628|الركبة
629|سُلّمي
630|تثبيت
631|مزج الطبقات
632|طبقة صوت الطبقة
633|تعلّم
634|اليسار على الجانبين
635|انزلاق متصل
636|الطول
637|المستوى A
638|المستوى B
639|المستوى حسب
640|المستويات
641|LFO
642|تأخير LFO
643|عمق LFO
644|LFO يحرّك
645|سرعة LFO
646|شكل LFO
647|مزامنة LFO
648|موجة LFO
649|رفع عند العلوّ
650|رفع عند الهدوء
651|الإضاءة
652|المحدِّد
653|خطي
654|عمق خطي
655|FM خطي
656|خطي
657|ربط
658|استماع
659|قفل
660|لوكري
661|لوغاريتمي
662|لوجستي
663|أطول من
664|الأطول
665|استباق
666|الغليظ
667|غليظ / متوسط
668|اضمحلال الغليظ
669|كسب الغليظ
670|رف غليظ
671|عتبة الغليظ
672|تمرير منخفض
673|تمرير منخفض
674|LUFS
675|انتشار المستوى
676|ليدي
677|توزيع M
678|سحر
679|مغناطيس
680|طنين الكهرباء
681|كبير
682|خماسي كبير
683|إنشاء واحد
684|تعويض
685|مطرقة
686|خريطة
687|تعليم
688|تعليم ▶
689|◀ تعليم
690|العلامات
691|الماستر
692|الماستر · الإيقاع
693|الماستر · مستوى الصوت (المزيج)
694|الماسترينغ
695|مطابقة
696|أقصى طول
697|قياس
698|صغير لحني
699|معدني
700|المقاييس · الماستر M
701|تلاشٍ دقيق
702|متوسط / حاد
703|وسط / جانب
704|كسب المتوسط
705|عتبة المتوسط
706|MIDI
707|أدنى صمت
708|صغير
709|خماسي صغير
710|المزج
711|ميكسوليدي
712|تعديل
713|عمق التعديل
714|سرعة التعديل
715|الوضع
716|افتراضي الوضع
717|الوضع:
718|الأوضاع
719|التعديل
720|أحادي
721|ms
722|الماستر
723|متعدد النطاقات
724|مضاعِف
725|الأقرب
726|طول جديد
727|مشروع جديد من قالب
728|التالي
729|لا كابلات بعد
730|لا مقاطع بعد
731|لا صورة
732|لا إدراجات: أضف واحدًا أدناه.
733|لا يوجد صوت في أي مسار من مسارات Kadavra
734|لم تُحدَّد نوتة: انقر واحدة في المتتبِّع أو البيانو رول
735|لا نقاط: تُستخدم قيمة عنصر التحكم نفسه.
736|لم يُعثر على مشكلة
737|لا عيّنة بعد.
738|لا تحديد
739|لا SoundFont بعد
740|لا طيف بعد
741|لا يوجد صوت في أي مسار
742|لا فيديو
743|ضجيج
744|بصمة الضجيج
745|عادي
746|تسوية المستوى
747|حذف نطاق ضيق
748|نوتة
749|ثني النوتة
750|تعبير النوتة
751|النوتات المرسومة والمعزوفة تبقى ضمن السلّم
752|لا شيء
753|لا شيء بين العلامتين
754|لا شيء يتحرك
755|لا شيء يُسمع في المزيج
756|لا شيء للتصدير
757|لا شيء للمزج
758|لا شيء للتشغيل
759|لم يُسجَّل شيء
760|الآن في Kadavra
761|الأوكتافات
762|من
763|من المازورة
764|متوقف
765|متوقف (صامت)
766|النبضات الضعيفة (الثانية في كل زوج)
767|متوقف: صمت
768|الإزاحة
769|موافق
770|مشاريع قديمة
771|يعمل
772|يعمل (المتتبِّع، البيانو رول…)
773|على المسار
774|يعمل: بالعكس
775|يعمل: يبقى المؤشر
776|مرة واحدة حتى النهاية
777|البدايات
778|فتح الآن
779|العملية
780|الترتيب
781|الأصل
782|الأصل
783|خرج
784|منحنى الخرج
785|الخرج
786|الخرج والإرسالات
787|الخرج:
788|التداخل
789|استبدال
790|طول التداخل
791|حد التداخل
792|خلفية صوتية
793|التوزيع
794|توزيع A
795|توزيع B
796|التوزيع حسب
797|إيقاف طارئ
798|التوزيع الستيريو
799|وصلة
800|الذروة
801|دوّاسة
802|خماسي
803|لكل نبضة
804|عزف
805|الطور
806|تأخير الطور
807|فريجي
808|اختر صورة لتحويلها إلى صوت
809|صورة
810|القطع
811|بينغ
812|بينغ معكوس
813|وردي
814|طبقة عليا
815|طبقة دنيا
816|طبقة عشوائية
817|صفيحة
818|نقر وتري
819|وتر منقور
820|القطبية
821|متعدد ·
822|الموضع
823|بعد
824|القدرة
825|قبل
826|تأخير مسبق
827|تأخير مسبق
828|إعداد مسبق
829|إعدادات هذه الجلسة المسبقة
830|السابق
831|السابق
832|كتابة الأربيجيو نوتات
833|تحويله إلى نوتات
834|احتمال
835|الاحتمال
836|البصمة
837|حُذف المشروع
838|صُدّر المشروع
839|استُورد المشروع:
840|نبضة
841|عرض النبضة
842|النبضات
843|الضخّ
844|PWM
845|الجودة
846|محاذاة
847|محاذاة
848|محاذاة
849|أداة المحاذاة
850|في الانتظار:
851|يمين / جانب
852|اليمين فقط
853|يسار / وسط
854|يسار / أحادي
855|اليسار فقط
856|الرف
857|منحدر
858|عشوائي
859|المدى
860|تكرار سريع
861|السرعة
862|تعديل السرعة
863|النسبة
864|ضجيج خام
865|جارٍ القراءة…
866|تسجيل
867|مسجَّل
868|سُجّل الخرج:
869|مستطيل
870|تقويم
871|أحمر
872|أحمر−أزرق
873|تقليل
874|منطقة
875|مناطق
876|التحرير
877|إزالة (تحتفظ الأغاني بنسختها)
878|إزالة الناقل
879|تصيير القناة
880|استبدال
881|رنين
882|إعادة ضبط عند التشغيل
883|رنين
884|تخميد الرنين
885|نسبة الرنين
886|طنين الرنين
887|ضبط الرنين
888|الدقة
889|الرنين
890|مُرنِّن
891|نسبة المُرنِّن
892|الاستجابة
893|سكتة
894|استعادة
895|إعادة القدح
896|عكس
897|صدى الغرفة
898|اليمين على الجانبين
899|الرنّة
900|إزاحة متتالية
901|صعود
902|صعود-هبوط
903|RMS
904|قراءة عشوائية
905|طبقة الرول
906|قوة الرول
907|غرفة
908|غرفة (تضبط الاضمحلال والحجم وما يناسبهما)
909|تدوير
910|المسار
911|الصفوف
912|صفوف / نبضة
913|صفوف لكل نبضة (شبكة البيانو رول)
914|صفوف/نبضة
915|صف…
916|RT60
917|تشغيل
918|منحنى S
919|إعدادات Safo المسبقة (تبقى الحلقة والطول)
920|معدّل العيّنات
921|العيّنات في البنك
922|التشبّع
923|حفظ هنا باسم…
924|حفظ الإعداد المسبق
925|منشاري
926|قفل السلّم
927|مسح
928|التمرير الصوتي: متوقف
929|التمرير الصوتي: يعمل
930|مصدر ثانٍ (مسار آخر)
931|البذرة
932|للبذرة
933|حدّد منطقة أولًا
934|التحديد
935|أنصاف تون
936|إرسال إلى Sapphire (قناة صوت جديدة)
937|إرسال → B
938|تحتاج الإرسالات إلى ناقل: + ناقل في الأعلى.
939|حساسية
940|الحساسية
941|تسلسل
942|التسلسل
943|الشكل
944|الشكل من هذه النقطة
945|الشكل…
946|إزاحة
947|تقصير
948|الأقصر
949|ظاهر
950|خلط
951|جانب
952|طول الصمت
953|تنوّع الصمت
954|صمت
955|فترات الصمت
956|صامت
957|جيبية
958|الحجم
959|تنوّع الحجم
960|تنعيم الانتقال
961|شريحة
962|تقطيع إيقاع: قطّعه
963|تقطيع إيقاع…
964|شرائح A
965|شرائح B
966|شرائح من
967|الميل
968|تلطيخ
969|ناعم
970|خفيف
971|قصّ ناعم
972|منفرد
973|الصوت
974|SoundFont
975|SoundFont في البنك
976|SoundFont…
977|أصوات
978|المصادر
979|الفضاء
980|طيف
981|طيفي
982|طيفي: طيف اللحظة ممتد، بساط صوتي ناعم
983|حبيبة: حبيبة قصيرة تتكرر، كشريط متوقف
984|كلام
985|السرعة
986|مقدار السرعة
987|حلزوني
988|منفصل (النطاق فقط)
989|فصل القناة
990|رذاذ
991|الانتشار
992|نابض
993|مربعة
994|المصدر
995|قياسي
996|البداية
997|البداية إلى رأس التشغيل
998|خطوة
999|طول الخطوة
1000|مسلسِل خطوات
1001|الخطوات
1002|خطوات من
1003|الخطوات ›
1004|‹ الخطوات
1005|ستيريو
1006|وضع الستيريو
1007|مستقيم
1008|ضربة
1009|مستوى الضربة
1010|وتر
1011|الاستوديو
1012|تقطّع
1013|منخفض
1014|مجموع
1015|المجموع على الجانبين
1016|الاستمرار
1017|تبديل
1018|تصاعد
1019|سوينغ
1020|التماثل
1021|مزامنة
1022|النظام
1023|الوسوم (فارغ: لا يُكتب شيء)
1024|الذيل
1025|نزعه
1026|شريط
1027|تأخير الشريط
1028|شريط: سرعته الخاصة؛ الطبقة تغيّر السرعة
1029|الصدى المتعدد
1030|الهدف
1031|حُفظ القالب:
1032|القالب:
1033|الإيقاع
1034|كتلة الإيقاع
1035|الإيقاع المقطّع
1036|المقطع
1037|الخاص بـ SoundFont
1038|الخاص بالأغنية · اسحب ↕ أو اكتب
1039|الخاص بالمشروع · اسحب ↕ أو اكتب
1040|هذا المحرك غير متاح بعد.
1041|العتبة
1042|العتبة
1043|الإمالة
1044|الجرس الصوتي
1045|الزمن
1046|مرات
1047|إلى
1048|حتى المازورة
1049|إلى مازورات
1050|إلى الحافظة
1051|إلى Kadavra
1052|إلى رأس التشغيل
1053|إلى الصفوف
1054|إلى ▏
1055|النبرة
1056|TPDF: ما كان يستخدمه كل تصدير سابقًا. مناسب لكل شيء تقريبًا.
1057|عابر
1058|الانتقالات
1059|النقل
1060|تحويل الطبقة
1061|ترعيد
1062|مثلث
1063|مثلثية
1064|قدح
1065|تشذيب
1066|ثلاثية
1067|الذروة الحقيقية
1068|الضبط
1069|مساران جديدان
1070|تحت رأس التشغيل
1071|التطابق
1072|أعلى
1073|صعود-نزول
1074|أدوات مساعدة
1075|التنوّع
1076|تنويع
1077|شاسع
1078|VCA
1079|VCO
1080|قوة
1081|أعلى قوة
1082|أدنى قوة
1083|فيبراتو
1084|فيديو · مسار
1085|العرض
1086|بنفسجي
1087|مُركِّب صوتي
1088|وضع الأصوات
1089|طور الصوت
1090|حرف علة
1091|مسار عشوائي
1092|جدار
1093|تمديد (إيقاع)
1094|تمديد: يتبع الإيقاع
1095|موجة
1096|شكل الموجة
1097|جدول موجي
1098|المعالَج
1099|أين
1100|أبيض
1101|كامل
1102|سلّم كامل النغمات
1103|المسار كاملًا
1104|واسع (الصوت كله)
1105|العرض
1106|النافذة
1107|مع الصوت بداخله (يفتح على أي هاتف)
1108|بلا صوت (أصغر: يُبحث عن الأصوات حيث يُفتح)
1109|يعمل على
1110|يعمل مع على الأكثر
1111|تموّج
1112|التفاف
1113|كتابة
1114|تلاشٍ متقاطع
1115|· ثابت
1116|· طقم
1117|· تعديلات أخرى
1118|· معكوس
1119|· صف
1120|· مسح
1121|· ● الأتمتة جاهزة
1122|‹ رجوع
1123|→ دخل مضاء
1124|→ العلامات
1125|→ العلامات + الإيقاع
1126|▶ A قبل
1127|▶ B بعد
1128|▶ فيديو · مسار
1129|○ المترونوم
1130|● المترونوم
1131|● تسجيل
1132|+dB
1133|−dB
1134|علامة
1135|نقطة
1136|قائمة الانتظار
1137|إرسال
1138|السماح بمجلد المشاريع
1139|قناة قديمة بلا آلات
1140|وضع الأتمتة
1141|خريطة B/A
1142|منحنٍ لأسفل
1143|منحنٍ لأعلى
1144|تعذّر فتح أداة الاختيار:
1145|تعذّرت كتابة التسجيل:
1146|انسخ هذا التقرير وأرسله؛ فهو ما يتيح إصلاح المشكلة. لا يغادر أي شيء الجهاز من تلقاء نفسه.
1147|تعذّر تطبيق النتيجة:
1148|تعذّرت قراءته
1149|تعذّر فتح المشروع:
1150|الاتجاه
1151|سرعة المحركات (نحو دقيقة)
1152|لكل معامل في الماستر صفّه
1153|كل ما يصدر صوتًا
1154|بلا وحدات
1155|تصدير المشروع:
1156|حجم FFT
1157|الملفات
1158|تشخيص كامل — طويل (نحو 12 دقيقة)
1159|لا يوجد صوت بين العلامتين
1160|استيراد المشروع:
1161|فشل التسجيل الداخلي:
1162|Kadavra ممتلئ: اختر مسارًا للمزيج
1163|المفتاح: م
1164|يسار
1165|يمين
1166|يسار / يمين
1167|يحتاج Safo المباشر إلى صوت على المسار المحدد (أو استخدم دخل الميكروفون)
1168|هدف العلوّ
1169|merge: اختر المسار B (مسار آخر فيه صوت)
1170|merge: لا يوجد مسار فارغ آخر فيه صوت
1171|merge: لا يوجد مسار آخر فيه صوت لإضافته
1172|merge: ضع صوتًا على مسار آخر لاستخدامه كـ B
1173|merge: سبعة مصادر على الأكثر
1174|merge: المسار A (المحدد) يحتاج إلى صوت
1175|تعذّر تشغيل الميكروفون
1176|مشروع جديد:
1177|بلا تنعيم: دقيق لصوت 16 أو 24 بت أصلًا؛ قد تظهر حبيبات في التلاشيات الهادئة.
1178|لا إعدادات مسبقة في هذه الجلسة: «حفظ الإعداد المسبق» يحفظ الرقعة باسمها.
1179|لا مجلد عينات بعد: اختر مجلدات الهاتف التي فيها أصواتك (WAV، MP3، FLAC، OGG، M4A…).
1180|لا يوجد صوت في أي مسار بين العلامتين
1181|لا يوجد فيديو في أي مسار: استورد ملف فيديو أولًا
1182|لا شيء بعد. استورد ملف ‎.sf2‎: يبقى هنا لكل الأغاني.
1183|لا شيء بعد. استورد ملف صوت أو خذه من مسار: يبقى هنا لكل الأغاني.
1184|غير محمَّل:
1185|طول النوتة
1186|لا شيء في هذه الوحدة قابل للأتمتة
1187|ثبات الذروة
1188|خطأ في التشغيل:
1189|اضغط حذف مرة أخرى لإزالة هذا المشروع وصوته نهائيًا
1190|فشل التسجيل:
1191|حدّد نوتة (المتتبِّع أو البيانو رول) لرسم منحنياتها
1192|معدّل الجلسة
1193|مُشكَّل: ضجيج أقل بنحو 16 dB تحت 5 kHz وأكثر فوق 12 kHz. لنسخ الماستر بدقة 16 بت.
1194|عرض
1195|السلسلة الجانبية
1196|slicer: يحتاج المسار المحدد إلى صوت
1197|خرج الصوت
1198|المصدر B
1199|متوسط الطيف
1200|تقسيم: رأس التشغيل ليس فوق منطقة من المسار المحدد
1201|أوقف مهام التشغيل (التسجيل، المباشر، المراقبة، المعالجة) لتغيير معدّل الجلسة
1202|أوقف تسجيل الميكروفون أولًا
1203|أوقف التسجيل أولًا
1204|انقر منطقة في الخط الزمني أولًا
1205|انقر هنا لوضع النمط الجاري تحريره
1206|منحنى الإيقاع يعمل
1207|لم تعد تلك النتيجة موجودة
1208|بنك التطبيق: في كل الأغاني
1209|لم يُمنح إذن الميكروفون: يحتاجه التسجيل والدخل المباشر
1210|لا يمكن حذف المشروع المفتوح: افتح مشروعًا آخر أولًا
1211|تعذّر حذف المشروع بالكامل
1212|لا يوجد صوت في المسار المحدد
1213|تعذّر حفظ الجلسة:
1214|الجلسة ممتلئة: ضع المزيج على (يُستبدل صوته)
1215|يحتاج هذا المحرك إلى صوت على المسار المحدد
1216|مسار أطول من نحو 3 دقائق (ستيريو): يقرؤه Safo المباشر من التخزين وقد يتقطّع
1217|velazquez: اختر صورة أولًا
1218|wagner: استورد استجابة نبضية (ملف WAV) للتلافيف
1219|wagner: المزج 0، لا شيء للقيام به
1220|heisenberg: المزج 0 والشكل متوقف، لا شيء للقيام به
1221|charon: لا شيء للتغيير (كل النطاقات مسطّحة أو متوقفة)
1222|انتظر المهمة الجارية
1223|انتظر المهمة الجارية أولًا (أو أوقف التسجيل)
1224|انتظر المهمة الجارية أولًا
1225|انتظر حتى تنتهي المهمة الجارية
1226|تمديد: ممدود على المقطع — يتبع الإيقاع والطبقة مستقلة
1227|طبّق النتيجة المعلّقة أو صدّرها أو تجاهلها أولًا: يستخدم اختبار الأداء خانة المعالجة
1228|طبّق النتيجة المعلّقة أو صدّرها أو تجاهلها أولًا: يستخدم التشخيص خانة المعالجة
1229|−14 LUFS · البث عبر الإنترنت
1230|−16 LUFS · البودكاست
1231|−23 LUFS · البث الإذاعي
1232|−9 LUFS · ماستر عالٍ
1233|الهجمات → العلامات
1234|تلاشٍ متقاطع عند القطع
1235|إزالة النقرات
1236|إصلاح القصّ
1237|إزالة الطنين
1238|إزالة الفرقعات والضجيج النبضي
1239|نقطة الغلاف
1240|موسِّع
1241|التلاشيات
1242|ملاءمة المدة
1243|دمج في ملف واحد
1244|أحادي → ستيريو
1245|بوابة الضجيج
1246|تقليل الضجيج
1247|الطبقة (المدة ثابتة)
1248|إزالة إزاحة التيار المستمر
1249|تكرار
1250|مرشّح الهدير
1251|السرعة والطبقة (شريط)
1252|ستيريو → ملف أحادي
1253|الإيقاع (الطبقة ثابتة)
1254|تنظيف الصوت
1255|التعبير
1256|تمديد زمني
"""

    private const val MANUAL_AR_1 = """
473a0aae|# Kadavra — دليل الاستخدام (v{v})
f8e07987|أُعدّ من أوصاف التطبيق نفسه لوحداته وصفحاته وعناصر التحكم فيه. داخل التطبيق: اضغط ? في لوحة أي وحدة.
305fe230|## أساسيات التنقل
dce3f13d|- **المسارات** في الأعلى: أضف مسارًا (+) واختر نوعه — Kadavra (الصوت ووحداته)، Lambda (الضجيج، الأصوات الممتدة، الصور)، Sapphire (التأليف). جلسة المسار المحدد هي التي تحدد الوحدات التي تعرضها اللوحة.
53cd9d57|- **الوحدات** تُختار بـ ‹ › في الأعلى. لكل وحدة صفحات (تبويبات)، وتعرض أولًا عناصر التحكم الرئيسية؛ و**عرض المزيد** تحتها يفتح كل الصفحات والمجموعات وعناصر التحكم (**عرض أقل** يغلقها؛ ويُحفظ ذلك لكل وحدة). تُمرَّر اللوحة إذا كانت أطول من الشاشة. لا تظهر نصائح تغطي الشاشة (0.75): عند الشك، اضغط **?** — أعلى كل وحدة وفي الصف العلوي من Sapphire — لفتح هذا الدليل. النقر المزدوج على شريط التمرير يعيده إلى قيمته الافتراضية، وأثناء سحبه تطفو قيمته فوقه (مع كلمة «دقيق» عندما يبتعد الإصبع عن الشريط للحصول على خطوات أدق).
10610aa1|- **الموجة الصوتية** (0.77) هي مكان تحرير الصوت. **النقر**: ينتقل مؤشر التشغيل إلى هناك. **السحب** بإصبع واحد: تحريك العرض؛ بإصبعين: تكبير وتصغير. **الضغط المطوّل على مقطع**: يُحدَّد — اسحب **حافتيه** لقصّه، و**مقبضي التلاشي** الدائريين (الزاويتين العلويتين) لضبط التلاشي، أو **اضغط مطوّلًا واسحب** جسمه لنقله؛ تلتصق الحواف بالحواف الأخرى وبمؤشر التشغيل وبالعلامات. **الضغط المطوّل والسحب** في أي مكان آخر: تحديد زمني، ويمكن سحب **حافتيه** أيضًا. سحب حافة أو تلاشٍ مع إبعاد الإصبع فوق الصف أو تحته يكون أدق (ودون التصاق). تتبع الأزرار فوق الموجة ما هو محدد — مقطع (تقسيم، تكرار، عكس، كسب، حذف…)، أو تحديد زمني (ظهور تدريجي، تلاشٍ تدريجي، صمت، اقتصاص، تشذيب، نسخ، قص، لصق، حذف، حلقة، تسوية المستوى؛ وTwilight كاملًا وحدة مستقلة) — و**⋯** يعرض كل الأزرار. التراجع ↶ والإعادة ↷ موجودان دائمًا؛ ويُفعَّل الاستماع أثناء السحب من ⚙.
0ea89635|- **في Sapphire** (0.78) يوجد **التراجع** ↶ و**الإعادة** ↷ دائمًا في الصف العلوي: في المتتبِّع، وبيانو رول، والقناة، والماستر. في شاشة القناة **لوحة مفاتيح** في الأسفل (**⌨ المفاتيح** تفتحها أو تطويها؛ ويُحفظ ذلك): عدة أصابع تعزف أكوردات، والإصبع المنزلق يعزف كل مفتاح يمر عليه؛ − و+ يغيّران الأوكتاف، وVel قوة العزف. يمر الصوت عبر آلة القناة ومؤثراتها والماستر، فيُسمع أي تغيير فورًا. في بيانو رول، للنوتة المحددة الواحدة نقطة طول خاصة بها؛ ومع عدة نوتات، تعرض نقطة واحدة أسفل يمين التحديد طولها المشترك (أو «مختلط») وتغيّرها كلها؛ والحلقة أعلى اليمين تمدّها بالتناسب.
af654300|- **التشغيل** (0.81): الزر بجوار أدوات النقل يبيّن كيف يستمر التشغيل — **→ للأمام** يستمر بعد النهاية حتى تتوقف، و**↺ حلقة** يعود إلى حيث بدأ التشغيل عندما ينتهي المحتوى (أو علامة النهاية). ويظل ⟳ يكرر بين العلامتين.
06dedf82|- **رؤوس المتتبِّع** (0.81) فيها **S** (منفرد: تُسمع القنوات المنفردة فقط) و**M** (كتم) — منذ 0.86 هما زران دائريان من زجاج مصنفر فاتح، يضيئان بلونهما عند التفعيل؛ وفي الوضع الأفقي يملأ راسم الموجة النصف السفلي من الرأس. في شاشة القناة يقع S بجوار M. في بيانو رول، السحب في أي مكان داخل إطار التحديد ينقل كل النوتات المحددة.
b75fb84b|- **عمود الماستر** (0.84) هو أول أعمدة المتتبِّع — على اليسار (عموديًا) أو في الأعلى (أفقيًا)، بعرض قناة: اسمه وراسم موجته؛ انقر رأسه لفتح شاشته. ليس قناة، لذا لا يمكن نقله ولا إزالته، والقنوات التي تُسحب فوقه تستقر بعده مباشرة.
f147978e|- **أتمتة الماستر على شكل كتل** (0.85): يحمل عمود الماستر كتل مستوى صوته — أي المزج (0.86). النقر على مكان فارغ فيه: + كتلة هنا (أربع نبضات، بمستوى ذلك الموضع)، أو + صف أتمتة للإيقاع أو للمؤثرات، في صفوف (AUTO M) بجانبه، كما في القناة. انقر كتلة لتحديدها، ومرة أخرى لرسمها؛ اسحبها لنقلها؛ اضغط عليها مطولًا لـ تحرير، الطول، حذف. لا تتداخل كتل الصف الواحد؛ وخارجها يحتفظ المنحنى بقيمته. الأغنية ذات منحنيات الماستر القديمة تحصل على كتلة لكل منحنى فوق نقاطه (الصوت نفسه).
d617af01|- **الأغنية الجديدة تبدأ دون قنوات** (0.87): زر **+** في المتتبِّع يضيف ما تحتاجه الأغنية، شيئًا فشيئًا — كتلة (على قناة آلة جديدة، عند مؤشر التشغيل)، أو صوت (قناة صوت جديدة)، أو قناة فارغة، أو كتلة مزج على الماستر، أو صف أتمتة للماستر. تعرض الرؤوس اسمًا قصيرًا: اسم القناة نفسها، أو رقمها وما تعزفه.
88450121|- **الماستر يعمل كقناة** (0.87): النقر على مكان فارغ فيه يفتح القائمة الصغيرة نفسها — + كتلة (المزج في عموده؛ وكتلة الصف في الصف)، + أتمتة (الإيقاع، المؤثرات)، لصق؛ والضغط المطوّل مع التحريك يحدد كتله مع كتل القنوات (تُنقل وتُنسخ وتُحذف معًا)؛ وللكتلة المحددة نقطة طول في نهايتها.
2c5593c9|- **العرض** (0.87): المزيد… ← العرض: يتبع إبرة التشغيل (أثناء تشغيل الأغنية فقط؛ ووضع إصبع على الشبكة يوقفه لحظة) أو يبقى حيث تتركه. النقر على كتلة أو تحديد أو تعديل لا يحرّكه أبدًا، في المتتبِّع أو في بيانو رول. الأسماء القريبة من الحافة تمتد تحت الجانب المتلاشي بدل أن تتكسر إلى عمود من الحروف.
2c942752|- **عمود القناة كله لكتلها** (0.85): أُزيل شريط مستوى الصوت الضيق على يمينها. يُؤتمت مستوى صوت القناة مثل أي شيء آخر: + أتمتة ← المزج ← مستوى الصوت، في صفه الخاص.
9c0723b4|- **إضافة بعدها / إضافة قبلها** (0.85): قائمة القناة (اضغط مطولًا على رأسها، أو ≡ في شاشتها) تضيف قناة فارغة بعدها مباشرة (على يمينها، أو تحتها في الوضع الأفقي) أو قبلها مباشرة.
9e8a5ed6|- **خيارات النوتة** (0.85): نسخ، حذف، التقاط، المزيد… تظهر عند الضغط المطوّل على نوتة، أو لمجموعة من نوتتين أو أكثر — لا عند رسم نوتة أو النقر عليها. وتطفو بعيدًا عن حلقة المدّ ونقطة الطول الخاصتين بالمجموعة.
90cf1f6a|- **تحديد الكتل** (0.84): اضغط مطولًا على شبكة المتتبِّع وحرّك إصبعك: تُحدَّد الكتل التي يمر فوقها معًا (وتنضم إليها كتلة محددة سابقًا) ويحيط بها إطار فاتح. السحب في أي مكان داخل الإطار ينقلها كلها، في الزمن وبين القنوات (كتل الأتمتة تبقى في صفها). أزرارها (0.86): **نسخ** (كما هي موضوعة)، **حذف**، **تم**؛ ثم تظهر في القائمة السريعة للمكان الفارغ **لصق**: الكتلة الأولى هناك، وأدنى قناة في تلك القناة، والباقي كما كان. النقر على مكان فارغ يحررها؛ والنقر على كتلة يحددها وحدها. وإذا ضُغطت كتلة مطولًا دون تحريك ثم رُفع الإصبع، تفتح قائمتها كالمعتاد، والمكان الفارغ قائمته السريعة.
4ddf678e|- **الرسم أثناء التشغيل** (0.84): أثناء تشغيل الأغنية، تبقى النوتات المرسومة أو المنقولة في بيانو رول صامتة (تُسمع عندما تصلها الإبرة)؛ وعند التوقف، تُسمع نوتة إرشادية واحدة كلما سُحبت نوتة إلى الأعلى أو الأسفل. **↺ حلقة** يعود فور انتهاء آخر كتلة؛ وإذا بدأ التشغيل في الصمت الذي يليها، يُشغَّل ذلك الصمت مرة واحدة أولًا.
5a8b65d0|- **قنوات Sapphire** تبدأ فارغة. انقر رأس القناة في المتتبِّع لفتح شاشتها، ثم **+ إضافة** لإضافة وحدات: آلات (Kadavra Console، مذبذب، مُركِّب FM، وتر منقور، مُعيِّن، SoundFont، آلة إيقاع، وصلة معيارية)، ومُولّد الأربيجيو، ومؤثرات. تنضم كل وحدة إلى الصوت في مكانها من الأعلى إلى الأسفل، ولا يُستبدل شيء: المؤثر يعمل على ما يسبقه، لذا في مذبذب ← Wagner ← مذبذب يكون المذبذب الثاني خامًا بلا مؤثر. اسحب الإطار لتغيير الترتيب؛ و≡ الخاص به ينسخه (الصقه في أي قناة عبر + إضافة)، أو يكرره، أو يزيله.
89461f34|- **Kadavra Console** (0.63): + إضافة ← Kadavra Console — بنك أصوات التطبيق الخاص، مستدير وناعم، بتردد 32 كيلوهرتز كأجهزة الألعاب: آلات General MIDI الـ128 حسب العائلة (بيانو، إيقاع لحني، أرغن، غيتار، باص، وتريات، مجموعة، نحاسيات، آلات القصبة، المزامير، رئيسي مُركَّب، خلفيات ومؤثرات، آلات شعبية، إيقاعية، مؤثرات صوتية)، وأصوات Kadavra (Upright Piano، Glossy EP، Aqua Vibes، Bossa Nylon، Bossa Upright، Spiccato Strings، Breathy Flute، Aero Pad، Sky Choir، Glass Bell، Bubbles، Water Kalimba، Sparkle، Console Chirp)، وثلاث مجموعات إيقاع على خريطة طبول General MIDI (Console؛ وBossa بالفُرَش والضرب على الحافة والسوردو؛ وAero بقطرات الماء والزجاج). يعزف كوحدة SoundFont (غلاف، نبرة، مستوى)، ويظهر أيضًا في قائمة SoundFont في البنك. الشكر: البيانو من Salamander Grand Piano V3 لـ Alexander Holm (CC-BY 3.0)؛ الوتريات والنحاسيات والخشبيات والبيانو العمودي من VSCO 2 Community Edition لـ Versilian Studios (CC0)؛ آلات المطارق والهارب والهاربسيكورد والساكس والكاليمبا والإيقاع من VCSL (CC0)؛ والباقي من تركيب Kadavra.
c93b8052|- **Console Bank 2** (0.82): تستجيب الآلات للمسة. للبيانو أربع درجات قوة مسجلة، وللآلات المطروقة والمنقورة ضربة أنعم وأدكن، وللتسجيلات أداءات خافتة وقوية: اعزف بلطف فيتغير الصوت نفسه، لا مستواه فقط. الوتريات والنحاسيات والخشبيات أصبحت تسجيلات حقيقية. الهاتف يرن ما دام المفتاح مضغوطًا؛ والقديم اسمه Console Chirp. عند السرعة القصوى تبدو كل الآلات الأخرى كما كانت، والأغاني المصنوعة بالبنك الأول تحتفظ به.
8fdfb3d1|- **قنوات الأتمتة** (0.64): في المتتبِّع، + أتمتة (نقرة على مكان فارغ) تضيف قناة أتمتة بجانب القناة، بعرض قناة، لأحد معاملاتها؛ يكتب رأسها AUTO وما تحرّكه، ويحدد خط شفاف القيمة الافتراضية للمعامل. تعرض كتلها منحناها؛ وتحرير يفتحه للرسم: مع تفعيل **✎ رسم**، يرسم الإصبع المار المنحنى، وتُوصل النقاط بخطوط مستقيمة (خط متعرج يتبع الإصبع، بلا درجات أبدًا؛ وما يمر فوقه يُستبدل)، وإصبعان للتحريك والتكبير؛ و**✋ تحريك** يمرّر بإصبع واحد كما من قبل. النقر يضيف نقطة، والسحب يحرّكها، والضغط المطوّل يغيّر شكلها (درجة، خط، منحنيات)؛ وتظهر القيمة الافتراضية كخط شفاف عرضي. منذ 0.83، يُحسب إعداد التأخير أو الصدى المؤتمت بجانب التشغيل لا داخله، فلا يسبب المسار المتحرك طقطقة؛ ويطبقه التصدير في مكانه، بالنتيجة نفسها كل مرة.
2299af3f|- **المتتبِّع أفقيًا** (0.66؛ ضمن عام منذ 1.2.0): عام (⚙ في الشريط) ← TRACKER **⇅ عمودي** / **⇆ أفقي** — الزمن من اليسار إلى اليمين، والقنوات في صفوف، ورؤوسها على اليسار، وأرقام المازورات في الأعلى، وقنوات الأتمتة صفوفًا تحت قناتها؛ والنوتات والمنحنيات ترتفع إلى الأعلى. كل شيء يعمل بالطريقة نفسها مع التدوير؛ ويُحفظ الاختيار.
5cf17098|- **صوت البدء** (0.67–0.75): عند فتح التطبيق واكتمال تحميله، يُسمع صوت Kadavra ويدبّ الشعار حيًا في أقل من ثانية — تأتي نقاطه الممتلئة اللامعة من كل الجهات مع ضربة الصوت، كل منها حية على طريقتها، وتدور حول الزاوية العلوية اليسرى أسرع فأسرع، ثم تجتمع في الشعار بارتداد خفيف ويخبو بريقها حيث يولد الشعار؛ وتتضح الشاشة خلفه بعد ضبابية. يحدد الصوت نفسه التوقيت (لا دوران الشاشة). زر **صوت البدء** في الدليل يوقفه أو يشغّله. نقاط الشعار لؤلؤية خفيفة، بلا ظل (0.74).
a7d84768|- **بنك الأصوات**: ملفات SoundFont والعينات التي تستوردها تبقى في التطبيق لكل الأغاني (+ إضافة ← SoundFont أو المُعيِّن يعرضها، مع استيراد). تعرض وحدة SoundFont إعدادها المسبق بخط كبير (‹ ›، الإعدادات المسبقة… مع بحث) ولها غلافها ونبرتها ومستواها؛ و«الاحتفاظ في البنك» يحفظ وحدة بإعداداتها. والأغنية تنسخ ما تستخدمه.
debb07de|- **صيغ آلات أخرى** (0.61): استيراد… في قائمة SoundFont يقبل ملف .sf2، أو **.sf3** (مع فك ضغط عيناته)، أو **.zip** (أو .dslibrary) لآلات **SFZ** أو **DecentSampler** مع عيناتها — تصبح كل منها إعدادًا مسبقًا لـ SoundFont واحد في البنك: تُحفظ مناطق المفاتيح والسرعة، والنوتات الأساسية، والضبط، ومستوى الصوت، والتوزيع، والحلقات، وغلاف مستوى الصوت (لا المرشحات ولا التضمين ولا مشغلات التحرير ولا مفاتيح التبديل؛ ومن العينات المتناوبة، الأولى فقط).
6df584d1|- **المُعيِّن**: + إضافة ← المُعيِّن يأخذ عينة من البنك، أو أي ملف صوتي (WAV، MP3، FLAC، OGG…)، أو مسارًا عند مؤشر التشغيل. في SAMPLE، اسحب S وE للاحتفاظ بلحظة منه، وL لتكراره في حلقة؛ تسوية المستوى، إيجاد النوتة (ضبط ROOT)، عكس، تلاشٍ، شرائح (عند الضربات أو متساوية، واحدة لكل مفتاح)، مرة واحدة أو ما دام مضغوطًا، بطبقته الخاصة أو بطبقة المفاتيح.
3f572e80|- **آلة الإيقاع**: + إضافة ← آلة الإيقاع. PADS: ‏16 لوحة (انقر إحداها لسماعها وتحريرها)، كل منها طبلة مُركَّبة (طبل جهير، سنير، تصفيق، صنج هاي هات، طبول توم، حافة، جرس بقر، صنج، كلافي، زاب، ضجيج، قطرة ماء، شيكر) أو عينة (البنك، مسار، أي ملف صوتي)، مع الضبط والخفوت والمستوى والتوزيع؛ PAD: النبرة، الطقة، الدفع، مجموعة الكتم (الهاي هات المغلق يقطع المفتوح)، العكس، بداية العينة ونهايتها؛ KIT: Boom، Punch، Synthwave، Bossa (طبل جهير لبّادي، ضرب على الحافة، فرشاة، شيكر، سوردو، أغوغو، مثلث، بانديرو؛ قليل من السوينغ)، Aero (طبل جهير مستدير، طقة، قطرات ماء، فقاعة، زجاج، أجراس، لمعان)، Crushed، Lo-fi، Trap، Techno. STEPS: شبكة اللوحات فوق كتلة القناة (+ مازورة واحدة تنشئ واحدة): انقر خطوة لتشغيلها أو إيقافها، واضغط عليها مطولًا لتحريرها — السرعة، الاحتمال، التكرار السريع (الضربة تتكرر داخل الخطوة مع تغيّر طبقتها وسرعتها)، الشبكة (1/8، 1/16، 1/32، ثلاثيات)، السوينغ، ملء لوحة (كل خطوة، الضربات الضعيفة، الضربات…). الخطوات نوتات عادية: يعرضها المتتبِّع وبيانو رول أيضًا. ويمكن لخطوة أن تعزف لوحتها **معكوسة** (REVERSE؛ المفاتيح الأعلى من اللوحات بأوكتاف وثالثة، 52–67، تعزفها معكوسة).
2278eb03|- **الإيقاعات المقطّعة**: KIT ← تقطيع إيقاع… — حلقة (من البنك، أو من مسار عند مؤشر التشغيل، أو من أي ملف صوتي) تُقطَّع عند ضرباتها أو إلى 8 أو 16 شريحة متساوية على اللوحات (يقطع بعضها بعضًا)، وتُضبط لتدوم مازورة أو مازورتين أو أربعًا بإيقاع الأغنية، ويُكتب ترتيبها الأصلي في كتلة جديدة، جاهزة لإعادة الترتيب والتكرار والعكس.
83a59278|- **Stutter** (+ إضافة ← تقطيع وتشويش): تكرار إيقاعي — كل نبضة، كل نبضتين، كل مازورة…، من WHERE ولمدة HOW LONG، تُلتقط شريحة من GRID (من 1/4 إلى 1/64، ثلاثيات) وتُكرَّر، ويزداد FADE وPITCH مع كل تكرار، ومعكوسًا إن طُلب، مع CHANCE تُحسم بالطريقة نفسها كل مرة. **Crusher**: دفع نحو شكل (ناعم، حاد، طيّ، تقويم)، ومعدل العينات، والبتات، والنبرة، والخرج. يعمل كلاهما أيضًا على المسارات والقنوات المجمّعة والماستر، على إيقاع الأغنية.
56ed95eb|- **Synthwave** (0.62): + إضافة ← **مُركِّب FM** (مُشغّلان: RATIO، DEPTH، DEPTH DECAY، DEPTH HOLD، FEEDBACK — بيانوهات كهربائية، أجراس، باص)، ومذبذبات حتى 7 أصوات متطابقة (منشار فائق)؛ والمؤثران **Chorus** (أوضاع I وII وI+II أو حر) و**Pump** (ينخفض المستوى عند كل نبضة أو 1/8 أو 1/2 أو مازورة ويعود على منحنى: ضخ السلسلة الجانبية على إيقاع الأغنية).
76ff0a08|- **وحدات أعمق، بلا إعدادات مسبقة** (0.65): الأصوات تُبنى ولا تُنتقى — + إضافة لا يعرض إلا الوحدات. **الوتر المنقور** (Karplus–Strong): BRIGHTNESS (من اللبّاد إلى الريشة)، RING (ثوانٍ حتى الخفوت عند دو الوسطى؛ النوتات المنخفضة ترن أطول)، POSITION (قرب الفرس رفيع، وفي الوسط مستدير)؛ مع الغلاف والمرشح وLFO والتضمين المتاحة لأي وحدة — غيتارات، هارب، كوتو، باص، أجراس منقورة. لكل وحدة مذبذب وFM ووتر وضع مرشح **FORMANT** (ثلاثة رنينات للحروف الصوتية: يصبح شريط القطع VOWEL، u o a e i، ويتحرك مع غلاف المرشح وLFO والتضمين — باص يتكلم، جوقات، مسح الحروف الصوتية) و**DRIVE** (تشبّع بعد المرشح).
b02c1284|- **الإعدادات على صفحات** (1.5.3): أولًا إعدادات الاستوديو نفسه، ثم الشاشة، واللغة (English، Português، Español، 日本語)، والصوت، والتشخيص. الزر ذو القيم المتعددة يفتح قائمة صغيرة بها.
b156528d|- **تشغيل ثابت** (1.5.2): يبدأ الخرج بالمخزن المؤقت الذي يحتاجه هذا الهاتف ويتذكره، فلا يطقطق التشغيل ولا الاستئناف؛ ومحدِّد الماستر يخفض القمم قبل وصولها، فلا يحدث تشوّه؛ وتهبط المقاييس إلى الصفر عند التوقف. إن ظل الهاتف يطقطق: الترس ← **خرج ثابت**.
a2492671|- **من حافة إلى حافة** (1.5.1): في الوضع الأفقي تأخذ النافذة الشاشة كلها ولا تنزلق صفوف أزرارها أبدًا (على الشاشة الضيقة تُرسم أصغر قليلًا). في Kadavra وLambda لكل موضع زمنه الخاص ولا يوجد M. في قناة Sapphire تظهر لوحة المفاتيح ما دامت آلة أو مولّد الأربيجيو مفتوحًا.
510906e3|- **النافذة مرتّبة** (1.5.0): في الوضع الأفقي تقع الحالة بجوار الشعار ويمتد المازج بكامل الارتفاع على اليمين. زر استيراد في Kadavra يصبح إخراج بعد أن يحصل المسار على صوته. في Sapphire تُفتح القناة بصف واحد مضغوط (قائمة، اسم، راسم موجتها، إغلاق) — ومستوى صوتها وتوزيعها في المازج؛ وصف الماستر أعلى المازج. حين يكون المتتبِّع من اليسار إلى اليمين يكون زر الشبكة في زاويته. للماستر محدِّد: المزج المرتفع يُخفَض بدل أن يتشوّه.
b7b672c3|- **النافذة الأفقية** (1.4.0): في الوضع الأفقي يصبح التطبيق نافذة واحدة — المازج على جانبه الأيمن، ولوحة مفاتيح القناة في الأسفل؛ ⚙ ← الجزر للأعمدة القديمة. ⚙ ← اللغة: Português، Español. الانزلاقات: النقطة هي حيث يصل الانزلاق (جانبيًا وإلى الأعلى أو الأسفل)؛ إصبعان جانبيًا: بداية الاهتزاز.
99d5d6ca|- **الانزلاقات** (1.3.0): في بيانو رول، انزلاق على نوتة، ثم ∿ لتشكيله — اسحبه واسحب نقطته، وقرّب إصبعيك للاهتزاز؛ واضغط مطولًا على نوتة ثانية للوصل. نقرتان سريعتان تحذفان النوتة (عام ← النوتات). ملء الشاشة: ⚙ ← شريط الحالة.
5e3e23f4|- **وحدة واحدة في كل مرة** (1.2.0): في قناة Sapphire انقر اسم وحدة لفتحها فوق الاستوديو كله؛ و˅ في رأسها (1.3.0) يعيد الباقي. LFO 1 تحت ENVELOPE، وLFO 2 تحت FILTER. انقر نوتة لأزرارها؛ واضغط مطولًا على مكان فارغ لتحديد موضع اللصق. تُرسم الأتمتة مع تفعيل ✎. **الوضع الأفقي** في ⚙.
955e26ec|- **استوديوهات مستقلة** (1.1.0): كل استوديو يشغّل ويصدّر بنفسه. **⚙** في كل استوديو: التصدير، والاستماع أثناء السحب، وإعدادات التطبيق، والتشخيص. **معالجة** تضع النتيجة في مكانها؛ و**معاينة** تشغّلها. **ماذا تفعل** خلف ?. في Sapphire تكون لوحة مفاتيح القناة المفتوحة في الأسفل، مكان المازج.
071af147|- **Kadavra 1.0** (1.0.0): أول إصدار مكتمل — كل ما سبق، مجتمعًا.
f5336e78|- **المؤثرات** (0.99.5): **EQ ديناميكي** (+ إضافة ← EQ)، و**تأخير شريطي** و**Convolver** (+ إضافة ← الفضاء)، وغرف Wagner: Studio وSpring وVast. الـ Convolver أثقل المؤثرات: على هاتف أبطأ اجعل LENGTH قصيرًا.
5210faa2|- **أصوات أكثر** (0.99.4): اثنا عشر إعدادًا مسبقًا جديدًا للآلات (‹ › على آلة متعددة الطبقات)، ومجموعات الإيقاع Lo-fi وTrap وTechno، وVARIATION على SoundFont (كل نوتة مختلفة قليلًا، لتبدو النوتات المكررة معزوفة فعلًا).
5ea2835e|- **أدوات المزج** (0.99.3): **متعدد النطاقات** و**مزيل الصفير** و**العابر** في + إضافة ← المستوى. يمكن لـ **ضاغط** أو **بوابة** على قناة أن يستمع إلى قناة أخرى: انقر **المفتاح: ذاتي** على إطاره للاختيار (الطبل الجهير يخفض الباص). في بيانو رول، ⋯ ← **تعديلات أكثر…**: تكميم (كامل أو بالنصف)، سوينغ، أنسنة، تصاعد، السرعات، عكس زمني، قلب الطبقات، عزف متتابع.
662170e1|- **لوحة المفاتيح وTalkBack** (0.99.2): مع TalkBack، يُنطق اسم كل مفتاح من لوحة مفاتيح القناة عندما يجده إصبعك؛ والنقر المزدوج يعزفه.
76b312c2|- **زمن انتقال منخفض** (0.99.1): ما تعزفه يُسمع أسرع — المخزن المؤقت للخرج صغير بقدر ما يسمح الهاتف. إن طقطق التشغيل على هاتفك، فعّل **خرج ثابت** (أزرار الدليل): مخزن أكبر، وتأخير أكثر قليلًا.
24a56641|- **الأغاني كملفات .kdv** (0.99): Sapphire ← **المشاريع** يحفظ كل أغنية كملف .kdv في **Documents/Kadavra/Projects** (اسمح بذلك مرة): مجلدات، حفظ، فتح، إعادة تسمية، لون، نقل، تكرار، حذف؛ **استيراد** أغانٍ أو مجلد منها؛ **تصدير** بعضها أو كلها، مع الصوت بداخلها أو بدونه. عند الفتح تجد الأغنية أصواتها في التطبيق أو مجلدات العينات أو الهاتف. **مجلدات العينات** (عام ← بنك العينات…): أي مجلدات في الهاتف فيها أصوات، بالعدد الذي تريده.
716f0eec|- **الميكروفون والحلقة** (0.98): أيقونة **الميكروفون** بجوار التسجيل تسجّل في الموضع المحدد؛ وأيقونة **الإشارة** في الشريط تتيح لك سماعه. **حلقة** تعود إلى البداية عند انتهاء آخر مازورة.
9a34b39e|- **فيديو الحقل** (0.97، Lambda): تصدير… ← **فيديو الحقل** يصنع ملف MP4 للحقل — الحقل يتحرك، والنقطة التي يقرؤها صوته، وذلك الصوت.
fc160249|- **Console Bank 3** (0.96): لدى Kadavra Console ست عائلات خاصة جديدة — **Experimental** و**Breakcore** و**Hyperpop** و**Dreamcore** و**عصر أجهزة الألعاب** و**الحنين** — ومجموعات **Breakcore** و**Hyperpop** و**Chip** و**Lo-fi**. الأغاني المصنوعة سابقًا تحتفظ بالبنك الذي صُنعت به.
28ad6150|- **لوحة التصدير، توازن الماستر** (0.95): **تصدير…** في Kadavra وLambda يسأل ماذا، وأين (الهاتف، Sapphire، بنك عينات)، والنطاق، والجودة، ثم **صدّر الآن**. في M، يوازن **M PAN** مزج الاستوديو بين اليسار واليمين (Sapphire: MASTER PAN في مازجه). عام ← **رؤوس القنوات**: الكسب والتوزيع ومستوى الصوت معروضة في رؤوس المتتبِّع.
933dfba1|- **Wavetable** و**Granular** (0.94): + إضافة ← **Wavetable** — حتى ثمانية إطارات، كل منها دورة مرسومة بالإصبع أو بأعمدة توافقياتها (تركيب جمعي)؛ و**POSITION** ينتقل بينها تدريجيًا (MOD ← عرض النبضة يحرّكه)؛ الشكل…، تنعيم، مرسوم ↔ توافقيات، + إطار. + إضافة ← **Granular** — عينة على شكل حبيبات: GRAIN POS (الخط على الموجة)، GRAIN SIZE، DENSITY، SPRAY، SCAN (عند 0 يتجمد)، PITCH RAND، WIDTH؛ وMOD ← بداية العينة يحرّك موضع الحبيبات.
cbe00748|- **Field** و**Biology** (0.93، Lambda): يحوّل Field بذرة إلى حقل رياضي يظهر في لوحته ويُسمع بصوت **توافقي** أو صوت **مجموعة** — **حر** (ينزلق طوال مدته) أو **على الإيقاع** (BARS، وSTEP يقرؤه ويضربه على الشبكة). ويُنمّي Biology كائنًا صوتيًا فوق المسار المحدد: حبيبات وكائنات رنّانة وأصداء تستمع إليه، من شدة AT START إلى شدة AT END على طول CURVE.
7df51e75|- **المشاريع** (0.92): أغاني Sapphire تعيش في مجلدات على الهاتف (Kadavra/Projects): **حفظ** (في مجلدها؛ وتُحفظ تلقائيًا بعد ثوانٍ من كل تغيير)، **حفظ كأغنية جديدة…**، **فتح**، **إعادة تسمية** (والمجلد أيضًا)، **اللون**، **+ أغنية جديدة**. يمكن أن تصل مقاطع الصوت إلى عشرين دقيقة: وما زاد على دقيقتين يُقرأ من التخزين أثناء التشغيل.
f68650c0|- **مازج Sapphire** (0.91): حتى 64 قناة في الأسفل ما دام Sapphire مفتوحًا — كل منها مضاءة بمستواها، مع **M** و**S**؛ سبع في كل مرة، والباقي ينزلق تحت الماستر. اضغط مطولًا على شريط: **كتم الكل** أو **إعادة ضبط**. العمود على اليمين هو مستوى صوت القناة المحددة (أو الماستر عند اختيار M)؛ و**الكسب · التوزيع · مستوى الصوت** يفتح أشرطة التمرير الخاصة به. يُبدَّل بين الاستوديوهات بالأزرار تحت الرأس (KADAVRA، SAPPHIRE، LAMBDA).
8b0f0a2c|- **ثلاثة استوديوهات** (0.90): الرأس ثابت — Kadavra وSapphire وLambda — والنقر يفتح أحدها حيث تُرك. لكل منها مواضعه السبعة: **1–7** في المازج (النقر يفتح موضعًا؛ والفارغة أغمق) و**M**، مزج الاستوديو بماستره الخاص. **تصدير…** في Kadavra وLambda يرسل هذا الصوت أو المزج أو كل الأصوات إلى الهاتف، أو إلى Sapphire (قناة صوت جديدة)، أو إلى بنك عينات. وSapphire يحفظ المشاريع.
5fd0dd58|- **عام** (0.89): ⚙ بجوار المتتبِّع — إيقاع الأغنية، والميزان، والصفوف لكل نبضة، والسلّم؛ **تصدير…** (مزج الأغنية، أو كل قناة، أو MIDI؛ المازورات؛ إلى مجلد في الهاتف أو إلى Kadavra أو إلى بنك عينات؛ WAV ‏16 أو 24 أو 32 بت عشري)، **استيراد…**، **بنوك العينات…**. القنوات الجديدة تأتي من **+** بعد آخر قناة ومن **+** في السطر الذي يلي القناة المحددة. وسحب كتلة أو مجموعة أو نوتة إلى حافة يجرّ العرض معها.
6c00903e|- **بنوك العينات** (0.89): مجلدات أصوات على الهاتف، داخل مجلد Kadavra يُختار مرة واحدة. لكل منها اسم (اسم مجلده: إعادة تسميته تعيد تسمية المجلد) ولون. + صوت في قناة الصوت: **استيراد صوت** (مباشرة)، **استيراد إلى بنك العينات**، **استيراد من بنك العينات** (جديد يجلب ملفًا ويحفظه هناك).
bd2a8b21|- **الحركة** (0.88؛ أُزيل قسمها في 1.1.0 — الأصوات تحتفظ بحركاتها، وMOD يحرّك المعاملات): لقسم **MOTION** في طبقة مذبذب أو FM أو وتر تبويب لكل معامل — VOL وCUT وRES وPITCH وPAN وPW وRESO — لكل منها **غلاف** (تأخير، هجوم، ثبات، خفوت، استدامة، تحرير، مقدار بوحدات المعامل) و**LFO** (الشكل — جيبي، مثلث، منشاري، مربع، عشوائي، انجراف، منحدر — السرعة أو الإيقاع، التأخير، الهجوم، المقدار، شامل: كل النوتات على LFO واحد، أو لكل نوتة LFO خاص). يرسم الرسم البياني حركته؛ وتشير • إلى التبويبات المتحركة. SOURCE ← **+ موجة** يضع حتى ثلاث موجات إضافية تحت الطبقة (الشكل، الفاصل، الضبط الدقيق، المستوى)، كلها تحت أغلفتها ومرشحها. FILTER ← **مُرنِّن**: مرشح مشطي مضبوط على النوتة (النسبة، أنصاف الأصوات، الرنين، التخميد). ولرأس الصوت **+ طبقة** لطبقة بتركيبها الخاص.
28140fa5|- **قنوات الصوت**: + قناة ← قناة صوت (أو + إضافة في قناة فارغة ← قناة صوت). مقاطعها صوت لا نوتات: **● تسجيل** يسجّل الميكروفون من مؤشر التشغيل أثناء تشغيل الأغنية (استخدم سماعات الرأس)، أو اجلب صوتًا من البنك أو من مسار Kadavra أو من أي ملف (استيراد…)؛ وفي المتتبِّع يقدّم المكان الفارغ في القناة + صوت هنا. يتحرك المقطع ويتغير حجمه مثل الكتلة. في شاشة القناة: GAIN وPITCH وMODE — **شريط** (سرعته الخاصة؛ والطبقة تغيّرها) أو **مط** (ممدود على المقطع: يتبع الإيقاع والشبكة، والطبقة مستقلة؛ FIT على 1–16 مازورة)، وLENGTH مدته، وSTART موضعه في الملف، والتلاشي، وREVERSE، وLOOP. المؤثرات والأتمتة كما في أي قناة.
5e82ebb9|- **تكرار سريع على أي نوتة**: RATCHET وROLL PITCH وROLL VELOCITY في صفحة NOTE (وفي خطوة شبكة الإيقاع).
5ddf729e|- **ماذا تفعل** (خلف ?) يعرض أشياء يمكن فعلها («مدّ صوت»، «تنظيف ضجيج»، «صنع صوت ممتد»، «كتابة أغنية») ويفتح الاستوديو والوحدة اللذين يفعلانها.
22e721ff|- **معالجة** تطبّق الوحدة على المسار (أو نطاق منه) وتضع النتيجة في مكانها (التراجع يعيدها)؛ و**معاينة** تشغّل جزءًا قصيرًا.
7ff308cb|- **الاستيراد/التصدير**: WAV أو FLAC أو Opus؛ ومعدل العينات والتنعيم الرقمي والأحادي والوسوم والإتقان في **الخيارات**؛ وكل تصدير يُقاس ويُعاد قراءته للتحقق.
c892db9c|- **كل موضع مستقل**: في Kadavra وLambda يُسمع كل موضع ويُرى على زمنه الخاص (1.5.1: لا يوجد M)؛ والمقاييس في **المقاييس**.
e9a1d0a5|- **الخصوصية**: لا يتصل Kadavra بالإنترنت ولا يجمع أي شيء؛ والمشاريع والتسجيلات تبقى على الهاتف.
0ae3a4da|## Mouton
c3184fc5|تمديد زمني طيفي: Extreme (سحب ناعمة، حتى 100 ضعف) أو Vocoder (الحفاظ على الهجمات، التجميد، التلطيخ، الطبقة).
3144e2be|### تمديد زمني
15ff8b0d|الوضع، وكم يطول الصوت، و(Extreme) نافذته وبذرته أو (Vocoder) الطبقة.
8f4e9c9b|### مُركِّب صوتي
9bd4e913|تحليل المُركِّب الصوتي (حجم FFT، التداخل، النافذة)، والتلطيخ، والتجميد الطيفي.
b1c5c1c1|### شرائح (متقدم)
b604dee9|يقطّع الدخل إلى شرائح ويعيد ترتيبها قبل أن تعالجه هذه الوحدة (مرحلة تمهيدية).
4b262dc1|### عناصر التحكم
fbe8b9fe|- **الهجمات**: Vocoder: تبقى الهجمات كما هي بدل أن يلطّخها التمديد.
106a7694|- **المعامل**: عدد الشرائح التي يُقطَّع إليها الدخل قبل المعالجة (من 2 إلى 512)؛ ويُعاد ترتيبها عشوائيًا (حسب البذرة).
47358db3|- **FFT**: حجم تحليل Vocoder: الأكبر = طبقة أدق وخلفيات أنعم؛ الأصغر = توقيت أوضح. Auto: حسب معدل العينات.
"""

    private const val MANUAL_AR_2 = """
00fe1d85|- **تجميد**: Vocoder: يثبّت الصوت عند «تجميد عند» لهذه المدة (0 = بلا تجميد)؛ والباقي يُشغَّل ممدودًا.
d01c4911|- **تجميد عند**: موضع التجميد الطيفي: 0 = بداية المادة، 1 = نهايتها.
7dbf3732|- **الوضع**: Extreme: ‏Paulstretch (سحب ناعمة، بأي طول). Vocoder: مُركِّب صوتي طوري يحافظ على الهجمات، مع التجميد والتلطيخ والطبقة.
06e708cd|- **التداخل**: تداخل Vocoder: ‏8× أنعم في التمديدات الطويلة، و4× أخف.
9a6c82a8|- **طبقة الصوت**: Vocoder: يرفع الطبقة أو يخفضها بأنصاف الأصوات مع الحفاظ على المدة.
c44bf98c|- **البذرة**: البذرة العشوائية: البذرة نفسها مع الإعدادات نفسها تعطي دائمًا النتيجة نفسها؛ غيّرها لتنويع جديد.
d45965fc|- **الشكل**: نافذة Vocoder: ‏Hann (الافتراضية) أو Blackman-Harris (فصل أنظف للتوافقيات المتقاربة).
d80cecf0|- **شرائح**: يشغّل مرحلة التقطيع التمهيدية أو يوقفها. عند الإيقاف: تعالج الوحدة الدخل كما هو.
d118e6c9|- **تلطيخ**: Vocoder: يلطّخ الطيف عبر الزمن؛ الأعلى = أكثر ضبابية وطيفية.
f647d032|- **تمديد زمني**: معامل الطول، من 1x إلى 100x. ‏8x تحوّل 10 ثوانٍ إلى 80. الطبقة لا تتغير؛ والهجمات تذوب في النسيج.
9fcbded2|- **التنوّع**: مدى اختلاف أطوال الشرائح: 0 = شرائح متساوية، 1 = تختلف الأطوال حتى ±90%.
2d4867b0|- **النافذة**: نافذة التحليل، من 0.05 إلى 1 ثانية. النوافذ القصيرة تحفظ الإيقاع أكثر لكنها تبدو محبّبة؛ والطويلة تعطي أصواتًا ممتدة ناعمة وضبابية.
5dc71550|## Safo
e7c359db|تركيب حبيبي متقدم: آلاف الحبيبات الصغيرة تُقرأ من مسار أو من الميكروفون، دون اتصال (معالجة) أو مباشرة (مباشر).
efc2075b|### التحبيب
5d73b5f2|الحبيبات نفسها: حجمها، وكم منها في الثانية، ومدى تبعثرها في الزمن والمكان والطبقة.
9f9d6be7|### شكل الموجة
7ae1b479|من أين تُقرأ الحبيبات في المصدر: منطقة الحلقة، وسرعة تشغيلها، ووضع القراءة، وطول الخرج.
c1f6a965|### غلاف (متقدم)
4ac5e508|شكل غلاف كل حبيبة: كيف تظهر وتتلاشى.
72f37989|### التأثيرات (متقدم)
e0d88d00|مؤثرات بعد الحبيبات: مؤثرات السحر، والصدى، والتجميد.
b43f6b5d|### الشكل (متقدم)
e035d2de|كل حبيبة: مرشحها الخاص، ومستوى عشوائي، ومواضع ملتصقة بنقاط محددة، واحتمال أن تُعزف.
cf1a1db5|### تعديل (متقدم)
5ad0ae27|LFO وغلاف على امتداد الطول، كل منهما يحرّك الموضع أو الطبقة أو الحجم أو الكثافة أو التوزيع أو المرشح.
06d8fdfd|### طبقة
380aae55|مصدر ثانٍ ممزوج (مسار آخر)، وإعدادات Safo المسبقة: اختيار، حفظ، حذف.
e9531dfd|### عزف
2767b25f|عناصر تحكم كبيرة للعزف المباشر: لوحة (أفقيًا: موضع القراءة، عموديًا: الطبقة) وتجميد.
f57ef487|### الدخل (متقدم)
919d3d86|مباشرة من الميكروفون: طول النافذة المحبَّبة، وكم تنتهي قبل أحدث صوت.
c94e34a8|- **المقدار**: مقدار تطبيق مؤثر السحر، من 0 إلى 1.
6455612a|- **رجوع**: الميكروفون: كم تنتهي النافذة قبل أحدث صوت، من 0 إلى 600 ثانية؛ ما هو أقدم من دقيقة يحتاج إلى تسجيل.
319d1913|- **الاحتمال**: احتمال أن تُعزف كل حبيبة: الأقل = نسيج أكثر تفرقًا وتقطّعًا.
fa695b61|- **انتشار القطع**: يُزاح تردد مرشح كل حبيبة عشوائيًا حتى هذا العدد من الأوكتافات: سحابة متلألئة ومتنوعة.
6598e4b5|- **تردد القطع**: تردد مرشح الحبيبات.
cede8f83|- **الاضمحلال**: تلاشٍ أُسّي على امتداد كل حبيبة: 0 = لا شيء، 1 = قوي (حبيبات إيقاعية).
b216b330|- **حذف**: يحذف أحد إعداداتك المسبقة.
23f20213|- **الكثافة**: عدد الحبيبات التي تبدأ في الثانية، من 1 إلى 500 هرتز. القيم المنخفضة تعطي طقطقات أو نوتات منفصلة، والعالية سحابة متصلة.
fbf12d48|- **الانحراف**: تأخير عشوائي لبداية كل حبيبة (من 0 إلى 1 من الزمن بين الحبيبات): 0 = نبض منتظم، 1 = مبعثر.
876e7dea|- **النهاية**: نهاية منطقة الحلقة في المصدر (الزمن).
b70d2c3c|- **غلاف**: الغلاف الداخلي لكل حبيبة: ‏Hann (ناعم)، مثلث، Gauss (ناعم وضيق) أو مستطيل (حواف حادة، طقطقة).
4c5c4f8c|- **دورات الغلاف**: كم مرة يتكرر الغلاف داخل الحبيبة الواحدة: دورات أكثر = ارتعاش داخل الحبيبة.
cd538a33|- **عمق الغلاف**: كم (وفي أي اتجاه) يحرّك الغلاف هدفه (0 = إيقاف).
4e2025ce|- **طور الغلاف**: أين يبدأ غلاف الحبيبة داخل دورته (من 0 إلى 1).
2577f02c|- **شكل الغلاف**: شكل الغلاف: صاعد، أو هابط، أو صاعد ثم هابط.
2b438e17|- **الغلاف إلى**: ما يحرّكه الغلاف الممتد على الطول كله (ويتكرر في الوضع المباشر).
67e0afe5|- **المرشّح**: تمر كل حبيبة عبر مرشحها الخاص: تمرير منخفض (أدكن)، تمرير عالٍ (أرق) أو تمرير نطاق (نطاق ذو طبقة).
0537e2c5|- **التركيز**: وضع PROB: مدى تركّز الحبيبات على أعلى الأجزاء صوتًا (تُختار المواضع بنسبة المستوى^(3 x التركيز)).
1ba1a1fd|- **تجميد**: مباشر: يثبّت الصدى والمادة الحاليين أثناء العزف.
7c676c70|- **تجميد عند**: دون اتصال: يجمّد الصدى عند هذه النسبة من النتيجة ثم يتركه يرن ('off' = أبدًا).
682ac787|- **غليساندو**: انزلاق الطبقة عبر كل حبيبة، بأنصاف الأصوات من بدايتها إلى نهايتها.
a74b94ad|- **حبيبات**: نمط إيقاعي: اعزف هذا العدد من الحبيبات ثم تخطَّ SILENCE حبيبة.
ecda96f5|- **حجم الحبيبة**: طول كل حبيبة، من 5 ملّي ثانية إلى ثانية. الحبيبات القصيرة تطنّ وتطمس الطبقة؛ والطويلة تُبقي المصدر معروفًا.
07dd5742|- **ارتجاف**: تذبذب سريع وعشوائي في طبقة كل حبيبة، حتى ± هذا العدد من أنصاف الأصوات.
4104916c|- **طبقة**: مصدر ثانٍ للمعالجة/المعاينة: مسار آخر فيه صوت، يُمزج عبر مزج الطبقات.
a3e1e28a|- **مزج الطبقات**: مصدر ثانٍ ممزوج (طبقة: مسار آخر)، ببذرته الخاصة (معالجة/معاينة).
4c79ae96|- **طبقة صوت الطبقة**: طبقة المصدر الثاني، تُضاف إلى طبقة الصوت.
1a3ca691|- **الطول**: طول النتيجة دون اتصال بالثواني (معالجة ومعاينة).
b31674d3|- **عمق LFO**: كم يحرّك LFO هدفه (0 = إيقاف). يُطبَّق عند بدء كل حبيبة: لا طقطقة أبدًا.
fedca71c|- **سرعة LFO**: مدى سرعة حركة LFO.
5293fc32|- **LFO إلى**: ما يحرّكه LFO: موضع القراءة، الطبقة، حجم الحبيبة، الكثافة، التوزيع أو مرشح الحبيبة.
ba839998|- **موجة LFO**: موجة LFO: جيبية، مثلثة أو مستوى عشوائي لكل دورة.
94c10732|- **حلقة**: وضع السحابة: ما يحدث عند حواف الحلقة: العودة إلى البداية، ذهاب وإياب، أو ذهاب وإياب مع قراءة الحبيبات معكوسة في طريق العودة.
d89d58d3|- **انتشار المستوى**: يُخفَّض مستوى كل حبيبة عشوائيًا حتى هذا القدر: سحب غير منتظمة وطبيعية.
5fe545c3|- **سحر**: مؤثر على الحبيبات: كورس، ارتعاش، توسيع Haas، تأخير طوري أو اهتزاز.
4833673b|- **التوزيع الستيريو**: موضع يسار/يمين عشوائي لكل حبيبة: 0 = في الوسط، 1 = منتشر تمامًا.
e27805d5|- **طبقة الصوت**: نقل كل حبيبة بأنصاف الأصوات، بإعادة أخذ العينات.
83c8cd48|- **إعداد مسبق**: نقاط انطلاق (سحابة، لمعان، مطر، تقطّع، خلفية مجمّدة…) والإعدادات التي حفظتها؛ تبقى الحلقة والطول كما هما.
5b1573a2|- **محاذاة**: تلتصق مواضع القراءة بهذا العدد من النقاط في الحلقة (0 = في أي مكان): حبيبات إيقاعية متكررة.
ffda2483|- **منحدر**: يُميل غلاف الحبيبة: سالب = هجوم سريع وتلاشٍ طويل، موجب = تضخم بطيء ونهاية سريعة.
931428d8|- **رنين**: رنين مرشح الحبيبات.
11974120|- **صدى الغرفة**: مقدار الصدى على سحابة الحبيبات، من 0 إلى 1.
9082b556|- **عكس**: احتمال أن تُقرأ الحبيبة معكوسة، من 0 إلى 1.
10124af1|- **قراءة عشوائية**: إزاحة عشوائية لموضع قراءة كل حبيبة، كنسبة من الحلقة: 0 = تتبع مؤشر التشغيل، 1 = في أي مكان من الحلقة.
e5cf9821|- **S&H**: أخذ وتثبيت: القيم العشوائية (إزاحة القراءة، التوزيع، الطبقة) لا تُسحب من جديد إلا كل N حبيبة (1 = كل حبيبة).
1c11b00f|- **حفظ**: يحفظ إعدادات Safo كإعداد مسبق لهذه الجلسة (جديد، أو بدل أحد إعداداتك).
a5035023|- **صمت**: نمط إيقاعي: حبيبات تُتخطّى بعد كل مجموعة من «حبيبات». 0 = بلا فجوات.
5b303b91|- **ناعم**: مرشح تمرير منخفض على الخرج (هرتز)؛ 'off' عند 20 كيلوهرتز. ينعّم سحب الحبيبات الخشنة أو كثيرة الطقطقة.
c03556e8|- **المصدر**: من أين تقرأ الحبيبات: CLOUD يتنقل في الحلقة بالسرعة؛ PROB يفضّل الأجزاء العالية (التركيز)؛ FIELD ينجرف محرّكًا القراءة والطبقة (TURB).
eb87938f|- **السرعة**: وضع السحابة: مدى سرعة تنقل موضع القراءة في الحلقة (1 = السرعة الأصلية، 0 = متجمّد، سالب = إلى الخلف).
b7affdb3|- **الانتشار**: إزاحة ثابتة وعشوائية في طبقة كل حبيبة، حتى ± هذا العدد من أنصاف الأصوات (سحابة تشبه الأكورد).
7be466e0|- **البداية**: بداية منطقة الحلقة في المصدر (الزمن).
a376673f|- **TURB**: وضع FIELD: سرعة واضطراب النقطة التي تقود موضع القراءة والطبقة.
4a33a9af|- **النافذة**: الميكروفون: طول الصوت الذي تقرؤه الحبيبات، من 2 إلى 120 ثانية. ما يزيد على دقيقة يحتاج إلى تسجيل جارٍ.
593fa5c0|## Charon
ea638533|معادل بارامتري: ثمانية نطاقات (أجراس، رفوف، مرشحات تمرير، حذف نطاق ضيق، إمالة) مرسومة كمنحنى، مع محلِّل وM/S وL/R.
f3795102|### نطاق
080b6e97|النطاق المفتوح: التشغيل، والنوع، والتردد، والكسب، وQ، والميل، والجانب، والمنفرد. اسحب نقطته على المنحنى.
ad331ffd|### المعادل
bb22e283|المعادل كله: وضع الستيريو، والخرج، ومقارنة A/B، والإعدادات المسبقة، والمحلِّل، وإعادة الضبط.
3ea65873|- **A/B**: يبدّل بين إعدادين، A وB، للمقارنة؛ ويُحتفظ بالذي لا يُسمع.
d08e5e36|- **المحلِّل**: الطيف خلف المنحنى: المسار عند مؤشر التشغيل قبل Charon، أو بعده، أو كلاهما، أو إيقاف.
7ea7f920|- **جرس**: جرس (قمة): يرفع أو يخفض منطقة حول تردده.
b888567c|- **تعزيز**: تعزيز (+) أو خفض (−) النطاق 1، ‏±24 ديسيبل: الأجراس والرفوف والإمالة. مرشحات التمرير وحذف النطاق الضيق ليس لها ذلك.
130ed3fc|- **BP**: تمرير نطاق: يُبقي منطقة حول تردده فقط.
58b4c046|- **نسخ**: ينسخ الإعداد المسموع إلى الآخر (A إلى B، أو B إلى A).
c1ce2ef9|- **التردد**: تردد النطاق 1، من 20 هرتز إلى 20 كيلوهرتز: مركز الجرس أو حذف النطاق أو تمرير النطاق؛ نقطة انعطاف الرف أو مرشح التمرير.
eb6e7153|- **HI**: رف عالٍ: يرفع أو يخفض كل ما فوق تردده.
ac8019b3|- **تمرير عالٍ**: تمرير عالٍ: يزيل ما تحت تردده (من 12 إلى 48 ديسيبل لكل أوكتاف).
0024387f|- **LO**: رف منخفض: يرفع أو يخفض كل ما تحت تردده.
fcb3ef9b|- **تمرير منخفض**: تمرير منخفض: يزيل ما فوق تردده (من 12 إلى 48 ديسيبل لكل أوكتاف).
1b200a7a|- **الوضع**: ستيريو: كل نطاق على القناتين. يسار/يمين: نطاقات لكل قناة. Mid/Side: نطاقات على الوسط (L+R) أو الجانبين (L−R).
06c0cb80|- **حذف نطاق ضيق**: يزيل منطقة ضيقة (طنين، صفير، رنين).
fda7999e|- **يعمل**: النطاق 1 يعمل أو متوقف؛ عند الإيقاف لا يفعل شيئًا (وتُحفظ إعداداته).
3b674b71|- **الخرج**: المستوى بعد النطاقات، ‏±24 ديسيبل: لمطابقة العلوّ قبل وبعد (A/B بالأذن، لا بمستوى الصوت).
6ac9b22a|- **PK**: جرس (قمة): يرفع أو يخفض منطقة حول تردده.
54889451|- **إعداد مسبق**: نقاط انطلاق (صوت بشري، قطع المنخفض، هواء، حذف الطنين، M/S…) والإعدادات التي حفظتها.
4324a72f|- **Q**: عرض النطاق 1، من 0.1 إلى 18: منخفض = عريض ولطيف، مرتفع = ضيق (أجراس، حذف نطاق)؛ لمرشحات التمرير فوق 0.71 تظهر قمة رنينية.
1270783e|- **إعادة ضبط**: كل النطاقات إلى قيمتها الافتراضية (مسطحة)، ووضع الستيريو، والخرج 0 ديسيبل.
e55dc738|- **حفظ**: يحفظ الإعداد المسموع كإعداد مسبق لهذه الجلسة (جديد، أو بدل أحد إعداداتك).
d543855b|- **جانب**: في وضع يسار/يمين أو Mid/Side: يعمل النطاق 1 على الجانبين، أو على اليسار فقط (أو mid)، أو على اليمين فقط (أو side).
9b0e5165|- **الميل**: انحدار النطاق 1 كتمرير عالٍ أو منخفض: 12 أو 24 أو 36 أو 48 ديسيبل لكل أوكتاف.
db0d9234|- **منفرد**: استمع إلى نطاق وحده (منطقته كتمرير نطاق، أو مرشح التمرير نفسه) لتعرف ما يجب قطعه. المعالجة تتجاهله.
e73de0f2|- **الإمالة**: إمالة: أكثر لمعانًا أو أدكن، بتدوير الطيف كله حول تردده.
88310cc6|- **النوع**: شكل النطاق 1: جرس، رف منخفض أو عالٍ، تمرير عالٍ أو منخفض، تمرير نطاق، حذف نطاق ضيق، أو إمالة (تُميل الطيف كله حول تردده).
12d13631|## Wagner
7d7953cc|صدى: غرف (غرفة، قاعة، لوح، حجرة، كاتدرائية، أجواء) أو التفاف مع استجابة نبضية بصيغة WAV.
cb711ddd|### الفضاء
f1048ced|الوضع، والغرفة، واضمحلالها، وحجمها، والتأخير المسبق، والانتشار، والتضمين، والعرض، والمزج.
ff1a3101|### اللون
eb8d9db3|الانعكاسات المبكرة، واضمحلال الغليظ والحاد، والتخميد، والخفض التلقائي، والتجميد، والعكس.
988f014b|### IR
96a7827a|الالتفاف: استورد استجابة نبضية بصيغة WAV، وقُصّها، أو سوِّ مستواها، أو اعكسها.
d43aa4c2|- **التخميد**: امتصاص الترددات العالية، من 0 إلى 0.95: الأعلى = جدران أدكن وأنعم.
297cc61b|- **انتشار**: انتشار الصوت المبكر، من 0 إلى 1: منخفض = أصداء متمايزة، مرتفع = غشاء ناعم.
b98bba25|- **خفض تلقائي**: يخفض الصدى ما دام الصوت الجاف عاليًا، ويدعه يتفتح في الفجوات: كلمات وهجمات أوضح.
b374f9ff|- **انعكاسات مبكرة**: الانعكاسات المبكرة مقابل الصدى المتأخر: 0 = الذيل فقط، 1 = الانعكاسات الأولى فقط (القرب، جدران الغرفة).
d71ea7fd|- **تجميد**: يثبّت الصدى كما هو بلا نهاية؛ وما يأتي بعدها لا يدخل. خلفية صوتية من أي لحظة.
28afa8a6|- **اضمحلال الحاد**: كم ترن الترددات العالية مقارنةً بزمن الاضمحلال: تحت ×1 يدكن الذيل وهو يخبو (فوق 3 كيلوهرتز)، كما في الغرف الحقيقية.
a29d4aa0|- **استيراد**: يختار ملف WAV كاستجابة نبضية (يُنسخ إلى المشروع)؛ ويتحول الوضع إلى الالتفاف.
d8a1bc3c|- **طول IR**: يستخدم هذا القدر فقط من الاستجابة النبضية (off = كلها، حتى 20 ثانية): ذيل أقصر.
16321f9f|- **IR معكوس**: يشغّل الاستجابة النبضية معكوسة: يتضخم الفضاء بدل أن يخبو.
ce385702|- **بداية IR**: يتخطى بداية الاستجابة النبضية (الصمت الذي قبلها، أو الصوت المباشر).
876cbbac|- **اضمحلال الغليظ**: كم ترن الترددات المنخفضة مقارنةً بزمن الاضمحلال: ×2 = الضعف تحت 200 هرتز (دافئ)، ×0.5 = النصف (مشدود).
4477999c|- **المزج**: التوازن بين الصوت الجاف والمعالَج، من 0 إلى 1.
d722ada8|- **تعديل**: تضمين بطيء لخطوط التأخير، من 0 إلى 1: يزيل الرنين المعدني ويضيف لمعانًا يشبه الكورس.
bc8b994d|- **الوضع**: خوارزمي (الغرف) أو التفاف: صوت فضاء أو جهاز حقيقي من استجابة نبضية بصيغة WAV.
2a40904c|- **تسوية المستوى**: يضبط الاستجابة النبضية على طاقة قياسية، حتى لا يعتمد علوّها على طريقة تسجيلها.
bc43655e|- **تأخير مسبق**: فجوة قبل بدء الصدى، من 0 إلى 250 ملّي ثانية (تفصل الصوت الجاف عن الغرفة).
d344e049|- **عكس**: صدى معكوس (المعالجة فقط): يتضخم الذيل نحو كل صوت بدل أن يتبعه.
c06ba83c|- **غرفة**: الغرفة: تأخيراتها وانعكاساتها المبكرة. اختيار غرفة يضبط أيضًا الاضمحلال والحجم والتأخير المسبق وما تقترحه من إعدادات.
b28737a7|- **RT60**: زمن الاضمحلال: الثواني اللازمة لينخفض الصدى 60 ديسيبل، من 0.1 إلى 30 ثانية.
2ad85713|- **الحجم**: حجم الغرفة، من 0.3 إلى 3: يغيّر أطوال التأخير (الأكبر = أرحب، وكثافة أصداء أبطأ).
a1f2aac5|- **الذيل**: وقت إضافي بعد الدخل ليتلاشى الصدى، من 0 إلى 30 ثانية.
2c530e2a|- **العرض**: عرض الستيريو للصدى، من 0 (أحادي) إلى 1.
0e999bf6|## Heisenberg
c8b50b95|تأخير وتشويه في وحدة واحدة: أصداء يمكن ترشيحها ونقل طبقتها مع كل تكرار، إضافة إلى التشبّع وطيّ الموجة وتقليل البتات.
50995c7c|### تأخير
9fe26897|الأصداء: الزمن (حر أو متزامن مع الإيقاع)، والارتداد لكل جانب، والمزج، والبينغ بونغ، والصدى المتعدد.
1af9ee07|### حلقة
bbe30979|ما يحدث لكل تكرار: المرشحات، والطبقة، والتشبّع، والتمايل؛ والتجميد؛ والذيل.
3ada231e|### تشويه
c81e36fa|التشويه: الشكل، والدفع، والمزج، والمستوى، ومقلّل البتات، وفرط أخذ العينات 2x/4x.
bd2639d6|- **بت**: دقة مقلّل البتات، من 1 إلى 16 بت (الأقل = أخشن).
9af4f2f3|- **BPM**: الإيقاع الذي تتبعه التأخيرات المتزامنة (إيقاع الجلسة، يُضبط عند التشغيل).
ef742271|- **الدفع**: مدى قوة دفع الإشارة نحو المنحنى، من 0 إلى 1.
94d434b2|- **دفع الارتداد**: تشبّع داخل الحلقة: كل تكرار أوسخ وأكثر استدارة قليلًا.
ede45d0a|- **ارتداد حاد**: مرشح تمرير عالٍ في حلقة الصدى (من 20 هرتز إلى 2 كيلوهرتز، 'off' عند 20 هرتز): كل تكرار يصبح أرق.
ce26c5f2|- **ارتداد غليظ**: مرشح تمرير منخفض في حلقة الصدى (من 200 هرتز إلى 20 كيلوهرتز، 'off' عند 20 كيلوهرتز): كل تكرار يصبح أدكن.
90c60836|- **الارتداد**: كم يعود من كل صدى: 0 = صدى واحد، 0.95 = ذيول طويلة جدًا.
09fad644|- **ارتداد يمين**: ارتداد الجانب الأيمن عندما يكون «ربط» متوقفًا: تكرارات تدوم أطول في جانب واحد.
a6b738fc|- **الإحساس**: مع المزامنة: مستقيم، أو منقوط (×1.5)، أو ثلاثي (×2/3).
16ef66a7|- **تجميد**: يثبّت ما في التأخير ويكرره بلا نهاية؛ ويتوقف دخول الإشارة.
4f9110bc|- **المستوى**: مستوى الخرج بعد التشويه، من -24 إلى +12 ديسيبل.
e22c0879|- **ربط**: عند التشغيل: يتكرر الجانبان بقيمة «الارتداد». عند الإيقاف: للجانب الأيمن مقداره الخاص (ارتداد يمين).
4d61c835|- **المزج**: التوازن بين الصوت الجاف والأصداء، من 0 إلى 1.
cfb0abd0|- **عمق التعديل**: يُرجح زمن التأخير حتى هذا القدر: تكرارات تشبه الكورس أو الشريط.
f71ba03c|- **سرعة التعديل**: مدى سرعة ترجيح «عمق التعديل» للزمن.
cbd78e06|- **الترتيب**: هل يأتي التشويه قبل التأخير (pre) أم بعده (post).
5574ee19|- **بينغ**: بينغ بونغ: تتناوب الأصداء بين اليسار واليمين.
91e583fd|- **الجودة**: يشغّل التشويه بضعف المعدل أو بأربعة أضعافه: يتوقف HARD وFOLD عن إنتاج تشوّه الطيّ الترددي الخشن. استهلاك أعلى قليلًا للمعالج.
c5ee89b6|- **السرعة**: تثبيت العينات في مقلّل البتات، من 1 إلى 64 (الأعلى = معدل عينات فعلي أقل).
346c8aa1|- **الشكل**: منحنى التشويه: قص ناعم، قص حاد، غير متماثل، طيّ الموجة أو تقليل البتات. لا فرط أخذ عينات بعد: الحاد والطيّ والتقليل تنتج تشوّه الطيّ الترددي.
2d4f039f|- **إزاحة**: نقل الطبقة الذي يُطبَّق من جديد مع كل تكرار، من -12 إلى +12 نصف صوت (لوالب صاعدة أو هابطة).
b6a31242|- **مزامنة**: التأخير كقيمة نوتة على إيقاع الجلسة (1/4 = نبضة واحدة). حر: الزمن بالملّي ثانية.
e2e63e62|- **الذيل**: وقت إضافي بعد الدخل لتتلاشى الأصداء، من 0 إلى 10 ثوانٍ.
36ccd732|- **الصدى المتعدد**: من 1 إلى 4 أصداء موزعة بالتساوي على الزمن، بالتناوب بين الجانبين، والأخيرة أعلى: أنماط إيقاعية.
d344d8cb|- **الزمن**: الزمن بين الأصداء، من 1 إلى 2000 ملّي ثانية.
ff74207b|## Guglielmo
acc79453|مولّد ضجيج وأصوات ممتدة (لا يحتاج إلى صوت): بنك مرشحات رنّانة، وجدار من المذبذبات الصغيرة، وفوضى وارتداد.
63c64c93|### البنك
1133c353|البنك الرنّان: يرن الضجيج على توافقيات نوتة أساسية.
a8531c1f|### جدار
b25014da|جدار من المذبذبات المنحرفة قليلًا عن الضبط حول التوافقيات.
224a6e30|### فوضى (متقدم)
40d5637c|حركة فوضوية للطبقات (Lorenz، Rössler، Hénon، اللوجستي)، ومسارات عشوائية، وحلقة ارتداد.
0825730f|### ضربة
007cc859|أوتار مطروقة أو أجراس أو قضبان معدنية فوق الصوت الممتد: ما الذي يطرق، وكم مرة، وكم يدوم رنينها.
145e870c|### خرج
384b4e44|طول النتيجة، وعرض الستيريو، والمستوى، والتلاشي، والبذرة.
e329438f|- **ساطع**: أكثر سطوعًا: تدوم التوافقيات العليا أطول وتبدو أعلى.
16dfc229|- **فوضى**: مدى انحناء الطبقات بفعل جاذب لورنز، من 0 إلى 1 (حتى نحو ±3 أنصاف أصوات).
273f7de3|- **اللون**: لون ذلك الضجيج، من 0 = أبيض (ساطع) إلى 1 = بني (داكن).
e4950aa4|- **اللون**: لون الضجيج: أبيض (مسطح)، وردي (−3 ديسيبل/أوكتاف)، بني (−6)، أزرق (+3)، بنفسجي (+6)؛ Blend = مزج اللون كما من قبل.
ae795fb4|- **العدد**: عدد المذبذبات الصغيرة في الجدار، من 0 إلى 128.
1a1e99f4|- **مُثير**: ما الذي يطرقها: نقرة (حادة)، أو دفقة ضجيج (هوائية)، أو مطرقة (ناعمة).
fd798f77|- **تلاشٍ**: ظهور واختفاء تدريجي، بالثواني.
1cb5fbe4|- **الارتداد**: حلقة ارتداد متقاطع مُشبِعة، من 0 إلى 1: تضيف عواءً وخشونة.
c4778422|- **ضربات**: عدد الضربات في الثانية تقريبًا (بفواصل عشوائية).
6fb09a89|- **الطول**: طول النتيجة بالثواني.
3d8b4138|- **المستوى**: مستوى جدار المذبذبات الصغيرة، من 0 إلى 1.
98af5eb2|- **الأوضاع**: كم توافقية من النوتة الأساسية ترن، من 1 إلى 16.
b0afe9de|- **ضجيج**: مستوى الضجيج الذي يثير البنك، من 0 إلى 1.
30c4eda2|- **Q**: رنين البنك، من 5 إلى 1000: الأعلى = نغمات أنقى وأشبه بالصفير.
cf43b9fa|- **السرعة**: سرعة الحركة الفوضوية، من 0.01 إلى 10 (1 = السرعة الطبيعية).
4fd8da1b|- **ضجيج خام**: الضجيج الملوّن مباشرة إلى الخرج (لا عبر البنك الرنّان فقط).
3ba53cab|- **الرنّة**: كم يرن كل ضربة، بالثواني (حتى −60 ديسيبل).
6c764736|- **القرار**: النغمة الأساسية للصوت الممتد، من 20 إلى 2000 هرتز.
bbc4c41d|- **الانتشار**: انحراف ضبط مذبذبات الجدار، حتى هذا العدد من السنتات (تضارب، كثافة).
61a0c4b5|- **تمديد زمني**: اللاتوافقية، من 0 إلى 1: 0 = توافقيات نقية، الأعلى = توافقيات ممدودة كالأجراس.
e5f6edb1|- **ضربة**: رنّانات مطروقة فوق الصوت الممتد: وتر منقور أو جرس أو قضيب معدني، على القرار وتوافقياته.
a9464042|- **مستوى الضربة**: مستوى الضربات.
6765b6fa|- **النظام**: النظام الفوضوي الذي يحني البنك: Lorenz، وRössler (لوالب بطيئة)، وHénon، أو الخريطة اللوجستية (أكثر قفزًا).
8a8fa2e8|- **مسار عشوائي**: تنجرف كل توافقية في مسار عشوائي بطيء (براوني)، حتى ±2 نصف صوت: صوت ممتد حي وغير مستقر.
837c4aa7|- **العرض**: عرض الستيريو، من 0 إلى 1.
c825dbc0|## Velazquez
7b9b29e1|يحوّل صورة إلى صوت (لا يحتاج إلى صوت). أربعة أوضاع تقرأ الضوء واللون والتباين كطبقة وعلوّ وإيقاع وفضاء.
273ed8b8|### صورة
5fec040f|كيف تُقرأ الصورة: الوضع، والاتجاه، والطول، واستجابة السطوع، والبذرة.
3ae2c786|### خريطة (متقدم)
05f777d3|أي خاصية في الصورة تقود العلوّ والتوزيع والأحداث ووزن اللون؛ ومدى دقة قراءتها.
9925d516|### حبيبة
dac6fa5b|وضع GRAIN: سحابة الحبيبات التي تشكّلها الصورة.
f81f0dd5|### خطوة
cbc9f841|وضع STEP: الصورة كمُسلسِل خطوات.
0d5f8363|### التناغم
9d7fd12a|وضع HARMONY: ألوان نافذة تتنقل عبر الصورة، تُعزف كأكورد.
517f9dbc|### طبقة الصوت (متقدم)
10fe3723|محور الطبقة: أدنى تردد وأعلاه، والصفوف، ونوع المحور، والقرار، والأوكتافات.
85643135|### الصوت (متقدم)
3b1c84f0|عرض الستيريو، والتوافقيات، والمستوى، والتلاشي.
58ad589c|- **المحور**: LOG: خطوات موسيقية متساوية بين الصفوف. LIN: خطوات متساوية بالهرتز.
77536ced|- **BPM**: إيقاع الخطوات.
1db4b36d|- **اللون حسب**: ما يحدد طول الحبيبة في GRAIN، وطول النوتة في STEP، والوزن في HARMONY: التشبّع اللوني كما من قبل.
30cb2d6c|- **الكثافة**: مقدار الحبيبات في الثانية لعمود جيد الإضاءة.
c9a388c2|- **إزاحة النغمة**: فرق الضبط بين مذبذبَي كل نوتة، بالسنت (كورس).
f77690be|- **الحواف**: مقدار ما يضيفه التباين الموضعي (الحواف، الملمس) من حبيبات، من 0 إلى 4.
25c64807|- **الأحداث حسب**: GRAIN: ما يضيف حبيبات غير المستوى: الحواف كما من قبل، أو خاصية أخرى.
92244f64|- **غاما**: استجابة السطوع، من 0.25 إلى 4: فوق 1 لا تُسمع إلا أكثر الأجزاء سطوعًا، وتحت 1 تبرز الدرجات المتوسطة.
ced0809a|- **بوابة**: السطوع الذي تحتاجه الخلية لتعزف نوتة، من 0 إلى 1.
ac288222|- **انزلاق**: مدى نعومة تغيّر الأكورد، بالثواني.
ebcc451c|- **حبيبة**: الطول الأساسي للحبيبة (ملّي ثانية)؛ الألوان الزاهية تعطي حبيبات أقصر، والرمادية أطول.
76351688|- **الحاد**: أعلى طبقة (الصف العلوي)، بالهرتز.
50e8ba1f|- **بشري**: إزاحة توقيت عشوائية لكل نوتة، حتى 10 ملّي ثوانٍ.
21a22ba8|- **عكس**: يصبح الداكن عاليًا والفاتح صامتًا.
c9a8204b|- **ارتجاف**: انحراف ضبط عشوائي لكل حبيبة، بالسنت.
c740048f|- **الطول**: طول النتيجة، من 1 إلى 300 ثانية؛ وتُمدّ الصورة عليه (STEP يكرر نمطه).
82cb99da|- **المستوى**: مستوى الخرج بالديسيبل.
5ba71719|- **المستوى حسب**: أي خاصية في الصورة تصنع العلوّ (ونوتات STEP): السطوع كما من قبل، أو اللون، أو الحواف…
ddb566b8|- **الغليظ**: أدنى طبقة (الصف السفلي)، بالهرتز.
e50d1635|- **الوضع**: SPECTRAL: الصورة كمخطط طيفي. GRAIN: سحابة حبيبات. STEP: مُسلسِل خطوات. HARMONY: الألوان كأكورد.
11f7e904|- **الأوكتافات**: مدى STEP وHARMONY بالأوكتافات، من 1 إلى 6.
5661605d|- **التوزيع حسب**: ما يضع كل صوت بين اليسار واليمين: افتراضي الوضع (اللون؛ STEP: الطبقة)، أو السطوع، أو الدفء (أحمر−أزرق)…
231245be|- **لكل نبضة**: عدد الخطوات في النبضة: 4 = نوتات بربع الضربة (سادسة عشرة).
fae1557a|- **الدقة**: عدد الأعمدة الزمنية التي تُقرأ من الصورة: الأقل = أنعم وأخشن؛ auto = حسب الوضع.
8dfeb6d0|- **القرار**: النوتة الأساسية لـ STEP وHARMONY، بالهرتز.
34108387|- **الصفوف**: إلى كم صف طبقة تُقسَّم الصورة، من 4 إلى 128.
ced7315e|- **السلّم**: النوتات التي تقابلها الصفوف: كروماتي، كبير، صغير، خماسي، أو بالأبعاد الكاملة.
20cb490b|- **مسح**: اتجاه قراءة الزمن: من اليسار إلى اليمين، أو من اليمين إلى اليسار، أو من الأعلى إلى الأسفل، أو من الأسفل إلى الأعلى.
890476f9|- **الخطوات**: إلى كم عمود (خطوة) تُقطَّع الصورة، من 2 إلى 64.
b605578c|- **سوينغ**: يؤخر كل خطوة ثانية بهذه النسبة من الخطوة.
fcef6e66|- **الجرس الصوتي**: يضيف التوافقيتين الثانية والثالثة إلى الموجات الجيبية النقية، من 0 إلى 1.
a2553d94|- **الأصوات**: كم نوتة من الأكورد تُسمع معًا، من 1 إلى 12.
bfc3ecfe|- **العرض**: مدى نشر الألوان للصوت في الستيريو، من 0 (أحادي) إلى 1.
2110a1d9|- **النافذة**: عرض النافذة التي تتنقل عبر الصورة، كنسبة من عرضها.
b73401aa|## Field
f97e7480|حقل رياضي من بذرة، يُسمع ويُرى (لا يحتاج إلى صوت): حر منزلق، أو على الإيقاع، على الشبكة.
b9f699bf|### FIELD
2d48039d|البذرة، ونوع الحقل، والصوت الذي يقرؤه، والمستوى.
d4326bac|### الزمن
e8e12993|حر (طول بالثواني) أو على الإيقاع: مازورات، وخطوات، وإيقاع، وميزان.
0c6cb846|- **مازورات**: على الإيقاع: كم مازورة يدوم، من 1 إلى 256.
13efc23f|- **نبضات**: على الإيقاع: النبضات في المازورة، من 1 إلى 32؛ 0 = ميزان المشروع.
0f0185ba|- **BPM**: على الإيقاع: النبضات في الدقيقة، من 20 إلى 400؛ project = إيقاع المشروع.
6706bb02|- **العائلة**: نوع الحقل: نوع البذرة نفسها، أو كسوري، أو لولبي، أو شبكي، أو تداخلي، أو فوضوي، أو هجين.
ee3c57d4|- **الطول**: حر: طوله، من 1 إلى 600 ثانية؛ seed's = طول البذرة نفسها (من 30 إلى 180 ثانية).
d32dcd46|- **المستوى**: مستوى خرج النتيجة، بالديسيبل.
c8439ccd|- **خطوة**: على الإيقاع: ناعم، أو يُقرأ ويُضرب مرة كل ربع، أو ثُمن، أو ثُمن ثلاثي، أو سادسة عشرة.
62460b60|- **الزمن**: حر: يدوم بقدر «الطول» وينزلق. إيقاع: يدوم «المازورات» على الإيقاع ويقع على الشبكة.
785e948d|- **صوت**: توافقي: صوت واحد وتوافقياته. مجموعة: الأساسي، والتوافقيات، والجهير، وضجيج حبيبي. أو صوت البذرة نفسها.
d3f92695|## Biology
452f97eb|يُنمّي كائنًا صوتيًا فوق المسار المحدد: حبيبات، وكائنات رنّانة، وسحابة أصداء تستمع إليه.
1802b539|### النمو
f2c53956|مقدار الكائن، ومقدار الأصل تحته، والبذرة.
137c3b76|### المسار
abe9d7ee|شدته في بداية الصوت ونهايته، والمنحنى بينهما.
ce7e9b78|- **في النهاية**: شدته في نهاية الصوت، من 0 إلى 1.
37284a0c|- **في البداية**: شدة الكائن في بداية الصوت، من 0 إلى 1.
fda72352|- **منحنى**: كيف ينتقل من شدة إلى أخرى: تحت 1 مبكرًا، وفوق 1 متأخرًا.
07e576ee|- **الكثافة**: كم ينمو الكائن: حبيبات وكائنات وأصداء، من 0 إلى 1.
8af6f116|- **الأصل**: كم يبقى من الصوت الأصلي تحت الكائن، من 0 إلى 1.
99d754f6|## Slicer
012c1571|يقطّع المسار المحدد إلى شرائح (متساوية، أو عند الهجمات، أو عند الصمت، أو على شبكة الإيقاع، أو يدويًا)، ويحرّرها ويعيد ترتيبها. لا يتغير المسار.
1d447e68|### قص
fb60add2|أين تقع القطوع، والتقسيمات، وكيف يُعاد ترتيب الشرائح وعكسها.
dfada442|### شريحة
0be41e4c|شريحة واحدة في كل مرة (انقرها على الموجة): المستوى، الكتم، القلب، الحذف، التكرار؛ تصدير كل الشرائح كملفات.
e1923543|### الوصلات
5b68f7a0|كيف تُوصل الشرائح: المزج المتقاطع ومنحناه، والتلاشيات الدقيقة، والفجوة، وهل تُحفظ الشرائح الصامتة.
3619f281|### الفضاء (متقدم)
331ef3a3|فترات صمت عشوائية بين الشرائح، وشرائح تتداخل مع التالية وتُسمع معها.
b1dcea1d|### تنويع (متقدم)
"""

    private const val MANUAL_AR_3 = """
75a64999|طبقة عشوائية (بأنصاف الأصوات، مع الحفاظ على الطول) وسرعة عشوائية (مع الحفاظ على الطبقة) لبعض الشرائح.
cfda0965|- **مسح**: يزيل كل التعديلات الخاصة بكل شريحة (المستوى، الكتم، القلب، الحذف، التكرار).
b8145ccc|- **مسح القطع**: يزيل كل القطوع اليدوية (يصبح المسار في MANUAL شريحة واحدة).
a3d44b61|- **حذف**: تُستبعد هذه الشريحة من النتيجة ومن التصدير.
dd12c599|- **تقسيم**: تُقطَّع كل شريحة مجددًا إلى هذا العدد من الأجزاء المتساوية (1 = كما هي): لفّات وتقطّعات من الضربات.
56afec1e|- **تصدير**: يحفظ كل شريحة كملف WAV مستقل في مجلد تختاره، بالترتيب، بمستواها وقلبها؛ والشرائح التي لم تُمس تبقى مطابقة للأصل.
338ee30c|- **قلب**: تُعزف هذه الشريحة معكوسة دائمًا (مهما كانت نتيجة «عكس»).
942679ca|- **فجوة**: صمت يُدرج بين الشرائح، من 0 إلى 2000 ملّي ثانية (مع الفجوة يصبح المزج المتقاطع ظهورًا/تلاشيًا تدريجيًا).
2aee53ed|- **الشبكة**: GRID: شريحة لكل خطوة على إيقاع الجلسة، من بداية الصوت (مازورات أو أجزاء من النبضة).
c59e93fc|- **المستوى**: مستوى هذه الشريحة، من −48 إلى +12 ديسيبل.
bc5de88a|- **تلاشٍ دقيق**: تلاشٍ قصير عند كل حافة شريحة، وفي الشرائح المصدّرة أيضًا: لا طقطقة عند القطوع الحادة (0 = العينات كما هي).
948ed872|- **أدنى صمت**: SILENCE: أقصر مقطع هادئ يفصل بين صوتين؛ والوقفات الأقصر تبقى داخل الشريحة.
e44e62de|- **الوضع**: أين تقع القطوع: شرائح متساوية، أو عند الهجمات، أو حول الصمت، أو على شبكة الإيقاع، أو يدويًا (ضغط مطوّل على الموجة).
bf1ed057|- **كتم**: تحتفظ هذه الشريحة بمكانها لكنها صامتة.
48f4a0f8|- **الترتيب**: ORIG يحفظ الترتيب، وSHUFFLE يخلطه (حسب البذرة)، وBACKWARD يعزف الشرائح من الأخيرة إلى الأولى.
345cbeef|- **التداخل**: احتمال أن تتداخل الشريحة مع التالية: تبدأ التالية قبل انتهاء هذه وتُسمعان معًا.
c6297f46|- **طول التداخل**: كم تُسمع الشريحتان معًا، من 1 إلى 4000 ملّي ثانية.
2ce30cf1|- **حد التداخل**: أقصى ما يغطيه التداخل من الشريحة الأقصر، من 5% إلى 100%، حتى لا تُبتلع الشرائح القصيرة.
7d66492c|- **طبقة الصوت**: احتمال أن تُنقل الشريحة إلى طبقة أخرى (مع الحفاظ على طولها).
3fdfa7be|- **طبقة عليا**: أعلى نقل، بأنصاف الأصوات (من -24 إلى +24). كل شريحة مختارة تحصل على عدد صحيح من أنصاف الأصوات بين الحدين الأدنى والأعلى.
1c6a124c|- **طبقة دنيا**: أدنى نقل، بأنصاف الأصوات (من -24 إلى +24).
f271adf9|- **تكرار**: تُعزف هذه الشريحة هذا العدد الإضافي من المرات، واحدة بعد الأخرى (قبل أي إعادة ترتيب).
ab4f60c7|- **عكس**: احتمال أن تُعزف كل شريحة معكوسة.
ea02fffc|- **حساسية**: ONSETS: كم يمكن أن تكون الهجمة صغيرة وتظل تقطع. منخفض = الضربات القوية فقط، مرتفع = كل تغيّر صغير.
7f24648d|- **الشكل**: منحنى المزج المتقاطع: طاقة متساوية (الافتراضي)، أو خطي، أو منحنى S (وكلاهما يحفظ مستوى المادة المستمرة).
61bdcf53|- **طول الصمت**: طول فترات الصمت تلك، من 1 إلى 4000 ملّي ثانية.
292c0c1a|- **تنوّع الصمت**: كم يُقصَّر كل صمت عشوائيًا: 0% = دائمًا «طول الصمت»، 100% = أي قيمة من 0 إليه.
0729dd2b|- **صمت**: احتمال وجود صمت بعد كل شريحة (إضافة إلى الفجوة).
3a3a8396|- **صامت**: KEEP يحفظ كل الشرائح، وDROP يحذف الشرائح الأخفض من العتبة.
da251869|- **تنوّع الحجم**: مدى اختلاف أطوال الشرائح: 0% = متساوية، 100% = تختلف حتى ±90%.
40506122|- **شريحة**: الشريحة قيد التحرير، برقمها في التقطيع (أو انقرها على الموجة).
346c0243|- **شرائح**: إلى كم شريحة يُقطَّع المسار، من 2 إلى 512.
c46dfd58|- **السرعة**: احتمال أن تُعزف الشريحة أسرع أو أبطأ (مع الحفاظ على طبقتها).
d98957f3|- **مقدار السرعة**: إلى أي حد قد تتغير السرعة: 50% = من 0.5x إلى 2x، 100% = من 0.25x إلى 4x.
a35dff0f|- **الإيقاع**: إيقاع الجلسة وميزانها اللذان تتبعهما الشبكة (غيّرهما في إعدادات المشروع).
990271e7|- **العتبة**: المستوى الذي تُعد الشريحة دونه صامتة، بديسيبل RMS.
8065aec6|- **تلاشٍ متقاطع**: مزج متقاطع بطاقة متساوية عند كل وصلة، من 0 إلى 200 ملّي ثانية (0 = قطوع حادة).
07a8d3ab|## Merge
8014c9b7|يدمج حتى سبعة مسارات شريحةً شريحة في صوت جديد: A هو المسار المحدد، وB إلى G تُختار هنا. سلسلة من القطوع، لا مجموع أبدًا.
e2ed784f|### المصادر
09be1dec|A وB، وحصة B، وكم شريحة يُقطَّع إليها كل منهما، وكم قطعة؛ و«إضافة» يجلب مسارات أخرى.
f81b4214|### المزج
c617530f|مصدر واحد في كل مرة (SRC): مستواه وموضعه واحتمال سماعه؛ وللمصادر C إلى G أيضًا المسار والوزن والشرائح.
172a4f7f|### الترتيب
cfdc2070|كيف تتناوب المصادر وتُخلط وتُعكس.
9f28b782|### الانتقالات
0a415931|المزج المتقاطع ومنحناه، والفجوة، وغلاف كل قطعة، وطول النتيجة.
f48940b1|- **A**: المصدر A: المسار المحدد (حدّد مسارًا آخر لتغييره).
86cded13|- **إضافة**: يضيف مسارًا آخر فيه صوت كمصدر (C، D… حتى سبعة إجمالًا) ويعرضه في المزج.
5d01f746|- **B**: المصدر B: انقر للتنقل بين المسارات الأخرى التي فيها صوت.
c137a9ca|- **حصة B**: نسبة القطع المأخوذة من B: ‏0% = A فقط، 100% = B فقط.
395466f5|- **الاحتمال**: احتمال أن تُسمع كل قطعة من هذا المصدر؛ والباقي يحتفظ بمكانه صامتًا.
58107a2e|- **احتمال A**: احتمال أن تُسمع كل قطعة من A؛ والباقي يحتفظ بمكانه صامتًا (حسب البذرة): أنماط متقطعة ومتفرقة.
4007c862|- **احتمال B**: احتمال أن تُسمع كل قطعة من B؛ والباقي يحتفظ بمكانه صامتًا (حسب البذرة).
376138bd|- **عمق الغلاف**: مدى انخفاض «الغلاف»: 100% من الصمت، و50% إلى النصف فقط.
93d5a5f8|- **الغلاف**: مستوى كل قطعة على امتداد طولها: مسطح، أو متصاعد، أو متناقص، أو مقوّس. يشكّل كل انتقال.
a9a3d8d1|- **فجوة**: صمت بين القطع، من 0 إلى 2000 ملّي ثانية.
1a30f469|- **المستوى**: مستوى هذا المصدر في النتيجة.
9b1e7eb2|- **المستوى A**: مستوى A في النتيجة (على قطعه فقط).
18aee86e|- **المستوى B**: مستوى B في النتيجة (على قطعه فقط).
fca61a14|- **التوزيع**: أين تقع قطع هذا المصدر بين اليسار واليمين (نتيجة ستيريو).
f58f2f06|- **توزيع A**: أين تقع قطع A بين اليسار واليمين (نتيجة ستيريو).
5c2af51f|- **توزيع B**: أين تقع قطع B بين اليسار واليمين (نتيجة ستيريو).
c734c87c|- **نمط**: ALT يناوب بين A وB بالتساوي، وRANDOM يختار عشوائيًا، وA>B يضع A أولًا، وB>A يضع B أولًا.
9505ce63|- **القطع**: كم شريحة في النتيجة، من 2 إلى 1024 (تتكرر المصادر عند الحاجة).
df5e9029|- **إزالة**: يُخرج هذا المصدر من الدمج (لا يُمس المسار).
cc227749|- **عكس**: احتمال أن تُعزف كل قطعة معكوسة.
0bac5bc9|- **الشكل**: منحنى المزج المتقاطع بين القطع: طاقة متساوية (الافتراضي)، أو خطي، أو منحنى S.
b439c87b|- **خلط**: NONE يحفظ ترتيب كل مصدر، وEACH يخلط كل مصدر على حدة، وALL يخلط كل القطع معًا.
aef422da|- **تنوّع الحجم**: مدى اختلاف أطوال الشرائح داخل كل مصدر.
a9ec92d7|- **شرائح**: إلى كم شريحة يُقطَّع هذا المصدر.
5161ebeb|- **شرائح A**: إلى كم شريحة يُقطَّع A، من 2 إلى 256.
36b43c56|- **شرائح B**: إلى كم شريحة يُقطَّع B، من 2 إلى 256.
b3bb8332|- **المصدر**: أي مصدر يعرضه المزج: انقر للتنقل بين A وB وC…
36523a24|- **مزامنة**: FREE: بعدد «القطع». A وLONGEST وSHORTEST: بطول ذلك المصدر؛ تُضاف القطع حتى يُبلغ.
f1e38932|- **مسار**: المسار الذي يقرؤه هذا المصدر: انقر للانتقال إلى المسار الحر التالي الذي فيه صوت.
088f559b|- **الوزن**: كم مرة يُستخدم هذا المصدر، على مقياس A ‏(1 − حصة B) وB ‏(حصة B).
fb1ad0dd|- **تلاشٍ متقاطع**: مزج متقاطع بطاقة متساوية عند كل وصلة، من 0 إلى 200 ملّي ثانية.
280284ab|## Twilight
81976f84|تحرير دقيق وترميم للمسار المحدد. حدّد على الخط الزمني (ضغط مطوّل ثم سحب)؛ و«معالجة» تطبّق العملية المختارة.
3a932df3|### تحرير
1e5d292a|التحديد، والحافظة، والترتيب، واللصق، وكلها على المقاطع: دقيقة حتى العينة، وقابلة للتراجع فورًا.
78e910f4|### المستوى
f64eaf25|الكسب، وتسوية المستوى، والظهور والتلاشي التدريجيان بأطوالهما ومنحنياتهما، والأغلفة، وDC، والقص الناعم، والقياس.
59c74c70|### الديناميكيات
c185f361|بوابة، وموسّع، وضاغط، ومحدِّد القمة الحقيقية على التحديد.
766351cd|الإيقاع مع الحفاظ على الطبقة، والطبقة مع الحفاظ على المدة، وسرعة الشريط، والملاءمة مع طول، ومن BPM إلى BPM.
b7673242|### استعادة
051f73e4|تقليل الضجيج، وإزالة الطنين، وإزالة الطقطقة، وإزالة الفرقعة، وإصلاح التشوه، والهدير المنخفض، وتنظيف الصوت البشري، والصمت.
8ebd98d4|### التحليل
c4542c26|كيف يعرض الخط الزمني المسار (موجة، مخطط طيفي، طيف)، والقياس، وخريطة قبل/بعد.
d3a2f91f|### القنوات (متقدم)
08260f36|تبديل، أحادي، جانب واحد، القطبية، التوازن، فصل إلى مسارات، ملفات أحادية وستيريو.
aed0fcd5|### العلامات (متقدم)
186fdd67|العلامات: إضافة، والتنقل بينها، والإزالة؛ والهجمات والنبضات المكتشفة في الصوت.
46a941d1|### السجل (متقدم)
324c99dd|كل خطوة يمكن التراجع عنها، الأحدث أولًا: عُد إلى أي منها.
9ef08406|- **+ علامة**: علامة عند مؤشر التشغيل.
cb2489db|- **الكل**: يحدد المسار كله.
47192ed9|- **تحليل**: متوسط طيف التحديد وأقوى تردد فيه (يُعرض في عرض الطيف).
0b76c88d|- **الهجمات**: علامة عند كل هجمة تُكتشف في التحديد (أو المسار).
76e7057a|- **خريطة B/A**: يُظهر أو يُخفي خريطة قبل/بعد الصغيرة في الزاوية السفلية اليمنى من الخط الزمني.
c7e0871d|- **رجوع**: يعود إلى ما قبل هذه الخطوة (يُتراجع عنها وعن كل ما بعدها).
2a8cf5ab|- **نبضات**: يقيس إيقاع الصوت، ويعلّم النبضات، ويضع الإيقاع في FROM ضمن BPM → BPM.
9c6f705d|- **القنوات**: القنوات التي تعمل عليها عمليات التصيير والقطبية: كلتاهما، أو اليسرى فقط، أو اليمنى فقط.
1957a6c0|- **مسح**: يزيل التحديد.
be000995|- **مسح الغلاف**: يزيل أغلفة مستوى الصوت للمقاطع التي يلمسها التحديد.
af93c694|- **مسح العلامات**: يزيل كل العلامات.
de1666da|- **نسخ**: يحفظ التحديد في الحافظة (لا يُنسخ أي صوت: المقاطع تشير إلى الملفات نفسها).
1983cd56|- **اقتصاص**: يُبقي التحديد فقط من المسار كله.
922b0430|- **قص**: يزيل التحديد ويحفظه في الحافظة.
9acd70b5|- **حذف العلامة**: يزيل أقرب علامة إلى مؤشر التشغيل.
08f78cfe|- **حذف**: يزيل التحديد؛ ومع الإزاحة المتتالية يسد ما بعده الفجوة.
64ec1be3|- **تكرار**: يضع نسخة من التحديد بعده مباشرة.
a77fa3dc|- **حافة الدخول**: ينقل بداية المقطع الأقرب إلى مؤشر التشغيل إلى المؤشر.
b87265d6|- **حافة الخروج**: ينقل نهاية المقطع الأقرب إلى مؤشر التشغيل إلى المؤشر.
4b21179f|- **النهاية**: نهاية التحديد بالثواني: اكتبها، أو حرّكها بخطوات 10 ملّي ثوانٍ.
b1817674|- **نسيان**: ينسى البصمة؛ فيقدّرها تقليل الضجيج حينها من أهدأ المقاطع.
58d190ed|- **إدراج**: يُدرج عند بداية التحديد صمتًا بطول التحديد.
68a72baa|- **وصل**: يصل المقاطع المتتابعة؛ والبقية تُصيَّر في ملف واحد.
78f63a8d|- **اليسار فقط**: الجانب الأيسر على الجانبين.
d1e29a94|- **تعلّم**: يتعلّم بصمة الضجيج من التحديد: حدّد وقفة لا تحوي إلا الضجيج.
f9762bf0|- **الطول**: طول التحديد بالثواني (تبقى البداية).
f7318fd0|- **حلقة**: يضع علامتي الحلقة على التحديد ويشغّل الحلقة.
13f6051f|- **تعليم**: علامة عند كل صمت يُكتشف بإعدادات «الصمت».
0148eb7b|- **تعليم ▶**: ينقل مؤشر التشغيل إلى العلامة التالية.
7de776f9|- **مطابقة**: يشغّل A/B الأصل بعلوّ النتيجة (مقارنة عادلة)، أو كما هو.
802ce5bb|- **قياس**: القمة، والقمة الحقيقية، وRMS، وDC، والعلوّ (LUFS)، والعينات المقصوصة في التحديد.
15c7e801|- **أحادي**: متوسط اليسار واليمين، على الجانبين.
95147768|- **نقل**: ينقل التحديد إلى مؤشر التشغيل.
bc4090b1|- **عادي**: القنوات كما سُجّلت.
bca076d5|- **لصق**: يلصق عند بداية التحديد أو مؤشر التشغيل؛ وتحدد عملية «لصق» الطريقة (إدراج، استبدال، مزج).
7e5d1c72|- **القطبية**: يعكس قطبية التحديد على القنوات المختارة في «القنوات».
62160bb5|- **اليمين فقط**: الجانب الأيمن على الجانبين.
3f436a45|- **إعادة**: يعيد الخطوة التي تراجعت عنها للتو.
8c39b94b|- **منطقة**: يحدد المقطع تحت مؤشر التشغيل.
4f87c8c0|- **إزالة**: يزيل فترات الصمت (ويتقدم ما بعدها).
f4823e01|- **عكس**: يشغّل التحديد معكوسًا بدقة.
903fa46b|- **إزاحة متتالية**: عند التشغيل: الحذف أو الإدراج يزيح ما بعده. عند الإيقاف: يبقى الباقي مكانه.
a3679c5a|- **تقصير**: يقصّر كل صمت إلى الطول المحتفظ به.
5daf9a3c|- **صمت**: يُصمت التحديد؛ ولا يتحرك شيء.
b0b5ea91|- **تقسيم**: يقطع المقاطع عند مؤشر التشغيل.
ba6e2f67|- **فصل القناة**: يضع اليسار واليمين على مسارين جديدين.
4959ba09|- **البداية**: بداية التحديد بالثواني: اكتبها، أو حرّكها بخطوات 10 ملّي ثوانٍ.
e24d10db|- **تبديل**: يبدّل اليسار واليمين في التحديد.
f6b7dc8a|- **S–E**: يحدد ما بين علامتي البداية والنهاية في أدوات النقل.
15dc9404|- **تشذيب**: يشذّب المقاطع التي يلمسها التحديد على حدوده.
7474c77c|- **تراجع**: يتراجع عن آخر خطوة.
b4300238|- **العرض**: كيف يعرض الخط الزمني المسار المحدد: شكل الموجة، أو المخطط الطيفي، أو طيف التحديد.
4bfd20d6|- **◀ تعليم**: ينقل مؤشر التشغيل إلى العلامة السابقة.
cfbf9dd0|## Sapphire
9da32d11|ألّف على مسار Sapphire هذا: آلة معيارية أو ملفات SoundFont، تُعزف بالمفاتيح أو MIDI أو المُسلسِلات أو المتتبِّع؛ و«معالجة» تصيّرها.
884b1d48|### أغنية
e3b71941|أغنية المتتبِّع: آلاتها (وصلات معيارية أو إعدادات SoundFont مسبقة)، والقنوات، والصفوف لكل نبضة، والسرعة.
930ce133|### نمط
859dca45|النمط المعروض في المتتبِّع، وطوله، والأنماط الجديدة أو المستنسخة، وترتيب عزفها.
86716541|### الرف
91179cd2|وحدات الوصلة. صِل بنقرتين: مخرج، ثم مدخل مضاء. انقر اسم وحدة لعناصر التحكم فيها.
27be08ed|### الكابلات (متقدم)
83ca60a7|كل وصلة، من المخرج إلى المدخل؛ و✕ يزيل واحدة. الكابلات 'late' تغلق الحلقة بعد كتلة فرعية واحدة.
05f884dc|### صوت
5a682abd|كيف تصبح النوتات أصواتًا: أحادي، متصل أو متعدد، تطابق، إزاحة النغمة، انتشار الستيريو، انزلاق.
0f28b705|### المفاتيح
d0d57c70|اعزف بعدة أصابع؛ و«تسجيل» يحتفظ بالنوتات المعزوفة أثناء تشغيل أدوات النقل.
00284ad1|### وصلة
c550416c|آلة جديدة، والأمثلة الأربعة، والإعدادات المسبقة المحفوظة في الجلسة.
ba44861c|- **أربيجيو**: مولّد الأربيجيو في القناة: متوقف، صاعد، هابط، صاعد-هابط، بالترتيب (كما عُزف)، عشوائي، أكورد. تصبح النوتات المضغوطة نمطًا على شبكة «سرعة الأربيجيو».
c2b912fe|- **بوابة الأربيجيو**: كم تدوم كل نوتة أربيجيو، كنسبة من خطوتها.
0306e3ef|- **تثبيت الأربيجيو**: عند التشغيل: يستمر آخر أكورد بعد رفع الأصابع، حتى أكورد جديد.
648dab0c|- **أوكتافات الأربيجيو**: كم أوكتافًا يصعد الأربيجيو (من 1 إلى 4).
0ef03fe0|- **سرعة الأربيجيو**: طول كل خطوة من خطوات الأربيجيو: 1/4، 1/8، 1/16، 1/32 أو ثلاثيات.
9d73f9fa|- **سوينغ الأربيجيو**: يؤخر كل خطوة ثانية، حتى نصف خطوة.
366d499a|- **الهجوم**: الوقت الذي تستغرقه النوتة لتبلغ مستواها الكامل.
43aa86a7|- **باص**: مثال: باص أحادي، منشاري وجهير عبر مرشح سُلّمي مع غلافه، انزلاق متصل.
bd3fdac7|- **نبضات**: طول النمط قيد التحرير، بالنبضات.
97dbb69c|- **قناة**: القناة التي تضبطها صفحة «قناة» (قناة مؤشر المتتبِّع).
ddff89ed|- **القنوات**: قنوات المتتبِّع (من 7 إلى 16)؛ كل منها تعزف نوتة واحدة في كل مرة بالآلة التي تسمّيها نوتاتها.
ef23c5b6|- **كورد**: عند التشغيل: يبقى المؤشر مكانه بعد النوتة، فتشكّل النوتات التالية أكوردًا.
0e2e1e07|- **استنساخ**: يضيف نسخة من النمط المعروض إلى الأغنية (وإلى نهاية الترتيب).
6d21c644|- **تردد القطع**: حيث يبدأ المرشح بالعمل.
abb961be|- **الاضمحلال**: كم يستغرق بعدها للهبوط إلى «الاستدامة».
164a7048|- **تأخير**: يؤخّر النوتة داخل صفها.
e59e5ed2|- **إزاحة النغمة**: مقدار انحراف ضبط أصوات التطابق، بالسنت (الأصوات الخارجية).
932fcb78|- **صوت ممتد**: مثال: منشاري منخفض وخامسة وضجيج وردي عبر مرشح سُلّمي رنّان يتحرك ببطء؛ اضغط مفتاحًا مطولًا.
67c73b4c|- **استبعاد**: يحذف النمط قيد التحرير (ومقاطعه في الترتيب).
0f3b2df9|- **مقدار الغلاف**: كم أوكتافًا يفتح (أو يغلق) غلاف المرشح تردد القطع.
45570afe|- **الغلاف**: غلاف وحدة SoundFont: غلاف الملف نفسه، أو مخصص (الهجوم، الاضمحلال، الاستدامة، التحرير لكل النوتات، انطلاقًا من غلاف الإعداد المسبق).
61e03f17|- **تلاشٍ داخلي**: تلاشٍ في بداية الجزء المحتفظ به، حتى لا تحدث طقطقة.
ba288975|- **تلاشٍ خارجي**: تلاشٍ في نهاية الجزء المحتفظ به.
cb6f7547|- **المرشّح**: مرشح وحدة SoundFont: متوقف، أو تمرير منخفض، أو تمرير عالٍ، أو تمرير نطاق، أو حذف نطاق ضيق، يشكّله «تردد القطع» و«الرنين».
8e764f2f|- **دقيق**: ضبط دقيق بالسنت: للنوتات المحددة، أو للصوت كله في طبقة أو وحدة SoundFont.
c0c24c1a|- **FX 1**: المؤثر الأول في القناة (Charon EQ، Heisenberg، Wagner، ضاغط، بوابة، محدِّد) بإعداداته الافتراضية؛ انقر لتغييره.
d12007e9|- **FX 1 MIX**: من القناة الجافة (0 %) إلى المؤثر وحده (100 %).
6c09df61|- **FX 2**: المؤثر الثاني في القناة، بعد الأول.
20f5b88d|- **FX 2 MIX**: من القناة الجافة (0 %) إلى المؤثر وحده (100 %).
9e60daed|- **تحرير التأثير**: أي من مؤثري القناة تغيّره أشرطة التمرير أدناه.
3a179e08|- **مزج التأثير**: من القناة الجافة (0 %) إلى المؤثر وحده (100 %).
30a642c8|- **الكسب**: كسب العينة الخاص، بالديسيبل (تسوية المستوى تضبطه لتبلغ قمة الجزء المحتفظ به 0 ديسيبل).
fd914c5f|- **بوابة**: كم من طولها تُسمع النوتة (والباقي صمت حتى التالية).
c6077d26|- **انزلاق**: البورتامنتو: الوقت الذي تستغرقه الطبقة للانتقال إلى نوتة جديدة.
7118b304|- **آلة**: الآلة التي تعزفها النوتات المحددة.
e476dae5|- **تتبّع المفاتيح**: مدى تتبّع تردد القطع للمفتاح المعزوف.
f91e4373|- **انزلاق متصل**: عند التشغيل: ينزلق فقط من نوتة مضغوطة إلى التالية. عند الإيقاف: كل نوتة تنزلق.
1c8c05c2|- **الطول**: كم تدوم النوتات المحددة، بالصفوف.
caadb1b2|- **المستوى**: مستوى طبقة أو وحدة SoundFont، بالديسيبل.
57d8e17d|- **تلاشي الحلقة**: مزج متقاطع من نهاية الحلقة إلى بدايتها، حتى لا تطقطق الحلقة.
9e258c13|- **MIDI**: أجهزة MIDI متصلة (USB أو بلوتوث): نوتاتها تعزف مسار الآلة المحدد.
80e77958|- **الوضع**: mono: نوتة واحدة، كل نوتة تبدأ من جديد؛ legato: نوتة واحدة، والنوتات المضغوطة تنزلق دون بدء جديد؛ poly: صوت لكل نوتة.
75db9429|- **جديد**: وصلة: يجعل المسار الفارغ آلة، أو يعيد تحميل الصوت الأساسي. نمط: يضيف نمطًا فارغًا إلى الأغنية.
160477b4|- **طول جديد**: كم تدوم النوتة المكتوبة، بالصفوف.
c3271ab3|- **النوتات**: النوتات المسجلة على المسار: تُعزف مع أدوات النقل وتدخل في المعالجة والتصدير؛ انقر للمسح.
f0cc32d7|- **الأوكتاف**: أدنى «دو» في لوحة المفاتيح.
74a31536|- **خلفية صوتية**: مثال: خلفية متعددة الأصوات، منشاريان لكل صوت، تطابق 2، LFO بطيء للمرشح، غلاف طويل.
d936304f|- **التوزيع**: يسار أو يمين (في وحدة SoundFont يُضاف إلى موضع كل عينة الخاص).
734f5aa5|- **إيقاف طارئ**: يُصمت كل الآلات (نوتة عالقة).
ac882857|- **نمط**: النمط المعروض والمحرَّر في المتتبِّع.
5e0ecc73|- **دوّاسة**: دوّاسة الاستدامة لقناة المؤشر: مضغوطة، مرفوعة، لا شيء. ما دامت مضغوطة تنتظرها نهايات النوتات.
75a7a64f|- **طبقة الصوت**: يتبع المفاتيح (عند ROOT يُعزف كما هو)، أو طبقته الخاصة على كل مفتاح. الشرائح تحتفظ دائمًا بطبقتها.
41c0a167|- **تشغيل**: عينة تُعزف ما دام المفتاح مضغوطًا (مع تحريرها)، أو مرة واحدة حتى نهايتها أيًا كان ما يفعله المفتاح (طبول، ضربات).
a271f1f7|- **كتابة الأربيجيو نوتات**: يكتب ما يعزفه مولّد الأربيجيو في القناة كنوتات في النمط، ويوقف مولّد الأربيجيو.
24c1335b|- **الاحتمال**: احتمال أن تُعزف النوتة في كل مرة (تحدده بذرة الأغنية: التصيير يُسمع كما سُمع).
6ebe624c|- **محاذاة**: ينقل النوتات المحددة إلى الصفوف.
8eb6c393|- **تسجيل**: عند التشغيل: النوتات المعزوفة أثناء تشغيل أدوات النقل تبقى على المسار (الإيقاف يحفظها؛ والتراجع يزيلها).
709c1141|- **التحرير**: كم تستغرق النوتة لتخبو بعد رفع الإصبع عن المفتاح.
b0b2c636|- **إزالة**: يعيد المسار مسارًا فارغًا (التراجع يعيد الآلة).
2ac494c0|- **تصيير القناة**: يصيّر هذه القناة وحدها من الأغنية (بمولّد الأربيجيو والمؤثرات) إلى مسار صوت جديد لـ Kadavra.
4cbe40db|- **الرنين**: مدى رنين المرشح عند تردد القطع.
bb290659|- **القرار**: المفتاح الذي تُعزف عنده العينة بطبقتها الأصلية (أو أول نوتة في السلّم في صفحة «أغنية»).
04fc54c3|- **الصفوف**: طول النمط المعروض بالصفوف (من 1 إلى 256).
16cd81d5|- **صفوف/نبضة**: الصفوف لكل نبضة من إيقاع الجلسة: القيمة 4 تجعل كل صف نوتة بربع الضربة (سادسة عشرة) في 4/4.
3cae10d6|- **حفظ الإعداد المسبق**: يحفظ هذه الوصلة في الجلسة باسمها، لتحميلها على أي مسار آلة.
ff9e8536|- **السلّم**: سلّم الأغنية (14 مدمجًا). مع تفعيل «قفل السلّم» تقع النوتات المكتوبة عليه.
ba68328d|- **قفل السلّم**: عند التشغيل: النوتة المكتوبة خارج السلّم تُكتب على أقرب نوتة فيه (وعند التساوي إلى الأسفل).
924320a6|- **تسلسل**: مثال: لحن من 8 خطوات وهاي هات إقليدي يعزفان مع أدوات النقل (اضغط تشغيل).
090b07f9|- **أغنية**: ينشئ أغنية من النوتات لهذا المسار (المتتبِّع، وبيانو رول، والمنحنيات، والترتيب).
e5faf274|- **السرعة**: عدد النبضات الدقيقة لكل صف: مدى نعومة حركة الانزلاقات والاهتزاز والتأخيرات وإعادات القدح (يغيّرها Axx في الأغنية).
12ff7ec0|- **الانتشار**: مدى انتشار أصوات التطابق يسارًا ويمينًا.
3d833932|- **البداية**: من أين في العينة تبدأ النوتات.
fa4ade62|- **خطوة**: كم صفًا يتحرك المؤشر بعد كتابة نوتة.
2d8bd2b7|- **الاستمرار**: المستوى الذي يبقى ما دام المفتاح مضغوطًا.
553ed9e7|- **المتتبِّع**: عند التشغيل: تصبح الآلة أغنية متتبِّع (وصلتها هي الآلة 01). عند الإيقاف: العودة إلى الوصلة الواحدة (التراجع يعيد الأغنية).
2794c945|- **تحويل الطبقة**: ينقل النوتات المحددة بأنصاف الأصوات؛ وفي وحدة SoundFont الإعداد المسبق كله (±24).
9e73d9d6|- **التطابق**: عدد المذبذبات لكل صوت، منحرفة الضبط (إزاحة النغمة) وموزعة على مجال الستيريو.
9fbb84dd|- **قوة النقر**: مدى قوة عزف المفاتيح على الشاشة. في طبقة أو وحدة SoundFont: مدى تغيير قوة النقر للمستوى (0 %: كامل دائمًا).
c4f8e026|- **العرض**: ما تعرضه منطقة العرض في Sapphire: الخط الزمني أو المتتبِّع.
e4bac32e|- **الأصوات**: النوتات المتزامنة في الوضع المتعدد (مع التطابق: النوتات × التطابق 16 كحد أقصى). في وحدة SoundFont: من 1 إلى 32 (العينة الستيريو تستخدم اثنين).
5861bcbb|- **مستوى الصوت**: مستوى الآلة قبل فادر المسار.
b96c2cee|- **موجة**: شكل المذبذب: منشاري، مربع (مع عرض النبضة)، مثلث، جيبي، ضجيج.
64c25603|- **إحدى عشرة لغة** (1.5.4): ⚙ ← اللغة — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو. تتغيّر الشاشة كلها وهذا الدليل معها. وفي الخلّاطات تتلاشى القنوات بنعومة تحت الصف الذي فوقها.
"""

    private const val RU_1 = """
1|Проекты
2|Новый
3|Задачи
4|Импорт
5|Извлечь
6|Убрать
7|Экспорт
8|Экспортировать всё
9|Экспортировать сейчас
10|Параметры экспорта
11|Проверка экспорта
12|Экспортировать все песни
13|Экспорт в Kadavra
14|Отменить экспорт
15|Общие
16|Руководство
17|Что делать
18|Открыть
19|Закрыть
20|Готово
21|Отмена
22|Сохранить
23|Сохранить как
24|Сохранить здесь
25|Сохранить как шаблон
26|Загрузить
27|Удалить
28|Копировать
29|Скопировано
30|Вставить
31|Вставить здесь
32|Вставить после
33|Вставить у курсора
34|Вставить у указателя
35|Вырезать
36|Дублировать
37|Клонировать
38|Переименовать
39|Сбросить
40|Очистить
41|Отменить
42|Повторить
43|Больше
44|Меньше
45|Показать больше
46|Показать меньше
47|Оставить
48|Оставить
49|Отбросить
50|Скрыть
51|Изменить
52|Правка
53|Переместить
54|Вверх
55|Вниз
56|Переместить в
57|Объединить
58|Разделить
59|Выбрать
60|Ничего не выбрано
61|Закончить выбор
62|Создать
63|Добавить
64|Добавить:
65|Нет
66|Все
67|Оба
68|Всё
69|Да
70|Нет
71|Вписать
72|Привязка
73|Поиск
74|Название
75|Тип
76|Файл
77|Папка
78|Новая папка
79|Открыть папку
80|Создать папку здесь
81|Дата
82|Изображение
83|Выбрать изображение
84|Экран
85|Инструменты
86|Альбомная
87|Острова
88|Строка состояния
89|Облегчённые эффекты
90|Звук запуска
91|Стабильный вывод
92|Диагностика
93|Диагностика этого телефона
94|Измерить этот телефон
95|Язык
96|Скраб
97|Звук: вход и выход
98|Ноты
99|Двойное касание
100|… и отмеченные ноты
101|Вибрация
102|вибрато снято
103|Заголовок
104|Вверх/Вниз
105|Влево/Вправо
106|Папки сэмплов
107|Банки сэмплов
108|Банк сэмплов
109|В приложении
110|Воспроизвести
111|Пауза
112|Стоп
113|Вперёд
114|Цикл
115|Результат
116|Микшер
117|Индикаторы
118|Маршрутизация
119|Усиление
120|Громкость
121|Заглушить
122|Включить звук
123|Заглушить всё
124|Все каналы
125|Сбросить (без заглушения и соло)
126|Громкость мастера
127|Панорама мастера
128|Клавиши
129|Сила: мягко
130|Сила: средне
131|Сила: сильно
132|Живой режим
133|Остановить живой режим
134|Обработать
135|Предпрослушивание
136|готово
137|Размер и темп
138|Размер
139|Темп проекта
140|Кривая темпа
141|Проект
142|Как в проекте
143|Размер проекта
144|Лад
145|Тоника
146|Тактовый размер
147|Сетка
148|Блок
149|Блоки
150|Канал
151|Каналы
152|Новый канал
153|Пустой канал
154|Аудиоканал
155|Инструмент (с блоком у указателя)
156|Аудио (записать или добавить)
157|Автоматизация (строка для мастера)
158|Автоматизировать мастер
159|Другая автоматизация
160|Автоматизация
161|Автоматизировать
162|Строка автоматизации (темп, эффекты)
163|Блок здесь
164|Блоков пока нет
165|Песня
166|Новая песня
167|Паттерн
168|Клонировать канал
169|Удалить канал
170|Канал слева
171|Канал справа
172|Добавить модуль
173|Добавить в мастер
174|Инструмент
175|Эффекты
176|Эффект
177|Аудио
178|Слой
179|Новый слой
180|Убрать этот слой
181|Драм-машина
182|Осциллятор
183|Арпеджиатор
184|Модули
185|Модуль
186|Этот модуль
187|Копировать модуль
188|Копировать эффекты
189|Копировать инструмент
190|Копировать всё
191|Вставить эффекты
192|Очистить эффекты
193|Вкл.: нажмите для обхода
194|В обходе: нажмите, чтобы включить
195|Источник
196|Фильтр
197|Уровень
198|Голоса
199|Голос
200|LFO на
201|Глубина LFO
202|Глубина
203|Октава
204|Полутон
205|Точно
206|Сэмпл
207|Сэмплы
208|Срезы
209|Нормализовать
210|Реверс
211|Найти ноту
212|Высота
213|Нарастание
214|Затухание
215|Плавность цикла
216|пока клавиша нажата
217|следует за клавишами
218|Пианоролл
219|Слайд
220|Без слайда
221|Соединить слайдом
222|Кривые
223|Править ноты
224|Удалить выбранные ноты
225|Копировать выбранные ноты
226|Квантовать по сетке
227|Октавой выше
228|Октавой ниже
229|На октаву вверх
230|На октаву вниз
231|На полутон вверх
232|На полутон вниз
233|Сила нажатия
234|Длительность
235|Задач пока нет.
236|Здесь пока ничего нет.
237|Открыть этот проект
238|Переименовать этот проект
239|Импорт песен
240|Импорт папки
241|Импорт аудио
242|Импорт ZIP
243|Экспорт ZIP
244|Выбрать банк
245|Из банка сэмплов
246|Искать в телефоне
247|Пресеты
248|Трекер
249|Таймлайн
250|В модуль
251|Дорожка
252|Место
253|Спектр
254|Спектрограмма
255|1 такт
256|1 доля
257|2 такта
258|4 такта
259|8 тактов
260|16 тактов
261|2 доли
262|1/2 такта
263|1/2 доли
264|1/3 доли
265|1/4 доли
266|1/4 триоль
267|1/8 триоль
268|1/8 с точкой
269|1/16 триоль
270|1/16 триоли
271|16 (чисто)
272|A с громкостью B
273|A серый · B цвет
274|Модульный патч
275|пресет
276|A в B
277|A: до
278|B: после
279|B в A
280|WAV…
282|Вперёд
283|после
284|После (по кривой)
285|после него
286|сразу после
287|Альбом
288|Алгоритмический
289|всё выкл.
290|Alt
291|Атмосфера
292|Задержка усил.
293|Удержание усил.
294|Анализировать
295|Анализатор
296|Анализатор за кривой
297|Анализ
298|Другая волна под этим слоем
299|другая волна, те же огибающие
300|можно рисовать любые ноты
301|Арка
302|Арп
303|Гейт арпа
304|Фиксация арпа
305|Октавы арпа
306|Скорость арпа
307|Свинг арпа
308|Скорость арпеджиатора
309|Исполнитель
310|как есть
311|пока длится
312|как сыграно
313|как пресет
314|как записано
315|Асимм.
316|В конце
317|не более
318|у указателя
319|В начале
320|у курсора
321|Атака
322|Атаки
323|Аттенювертер
324|Аудио канала
325|Только аудио
326|Авто
327|Авто M
328|Автоматизировать (канал
329|Автоматизировать канал
330|Сред.
331|Ось
332|Доля B
333|Назад
334|Назад
335|Баланс
336|Полоса
337|Полосовой
338|Банк
339|Такт
340|Такты
341|Базовый голос
342|Бас
343|Доля
344|Доли
345|до
346|До (дорожка у указателя)
347|до/после: прослушать операцию
348|Колокол
349|Ниже
350|между маркерами
351|Между маркерами
352|Биполярный
353|Биты
355|Смешение
356|Синий
357|блюз
358|Подъём
360|BPM
361|Яркий
362|Яркое пространство
363|Яркость
364|Добавить
365|Коричневый
366|Шина
367|Обход
368|Кабели
369|Собор
370|Потолок
371|Центр
372|Центы
373|Кан.
374|Камера
375|Вероятность
376|Вероятность A
377|Вероятность B
378|Изменено
379|Хаос
380|хаотичный
381|Пресеты Charon
382|Глушение
383|Выбрать
384|Выбрать папку сэмплов…
385|Аккорд
386|Хорус
387|Хром.
388|хроматический
389|Классика
390|Стереть разрезы
391|Стереть огиб.
392|Стереть шаги
393|Стереть метки
394|Щелчок
395|Уровень клиппинга
396|Тактирование
397|Делитель такта
398|облако
399|Цвет
400|Цвет
401|Цвет по
402|Комментарий
403|Компрессор
404|Постоянный
405|Свёртка
406|Свёртка
407|Корр.
408|Количество
409|Течение
410|Обрезать
411|дробить
412|Крашер
413|Кривая
414|свой
415|Разброс разрезов
416|резать на громком
417|Срез
418|разрезы
420|Глубина CV
421|Демпфирование
422|Тёмное пространство
423|дБ/окт
424|Деэссер
425|Спад
426|по умолчанию
427|Удал.
428|Удал. метку
429|Удал. точку
430|Удал. точку
431|Задержка
432|Время задержки
433|Какой пресет удалить
434|Удалено
435|Плотность
436|Глубина
437|Спад глубины
438|Удержание глубины
439|Определить
440|Расстройка
441|Отклонение
442|Диффузия
443|Искаж.
444|Дизеринг (16 и 24 бит)
445|Разделить
446|Деление
447|дорийский
448|с точкой
449|вниз
450|Нарисовано
451|Драйв
452|Дрон
453|Убрать
454|Приглушение
455|Дубл.
456|дублировано:
457|Динамический EQ
458|Динамика
459|Каждый
460|Ранние отраж.
461|Эхо
462|Край: вход
463|Край: выход
464|Края
465|изменено
466|иначе
467|пусто
468|Конец
469|конец к указателю
470|Только скорость движков (около 1 мин)
471|ансамбль
472|Огиб.
473|Глубина огиб.
474|Циклы огиб.
475|Глубина огиб.
476|Фаза огиб.
477|Форма огиб.
478|Огиб. на
479|Огибающая
480|огибающие
481|EQ
482|Равно
483|равная мощность
484|Евклидов
485|События по
486|Каждые
487|Каждые 2 шага
488|Каждые 4 шага (на долю)
489|Каждые 8 шагов
490|Каждый шаг
491|Эксайтер
492|экспоненциальный
493|Экспорт в
494|Экспорт… (выбрать папку)
495|Экспорт… (выбрать место)
496|Экстрим
497|Коэффициент
498|Фейд
499|Спад
500|Семейство
501|быстро
502|Драйв ОС
503|ОС: высокие
504|ОС: низкие
505|Обратная связь
506|Обратная связь П
507|Грув
509|Заполнить пэд
510|Задержка фильтра
511|Удержание фильтра
512|Фильтры
513|Подогнать клип под
514|Ровный
515|Перевернуть
516|Флаттер
518|Глубина FM
519|Складка
520|Следовать
521|Повторитель
522|Забыть
523|фрактал
524|Кадр
525|кадров в секунду.
526|потеряно кадров
527|Свободно
528|Свободно (время в мс)
529|Заморозить
530|Заморозка (указатель стоит)
531|Заморозить на
532|Заморозка:
533|Част.
534|Из
535|Из дорожки
536|Из дорожки:
537|С такта
538|Заморожено
539|полностью
540|Полная диагностика — долгая (около 12 мин: нагрев, замедление, память)
541|Полная диагностика — быстрая (около 4 мин)
542|FX
543|Правка FX
544|Микс FX
545|Усиление B
546|Гамма
547|Промежуток
548|Гейт
549|Гейт-инструмент
550|гаусс
551|Глайд
552|Глисс.
553|Склейка:
554|Гранула
555|Позиция гранулы
556|Размер гранулы
557|Гранулы
558|Размер гранулы
559|Гранулярный
560|Грануляция
561|Зелёный
562|Рост
563|хаас
564|Зал
565|Ханн
566|сильно
567|жёсткий клиппинг
568|гармонический
569|гармонический минор
570|Обертоны
571|Гармония
572|скрыто
573|Высокие
574|Спад высоких
575|Усиление высоких
576|Полка высоких
577|Порог высоких
578|ФВЧ
579|История
580|Удары
581|Удержание
582|Длительность
583|Как играет клип
584|ФВЧ
585|Оттенок
586|Человечность
587|гибрид
588|I (медленно)
589|I + II (быстрое мерцание)
590|II (глубже)
591|импульсная характеристика
592|Вход
593|Кривая входа
594|в банке
595|Вход
596|Вставка
597|ВСТАВКИ (по порядку; сигнал проходит через каждую)
598|интерференция
599|Интервал
600|в ноты
601|Инв.
602|Инвертировать
603|Инвертор
604|ИХ
605|Длина ИХ
606|Реверс ИХ
607|Начало ИХ
608|пуст
609|отсутствует
610|Длится
611|элемент
612|элементы
613|Собственный (SoundFont или патч)
614|свой на каждой клавише
615|Дрожание
616|Соединить
617|Стыки
618|кбит/с
619|Хранить в банке
620|Сохранять при игре
621|сохранить выделение
622|Верхняя клавиша
623|Нижняя клавиша
624|Слежение за клавишами
625|Ключ: сам
626|кГц
627|Уровень набора
628|Колено
629|Лестничный
630|Фиксация
631|Микс слоёв
632|Высота слоя
633|Обучить
634|левый на оба
635|Глайд легато
636|Длит.
637|Уровень A
638|Уровень B
639|Уровень по
640|уровни
641|LFO
642|Задержка LFO
643|Глубина LFO
644|LFO двигает
645|Скорость LFO
646|Форма LFO
647|Синхр. LFO
648|Волна LFO
649|поднять на громком
650|поднять на тихом
651|Светлота
652|Лимитер
653|Лин.
654|Линейная глубина
655|Линейная FM
656|линейный
657|Связать
658|Слушать
659|Зафиксировать
660|локрийский
661|Лог.
662|Логистическое
663|Длиннее чем
664|Самый длинный
665|Упреждение
666|Низкие
667|Низкие / Средние
668|Спад низких
669|Усиление низких
670|Полка низких
671|Порог низких
672|ФНЧ
673|ФНЧ
674|LUFS
675|Разброс уровня
676|лидийский
677|Панорама M
678|Магия
679|Магнит
680|Сеть
681|мажор
682|мажорная пентатоника
683|создать
684|Компенсация
685|Молоточек
686|Карта
687|Отметить
688|Отметить ▶
689|◀ Отметить
690|Метки
691|Мастер
692|Мастер · Темп
693|Мастер · Громкость (микс)
694|Мастеринг
695|Выровнять
696|Макс. длина
697|Измерить
698|мелодический минор
699|Металл
700|Индикаторы · мастер M
701|Микрофейд
702|Средние / Высокие
703|Mid / Side
704|Усиление средних
705|Порог средних
706|MIDI
707|Мин. тишина
708|минор
709|минорная пентатоника
710|Микс
711|миксолидийский
712|Мод.
713|Глубина мод.
714|Скорость мод.
715|Режим
716|Режим по умолчанию
717|Режим:
718|Режимы
719|Модуляция
720|Моно
721|мс
722|Мастер
723|Многополосный
724|Множитель
725|ближайший
726|Новая длина
727|Новый проект из шаблона
728|далее
729|Кабелей пока нет
730|Клипов пока нет
731|нет изображения
732|Нет вставок: добавьте ниже.
733|Ни на одной дорожке Kadavra нет аудио
734|Нота не выбрана: нажмите на ноту в трекере или пианоролле
735|Нет точек: используется значение самого регулятора.
736|проблем не найдено
737|Сэмпла пока нет.
738|нет выделения
739|SoundFont пока нет
740|Спектра пока нет
741|ни на одной дорожке нет аудио
742|Нет видео
743|Шум
744|профиль шума
745|Обычный
746|Нормализовать
747|Режекторный
748|Нота
749|Изгиб ноты
750|Выраз. ноты
751|нарисованные и сыгранные ноты остаются в ладу
752|ничего
753|между маркерами ничего нет
754|ничего не меняется
755|в миксе ничего не звучит
756|нечего экспортировать
757|нечего сводить
758|нечего играть
759|ничего не записано
760|теперь в Kadavra
761|Октавы
762|из
763|такта
764|Выкл.
765|Выкл. (тишина)
766|Слабые доли (2-я в каждой паре)
767|Выкл.: тишина
768|Смещение
769|ОК
770|старые проекты
771|Вкл.
772|вкл. (трекер, пианоролл…)
773|на дорожке
774|Вкл.: задом наперёд
775|Вкл.: курсор остаётся
776|один раз, до конца
777|Атаки
778|Открыть сейчас
779|Операция
780|Порядок
781|Ориг.
782|Оригинал
783|Выход
784|Кривая выхода
785|Выход
786|ВЫХОД И ПОСЫЛЫ
787|Выход:
788|Перекрытие
789|перезаписать
790|Длина перекр.
791|Предел перекр.
792|Пэд
793|Панорама
794|Панорама A
795|Панорама B
796|Панорама по
797|Паника
798|Панорамирование
799|Патч
800|пик
801|Педаль
802|Пента
803|На долю
804|Играть
805|Фаза
806|Фазовая задержка
807|фригийский
808|Выберите картинку, чтобы превратить её в звук
809|картинка
810|Куски
811|пинг
812|пинг обр.
813|Розовый
814|Высота: верх
815|Высота: низ
816|Случайная высота
817|Пластина
818|Щипок
819|Щипковая струна
820|Полярность
821|поли ·
822|Позиция
823|Пост
824|Мощность
825|Пре
826|Предзадержка
827|Предзадержка
828|Пресет
829|ПРЕСЕТЫ ЭТОЙ СЕССИИ
830|пред.
831|предыдущий
832|Записать арп в ноты
833|Превратить в ноты
834|Вер.
835|Вероятность
836|профиль
837|проект удалён
838|проект экспортирован
839|проект импортирован:
840|Импульс
841|Ширина импульса
842|Импульсы
843|Пампинг
844|PWM
845|Качество
846|Кварт.
847|Квантовать
848|Квантовать
849|Квантайзер
850|в очереди:
851|П / Side
852|Только П
853|Л / Mid
854|Л / Моно
855|Только Л
856|Стойка
857|Рампа
858|Случайно
859|Диапазон
860|Рэтчет
861|Скорость
862|Мод. скорости
863|Соотношение
864|Сырой шум
865|чтение…
866|Запись
867|записано
868|выход записан:
869|Прям.
870|выпрямить
871|Красный
872|Красный−синий
873|Уменьшить
874|Регион
875|регионы
876|Затухание
877|Убрать (песни сохраняют свою копию)
878|Убрать шину
879|Отрендерить канал
880|Заменить
881|Резон.
882|Сброс при запуске
883|Резон.
884|Демпф. резон.
885|Соотн. резон.
886|Звон резон.
887|Настройка резон.
888|Разрешение
889|Резонанс
890|Резонатор
891|Соотношение резонатора
892|Отклик
893|Пауза
894|Восстановить
895|Перезапуск
896|Реверс
897|Реверб
898|правый на оба
899|Звучание
900|Сдвиг
901|Подъём
902|Подъём-спад
903|RMS
904|Случайное чтение
905|Высота ролла
906|Сила ролла
907|Комната
908|Комната (задаёт спад, размер и остальное)
909|Повернуть
910|Маршрут
911|Строки
912|Строк / доля
913|Строк на долю (сетка пианоролла)
914|Строк/доля
915|Строка…
916|RT60
917|Запустить
918|S-кривая
919|Пресеты Safo (цикл и длина остаются)
920|Частота дискретизации
921|СЭМПЛЫ В БАНКЕ
922|Насыщение
923|Сохранить здесь как…
924|Сохранить пресет
925|Пила
926|Привязка к ладу
927|Сканирование
928|Скраб: выкл.
929|Скраб: вкл.
930|Второй источник (другая дорожка)
931|Сид
932|сида
933|сначала выберите регион
934|выделение
935|Полутоны
936|Отправить в Sapphire (новый аудиоканал)
937|Посыл → B
938|Посылам нужна шина: + Шина выше.
939|Чувств.
940|Чувствительность
941|Последовательность
942|Секвенирование
943|Форма
944|Форма от этой точки
945|Форма…
946|Сдвиг
947|Укоротить
948|Самый короткий
949|показано
950|Перемешать
951|Side
952|Длина тишины
953|Вариация тишины
954|Тишина
955|паузы
956|Тихо
957|Синус
958|Размер
959|Вариация размера
960|Сглаживание
961|Срез
962|Нарезать брейк: разрезать
963|Нарезать брейк…
964|Срезы A
965|Срезы B
966|срезы из
967|Крутизна
968|Размытие
969|Плавно
970|мягко
971|мягкий клиппинг
972|Соло
973|Звук
974|SoundFont
975|SOUNDFONT В БАНКЕ
976|SoundFont…
977|Звуки
978|Источники
979|Пространство
980|Спектр
981|Спектральный
982|Спектральный: спектр мгновения удерживается, мягкий пэд
983|Гранула: короткая гранула повторяется, как остановленная лента
984|речь
985|Скорость
986|Кол-во скорости
987|спираль
988|отдельно (только полоса)
989|Разделить канал
990|Разброс
991|Ширина
992|Пружина
993|Меандр
994|Источник
995|стандарт
996|Начало
997|начало к указателю
998|Шаг
999|Длина шага
1000|Шаговый секв.
1001|Шаги
1002|шагов из
1003|шаги ›
1004|‹ шаги
1005|Стерео
1006|Режим стерео
1007|прямо
1008|Удар
1009|Уровень удара
1010|Струна
1011|Студия
1012|Статтер
1013|Саб
1014|Сумма
1015|сумма на оба
1016|Сустейн
1017|Поменять
1018|Нарастание
1019|Свинг
1020|симметрия
1021|Синхр.
1022|Система
1023|Теги (пусто: не записывать)
1024|Хвост
1025|Снять
1026|лента
1027|Ленточная задержка
1028|Лента: своя скорость; высота меняет скорость
1029|Отводы
1030|Цель
1031|шаблон сохранён:
1032|шаблон:
1033|Темп
1034|Блок темпа
1035|Брейк
1036|клип
1037|как в SoundFont
1038|свой у песни · тяните ↕ или введите
1039|как в проекте · тяните ↕ или введите
1040|Этот движок пока недоступен.
1041|Порог
1042|Порог
1043|Наклон
1044|Тембр
1045|Время
1046|Раз
1047|В
1048|До такта
1049|в такты
1050|в буфер обмена
1051|В Kadavra
1052|к указателю
1053|в строки
1054|К ▏
1055|Тон
1056|TPDF: прежний вариант для всех экспортов. Подходит почти всегда.
1057|Транзиент
1058|Переходы
1059|транспорт
1060|Транспонировать
1061|тремоло
1062|Треуг.
1063|Треугольник
1064|Триггер
1065|Подрезать
1066|триоль
1067|true peak
1068|Настройка
1069|две новые дорожки
1070|под указателем
1071|Унисон
1072|вверх
1073|вверх-вниз
1074|Утилиты
1075|Вариация
1076|Варьировать
1077|Простор
1078|VCA
1079|VCO
1080|Сила
1081|Сила: верх
1082|Сила: низ
1083|вибрато
1084|Видео · дорожка
1085|Вид
1086|Фиолетовый
1087|Вокодер
1088|Режим голосов
1089|Фаза голоса
1090|Гласная
1091|Блуждание
1092|Стена
1093|варп (темп)
1094|варп: следует за темпом
1095|Волна
1096|Форма волны
1097|Волновая таблица
1098|Wet
1099|Где
1100|Белый
1101|Целиком
1102|целотонный
1103|вся дорожка
1104|широко (весь звук)
1105|Ширина
1106|Окно
1107|Со звуком внутри (открывается на любом телефоне)
1108|Без звука (меньше: звуки ищутся там, где открыт)
1109|действует на
1110|работает максимум с
1111|Вау
1112|Заворот
1113|Запись
1114|Кроссфейд
1115|· фикс.
1116|· набор
1117|· ещё правки
1118|· реверс
1119|· строка
1120|· скан
1121|· ● автоматизация готова
1122|‹ Назад
1123|→ горящий вход
1124|→ маркеры
1125|→ маркеры + темп
1126|▶ A до
1127|▶ B после
1128|▶ видео · дорожка
1129|○ Метроном
1130|● Метроном
1131|● Запись
1132|+дБ
1133|−дБ
1134|Маркер
1135|Точка
1136|Очередь
1137|Посыл
1138|Разрешить папку проектов
1139|Старый канал без инструментов
1140|Режим автоматизации
1141|Карта B/A
1142|Изгиб вниз
1143|Изгиб вверх
1144|не удаётся открыть выбор:
1145|не удаётся записать запись:
1146|Скопируйте этот отчёт и отправьте его: так проблему можно исправить. Ничего не уходит с устройства само.
1147|не удалось применить результат:
1148|не удалось прочитать
1149|не удалось открыть проект:
1150|Направление
1151|Скорость движков (около 1 мин)
1152|у каждого параметра мастера своя строка
1153|всё, что звучит
1154|без модулей
1155|экспорт проекта:
1156|Размер FFT
1157|Файлы
1158|Полная диагностика — долгая (около 12 мин)
1159|нет аудио между маркерами
1160|импорт проекта:
1161|внутренняя запись не удалась:
1162|Kadavra заполнен: выберите дорожку для микса
1163|Ключ: Д
1164|слева
1165|справа
1166|Слева / Справа
1167|живому Safo нужно аудио на выбранной дорожке (или вход микрофона)
1168|Цель громкости
1169|merge: выберите дорожку B (другую дорожку с аудио)
1170|merge: нет другой свободной дорожки с аудио
1171|merge: нет другой дорожки с аудио для добавления
1172|merge: поместите аудио на другую дорожку, чтобы использовать её как B
1173|merge: не более семи источников
1174|merge: дорожке A (выбранной) нужно аудио
1175|не удалось запустить микрофон
1176|новый проект:
1177|Без дизеринга: точно для аудио, уже 16- или 24-битного; тихие фейды могут зернить.
1178|В этой сессии нет пресетов: СОХРАНИТЬ ПРЕСЕТ сохраняет патч под его именем.
1179|Папки сэмплов пока нет: выберите папки телефона со своими звуками (WAV, MP3, FLAC, OGG, M4A…).
1180|ни на одной дорожке нет аудио между маркерами
1181|ни на одной дорожке нет видео: сначала импортируйте видеофайл
1182|Пока ничего. Импортируйте .sf2: он останется здесь для всех песен.
1183|Пока ничего. Импортируйте аудиофайл или возьмите его с дорожки: он останется здесь для всех песен.
1184|не загружено:
1185|Длительность ноты
1186|в этом модуле нечего автоматизировать
1187|Удержание пика
1188|ошибка воспроизведения:
1189|нажмите «Удалить» ещё раз, чтобы удалить этот проект и его аудио навсегда
1190|запись не удалась:
1191|выберите ноту (трекер или пианоролл), чтобы рисовать её кривые
1192|Частота сессии
1193|С формой: примерно на 16 дБ меньше шума ниже 5 кГц, больше выше 12 кГц. Для 16-битных мастеров.
1194|Показать
1195|Сайдчейн
1196|slicer: на выбранной дорожке нужно аудио
1197|ВЫВОД ЗВУКА
1198|Источник B
1199|Усреднение спектра
1200|разделить: указатель не над регионом выбранной дорожки
1201|остановите задачи воспроизведения (запись, живой режим, мониторинг, обработку), чтобы сменить частоту сессии
1202|сначала остановите запись с микрофона
1203|сначала остановите запись
1204|сначала нажмите на регион на таймлайне
1205|нажмите здесь, чтобы поставить редактируемый паттерн
1206|кривая темпа вкл.
1207|этого результата больше нет
1208|Банк приложения: во всех песнях
1209|нет разрешения на микрофон: оно нужно для записи и живого входа
1210|открытый проект нельзя удалить: сначала откройте другой
1211|не удалось полностью удалить проект
1212|на выбранной дорожке нет аудио
1213|не удалось сохранить сессию:
1214|Сессия заполнена: поместить микс на (его аудио заменится)
1215|этому движку нужно аудио на выбранной дорожке
1216|дорожка длиннее примерно 3 мин (стерео): живой Safo читает её из памяти и может заикаться
1217|velazquez: сначала выберите изображение
1218|wagner: импортируйте импульсную характеристику (WAV) для свёртки
1219|wagner: микс 0, делать нечего
1220|heisenberg: микс 0 и форма выкл., делать нечего
1221|charon: менять нечего (все полосы ровные или выкл.)
1222|дождитесь выполняемой задачи
1223|сначала дождитесь выполняемой задачи (или остановите запись)
1224|сначала дождитесь выполняемой задачи
1225|дождитесь окончания выполняемой задачи
1226|Варп: растянут на клип — следует за темпом, высота отдельно
1227|сначала примените, экспортируйте или отбросьте ожидающий результат: бенчмарк занимает место обработки
1228|сначала примените, экспортируйте или отбросьте ожидающий результат: диагностика занимает место обработки
1229|−14 LUFS · стриминг
1230|−16 LUFS · подкасты
1231|−23 LUFS · вещание
1232|−9 LUFS · громкие мастеры
1233|Атаки → маркеры
1234|Кроссфейд на разрезе
1235|Удаление щелчков
1236|Удаление клиппинга
1237|Удаление фона сети
1238|Удаление хлопков и импульсного шума
1239|Точка огибающей
1240|Экспандер
1241|Фейды
1242|Подогнать под длительность
1243|Склеить в один файл
1244|Моно → стерео
1245|Шумовой гейт
1246|Шумоподавление
1247|Высота (длительность сохраняется)
1248|Убрать постоянную составляющую
1249|Повторить
1250|Фильтр гула
1251|Скорость и высота (лента)
1252|Стерео → моно-файл
1253|Темп (высота сохраняется)
1254|Очистка голоса
1255|Выразительность
1256|Растяжение
"""

    private const val MANUAL_RU_1 = """
473a0aae|# Kadavra — руководство (v{v})
f8e07987|Составлено из собственных описаний приложения: его модулей, страниц и регуляторов. В приложении: ? на панели модуля.
305fe230|## Основы
dce3f13d|- **Дорожки** расположены сверху: добавьте дорожку (+) и выберите её тип — Kadavra (аудио и его модули), Lambda (шум, дроны, изображения), Sapphire (композиция). От сессии выбранной дорожки зависит, какие модули предлагает панель.
53cd9d57|- **Модули** выбираются кнопками ‹ › сверху. У каждого есть страницы (вкладки), и сначала показываются основные регуляторы; **Показать больше** под ними открывает все страницы, группы и регуляторы (**Показать меньше** сворачивает их; запоминается для каждого модуля). Панель прокручивается, если она выше экрана. Подсказки не закрывают экран (0.75): если что-то непонятно, **?** — вверху каждого модуля и в верхнем ряду Sapphire — открывает это руководство. Двойное касание ползунка возвращает его к значению по умолчанию, а пока ползунок перетаскивают, его значение показывается над ним (с пометкой «точно», когда палец отведён от ползунка для более мелкого шага).
10610aa1|- **Волновая форма** (0.77) — место, где редактируется аудио. **Касание**: курсор воспроизведения переходит туда. **Перетаскивание** одним пальцем — прокрутка, двумя — масштаб. **Долгое нажатие на регион** выделяет его: тяните его **края**, чтобы подрезать, круглые **маркеры фейда** (верхние углы) — чтобы настроить фейды, или **нажмите и тяните** сам регион, чтобы переместить; края притягиваются к другим краям, к курсору и к маркерам. **Нажатие и перетаскивание** в любом другом месте создаёт выделение по времени, **края** которого тоже можно тянуть. Если тянуть край или фейд, отведя палец выше или ниже ряда, движение точнее (и без привязки). Кнопки над волновой формой зависят от выделения — регион (разделить, дублировать, развернуть, усиление, удалить…), выделение по времени (нарастание, затухание, тишина, обрезать по выделению, подрезать, копировать, вырезать, вставить, удалить, цикл, нормализовать; весь Twilight — отдельный модуль) — а **⋯** показывает все кнопки. Отменить ↶ и Повторить ↷ всегда на месте; скраб включается в ⚙.
0ea89635|- **В Sapphire** (0.78) **Отменить** ↶ и **Повторить** ↷ всегда в верхнем ряду: в трекере, в пианоролле, в канале, в мастере. На экране канала внизу есть **клавиатура** (**⌨ Клавиши** открывает или сворачивает её; запоминается): несколько пальцев играют аккорды, скользящий палец играет каждую клавишу, по которой проходит; − и + меняют октаву, Vel — силу нажатия. Звук идёт через инструмент, эффекты и мастер канала, так что любое изменение слышно сразу. В пианоролле у одной выделенной ноты своя точка длительности; при нескольких одна точка в правом нижнем углу выделения показывает их общую длительность (или «разная») и меняет все сразу; кольцо в правом верхнем углу пропорционально растягивает их.
af654300|- **Воспроизведение** (0.81): кнопка рядом с транспортом показывает, как идёт воспроизведение — **→ Вперёд** продолжает после конца, пока вы не остановите, **↺ Цикл** возвращается туда, откуда начато воспроизведение, когда заканчивается материал (или маркер конца). ⟳ по-прежнему зацикливает между маркерами.
06dedf82|- **Заголовки трекера** (0.81) имеют **S** (соло: звучат только каналы в соло) и **M** (заглушить) — с версии 0.86 это две круглые кнопки из светлого матового стекла, которые при включении подсвечиваются своим цветом; в горизонтальной раскладке осциллограф занимает нижнюю половину заголовка. На экране канала S стоит рядом с M. В пианоролле перетаскивание в любом месте рамки выделения двигает все выделенные ноты.
b75fb84b|- **Столбец мастера** (0.84) — первый в трекере: слева (вертикально) или сверху (горизонтально), шириной с канал: его название и осциллограф; коснитесь заголовка, чтобы открыть его экран. Это не канал, поэтому его нельзя переместить или удалить, а каналы, перетащенные на него, встают сразу после него.
f147978e|- **Автоматизация мастера блоками** (0.85): собственный столбец мастера содержит блоки его громкости — микс (0.86). Касание пустого места: + Блок здесь (четыре доли, на уровне этой точки) или + Строка автоматизации для темпа или эффектов — строками (AUTO M) рядом, как у канала. Коснитесь блока, чтобы выделить, ещё раз — чтобы рисовать; тяните, чтобы переместить; удерживайте для «Правка», «Длительность», «Удалить». Блоки одной строки не перекрываются; вне их кривая держит значение. Песня со старыми кривыми мастера получает по блоку на каждую кривую, поверх её точек (звук тот же).
d617af01|- **Новая песня начинается без каналов** (0.87): **+** трекера добавляет то, что нужно песне, по одному — блок (на новом канале инструмента, у курсора), аудио (новый аудиоканал), пустой канал, блок микса на мастере или строку автоматизации мастера. Заголовки показывают короткое имя: собственное имя канала или его номер и то, что он играет.
88450121|- **Мастер работает как канал** (0.87): касание пустого места открывает то же маленькое меню — + Блок (микс в его столбце; блок строки — в строке), + Автоматизация (темп, эффекты), Вставить; удержание и движение помечает его блоки вместе с блоками каналов (перемещаются, копируются и удаляются вместе); у выделенного блока в конце есть точка длительности.
2c5593c9|- **Вид** (0.87): Больше… → Вид: следует за указателем (только во время воспроизведения; палец на сетке ненадолго приостанавливает это) или остаётся там, где вы его оставили. Касание блока, выделения или правка никогда его не сдвигают — ни в трекере, ни в пианоролле. Имена у края уходят под растворяющуюся сторону, а не ломаются в столбик букв.
2c942752|- **Столбец канала целиком отдан его блокам** (0.85): узкой полосы громкости справа больше нет. Громкость канала автоматизируется как всё остальное: + Автоматизация → Микс → Громкость, в отдельной строке.
9c0723b4|- **Добавить после / Добавить перед** (0.85): меню канала (удерживайте его заголовок или ≡ на его экране) добавляет пустой канал сразу после него (справа или, в горизонтальной раскладке, под ним) или сразу перед ним.
9e8a5ed6|- **Действия с нотой** (0.85): Копировать, Удалить, Привязка, Больше… появляются, когда ноту удерживают, или для группы из двух и более нот — но не когда ноту рисуют или касаются. Они всплывают в стороне от кольца растяжения и точки длительности группы.
90cf1f6a|- **Пометка блоков** (0.84): удерживайте палец на сетке трекера и ведите им: блоки, над которыми он проходит, помечаются вместе (уже выделенный блок присоединяется к ним), и их окружает светлая рамка. Перетаскивание в любом месте рамки двигает их все — по времени и между каналами (блоки автоматизации остаются в своей строке). Их кнопки (0.86): **Копировать** (как они расположены), **Удалить**, **Готово**; затем в быстром меню пустого места появляется **Вставить**: первый блок — туда, в самый нижний канал — тот, остальные — как стояли. Касание пустого места отпускает их; касание блока выделяет только его. Если блок удержать неподвижно и отпустить, он по-прежнему открывает своё меню, а пустое место — быстрое меню.
4ddf678e|- **Рисование во время воспроизведения** (0.84): пока песня играет, ноты, нарисованные или сдвинутые в пианоролле, молчат (они зазвучат, когда до них дойдёт указатель); при остановке, пока ноту тянут вверх или вниз, звучит одна направляющая нота. **↺ Цикл** возвращается, как только кончается последний блок; если воспроизведение начато в тишине после него, эта тишина сначала проигрывается один раз.
5a8b65d0|- **Каналы Sapphire** изначально пусты. Коснитесь заголовка канала в трекере, чтобы открыть его экран, и через **+ Добавить** добавьте модули: инструменты (Kadavra Console, осциллятор, FM-синтезатор, щипковая струна, сэмплер, SoundFont, драм-машина, модульный патч), арпеджиатор, эффекты. Каждый модуль включается в звук на своём месте, сверху вниз, и ничто не заменяется: эффект обрабатывает то, что стоит перед ним, поэтому в цепочке осциллятор → Wagner → осциллятор второй осциллятор звучит без обработки. Перетащите блок, чтобы изменить порядок; его ≡ копирует (вставка на любой канал через + Добавить), дублирует или удаляет его.
89461f34|- **Kadavra Console** (0.63): + Добавить → Kadavra Console — собственный банк звуков приложения, округлый и мягкий, с частотой 32 кГц, как у консоли: 128 инструментов General MIDI по семействам (фортепиано, хроматическая перкуссия, орган, гитара, бас, струнные, ансамбль, медные, язычковые, флейты, синт-лиды, пэды и эффекты, этнические, ударные, звуковые эффекты), голоса Kadavra (Upright Piano, Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Spiccato Strings, Breathy Flute, Aero Pad, Sky Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle, Console Chirp) и три набора по раскладке ударных General MIDI (Console; Bossa — с щётками, римшотом и сурдо; Aero — с каплями воды и стеклом). Он играет как модуль SoundFont (огибающая, тембр, уровень) и также есть в списке SoundFont банка. Авторы: фортепиано — Salamander Grand Piano V3, Alexander Holm (CC-BY 3.0); струнные, медные, деревянные духовые и пианино — VSCO 2 Community Edition, Versilian Studios (CC0); металлофоны, арфа, клавесин, саксофон, калимба и перкуссия — VCSL (CC0); остальное синтезирует Kadavra.
c93b8052|- **Console Bank 2** (0.82): инструменты откликаются на силу нажатия. У фортепиано четыре записанные динамики, у ударных и щипковых — более мягкая и тёмная атака, у записанных инструментов — тихие и громкие дубли: играйте тише, и меняется сам звук, а не только громкость. Струнные, медные и деревянные духовые теперь записаны. Телефон звонит, пока клавиша зажата; старый звук называется Console Chirp. На максимальной силе нажатия все остальные инструменты звучат как прежде, а песни, сделанные с первым банком, сохраняют его.
8fdfb3d1|- **Каналы автоматизации** (0.64): в трекере + Автоматизация (касание пустого места) добавляет рядом с каналом канал автоматизации шириной с канал для одного из его параметров; в его заголовке написано AUTO и что он меняет, а полупрозрачная линия отмечает значение параметра по умолчанию. Его блоки показывают свою кривую; «Правка» открывает её для рисования: при включённом **✎ Рисовать** проведённый палец рисует кривую, соединяя точки прямыми (зигзаг за пальцем, без ступенек; то, над чем он прошёл, заменяется), двумя пальцами — сдвиг и масштаб; **✋ Двигать** прокручивает одним пальцем, как раньше. Касание добавляет точку, перетаскивание двигает её, удержание меняет форму (ступенька, прямая, кривые); значение по умолчанию видно как полупрозрачная линия. С версии 0.83 автоматизированные параметры дилея или реверберации рассчитываются рядом с воспроизведением, а не внутри него, так что движущаяся линия не грозит щелчком; при рендере они всё равно применяются на месте, каждый раз одинаково.
2299af3f|- **Трекер горизонтально** (0.66; в «Общем» с версии 1.2.0): Общее (⚙ на панели) → ТРЕКЕР **⇅ Вертикально** / **⇆ Горизонтально** — время слева направо, каналы строками, их заголовки слева, номера тактов сверху, каналы автоматизации — строками под своим каналом; ноты и кривые растут вверх. Всё работает так же, только повёрнуто; выбор запоминается.
5cf17098|- **Звук запуска** (0.67–0.75): когда приложение открывается и загружается, звучит звук Kadavra, и логотип оживает меньше чем за секунду — его пухлые блестящие точки слетаются со всех сторон на ударе звука, каждая живёт своей жизнью, кружат вокруг левого верхнего угла всё быстрее, а затем собираются в логотип с лёгкой отдачей, их блеск гаснет там, где рождается логотип; экран позади проступает из размытия. Ритм задаёт сам звук (а не поворот экрана). Кнопка **Звук запуска** в руководстве выключает или включает его. Точки логотипа слегка перламутровые, без тени (0.74).
a7d84768|- **Банк звуков**: импортированные SoundFont и сэмплы остаются в приложении для всех песен (+ Добавить → SoundFont или Сэмплер показывает их, вместе с «Импорт»). Модуль SoundFont крупно показывает свой пресет (‹ ›, Пресеты… с поиском) и имеет собственные огибающую, тембр и уровень; «Сохранить в банке» сохраняет модуль с его настройками. Песня копирует то, что использует.
debb07de|- **Другие форматы инструментов** (0.61): «Импорт…» в списке SoundFont принимает .sf2, **.sf3** (сжатые сэмплы декодируются) или **.zip** (или .dslibrary) с инструментами **SFZ** или **DecentSampler** и их сэмплами — каждый становится пресетом одного SoundFont в банке: сохраняются зоны клавиш и силы нажатия, базовые ноты, подстройка, громкость, панорама, петли и огибающая громкости (но не фильтры, модуляция, триггеры отпускания и кейсвитчи; из round robin — только первый).
6df584d1|- **Сэмплер**: + Добавить → Сэмплер берёт сэмпл из банка, любой аудиофайл (WAV, MP3, FLAC, OGG…) или дорожку у курсора. На странице SAMPLE перетащите S и E, чтобы оставить фрагмент, L — чтобы зациклить; Нормализовать, Найти ноту (ROOT по высоте), Развернуть, фейды, Нарезка (по транзиентам или поровну, по одной на клавишу), один раз или пока зажато, со своей высотой или по клавишам.
3f572e80|- **Драм-машина**: + Добавить → Драм-машина. PADS: 16 пэдов (коснитесь, чтобы услышать и настроить), каждый — синтезированный ударный (бочка, малый барабан, хлопок, хай-хэты, томы, римшот, ковбелл, тарелка, клаве, зап, шум, капля воды, шейкер) или сэмпл (банк, дорожка, любой аудиофайл), с подстройкой, затуханием, уровнем и панорамой; PAD: тембр, щелчок, перегруз, группа глушения (закрытый хэт глушит открытый), реверс, начало и конец сэмпла; KIT: Boom, Punch, Synthwave, Bossa (мягкая бочка, римшот, щётка, шейкер, сурдо, агого, треугольник, пандейру; немного свинга), Aero (круглая бочка, щелчок, капли воды, пузырь, стекло, колокольчик, мерцание), Crushed, Lo-fi, Trap, Techno. STEPS: сетка пэдов поверх блока канала (+ 1 такт создаёт его): касание включает или выключает шаг, удержание открывает правку — сила нажатия, вероятность, рэтчет (удар повторяется внутри шага, меняя высоту и силу), сетка (1/8, 1/16, 1/32, триоли), свинг, заполнение пэда (каждый шаг, слабые доли, доли…). Шаги — обычные ноты: трекер и пианоролл тоже их показывают. Шаг может играть свой пэд **задом наперёд** (REVERSE; клавиши на октаву и терцию выше пэдов, 52–67, играют их задом наперёд).
2278eb03|- **Брейки**: KIT → Нарезать брейк… — луп (из банка, с дорожки у курсора или из любого аудиофайла) режется по ударам или на 8 или 16 равных частей по пэдам (они глушат друг друга), подстраивается так, чтобы длиться 1, 2 или 4 такта в темпе песни, а его исходный порядок записывается в новый блок, готовый к перестановке, повторам и развороту.
83a59278|- **Stutter** (+ Добавить → Брейки и грязь): повтор доли — каждую долю, 2 доли, такт…, начиная с WHERE и длительностью HOW LONG, захватывается и повторяется фрагмент сетки GRID (от 1/4 до 1/64, триоли), каждый повтор с большим FADE и PITCH, задом наперёд по желанию, с вероятностью CHANCE, которая каждый раз решается одинаково. **Crusher**: перегруз в форму (мягкая, жёсткая, складка, выпрямление), частота дискретизации, разрядность, тембр, выход. Оба работают и на дорожках, шинах и мастере, в ритме песни.
56ed95eb|- **Synthwave** (0.62): + Добавить → **FM-синтезатор** (два оператора: RATIO, DEPTH, DEPTH DECAY, DEPTH HOLD, FEEDBACK — электропианино, колокола, басы), осцилляторы до 7 голосов в унисон (суперсо); эффекты **Chorus** (режимы I, II, I+II или свободный) и **Pump** (уровень проседает на каждой доле, 1/8, 1/2 или такте и возвращается по кривой: сайдчейн-«качание» в такт песне).
76ff0a08|- **Глубже модули, без пресетов** (0.65): звуки строятся, а не выбираются — + Добавить предлагает только модули. **Щипковая струна** (Karplus–Strong): BRIGHTNESS (от войлока до медиатора), RING (секунды до затухания на до первой октавы; низкие ноты звучат дольше), POSITION (у подставки тонко, посередине кругло); с огибающей, фильтром, LFO и модуляцией любого модуля — гитары, арфы, кото, басы, щипковые колокола. У каждого осциллятора, FM и струны есть режим фильтра **FORMANT** (три гласных резонанса: ползунок среза становится VOWEL — u o a e i — и движется вместе с огибающей фильтра, LFO и модуляцией: «говорящие» басы, хоры, свипы гласных) и **DRIVE** (насыщение после фильтра).
b02c1284|- **Настройки по страницам** (1.5.3): сначала собственные настройки студии, затем Экран, Язык (English, Português, Español, 日本語), Звук и Диагностика. Кнопка с несколькими значениями открывает их небольшой список.
b156528d|- **Стабильное воспроизведение** (1.5.2): вывод стартует с буфером, нужным этому телефону, и запоминает его, чтобы запуск и продолжение не щёлкали; лимитер мастера заранее снижает пики, поэтому ничего не клиппует; при остановке индикаторы падают до нуля. Если телефон всё ещё щёлкает: шестерёнка → **Стабильный вывод**.
a2492671|- **От края до края** (1.5.1): в горизонтальной ориентации окно занимает весь экран, а ряды кнопок никогда не съезжают (на узком экране они рисуются чуть меньше). В Kadavra и Lambda у каждого места своё время, и кнопки M нет. В канале Sapphire клавиатура видна, пока открыт инструмент или арпеджиатор.
510906e3|- **Окно приведено в порядок** (1.5.0): в горизонтальной ориентации статус стоит рядом с логотипом, а микшер занимает всю высоту справа. «Импорт» в Kadavra превращается в «Извлечь», когда у дорожки уже есть аудио. В Sapphire канал открывается одним компактным рядом (меню, имя, осциллограф, закрыть) — громкость и панорама в микшере; ряд мастера — вверху микшера. Когда трекер идёт слева направо, кнопка сетки — в его углу. У мастера есть лимитер: громкие миксы приглушаются, а не клиппуют.
b7b672c3|- **Горизонтальное окно** (1.4.0): в горизонтальной ориентации приложение — одно окно: микшер боком справа, клавиатура канала внизу; ⚙ → Острова — для старых колонок. ⚙ → Язык: Português, Español. Слайды: точка — там, куда приходит глиссандо (вбок и вверх или вниз); два пальца вбок — атака вибрато.
99d5d6ca|- **Слайды** (1.3.0): в пианоролле — Слайд на ноте, затем ∿, чтобы придать форму: тяните его, его точку, сводите пальцы для вибрато; удерживайте вторую ноту, чтобы соединить. Два быстрых касания удаляют ноту (Общее → НОТЫ). Полный экран: ⚙ → Строка состояния.
5e3e23f4|- **Один модуль за раз** (1.2.0): в канале Sapphire коснитесь названия модуля, чтобы открыть его поверх всей студии; ˅ в его заголовке (1.3.0) возвращает остальное. LFO 1 — под ENVELOPE, LFO 2 — под FILTER. Коснитесь ноты для её кнопок; удерживайте пустое место, чтобы отметить, куда вставить. Автоматизация рисуется при включённом ✎. **Горизонтальный режим** — в ⚙.
955e26ec|- **Независимые студии** (1.1.0): каждая студия играет и экспортирует сама. **⚙** в каждой студии: экспорт, скраб, настройки приложения и диагностика. **Обработать** ставит результат на место; **Прослушать** проигрывает его. **Что сделать** — за кнопкой ?. В Sapphire клавиатура открытого канала — внизу, на месте микшера.
071af147|- **Kadavra 1.0** (1.0.0): первая полная версия — всё перечисленное выше вместе.
f5336e78|- **Эффекты** (0.99.5): **Динамический эквалайзер** (+ Добавить → EQ), **Ленточный дилей** и **Convolver** (+ Добавить → Пространство), а также комнаты Wagner Studio, Spring и Vast. Convolver — самый тяжёлый эффект: на медленном телефоне держите его LENGTH коротким.
5210faa2|- **Больше звуков** (0.99.4): двенадцать новых пресетов инструментов (‹ › на многослойном инструменте), наборы ударных Lo-fi, Trap и Techno и VARIATION в SoundFont (каждая нота слегка отличается, чтобы повторы звучали «живо»).
5ea2835e|- **Инструменты сведения** (0.99.3): **Многополосный**, **Де-эссер** и **Транзиент** в + Добавить → Уровень. **Компрессор** или **Гейт** на канале может слушать другой канал: коснитесь **Ключ: свой** на его блоке, чтобы выбрать (бочка приглушает бас). В пианоролле ⋯ → **Другие правки…**: квантизация (полная или наполовину), свинг, «очеловечивание», крещендо, сила нажатия, обращение во времени, обращение по высоте, бряцание.
662170e1|- **Клавиатура и TalkBack** (0.99.2): с TalkBack каждая клавиша клавиатуры канала называется, когда палец её находит; двойное касание играет её.
76b312c2|- **Низкая задержка** (0.99.1): то, что вы играете, слышно раньше — буфер вывода настолько мал, насколько позволяет телефон. Если воспроизведение на вашем телефоне щёлкает, включите **Стабильный вывод** (кнопки руководства): буфер больше, задержка чуть выше.
24a56641|- **Песни как файлы .kdv** (0.99): Sapphire → **Проекты** хранит каждую песню как .kdv в **Documents/Kadavra/Projects** (разрешите один раз): папки, сохранить, открыть, переименовать, цвет, переместить, дублировать, удалить; **Импорт** песен или целой папки; **Экспорт** некоторых или всех, с аудио внутри или без. При открытии песня находит свои звуки в приложении, в ваших папках сэмплов или на телефоне. **Папки сэмплов** (Общее → Банк сэмплов…): любые папки телефона со звуками, сколько угодно.
716f0eec|- **Микрофон и цикл** (0.98): значок **микрофона** рядом с записью пишет в выбранное место; значок **сигнала** на панели позволяет его слышать. **Цикл** возвращается к началу, когда заканчивается последний такт.
9a34b39e|- **Видео поля** (0.97, Lambda): Экспорт… → **Видео поля** создаёт MP4 Поля — движущееся поле, точку, которую читает его звук, и сам этот звук.
fc160249|- **Console Bank 3** (0.96): у Kadavra Console ещё шесть собственных семейств — **Experimental**, **Breakcore**, **Hyperpop**, **Dreamcore**, **Эпоха консолей**, **Ностальгия** — и наборы **Breakcore**, **Hyperpop**, **Chip** и **Lo-fi**. Песни, сделанные раньше, сохраняют банк, с которым были созданы.
28ad6150|- **Окно экспорта, баланс мастера** (0.95): **Экспорт…** в Kadavra и Lambda спрашивает ЧТО, КУДА (телефон, Sapphire, банк сэмплов), ДИАПАЗОН и КАЧЕСТВО, затем **Экспортировать сейчас**. В M ползунок **M PAN** балансирует микс студии (Sapphire: MASTER PAN в его микшере). Общее → **ЗАГОЛОВКИ КАНАЛОВ**: усиление, панорама и громкость в заголовках трекера.
933dfba1|- **Wavetable** и **Granular** (0.94): + Добавить → **Wavetable** — до восьми кадров, каждый — период, нарисованный пальцем или столбиками гармоник (аддитивно); **POSITION** плавно переходит между ними (MOD → ширина импульса двигает его); Форма…, Сгладить, Рисунок ↔ Гармоники, + Кадр. + Добавить → **Granular** — сэмпл в зёрнах: GRAIN POS (линия на волновой форме), GRAIN SIZE, DENSITY, SPRAY, SCAN (0 замораживает), PITCH RAND, WIDTH; MOD → начало сэмпла двигает место зёрен.
cbe00748|- **Field** и **Biology** (0.93, Lambda): Field превращает зерно случайности в математическое поле, которое видно на его панели и слышно **гармоническим** или **ансамблевым** голосом — **свободно** (скользит всю свою длительность) или **в темпе** (BARS и STEP, который читает и ударяет его по сетке). Biology выращивает звуковой организм поверх выбранной дорожки: зёрна, резонирующие существа и эхо, которые её слушают, от силы AT START до силы AT END по кривой CURVE.
7df51e75|- **Проекты** (0.92): песни Sapphire хранятся в папках на телефоне (Kadavra/Projects): **Сохранить** (в её папку; песня также сохраняется сама через несколько секунд после каждого изменения), **Сохранить как новую…**, **Открыть**, **Переименовать** (и папку тоже), **Цвет**, **+ Новая песня**. Аудиоклипы могут длиться до двадцати минут: длиннее двух минут они читаются из памяти во время воспроизведения.
f68650c0|- **Микшер Sapphire** (0.91): до 64 каналов внизу, пока открыт Sapphire, — каждый подсвечен своим уровнем, с **M** и **S**; видно семь сразу, остальные уезжают под мастер. Удерживайте полосу: **Заглушить все** или **Сбросить**. Столбец справа — громкость выбранного канала (или мастера, если выбран M); **Усиление · Панорама · Громкость** открывает его ползунки. Студии переключаются кнопками под заголовком (KADAVRA, SAPPHIRE, LAMBDA).
"""

    private const val MANUAL_RU_2 = """
8b0f0a2c|- **Три студии** (0.90): заголовок закреплён — Kadavra, Sapphire, Lambda — и касание открывает студию там, где вы её оставили. У каждой свои семь мест: **1–7** в микшере (касание открывает место; пустые темнее) и **M** — микс студии с собственным мастером. **Экспорт…** в Kadavra и Lambda отправляет это аудио, микс или всё аудио на телефон, в Sapphire (новый аудиоканал) или в банк сэмплов. Sapphire хранит проекты.
5fd0dd58|- **Общее** (0.89): ⚙ у трекера — темп песни, размер, строк на долю и лад; **Экспорт…** (микс песни, каждый канал или MIDI; такты; в папку телефона, в Kadavra или в банк сэмплов; WAV 16, 24 или 32 бит с плавающей точкой), **Импорт…**, **Банки сэмплов…**. Новые каналы добавляются **+** после последнего канала и **+** на строке после выбранного. Блок, группа или нота, перетащенные к краю, ведут вид за собой.
6c00903e|- **Банки сэмплов** (0.89): папки со звуками на телефоне, внутри один раз выбранной папки Kadavra. У каждого есть имя (имя его папки: переименование банка переименовывает папку) и цвет. + Аудио у аудиоканала: **Импорт аудио** (напрямую), **Импорт в банк сэмплов**, **Импорт из банка сэмплов** («Новый» добавляет файл и хранит его там).
bd2a8b21|- **Движение** (0.88; его раздел убран в 1.1.0 — звуки сохраняют свои движения, MOD двигает параметры): раздел **MOTION** слоя осциллятора, FM или струны имеет вкладку на каждый параметр — VOL, CUT, RES, PITCH, PAN, PW, RESO — у каждой есть **огибающая** (задержка, атака, удержание, спад, сустейн, затухание, глубина в единицах параметра) и **LFO** (форма — синус, треугольник, пила, меандр, случайная, дрейф, рампа — скорость или темп, задержка, атака, глубина, глобальный: все ноты на одном LFO или у каждой свой). График рисует движение; • отмечает вкладки, где что-то движется. SOURCE → **+ Волна** добавляет под слой до трёх волн (форма, интервал, подстройка, уровень), все под его огибающими и фильтром. FILTER → **РЕЗОНАТОР**: гребенчатый фильтр, настроенный на ноту (отношение, полутоны, звон, демпфирование). В заголовке звука есть **+ Слой** — слой со своей схемой.
28140fa5|- **Аудиоканалы**: + Канал → Аудиоканал (или + Добавить на пустом канале → Аудиоканал). Его клипы — аудио, без нот: **● Запись** пишет микрофон от курсора, пока играет песня (используйте наушники), или возьмите аудио из банка, с дорожки Kadavra или из любого файла (Импорт…); в трекере пустое место канала предлагает + Аудио здесь. Клип двигается и меняет размер как блок. На экране канала: GAIN, PITCH, MODE — **лента** (своя скорость; высота её меняет) или **warp** (растянут по клипу: следует темпу и сетке, высота отдельно; FIT на 1–16 тактов), LENGTH — сколько длится, START — в файле, фейды, REVERSE, LOOP. Эффекты и автоматизация — как на любом канале.
5e82ebb9|- **Рэтчеты на любой ноте**: RATCHET, ROLL PITCH и ROLL VELOCITY — на странице NOTE (и в шаге сетки ударных).
5ddf729e|- **Что сделать** (за кнопкой ?) перечисляет задачи («растянуть звук», «очистить шум», «сделать дрон», «написать песню») и открывает студию и модуль, которые их выполняют.
22e721ff|- **Обработать** просчитывает модуль на дорожке (или в диапазоне) и ставит результат на место («Отменить» возвращает); **Прослушать** проигрывает короткий фрагмент.
7ff308cb|- **Импорт/экспорт**: WAV, FLAC или Opus; частота дискретизации, дизеринг, моно, теги и мастеринг — в **Параметрах**; каждый просчитанный экспорт измеряется и считывается обратно.
c892db9c|- **Каждое место само по себе**: в Kadavra и Lambda каждое место слышно и видно в своём времени (1.5.1: без M); индикаторы — в разделе **Индикаторы**.
e9a1d0a5|- **Конфиденциальность**: у Kadavra нет доступа к интернету, и оно ничего не собирает; проекты и записи остаются на телефоне.
0ae3a4da|## Mouton
c3184fc5|Спектральное растяжение времени: Extreme (плавные облака, до 100x) или Vocoder (атаки сохраняются, заморозка, размытие, высота).
3144e2be|### РАСТЯЖЕНИЕ
15ff8b0d|Режим, во сколько раз звук становится длиннее, и (Extreme) его окно и зерно случайности или (Vocoder) высота.
8f4e9c9b|### ВОКОДЕР
9bd4e913|Анализ вокодера (размер FFT, перекрытие, окно), размытие и спектральная заморозка.
b1c5c1c1|### СРЕЗЫ (расширенные)
b604dee9|Нарезает вход на фрагменты и переставляет их, прежде чем этот модуль его обработает (предварительный этап).
4b262dc1|### Регуляторы
fbe8b9fe|- **АТАКИ**: Vocoder: атаки сохраняются как есть, а не размываются растяжением.
106a7694|- **КОЭФФИЦИЕНТ**: На сколько фрагментов режется вход перед обработкой (от 2 до 512); они переставляются случайно (с зерном).
47358db3|- **FFT**: Размер анализа Vocoder: больше — точнее высота, мягче пэды; меньше — чётче ритм. Auto — по частоте дискретизации.
00fe1d85|- **ЗАМОРОЗИТЬ**: Vocoder: удерживает звук в точке «Заморозить на» на это время (0 — без заморозки); остальное звучит растянутым.
d01c4911|- **ЗАМОРОЗИТЬ НА**: Где держится спектральная заморозка: 0 — начало, 1 — конец материала.
7dbf3732|- **РЕЖИМ**: Extreme: Paulstretch (плавные облака, любая длительность). Vocoder: фазовый вокодер, сохраняющий атаки, с заморозкой, размытием и высотой.
06e708cd|- **ПЕРЕКРЫТИЕ**: Перекрытие Vocoder: 8× мягче на сильных растяжениях, 4× легче.
9a6c82a8|- **ВЫСОТА**: Vocoder: сдвигает высоту в полутонах, сохраняя длительность.
c44bf98c|- **СИД**: Зерно случайности: одинаковый сид с одинаковыми настройками всегда даёт тот же результат; смените его для новой вариации.
d45965fc|- **ФОРМА**: Окно Vocoder: Hann (по умолчанию) или Blackman-Harris (чище разделяет близкие обертоны).
d80cecf0|- **СРЕЗЫ**: Включает или выключает предварительную нарезку. Выключено: модуль обрабатывает вход как есть.
d118e6c9|- **РАЗМЫТИЕ**: Vocoder: размывает спектр во времени; больше — более размыто и призрачно.
f647d032|- **РАСТЯЖЕНИЕ**: Коэффициент длительности, от 1x до 100x. 8x превращает 10 с в 80 с. Высота не меняется; атаки растворяются в текстуре.
9fcbded2|- **ВАРИАЦИЯ**: Насколько различаются длины фрагментов: 0 — равные, 1 — длины меняются до ±90%.
2d4867b0|- **ОКНО**: Окно анализа, от 0,05 до 1 с. Короткие окна сохраняют ритм, но звучат зернисто; длинные дают плавные размытые дроны.
5dc71550|## Safo
e7c359db|Продвинутый гранулярный синтез: тысячи крошечных зёрен, читаемых с дорожки или микрофона, офлайн («Обработать») или вживую («Вживую»).
efc2075b|### ГРАНУЛЯЦИЯ
5d73b5f2|Сами зёрна: их размер, сколько в секунду, насколько они разбросаны во времени, пространстве и по высоте.
9f9d6be7|### ФОРМА ВОЛНЫ
7ae1b479|Откуда в источнике читаются зёрна: область цикла, скорость чтения, режим чтения и длительность результата.
c1f6a965|### ОГИБ. (расширенные)
4ac5e508|Форма огибающей каждого зерна: как оно нарастает и затухает.
72f37989|### FX (расширенные)
e0d88d00|Эффекты после зёрен: эффекты «Магия», реверберация и заморозка.
b43f6b5d|### ФОРМА (расширенные)
e035d2de|Каждое зерно: свой фильтр, случайный уровень, позиции с привязкой к точкам, вероятность звучания.
cf1a1db5|### МОД. (расширенные)
5ad0ae27|LFO и огибающая на всю длительность, каждая двигает позицию, высоту, размер, плотность, панораму или фильтр.
06d8fdfd|### СЛОЙ
380aae55|Второй источник в миксе (другая дорожка) и пресеты Safo: выбрать, сохранить, удалить.
e9531dfd|### ИГРАТЬ
2767b25f|Крупные регуляторы для живой игры: пэд (по горизонтали — где читать, по вертикали — высота) и ЗАМОРОЗИТЬ.
f57ef487|### ВХОД (расширенные)
919d3d86|Вживую с микрофона: длина гранулируемого окна и насколько позади самого свежего звука оно заканчивается.
c94e34a8|- **ГЛУБИНА**: Сколько эффекта «Магия» применяется, от 0 до 1.
6455612a|- **НАЗАД**: Микрофон: насколько позади самого свежего звука заканчивается окно, от 0 до 600 с; дальше 1 мин нужна запись.
319d1913|- **ВЕРОЯТНОСТЬ**: Вероятность, что зерно прозвучит: меньше — более редкие, рваные текстуры.
fa695b61|- **РАЗБРОС РАЗРЕЗОВ**: Частота фильтра каждого зерна случайно смещается до этого числа октав: искрящееся, разнообразное облако.
6598e4b5|- **СРЕЗ**: Частота фильтра зёрен.
cede8f83|- **СПАД**: Экспоненциальное затухание внутри каждого зерна: 0 — нет, 1 — сильное (ударные зёрна).
b216b330|- **УДАЛИТЬ**: Удаляет один из ваших пресетов.
23f20213|- **ПЛОТНОСТЬ**: Зёрен в секунду, от 1 до 500 Гц. Низкие значения дают отдельные щелчки или ноты, высокие — сплошное облако.
fbf12d48|- **ОТКЛОНЕНИЕ**: Случайная задержка начала каждого зерна (от 0 до 1 интервала между зёрнами): 0 — ровная пульсация, 1 — разброс.
876e7dea|- **КОНЕЦ**: Конец области цикла в источнике (время).
b70d2c3c|- **ОГИБ.**: Внутренняя огибающая зерна: Hann (плавная), треугольник, Gauss (мягкая и узкая) или прямоугольник (жёсткие края, щелчки).
4c5c4f8c|- **ЦИКЛЫ ОГИБ.**: Сколько раз огибающая повторяется внутри одного зерна: больше циклов — тремоло внутри зерна.
cd538a33|- **ГЛУБИНА ОГИБ.**: Насколько (и в какую сторону) огибающая двигает цель (0 — выкл.).
4e2025ce|- **ФАЗА ОГИБ.**: Где огибающая зерна начинается в своём цикле (от 0 до 1).
2577f02c|- **ФОРМА ОГИБ.**: Форма огибающей: подъём, спад или подъём, затем спад.
2b438e17|- **ОГИБ. НА**: Что двигает огибающая на всю длительность (вживую она повторяется).
67e0afe5|- **ФИЛЬТР**: Каждое зерно через свой фильтр: ФНЧ (темнее), ФВЧ (тоньше) или полосовой (полоса с высотой).
0537e2c5|- **ФОКУС**: Режим PROB: насколько зёрна собираются на самых громких местах (позиции выбираются пропорционально уровню^(3 x ФОКУС)).
1ba1a1fd|- **ЗАМОРОЗИТЬ**: Вживую: удерживает текущую реверберацию и материал, пока звучит.
7c676c70|- **ЗАМОРОЗИТЬ НА**: Офлайн: замораживает реверберацию на этой доле результата и даёт ей звенеть («выкл.» — никогда).
682ac787|- **ГЛИСС.**: Скольжение высоты внутри каждого зерна, в полутонах от начала до конца.
a74b94ad|- **ГРАНУЛЫ**: Ритмический рисунок: сыграть столько зёрен, затем пропустить ТИШИНА зёрен.
ecda96f5|- **РАЗМЕР ГРАНУЛЫ**: Длина каждого зерна, от 5 мс до 1 с. Короткие жужжат и размывают высоту; длинные сохраняют узнаваемость источника.
07dd5742|- **ДРОЖАНИЕ**: Быстрое случайное колебание высоты каждого зерна, до ± этого числа полутонов.
4104916c|- **СЛОЙ**: Второй источник для «Обработать»/«Прослушать»: другая дорожка с аудио, подмешиваемая через МИКС СЛОЁВ.
a3e1e28a|- **МИКС СЛОЁВ**: Подмешиваемый второй источник (СЛОЙ: другая дорожка) со своим сидом («Обработать»/«Прослушать»).
4c79ae96|- **ВЫСОТА СЛОЯ**: Высота второго источника, прибавляется к ВЫСОТЕ.
1a3ca691|- **ДЛИТЕЛЬНОСТЬ**: Длительность офлайн-результата в секундах («Обработать» и «Прослушать»).
b31674d3|- **ГЛУБИНА LFO**: Насколько LFO двигает цель (0 — выкл.). Применяется в момент старта каждого зерна — без щелчков.
fedca71c|- **СКОРОСТЬ LFO**: Как быстро движется LFO.
5293fc32|- **LFO НА**: Что двигает LFO: позицию чтения, высоту, размер зерна, плотность, панораму или фильтр зерна.
ba839998|- **ВОЛНА LFO**: Волна LFO: синус, треугольник или случайный уровень на каждый цикл.
94c10732|- **ЦИКЛ**: Режим облака: что происходит на краях цикла: возврат к началу, туда-обратно или туда-обратно с зёрнами, читаемыми задом наперёд на обратном пути.
d89d58d3|- **РАЗБРОС УРОВНЯ**: Уровень каждого зерна случайно снижается до этой величины: неровные, естественные облака.
5fe545c3|- **МАГИЯ**: Эффект на зёрнах: хорус, тремоло, расширение Хааса, фазовый дилей или вибрато.
4833673b|- **ПАНОРАМИРОВАНИЕ**: Случайная позиция влево/вправо для каждого зерна: 0 — по центру, 1 — полный разброс.
e27805d5|- **ВЫСОТА**: Транспозиция каждого зерна в полутонах, передискретизацией.
83c8cd48|- **ПРЕСЕТ**: Отправные точки (облако, мерцание, дождь, заикание, замороженный пэд…) и сохранённые вами пресеты; цикл и длительность остаются.
5b1573a2|- **КВАНТОВАТЬ**: Позиции чтения привязываются к этому числу точек цикла (0 — куда угодно): ритмичные, повторяющиеся зёрна.
ffda2483|- **РАМПА**: Наклоняет огибающую зерна: отрицательно — быстрая атака и долгое затухание, положительно — медленное нарастание и быстрый конец.
931428d8|- **РЕЗОН.**: Резонанс фильтра зёрен.
11974120|- **РЕВЕРБ**: Количество реверберации на облаке зёрен, от 0 до 1.
9082b556|- **РЕВЕРС**: Вероятность, что зерно будет прочитано задом наперёд, от 0 до 1.
10124af1|- **СЛУЧАЙНОЕ ЧТЕНИЕ**: Случайный сдвиг места чтения каждого зерна, в долях цикла: 0 — следует за курсором, 1 — в любом месте цикла.
e5cf9821|- **S&H**: Выборка с удержанием: случайные значения (сдвиг чтения, панорама, высота) выбираются заново только каждые N зёрен (1 — каждое зерно).
1c11b00f|- **СОХРАНИТЬ**: Сохраняет настройки Safo как пресет этой сессии (новый или вместо одного из ваших).
a5035023|- **ТИШИНА**: Ритмический рисунок: зёрна, пропускаемые после каждой группы ГРАНУЛЫ. 0 — без пауз.
5b303b91|- **ПЛАВНО**: ФНЧ на выходе (Гц); «выкл.» на 20 кГц. Смягчает резкие или щёлкающие облака зёрен.
c03556e8|- **ИСТОЧНИК**: Откуда читают зёрна: CLOUD проходит по циклу со СКОРОСТЬЮ; PROB предпочитает громкие места (ФОКУС); FIELD дрейфует, двигая чтение и высоту (TURB).
eb87938f|- **СКОРОСТЬ**: Режим облака: как быстро позиция чтения проходит по циклу (1 — исходная скорость, 0 — заморожено, отрицательно — назад).
b7affdb3|- **ШИРИНА**: Постоянный случайный сдвиг высоты для каждого зерна, до ± этого числа полутонов (облако, похожее на аккорд).
7be466e0|- **НАЧАЛО**: Начало области цикла в источнике (время).
a376673f|- **TURB**: Режим FIELD: скорость и турбулентность точки, которая ведёт позицию чтения и высоту.
4a33a9af|- **ОКНО**: Микрофон: длина аудио, которое читают зёрна, от 2 до 120 с. Больше минуты — нужна идущая запись.
593fa5c0|## Charon
ea638533|Параметрический эквалайзер: восемь полос (колокол, полки, срезающие фильтры, режектор, наклон) в виде кривой, с анализатором, M/S и L/R.
f3795102|### ПОЛОСА
080b6e97|Открытая полоса: вкл., тип, частота, усиление, Q, крутизна, сторона и соло. Тяните её точку на кривой.
ad331ffd|### EQ
bb22e283|Весь эквалайзер: стереорежим, выход, сравнение A/B, пресеты, анализатор, сброс.
3ea65873|- **A/B**: Переключает между двумя настройками, A и B, для сравнения; та, что не звучит, сохраняется.
d08e5e36|- **АНАЛИЗАТОР**: Спектр за кривой: дорожка у курсора до Charon, после него, оба или выкл.
7ea7f920|- **КОЛОКОЛ**: Колокол (пик): поднимает или опускает область вокруг своей частоты.
b888567c|- **ПОДЪЁМ**: Подъём (+) или срез (−) полосы 1, ±24 дБ: колокола, полки и наклон. У срезающих фильтров и режектора его нет.
130ed3fc|- **BP**: Полосовой: оставляет только область вокруг своей частоты.
58b4c046|- **КОПИРОВАТЬ**: Копирует звучащую настройку в другую (A в B или B в A).
c1ce2ef9|- **ЧАСТ.**: Частота полосы 1, от 20 Гц до 20 кГц: центр колокола, режектора или полосового фильтра; точка перегиба полки или срезающего фильтра.
eb6e7153|- **HI**: Высокочастотная полка: поднимает или опускает всё выше своей частоты.
ac8019b3|- **ФВЧ**: Фильтр высоких частот: убирает всё ниже своей частоты (от 12 до 48 дБ на октаву).
0024387f|- **LO**: Низкочастотная полка: поднимает или опускает всё ниже своей частоты.
fcb3ef9b|- **ФНЧ**: Фильтр низких частот: убирает всё выше своей частоты (от 12 до 48 дБ на октаву).
1b200a7a|- **РЕЖИМ**: Стерео: каждая полоса на обоих каналах. Лево/Право: полосы по каналам. Mid/Side: полосы на центре (L+R) или на боках (L−R).
06c0cb80|- **РЕЖЕКТОРНЫЙ**: Режектор: вырезает узкую область (гул, свист, резонанс).
fda7999e|- **ВКЛ.**: Полоса 1 включена или выключена; выключенная ничего не делает (её настройки сохраняются).
3b674b71|- **ВЫХОД**: Уровень после полос, ±24 дБ: чтобы громкость до и после совпадала (A/B на слух, а не по громкости).
6ac9b22a|- **PK**: Колокол (пик): поднимает или опускает область вокруг своей частоты.
54889451|- **ПРЕСЕТ**: Отправные точки (голос, срез низа, воздух, режектор гула, M/S…) и сохранённые вами пресеты.
4324a72f|- **Q**: Ширина полосы 1, от 0,1 до 18: низкое — широко и мягко, высокое — узко (колокола, режектор); у срезающих фильтров выше 0,71 появляется резонансный пик.
1270783e|- **СБРОСИТЬ**: Все полосы возвращаются к значениям по умолчанию (ровно), режим Стерео, выход 0 дБ.
e55dc738|- **СОХРАНИТЬ**: Сохраняет звучащую настройку как пресет этой сессии (новый или вместо одного из ваших).
d543855b|- **SIDE**: В режиме Лево/Право или Mid/Side: полоса 1 работает на обеих сторонах, только слева (или mid) или только справа (или side).
9b0e5165|- **КРУТИЗНА**: Крутизна полосы 1 как ФВЧ или ФНЧ: 12, 24, 36 или 48 дБ на октаву.
db0d9234|- **СОЛО**: Слушайте одну полосу отдельно (её область как полосовой, или сам срезающий фильтр), чтобы найти, что вырезать. «Обработать» это не учитывает.
e73de0f2|- **НАКЛОН**: Наклон: ярче или темнее, поворачивая весь спектр вокруг своей частоты.
88310cc6|- **ТИП**: Форма полосы 1: колокол, низкая или высокая полка, ФВЧ или ФНЧ, полосовой, режектор или наклон (наклоняет весь спектр вокруг своей частоты).
12d13631|## Wagner
7d7953cc|Реверберация: помещения (комната, зал, пластина, камера, собор, атмосфера) или свёртка с импульсной характеристикой в WAV.
cb711ddd|### ПРОСТРАНСТВО
f1048ced|Режим, помещение, его спад, размер, преддилей, диффузия, модуляция, ширина и микс.
ff1a3101|### ЦВЕТ
eb8d9db3|Ранние отражения, спад низких и высоких, демпфирование, приглушение, заморозка и реверс.
988f014b|### ИХ
96a7827a|Свёртка: импортируйте импульсную характеристику в WAV, обрежьте, нормализуйте или разверните её.
d43aa4c2|- **ДЕМПФИРОВАНИЕ**: Поглощение высоких, от 0 до 0,95: выше — темнее, мягче стены.
297cc61b|- **ДИФФУЗИЯ**: Диффузия раннего звука, от 0 до 1: низкая — отдельные эхо, высокая — гладкая пелена.
b98bba25|- **ПРИГЛУШЕНИЕ**: Убавляет реверберацию, пока сухой звук громкий, и даёт ей расцвести в паузах: чётче слова и атаки.
b374f9ff|- **РАННИЕ ОТРАЖ.**: Ранние отражения против поздней реверберации: 0 — только хвост, 1 — только первые отражения (близость, стены помещения).
d71ea7fd|- **ЗАМОРОЗИТЬ**: Удерживает реверберацию как есть, бесконечно; новое больше не входит. Пэд из любого момента.
28afa8a6|- **СПАД ВЫСОКИХ**: Сколько звучат высокие относительно времени спада: ниже ×1 хвост темнеет по мере затухания (выше 3 кГц), как в настоящих помещениях.
a29d4aa0|- **ИМПОРТ**: Выбирает WAV как импульсную характеристику (копируется в проект); режим переключается на свёртку.
d8a1bc3c|- **ДЛИНА ИХ**: Использует только эту часть импульсной характеристики (выкл. — всю, до 20 с): хвост короче.
16321f9f|- **РЕВЕРС ИХ**: Проигрывает импульсную характеристику задом наперёд: пространство нарастает, а не угасает.
ce385702|- **НАЧАЛО ИХ**: Пропускает начало импульсной характеристики (тишину перед ней или прямой звук).
876cbbac|- **СПАД НИЗКИХ**: Сколько звучат низкие относительно времени спада: ×2 — вдвое дольше ниже 200 Гц (тепло), ×0,5 — вдвое короче (плотно).
4477999c|- **МИКС**: Баланс сухого и обработанного звука, от 0 до 1.
d722ada8|- **МОД.**: Медленная модуляция линий задержки, от 0 до 1: убирает металлический звон и добавляет мерцание, похожее на хорус.
bc8b994d|- **РЕЖИМ**: Алгоритмический (помещения) или свёртка: звучание реального пространства или устройства по импульсной характеристике в WAV.
2a40904c|- **НОРМАЛИЗОВАТЬ**: Приводит импульсную характеристику к стандартной энергии, чтобы громкость не зависела от того, как она записана.
bc43655e|- **ПРЕДЗАДЕРЖКА**: Пауза перед началом реверберации, от 0 до 250 мс (отделяет сухой звук от помещения).
d344e049|- **РЕВЕРС**: Обратная реверберация (только «Обработать»): хвост нарастает к каждому звуку, а не следует за ним.
c06ba83c|- **КОМНАТА**: Помещение: его задержки и ранние отражения. Выбор помещения также задаёт спад, размер, преддилей и остальное, что оно подсказывает.
b28737a7|- **RT60**: Время спада: за сколько секунд реверберация затухает на 60 дБ, от 0,1 до 30 с.
2ad85713|- **РАЗМЕР**: Размер помещения, от 0,3 до 3: масштабирует длины задержек (больше — просторнее, эхо реже).
a1f2aac5|- **ХВОСТ**: Дополнительное время после входа, чтобы реверберация успела затихнуть, от 0 до 30 с.
2c530e2a|- **ШИРИНА**: Стереоширина реверберации, от 0 (моно) до 1.
0e999bf6|## Heisenberg
c8b50b95|Дилей и искажение в одном: эхо, которое можно фильтровать и сдвигать по высоте на каждом повторе, плюс насыщение, складывание волны и понижение разрядности.
50995c7c|### ЗАДЕРЖКА
9fe26897|Эхо: время (свободное или в темпе), обратная связь по сторонам, микс, пинг-понг, отводы.
1af9ee07|### ЦИКЛ
bbe30979|Что происходит с каждым повтором: фильтры, высота, насыщение, плавание; заморозка; хвост.
3ada231e|### ИСКАЖ.
c81e36fa|Искажение: форма, драйв, микс, уровень, понижение разрядности и передискретизация 2x/4x.
bd2639d6|- **БИТЫ**: Разрядность биткрашера, от 1 до 16 бит (меньше — грубее).
9af4f2f3|- **BPM**: Темп, которому следуют синхронизированные задержки (темп сессии, задаётся при запуске).
ef742271|- **ДРАЙВ**: Насколько сильно сигнал вгоняется в кривую, от 0 до 1.
94d434b2|- **ДРАЙВ ОС**: Насыщение внутри петли: каждый повтор чуть грязнее и круглее.
ede45d0a|- **ОС: ВЫСОКИЕ**: ФВЧ в петле эха (от 20 Гц до 2 кГц, «выкл.» на 20 Гц): каждый повтор становится тоньше.
ce26c5f2|- **ОС: НИЗКИЕ**: ФНЧ в петле эха (от 200 Гц до 20 кГц, «выкл.» на 20 кГц): каждый повтор становится темнее.
90c60836|- **ОБРАТНАЯ СВЯЗЬ**: Сколько от каждого эха возвращается: 0 — одно эхо, 0,95 — очень длинные шлейфы.
09fad644|- **ОБРАТНАЯ СВЯЗЬ П**: Обратная связь правой стороны, когда СВЯЗАТЬ выключено: повторы, которые на одной стороне длятся дольше.
a6b738fc|- **ГРУВ**: С СИНХР.: ровно, с точкой (×1,5) или триоль (×2/3).
16ef66a7|- **ЗАМОРОЗИТЬ**: Удерживает то, что в задержке, и повторяет бесконечно; вход больше не поступает.
4f9110bc|- **УРОВЕНЬ**: Выходной уровень после искажения, от -24 до +12 дБ.
e22c0879|- **СВЯЗАТЬ**: Вкл.: обе стороны повторяются с ОБРАТНОЙ СВЯЗЬЮ. Выкл.: у правой стороны своя величина (ОБРАТНАЯ СВЯЗЬ П).
4d61c835|- **МИКС**: Баланс сухого звука и эха, от 0 до 1.
cfb0abd0|- **ГЛУБИНА МОД.**: Колеблет время задержки до этой величины: повторы как у хоруса или ленты.
f71ba03c|- **СКОРОСТЬ МОД.**: Как быстро ГЛУБИНА МОД. колеблет время.
cbd78e06|- **ПОРЯДОК**: Идёт ли искажение до (pre) или после (post) задержки.
5574ee19|- **ПИНГ**: Пинг-понг: эхо чередуется между левым и правым каналом.
91e583fd|- **КАЧЕСТВО**: Обрабатывает искажение на частоте ×2 или ×4: HARD и FOLD перестают давать резкий алиасинг. Чуть больше нагрузки на процессор.
c5ee89b6|- **СКОРОСТЬ**: Удержание отсчётов биткрашера, от 1 до 64 (больше — ниже эффективная частота дискретизации).
346c8aa1|- **ФОРМА**: Кривая искажения: мягкое ограничение, жёсткое, асимметричное, складывание волны или понижение разрядности. Передискретизации пока нет: жёсткое, складывание и понижение дают алиасинг.
2d4f039f|- **СДВИГ**: Сдвиг высоты, применяемый снова на каждом повторе, от -12 до +12 полутонов (восходящие или нисходящие спирали).
b6a31242|- **СИНХР.**: Задержка как длительность ноты в темпе сессии (1/4 — одна доля). Свободно: ВРЕМЯ в мс.
e2e63e62|- **ХВОСТ**: Дополнительное время после входа, чтобы эхо успело затихнуть, от 0 до 10 с.
36ccd732|- **ОТВОДЫ**: От 1 до 4 эхо, равномерно распределённых во времени, по очереди по сторонам, последние громче: ритмические рисунки.
d344d8cb|- **ВРЕМЯ**: Время между эхо, от 1 до 2000 мс.
ff74207b|## Guglielmo
acc79453|Генератор шума и дронов (аудио не нужно): банк резонансных фильтров, стена микроосцилляторов, хаос и обратная связь.
63c64c93|### БАНК
1133c353|Резонансный банк: шум звенит на обертонах основной ноты.
a8531c1f|### СТЕНА
b25014da|Стена слегка расстроенных осцилляторов вокруг гармоник.
224a6e30|### ХАОС (расширенные)
40d5637c|Хаотичное движение высот (Lorenz, Rössler, Hénon, логистическое), случайные блуждания, петля обратной связи.
0825730f|### УДАР
007cc859|Ударные струны, колокола или металлические бруски поверх дрона: что ударяет, как часто, как долго звенит.
145e870c|### ВЫХОД
384b4e44|Длительность, стереоширина, уровень, фейды и сид результата.
e329438f|- **ЯРКИЙ**: Ярче: высокие обертоны звучат дольше и громче.
16dfc229|- **ХАОС**: Насколько аттрактор Лоренца изгибает высоты, от 0 до 1 (примерно до ±3 полутонов).
273f7de3|- **ЦВЕТ**: Цвет этого шума, от 0 — белый (яркий) до 1 — коричневый (тёмный).
e4950aa4|- **ЦВЕТ**: Цвет шума: белый (ровный), розовый (−3 дБ/окт), коричневый (−6), синий (+3), фиолетовый (+6); Смесь — смешивание ЦВЕТА, как раньше.
ae795fb4|- **КОЛИЧЕСТВО**: Число микроосцилляторов в стене, от 0 до 128.
"""

    private const val MANUAL_RU_3 = """
1a1e99f4|- **ЭКСАЙТЕР**: Чем по ним ударяют: щипок (резко), всплеск шума (с придыханием) или молоточек (мягко).
fd798f77|- **ФЕЙД**: Нарастание и затухание, в секундах.
1cb5fbe4|- **ОБРАТНАЯ СВЯЗЬ**: Насыщающая перекрёстная петля обратной связи, от 0 до 1: добавляет вой и шероховатость.
c4778422|- **УДАРЫ**: Примерно сколько ударов в секунду (со случайными интервалами).
6fb09a89|- **ДЛИТЕЛЬНОСТЬ**: Длительность результата в секундах.
3d8b4138|- **УРОВЕНЬ**: Уровень стены микроосцилляторов, от 0 до 1.
98af5eb2|- **РЕЖИМЫ**: Сколько обертонов основной ноты звенит, от 1 до 16.
b0afe9de|- **ШУМ**: Уровень шума, возбуждающего банк, от 0 до 1.
30c4eda2|- **Q**: Резонанс банка, от 5 до 1000: выше — чище, свистящие тона.
cf43b9fa|- **СКОРОСТЬ**: Скорость хаотичного движения, от 0,01 до 10 (1 — естественная скорость).
4fd8da1b|- **СЫРОЙ ШУМ**: Окрашенный шум прямо на выход (не только через резонансный банк).
3ba53cab|- **ЗВУЧАНИЕ**: Сколько звенит каждый удар, в секундах (до −60 дБ).
6c764736|- **ТОНИКА**: Основной тон дрона, от 20 до 2000 Гц.
bbc4c41d|- **ШИРИНА**: Расстройка осцилляторов стены, до этого числа центов (биения, плотность).
61a0c4b5|- **РАСТЯЖЕНИЕ**: Негармоничность, от 0 до 1: 0 — чистые гармоники, выше — растянутые обертоны, как у колокола.
e5f6edb1|- **УДАР**: Ударные резонаторы поверх дрона: щипковая струна, колокол или металлический брусок, на ТОНИКЕ и её гармониках.
a9464042|- **УРОВЕНЬ УДАРА**: Уровень ударов.
6765b6fa|- **СИСТЕМА**: Хаотическая система, изгибающая банк: Lorenz, Rössler (медленные спирали), Hénon или логистическое отображение (скачкообразнее).
8a8fa2e8|- **БЛУЖДАНИЕ**: Каждый обертон дрейфует в медленном случайном блуждании (броуновском), до ±2 полутонов: живой, неустойчивый дрон.
837c4aa7|- **ШИРИНА**: Стереоширина, от 0 до 1.
c825dbc0|## Velazquez
7b9b29e1|Превращает изображение в звук (аудио не нужно). Четыре режима читают свет, цвет и контраст как высоту, громкость, ритм и пространство.
273ed8b8|### ИЗОБРАЖЕНИЕ
5fec040f|Как читается изображение: режим, направление, длительность, отклик на яркость и сид.
3ae2c786|### КАРТА (расширенные)
05f777d3|Какое свойство изображения управляет громкостью, панорамой, событиями и весом цвета; насколько детально оно читается.
9925d516|### ГРАНУЛА
dac6fa5b|Режим GRAIN: облако зёрен, вылепленное изображением.
f81f0dd5|### ШАГ
cbc9f841|Режим STEP: изображение как пошаговый секвенсор.
0d5f8363|### ГАРМОНИЯ
9d7fd12a|Режим HARMONY: цвета окна, движущегося по изображению, звучат аккордом.
517f9dbc|### ВЫСОТА (расширенные)
10fe3723|Ось высоты: самая низкая и самая высокая частота, строки, тип оси, тоника и октавы.
85643135|### ЗВУК (расширенные)
3b1c84f0|Стереоширина, гармоники, уровень и фейды.
58ad589c|- **ОСЬ**: LOG: равные музыкальные шаги между строками. LIN: равные шаги в Гц.
77536ced|- **BPM**: Темп шагов.
1db4b36d|- **ЦВЕТ ПО**: Что задаёт длину зерна в GRAIN, длину ноты в STEP и вес в HARMONY: насыщенность, как раньше.
30cb2d6c|- **ПЛОТНОСТЬ**: Число зёрен в секунду для хорошо освещённого столбца.
c9a388c2|- **РАССТРОЙКА**: Расстройка между двумя осцилляторами каждой ноты, в центах (хорус).
f77690be|- **КРАЯ**: Насколько локальный контраст (края, текстура) добавляет зёрен, от 0 до 4.
25c64807|- **СОБЫТИЯ ПО**: GRAIN: что добавляет зёрна помимо уровня: края, как раньше, или другое свойство.
92244f64|- **ГАММА**: Отклик на яркость, от 0,25 до 4: выше 1 звучат только самые светлые места, ниже 1 проступают полутона.
ced0809a|- **ГЕЙТ**: Яркость, нужная ячейке, чтобы сыграть ноту, от 0 до 1.
ac288222|- **ГЛАЙД**: Насколько плавно меняется аккорд, в секундах.
ebcc451c|- **ГРАНУЛА**: Базовая длина зерна (мс); яркие цвета дают зёрна короче, серые — длиннее.
76351688|- **ВЫСОКИЕ**: Самая высокая нота (верхняя строка), в Гц.
50e8ba1f|- **ЧЕЛОВЕЧНОСТЬ**: Случайный сдвиг каждой ноты во времени, до 10 мс.
21a22ba8|- **ИНВЕРТИРОВАТЬ**: Тёмное становится громким, а светлое — тишиной.
c9a8204b|- **ДРОЖАНИЕ**: Случайная расстройка каждого зерна, в центах.
c740048f|- **ДЛИТЕЛЬНОСТЬ**: Длительность результата, от 1 до 300 с; изображение растягивается на неё (STEP повторяет свой рисунок).
82cb99da|- **УРОВЕНЬ**: Выходной уровень в дБ.
5ba71719|- **УРОВЕНЬ ПО**: Какое свойство изображения даёт громкость (и ноты STEP): яркость, как раньше, или цвет, края…
ddb566b8|- **НИЗКИЕ**: Самая низкая нота (нижняя строка), в Гц.
e50d1635|- **РЕЖИМ**: SPECTRAL: изображение как спектрограмма. GRAIN: облако зёрен. STEP: пошаговый секвенсор. HARMONY: цвета как аккорд.
11f7e904|- **ОКТАВЫ**: Диапазон STEP и HARMONY в октавах, от 1 до 6.
5661605d|- **ПАНОРАМА ПО**: Что размещает каждый звук слева направо: значение режима (цвет; STEP: высота), яркость, теплота (красный−синий)…
231245be|- **НА ДОЛЮ**: Шагов на долю: 4 = шестнадцатые.
fae1557a|- **РАЗРЕШЕНИЕ**: Сколько временных столбцов читается из изображения: меньше — плавнее и грубее; auto — по режиму.
8dfeb6d0|- **ТОНИКА**: Основная нота STEP и HARMONY, в Гц.
34108387|- **СТРОКИ**: На сколько строк по высоте делится изображение, от 4 до 128.
ced7315e|- **ЛАД**: Ноты, которым соответствуют строки: хроматический, мажор, минор, пентатоника или целотонный.
20cb490b|- **СКАНИРОВАНИЕ**: Направление чтения времени: слева направо, справа налево, сверху вниз или снизу вверх.
890476f9|- **ШАГИ**: На сколько столбцов (шагов) режется изображение, от 2 до 64.
b605578c|- **СВИНГ**: Задерживает каждый второй шаг на эту долю шага.
fcef6e66|- **ТЕМБР**: Добавляет 2-ю и 3-ю гармоники к чистым синусам, от 0 до 1.
a2553d94|- **ГОЛОСА**: Сколько нот аккорда звучит одновременно, от 1 до 12.
bfc3ecfe|- **ШИРИНА**: Насколько цвета разносят звук в стерео, от 0 (моно) до 1.
2110a1d9|- **ОКНО**: Ширина окна, которое движется по изображению, в долях его ширины.
b73401aa|## Field
f97e7480|Математическое поле, порождённое сидом, — слышимое и видимое (аудио не нужно): свободное и скользящее или в темпе, по сетке.
b9f699bf|### FIELD
2d48039d|Сид, тип поля, голос, который его читает, и уровень.
d4326bac|### ВРЕМЯ
e8e12993|Свободно (длительность в секундах) или в темпе: такты, шаги, темп и размер.
0c6cb846|- **ТАКТЫ**: В темпе: сколько тактов длится, от 1 до 256.
13efc23f|- **ДОЛИ**: В темпе: долей в такте, от 1 до 32; 0 — размер проекта.
0f0185ba|- **BPM**: В темпе: ударов в минуту, от 20 до 400; проект — темп проекта.
6706bb02|- **СЕМЕЙСТВО**: Тип поля: собственный тип сида, или фрактал, спираль, сетка, интерференция, хаотическое, гибридное.
ee3c57d4|- **ДЛИТЕЛЬНОСТЬ**: Свободно: длительность, от 1 до 600 с; «сида» — собственная длительность сида (от 30 до 180 с).
d32dcd46|- **УРОВЕНЬ**: Выходной уровень результата, в дБ.
c8439ccd|- **ШАГ**: В темпе: плавно или с чтением и ударом каждую четверть, восьмую, восьмую триоль или шестнадцатую.
62460b60|- **ВРЕМЯ**: Свободно: длится ДЛИТЕЛЬНОСТЬ и скользит. Темп: длится ТАКТЫ в темпе и ложится на сетку.
785e948d|- **ГОЛОС**: Гармонический: один голос и его гармоники. Ансамбль: основной тон, обертоны, саб и зернистый шум. Или голос сида.
d3f92695|## Biology
452f97eb|Выращивает звуковой организм поверх выбранной дорожки: зёрна, резонирующие существа и облако эха, которые её слушают.
1802b539|### РОСТ
f2c53956|Сколько организма, сколько оригинала под ним, и сид.
137c3b76|### ТЕЧЕНИЕ
abe9d7ee|Его сила в начале и в конце аудио и кривая между ними.
ce7e9b78|- **В КОНЦЕ**: Его сила в конце аудио, от 0 до 1.
37284a0c|- **В НАЧАЛЕ**: Сила организма в начале аудио, от 0 до 1.
fda72352|- **КРИВАЯ**: Как он переходит от одной силы к другой: ниже 1 — раньше, выше 1 — позже.
07e576ee|- **ПЛОТНОСТЬ**: Сколько организма вырастает: зёрна, существа и эхо, от 0 до 1.
8af6f116|- **ОРИГИНАЛ**: Сколько исходного аудио остаётся под организмом, от 0 до 1.
99d754f6|## Slicer
012c1571|Режет выбранную дорожку на фрагменты (поровну, по атакам, по паузам, по сетке темпа или вручную), правит и переставляет их. Дорожка не меняется.
1d447e68|### ВЫРЕЗАТЬ
fb60add2|Где проходят разрезы, деления, и как фрагменты переставляются и разворачиваются.
dfada442|### СРЕЗ
0be41e4c|По одному фрагменту (коснитесь его на волне): уровень, заглушить, развернуть, удалить, повторить; экспорт всех фрагментов в файлы.
e1923543|### СТЫКИ
5b68f7a0|Как стыкуются фрагменты: кроссфейд и его кривая, микрофейды, промежуток и сохранять ли тихие фрагменты.
3619f281|### ПРОСТРАНСТВО (расширенные)
331ef3a3|Случайные паузы между фрагментами и фрагменты, которые накладываются на следующий и звучат вместе.
b1dcea1d|### ВАРЬИРОВАТЬ (расширенные)
75a64999|Случайная высота (в полутонах, длительность сохраняется) и скорость (высота сохраняется) для части фрагментов.
cfda0965|- **ОЧИСТИТЬ**: Убирает все правки отдельных фрагментов (уровень, заглушение, переворот, удаление, повтор).
b8145ccc|- **СТЕРЕТЬ РАЗРЕЗЫ**: Убирает все разрезы, сделанные вручную (MANUAL тогда играет дорожку одним фрагментом).
a3d44b61|- **УДАЛИТЬ**: Этот фрагмент исключается из результата и экспорта.
dd12c599|- **РАЗДЕЛИТЬ**: Каждый фрагмент режется ещё раз на столько равных частей (1 — как есть): дроби и заикания из ударов.
56afec1e|- **ЭКСПОРТ**: Сохраняет каждый фрагмент отдельным WAV в выбранную вами папку, по порядку, с его уровнем и переворотом; нетронутые фрагменты остаются точными.
338ee30c|- **ПЕРЕВЕРНУТЬ**: Этот фрагмент всегда играет задом наперёд (что бы ни выпало в РЕВЕРС).
942679ca|- **ПРОМЕЖУТОК**: Тишина между фрагментами, от 0 до 2000 мс (с промежутком кроссфейд превращается в нарастание/затухание).
2aee53ed|- **СЕТКА**: GRID: один фрагмент на шаг в темпе сессии, с начала аудио (такты или доли).
c59e93fc|- **УРОВЕНЬ**: Уровень этого фрагмента, от −48 до +12 дБ.
bc5de88a|- **МИКРОФЕЙД**: Короткий фейд на каждом краю фрагмента, в том числе при экспорте: без щелчков на жёстких разрезах (0 — точные отсчёты).
948ed872|- **МИН. ТИШИНА**: SILENCE: самый короткий тихий участок, разделяющий два звука; паузы короче остаются внутри фрагмента.
e44e62de|- **РЕЖИМ**: Где проходят разрезы: равные части, по атакам, вокруг тишины, по сетке темпа или вручную (долгое нажатие на волну).
bf1ed057|- **ЗАГЛУШИТЬ**: Этот фрагмент сохраняет место, но молчит.
48f4a0f8|- **ПОРЯДОК**: ORIG сохраняет порядок, SHUFFLE перемешивает (по сиду), BACKWARD играет фрагменты от последнего к первому.
345cbeef|- **ПЕРЕКРЫТИЕ**: Вероятность, что фрагмент наложится на следующий: следующий начнётся до конца этого, и оба прозвучат вместе.
c6297f46|- **ДЛИНА ПЕРЕКР.**: Сколько два фрагмента звучат вместе, от 1 до 4000 мс.
2ce30cf1|- **ПРЕДЕЛ ПЕРЕКР.**: Наибольшая доля более короткого фрагмента, которую может закрыть перекрытие, от 5% до 100%, чтобы короткие фрагменты не терялись.
7d66492c|- **ВЫСОТА**: Вероятность, что фрагмент будет транспонирован (длительность сохраняется).
3fdfa7be|- **ВЫСОТА: ВЕРХ**: Наибольшая транспозиция, в полутонах (от -24 до +24). Каждый выбранный фрагмент получает целое число полутонов между нижней и верхней границей.
1c6a124c|- **ВЫСОТА: НИЗ**: Наименьшая транспозиция, в полутонах (от -24 до +24).
f271adf9|- **ПОВТОРИТЬ**: Этот фрагмент звучит столько раз дополнительно, один за другим (до любой перестановки).
ab4f60c7|- **РЕВЕРС**: Вероятность, что каждый фрагмент прозвучит задом наперёд.
ea02fffc|- **ЧУВСТВ.**: ONSETS: насколько слабая атака ещё режет. Низко — только сильные удары, высоко — любое мелкое изменение.
7f24648d|- **ФОРМА**: Кривая кроссфейда: равная мощность (по умолчанию), линейная или S-кривая (обе сохраняют уровень продолжающегося материала).
61bdcf53|- **ДЛИНА ТИШИНЫ**: Длина этих пауз, от 1 до 4000 мс.
292c0c1a|- **ВАРИАЦИЯ ТИШИНЫ**: Насколько каждая пауза случайно укорачивается: 0% — всегда ДЛИНА ТИШИНЫ, 100% — от 0 до неё.
0729dd2b|- **ТИШИНА**: Вероятность паузы после каждого фрагмента (сверх ПРОМЕЖУТКА).
3a3a8396|- **ТИХО**: KEEP — оставить все фрагменты, DROP — убрать фрагменты тише ПОРОГА.
da251869|- **ВАРИАЦИЯ РАЗМЕРА**: Насколько различаются длины фрагментов: 0% — равные, 100% — до ±90%.
40506122|- **СРЕЗ**: Редактируемый фрагмент, по его номеру в нарезке (или коснитесь его на волне).
346c0243|- **СРЕЗЫ**: На сколько фрагментов режется дорожка, от 2 до 512.
c46dfd58|- **СКОРОСТЬ**: Вероятность, что фрагмент прозвучит быстрее или медленнее (высота сохраняется).
d98957f3|- **КОЛ-ВО СКОРОСТИ**: Насколько может меняться скорость: 50% — от 0,5x до 2x, 100% — от 0,25x до 4x.
a35dff0f|- **ТЕМП**: Темп и размер сессии, которым следует СЕТКА (меняются в настройках проекта).
990271e7|- **ПОРОГ**: Уровень, ниже которого фрагмент считается тихим, в дБ RMS.
8065aec6|- **КРОССФЕЙД**: Кроссфейд равной мощности на каждом стыке, от 0 до 200 мс (0 — жёсткие разрезы).
07a8d3ab|## Merge
8014c9b7|Сливает до семи дорожек фрагмент за фрагментом в новый звук: A — выбранная дорожка, B–G выбираются здесь. Последовательность разрезов, никогда не сумма.
e2ed784f|### ИСТОЧНИКИ
09be1dec|A и B, доля B, на сколько фрагментов режется каждая, сколько кусков; ДОБАВИТЬ подключает ещё дорожки.
f81b4214|### МИКС
c617530f|Один источник за раз (SRC): уровень, место и вероятность звучания; для C–G ещё дорожка, вес и фрагменты.
172a4f7f|### ПОРЯДОК
cfdc2070|Как источники чередуются, перемешиваются и разворачиваются.
9f28b782|### ПЕРЕХОДЫ
0a415931|Кроссфейд и его кривая, промежуток, огибающая каждого куска и длительность результата.
f48940b1|- **A**: Источник A: выбранная дорожка (выберите другую дорожку, чтобы сменить его).
86cded13|- **ДОБАВИТЬ**: Добавляет ещё одну дорожку с аудио как источник (C, D… всего до семи) и показывает её в МИКС.
5d01f746|- **B**: Источник B: касайтесь, чтобы перебирать другие дорожки с аудио.
c137a9ca|- **ДОЛЯ B**: Доля кусков, взятых из B: 0% — только A, 100% — только B.
395466f5|- **ВЕРОЯТНОСТЬ**: Вероятность, что каждый кусок этого источника прозвучит; остальные молча сохраняют место.
58107a2e|- **ВЕРОЯТНОСТЬ A**: Вероятность, что каждый кусок A прозвучит; остальные молча сохраняют место (по сиду): рваные, редкие рисунки.
4007c862|- **ВЕРОЯТНОСТЬ B**: Вероятность, что каждый кусок B прозвучит; остальные молча сохраняют место (по сиду).
376138bd|- **ГЛУБИНА ОГИБ.**: Насколько глубоко проседает ОГИБАЮЩАЯ: 100% — от тишины, 50% — только до половины.
93d5a5f8|- **ОГИБАЮЩАЯ**: Уровень каждого куска по его длине: ровный, нарастающий, затухающий или аркой. Формирует каждый переход.
a9a3d8d1|- **ПРОМЕЖУТОК**: Тишина между кусками, от 0 до 2000 мс.
1a30f469|- **УРОВЕНЬ**: Уровень этого источника в результате.
9b1e7eb2|- **УРОВЕНЬ A**: Уровень A в результате (только на его кусках).
18aee86e|- **УРОВЕНЬ B**: Уровень B в результате (только на его кусках).
fca61a14|- **ПАНОРАМА**: Где куски этого источника стоят слева–справа (результат в стерео).
f58f2f06|- **ПАНОРАМА A**: Где куски A стоят слева–справа (результат в стерео).
5c2af51f|- **ПАНОРАМА B**: Где куски B стоят слева–справа (результат в стерео).
c734c87c|- **ПАТТЕРН**: ALT равномерно чередует A и B, RANDOM выбирает случайно, A>B ставит A первым, B>A ставит B первым.
9505ce63|- **КУСКИ**: Сколько фрагментов в результате, от 2 до 1024 (источники повторяются при необходимости).
df5e9029|- **УБРАТЬ**: Убирает этот источник из слияния (дорожка не трогается).
cc227749|- **РЕВЕРС**: Вероятность, что каждый кусок прозвучит задом наперёд.
0bac5bc9|- **ФОРМА**: Кривая кроссфейда между кусками: равная мощность (по умолчанию), линейная или S-кривая.
b439c87b|- **ПЕРЕМЕШАТЬ**: NONE сохраняет порядок каждого источника, EACH перемешивает каждый источник отдельно, ALL перемешивает все куски вместе.
aef422da|- **ВАРИАЦИЯ РАЗМЕРА**: Насколько различаются длины фрагментов внутри каждого источника.
a9ec92d7|- **СРЕЗЫ**: На сколько фрагментов режется этот источник.
5161ebeb|- **СРЕЗЫ A**: На сколько фрагментов режется A, от 2 до 256.
36b43c56|- **СРЕЗЫ B**: На сколько фрагментов режется B, от 2 до 256.
b3bb8332|- **ИСТОЧНИК**: Какой источник показывает МИКС: касайтесь, чтобы перебрать A, B, C…
36523a24|- **СИНХР.**: FREE: КУСКИ кусков. A, LONGEST, SHORTEST: длиной с этот источник; куски добавляются, пока длина не будет достигнута.
f1e38932|- **ДОРОЖКА**: Дорожка, которую читает этот источник: касание — следующая свободная дорожка с аудио.
088f559b|- **ВЕС**: Как часто используется этот источник, в масштабе A (1 − ДОЛЯ B) и B (ДОЛЯ B).
fb1ad0dd|- **КРОССФЕЙД**: Кроссфейд равной мощности на каждом стыке, от 0 до 200 мс.
280284ab|## Twilight
81976f84|Точная правка и реставрация выбранной дорожки. Выделите на таймлайне (долгое нажатие и перетаскивание); «Обработать» применяет выбранную операцию.
3a932df3|### ПРАВКА
1e5d292a|Выделение, буфер обмена, аранжировка и вставка — всё на регионах: точно до отсчёта, отменяется сразу.
78e910f4|### УРОВЕНЬ
f64eaf25|Усиление, нормализация, нарастание и затухание с их длительностью и кривыми, огибающие, DC, мягкое ограничение, измерение.
59c74c70|### ДИНАМИКА
c185f361|Гейт, экспандер, компрессор и лимитер true peak на выделении.
766351cd|Темп с сохранением высоты, высота с сохранением длительности, скорость ленты, подгонка под длительность, из BPM в BPM.
b7673242|### ВОССТАНОВИТЬ
051f73e4|Шумоподавление, удаление гула, щелчков, хлопков и клиппинга, рокота, очистка голоса и паузы.
8ebd98d4|### АНАЛИЗ
c4542c26|Как таймлайн показывает дорожку (волна, спектрограмма, спектр), измерение и карта «до/после».
d3a2f91f|### КАНАЛЫ (расширенные)
08260f36|Обмен, моно, одна сторона, полярность, баланс, разделение на дорожки, моно- и стереофайлы.
aed0fcd5|### МЕТКИ (расширенные)
186fdd67|Маркеры: добавить, перейти, удалить; атаки и доли, найденные в аудио.
46a941d1|### ИСТОРИЯ (расширенные)
324c99dd|Каждый шаг, который можно отменить, от нового к старому: вернитесь к любому из них.
9ef08406|- **+ МАРКЕР**: Маркер у курсора.
cb2489db|- **ВСЕ**: Выделяет всю дорожку.
47192ed9|- **АНАЛИЗИРОВАТЬ**: Средний спектр выделения и его самая сильная частота (показывается в виде «Спектр»).
0b76c88d|- **АТАКИ**: Маркер на каждой атаке, найденной в выделении (или на дорожке).
76e7057a|- **КАРТА B/A**: Показывает или скрывает маленькую карту «до/после» в правом нижнем углу таймлайна.
c7e0871d|- **НАЗАД**: Возвращает к состоянию до этого шага (он и всё после него отменяются).
2a8cf5ab|- **ДОЛИ**: Измеряет темп аудио, отмечает доли и записывает темп в FROM для BPM → BPM.
9c6f705d|- **КАНАЛЫ**: Каналы, на которые действуют операции рендера и полярность: оба, только левый или только правый.
1957a6c0|- **ОЧИСТИТЬ**: Снимает выделение.
be000995|- **СТЕРЕТЬ ОГИБ.**: Удаляет огибающие громкости регионов, которых касается выделение.
af93c694|- **СТЕРЕТЬ МЕТКИ**: Удаляет все маркеры.
de1666da|- **КОПИРОВАТЬ**: Помещает выделение в буфер обмена (аудио не копируется: регионы ссылаются на те же файлы).
1983cd56|- **ОБРЕЗАТЬ**: Оставляет от всей дорожки только выделение.
922b0430|- **ВЫРЕЗАТЬ**: Удаляет выделение и помещает его в буфер обмена.
9acd70b5|- **УДАЛ. МЕТКУ**: Удаляет маркер, ближайший к курсору.
08f78cfe|- **УДАЛИТЬ**: Удаляет выделение; со сдвигом последующее закрывает пробел.
64ec1be3|- **ДУБЛ.**: Ставит копию выделения сразу после него.
a77fa3dc|- **КРАЙ: ВХОД**: Переносит начало ближайшего к курсору региона к курсору.
b87265d6|- **КРАЙ: ВЫХОД**: Переносит конец ближайшего к курсору региона к курсору.
4b21179f|- **КОНЕЦ**: Конец выделения в секундах: введите его или сдвигайте по 10 мс.
b1817674|- **ЗАБЫТЬ**: Забывает профиль; шумоподавление тогда оценивает его по самым тихим местам.
58d190ed|- **ВСТАВКА**: Вставляет в начало выделения тишину длиной с выделение.
68a72baa|- **СОЕДИНИТЬ**: Соединяет регионы, продолжающие друг друга; остальные рендерятся в один файл.
78f63a8d|- **ТОЛЬКО Л**: Левый канал на обе стороны.
d1e29a94|- **ОБУЧИТЬ**: Запоминает профиль шума по выделению: выделите паузу, где есть только шум.
f9762bf0|- **ДЛИТЕЛЬНОСТЬ**: Длительность выделения в секундах (начало остаётся).
f7318fd0|- **ЦИКЛ**: Ставит маркеры цикла на выделение и включает цикл.
13f6051f|- **ОТМЕТИТЬ**: Маркер на каждой паузе, найденной с настройками ПАУЗ.
0148eb7b|- **ОТМЕТИТЬ ▶**: Переводит курсор к следующему маркеру.
7de776f9|- **ВЫРОВНЯТЬ**: A/B проигрывает оригинал с громкостью результата (честное сравнение) или как есть.
802ce5bb|- **ИЗМЕРИТЬ**: Пик, true peak, RMS, DC, громкость (LUFS) и клиппированные отсчёты выделения.
15c7e801|- **МОНО**: Среднее левого и правого на обе стороны.
95147768|- **ПЕРЕМЕСТИТЬ**: Переносит выделение к курсору.
bc4090b1|- **ОБЫЧНЫЙ**: Каналы как записаны.
bca076d5|- **ВСТАВИТЬ**: Вставляет в начало выделения или у курсора; способ задаёт операция ВСТАВИТЬ (вставка, перезапись, смешивание).
7e5d1c72|- **ПОЛЯРНОСТЬ**: Инвертирует полярность выделения на каналах, выбранных в КАНАЛЫ.
62160bb5|- **ТОЛЬКО П**: Правый канал на обе стороны.
3f436a45|- **ПОВТОРИТЬ**: Повторяет только что отменённый шаг.
8c39b94b|- **РЕГИОН**: Выделяет регион под курсором.
4f87c8c0|- **УБРАТЬ**: Удаляет паузы (последующее сдвигается вперёд).
f4823e01|- **РЕВЕРС**: Проигрывает выделение задом наперёд, точно.
903fa46b|- **СДВИГ**: Вкл.: удаление или вставка сдвигают последующее. Выкл.: остальное остаётся на месте.
a3679c5a|- **УКОРОТИТЬ**: Укорачивает каждую паузу до сохраняемой длины.
5daf9a3c|- **ТИШИНА**: Заглушает выделение; ничего не сдвигается.
b0b5ea91|- **РАЗДЕЛИТЬ**: Разрезает регионы у курсора.
ba6e2f67|- **РАЗДЕЛИТЬ КАНАЛ**: Помещает левый и правый на две новые дорожки.
4959ba09|- **НАЧАЛО**: Начало выделения в секундах: введите его или сдвигайте по 10 мс.
e24d10db|- **ПОМЕНЯТЬ**: Меняет местами левый и правый в выделении.
f6b7dc8a|- **S–E**: Выделяет между маркерами начала и конца транспорта.
15dc9404|- **ПОДРЕЗАТЬ**: Подрезает регионы, которых касается выделение, по его границам.
7474c77c|- **ОТМЕНИТЬ**: Отменяет последний шаг.
b4300238|- **ВИД**: Как таймлайн показывает выбранную дорожку: волна, спектрограмма или спектр выделения.
4bfd20d6|- **◀ ОТМЕТИТЬ**: Переводит курсор к предыдущему маркеру.
cfbf9dd0|## Sapphire
9da32d11|Сочиняйте на этой дорожке Sapphire: модульный инструмент или SoundFont, на которых играют клавишами, по MIDI, секвенсорами или в трекере; «Обработать» рендерит результат.
884b1d48|### ПЕСНЯ
e3b71941|Песня трекера: её инструменты (модульные патчи или пресеты SoundFont), каналы, строки на долю, скорость.
930ce133|### ПАТТЕРН
859dca45|Паттерн, показанный в трекере, его длина, новые или клонированные паттерны и порядок их воспроизведения.
86716541|### СТОЙКА
91179cd2|Модули патча. Соединяйте двумя касаниями: выход, затем подсвеченный вход. Коснитесь названия модуля, чтобы открыть его регуляторы.
27be08ed|### КАБЕЛИ (расширенные)
83ca60a7|Все соединения, от выхода ко входу; ✕ удаляет одно. Кабели 'late' замыкают петлю на один подблок позже.
05f884dc|### ГОЛОС
5a682abd|Как ноты становятся голосами: моно, легато или поли, унисон, расстройка, стереоразброс, портаменто.
0f28b705|### КЛАВИШИ
d0d57c70|Играйте несколькими пальцами; ЗАПИСЬ сохраняет ноты, сыгранные при запущенном транспорте.
00284ad1|### ПАТЧ
c550416c|Новый инструмент, четыре примера и пресеты, сохранённые в сессии.
ba44861c|- **АРП**: Арпеджиатор канала: выкл., вверх, вниз, вверх-вниз, порядок (как сыграно), случайно, аккорд. Удерживаемые ноты становятся рисунком на сетке СКОРОСТИ АРПА.
c2b912fe|- **ГЕЙТ АРПА**: Сколько длится каждая нота арпеджио, в долях её шага.
0306e3ef|- **ФИКСАЦИЯ АРПА**: Вкл.: последний аккорд продолжает играть после того, как клавиши отпущены, до нового аккорда.
648dab0c|- **ОКТАВЫ АРПА**: На сколько октав поднимается арпеджио (от 1 до 4).
0ef03fe0|- **СКОРОСТЬ АРПА**: Длина каждого шага арпеджиатора: 1/4, 1/8, 1/16, 1/32 или триоли.
9d73f9fa|- **СВИНГ АРПА**: Задерживает каждый второй шаг, до половины шага.
366d499a|- **АТАКА**: За сколько нота достигает полного уровня.
43aa86a7|- **БАС**: Пример: моно-бас, пила и саб через ladder-фильтр со своей огибающей, глайд легато.
bd3fdac7|- **ДОЛИ**: Длина редактируемого паттерна в долях.
97dbb69c|- **КАНАЛ**: Канал, который настраивает страница КАНАЛ (канал курсора трекера).
ddff89ed|- **КАНАЛЫ**: Каналы трекера (от 7 до 16); каждый играет по одной ноте тем инструментом, который указан в его нотах.
ef23c5b6|- **АККОРД**: Вкл.: курсор остаётся на месте после ноты, и следующие ноты складываются в аккорд.
0e2e1e07|- **КЛОНИРОВАТЬ**: Добавляет в песню копию показанного паттерна (и в конец порядка).
6d21c644|- **СРЕЗ**: С какой частоты фильтр начинает действовать.
abb961be|- **СПАД**: Сколько затем занимает спуск до СУСТЕЙНА.
164a7048|- **ЗАДЕРЖКА**: Сдвигает ноту позже внутри её строки.
"""

    private const val MANUAL_RU_4 = """
e59e5ed2|- **РАССТРОЙКА**: Насколько расстроены голоса унисона, в центах (крайние голоса).
932fcb78|- **ДРОН**: Пример: низкая пила, квинта и розовый шум через медленно движущийся резонансный ladder; удерживайте клавишу.
67c73b4c|- **УБРАТЬ**: Удаляет редактируемый паттерн (и его клипы в аранжировке).
0f3b2df9|- **ГЛУБИНА ОГИБ.**: На сколько октав огибающая фильтра открывает (или закрывает) срез.
45570afe|- **ОГИБАЮЩАЯ**: Огибающая модуля SoundFont: собственная из файла или своя (АТАКА, СПАД, СУСТЕЙН, ЗАТУХАНИЕ для всех нот, от собственной огибающей пресета).
61e03f17|- **НАРАСТАНИЕ**: Фейд в начале оставленной части, чтобы не было щелчка.
ba288975|- **ЗАТУХАНИЕ**: Фейд в конце оставленной части.
cb6f7547|- **ФИЛЬТР**: Фильтр модуля SoundFont: выкл., ФНЧ, ФВЧ, полосовой или режектор, с СРЕЗОМ и РЕЗОНАНСОМ.
8e764f2f|- **ТОЧНО**: Точная подстройка в центах: выделенных нот или всего звука на слое или модуле SoundFont.
c0c24c1a|- **FX 1**: Первый эффект канала (EQ Charon, Heisenberg, Wagner, компрессор, гейт, лимитер) с настройками по умолчанию; коснитесь, чтобы сменить.
d12007e9|- **FX 1 MIX**: От сухого канала (0 %) до одного эффекта (100 %).
6c09df61|- **FX 2**: Второй эффект канала, после первого.
20f5b88d|- **FX 2 MIX**: От сухого канала (0 %) до одного эффекта (100 %).
9e60daed|- **ПРАВКА FX**: Какой из двух эффектов канала меняют ползунки ниже.
3a179e08|- **МИКС FX**: От сухого канала (0 %) до одного эффекта (100 %).
30a642c8|- **УСИЛЕНИЕ**: Собственное усиление сэмпла, в дБ («Нормализовать» выставляет его так, чтобы пик оставленной части был 0 дБ).
fd914c5f|- **ГЕЙТ**: Какую часть своей длины звучит нота (остальное — тишина до следующей).
c6077d26|- **ГЛАЙД**: Портаменто: время перехода высоты к новой ноте.
7118b304|- **ИНСТРУМЕНТ**: Инструмент, которым играют выделенные ноты.
e476dae5|- **СЛЕЖЕНИЕ ЗА КЛАВИШАМИ**: Насколько срез следует за сыгранной клавишей.
f91e4373|- **ГЛАЙД ЛЕГАТО**: Вкл.: скольжение только от удерживаемой ноты к следующей. Выкл.: скользит каждая нота.
1c8c05c2|- **ДЛИТЕЛЬНОСТЬ**: Сколько длятся выделенные ноты, в строках.
caadb1b2|- **УРОВЕНЬ**: Уровень слоя или модуля SoundFont, в дБ.
57d8e17d|- **ПЛАВНОСТЬ ЦИКЛА**: Кроссфейд из конца цикла в его начало, чтобы цикл не щёлкал.
9e258c13|- **MIDI**: Подключённые MIDI-устройства (USB или Bluetooth): их ноты играют выбранную дорожку инструмента.
80e77958|- **РЕЖИМ**: mono: одна нота, каждая перезапускает; legato: одна нота, удерживаемые ноты скользят без перезапуска; poly: голос на каждую ноту.
75db9429|- **НОВЫЙ**: ПАТЧ: превращает пустую дорожку в инструмент или перезагружает базовый голос. ПАТТЕРН: добавляет в песню пустой паттерн.
160477b4|- **НОВАЯ ДЛИНА**: Сколько длится введённая нота, в строках.
c3271ab3|- **НОТЫ**: Ноты, записанные на дорожку: играют с транспортом и попадают в «Обработать» и экспорт; коснитесь, чтобы очистить.
f0cc32d7|- **ОКТАВА**: Самое низкое до на клавиатуре.
74a31536|- **ПЭД**: Пример: поли-пэд, две пилы на голос, унисон 2, медленный LFO фильтра, длинная огибающая.
d936304f|- **ПАНОРАМА**: Влево или вправо (на модуле SoundFont — прибавляется к собственному месту каждого сэмпла).
734f5aa5|- **ПАНИКА**: Заглушает все инструменты (зависшая нота).
ac882857|- **ПАТТЕРН**: Паттерн, показанный и редактируемый в трекере.
5e0ecc73|- **ПЕДАЛЬ**: Педаль сустейна канала у курсора: нажата, отпущена, нет. Пока она нажата, окончания нот её ждут.
75a7a64f|- **ВЫСОТА**: Следует за клавишами (ROOT играет как есть) или своя высота на каждой клавише. Нарезки всегда сохраняют свою высоту.
41c0a167|- **ВОСПРОИЗВЕСТИ**: Сэмпл звучит, пока клавиша зажата (с затуханием), или один раз до конца, что бы ни делала клавиша (ударные, удары).
a271f1f7|- **ЗАПИСАТЬ АРП В НОТЫ**: Записывает то, что играет арпеджиатор канала, нотами в паттерн и выключает арпеджиатор.
24c1335b|- **ВЕРОЯТНОСТЬ**: Насколько вероятно, что нота прозвучит каждый раз (решается сидом песни: рендер звучит так, как было слышно).
6ebe624c|- **КВАНТОВАТЬ**: Ставит выделенные ноты на строки.
8eb6c393|- **ЗАПИСЬ**: Вкл.: ноты, сыгранные при запущенном транспорте, остаются на дорожке («Стоп» сохраняет их; «Отменить» удаляет).
709c1141|- **ЗАТУХАНИЕ**: Сколько нота затухает после отпускания клавиши.
b0b2c636|- **УБРАТЬ**: Возвращает дорожке вид пустой (отмена возвращает инструмент).
2ac494c0|- **ОТРЕНДЕРИТЬ КАНАЛ**: Рендерит только этот канал песни (с арпеджиатором и эффектами) в новую аудиодорожку для Kadavra.
4cbe40db|- **РЕЗОНАНС**: Насколько фильтр звенит на своей частоте среза.
bb290659|- **ТОНИКА**: Клавиша, на которой сэмпл звучит в своей высоте (или первая нота лада на странице ПЕСНЯ).
04fc54c3|- **СТРОКИ**: Длина показанного паттерна в строках (от 1 до 256).
16cd81d5|- **СТРОК/ДОЛЯ**: Строк на долю темпа сессии: при 4 каждая строка — шестнадцатая в 4/4.
3cae10d6|- **СОХРАНИТЬ ПРЕСЕТ**: Сохраняет этот патч в сессии под его именем, чтобы загружать на любую дорожку инструмента.
ff9e8536|- **ЛАД**: Лад песни (14 встроенных). При включённой ПРИВЯЗКЕ К ЛАДУ вводимые ноты попадают в него.
ba68328d|- **ПРИВЯЗКА К ЛАДУ**: Вкл.: нота вне лада записывается на ближайшую ноту лада (при равенстве — вниз).
924320a6|- **ПОСЛЕДОВАТЕЛЬНОСТЬ**: Пример: мелодия из 8 шагов и евклидов хэт, которые играют с транспортом (нажмите «Воспроизвести»).
090b07f9|- **ПЕСНЯ**: Создаёт для этой дорожки песню из нот (трекер, пианоролл, кривые, аранжировка).
e5faf274|- **СКОРОСТЬ**: Тиков на строку: насколько плавно двигаются слайды, вибрато, задержки и ретриггеры (Axx меняет её в песне).
12ff7ec0|- **ШИРИНА**: Насколько голоса унисона разнесены влево и вправо.
3d833932|- **НАЧАЛО**: С какого места сэмпла начинаются ноты.
fa4ade62|- **ШАГ**: На сколько строк сдвигается курсор после введённой ноты.
2d8bd2b7|- **СУСТЕЙН**: Уровень, который держится, пока клавиша нажата.
553ed9e7|- **ТРЕКЕР**: Вкл.: инструмент становится трекерной песней (его патч — инструмент 01). Выкл.: возврат к одиночному патчу («Отменить» возвращает песню).
2794c945|- **ТРАНСПОНИРОВАТЬ**: Сдвигает выделенные ноты на полутоны; на модуле SoundFont — весь пресет (±24).
9e73d9d6|- **УНИСОН**: Осцилляторов на голос, расстроенных (РАССТРОЙКА) и разнесённых по стереополю.
9fbb84dd|- **СИЛА НАЖАТИЯ**: Насколько сильно играют экранные клавиши. На слое или модуле SoundFont: насколько сила нажатия меняет уровень (0 % — всегда полный).
c4f8e026|- **ВИД**: Что показывает область просмотра в Sapphire: таймлайн или трекер.
e4bac32e|- **ГОЛОСА**: Одновременных нот в режиме poly (с унисоном ноты × унисон — не больше 16). На модуле SoundFont: от 1 до 32 (стереосэмпл занимает два).
5861bcbb|- **ГРОМКОСТЬ**: Уровень инструмента до фейдера дорожки.
b96c2cee|- **ВОЛНА**: Форма осциллятора: пила, меандр (с ШИРИНОЙ ИМПУЛЬСА), треугольник, синус, шум.
64c25603|- **Одиннадцать языков** (1.5.4): ⚙ → Язык — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو. Вместе с ним меняются весь экран и это руководство. В микшерах каналы плавно растворяются под верхним рядом.
"""

    private const val BN_1 = """
1|প্রজেক্ট
2|নতুন
3|কাজ
4|ইমপোর্ট
5|বের করুন
6|সরান
7|এক্সপোর্ট
8|সব এক্সপোর্ট করুন
9|এখনই এক্সপোর্ট করুন
10|এক্সপোর্ট অপশন
11|এক্সপোর্ট যাচাই
12|সব গান এক্সপোর্ট করুন
13|Kadavra-তে এক্সপোর্ট করুন
14|এক্সপোর্ট বাতিল করুন
15|সাধারণ
16|ম্যানুয়াল
17|কী করবেন
18|খুলুন
19|বন্ধ করুন
20|হয়ে গেছে
21|বাতিল
22|সেভ করুন
23|এই নামে সেভ করুন
24|এখানে সেভ করুন
25|টেমপ্লেট হিসেবে সেভ করুন
26|লোড করুন
27|ডিলিট করুন
28|কপি করুন
29|কপি হয়েছে
30|পেস্ট করুন
31|এখানে পেস্ট করুন
32|এর পরে পেস্ট করুন
33|কার্সারে পেস্ট করুন
34|প্লেহেডে পেস্ট করুন
35|কাট করুন
36|ডুপ্লিকেট
37|ক্লোন
38|নাম বদলান
39|রিসেট
40|মুছুন
41|আগের অবস্থায় ফিরুন
42|আবার করুন
43|আরও
44|কম
45|আরও দেখান
46|কম দেখান
47|রাখুন
48|এটা রাখুন
49|বাদ দিন
50|সরিয়ে দিন
51|বদলান
52|এডিট করুন
53|সরান
54|উপরে সরান
55|নিচে সরান
56|এখানে সরান
57|মেলান
58|ভাগ করুন
59|বেছে নিন
60|কিছুই বাছা নেই
61|বাছাই বন্ধ করুন
62|তৈরি করুন
63|যোগ করুন
64|যোগ করুন:
65|কিছু না
66|সব
67|দুটোই
68|সবকিছু
69|হ্যাঁ
70|না
71|মানিয়ে নিন
72|স্ন্যাপ
73|খুঁজুন
74|শিরোনাম
75|ধরন
76|ফাইল
77|ফোল্ডার
78|নতুন ফোল্ডার
79|ফোল্ডার খুলুন
80|এখানে ফোল্ডার তৈরি করুন
81|তারিখ
82|ছবি
83|ছবি বাছুন
84|স্ক্রিন
85|টুল
86|ল্যান্ডস্কেপ
87|আইল্যান্ড
88|স্ট্যাটাস বার
89|হালকা ইফেক্ট
90|শুরুর শব্দ
91|স্থির আউটপুট
92|পরীক্ষা
93|এই ফোনের পরীক্ষা
94|এই ফোন মাপুন
95|ভাষা
96|স্ক্রাব
97|শব্দ: ইনপুট ও আউটপুট
98|নোট
99|দুবার ট্যাপ
100|… চিহ্নিত নোটও
101|ভাইব্রেট
102|ভাইব্রাটো সরানো হয়েছে
103|হেড
104|উপরে/নিচে
105|বাঁয়ে/ডানে
106|স্যাম্পল ফোল্ডার
107|স্যাম্পল ব্যাংক
108|স্যাম্পল ব্যাংক
109|অ্যাপে
110|চালান
111|থামান
112|বন্ধ
113|সামনে
114|লুপ
115|ফলাফল
116|মিক্সার
117|মিটার
118|রাউটিং
119|গেইন
120|ভলিউম
121|মিউট
122|আনমিউট
123|সব মিউট করুন
124|প্রতিটি চ্যানেল
125|রিসেট (কিছুই মিউট বা সোলো নয়)
126|মাস্টার ভলিউম
127|মাস্টার প্যান
128|কি
129|ভেলোসিটি নরম
130|ভেলোসিটি মাঝারি
131|ভেলোসিটি জোরে
132|লাইভ
133|লাইভ বন্ধ করুন
134|প্রসেস করুন
135|প্রিভিউ
136|প্রস্তুত
137|তাল ও টেম্পো
138|তাল
139|প্রজেক্টের টেম্পো
140|টেম্পো কার্ভ
141|প্রজেক্ট
142|প্রজেক্টেরটা
143|প্রজেক্টের তাল
144|স্কেল
145|মূল সুর
146|টাইম সিগনেচার
147|গ্রিড
148|ব্লক
149|ব্লক
150|চ্যানেল
151|চ্যানেল
152|নতুন চ্যানেল
153|খালি চ্যানেল
154|অডিও চ্যানেল
155|ইনস্ট্রুমেন্ট (প্লেহেডে একটি ব্লকসহ)
156|অডিও (রেকর্ড করুন বা আনুন)
157|অটোমেশন (মাস্টারের জন্য একটি সারি)
158|মাস্টার অটোমেট করুন
159|আরেকটি অটোমেশন
160|অটোমেশন
161|অটোমেট করুন
162|অটোমেশন সারি (টেম্পো, ইফেক্ট)
163|এখানে ব্লক
164|এখনও কোনো ব্লক নেই
165|গান
166|নতুন গান
167|প্যাটার্ন
168|চ্যানেল ক্লোন করুন
169|চ্যানেল ডিলিট করুন
170|বাঁয়ের চ্যানেল
171|ডানের চ্যানেল
172|মডিউল যোগ করুন
173|মাস্টারে যোগ করুন
174|ইনস্ট্রুমেন্ট
175|ইফেক্ট
176|ইফেক্ট
177|অডিও
178|লেয়ার
179|নতুন লেয়ার
180|এই লেয়ার সরান
181|ড্রাম মেশিন
182|অসিলেটর
183|আর্পেজিয়েটর
184|মডিউল
185|মডিউল
186|এই মডিউল
187|মডিউল কপি করুন
188|ইফেক্ট কপি করুন
189|ইনস্ট্রুমেন্ট কপি করুন
190|সব কপি করুন
191|ইফেক্ট পেস্ট করুন
192|ইফেক্ট মুছুন
193|চালু: বাইপাস করতে ট্যাপ করুন
194|বাইপাস: চালু করতে ট্যাপ করুন
195|সোর্স
196|ফিল্টার
197|লেভেল
198|ভয়েস
199|ভয়েস
200|LFO কোথায়
201|LFO পরিমাণ
202|পরিমাণ
203|অক্টেভ
204|সেমিটোন
205|সূক্ষ্ম
206|স্যাম্পল
207|স্যাম্পল
208|স্লাইস
209|নরমালাইজ
210|উল্টো
211|নোট খুঁজুন
212|পিচ
213|ফেড ইন
214|ফেড আউট
215|লুপ ফেড
216|কি চেপে রাখা পর্যন্ত
217|কি অনুসরণ করে
218|পিয়ানো রোল
219|স্লাইড
220|স্লাইড নেই
221|স্লাইড জুড়ুন
222|কার্ভ
223|নোট এডিট করুন
224|বাছাই করা নোট ডিলিট করুন
225|বাছাই করা নোট কপি করুন
226|গ্রিডে কোয়ান্টাইজ করুন
227|অক্টেভ উপরে
228|অক্টেভ নিচে
229|এক অক্টেভ উপরে
230|এক অক্টেভ নিচে
231|এক সেমিটোন উপরে
232|এক সেমিটোন নিচে
233|ভেলোসিটি
234|দৈর্ঘ্য
235|এখনও কোনো কাজ নেই।
236|এখানে এখনও কিছু নেই।
237|এই প্রজেক্ট খুলুন
238|এই প্রজেক্টের নাম বদলান
239|গান ইমপোর্ট করুন
240|ফোল্ডার ইমপোর্ট করুন
241|অডিও ইমপোর্ট করুন
242|ZIP ইমপোর্ট করুন
243|ZIP এক্সপোর্ট করুন
244|ব্যাংক বাছুন
245|স্যাম্পল ব্যাংক থেকে
246|ফোনে খুঁজুন
247|প্রিসেট
248|ট্র্যাকার
249|টাইমলাইন
250|মডিউলে
251|ট্র্যাক
252|জায়গা
253|স্পেকট্রাম
254|স্পেকট্রোগ্রাম
255|১ বার
256|১ বিট
257|২ বার
258|৪ বার
259|৮ বার
260|১৬ বার
261|২ বিট
262|১/২ বার
263|১/২ বিট
264|১/৩ বিট
265|১/৪ বিট
266|১/৪ ট্রিপলেট
267|১/৮ ট্রিপলেট
268|১/৮ ডটেড
269|১/১৬ ট্রিপলেট
270|১/১৬ ট্রিপলেট
271|১৬ (পরিষ্কার)
272|A-কে B-এর লাউডনেসে
273|A ধূসর · B রঙিন
274|একটি মডিউলার প্যাচ
275|একটি প্রিসেট
276|A থেকে B
277|A: আগে
278|B: পরে
279|B থেকে A
280|একটি WAV…
282|সামনে
283|পরে
284|পরে (কার্ভ পেরিয়ে)
285|এর পরে
286|ঠিক এর পরে
287|অ্যালবাম
288|অ্যালগরিদমিক
289|সব বন্ধ
290|ALT
291|পরিবেশ
292|অ্যাম্প ডিলে
293|অ্যাম্প হোল্ড
294|বিশ্লেষণ করুন
295|অ্যানালাইজার
296|কার্ভের পেছনে অ্যানালাইজার
297|বিশ্লেষণ
298|এই লেয়ারের নিচে আরেকটি ওয়েভ
299|আরেকটি ওয়েভ, একই এনভেলপ
300|যেকোনো নোট আঁকা যায়
301|আর্চ
302|আর্প
303|আর্প গেট
304|আর্প ল্যাচ
305|আর্প অক্টেভ
306|আর্প রেট
307|আর্প সুইং
308|আর্পেজিয়েটর রেট
309|শিল্পী
310|যেমন আছে
311|যতক্ষণ চলে
312|যেমন বাজানো
313|প্রিসেট হিসেবে
314|যেমন রেকর্ড হয়েছে
315|অসমমিত
316|শেষে
317|সর্বোচ্চ
318|প্লেহেডে
319|শুরুতে
320|কার্সারে
321|অ্যাটাক
322|অ্যাটাক
323|অ্যাটেনুভার্টার
324|চ্যানেলের অডিও
325|শুধু অডিও
326|অটো
327|অটো M
328|অটোমেট (চ্যানেল
329|চ্যানেল অটোমেট করুন
330|গড়
331|অক্ষ
332|B-এর ভাগ
333|পেছনে
334|পেছনের দিকে
335|ব্যালান্স
336|ব্যান্ড
337|ব্যান্ড-পাস
338|ব্যাংক
339|বার
340|বার
341|সাধারণ ভয়েস
342|বেস
343|বিট
344|বিট
345|আগে
346|আগে (প্লেহেডের ট্র্যাক)
347|আগে/পরে: একটি অপারেশনের প্রিভিউ
348|বেল
349|নিচে
350|মার্কারের মাঝে
351|মার্কারের মাঝে
352|বাইপোলার
353|বিট
355|মিশ্রণ
356|নীল
357|ব্লুজ
358|বুস্ট
360|BPM
361|উজ্জ্বল
362|উজ্জ্বল জায়গা
363|উজ্জ্বলতা
364|আনুন
365|বাদামি
366|বাস
367|বাইপাস
368|কেবল
369|ক্যাথেড্রাল
370|সিলিং
371|মাঝখান
372|সেন্ট
373|চ্যানেল
374|চেম্বার
375|সম্ভাবনা
376|সম্ভাবনা A
377|সম্ভাবনা B
378|বদলানো হয়েছে
379|বিশৃঙ্খলা
380|বিশৃঙ্খল
381|Charon প্রিসেট
382|চোক
383|বাছুন
384|স্যাম্পল ফোল্ডার বাছুন…
385|কর্ড
386|কোরাস
387|ক্রোম.
388|ক্রোমাটিক
389|ক্লাসিক
390|কাট মুছুন
391|এনভেলপ মুছুন
392|এর স্টেপ মুছুন
393|চিহ্ন মুছুন
394|ক্লিক
395|ক্লিপ লেভেল
396|ক্লক
397|ক্লক ডিভাইডার
398|মেঘ
399|রং
400|রং
401|রং কোথা থেকে
402|মন্তব্য
403|কম্প্রেসার
404|স্থির
405|কনভলিউশন
406|কনভলভার
407|সম্পর্ক
408|সংখ্যা
409|গতিপথ
410|ক্রপ
411|গুঁড়ো করুন
412|ক্রাশার
413|কার্ভ
414|কাস্টম
415|কাট ছড়ানো
416|জোরে হলে কাটুন
417|কাটঅফ
418|কাট
420|CV পরিমাণ
421|ড্যাম্পিং
422|অন্ধকার জায়গা
423|dB/অক্ট
424|ডি-এসার
425|ডিকে
426|ডিফল্ট
427|ডিলিট
428|চিহ্ন ডিলিট
429|পয়েন্ট ডিলিট
430|পয়েন্ট ডিলিট
431|ডিলে
432|ডিলে টাইম
433|কোন প্রিসেট ডিলিট করবেন
434|ডিলিট হয়েছে
435|ঘনত্ব
436|গভীরতা
437|গভীরতা ডিকে
438|গভীরতা হোল্ড
439|শনাক্ত করুন
440|ডিটিউন
441|বিচ্যুতি
442|ছড়ানো
443|ডিস্টর্শন
444|ডিদার (১৬ ও ২৪ বিট)
445|ভাগ করুন
446|বিভাজন
447|ডোরিয়ান
448|ডটেড
449|নিচে
450|আঁকা
451|ড্রাইভ
452|ড্রোন
453|বাদ দিন
454|ডাকিং
455|ডুপ্লিকেট
456|ডুপ্লিকেট হয়েছে:
457|ডায়নামিক EQ
458|ডায়নামিক্স
459|প্রতিটি
460|প্রথম প্রতিফলন
461|প্রতিধ্বনি
462|প্রান্ত ইন
463|প্রান্ত আউট
464|প্রান্ত
465|এডিট হয়েছে
466|নইলে
467|খালি
468|শেষ
469|শেষ প্লেহেডে
470|শুধু ইঞ্জিনের গতি (প্রায় ১ মিনিট)
471|দল
472|এনভ.
473|এনভেলপ পরিমাণ
474|এনভেলপ চক্র
475|এনভেলপ গভীরতা
476|এনভেলপ ফেজ
477|এনভেলপ আকার
478|এনভেলপ কোথায়
479|এনভেলপ
480|এনভেলপ
481|EQ
482|সমান
483|সমান পাওয়ার
484|ইউক্লিডিয়ান
485|ইভেন্ট কোথা থেকে
486|প্রতি
487|প্রতি ২ স্টেপে
488|প্রতি ৪ স্টেপে (বিটে)
489|প্রতি ৮ স্টেপে
490|প্রতিটি স্টেপ
491|এক্সাইটার
492|সূচকীয়
493|এখানে এক্সপোর্ট করুন
494|এক্সপোর্ট… (ফোল্ডার বাছুন)
495|এক্সপোর্ট… (জায়গা বাছুন)
496|এক্সট্রিম
497|গুণক
498|ফেড
499|পতন
500|পরিবার
501|দ্রুত
502|FB ড্রাইভ
503|FB উঁচু
504|FB নিচু
505|ফিডব্যাক
506|ফিডব্যাক R
507|গ্রুভ
509|প্যাড ভরুন
510|ফিল্টার ডিলে
511|ফিল্টার হোল্ড
512|ফিল্টার
513|ক্লিপ মানিয়ে নিন
514|সমতল
515|উল্টান
516|ফ্লাটার
518|FM গভীরতা
519|ভাঁজ
520|অনুসরণ করুন
521|ফলোয়ার
522|ভুলে যান
523|ফ্র্যাক্টাল
524|ফ্রেম
525|ফ্রেম প্রতি সেকেন্ডে।
526|হারানো ফ্রেম
527|মুক্ত
528|মুক্ত (সময় ms-এ)
529|ফ্রিজ
530|ফ্রিজ (প্লেহেড স্থির)
531|এখানে ফ্রিজ
532|ফ্রিজ:
533|ফ্রিকোয়েন্সি
534|থেকে
535|একটি ট্র্যাক থেকে
536|একটি ট্র্যাক থেকে:
537|বার থেকে
538|ফ্রিজ করা
539|পুরো
540|পূর্ণ পরীক্ষা — দীর্ঘ (প্রায় ১২ মিনিট: গরম, ধীর হওয়া, মেমরি)
541|পূর্ণ পরীক্ষা — দ্রুত (প্রায় ৪ মিনিট)
542|FX
543|FX এডিট
544|FX মিক্স
545|গেইন B
546|গামা
547|ফাঁক
548|গেট
549|গেট টুল
550|গস
551|গ্লাইড
552|গ্লিস.
553|গ্লু:
554|গ্রেইন
555|গ্রেইন অবস্থান
556|গ্রেইন সাইজ
557|গ্রেইন
558|গ্রেইন সাইজ
559|গ্র্যানুলার
560|গ্র্যানুলেশন
561|সবুজ
562|বৃদ্ধি
563|হাস
564|হল
565|হ্যান
566|জোরে
567|হার্ড ক্লিপ
568|হারমোনিক
569|হারমোনিক মাইনর
570|হারমোনিক্স
571|হারমনি
572|লুকানো
573|উঁচু
574|উঁচু ডিকে
575|উঁচু গেইন
576|হাই শেলফ
577|উঁচু থ্রেশহোল্ড
578|হাই-পাস
579|ইতিহাস
580|আঘাত
581|হোল্ড
582|কতক্ষণ
583|ক্লিপ কীভাবে বাজে
584|HP
585|রঙের ধরন
586|হিউম্যান
587|হাইব্রিড
588|I (ধীর)
589|I + II (দ্রুত ঝিলিক)
590|II (আরও গভীর)
591|ইমপালস রেসপন্স
592|ইন
593|ইন কার্ভ
594|ব্যাংকে
595|ইনপুট
596|ঢোকান
597|ইনসার্ট (ক্রমানুসারে; সিগন্যাল প্রতিটির মধ্য দিয়ে যায়)
598|ব্যতিচার
599|ব্যবধান
600|নোটে
601|উল্টো
602|উল্টান
603|ইনভার্টার
604|IR
605|IR দৈর্ঘ্য
606|IR উল্টো
607|IR শুরু
608|খালি
609|পাওয়া যায়নি
610|স্থায়িত্ব
611|আইটেম
612|আইটেম
613|নিজস্ব (সাউন্ডফন্ট বা প্যাচ)
614|প্রতিটি কি-তে নিজস্ব
615|জিটার
616|জুড়ুন
617|জোড়া
618|kbit/s
619|ব্যাংকে রাখুন
620|চালানোর সময় রাখুন
621|বাছাই রাখুন
622|উঁচু কি
623|নিচু কি
624|কি ট্র্যাক
625|কি: নিজে
626|kHz
627|কিট লেভেল
628|নি
629|ল্যাডার
630|ল্যাচ
631|লেয়ার মিক্স
632|লেয়ার পিচ
633|শিখুন
634|দুদিকেই বাম
635|লেগাটো গ্লাইড
636|দৈর্ঘ্য
637|লেভেল A
638|লেভেল B
639|লেভেল কোথা থেকে
640|লেভেল
641|LFO
642|LFO ডিলে
643|LFO গভীরতা
644|LFO নড়ায়
645|LFO রেট
646|LFO আকার
647|LFO সিঙ্ক
648|LFO ওয়েভ
649|জোরে হলে তুলুন
650|আস্তে হলে তুলুন
651|উজ্জ্বলতা
652|লিমিটার
653|লিনিয়ার
654|লিনিয়ার গভীরতা
655|লিনিয়ার FM
656|লিনিয়ার
657|লিংক
658|শুনুন
659|লক
660|লোক্রিয়ান
661|লগ
662|লজিস্টিক
663|এর চেয়ে লম্বা
664|সবচেয়ে লম্বা
665|লুকঅ্যাহেড
666|নিচু
667|নিচু / মাঝারি
668|নিচু ডিকে
669|নিচু গেইন
670|লো শেলফ
671|নিচু থ্রেশহোল্ড
672|লো-পাস
673|LP
674|LUFS
675|লেভেল ছড়ানো
676|লিডিয়ান
677|M প্যান
678|জাদু
679|চুম্বক
680|বিদ্যুতের গুঞ্জন
681|মেজর
682|মেজর পেন্টাটনিক
683|একটি তৈরি করুন
684|মেকআপ
685|ম্যালেট
686|ম্যাপ
687|চিহ্ন দিন
688|চিহ্ন ▶
689|◀ চিহ্ন
690|চিহ্ন
691|মাস্টার
692|মাস্টার · টেম্পো
693|মাস্টার · ভলিউম (মিক্স)
694|মাস্টারিং
695|মেলান
696|সর্বোচ্চ দৈর্ঘ্য
697|মাপুন
698|মেলোডিক মাইনর
699|মেটাল
700|মিটার · মাস্টার M
701|মাইক্রোফেড
702|মাঝারি / উঁচু
703|মিড / সাইড
704|মাঝারি গেইন
705|মাঝারি থ্রেশহোল্ড
706|MIDI
707|ন্যূনতম নীরবতা
708|মাইনর
709|মাইনর পেন্টাটনিক
710|মিক্স
711|মিক্সোলিডিয়ান
712|মড
713|মড গভীরতা
714|মড রেট
715|মোড
716|মোডের ডিফল্ট
717|মোড:
718|মোড
719|মডুলেশন
720|মোনো
721|ms
722|মাস্টার
723|মাল্টিব্যান্ড
724|গুণ
725|সবচেয়ে কাছের
726|নতুন দৈর্ঘ্য
727|টেমপ্লেট থেকে নতুন প্রজেক্ট
728|পরের
729|এখনও কোনো কেবল নেই
730|এখনও কোনো ক্লিপ নেই
731|ছবি নেই
732|কোনো ইনসার্ট নেই: নিচে একটি যোগ করুন।
733|কোনো Kadavra ট্র্যাকে অডিও নেই
734|কোনো নোট বাছা নেই: ট্র্যাকার বা পিয়ানো রোলে একটি ট্যাপ করুন
735|কোনো পয়েন্ট নেই: কন্ট্রোলের নিজের মান ব্যবহার হয়।
736|কোনো সমস্যা পাওয়া যায়নি
737|এখনও কোনো স্যাম্পল নেই।
738|কিছুই বাছা নেই
739|এখনও কোনো সাউন্ডফন্ট নেই
740|এখনও কোনো স্পেকট্রাম নেই
741|কোনো ট্র্যাকে অডিও নেই
742|ভিডিও নেই
743|নয়েজ
744|নয়েজ প্রোফাইল
745|স্বাভাবিক
746|নরমালাইজ
747|নচ
748|নোট
749|নোট বেন্ড
750|নোট এক্সপ্রেশন
751|আঁকা ও বাজানো নোট স্কেলের মধ্যে থাকে
752|কিছু না
753|মার্কারের মাঝে কিছু নেই
754|কিছুই নড়ে না
755|মিক্সে কিছুই বাজছে না
756|এক্সপোর্ট করার মতো কিছু নেই
757|মিক্স করার মতো কিছু নেই
758|বাজানোর মতো কিছু নেই
759|কিছুই রেকর্ড হয়নি
760|এখন Kadavra-তে
761|অক্টেভ
762|এর মধ্যে
763|বারের
764|বন্ধ
765|বন্ধ (নীরব)
766|অফ-বিট (প্রতি জোড়ার দ্বিতীয়টি)
767|বন্ধ: নীরবতা
768|অফসেট
769|ঠিক আছে
770|পুরনো প্রজেক্ট
771|চালু
772|চালু (ট্র্যাকার, পিয়ানো রোল…)
773|ট্র্যাকে
774|চালু: উল্টো দিকে
775|চালু: কার্সার থেকে যায়
776|একবার, শেষ পর্যন্ত
777|অনসেট
778|এখনই খুলুন
779|অপারেশন
780|ক্রম
781|মূল
782|মূল
783|আউট
784|আউট কার্ভ
785|আউটপুট
786|আউটপুট ও সেন্ড
787|আউটপুট:
788|ওভারল্যাপ
789|ওভাররাইট
790|ওভারল্যাপ দৈর্ঘ্য
791|ওভারল্যাপ সীমা
792|প্যাড
793|প্যান
794|প্যান A
795|প্যান B
796|প্যান কোথা থেকে
797|প্যানিক
798|প্যানিং
799|প্যাচ
800|পিক
801|প্যাডেল
802|পেন্টা
803|প্রতি বিটে
804|বাজান
805|ফেজ
806|ফেজ ডিলে
807|ফ্রিজিয়ান
808|শব্দে রূপান্তরের জন্য একটি ছবি বাছুন
809|ছবি
810|টুকরো
811|পিং
812|পিং উল্টো
813|গোলাপি
814|পিচ উঁচু
815|পিচ নিচু
816|পিচ এলোমেলো
817|প্লেট
818|প্লাক
819|টোকা দেওয়া তার
820|পোলারিটি
821|পলি ·
822|অবস্থান
823|পোস্ট
824|পাওয়ার
825|প্রি
826|প্রি-ডিলে
827|প্রি-ডিলে
828|প্রিসেট
829|এই সেশনের প্রিসেট
830|আগের
831|আগের
832|আর্প নোটে লিখুন
833|এটা নোটে রূপান্তর করুন
834|সম্ভা.
835|সম্ভাবনা
836|প্রোফাইল
837|প্রজেক্ট ডিলিট হয়েছে
838|প্রজেক্ট এক্সপোর্ট হয়েছে
839|প্রজেক্ট ইমপোর্ট হয়েছে:
840|পালস
841|পালস প্রস্থ
842|পালস
843|পাম্প
844|PWM
845|মান
846|কোয়ান্ট.
847|কোয়ান্টাইজ
848|কোয়ান্টাইজ
849|কোয়ান্টাইজার
850|সারিতে:
851|R / সাইড
852|শুধু R
853|L / মিড
854|L / মোনো
855|শুধু L
856|র‍্যাক
857|র‍্যাম্প
858|এলোমেলো
859|পরিসর
860|র‍্যাচেট
861|রেট
862|রেট মড
863|অনুপাত
864|কাঁচা নয়েজ
865|পড়া হচ্ছে…
866|রেকর্ড
867|রেকর্ড হয়েছে
868|আউটপুট রেকর্ড হয়েছে:
869|আয়ত
870|রেক্টিফাই
871|লাল
872|লাল−নীল
873|কমান
874|রিজিয়ন
875|রিজিয়ন
876|রিলিজ
877|সরান (গানগুলো নিজের কপি রাখে)
878|বাস সরান
879|চ্যানেল রেন্ডার করুন
880|বদলে দিন
881|রেজো
882|চালানোর সময় রিসেট
883|রেজো
884|রেজো ড্যাম্প
885|রেজো অনুপাত
886|রেজো অনুরণন
887|রেজো টিউন
888|রেজোলিউশন
889|রেজোন্যান্স
890|রেজোনেটর
891|রেজোনেটর অনুপাত
892|রেসপন্স
893|বিরতি
894|ঠিক করুন
895|রিট্রিগার
896|উল্টো
897|রিভার্ব
898|দুদিকেই ডান
899|রেশ
900|রিপল
901|উত্থান
902|উত্থান-পতন
903|RMS
904|এলোমেলো পড়া
905|রোল পিচ
906|রোল ভেলোসিটি
907|রুম
908|রুম (ডিকে, সাইজ ও বাকিটা ঠিক করে)
909|ঘোরান
910|রুট
911|সারি
912|সারি / বিট
913|প্রতি বিটে সারি (পিয়ানো রোলের গ্রিড)
914|সারি/বিট
915|সারি…
916|RT60
917|চালান
918|S-কার্ভ
919|Safo প্রিসেট (লুপ ও দৈর্ঘ্য একই থাকে)
920|স্যাম্পল রেট
921|ব্যাংকের স্যাম্পল
922|স্যাচুরেশন
923|এখানে এই নামে সেভ করুন…
924|প্রিসেট সেভ করুন
925|স'
926|স্কেল লক
927|স্ক্যান
928|স্ক্রাব: বন্ধ
929|স্ক্রাব: চালু
930|দ্বিতীয় সোর্স (আরেকটি ট্র্যাক)
931|সিড
932|সিডের
933|আগে একটি রিজিয়ন বাছুন
934|বাছাই
935|সেমিটোন
936|Sapphire-এ পাঠান (নতুন অডিও চ্যানেল)
937|সেন্ড → B
938|সেন্ডের জন্য বাস দরকার: উপরে + বাস।
939|সংবেদন
940|সংবেদনশীলতা
941|সিকোয়েন্স
942|সিকোয়েন্সিং
943|আকার
944|এই পয়েন্ট থেকে আকার
945|আকার…
946|সরান
947|ছোট করুন
948|সবচেয়ে ছোট
949|দেখা যাচ্ছে
950|শাফল
951|সাইড
952|নীরবতার দৈর্ঘ্য
953|নীরবতার বৈচিত্র্য
954|নীরবতা
955|নীরব অংশ
956|নীরব
957|সাইন
958|সাইজ
959|সাইজ বৈচিত্র্য
960|স্লিউ
961|স্লাইস
962|ব্রেক কাটুন: কেটে ফেলুন
963|ব্রেক কাটুন…
964|স্লাইস A
965|স্লাইস B
966|স্লাইস কোথা থেকে
967|ঢাল
968|স্মিয়ার
969|মসৃণ
970|নরম
971|সফট ক্লিপ
972|সোলো
973|শব্দ
974|সাউন্ডফন্ট
975|ব্যাংকের সাউন্ডফন্ট
976|সাউন্ডফন্ট…
977|শব্দ
978|সোর্স
979|জায়গা
980|স্পেক.
981|স্পেকট্রাল
982|স্পেকট্রাল: মুহূর্তের স্পেকট্রাম ধরে রাখা, একটি নরম প্যাড
983|গ্রেইন: একটি ছোট গ্রেইন বারবার, থেমে থাকা টেপের মতো
984|কথা
985|গতি
986|গতির পরিমাণ
987|সর্পিল
988|আলাদা (শুধু ব্যান্ড)
989|চ্যানেল আলাদা করুন
990|স্প্রে
991|বিস্তার
992|স্প্রিং
993|স্কোয়ার
994|সোর্স
995|সাধারণ
996|শুরু
997|শুরু প্লেহেডে
998|স্টেপ
999|স্টেপ দৈর্ঘ্য
1000|স্টেপ সিকোয়েন্সার
1001|স্টেপ
1002|স্টেপের মধ্যে
1003|স্টেপ ›
1004|‹ স্টেপ
1005|স্টেরিও
1006|স্টেরিও মোড
1007|সোজা
1008|আঘাত
1009|আঘাতের লেভেল
1010|তার
1011|স্টুডিও
1012|স্টাটার
1013|সাব
1014|যোগফল
1015|দুদিকেই যোগফল
1016|সাসটেইন
1017|অদলবদল
1018|সোয়েল
1019|সুইং
1020|প্রতিসাম্য
1021|সিঙ্ক
1022|সিস্টেম
1023|ট্যাগ (খালি: কিছু লেখা হয় না)
1024|টেইল
1025|খুলে নিন
1026|টেপ
1027|টেপ ডিলে
1028|টেপ: নিজস্ব গতি; পিচে গতি বদলায়
1029|ট্যাপ
1030|লক্ষ্য
1031|টেমপ্লেট সেভ হয়েছে:
1032|টেমপ্লেট:
1033|টেম্পো
1034|টেম্পো ব্লক
1035|ব্রেক
1036|ক্লিপ
1037|সাউন্ডফন্টের নিজস্ব
1038|গানের নিজস্ব · ↕ টানুন বা লিখুন
1039|প্রজেক্টের · ↕ টানুন বা লিখুন
1040|এই ইঞ্জিন এখনও পাওয়া যায় না।
1041|থ্রেশহোল্ড
1042|থ্রেশহোল্ড
1043|ঢাল
1044|টিম্বার
1045|সময়
1046|বার
1047|পর্যন্ত
1048|বার পর্যন্ত
1049|বারে
1050|ক্লিপবোর্ডে
1051|Kadavra-তে
1052|প্লেহেডে
1053|সারিতে
1054|▏-এ
1055|টোন
1056|TPDF: আগে প্রতিটি এক্সপোর্ট এটাই ব্যবহার করত। প্রায় সবকিছুর জন্য ঠিক।
1057|ট্রানজিয়েন্ট
1058|ট্রানজিশন
1059|ট্রান্সপোর্ট
1060|ট্রান্সপোজ
1061|ট্রেমোলো
1062|ত্রিভুজ
1063|ত্রিভুজ
1064|ট্রিগার
1065|ট্রিম
1066|ট্রিপলেট
1067|ট্রু পিক
1068|টিউন
1069|দুটি নতুন ট্র্যাক
1070|প্লেহেডের নিচে
1071|ইউনিসন
1072|উপরে
1073|উপর-নিচ
1074|ইউটিলিটি
1075|বৈচিত্র্য
1076|বদলান
1077|বিশাল
1078|VCA
1079|VCO
1080|ভেল.
1081|ভেলোসিটি উঁচু
1082|ভেলোসিটি নিচু
1083|ভাইব্রাটো
1084|ভিডিও · ট্র্যাক
1085|ভিউ
1086|বেগুনি
1087|ভোকোডার
1088|ভয়েস মোড
1089|ভয়েস ফেজ
1090|স্বরবর্ণ
1091|র‍্যান্ডম ওয়াক
1092|দেয়াল
1093|ওয়ার্প (টেম্পো)
1094|ওয়ার্প: টেম্পো অনুসরণ করে
1095|ওয়েভ
1096|ওয়েভফর্ম
1097|ওয়েভটেবিল
1098|ওয়েট
1099|কোথায়
1100|সাদা
1101|পুরো
1102|হোল টোন
1103|পুরো ট্র্যাক
1104|চওড়া (পুরো শব্দ)
1105|প্রস্থ
1106|উইন্ডো
1107|অডিওসহ (যেকোনো ফোনে খোলে)
1108|অডিও ছাড়া (ছোট: যেখানে খোলা হয় সেখানে শব্দ খোঁজা হয়)
1109|কাজ করে
1110|সর্বোচ্চ কাজ করে
1111|ওয়াও
1112|র‍্যাপ
1113|লিখুন
1114|ক্রসফেড
1115|· স্থির
1116|· কিট
1117|· আরও এডিট
1118|· উল্টো
1119|· সারি
1120|· স্ক্যান
1121|· ● অটোমেশন প্রস্তুত
1122|‹ পেছনে
1123|→ জ্বলন্ত ইনপুট
1124|→ মার্কার
1125|→ মার্কার + টেম্পো
1126|▶ A আগে
1127|▶ B পরে
1128|▶ ভিডিও · ট্র্যাক
1129|○ মেট্রোনোম
1130|● মেট্রোনোম
1131|● রেকর্ড
1132|+dB
1133|−dB
1134|মার্কার
1135|পয়েন্ট
1136|সারি
1137|সেন্ড
1138|প্রজেক্ট ফোল্ডারের অনুমতি দিন
1139|ইনস্ট্রুমেন্ট ছাড়া পুরনো চ্যানেল
1140|অটোমেশন মোড
1141|B/A ম্যাপ
1142|নিচে বাঁকা
1143|উপরে বাঁকা
1144|বাছাইকারী খোলা গেল না:
1145|রেকর্ডিং লেখা গেল না:
1146|এই রিপোর্টটি কপি করে পাঠান; এতেই সমস্যা ঠিক করা যায়। ডিভাইস থেকে নিজে থেকে কিছুই যায় না।
1147|ফলাফল প্রয়োগ করা গেল না:
1148|পড়া গেল না
1149|প্রজেক্ট খোলা গেল না:
1150|দিক
1151|ইঞ্জিনের গতি (প্রায় ১ মিনিট)
1152|মাস্টারের প্রতিটি প্যারামিটারের নিজস্ব সারি আছে
1153|যা কিছু বাজে
1154|কোনো মডিউল নেই
1155|প্রজেক্ট এক্সপোর্ট:
1156|FFT সাইজ
1157|ফাইল
1158|পূর্ণ পরীক্ষা — দীর্ঘ (প্রায় ১২ মিনিট)
1159|মার্কারের মাঝে অডিও নেই
1160|প্রজেক্ট ইমপোর্ট:
1161|ভেতরের রেকর্ডিং ব্যর্থ:
1162|Kadavra ভরা: মিক্সের জন্য একটি ট্র্যাক বাছুন
1163|কি: T
1164|বাম
1165|ডান
1166|বাম / ডান
1167|লাইভ Safo-র জন্য বাছাই করা ট্র্যাকে অডিও লাগবে (বা মাইক্রোফোন ইনপুট ব্যবহার করুন)
1168|লাউডনেস লক্ষ্য
1169|merge: ট্র্যাক B বাছুন (অডিওসহ আরেকটি ট্র্যাক)
1170|merge: অডিওসহ আর কোনো খালি ট্র্যাক নেই
1171|merge: যোগ করার মতো অডিওসহ আর কোনো ট্র্যাক নেই
1172|merge: B হিসেবে ব্যবহার করতে আরেকটি ট্র্যাকে অডিও দিন
1173|merge: সর্বোচ্চ সাতটি সোর্স
1174|merge: ট্র্যাক A (বাছাই করা) অডিও দরকার
1175|মাইক্রোফোন চালু করা গেল না
1176|নতুন প্রজেক্ট:
1177|ডিদার নেই: আগে থেকেই ১৬ বা ২৪ বিট অডিওর জন্য নিখুঁত; আস্তে ফেডে দানাদার শোনাতে পারে।
"""

    private const val BN_2 = """
1178|এই সেশনে কোনো প্রিসেট নেই: প্রিসেট সেভ করুন দিয়ে প্যাচটি তার নামে রাখা হয়।
1179|এখনও কোনো স্যাম্পল ফোল্ডার নেই: আপনার শব্দসহ ফোনের ফোল্ডার বাছুন (WAV, MP3, FLAC, OGG, M4A…)।
1180|মার্কারের মাঝে কোনো ট্র্যাকে অডিও নেই
1181|কোনো ট্র্যাকে ভিডিও নেই: আগে একটি ভিডিও ফাইল ইমপোর্ট করুন
1182|এখনও কিছু নেই। একটি .sf2 ইমপোর্ট করুন: এটি প্রতিটি গানের জন্য এখানেই থাকবে।
1183|এখনও কিছু নেই। একটি অডিও ফাইল ইমপোর্ট করুন বা ট্র্যাক থেকে নিন: এটি প্রতিটি গানের জন্য এখানেই থাকবে।
1184|লোড হয়নি:
1185|নোটের দৈর্ঘ্য
1186|এই মডিউলের কিছুই অটোমেট করা যায় না
1187|পিক হোল্ড
1188|বাজাতে সমস্যা:
1189|এই প্রজেক্ট ও এর অডিও চিরতরে সরাতে আবার ডিলিট চাপুন
1190|রেকর্ডিং ব্যর্থ:
1191|কার্ভ আঁকতে একটি নোট বাছুন (ট্র্যাকার বা পিয়ানো রোল)
1192|সেশন রেট
1193|শেপড: ৫ kHz-এর নিচে প্রায় ১৬ dB কম নয়েজ, ১২ kHz-এর উপরে বেশি। ১৬-বিট মাস্টারের জন্য।
1194|দেখান
1195|সাইডচেইন
1196|slicer: বাছাই করা ট্র্যাকে অডিও দরকার
1197|শব্দ আউটপুট
1198|সোর্স B
1199|স্পেকট্রাম গড়
1200|ভাগ: প্লেহেড বাছাই করা ট্র্যাকের কোনো রিজিয়নের উপর নেই
1201|সেশন রেট বদলাতে বাজানো-সংক্রান্ত কাজ (রেকর্ডিং, লাইভ, মনিটর, প্রসেসিং) থামান
1202|আগে মাইক্রোফোন রেকর্ডিং থামান
1203|আগে রেকর্ডিং থামান
1204|আগে টাইমলাইনে একটি রিজিয়ন ট্যাপ করুন
1205|এডিট হওয়া প্যাটার্ন বসাতে এখানে ট্যাপ করুন
1206|টেম্পো কার্ভ চালু
1207|সেই ফলাফল আর নেই
1208|অ্যাপের ব্যাংক: প্রতিটি গানে
1209|মাইক্রোফোনের অনুমতি দেওয়া হয়নি: রেকর্ডিং ও লাইভ ইনপুটের জন্য এটি দরকার
1210|খোলা প্রজেক্ট ডিলিট করা যায় না: আগে আরেকটি খুলুন
1211|প্রজেক্ট পুরোপুরি ডিলিট করা গেল না
1212|বাছাই করা ট্র্যাকে অডিও নেই
1213|সেশন সেভ করা গেল না:
1214|সেশন ভরা: মিক্স এখানে রাখুন (এর অডিও বদলে যাবে)
1215|এই ইঞ্জিনের জন্য বাছাই করা ট্র্যাকে অডিও দরকার
1216|প্রায় ৩ মিনিটের চেয়ে লম্বা ট্র্যাক (স্টেরিও): লাইভ Safo এটি স্টোরেজ থেকে পড়ে এবং আটকে যেতে পারে
1217|velazquez: আগে একটি ছবি বাছুন
1218|wagner: কনভলিউশনের জন্য একটি ইমপালস রেসপন্স (WAV) ইমপোর্ট করুন
1219|wagner: মিক্স ০, করার কিছু নেই
1220|heisenberg: মিক্স ০ ও আকার বন্ধ, করার কিছু নেই
1221|charon: বদলানোর কিছু নেই (সব ব্যান্ড সমতল বা বন্ধ)
1222|চলমান কাজের জন্য অপেক্ষা করুন
1223|আগে চলমান কাজের জন্য অপেক্ষা করুন (বা রেকর্ডিং থামান)
1224|আগে চলমান কাজের জন্য অপেক্ষা করুন
1225|চলমান কাজ শেষ হওয়া পর্যন্ত অপেক্ষা করুন
1226|ওয়ার্প: ক্লিপ পর্যন্ত টানা — টেম্পো অনুসরণ করে, পিচ আলাদা
1227|আগে অপেক্ষমাণ ফলাফল প্রয়োগ, এক্সপোর্ট বা বাদ দিন: বেঞ্চমার্ক প্রসেসিংয়ের জায়গা নেয়
1228|আগে অপেক্ষমাণ ফলাফল প্রয়োগ, এক্সপোর্ট বা বাদ দিন: পরীক্ষাটি প্রসেসিংয়ের জায়গা নেয়
1229|−14 LUFS · স্ট্রিমিং
1230|−16 LUFS · পডকাস্ট
1231|−23 LUFS · সম্প্রচার
1232|−9 LUFS · জোরালো মাস্টার
1233|অ্যাটাক → মার্কার
1234|কাটের জায়গায় ক্রসফেড
1235|ক্লিক সরান
1236|ক্লিপিং সারান
1237|গুঞ্জন সরান
1238|পপ ও আকস্মিক নয়েজ সরান
1239|এনভেলপ পয়েন্ট
1240|এক্সপ্যান্ডার
1241|ফেড
1242|সময়ের সাথে মানিয়ে নিন
1243|এক ফাইলে জুড়ুন
1244|মোনো → স্টেরিও
1245|নয়েজ গেট
1246|নয়েজ কমান
1247|পিচ (দৈর্ঘ্য একই)
1248|DC অফসেট সরান
1249|পুনরাবৃত্তি
1250|রাম্বল ফিল্টার
1251|গতি ও পিচ (টেপ)
1252|স্টেরিও → মোনো ফাইল
1253|টেম্পো (পিচ একই)
1254|কণ্ঠ পরিষ্কার
1255|এক্সপ্রেশন
1256|স্ট্রেচ
"""

    private const val MANUAL_BN_1 = """
473a0aae|# Kadavra — ম্যানুয়াল (v{v})
f8e07987|অ্যাপের নিজের মডিউল, পেজ আর কন্ট্রোলের বিবরণ থেকে তৈরি। অ্যাপে: কোনো মডিউলের প্যানেলে ? চাপুন।
305fe230|## শুরু করা
dce3f13d|- **ট্র্যাক** থাকে একেবারে ওপরে: (+) দিয়ে একটি যোগ করুন আর তার ধরন বেছে নিন — Kadavra (অডিও ও তার মডিউল), Lambda (নয়েজ, ড্রোন, ছবি), Sapphire (কম্পোজিশন)। বেছে নেওয়া ট্র্যাকের সেশন ঠিক করে প্যানেলে কোন মডিউলগুলো থাকবে।
53cd9d57|- **মডিউল** বাছা হয় ওপরের ‹ › দিয়ে। প্রতিটির পেজ (ট্যাব) আছে, আর আগে দেখায় তার মূল কন্ট্রোলগুলো; তার নিচে **আরও দেখান** সব পেজ, গ্রুপ আর কন্ট্রোল খুলে দেয় (**কম দেখান** বন্ধ করে; প্রতিটি মডিউলের জন্য মনে রাখা হয়)। প্যানেল স্ক্রিনের চেয়ে লম্বা হলে স্ক্রল হয়। স্ক্রিন ঢেকে কোনো টিপস আসে না (0.75): সন্দেহ হলে **?** — প্রতিটি মডিউলের ওপরে আর Sapphire-এর ওপরের সারিতে — এই ম্যানুয়াল খোলে। স্লাইডারে ডাবল ট্যাপ করলে সেটি ডিফল্ট মানে ফেরে, আর টানার সময় তার মান ওপরে ভেসে থাকে (আরও সূক্ষ্ম ধাপের জন্য আঙুল স্লাইডার থেকে সরালে "সূক্ষ্ম" লেখা থাকে)।
10610aa1|- **ওয়েভফর্ম** (0.77) হলো যেখানে অডিও এডিট হয়। **ট্যাপ**: প্লেহেড সেখানে চলে যায়। এক আঙুলে **টানুন**: সরানো; দুই আঙুলে: জুম। **কোনো রিজিয়নে লম্বা চাপ**: সেটি বাছাই হয় — তার **কিনারা** টেনে ট্রিম করুন, গোল **ফেড হ্যান্ডেল** (ওপরের কোণ) দিয়ে ফেড ঠিক করুন, বা তার শরীর **লম্বা চেপে টেনে** সরান; কিনারা অন্য কিনারা, প্লেহেড আর মার্কারে আটকে যায়। অন্য কোথাও **লম্বা চেপে টানুন**: সময়ের একটি সিলেকশন হয়, যার **কিনারাও** টানা যায়। আঙুল সারির ওপরে বা নিচে সরিয়ে কিনারা বা ফেড টানলে আরও সূক্ষ্ম হয় (আর আটকায় না)। ওয়েভফর্মের ওপরের বোতামগুলো বাছাই অনুযায়ী বদলায় — রিজিয়ন (ভাগ, ডুপ্লিকেট, উল্টো, গেইন, ডিলিট…), সময়ের সিলেকশন (ফেড ইন, ফেড আউট, নীরবতা, ক্রপ, ট্রিম, কপি, কাট, পেস্ট, ডিলিট, লুপ, নরমালাইজ; পুরো Twilight একটি আলাদা মডিউল) — আর **⋯** সব বোতাম দেখায়। আগের অবস্থা ↶ আর আবার করুন ↷ সবসময় থাকে; স্ক্রাবিং চালু হয় ⚙-এ।
0ea89635|- **Sapphire-এ** (0.78) **আগের অবস্থা** ↶ আর **আবার করুন** ↷ সবসময় ওপরের সারিতে থাকে: ট্র্যাকার, পিয়ানো রোল, চ্যানেল, মাস্টার — সবখানে। চ্যানেলের স্ক্রিনের নিচে একটি **কিবোর্ড** আছে (**⌨ কি** খোলে বা গুটিয়ে রাখে; মনে রাখা হয়): কয়েকটি আঙুলে কর্ড বাজে, আঙুল পিছলে গেলে পথের প্রতিটি কি বাজে; − আর + অক্টেভ বদলায়, Vel কতটা জোরে বাজবে। শব্দ যায় চ্যানেলের ইনস্ট্রুমেন্ট, ইফেক্ট আর মাস্টার হয়ে, তাই যেকোনো বদল সঙ্গে সঙ্গে শোনা যায়। পিয়ানো রোলে একটি বাছাই করা নোটের নিজের দৈর্ঘ্য-বিন্দু থাকে; কয়েকটি হলে সিলেকশনের নিচে ডান কোণের একটি বিন্দু তাদের সাধারণ দৈর্ঘ্য (বা "মিশ্র") দেখায় আর সবগুলো একসাথে বদলায়; ওপরে ডান কোণের আংটি অনুপাত রেখে সেগুলো লম্বা বা ছোট করে।
af654300|- **প্লেব্যাক** (0.81): ট্রান্সপোর্টের পাশের বোতাম বলে প্লেব্যাক কীভাবে চলবে — **→ সামনে** শেষের পরেও চলতে থাকে যতক্ষণ না থামান, **↺ লুপ** কনটেন্ট (বা শেষ মার্কার) শেষ হলে যেখান থেকে প্লে শুরু হয়েছিল সেখানে ফেরে। ⟳ আগের মতোই মার্কারের মাঝে লুপ করে।
06dedf82|- **ট্র্যাকারের হেডারে** (0.81) আছে **S** (সোলো: শুধু সোলো করা চ্যানেল বাজে) আর **M** (মিউট) — 0.86 থেকে হালকা ঘষা কাচের দুটি গোল বোতাম, চালু হলে নিজের রঙে জ্বলে; আড়াআড়ি লেআউটে স্কোপ হেডারের নিচের অর্ধেক ভরায়। চ্যানেলের স্ক্রিনে S থাকে M-এর পাশে। পিয়ানো রোলে সিলেকশনের বাক্সের যেকোনো জায়গায় টানলে সব বাছাই করা নোট সরে।
b75fb84b|- **মাস্টারের কলাম** (0.84) ট্র্যাকারের প্রথম কলাম — বাঁয়ে (খাড়া লেআউটে) বা ওপরে (আড়াআড়ি লেআউটে), একটি চ্যানেলের সমান চওড়া: তার নাম আর স্কোপ; তার স্ক্রিনের জন্য হেডারে ট্যাপ করুন। এটি চ্যানেল নয়, তাই সরানো বা মোছা যায় না, আর এর ওপর টেনে আনা চ্যানেল ঠিক এর পরে বসে।
f147978e|- **মাস্টারের অটোমেশন, ব্লকে** (0.85): মাস্টারের নিজের কলামে থাকে তার ভলিউমের ব্লক — মিক্স (0.86)। এর কোনো খালি জায়গায় ট্যাপ: + এখানে ব্লক (চার বিট, সেই জায়গার লেভেলে), বা টেম্পো বা ইফেক্টের জন্য + অটোমেশন সারি, পাশে সারিতে (AUTO M), চ্যানেলের মতো। ব্লক বাছতে ট্যাপ করুন, আঁকতে আবার ট্যাপ করুন; সরাতে টানুন; এডিট, দৈর্ঘ্য, ডিলিটের জন্য চেপে ধরুন। একই সারির ব্লক একটার ওপর আরেকটা পড়ে না; তাদের বাইরে কার্ভ তার মান ধরে রাখে। পুরোনো মাস্টার কার্ভ থাকা গান প্রতিটি কার্ভের জন্য একটি করে ব্লক পায়, তার বিন্দুগুলোর ওপর (শব্দ একই)।
d617af01|- **নতুন গান শুরু হয় কোনো চ্যানেল ছাড়া** (0.87): ট্র্যাকারের **+** গানের যা দরকার একটা একটা করে যোগ করে — একটি ব্লক (নতুন ইনস্ট্রুমেন্ট চ্যানেলে, প্লেহেডে), অডিও (নতুন অডিও চ্যানেল), খালি চ্যানেল, মাস্টারে মিক্স ব্লক, বা মাস্টারের অটোমেশন সারি। হেডারে ছোট নাম দেখায়: চ্যানেলের নিজের নাম, বা তার নম্বর আর সে কী বাজায়।
88450121|- **মাস্টার চ্যানেলের মতোই কাজ করে** (0.87): এর খালি জায়গায় ট্যাপ করলে একই ছোট মেনু আসে — + ব্লক (কলামে মিক্স; সারিতে সেই সারির), + অটোমেশন (টেম্পো, ইফেক্ট), পেস্ট; চেপে ধরে সরালে এর ব্লক চ্যানেলের ব্লকের সাথে মার্ক হয় (একসাথে সরে, কপি আর ডিলিট হয়); বাছাই করা ব্লকের শেষে দৈর্ঘ্য-বিন্দু থাকে।
2c5593c9|- **ভিউ** (0.87): আরও… → ভিউ: কাঁটার সাথে চলে (শুধু গান বাজার সময়; গ্রিডে আঙুল রাখলে মুহূর্তের জন্য থামে) বা যেখানে রাখবেন সেখানেই থাকে। ব্লক, সিলেকশন বা এডিটে ট্যাপ করলে ভিউ কখনো সরে না, ট্র্যাকারে বা পিয়ানো রোলে। কিনারার কাছের নামগুলো অক্ষরের কলামে ভেঙে না গিয়ে ঝাপসা হয়ে যাওয়া কিনারার নিচ দিয়ে চলতে থাকে।
2c942752|- **চ্যানেলের কলাম পুরোটাই তার ব্লকের** (0.85): ডানের সরু ভলিউম ফালিটি আর নেই। চ্যানেলের ভলিউম অন্য সবকিছুর মতো অটোমেট হয়: + অটোমেশন → মিক্স → ভলিউম, নিজের সারিতে।
9c0723b4|- **পরে যোগ করুন / আগে যোগ করুন** (0.85): চ্যানেলের মেনু (হেডার চেপে ধরুন, বা তার স্ক্রিনের ≡) ঠিক তার পরে (ডানে, বা আড়াআড়ি লেআউটে নিচে) বা ঠিক আগে একটি খালি চ্যানেল যোগ করে।
9e8a5ed6|- **নোটের বিকল্প** (0.85): কপি, ডিলিট, স্ন্যাপ, আরও… দেখা যায় যখন কোনো নোট চেপে ধরা হয়, বা দুই বা তার বেশি নোটের গ্রুপের জন্য — নোট আঁকা বা ট্যাপ করার সময় নয়। এগুলো গ্রুপের স্ট্রেচ আংটি আর দৈর্ঘ্য-বিন্দু থেকে দূরে ভেসে থাকে।
90cf1f6a|- **ব্লক মার্ক করা** (0.84): ট্র্যাকারের গ্রিডে চেপে ধরে আঙুল সরান: যেসব ব্লকের ওপর দিয়ে যায় সেগুলো একসাথে মার্ক হয় (আগে থেকে বাছাই করা ব্লকও যোগ হয়) আর একটি হালকা বাক্স তাদের ঘিরে রাখে। সেই বাক্সের যেকোনো জায়গায় টানলে সবগুলো সরে, সময়ে আর চ্যানেলের মধ্যে (অটোমেশন ব্লক নিজের সারিতে থাকে)। তাদের বোতাম (0.86): **কপি** (যেমন সাজানো), **ডিলিট**, **হয়ে গেছে**; তখন খালি জায়গার কুইক মেনুতে আসে **পেস্ট**: প্রথম ব্লক সেখানে, সবচেয়ে নিচের চ্যানেল সেই চ্যানেলে, বাকিগুলো যেমন ছিল। খালি জায়গায় ট্যাপ করলে ছেড়ে দেয়; কোনো ব্লকে ট্যাপ করলে শুধু সেটি বাছাই হয়। না নাড়িয়ে চেপে ধরে ছাড়লে ব্লক তখনও তার মেনু খোলে, আর খালি জায়গা তার কুইক মেনু।
4ddf678e|- **বাজার সময় আঁকা** (0.84): গান বাজার সময় পিয়ানো রোলে আঁকা বা সরানো নোট চুপ থাকে (কাঁটা পৌঁছালে বাজে); থামানো অবস্থায় নোট ওপরে-নিচে টানার সময় প্রতিবার একটি গাইড নোট বাজে। **↺ লুপ** শেষ ব্লক শেষ হতেই ফিরে যায়; তার পরের নীরবতায় শুরু করলে সেই নীরবতা প্রথমে একবার বাজে।
5a8b65d0|- **Sapphire-এর চ্যানেল** খালি অবস্থায় শুরু হয়। ট্র্যাকারে চ্যানেলের হেডারে ট্যাপ করে তার স্ক্রিন খুলুন আর **+ যোগ করুন** দিয়ে মডিউল দিন: ইনস্ট্রুমেন্ট (Kadavra Console, অসিলেটর, FM সিন্থ, টোকা তার, স্যাম্পলার, SoundFont, ড্রাম মেশিন, মডুলার প্যাচ), আরপেজিয়েটর, ইফেক্ট। প্রতিটি মডিউল ওপর থেকে নিচে নিজের জায়গায় শব্দে যোগ হয়, কিছুই বদলে যায় না: ইফেক্ট কাজ করে শুধু তার আগের অংশের ওপর, তাই অসিলেটর → Wagner → অসিলেটর-এ দ্বিতীয় অসিলেটর ইফেক্ট ছাড়াই বাজে। ক্রম বদলাতে বাক্স টানুন; তার ≡ কপি করে (যেকোনো চ্যানেলে + যোগ করুন দিয়ে পেস্ট), ডুপ্লিকেট করে বা সরিয়ে দেয়।
89461f34|- **Kadavra Console** (0.63): + যোগ করুন → Kadavra Console — অ্যাপের নিজের সাউন্ড ব্যাংক, গোলগাল আর নরম, গেম কনসোলের মতো 32 kHz-এ: পরিবার অনুযায়ী 128টি General MIDI ইনস্ট্রুমেন্ট (পিয়ানো, ক্রোমাটিক পারকাশন, অর্গান, গিটার, বেস, স্ট্রিংস, এনসেম্বল, ব্রাস, রিড, পাইপ, সিন্থ লিড, প্যাড ও ইফেক্ট, লোকবাদ্য, পারকাসিভ, সাউন্ড ইফেক্ট), Kadavra-র কণ্ঠ (Upright Piano, Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Spiccato Strings, Breathy Flute, Aero Pad, Sky Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle, Console Chirp) আর General MIDI ড্রাম ম্যাপে তিনটি কিট (Console; Bossa, ব্রাশ, ক্রস-স্টিক আর সুরদো সহ; Aero, জলের ফোঁটা আর কাচ সহ)। এটি SoundFont মডিউলের মতো বাজে (এনভেলপ, টোন, লেভেল)। এটি ব্যাংকের SoundFont তালিকাতেও আছে। কৃতজ্ঞতা: পিয়ানো, Alexander Holm-এর Salamander Grand Piano V3 (CC-BY 3.0); স্ট্রিংস, ব্রাস, উডউইন্ড আর আপরাইট পিয়ানো, Versilian Studios-এর VSCO 2 Community Edition (CC0); ম্যালেট, হার্প, হার্পসিকর্ড, স্যাক্স, কালিম্বা আর পারকাশন, VCSL (CC0); বাকিটা Kadavra-র সিন্থেসাইজ করা।
c93b8052|- **Console Bank 2** (0.82): ইনস্ট্রুমেন্ট ছোঁয়ার জোরে সাড়া দেয়। পিয়ানোতে চারটি রেকর্ড করা ডাইনামিক্স, আঘাত আর টোকার ইনস্ট্রুমেন্টে নরম আর গাঢ় আঘাত, রেকর্ডিংগুলোতে আস্তে আর জোরে বাজানো টেক: আস্তে বাজালে শুধু লেভেল নয়, শব্দটাই বদলায়। স্ট্রিংস, ব্রাস আর উডউইন্ড এখন রেকর্ডিং। টেলিফোন চেপে ধরে রাখা পর্যন্ত বাজে; পুরোনোটি Console Chirp। পূর্ণ ভেলোসিটিতে বাকি সব ইনস্ট্রুমেন্ট আগের মতোই বাজে, আর প্রথম ব্যাংক দিয়ে বানানো গান সেটিই রাখে।
8fdfb3d1|- **অটোমেশন চ্যানেল** (0.64): ট্র্যাকারে + অটোমেশন (খালি জায়গায় ট্যাপ) চ্যানেলের পাশে চ্যানেলের সমান চওড়া একটি অটোমেশন চ্যানেল যোগ করে, তার কোনো একটি প্যারামিটারের জন্য; তার হেডারে AUTO আর সে কী নাড়ায় লেখা থাকে, আর একটি স্বচ্ছ রেখা প্যারামিটারের ডিফল্ট মান দেখায়। তার ব্লকে কার্ভ দেখা যায়; এডিট তা আঁকার জন্য খোলে: **✎ আঁকুন** চালু থাকলে আঙুল বোলালে কার্ভ তৈরি হয়, বিন্দু থেকে বিন্দু সরল রেখায় জোড়া (আঙুলের পিছু নেওয়া আঁকাবাঁকা রেখা, কখনো সিঁড়ি নয়; যার ওপর দিয়ে যায় তা বদলে যায়), দুই আঙুলে সরানো আর জুম; **✋ সরান** আগের মতো এক আঙুলে স্ক্রল করে। ট্যাপে বিন্দু যোগ হয়, টানলে সরে, চেপে ধরলে আকার বদলায় (সিঁড়ি, রেখা, কার্ভ); ডিফল্ট মান আড়াআড়ি স্বচ্ছ রেখা হিসেবে দেখা যায়। 0.83 থেকে ডিলে বা রিভার্বের অটোমেট করা সেটিং প্লেব্যাকের ভেতরে নয়, পাশে হিসাব হয়, তাই চলমান লেনে ক্লিকের ঝুঁকি নেই; রেন্ডার তবুও তা জায়গামতো প্রয়োগ করে, প্রতিবার একই রকম।
2299af3f|- **আড়াআড়ি ট্র্যাকার** (0.66; 1.2.0 থেকে সাধারণ-এ): সাধারণ (বারের ⚙) → TRACKER **⇅ খাড়া** / **⇆ আড়াআড়ি** — সময় বাঁ থেকে ডানে, চ্যানেল সারিতে, তাদের হেডার বাঁয়ে, বার নম্বর ওপরে, অটোমেশন চ্যানেল নিজের চ্যানেলের নিচে সারিতে; নোট আর কার্ভ ওপরের দিকে ওঠে। সবকিছু একইভাবে কাজ করে, শুধু ঘোরানো; পছন্দটি মনে রাখা হয়।
5cf17098|- **শুরুর শব্দ** (0.67–0.75): অ্যাপ খুলে লোড হলে Kadavra-র শব্দ বাজে আর লোগো এক সেকেন্ডেরও কম সময়ে জীবন্ত হয় — তার গোলগাল ঝকঝকে বিন্দুগুলো শব্দের আঘাতে চারদিক থেকে আসে, প্রতিটি নিজের মতো জীবন্ত, ওপরের বাঁ কোণ ঘিরে ক্রমশ দ্রুত ঘোরে, তারপর হালকা ধাক্কায় লোগোতে জড়ো হয়, তাদের ঝলক মিলিয়ে যায় সেখানেই যেখানে লোগোর জন্ম; পেছনের স্ক্রিন ঝাপসা থেকে স্পষ্ট হয়। সময় ঠিক করে শব্দ নিজেই (স্ক্রিন ঘোরার সময় নয়)। ম্যানুয়ালের **শুরুর শব্দ** বোতাম এটি বন্ধ বা চালু করে। লোগোর বিন্দুগুলো হালকা মুক্তার মতো, ছায়া ছাড়া (0.74)।
a7d84768|- **সাউন্ড ব্যাংক**: আপনি যে SoundFont আর স্যাম্পল ইমপোর্ট করেন সেগুলো সব গানের জন্য অ্যাপে থেকে যায় (+ যোগ করুন → SoundFont বা স্যাম্পলার ইমপোর্টের সাথে তাদের তালিকা দেখায়)। SoundFont মডিউল তার প্রিসেট বড় করে দেখায় (‹ ›, খোঁজার সুবিধাসহ প্রিসেট…) আর তার নিজের এনভেলপ, টোন আর লেভেল আছে; "ব্যাংকে রাখুন" মডিউলকে তার সেটিংসহ রেখে দেয়। গান যা ব্যবহার করে তার কপি রাখে।
debb07de|- **অন্য ইনস্ট্রুমেন্ট ফরম্যাট** (0.61): SoundFont তালিকার ইমপোর্ট… নেয় .sf2, **.sf3** (সংকুচিত স্যাম্পল ডিকোড করে) বা স্যাম্পলসহ **SFZ** বা **DecentSampler** ইনস্ট্রুমেন্টের **.zip** (বা .dslibrary) — প্রতিটি ব্যাংকের একটি SoundFont-এর প্রিসেট হয়ে যায়: কি আর ভেলোসিটি জোন, রুট কি, টিউনিং, ভলিউম, প্যান, লুপ আর ভলিউম এনভেলপ রাখা হয় (ফিল্টার, মডুলেশন, রিলিজ ট্রিগার বা কি-সুইচ নয়; রাউন্ড রবিনের প্রথমটি)।
6df584d1|- **স্যাম্পলার**: + যোগ করুন → স্যাম্পলার নেয় ব্যাংকের স্যাম্পল, যেকোনো অডিও ফাইল (WAV, MP3, FLAC, OGG…) বা প্লেহেডে থাকা ট্র্যাক। SAMPLE-এ S আর E টেনে একটি অংশ রাখুন, L দিয়ে লুপ করুন; নরমালাইজ, নোট খুঁজুন (ROOT সুরে), উল্টো, ফেড, স্লাইস (ট্রানজিয়েন্টে বা সমান ভাগে, প্রতিটি কি-তে একটি), একবার বা চেপে ধরা পর্যন্ত, নিজের পিচে বা কি-এর পিচে।
3f572e80|- **ড্রাম মেশিন**: + যোগ করুন → ড্রাম মেশিন। PADS: 16টি প্যাড (শুনতে আর এডিট করতে একটিতে ট্যাপ করুন), প্রতিটি সিন্থেসাইজ করা ড্রাম (কিক, স্নেয়ার, ক্ল্যাপ, হাই-হ্যাট, টম, রিম, কাউবেল, সিম্বাল, ক্লেভ, জ্যাপ, নয়েজ, জলের ফোঁটা, শেকার) বা স্যাম্পল (ব্যাংক, ট্র্যাক, যেকোনো অডিও ফাইল), টিউন, ডিকে, লেভেল আর প্যান সহ; PAD: টোন, স্ন্যাপ, ড্রাইভ, চোক গ্রুপ (বন্ধ হাই-হ্যাট খোলাটিকে থামায়), উল্টো, স্যাম্পলের শুরু আর শেষ; KIT: Boom, Punch, Synthwave, Bossa (ফেল্ট কিক, ক্রস-স্টিক, ব্রাশ, শেকার, সুরদো, আগোগো, ত্রিভুজ, পান্দেইরো; একটু সুইং), Aero (গোল কিক, স্ন্যাপ, জলের ফোঁটা, বুদবুদ, কাচ, ঘণ্টি, ঝিকমিক), Crushed, Lo-fi, Trap, Techno। STEPS: চ্যানেলের ব্লকের ওপর প্যাডের গ্রিড (+ 1 বার একটি বানায়): কোনো স্টেপে ট্যাপ করে চালু বা বন্ধ করুন, এডিট করতে চেপে ধরুন — ভেলোসিটি, সম্ভাবনা, র‍্যাচেট (স্টেপের ভেতরে আঘাত বারবার, পিচ আর ভেলোসিটি বদলাতে বদলাতে), গ্রিড (1/8, 1/16, 1/32, ট্রিপলেট), সুইং, প্যাড ভরাট (প্রতিটি স্টেপ, অফ-বিট, বিট…)। স্টেপগুলো সাধারণ নোট: ট্র্যাকার আর পিয়ানো রোলেও দেখা যায়। কোনো স্টেপ তার প্যাড **উল্টো** বাজাতে পারে (REVERSE; প্যাডের এক অক্টেভ আর এক তৃতীয়াংশ ওপরের কি, 52–67, সেগুলো উল্টো বাজায়)।
2278eb03|- **ব্রেক**: KIT → ব্রেক কাটুন… — একটি লুপ (ব্যাংক থেকে, প্লেহেডের ট্র্যাক থেকে বা যেকোনো অডিও ফাইল থেকে) তার আঘাতে বা 8 বা 16টি সমান টুকরোয় কেটে প্যাডে বসানো হয় (তারা একে অপরকে থামায়), গানের টেম্পোতে 1, 2 বা 4 বার চলার মতো টিউন করা হয়, আর তার নিজের ক্রম একটি নতুন ব্লকে লেখা হয় — নতুন করে সাজানো, রোল করা আর উল্টো করার জন্য তৈরি।
83a59278|- **Stutter** (+ যোগ করুন → ব্রেক ও খসখসে শব্দ): বিট রিপিট — প্রতি বিট, 2 বিট, বার…, WHERE থেকে HOW LONG পর্যন্ত, GRID-এর (1/4 থেকে 1/64, ট্রিপলেট) একটি টুকরো ধরে বারবার বাজানো হয়, প্রতিবার আরও FADE আর PITCH, চাইলে উল্টো, আর CHANCE প্রতিবার একইভাবে ঠিক হয়। **Crusher**: কোনো আকারে ড্রাইভ (নরম, কড়া, ভাঁজ, রেক্টিফাই), স্যাম্পল রেট, বিট, টোন, আউটপুট। দুটোই ট্র্যাক, বাস আর মাস্টারেও গানের বিটে কাজ করে।
56ed95eb|- **Synthwave** (0.62): + যোগ করুন → **FM সিন্থ** (দুটি অপারেটর: RATIO, DEPTH, DEPTH DECAY, DEPTH HOLD, FEEDBACK — ইলেকট্রিক পিয়ানো, ঘণ্টা, বেস), সর্বোচ্চ 7টি ইউনিসন কণ্ঠের অসিলেটর (সুপারস); ইফেক্ট **Chorus** (মোড I, II, I+II বা মুক্ত) আর **Pump** (লেভেল প্রতি বিট, 1/8, 1/2 বা বারে নেমে যায় আর একটি কার্ভ ধরে ফেরে: গানের তালে সাইডচেইন পাম্পিং)।
76ff0a08|- **গভীর মডিউল, কোনো প্রিসেট নেই** (0.65): শব্দ বানানো হয়, বাছা হয় না — + যোগ করুন শুধু মডিউল দেয়। **টোকা তার** (Karplus–Strong): BRIGHTNESS (ফেল্ট থেকে পিক), RING (মাঝের C-তে মিলিয়ে যেতে কত সেকেন্ড; নিচের নোট বেশিক্ষণ বাজে), POSITION (ব্রিজের কাছে সরু, মাঝখানে গোল); যেকোনো মডিউলের মতো এনভেলপ, ফিল্টার, LFO আর মডুলেশন সহ — গিটার, হার্প, কোতো, বেস, টোকা ঘণ্টা। প্রতিটি অসিলেটর, FM আর তারের মডিউলে আছে **FORMANT** ফিল্টার মোড (তিনটি স্বরধ্বনির অনুরণন: কাটঅফ স্লাইডার হয়ে যায় VOWEL, u o a e i, আর ফিল্টার এনভেলপ, LFO ও মডুলেশনের সাথে নড়ে — কথা বলা বেস, কোরাস, স্বরধ্বনির সুইপ) আর **DRIVE** (ফিল্টারের পরে স্যাচুরেশন)।
b02c1284|- **পেজে ভাগ করা সেটিং** (1.5.3): আগে স্টুডিওর নিজের সেটিং, তারপর স্ক্রিন, ভাষা (English, Português, Español, 日本語), সাউন্ড আর ডায়াগনস্টিক্স। একাধিক মানের বোতাম তাদের একটি ছোট তালিকা খোলে।
b156528d|- **স্থির প্লেব্যাক** (1.5.2): আউটপুট শুরু হয় এই ফোনের দরকারি বাফার নিয়ে আর তা মনে রাখে, তাই প্লে আর আবার চালুতে ক্লিক হয় না; মাস্টারের লিমিটার পিক পৌঁছানোর আগেই নামিয়ে দেয়, তাই কিছুই ক্লিপ করে না; থামালে মিটার শূন্যে নামে। ফোন তবুও ক্লিক করলে: গিয়ার → **স্থির আউটপুট**।
a2492671|- **এক কিনারা থেকে আরেক কিনারা** (1.5.1): আড়াআড়িতে উইন্ডো পুরো স্ক্রিন নেয় আর তার বোতামের সারি কখনো সরে না (সরু স্ক্রিনে একটু ছোট করে আঁকা হয়)। Kadavra আর Lambda-তে প্রতিটি জায়গার নিজের সময় আছে আর M নেই। Sapphire-এর চ্যানেলে কোনো ইনস্ট্রুমেন্ট বা আরপেজিয়েটর খোলা থাকলে কিবোর্ড দেখা যায়।
510906e3|- **গোছানো উইন্ডো** (1.5.0): আড়াআড়িতে স্ট্যাটাস থাকে লোগোর পাশে আর মিক্সার ডানদিকে পুরো উচ্চতা জুড়ে। ট্র্যাকে অডিও এলে Kadavra-র ইমপোর্ট হয়ে যায় বের করুন। Sapphire-এ চ্যানেল খোলে একটি ছোট সারি নিয়ে (মেনু, নাম, স্কোপ, বন্ধ) — ভলিউম আর প্যান মিক্সারে; মাস্টারের সারি মিক্সারের একেবারে ওপরে। ট্র্যাকার বাঁ থেকে ডানে হলে গ্রিডের বোতাম তার কোণে। মাস্টারে লিমিটার আছে: জোরালো মিক্স ক্লিপ না করে কমিয়ে দেওয়া হয়।
b7b672c3|- **আড়াআড়ি উইন্ডো** (1.4.0): আড়াআড়িতে অ্যাপ একটিই উইন্ডো — মিক্সার ডানপাশে, চ্যানেলের কিবোর্ড নিচে; পুরোনো কলামের জন্য ⚙ → দ্বীপ। ⚙ → ভাষা: Português, Español। স্লাইড: বিন্দু হলো যেখানে গ্লাইড পৌঁছায় (পাশে আর ওপরে বা নিচে); দুই আঙুল পাশে: ভাইব্রেটোর অ্যাটাক।
99d5d6ca|- **স্লাইড** (1.3.0): পিয়ানো রোলে কোনো নোটে স্লাইড, তারপর ∿ দিয়ে আকার দিন — সেটি টানুন, তার বিন্দু টানুন, ভাইব্রেটোর জন্য পিঞ্চ করুন; জুড়তে দ্বিতীয় নোট চেপে ধরুন। দুটি দ্রুত ট্যাপে নোট ডিলিট হয় (সাধারণ → নোট)। পুরো স্ক্রিন: ⚙ → স্ট্যাটাস বার।
5e3e23f4|- **একবারে একটি মডিউল** (1.2.0): Sapphire চ্যানেলে মডিউলের নামে ট্যাপ করলে সেটি পুরো স্টুডিওর ওপর খোলে; তার হেডারের ˅ (1.3.0) বাকিগুলো ফিরিয়ে আনে। LFO 1 আছে ENVELOPE-এর নিচে, LFO 2 FILTER-এর নিচে। নোটের বোতামের জন্য নোটে ট্যাপ করুন; কোথায় পেস্ট হবে চিহ্নিত করতে খালি জায়গা চেপে ধরুন। ✎ চালু থাকলে অটোমেশন আঁকা হয়। **আড়াআড়ি** আছে ⚙-এ।
955e26ec|- **নিজের মতো স্টুডিও** (1.1.0): প্রতিটি স্টুডিও নিজেই বাজায় আর এক্সপোর্ট করে। প্রতিটি স্টুডিওতে **⚙**: এক্সপোর্ট, স্ক্রাবিং, অ্যাপের সেটিং আর ডায়াগনস্টিক্স। **প্রসেস করুন** ফলাফল জায়গামতো বসায়; **প্রিভিউ** তা বাজায়। **কী করবেন** আছে ?-এর পেছনে। Sapphire-এ খোলা চ্যানেলের কিবোর্ড থাকে নিচে, মিক্সারের জায়গায়।
071af147|- **Kadavra 1.0** (1.0.0): প্রথম সম্পূর্ণ সংস্করণ — ওপরের সবকিছু, একসাথে।
f5336e78|- **ইফেক্ট** (0.99.5): **ডাইনামিক EQ** (+ যোগ করুন → EQ), **টেপ ডিলে** আর **Convolver** (+ যোগ করুন → স্পেস), আর Wagner-এর ঘর Studio, Spring আর Vast। Convolver সবচেয়ে ভারী ইফেক্ট: ধীর ফোনে তার LENGTH ছোট রাখুন।
"""

    private const val MANUAL_BN_2 = """
5210faa2|- **আরও শব্দ** (0.99.4): বারোটি নতুন ইনস্ট্রুমেন্ট প্রিসেট (লেয়ার করা ইনস্ট্রুমেন্টে ‹ ›), ড্রাম কিট Lo-fi, Trap আর Techno, আর SoundFont-এ VARIATION (প্রতিটি নোট একটু আলাদা, যাতে বারবার বাজানো নোট সত্যিকারের বাজানো মনে হয়)।
5ea2835e|- **মিক্সিং টুল** (0.99.3): + যোগ করুন → লেভেল-এ **মাল্টিব্যান্ড**, **ডি-এসার** আর **ট্রানজিয়েন্ট**। কোনো চ্যানেলের **কম্প্রেসার** বা **গেট** অন্য চ্যানেল শুনতে পারে: বাছতে তার বাক্সে **কি: নিজে** ট্যাপ করুন (কিক দিয়ে বেস দাবানো)। পিয়ানো রোলে ⋯ → **আরও এডিট…**: কোয়ান্টাইজ (পুরো বা অর্ধেক), সুইং, হিউম্যানাইজ, ক্রেসেন্ডো, ভেলোসিটি, উল্টো ক্রম, উল্টো পিচ, স্ট্রাম।
662170e1|- **কিবোর্ড আর TalkBack** (0.99.2): TalkBack চালু থাকলে, আঙুল চ্যানেলের কিবোর্ডের প্রতিটি কি খুঁজে পেলে তার নাম বলা হয়; ডাবল ট্যাপে সেটি বাজে।
76b312c2|- **কম লেটেন্সি** (0.99.1): আপনি যা বাজান তা আগে শোনা যায় — আউটপুট বাফার ফোন যতটা দেয় ততটাই ছোট। আপনার ফোনে প্লেব্যাক ক্লিক করলে **স্থির আউটপুট** চালু করুন (ম্যানুয়ালের বোতাম): বড় বাফার, একটু বেশি দেরি।
24a56641|- **.kdv ফাইলে গান** (0.99): Sapphire → **প্রজেক্ট** প্রতিটি গান **Documents/Kadavra/Projects**-এ .kdv হিসেবে রাখে (একবার অনুমতি দিন): ফোল্ডার, সেভ, খোলা, নাম বদল, রং, সরানো, ডুপ্লিকেট, ডিলিট; গান বা তাদের ফোল্ডার **ইমপোর্ট**; কিছু বা সব **এক্সপোর্ট**, অডিওসহ বা ছাড়া। খুললে গান তার শব্দ খোঁজে অ্যাপে, আপনার স্যাম্পল ফোল্ডারে বা ফোনে। **স্যাম্পল ফোল্ডার** (সাধারণ → স্যাম্পল ব্যাংক…): ফোনের যেকোনো শব্দভরা ফোল্ডার, যতগুলো চান।
716f0eec|- **মাইক্রোফোন আর লুপ** (0.98): রেকর্ডের পাশের **মাইক্রোফোন** আইকন বাছাই করা জায়গায় রেকর্ড করে; বারের **সিগন্যাল** আইকন আপনাকে তা শুনতে দেয়। **লুপ** শেষ বার শেষ হলে শুরুতে ফেরে।
9a34b39e|- **ফিল্ড ভিডিও** (0.97, Lambda): এক্সপোর্ট… → **ফিল্ড ভিডিও** ফিল্ডের একটি MP4 বানায় — নড়তে থাকা ফিল্ড, তার শব্দ যে বিন্দু পড়ে, আর সেই শব্দ।
fc160249|- **Console Bank 3** (0.96): Kadavra Console-এ আরও ছয়টি নিজস্ব পরিবার — **Experimental**, **Breakcore**, **Hyperpop**, **Dreamcore**, **কনসোলের যুগ**, **নস্টালজিয়া** — আর **Breakcore**, **Hyperpop**, **Chip** ও **Lo-fi** কিট। আগে বানানো গান যে ব্যাংকে বানানো হয়েছিল সেটিই রাখে।
28ad6150|- **এক্সপোর্ট শিট, মাস্টার ব্যালান্স** (0.95): Kadavra আর Lambda-র **এক্সপোর্ট…** জানতে চায় কী, কোথায় (ফোন, Sapphire, স্যাম্পল ব্যাংক), রেঞ্জ আর কোয়ালিটি, তারপর **এখনই এক্সপোর্ট করুন**। M-এ **M PAN** স্টুডিওর মিক্সের ভারসাম্য ঠিক করে (Sapphire: তার মিক্সারে MASTER PAN)। সাধারণ → **চ্যানেল হেডার**: ট্র্যাকারের হেডারে গেইন, প্যান, ভলিউম দেখায়।
933dfba1|- **Wavetable** আর **Granular** (0.94): + যোগ করুন → **Wavetable** — সর্বোচ্চ আটটি ফ্রেম, প্রতিটি আঙুলে আঁকা একটি চক্র বা তার হারমোনিকের বার (অ্যাডিটিভ); **POSITION** তাদের মধ্যে ধীরে ধীরে রূপ বদলায় (MOD → পালস উইডথ তা নাড়ায়); আকার…, মসৃণ, আঁকা ↔ হারমোনিক্স, + ফ্রেম। + যোগ করুন → **Granular** — স্যাম্পলকে দানায়: GRAIN POS (ওয়েভফর্মের ওপর রেখা), GRAIN SIZE, DENSITY, SPRAY, SCAN (0 হলে জমে যায়), PITCH RAND, WIDTH; MOD → স্যাম্পল স্টার্ট দানার জায়গা সরায়।
cbe00748|- **Field** আর **Biology** (0.93, Lambda): Field একটি সিডকে গাণিতিক ক্ষেত্রে বদলায়, যা তার প্যানেলে দেখা যায় আর **হারমোনিক** বা **এনসেম্বল** কণ্ঠে শোনা যায় — **মুক্ত** (পুরো দৈর্ঘ্য জুড়ে গ্লাইড করে) বা **টেম্পো ধরে** (BARS, আর একটি STEP যা গ্রিডে তা পড়ে ও বাজায়)। Biology বাছাই করা ট্র্যাকের ওপর একটি শব্দ-জীব গড়ে তোলে: দানা, অনুরণিত প্রাণী আর প্রতিধ্বনি যারা ট্র্যাকটি শোনে, CURVE ধরে AT START-এর জোর থেকে AT END-এর জোরে।
7df51e75|- **প্রজেক্ট** (0.92): Sapphire-এর গান থাকে ফোনের ফোল্ডারে (Kadavra/Projects): **সেভ** (তার ফোল্ডারে; প্রতিটি বদলের কয়েক সেকেন্ড পরে নিজেও সেভ হয়), **নতুন হিসেবে সেভ করুন…**, **খুলুন**, **নাম বদলান** (ফোল্ডারেরও), **রং**, **+ নতুন গান**। অডিও ক্লিপ কুড়ি মিনিট পর্যন্ত হতে পারে: দুই মিনিটের বেশি হলে বাজার সময় স্টোরেজ থেকে পড়া হয়।
f68650c0|- **Sapphire-এর মিক্সার** (0.91): Sapphire খোলা থাকলে নিচে সর্বোচ্চ 64টি চ্যানেল — প্রতিটি তার লেভেলে জ্বলে, **M** আর **S** সহ; একসাথে সাতটি, বাকিগুলো মাস্টারের নিচে সরে যায়। একটি স্ট্রিপ চেপে ধরুন: **সব মিউট করুন** বা **রিসেট**। ডানের কলামটি বাছাই করা চ্যানেলের ভলিউম (বা M বাছলে মাস্টারের); **গেইন · প্যান · ভলিউম** তার স্লাইডার খোলে। স্টুডিও বদলায় হেডারের নিচের বোতাম দিয়ে (KADAVRA, SAPPHIRE, LAMBDA)।
8b0f0a2c|- **তিনটি স্টুডিও** (0.90): হেডার স্থির — Kadavra, Sapphire, Lambda — আর ট্যাপ করলে স্টুডিও যেখানে রেখে গিয়েছিলেন সেখান থেকেই খোলে। প্রতিটির নিজের সাতটি জায়গা: মিক্সারের **1–7** (ট্যাপে জায়গা খোলে; খালিগুলো গাঢ়) আর **M**, নিজস্ব মাস্টারসহ স্টুডিওর মিক্স। Kadavra আর Lambda-র **এক্সপোর্ট…** এই অডিও, মিক্স বা সব অডিও পাঠায় ফোনে, Sapphire-এ (নতুন অডিও চ্যানেল) বা স্যাম্পল ব্যাংকে। প্রজেক্ট রাখে Sapphire।
5fd0dd58|- **সাধারণ** (0.89): ট্র্যাকারের পাশের ⚙ — গানের টেম্পো, তাল, প্রতি বিটে সারি আর স্কেল; **এক্সপোর্ট…** (গানের মিক্স, প্রতিটি চ্যানেল বা MIDI; বার; ফোনের ফোল্ডারে, Kadavra-তে বা স্যাম্পল ব্যাংকে; WAV 16, 24 বা 32-বিট ফ্লোট), **ইমপোর্ট…**, **স্যাম্পল ব্যাংক…**। নতুন চ্যানেল আসে শেষ চ্যানেলের পরের **+** আর বাছাই করা চ্যানেলের পরের সারির **+** থেকে। কিনারায় টেনে আনা ব্লক, গ্রুপ বা নোট ভিউকেও সঙ্গে নিয়ে চলে।
6c00903e|- **স্যাম্পল ব্যাংক** (0.89): ফোনের শব্দের ফোল্ডার, একবার বেছে নেওয়া Kadavra ফোল্ডারের ভেতরে। প্রতিটির একটি নাম (তার ফোল্ডারের: নাম বদলালে ফোল্ডারের নামও বদলায়) আর রং আছে। অডিও চ্যানেলের + অডিও: **অডিও ইমপোর্ট করুন** (সরাসরি), **স্যাম্পল ব্যাংকে ইমপোর্ট করুন**, **স্যাম্পল ব্যাংক থেকে ইমপোর্ট করুন** (নতুন একটি ফাইল এনে সেখানে রাখে)।
bd2a8b21|- **মোশন** (0.88; এর সেকশন 1.1.0-এ সরানো হয়েছে — শব্দ তাদের গতি রাখে, MOD প্যারামিটার নাড়ায়): অসিলেটর, FM বা তারের লেয়ারের **MOTION** সেকশনে প্রতিটি প্যারামিটারের একটি ট্যাব — VOL, CUT, RES, PITCH, PAN, PW, RESO — প্রতিটিতে একটি **এনভেলপ** (ডিলে, অ্যাটাক, হোল্ড, ডিকে, সাসটেইন, রিলিজ, প্যারামিটারের এককে পরিমাণ) আর একটি **LFO** (আকার — সাইন, ত্রিভুজ, করাত, বর্গ, র‍্যান্ডম, ড্রিফট, র‍্যাম্প — গতি বা টেম্পো, ডিলে, অ্যাটাক, পরিমাণ, গ্লোবাল: সব নোট একটি LFO-তে, বা প্রতিটি নিজেরটায়)। গ্রাফ তার নড়াচড়া আঁকে; • চিহ্ন দেয় যেসব ট্যাব নড়ে। SOURCE → **+ ওয়েভ** লেয়ারের নিচে আরও তিনটি পর্যন্ত ওয়েভ বসায় (আকার, ব্যবধান, সূক্ষ্ম, লেভেল), সবগুলো তার এনভেলপ আর ফিল্টারের অধীনে। FILTER → **রেজোনেটর**: নোটে টিউন করা কম্ব ফিল্টার (অনুপাত, সেমিটোন, রিং, ড্যাম্প)। শব্দের হেডারে **+ লেয়ার** আছে নিজস্ব গঠনের লেয়ারের জন্য।
28140fa5|- **অডিও চ্যানেল**: + চ্যানেল → অডিও চ্যানেল (বা খালি চ্যানেলে + যোগ করুন → অডিও চ্যানেল)। এর ক্লিপ অডিও, নোট নয়: **● রেকর্ড** গান বাজার সময় প্লেহেড থেকে মাইক্রোফোন রেকর্ড করে (হেডফোন ব্যবহার করুন), বা ব্যাংক, কোনো Kadavra ট্র্যাক বা যেকোনো ফাইল (ইমপোর্ট…) থেকে অডিও আনুন; ট্র্যাকারে চ্যানেলের খালি জায়গায় + এখানে অডিও পাওয়া যায়। ক্লিপ ব্লকের মতোই সরে আর ছোট-বড় হয়। চ্যানেলের স্ক্রিনে: GAIN, PITCH, MODE — **টেপ** (নিজের গতি; পিচ তা বদলায়) বা **ওয়ার্প** (ক্লিপে টেনে বসানো: টেম্পো আর গ্রিড মেনে চলে, পিচ আলাদা; FIT 1–16 বারে), LENGTH যতক্ষণ চলে, START ফাইলের ভেতরে, ফেড, REVERSE, LOOP। ইফেক্ট আর অটোমেশন যেকোনো চ্যানেলের মতো।
5e82ebb9|- **যেকোনো নোটে র‍্যাচেট**: RATCHET, ROLL PITCH আর ROLL VELOCITY আছে NOTE পেজে (আর ড্রাম গ্রিডের স্টেপে)।
5ddf729e|- **কী করবেন** (?-এর পেছনে) করার মতো কাজের তালিকা দেয় ("শব্দ লম্বা করুন", "নয়েজ পরিষ্কার করুন", "ড্রোন বানান", "গান লিখুন") আর যে স্টুডিও ও মডিউল সেগুলো করে তা খোলে।
22e721ff|- **প্রসেস করুন** মডিউলটি ট্র্যাকের (বা একটি রেঞ্জের) ওপর রেন্ডার করে ফলাফল জায়গামতো বসায় (আগের অবস্থা দিয়ে ফেরানো যায়); **প্রিভিউ** একটি ছোট অংশ বাজায়।
7ff308cb|- **ইমপোর্ট/এক্সপোর্ট**: WAV, FLAC বা Opus; স্যাম্পল রেট, ডিদার, মনো, ট্যাগ আর মাস্টারিং **বিকল্প**-এ; প্রতিটি রেন্ডার করা এক্সপোর্ট মাপা হয় আর আবার পড়ে দেখা হয়।
c892db9c|- **প্রতিটি জায়গা নিজের মতো**: Kadavra আর Lambda-তে প্রতিটি জায়গা নিজের সময়ে শোনা ও দেখা যায় (1.5.1: M নেই); মিটার আছে **মিটার**-এ।
e9a1d0a5|- **গোপনীয়তা**: Kadavra ইন্টারনেট ব্যবহার করে না আর কিছুই সংগ্রহ করে না; প্রজেক্ট আর রেকর্ডিং ফোনেই থাকে।
0ae3a4da|## Mouton
c3184fc5|স্পেকট্রাল টাইম স্ট্রেচ: Extreme (মসৃণ মেঘ, 100x পর্যন্ত) বা Vocoder (অ্যাটাক অটুট, ফ্রিজ, ছড়ানো, পিচ)।
3144e2be|### স্ট্রেচ
15ff8b0d|মোড, শব্দ কতটা লম্বা হবে, আর (Extreme) তার উইন্ডো ও সিড বা (Vocoder) পিচ।
8f4e9c9b|### ভোকোডার
9bd4e913|ভোকোডারের বিশ্লেষণ (FFT সাইজ, ওভারল্যাপ, উইন্ডো), ছড়ানো আর স্পেকট্রাল ফ্রিজ।
b1c5c1c1|### স্লাইস (উন্নত)
b604dee9|এই মডিউল প্রসেস করার আগে ইনপুট টুকরো করে কেটে তাদের ক্রম বদলায় (একটি প্রাথমিক ধাপ)।
4b262dc1|### কন্ট্রোল
fbe8b9fe|- **অ্যাটাক**: Vocoder: স্ট্রেচে ছড়িয়ে না দিয়ে অ্যাটাক যেমন আছে তেমনই রাখা হয়।
106a7694|- **গুণক**: প্রসেসিংয়ের আগে ইনপুট কত টুকরোয় কাটা হবে (2 থেকে 512); সেগুলো র‍্যান্ডমভাবে সাজানো হয় (সিড অনুযায়ী)।
47358db3|- **FFT**: Vocoder বিশ্লেষণের মাপ: বড় = আরও সূক্ষ্ম পিচ, আরও মসৃণ প্যাড; ছোট = আরও স্পষ্ট টাইমিং। Auto: রেট অনুযায়ী।
00fe1d85|- **ফ্রিজ**: Vocoder: এখানে ফ্রিজ-এর জায়গায় শব্দকে এতক্ষণ ধরে রাখে (0 = ফ্রিজ নেই); বাকিটা স্ট্রেচ হয়ে বাজে।
d01c4911|- **এখানে ফ্রিজ**: স্পেকট্রাল ফ্রিজ কোথায় ধরে রাখবে: 0 = উপাদানের শুরু, 1 = শেষ।
7dbf3732|- **মোড**: Extreme: Paulstretch (মসৃণ মেঘ, যেকোনো দৈর্ঘ্য)। Vocoder: ফেজ ভোকোডার যা অ্যাটাক রাখে, সাথে ফ্রিজ, ছড়ানো আর পিচ।
06e708cd|- **ওভারল্যাপ**: Vocoder ওভারল্যাপ: লম্বা স্ট্রেচে 8× বেশি মসৃণ, 4× হালকা।
9a6c82a8|- **পিচ**: Vocoder: দৈর্ঘ্য একই রেখে পিচ সেমিটোনে বদলায়।
c44bf98c|- **সিড**: র‍্যান্ডম সিড: একই সিড আর একই সেটিং সবসময় একই ফল দেয়; নতুন বৈচিত্র্যের জন্য বদলান।
d45965fc|- **আকার**: Vocoder উইন্ডো: Hann (ডিফল্ট) বা Blackman-Harris (কাছাকাছি পার্শিয়াল আরও পরিষ্কারভাবে আলাদা করে)।
d80cecf0|- **স্লাইস**: স্লাইসের প্রাথমিক ধাপ চালু বা বন্ধ করে। বন্ধ: মডিউল ইনপুট যেমন আছে তেমনই প্রসেস করে।
d118e6c9|- **স্মিয়ার**: Vocoder: স্পেকট্রামকে সময় জুড়ে ছড়িয়ে দেয়; বেশি = আরও ধোয়া-ধোয়া, ভুতুড়ে।
f647d032|- **স্ট্রেচ**: দৈর্ঘ্যের গুণক, 1x থেকে 100x। 8x দিলে 10 সেকেন্ড হয় 80 সেকেন্ড। পিচ একই থাকে; অ্যাটাক টেক্সচারে মিশে যায়।
9fcbded2|- **বৈচিত্র্য**: স্লাইসের দৈর্ঘ্য কতটা আলাদা: 0 = সমান স্লাইস, 1 = দৈর্ঘ্য ±90% পর্যন্ত বদলায়।
2d4867b0|- **উইন্ডো**: বিশ্লেষণ উইন্ডো, 0.05 থেকে 1 সেকেন্ড। ছোট উইন্ডো বেশি ছন্দ রাখে কিন্তু দানাদার শোনায়; লম্বা উইন্ডো মসৃণ, ঝাপসা ড্রোন দেয়।
5dc71550|## Safo
e7c359db|উন্নত গ্র্যানুলার সিন্থেসিস: ট্র্যাক বা মাইক্রোফোন থেকে পড়া হাজার হাজার ছোট দানা, অফলাইনে (প্রসেস করুন) বা লাইভে (লাইভ)।
efc2075b|### গ্র্যানুলেশন
5d73b5f2|দানাগুলো নিজেরাই: তাদের মাপ, প্রতি সেকেন্ডে কতগুলো, আর সময়, জায়গা ও পিচে কতটা ছড়ানো।
9f9d6be7|### ওয়েভফর্ম
7ae1b479|সোর্সের কোথা থেকে দানা পড়া হবে: লুপ রিজিয়ন, তার প্লেব্যাক গতি, পড়ার মোড আর আউটপুটের দৈর্ঘ্য।
c1f6a965|### এনভ. (উন্নত)
4ac5e508|প্রতিটি দানার এনভেলপের আকার: কীভাবে আসে আর মিলিয়ে যায়।
72f37989|### FX (উন্নত)
e0d88d00|দানার পরের ইফেক্ট: জাদু ইফেক্ট, রিভার্ব আর ফ্রিজ।
b43f6b5d|### আকার (উন্নত)
e035d2de|প্রতিটি দানা: তার নিজের ফিল্টার, র‍্যান্ডম লেভেল, নির্দিষ্ট জায়গায় আটকানো অবস্থান, বাজার সম্ভাবনা।
cf1a1db5|### মড (উন্নত)
5ad0ae27|পুরো দৈর্ঘ্য জুড়ে একটি LFO আর একটি এনভেলপ, প্রতিটি অবস্থান, পিচ, মাপ, ঘনত্ব, প্যান বা ফিল্টার নাড়ায়।
06d8fdfd|### লেয়ার
380aae55|মেশানো দ্বিতীয় সোর্স (আরেকটি ট্র্যাক), আর Safo-র প্রিসেট: বাছুন, সেভ করুন, ডিলিট করুন।
e9531dfd|### বাজান
2767b25f|লাইভ বাজানোর জন্য বড় কন্ট্রোল: একটি প্যাড (আড়াআড়ি: কোথায় পড়বে, ওপরে: পিচ) আর ফ্রিজ।
f57ef487|### ইনপুট (উন্নত)
919d3d86|মাইক্রোফোন থেকে লাইভ: গ্র্যানুলেট করা উইন্ডো কত লম্বা আর সবচেয়ে নতুন অডিও থেকে কতটা পেছনে শেষ হয়।
c94e34a8|- **পরিমাণ**: জাদু ইফেক্ট কতটা দেওয়া হবে, 0 থেকে 1।
6455612a|- **পেছনে**: মাইক্রোফোন: উইন্ডো সবচেয়ে নতুন অডিও থেকে কতটা পেছনে শেষ হবে, 0 থেকে 600 সেকেন্ড; 1 মিনিটের বেশি পুরোনো হলে রেকর্ডিং লাগে।
319d1913|- **সম্ভাবনা**: প্রতিটি দানা বাজার সম্ভাবনা: কম = আরও বিরল, ভাঙা টেক্সচার।
fa695b61|- **কাট ছড়ানো**: প্রতিটি দানার ফিল্টার ফ্রিকোয়েন্সি এত অক্টেভ পর্যন্ত র‍্যান্ডমভাবে সরে: ঝিকমিকে, বৈচিত্র্যময় মেঘ।
6598e4b5|- **কাটঅফ**: দানাগুলোর ফিল্টার ফ্রিকোয়েন্সি।
cede8f83|- **ডিকে**: প্রতিটি দানা জুড়ে সূচকীয় ফেড: 0 = নেই, 1 = জোরালো (পারকাসিভ দানা)।
b216b330|- **ডিলিট করুন**: আপনার একটি প্রিসেট মুছে দেয়।
23f20213|- **ঘনত্ব**: প্রতি সেকেন্ডে শুরু হওয়া দানা, 1 থেকে 500 Hz। কম মানে আলাদা আলাদা ক্লিক বা নোট, বেশি মানে টানা মেঘ।
fbf12d48|- **বিচ্যুতি**: প্রতিটি দানার শুরুতে র‍্যান্ডম দেরি (দানার মাঝের সময়ের 0 থেকে 1): 0 = নিয়মিত পালস, 1 = ছড়ানো।
876e7dea|- **শেষ**: সোর্সে লুপ রিজিয়নের শেষ (সময়)।
b70d2c3c|- **এনভ.**: প্রতিটি দানার ভেতরের এনভেলপ: Hann (মসৃণ), ত্রিভুজ, Gauss (নরম ও সরু) বা আয়তক্ষেত্র (কড়া কিনারা, ক্লিক)।
4c5c4f8c|- **এনভেলপ চক্র**: একটি দানার ভেতরে এনভেলপ কতবার পুনরাবৃত্ত হয়: বেশি চক্র = দানার ভেতরে ট্রেমোলো।
cd538a33|- **এনভেলপ গভীরতা**: এনভেলপ তার লক্ষ্য কতটা (আর কোন দিকে) নাড়ায় (0 = বন্ধ)।
4e2025ce|- **এনভেলপ ফেজ**: দানার এনভেলপ তার চক্রের কোথায় শুরু হয় (0 থেকে 1)।
2577f02c|- **এনভেলপ আকার**: এনভেলপের আকার: ওঠা, নামা, বা উঠে তারপর নামা।
2b438e17|- **এনভেলপ কোথায়**: পুরো দৈর্ঘ্যের এনভেলপ কী নাড়ায় (লাইভে বারবার হয়)।
67e0afe5|- **ফিল্টার**: প্রতিটি দানা নিজের ফিল্টার দিয়ে যায়: লো-পাস (গাঢ়), হাই-পাস (পাতলা) বা ব্যান্ড-পাস (সুরযুক্ত ব্যান্ড)।
0537e2c5|- **ফোকাস**: PROB মোড: দানাগুলো সবচেয়ে জোরালো অংশে কতটা জড়ো হয় (অবস্থান বাছা হয় লেভেল^(3 x ফোকাস)-এর অনুপাতে)।
1ba1a1fd|- **ফ্রিজ**: লাইভ: বাজার সময় বর্তমান রিভার্ব আর উপাদান ধরে রাখে।
7c676c70|- **এখানে ফ্রিজ**: অফলাইন: ফলাফলের এই অংশে রিভার্ব জমিয়ে দেয়, তারপর বাজতে দেয় ('off' = কখনো না)।
682ac787|- **গ্লিস.**: প্রতিটি দানার ভেতরে পিচের পিছলে যাওয়া, শুরু থেকে শেষ পর্যন্ত সেমিটোনে।
a74b94ad|- **গ্রেইন**: ছন্দের প্যাটার্ন: এতগুলো দানা বাজান, তারপর SILENCE-সংখ্যক দানা বাদ দিন।
ecda96f5|- **গ্রেইন সাইজ**: প্রতিটি দানার দৈর্ঘ্য, 5 ms থেকে 1 সেকেন্ড। ছোট দানা ভোঁ-ভোঁ করে আর পিচ ঝাপসা করে; লম্বা দানা সোর্সকে চেনা যায় এমন রাখে।
07dd5742|- **জিটার**: প্রতিটি দানায় দ্রুত র‍্যান্ডম পিচ কাঁপুনি, ± এত সেমিটোন পর্যন্ত।
4104916c|- **লেয়ার**: প্রসেস/প্রিভিউয়ের জন্য দ্বিতীয় সোর্স: অডিওসহ আরেকটি ট্র্যাক, লেয়ার মিক্স দিয়ে মেশানো।
a3e1e28a|- **লেয়ার মিক্স**: মেশানো দ্বিতীয় সোর্স (লেয়ার: আরেকটি ট্র্যাক), নিজের সিডসহ (প্রসেস/প্রিভিউ)।
4c79ae96|- **লেয়ার পিচ**: দ্বিতীয় সোর্সের পিচ, পিচ-এর সাথে যোগ হয়।
1a3ca691|- **দৈর্ঘ্য**: অফলাইন ফলাফলের দৈর্ঘ্য সেকেন্ডে (প্রসেস আর প্রিভিউ)।
b31674d3|- **LFO গভীরতা**: LFO তার লক্ষ্য কতটা নাড়ায় (0 = বন্ধ)। প্রতিটি দানা শুরুর সময় প্রয়োগ হয়: কখনো ক্লিক নয়।
fedca71c|- **LFO রেট**: LFO কত দ্রুত নড়ে।
5293fc32|- **LFO কোথায়**: LFO কী নাড়ায়: পড়ার অবস্থান, পিচ, দানার মাপ, ঘনত্ব, প্যান বা দানার ফিল্টার।
ba839998|- **LFO ওয়েভ**: LFO-র ওয়েভ: সাইন, ত্রিভুজ বা প্রতি চক্রে একটি র‍্যান্ডম লেভেল।
94c10732|- **লুপ**: মেঘ মোড: লুপের কিনারায় কী হয়: শুরুতে ফেরা, আসা-যাওয়া, বা ফেরার পথে দানা উল্টো পড়ে আসা-যাওয়া।
d89d58d3|- **লেভেল ছড়ানো**: প্রতিটি দানার লেভেল এতটা পর্যন্ত র‍্যান্ডমভাবে কমে: অসমান, প্রাকৃতিক মেঘ।
5fe545c3|- **জাদু**: দানার ওপর একটি ইফেক্ট: কোরাস, ট্রেমোলো, Haas প্রসারণ, ফেজড ডিলে বা ভাইব্রেটো।
4833673b|- **প্যানিং**: প্রতিটি দানার র‍্যান্ডম বাঁ/ডান অবস্থান: 0 = মাঝখানে, 1 = পুরো ছড়ানো।
e27805d5|- **পিচ**: রিস্যাম্পলিং করে প্রতিটি দানাকে সেমিটোনে ট্রান্সপোজ করা।
83c8cd48|- **প্রিসেট**: শুরুর বিন্দু (মেঘ, ঝিকমিক, বৃষ্টি, তোতলানো, জমাট প্যাড…) আর আপনার সেভ করা প্রিসেট; লুপ আর দৈর্ঘ্য একই থাকে।
5b1573a2|- **কোয়ান্টাইজ**: পড়ার অবস্থান লুপের এতগুলো জায়গায় আটকে যায় (0 = যেকোনো জায়গায়): ছন্দময়, পুনরাবৃত্ত দানা।
ffda2483|- **র‍্যাম্প**: দানার এনভেলপ হেলিয়ে দেয়: ঋণাত্মক = দ্রুত অ্যাটাক আর লম্বা ফেড, ধনাত্মক = ধীরে ফুলে ওঠা আর দ্রুত শেষ।
931428d8|- **রেজো**: দানার ফিল্টারের রেজোন্যান্স।
11974120|- **রিভার্ব**: দানার মেঘে রিভার্বের পরিমাণ, 0 থেকে 1।
9082b556|- **উল্টো**: কোনো দানা উল্টো পড়ার সম্ভাবনা, 0 থেকে 1।
10124af1|- **এলোমেলো পড়া**: প্রতিটি দানা কোথায় পড়বে তার র‍্যান্ডম সরণ, লুপের অংশ হিসেবে: 0 = প্লেহেড অনুসরণ করে, 1 = লুপের যেকোনো জায়গায়।
e5cf9821|- **S&H**: স্যাম্পল অ্যান্ড হোল্ড: র‍্যান্ডম মান (পড়ার সরণ, প্যান, পিচ) শুধু প্রতি N দানায় নতুন করে বাছা হয় (1 = প্রতিটি দানা)।
1c11b00f|- **সেভ করুন**: Safo-র সেটিং এই সেশনের প্রিসেট হিসেবে সেভ করে (নতুন, বা আপনার কোনোটির জায়গায়)।
a5035023|- **নীরবতা**: ছন্দের প্যাটার্ন: প্রতিটি গ্রেইন গ্রুপের পরে বাদ দেওয়া দানা। 0 = কোনো ফাঁক নেই।
5b303b91|- **মসৃণ**: আউটপুটে লো-পাস ফিল্টার (Hz); 20 kHz-এ 'off'। কর্কশ বা ক্লিকভরা দানার মেঘ নরম করে।
c03556e8|- **সোর্স**: দানা কোথা থেকে পড়বে: CLOUD গতি অনুযায়ী লুপ জুড়ে চলে; PROB জোরালো অংশ পছন্দ করে (ফোকাস); FIELD ভেসে বেড়ায়, পড়া আর পিচ নাড়িয়ে (TURB)।
eb87938f|- **গতি**: মেঘ মোড: পড়ার অবস্থান লুপ জুড়ে কত দ্রুত চলে (1 = আসল গতি, 0 = জমাট, ঋণাত্মক = উল্টো)।
b7affdb3|- **বিস্তার**: প্রতিটি দানায় স্থির র‍্যান্ডম পিচ সরণ, ± এত সেমিটোন পর্যন্ত (কর্ডের মতো মেঘ)।
7be466e0|- **শুরু**: সোর্সে লুপ রিজিয়নের শুরু (সময়)।
a376673f|- **TURB**: FIELD মোড: যে বিন্দু পড়ার অবস্থান আর পিচ চালায় তার গতি আর অস্থিরতা।
4a33a9af|- **উইন্ডো**: মাইক্রোফোন: দানা যতটা অডিও পড়ে তার দৈর্ঘ্য, 2 থেকে 120 সেকেন্ড। এক মিনিটের বেশি হলে রেকর্ডিং চলতে হবে।
593fa5c0|## Charon
ea638533|প্যারামেট্রিক ইকুয়ালাইজার: আটটি ব্যান্ড (বেল, শেলফ, পাস ফিল্টার, নচ, টিল্ট) কার্ভ হিসেবে আঁকা, অ্যানালাইজার, M/S আর L/R সহ।
f3795102|### ব্যান্ড
080b6e97|খোলা ব্যান্ড: চালু, ধরন, ফ্রিকোয়েন্সি, গেইন, Q, ঢাল, সাইড আর সোলো। কার্ভে তার বিন্দু টানুন।
ad331ffd|### EQ
bb22e283|পুরো ইকুয়ালাইজার: স্টেরিও মোড, আউটপুট, A/B তুলনা, প্রিসেট, অ্যানালাইজার, রিসেট।
3ea65873|- **A/B**: তুলনার জন্য দুটি সেটিং, A আর B, এর মধ্যে বদলায়; যেটি শোনা হচ্ছে না সেটি রাখা থাকে।
d08e5e36|- **অ্যানালাইজার**: কার্ভের পেছনের স্পেকট্রাম: প্লেহেডের ট্র্যাক Charon-এর আগে, পরে, দুটোই, বা বন্ধ।
7ea7f920|- **বেল**: বেল (পিক): তার ফ্রিকোয়েন্সির আশপাশের অংশ বাড়ায় বা কমায়।
b888567c|- **বুস্ট**: ব্যান্ড 1-এর বুস্ট (+) বা কাট (−), ±24 dB: বেল, শেলফ আর টিল্ট। পাস ফিল্টার আর নচে এটি নেই।
130ed3fc|- **BP**: ব্যান্ড-পাস: শুধু তার ফ্রিকোয়েন্সির আশপাশের অংশ রাখে।
58b4c046|- **কপি করুন**: শোনা সেটিংটি অন্যটিতে কপি করে (A থেকে B, বা B থেকে A)।
c1ce2ef9|- **ফ্রিকোয়েন্সি**: ব্যান্ড 1-এর ফ্রিকোয়েন্সি, 20 Hz থেকে 20 kHz: বেল, নচ বা ব্যান্ড-পাসের কেন্দ্র; শেলফ বা পাস ফিল্টারের বাঁক।
eb6e7153|- **HI**: হাই শেলফ: তার ফ্রিকোয়েন্সির ওপরের সবকিছু বাড়ায় বা কমায়।
ac8019b3|- **HP**: হাই-পাস: তার ফ্রিকোয়েন্সির নিচের অংশ সরায় (প্রতি অক্টেভে 12 থেকে 48 dB)।
0024387f|- **LO**: লো শেলফ: তার ফ্রিকোয়েন্সির নিচের সবকিছু বাড়ায় বা কমায়।
fcb3ef9b|- **LP**: লো-পাস: তার ফ্রিকোয়েন্সির ওপরের অংশ সরায় (প্রতি অক্টেভে 12 থেকে 48 dB)।
"""

    private const val MANUAL_BN_3 = """
1b200a7a|- **মোড**: স্টেরিও: প্রতিটি ব্যান্ড দুই চ্যানেলেই। বাঁ/ডান: চ্যানেলভিত্তিক ব্যান্ড। Mid/Side: ব্যান্ড মাঝখানে (L+R) বা পাশে (L−R)।
06c0cb80|- **নচ**: নচ: একটি সরু অংশ সরায় (গুনগুন, শিসের শব্দ, অনুরণন)।
fda7999e|- **চালু**: ব্যান্ড 1 চালু বা বন্ধ; বন্ধ থাকলে কিছুই করে না (সেটিং রাখা থাকে)।
3b674b71|- **আউটপুট**: ব্যান্ডের পরের লেভেল, ±24 dB: আগে-পরের জোর সমান করতে (A/B কানে শুনে, ভলিউম দেখে নয়)।
6ac9b22a|- **PK**: বেল (পিক): তার ফ্রিকোয়েন্সির আশপাশের অংশ বাড়ায় বা কমায়।
54889451|- **প্রিসেট**: শুরুর বিন্দু (কণ্ঠ, লো কাট, হাওয়া, গুনগুন নচ, M/S…) আর আপনার সেভ করা প্রিসেট।
4324a72f|- **Q**: ব্যান্ড 1-এর প্রস্থ, 0.1 থেকে 18: কম = চওড়া আর কোমল, বেশি = সরু (বেল, নচ); পাস ফিল্টারে 0.71-এর ওপরে একটি অনুরণিত চূড়া।
1270783e|- **রিসেট**: সব ব্যান্ড ডিফল্টে (সমতল), স্টেরিও মোড, আউটপুট 0 dB।
e55dc738|- **সেভ করুন**: শোনা সেটিং এই সেশনের প্রিসেট হিসেবে সেভ করে (নতুন, বা আপনার কোনোটির জায়গায়)।
d543855b|- **সাইড**: বাঁ/ডান বা Mid/Side মোডে: ব্যান্ড 1 দুই পাশে, শুধু বাঁয়ে (বা mid), বা শুধু ডানে (বা side) কাজ করে।
9b0e5165|- **ঢাল**: হাই-পাস বা লো-পাস হিসেবে ব্যান্ড 1-এর খাড়াই: প্রতি অক্টেভে 12, 24, 36 বা 48 dB।
db0d9234|- **সোলো**: একটি ব্যান্ড একা শুনুন (তার অংশ ব্যান্ড-পাস হিসেবে, বা পাস ফিল্টার নিজে), কী কাটতে হবে খুঁজতে। প্রসেস করুন এটি উপেক্ষা করে।
e73de0f2|- **ঢাল**: টিল্ট: তার ফ্রিকোয়েন্সি ঘিরে পুরো স্পেকট্রাম ঘুরিয়ে আরও উজ্জ্বল বা গাঢ়।
88310cc6|- **ধরন**: ব্যান্ড 1-এর আকার: বেল, লো বা হাই শেলফ, হাই-পাস বা লো-পাস, ব্যান্ড-পাস, নচ, বা টিল্ট (তার ফ্রিকোয়েন্সি ঘিরে পুরো স্পেকট্রাম হেলায়)।
12d13631|## Wagner
7d7953cc|রিভার্ব: ঘর (রুম, হল, প্লেট, চেম্বার, ক্যাথেড্রাল, অ্যাম্বিয়েন্স) বা ইমপালস রেসপন্স WAV দিয়ে কনভোলিউশন।
cb711ddd|### জায়গা
f1048ced|মোড, ঘর, তার ডিকে, মাপ, প্রি-ডিলে, ছড়ানো, মডুলেশন, প্রস্থ আর মিক্স।
ff1a3101|### রং
eb8d9db3|প্রথম প্রতিফলন, নিচু আর উঁচু ডিকে, ড্যাম্পিং, ডাকিং, ফ্রিজ আর উল্টো।
988f014b|### IR
96a7827a|কনভোলিউশন: ইমপালস রেসপন্স WAV ইমপোর্ট করুন, ট্রিম, নরমালাইজ বা উল্টো করুন।
d43aa4c2|- **ড্যাম্পিং**: উঁচু ফ্রিকোয়েন্সির শোষণ, 0 থেকে 0.95: বেশি = গাঢ়, নরম দেয়াল।
297cc61b|- **ছড়ানো**: প্রথম শব্দের ছড়ানো, 0 থেকে 1: কম = আলাদা আলাদা প্রতিধ্বনি, বেশি = মসৃণ আবরণ।
b98bba25|- **ডাকিং**: শুকনো শব্দ জোরালো থাকলে রিভার্ব কমায় আর ফাঁকে ফাঁকে তা ফুটতে দেয়: কথা আর অ্যাটাক আরও স্পষ্ট।
b374f9ff|- **প্রথম প্রতিফলন**: প্রথম প্রতিফলন বনাম পরের রিভার্ব: 0 = শুধু লেজ, 1 = শুধু প্রথম প্রতিফলন (কাছে থাকার অনুভূতি, ঘরের দেয়াল)।
d71ea7fd|- **ফ্রিজ**: রিভার্বকে যেমন আছে তেমন অনন্তকাল ধরে রাখে; যা আসে তা আর ঢোকে না। যেকোনো মুহূর্ত থেকে একটি প্যাড।
28afa8a6|- **উঁচু ডিকে**: ডিকে সময়ের তুলনায় উঁচু শব্দ কতক্ষণ বাজে: ×1-এর নিচে মিলিয়ে যেতে যেতে লেজ গাঢ় হয় (3 kHz-এর ওপরে), আসল ঘরের মতো।
a29d4aa0|- **ইমপোর্ট**: ইমপালস রেসপন্স হিসেবে একটি WAV বাছে (প্রজেক্টে কপি হয়); মোড কনভোলিউশনে বদলায়।
d8a1bc3c|- **IR দৈর্ঘ্য**: ইমপালস রেসপন্সের শুধু এতটুকু ব্যবহার করে (off = পুরোটা, 20 সেকেন্ড পর্যন্ত): ছোট লেজ।
16321f9f|- **IR উল্টো**: ইমপালস রেসপন্স উল্টো বাজায়: জায়গাটি মিলিয়ে না গিয়ে ফুলে ওঠে।
ce385702|- **IR শুরু**: ইমপালস রেসপন্সের শুরুটা বাদ দেয় (তার আগের নীরবতা, বা সরাসরি শব্দ)।
876cbbac|- **নিচু ডিকে**: ডিকে সময়ের তুলনায় নিচু শব্দ কতক্ষণ বাজে: ×2 = 200 Hz-এর নিচে দ্বিগুণ (উষ্ণ), ×0.5 = অর্ধেক (আঁটসাঁট)।
4477999c|- **মিক্স**: শুকনো আর প্রসেস করা শব্দের ভারসাম্য, 0 থেকে 1।
d722ada8|- **মড**: ডিলে লাইনের ধীর মডুলেশন, 0 থেকে 1: ধাতব ঝনঝনানি সরায়, কোরাসের মতো ঝিকমিক যোগ করে।
bc8b994d|- **মোড**: অ্যালগরিদমিক (ঘরগুলো) বা কনভোলিউশন: ইমপালস রেসপন্স WAV থেকে কোনো আসল জায়গা বা যন্ত্রের শব্দ।
2a40904c|- **নরমালাইজ**: ইমপালস রেসপন্সকে একটি মানক শক্তিতে আনে, যাতে তার জোর রেকর্ডিংয়ের ধরনের ওপর নির্ভর না করে।
bc43655e|- **প্রি-ডিলে**: রিভার্ব শুরুর আগের ফাঁক, 0 থেকে 250 ms (শুকনো শব্দকে ঘর থেকে আলাদা করে)।
d344e049|- **উল্টো**: উল্টো রিভার্ব (শুধু প্রসেস করুন): লেজ প্রতিটি শব্দের পরে না এসে তার দিকে ফুলে ওঠে।
c06ba83c|- **রুম**: ঘর: তার দেরি আর প্রথম প্রতিফলন। একটি বাছলে তার প্রস্তাবিত ডিকে, মাপ, প্রি-ডিলে আর বাকিগুলোও সেট হয়।
b28737a7|- **RT60**: ডিকে সময়: রিভার্ব 60 dB নামতে কত সেকেন্ড, 0.1 থেকে 30 সেকেন্ড।
2ad85713|- **সাইজ**: ঘরের মাপ, 0.3 থেকে 3: দেরির দৈর্ঘ্য বাড়ায়-কমায় (বড় = আরও খোলামেলা, প্রতিধ্বনির ঘনত্ব ধীর)।
a1f2aac5|- **টেইল**: ইনপুটের পরে যোগ করা বাড়তি সময়, যাতে রিভার্ব পুরো বাজতে পারে, 0 থেকে 30 সেকেন্ড।
2c530e2a|- **প্রস্থ**: রিভার্বের স্টেরিও প্রস্থ, 0 (মনো) থেকে 1।
0e999bf6|## Heisenberg
c8b50b95|ডিলে আর ডিস্টর্শন একসাথে: প্রতিধ্বনি যা প্রতিবার পুনরাবৃত্তিতে ফিল্টার আর পিচ-শিফট করা যায়, সাথে স্যাচুরেশন, ওয়েভ ফোল্ডিং আর বিট ক্রাশিং।
50995c7c|### ডিলে
9fe26897|প্রতিধ্বনি: সময় (মুক্ত বা টেম্পোর সাথে সিঙ্ক), প্রতি পাশের ফিডব্যাক, মিক্স, পিং-পং, ট্যাপ।
1af9ee07|### লুপ
bbe30979|প্রতিটি পুনরাবৃত্তিতে কী হয়: ফিল্টার, পিচ, স্যাচুরেশন, দোলা; ফ্রিজ; লেজ।
3ada231e|### ডিস্টর্শন
c81e36fa|ডিস্টর্শন: আকার, ড্রাইভ, মিক্স, লেভেল, বিট ক্রাশার, আর 2x/4x ওভারস্যাম্পলিং।
bd2639d6|- **বিট**: বিট ক্রাশারের রেজোলিউশন, 1 থেকে 16 বিট (কম = আরও কর্কশ)।
9af4f2f3|- **BPM**: সিঙ্ক করা ডিলে যে টেম্পো মেনে চলে (সেশনের, চালানোর সময় সেট হয়)।
ef742271|- **ড্রাইভ**: সিগন্যালকে কার্ভে কতটা জোরে ঠেলা হবে, 0 থেকে 1।
94d434b2|- **FB ড্রাইভ**: লুপের ভেতরে স্যাচুরেশন: প্রতিটি পুনরাবৃত্তি একটু বেশি ময়লা আর গোল।
ede45d0a|- **FB উঁচু**: প্রতিধ্বনির লুপে হাই-পাস ফিল্টার (20 Hz থেকে 2 kHz, 20 Hz-এ 'off'): প্রতিটি পুনরাবৃত্তি পাতলা হয়।
ce26c5f2|- **FB নিচু**: প্রতিধ্বনির লুপে লো-পাস ফিল্টার (200 Hz থেকে 20 kHz, 20 kHz-এ 'off'): প্রতিটি পুনরাবৃত্তি গাঢ় হয়।
90c60836|- **ফিডব্যাক**: প্রতিটি প্রতিধ্বনির কতটা ফেরে: 0 = একটিই প্রতিধ্বনি, 0.95 = খুব লম্বা রেশ।
09fad644|- **ফিডব্যাক R**: লিংক বন্ধ থাকলে ডান পাশের ফিডব্যাক: এক পাশে বেশিক্ষণ চলা পুনরাবৃত্তি।
a6b738fc|- **গ্রুভ**: সিঙ্ক-এর সাথে: সোজা, ডটেড (×1.5) বা ট্রিপলেট (×2/3)।
16ef66a7|- **ফ্রিজ**: ডিলেতে যা আছে তা ধরে রেখে অনন্তকাল পুনরাবৃত্তি করে; ইনপুট আর ঢোকে না।
4f9110bc|- **লেভেল**: ডিস্টর্শনের পরে আউটপুট লেভেল, -24 থেকে +12 dB।
e22c0879|- **লিংক**: চালু: দুই পাশই ফিডব্যাক দিয়ে পুনরাবৃত্তি করে। বন্ধ: ডান পাশের নিজের পরিমাণ (ফিডব্যাক R)।
4d61c835|- **মিক্স**: শুকনো শব্দ আর প্রতিধ্বনির ভারসাম্য, 0 থেকে 1।
cfb0abd0|- **মড গভীরতা**: ডিলে সময়কে এতটা পর্যন্ত দোলায়: কোরাস বা টেপের মতো পুনরাবৃত্তি।
f71ba03c|- **মড রেট**: মড গভীরতা সময়কে কত দ্রুত দোলায়।
cbd78e06|- **ক্রম**: ডিস্টর্শন ডিলের আগে (pre) আসবে না পরে (post)।
5574ee19|- **পিং**: পিং-পং: প্রতিধ্বনি বাঁ আর ডানের মধ্যে পালা করে আসে।
91e583fd|- **মান**: ডিস্টর্শন 2× বা 4× রেটে চালায়: HARD আর FOLD কর্কশ অ্যালিয়াসিং তৈরি করা থামায়। একটু বেশি CPU।
c5ee89b6|- **রেট**: বিট ক্রাশারের স্যাম্পল হোল্ড, 1 থেকে 64 (বেশি = কম কার্যকর স্যাম্পল রেট)।
346c8aa1|- **আকার**: ডিস্টর্শন কার্ভ: সফট ক্লিপ, হার্ড ক্লিপ, অসমমিত, ওয়েভ ফোল্ড বা বিট ক্রাশ। এখনও ওভারস্যাম্পলিং নেই: হার্ড, ফোল্ড আর ক্রাশে অ্যালিয়াসিং হয়।
2d4f039f|- **সরান**: প্রতিটি পুনরাবৃত্তিতে আবার প্রয়োগ হওয়া পিচ শিফট, -12 থেকে +12 সেমিটোন (ওঠা বা নামা ঘূর্ণি)।
b6a31242|- **সিঙ্ক**: সেশনের টেম্পোতে নোটের মান হিসেবে ডিলে (1/4 = এক বিট)। মুক্ত: সময় ms-এ।
e2e63e62|- **টেইল**: ইনপুটের পরে যোগ করা বাড়তি সময়, যাতে প্রতিধ্বনি পুরো বাজতে পারে, 0 থেকে 10 সেকেন্ড।
36ccd732|- **ট্যাপ**: 1 থেকে 4টি প্রতিধ্বনি সময়ে সমানভাবে ছড়ানো, পাশ বদলে বদলে, পরেরগুলো জোরে: ছন্দের প্যাটার্ন।
d344d8cb|- **সময়**: প্রতিধ্বনির মাঝের সময়, 1 থেকে 2000 ms।
ff74207b|## Guglielmo
acc79453|নয়েজ আর ড্রোন জেনারেটর (অডিও লাগে না): অনুরণিত ফিল্টারের ব্যাংক, মাইক্রো-অসিলেটরের দেয়াল, বিশৃঙ্খলা আর ফিডব্যাক।
63c64c93|### ব্যাংক
1133c353|অনুরণিত ব্যাংক: নয়েজ একটি মূল সুরের পার্শিয়ালে বাজে।
a8531c1f|### দেয়াল
b25014da|হারমোনিকের চারপাশে সামান্য বেসুরো অসিলেটরের দেয়াল।
224a6e30|### বিশৃঙ্খলা (উন্নত)
40d5637c|পিচের বিশৃঙ্খল চলন (Lorenz, Rössler, Hénon, লজিস্টিক), র‍্যান্ডম হাঁটা, ফিডব্যাক লুপ।
0825730f|### আঘাত
007cc859|ড্রোনের ওপর আঘাত করা তার, ঘণ্টা বা ধাতব দণ্ড: কী দিয়ে আঘাত, কতবার, কতক্ষণ বাজে।
145e870c|### আউট
384b4e44|ফলাফলের দৈর্ঘ্য, স্টেরিও প্রস্থ, লেভেল, ফেড আর সিড।
e329438f|- **উজ্জ্বল**: আরও উজ্জ্বল: উঁচু পার্শিয়াল বেশিক্ষণ টেকে আর জোরে শোনায়।
16dfc229|- **বিশৃঙ্খলা**: Lorenz আকর্ষক পিচকে কতটা বাঁকায়, 0 থেকে 1 (প্রায় ±3 সেমিটোন পর্যন্ত)।
273f7de3|- **রং**: সেই নয়েজের রং, 0 = সাদা (উজ্জ্বল) থেকে 1 = বাদামি (গাঢ়)।
e4950aa4|- **রং**: নয়েজের রং: সাদা (সমতল), গোলাপি (−3 dB/অক্টেভ), বাদামি (−6), নীল (+3), বেগুনি (+6); Blend = আগের মতো রং-এর মিশ্রণ।
ae795fb4|- **সংখ্যা**: দেয়ালে মাইক্রো-অসিলেটরের সংখ্যা, 0 থেকে 128।
1a1e99f4|- **এক্সাইটার**: কী দিয়ে আঘাত: টোকা (তীক্ষ্ণ), নয়েজের ঝাপটা (শ্বাসের মতো) বা ম্যালেট (নরম)।
fd798f77|- **ফেড**: ফেড ইন আর আউট, সেকেন্ডে।
1cb5fbe4|- **ফিডব্যাক**: স্যাচুরেট হওয়া ক্রস-ফিডব্যাক লুপ, 0 থেকে 1: গর্জন আর খসখসে ভাব যোগ করে।
c4778422|- **আঘাত**: প্রতি সেকেন্ডে মোটামুটি কতগুলো আঘাত (র‍্যান্ডম ব্যবধানে)।
6fb09a89|- **দৈর্ঘ্য**: ফলাফলের দৈর্ঘ্য সেকেন্ডে।
3d8b4138|- **লেভেল**: মাইক্রো-অসিলেটরের দেয়ালের লেভেল, 0 থেকে 1।
98af5eb2|- **মোড**: মূল সুরের কতগুলো পার্শিয়াল বাজে, 1 থেকে 16।
b0afe9de|- **নয়েজ**: ব্যাংককে উদ্দীপিত করা নয়েজের লেভেল, 0 থেকে 1।
30c4eda2|- **Q**: ব্যাংকের রেজোন্যান্স, 5 থেকে 1000: বেশি = আরও বিশুদ্ধ, শিসের মতো সুর।
cf43b9fa|- **রেট**: বিশৃঙ্খল চলনের গতি, 0.01 থেকে 10 (1 = স্বাভাবিক গতি)।
4fd8da1b|- **কাঁচা নয়েজ**: রঙিন নয়েজ সরাসরি আউটপুটে (শুধু অনুরণিত ব্যাংক দিয়ে নয়)।
3ba53cab|- **রেশ**: প্রতিটি আঘাত কতক্ষণ বাজে, সেকেন্ডে (−60 dB পর্যন্ত)।
6c764736|- **মূল সুর**: ড্রোনের মূল সুর, 20 থেকে 2000 Hz।
bbc4c41d|- **বিস্তার**: দেয়ালের অসিলেটরের বেসুরো ভাব, এত সেন্ট পর্যন্ত (বিটিং, পুরুত্ব)।
61a0c4b5|- **স্ট্রেচ**: অসমঞ্জস্যতা, 0 থেকে 1: 0 = বিশুদ্ধ হারমোনিক, বেশি = ঘণ্টার মতো টানা পার্শিয়াল।
e5f6edb1|- **আঘাত**: ড্রোনের ওপর আঘাত করা রেজোনেটর: টোকা তার, ঘণ্টা বা ধাতব দণ্ড, মূল সুর আর তার হারমোনিকে।
a9464042|- **আঘাতের লেভেল**: আঘাতগুলোর লেভেল।
6765b6fa|- **সিস্টেম**: যে বিশৃঙ্খল সিস্টেম ব্যাংককে বাঁকায়: Lorenz, Rössler (ধীর ঘূর্ণি), Hénon বা লজিস্টিক ম্যাপ (বেশি লাফানো)।
8a8fa2e8|- **র‍্যান্ডম ওয়াক**: প্রতিটি পার্শিয়াল ধীর র‍্যান্ডম হাঁটায় (ব্রাউনিয়ান) ভেসে বেড়ায়, ±2 সেমিটোন পর্যন্ত: জীবন্ত, অস্থির ড্রোন।
837c4aa7|- **প্রস্থ**: স্টেরিও প্রস্থ, 0 থেকে 1।
c825dbc0|## Velazquez
7b9b29e1|ছবিকে শব্দে বদলায় (অডিও লাগে না)। চারটি মোড আলো, রং আর কনট্রাস্টকে পিচ, জোর, ছন্দ আর জায়গা হিসেবে পড়ে।
273ed8b8|### ছবি
5fec040f|ছবি কীভাবে পড়া হবে: মোড, দিক, দৈর্ঘ্য, আলোর প্রতিক্রিয়া আর সিড।
3ae2c786|### ম্যাপ (উন্নত)
05f777d3|ছবির কোন বৈশিষ্ট্য জোর, প্যান, ইভেন্ট আর রঙের ভার চালায়; কত সূক্ষ্মভাবে পড়া হয়।
9925d516|### গ্রেইন
dac6fa5b|GRAIN মোড: ছবির গড়া দানার মেঘ।
f81f0dd5|### স্টেপ
cbc9f841|STEP মোড: ছবি একটি স্টেপ সিকোয়েন্সার হিসেবে।
0d5f8363|### হারমনি
9d7fd12a|HARMONY মোড: ছবির ওপর দিয়ে চলা একটি জানালার রং, কর্ড হিসেবে।
517f9dbc|### পিচ (উন্নত)
10fe3723|পিচের অক্ষ: সবচেয়ে নিচু আর সবচেয়ে উঁচু ফ্রিকোয়েন্সি, সারি, অক্ষের ধরন, মূল সুর আর অক্টেভ।
85643135|### শব্দ (উন্নত)
3b1c84f0|স্টেরিও প্রস্থ, হারমোনিক, লেভেল আর ফেড।
58ad589c|- **অক্ষ**: LOG: সারিগুলোর মাঝে সমান সাংগীতিক ধাপ। LIN: Hz-এ সমান ধাপ।
77536ced|- **BPM**: স্টেপের টেম্পো।
1db4b36d|- **রং কোথা থেকে**: GRAIN-এর দানার দৈর্ঘ্য, STEP-এর নোটের দৈর্ঘ্য আর HARMONY-র ভার কী ঠিক করে: আগের মতো স্যাচুরেশন।
30cb2d6c|- **ঘনত্ব**: ভালো আলোকিত কলামে প্রতি সেকেন্ডে দানার পরিমাণ।
c9a388c2|- **ডিটিউন**: প্রতিটি নোটের দুটি অসিলেটরের মধ্যে ডিটিউন, সেন্টে (একটি কোরাস)।
f77690be|- **প্রান্ত**: স্থানীয় কনট্রাস্ট (প্রান্ত, টেক্সচার) কত দানা যোগ করে, 0 থেকে 4।
25c64807|- **ইভেন্ট কোথা থেকে**: GRAIN: লেভেল ছাড়া আর কী দানা যোগ করে: আগের মতো প্রান্ত, বা অন্য বৈশিষ্ট্য।
92244f64|- **গামা**: আলোর প্রতিক্রিয়া, 0.25 থেকে 4: 1-এর ওপরে শুধু সবচেয়ে উজ্জ্বল অংশ বাজে, 1-এর নিচে মাঝারি টোন উঠে আসে।
ced0809a|- **গেট**: একটি ঘরের নোট বাজাতে কতটা আলো লাগে, 0 থেকে 1।
ac288222|- **গ্লাইড**: কর্ড কতটা মসৃণভাবে বদলায়, সেকেন্ডে।
ebcc451c|- **গ্রেইন**: দানার মূল দৈর্ঘ্য (ms); উজ্জ্বল রং ছোট দানা বানায়, ধূসর বড়।
76351688|- **উঁচু**: সবচেয়ে উঁচু পিচ (ওপরের সারি), Hz-এ।
50e8ba1f|- **হিউম্যান**: প্রতিটি নোটের টাইমিংয়ে র‍্যান্ডম সরণ, 10 ms পর্যন্ত।
21a22ba8|- **উল্টান**: অন্ধকার জোরে বাজে আর আলো চুপ হয়ে যায়।
c9a8204b|- **জিটার**: প্রতিটি দানার র‍্যান্ডম ডিটিউন, সেন্টে।
c740048f|- **দৈর্ঘ্য**: ফলাফলের দৈর্ঘ্য, 1 থেকে 300 সেকেন্ড; ছবি তার ওপর টানা হয় (STEP তার প্যাটার্ন পুনরাবৃত্তি করে)।
82cb99da|- **লেভেল**: আউটপুট লেভেল dB-তে।
5ba71719|- **লেভেল কোথা থেকে**: ছবির কোন বৈশিষ্ট্য জোর (আর STEP-এর নোট) তৈরি করে: আগের মতো আলো, বা রং, প্রান্ত…
ddb566b8|- **নিচু**: সবচেয়ে নিচু পিচ (নিচের সারি), Hz-এ।
e50d1635|- **মোড**: SPECTRAL: ছবি স্পেকট্রোগ্রাম হিসেবে। GRAIN: দানার মেঘ। STEP: স্টেপ সিকোয়েন্সার। HARMONY: রং কর্ড হিসেবে।
11f7e904|- **অক্টেভ**: STEP আর HARMONY-র পরিসর অক্টেভে, 1 থেকে 6।
5661605d|- **প্যান কোথা থেকে**: প্রতিটি শব্দকে বাঁ-ডানে কী বসায়: মোডের ডিফল্ট (রং; STEP: পিচ), আলো, উষ্ণতা (লাল−নীল)…
231245be|- **প্রতি বিটে**: প্রতি বিটে স্টেপ: 4 = ষোড়শ নোট।
fae1557a|- **রেজোলিউশন**: ছবি থেকে সময়ের কতগুলো কলাম পড়া হয়: কম = বেশি মসৃণ আর মোটা দাগের; auto = মোড অনুযায়ী।
8dfeb6d0|- **মূল সুর**: STEP আর HARMONY-র মূল সুর, Hz-এ।
34108387|- **সারি**: ছবি কতগুলো পিচ সারিতে ভাগ হয়, 4 থেকে 128।
ced7315e|- **স্কেল**: সারিগুলো কোন নোটে মেলে: ক্রোমাটিক, মেজর, মাইনর, পেন্টাটোনিক বা হোল টোন।
20cb490b|- **স্ক্যান**: সময় পড়ার দিক: বাঁ থেকে ডান, ডান থেকে বাঁ, ওপর থেকে নিচ বা নিচ থেকে ওপর।
890476f9|- **স্টেপ**: ছবি কতগুলো কলামে (স্টেপে) কাটা হয়, 2 থেকে 64।
b605578c|- **সুইং**: প্রতি দ্বিতীয় স্টেপকে স্টেপের এই অংশ দেরি করায়।
fcef6e66|- **টিম্বার**: বিশুদ্ধ সাইনে দ্বিতীয় আর তৃতীয় হারমোনিক যোগ করে, 0 থেকে 1।
a2553d94|- **ভয়েস**: কর্ডের কতগুলো নোট একসাথে বাজে, 1 থেকে 12।
bfc3ecfe|- **প্রস্থ**: রং শব্দকে স্টেরিওতে কতটা ছড়ায়, 0 (মনো) থেকে 1।
2110a1d9|- **উইন্ডো**: ছবির ওপর দিয়ে চলা জানালার প্রস্থ, ছবির প্রস্থের অংশ হিসেবে।
b73401aa|## Field
f97e7480|একটি সিডের গাণিতিক ক্ষেত্র, শোনা আর দেখা (অডিও লাগে না): মুক্ত আর গ্লাইড করা, বা টেম্পো ধরে, গ্রিডে।
b9f699bf|### FIELD
2d48039d|সিড, ক্ষেত্রের ধরন, যে কণ্ঠ তা পড়ে আর লেভেল।
d4326bac|### সময়
e8e12993|মুক্ত (সেকেন্ডে দৈর্ঘ্য) বা টেম্পো ধরে: বার, স্টেপ, টেম্পো আর তাল।
0c6cb846|- **বার**: টেম্পো ধরে: কত বার চলবে, 1 থেকে 256।
13efc23f|- **বিট**: টেম্পো ধরে: প্রতি বারে বিট, 1 থেকে 32; 0 = প্রজেক্টের তাল।
0f0185ba|- **BPM**: টেম্পো ধরে: প্রতি মিনিটে বিট, 20 থেকে 400; project = প্রজেক্টের টেম্পো।
6706bb02|- **পরিবার**: ক্ষেত্রের ধরন: সিডের নিজের, বা ফ্র্যাক্টাল, সর্পিল, গ্রিড, ব্যতিচার, বিশৃঙ্খল, হাইব্রিড।
ee3c57d4|- **দৈর্ঘ্য**: মুক্ত: তার দৈর্ঘ্য, 1 থেকে 600 সেকেন্ড; seed's = সিডের নিজের (30 থেকে 180 সেকেন্ড)।
d32dcd46|- **লেভেল**: ফলাফলের আউটপুট লেভেল, dB-তে।
c8439ccd|- **স্টেপ**: টেম্পো ধরে: মসৃণ, বা প্রতি কোয়ার্টার, এইটথ, এইটথ ট্রিপলেট বা ষোড়শে পড়ে বাজানো।
62460b60|- **সময়**: মুক্ত: দৈর্ঘ্য পর্যন্ত চলে আর গ্লাইড করে। টেম্পো: টেম্পোতে বার পর্যন্ত চলে আর গ্রিডে পড়ে।
785e948d|- **ভয়েস**: হারমোনিক: একটি কণ্ঠ আর তার হারমোনিক। এনসেম্বল: মূল সুর, পার্শিয়াল, সাব আর দানাদার নয়েজ। বা সিডের নিজের।
d3f92695|## Biology
452f97eb|বাছাই করা ট্র্যাকের ওপর একটি শব্দ-জীব গড়ে তোলে: দানা, অনুরণিত প্রাণী আর প্রতিধ্বনির মেঘ যারা ট্র্যাকটি শোনে।
1802b539|### বৃদ্ধি
f2c53956|জীব কতটা, তার নিচে মূল কতটা, আর সিড।
137c3b76|### গতিপথ
abe9d7ee|অডিওর শুরু আর শেষে তার জোর, আর মাঝের কার্ভ।
ce7e9b78|- **শেষে**: অডিওর শেষে তার জোর, 0 থেকে 1।
37284a0c|- **শুরুতে**: অডিওর শুরুতে জীবের জোর, 0 থেকে 1।
fda72352|- **কার্ভ**: এক জোর থেকে আরেক জোরে কীভাবে যায়: 1-এর নিচে আগে, 1-এর ওপরে পরে।
07e576ee|- **ঘনত্ব**: জীব কতটা বাড়ে: দানা, প্রাণী আর প্রতিধ্বনি, 0 থেকে 1।
8af6f116|- **মূল**: জীবের নিচে মূল অডিও কতটা থাকে, 0 থেকে 1।
99d754f6|## Slicer
012c1571|বাছাই করা ট্র্যাক টুকরো করে কাটে (সমান, অ্যাটাকে, নীরবতায়, টেম্পো গ্রিডে বা হাতে), এডিট করে আর নতুন করে সাজায়। ট্র্যাক বদলায় না।
1d447e68|### কাট করুন
fb60add2|কাট কোথায় পড়ে, ভাগ, আর টুকরোগুলো কীভাবে সাজানো ও উল্টো হয়।
dfada442|### স্লাইস
0be41e4c|একবারে একটি টুকরো (ওয়েভে তাতে ট্যাপ করুন): লেভেল, মিউট, উল্টানো, ডিলিট, পুনরাবৃত্তি; সব টুকরো ফাইল হিসেবে এক্সপোর্ট।
e1923543|### জোড়া
5b68f7a0|টুকরোগুলো কীভাবে জোড়া হয়: ক্রসফেড আর তার কার্ভ, মাইক্রোফেড, ফাঁক, আর নীরব টুকরো রাখা হবে কি না।
3619f281|### জায়গা (উন্নত)
331ef3a3|টুকরোর মাঝে র‍্যান্ডম নীরবতা, আর এমন টুকরো যা পরেরটির ওপর চড়ে একসাথে বাজে।
b1dcea1d|### বদলান (উন্নত)
75a64999|কিছু টুকরোর জন্য র‍্যান্ডম পিচ (সেমিটোনে, দৈর্ঘ্য একই) আর গতি (পিচ একই)।
cfda0965|- **মুছুন**: প্রতিটি টুকরোর সব এডিট সরায় (লেভেল, মিউট, উল্টানো, ডিলিট, পুনরাবৃত্তি)।
b8145ccc|- **কাট মুছুন**: হাতে করা সব কাট সরায় (MANUAL তখন পুরো ট্র্যাক একটি টুকরো হিসেবে বাজায়)।
a3d44b61|- **ডিলিট করুন**: এই টুকরো ফলাফল আর এক্সপোর্ট থেকে বাদ পড়ে।
dd12c599|- **ভাগ করুন**: প্রতিটি টুকরো আবার এতগুলো সমান ভাগে কাটা হয় (1 = যেমন পাওয়া গেছে): আঘাত থেকে রোল আর তোতলানো।
56afec1e|- **এক্সপোর্ট**: প্রতিটি টুকরো আপনার বাছাই করা ফোল্ডারে আলাদা WAV হিসেবে ক্রমানুসারে সেভ করে, তার লেভেল আর উল্টানো সহ; অপরিবর্তিত টুকরো হুবহু থাকে।
338ee30c|- **উল্টান**: এই টুকরো সবসময় উল্টো বাজে (উল্টো-র র‍্যান্ডম ফল যা-ই হোক)।
942679ca|- **ফাঁক**: টুকরোর মাঝে বসানো নীরবতা, 0 থেকে 2000 ms (ফাঁক থাকলে ক্রসফেড হয়ে যায় ফেড ইন/আউট)।
2aee53ed|- **গ্রিড**: GRID: অডিওর শুরু থেকে, সেশনের টেম্পোতে প্রতি স্টেপে একটি টুকরো (বার বা বিটের অংশ)।
c59e93fc|- **লেভেল**: এই টুকরোর লেভেল, −48 থেকে +12 dB।
bc5de88a|- **মাইক্রোফেড**: প্রতিটি টুকরোর কিনারায় ছোট ফেড, এক্সপোর্ট করা টুকরোতেও: কড়া কাটে ক্লিক নেই (0 = হুবহু স্যাম্পল)।
948ed872|- **ন্যূনতম নীরবতা**: SILENCE: দুটি শব্দকে আলাদা করা সবচেয়ে ছোট শান্ত অংশ; এর চেয়ে ছোট বিরতি টুকরোর ভেতরে থাকে।
e44e62de|- **মোড**: কাট কোথায় পড়ে: সমান টুকরো, অ্যাটাকে, নীরবতার চারপাশে, টেম্পো গ্রিডে, বা হাতে (ওয়েভে লম্বা চাপ)।
bf1ed057|- **মিউট**: এই টুকরো তার জায়গা রাখে কিন্তু চুপ থাকে।
48f4a0f8|- **ক্রম**: ORIG ক্রম রাখে, SHUFFLE মেশায় (সিড অনুযায়ী), BACKWARD শেষ টুকরো থেকে প্রথম পর্যন্ত বাজায়।
345cbeef|- **ওভারল্যাপ**: কোনো টুকরো পরেরটির ওপর চড়ার সম্ভাবনা: পরেরটি এটি শেষ হওয়ার আগে শুরু হয় আর দুটো একসাথে বাজে।
c6297f46|- **ওভারল্যাপ দৈর্ঘ্য**: দুটি টুকরো কতক্ষণ একসাথে বাজে, 1 থেকে 4000 ms।
2ce30cf1|- **ওভারল্যাপ সীমা**: ছোট টুকরোর সর্বোচ্চ কতটা ওভারল্যাপ ঢাকতে পারে, 5% থেকে 100%, যাতে ছোট টুকরো হারিয়ে না যায়।
7d66492c|- **পিচ**: কোনো টুকরো ট্রান্সপোজ হওয়ার সম্ভাবনা (দৈর্ঘ্য একই থাকে)।
3fdfa7be|- **পিচ উঁচু**: সবচেয়ে বেশি ট্রান্সপোজ, সেমিটোনে (-24 থেকে +24)। প্রতিটি বাছাই করা টুকরো নিচু আর উঁচু সীমার মধ্যে পূর্ণ সংখ্যার সেমিটোন পায়।
1c6a124c|- **পিচ নিচু**: সবচেয়ে কম ট্রান্সপোজ, সেমিটোনে (-24 থেকে +24)।
f271adf9|- **পুনরাবৃত্তি**: এই টুকরো আরও এতবার, একটার পর একটা বাজে (যেকোনো পুনর্বিন্যাসের আগে)।
"""

    private const val MANUAL_BN_4 = """
ab4f60c7|- **উল্টো**: প্রতিটি টুকরো উল্টো বাজার সম্ভাবনা।
ea02fffc|- **সংবেদন**: ONSETS: কত ছোট অ্যাটাকও কাট করবে। কম = শুধু জোরালো আঘাত, বেশি = প্রতিটি ছোট বদল।
7f24648d|- **আকার**: ক্রসফেড কার্ভ: সমান পাওয়ার (ডিফল্ট), লিনিয়ার বা S-কার্ভ (দুটোই চলমান উপাদানের লেভেল রাখে)।
61bdcf53|- **নীরবতার দৈর্ঘ্য**: সেই নীরবতাগুলোর দৈর্ঘ্য, 1 থেকে 4000 ms।
292c0c1a|- **নীরবতার বৈচিত্র্য**: প্রতিটি নীরবতা কতটা র‍্যান্ডমভাবে ছোট হয়: 0% = সবসময় নীরবতার দৈর্ঘ্য, 100% = 0 থেকে সেটি পর্যন্ত যেকোনো।
0729dd2b|- **নীরবতা**: প্রতিটি টুকরোর পরে নীরবতার সম্ভাবনা (ফাঁক-এর বাইরে)।
3a3a8396|- **নীরব**: KEEP সব টুকরো রাখে, DROP থ্রেশহোল্ড-এর চেয়ে আস্তে টুকরো বাদ দেয়।
da251869|- **সাইজ বৈচিত্র্য**: টুকরোর দৈর্ঘ্য কতটা আলাদা: 0% = সমান, 100% = ±90% পর্যন্ত।
40506122|- **স্লাইস**: এডিট হওয়া টুকরো, কাটে তার নম্বর দিয়ে (বা ওয়েভে তাতে ট্যাপ করুন)।
346c0243|- **স্লাইস**: ট্র্যাক কতগুলো টুকরোয় কাটা হয়, 2 থেকে 512।
c46dfd58|- **গতি**: কোনো টুকরো দ্রুত বা ধীরে বাজার সম্ভাবনা (পিচ একই থাকে)।
d98957f3|- **গতির পরিমাণ**: গতি কতদূর যেতে পারে: 50% = 0.5x থেকে 2x, 100% = 0.25x থেকে 4x।
a35dff0f|- **টেম্পো**: সেশনের টেম্পো আর তাল যা গ্রিড মানে (প্রজেক্ট সেটিংয়ে বদলান)।
990271e7|- **থ্রেশহোল্ড**: যে লেভেলের নিচে টুকরো নীরব গণ্য হয়, dB RMS-এ।
8065aec6|- **ক্রসফেড**: প্রতিটি জোড়ায় সমান পাওয়ারের ক্রসফেড, 0 থেকে 200 ms (0 = কড়া কাট)।
07a8d3ab|## Merge
8014c9b7|সর্বোচ্চ সাতটি ট্র্যাক টুকরো টুকরো করে একটি নতুন শব্দে মেলায়: A হলো বাছাই করা ট্র্যাক, B থেকে G এখানে বাছা হয়। এটি কাটের ধারাবাহিকতা, কখনো যোগফল নয়।
e2ed784f|### সোর্স
09be1dec|A আর B, B-এর ভাগ, প্রতিটি কত টুকরোয় কাটা, কতগুলো খণ্ড; যোগ করুন আরও ট্র্যাক আনে।
f81b4214|### মিক্স
c617530f|একবারে একটি সোর্স (SRC): তার লেভেল, অবস্থান আর বাজার সম্ভাবনা; C থেকে G-এর জন্য ট্র্যাক, ভার আর টুকরোও।
172a4f7f|### ক্রম
cfdc2070|সোর্সগুলো কীভাবে পালা করে আসে, মেশে আর উল্টো হয়।
9f28b782|### ট্রানজিশন
0a415931|ক্রসফেড আর তার কার্ভ, ফাঁক, প্রতিটি খণ্ডের এনভেলপ, আর ফলাফল কত লম্বা।
f48940b1|- **A**: সোর্স A: বাছাই করা ট্র্যাক (বদলাতে অন্য ট্র্যাক বাছুন)।
86cded13|- **যোগ করুন**: অডিওসহ আরেকটি ট্র্যাক সোর্স হিসেবে যোগ করে (C, D… মোট সাতটি পর্যন্ত) আর মিক্স-এ দেখায়।
5d01f746|- **B**: সোর্স B: অডিওসহ অন্য ট্র্যাকগুলোর মধ্যে বদলাতে ট্যাপ করুন।
c137a9ca|- **B-এর ভাগ**: B থেকে নেওয়া খণ্ডের ভাগ: 0% = শুধু A, 100% = শুধু B।
395466f5|- **সম্ভাবনা**: এই সোর্সের প্রতিটি খণ্ড বাজার সম্ভাবনা; বাকিগুলো জায়গা রেখে চুপ থাকে।
58107a2e|- **সম্ভাবনা A**: A-এর প্রতিটি খণ্ড বাজার সম্ভাবনা; বাকিগুলো জায়গা রেখে চুপ থাকে (সিড অনুযায়ী): ভাঙা, বিরল প্যাটার্ন।
4007c862|- **সম্ভাবনা B**: B-এর প্রতিটি খণ্ড বাজার সম্ভাবনা; বাকিগুলো জায়গা রেখে চুপ থাকে (সিড অনুযায়ী)।
376138bd|- **এনভেলপ গভীরতা**: এনভেলপ কতটা গভীরে নামে: 100% নীরবতা থেকে, 50% শুধু অর্ধেক পর্যন্ত।
93d5a5f8|- **এনভেলপ**: প্রতিটি খণ্ডের দৈর্ঘ্য জুড়ে লেভেল: সমতল, ফুলে ওঠা, ক্ষয়ে যাওয়া বা খিলানাকার। প্রতিটি ট্রানজিশনকে আকার দেয়।
a9a3d8d1|- **ফাঁক**: খণ্ডগুলোর মাঝে নীরবতা, 0 থেকে 2000 ms।
1a30f469|- **লেভেল**: ফলাফলে এই সোর্সের লেভেল।
9b1e7eb2|- **লেভেল A**: ফলাফলে A-এর লেভেল (শুধু তার খণ্ডে)।
18aee86e|- **লেভেল B**: ফলাফলে B-এর লেভেল (শুধু তার খণ্ডে)।
fca61a14|- **প্যান**: এই সোর্সের খণ্ডগুলো বাঁ-ডানে কোথায় বসে (স্টেরিও ফলাফল)।
f58f2f06|- **প্যান A**: A-এর খণ্ডগুলো বাঁ-ডানে কোথায় বসে (স্টেরিও ফলাফল)।
5c2af51f|- **প্যান B**: B-এর খণ্ডগুলো বাঁ-ডানে কোথায় বসে (স্টেরিও ফলাফল)।
c734c87c|- **প্যাটার্ন**: ALT A আর B সমানভাবে পালা করে, RANDOM র‍্যান্ডমভাবে বাছে, A>B আগে A, B>A আগে B।
9505ce63|- **টুকরো**: ফলাফলে কতগুলো টুকরো, 2 থেকে 1024 (দরকারে সোর্স পুনরাবৃত্ত হয়)।
df5e9029|- **সরান**: এই সোর্সকে মার্জ থেকে বের করে (ট্র্যাকে হাত দেওয়া হয় না)।
cc227749|- **উল্টো**: প্রতিটি খণ্ড উল্টো বাজার সম্ভাবনা।
0bac5bc9|- **আকার**: খণ্ডগুলোর মাঝে ক্রসফেড কার্ভ: সমান পাওয়ার (ডিফল্ট), লিনিয়ার বা S-কার্ভ।
b439c87b|- **শাফল**: NONE প্রতিটি সোর্সের ক্রম রাখে, EACH প্রতিটি সোর্স আলাদাভাবে মেশায়, ALL সব খণ্ড একসাথে মেশায়।
aef422da|- **সাইজ বৈচিত্র্য**: প্রতিটি সোর্সের ভেতরে টুকরোর দৈর্ঘ্য কতটা আলাদা।
a9ec92d7|- **স্লাইস**: এই সোর্স কত টুকরোয় কাটা হয়।
5161ebeb|- **স্লাইস A**: A কতগুলো টুকরোয় কাটা হয়, 2 থেকে 256।
36b43c56|- **স্লাইস B**: B কতগুলো টুকরোয় কাটা হয়, 2 থেকে 256।
b3bb8332|- **সোর্স**: মিক্স কোন সোর্স দেখায়: A, B, C… পার হতে ট্যাপ করুন।
36523a24|- **সিঙ্ক**: FREE: টুকরো সংখ্যক খণ্ড। A, LONGEST, SHORTEST: সেই সোর্সের সমান লম্বা; সেখানে পৌঁছানো পর্যন্ত খণ্ড যোগ হয়।
f1e38932|- **ট্র্যাক**: এই সোর্স যে ট্র্যাক পড়ে: অডিওসহ পরের খালি ট্র্যাকের জন্য ট্যাপ করুন।
088f559b|- **ভার**: এই সোর্স কত ঘনঘন ব্যবহার হয়, A (1 − B-এর ভাগ) আর B (B-এর ভাগ)-এর মাপকাঠিতে।
fb1ad0dd|- **ক্রসফেড**: প্রতিটি জোড়ায় সমান পাওয়ারের ক্রসফেড, 0 থেকে 200 ms।
280284ab|## Twilight
81976f84|বাছাই করা ট্র্যাকের সূক্ষ্ম এডিটিং আর পুনরুদ্ধার। টাইমলাইনে বাছুন (লম্বা চেপে টানুন); প্রসেস করুন বাছাই করা অপারেশন প্রয়োগ করে।
3a932df3|### এডিট করুন
1e5d292a|সিলেকশন, ক্লিপবোর্ড, সাজানো আর পেস্ট, সবই রিজিয়নে: স্যাম্পল পর্যন্ত নিখুঁত, সঙ্গে সঙ্গে ফেরানো যায়।
78e910f4|### লেভেল
f64eaf25|গেইন, নরমালাইজ, দৈর্ঘ্য ও কার্ভসহ ফেড ইন আর ফেড আউট, এনভেলপ, DC, সফট ক্লিপ, মাপ।
59c74c70|### ডায়নামিক্স
c185f361|সিলেকশনের ওপর গেট, এক্সপ্যান্ডার, কম্প্রেসার আর ট্রু-পিক লিমিটার।
766351cd|পিচ একই রেখে টেম্পো, দৈর্ঘ্য একই রেখে পিচ, টেপ গতি, একটি দৈর্ঘ্যে মেলানো, এক BPM থেকে আরেক BPM।
b7673242|### ঠিক করুন
051f73e4|নয়েজ কমানো, গুনগুন সরানো, ক্লিক সরানো, পপ সরানো, ক্লিপিং ঠিক করা, রাম্বল, কণ্ঠ পরিষ্কার আর নীরবতা।
8ebd98d4|### বিশ্লেষণ
c4542c26|টাইমলাইন ট্র্যাক কীভাবে দেখায় (ওয়েভ, স্পেকট্রোগ্রাম, স্পেকট্রাম), মাপ আর আগে/পরের ম্যাপ।
d3a2f91f|### চ্যানেল (উন্নত)
08260f36|অদলবদল, মনো, এক পাশ, পোলারিটি, ব্যালান্স, ট্র্যাকে ভাগ, মনো আর স্টেরিও ফাইল।
aed0fcd5|### চিহ্ন (উন্নত)
186fdd67|মার্কার: যোগ, এক থেকে আরেকে যাওয়া, সরানো; অডিওতে পাওয়া অ্যাটাক আর বিট।
46a941d1|### ইতিহাস (উন্নত)
324c99dd|যে সব ধাপ ফেরানো যায়, নতুনটি আগে: যেকোনোটিতে ফিরে যান।
9ef08406|- **+ মার্কার**: প্লেহেডে একটি মার্কার।
cb2489db|- **সব**: পুরো ট্র্যাক বাছাই করে।
47192ed9|- **বিশ্লেষণ করুন**: সিলেকশনের গড় স্পেকট্রাম আর তার সবচেয়ে জোরালো ফ্রিকোয়েন্সি (স্পেকট্রাম ভিউতে দেখায়)।
0b76c88d|- **অ্যাটাক**: সিলেকশনে (বা ট্র্যাকে) পাওয়া প্রতিটি অ্যাটাকে একটি মার্কার।
76e7057a|- **B/A ম্যাপ**: টাইমলাইনের নিচে ডান কোণের ছোট আগে/পরের ম্যাপ দেখায় বা লুকায়।
c7e0871d|- **পেছনে**: এই ধাপের আগে ফেরে (এটি আর এর পরের সব ফেরানো হয়)।
2a8cf5ab|- **বিট**: অডিওর টেম্পো মাপে, বিট চিহ্নিত করে আর টেম্পো BPM → BPM-এর FROM-এ বসায়।
9c6f705d|- **চ্যানেল**: রেন্ডারিং অপারেশন আর পোলারিটি কোন চ্যানেলে কাজ করে: দুটোই, শুধু বাঁ বা শুধু ডান।
1957a6c0|- **মুছুন**: সিলেকশন সরায়।
be000995|- **এনভেলপ মুছুন**: সিলেকশন যেসব রিজিয়ন ছোঁয় তাদের ভলিউম এনভেলপ সরায়।
af93c694|- **চিহ্ন মুছুন**: সব মার্কার সরায়।
de1666da|- **কপি করুন**: সিলেকশন ক্লিপবোর্ডে রাখে (কোনো অডিও কপি হয় না: রিজিয়ন একই ফাইল দেখায়)।
1983cd56|- **ক্রপ**: পুরো ট্র্যাক থেকে শুধু সিলেকশন রাখে।
922b0430|- **কাট করুন**: সিলেকশন সরিয়ে ক্লিপবোর্ডে রাখে।
9acd70b5|- **চিহ্ন ডিলিট**: প্লেহেডের সবচেয়ে কাছের মার্কার সরায়।
08f78cfe|- **ডিলিট করুন**: সিলেকশন সরায়; রিপল থাকলে পরের অংশ ফাঁক ভরায়।
64ec1be3|- **ডুপ্লিকেট**: সিলেকশনের একটি কপি ঠিক তার পরে বসায়।
a77fa3dc|- **প্রান্ত ইন**: প্লেহেডের সবচেয়ে কাছের রিজিয়নের শুরু প্লেহেডে আনে।
b87265d6|- **প্রান্ত আউট**: প্লেহেডের সবচেয়ে কাছের রিজিয়নের শেষ প্লেহেডে আনে।
4b21179f|- **শেষ**: সিলেকশনের শেষ সেকেন্ডে: লিখুন, বা 10 ms করে সরান।
b1817674|- **ভুলে যান**: প্রোফাইল ভুলে যায়; নয়েজ কমানো তখন সবচেয়ে শান্ত অংশ থেকে তা অনুমান করে।
58d190ed|- **ঢোকান**: সিলেকশনের শুরুতে তার সমান লম্বা নীরবতা ঢোকায়।
68a72baa|- **জুড়ুন**: একটির পর আরেকটি চলা রিজিয়ন জোড়ে; বাকিগুলো একটি ফাইলে রেন্ডার হয়।
78f63a8d|- **শুধু L**: দুই পাশেই বাঁ অংশ।
d1e29a94|- **শিখুন**: সিলেকশন থেকে নয়েজ প্রোফাইল শেখে: এমন একটি বিরতি বাছুন যাতে শুধু নয়েজ আছে।
f9762bf0|- **দৈর্ঘ্য**: সিলেকশনের দৈর্ঘ্য সেকেন্ডে (শুরু একই থাকে)।
f7318fd0|- **লুপ**: সিলেকশনে লুপ মার্কার বসিয়ে লুপ চালু করে।
13f6051f|- **চিহ্ন দিন**: নীরবতা সেটিং দিয়ে পাওয়া প্রতিটি নীরবতায় একটি মার্কার।
0148eb7b|- **চিহ্ন ▶**: প্লেহেডকে পরের মার্কারে নেয়।
7de776f9|- **মেলান**: A/B মূলটিকে ফলাফলের জোরে বাজায় (ন্যায্য তুলনা), বা যেমন আছে তেমন।
802ce5bb|- **মাপুন**: সিলেকশনের পিক, ট্রু পিক, RMS, DC, লাউডনেস (LUFS) আর ক্লিপ হওয়া স্যাম্পল।
15c7e801|- **মোনো**: বাঁ আর ডানের গড়, দুই পাশে।
95147768|- **সরান**: সিলেকশন প্লেহেডে সরায়।
bc4090b1|- **স্বাভাবিক**: চ্যানেল যেমন রেকর্ড হয়েছে।
bca076d5|- **পেস্ট করুন**: সিলেকশনের শুরুতে বা প্লেহেডে পেস্ট করে; কীভাবে, তা ঠিক করে পেস্ট অপারেশন (ঢোকানো, ওভাররাইট, মিক্স)।
7e5d1c72|- **পোলারিটি**: চ্যানেল-এ বাছাই করা চ্যানেলে সিলেকশনের পোলারিটি উল্টায়।
62160bb5|- **শুধু R**: দুই পাশেই ডান অংশ।
3f436a45|- **আবার করুন**: এইমাত্র ফেরানো ধাপ আবার করে।
8c39b94b|- **রিজিয়ন**: প্লেহেডের নিচের রিজিয়ন বাছাই করে।
4f87c8c0|- **সরান**: নীরবতা সরায় (পরের অংশ এগিয়ে আসে)।
f4823e01|- **উল্টো**: সিলেকশন হুবহু উল্টো বাজায়।
903fa46b|- **রিপল**: চালু: ডিলিট বা ঢোকানো পরের অংশ সরায়। বন্ধ: বাকিটা জায়গায় থাকে।
a3679c5a|- **ছোট করুন**: প্রতিটি নীরবতা রাখার দৈর্ঘ্য পর্যন্ত ছোট করে।
5daf9a3c|- **নীরবতা**: সিলেকশন চুপ করায়; কিছুই সরে না।
b0b5ea91|- **ভাগ করুন**: প্লেহেডে রিজিয়ন কাটে।
ba6e2f67|- **চ্যানেল আলাদা করুন**: বাঁ আর ডান দুটি নতুন ট্র্যাকে বসায়।
4959ba09|- **শুরু**: সিলেকশনের শুরু সেকেন্ডে: লিখুন, বা 10 ms করে সরান।
e24d10db|- **অদলবদল**: সিলেকশনের বাঁ আর ডান অদলবদল করে।
f6b7dc8a|- **S–E**: ট্রান্সপোর্টের শুরু আর শেষ মার্কারের মাঝে বাছাই করে।
15dc9404|- **ট্রিম**: সিলেকশন যেসব রিজিয়ন ছোঁয় সেগুলো সিলেকশন পর্যন্ত ট্রিম করে।
7474c77c|- **আগের অবস্থায় ফিরুন**: শেষ ধাপ ফেরায়।
b4300238|- **ভিউ**: টাইমলাইন বাছাই করা ট্র্যাক কীভাবে দেখায়: ওয়েভফর্ম, স্পেকট্রোগ্রাম, বা সিলেকশনের স্পেকট্রাম।
4bfd20d6|- **◀ চিহ্ন**: প্লেহেডকে আগের মার্কারে নেয়।
cfbf9dd0|## Sapphire
9da32d11|এই Sapphire ট্র্যাকে কম্পোজ করুন: একটি মডুলার ইনস্ট্রুমেন্ট বা SoundFont, কি, MIDI, সিকোয়েন্সার বা ট্র্যাকার দিয়ে বাজানো; প্রসেস করুন তা রেন্ডার করে।
884b1d48|### গান
e3b71941|ট্র্যাকারের গান: তার ইনস্ট্রুমেন্ট (মডুলার প্যাচ বা SoundFont প্রিসেট), চ্যানেল, প্রতি বিটে সারি, গতি।
930ce133|### প্যাটার্ন
859dca45|ট্র্যাকারে দেখানো প্যাটার্ন, তার দৈর্ঘ্য, নতুন বা ক্লোন করা প্যাটার্ন, আর সেগুলো কোন ক্রমে বাজে।
86716541|### র‍্যাক
91179cd2|প্যাচের মডিউল। দুটি ট্যাপে জুড়ুন: একটি আউটপুট, তারপর একটি জ্বলে ওঠা ইনপুট। কন্ট্রোলের জন্য মডিউলের নামে ট্যাপ করুন।
27be08ed|### কেবল (উন্নত)
83ca60a7|প্রতিটি সংযোগ, আউটপুট থেকে ইনপুট; ✕ একটি সরায়। 'late' কেবল এক সাব-ব্লক পরে লুপ বন্ধ করে।
05f884dc|### ভয়েস
5a682abd|নোট কীভাবে কণ্ঠ হয়: মনো, লেগাটো বা পলি, ইউনিসন, ডিটিউন, স্টেরিও বিস্তার, পোর্টামেন্টো।
0f28b705|### কি
d0d57c70|কয়েকটি আঙুলে বাজান; রেকর্ড ট্রান্সপোর্ট চলার সময় বাজানো নোট রাখে।
00284ad1|### প্যাচ
c550416c|নতুন ইনস্ট্রুমেন্ট, চারটি উদাহরণ, আর সেশনে রাখা প্রিসেট।
ba44861c|- **আর্প**: চ্যানেলের আরপেজিয়েটর: বন্ধ, ওপরে, নিচে, ওপর-নিচ, ক্রম (যেমন বাজানো), র‍্যান্ডম, কর্ড। চেপে রাখা নোট আর্প রেট-এর গ্রিডে একটি প্যাটার্ন হয়ে যায়।
c2b912fe|- **আর্প গেট**: প্রতিটি আরপেজিও নোট কতক্ষণ চলে, তার স্টেপের অংশ হিসেবে।
0306e3ef|- **আর্প ল্যাচ**: চালু: কি ছেড়ে দেওয়ার পরও শেষ কর্ড বাজতে থাকে, নতুন কর্ড পর্যন্ত।
648dab0c|- **আর্প অক্টেভ**: আরপেজিও কত অক্টেভ ওঠে (1 থেকে 4)।
0ef03fe0|- **আর্প রেট**: আরপেজিয়েটরের প্রতিটি স্টেপের দৈর্ঘ্য: 1/4, 1/8, 1/16, 1/32 বা ট্রিপলেট।
9d73f9fa|- **আর্প সুইং**: প্রতি দ্বিতীয় স্টেপ অর্ধেক স্টেপ পর্যন্ত দেরি করায়।
366d499a|- **অ্যাটাক**: নোট পূর্ণ লেভেলে পৌঁছাতে কত সময় নেয়।
43aa86a7|- **বেস**: উদাহরণ: মনো বেস, করাত আর সাব একটি ল্যাডার ফিল্টার দিয়ে তার এনভেলপসহ, লেগাটো গ্লাইড।
bd3fdac7|- **বিট**: এডিট হওয়া প্যাটার্নের দৈর্ঘ্য, বিটে।
97dbb69c|- **চ্যানেল**: চ্যানেল পেজ যে চ্যানেল সেট করে (ট্র্যাকার কার্সরের চ্যানেল)।
ddff89ed|- **চ্যানেল**: ট্র্যাকারের চ্যানেল (7 থেকে 16); প্রতিটি একবারে একটি নোট বাজায়, তার নোটে লেখা ইনস্ট্রুমেন্ট দিয়ে।
ef23c5b6|- **কর্ড**: চালু: নোটের পরে কার্সর একই জায়গায় থাকে, তাই পরের নোটগুলো কর্ড হয়।
0e2e1e07|- **ক্লোন**: দেখানো প্যাটার্নের একটি কপি গানে (আর ক্রমের শেষে) যোগ করে।
6d21c644|- **কাটঅফ**: ফিল্টার কোথা থেকে কাজ শুরু করে।
abb961be|- **ডিকে**: তারপর সাসটেইন পর্যন্ত নামতে কত সময় লাগে।
164a7048|- **ডিলে**: নোটকে তার সারির ভেতরে একটু পরে সরায়।
e59e5ed2|- **ডিটিউন**: ইউনিসন কণ্ঠগুলো কতটা বেসুরো, সেন্টে (বাইরের কণ্ঠ)।
932fcb78|- **ড্রোন**: উদাহরণ: নিচু করাত, পঞ্চম আর গোলাপি নয়েজ ধীরে নড়া অনুরণিত ল্যাডার দিয়ে; একটি কি চেপে ধরুন।
67c73b4c|- **বাদ দিন**: এডিট হওয়া প্যাটার্ন সরায় (আর অ্যারেঞ্জমেন্টে তার ক্লিপও)।
0f3b2df9|- **এনভেলপ পরিমাণ**: ফিল্টার এনভেলপ কাটঅফ কত অক্টেভ খোলে (বা বন্ধ করে)।
45570afe|- **এনভেলপ**: SoundFont মডিউলের এনভেলপ: ফাইলের নিজের, বা কাস্টম (প্রতিটি নোটে অ্যাটাক, ডিকে, সাসটেইন, রিলিজ, প্রিসেটের নিজের মান থেকে)।
61e03f17|- **ফেড ইন**: রাখা অংশের শুরুতে একটি ফেড, যাতে ক্লিক না হয়।
ba288975|- **ফেড আউট**: রাখা অংশের শেষে একটি ফেড।
cb6f7547|- **ফিল্টার**: SoundFont মডিউলের ফিল্টার: বন্ধ, লো-পাস, হাই-পাস, ব্যান্ড-পাস বা নচ, কাটঅফ আর রেজোন্যান্স দিয়ে আকার দেওয়া।
8e764f2f|- **সূক্ষ্ম**: সেন্টে সূক্ষ্ম টিউনিং: বাছাই করা নোটের, বা কোনো লেয়ার বা SoundFont মডিউলের পুরো শব্দের।
c0c24c1a|- **FX 1**: চ্যানেলের প্রথম ইফেক্ট (Charon EQ, Heisenberg, Wagner, কম্প্রেসার, গেট, লিমিটার) তার ডিফল্ট সেটিংসহ; বদলাতে ট্যাপ করুন।
d12007e9|- **FX 1 MIX**: শুকনো চ্যানেল (0 %) থেকে শুধু ইফেক্ট (100 %) পর্যন্ত।
6c09df61|- **FX 2**: চ্যানেলের দ্বিতীয় ইফেক্ট, প্রথমটির পরে।
20f5b88d|- **FX 2 MIX**: শুকনো চ্যানেল (0 %) থেকে শুধু ইফেক্ট (100 %) পর্যন্ত।
9e60daed|- **FX এডিট**: নিচের স্লাইডার চ্যানেলের দুটি ইফেক্টের কোনটি বদলায়।
3a179e08|- **FX মিক্স**: শুকনো চ্যানেল (0 %) থেকে শুধু ইফেক্ট (100 %) পর্যন্ত।
30a642c8|- **গেইন**: স্যাম্পলের নিজের গেইন, dB-তে (নরমালাইজ এটি এমনভাবে সেট করে যাতে রাখা অংশের পিক 0 dB হয়)।
fd914c5f|- **গেট**: নোট তার দৈর্ঘ্যের কতটা বাজে (বাকিটা পরের নোট পর্যন্ত নীরবতা)।
c6077d26|- **গ্লাইড**: পোর্টামেন্টো: পিচ নতুন নোটে যেতে যে সময় লাগে।
7118b304|- **ইনস্ট্রুমেন্ট**: বাছাই করা নোটগুলো যে ইনস্ট্রুমেন্ট বাজায়।
e476dae5|- **কি ট্র্যাক**: কাটঅফ বাজানো কি-কে কতটা অনুসরণ করে।
f91e4373|- **লেগাটো গ্লাইড**: চালু: শুধু চেপে রাখা নোট থেকে পরেরটিতে পিছলায়। বন্ধ: প্রতিটি নোট পিছলায়।
1c8c05c2|- **দৈর্ঘ্য**: বাছাই করা নোট কতক্ষণ চলে, সারিতে।
caadb1b2|- **লেভেল**: কোনো লেয়ার বা SoundFont মডিউলের লেভেল, dB-তে।
57d8e17d|- **লুপ ফেড**: লুপের শেষ থেকে শুরুতে একটি ক্রসফেড, যাতে লুপে ক্লিক না হয়।
9e258c13|- **MIDI**: যুক্ত MIDI ডিভাইস (USB বা ব্লুটুথ): তাদের নোট বাছাই করা ইনস্ট্রুমেন্ট ট্র্যাক বাজায়।
80e77958|- **মোড**: mono: একটি নোট, প্রতিটি আবার শুরু হয়; legato: একটি নোট, চেপে রাখা নোট আবার শুরু না হয়ে পিছলায়; poly: প্রতি নোটে একটি কণ্ঠ।
75db9429|- **নতুন**: প্যাচ: খালি ট্র্যাককে ইনস্ট্রুমেন্ট বানায়, বা মূল কণ্ঠ আবার লোড করে। প্যাটার্ন: গানে একটি খালি প্যাটার্ন যোগ করে।
160477b4|- **নতুন দৈর্ঘ্য**: লেখা নোট কতক্ষণ চলে, সারিতে।
c3271ab3|- **নোট**: ট্র্যাকে রেকর্ড হওয়া নোট: ট্রান্সপোর্টের সাথে বাজে আর প্রসেস ও এক্সপোর্টে যায়; মুছতে ট্যাপ করুন।
f0cc32d7|- **অক্টেভ**: কিবোর্ডের সবচেয়ে নিচু C।
74a31536|- **প্যাড**: উদাহরণ: পলি প্যাড, প্রতি কণ্ঠে দুটি করাত, ইউনিসন 2, ধীর ফিল্টার LFO, লম্বা এনভেলপ।
d936304f|- **প্যান**: বাঁ বা ডান (SoundFont মডিউলে প্রতিটি স্যাম্পলের নিজের জায়গার সাথে যোগ হয়)।
734f5aa5|- **প্যানিক**: সব ইনস্ট্রুমেন্ট চুপ করায় (আটকে যাওয়া নোট)।
ac882857|- **প্যাটার্ন**: ট্র্যাকারে দেখানো আর এডিট করা প্যাটার্ন।
5e0ecc73|- **প্যাডেল**: কার্সরের চ্যানেলের সাসটেইন প্যাডেল: চাপা, ছাড়া, নেই। চাপা থাকলে নোটের শেষ তার অপেক্ষা করে।
75a7a64f|- **পিচ**: কি অনুসরণ করে (ROOT-এ যেমন আছে তেমন বাজে), বা প্রতিটি কি-তে নিজের পিচ। স্লাইস সবসময় নিজের পিচ রাখে।
41c0a167|- **চালান**: কি চেপে রাখা পর্যন্ত বাজা স্যাম্পল (তার রিলিজসহ), বা কি যা-ই করুক, একবার শেষ পর্যন্ত (ড্রাম, আঘাত)।
a271f1f7|- **আর্প নোটে লিখুন**: চ্যানেলের আরপেজিয়েটর যা বাজায় তা প্যাটার্নে নোট হিসেবে লেখে, আর আরপেজিয়েটর বন্ধ করে।
24c1335b|- **সম্ভাবনা**: প্রতিবার নোট বাজার সম্ভাবনা (গানের সিড দিয়ে ঠিক হয়: রেন্ডার যেমন শোনা গেছে তেমনই বাজে)।
6ebe624c|- **কোয়ান্টাইজ**: বাছাই করা নোট সারিতে বসায়।
8eb6c393|- **রেকর্ড**: চালু: ট্রান্সপোর্ট চলার সময় বাজানো নোট ট্র্যাকে থাকে (থামান সেগুলো রাখে; আগের অবস্থা সেগুলো সরায়)।
709c1141|- **রিলিজ**: কি ছাড়ার পরে নোট কতক্ষণে মিলিয়ে যায়।
b0b2c636|- **সরান**: ট্র্যাককে আবার খালি ট্র্যাক বানায় (আগের অবস্থা ইনস্ট্রুমেন্ট ফিরিয়ে আনে)।
2ac494c0|- **চ্যানেল রেন্ডার করুন**: গানের শুধু এই চ্যানেল (তার আরপেজিয়েটর আর ইফেক্টসহ) Kadavra-র জন্য একটি নতুন অডিও ট্র্যাকে রেন্ডার করে।
4cbe40db|- **রেজোন্যান্স**: ফিল্টার তার কাটঅফে কতটা বাজে।
bb290659|- **মূল সুর**: যে কি-তে স্যাম্পল নিজের পিচে বাজে (বা গান পেজে স্কেলের প্রথম নোট)।
04fc54c3|- **সারি**: দেখানো প্যাটার্নের দৈর্ঘ্য সারিতে (1 থেকে 256)।
16cd81d5|- **সারি/বিট**: সেশন টেম্পোর প্রতি বিটে সারি: 4 দিলে 4/4-এ প্রতিটি সারি একটি ষোড়শ নোট।
3cae10d6|- **প্রিসেট সেভ করুন**: এই প্যাচ তার নামে সেশনে রাখে, যেকোনো ইনস্ট্রুমেন্ট ট্র্যাকে লোড করার জন্য।
ff9e8536|- **স্কেল**: গানের স্কেল (14টি অন্তর্নির্মিত)। স্কেল লক চালু থাকলে লেখা নোট তাতেই পড়ে।
ba68328d|- **স্কেল লক**: চালু: স্কেলের বাইরে লেখা নোট স্কেলের সবচেয়ে কাছের নোটে লেখা হয় (সমান দূরত্বে নিচের দিকে)।
924320a6|- **সিকোয়েন্স**: উদাহরণ: 8 স্টেপের সুর আর ইউক্লিডীয় হাই-হ্যাট যা ট্রান্সপোর্টের সাথে বাজে (চালান চাপুন)।
090b07f9|- **গান**: এই ট্র্যাকের জন্য নোটের একটি গান বানায় (ট্র্যাকার, পিয়ানো রোল, কার্ভ, অ্যারেঞ্জমেন্ট)।
e5faf274|- **গতি**: প্রতি সারিতে টিক: স্লাইড, ভাইব্রেটো, ডিলে আর রিট্রিগার কত সূক্ষ্মভাবে নড়ে (গানে Axx এটি বদলায়)।
12ff7ec0|- **বিস্তার**: ইউনিসন কণ্ঠগুলো বাঁ-ডানে কতটা ছড়ায়।
3d833932|- **শুরু**: স্যাম্পলের কোথা থেকে নোট শুরু হয়।
fa4ade62|- **স্টেপ**: নোট লেখার পরে কার্সর কত সারি এগোয়।
2d8bd2b7|- **সাসটেইন**: কি চেপে থাকা পর্যন্ত ধরে রাখা লেভেল।
553ed9e7|- **ট্র্যাকার**: চালু: ইনস্ট্রুমেন্ট একটি ট্র্যাকার গান হয় (তার প্যাচ ইনস্ট্রুমেন্ট 01)। বন্ধ: একক প্যাচে ফেরে (আগের অবস্থা গান ফিরিয়ে আনে)।
2794c945|- **ট্রান্সপোজ**: বাছাই করা নোট সেমিটোনে সরায়; SoundFont মডিউলে পুরো প্রিসেট (±24)।
9e73d9d6|- **ইউনিসন**: প্রতি কণ্ঠে অসিলেটর, ডিটিউন করা (ডিটিউন) আর স্টেরিও জুড়ে ছড়ানো।
9fbb84dd|- **ভেলোসিটি**: স্ক্রিনের কি কতটা জোরে বাজে। লেয়ার বা SoundFont মডিউলে: ভেলোসিটি লেভেল কতটা বদলায় (0 %: সবসময় পূর্ণ)।
c4f8e026|- **ভিউ**: Sapphire-এ ভিউ অংশে কী দেখায়: টাইমলাইন বা ট্র্যাকার।
"""

    private const val MANUAL_BN_5 = """
e4bac32e|- **ভয়েস**: পলি মোডে একসাথে বাজা নোট (ইউনিসনসহ নোট × ইউনিসন সর্বোচ্চ 16)। SoundFont মডিউলে: 1 থেকে 32 (স্টেরিও স্যাম্পল দুটি নেয়)।
5861bcbb|- **ভলিউম**: ট্র্যাকের ফেডারের আগে ইনস্ট্রুমেন্টের লেভেল।
b96c2cee|- **ওয়েভ**: অসিলেটরের আকার: করাত, বর্গ (পালস উইডথসহ), ত্রিভুজ, সাইন, নয়েজ।
64c25603|- **এগারোটি ভাষা** (1.5.4): ⚙ → ভাষা — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو। পুরো স্ক্রিন আর এই ম্যানুয়াল একসঙ্গে বদলে যায়। মিক্সারে চ্যানেলগুলো ওপরের সারির নিচে আলতো করে মিলিয়ে যায়।
"""

    private const val KO_1 = """
1|프로젝트
2|새로 만들기
3|작업
4|가져오기
5|꺼내기
6|제거
7|내보내기
8|모두 내보내기
9|지금 내보내기
10|내보내기 옵션
11|내보내기 점검
12|모든 곡 내보내기
13|Kadavra로 내보내기
14|내보내기 취소
15|일반
16|매뉴얼
17|무엇을 할까
18|열기
19|닫기
20|완료
21|취소
22|저장
23|다른 이름으로 저장
24|여기에 저장
25|템플릿으로 저장
26|불러오기
27|삭제
28|복사
29|복사됨
30|붙여넣기
31|여기에 붙여넣기
32|뒤에 붙여넣기
33|커서 위치에 붙여넣기
34|재생 헤드에 붙여넣기
35|잘라내기
36|복제
37|클론
38|이름 바꾸기
39|초기화
40|지우기
41|실행 취소
42|다시 실행
43|더 보기
44|덜 보기
45|더 보기
46|간단히 보기
47|유지
48|유지하기
49|버리기
50|닫기
51|변경
52|편집
53|이동
54|위로
55|아래로
56|이동 위치
57|병합
58|분할
59|선택
60|선택 안 함
61|선택 끝내기
62|만들기
63|추가
64|추가:
65|없음
66|전체
67|둘 다
68|전부
69|예
70|아니요
71|맞추기
72|스냅
73|검색
74|제목
75|종류
76|파일
77|폴더
78|새 폴더
79|폴더 열기
80|여기에 폴더 만들기
81|날짜
82|이미지
83|이미지 선택
84|화면
85|도구
86|가로 모드
87|아일랜드
88|상태 표시줄
89|가벼운 효과
90|시작음
91|안정 출력
92|진단
93|이 기기 진단
94|이 기기 측정
95|언어
96|스크럽
97|사운드 입출력
98|노트
99|두 번 탭
100|… 표시한 노트도
101|진동
102|비브라토 제거
103|헤드
104|위/아래
105|왼쪽/오른쪽
106|샘플 폴더
107|샘플 뱅크
108|샘플 뱅크
109|앱 안에서
110|재생
111|일시정지
112|정지
113|앞으로
114|루프
115|결과
116|믹서
117|미터
118|라우팅
119|게인
120|볼륨
121|뮤트
122|뮤트 해제
123|모두 뮤트
124|모든 채널
125|초기화 (뮤트·솔로 없음)
126|마스터 볼륨
127|마스터 팬
128|건반
129|벨로시티 약
130|벨로시티 중
131|벨로시티 강
132|라이브
133|라이브 정지
134|처리
135|미리 듣기
136|준비됨
137|박자와 템포
138|박자
139|프로젝트 템포
140|템포 곡선
141|프로젝트
142|프로젝트 설정
143|프로젝트 박자
144|스케일
145|으뜸음
146|박자표
147|그리드
148|블록
149|블록
150|채널
151|채널
152|새 채널
153|빈 채널
154|오디오 채널
155|악기 (재생 헤드에 블록 추가)
156|오디오 (녹음하거나 가져오기)
157|오토메이션 (마스터용 행)
158|마스터 오토메이션
159|다른 오토메이션
160|오토메이션
161|오토메이션
162|오토메이션 행 (템포, 이펙트)
163|여기에 블록
164|아직 블록 없음
165|곡
166|새 곡
167|패턴
168|채널 클론
169|채널 삭제
170|왼쪽 채널
171|오른쪽 채널
172|모듈 추가
173|마스터에 추가
174|악기
175|이펙트
176|이펙트
177|오디오
178|레이어
179|새 레이어
180|이 레이어 제거
181|드럼 머신
182|오실레이터
183|아르페지에이터
184|모듈
185|모듈
186|이 모듈
187|모듈 복사
188|이펙트 복사
189|악기 복사
190|모두 복사
191|이펙트 붙여넣기
192|이펙트 지우기
193|켜짐: 탭하여 바이패스
194|바이패스됨: 탭하여 켜기
195|소스
196|필터
197|레벨
198|보이스
199|보이스
200|LFO 대상
201|LFO 양
202|양
203|옥타브
204|반음
205|미세
206|샘플
207|샘플
208|슬라이스
209|노멀라이즈
210|리버스
211|음정 찾기
212|피치
213|페이드 인
214|페이드 아웃
215|루프 페이드
216|건반을 누르는 동안
217|건반을 따름
218|피아노 롤
219|슬라이드
220|슬라이드 없음
221|슬라이드 연결
222|곡선
223|노트 편집
224|선택한 노트 삭제
225|선택한 노트 복사
226|그리드에 퀀타이즈
227|옥타브 위
228|옥타브 아래
229|한 옥타브 위로
230|한 옥타브 아래로
231|반음 위로
232|반음 아래로
233|벨로시티
234|길이
235|아직 작업이 없습니다.
236|아직 아무것도 없습니다.
237|이 프로젝트 열기
238|이 프로젝트 이름 바꾸기
239|곡 가져오기
240|폴더 가져오기
241|오디오 가져오기
242|ZIP 가져오기
243|ZIP 내보내기
244|뱅크 선택
245|샘플 뱅크에서
246|휴대폰에서 검색
247|프리셋
248|트래커
249|타임라인
250|모듈로
251|트랙
252|자리
253|스펙트럼
254|스펙트로그램
255|1마디
256|1박
257|2마디
258|4마디
259|8마디
260|16마디
261|2박
262|1/2마디
263|1/2박
264|1/3박
265|1/4박
266|1/4 셋잇단
267|1/8 셋잇단
268|점 1/8
269|1/16 셋잇단
270|1/16 셋잇단
271|16 (깨끗함)
272|A를 B의 음량으로
273|A 회색 · B 컬러
274|모듈러 패치
275|프리셋
276|A에서 B로
277|A: 이전
278|B: 이후
279|B에서 A로
280|WAV…
282|앞으로
283|이후
284|이후 (곡선 통과)
285|그 뒤
286|바로 뒤
287|앨범
288|알고리즘
289|모두 끔
290|ALT
291|앰비언스
292|앰프 딜레이
293|앰프 홀드
294|분석
295|분석기
296|곡선 뒤에 분석기
297|분석
298|이 레이어 아래에 다른 파형
299|다른 파형, 같은 엔벨로프
300|어떤 노트든 그릴 수 있음
301|아치
302|아르프
303|아르프 게이트
304|아르프 래치
305|아르프 옥타브
306|아르프 속도
307|아르프 스윙
308|아르페지에이터 속도
309|아티스트
310|그대로
311|지속되는 동안
312|연주한 대로
313|프리셋으로
314|녹음한 대로
315|비대칭
316|끝에서
317|최대
318|재생 헤드에서
319|시작에서
320|커서 위치
321|어택
322|어택
323|어테뉴버터
324|채널 오디오
325|오디오만
326|자동
327|자동 M
328|오토메이션 (채널
329|채널 오토메이션
330|평균
331|축
332|B 비율
333|뒤로
334|역방향
335|밸런스
336|밴드
337|밴드패스
338|뱅크
339|마디
340|마디
341|기본 보이스
342|베이스
343|박
344|박
345|이전
346|이전 (재생 헤드의 트랙)
347|이전/이후: 작업 미리 듣기
348|벨
349|아래
350|마커 사이
351|마커 사이
352|양극
353|비트
355|블렌드
356|파랑
357|블루스
358|부스트
360|BPM
361|밝게
362|밝은 공간
363|밝기
364|가져오기
365|브라운
366|버스
367|바이패스
368|케이블
369|대성당
370|실링
371|중앙
372|센트
373|채널
374|챔버
375|확률
376|확률 A
377|확률 B
378|변경됨
379|카오스
380|혼돈
381|Charon 프리셋
382|초크
383|선택
384|샘플 폴더 선택…
385|코드
386|코러스
387|반음계
388|반음계
389|클래식
390|컷 지우기
391|엔벨로프 지우기
392|스텝 지우기
393|마크 지우기
394|클릭
395|클립 레벨
396|클럭
397|클럭 분주
398|구름
399|색상
400|색상
401|색상 기준
402|코멘트
403|컴프레서
404|일정
405|컨볼루션
406|컨볼버
407|상관
408|개수
409|흐름
410|크롭
411|분쇄
412|크러셔
413|곡선
414|사용자 지정
415|컷 분산
416|클 때 자르기
417|컷오프
418|컷
420|CV 양
421|댐핑
422|어두운 공간
423|dB/oct
424|디에서
425|디케이
426|기본값
427|삭제
428|마크 삭제
429|포인트 삭제
430|포인트 삭제
431|딜레이
432|딜레이 타임
433|삭제할 프리셋
434|삭제됨
435|밀도
436|깊이
437|깊이 디케이
438|깊이 홀드
439|감지
440|디튠
441|편차
442|확산
443|디스토션
444|디더 (16비트·24비트)
445|나누기
446|분할
447|도리안
448|점음표
449|아래
450|그림
451|드라이브
452|드론
453|버리기
454|더킹
455|복제
456|복제됨:
457|다이내믹 EQ
458|다이내믹스
459|각
460|초기 반사
461|에코
462|엣지 입력
463|엣지 출력
464|엣지
465|편집됨
466|그 외
467|비어 있음
468|끝
469|끝을 재생 헤드로
470|엔진 속도만 (약 1분)
471|앙상블
472|엔벨
473|엔벨로프 양
474|엔벨로프 주기
475|엔벨로프 깊이
476|엔벨로프 위상
477|엔벨로프 모양
478|엔벨로프 대상
479|엔벨로프
480|엔벨로프
481|EQ
482|균등
483|등전력
484|유클리드
485|이벤트 기준
486|매
487|2스텝마다
488|4스텝마다 (정박)
489|8스텝마다
490|매 스텝
491|익사이터
492|지수
493|내보낼 곳
494|내보내기… (폴더 선택)
495|내보내기… (위치 선택)
496|익스트림
497|배율
498|페이드
499|폴
500|계열
501|빠르게
502|FB 드라이브
503|FB 고역
504|FB 저역
505|피드백
506|피드백 R
507|그루브
509|패드 채우기
510|필터 딜레이
511|필터 홀드
512|필터
513|클립 맞추기
514|플랫
515|뒤집기
516|플러터
518|FM 깊이
519|폴드
520|따라가기
521|팔로워
522|잊기
523|프랙탈
524|프레임
525|초당 프레임.
526|누락 프레임
527|자유
528|자유 (시간 ms)
529|프리즈
530|프리즈 (재생 헤드 고정)
531|프리즈 위치
532|프리즈:
533|주파수
534|시작
535|트랙에서
536|트랙에서:
537|시작 마디
538|프리즈됨
539|전체
540|전체 진단 — 길게 (약 12분: 발열, 속도 저하, 메모리)
541|전체 진단 — 빠르게 (약 4분)
542|FX
543|FX 편집
544|FX 믹스
545|게인 B
546|감마
547|간격
548|게이트
549|게이트 도구
550|가우스
551|글라이드
552|글리산도
553|글루:
554|그레인
555|그레인 위치
556|그레인 크기
557|그레인
558|그레인 크기
559|그래뉼러
560|그래뉼레이션
561|초록
562|성장
563|하스
564|홀
565|핸
566|강하게
567|하드 클립
568|배음
569|화성 단음계
570|배음
571|화성
572|숨김
573|고역
574|고역 디케이
575|고역 게인
576|하이 셸프
577|고역 스레숄드
578|하이패스
579|기록
580|타격
581|홀드
582|길이
583|클립 재생 방식
584|HP
585|색조
586|휴먼
587|하이브리드
588|I (느리게)
589|I + II (빠른 쉬머)
590|II (더 깊게)
591|임펄스 응답
592|입력
593|입력 곡선
594|뱅크에 있음
595|입력
596|삽입
597|인서트 (순서대로 신호가 각각을 통과)
598|간섭
599|간격
600|노트로
601|반전
602|반전
603|인버터
604|IR
605|IR 길이
606|IR 리버스
607|IR 시작
608|비어 있음
609|없음
610|길이
611|항목
612|항목
613|자체 (사운드폰트 또는 패치)
614|각 건반마다 자체
615|지터
616|합치기
617|연결
618|kbit/s
619|뱅크에 보관
620|재생 시 유지
621|선택 유지
622|최고 건반
623|최저 건반
624|키 트래킹
625|키: 자신
626|kHz
627|킷 레벨
628|니
629|래더
630|래치
631|레이어 믹스
632|레이어 피치
633|학습
634|양쪽에 왼쪽
635|레가토 글라이드
636|길이
637|레벨 A
638|레벨 B
639|레벨 기준
640|레벨
641|LFO
642|LFO 딜레이
643|LFO 깊이
644|LFO 변조
645|LFO 속도
646|LFO 모양
647|LFO 싱크
648|LFO 파형
649|클 때 올리기
650|작을 때 올리기
651|명도
652|리미터
653|선형
654|선형 깊이
655|선형 FM
656|선형
657|링크
658|듣기
659|잠금
660|로크리안
661|로그
662|로지스틱
663|보다 긴
664|가장 긴
665|룩어헤드
666|저역
667|저역 / 중역
668|저역 디케이
669|저역 게인
670|로우 셸프
671|저역 스레숄드
672|로우패스
673|LP
674|LUFS
675|레벨 분산
676|리디안
677|M 팬
678|매직
679|자석
680|전원 험
681|장조
682|장조 펜타토닉
683|새로 만들기
684|메이크업
685|말렛
686|맵
687|마크
688|마크 ▶
689|◀ 마크
690|마크
691|마스터
692|마스터 · 템포
693|마스터 · 볼륨 (믹스)
694|마스터링
695|맞추기
696|최대 길이
697|측정
698|가락 단음계
699|메탈
700|미터 · 마스터 M
701|마이크로 페이드
702|중역 / 고역
703|미드 / 사이드
704|중역 게인
705|중역 스레숄드
706|MIDI
707|최소 무음
708|단조
709|단조 펜타토닉
710|믹스
711|믹솔리디안
712|모드
713|모듈레이션 깊이
714|모듈레이션 속도
715|모드
716|모드 기본값
717|모드:
718|모드
719|모듈레이션
720|모노
721|ms
722|마스터
723|멀티밴드
724|배수
725|가장 가까운
726|새 길이
727|템플릿으로 새 프로젝트
728|다음
729|아직 케이블 없음
730|아직 클립 없음
731|이미지 없음
732|인서트 없음: 아래에서 추가하세요.
733|오디오가 있는 Kadavra 트랙이 없습니다
734|선택한 노트 없음: 트래커나 피아노 롤에서 하나를 탭하세요
735|포인트 없음: 컨트롤 자체의 값을 사용합니다.
736|문제 없음
737|아직 샘플 없음.
738|선택 없음
739|아직 사운드폰트 없음
740|아직 스펙트럼 없음
741|오디오가 있는 트랙이 없습니다
742|동영상 없음
743|노이즈
744|노이즈 프로파일
745|보통
746|노멀라이즈
747|노치
748|노트
749|노트 벤드
750|노트 표현
751|그리거나 연주한 노트가 스케일 안에 머뭄
752|없음
753|마커 사이에 아무것도 없음
754|움직임 없음
755|믹스에서 아무 소리도 나지 않음
756|내보낼 것이 없음
757|믹스할 것이 없음
758|재생할 것이 없음
759|녹음된 것이 없음
760|이제 Kadavra에 있음
761|옥타브
762|/
763|마디의
764|끔
765|끔 (무음)
766|엇박 (각 쌍의 두 번째)
767|끔: 무음
768|오프셋
769|확인
770|이전 프로젝트
771|켬
772|켬 (트래커, 피아노 롤…)
773|트랙 위
774|켬: 거꾸로
775|켬: 커서 유지
776|한 번, 끝까지
777|온셋
778|지금 열기
779|작업
780|순서
781|원본
782|원본
783|출력
784|출력 곡선
785|출력
786|출력과 센드
787|출력:
788|오버랩
789|덮어쓰기
790|겹침 길이
791|겹침 한도
792|패드
793|팬
794|팬 A
795|팬 B
796|팬 기준
797|패닉
798|패닝
799|패치
800|피크
801|페달
802|펜타
803|박당
804|연주
805|위상
806|위상 딜레이
807|프리지안
808|소리로 바꿀 그림 선택
809|그림
810|조각
811|핑
812|핑 역방향
813|핑크
814|피치 상한
815|피치 하한
816|피치 랜덤
817|플레이트
818|플럭
819|뜯는 현
820|극성
821|폴리 ·
822|위치
823|포스트
824|파워
825|프리
826|프리딜레이
827|프리딜레이
828|프리셋
829|이 세션의 프리셋
830|이전
831|이전
832|아르프를 노트로 기록
833|노트로 기록
834|확률
835|확률
836|프로파일
837|프로젝트 삭제됨
838|프로젝트 내보냄
839|프로젝트 가져옴:
840|펄스
841|펄스 폭
842|펄스 수
843|펌프
844|PWM
845|품질
846|퀀타이즈
847|퀀타이즈
848|퀀타이즈
849|퀀타이저
850|대기 중:
851|R / 사이드
852|R만
853|L / 미드
854|L / 모노
855|L만
856|랙
857|램프
858|랜덤
859|범위
860|래칫
861|속도
862|속도 모듈레이션
863|비율
864|원시 노이즈
865|읽는 중…
866|녹음
867|녹음됨
868|출력 녹음됨:
869|사각
870|정류
871|빨강
872|빨강−파랑
873|줄이기
874|리전
875|리전
876|릴리스
877|제거 (곡은 사본을 유지)
878|버스 제거
879|채널 렌더링
880|교체
881|레조
882|재생 시 초기화
883|레조
884|레조 댐핑
885|레조 비율
886|레조 울림
887|레조 튠
888|해상도
889|레조넌스
890|레조네이터
891|레조네이터 비율
892|응답
893|쉼표
894|복원
895|리트리거
896|리버스
897|리버브
898|양쪽에 오른쪽
899|울림
900|리플
901|상승
902|상승-하강
903|RMS
904|랜덤 읽기
905|롤 피치
906|롤 벨로시티
907|룸
908|룸 (디케이, 크기 등을 함께 설정)
909|회전
910|경로
911|행
912|행 / 박
913|박당 행 (피아노 롤의 그리드)
914|행/박
915|행…
916|RT60
917|실행
918|S자 곡선
919|Safo 프리셋 (루프와 길이는 유지)
920|샘플 레이트
921|뱅크의 샘플
922|새추레이션
923|여기에 다른 이름으로 저장…
924|프리셋 저장
925|톱니파
926|스케일 잠금
927|스캔
928|스크럽: 끔
929|스크럽: 켬
930|두 번째 소스 (다른 트랙)
931|시드
932|시드의
933|먼저 리전을 선택하세요
934|선택 영역
935|반음
936|Sapphire로 보내기 (새 오디오 채널)
937|센드 → B
938|센드에는 버스가 필요합니다: 위의 + 버스.
939|감도
940|감도
941|시퀀스
942|시퀀싱
943|모양
944|이 포인트부터의 모양
945|모양…
946|시프트
947|줄이기
948|가장 짧은
949|표시
950|셔플
951|사이드
952|무음 길이
953|무음 변화
954|무음
955|무음 구간
956|무음
957|사인파
958|크기
959|크기 변화
960|슬루
961|슬라이스
962|브레이크 자르기: 자르기
963|브레이크 자르기…
964|슬라이스 A
965|슬라이스 B
966|슬라이스 원본
967|기울기
968|스미어
969|부드럽게
970|약하게
971|소프트 클립
972|솔로
973|사운드
974|사운드폰트
975|뱅크의 사운드폰트
976|사운드폰트…
977|사운드
978|소스
979|공간
980|스펙트럼
981|스펙트럴
982|스펙트럴: 순간의 스펙트럼을 유지한 부드러운 패드
983|그레인: 짧은 그레인 반복, 멈춘 테이프처럼
984|음성
985|속도
986|속도 양
987|나선
988|분리 (해당 밴드만)
989|채널 분리
990|스프레이
991|스프레드
992|스프링
993|사각파
994|소스
995|표준
996|시작
997|시작을 재생 헤드로
998|스텝
999|스텝 길이
1000|스텝 시퀀서
1001|스텝
1002|스텝 /
1003|스텝 ›
1004|‹ 스텝
1005|스테레오
1006|스테레오 모드
1007|직선
1008|타격
1009|타격 레벨
1010|현
1011|스튜디오
1012|스터터
1013|서브
1014|합
1015|양쪽에 합
1016|서스테인
1017|바꾸기
1018|스웰
1019|스윙
1020|대칭
1021|싱크
1022|시스템
1023|태그 (비우면 기록 안 함)
1024|테일
1025|떼어내기
1026|테이프
1027|테이프 딜레이
1028|테이프: 자체 속도, 피치가 속도를 바꿈
1029|탭
1030|목표
1031|템플릿 저장됨:
1032|템플릿:
1033|템포
1034|템포 블록
1035|브레이크
1036|클립
1037|사운드폰트 자체
1038|곡 자체 · ↕ 드래그 또는 입력
1039|프로젝트 · ↕ 드래그 또는 입력
1040|이 엔진은 아직 사용할 수 없습니다.
1041|스레숄드
1042|스레숄드
1043|틸트
1044|음색
1045|시간
1046|횟수
1047|까지
1048|끝 마디
1049|마디로
1050|클립보드로
1051|Kadavra로
1052|재생 헤드로
1053|행으로
1054|▏로
1055|톤
1056|TPDF: 이전 내보내기에서 쓰던 방식. 거의 모든 경우에 적합.
1057|트랜지언트
1058|전환
1059|트랜스포트
1060|조옮김
1061|트레몰로
1062|삼각
1063|삼각파
1064|트리거
1065|다듬기
1066|셋잇단
1067|트루 피크
1068|튠
1069|새 트랙 두 개
1070|재생 헤드 아래
1071|유니즌
1072|위
1073|위아래
1074|유틸리티
1075|변화
1076|변화
1077|광활
1078|VCA
1079|VCO
1080|벨로
1081|벨로시티 상한
1082|벨로시티 하한
1083|비브라토
1084|동영상 · 트랙
1085|보기
1086|보라
1087|보코더
1088|보이스 모드
1089|보이스 위상
1090|모음
1091|랜덤 워크
1092|벽
1093|워프 (템포)
1094|워프: 템포를 따름
1095|파형
1096|파형
1097|웨이브테이블
1098|웻
1099|위치
1100|화이트
1101|전체
1102|온음 음계
1103|트랙 전체
1104|넓게 (소리 전체)
1105|폭
1106|윈도우
1107|오디오 포함 (어느 휴대폰에서나 열림)
1108|오디오 제외 (작음: 연 곳에서 소리를 찾음)
1109|대상
1110|최대 사용
1111|와우
1112|랩
1113|쓰기
1114|크로스페이드
1115|· 고정
1116|· 킷
1117|· 더 편집
1118|· 반전됨
1119|· 행
1120|· 스캔
1121|· ● 오토메이션 대기
1122|‹ 뒤로
1123|→ 켜진 입력
1124|→ 마커
1125|→ 마커 + 템포
1126|▶ A 이전
1127|▶ B 이후
1128|▶ 동영상 · 트랙
1129|○ 메트로놈
1130|● 메트로놈
1131|● 녹음
1132|+dB
1133|−dB
1134|마커
1135|포인트
1136|대기열
1137|센드
1138|프로젝트 폴더 허용
1139|악기가 없는 이전 채널
1140|오토메이션 모드
1141|B/A 맵
1142|아래로 휨
1143|위로 휨
1144|선택기를 열 수 없음:
1145|녹음을 기록할 수 없음:
1146|이 보고서를 복사해서 보내 주세요. 문제를 고치는 데 필요합니다. 기기에서 저절로 전송되는 것은 없습니다.
1147|결과를 적용할 수 없음:
1148|읽을 수 없음
1149|프로젝트를 열 수 없음:
1150|방향
1151|엔진 속도 (약 1분)
1152|마스터의 모든 파라미터에 행이 있음
1153|소리 나는 모든 것
1154|모듈 없음
1155|프로젝트 내보내기:
1156|FFT 크기
1157|파일
1158|전체 진단 — 길게 (약 12분)
1159|마커 사이에 오디오가 없음
1160|프로젝트 가져오기:
1161|내부 녹음 실패:
1162|Kadavra가 가득 찼습니다: 믹스용 트랙을 선택하세요
1163|키: T
1164|왼쪽
1165|오른쪽
1166|왼쪽 / 오른쪽
1167|라이브 Safo는 선택한 트랙에 오디오가 필요합니다 (또는 마이크 입력 사용)
1168|라우드니스 목표
1169|merge: 트랙 B 선택 (오디오가 있는 다른 트랙)
1170|merge: 오디오가 있는 빈 트랙이 더 없음
1171|merge: 추가할 오디오 트랙이 더 없음
1172|merge: 다른 트랙에 오디오를 넣어 B로 사용하세요
1173|merge: 소스는 최대 7개
1174|merge: 트랙 A (선택한 트랙)에 오디오가 필요합니다
1175|마이크를 초기화할 수 없음
1176|새 프로젝트:
1177|디더 없음: 이미 16비트나 24비트인 오디오에 정확; 조용한 페이드는 거칠어질 수 있음.
1178|이 세션에 프리셋이 없습니다: 프리셋 저장으로 패치를 이름과 함께 보관합니다.
1179|아직 샘플 폴더가 없습니다: 소리가 담긴 휴대폰 폴더를 선택하세요 (WAV, MP3, FLAC, OGG, M4A…).
1180|마커 사이에 오디오가 있는 트랙이 없음
1181|동영상이 있는 트랙이 없음: 먼저 동영상 파일을 가져오세요
1182|아직 없습니다. .sf2를 가져오면 모든 곡에서 여기에 남습니다.
1183|아직 없습니다. 오디오 파일을 가져오거나 트랙에서 가져오면 모든 곡에서 여기에 남습니다.
1184|불러오지 않음:
1185|노트 길이
1186|이 모듈에는 오토메이션할 것이 없음
1187|피크 홀드
1188|재생 오류:
1189|삭제를 한 번 더 누르면 이 프로젝트와 오디오가 영구히 삭제됩니다
1190|녹음 실패:
1191|곡선을 그리려면 노트를 선택하세요 (트래커 또는 피아노 롤)
1192|세션 샘플 레이트
1193|셰이프: 5 kHz 아래 노이즈 약 16 dB 감소, 12 kHz 위는 증가. 16비트 마스터용.
1194|표시
1195|사이드체인
1196|slicer: 선택한 트랙에 오디오가 필요합니다
1197|사운드 출력
1198|소스 B
1199|스펙트럼 평균
1200|분할: 재생 헤드가 선택한 트랙의 리전 위에 없음
1201|세션 샘플 레이트를 바꾸려면 재생 관련 작업(녹음, 라이브, 모니터, 처리)을 멈추세요
1202|먼저 마이크 녹음을 멈추세요
1203|먼저 녹음을 멈추세요
1204|먼저 타임라인의 리전을 탭하세요
1205|여기를 탭해 편집 중인 패턴을 배치
1206|템포 곡선 켬
1207|그 결과는 더 이상 없습니다
1208|앱 뱅크: 모든 곡에서
1209|마이크 권한이 없습니다: 녹음과 라이브 입력에 필요합니다
1210|열려 있는 프로젝트는 삭제할 수 없습니다: 먼저 다른 프로젝트를 여세요
1211|프로젝트를 완전히 삭제하지 못했습니다
1212|선택한 트랙에 오디오가 없음
1213|세션을 저장할 수 없음:
1214|세션이 가득 찼습니다: 믹스를 놓을 곳 (그 오디오는 교체됨)
1215|이 엔진은 선택한 트랙에 오디오가 필요합니다
1216|약 3분이 넘는 트랙 (스테레오): 라이브 Safo가 저장소에서 읽어 끊길 수 있음
1217|velazquez: 먼저 이미지를 선택하세요
1218|wagner: 컨볼루션용 임펄스 응답(WAV)을 가져오세요
1219|wagner: 믹스 0, 할 일 없음
1220|heisenberg: 믹스 0, 셰이프 끔, 할 일 없음
1221|charon: 바꿀 것 없음 (모든 밴드가 평탄하거나 꺼짐)
1222|실행 중인 작업을 기다리세요
1223|먼저 실행 중인 작업을 기다리세요 (또는 녹음 정지)
1224|먼저 실행 중인 작업을 기다리세요
1225|실행 중인 작업이 끝날 때까지 기다리세요
1226|워프: 클립에 맞춰 늘림 — 템포를 따르고 피치는 따로
1227|먼저 대기 중인 결과를 적용, 내보내기 또는 버리세요: 벤치마크가 처리 슬롯을 씁니다
1228|먼저 대기 중인 결과를 적용, 내보내기 또는 버리세요: 진단이 처리 슬롯을 씁니다
1229|−14 LUFS · 스트리밍
1230|−16 LUFS · 팟캐스트
1231|−23 LUFS · 방송
1232|−9 LUFS · 큰 마스터
1233|어택 → 마커
1234|자른 곳 크로스페이드
1235|클릭 제거
1236|클리핑 복원
1237|험 제거
1238|팝·충격성 노이즈 제거
1239|엔벨로프 포인트
1240|익스팬더
1241|페이드
1242|길이에 맞추기
1243|한 파일로 합치기
1244|모노 → 스테레오
1245|노이즈 게이트
1246|노이즈 제거
1247|피치 (길이 유지)
1248|DC 오프셋 제거
1249|반복
1250|럼블 필터
1251|속도와 피치 (테이프)
1252|스테레오 → 모노 파일
1253|템포 (피치 유지)
1254|음성 정리
1255|표현
1256|스트레치
"""

    private const val MANUAL_KO_1 = """
473a0aae|# Kadavra — 사용 설명서 (v{v})
f8e07987|앱이 직접 가진 모듈, 페이지, 컨트롤 설명으로 만들어졌습니다. 앱에서는 모듈 패널의 ?를 누르세요.
305fe230|## 기본 사용법
dce3f13d|- **트랙**은 위쪽에 있습니다. (+)로 추가하고 종류를 고르세요 — Kadavra(오디오와 그 모듈), Lambda(노이즈, 드론, 이미지), Sapphire(작곡). 선택한 트랙의 세션에 따라 패널에 나오는 모듈이 정해집니다.
53cd9d57|- **모듈**은 위쪽의 ‹ ›로 고릅니다. 모듈마다 페이지(탭)가 있고 주요 컨트롤이 먼저 보입니다. 그 아래 **더 보기**를 누르면 모든 페이지, 그룹, 컨트롤이 열립니다(**간단히 보기**로 닫힘, 모듈별로 기억). 패널이 화면보다 길면 스크롤됩니다. 화면을 가리는 도움말은 없습니다(0.75). 헷갈릴 때는 각 모듈 위쪽과 Sapphire 맨 위 줄에 있는 **?**를 누르면 이 설명서가 열립니다. 슬라이더를 두 번 탭하면 기본값으로 돌아가고, 드래그하는 동안에는 값이 위에 떠서 보입니다(손가락을 슬라이더에서 떼어 더 세밀하게 움직이면 "미세"라고 표시).
10610aa1|- **파형**(0.77)은 오디오를 편집하는 곳입니다. **탭**: 재생 위치가 그곳으로 이동. **드래그**: 한 손가락은 이동, 두 손가락은 확대/축소. **영역 길게 누르기**: 영역이 선택됩니다 — **가장자리**를 끌어 다듬고, 둥근 **페이드 핸들**(위쪽 모서리)로 페이드를 정하거나, 본체를 **길게 눌러 끌어** 옮깁니다. 가장자리는 다른 가장자리, 재생 위치, 마커에 붙습니다. 다른 곳에서 **길게 눌러 끌기**: 시간 선택이 되며, 그 **가장자리**도 끌 수 있습니다. 가장자리나 페이드를 끌 때 손가락을 줄 위나 아래로 벗어나게 하면 더 세밀해집니다(스냅 없음). 파형 위의 버튼은 선택한 것에 따라 바뀝니다 — 영역(분할, 복제, 반전, 게인, 삭제…), 시간 선택(페이드 인, 페이드 아웃, 무음, 잘라내기(선택만 남김), 다듬기, 복사, 잘라내기, 붙여넣기, 삭제, 루프, 노멀라이즈. Twilight 전체는 별도 모듈) — 그리고 **⋯**는 모든 버튼을 보여 줍니다. 실행 취소 ↶와 다시 실행 ↷은 항상 있습니다. 스크럽은 ⚙에서 켜고 끕니다.
0ea89635|- **Sapphire에서는**(0.78) **실행 취소** ↶와 **다시 실행** ↷이 항상 맨 위 줄에 있습니다: 트래커, 피아노 롤, 채널, 마스터 어디서나. 채널 화면 아래에는 **건반**이 있습니다(**⌨ 건반**으로 열고 접음, 상태 기억). 여러 손가락으로 화음을 치고, 손가락을 미끄러뜨리면 지나가는 건반을 하나씩 칩니다. −와 +로 옥타브를, Vel로 세기를 바꿉니다. 소리는 채널의 악기, 이펙트, 마스터를 거치므로 바꾼 것이 바로 들립니다. 피아노 롤에서 선택한 음표 하나에는 자체 길이 점이 있고, 여러 개일 때는 선택 영역 오른쪽 아래의 점 하나가 공통 길이(또는 "혼합")를 보여 주며 모두 함께 바꿉니다. 오른쪽 위의 고리는 비율대로 늘이고 줄입니다.
af654300|- **재생**(0.81): 트랜스포트 옆 버튼이 재생 방식을 알려 줍니다 — **→ 앞으로**는 끝을 지나도 멈출 때까지 계속하고, **↺ 루프**는 내용(또는 끝 마커)이 끝나면 재생을 시작한 곳으로 돌아갑니다. ⟳는 여전히 마커 사이를 반복합니다.
06dedf82|- **트래커 헤더**(0.81)에는 **S**(솔로: 솔로인 채널만 소리남)와 **M**(음소거)이 있습니다 — 0.86부터는 밝은 반투명 유리 원형 버튼 두 개로, 켜면 각자의 색으로 빛납니다. 가로 배치에서는 스코프가 헤더 아래쪽 절반을 채웁니다. 채널 화면에서는 S가 M 옆에 있습니다. 피아노 롤에서는 선택 상자 안 어디를 끌어도 선택한 음표가 모두 움직입니다.
b75fb84b|- **마스터 열**(0.84)은 트래커의 첫 번째 열입니다 — 왼쪽(세로) 또는 위쪽(가로)에 채널과 같은 폭으로 이름과 스코프가 있고, 헤더를 탭하면 마스터 화면이 열립니다. 채널이 아니므로 옮기거나 지울 수 없고, 그 위로 끌어 놓은 채널은 바로 뒤에 들어갑니다.
f147978e|- **마스터 오토메이션은 블록으로**(0.85): 마스터 자체 열에는 볼륨 블록, 즉 믹스(0.86)가 들어갑니다. 빈 곳을 탭하면: + 여기에 블록(4박, 그 위치의 레벨로), 또는 템포나 이펙트를 위한 + 오토메이션 줄(채널처럼 옆에 줄 AUTO M로). 블록을 탭하면 선택, 한 번 더 탭하면 그리기, 끌면 이동, 길게 누르면 편집·길이·삭제. 한 줄의 블록은 겹치지 않으며, 블록 밖에서는 곡선이 값을 유지합니다. 예전 마스터 곡선이 있는 곡은 곡선마다 그 점들을 덮는 블록 하나를 받습니다(소리는 같음).
d617af01|- **새 곡은 채널 없이 시작합니다**(0.87): 트래커의 **+**가 곡에 필요한 것을 하나씩 추가합니다 — 블록(새 악기 채널의 재생 위치에), 오디오(새 오디오 채널), 빈 채널, 마스터의 믹스 블록, 마스터 오토메이션 줄. 헤더에는 짧은 이름이 나옵니다: 채널 자체 이름, 또는 번호와 연주하는 것.
88450121|- **마스터는 채널처럼 동작합니다**(0.87): 빈 곳을 탭하면 같은 작은 메뉴가 나옵니다 — + 블록(열에서는 믹스, 줄에서는 그 줄의 블록), + 오토메이션(템포, 이펙트), 붙여넣기. 길게 누르고 움직이면 채널의 블록과 함께 표시됩니다(함께 이동·복사·삭제). 선택한 블록 끝에는 길이 점이 있습니다.
2c5593c9|- **보기**(0.87): 더 보기… → 보기: 재생 바늘을 따라가거나(곡이 재생 중일 때만, 격자에 손가락을 대면 잠시 멈춤) 둔 자리에 그대로 있습니다. 블록이나 선택을 탭하거나 편집해도 트래커와 피아노 롤 어디서든 보기가 움직이지 않습니다. 가장자리 근처의 이름은 글자 한 줄 세로로 끊기지 않고, 흐려지는 가장자리 밑으로 이어집니다.
2c942752|- **채널 열은 모두 블록의 자리**(0.85): 오른쪽의 좁은 볼륨 띠는 없어졌습니다. 채널 볼륨은 다른 것처럼 오토메이션합니다: + 오토메이션 → 믹스 → 볼륨, 별도 줄에서.
9c0723b4|- **뒤에 추가 / 앞에 추가**(0.85): 채널 메뉴(헤더를 길게 누르거나 채널 화면의 ≡)에서 바로 뒤(오른쪽, 가로 배치에서는 아래)나 바로 앞에 빈 채널을 추가합니다.
9e8a5ed6|- **음표 옵션**(0.85): 복사, 삭제, 스냅, 더 보기…는 음표를 길게 누를 때, 또는 두 개 이상의 음표 묶음에 나타납니다 — 음표를 그리거나 탭할 때는 나오지 않습니다. 묶음의 늘이기 고리와 길이 점을 피해 떠 있습니다.
90cf1f6a|- **블록 표시**(0.84): 트래커 격자를 길게 누른 채 손가락을 움직이면 지나간 블록이 함께 표시되고(이미 선택한 블록도 합류) 밝은 상자로 둘러싸입니다. 그 상자 안 어디를 끌어도 시간 방향과 채널 사이로 모두 함께 움직입니다(오토메이션 블록은 자기 줄 유지). 버튼(0.86): **복사**(놓인 그대로), **삭제**, **완료**. 그 뒤 빈 곳의 빠른 메뉴에 **붙여넣기**가 생깁니다: 첫 블록은 그 자리에, 가장 아래 채널은 그 채널에, 나머지는 원래 배치대로. 빈 곳을 탭하면 풀리고, 블록을 탭하면 그 블록만 선택됩니다. 움직이지 않고 길게 눌렀다 떼면 블록은 여전히 메뉴를, 빈 곳은 빠른 메뉴를 엽니다.
4ddf678e|- **재생 중 그리기**(0.84): 곡이 재생되는 동안 피아노 롤에서 그리거나 옮긴 음표는 소리가 나지 않습니다(바늘이 닿을 때 소리남). 멈춘 상태에서는 음표를 위아래로 끌 때마다 안내음이 하나씩 납니다. **↺ 루프**는 마지막 블록이 끝나자마자 돌아가며, 그 뒤 무음에서 재생을 시작하면 그 무음을 먼저 한 번 재생합니다.
5a8b65d0|- **Sapphire 채널**은 처음에 비어 있습니다. 트래커에서 채널 헤더를 탭해 화면을 열고 **+ 추가**로 모듈을 넣으세요: 악기(Kadavra Console, 오실레이터, FM 신스, 퉁기는 현, 샘플러, SoundFont, 드럼 머신, 모듈러 패치), 아르페지에이터, 이펙트. 각 모듈은 위에서 아래로 제자리에서 소리에 더해지며, 아무것도 대체되지 않습니다. 이펙트는 앞에 있는 것에만 걸리므로 오실레이터 → Wagner → 오실레이터에서 두 번째 오실레이터는 원음 그대로입니다. 상자를 끌어 순서를 바꾸고, ≡로 복사(+ 추가로 어느 채널에나 붙여넣기), 복제, 제거합니다.
89461f34|- **Kadavra Console**(0.63): + 추가 → Kadavra Console — 앱 자체 사운드 뱅크로, 게임기 같은 32 kHz의 둥글고 부드러운 소리입니다: 계열별 General MIDI 악기 128개(피아노, 크로매틱 타악기, 오르간, 기타, 베이스, 현악기, 앙상블, 금관, 리드, 파이프, 신스 리드, 패드와 이펙트, 민속 악기, 타악기, 효과음), Kadavra 보이스(Upright Piano, Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Spiccato Strings, Breathy Flute, Aero Pad, Sky Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle, Console Chirp), General MIDI 드럼 배치의 킷 세 개(Console, 브러시·크로스 스틱·수르두가 있는 Bossa, 물방울과 유리 소리의 Aero). SoundFont 모듈처럼 연주되며(엔벨로프, 음색, 레벨) 뱅크의 SoundFont 목록에도 있습니다. 출처: 피아노는 Alexander Holm의 Salamander Grand Piano V3(CC-BY 3.0), 현악기·금관·목관·업라이트 피아노는 Versilian Studios의 VSCO 2 Community Edition(CC0), 건반 타악기·하프·하프시코드·색소폰·칼림바·타악기는 VCSL(CC0), 나머지는 Kadavra가 합성했습니다.
c93b8052|- **Console Bank 2**(0.82): 악기가 터치에 반응합니다. 피아노는 네 단계의 셈여림을 녹음했고, 때리거나 퉁기는 악기는 약하게 치면 더 부드럽고 어두운 어택을, 녹음된 악기는 약한 테이크와 강한 테이크를 가집니다. 살살 치면 음량만이 아니라 소리 자체가 달라집니다. 현악기, 금관, 목관은 이제 녹음입니다. 전화벨은 누르고 있는 동안 울리며, 예전 소리는 Console Chirp입니다. 최대 벨로시티에서는 다른 모든 악기가 이전과 같이 소리 나고, 첫 번째 뱅크로 만든 곡은 그 뱅크를 유지합니다.
8fdfb3d1|- **오토메이션 채널**(0.64): 트래커에서 + 오토메이션(빈 곳 탭)을 고르면 채널 옆에 채널 폭의 오토메이션 채널이 생겨 파라미터 하나를 담당합니다. 헤더에는 AUTO와 움직이는 대상이 표시되고, 반투명 선이 파라미터의 기본값을 나타냅니다. 블록에는 곡선이 보이며, 편집으로 열어 그립니다: **✎ 그리기**가 켜져 있으면 손가락으로 지나간 대로 곡선이 생기고 점과 점이 직선으로 이어집니다(손가락을 따라가는 지그재그, 계단 없음, 지나간 부분은 교체). 두 손가락으로 이동과 확대/축소, **✋ 이동**은 예전처럼 한 손가락 스크롤. 탭하면 점 추가, 끌면 점 이동, 길게 누르면 모양 변경(계단, 직선, 곡선). 기본값은 가로지르는 반투명 선으로 보입니다. 0.83부터 딜레이나 리버브의 오토메이션 설정은 재생 처리 안이 아니라 옆에서 계산되므로 움직이는 레인 때문에 클릭 잡음이 생기지 않습니다. 렌더링 때는 여전히 제자리에 적용되며 매번 같습니다.
2299af3f|- **가로 트래커**(0.66, 1.2.0부터 일반에): 일반(바의 ⚙) → TRACKER **⇅ 세로** / **⇆ 가로** — 시간은 왼쪽에서 오른쪽, 채널은 행, 헤더는 왼쪽, 마디 번호는 위, 오토메이션 채널은 자기 채널 아래 행. 음표와 곡선은 위로 올라갑니다. 방향만 바뀌고 모두 똑같이 동작하며, 선택은 기억됩니다.
5cf17098|- **시작음**(0.67–0.75): 앱이 열리고 로딩이 끝나면 Kadavra의 소리가 나며 로고가 1초도 안 되어 살아납니다 — 통통하고 반짝이는 점들이 소리의 타격에 맞춰 사방에서 모여들고, 저마다 살아 움직이며 왼쪽 위 주변을 점점 빠르게 돌다가, 살짝 튕기며 로고로 모이고 빛이 사라지는 그곳에서 로고가 태어납니다. 뒤 화면은 흐림에서 선명해집니다. 타이밍은 화면 회전이 아니라 소리 자체가 정합니다. 설명서의 **시작음** 버튼으로 끄거나 켭니다. 로고의 점은 은은한 진주빛이며 그림자가 없습니다(0.74).
a7d84768|- **사운드 뱅크**: 가져온 SoundFont와 샘플은 모든 곡에서 쓰도록 앱에 남습니다(+ 추가 → SoundFont 또는 샘플러에 가져오기와 함께 목록 표시). SoundFont 모듈은 프리셋을 크게 보여 주고(‹ ›, 검색되는 프리셋…) 자체 엔벨로프, 음색, 레벨을 가집니다. "뱅크에 보관"은 모듈을 설정째 보관합니다. 곡은 사용하는 것을 복사해 둡니다.
debb07de|- **다른 악기 형식**(0.61): SoundFont 목록의 가져오기…는 .sf2, **.sf3**(압축 샘플 디코딩), 또는 샘플이 든 **SFZ**나 **DecentSampler** 악기의 **.zip**(또는 .dslibrary)을 받습니다 — 각각 뱅크 안 SoundFont 하나의 프리셋이 됩니다. 건반과 벨로시티 영역, 루트 키, 튜닝, 볼륨, 팬, 루프, 볼륨 엔벨로프는 유지됩니다(필터, 모듈레이션, 릴리스 트리거, 키스위치는 제외, 라운드 로빈은 첫 번째만).
6df584d1|- **샘플러**: + 추가 → 샘플러는 뱅크의 샘플, 아무 오디오 파일(WAV, MP3, FLAC, OGG…), 또는 재생 위치의 트랙을 가져옵니다. SAMPLE에서 S와 E를 끌어 쓸 부분을 정하고 L로 루프. 노멀라이즈, 음정 찾기(ROOT 맞춤), 반전, 페이드, 슬라이스(트랜지언트마다 또는 균등하게, 건반마다 하나), 한 번 재생 또는 누르는 동안, 자체 음높이 또는 건반 음높이.
3f572e80|- **드럼 머신**: + 추가 → 드럼 머신. PADS: 패드 16개(탭하면 듣고 편집), 각각 합성 드럼(킥, 스네어, 클랩, 하이햇, 탐, 림, 카우벨, 심벌, 클라베, 잽, 노이즈, 물방울, 셰이커) 또는 샘플(뱅크, 트랙, 아무 오디오 파일)이며 튠, 디케이, 레벨, 팬이 있습니다. PAD: 음색, 스냅, 드라이브, 초크 그룹(닫힌 하이햇이 열린 하이햇을 끊음), 반전, 샘플 시작과 끝. KIT: Boom, Punch, Synthwave, Bossa(펠트 킥, 크로스 스틱, 브러시, 셰이커, 수르두, 아고고, 트라이앵글, 판데이루, 약간의 스윙), Aero(둥근 킥, 스냅, 물방울, 거품, 유리, 차임, 반짝임), Crushed, Lo-fi, Trap, Techno. STEPS: 채널 블록 위의 패드 격자(+ 1마디로 생성). 스텝을 탭해 켜고 끄고, 길게 눌러 편집 — 벨로시티, 확률, 래칫(스텝 안에서 타격 반복, 음높이와 벨로시티가 변함), 격자(1/8, 1/16, 1/32, 셋잇단), 스윙, 패드 채우기(모든 스텝, 뒷박, 정박…). 스텝은 평범한 음표라 트래커와 피아노 롤에도 보입니다. 스텝은 패드를 **거꾸로** 재생할 수 있습니다(REVERSE, 패드보다 한 옥타브와 3도 위 건반 52–67이 거꾸로 재생).
2278eb03|- **브레이크**: KIT → 브레이크 자르기… — 루프(뱅크, 재생 위치의 트랙, 아무 오디오 파일)를 타격마다 또는 8개나 16개로 균등하게 잘라 패드에 놓고(서로 끊음), 곡 템포에서 1, 2, 4마디가 되도록 맞춘 뒤, 원래 순서를 새 블록에 적어 둡니다. 바로 재배열, 연타, 반전할 수 있습니다.
83a59278|- **Stutter**(+ 추가 → 브레이크와 거친 소리): 비트 리피트 — 매 박, 2박, 마디…마다 WHERE에서 HOW LONG 동안 GRID(1/4~1/64, 셋잇단)의 한 조각을 잡아 반복하며, 반복할 때마다 FADE와 PITCH가 더해지고, 원하면 거꾸로, CHANCE는 매번 같은 방식으로 정해집니다. **Crusher**: 모양(소프트, 하드, 폴드, 정류)으로의 드라이브, 샘플레이트, 비트, 음색, 출력. 둘 다 트랙, 버스, 마스터에서도 곡의 박자에 맞춰 동작합니다.
56ed95eb|- **Synthwave**(0.62): + 추가 → **FM 신스**(오퍼레이터 두 개: RATIO, DEPTH, DEPTH DECAY, DEPTH HOLD, FEEDBACK — 전자 피아노, 벨, 베이스), 최대 7개 유니즌 보이스의 오실레이터(슈퍼소우), 이펙트 **Chorus**(모드 I, II, I+II 또는 자유)와 **Pump**(박, 1/8, 1/2, 마디마다 레벨이 내려갔다가 곡선을 따라 돌아옴: 곡에 맞춘 사이드체인 펌핑).
76ff0a08|- **더 깊은 모듈, 프리셋 없음**(0.65): 소리는 고르는 것이 아니라 만드는 것 — + 추가는 모듈만 제공합니다. **퉁기는 현**(Karplus–Strong): BRIGHTNESS(펠트에서 피크까지), RING(가운데 도에서 사라지기까지의 초, 낮은 음일수록 길게 울림), POSITION(브리지 근처는 가늘게, 가운데는 둥글게). 다른 모듈과 같은 엔벨로프, 필터, LFO, 모듈레이션 포함 — 기타, 하프, 고토, 베이스, 퉁기는 벨. 모든 오실레이터, FM, 현 모듈에는 **FORMANT** 필터 모드(모음 공명 세 개: 컷오프 슬라이더가 VOWEL, u o a e i가 되며 필터 엔벨로프, LFO, 모듈레이션으로 움직임 — 말하는 베이스, 합창, 모음 스윕)와 **DRIVE**(필터 뒤 새츄레이션)가 있습니다.
b02c1284|- **페이지별 설정**(1.5.3): 먼저 스튜디오 자체 설정, 그다음 화면, 언어(English, Português, Español, 日本語), 사운드, 진단. 값이 여러 개인 버튼은 작은 목록을 엽니다.
b156528d|- **안정적인 재생**(1.5.2): 출력은 이 폰에 필요한 버퍼로 시작하고 그것을 기억하므로 재생과 재개 때 클릭 잡음이 없습니다. 마스터 리미터가 피크를 미리 낮춰 클리핑이 없고, 정지하면 미터가 0으로 떨어집니다. 그래도 클릭이 나는 폰은: 톱니바퀴 → **안정적 출력**.
a2492671|- **가장자리까지**(1.5.1): 가로 화면에서 창이 화면 전체를 쓰고 버튼 줄이 절대 밀리지 않습니다(좁은 화면에서는 조금 작게 그림). Kadavra와 Lambda에서는 각 자리마다 자기 시간이 있고 M이 없습니다. Sapphire 채널에서는 악기나 아르페지에이터가 열려 있는 동안 건반이 보입니다.
510906e3|- **정리된 창**(1.5.0): 가로 화면에서 상태 표시가 로고 옆에, 믹서가 오른쪽에 전체 높이로 있습니다. 트랙에 오디오가 들어오면 Kadavra의 가져오기가 꺼내기로 바뀝니다. Sapphire에서 채널은 한 줄짜리 간결한 행(메뉴, 이름, 스코프, 닫기)으로 열리며, 볼륨과 팬은 믹서에 있고 마스터 행은 믹서 맨 위에 있습니다. 트래커가 왼쪽에서 오른쪽일 때 격자 버튼은 모서리에 있습니다. 마스터에는 리미터가 있어 큰 믹스는 클리핑 대신 낮춰집니다.
b7b672c3|- **가로 창**(1.4.0): 가로 화면에서 앱은 하나의 창입니다 — 믹서는 오른쪽에 옆으로, 채널 건반은 아래에. 예전 열은 ⚙ → 아일랜드. ⚙ → 언어: Português, Español. 슬라이드: 점은 글라이드가 도착하는 곳(옆과 위아래), 두 손가락 옆으로: 비브라토의 어택.
99d5d6ca|- **슬라이드**(1.3.0): 피아노 롤에서 음표에 슬라이드를 걸고 ∿로 모양을 만듭니다 — 슬라이드나 그 점을 끌고, 핀치로 비브라토, 두 번째 음표를 길게 눌러 연결. 빠르게 두 번 탭하면 음표 삭제(일반 → 음표). 전체 화면: ⚙ → 상태 표시줄.
5e3e23f4|- **한 번에 모듈 하나**(1.2.0): Sapphire 채널에서 모듈 이름을 탭하면 스튜디오 전체 위로 열리고, 헤더의 ˅(1.3.0)로 나머지가 돌아옵니다. LFO 1은 ENVELOPE 아래, LFO 2는 FILTER 아래. 음표를 탭하면 그 버튼이, 빈 곳을 길게 누르면 붙여넣을 위치가 표시됩니다. 오토메이션은 ✎를 켜고 그립니다. **가로 화면**은 ⚙에 있습니다.
955e26ec|- **독립된 스튜디오**(1.1.0): 스튜디오마다 따로 재생하고 내보냅니다. 모든 스튜디오의 **⚙**: 내보내기, 스크럽, 앱 설정, 진단. **처리**는 결과를 제자리에 넣고, **미리 듣기**는 재생합니다. **할 일**은 ? 뒤에 있습니다. Sapphire에서 열린 채널의 건반은 믹서 자리인 아래쪽에 있습니다.
071af147|- **Kadavra 1.0**(1.0.0): 첫 완성 버전 — 위의 모든 것을 한데 모았습니다.
f5336e78|- **이펙트**(0.99.5): **다이내믹 EQ**(+ 추가 → EQ), **테이프 딜레이**와 **Convolver**(+ 추가 → 공간), 그리고 Wagner의 룸 Studio, Spring, Vast. Convolver는 가장 무거운 이펙트이니 느린 폰에서는 LENGTH를 짧게 하세요.
5210faa2|- **더 많은 소리**(0.99.4): 새 악기 프리셋 12개(레이어 악기의 ‹ ›), 드럼 킷 Lo-fi, Trap, Techno, 그리고 SoundFont의 VARIATION(음표마다 조금씩 달라 반복 음이 실제 연주처럼 들림).
5ea2835e|- **믹싱 도구**(0.99.3): + 추가 → 레벨에 **멀티밴드**, **디에서**, **트랜지언트**. 채널의 **컴프레서**나 **게이트**는 다른 채널을 들을 수 있습니다: 상자의 **키: 자체**를 탭해 선택(킥이 베이스를 낮추도록). 피아노 롤에서 ⋯ → **편집 더 보기…**: 퀀타이즈(전부 또는 절반), 스윙, 휴머나이즈, 크레셴도, 벨로시티, 역행, 전위, 스트럼.
662170e1|- **건반과 TalkBack**(0.99.2): TalkBack을 쓰면 손가락이 채널 건반의 키를 찾을 때마다 이름을 읽어 주고, 두 번 탭하면 연주합니다.
76b312c2|- **낮은 지연**(0.99.1): 연주한 소리가 더 빨리 들립니다 — 출력 버퍼가 폰이 허용하는 만큼 작습니다. 재생 중 클릭이 나면 **안정적 출력**(설명서 버튼)을 켜세요: 버퍼가 커지고 지연이 조금 늘어납니다.
24a56641|- **.kdv 파일로 곡 저장**(0.99): Sapphire → **프로젝트**는 각 곡을 **Documents/Kadavra/Projects**에 .kdv로 보관합니다(한 번 허용): 폴더, 저장, 열기, 이름 바꾸기, 색, 이동, 복제, 삭제, 곡이나 폴더째 **가져오기**, 일부 또는 전부 **내보내기**(오디오 포함 또는 제외). 열면 앱, 샘플 폴더, 폰에서 필요한 소리를 찾습니다. **샘플 폴더**(일반 → 샘플 뱅크…): 소리가 든 폰의 폴더를 원하는 만큼.
716f0eec|- **마이크와 루프**(0.98): 녹음 옆 **마이크** 아이콘은 선택한 자리에 녹음하고, 바의 **신호** 아이콘으로 모니터링합니다. **루프**는 마지막 마디가 끝나면 처음으로 돌아갑니다.
9a34b39e|- **필드 영상**(0.97, Lambda): 내보내기… → **필드 영상**은 필드의 MP4를 만듭니다 — 움직이는 필드, 소리가 읽는 점, 그리고 그 소리.
fc160249|- **Console Bank 3**(0.96): Kadavra Console에 자체 계열 여섯 개가 더해졌습니다 — **Experimental**, **Breakcore**, **Hyperpop**, **Dreamcore**, **게임기 시절**, **노스탤지어** — 그리고 **Breakcore**, **Hyperpop**, **Chip**, **Lo-fi** 킷. 이전에 만든 곡은 만들 때의 뱅크를 유지합니다.
28ad6150|- **내보내기 시트, 마스터 밸런스**(0.95): Kadavra와 Lambda의 **내보내기…**는 무엇을, 어디로(폰, Sapphire, 샘플 뱅크), 범위, 품질을 묻고 **지금 내보내기**로 실행합니다. M에서 **M PAN**은 스튜디오 믹스의 좌우 균형을 맞춥니다(Sapphire는 믹서의 MASTER PAN). 일반 → **채널 헤더**: 트래커 헤더에 게인, 팬, 볼륨 표시.
933dfba1|- **Wavetable**과 **Granular**(0.94): + 추가 → **Wavetable** — 최대 여덟 프레임, 각각 손가락으로 그린 한 주기 또는 배음 막대(가산 합성). **POSITION**이 프레임 사이를 모핑합니다(MOD → 펄스 폭으로 움직임). 모양…, 부드럽게, 그리기 ↔ 배음, + 프레임. + 추가 → **Granular** — 샘플을 알갱이로: GRAIN POS(파형 위의 선), GRAIN SIZE, DENSITY, SPRAY, SCAN(0이면 멈춤), PITCH RAND, WIDTH. MOD → 샘플 시작이 알갱이 위치를 움직입니다.
cbe00748|- **Field**와 **Biology**(0.93, Lambda): Field는 시드를 수학적 장으로 바꿔 패널에 보여 주고 **하모닉** 또는 **앙상블** 음성으로 들려줍니다 — **자유**(길이 내내 미끄러짐) 또는 **템포에 맞춤**(BARS, 그리고 격자에서 읽고 치는 STEP). Biology는 선택한 트랙 위에 소리 생명체를 키웁니다: 트랙을 듣는 알갱이, 공명하는 생물, 메아리가 CURVE를 따라 AT START의 세기에서 AT END의 세기로.
7df51e75|- **프로젝트**(0.92): Sapphire의 곡은 폰의 폴더(Kadavra/Projects)에 있습니다: **저장**(그 폴더에, 바뀔 때마다 몇 초 뒤 자동 저장도), **새 곡으로 저장…**, **열기**, **이름 바꾸기**(폴더도), **색**, **+ 새 곡**. 오디오 클립은 최대 20분이며, 2분이 넘으면 재생하면서 저장소에서 읽습니다.
f68650c0|- **Sapphire 믹서**(0.91): Sapphire가 열려 있는 동안 아래쪽에 최대 64채널 — 각자 레벨로 빛나며 **M**과 **S**가 있고, 한 번에 일곱 개가 보이며 나머지는 마스터 밑으로 밀려납니다. 스트립을 길게 누르면 **모두 음소거** 또는 **재설정**. 오른쪽 열은 선택한 채널(M을 고르면 마스터)의 볼륨이며, **게인 · 팬 · 볼륨**으로 슬라이더를 엽니다. 스튜디오는 헤더 아래 버튼(KADAVRA, SAPPHIRE, LAMBDA)으로 바꿉니다.
8b0f0a2c|- **세 개의 스튜디오**(0.90): 헤더는 고정 — Kadavra, Sapphire, Lambda — 이고, 탭하면 두고 온 상태로 열립니다. 각자 일곱 자리가 있습니다: 믹서의 **1–7**(탭하면 자리가 열리고, 빈 자리는 더 어두움)과 자체 마스터가 있는 스튜디오 믹스 **M**. Kadavra와 Lambda의 **내보내기…**는 이 오디오, 믹스, 또는 모든 오디오를 폰, Sapphire(새 오디오 채널), 샘플 뱅크로 보냅니다. 프로젝트는 Sapphire가 보관합니다.
5fd0dd58|- **일반**(0.89): 트래커 옆 ⚙ — 곡의 템포, 박자, 박당 행 수, 스케일. **내보내기…**(곡 믹스, 채널별, 또는 MIDI, 마디 범위, 폰 폴더나 Kadavra나 샘플 뱅크로, WAV 16, 24, 32비트 부동소수점), **가져오기…**, **샘플 뱅크…**. 새 채널은 마지막 채널 뒤의 **+**와 선택한 채널 다음 줄의 **+**로 만듭니다. 블록, 묶음, 음표를 가장자리로 끌면 보기도 함께 움직입니다.
6c00903e|- **샘플 뱅크**(0.89): 한 번 고른 Kadavra 폴더 안에 있는 폰의 소리 폴더. 각각 이름(폴더 이름, 바꾸면 폴더 이름도 바뀜)과 색이 있습니다. 오디오 채널의 + 오디오: **오디오 가져오기**(바로), **샘플 뱅크로 가져오기**, **샘플 뱅크에서 가져오기**(새로 만들기는 파일을 가져와 그곳에 보관).
bd2a8b21|- **모션**(0.88, 이 섹션은 1.1.0에서 빠짐 — 소리는 움직임을 유지하고 MOD가 파라미터를 움직임): 오실레이터, FM, 현 레이어의 **MOTION** 섹션에는 파라미터별 탭 — VOL, CUT, RES, PITCH, PAN, PW, RESO — 이 있고, 각각 **엔벨로프**(딜레이, 어택, 홀드, 디케이, 서스테인, 릴리스, 파라미터 단위의 양)와 **LFO**(모양 — 사인, 삼각, 톱니, 사각, 랜덤, 드리프트, 램프 — 속도 또는 템포, 딜레이, 어택, 양, 전역: 모든 음표가 LFO 하나를 쓰거나 음표마다 따로)를 가집니다. 그래프가 움직임을 그리고, •는 움직이는 탭을 표시합니다. SOURCE → **+ 파형**은 레이어 아래에 파형을 최대 세 개 더 둡니다(모양, 음정, 미세 조정, 레벨). 모두 레이어의 엔벨로프와 필터를 거칩니다. FILTER → **레조네이터**: 음표에 맞춘 콤 필터(비율, 반음, 울림, 감쇠). 소리 헤더의 **+ 레이어**로 자체 구성의 레이어를 추가합니다.
28140fa5|- **오디오 채널**: + 채널 → 오디오 채널(또는 빈 채널에서 + 추가 → 오디오 채널). 클립은 음표가 아닌 오디오입니다: **● 녹음**은 곡이 재생되는 동안 재생 위치부터 마이크를 녹음하고(헤드폰 사용), 또는 뱅크, Kadavra 트랙, 아무 파일(가져오기…)에서 오디오를 가져옵니다. 트래커에서는 채널의 빈 곳에 + 여기에 오디오가 나옵니다. 클립은 블록처럼 옮기고 크기를 바꿉니다. 채널 화면: GAIN, PITCH, MODE — **테이프**(자체 속도, 음높이가 속도를 바꿈) 또는 **워프**(클립에 맞게 늘임: 템포와 격자를 따르고 음높이는 별개, FIT로 1–16마디), LENGTH는 길이, START는 파일 내 시작점, 페이드, REVERSE, LOOP. 이펙트와 오토메이션은 다른 채널과 같습니다.
5e82ebb9|- **어느 음표에나 래칫**: RATCHET, ROLL PITCH, ROLL VELOCITY는 NOTE 페이지(와 드럼 격자의 스텝)에 있습니다.
5ddf729e|- **할 일**(? 뒤)은 하고 싶은 일("소리 늘이기", "잡음 지우기", "드론 만들기", "곡 쓰기")을 보여 주고, 그 일을 하는 스튜디오와 모듈을 엽니다.
22e721ff|- **처리**는 모듈을 트랙(또는 범위)에 렌더링해 결과를 제자리에 넣습니다(실행 취소로 되돌림). **미리 듣기**는 짧은 부분을 재생합니다.
7ff308cb|- **가져오기/내보내기**: WAV, FLAC, Opus. 샘플레이트, 디더, 모노, 태그, 마스터링은 **옵션**에. 렌더링한 내보내기는 모두 측정하고 다시 읽어 확인합니다.
c892db9c|- **자리마다 따로**: Kadavra와 Lambda에서는 각 자리가 자기 시간에 맞춰 들리고 보입니다(1.5.1: M 없음). 미터는 **미터**에 있습니다.
e9a1d0a5|- **개인정보**: Kadavra는 인터넷에 접속하지 않고 아무것도 수집하지 않습니다. 프로젝트와 녹음은 폰에 남습니다.
0ae3a4da|## Mouton
c3184fc5|스펙트럼 타임 스트레치: Extreme(부드러운 구름, 최대 100배) 또는 Vocoder(어택 유지, 프리즈, 번짐, 음높이).
3144e2be|### 스트레치
15ff8b0d|모드, 소리를 얼마나 길게 할지, 그리고 (Extreme) 창과 시드 또는 (Vocoder) 음높이.
8f4e9c9b|### 보코더
9bd4e913|보코더 분석(FFT 크기, 겹침, 창), 번짐, 스펙트럼 프리즈.
b1c5c1c1|### 슬라이스(고급)
b604dee9|이 모듈이 처리하기 전에 입력을 조각으로 잘라 순서를 바꿉니다(전처리 단계).
4b262dc1|### 컨트롤
fbe8b9fe|- **어택**: Vocoder: 스트레치로 번지지 않고 어택을 그대로 유지합니다.
106a7694|- **배율**: 처리 전에 입력을 몇 조각으로 자를지(2~512). 조각은 시드에 따라 무작위로 재배열됩니다.
47358db3|- **FFT**: Vocoder 분석 크기: 클수록 음높이가 정밀하고 패드가 부드럽고, 작을수록 타이밍이 또렷합니다. Auto: 샘플레이트에 따라.
00fe1d85|- **프리즈**: Vocoder: 프리즈 위치에서 소리를 이 시간만큼 붙잡습니다(0 = 프리즈 없음). 나머지는 늘어난 채 재생됩니다.
d01c4911|- **프리즈 위치**: 스펙트럼 프리즈가 붙잡는 곳: 0 = 소재의 시작, 1 = 끝.
7dbf3732|- **모드**: Extreme: Paulstretch(부드러운 구름, 길이 제한 없음). Vocoder: 어택을 유지하는 페이즈 보코더, 프리즈·번짐·음높이 포함.
06e708cd|- **오버랩**: Vocoder 겹침: 8×는 긴 스트레치에서 더 부드럽고, 4×는 더 가볍습니다.
9a6c82a8|- **피치**: Vocoder: 길이를 유지한 채 반음 단위로 음높이를 바꿉니다.
c44bf98c|- **시드**: 무작위 시드: 같은 시드와 설정이면 항상 같은 결과, 바꾸면 새 변주가 됩니다.
d45965fc|- **모양**: Vocoder 창: Hann(기본) 또는 Blackman-Harris(가까운 배음을 더 깨끗하게 분리).
d80cecf0|- **슬라이스**: 슬라이스 전처리를 켜거나 끕니다. 끄면 입력을 그대로 처리합니다.
d118e6c9|- **스미어**: Vocoder: 스펙트럼을 시간 방향으로 번지게 합니다. 높을수록 흐릿하고 유령 같아집니다.
f647d032|- **스트레치**: 길이 배율, 1x~100x. 8x면 10초가 80초가 됩니다. 음높이는 그대로이고 어택은 질감 속으로 녹아듭니다.
9fcbded2|- **변화**: 슬라이스 길이의 차이: 0 = 같은 길이, 1 = 최대 ±90%까지 달라짐.
2d4867b0|- **윈도우**: 분석 창, 0.05~1초. 짧은 창은 리듬을 더 살리지만 거칠게 들리고, 긴 창은 부드럽고 흐릿한 드론을 만듭니다.
5dc71550|## Safo
e7c359db|고급 그래뉼러 합성: 트랙이나 마이크에서 읽은 수천 개의 작은 알갱이를 오프라인(처리) 또는 실시간(라이브)으로.
efc2075b|### 그래뉼레이션
5d73b5f2|알갱이 자체: 크기, 초당 개수, 시간·공간·음높이에서 흩어진 정도.
9f9d6be7|### 파형
7ae1b479|소스의 어디서 알갱이를 읽는지: 루프 구간, 재생 속도, 읽기 모드, 출력 길이.
c1f6a965|### 엔벨(고급)
4ac5e508|각 알갱이 엔벨로프의 모양: 어떻게 나타나고 사라지는지.
72f37989|### FX(고급)
e0d88d00|알갱이 뒤의 이펙트: 매직 이펙트, 리버브, 프리즈.
b43f6b5d|### 모양(고급)
e035d2de|각 알갱이: 자체 필터, 무작위 레벨, 특정 지점에 맞춘 위치, 재생될 확률.
cf1a1db5|### 모드(고급)
5ad0ae27|전체 길이에 걸친 LFO와 엔벨로프, 각각 위치·음높이·크기·밀도·팬·필터를 움직입니다.
06d8fdfd|### 레이어
380aae55|섞어 넣는 두 번째 소스(다른 트랙)와 Safo 프리셋: 선택, 저장, 삭제.
e9531dfd|### 연주
2767b25f|라이브 연주용 큰 컨트롤: 패드(가로: 읽는 위치, 세로: 음높이)와 프리즈.
f57ef487|### 입력(고급)
919d3d86|마이크 라이브: 그래뉼레이트하는 창의 길이, 그리고 가장 최근 소리보다 얼마나 앞에서 끝나는지.
c94e34a8|- **양**: 매직 이펙트를 얼마나 적용할지, 0~1.
6455612a|- **뒤로**: 마이크: 창이 가장 최근 소리보다 얼마나 앞에서 끝나는지, 0~600초. 1분보다 이전은 녹음이 필요합니다.
319d1913|- **확률**: 각 알갱이가 재생될 확률. 낮을수록 듬성듬성 끊긴 질감이 됩니다.
fa695b61|- **컷 분산**: 각 알갱이의 필터 주파수를 최대 이 옥타브만큼 무작위로 움직입니다: 반짝이는 다채로운 구름.
6598e4b5|- **컷오프**: 알갱이 필터의 주파수.
cede8f83|- **디케이**: 각 알갱이에 걸친 지수 페이드: 0 = 없음, 1 = 강함(타악기 같은 알갱이).
b216b330|- **삭제**: 저장한 프리셋 하나를 지웁니다.
23f20213|- **밀도**: 초당 시작되는 알갱이 수, 1~500 Hz. 낮으면 따로 떨어진 클릭이나 음, 높으면 끊김 없는 구름.
fbf12d48|- **편차**: 각 알갱이 시작의 무작위 지연(알갱이 간격의 0~1): 0 = 규칙적인 펄스, 1 = 흩어짐.
876e7dea|- **끝**: 소스 안 루프 구간의 끝(시간).
b70d2c3c|- **엔벨**: 각 알갱이의 내부 엔벨로프: Hann(부드러움), 삼각, Gauss(부드럽고 좁음), 사각(딱딱한 가장자리, 클릭).
4c5c4f8c|- **엔벨로프 주기**: 알갱이 하나 안에서 엔벨로프가 반복되는 횟수. 많을수록 알갱이 안에 트레몰로가 생깁니다.
cd538a33|- **엔벨로프 깊이**: 엔벨로프가 대상을 얼마나(어느 방향으로) 움직이는지(0 = 끔).
4e2025ce|- **엔벨로프 위상**: 알갱이 엔벨로프가 주기 안 어디서 시작하는지(0~1).
2577f02c|- **엔벨로프 모양**: 엔벨로프의 모양: 상승, 하강, 또는 상승 후 하강.
2b438e17|- **엔벨로프 대상**: 전체 길이에 걸친 엔벨로프가 움직이는 것(라이브에서는 반복).
67e0afe5|- **필터**: 각 알갱이가 자체 필터를 거침: 로우패스(어둡게), 하이패스(얇게), 밴드패스(음높이 있는 대역).
0537e2c5|- **포커스**: PROB 모드: 알갱이가 가장 큰 부분에 얼마나 몰리는지(위치는 레벨^(3 x 포커스)에 비례해 뽑힘).
1ba1a1fd|- **프리즈**: 라이브: 연주하는 동안 지금의 리버브와 소재를 붙잡습니다.
7c676c70|- **프리즈 위치**: 오프라인: 결과의 이 비율 지점에서 리버브를 얼리고 그 뒤 울리게 둡니다('off' = 하지 않음).
682ac787|- **글리산도**: 각 알갱이 안의 음높이 미끄러짐, 시작부터 끝까지 반음 수.
a74b94ad|- **그레인**: 리듬 패턴: 이만큼의 알갱이를 재생하고 SILENCE개의 알갱이를 건너뜁니다.
ecda96f5|- **그레인 크기**: 각 알갱이의 길이, 5ms~1초. 짧으면 웅웅거리며 음높이가 흐려지고, 길면 원래 소리를 알아볼 수 있습니다.
07dd5742|- **지터**: 알갱이마다 빠르고 무작위인 음높이 흔들림, 최대 ± 이 반음 수.
4104916c|- **레이어**: 처리/미리 듣기용 두 번째 소스: 오디오가 있는 다른 트랙을 레이어 믹스로 섞습니다.
a3e1e28a|- **레이어 믹스**: 섞어 넣는 두 번째 소스(레이어: 다른 트랙), 자체 시드 사용(처리/미리 듣기).
4c79ae96|- **레이어 피치**: 두 번째 소스의 음높이, 피치에 더해집니다.
1a3ca691|- **길이**: 오프라인 결과의 길이(초)(처리와 미리 듣기).
b31674d3|- **LFO 깊이**: LFO가 대상을 얼마나 움직이는지(0 = 끔). 각 알갱이가 시작될 때 적용되어 클릭이 생기지 않습니다.
fedca71c|- **LFO 속도**: LFO가 움직이는 빠르기.
5293fc32|- **LFO 대상**: LFO가 움직이는 것: 읽기 위치, 음높이, 알갱이 크기, 밀도, 팬, 알갱이 필터.
ba839998|- **LFO 파형**: LFO의 파형: 사인, 삼각, 또는 주기마다 무작위 레벨.
94c10732|- **루프**: 클라우드 모드: 루프 끝에서의 동작: 처음으로 돌아가기, 왕복, 또는 돌아올 때 알갱이를 거꾸로 읽는 왕복.
d89d58d3|- **레벨 분산**: 각 알갱이의 레벨을 최대 이만큼 무작위로 낮춥니다: 고르지 않은 자연스러운 구름.
5fe545c3|- **매직**: 알갱이에 거는 이펙트: 코러스, 트레몰로, 하스 효과 넓히기, 위상 딜레이, 비브라토.
4833673b|- **패닝**: 알갱이마다 무작위 좌우 위치: 0 = 가운데, 1 = 완전히 퍼짐.
e27805d5|- **피치**: 리샘플링으로 각 알갱이를 반음 단위로 조옮김합니다.
83c8cd48|- **프리셋**: 출발점(구름, 반짝임, 비, 스터터, 얼어붙은 패드…)과 저장한 프리셋. 루프와 길이는 그대로입니다.
5b1573a2|- **퀀타이즈**: 읽기 위치를 루프의 이 개수 지점에 맞춥니다(0 = 아무 곳): 리드미컬하게 반복되는 알갱이.
ffda2483|- **램프**: 알갱이 엔벨로프를 기울입니다: 음수 = 빠른 어택과 긴 페이드, 양수 = 천천히 부풀고 빨리 끝남.
931428d8|- **레조**: 알갱이 필터의 레조넌스.
11974120|- **리버브**: 알갱이 구름에 거는 리버브 양, 0~1.
9082b556|- **리버스**: 알갱이를 거꾸로 읽을 확률, 0~1.
10124af1|- **랜덤 읽기**: 각 알갱이 읽기 위치의 무작위 오프셋(루프 대비 비율): 0 = 재생 위치를 따라감, 1 = 루프 안 아무 곳.
e5cf9821|- **S&H**: 샘플 앤드 홀드: 무작위 값(읽기 오프셋, 팬, 음높이)을 N개 알갱이마다만 새로 뽑습니다(1 = 매 알갱이).
"""

    private const val MANUAL_KO_2 = """
1c11b00f|- **저장**: Safo 설정을 이 세션의 프리셋으로 저장합니다(새로, 또는 내 프리셋을 대체).
a5035023|- **무음**: 리듬 패턴: 그레인 묶음마다 뒤에 건너뛰는 알갱이 수. 0 = 빈틈 없음.
5b303b91|- **부드럽게**: 출력의 로우패스 필터(Hz), 20 kHz에서 'off'. 거칠거나 클릭이 많은 알갱이 구름을 부드럽게 합니다.
c03556e8|- **소스**: 알갱이 읽는 방식: CLOUD는 속도대로 루프를 지나가고, PROB는 큰 부분을 선호하며(포커스), FIELD는 떠다니며 읽기와 음높이를 움직입니다(TURB).
eb87938f|- **속도**: 클라우드 모드: 읽기 위치가 루프를 지나가는 빠르기(1 = 원래 속도, 0 = 멈춤, 음수 = 거꾸로).
b7affdb3|- **스프레드**: 알갱이마다 고정된 무작위 음높이 차이, 최대 ± 이 반음 수(화음 같은 구름).
7be466e0|- **시작**: 소스 안 루프 구간의 시작(시간).
a376673f|- **TURB**: FIELD 모드: 읽기 위치와 음높이를 이끄는 점의 속도와 난류.
4a33a9af|- **윈도우**: 마이크: 알갱이가 읽는 오디오 길이, 2~120초. 1분이 넘으면 녹음이 진행 중이어야 합니다.
593fa5c0|## Charon
ea638533|파라메트릭 EQ: 여덟 밴드(벨, 셸프, 패스 필터, 노치, 틸트)를 곡선으로 표시, 분석기, M/S, L/R 포함.
f3795102|### 밴드
080b6e97|열린 밴드: 켬, 종류, 주파수, 게인, Q, 기울기, 사이드, 솔로. 곡선 위 점을 끌어 조정합니다.
ad331ffd|### EQ
bb22e283|EQ 전체: 스테레오 모드, 출력, A/B 비교, 프리셋, 분석기, 초기화.
3ea65873|- **A/B**: 두 설정 A와 B를 오가며 비교합니다. 듣지 않는 쪽은 유지됩니다.
d08e5e36|- **분석기**: 곡선 뒤의 스펙트럼: 재생 위치의 트랙을 Charon 앞, 뒤, 둘 다, 또는 끔.
7ea7f920|- **벨**: 벨(피크): 주파수 주변 영역을 올리거나 내립니다.
b888567c|- **부스트**: 밴드 1의 부스트(+) 또는 컷(−), ±24 dB: 벨, 셸프, 틸트. 패스 필터와 노치에는 없습니다.
130ed3fc|- **BP**: 밴드패스: 주파수 주변 영역만 남깁니다.
58b4c046|- **복사**: 듣고 있는 설정을 다른 쪽으로 복사합니다(A에서 B, 또는 B에서 A).
c1ce2ef9|- **주파수**: 밴드 1의 주파수, 20 Hz~20 kHz: 벨, 노치, 밴드패스의 중심, 셸프나 패스 필터의 꺾이는 지점.
eb6e7153|- **HI**: 하이 셸프: 주파수 위의 모든 것을 올리거나 내립니다.
ac8019b3|- **HP**: 하이패스: 주파수 아래를 없앱니다(옥타브당 12~48 dB).
0024387f|- **LO**: 로우 셸프: 주파수 아래의 모든 것을 올리거나 내립니다.
fcb3ef9b|- **LP**: 로우패스: 주파수 위를 없앱니다(옥타브당 12~48 dB).
1b200a7a|- **모드**: 스테레오: 모든 밴드가 양쪽 채널에. 왼쪽/오른쪽: 채널별 밴드. Mid/Side: 가운데(L+R) 또는 양옆(L−R)에 거는 밴드.
06c0cb80|- **노치**: 노치: 좁은 영역을 없앱니다(험, 휘파람 소리, 공명).
fda7999e|- **켬**: 밴드 1 켬/끔. 끄면 아무것도 하지 않습니다(설정은 유지).
3b674b71|- **출력**: 밴드 뒤의 레벨, ±24 dB: 전후 음량을 맞추기 위해(A/B는 음량이 아니라 귀로).
6ac9b22a|- **PK**: 벨(피크): 주파수 주변 영역을 올리거나 내립니다.
54889451|- **프리셋**: 출발점(보컬, 저역 컷, 공기감, 험 노치, M/S…)과 저장한 프리셋.
4324a72f|- **Q**: 밴드 1의 폭, 0.1~18: 낮으면 넓고 완만, 높으면 좁음(벨, 노치). 패스 필터는 0.71을 넘으면 공진 피크가 생깁니다.
1270783e|- **초기화**: 모든 밴드를 기본값(평탄), 스테레오 모드, 출력 0 dB로 되돌립니다.
e55dc738|- **저장**: 듣고 있는 설정을 이 세션의 프리셋으로 저장합니다(새로, 또는 내 프리셋을 대체).
d543855b|- **사이드**: 왼쪽/오른쪽 또는 Mid/Side 모드에서: 밴드 1을 양쪽, 왼쪽(또는 Mid)만, 오른쪽(또는 Side)만 적용.
9b0e5165|- **기울기**: 하이패스나 로우패스로서 밴드 1의 가파르기: 옥타브당 12, 24, 36, 48 dB.
db0d9234|- **솔로**: 밴드 하나만 들어 봅니다(그 영역을 밴드패스로, 또는 패스 필터 자체). 무엇을 깎을지 찾기 위해. 처리에서는 무시됩니다.
e73de0f2|- **틸트**: 틸트: 주파수를 축으로 전체 스펙트럼을 돌려 더 밝게 또는 더 어둡게.
88310cc6|- **종류**: 밴드 1의 모양: 벨, 로우 또는 하이 셸프, 하이패스 또는 로우패스, 밴드패스, 노치, 틸트(주파수를 축으로 전체 스펙트럼을 기울임).
12d13631|## Wagner
7d7953cc|리버브: 룸(룸, 홀, 플레이트, 체임버, 대성당, 앰비언스) 또는 임펄스 응답 WAV를 이용한 컨볼루션.
cb711ddd|### 공간
f1048ced|모드, 룸, 디케이, 크기, 프리딜레이, 확산, 모듈레이션, 폭, 믹스.
ff1a3101|### 색상
eb8d9db3|초기 반사, 저역과 고역 디케이, 댐핑, 더킹, 프리즈, 리버스.
988f014b|### IR
96a7827a|컨볼루션: 임펄스 응답 WAV를 가져와 다듬고, 노멀라이즈하거나 뒤집습니다.
d43aa4c2|- **댐핑**: 고역 흡수, 0~0.95: 높을수록 더 어둡고 부드러운 벽.
297cc61b|- **확산**: 초기 소리의 확산, 0~1: 낮으면 또렷한 메아리, 높으면 매끄러운 울림.
b98bba25|- **더킹**: 원음이 클 때는 리버브를 낮추고 빈틈에서 피어나게 합니다: 말과 어택이 또렷해집니다.
b374f9ff|- **초기 반사**: 초기 반사 대 후기 잔향: 0 = 잔향 꼬리만, 1 = 첫 반사만(가까움, 방의 벽).
d71ea7fd|- **프리즈**: 리버브를 지금 상태로 끝없이 붙잡습니다. 새로 들어오는 소리는 더 들어가지 않습니다. 어느 순간이든 패드로.
28afa8a6|- **고역 디케이**: 디케이 시간 대비 고역이 울리는 길이: ×1 미만이면 꼬리가 사라지며 어두워집니다(3 kHz 이상). 실제 방처럼.
a29d4aa0|- **가져오기**: 임펄스 응답으로 쓸 WAV를 고릅니다(프로젝트에 복사). 모드는 컨볼루션으로 바뀝니다.
d8a1bc3c|- **IR 길이**: 임펄스 응답의 이만큼만 씁니다(off = 전부, 최대 20초): 더 짧은 꼬리.
16321f9f|- **IR 리버스**: 임펄스 응답을 거꾸로 재생: 공간이 사라지는 대신 부풀어 오릅니다.
ce385702|- **IR 시작**: 임펄스 응답의 앞부분(앞의 무음, 또는 직접음)을 건너뜁니다.
876cbbac|- **저역 디케이**: 디케이 시간 대비 저역이 울리는 길이: ×2 = 200 Hz 아래에서 두 배(따뜻함), ×0.5 = 절반(단단함).
4477999c|- **믹스**: 원음과 처리음의 균형, 0~1.
d722ada8|- **모드**: 딜레이 라인의 느린 변조, 0~1: 금속성 울림을 없애고 코러스 같은 반짝임을 더합니다.
bc8b994d|- **모드**: 알고리즘(룸) 또는 컨볼루션: 임펄스 응답 WAV로 실제 공간이나 장비의 소리를 냅니다.
2a40904c|- **노멀라이즈**: 임펄스 응답을 표준 에너지로 맞춰, 녹음 방식에 따라 음량이 달라지지 않게 합니다.
bc43655e|- **프리딜레이**: 리버브가 시작되기 전의 간격, 0~250 ms(원음과 방 소리를 분리).
d344e049|- **리버스**: 리버스 리버브(처리 전용): 꼬리가 소리 뒤를 따르는 대신 각 소리를 향해 부풀어 오릅니다.
c06ba83c|- **룸**: 방: 지연과 초기 반사. 고르면 그 방이 제안하는 디케이, 크기, 프리딜레이 등도 함께 설정됩니다.
b28737a7|- **RT60**: 디케이 시간: 리버브가 60 dB 떨어지는 데 걸리는 초, 0.1~30초.
2ad85713|- **크기**: 방 크기, 0.3~3: 지연 길이를 늘리거나 줄입니다(클수록 넓고 메아리 밀도가 느림).
a1f2aac5|- **테일**: 입력 뒤에 더하는 시간, 리버브가 끝까지 울리도록, 0~30초.
2c530e2a|- **폭**: 리버브의 스테레오 폭, 0(모노)~1.
0e999bf6|## Heisenberg
c8b50b95|딜레이와 디스토션을 하나로: 반복할 때마다 필터와 피치 시프트를 걸 수 있는 메아리, 그리고 새츄레이션, 웨이브 폴딩, 비트 크러시.
50995c7c|### 딜레이
9fe26897|메아리: 시간(자유 또는 템포 동기), 좌우별 피드백, 믹스, 핑퐁, 탭.
1af9ee07|### 루프
bbe30979|반복마다 일어나는 일: 필터, 피치, 새츄레이션, 흔들림, 프리즈, 테일.
3ada231e|### 디스토션
c81e36fa|디스토션: 모양, 드라이브, 믹스, 레벨, 비트 크러셔, 2x/4x 오버샘플링.
bd2639d6|- **비트**: 비트 크러셔 해상도, 1~16비트(적을수록 거침).
9af4f2f3|- **BPM**: 동기 딜레이가 따르는 템포(세션 템포, 실행할 때 설정).
ef742271|- **드라이브**: 신호를 곡선에 얼마나 세게 밀어 넣을지, 0~1.
94d434b2|- **FB 드라이브**: 루프 안의 새츄레이션: 반복할 때마다 조금 더 더럽고 둥글게.
ede45d0a|- **FB 고역**: 메아리 루프의 하이패스 필터(20 Hz~2 kHz, 20 Hz에서 'off'): 반복할수록 얇아집니다.
ce26c5f2|- **FB 저역**: 메아리 루프의 로우패스 필터(200 Hz~20 kHz, 20 kHz에서 'off'): 반복할수록 어두워집니다.
90c60836|- **피드백**: 각 메아리가 얼마나 돌아오는지: 0 = 메아리 한 번, 0.95 = 아주 긴 잔향.
09fad644|- **피드백 R**: 링크가 꺼졌을 때 오른쪽의 피드백: 한쪽에서 더 오래 이어지는 반복.
a6b738fc|- **그루브**: 싱크와 함께: 보통, 점음표(×1.5), 셋잇단(×2/3).
16ef66a7|- **프리즈**: 딜레이 안의 소리를 붙잡아 끝없이 반복합니다. 입력은 더 들어가지 않습니다.
4f9110bc|- **레벨**: 디스토션 뒤 출력 레벨, -24~+12 dB.
e22c0879|- **링크**: 켬: 양쪽이 피드백으로 반복. 끔: 오른쪽은 따로 양을 가짐(피드백 R).
4d61c835|- **믹스**: 원음과 메아리의 균형, 0~1.
cfb0abd0|- **모듈레이션 깊이**: 딜레이 시간을 최대 이만큼 흔듭니다: 코러스나 테이프 같은 반복.
f71ba03c|- **모듈레이션 속도**: 모듈레이션 깊이가 시간을 흔드는 빠르기.
cbd78e06|- **순서**: 디스토션을 딜레이 앞(pre)에 둘지 뒤(post)에 둘지.
5574ee19|- **핑**: 핑퐁: 메아리가 왼쪽과 오른쪽을 번갈아 오갑니다.
91e583fd|- **품질**: 디스토션을 2배 또는 4배 샘플레이트로 처리: HARD와 FOLD의 거친 에일리어싱이 사라집니다. CPU를 조금 더 씁니다.
c5ee89b6|- **속도**: 비트 크러셔 샘플 홀드, 1~64(높을수록 실효 샘플레이트가 낮아짐).
346c8aa1|- **모양**: 디스토션 곡선: 소프트 클립, 하드 클립, 비대칭, 웨이브 폴드, 비트 크러시. 아직 오버샘플링 없음: 하드, 폴드, 크러시는 에일리어싱이 생깁니다.
2d4f039f|- **시프트**: 반복마다 다시 거는 피치 시프트, -12~+12 반음(오르거나 내려가는 나선).
b6a31242|- **싱크**: 세션 템포의 음표 값으로 딜레이(1/4 = 한 박). 자유: 시간을 ms로.
e2e63e62|- **테일**: 입력 뒤에 더하는 시간, 메아리가 끝까지 울리도록, 0~10초.
36ccd732|- **탭**: 1~4개의 메아리를 시간에 고르게 나눠 좌우 번갈아, 뒤로 갈수록 크게: 리듬 패턴.
d344d8cb|- **시간**: 메아리 사이 간격, 1~2000 ms.
ff74207b|## Guglielmo
acc79453|노이즈와 드론 생성기(오디오 필요 없음): 공명 필터 뱅크, 마이크로 오실레이터의 벽, 카오스와 피드백.
63c64c93|### 뱅크
1133c353|공명 뱅크: 노이즈가 근음의 배음에서 울립니다.
a8531c1f|### 벽
b25014da|배음 주변에서 살짝 디튠된 오실레이터의 벽.
224a6e30|### 카오스(고급)
40d5637c|음높이의 혼돈스러운 움직임(Lorenz, Rössler, Hénon, 로지스틱), 랜덤 워크, 피드백 루프.
0825730f|### 타격
007cc859|드론 위로 치는 현, 벨, 금속 막대: 무엇으로 치는지, 얼마나 자주, 얼마나 오래 울리는지.
145e870c|### 출력
384b4e44|결과의 길이, 스테레오 폭, 레벨, 페이드, 시드.
e329438f|- **밝게**: 더 밝게: 높은 배음이 더 오래, 더 크게 울립니다.
16dfc229|- **카오스**: 로렌츠 끌개가 음높이를 얼마나 휘게 할지, 0~1(최대 약 ±3반음).
273f7de3|- **색상**: 그 노이즈의 색, 0 = 화이트(밝음)~1 = 브라운(어두움).
e4950aa4|- **색상**: 노이즈의 색: 화이트(평탄), 핑크(−3 dB/oct), 브라운(−6), 블루(+3), 바이올렛(+6). Blend = 예전처럼 색상을 섞는 방식.
ae795fb4|- **개수**: 벽의 마이크로 오실레이터 수, 0~128.
1a1e99f4|- **익사이터**: 무엇으로 칠지: 퉁기기(날카로움), 노이즈 버스트(숨소리), 말렛(부드러움).
fd798f77|- **페이드**: 페이드 인과 아웃, 초 단위.
1cb5fbe4|- **피드백**: 포화되는 교차 피드백 루프, 0~1: 울부짖음과 거친 질감을 더합니다.
c4778422|- **타격**: 초당 대략 몇 번 칠지(무작위 간격).
6fb09a89|- **길이**: 결과의 길이(초).
3d8b4138|- **레벨**: 마이크로 오실레이터 벽의 레벨, 0~1.
98af5eb2|- **모드**: 근음의 배음 몇 개를 울릴지, 1~16.
b0afe9de|- **노이즈**: 뱅크를 자극하는 노이즈 레벨, 0~1.
30c4eda2|- **Q**: 뱅크의 공명, 5~1000: 높을수록 더 맑고 휘파람 같은 음.
cf43b9fa|- **속도**: 혼돈스러운 움직임의 속도, 0.01~10(1 = 자연스러운 속도).
4fd8da1b|- **원시 노이즈**: 색이 입혀진 노이즈를 (공명 뱅크만 거치지 않고) 바로 출력으로.
3ba53cab|- **울림**: 각 타격이 울리는 시간, 초 단위(−60 dB까지).
6c764736|- **으뜸음**: 드론의 기음, 20~2000 Hz.
bbc4c41d|- **스프레드**: 벽 오실레이터의 디튠, 최대 이 센트 수(맥놀이, 두께).
61a0c4b5|- **스트레치**: 비조화성, 0~1: 0 = 순수한 배음, 높을수록 벨처럼 늘어난 배음.
e5f6edb1|- **타격**: 드론 위의 타격 공명체: 퉁기는 현, 벨, 금속 막대를 으뜸음과 그 배음에서.
a9464042|- **타격 레벨**: 타격의 레벨.
6765b6fa|- **시스템**: 뱅크를 휘게 하는 카오스 시스템: Lorenz, Rössler(느린 나선), Hénon, 로지스틱 사상(더 튀는 움직임).
8a8fa2e8|- **랜덤 워크**: 각 배음이 느린 무작위 걸음(브라운 운동)으로 최대 ±2반음까지 떠다닙니다: 살아 있는, 불안정한 드론.
837c4aa7|- **폭**: 스테레오 폭, 0~1.
c825dbc0|## Velazquez
7b9b29e1|이미지를 소리로 바꿉니다(오디오 필요 없음). 네 가지 모드가 빛, 색, 대비를 음높이, 음량, 리듬, 공간으로 읽습니다.
273ed8b8|### 이미지
5fec040f|이미지를 읽는 방식: 모드, 방향, 길이, 밝기 반응, 시드.
3ae2c786|### 맵(고급)
05f777d3|이미지의 어떤 특징이 음량, 팬, 이벤트, 색 가중치를 이끄는지, 얼마나 세밀하게 읽는지.
9925d516|### 그레인
dac6fa5b|GRAIN 모드: 이미지가 빚어내는 알갱이 구름.
f81f0dd5|### 스텝
cbc9f841|STEP 모드: 이미지를 스텝 시퀀서로.
0d5f8363|### 화성
9d7fd12a|HARMONY 모드: 이미지를 가로지르는 창의 색을 화음으로.
517f9dbc|### 피치(고급)
10fe3723|음높이 축: 가장 낮은 주파수와 가장 높은 주파수, 행 수, 축 종류, 으뜸음, 옥타브.
85643135|### 사운드(고급)
3b1c84f0|스테레오 폭, 배음, 레벨, 페이드.
58ad589c|- **축**: LOG: 행 사이가 음악적으로 같은 간격. LIN: Hz로 같은 간격.
77536ced|- **BPM**: 스텝의 템포.
1db4b36d|- **색상 기준**: GRAIN의 알갱이 길이, STEP의 음 길이, HARMONY의 가중치를 정하는 것: 예전처럼 채도.
30cb2d6c|- **밀도**: 밝은 열에서 초당 알갱이 양.
c9a388c2|- **디튠**: 각 음의 두 오실레이터 사이 디튠, 센트 단위(코러스).
f77690be|- **엣지**: 국소 대비(윤곽, 질감)가 알갱이를 얼마나 더할지, 0~4.
25c64807|- **이벤트 기준**: GRAIN: 레벨 말고 알갱이를 더하는 것: 예전처럼 엣지, 또는 다른 특징.
92244f64|- **감마**: 밝기 반응, 0.25~4: 1보다 크면 가장 밝은 부분만 소리 나고, 1보다 작으면 중간 톤이 올라옵니다.
ced0809a|- **게이트**: 칸이 음을 내는 데 필요한 밝기, 0~1.
ac288222|- **글라이드**: 화음이 얼마나 부드럽게 바뀌는지, 초 단위.
ebcc451c|- **그레인**: 알갱이의 기본 길이(ms). 선명한 색은 짧게, 회색은 길게 만듭니다.
76351688|- **고역**: 가장 높은 음(맨 위 행), Hz.
50e8ba1f|- **휴먼**: 각 음의 무작위 타이밍 어긋남, 최대 10 ms.
21a22ba8|- **반전**: 어두운 곳이 크게 울리고 밝은 곳은 조용해집니다.
c9a8204b|- **지터**: 각 알갱이의 무작위 디튠, 센트 단위.
c740048f|- **길이**: 결과 길이, 1~300초. 이미지가 이 길이에 맞게 늘어납니다(STEP은 패턴을 반복).
82cb99da|- **레벨**: 출력 레벨(dB).
5ba71719|- **레벨 기준**: 이미지의 어떤 특징이 음량(과 STEP의 음)을 만드는지: 예전처럼 밝기, 또는 색, 엣지…
ddb566b8|- **저역**: 가장 낮은 음(맨 아래 행), Hz.
e50d1635|- **모드**: SPECTRAL: 이미지를 스펙트로그램으로. GRAIN: 알갱이 구름. STEP: 스텝 시퀀서. HARMONY: 색을 화음으로.
11f7e904|- **옥타브**: STEP과 HARMONY의 음역(옥타브), 1~6.
5661605d|- **팬 기준**: 각 소리의 좌우 위치를 정하는 것: 모드 기본값(색, STEP은 음높이), 밝기, 따뜻함(빨강−파랑)…
231245be|- **박당**: 박당 스텝 수: 4 = 16분음표.
fae1557a|- **해상도**: 이미지에서 읽는 시간 열 수: 적을수록 부드럽고 거칠게, auto = 모드에 따라.
8dfeb6d0|- **으뜸음**: STEP과 HARMONY의 으뜸음, Hz.
34108387|- **행**: 이미지를 몇 개의 음높이 행으로 나눌지, 4~128.
ced7315e|- **스케일**: 행에 대응하는 음: 반음계, 장조, 단조, 5음 음계, 온음 음계.
20cb490b|- **스캔**: 시간을 읽는 방향: 왼쪽에서 오른쪽, 오른쪽에서 왼쪽, 위에서 아래, 아래에서 위.
890476f9|- **스텝**: 이미지를 몇 개의 열(스텝)로 자를지, 2~64.
b605578c|- **스윙**: 두 번째 스텝마다 스텝의 이 비율만큼 늦춥니다.
fcef6e66|- **음색**: 순수한 사인파에 2배음과 3배음을 더합니다, 0~1.
a2553d94|- **보이스**: 화음의 음 중 몇 개를 동시에 낼지, 1~12.
bfc3ecfe|- **폭**: 색이 스테레오로 소리를 얼마나 퍼뜨릴지, 0(모노)~1.
2110a1d9|- **윈도우**: 이미지를 가로지르는 창의 폭(이미지 폭에 대한 비율).
b73401aa|## Field
f97e7480|시드에서 나온 수학적 장을 듣고 봅니다(오디오 필요 없음): 자유롭게 미끄러지거나, 템포에 맞춰 격자 위에서.
b9f699bf|### FIELD
2d48039d|시드, 장의 종류, 그것을 읽는 목소리, 레벨.
d4326bac|### 시간
e8e12993|자유(초 단위 길이) 또는 템포에 맞춤: 마디, 스텝, 템포, 박자.
0c6cb846|- **마디**: 템포 맞춤: 몇 마디 동안 이어질지, 1~256.
13efc23f|- **박**: 템포 맞춤: 마디당 박 수, 1~32. 0 = 프로젝트 박자.
0f0185ba|- **BPM**: 템포 맞춤: 분당 박 수, 20~400. project = 프로젝트 템포.
6706bb02|- **계열**: 장의 종류: 시드 고유, 또는 프랙탈, 나선, 격자, 간섭, 카오스, 하이브리드.
ee3c57d4|- **길이**: 자유: 길이, 1~600초. seed's = 시드 고유 길이(30~180초).
d32dcd46|- **레벨**: 결과의 출력 레벨, dB.
c8439ccd|- **스텝**: 템포 맞춤: 부드럽게, 또는 4분, 8분, 8분 셋잇단, 16분마다 읽고 칩니다.
62460b60|- **시간**: 자유: 길이만큼 이어지며 미끄러집니다. 템포: 템포에 맞춰 마디만큼 이어지며 격자에 떨어집니다.
785e948d|- **보이스**: 하모닉: 목소리 하나와 그 배음. 앙상블: 기음, 배음, 서브, 알갱이 노이즈. 또는 시드 고유의 것.
d3f92695|## Biology
452f97eb|선택한 트랙 위에 소리 생명체를 키웁니다: 트랙을 듣는 알갱이, 공명하는 생물, 메아리 구름.
1802b539|### 성장
f2c53956|생명체의 양, 그 아래 남길 원본의 양, 시드.
137c3b76|### 흐름
abe9d7ee|오디오 시작과 끝에서의 세기, 그리고 그 사이의 곡선.
ce7e9b78|- **끝에서**: 오디오 끝에서의 세기, 0~1.
37284a0c|- **시작에서**: 오디오 시작에서 생명체의 세기, 0~1.
fda72352|- **곡선**: 한 세기에서 다른 세기로 어떻게 옮겨 가는지: 1 미만이면 일찍, 1 초과면 늦게.
07e576ee|- **밀도**: 생명체가 얼마나 자라는지: 알갱이, 생물, 메아리, 0~1.
8af6f116|- **원본**: 생명체 아래 원래 오디오를 얼마나 남길지, 0~1.
99d754f6|## Slicer
012c1571|선택한 트랙을 조각(균등, 어택, 무음, 템포 격자, 직접)으로 잘라 편집하고 재배열합니다. 트랙 자체는 바뀌지 않습니다.
1d447e68|### 잘라내기
fb60add2|자르는 위치, 나누기, 조각의 재배열과 반전.
dfada442|### 슬라이스
0be41e4c|한 번에 한 조각(파형에서 탭): 레벨, 음소거, 뒤집기, 삭제, 반복. 모든 조각을 파일로 내보내기.
e1923543|### 연결
5b68f7a0|조각을 잇는 방법: 크로스페이드와 그 곡선, 마이크로 페이드, 간격, 무음 조각을 남길지 여부.
3619f281|### 공간(고급)
331ef3a3|조각 사이의 무작위 무음, 그리고 다음 조각과 겹쳐 함께 울리는 조각.
b1dcea1d|### 변화(고급)
75a64999|일부 조각에 무작위 음높이(반음 단위, 길이 유지)와 속도(음높이 유지).
cfda0965|- **지우기**: 조각별 편집(레벨, 음소거, 뒤집기, 삭제, 반복)을 모두 지웁니다.
b8145ccc|- **컷 지우기**: 직접 넣은 컷을 모두 지웁니다(MANUAL에서는 트랙 전체가 한 조각이 됨).
a3d44b61|- **삭제**: 이 조각을 결과와 내보내기에서 뺍니다.
dd12c599|- **나누기**: 각 조각을 다시 이 개수만큼 균등하게 자릅니다(1 = 그대로): 타격에서 롤과 스터터를 만듭니다.
56afec1e|- **내보내기**: 각 조각을 고른 폴더에 순서대로 개별 WAV로, 레벨과 뒤집기를 반영해 저장합니다. 손대지 않은 조각은 원본 그대로입니다.
338ee30c|- **뒤집기**: 이 조각은 항상 거꾸로 재생됩니다(리버스 추첨과 상관없이).
942679ca|- **간격**: 조각 사이에 넣는 무음, 0~2000 ms(간격이 있으면 크로스페이드가 페이드 인/아웃이 됨).
2aee53ed|- **그리드**: GRID: 오디오 시작부터 세션 템포로 스텝마다 한 조각(마디 또는 박의 일부).
c59e93fc|- **레벨**: 이 조각의 레벨, −48~+12 dB.
bc5de88a|- **마이크로 페이드**: 조각 가장자리마다 거는 짧은 페이드(내보낸 조각에도): 딱딱한 컷에서도 클릭 없음(0 = 원본 샘플 그대로).
948ed872|- **최소 무음**: SILENCE: 두 소리를 나누는 가장 짧은 조용한 구간. 더 짧은 쉼은 조각 안에 남습니다.
e44e62de|- **모드**: 컷 위치: 균등, 어택, 무음 주변, 템포 그리드, 직접(파형을 길게 누름).
bf1ed057|- **뮤트**: 이 조각은 자리를 지키지만 소리가 나지 않습니다.
48f4a0f8|- **순서**: ORIG는 순서 유지, SHUFFLE는 (시드에 따라) 섞고, BACKWARD는 마지막 조각부터 처음 조각까지 재생합니다.
345cbeef|- **오버랩**: 조각이 다음 조각과 겹칠 확률: 다음 조각이 이 조각이 끝나기 전에 시작해 함께 울립니다.
c6297f46|- **겹침 길이**: 두 조각이 함께 울리는 시간, 1~4000 ms.
2ce30cf1|- **겹침 한도**: 겹침이 짧은 조각을 덮을 수 있는 최대 비율, 5%~100%. 짧은 조각이 묻히지 않도록.
7d66492c|- **피치**: 조각이 조옮김될 확률(길이 유지).
3fdfa7be|- **피치 상한**: 최대 조옮김, 반음 단위(-24~+24). 선택된 조각은 하한과 상한 사이의 정수 반음을 받습니다.
1c6a124c|- **피치 하한**: 최소 조옮김, 반음 단위(-24~+24).
f271adf9|- **반복**: 이 조각을 이 횟수만큼 이어서 더 재생합니다(재배열 전에).
ab4f60c7|- **리버스**: 각 조각이 거꾸로 재생될 확률.
ea02fffc|- **감도**: ONSETS: 얼마나 작은 어택까지 자를지. 낮으면 강한 타격만, 높으면 작은 변화까지.
7f24648d|- **모양**: 크로스페이드 곡선: 등파워(기본), 선형, S 곡선(둘 다 이어지는 소재의 레벨을 유지).
61bdcf53|- **무음 길이**: 그 무음의 길이, 1~4000 ms.
292c0c1a|- **무음 변화**: 각 무음을 무작위로 얼마나 줄일지: 0% = 항상 무음 길이, 100% = 0부터 그 길이 사이 아무 값.
0729dd2b|- **무음**: 각 조각 뒤에 무음이 들어갈 확률(간격과 별도).
3a3a8396|- **무음**: KEEP은 모든 조각을 남기고, DROP은 스레숄드보다 조용한 조각을 뺍니다.
da251869|- **크기 변화**: 조각 길이의 차이: 0% = 같음, 100% = 최대 ±90%.
40506122|- **슬라이스**: 편집 중인 조각(컷 안의 번호로, 파형에서 탭해도 됨).
346c0243|- **슬라이스**: 트랙을 몇 조각으로 자를지, 2~512.
c46dfd58|- **속도**: 조각이 더 빠르거나 느리게 재생될 확률(음높이 유지).
d98957f3|- **속도 양**: 속도가 변할 수 있는 폭: 50% = 0.5x~2x, 100% = 0.25x~4x.
a35dff0f|- **템포**: 그리드가 따르는 세션 템포와 박자(프로젝트 설정에서 변경).
990271e7|- **스레숄드**: 조각을 무음으로 보는 레벨, dB RMS.
8065aec6|- **크로스페이드**: 연결 지점마다 등파워 크로스페이드, 0~200 ms(0 = 딱딱한 컷).
07a8d3ab|## Merge
8014c9b7|최대 일곱 트랙을 조각 단위로 새 소리로 합칩니다: A는 선택한 트랙, B~G는 여기서 고릅니다. 더하기가 아니라 컷의 연속입니다.
e2ed784f|### 소스
09be1dec|A와 B, B의 비율, 각각을 자를 조각 수, 조각 개수. 추가로 트랙을 더 넣습니다.
f81b4214|### 믹스
c617530f|한 번에 소스 하나(SRC): 레벨, 위치, 소리 날 확률. C~G는 트랙, 가중치, 조각 수도.
172a4f7f|### 순서
cfdc2070|소스가 번갈아 나오고, 섞이고, 뒤집히는 방식.
9f28b782|### 전환
0a415931|크로스페이드와 그 곡선, 간격, 각 조각의 엔벨로프, 결과 길이.
f48940b1|- **A**: 소스 A: 선택한 트랙(바꾸려면 다른 트랙을 선택).
86cded13|- **추가**: 오디오가 있는 다른 트랙을 소스로 추가하고(C, D… 모두 최대 일곱) 믹스에 보여 줍니다.
5d01f746|- **B**: 소스 B: 탭해서 오디오가 있는 다른 트랙을 차례로 고릅니다.
c137a9ca|- **B 비율**: B에서 가져오는 조각 비율: 0% = A만, 100% = B만.
395466f5|- **확률**: 이 소스의 각 조각이 소리 날 확률. 나머지는 자리만 지키며 조용합니다.
58107a2e|- **확률 A**: A의 각 조각이 소리 날 확률. 나머지는 자리만 지키며 조용합니다(시드 기반): 끊기고 듬성듬성한 패턴.
4007c862|- **확률 B**: B의 각 조각이 소리 날 확률. 나머지는 자리만 지키며 조용합니다(시드 기반).
376138bd|- **엔벨로프 깊이**: 엔벨로프가 얼마나 깊이 내려가는지: 100%는 무음부터, 50%는 절반까지만.
93d5a5f8|- **엔벨로프**: 각 조각의 길이에 걸친 레벨: 평탄, 부풂, 줄어듦, 아치형. 모든 전환을 빚어냅니다.
a9a3d8d1|- **간격**: 조각 사이 무음, 0~2000 ms.
1a30f469|- **레벨**: 결과에서 이 소스의 레벨.
9b1e7eb2|- **레벨 A**: 결과에서 A의 레벨(A의 조각만).
18aee86e|- **레벨 B**: 결과에서 B의 레벨(B의 조각만).
fca61a14|- **팬**: 이 소스 조각의 좌우 위치(스테레오 결과).
f58f2f06|- **팬 A**: A 조각의 좌우 위치(스테레오 결과).
5c2af51f|- **팬 B**: B 조각의 좌우 위치(스테레오 결과).
c734c87c|- **패턴**: ALT는 A와 B를 고르게 번갈아, RANDOM은 무작위, A>B는 A 먼저, B>A는 B 먼저.
9505ce63|- **조각**: 결과의 조각 수, 2~1024(필요하면 소스를 반복).
df5e9029|- **제거**: 이 소스를 합치기에서 뺍니다(트랙은 그대로).
cc227749|- **리버스**: 각 조각이 거꾸로 재생될 확률.
0bac5bc9|- **모양**: 조각 사이 크로스페이드 곡선: 등파워(기본), 선형, S 곡선.
b439c87b|- **셔플**: NONE은 각 소스의 순서 유지, EACH는 소스별로 따로 섞고, ALL은 모든 조각을 함께 섞습니다.
aef422da|- **크기 변화**: 각 소스 안에서 조각 길이의 차이.
a9ec92d7|- **슬라이스**: 이 소스를 몇 조각으로 자를지.
5161ebeb|- **슬라이스 A**: A를 몇 조각으로 자를지, 2~256.
36b43c56|- **슬라이스 B**: B를 몇 조각으로 자를지, 2~256.
b3bb8332|- **소스**: 믹스에 보일 소스: 탭해서 A, B, C…를 차례로.
36523a24|- **싱크**: FREE: 조각 수만큼. A, LONGEST, SHORTEST: 그 소스만큼 길게, 길이에 닿을 때까지 조각을 더합니다.
f1e38932|- **트랙**: 이 소스가 읽는 트랙: 탭하면 오디오가 있는 다음 빈 트랙으로.
088f559b|- **가중치**: 이 소스를 얼마나 자주 쓸지, A(1 − B 비율)와 B(B 비율)와 같은 척도로.
fb1ad0dd|- **크로스페이드**: 연결 지점마다 등파워 크로스페이드, 0~200 ms.
280284ab|## Twilight
81976f84|선택한 트랙의 정밀 편집과 복원. 타임라인에서 선택하고(길게 눌러 끌기), 처리로 고른 작업을 적용합니다.
3a932df3|### 편집
1e5d292a|선택, 클립보드, 배치, 붙여넣기. 모두 리전 단위로: 샘플 단위로 정확하고 바로 되돌릴 수 있습니다.
78e910f4|### 레벨
f64eaf25|게인, 노멀라이즈, 길이와 곡선이 있는 페이드 인/아웃, 엔벨로프, DC, 소프트 클립, 측정.
59c74c70|### 다이내믹스
c185f361|선택 구간에 거는 게이트, 익스팬더, 컴프레서, 트루 피크 리미터.
766351cd|음높이 유지 템포 변경, 길이 유지 음높이 변경, 테이프 속도, 길이에 맞추기, BPM에서 BPM으로.
b7673242|### 복원
051f73e4|잡음 제거, 험 제거, 클릭 제거, 팝 제거, 클리핑 복구, 럼블, 목소리 정리, 무음 처리.
8ebd98d4|### 분석
c4542c26|타임라인의 트랙 표시 방식(파형, 스펙트로그램, 스펙트럼), 측정, 전후 비교 맵.
d3a2f91f|### 채널(고급)
08260f36|좌우 바꾸기, 모노, 한쪽만, 극성, 밸런스, 트랙으로 나누기, 모노와 스테레오 파일.
aed0fcd5|### 마크(고급)
186fdd67|마커: 추가, 이동, 제거. 오디오에서 찾은 어택과 박.
46a941d1|### 기록(고급)
324c99dd|되돌릴 수 있는 모든 단계(최신순): 어느 단계로든 돌아갈 수 있습니다.
9ef08406|- **+ 마커**: 재생 위치에 마커.
cb2489db|- **전체**: 트랙 전체를 선택.
47192ed9|- **분석**: 선택 구간의 평균 스펙트럼과 가장 강한 주파수(스펙트럼 보기에 표시).
0b76c88d|- **어택**: 선택 구간(또는 트랙)에서 찾은 어택마다 마커.
76e7057a|- **B/A 맵**: 타임라인 오른쪽 아래의 작은 전후 비교 맵을 보이거나 숨깁니다.
c7e0871d|- **뒤로**: 이 단계 이전으로 돌아갑니다(이 단계와 그 이후는 모두 취소).
2a8cf5ab|- **박**: 오디오의 템포를 재고 박을 표시한 뒤 BPM → BPM의 FROM에 템포를 넣습니다.
9c6f705d|- **채널**: 렌더링 작업과 극성이 적용되는 채널: 양쪽, 왼쪽만, 오른쪽만.
1957a6c0|- **지우기**: 선택을 해제합니다.
be000995|- **엔벨로프 지우기**: 선택 구간이 닿는 리전의 볼륨 엔벨로프를 지웁니다.
af93c694|- **마크 지우기**: 모든 마커를 지웁니다.
de1666da|- **복사**: 선택 구간을 클립보드에 둡니다(오디오는 복사되지 않고 리전이 같은 파일을 가리킴).
1983cd56|- **크롭**: 트랙 전체에서 선택 구간만 남깁니다.
922b0430|- **잘라내기**: 선택 구간을 없애고 클립보드에 둡니다.
9acd70b5|- **마크 삭제**: 재생 위치에서 가장 가까운 마커를 지웁니다.
08f78cfe|- **삭제**: 선택 구간을 없앱니다. 리플이 켜져 있으면 뒤가 빈자리를 메웁니다.
64ec1be3|- **복제**: 선택 구간의 복사본을 바로 뒤에 둡니다.
a77fa3dc|- **엣지 입력**: 재생 위치에서 가장 가까운 리전의 시작을 재생 위치로 옮깁니다.
b87265d6|- **엣지 출력**: 재생 위치에서 가장 가까운 리전의 끝을 재생 위치로 옮깁니다.
4b21179f|- **끝**: 선택 구간의 끝(초): 입력하거나 10 ms씩 움직입니다.
b1817674|- **잊기**: 프로파일을 잊습니다. 그러면 잡음 제거가 가장 조용한 부분에서 추정합니다.
58d190ed|- **삽입**: 선택 구간 시작에 그 길이만큼의 무음을 넣습니다.
68a72baa|- **합치기**: 서로 이어지는 리전을 합치고, 나머지는 한 파일로 렌더링합니다.
78f63a8d|- **L만**: 왼쪽을 양쪽에.
d1e29a94|- **학습**: 선택 구간에서 잡음 프로파일을 학습: 잡음만 있는 쉼을 선택하세요.
f9762bf0|- **길이**: 선택 구간의 길이(초)(시작은 그대로).
f7318fd0|- **루프**: 선택 구간에 루프 마커를 두고 루프를 켭니다.
13f6051f|- **마크**: 무음 설정으로 찾은 무음마다 마커.
0148eb7b|- **마크 ▶**: 재생 위치를 다음 마커로.
7de776f9|- **맞추기**: A/B에서 원본을 결과 음량으로(공정한 비교), 또는 그대로 재생합니다.
802ce5bb|- **측정**: 선택 구간의 피크, 트루 피크, RMS, DC, 라우드니스(LUFS), 클리핑된 샘플.
15c7e801|- **모노**: 왼쪽과 오른쪽을 평균해 양쪽에.
95147768|- **이동**: 선택 구간을 재생 위치로 옮깁니다.
bc4090b1|- **보통**: 녹음된 그대로의 채널.
bca076d5|- **붙여넣기**: 선택 구간 시작이나 재생 위치에 붙여넣습니다. 방식은 붙여넣기 작업에서 정합니다(삽입, 덮어쓰기, 믹스).
7e5d1c72|- **극성**: 채널에서 고른 채널에 대해 선택 구간의 극성을 뒤집습니다.
62160bb5|- **R만**: 오른쪽을 양쪽에.
3f436a45|- **다시 실행**: 방금 취소한 단계를 다시 실행합니다.
8c39b94b|- **리전**: 재생 위치 아래의 리전을 선택.
4f87c8c0|- **제거**: 무음을 없앱니다(뒤가 당겨짐).
f4823e01|- **리버스**: 선택 구간을 정확히 거꾸로 재생합니다.
903fa46b|- **리플**: 켬: 삭제나 삽입이 뒤를 움직입니다. 끔: 나머지는 제자리.
a3679c5a|- **줄이기**: 각 무음을 남길 길이까지 줄입니다.
5daf9a3c|- **무음**: 선택 구간을 무음으로. 아무것도 움직이지 않습니다.
b0b5ea91|- **분할**: 재생 위치에서 리전을 자릅니다.
ba6e2f67|- **채널 분리**: 왼쪽과 오른쪽을 새 트랙 두 개로.
4959ba09|- **시작**: 선택 구간의 시작(초): 입력하거나 10 ms씩 움직입니다.
e24d10db|- **바꾸기**: 선택 구간의 좌우를 바꿉니다.
f6b7dc8a|- **S–E**: 트랜스포트의 시작과 끝 마커 사이를 선택합니다.
15dc9404|- **다듬기**: 선택 구간이 닿는 리전을 선택 구간에 맞춰 다듬습니다.
7474c77c|- **실행 취소**: 마지막 단계를 취소합니다.
b4300238|- **보기**: 타임라인에서 선택한 트랙을 보여 주는 방식: 파형, 스펙트로그램, 선택 구간의 스펙트럼.
4bfd20d6|- **◀ 마크**: 재생 위치를 이전 마커로.
cfbf9dd0|## Sapphire
9da32d11|이 Sapphire 트랙에서 작곡: 모듈러 악기나 SoundFont를 건반, MIDI, 시퀀서, 트래커로 연주하고, 처리로 렌더링합니다.
884b1d48|### 곡
e3b71941|트래커 곡: 악기(모듈러 패치 또는 SoundFont 프리셋), 채널, 박당 행 수, 속도.
930ce133|### 패턴
859dca45|트래커에 보이는 패턴, 그 길이, 새 패턴이나 복제 패턴, 재생 순서.
86716541|### 랙
91179cd2|패치의 모듈. 두 번 탭해 연결: 출력, 그다음 불이 켜진 입력. 모듈 이름을 탭하면 컨트롤이 열립니다.
27be08ed|### 케이블(고급)
83ca60a7|출력에서 입력으로 이어진 모든 연결. ✕로 하나를 지웁니다. 'late' 케이블은 한 서브 블록 늦게 루프를 닫습니다.
05f884dc|### 보이스
5a682abd|음표가 보이스가 되는 방식: 모노, 레가토, 폴리, 유니즌, 디튠, 스테레오 퍼짐, 포르타멘토.
0f28b705|### 건반
d0d57c70|여러 손가락으로 연주. 녹음은 트랜스포트가 도는 동안 친 음을 남깁니다.
00284ad1|### 패치
c550416c|새 악기, 예시 네 개, 세션에 보관한 프리셋.
ba44861c|- **아르프**: 채널의 아르페지에이터: 끔, 상행, 하행, 상하행, 순서(친 순서대로), 무작위, 화음. 누르고 있는 음이 아르프 속도 격자 위의 패턴이 됩니다.
c2b912fe|- **아르프 게이트**: 아르페지오 음 하나의 길이(스텝 대비 비율).
0306e3ef|- **아르프 래치**: 켬: 건반에서 손을 떼도 새 화음이 나올 때까지 마지막 화음이 계속 연주됩니다.
648dab0c|- **아르프 옥타브**: 아르페지오가 올라가는 옥타브 수(1~4).
0ef03fe0|- **아르프 속도**: 아르페지에이터 한 스텝의 길이: 1/4, 1/8, 1/16, 1/32 또는 셋잇단.
9d73f9fa|- **아르프 스윙**: 두 번째 스텝마다 최대 반 스텝까지 늦춥니다.
366d499a|- **어택**: 음이 최대 레벨에 이르는 시간.
43aa86a7|- **베이스**: 예시: 모노 베이스, 톱니파와 서브를 엔벨로프 달린 래더 필터에 통과, 레가토 글라이드.
bd3fdac7|- **박**: 편집 중인 패턴의 길이(박).
97dbb69c|- **채널**: 채널 페이지가 설정하는 채널(트래커 커서가 있는 채널).
ddff89ed|- **채널**: 트래커의 채널 수(7~16). 각 채널은 음표에 적힌 악기로 한 번에 한 음을 냅니다.
ef23c5b6|- **코드**: 켬: 음을 넣은 뒤에도 커서가 그대로라 다음 음들이 화음이 됩니다.
0e2e1e07|- **클론**: 보이는 패턴의 복사본을 곡(과 순서의 끝)에 추가합니다.
6d21c644|- **컷오프**: 필터가 작동하기 시작하는 지점.
abb961be|- **디케이**: 그다음 서스테인까지 내려가는 데 걸리는 시간.
164a7048|- **딜레이**: 음을 그 행 안에서 뒤로 옮깁니다.
e59e5ed2|- **디튠**: 유니즌 보이스를 얼마나 디튠할지, 센트 단위(바깥 보이스).
932fcb78|- **드론**: 예시: 낮은 톱니파, 5도, 핑크 노이즈를 천천히 움직이는 공명 래더 필터에 통과. 건반을 누르고 있으세요.
67c73b4c|- **버리기**: 편집 중인 패턴을 지웁니다(편곡 안의 클립도).
0f3b2df9|- **엔벨로프 양**: 필터 엔벨로프가 컷오프를 몇 옥타브 열지(닫을지).
45570afe|- **엔벨로프**: SoundFont 모듈의 엔벨로프: 파일 자체의 것, 또는 사용자 지정(모든 음에 어택, 디케이, 서스테인, 릴리스, 프리셋 값에서 시작).
61e03f17|- **페이드 인**: 남긴 부분 시작의 페이드. 클릭을 막습니다.
ba288975|- **페이드 아웃**: 남긴 부분 끝의 페이드.
cb6f7547|- **필터**: SoundFont 모듈의 필터: 끔, 로우패스, 하이패스, 밴드패스, 노치. 컷오프와 레조넌스로 모양을 잡습니다.
8e764f2f|- **미세**: 센트 단위 미세 조정: 선택한 음, 또는 레이어나 SoundFont 모듈의 소리 전체.
c0c24c1a|- **FX 1**: 채널의 첫 번째 이펙트(Charon EQ, Heisenberg, Wagner, 컴프레서, 게이트, 리미터), 기본 설정으로. 탭해서 바꿉니다.
d12007e9|- **FX 1 MIX**: 원음 채널(0 %)부터 이펙트만(100 %)까지.
6c09df61|- **FX 2**: 채널의 두 번째 이펙트, 첫 번째 뒤에 걸립니다.
20f5b88d|- **FX 2 MIX**: 원음 채널(0 %)부터 이펙트만(100 %)까지.
9e60daed|- **FX 편집**: 아래 슬라이더가 채널의 두 이펙트 중 어느 쪽을 바꿀지.
3a179e08|- **FX 믹스**: 원음 채널(0 %)부터 이펙트만(100 %)까지.
30a642c8|- **게인**: 샘플 자체의 게인(dB). 노멀라이즈는 남긴 부분의 피크가 0 dB가 되도록 맞춥니다.
"""

    private const val MANUAL_KO_3 = """
fd914c5f|- **게이트**: 음이 길이 중 얼마나 소리 날지(나머지는 다음 음까지 무음).
c6077d26|- **글라이드**: 포르타멘토: 음높이가 새 음으로 옮겨 가는 시간.
7118b304|- **악기**: 선택한 음이 연주하는 악기.
e476dae5|- **키 트래킹**: 컷오프가 친 건반을 얼마나 따라갈지.
f91e4373|- **레가토 글라이드**: 켬: 누르고 있는 음에서 다음 음으로 갈 때만 미끄러짐. 끔: 모든 음이 미끄러짐.
1c8c05c2|- **길이**: 선택한 음의 길이(행).
caadb1b2|- **레벨**: 레이어나 SoundFont 모듈의 레벨(dB).
57d8e17d|- **루프 페이드**: 루프 끝에서 시작으로 넘어가는 크로스페이드. 루프의 클릭을 막습니다.
9e258c13|- **MIDI**: 연결된 MIDI 장치(USB 또는 블루투스): 그 음이 선택한 악기 트랙을 연주합니다.
80e77958|- **모드**: mono: 한 음, 매번 재트리거. legato: 한 음, 누르고 있는 음은 재트리거 없이 미끄러짐. poly: 음마다 보이스 하나.
75db9429|- **새로 만들기**: 패치: 빈 트랙을 악기로 만들거나 기본 보이스를 다시 불러옵니다. 패턴: 곡에 빈 패턴을 추가합니다.
160477b4|- **새 길이**: 입력한 음의 길이(행).
c3271ab3|- **노트**: 트랙에 녹음한 음: 트랜스포트와 함께 연주되고 처리와 내보내기에 들어갑니다. 탭하면 지웁니다.
f0cc32d7|- **옥타브**: 건반의 가장 낮은 도.
74a31536|- **패드**: 예시: 폴리 패드, 보이스당 톱니파 둘, 유니즌 2, 느린 필터 LFO, 긴 엔벨로프.
d936304f|- **팬**: 왼쪽이나 오른쪽(SoundFont 모듈에서는 각 샘플 자체 위치에 더해짐).
734f5aa5|- **패닉**: 모든 악기를 멈춥니다(음이 끊기지 않을 때).
ac882857|- **패턴**: 트래커에 보이고 편집하는 패턴.
5e0ecc73|- **페달**: 커서 위치 채널의 서스테인 페달: 밟음, 뗌, 없음. 밟고 있는 동안 음의 끝은 페달을 기다립니다.
75a7a64f|- **피치**: 건반을 따라감(ROOT에서 원래대로 재생), 또는 모든 건반에서 자기 음높이. 슬라이스는 항상 자기 음높이입니다.
41c0a167|- **재생**: 건반을 누르는 동안 재생(릴리스 포함), 또는 건반과 상관없이 끝까지 한 번(드럼, 타격음).
a271f1f7|- **아르프를 노트로 기록**: 채널의 아르페지에이터가 연주하는 것을 패턴에 음표로 적고, 아르페지에이터를 끕니다.
24c1335b|- **확률**: 음이 매번 연주될 확률(곡의 시드로 정해지므로 렌더링이 들은 그대로 나옵니다).
6ebe624c|- **퀀타이즈**: 선택한 음을 행에 맞춥니다.
8eb6c393|- **녹음**: 켬: 트랜스포트가 도는 동안 친 음이 트랙에 남습니다(정지로 저장, 실행 취소로 제거).
709c1141|- **릴리스**: 건반에서 손을 뗀 뒤 음이 사라지는 시간.
b0b2c636|- **제거**: 트랙을 빈 트랙으로 되돌립니다(실행 취소로 악기가 돌아옴).
2ac494c0|- **채널 렌더링**: 곡의 이 채널만(아르페지에이터와 이펙트 포함) Kadavra용 새 오디오 트랙으로 렌더링합니다.
4cbe40db|- **레조넌스**: 필터가 컷오프에서 얼마나 울릴지.
bb290659|- **으뜸음**: 샘플이 원래 음높이로 나는 건반(곡 페이지에서는 스케일의 첫 음).
04fc54c3|- **행**: 보이는 패턴의 길이(행, 1~256).
16cd81d5|- **행/박**: 세션 템포의 박당 행 수: 4면 4/4에서 각 행이 16분음표.
3cae10d6|- **프리셋 저장**: 이 패치를 그 이름으로 세션에 보관해 어떤 악기 트랙에서든 불러올 수 있게 합니다.
ff9e8536|- **스케일**: 곡의 스케일(내장 14종). 스케일 잠금을 켜면 입력한 음이 스케일에 들어맞습니다.
ba68328d|- **스케일 잠금**: 켬: 스케일 밖에서 입력한 음을 스케일의 가장 가까운 음에 적습니다(같은 거리면 아래로).
924320a6|- **시퀀스**: 예시: 8스텝 멜로디와 유클리드 리듬 하이햇이 트랜스포트와 함께 연주됩니다(재생을 누르세요).
090b07f9|- **곡**: 이 트랙을 위한 음표 곡을 만듭니다(트래커, 피아노 롤, 곡선, 편곡).
e5faf274|- **속도**: 행당 틱 수: 슬라이드, 비브라토, 딜레이, 재트리거가 얼마나 세밀하게 움직일지(곡 안의 Axx로 바꿈).
12ff7ec0|- **스프레드**: 유니즌 보이스를 좌우로 얼마나 퍼뜨릴지.
3d833932|- **시작**: 샘플의 어디서 음이 시작될지.
fa4ade62|- **스텝**: 음을 입력한 뒤 커서가 움직이는 행 수.
2d8bd2b7|- **서스테인**: 건반을 누르고 있는 동안 유지되는 레벨.
553ed9e7|- **트래커**: 켬: 악기가 트래커 곡이 됩니다(패치는 악기 01). 끔: 단일 패치로 돌아갑니다(실행 취소로 곡 복구).
2794c945|- **조옮김**: 선택한 음을 반음 단위로 옮깁니다. SoundFont 모듈에서는 프리셋 전체(±24).
9e73d9d6|- **유니즌**: 보이스당 오실레이터 수, 디튠(디튠)되어 스테레오에 퍼집니다.
9fbb84dd|- **벨로시티**: 화면 건반이 얼마나 세게 연주할지. 레이어나 SoundFont 모듈에서는 벨로시티가 레벨을 얼마나 바꿀지(0 %: 항상 최대).
c4f8e026|- **보기**: Sapphire 보기 영역에 보일 것: 타임라인 또는 트래커.
e4bac32e|- **보이스**: 폴리 모드의 동시 발음 수(유니즌 사용 시 음 수 × 유니즌은 최대 16). SoundFont 모듈에서는 1~32(스테레오 샘플은 둘 사용).
5861bcbb|- **볼륨**: 트랙 페이더 앞의 악기 레벨.
b96c2cee|- **파형**: 오실레이터 모양: 톱니, 사각(펄스 폭과 함께), 삼각, 사인, 노이즈.
64c25603|- **11개 언어** (1.5.4): ⚙ → 언어 — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو. 화면 전체와 이 설명서가 함께 바뀝니다. 믹서에서는 채널이 위쪽 줄 아래로 부드럽게 사라집니다.
"""

    private const val UR_1 = """
1|پروجیکٹس
2|نیا
3|کام
4|امپورٹ
5|نکالیں
6|ہٹائیں
7|ایکسپورٹ
8|سب ایکسپورٹ کریں
9|ابھی ایکسپورٹ کریں
10|ایکسپورٹ کے اختیارات
11|ایکسپورٹ کی جانچ
12|تمام گانے ایکسپورٹ کریں
13|Kadavra میں ایکسپورٹ کریں
14|ایکسپورٹ منسوخ کریں
15|عام
16|رہنما کتاب
17|کیا کریں
18|کھولیں
19|بند کریں
20|ہو گیا
21|منسوخ
22|محفوظ کریں
23|اس نام سے محفوظ کریں
24|یہاں محفوظ کریں
25|ٹیمپلیٹ کے طور پر محفوظ کریں
26|لوڈ کریں
27|حذف کریں
28|کاپی کریں
29|کاپی ہو گیا
30|پیسٹ کریں
31|یہاں پیسٹ کریں
32|اس کے بعد پیسٹ کریں
33|کرسر پر پیسٹ کریں
34|پلے ہیڈ پر پیسٹ کریں
35|کاٹیں
36|ڈپلیکیٹ
37|کلون
38|نام بدلیں
39|ری سیٹ
40|صاف کریں
41|واپس کریں
42|دوبارہ کریں
43|مزید
44|کم
45|مزید دکھائیں
46|کم دکھائیں
47|رکھیں
48|اسے رکھیں
49|چھوڑ دیں
50|ہٹا دیں
51|بدلیں
52|ترمیم کریں
53|منتقل کریں
54|اوپر لے جائیں
55|نیچے لے جائیں
56|یہاں منتقل کریں
57|ملائیں
58|تقسیم کریں
59|منتخب کریں
60|کچھ منتخب نہیں
61|انتخاب بند کریں
62|بنائیں
63|شامل کریں
64|شامل کریں:
65|کوئی نہیں
66|سب
67|دونوں
68|سب کچھ
69|ہاں
70|نہیں
71|فٹ کریں
72|سنیپ
73|تلاش
74|عنوان
75|قسم
76|فائل
77|فولڈر
78|نیا فولڈر
79|فولڈر کھولیں
80|یہاں فولڈر بنائیں
81|تاریخ
82|تصویر
83|تصویر منتخب کریں
84|اسکرین
85|ٹولز
86|افقی
87|جزیرے
88|اسٹیٹس بار
89|ہلکے اثرات
90|آغاز کی آواز
91|مستحکم آؤٹ پٹ
92|جانچ
93|اس فون کی جانچ
94|اس فون کی پیمائش
95|زبان
96|اسکرب
97|آواز: ان پٹ اور آؤٹ پٹ
98|نوٹس
99|دو بار ٹیپ
100|… نشان زدہ نوٹس بھی
101|وائبریٹ
102|وائبریٹو ہٹ گیا
103|ہیڈ
104|اوپر/نیچے
105|بائیں/دائیں
106|سیمپل فولڈرز
107|سیمپل بینک
108|سیمپل بینک
109|ایپ میں
110|چلائیں
111|روکیں
112|بند
113|آگے
114|لوپ
115|نتیجہ
116|مکسر
117|میٹر
118|روٹنگ
119|گین
120|والیوم
121|خاموش
122|آواز کھولیں
123|سب خاموش کریں
124|ہر چینل
125|ری سیٹ (نہ خاموش، نہ سولو)
126|ماسٹر والیوم
127|ماسٹر پین
128|کیز
129|ویلوسٹی ہلکی
130|ویلوسٹی درمیانی
131|ویلوسٹی تیز
132|لائیو
133|لائیو بند کریں
134|پروسیس کریں
135|پیش منظر
136|تیار
137|تال اور ٹیمپو
138|تال
139|پروجیکٹ ٹیمپو
140|ٹیمپو کرو
141|پروجیکٹ
142|پروجیکٹ والا
143|پروجیکٹ کی تال
144|اسکیل
145|بنیادی سُر
146|ٹائم سگنیچر
147|گرڈ
148|بلاک
149|بلاکس
150|چینل
151|چینلز
152|نیا چینل
153|خالی چینل
154|آڈیو چینل
155|انسٹرومنٹ (پلے ہیڈ پر ایک بلاک کے ساتھ)
156|آڈیو (ریکارڈ کریں یا لائیں)
157|آٹومیشن (ماسٹر کے لیے ایک قطار)
158|ماسٹر آٹومیٹ کریں
159|دوسرا آٹومیشن
160|آٹومیشن
161|آٹومیٹ کریں
162|آٹومیشن قطار (ٹیمپو، اثرات)
163|یہاں بلاک
164|ابھی کوئی بلاک نہیں
165|گانا
166|نیا گانا
167|پیٹرن
168|چینل کلون کریں
169|چینل حذف کریں
170|بائیں والا چینل
171|دائیں والا چینل
172|ماڈیول شامل کریں
173|ماسٹر میں شامل کریں
174|انسٹرومنٹ
175|اثرات
176|اثر
177|آڈیو
178|لیئر
179|نئی لیئر
180|یہ لیئر ہٹائیں
181|ڈرم مشین
182|آسیلیٹر
183|آرپیجیئیٹر
184|ماڈیولز
185|ماڈیول
186|یہ ماڈیول
187|ماڈیول کاپی کریں
188|اثرات کاپی کریں
189|انسٹرومنٹ کاپی کریں
190|سب کاپی کریں
191|اثرات پیسٹ کریں
192|اثرات صاف کریں
193|آن: بائی پاس کے لیے ٹیپ کریں
194|بائی پاس: آن کرنے کے لیے ٹیپ کریں
195|سورس
196|فلٹر
197|لیول
198|آوازیں
199|آواز
200|LFO کس پر
201|LFO مقدار
202|مقدار
203|آکٹیو
204|سیمی ٹون
205|باریک
206|سیمپل
207|سیمپلز
208|سلائسز
209|نارملائز
210|الٹا
211|نوٹ تلاش کریں
212|پچ
213|فیڈ اِن
214|فیڈ آؤٹ
215|لوپ فیڈ
216|جب تک کی دبی رہے
217|کیز کے ساتھ چلتا ہے
218|پیانو رول
219|سلائیڈ
220|سلائیڈ نہیں
221|سلائیڈ جوڑیں
222|کروز
223|نوٹس میں ترمیم
224|منتخب نوٹس حذف کریں
225|منتخب نوٹس کاپی کریں
226|گرڈ پر کوانٹائز کریں
227|آکٹیو اوپر
228|آکٹیو نیچے
229|ایک آکٹیو اوپر
230|ایک آکٹیو نیچے
231|ایک سیمی ٹون اوپر
232|ایک سیمی ٹون نیچے
233|ویلوسٹی
234|لمبائی
235|ابھی کوئی کام نہیں۔
236|ابھی یہاں کچھ نہیں۔
237|یہ پروجیکٹ کھولیں
238|اس پروجیکٹ کا نام بدلیں
239|گانے امپورٹ کریں
240|فولڈر امپورٹ کریں
241|آڈیو امپورٹ کریں
242|ZIP امپورٹ کریں
243|ZIP ایکسپورٹ کریں
244|بینک منتخب کریں
245|سیمپل بینک سے
246|فون میں تلاش کریں
247|پری سیٹس
248|ٹریکر
249|ٹائم لائن
250|ماڈیول میں
251|ٹریک
252|جگہ
253|اسپیکٹرم
254|اسپیکٹروگرام
255|1 بار
256|1 بیٹ
257|2 بار
258|4 بار
259|8 بار
260|16 بار
261|2 بیٹ
262|1/2 بار
263|1/2 بیٹ
264|1/3 بیٹ
265|1/4 بیٹ
266|1/4 ٹرپلٹ
267|1/8 ٹرپلٹ
268|1/8 ڈاٹڈ
269|1/16 ٹرپلٹ
270|1/16 ٹرپلٹس
271|16 (صاف)
272|A کو B کی لاؤڈنس پر
273|A سرمئی · B رنگین
274|ایک ماڈیولر پیچ
275|ایک پری سیٹ
276|A سے B
277|A: پہلے
278|B: بعد
279|B سے A
280|ایک WAV…
282|آگے
283|بعد
284|بعد (کرو سے گزر کر)
285|اس کے بعد
286|فوراً بعد
287|البم
288|الگورتھمک
289|سب بند
290|ALT
291|ماحول
292|ایمپ ڈیلے
293|ایمپ ہولڈ
294|تجزیہ کریں
295|اینالائزر
296|کرو کے پیچھے اینالائزر
297|تجزیہ
298|اس لیئر کے نیچے ایک اور ویو
299|ایک اور ویو، وہی اینویلپ
300|کوئی بھی نوٹ بنایا جا سکتا ہے
301|محراب
302|آرپ
303|آرپ گیٹ
304|آرپ لیچ
305|آرپ آکٹیو
306|آرپ ریٹ
307|آرپ سوئنگ
308|آرپیجیئیٹر ریٹ
309|فنکار
310|جیسا ہے
311|جب تک چلے
312|جیسا بجایا
313|پری سیٹ کے طور پر
314|جیسا ریکارڈ ہوا
315|غیر متناسب
316|آخر میں
317|زیادہ سے زیادہ
318|پلے ہیڈ پر
319|شروع میں
320|کرسر پر
321|اٹیک
322|اٹیکس
323|اٹینیو ورٹر
324|چینل کا آڈیو
325|صرف آڈیو
326|آٹو
327|آٹو M
328|آٹومیٹ (چینل
329|چینل آٹومیٹ کریں
330|اوسط
331|محور
332|B کا حصہ
333|واپس
334|پیچھے کی طرف
335|توازن
336|بینڈ
337|بینڈ پاس
338|بینک
339|بار
340|بارز
341|بنیادی آواز
342|بیس
343|بیٹ
344|بیٹس
345|پہلے
346|پہلے (پلے ہیڈ پر ٹریک)
347|پہلے/بعد: کسی عمل کا پیش منظر
348|گھنٹی
349|نیچے
350|مارکرز کے درمیان
351|مارکرز کے درمیان
352|دو قطبی
353|بٹس
355|آمیزہ
356|نیلا
357|بلوز
358|بوسٹ
360|BPM
361|روشن
362|روشن جگہ
363|چمک
364|لائیں
365|بھورا
366|بس
367|بائی پاس
368|کیبلز
369|گرجا گھر
370|چھت
371|درمیان
372|سینٹ
373|چینل
374|چیمبر
375|امکان
376|امکان A
377|امکان B
378|تبدیل شدہ
379|افراتفری
380|بے ترتیب
381|Charon پری سیٹس
382|چوک
383|منتخب کریں
384|سیمپل فولڈر منتخب کریں…
385|کورڈ
386|کورس
387|کروم.
388|کرومیٹک
389|کلاسک
390|کٹ صاف کریں
391|اینویلپ صاف کریں
392|اس کے اسٹیپ صاف کریں
393|نشان صاف کریں
394|کلک
395|کلپ لیول
396|کلاک
397|کلاک ڈیوائیڈر
398|بادل
399|رنگ
400|رنگ
401|رنگ کس سے
402|تبصرہ
403|کمپریسر
404|مستقل
405|کنوولیوشن
406|کنوولور
407|ربط
408|گنتی
409|راستہ
410|کراپ
411|کچلیں
412|کرشر
413|کرو
414|حسب ضرورت
415|کٹ پھیلاؤ
416|تیز ہونے پر کاٹیں
417|کٹ آف
418|کٹس
420|CV مقدار
421|ڈیمپنگ
422|تاریک جگہ
423|dB/آکٹیو
424|ڈی ایسر
425|ڈیکے
426|ڈیفالٹ
427|حذف
428|نشان حذف
429|پوائنٹ حذف
430|پوائنٹ حذف
431|ڈیلے
432|ڈیلے ٹائم
433|کون سا پری سیٹ حذف کریں
434|حذف ہو گیا
435|کثافت
436|گہرائی
437|گہرائی ڈیکے
438|گہرائی ہولڈ
439|پہچانیں
440|ڈی ٹیون
441|انحراف
442|پھیلاؤ
443|ڈسٹورشن
444|ڈیتھر (16 اور 24 بٹ)
445|تقسیم کریں
446|تقسیم
447|ڈورین
448|ڈاٹڈ
449|نیچے
450|بنایا گیا
451|ڈرائیو
452|ڈرون
453|نکالیں
454|ڈکنگ
455|ڈپلیکیٹ
456|ڈپلیکیٹ ہوا:
457|ڈائنامک EQ
458|ڈائنامکس
459|ہر ایک
460|ابتدائی عکس
461|گونج
462|کنارہ اِن
463|کنارہ آؤٹ
464|کنارے
465|ترمیم شدہ
466|ورنہ
467|خالی
468|اختتام
469|اختتام پلے ہیڈ پر
470|صرف انجن کی رفتار (تقریباً 1 منٹ)
471|جوڑ
472|اینو.
473|اینویلپ مقدار
474|اینویلپ چکر
475|اینویلپ گہرائی
476|اینویلپ فیز
477|اینویلپ شکل
478|اینویلپ کس پر
479|اینویلپ
480|اینویلپس
481|EQ
482|برابر
483|برابر پاور
484|اقلیدسی
485|واقعات کس سے
486|ہر
487|ہر 2 اسٹیپ
488|ہر 4 اسٹیپ (بیٹ پر)
489|ہر 8 اسٹیپ
490|ہر اسٹیپ
491|ایکسائٹر
492|قوت نمائی
493|یہاں ایکسپورٹ کریں
494|ایکسپورٹ… (فولڈر منتخب کریں)
495|ایکسپورٹ… (جگہ منتخب کریں)
496|انتہائی
497|ضرب
498|فیڈ
499|گراوٹ
500|خاندان
501|تیز
502|FB ڈرائیو
503|FB اونچا
504|FB نیچا
505|فیڈبیک
506|فیڈبیک R
507|گروو
509|پیڈ بھریں
510|فلٹر ڈیلے
511|فلٹر ہولڈ
512|فلٹرز
513|کلپ کو فٹ کریں
514|ہموار
515|پلٹیں
516|فلٹر
518|FM گہرائی
519|فولڈ
520|پیروی کریں
521|فالوور
522|بھول جائیں
523|فریکٹل
524|فریم
525|فریم فی سیکنڈ۔
526|چھوٹے ہوئے فریم
527|آزاد
528|آزاد (وقت ms میں)
529|منجمد
530|منجمد (پلے ہیڈ رکا ہوا)
531|یہاں منجمد
532|منجمد:
533|فریکوئنسی
534|سے
535|ایک ٹریک سے
536|ایک ٹریک سے:
537|بار سے
538|منجمد شدہ
539|مکمل
540|مکمل جانچ — لمبی (تقریباً 12 منٹ: حرارت، سست روی، میموری)
541|مکمل جانچ — فوری (تقریباً 4 منٹ)
542|FX
543|FX ترمیم
544|FX مکس
545|گین B
546|گاما
547|وقفہ
548|گیٹ
549|گیٹ ٹول
550|گاؤس
551|گلائیڈ
552|گلس.
553|جوڑ:
554|گرین
555|گرین پوزیشن
556|گرین سائز
557|گرینز
558|گرین سائز
559|گرینولر
560|گرینولیشن
561|ہرا
562|نمو
563|ہاس
564|ہال
565|ہین
566|تیز
567|ہارڈ کلپ
568|ہارمونک
569|ہارمونک مائنر
570|ہارمونکس
571|ہم آہنگی
572|پوشیدہ
573|اونچا
574|اونچا ڈیکے
575|اونچا گین
576|ہائی شیلف
577|اونچا تھریشولڈ
578|ہائی پاس
579|تاریخ
580|ضربیں
581|ہولڈ
582|کتنی دیر
583|کلپ کیسے بجے
584|HP
585|رنگت
586|انسانی
587|ہائبرڈ
588|I (آہستہ)
589|I + II (تیز چمک)
590|II (گہرا)
591|امپلس رسپانس
592|اِن
593|اِن کرو
594|بینک میں
595|ان پٹ
596|داخل کریں
597|انسرٹس (ترتیب سے؛ سگنل ہر ایک سے گزرتا ہے)
598|مداخلت
599|وقفہ
600|نوٹس میں
601|الٹا
602|الٹا کریں
603|انورٹر
604|IR
605|IR لمبائی
606|IR الٹا
607|IR آغاز
608|خالی ہے
609|موجود نہیں
610|دورانیہ
611|آئٹم
612|آئٹمز
613|اپنا (ساؤنڈ فونٹ یا پیچ)
614|ہر کی پر اپنا
615|جٹر
616|جوڑیں
617|جوڑ
618|kbit/s
619|بینک میں رکھیں
620|چلاتے وقت رکھیں
621|انتخاب رکھیں
622|اونچی کی
623|نیچی کی
624|کی ٹریک
625|کی: خود
626|kHz
627|کٹ لیول
628|نی
629|لیڈر
630|لیچ
631|لیئر مکس
632|لیئر پچ
633|سیکھیں
634|دونوں پر بایاں
635|لیگاٹو گلائیڈ
636|لمبائی
637|لیول A
638|لیول B
639|لیول کس سے
640|لیولز
641|LFO
642|LFO ڈیلے
643|LFO گہرائی
644|LFO حرکت دیتا ہے
645|LFO ریٹ
646|LFO شکل
647|LFO سنک
648|LFO ویو
649|تیز ہونے پر اٹھائیں
650|دھیمی ہونے پر اٹھائیں
651|روشنی
652|لِمٹر
653|لکیری
654|لکیری گہرائی
655|لکیری FM
656|لکیری
657|لنک
658|سنیں
659|لاک
660|لوکرین
661|لاگ
662|لاجسٹک
663|اس سے لمبا
664|سب سے لمبا
665|لک اہیڈ
666|نیچا
667|نیچا / درمیانی
668|نیچا ڈیکے
669|نیچا گین
670|لو شیلف
671|نیچا تھریشولڈ
672|لو پاس
673|LP
674|LUFS
675|لیول پھیلاؤ
676|لیڈین
677|M پین
678|جادو
679|مقناطیس
680|بجلی کی گونج
681|میجر
682|میجر پینٹاٹونک
683|ایک بنائیں
684|میک اپ
685|میلٹ
686|نقشہ
687|نشان لگائیں
688|نشان ▶
689|◀ نشان
690|نشانات
691|ماسٹر
692|ماسٹر · ٹیمپو
693|ماسٹر · والیوم (مکس)
694|ماسٹرنگ
695|ملائیں
696|زیادہ سے زیادہ لمبائی
697|پیمائش کریں
698|میلوڈک مائنر
699|دھات
700|میٹر · ماسٹر M
701|مائیکرو فیڈ
702|درمیانی / اونچا
703|مڈ / سائیڈ
704|درمیانی گین
705|درمیانی تھریشولڈ
706|MIDI
707|کم از کم خاموشی
708|مائنر
709|مائنر پینٹاٹونک
710|مکس
711|مکسولیڈین
712|موڈ
713|موڈ گہرائی
714|موڈ ریٹ
715|موڈ
716|موڈ ڈیفالٹ
717|موڈ:
718|موڈز
719|ماڈیولیشن
720|مونو
721|ms
722|ماسٹر
723|ملٹی بینڈ
724|ضرب
725|قریب ترین
726|نئی لمبائی
727|ٹیمپلیٹ سے نیا پروجیکٹ
728|اگلا
729|ابھی کوئی کیبل نہیں
730|ابھی کوئی کلپ نہیں
731|کوئی تصویر نہیں
732|کوئی انسرٹ نہیں: نیچے ایک شامل کریں۔
733|کسی Kadavra ٹریک میں آڈیو نہیں
734|کوئی نوٹ منتخب نہیں: ٹریکر یا پیانو رول میں ایک پر ٹیپ کریں
735|کوئی پوائنٹ نہیں: کنٹرول کی اپنی قدر استعمال ہوتی ہے۔
736|کوئی مسئلہ نہیں ملا
737|ابھی کوئی سیمپل نہیں۔
738|کچھ منتخب نہیں
739|ابھی کوئی ساؤنڈ فونٹ نہیں
740|ابھی کوئی اسپیکٹرم نہیں
741|کسی ٹریک میں آڈیو نہیں
742|کوئی ویڈیو نہیں
743|شور
744|شور کا پروفائل
745|عام
746|نارملائز
747|نوچ
748|نوٹ
749|نوٹ بینڈ
750|نوٹ ایکسپریشن
751|بنائے اور بجائے گئے نوٹس اسکیل میں رہتے ہیں
752|کچھ نہیں
753|مارکرز کے درمیان کچھ نہیں
754|کچھ نہیں بدلتا
755|مکس میں کچھ نہیں بج رہا
756|ایکسپورٹ کرنے کو کچھ نہیں
757|مکس کرنے کو کچھ نہیں
758|بجانے کو کچھ نہیں
759|کچھ ریکارڈ نہیں ہوا
760|اب Kadavra میں
761|آکٹیو
762|میں سے
763|بار کا
764|بند
765|بند (خاموش)
766|آف بیٹس (ہر جوڑے کا دوسرا)
767|بند: خاموشی
768|آفسیٹ
769|ٹھیک ہے
770|پرانے پروجیکٹس
771|آن
772|آن (ٹریکر، پیانو رول…)
773|ٹریک پر
774|آن: الٹا
775|آن: کرسر وہیں رہتا ہے
776|ایک بار، آخر تک
777|آن سیٹس
778|ابھی کھولیں
779|عمل
780|ترتیب
781|اصل
782|اصل
783|آؤٹ
784|آؤٹ کرو
785|آؤٹ پٹ
786|آؤٹ پٹ اور سینڈز
787|آؤٹ پٹ:
788|اوورلیپ
789|اوور رائٹ
790|اوورلیپ لمبائی
791|اوورلیپ حد
792|پیڈ
793|پین
794|پین A
795|پین B
796|پین کس سے
797|پینک
798|پیننگ
799|پیچ
800|پیک
801|پیڈل
802|پینٹا
803|فی بیٹ
804|بجائیں
805|فیز
806|فیز ڈیلے
807|فریجین
808|آواز میں بدلنے کے لیے ایک تصویر منتخب کریں
809|تصویر
810|ٹکڑے
811|پنگ
812|پنگ الٹا
813|گلابی
814|پچ اوپر
815|پچ نیچے
816|پچ رینڈم
817|پلیٹ
818|پلک
819|چھیڑا گیا تار
820|پولیرٹی
821|پولی ·
822|پوزیشن
823|پوسٹ
824|پاور
825|پری
826|پری ڈیلے
827|پری ڈیلے
828|پری سیٹ
829|اس سیشن کے پری سیٹس
830|پچھلا
831|پچھلا
832|آرپ کو نوٹس میں لکھیں
833|اسے نوٹس میں بدلیں
834|امکان
835|امکان
836|پروفائل
837|پروجیکٹ حذف ہو گیا
838|پروجیکٹ ایکسپورٹ ہو گیا
839|پروجیکٹ امپورٹ ہو گیا:
840|پلس
841|پلس کی چوڑائی
842|پلسز
843|پمپ
844|PWM
845|معیار
846|کوانٹ.
847|کوانٹائز
848|کوانٹائز
849|کوانٹائزر
850|قطار میں:
851|R / سائیڈ
852|صرف R
853|L / مڈ
854|L / مونو
855|صرف L
856|ریک
857|ریمپ
858|رینڈم
859|حد
860|ریچٹ
861|ریٹ
862|ریٹ موڈ
863|تناسب
864|خام شور
865|پڑھ رہا ہے…
866|ریکارڈ
867|ریکارڈ شدہ
868|آؤٹ پٹ ریکارڈ ہوا:
869|مستطیل
870|ریکٹیفائی
871|سرخ
872|سرخ−نیلا
873|کم کریں
874|ریجن
875|ریجنز
876|ریلیز
877|ہٹائیں (گانوں میں ان کی کاپی رہتی ہے)
878|بس ہٹائیں
879|چینل رینڈر کریں
880|بدل دیں
881|ریزو
882|چلاتے وقت ری سیٹ
883|ریزو
884|ریزو ڈیمپ
885|ریزو تناسب
886|ریزو گونج
887|ریزو ٹیون
888|ریزولوشن
889|ریزوننس
890|ریزونیٹر
891|ریزونیٹر تناسب
892|ردعمل
893|وقفہ
894|بحال کریں
895|ری ٹریگر
896|الٹا
897|ریورب
898|دونوں پر دایاں
899|گونج
900|رپل
901|اٹھان
902|اٹھان-گراوٹ
903|RMS
904|رینڈم پڑھنا
905|رول پچ
906|رول ویلوسٹی
907|کمرہ
908|کمرہ (ڈیکے، سائز اور باقی سیٹ کرتا ہے)
909|گھمائیں
910|راستہ
911|قطاریں
912|قطار / بیٹ
913|فی بیٹ قطاریں (پیانو رول کا گرڈ)
914|قطار/بیٹ
915|قطار…
916|RT60
917|چلائیں
918|S-کرو
919|Safo پری سیٹس (لوپ اور لمبائی وہی رہتی ہے)
920|سیمپل ریٹ
921|بینک کے سیمپلز
922|سیچوریشن
923|یہاں اس نام سے محفوظ کریں…
924|پری سیٹ محفوظ کریں
925|سا
926|اسکیل لاک
927|اسکین
928|اسکرب: بند
929|اسکرب: آن
930|دوسرا سورس (دوسرا ٹریک)
931|سیڈ
932|سیڈ کا
933|پہلے ایک ریجن منتخب کریں
934|انتخاب
935|سیمی ٹونز
936|Sapphire کو بھیجیں (نیا آڈیو چینل)
937|سینڈ → B
938|سینڈز کو بس چاہیے: اوپر + بس۔
939|حساسیت
940|حساسیت
941|ترتیب
942|سیکوینسنگ
943|شکل
944|اس پوائنٹ سے شکل
945|شکل…
946|کھسکائیں
947|چھوٹا کریں
948|سب سے چھوٹا
949|دکھایا گیا
950|شفل
951|سائیڈ
952|خاموشی کی لمبائی
953|خاموشی کا فرق
954|خاموشی
955|خاموش حصے
956|خاموش
957|سائن
958|سائز
959|سائز کا فرق
960|سلیو
961|سلائس
962|بریک کاٹیں: اسے کاٹیں
963|بریک کاٹیں…
964|سلائسز A
965|سلائسز B
966|سلائسز کس سے
967|ڈھلوان
968|سمیئر
969|ہموار
970|ہلکی
971|سافٹ کلپ
972|سولو
973|آواز
974|ساؤنڈ فونٹس
975|بینک کے ساؤنڈ فونٹس
976|ساؤنڈ فونٹ…
977|آوازیں
978|سورسز
979|جگہ
980|اسپیک.
981|اسپیکٹرل
982|اسپیکٹرل: اس لمحے کا اسپیکٹرم تھما ہوا، ایک نرم پیڈ
983|گرین: ایک مختصر گرین دہرایا، رکے ہوئے ٹیپ کی طرح
984|بول چال
985|رفتار
986|رفتار کی مقدار
987|مرغولہ
988|الگ (صرف بینڈ)
989|چینل الگ کریں
990|اسپرے
991|پھیلاؤ
992|اسپرنگ
993|اسکوائر
994|سورس
995|معیاری
996|آغاز
997|آغاز پلے ہیڈ پر
998|اسٹیپ
999|اسٹیپ لمبائی
1000|اسٹیپ سیکوینسر
1001|اسٹیپس
1002|اسٹیپس میں سے
1003|اسٹیپس ›
1004|‹ اسٹیپس
1005|اسٹیریو
1006|اسٹیریو موڈ
1007|سیدھا
1008|ضرب
1009|ضرب کا لیول
1010|تار
1011|اسٹوڈیو
1012|اسٹٹر
1013|سب
1014|مجموعہ
1015|دونوں پر مجموعہ
1016|سسٹین
1017|ادلا بدلی
1018|سویل
1019|سوئنگ
1020|تناسب
1021|سنک
1022|سسٹم
1023|ٹیگز (خالی: کچھ نہیں لکھا)
1024|ٹیل
1025|اتاریں
1026|ٹیپ
1027|ٹیپ ڈیلے
1028|ٹیپ: اپنی رفتار؛ پچ سے رفتار بدلتی ہے
1029|ٹیپس
1030|ہدف
1031|ٹیمپلیٹ محفوظ ہوا:
1032|ٹیمپلیٹ:
1033|ٹیمپو
1034|ٹیمپو بلاک
1035|بریک
1036|کلپ
1037|ساؤنڈ فونٹ کا اپنا
1038|گانے کا اپنا · ↕ کھینچیں یا ٹائپ کریں
1039|پروجیکٹ کا · ↕ کھینچیں یا ٹائپ کریں
1040|یہ انجن ابھی دستیاب نہیں۔
1041|تھریشولڈ
1042|تھریشولڈ
1043|جھکاؤ
1044|ٹمبر
1045|وقت
1046|بار
1047|تک
1048|بار تک
1049|بارز میں
1050|کلپ بورڈ پر
1051|Kadavra میں
1052|پلے ہیڈ پر
1053|قطاروں میں
1054|▏ پر
1055|ٹون
1056|TPDF: پہلے ہر ایکسپورٹ یہی استعمال کرتا تھا۔ تقریباً ہر چیز کے لیے درست۔
1057|ٹرانزیئنٹ
1058|ٹرانزیشنز
1059|ٹرانسپورٹ
1060|ٹرانسپوز
1061|ٹریمولو
1062|مثلث
1063|مثلث
1064|ٹریگر
1065|ٹرم
1066|ٹرپلٹ
1067|ٹرو پیک
1068|ٹیون
1069|دو نئے ٹریکس
1070|پلے ہیڈ کے نیچے
1071|یونیسن
1072|اوپر
1073|اوپر-نیچے
1074|افادیت
1075|تبدیلی
1076|بدلیں
1077|وسیع
1078|VCA
1079|VCO
1080|ویل.
1081|ویلوسٹی اوپر
1082|ویلوسٹی نیچے
1083|وائبریٹو
1084|ویڈیو · ٹریک
1085|منظر
1086|بنفشی
1087|ووکوڈر
1088|آواز کا موڈ
1089|آواز کا فیز
1090|حرفِ علت
1091|رینڈم واک
1092|دیوار
1093|وارپ (ٹیمپو)
1094|وارپ: ٹیمپو کی پیروی کرتا ہے
1095|ویو
1096|ویوفارم
1097|ویوٹیبل
1098|ویٹ
1099|کہاں
1100|سفید
1101|پورا
1102|ہول ٹون
1103|پورا ٹریک
1104|چوڑا (پوری آواز)
1105|چوڑائی
1106|ونڈو
1107|آڈیو کے ساتھ (کسی بھی فون پر کھلتا ہے)
1108|بغیر آڈیو (چھوٹا: جہاں کھولا جائے وہاں آوازیں تلاش ہوتی ہیں)
1109|کس پر کام کرتا ہے
1110|زیادہ سے زیادہ
1111|واؤ
1112|ریپ
1113|لکھیں
1114|کراس فیڈ
1115|· مقرر
1116|· کٹ
1117|· مزید ترامیم
1118|· الٹا
1119|· قطار
1120|· اسکین
1121|· ● آٹومیشن تیار
1122|‹ واپس
1123|→ روشن ان پٹ
1124|→ مارکرز
1125|→ مارکرز + ٹیمپو
1126|▶ A پہلے
1127|▶ B بعد
1128|▶ ویڈیو · ٹریک
1129|○ میٹرونوم
1130|● میٹرونوم
1131|● ریکارڈ
1132|+dB
1133|−dB
1134|مارکر
1135|پوائنٹ
1136|قطار
1137|سینڈ
1138|پروجیکٹس فولڈر کی اجازت دیں
1139|بغیر انسٹرومنٹ کا پرانا چینل
1140|آٹومیشن موڈ
1141|B/A نقشہ
1142|نیچے کو مڑا
1143|اوپر کو مڑا
1144|انتخاب کنندہ نہیں کھل سکا:
1145|ریکارڈنگ نہیں لکھی جا سکی:
1146|یہ رپورٹ کاپی کر کے بھیجیں؛ اسی سے مسئلہ حل ہو سکتا ہے۔ ڈیوائس سے خود بخود کچھ نہیں جاتا۔
1147|نتیجہ لاگو نہیں ہو سکا:
1148|پڑھا نہیں جا سکا
1149|پروجیکٹ نہیں کھل سکا:
1150|سمت
1151|انجن کی رفتار (تقریباً 1 منٹ)
1152|ماسٹر کے ہر پیرامیٹر کی اپنی قطار ہے
1153|جو کچھ بجتا ہے
1154|کوئی ماڈیول نہیں
1155|پروجیکٹ ایکسپورٹ:
1156|FFT سائز
1157|فائلیں
1158|مکمل جانچ — لمبی (تقریباً 12 منٹ)
1159|مارکرز کے درمیان کوئی آڈیو نہیں
1160|پروجیکٹ امپورٹ:
1161|اندرونی ریکارڈنگ ناکام:
1162|Kadavra بھرا ہوا ہے: مکس کے لیے ایک ٹریک منتخب کریں
1163|کی: T
1164|بایاں
1165|دایاں
1166|بایاں / دایاں
1167|لائیو Safo کو منتخب ٹریک پر آڈیو چاہیے (یا مائیکروفون ان پٹ استعمال کریں)
1168|لاؤڈنس ہدف
1169|merge: ٹریک B منتخب کریں (آڈیو والا دوسرا ٹریک)
1170|merge: آڈیو والا کوئی اور خالی ٹریک نہیں
1171|merge: شامل کرنے کو آڈیو والا کوئی اور ٹریک نہیں
1172|merge: B کے طور پر استعمال کے لیے دوسرے ٹریک پر آڈیو رکھیں
1173|merge: زیادہ سے زیادہ سات سورس
1174|merge: ٹریک A (منتخب) کو آڈیو چاہیے
1175|مائیکروفون شروع نہیں ہو سکا
1176|نیا پروجیکٹ:
1177|ڈیتھر نہیں: پہلے سے 16 یا 24 بٹ آڈیو کے لیے درست؛ دھیمے فیڈز میں دانے آ سکتے ہیں۔
1178|اس سیشن میں کوئی پری سیٹ نہیں: پری سیٹ محفوظ کریں سے پیچ اس کے نام سے رکھا جاتا ہے۔
1179|ابھی کوئی سیمپل فولڈر نہیں: اپنی آوازوں والے فون کے فولڈر منتخب کریں (WAV، MP3، FLAC، OGG، M4A…)۔
1180|مارکرز کے درمیان کسی ٹریک میں آڈیو نہیں
1181|کسی ٹریک میں ویڈیو نہیں: پہلے ایک ویڈیو فائل امپورٹ کریں
1182|ابھی کچھ نہیں۔ ایک ‎.sf2‎ امپورٹ کریں: یہ ہر گانے کے لیے یہیں رہے گا۔
1183|ابھی کچھ نہیں۔ ایک آڈیو فائل امپورٹ کریں یا کسی ٹریک سے لیں: یہ ہر گانے کے لیے یہیں رہے گی۔
1184|لوڈ نہیں ہوا:
1185|نوٹ کی لمبائی
1186|اس ماڈیول میں کچھ بھی آٹومیٹ نہیں ہو سکتا
1187|پیک ہولڈ
1188|چلانے میں خرابی:
1189|اس پروجیکٹ اور اس کے آڈیو کو ہمیشہ کے لیے ہٹانے کے لیے دوبارہ حذف دبائیں
1190|ریکارڈنگ ناکام:
1191|کرو بنانے کے لیے ایک نوٹ منتخب کریں (ٹریکر یا پیانو رول)
1192|سیشن ریٹ
1193|شیپڈ: 5 kHz سے نیچے تقریباً 16 dB کم شور، 12 kHz سے اوپر زیادہ۔ 16 بٹ ماسٹر کے لیے۔
1194|دکھائیں
1195|سائیڈ چین
1196|slicer: منتخب ٹریک کو آڈیو چاہیے
1197|آواز آؤٹ پٹ
1198|سورس B
1199|اسپیکٹرم اوسط
1200|تقسیم: پلے ہیڈ منتخب ٹریک کے کسی ریجن پر نہیں
1201|سیشن ریٹ بدلنے کے لیے چلانے سے متعلق کام (ریکارڈنگ، لائیو، مانیٹر، پروسیسنگ) روکیں
1202|پہلے مائیکروفون ریکارڈنگ روکیں
1203|پہلے ریکارڈنگ روکیں
1204|پہلے ٹائم لائن پر ایک ریجن پر ٹیپ کریں
1205|زیرِ ترمیم پیٹرن رکھنے کے لیے یہاں ٹیپ کریں
1206|ٹیمپو کرو آن
1207|وہ نتیجہ اب موجود نہیں
1208|ایپ کا بینک: ہر گانے میں
1209|مائیکروفون کی اجازت نہیں ملی: ریکارڈنگ اور لائیو ان پٹ کو اس کی ضرورت ہے
1210|کھلا پروجیکٹ حذف نہیں ہو سکتا: پہلے کوئی اور کھولیں
1211|پروجیکٹ مکمل طور پر حذف نہیں ہو سکا
1212|منتخب ٹریک میں آڈیو نہیں
1213|سیشن محفوظ نہیں ہو سکا:
1214|سیشن بھرا ہوا ہے: مکس یہاں رکھیں (اس کا آڈیو بدل جائے گا)
1215|اس انجن کو منتخب ٹریک پر آڈیو چاہیے
1216|تقریباً 3 منٹ سے لمبا ٹریک (اسٹیریو): لائیو Safo اسے اسٹوریج سے پڑھتا ہے اور اٹک سکتا ہے
1217|velazquez: پہلے ایک تصویر منتخب کریں
1218|wagner: کنوولیوشن کے لیے ایک امپلس رسپانس (WAV) امپورٹ کریں
1219|wagner: مکس 0، کرنے کو کچھ نہیں
1220|heisenberg: مکس 0 اور شکل بند، کرنے کو کچھ نہیں
1221|charon: بدلنے کو کچھ نہیں (سب بینڈ ہموار یا بند)
1222|جاری کام کا انتظار کریں
1223|پہلے جاری کام کا انتظار کریں (یا ریکارڈنگ روکیں)
1224|پہلے جاری کام کا انتظار کریں
1225|جاری کام ختم ہونے تک انتظار کریں
1226|وارپ: کلپ تک کھینچا گیا — ٹیمپو کے ساتھ، پچ الگ
1227|پہلے زیرِ التوا نتیجہ لاگو، ایکسپورٹ یا ترک کریں: بینچ مارک پروسیسنگ کی جگہ لیتا ہے
1228|پہلے زیرِ التوا نتیجہ لاگو، ایکسپورٹ یا ترک کریں: جانچ پروسیسنگ کی جگہ لیتی ہے
1229|−14 LUFS · اسٹریمنگ
1230|−16 LUFS · پوڈکاسٹ
1231|−23 LUFS · نشریات
1232|−9 LUFS · بلند ماسٹر
1233|اٹیکس → مارکرز
1234|کٹ پر کراس فیڈ
1235|کلک ہٹائیں
1236|کلپنگ ٹھیک کریں
1237|گنگناہٹ ہٹائیں
1238|پاپ اور جھٹکے دار شور ہٹائیں
1239|اینویلپ پوائنٹ
1240|ایکسپینڈر
1241|فیڈز
1242|دورانیے میں فٹ کریں
1243|ایک فائل میں جوڑیں
1244|مونو → اسٹیریو
1245|نوائز گیٹ
1246|شور کم کریں
1247|پچ (دورانیہ وہی)
1248|DC آفسیٹ ہٹائیں
1249|دہرائیں
1250|رمبل فلٹر
1251|رفتار اور پچ (ٹیپ)
1252|اسٹیریو → مونو فائل
1253|ٹیمپو (پچ وہی)
1254|آواز کی صفائی
1255|ایکسپریشن
1256|اسٹریچ
"""

    private const val MANUAL_UR_1 = """
473a0aae|# Kadavra — رہنما کتاب (v{v})
f8e07987|یہ ایپ کے اپنے ماڈیولز، صفحات اور کنٹرولز کی تفصیل سے بنی ہے۔ ایپ میں: کسی ماڈیول کے پینل میں ? دبائیں۔
305fe230|## بنیادی استعمال
dce3f13d|- **ٹریکس** سب سے اوپر ہوتے ہیں: (+) سے ایک شامل کریں اور اس کی قسم چنیں — Kadavra (آڈیو اور اس کے ماڈیولز)، Lambda (شور، ڈرون، تصاویر)، Sapphire (کمپوزیشن)۔ منتخب ٹریک کا سیشن طے کرتا ہے کہ پینل میں کون سے ماڈیول ملیں گے۔
53cd9d57|- **ماڈیولز** اوپر ‹ › سے چنے جاتے ہیں۔ ہر ایک کے صفحات (ٹیبز) ہوتے ہیں اور پہلے اس کے اہم کنٹرول دکھتے ہیں؛ ان کے نیچے **مزید دکھائیں** ہر صفحہ، گروپ اور کنٹرول کھول دیتا ہے (**کم دکھائیں** انہیں بند کرتا ہے؛ ہر ماڈیول کے لیے یاد رہتا ہے)۔ پینل اسکرین سے لمبا ہو تو اسکرول ہوتا ہے۔ اسکرین پر کوئی ٹپ نہیں آتی (0.75): شک ہو تو **?** — ہر ماڈیول کے اوپر اور Sapphire کی اوپری قطار میں — یہ رہنما کتاب کھولتا ہے۔ سلائیڈر پر دو بار ٹیپ کرنے سے وہ اپنی ڈیفالٹ قدر پر آ جاتا ہے، اور کھینچتے وقت اس کی قدر اوپر تیرتی دکھتی ہے (انگلی سلائیڈر سے دور لے جانے پر باریک قدموں کے لیے "باریک" لکھا آتا ہے)۔
10610aa1|- **ویوفارم** (0.77) وہ جگہ ہے جہاں آڈیو میں ترمیم ہوتی ہے۔ **ٹیپ**: پلے ہیڈ وہاں چلا جاتا ہے۔ ایک انگلی سے **کھینچیں**: آگے پیچھے؛ دو انگلیوں سے: زوم۔ **کسی ریجن کو دیر تک دبائیں**: وہ منتخب ہو جاتا ہے — اس کے **کنارے** کھینچ کر ٹرم کریں، اس کے گول **فیڈ ہینڈل** (اوپری کونے) سے فیڈ سیٹ کریں، یا اسے **دیر تک دبا کر کھینچیں** تاکہ وہ منتقل ہو؛ کنارے دوسرے کناروں، پلے ہیڈ اور مارکرز سے جڑ جاتے ہیں۔ کہیں اور **دیر تک دبا کر کھینچیں**: وقت کا ایک انتخاب بنتا ہے، جس کے **کنارے** بھی کھینچے جا سکتے ہیں۔ انگلی قطار سے اوپر یا نیچے رکھ کر کنارہ یا فیڈ کھینچنے سے زیادہ باریکی ملتی ہے (اور جڑتا نہیں)۔ ویوفارم کے اوپر کے بٹن منتخب چیز کے مطابق بدلتے ہیں — ریجن (تقسیم، ڈپلیکیٹ، الٹا، گین، حذف…)، وقت کا انتخاب (فیڈ اِن، فیڈ آؤٹ، خاموشی، کراپ، ٹرم، کاپی، کٹ، پیسٹ، حذف، لوپ، نارملائز؛ پورا Twilight الگ ماڈیول ہے) — اور **⋯** سارے بٹن دکھاتا ہے۔ واپس کریں ↶ اور دوبارہ کریں ↷ ہمیشہ موجود رہتے ہیں؛ اسکرب ⚙ میں آن ہوتا ہے۔
0ea89635|- **Sapphire میں** (0.78) **واپس کریں** ↶ اور **دوبارہ کریں** ↷ ہمیشہ اوپری قطار میں ہوتے ہیں: ٹریکر، پیانو رول، چینل اور ماسٹر میں۔ چینل کی اسکرین پر نیچے ایک **کی بورڈ** ہے (**⌨ کیز** اسے کھولتا یا سمیٹتا ہے؛ یاد رہتا ہے): کئی انگلیوں سے کورڈ بجتے ہیں، پھسلتی انگلی راستے کی ہر کی بجاتی ہے؛ − اور + آکٹیو بدلتے ہیں، Vel بتاتا ہے کتنا زور سے بجے۔ آواز چینل کے انسٹرومنٹ، اثرات اور ماسٹر سے گزرتی ہے، اس لیے ہر تبدیلی فوراً سنائی دیتی ہے۔ پیانو رول میں ایک منتخب نوٹ کا اپنا لمبائی والا نقطہ ہوتا ہے؛ کئی ہوں تو انتخاب کے نچلے دائیں کونے کا ایک نقطہ ان کی مشترکہ لمبائی (یا "ملی جلی") دکھاتا ہے اور سب کو بدلتا ہے؛ اوپری دائیں کونے کا حلقہ انہیں تناسب سے کھینچتا ہے۔
af654300|- **چلانا** (0.81): ٹرانسپورٹ کے ساتھ والا بٹن بتاتا ہے کہ پلے بیک کیسے چلے گا — **→ آگے** آخر کے بعد بھی چلتا رہتا ہے جب تک آپ روکیں نہیں، **↺ لوپ** مواد (یا اختتامی مارکر) ختم ہونے پر وہیں لوٹتا ہے جہاں سے چلانا شروع ہوا تھا۔ ⟳ پہلے کی طرح مارکرز کے درمیان لوپ کرتا ہے۔
06dedf82|- **ٹریکر کے ہیڈرز** (0.81) میں **S** (سولو: صرف سولو والے چینل بجتے ہیں) اور **M** (خاموش) ہیں — 0.86 سے یہ ہلکے دھندلے شیشے کے دو گول بٹن ہیں، جو آن ہونے پر اپنے رنگ میں چمکتے ہیں؛ افقی ترتیب میں اسکوپ ہیڈر کا نچلا آدھا حصہ بھرتا ہے۔ چینل کی اسکرین پر S، M کے ساتھ ہے۔ پیانو رول میں انتخاب کے خانے میں کہیں بھی کھینچنے سے تمام منتخب نوٹس منتقل ہوتے ہیں۔
b75fb84b|- **ماسٹر کا کالم** (0.84) ٹریکر کا پہلا کالم ہے — بائیں (عمودی ترتیب میں) یا اوپر (افقی ترتیب میں)، ایک چینل جتنا چوڑا: اس کا نام اور اسکوپ؛ اس کی اسکرین کے لیے ہیڈر پر ٹیپ کریں۔ یہ چینل نہیں، اس لیے اسے نہ منتقل کیا جا سکتا ہے نہ ہٹایا، اور اس پر کھینچے گئے چینل اس کے فوراً بعد آ جاتے ہیں۔
f147978e|- **ماسٹر کا آٹومیشن، بلاکس میں** (0.85): ماسٹر کا اپنا کالم اس کے والیوم کے بلاکس رکھتا ہے — یعنی مکس (0.86)۔ اس کی کسی خالی جگہ پر ٹیپ: + یہاں بلاک (چار بیٹ، اس جگہ کے لیول پر)، یا ٹیمپو یا اثرات کے لیے + آٹومیشن قطار، ساتھ قطاروں (AUTO M) میں، چینل کی طرح۔ بلاک منتخب کرنے کے لیے ٹیپ کریں، بنانے کے لیے دوبارہ ٹیپ کریں؛ منتقل کرنے کے لیے کھینچیں؛ ترمیم، لمبائی، حذف کے لیے دبائے رکھیں۔ ایک قطار کے بلاکس ایک دوسرے پر نہیں چڑھتے؛ ان کے باہر کرو اپنی قدر پر رہتا ہے۔ پرانے ماسٹر کرو والے گانے کو ہر کرو کے لیے ایک بلاک ملتا ہے، اس کے پوائنٹس کے اوپر (آواز وہی)۔
d617af01|- **نیا گانا بغیر چینلز کے شروع ہوتا ہے** (0.87): ٹریکر کا **+** گانے کی ضرورت کی چیزیں ایک ایک کر کے شامل کرتا ہے — بلاک (نئے انسٹرومنٹ چینل پر، پلے ہیڈ پر)، آڈیو (نیا آڈیو چینل)، خالی چینل، ماسٹر پر مکس بلاک، یا ماسٹر آٹومیشن قطار۔ ہیڈرز مختصر نام دکھاتے ہیں: چینل کا اپنا نام، یا اس کا نمبر اور وہ کیا بجاتا ہے۔
88450121|- **ماسٹر چینل کی طرح کام کرتا ہے** (0.87): اس کی خالی جگہ پر ٹیپ کرنے سے وہی چھوٹا مینو آتا ہے — + بلاک (کالم میں مکس؛ قطار میں اسی قطار کا)، + آٹومیشن (ٹیمپو، اثرات)، پیسٹ؛ دبا کر منتقل کرنے سے اس کے بلاکس چینلز کے بلاکس کے ساتھ نشان زد ہوتے ہیں (ساتھ منتقل، کاپی اور حذف ہوتے ہیں)؛ منتخب بلاک کے آخر میں لمبائی والا نقطہ ہوتا ہے۔
2c5593c9|- **منظر** (0.87): مزید… ← منظر: سوئی کے ساتھ چلتا ہے (صرف گانا چلتے وقت؛ گرڈ پر انگلی رکھنے سے لمحہ بھر رکتا ہے) یا وہیں رہتا ہے جہاں آپ چھوڑیں۔ بلاک، انتخاب یا ترمیم پر ٹیپ کرنے سے منظر کبھی نہیں ہلتا، نہ ٹریکر میں نہ پیانو رول میں۔ کنارے کے قریب نام حروف کے کالم میں ٹوٹنے کے بجائے دھندلاتے کنارے کے نیچے آگے چلتے ہیں۔
2c942752|- **چینل کا کالم پورا اس کے بلاکس کا ہے** (0.85): دائیں طرف کی پتلی والیوم پٹی ہٹ گئی ہے۔ چینل کا والیوم باقی چیزوں کی طرح آٹومیٹ ہوتا ہے: + آٹومیشن ← مکس ← والیوم، اپنی الگ قطار میں۔
9c0723b4|- **بعد میں شامل کریں / پہلے شامل کریں** (0.85): چینل کا مینو (اس کا ہیڈر دبائے رکھیں، یا اس کی اسکرین کا ≡) اس کے فوراً بعد (دائیں طرف، یا افقی ترتیب میں نیچے) یا فوراً پہلے ایک خالی چینل شامل کرتا ہے۔
9e8a5ed6|- **نوٹ کے اختیارات** (0.85): کاپی، حذف، سنیپ، مزید… تب دکھتے ہیں جب کوئی نوٹ دبایا رکھا جائے، یا دو یا زیادہ نوٹس کے گروپ کے لیے — نوٹ بناتے یا ٹیپ کرتے وقت نہیں۔ یہ گروپ کے اسٹریچ حلقے اور لمبائی والے نقطے سے ہٹ کر تیرتے ہیں۔
90cf1f6a|- **بلاکس نشان زد کرنا** (0.84): ٹریکر کی گرڈ پر دبائے رکھیں اور انگلی چلائیں: جن بلاکس کے اوپر سے وہ گزرتی ہے وہ ساتھ نشان زد ہوتے ہیں (پہلے سے منتخب بلاک بھی شامل ہو جاتا ہے) اور ایک ہلکا خانہ انہیں گھیر لیتا ہے۔ اس خانے میں کہیں بھی کھینچنے سے سب ساتھ منتقل ہوتے ہیں، وقت میں اور چینلز کے درمیان (آٹومیشن بلاکس اپنی قطار میں رہتے ہیں)۔ ان کے بٹن (0.86): **کاپی** (جیسے رکھے ہیں)، **حذف**، **ہو گیا**؛ پھر خالی جگہ کے فوری مینو میں **پیسٹ** آتا ہے: پہلا بلاک وہاں، سب سے نچلا چینل اس چینل میں، باقی اپنی پرانی ترتیب سے۔ خالی جگہ پر ٹیپ انہیں چھوڑ دیتا ہے؛ کسی بلاک پر ٹیپ صرف اسے منتخب کرتا ہے۔ بغیر ہلائے دبا کر چھوڑنے پر بلاک اب بھی اپنا مینو کھولتا ہے، اور خالی جگہ اپنا فوری مینو۔
4ddf678e|- **چلتے وقت بنانا** (0.84): گانا چلتے وقت پیانو رول میں بنائے یا منتقل کیے گئے نوٹس خاموش رہتے ہیں (سوئی پہنچنے پر بجتے ہیں)؛ رکے ہونے پر، نوٹ اوپر نیچے کھینچتے وقت ہر بار ایک رہنما نوٹ بجتا ہے۔ **↺ لوپ** آخری بلاک ختم ہوتے ہی لوٹ آتا ہے؛ اگر اس کے بعد کی خاموشی میں شروع کیا جائے تو وہ خاموشی پہلے ایک بار بجتی ہے۔
5a8b65d0|- **Sapphire کے چینل** خالی شروع ہوتے ہیں۔ ٹریکر میں چینل کے ہیڈر پر ٹیپ کر کے اس کی اسکرین کھولیں اور **+ شامل کریں** سے ماڈیول ڈالیں: انسٹرومنٹ (Kadavra Console، آسیلیٹر، FM سنتھ، چھیڑا گیا تار، سیمپلر، SoundFont، ڈرم مشین، ماڈیولر پیچ)، آرپیجیئیٹر، اثرات۔ ہر ماڈیول اوپر سے نیچے اپنی جگہ پر آواز میں شامل ہوتا ہے، کچھ بھی بدلا نہیں جاتا: اثر صرف اپنے سے پہلے والی چیز پر لگتا ہے، اس لیے آسیلیٹر ← Wagner ← آسیلیٹر میں دوسرا آسیلیٹر بغیر اثر کے بجتا ہے۔ ترتیب بدلنے کے لیے خانہ کھینچیں؛ اس کا ≡ کاپی کرتا ہے (کسی بھی چینل پر + شامل کریں سے پیسٹ کریں)، ڈپلیکیٹ کرتا ہے یا ہٹاتا ہے۔
89461f34|- **Kadavra Console** (0.63): + شامل کریں ← Kadavra Console — ایپ کا اپنا ساؤنڈ بینک، گول اور نرم، گیم کنسول جیسے 32 kHz پر: خاندان کے لحاظ سے 128 General MIDI انسٹرومنٹ (پیانو، کرومیٹک پرکشن، آرگن، گٹار، بیس، اسٹرنگز، اینسیمبل، براس، ریڈ، پائپ، سنتھ لیڈ، پیڈ اور اثرات، لوک ساز، پرکسیو، صوتی اثرات)، Kadavra کی آوازیں (Upright Piano، Glossy EP، Aqua Vibes، Bossa Nylon، Bossa Upright، Spiccato Strings، Breathy Flute، Aero Pad، Sky Choir، Glass Bell، Bubbles، Water Kalimba، Sparkle، Console Chirp) اور General MIDI ڈرم میپ پر تین کٹ (Console؛ Bossa، برش، کراس اسٹک اور سُردو کے ساتھ؛ Aero، پانی کے قطروں اور شیشے کے ساتھ)۔ یہ SoundFont ماڈیول کی طرح بجتا ہے (اینویلپ، ٹون، لیول)۔ یہ بینک کی SoundFont فہرست میں بھی ہے۔ اعتراف: پیانو، Alexander Holm کا Salamander Grand Piano V3 (CC-BY 3.0)؛ اسٹرنگز، براس، ووڈ ونڈ اور اپ رائٹ پیانو، Versilian Studios کا VSCO 2 Community Edition (CC0)؛ میلٹ، ہارپ، ہارپسی کورڈ، سیکس، کلمبا اور پرکشن، VCSL (CC0)؛ باقی سب Kadavra کا سنتھیسائز کیا ہوا ہے۔
c93b8052|- **Console Bank 2** (0.82): انسٹرومنٹ چھونے کے انداز کا جواب دیتے ہیں۔ پیانو میں چار ریکارڈ شدہ ڈائنامکس ہیں، ٹھوکے اور چھیڑے جانے والے انسٹرومنٹ میں ہلکی اور گہری ضرب، ریکارڈنگز میں دھیمے اور تیز ٹیک: آہستہ بجائیں تو صرف لیول نہیں، آواز ہی بدل جاتی ہے۔ اسٹرنگز، براس اور ووڈ ونڈ اب ریکارڈنگز ہیں۔ ٹیلیفون دبائے رکھنے تک بجتا ہے؛ پرانا والا Console Chirp ہے۔ پوری ویلوسٹی پر باقی تمام انسٹرومنٹ پہلے جیسے بجتے ہیں، اور پہلے بینک سے بنے گانے اسی کو رکھتے ہیں۔
8fdfb3d1|- **آٹومیشن چینل** (0.64): ٹریکر میں + آٹومیشن (خالی جگہ پر ٹیپ) چینل کے ساتھ ایک چینل جتنا چوڑا آٹومیشن چینل شامل کرتا ہے، اس کے کسی ایک پیرامیٹر کے لیے؛ اس کے ہیڈر پر AUTO اور وہ کیا بدلتا ہے لکھا ہوتا ہے، اور ایک شفاف لکیر پیرامیٹر کی ڈیفالٹ قدر دکھاتی ہے۔ اس کے بلاکس اپنا کرو دکھاتے ہیں؛ ترمیم اسے بنانے کے لیے کھولتا ہے: **✎ بنائیں** آن ہو تو انگلی پھیرنے سے کرو بنتا ہے، پوائنٹس سیدھی لکیروں سے جڑتے ہیں (انگلی کے پیچھے چلتا زگ زیگ، کبھی سیڑھی نہیں؛ جس پر سے گزرے وہ بدل جاتا ہے)، دو انگلیاں منتقل اور زوم کرتی ہیں؛ **✋ منتقل کریں** پہلے کی طرح ایک انگلی سے اسکرول کرتا ہے۔ ٹیپ سے پوائنٹ شامل ہوتا ہے، کھینچنے سے منتقل ہوتا ہے، دبائے رکھنے سے اس کی شکل بدلتی ہے (سیڑھی، لکیر، کرو)؛ ڈیفالٹ قدر آر پار شفاف لکیر کی طرح دکھتی ہے۔ 0.83 سے ڈیلے یا ریورب کی آٹومیٹڈ سیٹنگ پلے بیک کے اندر نہیں بلکہ اس کے ساتھ حساب ہوتی ہے، اس لیے چلتی لین سے کلک کا خطرہ نہیں؛ رینڈر پھر بھی اسے وہیں لاگو کرتا ہے، ہر بار ایک جیسا۔
2299af3f|- **افقی ٹریکر** (0.66؛ 1.2.0 سے عام میں): عام (بار پر ⚙) ← TRACKER **⇅ عمودی** / **⇆ افقی** — وقت بائیں سے دائیں، چینل قطاروں میں، ان کے ہیڈر بائیں طرف، بار نمبر اوپر، آٹومیشن چینل اپنے چینل کے نیچے قطاروں میں؛ نوٹس اور کرو اوپر کی طرف اٹھتے ہیں۔ سب کچھ ویسے ہی کام کرتا ہے، بس گھوما ہوا؛ انتخاب یاد رہتا ہے۔
5cf17098|- **آغاز کی آواز** (0.67–0.75): ایپ کھلنے اور لوڈ ہونے پر Kadavra کی آواز بجتی ہے اور لوگو ایک سیکنڈ سے کم میں جاگ اٹھتا ہے — اس کے گول مٹول چمکتے نقطے آواز کی ضرب پر چاروں طرف سے آتے ہیں، ہر ایک اپنی مرضی سے زندہ، اوپری بائیں کونے کے گرد تیز سے تیز گھومتے ہیں، پھر ہلکے جھٹکے سے لوگو میں جمع ہو جاتے ہیں، ان کی چمک وہیں مدھم ہوتی ہے جہاں لوگو جنم لیتا ہے؛ پیچھے کی اسکرین دھندلاہٹ سے صاف ہوتی ہے۔ وقت آواز خود طے کرتی ہے (اسکرین گھومنے کا وقت نہیں)۔ رہنما کتاب کا **آغاز کی آواز** بٹن اسے بند یا آن کرتا ہے۔ لوگو کے نقطے ہلکے موتی جیسے ہیں، بغیر سائے کے (0.74)۔
a7d84768|- **ساؤنڈ بینک**: آپ جو SoundFont اور سیمپلز امپورٹ کرتے ہیں وہ ہر گانے کے لیے ایپ میں رہتے ہیں (+ شامل کریں ← SoundFont یا سیمپلر امپورٹ کے ساتھ ان کی فہرست دکھاتا ہے)۔ SoundFont ماڈیول اپنا پری سیٹ بڑا دکھاتا ہے (‹ ›، تلاش کے ساتھ پری سیٹس…) اور اس کا اپنا اینویلپ، ٹون اور لیول ہوتا ہے؛ "بینک میں رکھیں" ماڈیول کو اس کی سیٹنگز کے ساتھ رکھ لیتا ہے۔ گانا جو استعمال کرتا ہے اس کی کاپی رکھتا ہے۔
debb07de|- **دوسرے انسٹرومنٹ فارمیٹ** (0.61): SoundFont فہرست میں امپورٹ… ‏.sf2، **‏.sf3** (اس کے کمپریسڈ سیمپلز ڈی کوڈ کر کے) یا **SFZ** یا **DecentSampler** انسٹرومنٹس اور ان کے سیمپلز والی **‏.zip** (یا ‏.dslibrary) لیتا ہے — ہر ایک بینک میں ایک SoundFont کا پری سیٹ بن جاتا ہے: کی اور ویلوسٹی زون، روٹ کی، ٹیوننگ، والیوم، پین، لوپ اور والیوم اینویلپ رکھے جاتے ہیں (فلٹر، ماڈیولیشن، ریلیز ٹریگر یا کی سوئچ نہیں؛ راؤنڈ روبن میں سے پہلا)۔
6df584d1|- **سیمپلر**: + شامل کریں ← سیمپلر بینک کا سیمپل، کوئی بھی آڈیو فائل (WAV، MP3، FLAC، OGG…) یا پلے ہیڈ پر موجود ٹریک لیتا ہے۔ SAMPLE پر S اور E کھینچ کر اس کا ایک حصہ رکھیں، L سے لوپ کریں؛ نارملائز، نوٹ تلاش کریں (ROOT سُر میں)، الٹا، فیڈ، سلائسز (ٹرانزیئنٹ پر یا برابر، ہر کی کے لیے ایک)، ایک بار یا دبائے رکھنے تک، اپنی پچ یا کیز کی پچ۔
3f572e80|- **ڈرم مشین**: + شامل کریں ← ڈرم مشین۔ PADS: ‏16 پیڈ (سننے اور ترمیم کے لیے کسی پر ٹیپ کریں)، ہر ایک سنتھیسائزڈ ڈرم (کک، اسنیئر، کلیپ، ہائی ہیٹ، ٹام، رِم، کاؤبیل، سمبل، کلیو، زیپ، شور، پانی کا قطرہ، شیکر) یا سیمپل (بینک، ٹریک، کوئی بھی آڈیو فائل)، ٹیون، ڈیکے، لیول اور پین کے ساتھ؛ PAD: ٹون، اسنیپ، ڈرائیو، چوک گروپ (بند ہائی ہیٹ کھلے کو کاٹ دیتا ہے)، الٹا، سیمپل کا آغاز اور اختتام؛ KIT: Boom، Punch، Synthwave، Bossa (فیلٹ کک، کراس اسٹک، برش، شیکر، سُردو، اگوگو، مثلث، پانڈیرو؛ تھوڑا سوئنگ)، Aero (گول کک، اسنیپ، پانی کے قطرے، بلبلہ، شیشہ، گھنٹی، جھلملاہٹ)، Crushed، Lo-fi، Trap، Techno۔ STEPS: چینل کے بلاک کے اوپر پیڈز کی گرڈ (+ 1 بار ایک بناتا ہے): کسی اسٹیپ پر ٹیپ کر کے آن یا آف کریں، ترمیم کے لیے دبائے رکھیں — ویلوسٹی، امکان، ریچٹ (اسٹیپ کے اندر ضرب دہرائی جاتی ہے، پچ اور ویلوسٹی بدلتی ہوئی)، گرڈ (1/8، 1/16، 1/32، ٹرپلٹس)، سوئنگ، پیڈ بھریں (ہر اسٹیپ، آف بیٹس، بیٹس…)۔ اسٹیپس عام نوٹس ہیں: ٹریکر اور پیانو رول بھی انہیں دکھاتے ہیں۔ کوئی اسٹیپ اپنا پیڈ **الٹا** بجا سکتا ہے (REVERSE؛ پیڈز سے ایک آکٹیو اور ایک تہائی اوپر کی کیز، 52–67، انہیں الٹا بجاتی ہیں)۔
2278eb03|- **بریکس**: KIT ← بریک کاٹیں… — ایک لوپ (بینک سے، پلے ہیڈ پر موجود ٹریک سے یا کسی بھی آڈیو فائل سے) اس کی ضربوں پر یا 8 یا 16 برابر ٹکڑوں میں کاٹ کر پیڈز پر رکھا جاتا ہے (وہ ایک دوسرے کو کاٹتے ہیں)، گانے کے ٹیمپو پر 1، 2 یا 4 بار چلنے کے لیے ٹیون کیا جاتا ہے، اور اس کی اپنی ترتیب ایک نئے بلاک میں لکھی جاتی ہے، دوبارہ ترتیب دینے، رول کرنے اور الٹا کرنے کے لیے تیار۔
83a59278|- **Stutter** (+ شامل کریں ← بریکس اور کھردرا پن): بیٹ ریپیٹ — ہر بیٹ، 2 بیٹ، بار…، WHERE سے HOW LONG تک، GRID (1/4 سے 1/64، ٹرپلٹس) کا ایک ٹکڑا پکڑ کر دہرایا جاتا ہے، ہر دہراؤ میں FADE اور PITCH تھوڑا اور، چاہیں تو الٹا، اور CHANCE ہر بار ایک ہی طرح طے ہوتا ہے۔ **Crusher**: کسی شکل میں ڈرائیو (نرم، سخت، فولڈ، ریکٹیفائی)، سیمپل ریٹ، بٹس، ٹون، آؤٹ پٹ۔ دونوں ٹریکس، بسز اور ماسٹر پر بھی گانے کی بیٹ پر کام کرتے ہیں۔
56ed95eb|- **Synthwave** (0.62): + شامل کریں ← **FM سنتھ** (دو آپریٹر: RATIO، DEPTH، DEPTH DECAY، DEPTH HOLD، FEEDBACK — الیکٹرک پیانو، گھنٹیاں، بیس)، 7 تک یونیسن آوازوں والے آسیلیٹر (سپر سا)؛ اثرات **Chorus** (موڈ I، II، I+II یا آزاد) اور **Pump** (لیول ہر بیٹ، 1/8، 1/2 یا بار پر نیچے جاتا ہے اور ایک کرو کے ساتھ لوٹتا ہے: گانے کی تال پر سائیڈ چین پمپنگ)۔
76ff0a08|- **گہرے ماڈیول، کوئی پری سیٹ نہیں** (0.65): آوازیں بنائی جاتی ہیں، چنی نہیں جاتیں — + شامل کریں صرف ماڈیول دیتا ہے۔ **چھیڑا گیا تار** (Karplus–Strong): BRIGHTNESS (فیلٹ سے پک تک)، RING (درمیانی C پر مدھم ہونے میں سیکنڈ؛ نیچے کے نوٹس زیادہ دیر گونجتے ہیں)، POSITION (برج کے قریب پتلا، درمیان میں گول)؛ ہر ماڈیول جیسا اینویلپ، فلٹر، LFO اور ماڈیولیشن — گٹار، ہارپ، کوٹو، بیس، چھیڑی گئی گھنٹیاں۔ ہر آسیلیٹر، FM اور تار والے ماڈیول میں **FORMANT** فلٹر موڈ ہے (حروفِ علت کی تین گونجیں: کٹ آف سلائیڈر VOWEL بن جاتا ہے، u o a e i، اور فلٹر اینویلپ، LFO اور ماڈیولیشن کے ساتھ چلتا ہے — بولتے بیس، کورس، حروفِ علت کا سویپ) اور **DRIVE** (فلٹر کے بعد سیچوریشن)۔
b02c1284|- **صفحات میں ترتیبات** (1.5.3): پہلے اسٹوڈیو کی اپنی ترتیبات، پھر اسکرین، زبان (English، Português، Español، 日本語)، آواز اور جانچ۔ کئی قدروں والا بٹن ان کی ایک چھوٹی فہرست کھولتا ہے۔
b156528d|- **مستحکم پلے بیک** (1.5.2): آؤٹ پٹ اس فون کی ضرورت والے بفر سے شروع ہوتا ہے اور اسے یاد رکھتا ہے، تاکہ چلانے اور دوبارہ شروع کرنے پر کلک نہ ہو؛ ماسٹر کا لمٹر چوٹیوں کو پہنچنے سے پہلے ہی کم کر دیتا ہے، اس لیے کچھ بھی کلپ نہیں ہوتا؛ رکنے پر میٹر صفر پر آ جاتے ہیں۔ اگر فون اب بھی کلک کرے: گیئر ← **مستحکم آؤٹ پٹ**۔
a2492671|- **کنارے سے کنارے تک** (1.5.1): افقی حالت میں ونڈو پوری اسکرین لیتی ہے اور بٹنوں کی قطاریں کبھی نہیں کھسکتیں (تنگ اسکرین پر تھوڑی چھوٹی بنتی ہیں)۔ Kadavra اور Lambda میں ہر جگہ کا اپنا وقت ہے اور M نہیں ہے۔ Sapphire کے چینل میں کی بورڈ تب دکھتا ہے جب کوئی انسٹرومنٹ یا آرپیجیئیٹر کھلا ہو۔
510906e3|- **سنواری ہوئی ونڈو** (1.5.0): افقی حالت میں اسٹیٹس لوگو کے ساتھ رہتا ہے اور مکسر دائیں طرف پوری اونچائی میں چلتا ہے۔ ٹریک میں آڈیو آنے پر Kadavra کا امپورٹ، نکالیں بن جاتا ہے۔ Sapphire میں چینل ایک مختصر قطار کے ساتھ کھلتا ہے (مینو، نام، اسکوپ، بند کریں) — اس کا والیوم اور پین مکسر میں ہیں؛ ماسٹر کی قطار مکسر کے سب سے اوپر ہے۔ ٹریکر بائیں سے دائیں ہو تو گرڈ کا بٹن اس کے کونے میں ہے۔ ماسٹر میں لمٹر ہے: تیز مکس کلپ ہونے کے بجائے دھیمے کر دیے جاتے ہیں۔
b7b672c3|- **افقی ونڈو** (1.4.0): افقی حالت میں ایپ ایک ہی ونڈو ہے — مکسر دائیں طرف، چینل کا کی بورڈ نیچے؛ پرانے کالموں کے لیے ⚙ ← جزیرے۔ ⚙ ← زبان: Português، Español۔ سلائیڈز: نقطہ وہ جگہ ہے جہاں گلائیڈ پہنچتا ہے (پہلو میں اور اوپر یا نیچے)؛ دو انگلیاں پہلو میں: وائبریٹو کا اٹیک۔
99d5d6ca|- **سلائیڈز** (1.3.0): پیانو رول میں کسی نوٹ پر سلائیڈ، پھر ∿ سے اسے شکل دیں — اسے کھینچیں، اس کا نقطہ کھینچیں، وائبریٹو کے لیے چٹکی کریں؛ جوڑنے کے لیے دوسرا نوٹ دبائے رکھیں۔ دو تیز ٹیپ نوٹ حذف کرتے ہیں (عام ← نوٹس)۔ پوری اسکرین: ⚙ ← اسٹیٹس بار۔
5e3e23f4|- **ایک وقت میں ایک ماڈیول** (1.2.0): Sapphire چینل میں ماڈیول کے نام پر ٹیپ کریں، وہ پورے اسٹوڈیو کے اوپر کھلے گا؛ اس کے ہیڈر کا ˅ ‏(1.3.0) باقی کو واپس لاتا ہے۔ LFO 1، ENVELOPE کے نیچے ہے، LFO 2، FILTER کے نیچے۔ نوٹ کے بٹنوں کے لیے اس پر ٹیپ کریں؛ پیسٹ کی جگہ نشان زد کرنے کے لیے خالی جگہ دبائے رکھیں۔ آٹومیشن ✎ آن ہونے پر بنتا ہے۔ **افقی ترتیب** ⚙ میں ہے۔
955e26ec|- **خود مختار اسٹوڈیو** (1.1.0): ہر اسٹوڈیو خود چلاتا اور ایکسپورٹ کرتا ہے۔ ہر اسٹوڈیو میں **⚙**: ایکسپورٹ، اسکرب، ایپ کی ترتیبات اور جانچ۔ **پروسیس کریں** نتیجہ اسی جگہ رکھتا ہے؛ **پیش منظر** اسے چلاتا ہے۔ **کیا کریں** ? کے پیچھے ہے۔ Sapphire میں کھلے چینل کا کی بورڈ نیچے، مکسر کی جگہ ہوتا ہے۔
071af147|- **Kadavra 1.0** (1.0.0): پہلا مکمل ورژن — اوپر کا سب کچھ، ایک ساتھ۔
f5336e78|- **اثرات** (0.99.5): **ڈائنامک EQ** (+ شامل کریں ← EQ)، **ٹیپ ڈیلے** اور **Convolver** (+ شامل کریں ← جگہ)، اور Wagner کے کمرے Studio، Spring اور Vast۔ Convolver سب سے بھاری اثر ہے: سست فون پر اس کی LENGTH چھوٹی رکھیں۔
5210faa2|- **مزید آوازیں** (0.99.4): بارہ نئے انسٹرومنٹ پری سیٹ (لیئر والے انسٹرومنٹ پر ‹ ›)، ڈرم کٹس Lo-fi، Trap اور Techno، اور SoundFont پر VARIATION (ہر نوٹ تھوڑا مختلف، تاکہ دہرائے گئے نوٹس اصل میں بجائے ہوئے لگیں)۔
5ea2835e|- **مکسنگ ٹولز** (0.99.3): + شامل کریں ← لیول میں **ملٹی بینڈ**، **ڈی ایسر** اور **ٹرانزیئنٹ**۔ کسی چینل کا **کمپریسر** یا **گیٹ** دوسرے چینل کو سن سکتا ہے: چننے کے لیے اس کے خانے پر **کی: خود** ٹیپ کریں (کک سے بیس دبانا)۔ پیانو رول میں ⋯ ← **مزید ترامیم…**: کوانٹائز (پورا یا آدھا)، سوئنگ، ہیومنائز، کریسینڈو، ویلوسٹیز، الٹی ترتیب، الٹی پچ، اسٹرم۔
662170e1|- **کی بورڈ اور TalkBack** (0.99.2): TalkBack کے ساتھ، چینل کے کی بورڈ کی ہر کی کا نام تب بولا جاتا ہے جب انگلی اسے ڈھونڈتی ہے؛ دو بار ٹیپ اسے بجاتا ہے۔
76b312c2|- **کم تاخیر** (0.99.1): جو آپ بجاتے ہیں وہ جلدی سنائی دیتا ہے — آؤٹ پٹ بفر اتنا چھوٹا ہے جتنا فون اجازت دے۔ اگر آپ کے فون پر پلے بیک کلک کرے تو **مستحکم آؤٹ پٹ** آن کریں (رہنما کتاب کے بٹن): بڑا بفر، تھوڑی زیادہ تاخیر۔
24a56641|- **‏.kdv فائلوں میں گانے** (0.99): Sapphire ← **پروجیکٹس** ہر گانے کو **Documents/Kadavra/Projects** میں ‏.kdv کے طور پر رکھتا ہے (ایک بار اجازت دیں): فولڈر، محفوظ کریں، کھولیں، نام بدلیں، رنگ، منتقل کریں، ڈپلیکیٹ، حذف؛ گانے یا ان کا فولڈر **امپورٹ** کریں؛ کچھ یا سب **ایکسپورٹ** کریں، آڈیو کے ساتھ یا بغیر۔ کھولنے پر گانا اپنی آوازیں ایپ میں، آپ کے سیمپل فولڈرز میں یا فون میں ڈھونڈتا ہے۔ **سیمپل فولڈرز** (عام ← سیمپل بینک…): فون کے کوئی بھی فولڈر جن میں آوازیں ہوں، جتنے چاہیں۔
716f0eec|- **مائیکروفون اور لوپ** (0.98): ریکارڈ کے ساتھ والا **مائیکروفون** آئیکن منتخب جگہ میں ریکارڈ کرتا ہے؛ بار کا **سگنل** آئیکن آپ کو اسے سننے دیتا ہے۔ **لوپ** آخری بار ختم ہونے پر شروع پر لوٹتا ہے۔
9a34b39e|- **فیلڈ ویڈیو** (0.97، Lambda): ایکسپورٹ… ← **فیلڈ ویڈیو** فیلڈ کی MP4 بناتا ہے — حرکت کرتا فیلڈ، وہ نقطہ جسے اس کی آواز پڑھتی ہے، اور وہ آواز۔
fc160249|- **Console Bank 3** (0.96): Kadavra Console میں چھ مزید اپنے خاندان — **Experimental**، **Breakcore**، **Hyperpop**، **Dreamcore**، **کنسول کا دور**، **یادِ ماضی** — اور **Breakcore**، **Hyperpop**، **Chip** اور **Lo-fi** کٹس۔ پہلے بنے گانے وہی بینک رکھتے ہیں جس سے وہ بنے تھے۔
28ad6150|- **ایکسپورٹ شیٹ، ماسٹر بیلنس** (0.95): Kadavra اور Lambda کا **ایکسپورٹ…** پوچھتا ہے کیا، کہاں (فون، Sapphire، سیمپل بینک)، حد اور معیار، پھر **ابھی ایکسپورٹ کریں**۔ M میں **M PAN** اسٹوڈیو کے مکس کا توازن بناتا ہے (Sapphire: اس کے مکسر میں MASTER PAN)۔ عام ← **چینل ہیڈرز**: ٹریکر کے ہیڈرز میں گین، پین، والیوم دکھتے ہیں۔
933dfba1|- **Wavetable** اور **Granular** (0.94): + شامل کریں ← **Wavetable** — آٹھ تک فریم، ہر ایک انگلی سے بنایا گیا ایک چکر یا اس کے ہارمونکس کی پٹیاں (ایڈیٹو)؛ **POSITION** ان کے درمیان آہستہ آہستہ بدلتا ہے (MOD ← پلس کی چوڑائی اسے چلاتی ہے)؛ شکل…، ہموار، بنایا گیا ↔ ہارمونکس، + فریم۔ + شامل کریں ← **Granular** — سیمپل کو دانوں میں: GRAIN POS (ویوفارم پر لکیر)، GRAIN SIZE، DENSITY، SPRAY، SCAN (0 پر منجمد)، PITCH RAND، WIDTH؛ MOD ← سیمپل کا آغاز دانوں کی جگہ کھسکاتا ہے۔
cbe00748|- **Field** اور **Biology** (0.93، Lambda): Field ایک سیڈ کو ریاضیاتی فیلڈ میں بدلتا ہے، جو اس کے پینل میں دکھتا ہے اور **ہارمونک** یا **اینسیمبل** آواز میں سنائی دیتا ہے — **آزاد** (اپنی پوری لمبائی تک گلائیڈ کرتا ہے) یا **ٹیمپو پر** (BARS، اور ایک STEP جو اسے گرڈ پر پڑھتا اور بجاتا ہے)۔ Biology منتخب ٹریک کے اوپر ایک صوتی جاندار اگاتا ہے: دانے، گونجتی مخلوقات اور بازگشت جو ٹریک کو سنتی ہیں، CURVE کے ساتھ AT START کی طاقت سے AT END کی طاقت تک۔
7df51e75|- **پروجیکٹس** (0.92): Sapphire کے گانے فون کے فولڈرز میں رہتے ہیں (Kadavra/Projects): **محفوظ کریں** (اس کے فولڈر میں؛ ہر تبدیلی کے چند سیکنڈ بعد خود بھی محفوظ ہوتا ہے)، **نئے کے طور پر محفوظ کریں…**، **کھولیں**، **نام بدلیں** (فولڈر کا بھی)، **رنگ**، **+ نیا گانا**۔ آڈیو کلپس بیس منٹ تک ہو سکتے ہیں: دو منٹ سے لمبے کلپس چلتے وقت اسٹوریج سے پڑھے جاتے ہیں۔
f68650c0|- **Sapphire کا مکسر** (0.91): Sapphire کھلا ہو تو نیچے 64 تک چینل — ہر ایک اپنے لیول سے روشن، **M** اور **S** کے ساتھ؛ ایک وقت میں سات، باقی ماسٹر کے نیچے کھسکتے ہیں۔ کسی پٹی کو دبائے رکھیں: **سب خاموش کریں** یا **ری سیٹ**۔ دائیں طرف کا کالم منتخب چینل کا والیوم ہے (یا M چننے پر ماسٹر کا)؛ **گین · پین · والیوم** اس کے سلائیڈر کھولتا ہے۔ اسٹوڈیو ہیڈر کے نیچے کے بٹنوں (KADAVRA، SAPPHIRE، LAMBDA) سے بدلے جاتے ہیں۔
8b0f0a2c|- **تین اسٹوڈیو** (0.90): ہیڈر مقرر ہے — Kadavra، Sapphire، Lambda — اور ٹیپ کرنے پر اسٹوڈیو وہیں کھلتا ہے جہاں چھوڑا تھا۔ ہر ایک کی اپنی سات جگہیں ہیں: مکسر کے **1–7** (ٹیپ سے جگہ کھلتی ہے؛ خالی والی گہری دکھتی ہیں) اور **M**، یعنی اسٹوڈیو کا مکس اس کے اپنے ماسٹر کے ساتھ۔ Kadavra اور Lambda کا **ایکسپورٹ…** یہ آڈیو، مکس یا سارا آڈیو فون پر، Sapphire میں (نیا آڈیو چینل) یا سیمپل بینک میں بھیجتا ہے۔ پروجیکٹس Sapphire رکھتا ہے۔
5fd0dd58|- **عام** (0.89): ٹریکر کے ساتھ والا ⚙ — گانے کا ٹیمپو، تال، فی بیٹ قطاریں اور اسکیل؛ **ایکسپورٹ…** (گانے کا مکس، ہر چینل، یا MIDI؛ بارز؛ فون کے فولڈر، Kadavra یا سیمپل بینک میں؛ WAV ‏16، 24 یا 32 بٹ فلوٹ)، **امپورٹ…**، **سیمپل بینک…**۔ نئے چینل آخری چینل کے بعد والے **+** سے اور منتخب چینل کے بعد کی لکیر والے **+** سے آتے ہیں۔ کنارے تک کھینچا گیا بلاک، گروپ یا نوٹ منظر کو ساتھ لے چلتا ہے۔
6c00903e|- **سیمپل بینک** (0.89): فون پر آوازوں کے فولڈرز، ایک بار چنے گئے Kadavra فولڈر کے اندر۔ ہر ایک کا نام (اس کے فولڈر کا: نام بدلنے سے فولڈر کا نام بھی بدلتا ہے) اور رنگ ہوتا ہے۔ آڈیو چینل کا + آڈیو: **آڈیو امپورٹ کریں** (سیدھا)، **سیمپل بینک میں امپورٹ کریں**، **سیمپل بینک سے امپورٹ کریں** (نیا ایک فائل لا کر وہیں رکھتا ہے)۔
bd2a8b21|- **حرکت** (0.88؛ اس کا حصہ 1.1.0 میں ہٹا — آوازیں اپنی حرکتیں رکھتی ہیں، MOD پیرامیٹر چلاتا ہے): آسیلیٹر، FM یا تار والی لیئر کے **MOTION** حصے میں ہر پیرامیٹر کا ایک ٹیب ہے — VOL، CUT، RES، PITCH، PAN، PW، RESO — ہر ایک میں **اینویلپ** (ڈیلے، اٹیک، ہولڈ، ڈیکے، سسٹین، ریلیز، پیرامیٹر کی اکائی میں مقدار) اور **LFO** (شکل — سائن، مثلث، آرا، مربع، رینڈم، بہاؤ، ریمپ — رفتار یا ٹیمپو، ڈیلے، اٹیک، مقدار، عمومی: سارے نوٹس ایک LFO پر، یا ہر نوٹ کا اپنا)۔ گراف اسے حرکت کرتا دکھاتا ہے؛ • ان ٹیبز کو نشان زد کرتا ہے جو حرکت کرتے ہیں۔ SOURCE ← **+ ویو** لیئر کے نیچے تین تک مزید ویوز رکھتا ہے (شکل، وقفہ، باریک، لیول)، سب اس کے اینویلپس اور فلٹر کے تحت۔ FILTER ← **ریزونیٹر**: نوٹ پر ٹیون کیا گیا کومب فلٹر (تناسب، سیمی ٹونز، گونج، ڈیمپ)۔ آواز کے ہیڈر میں **+ لیئر** اپنی الگ ساخت والی لیئر کے لیے ہے۔
"""

    private const val MANUAL_UR_2 = """
28140fa5|- **آڈیو چینل**: + چینل ← آڈیو چینل (یا خالی چینل پر + شامل کریں ← آڈیو چینل)۔ اس کے کلپس آڈیو ہیں، نوٹس نہیں: **● ریکارڈ** گانا چلتے وقت پلے ہیڈ سے مائیکروفون ریکارڈ کرتا ہے (ہیڈ فون استعمال کریں)، یا بینک، کسی Kadavra ٹریک یا کسی بھی فائل (امپورٹ…) سے آڈیو لائیں؛ ٹریکر میں چینل کی خالی جگہ پر + یہاں آڈیو ملتا ہے۔ کلپ بلاک کی طرح منتقل ہوتا اور چھوٹا بڑا ہوتا ہے۔ چینل کی اسکرین پر: GAIN، PITCH، MODE — **ٹیپ** (اپنی رفتار؛ پچ اسے بدلتی ہے) یا **وارپ** (کلپ پر کھینچا ہوا: ٹیمپو اور گرڈ کے ساتھ چلتا ہے، پچ الگ؛ FIT ‏1–16 بار تک)، LENGTH جتنا چلتا ہے، START فائل میں، فیڈز، REVERSE، LOOP۔ اثرات اور آٹومیشن کسی بھی چینل جیسے۔
5e82ebb9|- **کسی بھی نوٹ پر ریچٹ**: RATCHET، ROLL PITCH اور ROLL VELOCITY صفحہ NOTE پر ہیں (اور ڈرم گرڈ کے اسٹیپ میں)۔
5ddf729e|- **کیا کریں** (? کے پیچھے) کرنے کے کاموں کی فہرست دیتا ہے ("آواز لمبی کریں"، "شور صاف کریں"، "ڈرون بنائیں"، "گانا لکھیں") اور وہ اسٹوڈیو اور ماڈیول کھولتا ہے جو انہیں کرتے ہیں۔
22e721ff|- **پروسیس کریں** ماڈیول کو ٹریک (یا کسی حصے) پر رینڈر کر کے نتیجہ اسی جگہ رکھتا ہے (واپس کریں اسے ہٹا دیتا ہے)؛ **پیش منظر** ایک چھوٹا حصہ چلاتا ہے۔
7ff308cb|- **امپورٹ/ایکسپورٹ**: WAV، FLAC یا Opus؛ سیمپل ریٹ، ڈیتھر، مونو، ٹیگز اور ماسٹرنگ **اختیارات** میں؛ ہر رینڈر شدہ ایکسپورٹ ناپا اور دوبارہ پڑھا جاتا ہے۔
c892db9c|- **ہر جگہ الگ**: Kadavra اور Lambda میں ہر جگہ اپنے وقت پر سنی اور دیکھی جاتی ہے (1.5.1: M نہیں)؛ میٹر **میٹر** میں ہیں۔
e9a1d0a5|- **رازداری**: Kadavra انٹرنیٹ استعمال نہیں کرتا اور کچھ بھی جمع نہیں کرتا؛ پروجیکٹس اور ریکارڈنگز فون پر ہی رہتی ہیں۔
0ae3a4da|## Mouton
c3184fc5|اسپیکٹرل ٹائم اسٹریچ: Extreme (ہموار بادل، 100 گنا تک) یا Vocoder (اٹیکس محفوظ، منجمد، سمیئر، پچ)۔
3144e2be|### اسٹریچ
15ff8b0d|موڈ، آواز کتنی لمبی ہو گی، اور (Extreme) اس کی ونڈو اور سیڈ یا (Vocoder) پچ۔
8f4e9c9b|### ووکوڈر
9bd4e913|ووکوڈر کا تجزیہ (FFT سائز، اوورلیپ، ونڈو)، سمیئر اور اسپیکٹرل منجمد۔
b1c5c1c1|### سلائسز (اعلیٰ)
b604dee9|یہ ماڈیول پروسیس کرے اس سے پہلے ان پٹ کو ٹکڑوں میں کاٹ کر ان کی ترتیب بدلتا ہے (ابتدائی مرحلہ)۔
4b262dc1|### کنٹرولز
fbe8b9fe|- **اٹیکس**: Vocoder: اسٹریچ سے پھیلنے کے بجائے اٹیکس جیسے ہیں ویسے ہی رکھے جاتے ہیں۔
106a7694|- **ضرب**: پروسیسنگ سے پہلے ان پٹ کتنے ٹکڑوں میں کٹے (2 سے 512)؛ ان کی ترتیب رینڈم بدلتی ہے (سیڈ کے ساتھ)۔
47358db3|- **FFT**: Vocoder کے تجزیے کا سائز: بڑا = زیادہ باریک پچ، زیادہ نرم پیڈ؛ چھوٹا = زیادہ واضح ٹائمنگ۔ Auto: ریٹ کے مطابق۔
00fe1d85|- **منجمد**: Vocoder: آواز کو یہاں منجمد والی جگہ پر اتنی دیر روکے رکھتا ہے (0 = منجمد نہیں)؛ باقی کھنچا ہوا بجتا ہے۔
d01c4911|- **یہاں منجمد**: اسپیکٹرل منجمد کہاں رکے: 0 = مواد کا آغاز، 1 = اختتام۔
7dbf3732|- **موڈ**: Extreme: ‏Paulstretch (ہموار بادل، کوئی بھی لمبائی)۔ Vocoder: فیز ووکوڈر جو اٹیکس محفوظ رکھتا ہے، منجمد، سمیئر اور پچ کے ساتھ۔
06e708cd|- **اوورلیپ**: Vocoder اوورلیپ: لمبے اسٹریچ پر 8× زیادہ ہموار، 4× ہلکا۔
9a6c82a8|- **پچ**: Vocoder: لمبائی وہی رکھتے ہوئے پچ کو سیمی ٹونز میں بدلتا ہے۔
c44bf98c|- **سیڈ**: رینڈم سیڈ: وہی سیڈ اور وہی ترتیبات ہمیشہ وہی نتیجہ دیتی ہیں؛ نئی تبدیلی کے لیے اسے بدلیں۔
d45965fc|- **شکل**: Vocoder ونڈو: ‏Hann (ڈیفالٹ) یا Blackman-Harris (قریبی پارشلز کو زیادہ صاف الگ کرتا ہے)۔
d80cecf0|- **سلائسز**: سلائسز کا ابتدائی مرحلہ آن یا آف کرتا ہے۔ آف: ماڈیول ان پٹ کو جیسا ہے ویسا پروسیس کرتا ہے۔
d118e6c9|- **سمیئر**: Vocoder: اسپیکٹرم کو وقت میں پھیلاتا ہے؛ زیادہ = زیادہ دھلا دھلا، بھوت جیسا۔
f647d032|- **اسٹریچ**: لمبائی کا ضرب، 1x سے 100x۔ 8x سے 10 سیکنڈ 80 سیکنڈ بن جاتے ہیں۔ پچ وہی رہتی ہے؛ اٹیکس ٹیکسچر میں گھل جاتے ہیں۔
9fcbded2|- **تبدیلی**: سلائسز کی لمبائیاں کتنی مختلف ہوں: 0 = برابر سلائسز، 1 = لمبائی ±90% تک بدلتی ہے۔
2d4867b0|- **ونڈو**: تجزیے کی ونڈو، 0.05 سے 1 سیکنڈ۔ چھوٹی ونڈو زیادہ ردھم بچاتی ہے مگر دانے دار لگتی ہے؛ لمبی ونڈو ہموار، دھندلے ڈرون دیتی ہے۔
5dc71550|## Safo
e7c359db|اعلیٰ گرینولر سنتھیسس: ٹریک یا مائیکروفون سے پڑھے گئے ہزاروں ننھے دانے، آف لائن (پروسیس کریں) یا لائیو (لائیو)۔
efc2075b|### گرینولیشن
5d73b5f2|دانے خود: ان کا سائز، فی سیکنڈ کتنے، اور وقت، جگہ اور پچ میں کتنے بکھرے ہوئے۔
9f9d6be7|### ویوفارم
7ae1b479|سورس میں دانے کہاں سے پڑھے جائیں: لوپ ریجن، اس کی پلے بیک رفتار، پڑھنے کا موڈ اور آؤٹ پٹ کی لمبائی۔
c1f6a965|### اینو. (اعلیٰ)
4ac5e508|ہر دانے کے اینویلپ کی شکل: وہ کیسے ابھرتا اور ڈھلتا ہے۔
72f37989|### FX (اعلیٰ)
e0d88d00|دانوں کے بعد کے اثرات: جادو اثرات، ریورب اور منجمد۔
b43f6b5d|### شکل (اعلیٰ)
e035d2de|ہر دانہ: اس کا اپنا فلٹر، رینڈم لیول، مقررہ جگہوں پر جڑی پوزیشنیں، بجنے کا امکان۔
cf1a1db5|### موڈ (اعلیٰ)
5ad0ae27|پوری لمبائی پر ایک LFO اور ایک اینویلپ، ہر ایک پوزیشن، پچ، سائز، کثافت، پین یا فلٹر چلاتا ہے۔
06d8fdfd|### لیئر
380aae55|ملایا گیا دوسرا سورس (دوسرا ٹریک)، اور Safo کے پری سیٹس: چنیں، محفوظ کریں، حذف کریں۔
e9531dfd|### بجائیں
2767b25f|لائیو بجانے کے لیے بڑے کنٹرول: ایک پیڈ (افقی: کہاں سے پڑھے، اوپر: پچ) اور منجمد۔
f57ef487|### ان پٹ (اعلیٰ)
919d3d86|مائیکروفون سے لائیو: گرینولیٹ ہونے والی ونڈو کتنی لمبی ہے اور سب سے نئے آڈیو سے کتنا پیچھے ختم ہوتی ہے۔
c94e34a8|- **مقدار**: جادو اثر کتنا لگے، 0 سے 1۔
6455612a|- **واپس**: مائیکروفون: ونڈو سب سے نئے آڈیو سے کتنا پیچھے ختم ہو، 0 سے 600 سیکنڈ؛ 1 منٹ سے پرانے کے لیے ریکارڈنگ چاہیے۔
319d1913|- **امکان**: ہر دانے کے بجنے کا امکان: کم = زیادہ بکھرے، ٹوٹے ٹیکسچر۔
fa695b61|- **کٹ پھیلاؤ**: ہر دانے کے فلٹر کی فریکوئنسی اتنے آکٹیو تک رینڈم کھسکتی ہے: چمکتا، رنگا رنگ بادل۔
6598e4b5|- **کٹ آف**: دانوں کے فلٹر کی فریکوئنسی۔
cede8f83|- **ڈیکے**: ہر دانے پر قوت نمائی فیڈ: 0 = کوئی نہیں، 1 = تیز (پرکسیو دانے)۔
b216b330|- **حذف کریں**: آپ کا ایک پری سیٹ حذف کرتا ہے۔
23f20213|- **کثافت**: فی سیکنڈ شروع ہونے والے دانے، 1 سے 500 Hz۔ کم قدریں الگ الگ کلک یا نوٹس دیتی ہیں، زیادہ قدریں مسلسل بادل۔
fbf12d48|- **انحراف**: ہر دانے کے آغاز میں رینڈم تاخیر (دانوں کے درمیان وقت کا 0 سے 1): 0 = باقاعدہ پلس، 1 = بکھرا ہوا۔
876e7dea|- **اختتام**: سورس میں لوپ ریجن کا اختتام (وقت)۔
b70d2c3c|- **اینو.**: ہر دانے کا اندرونی اینویلپ: ‏Hann (ہموار)، مثلث، Gauss (نرم اور تنگ) یا مستطیل (سخت کنارے، کلک)۔
4c5c4f8c|- **اینویلپ چکر**: ایک دانے کے اندر اینویلپ کتنی بار دہراتا ہے: زیادہ چکر = دانے کے اندر ٹریمولو۔
cd538a33|- **اینویلپ گہرائی**: اینویلپ اپنے ہدف کو کتنا (اور کس سمت) چلاتا ہے (0 = بند)۔
4e2025ce|- **اینویلپ فیز**: دانے کا اینویلپ اپنے چکر میں کہاں سے شروع ہو (0 سے 1)۔
2577f02c|- **اینویلپ شکل**: اینویلپ کی شکل: چڑھتا، اترتا، یا چڑھ کر پھر اترتا۔
2b438e17|- **اینویلپ کس پر**: پوری لمبائی والا اینویلپ کیا چلاتا ہے (لائیو میں یہ دہراتا ہے)۔
67e0afe5|- **فلٹر**: ہر دانہ اپنے فلٹر سے گزرتا ہے: لو پاس (گہرا)، ہائی پاس (پتلا) یا بینڈ پاس (سُر والا بینڈ)۔
0537e2c5|- **فوکس**: PROB موڈ: دانے سب سے بلند حصوں پر کتنا جمع ہوں (پوزیشنیں لیول^(3 x فوکس) کے تناسب سے چنی جاتی ہیں)۔
1ba1a1fd|- **منجمد**: لائیو: بجتے وقت موجودہ ریورب اور مواد کو روکے رکھتا ہے۔
7c676c70|- **یہاں منجمد**: آف لائن: نتیجے کے اس حصے پر ریورب منجمد کرتا ہے، پھر اسے گونجنے دیتا ہے ('off' = کبھی نہیں)۔
682ac787|- **گلس.**: ہر دانے میں پچ کا پھسلنا، شروع سے آخر تک سیمی ٹونز میں۔
a74b94ad|- **گرینز**: ردھم کا پیٹرن: اتنے دانے بجائیں، پھر SILENCE دانے چھوڑ دیں۔
ecda96f5|- **گرین سائز**: ہر دانے کی لمبائی، 5 ms سے 1 سیکنڈ۔ چھوٹے دانے بھنبھناتے اور پچ دھندلی کرتے ہیں؛ لمبے دانے سورس کو پہچاننے کے قابل رکھتے ہیں۔
07dd5742|- **جٹر**: ہر دانے میں پچ کی تیز رینڈم لرزش، ± اتنے سیمی ٹونز تک۔
4104916c|- **لیئر**: پروسیس/پیش منظر کے لیے دوسرا سورس: آڈیو والا دوسرا ٹریک، لیئر مکس سے ملایا گیا۔
a3e1e28a|- **لیئر مکس**: ملایا گیا دوسرا سورس (لیئر: دوسرا ٹریک)، اپنے سیڈ کے ساتھ (پروسیس/پیش منظر)۔
4c79ae96|- **لیئر پچ**: دوسرے سورس کی پچ، پچ میں جمع ہوتی ہے۔
1a3ca691|- **لمبائی**: آف لائن نتیجے کی لمبائی سیکنڈز میں (پروسیس اور پیش منظر)۔
b31674d3|- **LFO گہرائی**: LFO اپنے ہدف کو کتنا چلاتا ہے (0 = بند)۔ ہر دانے کے شروع ہوتے ہی لاگو ہوتا ہے: کبھی کلک نہیں۔
fedca71c|- **LFO ریٹ**: LFO کتنی تیزی سے چلتا ہے۔
5293fc32|- **LFO کس پر**: LFO کیا چلاتا ہے: پڑھنے کی پوزیشن، پچ، دانے کا سائز، کثافت، پین یا دانے کا فلٹر۔
ba839998|- **LFO ویو**: LFO کی ویو: سائن، مثلث یا ہر چکر میں ایک رینڈم لیول۔
94c10732|- **لوپ**: بادل موڈ: لوپ کے کناروں پر کیا ہو: آغاز پر لوٹے، آگے پیچھے، یا لوٹتے وقت دانے الٹے پڑھتے ہوئے آگے پیچھے۔
d89d58d3|- **لیول پھیلاؤ**: ہر دانے کا لیول اتنا تک رینڈم کم ہوتا ہے: ناہموار، قدرتی بادل۔
5fe545c3|- **جادو**: دانوں پر ایک اثر: کورس، ٹریمولو، Haas چوڑائی، فیزڈ ڈیلے یا وائبریٹو۔
4833673b|- **پیننگ**: ہر دانے کی رینڈم بائیں/دائیں پوزیشن: 0 = درمیان میں، 1 = پورا پھیلا ہوا۔
e27805d5|- **پچ**: ری سیمپلنگ سے ہر دانے کی سیمی ٹونز میں ٹرانسپوزیشن۔
83c8cd48|- **پری سیٹ**: آغاز کے نقطے (بادل، جھلملاہٹ، بارش، ہکلاہٹ، منجمد پیڈ…) اور آپ کے محفوظ کیے پری سیٹس؛ لوپ اور لمبائی وہی رہتی ہیں۔
5b1573a2|- **کوانٹائز**: پڑھنے کی پوزیشنیں لوپ کی اتنی جگہوں سے جڑتی ہیں (0 = کہیں بھی): ردھم والے، دہرائے جانے والے دانے۔
ffda2483|- **ریمپ**: دانے کے اینویلپ کو جھکاتا ہے: منفی = تیز اٹیک اور لمبا فیڈ، مثبت = آہستہ ابھار اور تیز اختتام۔
931428d8|- **ریزو**: دانوں کے فلٹر کی گونج۔
11974120|- **ریورب**: دانوں کے بادل پر ریورب کی مقدار، 0 سے 1۔
9082b556|- **الٹا**: کسی دانے کے الٹا پڑھے جانے کا امکان، 0 سے 1۔
10124af1|- **رینڈم پڑھنا**: ہر دانے کے پڑھنے کی جگہ میں رینڈم کھسکاؤ، لوپ کے حصے کے طور پر: 0 = پلے ہیڈ کے ساتھ، 1 = لوپ میں کہیں بھی۔
e5cf9821|- **S&H**: سیمپل اینڈ ہولڈ: رینڈم قدریں (پڑھنے کا کھسکاؤ، پین، پچ) صرف ہر N دانوں پر دوبارہ چنی جاتی ہیں (1 = ہر دانہ)۔
1c11b00f|- **محفوظ کریں**: Safo کی ترتیبات کو اس سیشن کے پری سیٹ کے طور پر محفوظ کرتا ہے (نیا، یا آپ کے کسی پری سیٹ کی جگہ)۔
a5035023|- **خاموشی**: ردھم کا پیٹرن: گرینز کے ہر گروپ کے بعد چھوڑے گئے دانے۔ 0 = کوئی وقفہ نہیں۔
5b303b91|- **ہموار**: آؤٹ پٹ پر لو پاس فلٹر (Hz)؛ 20 kHz پر 'off'۔ سخت یا کلک والے دانوں کے بادل کو نرم کرتا ہے۔
c03556e8|- **سورس**: دانے کہاں سے پڑھیں: CLOUD رفتار سے لوپ میں آگے بڑھتا ہے؛ PROB بلند حصوں کو ترجیح دیتا ہے (فوکس)؛ FIELD بہتا ہے، پڑھنے کی جگہ اور پچ ہلاتا ہے (TURB)۔
eb87938f|- **رفتار**: بادل موڈ: پڑھنے کی پوزیشن لوپ میں کتنی تیزی سے چلتی ہے (1 = اصل رفتار، 0 = منجمد، منفی = الٹی سمت)۔
b7affdb3|- **پھیلاؤ**: ہر دانے میں پچ کا مقررہ رینڈم کھسکاؤ، ± اتنے سیمی ٹونز تک (کورڈ جیسا بادل)۔
7be466e0|- **آغاز**: سورس میں لوپ ریجن کا آغاز (وقت)۔
a376673f|- **TURB**: FIELD موڈ: اس نقطے کی رفتار اور ہلچل جو پڑھنے کی پوزیشن اور پچ چلاتا ہے۔
4a33a9af|- **ونڈو**: مائیکروفون: دانے جتنا آڈیو پڑھتے ہیں اس کی لمبائی، 2 سے 120 سیکنڈ۔ ایک منٹ سے زیادہ کے لیے ریکارڈنگ چلتی ہونی چاہیے۔
593fa5c0|## Charon
ea638533|پیرامیٹرک ایکولائزر: آٹھ بینڈ (گھنٹی، شیلف، پاس فلٹر، نوچ، جھکاؤ) کرو کی صورت میں، اینالائزر، M/S اور L/R کے ساتھ۔
f3795102|### بینڈ
080b6e97|کھلا بینڈ: آن، قسم، فریکوئنسی، گین، Q، ڈھلوان، سائیڈ اور سولو۔ کرو پر اس کا نقطہ کھینچیں۔
ad331ffd|### EQ
bb22e283|پورا ایکولائزر: اسٹیریو موڈ، آؤٹ پٹ، A/B موازنہ، پری سیٹس، اینالائزر، ری سیٹ۔
3ea65873|- **A/B**: موازنے کے لیے دو ترتیبات، A اور B، کے درمیان بدلتا ہے؛ جو نہیں سنی جا رہی وہ رکھی رہتی ہے۔
d08e5e36|- **اینالائزر**: کرو کے پیچھے کا اسپیکٹرم: پلے ہیڈ پر موجود ٹریک Charon سے پہلے، بعد، دونوں، یا بند۔
7ea7f920|- **گھنٹی**: گھنٹی (چوٹی): اپنی فریکوئنسی کے آس پاس کا حصہ بڑھاتا یا گھٹاتا ہے۔
b888567c|- **بوسٹ**: بینڈ 1 کا بوسٹ (+) یا کٹ (−)، ±24 dB: گھنٹیاں، شیلف اور جھکاؤ۔ پاس فلٹرز اور نوچ میں یہ نہیں ہوتا۔
130ed3fc|- **BP**: بینڈ پاس: صرف اپنی فریکوئنسی کے آس پاس کا حصہ رکھتا ہے۔
58b4c046|- **کاپی کریں**: سنی جا رہی ترتیب کو دوسری میں کاپی کرتا ہے (A سے B، یا B سے A)۔
c1ce2ef9|- **فریکوئنسی**: بینڈ 1 کی فریکوئنسی، 20 Hz سے 20 kHz: گھنٹی، نوچ یا بینڈ پاس کا مرکز؛ شیلف یا پاس فلٹر کا موڑ۔
eb6e7153|- **HI**: ہائی شیلف: اپنی فریکوئنسی سے اوپر کا سب کچھ بڑھاتا یا گھٹاتا ہے۔
ac8019b3|- **HP**: ہائی پاس: اپنی فریکوئنسی سے نیچے کا ہٹاتا ہے (12 سے 48 dB فی آکٹیو)۔
0024387f|- **LO**: لو شیلف: اپنی فریکوئنسی سے نیچے کا سب کچھ بڑھاتا یا گھٹاتا ہے۔
fcb3ef9b|- **LP**: لو پاس: اپنی فریکوئنسی سے اوپر کا ہٹاتا ہے (12 سے 48 dB فی آکٹیو)۔
1b200a7a|- **موڈ**: اسٹیریو: ہر بینڈ دونوں چینلز پر۔ بایاں/دایاں: ہر چینل کے الگ بینڈ۔ Mid/Side: بینڈ درمیان (L+R) یا اطراف (L−R) پر۔
06c0cb80|- **نوچ**: نوچ: ایک تنگ حصہ ہٹاتا ہے (گنگناہٹ، سیٹی، کوئی گونج)۔
fda7999e|- **آن**: بینڈ 1 آن یا آف؛ آف ہو تو کچھ نہیں کرتا (اس کی ترتیبات رکھی رہتی ہیں)۔
3b674b71|- **آؤٹ پٹ**: بینڈز کے بعد کا لیول، ±24 dB: پہلے اور بعد کی بلندی برابر کرنے کے لیے (A/B کان سے، والیوم سے نہیں)۔
6ac9b22a|- **PK**: گھنٹی (چوٹی): اپنی فریکوئنسی کے آس پاس کا حصہ بڑھاتا یا گھٹاتا ہے۔
54889451|- **پری سیٹ**: آغاز کے نقطے (آواز، لو کٹ، ہوا، گنگناہٹ نوچ، M/S…) اور آپ کے محفوظ کیے پری سیٹس۔
4324a72f|- **Q**: بینڈ 1 کی چوڑائی، 0.1 سے 18: کم = چوڑا اور نرم، زیادہ = تنگ (گھنٹیاں، نوچ)؛ پاس فلٹرز میں 0.71 سے اوپر ایک گونجتی چوٹی۔
1270783e|- **ری سیٹ**: ہر بینڈ اپنی ڈیفالٹ پر (ہموار)، اسٹیریو موڈ، آؤٹ پٹ 0 dB۔
e55dc738|- **محفوظ کریں**: سنی جا رہی ترتیب کو اس سیشن کے پری سیٹ کے طور پر محفوظ کرتا ہے (نیا، یا آپ کے کسی پری سیٹ کی جگہ)۔
d543855b|- **سائیڈ**: بایاں/دایاں یا Mid/Side موڈ میں: بینڈ 1 دونوں طرف، صرف بائیں (یا mid)، یا صرف دائیں (یا side) پر کام کرتا ہے۔
9b0e5165|- **ڈھلوان**: ہائی پاس یا لو پاس کے طور پر بینڈ 1 کی ڈھلوان: 12، 24، 36 یا 48 dB فی آکٹیو۔
db0d9234|- **سولو**: ایک بینڈ اکیلا سنیں (اس کا حصہ بینڈ پاس کی طرح، یا پاس فلٹر خود)، تاکہ پتا چلے کیا کاٹنا ہے۔ پروسیس کریں اسے نظر انداز کرتا ہے۔
e73de0f2|- **جھکاؤ**: جھکاؤ: پورے اسپیکٹرم کو اپنی فریکوئنسی پر گھما کر آواز زیادہ روشن یا گہری۔
88310cc6|- **قسم**: بینڈ 1 کی شکل: گھنٹی، لو یا ہائی شیلف، ہائی پاس یا لو پاس، بینڈ پاس، نوچ، یا جھکاؤ (پورے اسپیکٹرم کو اپنی فریکوئنسی پر جھکاتا ہے)۔
12d13631|## Wagner
7d7953cc|ریورب: کمرے (کمرہ، ہال، پلیٹ، چیمبر، گرجا گھر، ماحول) یا امپلس رسپانس WAV سے کنوولیوشن۔
cb711ddd|### جگہ
f1048ced|موڈ، کمرہ، اس کا ڈیکے، سائز، پری ڈیلے، پھیلاؤ، ماڈیولیشن، چوڑائی اور مکس۔
ff1a3101|### رنگ
eb8d9db3|ابتدائی عکس، نیچے اور اونچے کا ڈیکے، ڈیمپنگ، ڈکنگ، منجمد اور الٹا۔
988f014b|### IR
96a7827a|کنوولیوشن: امپلس رسپانس WAV امپورٹ کریں، ٹرم کریں، نارملائز کریں یا الٹا کریں۔
d43aa4c2|- **ڈیمپنگ**: اونچی فریکوئنسی کا جذب ہونا، 0 سے 0.95: زیادہ = گہری، نرم دیواریں۔
297cc61b|- **پھیلاؤ**: ابتدائی آواز کا پھیلاؤ، 0 سے 1: کم = الگ الگ بازگشت، زیادہ = ہموار پردہ۔
b98bba25|- **ڈکنگ**: خشک آواز بلند ہو تو ریورب کم کرتا ہے اور وقفوں میں اسے کھلنے دیتا ہے: الفاظ اور اٹیکس زیادہ صاف۔
b374f9ff|- **ابتدائی عکس**: ابتدائی عکس بمقابلہ بعد کا ریورب: 0 = صرف دم، 1 = صرف پہلے عکس (قربت، کمرے کی دیواریں)۔
d71ea7fd|- **منجمد**: ریورب کو جیسا ہے ویسا لامتناہی روکے رکھتا ہے؛ جو آتا ہے وہ اب اندر نہیں جاتا۔ کسی بھی لمحے سے ایک پیڈ۔
28afa8a6|- **اونچا ڈیکے**: ڈیکے ٹائم کے مقابلے میں اونچی آوازیں کتنی دیر گونجیں: ×1 سے کم پر دم مدھم ہوتے ہوئے گہری ہوتی ہے (3 kHz سے اوپر)، اصل کمروں کی طرح۔
a29d4aa0|- **امپورٹ**: امپلس رسپانس کے لیے ایک WAV چنتا ہے (پروجیکٹ میں کاپی ہوتی ہے)؛ موڈ کنوولیوشن بن جاتا ہے۔
d8a1bc3c|- **IR لمبائی**: امپلس رسپانس کا صرف اتنا حصہ استعمال کرتا ہے (off = پورا، 20 سیکنڈ تک): چھوٹی دم۔
16321f9f|- **IR الٹا**: امپلس رسپانس الٹا بجاتا ہے: جگہ مٹنے کے بجائے ابھرتی ہے۔
ce385702|- **IR آغاز**: امپلس رسپانس کا آغاز چھوڑ دیتا ہے (اس سے پہلے کی خاموشی، یا براہ راست آواز)۔
876cbbac|- **نیچا ڈیکے**: ڈیکے ٹائم کے مقابلے میں نیچی آوازیں کتنی دیر گونجیں: ×2 = 200 Hz سے نیچے دگنا (گرم)، ×0.5 = آدھا (کسا ہوا)۔
4477999c|- **مکس**: خشک اور پروسیس شدہ آواز کا توازن، 0 سے 1۔
d722ada8|- **موڈ**: ڈیلے لائنوں کی دھیمی ماڈیولیشن، 0 سے 1: دھاتی جھنجھناہٹ ہٹاتی ہے، کورس جیسی جھلملاہٹ جوڑتی ہے۔
bc8b994d|- **موڈ**: الگورتھمک (کمرے) یا کنوولیوشن: امپلس رسپانس WAV سے کسی اصل جگہ یا آلے کی آواز۔
2a40904c|- **نارملائز**: امپلس رسپانس کو ایک معیاری توانائی پر لاتا ہے، تاکہ اس کی بلندی اس پر منحصر نہ ہو کہ وہ کیسے ریکارڈ ہوا۔
bc43655e|- **پری ڈیلے**: ریورب شروع ہونے سے پہلے کا وقفہ، 0 سے 250 ms (خشک آواز کو کمرے سے الگ کرتا ہے)۔
d344e049|- **الٹا**: الٹا ریورب (صرف پروسیس کریں): دم ہر آواز کے پیچھے آنے کے بجائے اس کی طرف ابھرتی ہے۔
c06ba83c|- **کمرہ**: کمرہ: اس کی تاخیریں اور ابتدائی عکس۔ ایک چننے پر اس کا تجویز کردہ ڈیکے، سائز، پری ڈیلے اور باقی بھی سیٹ ہو جاتے ہیں۔
b28737a7|- **RT60**: ڈیکے ٹائم: ریورب کو 60 dB گرنے میں لگنے والے سیکنڈ، 0.1 سے 30 سیکنڈ۔
2ad85713|- **سائز**: کمرے کا سائز، 0.3 سے 3: تاخیر کی لمبائیاں بڑھاتا گھٹاتا ہے (بڑا = زیادہ کشادہ، بازگشت کی کثافت سست)۔
a1f2aac5|- **ٹیل**: ان پٹ کے بعد جوڑا گیا اضافی وقت، تاکہ ریورب پوری گونج سکے، 0 سے 30 سیکنڈ۔
2c530e2a|- **چوڑائی**: ریورب کی اسٹیریو چوڑائی، 0 (مونو) سے 1۔
0e999bf6|## Heisenberg
c8b50b95|ڈیلے اور ڈسٹورشن ایک ساتھ: بازگشت جسے ہر دہراؤ پر فلٹر اور پچ شفٹ کیا جا سکتا ہے، ساتھ میں سیچوریشن، ویو فولڈنگ اور بٹ کرشنگ۔
50995c7c|### ڈیلے
9fe26897|بازگشت: وقت (آزاد یا ٹیمپو سے سنک)، ہر طرف کا فیڈبیک، مکس، پنگ پونگ، ٹیپس۔
1af9ee07|### لوپ
bbe30979|ہر دہراؤ کے ساتھ کیا ہوتا ہے: فلٹرز، پچ، سیچوریشن، ڈگمگاہٹ؛ منجمد؛ دم۔
3ada231e|### ڈسٹورشن
c81e36fa|ڈسٹورشن: شکل، ڈرائیو، مکس، لیول، بٹ کرشر، اور 2x/4x اوور سیمپلنگ۔
bd2639d6|- **بٹس**: بٹ کرشر کی ریزولوشن، 1 سے 16 بٹ (کم = زیادہ کھردرا)۔
9af4f2f3|- **BPM**: وہ ٹیمپو جس کی سنک شدہ ڈیلے پیروی کرتے ہیں (سیشن کا، چلتے وقت سیٹ ہوتا ہے)۔
ef742271|- **ڈرائیو**: سگنل کو کرو میں کتنی زور سے دھکیلا جائے، 0 سے 1۔
94d434b2|- **FB ڈرائیو**: لوپ کے اندر سیچوریشن: ہر دہراؤ تھوڑا زیادہ گندا اور گول۔
ede45d0a|- **FB اونچا**: بازگشت کے لوپ میں ہائی پاس فلٹر (20 Hz سے 2 kHz، 20 Hz پر 'off'): ہر دہراؤ پتلا ہوتا جاتا ہے۔
ce26c5f2|- **FB نیچا**: بازگشت کے لوپ میں لو پاس فلٹر (200 Hz سے 20 kHz، 20 kHz پر 'off'): ہر دہراؤ گہرا ہوتا جاتا ہے۔
90c60836|- **فیڈبیک**: ہر بازگشت کا کتنا حصہ لوٹے: 0 = ایک ہی بازگشت، 0.95 = بہت لمبی لکیریں۔
09fad644|- **فیڈبیک R**: لنک آف ہو تو دائیں طرف کا فیڈبیک: ایک طرف زیادہ دیر چلنے والے دہراؤ۔
a6b738fc|- **گروو**: سنک کے ساتھ: سیدھا، ڈاٹڈ (×1.5) یا ٹرپلٹ (×2/3)۔
16ef66a7|- **منجمد**: ڈیلے میں جو ہے اسے روک کر لامتناہی دہراتا ہے؛ ان پٹ اندر جانا بند ہو جاتا ہے۔
4f9110bc|- **لیول**: ڈسٹورشن کے بعد آؤٹ پٹ لیول، -24 سے +12 dB۔
e22c0879|- **لنک**: آن: دونوں طرف فیڈبیک سے دہراتی ہیں۔ آف: دائیں طرف کی اپنی مقدار (فیڈبیک R)۔
4d61c835|- **مکس**: خشک آواز اور بازگشت کا توازن، 0 سے 1۔
cfb0abd0|- **موڈ گہرائی**: ڈیلے ٹائم کو اتنا تک ڈگمگاتا ہے: کورس یا ٹیپ جیسے دہراؤ۔
f71ba03c|- **موڈ ریٹ**: موڈ گہرائی وقت کو کتنی تیزی سے ڈگمگاتی ہے۔
cbd78e06|- **ترتیب**: ڈسٹورشن ڈیلے سے پہلے (pre) آئے یا بعد (post)۔
5574ee19|- **پنگ**: پنگ پونگ: بازگشت بائیں اور دائیں کے درمیان باری باری آتی ہے۔
91e583fd|- **معیار**: ڈسٹورشن کو 2× یا 4× ریٹ پر چلاتا ہے: HARD اور FOLD سخت ایلیاسنگ بنانا بند کر دیتے ہیں۔ تھوڑا زیادہ CPU۔
c5ee89b6|- **ریٹ**: بٹ کرشر کا سیمپل ہولڈ، 1 سے 64 (زیادہ = کم مؤثر سیمپل ریٹ)۔
346c8aa1|- **شکل**: ڈسٹورشن کرو: نرم کلپ، سخت کلپ، غیر متناسب، ویو فولڈ یا بٹ کرش۔ ابھی اوور سیمپلنگ نہیں: سخت، فولڈ اور کرش میں ایلیاسنگ ہوتی ہے۔
2d4f039f|- **کھسکائیں**: ہر دہراؤ پر دوبارہ لگنے والا پچ شفٹ، -12 سے +12 سیمی ٹونز (چڑھتے یا اترتے چکر)۔
b6a31242|- **سنک**: سیشن کے ٹیمپو پر نوٹ ویلیو کے طور پر ڈیلے (1/4 = ایک بیٹ)۔ آزاد: وقت ms میں۔
e2e63e62|- **ٹیل**: ان پٹ کے بعد جوڑا گیا اضافی وقت، تاکہ بازگشت پوری ہو سکے، 0 سے 10 سیکنڈ۔
36ccd732|- **ٹیپس**: 1 سے 4 بازگشتیں وقت میں برابر بٹی ہوئی، باری باری دونوں طرف، بعد والی زیادہ بلند: ردھم کے پیٹرن۔
d344d8cb|- **وقت**: بازگشتوں کے درمیان وقت، 1 سے 2000 ms۔
ff74207b|## Guglielmo
acc79453|شور اور ڈرون جنریٹر (آڈیو کی ضرورت نہیں): گونجنے والے فلٹرز کا بینک، مائیکرو آسیلیٹرز کی دیوار، افراتفری اور فیڈبیک۔
63c64c93|### بینک
1133c353|گونجنے والا بینک: شور ایک بنیادی سُر کے پارشلز پر گونجتا ہے۔
a8531c1f|### دیوار
b25014da|ہارمونکس کے آس پاس ہلکے سے بے سُرے آسیلیٹرز کی دیوار۔
224a6e30|### افراتفری (اعلیٰ)
40d5637c|پچوں کی بے ترتیب حرکت (Lorenz، Rössler، Hénon، لاجسٹک)، رینڈم چال، فیڈبیک لوپ۔
0825730f|### ضرب
007cc859|ڈرون کے اوپر ٹھوکے گئے تار، گھنٹیاں یا دھاتی سلاخیں: کیا ٹھوکتا ہے، کتنی بار، کتنی دیر گونجتی ہیں۔
145e870c|### آؤٹ
384b4e44|نتیجے کی لمبائی، اسٹیریو چوڑائی، لیول، فیڈز اور سیڈ۔
e329438f|- **روشن**: زیادہ روشن: اونچے پارشلز زیادہ دیر چلتے اور بلند سنائی دیتے ہیں۔
16dfc229|- **افراتفری**: Lorenz کشش گر پچوں کو کتنا موڑے، 0 سے 1 (تقریباً ±3 سیمی ٹونز تک)۔
273f7de3|- **رنگ**: اس شور کا رنگ، 0 = سفید (روشن) سے 1 = بھورا (گہرا)۔
e4950aa4|- **رنگ**: شور کا رنگ: سفید (ہموار)، گلابی (−3 dB/آکٹیو)، بھورا (−6)، نیلا (+3)، بنفشی (+6)؛ Blend = پہلے کی طرح رنگ کا امتزاج۔
ae795fb4|- **گنتی**: دیوار میں مائیکرو آسیلیٹرز کی تعداد، 0 سے 128۔
1a1e99f4|- **ایکسائٹر**: انہیں کیا ٹھوکتا ہے: چھیڑ (تیکھا)، شور کا جھونکا (سانس جیسا) یا میلٹ (نرم)۔
fd798f77|- **فیڈ**: فیڈ اِن اور آؤٹ، سیکنڈز میں۔
1cb5fbe4|- **فیڈبیک**: سیچوریٹ ہونے والا کراس فیڈبیک لوپ، 0 سے 1: چنگھاڑ اور کھردرا پن جوڑتا ہے۔
c4778422|- **ضربیں**: تقریباً فی سیکنڈ کتنی ضربیں (رینڈم وقفوں پر)۔
6fb09a89|- **لمبائی**: نتیجے کی لمبائی سیکنڈز میں۔
3d8b4138|- **لیول**: مائیکرو آسیلیٹرز کی دیوار کا لیول، 0 سے 1۔
98af5eb2|- **موڈز**: بنیادی سُر کے کتنے پارشلز گونجیں، 1 سے 16۔
b0afe9de|- **شور**: بینک کو اکسانے والے شور کا لیول، 0 سے 1۔
30c4eda2|- **Q**: بینک کی گونج، 5 سے 1000: زیادہ = زیادہ خالص، سیٹی جیسے سُر۔
cf43b9fa|- **ریٹ**: بے ترتیب حرکت کی رفتار، 0.01 سے 10 (1 = قدرتی رفتار)۔
4fd8da1b|- **خام شور**: رنگین شور سیدھا آؤٹ پٹ میں (صرف گونجنے والے بینک سے ہو کر نہیں)۔
3ba53cab|- **گونج**: ہر ضرب کتنی دیر گونجے، سیکنڈز میں (−60 dB تک)۔
6c764736|- **بنیادی سُر**: ڈرون کا بنیادی سُر، 20 سے 2000 Hz۔
bbc4c41d|- **پھیلاؤ**: دیوار کے آسیلیٹرز کا بے سُرا پن، اتنے سینٹ تک (دھڑکن، موٹائی)۔
61a0c4b5|- **اسٹریچ**: غیر ہارمونک پن، 0 سے 1: 0 = خالص ہارمونکس، زیادہ = گھنٹی جیسے کھنچے پارشلز۔
e5f6edb1|- **ضرب**: ڈرون کے اوپر ٹھوکے جانے والے ریزونیٹر: چھیڑا گیا تار، گھنٹی یا دھاتی سلاخ، بنیادی سُر اور اس کے ہارمونکس پر۔
a9464042|- **ضرب کا لیول**: ضربوں کا لیول۔
6765b6fa|- **سسٹم**: بے ترتیب نظام جو بینک کو موڑتا ہے: Lorenz، Rössler (دھیمے چکر)، Hénon یا لاجسٹک میپ (زیادہ اچھلتا ہوا)۔
8a8fa2e8|- **رینڈم واک**: ہر پارشل دھیمی رینڈم چال (براؤنین) میں بہتا ہے، ±2 سیمی ٹونز تک: ایک زندہ، غیر مستحکم ڈرون۔
837c4aa7|- **چوڑائی**: اسٹیریو چوڑائی، 0 سے 1۔
c825dbc0|## Velazquez
7b9b29e1|تصویر کو آواز میں بدلتا ہے (آڈیو کی ضرورت نہیں)۔ چار موڈ روشنی، رنگ اور کنٹراسٹ کو پچ، بلندی، ردھم اور جگہ کی طرح پڑھتے ہیں۔
273ed8b8|### تصویر
5fec040f|تصویر کیسے پڑھی جائے: موڈ، سمت، لمبائی، روشنی کا ردعمل اور سیڈ۔
3ae2c786|### نقشہ (اعلیٰ)
05f777d3|تصویر کی کون سی خوبی بلندی، پین، واقعات اور رنگ کا وزن چلاتی ہے؛ اسے کتنی باریکی سے پڑھا جائے۔
9925d516|### گرین
dac6fa5b|GRAIN موڈ: تصویر سے بنا دانوں کا بادل۔
f81f0dd5|### اسٹیپ
cbc9f841|STEP موڈ: تصویر ایک اسٹیپ سیکوینسر کی طرح۔
0d5f8363|### ہم آہنگی
9d7fd12a|HARMONY موڈ: تصویر پر چلتی کھڑکی کے رنگ، ایک کورڈ کی طرح۔
517f9dbc|### پچ (اعلیٰ)
10fe3723|پچ کا محور: سب سے نیچی اور سب سے اونچی فریکوئنسی، قطاریں، محور کی قسم، بنیادی سُر اور آکٹیو۔
85643135|### آواز (اعلیٰ)
3b1c84f0|اسٹیریو چوڑائی، ہارمونکس، لیول اور فیڈز۔
58ad589c|- **محور**: LOG: قطاروں کے درمیان برابر موسیقی کے قدم۔ LIN: Hz میں برابر قدم۔
77536ced|- **BPM**: اسٹیپس کا ٹیمپو۔
1db4b36d|- **رنگ کس سے**: GRAIN میں دانے کی لمبائی، STEP میں نوٹ کی لمبائی اور HARMONY میں وزن کیا طے کرے: پہلے کی طرح سیچوریشن۔
30cb2d6c|- **کثافت**: اچھی روشنی والے کالم کے لیے فی سیکنڈ دانوں کی مقدار۔
c9a388c2|- **ڈی ٹیون**: ہر نوٹ کے دو آسیلیٹرز کے درمیان ڈی ٹیون، سینٹ میں (ایک کورس)۔
f77690be|- **کنارے**: مقامی کنٹراسٹ (کنارے، بناوٹ) کتنے دانے جوڑے، 0 سے 4۔
25c64807|- **واقعات کس سے**: GRAIN: لیول کے علاوہ کیا دانے جوڑے: پہلے کی طرح کنارے، یا کوئی اور خوبی۔
92244f64|- **گاما**: روشنی کا ردعمل، 0.25 سے 4: 1 سے اوپر صرف سب سے روشن حصے بجتے ہیں، 1 سے نیچے درمیانے ٹون ابھرتے ہیں۔
ced0809a|- **گیٹ**: کسی خانے کو نوٹ بجانے کے لیے کتنی روشنی چاہیے، 0 سے 1۔
ac288222|- **گلائیڈ**: کورڈ کتنی نرمی سے بدلے، سیکنڈز میں۔
ebcc451c|- **گرین**: دانے کی بنیادی لمبائی (ms)؛ شوخ رنگ چھوٹے دانے بناتے ہیں، سرمئی لمبے۔
76351688|- **اونچا**: سب سے اونچی پچ (اوپری قطار)، Hz میں۔
50e8ba1f|- **انسانی**: ہر نوٹ کی ٹائمنگ میں رینڈم کھسکاؤ، 10 ms تک۔
21a22ba8|- **الٹا کریں**: اندھیرا بلند بجتا ہے اور روشنی خاموش ہو جاتی ہے۔
c9a8204b|- **جٹر**: ہر دانے کا رینڈم ڈی ٹیون، سینٹ میں۔
c740048f|- **لمبائی**: نتیجے کی لمبائی، 1 سے 300 سیکنڈ؛ تصویر اس پر کھنچتی ہے (STEP اپنا پیٹرن دہراتا ہے)۔
82cb99da|- **لیول**: آؤٹ پٹ لیول dB میں۔
5ba71719|- **لیول کس سے**: تصویر کی کون سی خوبی بلندی (اور STEP کے نوٹس) بناتی ہے: پہلے کی طرح روشنی، یا رنگ، کنارے…
ddb566b8|- **نیچا**: سب سے نیچی پچ (نچلی قطار)، Hz میں۔
e50d1635|- **موڈ**: SPECTRAL: تصویر اسپیکٹروگرام کی طرح۔ GRAIN: دانوں کا بادل۔ STEP: اسٹیپ سیکوینسر۔ HARMONY: رنگ کورڈ کی طرح۔
11f7e904|- **آکٹیو**: STEP اور HARMONY کی حد آکٹیو میں، 1 سے 6۔
5661605d|- **پین کس سے**: ہر آواز کو بائیں دائیں کیا رکھے: موڈ کا ڈیفالٹ (رنگ؛ STEP: پچ)، روشنی، گرمائش (سرخ−نیلا)…
231245be|- **فی بیٹ**: فی بیٹ اسٹیپس: 4 = سولہویں نوٹس۔
fae1557a|- **ریزولوشن**: تصویر سے وقت کے کتنے کالم پڑھے جائیں: کم = زیادہ ہموار اور موٹا؛ auto = موڈ کے مطابق۔
8dfeb6d0|- **بنیادی سُر**: STEP اور HARMONY کا بنیادی سُر، Hz میں۔
34108387|- **قطاریں**: تصویر کتنی پچ قطاروں میں بٹے، 4 سے 128۔
ced7315e|- **اسکیل**: قطاریں کن نوٹس سے جڑیں: کرومیٹک، میجر، مائنر، پینٹاٹونک یا ہول ٹون۔
20cb490b|- **اسکین**: وقت پڑھنے کی سمت: بائیں سے دائیں، دائیں سے بائیں، اوپر سے نیچے یا نیچے سے اوپر۔
890476f9|- **اسٹیپس**: تصویر کتنے کالموں (اسٹیپس) میں کٹے، 2 سے 64۔
b605578c|- **سوئنگ**: ہر دوسرے اسٹیپ کو اسٹیپ کے اتنے حصے سے دیر کرتا ہے۔
fcef6e66|- **ٹمبر**: خالص سائن میں دوسرا اور تیسرا ہارمونک جوڑتا ہے، 0 سے 1۔
a2553d94|- **آوازیں**: کورڈ کے کتنے نوٹس ایک ساتھ بجیں، 1 سے 12۔
bfc3ecfe|- **چوڑائی**: رنگ آواز کو اسٹیریو میں کتنا پھیلائیں، 0 (مونو) سے 1۔
2110a1d9|- **ونڈو**: تصویر پر چلنے والی کھڑکی کی چوڑائی، تصویر کی چوڑائی کے حصے کے طور پر۔
b73401aa|## Field
f97e7480|کسی سیڈ کا ریاضیاتی فیلڈ، سنا اور دیکھا ہوا (آڈیو کی ضرورت نہیں): آزاد اور گلائیڈ کرتا، یا ٹیمپو پر، گرڈ پر۔
b9f699bf|### FIELD
2d48039d|سیڈ، فیلڈ کی قسم، اسے پڑھنے والی آواز اور لیول۔
d4326bac|### وقت
"""

    private const val MANUAL_UR_3 = """
e8e12993|آزاد (سیکنڈز میں لمبائی) یا ٹیمپو پر: بارز، اسٹیپس، ٹیمپو اور تال۔
0c6cb846|- **بارز**: ٹیمپو پر: کتنے بار چلے، 1 سے 256۔
13efc23f|- **بیٹس**: ٹیمپو پر: فی بار بیٹس، 1 سے 32؛ 0 = پروجیکٹ کی تال۔
0f0185ba|- **BPM**: ٹیمپو پر: فی منٹ بیٹس، 20 سے 400؛ project = پروجیکٹ کا ٹیمپو۔
6706bb02|- **خاندان**: فیلڈ کی قسم: سیڈ کی اپنی، یا فریکٹل، مرغولہ، گرڈ، مداخلت، بے ترتیب، ہائبرڈ۔
ee3c57d4|- **لمبائی**: آزاد: اس کی لمبائی، 1 سے 600 سیکنڈ؛ seed's = سیڈ کی اپنی (30 سے 180 سیکنڈ)۔
d32dcd46|- **لیول**: نتیجے کا آؤٹ پٹ لیول، dB میں۔
c8439ccd|- **اسٹیپ**: ٹیمپو پر: ہموار، یا ہر چوتھائی، آٹھویں، آٹھویں ٹرپلٹ یا سولہویں پر پڑھا اور بجایا گیا۔
62460b60|- **وقت**: آزاد: لمبائی جتنا چلتا ہے اور گلائیڈ کرتا ہے۔ ٹیمپو: ٹیمپو پر بارز جتنا چلتا ہے اور گرڈ پر پڑتا ہے۔
785e948d|- **آواز**: ہارمونک: ایک آواز اور اس کے ہارمونکس۔ اینسیمبل: بنیادی سُر، پارشلز، سب اور دانے دار شور۔ یا سیڈ کی اپنی۔
d3f92695|## Biology
452f97eb|منتخب ٹریک کے اوپر ایک صوتی جاندار اگاتا ہے: دانے، گونجتی مخلوقات اور بازگشت کا بادل جو ٹریک کو سنتے ہیں۔
1802b539|### نمو
f2c53956|جاندار کتنا، اس کے نیچے اصل کتنا، اور سیڈ۔
137c3b76|### راستہ
abe9d7ee|آڈیو کے آغاز اور اختتام پر اس کی طاقت، اور درمیان کا کرو۔
ce7e9b78|- **آخر میں**: آڈیو کے آخر میں اس کی طاقت، 0 سے 1۔
37284a0c|- **شروع میں**: آڈیو کے شروع میں جاندار کی طاقت، 0 سے 1۔
fda72352|- **کرو**: ایک طاقت سے دوسری تک کیسے جائے: 1 سے کم پر جلدی، 1 سے زیادہ پر دیر سے۔
07e576ee|- **کثافت**: جاندار کتنا بڑھے: دانے، مخلوقات اور بازگشت، 0 سے 1۔
8af6f116|- **اصل**: جاندار کے نیچے اصل آڈیو کتنا رہے، 0 سے 1۔
99d754f6|## Slicer
012c1571|منتخب ٹریک کو ٹکڑوں میں کاٹتا ہے (برابر، اٹیکس پر، خاموشیوں پر، ٹیمپو گرڈ پر یا ہاتھ سے)، ان میں ترمیم کرتا اور نئی ترتیب دیتا ہے۔ ٹریک نہیں بدلتا۔
1d447e68|### کاٹیں
fb60add2|کٹ کہاں پڑیں، تقسیمیں، اور ٹکڑوں کی ترتیب کیسے بدلے اور الٹے ہوں۔
dfada442|### سلائس
0be41e4c|ایک وقت میں ایک ٹکڑا (ویو پر اس پر ٹیپ کریں): لیول، خاموش، پلٹیں، حذف، دہرائیں؛ سارے ٹکڑے فائلوں کے طور پر ایکسپورٹ کریں۔
e1923543|### جوڑ
5b68f7a0|ٹکڑے کیسے جڑیں: کراس فیڈ اور اس کا کرو، مائیکرو فیڈز، وقفہ، اور کیا خاموش ٹکڑے رکھے جائیں۔
3619f281|### جگہ (اعلیٰ)
331ef3a3|ٹکڑوں کے درمیان رینڈم خاموشیاں، اور ایسے ٹکڑے جو اگلے پر چڑھ کر ساتھ بجتے ہیں۔
b1dcea1d|### بدلیں (اعلیٰ)
75a64999|کچھ ٹکڑوں کے لیے رینڈم پچ (سیمی ٹونز میں، لمبائی وہی) اور رفتار (پچ وہی)۔
cfda0965|- **صاف کریں**: ہر ٹکڑے کی ساری ترامیم ہٹاتا ہے (لیول، خاموش، پلٹنا، حذف، دہرانا)۔
b8145ccc|- **کٹ صاف کریں**: ہاتھ سے کیے سارے کٹ ہٹاتا ہے (MANUAL تب پورے ٹریک کو ایک ٹکڑے کی طرح بجاتا ہے)۔
a3d44b61|- **حذف کریں**: یہ ٹکڑا نتیجے اور ایکسپورٹ سے باہر رہتا ہے۔
dd12c599|- **تقسیم کریں**: ہر ٹکڑا پھر سے اتنے برابر حصوں میں کٹتا ہے (1 = جیسا ملا): ضربوں سے رول اور ہکلاہٹ۔
56afec1e|- **ایکسپورٹ**: ہر ٹکڑے کو آپ کے چنے فولڈر میں الگ WAV کے طور پر ترتیب سے محفوظ کرتا ہے، اس کے لیول اور پلٹاؤ کے ساتھ؛ اَن چھوئے ٹکڑے ہوبہو رہتے ہیں۔
338ee30c|- **پلٹیں**: یہ ٹکڑا ہمیشہ الٹا بجتا ہے (الٹا کا رینڈم نتیجہ جو بھی ہو)۔
942679ca|- **وقفہ**: ٹکڑوں کے درمیان ڈالی گئی خاموشی، 0 سے 2000 ms (وقفے کے ساتھ کراس فیڈ فیڈ اِن/آؤٹ بن جاتا ہے)۔
2aee53ed|- **گرڈ**: GRID: آڈیو کے آغاز سے، سیشن کے ٹیمپو پر ہر اسٹیپ کا ایک ٹکڑا (بارز یا بیٹ کے حصے)۔
c59e93fc|- **لیول**: اس ٹکڑے کا لیول، −48 سے +12 dB۔
bc5de88a|- **مائیکرو فیڈ**: ہر ٹکڑے کے کنارے پر چھوٹا فیڈ، ایکسپورٹ شدہ ٹکڑوں پر بھی: سخت کٹ پر کلک نہیں (0 = ہوبہو سیمپلز)۔
948ed872|- **کم از کم خاموشی**: SILENCE: دو آوازوں کو الگ کرنے والا سب سے چھوٹا خاموش حصہ؛ اس سے چھوٹے وقفے ٹکڑے کے اندر رہتے ہیں۔
e44e62de|- **موڈ**: کٹ کہاں پڑیں: برابر ٹکڑے، اٹیکس پر، خاموشیوں کے آس پاس، ٹیمپو گرڈ پر، یا ہاتھ سے (ویو کو دیر تک دبائیں)۔
bf1ed057|- **خاموش**: یہ ٹکڑا اپنی جگہ رکھتا ہے مگر خاموش رہتا ہے۔
48f4a0f8|- **ترتیب**: ORIG ترتیب رکھتا ہے، SHUFFLE اسے ملاتا ہے (سیڈ کے ساتھ)، BACKWARD ٹکڑوں کو آخری سے پہلے تک بجاتا ہے۔
345cbeef|- **اوورلیپ**: کسی ٹکڑے کے اگلے پر چڑھنے کا امکان: اگلا اس کے ختم ہونے سے پہلے شروع ہوتا ہے اور دونوں ساتھ بجتے ہیں۔
c6297f46|- **اوورلیپ لمبائی**: دونوں ٹکڑے کتنی دیر ساتھ بجیں، 1 سے 4000 ms۔
2ce30cf1|- **اوورلیپ حد**: چھوٹے ٹکڑے کا زیادہ سے زیادہ کتنا حصہ اوورلیپ ڈھک سکتا ہے، 5% سے 100%، تاکہ چھوٹے ٹکڑے دب نہ جائیں۔
7d66492c|- **پچ**: کسی ٹکڑے کے ٹرانسپوز ہونے کا امکان (لمبائی وہی رہتی ہے)۔
3fdfa7be|- **پچ اوپر**: سب سے اونچا ٹرانسپوز، سیمی ٹونز میں (-24 سے +24)۔ ہر چنے ہوئے ٹکڑے کو نچلی اور اوپری حد کے درمیان پورے سیمی ٹونز ملتے ہیں۔
1c6a124c|- **پچ نیچے**: سب سے نیچا ٹرانسپوز، سیمی ٹونز میں (-24 سے +24)۔
f271adf9|- **دہرائیں**: یہ ٹکڑا اتنی بار مزید، ایک کے بعد ایک بجتا ہے (کسی بھی نئی ترتیب سے پہلے)۔
ab4f60c7|- **الٹا**: ہر ٹکڑے کے الٹا بجنے کا امکان۔
ea02fffc|- **حساسیت**: ONSETS: کتنا چھوٹا اٹیک بھی کٹ کرے۔ کم = صرف تیز ضربیں، زیادہ = ہر چھوٹی تبدیلی۔
7f24648d|- **شکل**: کراس فیڈ کرو: برابر پاور (ڈیفالٹ)، لکیری یا S-کرو (دونوں جاری مواد کا لیول برقرار رکھتے ہیں)۔
61bdcf53|- **خاموشی کی لمبائی**: ان خاموشیوں کی لمبائی، 1 سے 4000 ms۔
292c0c1a|- **خاموشی کا فرق**: ہر خاموشی کتنی رینڈم چھوٹی ہو: 0% = ہمیشہ خاموشی کی لمبائی، 100% = 0 سے اس تک کچھ بھی۔
0729dd2b|- **خاموشی**: ہر ٹکڑے کے بعد خاموشی کا امکان (وقفے کے علاوہ)۔
3a3a8396|- **خاموش**: KEEP سارے ٹکڑے رکھتا ہے، DROP تھریشولڈ سے دھیمے ٹکڑے ہٹاتا ہے۔
da251869|- **سائز کا فرق**: ٹکڑوں کی لمبائی کتنی مختلف ہو: 0% = برابر، 100% = ±90% تک۔
40506122|- **سلائس**: زیرِ ترمیم ٹکڑا، کٹ میں اس کے نمبر سے (یا ویو پر اس پر ٹیپ کریں)۔
346c0243|- **سلائسز**: ٹریک کتنے ٹکڑوں میں کٹے، 2 سے 512۔
c46dfd58|- **رفتار**: کسی ٹکڑے کے تیز یا آہستہ بجنے کا امکان (پچ وہی رہتی ہے)۔
d98957f3|- **رفتار کی مقدار**: رفتار کتنی بدل سکتی ہے: 50% = 0.5x سے 2x، 100% = 0.25x سے 4x۔
a35dff0f|- **ٹیمپو**: سیشن کا ٹیمپو اور تال جس کی گرڈ پیروی کرتا ہے (پروجیکٹ کی ترتیبات میں بدلیں)۔
990271e7|- **تھریشولڈ**: وہ لیول جس سے نیچے ٹکڑا خاموش مانا جاتا ہے، dB RMS میں۔
8065aec6|- **کراس فیڈ**: ہر جوڑ پر برابر پاور کراس فیڈ، 0 سے 200 ms (0 = سخت کٹ)۔
07a8d3ab|## Merge
8014c9b7|سات تک ٹریکس کو ٹکڑا ٹکڑا کر کے ایک نئی آواز میں ملاتا ہے: A منتخب ٹریک ہے، B سے G یہاں چنے جاتے ہیں۔ یہ کٹوں کا سلسلہ ہے، کبھی مجموعہ نہیں۔
e2ed784f|### سورسز
09be1dec|A اور B، B کا حصہ، ہر ایک کتنے ٹکڑوں میں کٹے، کتنے حصے؛ شامل کریں مزید ٹریکس لاتا ہے۔
f81b4214|### مکس
c617530f|ایک وقت میں ایک سورس (SRC): اس کا لیول، جگہ اور بجنے کا امکان؛ C سے G کے لیے ٹریک، وزن اور ٹکڑے بھی۔
172a4f7f|### ترتیب
cfdc2070|سورسز کیسے باری باری آئیں، ملیں اور الٹے ہوں۔
9f28b782|### ٹرانزیشنز
0a415931|کراس فیڈ اور اس کا کرو، وقفہ، ہر حصے کا اینویلپ، اور نتیجہ کتنا لمبا ہو۔
f48940b1|- **A**: سورس A: منتخب ٹریک (بدلنے کے لیے دوسرا ٹریک منتخب کریں)۔
86cded13|- **شامل کریں**: آڈیو والا ایک اور ٹریک سورس کے طور پر شامل کرتا ہے (C، D… کل سات تک) اور اسے مکس میں دکھاتا ہے۔
5d01f746|- **B**: سورس B: آڈیو والے دوسرے ٹریکس کے درمیان بدلنے کے لیے ٹیپ کریں۔
c137a9ca|- **B کا حصہ**: B سے لیے گئے حصوں کا تناسب: 0% = صرف A، 100% = صرف B۔
395466f5|- **امکان**: اس سورس کے ہر حصے کے بجنے کا امکان؛ باقی اپنی جگہ خاموش رہتے ہیں۔
58107a2e|- **امکان A**: A کے ہر حصے کے بجنے کا امکان؛ باقی اپنی جگہ خاموش رہتے ہیں (سیڈ کے ساتھ): ٹوٹے، بکھرے پیٹرن۔
4007c862|- **امکان B**: B کے ہر حصے کے بجنے کا امکان؛ باقی اپنی جگہ خاموش رہتے ہیں (سیڈ کے ساتھ)۔
376138bd|- **اینویلپ گہرائی**: اینویلپ کتنا گہرا گرے: 100% خاموشی سے، 50% صرف آدھے تک۔
93d5a5f8|- **اینویلپ**: ہر حصے کا اس کی لمبائی پر لیول: ہموار، ابھرتا، ڈھلتا یا محراب دار۔ ہر ٹرانزیشن کو شکل دیتا ہے۔
a9a3d8d1|- **وقفہ**: حصوں کے درمیان خاموشی، 0 سے 2000 ms۔
1a30f469|- **لیول**: نتیجے میں اس سورس کا لیول۔
9b1e7eb2|- **لیول A**: نتیجے میں A کا لیول (صرف اس کے حصوں پر)۔
18aee86e|- **لیول B**: نتیجے میں B کا لیول (صرف اس کے حصوں پر)۔
fca61a14|- **پین**: اس سورس کے حصے بائیں دائیں کہاں بیٹھیں (اسٹیریو نتیجہ)۔
f58f2f06|- **پین A**: A کے حصے بائیں دائیں کہاں بیٹھیں (اسٹیریو نتیجہ)۔
5c2af51f|- **پین B**: B کے حصے بائیں دائیں کہاں بیٹھیں (اسٹیریو نتیجہ)۔
c734c87c|- **پیٹرن**: ALT A اور B کو برابر باری باری رکھتا ہے، RANDOM رینڈم چنتا ہے، A>B پہلے A، B>A پہلے B۔
9505ce63|- **ٹکڑے**: نتیجے میں کتنے ٹکڑے ہوں، 2 سے 1024 (ضرورت ہو تو سورسز دہراتے ہیں)۔
df5e9029|- **ہٹائیں**: اس سورس کو مرج سے نکالتا ہے (ٹریک کو چھوا نہیں جاتا)۔
cc227749|- **الٹا**: ہر حصے کے الٹا بجنے کا امکان۔
0bac5bc9|- **شکل**: حصوں کے درمیان کراس فیڈ کرو: برابر پاور (ڈیفالٹ)، لکیری یا S-کرو۔
b439c87b|- **شفل**: NONE ہر سورس کی ترتیب رکھتا ہے، EACH ہر سورس کو الگ ملاتا ہے، ALL سارے حصے ایک ساتھ ملاتا ہے۔
aef422da|- **سائز کا فرق**: ہر سورس کے اندر ٹکڑوں کی لمبائی کتنی مختلف ہو۔
a9ec92d7|- **سلائسز**: یہ سورس کتنے ٹکڑوں میں کٹے۔
5161ebeb|- **سلائسز A**: A کتنے ٹکڑوں میں کٹے، 2 سے 256۔
36b43c56|- **سلائسز B**: B کتنے ٹکڑوں میں کٹے، 2 سے 256۔
b3bb8332|- **سورس**: مکس کون سا سورس دکھائے: A، B، C… سے گزرنے کے لیے ٹیپ کریں۔
36523a24|- **سنک**: FREE: ٹکڑے جتنے حصے۔ A، LONGEST، SHORTEST: اس سورس جتنا لمبا؛ وہاں پہنچنے تک حصے جڑتے ہیں۔
f1e38932|- **ٹریک**: وہ ٹریک جسے یہ سورس پڑھتا ہے: آڈیو والے اگلے خالی ٹریک کے لیے ٹیپ کریں۔
088f559b|- **وزن**: یہ سورس کتنی بار استعمال ہو، A ‏(1 − B کا حصہ) اور B ‏(B کا حصہ) کے پیمانے پر۔
fb1ad0dd|- **کراس فیڈ**: ہر جوڑ پر برابر پاور کراس فیڈ، 0 سے 200 ms۔
280284ab|## Twilight
81976f84|منتخب ٹریک کی باریک ترمیم اور بحالی۔ ٹائم لائن پر منتخب کریں (دیر تک دبا کر کھینچیں)؛ پروسیس کریں چنا ہوا عمل لاگو کرتا ہے۔
3a932df3|### ترمیم کریں
1e5d292a|انتخاب، کلپ بورڈ، ترتیب اور پیسٹ، سب ریجنز پر: سیمپل تک درست، فوراً واپس۔
78e910f4|### لیول
f64eaf25|گین، نارملائز، لمبائی اور کرو کے ساتھ فیڈ اِن اور فیڈ آؤٹ، اینویلپس، DC، نرم کلپ، پیمائش۔
59c74c70|### ڈائنامکس
c185f361|انتخاب پر گیٹ، ایکسپینڈر، کمپریسر اور ٹرو پیک لمٹر۔
766351cd|پچ وہی رکھ کر ٹیمپو، لمبائی وہی رکھ کر پچ، ٹیپ کی رفتار، کسی لمبائی میں فٹ، ایک BPM سے دوسرے BPM تک۔
b7673242|### بحال کریں
051f73e4|شور کم کرنا، گنگناہٹ ہٹانا، کلک ہٹانا، پاپ ہٹانا، کلپنگ ٹھیک کرنا، رمبل، آواز کی صفائی اور خاموشیاں۔
8ebd98d4|### تجزیہ
c4542c26|ٹائم لائن ٹریک کو کیسے دکھائے (ویو، اسپیکٹروگرام، اسپیکٹرم)، پیمائش اور پہلے/بعد کا نقشہ۔
d3a2f91f|### چینلز (اعلیٰ)
08260f36|ادلا بدلی، مونو، ایک طرف، پولیرٹی، توازن، ٹریکس میں تقسیم، مونو اور اسٹیریو فائلیں۔
aed0fcd5|### نشانات (اعلیٰ)
186fdd67|مارکرز: شامل کریں، ان کے درمیان جائیں، ہٹائیں؛ آڈیو میں ملے اٹیکس اور بیٹس۔
46a941d1|### تاریخ (اعلیٰ)
324c99dd|ہر قدم جو واپس ہو سکتا ہے، نیا پہلے: کسی پر بھی واپس جائیں۔
9ef08406|- **+ مارکر**: پلے ہیڈ پر ایک مارکر۔
cb2489db|- **سب**: پورا ٹریک منتخب کرتا ہے۔
47192ed9|- **تجزیہ کریں**: انتخاب کا اوسط اسپیکٹرم اور اس کی سب سے مضبوط فریکوئنسی (اسپیکٹرم منظر میں دکھتی ہے)۔
0b76c88d|- **اٹیکس**: انتخاب (یا ٹریک) میں ملے ہر اٹیک پر ایک مارکر۔
76e7057a|- **B/A نقشہ**: ٹائم لائن کے نچلے دائیں کونے میں چھوٹا پہلے/بعد نقشہ دکھاتا یا چھپاتا ہے۔
c7e0871d|- **واپس**: اس قدم سے پہلے پر لوٹتا ہے (یہ اور اس کے بعد کا سب واپس ہو جاتا ہے)۔
2a8cf5ab|- **بیٹس**: آڈیو کا ٹیمپو ناپتا ہے، بیٹس نشان زد کرتا ہے اور ٹیمپو کو BPM → BPM کے FROM میں رکھتا ہے۔
9c6f705d|- **چینلز**: رینڈرنگ کے عمل اور پولیرٹی کن چینلز پر لگیں: دونوں، صرف بایاں یا صرف دایاں۔
1957a6c0|- **صاف کریں**: انتخاب ہٹاتا ہے۔
be000995|- **اینویلپ صاف کریں**: انتخاب جن ریجنز کو چھوتا ہے ان کے والیوم اینویلپس ہٹاتا ہے۔
af93c694|- **نشان صاف کریں**: سارے مارکرز ہٹاتا ہے۔
de1666da|- **کاپی کریں**: انتخاب کو کلپ بورڈ میں رکھتا ہے (کوئی آڈیو کاپی نہیں ہوتا: ریجنز انہی فائلوں کی طرف اشارہ کرتے ہیں)۔
1983cd56|- **کراپ**: پورے ٹریک میں سے صرف انتخاب رکھتا ہے۔
922b0430|- **کاٹیں**: انتخاب ہٹا کر کلپ بورڈ میں رکھتا ہے۔
9acd70b5|- **نشان حذف**: پلے ہیڈ کے سب سے قریب والا مارکر ہٹاتا ہے۔
08f78cfe|- **حذف کریں**: انتخاب ہٹاتا ہے؛ رپل کے ساتھ بعد والا حصہ خالی جگہ بھر دیتا ہے۔
64ec1be3|- **ڈپلیکیٹ**: انتخاب کی ایک کاپی اس کے فوراً بعد رکھتا ہے۔
a77fa3dc|- **کنارہ اِن**: پلے ہیڈ کے سب سے قریب ریجن کا آغاز پلے ہیڈ پر لاتا ہے۔
b87265d6|- **کنارہ آؤٹ**: پلے ہیڈ کے سب سے قریب ریجن کا اختتام پلے ہیڈ پر لاتا ہے۔
4b21179f|- **اختتام**: انتخاب کا اختتام سیکنڈز میں: لکھیں، یا 10 ms سے کھسکائیں۔
b1817674|- **بھول جائیں**: پروفائل بھول جاتا ہے؛ تب شور کم کرنا اسے سب سے خاموش حصوں سے اندازہ لگاتا ہے۔
58d190ed|- **داخل کریں**: انتخاب کے آغاز پر اتنی ہی لمبی خاموشی داخل کرتا ہے۔
68a72baa|- **جوڑیں**: ایک دوسرے کو آگے بڑھانے والے ریجنز جوڑتا ہے؛ باقی ایک فائل میں رینڈر ہوتے ہیں۔
78f63a8d|- **صرف L**: دونوں طرف بایاں حصہ۔
d1e29a94|- **سیکھیں**: انتخاب سے شور کا پروفائل سیکھتا ہے: ایسا وقفہ منتخب کریں جس میں صرف شور ہو۔
f9762bf0|- **لمبائی**: انتخاب کی لمبائی سیکنڈز میں (آغاز وہیں رہتا ہے)۔
f7318fd0|- **لوپ**: انتخاب پر لوپ مارکرز لگاتا ہے اور لوپ آن کرتا ہے۔
13f6051f|- **نشان لگائیں**: خاموشی کی ترتیبات سے ملی ہر خاموشی پر ایک مارکر۔
0148eb7b|- **نشان ▶**: پلے ہیڈ کو اگلے مارکر پر لے جاتا ہے۔
7de776f9|- **ملائیں**: A/B اصل کو نتیجے جتنی بلندی پر بجاتا ہے (منصفانہ موازنہ)، یا جیسا ہے ویسا۔
802ce5bb|- **پیمائش کریں**: انتخاب کا پیک، ٹرو پیک، RMS، DC، لاؤڈنس (LUFS) اور کلپ شدہ سیمپلز۔
15c7e801|- **مونو**: بائیں اور دائیں کا اوسط، دونوں طرف۔
95147768|- **منتقل کریں**: انتخاب کو پلے ہیڈ پر لے جاتا ہے۔
bc4090b1|- **عام**: چینلز جیسے ریکارڈ ہوئے۔
bca076d5|- **پیسٹ کریں**: انتخاب کے آغاز یا پلے ہیڈ پر پیسٹ کرتا ہے؛ کیسے، یہ پیسٹ کا عمل طے کرتا ہے (داخل کرنا، اوور رائٹ، مکس)۔
7e5d1c72|- **پولیرٹی**: چینلز میں چنے گئے چینلز پر انتخاب کی پولیرٹی الٹتا ہے۔
62160bb5|- **صرف R**: دونوں طرف دایاں حصہ۔
3f436a45|- **دوبارہ کریں**: ابھی واپس کیا گیا قدم دوبارہ کرتا ہے۔
8c39b94b|- **ریجن**: پلے ہیڈ کے نیچے والا ریجن منتخب کرتا ہے۔
4f87c8c0|- **ہٹائیں**: خاموشیاں ہٹاتا ہے (بعد والا حصہ آگے آ جاتا ہے)۔
f4823e01|- **الٹا**: انتخاب کو بالکل درست الٹا بجاتا ہے۔
903fa46b|- **رپل**: آن: حذف کرنا یا داخل کرنا بعد والے حصے کو کھسکاتا ہے۔ آف: باقی اپنی جگہ رہتا ہے۔
a3679c5a|- **چھوٹا کریں**: ہر خاموشی کو رکھی جانے والی لمبائی تک چھوٹا کرتا ہے۔
5daf9a3c|- **خاموشی**: انتخاب کو خاموش کر دیتا ہے؛ کچھ نہیں کھسکتا۔
b0b5ea91|- **تقسیم کریں**: پلے ہیڈ پر ریجنز کاٹتا ہے۔
ba6e2f67|- **چینل الگ کریں**: بائیں اور دائیں کو دو نئے ٹریکس پر رکھتا ہے۔
4959ba09|- **آغاز**: انتخاب کا آغاز سیکنڈز میں: لکھیں، یا 10 ms سے کھسکائیں۔
e24d10db|- **ادلا بدلی**: انتخاب میں بائیں اور دائیں کو بدلتا ہے۔
f6b7dc8a|- **S–E**: ٹرانسپورٹ کے آغاز اور اختتامی مارکرز کے درمیان منتخب کرتا ہے۔
15dc9404|- **ٹرم**: انتخاب جن ریجنز کو چھوتا ہے انہیں انتخاب تک ٹرم کرتا ہے۔
7474c77c|- **واپس کریں**: آخری قدم واپس کرتا ہے۔
b4300238|- **منظر**: ٹائم لائن منتخب ٹریک کو کیسے دکھائے: ویوفارم، اسپیکٹروگرام، یا انتخاب کا اسپیکٹرم۔
4bfd20d6|- **◀ نشان**: پلے ہیڈ کو پچھلے مارکر پر لے جاتا ہے۔
cfbf9dd0|## Sapphire
9da32d11|اس Sapphire ٹریک پر کمپوز کریں: ایک ماڈیولر انسٹرومنٹ یا SoundFonts، کیز، MIDI، سیکوینسرز یا ٹریکر سے بجائے گئے؛ پروسیس کریں اسے رینڈر کرتا ہے۔
884b1d48|### گانا
e3b71941|ٹریکر کا گانا: اس کے انسٹرومنٹ (ماڈیولر پیچ یا SoundFont پری سیٹس)، چینلز، فی بیٹ قطاریں، رفتار۔
930ce133|### پیٹرن
859dca45|ٹریکر میں دکھایا گیا پیٹرن، اس کی لمبائی، نئے یا کلون پیٹرن، اور وہ کس ترتیب سے بجتے ہیں۔
86716541|### ریک
91179cd2|پیچ کے ماڈیولز۔ دو ٹیپ سے جوڑیں: ایک آؤٹ پٹ، پھر ایک روشن ان پٹ۔ کنٹرولز کے لیے ماڈیول کے نام پر ٹیپ کریں۔
27be08ed|### کیبلز (اعلیٰ)
83ca60a7|ہر کنکشن، آؤٹ پٹ سے ان پٹ تک؛ ✕ ایک ہٹاتا ہے۔ 'late' کیبلز ایک سب بلاک بعد لوپ بند کرتی ہیں۔
05f884dc|### آواز
5a682abd|نوٹس آوازیں کیسے بنتے ہیں: مونو، لیگاٹو یا پولی، یونیسن، ڈی ٹیون، اسٹیریو پھیلاؤ، پورٹامینٹو۔
0f28b705|### کیز
d0d57c70|کئی انگلیوں سے بجائیں؛ ریکارڈ ٹرانسپورٹ چلتے وقت بجائے گئے نوٹس رکھتا ہے۔
00284ad1|### پیچ
c550416c|نیا انسٹرومنٹ، چار مثالیں، اور سیشن میں رکھے پری سیٹس۔
ba44861c|- **آرپ**: چینل کا آرپیجیئیٹر: بند، اوپر، نیچے، اوپر نیچے، ترتیب (جیسا بجایا)، رینڈم، کورڈ۔ دبائے ہوئے نوٹس آرپ ریٹ کی گرڈ پر ایک پیٹرن بن جاتے ہیں۔
c2b912fe|- **آرپ گیٹ**: ہر آرپیجیو نوٹ کتنا چلے، اس کے اسٹیپ کے حصے کے طور پر۔
0306e3ef|- **آرپ لیچ**: آن: کیز چھوڑنے کے بعد بھی آخری کورڈ بجتا رہتا ہے، نئے کورڈ تک۔
648dab0c|- **آرپ آکٹیو**: آرپیجیو کتنے آکٹیو چڑھے (1 سے 4)۔
0ef03fe0|- **آرپ ریٹ**: آرپیجیئیٹر کے ہر اسٹیپ کی لمبائی: 1/4، 1/8، 1/16، 1/32 یا ٹرپلٹس۔
9d73f9fa|- **آرپ سوئنگ**: ہر دوسرے اسٹیپ کو آدھے اسٹیپ تک دیر کرتا ہے۔
366d499a|- **اٹیک**: نوٹ کو پورے لیول تک پہنچنے میں کتنا وقت لگے۔
43aa86a7|- **بیس**: مثال: مونو بیس، آرا اور سب ایک لیڈر فلٹر سے اس کے اینویلپ کے ساتھ، لیگاٹو گلائیڈ۔
bd3fdac7|- **بیٹس**: زیرِ ترمیم پیٹرن کی لمبائی، بیٹس میں۔
97dbb69c|- **چینل**: وہ چینل جسے چینل صفحہ سیٹ کرتا ہے (ٹریکر کرسر والا چینل)۔
ddff89ed|- **چینلز**: ٹریکر کے چینلز (7 سے 16)؛ ہر ایک ایک وقت میں ایک نوٹ بجاتا ہے، اس انسٹرومنٹ سے جو اس کے نوٹس بتاتے ہیں۔
ef23c5b6|- **کورڈ**: آن: نوٹ کے بعد کرسر وہیں رہتا ہے، اس لیے اگلے نوٹس کورڈ بناتے ہیں۔
0e2e1e07|- **کلون**: دکھائے گئے پیٹرن کی کاپی گانے میں (اور ترتیب کے آخر میں) شامل کرتا ہے۔
6d21c644|- **کٹ آف**: فلٹر کہاں سے کام کرنا شروع کرے۔
abb961be|- **ڈیکے**: پھر سسٹین تک گرنے میں کتنا وقت لگے۔
164a7048|- **ڈیلے**: نوٹ کو اس کی قطار کے اندر تھوڑا بعد کھسکاتا ہے۔
e59e5ed2|- **ڈی ٹیون**: یونیسن آوازیں کتنی بے سُری ہوں، سینٹ میں (باہری آوازیں)۔
932fcb78|- **ڈرون**: مثال: نیچا آرا، پنجم اور گلابی شور دھیرے چلتے گونجنے والے لیڈر سے؛ ایک کی دبائے رکھیں۔
67c73b4c|- **نکالیں**: زیرِ ترمیم پیٹرن ہٹاتا ہے (اور ارینجمنٹ میں اس کے کلپس بھی)۔
0f3b2df9|- **اینویلپ مقدار**: فلٹر اینویلپ کٹ آف کو کتنے آکٹیو کھولے (یا بند کرے)۔
45570afe|- **اینویلپ**: SoundFont ماڈیول کا اینویلپ: فائل کا اپنا، یا حسب ضرورت (ہر نوٹ کے لیے اٹیک، ڈیکے، سسٹین، ریلیز، پری سیٹ کے اپنے سے شروع)۔
61e03f17|- **فیڈ اِن**: رکھے گئے حصے کے آغاز پر فیڈ، تاکہ کلک نہ ہو۔
ba288975|- **فیڈ آؤٹ**: رکھے گئے حصے کے آخر میں فیڈ۔
cb6f7547|- **فلٹر**: SoundFont ماڈیول کا فلٹر: بند، لو پاس، ہائی پاس، بینڈ پاس یا نوچ، کٹ آف اور ریزوننس سے شکل لیتا ہوا۔
8e764f2f|- **باریک**: سینٹ میں باریک ٹیوننگ: منتخب نوٹس کی، یا کسی لیئر یا SoundFont ماڈیول کی پوری آواز کی۔
c0c24c1a|- **FX 1**: چینل کا پہلا اثر (Charon EQ، Heisenberg، Wagner، کمپریسر، گیٹ، لمٹر) اپنی ڈیفالٹ ترتیبات کے ساتھ؛ بدلنے کے لیے ٹیپ کریں۔
d12007e9|- **FX 1 MIX**: خشک چینل (0 %) سے صرف اثر (100 %) تک۔
6c09df61|- **FX 2**: چینل کا دوسرا اثر، پہلے کے بعد۔
20f5b88d|- **FX 2 MIX**: خشک چینل (0 %) سے صرف اثر (100 %) تک۔
9e60daed|- **FX ترمیم**: نیچے کے سلائیڈر چینل کے دو اثرات میں سے کسے بدلیں۔
3a179e08|- **FX مکس**: خشک چینل (0 %) سے صرف اثر (100 %) تک۔
30a642c8|- **گین**: سیمپل کا اپنا گین، dB میں (نارملائز اسے یوں سیٹ کرتا ہے کہ رکھے گئے حصے کا پیک 0 dB ہو)۔
fd914c5f|- **گیٹ**: نوٹ اپنی لمبائی کا کتنا حصہ بجے (باقی اگلے نوٹ تک خاموشی)۔
c6077d26|- **گلائیڈ**: پورٹامینٹو: پچ کو نئے نوٹ تک جانے میں لگنے والا وقت۔
7118b304|- **انسٹرومنٹ**: وہ انسٹرومنٹ جو منتخب نوٹس بجاتے ہیں۔
e476dae5|- **کی ٹریک**: کٹ آف بجائی گئی کی کے ساتھ کتنا چلے۔
f91e4373|- **لیگاٹو گلائیڈ**: آن: صرف دبائے ہوئے نوٹ سے اگلے تک پھسلتا ہے۔ آف: ہر نوٹ پھسلتا ہے۔
1c8c05c2|- **لمبائی**: منتخب نوٹس کتنے چلیں، قطاروں میں۔
caadb1b2|- **لیول**: کسی لیئر یا SoundFont ماڈیول کا لیول، dB میں۔
57d8e17d|- **لوپ فیڈ**: لوپ کے اختتام سے اس کے آغاز تک کراس فیڈ، تاکہ لوپ میں کلک نہ ہو۔
9e258c13|- **MIDI**: جڑے ہوئے MIDI آلات (USB یا بلوٹوتھ): ان کے نوٹس منتخب انسٹرومنٹ ٹریک بجاتے ہیں۔
80e77958|- **موڈ**: mono: ایک نوٹ، ہر نوٹ دوبارہ شروع ہوتا ہے؛ legato: ایک نوٹ، دبائے ہوئے نوٹس دوبارہ شروع ہوئے بغیر پھسلتے ہیں؛ poly: ہر نوٹ کی ایک آواز۔
75db9429|- **نیا**: پیچ: خالی ٹریک کو انسٹرومنٹ بناتا ہے، یا بنیادی آواز دوبارہ لوڈ کرتا ہے۔ پیٹرن: گانے میں ایک خالی پیٹرن شامل کرتا ہے۔
160477b4|- **نئی لمبائی**: لکھا گیا نوٹ کتنا چلے، قطاروں میں۔
c3271ab3|- **نوٹس**: ٹریک پر ریکارڈ ہوئے نوٹس: ٹرانسپورٹ کے ساتھ بجتے ہیں اور پروسیس اور ایکسپورٹ میں جاتے ہیں؛ صاف کرنے کے لیے ٹیپ کریں۔
f0cc32d7|- **آکٹیو**: کی بورڈ کا سب سے نیچا C۔
74a31536|- **پیڈ**: مثال: پولی پیڈ، ہر آواز میں دو آرے، یونیسن 2، دھیما فلٹر LFO، لمبا اینویلپ۔
d936304f|- **پین**: بائیں یا دائیں (SoundFont ماڈیول پر ہر سیمپل کی اپنی جگہ میں جمع ہوتا ہے)۔
734f5aa5|- **پینک**: ہر انسٹرومنٹ کو خاموش کرتا ہے (اٹکا ہوا نوٹ)۔
ac882857|- **پیٹرن**: ٹریکر میں دکھایا اور ترمیم کیا جانے والا پیٹرن۔
5e0ecc73|- **پیڈل**: کرسر والے چینل کا سسٹین پیڈل: دبا، اٹھا، کوئی نہیں۔ دبا رہنے تک نوٹ کا اختتام اس کا انتظار کرتا ہے۔
75a7a64f|- **پچ**: کیز کے ساتھ چلتا ہے (ROOT پر جیسا ہے ویسا بجتا ہے)، یا ہر کی پر اپنی پچ۔ سلائسز ہمیشہ اپنی پچ رکھتے ہیں۔
41c0a167|- **چلائیں**: کی دبائے رکھنے تک بجنے والا سیمپل (اپنے ریلیز کے ساتھ)، یا کی کچھ بھی کرے، ایک بار آخر تک (ڈرمز، ضربیں)۔
a271f1f7|- **آرپ کو نوٹس میں لکھیں**: چینل کا آرپیجیئیٹر جو بجاتا ہے اسے پیٹرن میں نوٹس کی صورت لکھتا ہے، اور آرپیجیئیٹر بند کرتا ہے۔
24c1335b|- **امکان**: نوٹ کے ہر بار بجنے کا امکان (گانے کے سیڈ سے طے: رینڈر ویسا ہی لگتا ہے جیسا سنا)۔
6ebe624c|- **کوانٹائز**: منتخب نوٹس کو قطاروں پر لے آتا ہے۔
8eb6c393|- **ریکارڈ**: آن: ٹرانسپورٹ چلتے وقت بجائے گئے نوٹس ٹریک پر رہتے ہیں (روکیں انہیں رکھ لیتا ہے؛ واپس کریں انہیں ہٹاتا ہے)۔
709c1141|- **ریلیز**: کی چھوڑنے کے بعد نوٹ کتنی دیر میں مدھم ہو۔
b0b2c636|- **ہٹائیں**: ٹریک کو دوبارہ خالی ٹریک بناتا ہے (واپس کریں انسٹرومنٹ لوٹا دیتا ہے)۔
2ac494c0|- **چینل رینڈر کریں**: گانے کا صرف یہ چینل (اس کے آرپیجیئیٹر اور اثرات سمیت) Kadavra کے لیے ایک نئے آڈیو ٹریک میں رینڈر کرتا ہے۔
4cbe40db|- **ریزوننس**: فلٹر اپنے کٹ آف پر کتنا گونجے۔
bb290659|- **بنیادی سُر**: وہ کی جس پر سیمپل اپنی پچ پر بجتا ہے (یا گانا صفحے پر اسکیل کا پہلا نوٹ)۔
04fc54c3|- **قطاریں**: دکھائے گئے پیٹرن کی لمبائی قطاروں میں (1 سے 256)۔
16cd81d5|- **قطار/بیٹ**: سیشن ٹیمپو کی فی بیٹ قطاریں: 4 پر 4/4 میں ہر قطار سولہواں نوٹ ہوتی ہے۔
3cae10d6|- **پری سیٹ محفوظ کریں**: اس پیچ کو اس کے نام سے سیشن میں رکھتا ہے، تاکہ کسی بھی انسٹرومنٹ ٹریک پر لوڈ ہو سکے۔
ff9e8536|- **اسکیل**: گانے کا اسکیل (14 پہلے سے موجود)۔ اسکیل لاک آن ہو تو لکھے گئے نوٹس اسی پر پڑتے ہیں۔
ba68328d|- **اسکیل لاک**: آن: اسکیل سے باہر لکھا گیا نوٹ اسکیل کے سب سے قریب نوٹ پر لکھا جاتا ہے (برابری پر نیچے کی طرف)۔
924320a6|- **ترتیب**: مثال: 8 اسٹیپ کی دھن اور یوکلیڈین ہائی ہیٹ جو ٹرانسپورٹ کے ساتھ بجتے ہیں (چلائیں دبائیں)۔
090b07f9|- **گانا**: اس ٹریک کے لیے نوٹس کا گانا بناتا ہے (ٹریکر، پیانو رول، کرو، ارینجمنٹ)۔
e5faf274|- **رفتار**: فی قطار ٹکس: سلائیڈز، وائبریٹو، ڈیلے اور ری ٹریگر کتنی باریکی سے چلیں (گانے میں Axx اسے بدلتا ہے)۔
12ff7ec0|- **پھیلاؤ**: یونیسن آوازیں بائیں دائیں کتنی پھیلیں۔
3d833932|- **آغاز**: سیمپل میں نوٹس کہاں سے شروع ہوں۔
fa4ade62|- **اسٹیپ**: نوٹ لکھنے کے بعد کرسر کتنی قطاریں آگے بڑھے۔
2d8bd2b7|- **سسٹین**: کی دبی رہنے تک برقرار لیول۔
553ed9e7|- **ٹریکر**: آن: انسٹرومنٹ ایک ٹریکر گانا بن جاتا ہے (اس کا پیچ انسٹرومنٹ 01 ہے)۔ آف: اکیلے پیچ پر واپس (واپس کریں گانا لوٹا دیتا ہے)۔
2794c945|- **ٹرانسپوز**: منتخب نوٹس کو سیمی ٹونز میں کھسکاتا ہے؛ SoundFont ماڈیول پر پورا پری سیٹ (±24)۔
9e73d9d6|- **یونیسن**: ہر آواز میں آسیلیٹرز، ڈی ٹیون (ڈی ٹیون) کیے اور اسٹیریو میں پھیلائے گئے۔
9fbb84dd|- **ویلوسٹی**: اسکرین کی کیز کتنی زور سے بجیں۔ لیئر یا SoundFont ماڈیول پر: ویلوسٹی لیول کو کتنا بدلے (0 %: ہمیشہ پورا)۔
c4f8e026|- **منظر**: Sapphire میں منظر والے حصے میں کیا دکھے: ٹائم لائن یا ٹریکر۔
e4bac32e|- **آوازیں**: پولی موڈ میں ایک ساتھ بجنے والے نوٹس (یونیسن کے ساتھ نوٹس × یونیسن زیادہ سے زیادہ 16)۔ SoundFont ماڈیول پر: 1 سے 32 (اسٹیریو سیمپل دو لیتا ہے)۔
5861bcbb|- **والیوم**: ٹریک کے فیڈر سے پہلے انسٹرومنٹ کا لیول۔
b96c2cee|- **ویو**: آسیلیٹر کی شکل: آرا، مربع (پلس کی چوڑائی کے ساتھ)، مثلث، سائن، شور۔
64c25603|- **گیارہ زبانیں** (1.5.4): ⚙ ← زبان — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو۔ پوری اسکرین اور یہ دستی کتاب ساتھ بدل جاتی ہیں۔ مکسر میں چینل اوپر والی قطار کے نیچے نرمی سے مدھم ہو جاتے ہیں۔
"""
}
