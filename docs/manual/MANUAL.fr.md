# Kadavra — manuel (v1.18.0)

Rédigé à partir des propres descriptions de l'app : ses modules, ses pages et ses commandes. Dans l'app : ? dans le panneau d'un module.

## Prise en main

- **Les pistes** sont en haut : ajoutez-en une (+) et choisissez son type — Kadavra (audio et ses modules), Lambda (bruit, drones, images), Sapphire (composition). La session de la piste sélectionnée détermine les modules proposés par le panneau.
- **L'arpégiateur** (1.18.0) : dans un canal, **+ Ajouter** → Arpégiateur. En haut, ce qu'il joue sur deux mesures ; **Partir de…** en propose des tout prêts, **Surprends-moi** en crée un au hasard. **NOTES** : l'ordre, la vitesse des pas, les octaves, la durée, quand il recommence. **PAS** : un motif de 32 pas au plus — touchez-en un pour le choisir, encore pour le taire, dessinez dessus pour les vélocités ; chacun a sa note, son octave, ses demi-tons, son roulement, sa chance et sa durée, ou se lie au précédent. **RYTHME** : des coups répartis également sur les pas, chance, swing, roulements. **HAUTEUR** : une montée à chaque cycle, une seconde voix, la gamme du morceau. **GROOVE** : vélocités, accents, égrené, temps souple. Le clavier le joue en direct tant que les touches sont tenues ; **≡ → Le transformer en notes** l'écrit.
- **Les grands morceaux** (1.18.0) : canaux et effets sont préparés en arrière-plan ; quand un son ou un effet ne tient pas dans la mémoire du téléphone, il est laissé de côté et l'app le dit. Si Android ferme l'app, le démarrage suivant dit pourquoi.
- **L'aiguille et le clavier** (1.17.2) : touchez ou faites glisser les numéros de mesure du Tracker pour placer l'aiguille là où le morceau doit jouer ; en paysage, le clavier du canal se replie dans sa barre (⌨ Keys) et apparaît aussi avec un effet ouvert ; un morceau joue jusqu'à la fin même avec des marqueurs laissés sur la ligne de temps de Kadavra.
- **Touches et vélocité** (1.17.1) : les touches du piano roll, à gauche, se jouent — une touche sonne tant qu'on la tient, un glissement joue les touches traversées ; une note dessinée garde la vélocité de la dernière note posée, touchée ou modifiée, comme elle garde sa durée.
- **Les modules** se choisissent avec ‹ › en haut. Tout est visible (1.17) : les onglets des pages passent à la ligne, et une page montre tous ses groupes, l'un sous l'autre, séparés par un trait fin. Le panneau défile quand il dépasse la hauteur de l'écran. Aucune astuce ne recouvre l'écran (0.75) : en cas de doute, le **?** — en haut de chaque module et dans la rangée du haut de Sapphire — ouvre ce manuel. Un double appui sur un curseur le remet à sa valeur par défaut, et pendant qu'on le fait glisser, sa valeur flotte au-dessus (avec « fin » quand le doigt s'écarte du curseur pour des pas plus fins).
- **La forme d'onde** (0.77) est l'endroit où l'on édite l'audio. **Appui** : la tête de lecture y va. **Glisser** à un doigt : défilement ; à deux doigts : zoom. **Appui long sur une région** : elle est sélectionnée — faites glisser ses **bords** pour la rogner, ses **poignées de fondu** rondes (coins du haut) pour régler ses fondus, ou faites un **appui long puis glissez** son corps pour la déplacer ; les bords s'aimantent aux autres bords, à la tête de lecture et aux marqueurs. **Appui long puis glisser** ailleurs : une sélection temporelle, dont les **bords** se déplacent aussi. Faire glisser un bord ou un fondu avec le doigt au-dessus ou en dessous de la rangée est plus précis (et sans aimantation). Les touches au-dessus de la forme d'onde suivent la sélection — une région (scinder, dupliquer, inverser, gain, supprimer…), une sélection temporelle (fondu d'entrée, fondu de sortie, silence, rogner, ajuster, copier, couper, coller, supprimer, boucle, normaliser ; tout Twilight est un module à part) — et **⋯** affiche toutes les touches. Annuler ↶ et Rétablir ↷ sont toujours là ; le scrub s'active dans le ⚙.
- **Dans Sapphire** (0.78) **Annuler** ↶ et **Rétablir** ↷ sont toujours dans la rangée du haut : dans le Tracker, le piano roll, un canal, le master. L'écran d'un canal a un **clavier** en bas (**⌨ Clavier** l'ouvre ou le replie ; mémorisé) : plusieurs doigts jouent des accords, un doigt qui glisse joue chaque touche qu'il traverse ; − et + changent l'octave, Vel la force de jeu. Le son passe par l'instrument, les effets et le master du canal : tout changement s'entend aussitôt. Dans le piano roll, une note sélectionnée a son propre point de durée ; avec plusieurs, un point en bas à droite de la sélection indique leur durée commune (ou « mixte ») et les modifie toutes ; l'anneau en haut à droite les étire proportionnellement.
- **Lecture** (0.81) : la touche à côté du transport indique comment la lecture se poursuit — **→ Avancer** continue après la fin jusqu'à l'arrêt, **↺ Boucle** revient au point de départ quand le contenu (ou le marqueur de fin) se termine. ⟳ boucle toujours entre les marqueurs.
- **Les en-têtes du Tracker** (0.81) ont **S** (solo : seuls les canaux en solo jouent) et **M** (muet) — depuis la 0.86, deux touches rondes en verre dépoli clair, allumées de leur couleur quand elles sont actives ; à l'horizontale, l'oscilloscope remplit la moitié basse de l'en-tête. L'écran d'un canal a S à côté de M. Dans le piano roll, glisser n'importe où dans le cadre d'une sélection déplace toutes les notes sélectionnées.
- **La colonne du master** (0.84) est la première du Tracker — à gauche (en vertical) ou en haut (en horizontal), aussi large qu'un canal : son nom et son oscilloscope ; appuyez sur son en-tête pour ouvrir son écran. Ce n'est pas un canal : on ne peut ni la déplacer ni la supprimer, et les canaux glissés dessus se placent juste après elle.
- **L'automation du master, en blocs** (0.85) : la colonne du master contient les blocs de son volume — le mix (0.86). Un appui sur un emplacement vide : + Bloc ici (quatre temps, au niveau de cet endroit), ou + Ligne d'automation pour le tempo ou ses effets, en lignes (AUTO M) à côté, comme pour un canal. Appuyez sur un bloc pour le sélectionner, à nouveau pour le dessiner ; faites-le glisser pour le déplacer ; maintenez-le pour Modifier, Durée, Supprimer. Les blocs d'une ligne ne se chevauchent pas ; en dehors, la courbe garde sa valeur. Un morceau avec d'anciennes courbes de master reçoit un bloc par courbe, sur ses points (même son).
- **Un nouveau morceau commence sans canaux** (0.87) : le **+** du Tracker ajoute ce dont le morceau a besoin, un élément à la fois — un bloc (sur un nouveau canal d'instrument, à la tête de lecture), de l'audio (un nouveau canal audio), un canal vide, un bloc de mix sur le master ou une ligne d'automation du master. Les en-têtes affichent un nom court : celui du canal, ou son numéro et ce qu'il joue.
- **Le master fonctionne comme un canal** (0.87) : un appui sur un emplacement vide ouvre le même petit menu — + Bloc (le mix dans sa colonne ; celui de la ligne dans une ligne), + Automation (le tempo, ses effets), Coller ; maintenir puis déplacer marque ses blocs avec ceux des canaux (déplacés, copiés, supprimés ensemble) ; un bloc sélectionné a un point de durée à sa fin.
- **La vue** (0.87) : Plus… → Vue : suit l'aiguille (seulement pendant la lecture ; un doigt sur la grille la met en pause un instant) ou reste là où vous la laissez. Un appui sur un bloc, une sélection ou une modification ne la déplace jamais, dans le Tracker comme dans le piano roll. Les noms près du bord continuent sous le côté qui s'estompe au lieu de se casser en colonne de lettres.
- **La colonne d'un canal est entièrement à ses blocs** (0.85) : l'étroite bande de volume à droite a disparu. Le volume d'un canal s'automatise comme le reste : + Automation → Mix → Volume, dans sa propre ligne.
- **Ajouter après / Ajouter avant** (0.85) : le menu d'un canal (maintenez son en-tête, ou le ≡ de son écran) ajoute un canal vide juste après lui (à sa droite, ou en dessous en horizontal) ou juste avant.
- **Les options d'une note** (0.85) : Copier, Supprimer, Magnétisme, Plus… apparaissent quand une note est maintenue, ou pour un groupe de deux notes ou plus — pas quand une note est dessinée ou touchée. Elles flottent à l'écart de l'anneau d'étirement et du point de durée du groupe.
- **Marquer des blocs** (0.84) : maintenez le doigt sur la grille du Tracker et déplacez-le : les blocs qu'il survole sont marqués ensemble (un bloc déjà sélectionné les rejoint) et un cadre clair les entoure. Glisser n'importe où dans ce cadre les déplace tous, dans le temps et entre les canaux (les blocs d'automation gardent leur ligne). Leurs pastilles (0.86) : **Copier** (tels qu'ils sont placés), **Supprimer**, **Terminé** ; le menu rapide d'un emplacement vide propose alors **Coller** : le premier bloc à cet endroit, le canal le plus bas dans celui-ci, les autres là où ils étaient. Un appui sur un emplacement vide les relâche ; un appui sur un bloc le sélectionne seul. Maintenu immobile puis relâché, un bloc ouvre toujours son menu, et un emplacement vide son menu rapide.
- **Dessiner pendant la lecture** (0.84) : pendant la lecture, les notes dessinées ou déplacées dans le piano roll restent muettes (elles sonnent quand l'aiguille les atteint) ; à l'arrêt, une note guide sonne à chaque fois qu'une note est déplacée vers le haut ou le bas. **↺ Boucle** revient dès que le dernier bloc se termine ; si la lecture démarre dans le silence qui suit, ce silence est d'abord joué une fois.
- **Les canaux de Sapphire** démarrent vides. Appuyez sur l'en-tête d'un canal dans le Tracker pour ouvrir son écran, puis **+ Ajouter** des modules : instruments (Kadavra Console, oscillateur, synthé FM, corde pincée, sampler, SoundFont, boîte à rythmes, patch modulaire), l'arpégiateur, des effets. Chaque module s'ajoute au son à sa place, de haut en bas, et rien n'est remplacé : un effet agit sur ce qui le précède, donc dans oscillateur → Wagner → oscillateur, le second oscillateur sonne sans effet. Faites glisser un cadre pour réordonner ; son ≡ le copie (à coller sur n'importe quel canal avec + Ajouter), le duplique ou le retire.
- **Kadavra Console** (0.63) : + Ajouter → Kadavra Console — la banque de sons propre à l'app, ronde et douce, aux 32 kHz d'une console : les 128 instruments General MIDI par famille (piano, percussions chromatiques, orgue, guitare, basse, cordes, ensemble, cuivres, anches, flûtes, synth lead, pads et effets, instruments du monde, percussifs, effets sonores), les voix Kadavra (Upright Piano, Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Spiccato Strings, Breathy Flute, Aero Pad, Sky Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle, Console Chirp) et trois kits sur la table de batterie General MIDI (Console ; Bossa, avec balais, rimshot et surdo ; Aero, avec gouttes d'eau et verre). Il joue comme un module SoundFont (enveloppe, timbre, niveau). Il figure aussi dans la liste des SoundFonts de la banque. Crédits : piano, Salamander Grand Piano V3 d'Alexander Holm (CC-BY 3.0) ; cordes, cuivres, bois et piano droit, VSCO 2 Community Edition de Versilian Studios (CC0) ; claviers à lames, harpe, clavecin, saxo, kalimba et percussions, VCSL (CC0) ; le reste est synthétisé par Kadavra.
- **Console Bank 2** (0.82) : les instruments répondent au toucher. Le piano a quatre nuances enregistrées, les instruments frappés et pincés une attaque plus douce et plus sombre, les enregistrements leurs prises douces et fortes : jouez doucement et le son change, pas seulement son niveau. Les cordes, les cuivres et les bois sont désormais des enregistrements. Le téléphone sonne tant que la touche est tenue ; l'ancien s'appelle Console Chirp. À vélocité maximale, tous les autres instruments sonnent comme avant, et les morceaux faits avec la première banque la conservent.
- **Canaux d'automation** (0.64) : dans le Tracker, + Automation (un appui sur un emplacement vide) ajoute un canal d'automation à côté du canal, de la largeur d'un canal, pour l'un de ses paramètres ; son en-tête indique AUTO et ce qu'il fait varier, et une ligne translucide marque la valeur par défaut du paramètre. Ses blocs affichent leur courbe ; Modifier l'ouvre pour la dessiner : avec **✎ Dessiner** activé, un doigt qui passe trace la courbe, point relié à point par des droites (un zigzag qui suit le doigt, jamais en escalier ; ce qu'il recouvre est remplacé), deux doigts déplacent et zooment ; **✋ Déplacer** fait défiler à un doigt comme avant. Un appui ajoute un point, un glissé en déplace un, un appui long change sa forme (palier, droite, courbes) ; la valeur par défaut apparaît en ligne translucide. Depuis la 0.83, un réglage automatisé de délai ou de réverbération est calculé à côté de la lecture, pas à l'intérieur, si bien qu'une ligne en mouvement ne risque pas de clic ; un rendu l'applique quand même sur place, toujours à l'identique.
- **Le Tracker à l'horizontale** (0.66 ; dans Général depuis la 1.2.0) : Général (le ⚙ de la barre) → TRACKER **⇅ Vertical** / **⇆ Horizontal** — le temps de gauche à droite, les canaux en lignes, leurs en-têtes à gauche, les numéros de mesure en haut, les canaux d'automation en lignes sous leur canal ; notes et courbes montent. Tout fonctionne de la même façon, tourné ; le choix est mémorisé.
- **Son de démarrage** (0.67–0.75) : à l'ouverture de l'app, une fois chargée, le son de Kadavra retentit et le logo s'anime en moins d'une seconde — ses points dodus et brillants arrivent de partout sur l'attaque du son, chacun vivant à sa façon, tournent autour du coin supérieur gauche de plus en plus vite, puis se rassemblent dans le logo avec un léger rebond, leur éclat s'estompant là où le logo naît ; l'écran derrière passe du flou au net. C'est le son lui-même qui donne le tempo (pas la rotation de l'écran). La touche **Son de démarrage** du Manuel le coupe ou le rétablit. Les points du logo sont légèrement nacrés, sans ombre (0.74).
- **La banque de sons** : les SoundFonts et samples que vous importez restent dans l'app pour tous les morceaux (+ Ajouter → SoundFont ou Sampler les liste, avec Importer). Un module SoundFont affiche son preset en grand (‹ ›, Presets… avec recherche) et a sa propre enveloppe, son timbre et son niveau ; « Garder dans la banque » conserve un module avec ses réglages. Un morceau copie ce qu'il utilise.
- **Autres formats d'instrument** (0.61) : Importer… dans la liste des SoundFonts accepte un .sf2, un **.sf3** (ses samples compressés décodés) ou un **.zip** (ou .dslibrary) d'instruments **SFZ** ou **DecentSampler** avec leurs samples — chacun devient un preset d'un SoundFont de la banque : zones de touches et de vélocité, notes fondamentales, accord, volume, panoramique, boucles et enveloppe de volume sont conservés (pas les filtres, la modulation, les déclenchements au relâchement ni les keyswitches ; des round robins, le premier).
- **Le sampler** : + Ajouter → Sampler prend un sample de la banque, n'importe quel fichier audio (WAV, MP3, FLAC, OGG…) ou une piste à la tête de lecture. Dans SAMPLE, faites glisser S et E pour garder un passage, L pour le mettre en boucle ; Normaliser, Détecter la note (ROOT accordé), Inverser, fondus, Tranches (aux transitoires ou égales, une par touche), une fois ou tant que la touche est tenue, à sa propre hauteur ou à celle des touches.
- **La boîte à rythmes** : + Ajouter → Boîte à rythmes. PADS : 16 pads (appuyez sur l'un pour l'écouter et le modifier), chacun un son de batterie synthétisé (grosse caisse, caisse claire, clap, charleys, toms, rimshot, cloche, cymbale, claves, zap, bruit, goutte d'eau, shaker) ou un sample (banque, une piste, n'importe quel fichier audio), avec accord, déclin, niveau et panoramique ; PAD : timbre, claquement, saturation, groupe d'étouffement (le charley fermé coupe l'ouvert), inversion, début et fin d'un sample ; KIT : Boom, Punch, Synthwave, Bossa (grosse caisse feutrée, rimshot, balai, shaker, surdo, agogô, triangle, pandeiro ; un peu de swing), Aero (grosse caisse ronde, claquement, gouttes d'eau, bulle, verre, carillon, scintillement), Crushed, Lo-fi, Trap, Techno. PAS : une grille des pads sur le bloc du canal (+ 1 mesure en crée un) : appuyez sur un pas pour l'activer ou le désactiver, maintenez-le pour le modifier — vélocité, probabilité, ratchet (le coup répété dans le pas, sa hauteur et sa vélocité qui évoluent), grille (1/8, 1/16, 1/32, triolets), swing, remplir un pad (chaque pas, contretemps, temps…). Les pas sont des notes ordinaires : le Tracker et le piano roll les affichent aussi. Un pas peut jouer son pad **à l'envers** (REVERSE ; les touches une octave et une tierce au-dessus des pads, 52–67, les jouent à l'envers).
- **Breaks** : KIT → Découper un break… — une boucle (de la banque, d'une piste à la tête de lecture ou de n'importe quel fichier audio) découpée sur ses frappes ou en 8 ou 16 tranches égales sur les pads (elles se coupent entre elles), accordée pour durer 1, 2 ou 4 mesures au tempo du morceau, et son ordre d'origine écrit dans un nouveau bloc, prêt à être réarrangé, répété et inversé.
- **Stutter** (+ Ajouter → Breaks et saleté) : un beat repeat — à chaque temps, 2 temps, mesure…, depuis OÙ et pendant COMBIEN DE TEMPS, une tranche de la GRILLE (1/4 à 1/64, triolets) est capturée et répétée, chaque répétition avec plus de FADE et de PITCH, à l'envers si demandé, avec une PROBABILITÉ décidée chaque fois de la même façon. **Crusher** : saturation vers une forme (douce, dure, repli, redressement), fréquence d'échantillonnage, bits, timbre, sortie. Les deux fonctionnent aussi sur les pistes, les bus et le master, au tempo du morceau.
- **Synthwave** (0.62) : + Ajouter → **Synthé FM** (deux opérateurs : RATIO, DEPTH, DEPTH DECAY, DEPTH HOLD, FEEDBACK — pianos électriques, cloches, basses), oscillateurs jusqu'à 7 voix à l'unisson (un supersaw) ; effets **Chorus** (modes I, II, I+II ou libre) et **Pump** (le niveau baisse à chaque temps, 1/8, 1/2 ou mesure et revient selon une courbe : le pompage de sidechain au tempo du morceau).
- **Des modules plus poussés, sans presets** (0.65) : les sons se construisent, ils ne se choisissent pas — + Ajouter ne propose que des modules. **Corde pincée** (Karplus–Strong) : BRIGHTNESS (du feutre au médiator), RING (secondes avant extinction au do central ; les notes graves résonnent plus longtemps), POSITION (près du chevalet, mince ; au milieu, rond) ; avec l'enveloppe, le filtre, les LFO et la modulation de n'importe quel module — guitares, harpes, kotos, basses, cloches pincées. Chaque module d'oscillateur, FM et corde a un mode de filtre **FORMANT** (trois résonances de voyelle : le curseur de coupure devient VOWEL, u o a e i, et suit l'enveloppe du filtre, les LFO et la modulation — basses qui parlent, chœurs, balayages de voyelles) et **DRIVE** (saturation après le filtre).
- **Tout est visible** (1.17.0) : toutes les pages et tous les groupes d'un module s'affichent (plus de Afficher plus) ; les enveloppes et les LFO sont dessinés comme ils sonnent, chacun à côté de ses commandes, la durée de chaque étape écrite dessous.
- **Plus stable sur le téléphone** (1.16.4) : les fils audio disent à Android combien de temps chaque bloc peut prendre, pour que le système les garde assez rapides (Android 12 et plus récent) ; le diagnostic montre s'il l'a fait, et quel type de build il a mesuré.
- **Organisme** (1.16.3) : une source de modulation qui perçoit ce qu'elle entend comme Biology de Lambda — énergie, brillance ou activité — par rapport à ce qu'elle a entendu récemment, pour suivre le mix ; MOOD règle sa lenteur, et elle respire un peu d'elle-même.
- **Une image comme partition** (1.16.2) : touchez un endroit vide d'une voie → Picture… → Steps (les cases allumées en pas de doubles croches d'une gamme majeure, les graves en bas) ou Chords (ses couleurs en un accord par mesure) : un nouveau bloc de notes, à jouer avec n'importe quel instrument et à éditer comme les autres.
- **Prises** (1.16.1) : TAKE sur la page du morceau donne une autre interprétation du même morceau — les chances des notes, les arpèges et le hasard de chaque modulateur tirés à nouveau ; revenir à 0 rend le morceau tel qu'il a été fait.
- **Figer (Bake)** (1.16.0) : dans l'onglet MOD d'un effet, Bake écrit ce qui bouge un réglage dans une ligne d'automation sur tout le morceau — les mêmes valeurs que la modulation donne en jouant — et retire la modulation, pour la redessiner à la main ; seul ce qui n'a pas besoin du son se fige. Tout réglage qu'une modulation bouge peut désormais aussi être automatisé.
- **Prêt avant d'être joué** (1.15.1) : quelques secondes après l'ouverture de l'app, chaque effet et instrument est joué une fois en silence, sur des copies, pour que le téléphone ait compilé leur code avant que vous ne les utilisiez — pas d'à-coup la première fois ; le benchmark montre le bloc le plus lent de chaque cas après sa première seconde.
- **Pression et timbre par note** (1.15.0) : deux sources de routage du synthé à couches, propres à chaque note — la pression (MPE, aftertouch) et le timbre (CC 74 du MPE, en glissant le long de la touche) — pour qu'appuyer ou glisser ne bouge que le filtre, le niveau ou la forme de cette note.
- **Distorsion et synthé modulaire plus rapides** (1.14.1) : la distorsion suréchantillonnée, les hauteurs des instruments et le filtre modulé de CINDY prennent bien moins de processeur — le même son, échantillon par échantillon.
- **Des instruments plus rapides** (1.14.0) : chaque source du synthé à couches tourne comme sa propre routine compilée — le même son, une fraction du processeur ; le benchmark dans Settings → Diagnostics mesure aussi les effets et instruments ajoutés depuis la 1.7.
- **Velazquez en instrument** (1.13.5) : + Add → Velazquez lit une image dans une table d'ondes — chaque bande verticale un cycle, sa lumière à une hauteur l'harmonique de là (graves en bas), une bande noire silencieuse — et la joue de gauche à droite et retour sous les touches ; dans l'éditeur de table d'ondes, Picture… remplit les trames d'une table de la même façon.
- **Guglielmo en instrument** (1.13.4) : + Add → Guglielmo joue son bruit et son drone depuis les touches — chaque note avec son propre banc résonant sur ses partiels (MODES, RESONANCE, STRETCH, COLOR) et son propre mur d'oscillateurs désaccordés (WALL, SPREAD), son propre chaos qui courbe le banc (CHAOS, SPEED) ; le mouvement SHAPE déplace la résonance.
- **Mouton en insert** (1.13.3) : l'étirement de Mouton regarde loin devant et ne peut pas tourner en direct ; + Add → Mouton est sa forme en direct — FREEZE tient sans fin chaque bande de ce qui entre (son niveau et sa propre hauteur), SMEAR laisse les bandes traîner et enfler, SCATTER délave leurs phases dans le son étiré du mode Extreme, WIDTH écarte les deux côtés, WINDOW échange la netteté dans le temps contre celle de la hauteur, BLEND le mélange à la voie.
- **Safo en insert** (1.13.2) : + Add → Safo pose un nuage granulaire sur n'importe quelle voie — des grains des 4 dernières s entrées, reculés par BACK, dispersés par SPRAY, transposés par PITCH ± SPREAD, certains à l'envers (REVERSE), panoramiqués au hasard ; FEEDBACK fait des grains de grains, FREEZE fige les 4 dernières s, BLEND mélange le nuage à la voie.
- **Bandes dynamiques de Charon** (1.13.1) : DYNAMIC fait bouger le gain d'une bande bell, shelf ou tilt avec son propre niveau — vers le bas pour dompter ce qui devient fort (sifflantes, grondement), vers le haut pour relever ce qui joue — dès que la bande dépasse THRESH, en entier 12 dB au-dessus.
- **La couleur de Wagner** (1.13.0) : SHIMMER réinjecte la queue transposée par INTERVAL, si bien qu'elle monte en s'éteignant ; GATE coupe la queue un temps après que le son passe sous GATE AT ; LOW CUT et HIGH CUT façonnent la queue seule.
- **Heisenberg spectral** (1.12.3) : SPECTRAL retarde chaque bande de fréquences à part. TILT fait revenir les graves ou les aigus en dernier (au milieu, toutes ensemble), SCATTER déplace un peu au hasard le temps de chaque bande ; FEEDBACK nourrit chaque bande, FREEZE les retient. Jusqu'à 2 s.
- **Grains de Heisenberg** (1.12.2) : GRAINS change les répétitions en grains du son retardé — GRAIN SIZE, DENSITY, SPRAY (à quelle distance du temps de délai), GRAIN PITCH (avec du feedback, chaque répétition remonte) et REVERSE (la probabilité qu'un grain joue à l'envers). Avec FREEZE, les grains lisent ce que le délai garde.
- **Heisenberg multibande** (1.12.1) : MULTIBAND sépare la distorsion en graves, médiums et aigus à SPLIT LOW et SPLIT HIGH, chaque bande avec son drive (DRIVE LOW, DRIVE MID, DRIVE HIGH) : un médium sale sur une basse propre, ou des graves croustillants sous des aigus clairs.
- **La boucle de Heisenberg** (1.12.0) : FREQ SHIFT déplace chaque répétition de quelques Hz (pas de demi-tons), si bien que les répétitions montent ou descendent en spirale et deviennent métalliques ; DIFFUSION les étale, d'échos nets à un voile ; avec plus d'un tap, PATTERN les place également, pressés, traînants ou swingués.
- **Guides d'onde : anche soufflée et corde frottée** (1.11.4) : des modèles physiques qui sonnent tant que la touche est tenue — un tube soufflé par une anche (comme une clarinette) ou une corde frottée à l'archet. BREATH ou BOW WEIGHT (le mouvement SHAPE le déplace), NOISE (souffle ou colophane), TONE (la brillance des réflexions aux extrémités) et, pour la corde, POSITION (plus près du chevalet, plus brillant). Ils jouent juste sur tout le clavier.
- **Modal** (1.11.3) : un corps frappé qui résonne dans ses propres modes. BODY : barre, marimba, cloche, plaque, tambour, verre ou corde. RING règle combien de temps il résonne, DAMPING combien plus tôt meurent les modes aigus (le mouvement SHAPE le déplace), HARDNESS la mailloche (du feutre au métal ; les coups forts sont plus brillants), POSITION où il est frappé (le milieu écarte les modes qui y ont un nœud). Un second coup s'ajoute à ce qui résonne encore.
- **FM 4 opérateurs** (1.11.2) : quatre opérateurs sinusoïdaux reliés par l'un de huit algorithmes (ALGORITHM montre comment), l'opérateur 4 se réinjectant (FEEDBACK). OPERATOR les parcourt ; chacun a RATIO, LEVEL (le volume d'une porteuse, la profondeur d'un modulateur), DETUNE et son enveloppe (ATTACK, DECAY, SUSTAIN). Le mouvement SHAPE déplace toutes les profondeurs ensemble. Les notes aiguës restent propres : ce qui dépasserait le haut du spectre est laissé de côté.
- **Additive** (1.11.1) : un instrument ou une couche d'au plus 32 partiels sinusoïdaux. TILT règle la vitesse à laquelle leurs niveaux baissent (0 tous égaux, 1 une dent de scie, 2 un triangle ; le mouvement SHAPE le déplace), ODD / EVEN garde les impairs ou les pairs, STRETCH les écarte davantage en montant (cloches, pianos), HIGHS FADE fait mourir les plus hauts d'abord. Le volume reste le même quand la pente change, et rien ne dépasse ce que la hauteur permet.
- **Distorsion de phase et replieur d'onde** (1.11.0) : deux sources de synthèse de plus, en instruments ou en couches. **La distorsion de phase** plie la phase d'un cosinus en dent de scie, en impulsion ou en pic résonant (WAVE), aussi loin que le dit SHAPE ; **le replieur d'onde** replie un sinus sur lui-même (FOLD), décentré avec SYMMETRY. Le mouvement SHAPE déplace l'un ou l'autre (son enveloppe donne l'attaque brillante). Tous deux gardent leurs harmoniques sous ce que la hauteur permet, de sorte que les notes aiguës restent propres.
- **Source Curve** (1.10.3) : une courbe lue dans une image (colonne par colonne) ou une vidéo (image par image) déplace n'importe quelle commande. Choisissez ce qu'elle lit — luminosité, mouvement, saturation, teinte, rouge, vert, bleu, détail ou hauteur (où se trouve la lumière) — et sa plage : telle que mesurée, ou étirée pour remplir ; la profondeur, le décalage et la courbe de la route la projettent sur la commande. Elle joue une fois par cycle : d'abord à la durée propre de la vidéo, à n'importe quelle vitesse, ou en rythme avec le morceau.
- **Instrument Field** (1.10.2) : + Add → Field joue le champ d'une graine en wavetable — des cycles lus en cercle dans le champ à des moments de son temps — sa position balayant lentement, si bien que le champ coule sous les touches ; toutes les commandes du synthé s'appliquent. Field… sur n'importe quelle couche wavetable prend ses trames dans le champ d'une nouvelle graine.
- **Source Field** (1.10.1) : le Field de Lambda déplace n'importe quelle commande — le champ de la graine lu le long de son chemin une fois par cycle, libre ou en rythme avec le morceau. Seed donne un nouveau champ, FAMILY son type (celui de la graine ou l'un des six de Lambda) ; la même graine bouge toujours de la même façon.
- **Équation, Chaos et Automate** (1.10.0) : trois sources de plus pour toute modulation. **Équation** : une formule que vous tapez, de t (secondes), p (sa phase 0..1, libre ou en rythme), b (les temps du morceau), x (le niveau de ce qu'elle entend, 0..1) et r (une valeur aléatoire à chaque cycle), avec + − × / % ^, parenthèses, sin cos tan abs sqrt exp log floor ceil frac tanh sign tri min max pow atan2 step clamp, pi et e ; le résultat reste dans −1..1, et une formule illisible devient rouge et n'est pas prise. **Chaos** : un chemin qui ne se répète jamais (le système de Lorenz) ; CHAOS règle sa sauvagerie, et à 0 il se calme. **Automate** : une rangée de 16 cellules qui pousse selon une règle (0–255) à chaque cycle ; ses cellules du milieu donnent une valeur en marches ; Règles liste les règles qui continuent de pousser.
- **MPE, pitch bend et aftertouch** (1.9.2) : la molette de pitch d'un clavier MIDI (±2 demi-tons) et l'aftertouch atteignent le synthé que jouent les touches ; depuis un contrôleur MPE, chaque note a son propre bend (48 demi-tons) et sa pression (appuyer plus fort la fait enfler).
- **Duophonique et paraphonique** (1.9.1) : VOIX → MODE d'un oscillateur propose *duophonique* (deux voix ; une note prise par une troisième revient quand cette touche est relâchée) et *paraphonique* (une note jouée pendant que d'autres sont tenues rejoint leur enveloppe là où elle en est, sans attaque propre).
- **Le synthé entend les modulateurs du canal** (1.9.0) : dans la section MOD d'un oscillateur, la source d'une route peut être *modulateur 1* à *modulateur 4* — la boîte Modulateurs du canal. Un LFO du canal donne à toutes les voix le même vibrato ou le même balayage de filtre ; le niveau ou les attaques d'un autre canal peuvent fermer un filtre à chaque coup.
- **Les modulateurs du master ; anneaux** (1.8.2) : le master a aussi + Ajouter → *Modulateur* — partagé par ses effets (« LFO 1 · master ») et baissant son VOLUME, à l'écoute du mixage entier ou d'un canal. Pendant la lecture, chaque contrôle qui bouge (∿) montre un anneau sur son curseur : là où la modulation le place maintenant.
- **Les modulateurs d'un canal** (1.8.1) : + Ajouter → *Modulateur* donne au canal une boîte **Modulateurs**. Chaque modulateur (un LFO, Aléatoire, Dérive, ou le Niveau, les Transitoires ou la Luminosité d'un son) peut baisser le **VOLUME** du canal (un trémolo, un duck) et déplacer son **PANORAMIQUE** ; les effets du canal le trouvent en premier dans *+ Modulation* de l'onglet MOD. (« LFO 1 · canal »), si bien qu'un modulateur peut faire bouger plusieurs contrôles ensemble.
- **Modulation entre canaux** (1.8.0) : une source Niveau, Transitoires ou Luminosité dans l'onglet MOD. a *Entend* — son propre son, ou celui d'un autre canal : le niveau, les attaques ou la luminosité d'un canal font bouger l'effet d'un autre. Charon (FRÉQ, GAIN et Q de chaque bande, et la SORTIE) et Wagner (RT60, AMORTI, DIFFUSION, MOD., LARGEUR, MIX, PRÉCOCES) peuvent aussi bouger ; un contrôle qui bouge affiche ∿.
- **Modulation** (1.7.0) : l'onglet **MOD.** d'un effet (Heisenberg, Chorus, Crusher, Délai à bande, Pompe). *+ Modulation* demande ce qui le fait bouger — un LFO, Aléatoire, Dérive, ou le Niveau, les Transitoires ou la Luminosité du son qui entre — et quel contrôle ; PROFONDEUR fixe de combien (négative : dans l'autre sens). Un LFO, Aléatoire ou Dérive va à sa VITESSE ou, avec SYNC, au tempo du morceau. Plusieurs modulations sur un même contrôle s'additionnent ; Retirer rend au contrôle sa valeur.
- **La vue et la tête de lecture** (1.6.1) : le Tracker et le piano roll restent là où vous les laissez, même pendant la lecture. Pour garder la tête de lecture en vue pendant la lecture, activez ⚙ → Tracker → *Tracker : suivre la tête de lecture* ou *Piano roll : suivre la tête de lecture* (ou la touche **Suivre** du piano roll) ; chaque choix est mémorisé.
- **Droits et le Tracker** (1.6.0) : ⚙ → **À propos** affiche © 2026 Numinal (tous droits réservés) ainsi que les polices et les sons d'autres auteurs, avec leurs licences. Le Tracker de Sapphire défile **de gauche à droite** par défaut (⚙ → Tracker → Direction : ⇆ Gauche/Droite en premier, ⇅ Haut/Bas).
- **L'ID de l'app** (1.5.9) : com.kadavra — sur un téléphone qui a un Kadavra précédent, elle s'installe comme une nouvelle app ; exportez vos projets depuis l'ancienne et importez-les ici.
- **Tout traduit** (1.5.8) : ce que fait chaque module qu'on peut ajouter, les messages et les étapes de l'historique, dans toutes les langues ; les chiffres en dB à côté de la forme d'onde alignés.
- **Android 16** (1.5.7) : Kadavra cible désormais Android 16, comme le demande Google Play ; rien ne change à l'usage.
- **Thèmes et toucher** (1.5.6) : ⚙ → Écran → **Thème** — Kadavra, Négatif, Blanc, Céleste, Dorfic (les trois derniers gardent les couleurs des points et des indicateurs) ; chaque toucher allume la touche effleurée ; **Animations** coupées : tout change aussitôt.
- **Affichage** (1.5.5) : ⚙ → Écran → **Rotation** (Automatique : tourne avec le téléphone ; Portrait ; Paysage) et **Thème** (Noir, Gris foncé, Clair). ⚙ → **Zone sûre** : de la place laissée libre en haut, en bas et sur les côtés, le trou de la caméra, la **Taille** de toute l'app et ses **Coins**, plus droits ou plus arrondis.
- **Onze langues** (1.5.4) : ⚙ → Langue — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو. Tout l'écran et ce manuel changent avec elle. Dans les mélangeurs, les canaux s'estompent en douceur sous la rangée du dessus.
- **Les réglages par pages** (1.5.3) : d'abord les réglages propres au studio, puis Écran, Langue (English, Português, Español, 日本語), Son et Diagnostic. Une touche à plusieurs valeurs ouvre une petite liste de ces valeurs.
- **Lecture stable** (1.5.2) : la sortie démarre avec la mémoire tampon dont ce téléphone a besoin et s'en souvient, pour que lecture et reprise ne claquent pas ; le limiteur du master baisse les crêtes avant qu'elles n'arrivent, donc rien ne sature ; les vumètres retombent à zéro à l'arrêt. Si le téléphone claque encore : roue dentée → **Sortie stable**.
- **D'un bord à l'autre** (1.5.1) : à l'horizontale, la fenêtre occupe tout l'écran et ses rangées de touches ne glissent jamais (sur un écran étroit, elles sont un peu plus petites). Dans Kadavra et Lambda, chaque emplacement a son propre temps et il n'y a pas de M. Dans le canal de Sapphire, le clavier s'affiche quand un instrument ou l'arpégiateur est ouvert.
- **La fenêtre, rangée** (1.5.0) : à l'horizontale, l'état est à côté du logo et la table de mixage occupe toute la hauteur à droite. L'Importer de Kadavra devient Éjecter quand la piste a son audio. Dans Sapphire, un canal s'ouvre avec une seule rangée compacte (menu, nom, son oscilloscope, fermer) — son volume et son panoramique sont dans la table de mixage ; la rangée du master est en haut de celle-ci. Avec le Tracker de gauche à droite, la touche de la grille est dans son coin. Le master a un limiteur : les mix trop forts sont baissés au lieu de saturer.
- **La fenêtre en paysage** (1.4.0) : à l'horizontale, l'app tient en une fenêtre — la table de mixage sur le côté droit, le clavier d'un canal en bas ; ⚙ → Îlots pour les anciennes colonnes. ⚙ → Langue : Português, Español. Glissés : le point marque où le glissement arrive (sur le côté, et vers le haut ou le bas) ; deux doigts sur le côté : l'attaque du vibrato.
- **Glissés** (1.3.0) : dans le piano roll, Glissé sur une note, puis ∿ pour le façonner — faites-le glisser, son point aussi, pincez pour le vibrato ; maintenez une seconde note pour les relier. Deux appuis rapides suppriment une note (Général → NOTES). Plein écran : ⚙ → Barre d'état.
- **Un module à la fois** (1.2.0) : dans un canal de Sapphire, appuyez sur le nom d'un module pour l'ouvrir par-dessus tout le studio ; le ˅ de son en-tête (1.3.0) ramène le reste. Le LFO 1 est sous ENVELOPE, le LFO 2 sous FILTER, chaque dessin à côté de ses commandes (1.17) : les étapes d'une enveloppe aussi larges que leurs durées le demandent, sur une échelle comprimée pour qu'une étape courte reste visible, chaque durée écrite dessous, le sustain en pointillé (il dure tant que la touche est tenue). Appuyez sur une note pour ses touches ; maintenez un espace vide pour marquer où coller. L'automation se dessine avec ✎ activé. **Paysage** est dans le ⚙.
- **Des studios autonomes** (1.1.0) : chaque studio joue et exporte de lui-même. **⚙** dans chaque studio : export, scrub, réglages de l'app et diagnostic. **Traiter** met le résultat en place ; **Aperçu** le joue. **Que faire** se trouve derrière le ?. Dans Sapphire, le clavier d'un canal ouvert est en bas, à la place de la table de mixage.
- **Kadavra 1.0** (1.0.0) : la première version complète — tout ce qui précède, réuni.
- **Effets** (0.99.5) : **EQ dynamique** (+ Ajouter → EQ), **Délai à bande** et **Convolver** (+ Ajouter → Espace), et les salles Studio, Spring et Vast de Wagner. Le convolver est l'effet le plus lourd : sur un téléphone plus lent, gardez son LENGTH court.
- **Plus de sons** (0.99.4) : douze nouveaux presets d'instrument (‹ › sur un instrument à couches), les kits de batterie Lo-fi, Trap et Techno, et VARIATION sur un SoundFont (chaque note légèrement différente, pour des notes répétées qui sonnent jouées).
- **Outils de mixage** (0.99.3) : **Multibande**, **De-esser** et **Transitoire** dans + Ajouter → Niveau. Un **Compresseur** ou un **Gate** sur un canal peut écouter un autre canal : appuyez sur **Clé : soi-même** sur son cadre pour choisir (la grosse caisse qui fait baisser la basse). Dans le piano roll, ⋯ → **Plus de modifications…** : quantifier (entièrement ou à moitié), swing, humaniser, crescendo, vélocités, rétrograder, inverser les hauteurs, gratter.
- **Clavier et TalkBack** (0.99.2) : avec TalkBack, chaque touche du clavier d'un canal est annoncée quand le doigt la trouve ; un double appui la joue.
- **Faible latence** (0.99.1) : ce que vous jouez s'entend plus tôt — la mémoire tampon de sortie est aussi petite que le téléphone le permet. Si la lecture claque sur votre téléphone, activez **Sortie stable** (touches du Manuel) : un tampon plus grand, un peu plus de délai.
- **Les morceaux en fichiers .kdv** (0.99) : Sapphire → **Projets** garde chaque morceau en .kdv dans **Documents/Kadavra/Projects** (autorisez-le une fois) : dossiers, enregistrer, ouvrir, renommer, couleur, déplacer, dupliquer, supprimer ; **Importer** des morceaux ou un dossier entier ; **Exporter** certains ou tous, avec ou sans l'audio. À l'ouverture, un morceau retrouve ses sons dans l'app, dans vos dossiers de samples ou sur le téléphone. **Dossiers de samples** (Général → Banque de samples…) : n'importe quels dossiers du téléphone contenant des sons, autant que vous voulez.
- **Micro et boucle** (0.98) : l'icône **micro** à côté de l'enregistrement enregistre dans l'emplacement sélectionné ; l'icône **signal** de la barre vous permet de l'écouter. **Boucle** revient au début quand la dernière mesure se termine.
- **Vidéo du champ** (0.97, Lambda) : Exporter… → **Vidéo du champ** crée un MP4 du Champ — le champ en mouvement, le point que lit son son, et ce son.
- **Console Bank 3** (0.96) : le Kadavra Console gagne six familles bien à lui — **Experimental**, **Breakcore**, **Hyperpop**, **Dreamcore**, **L'ère des consoles**, **Nostalgie** — et les kits **Breakcore**, **Hyperpop**, **Chip** et **Lo-fi**. Les morceaux faits avant gardent la banque avec laquelle ils ont été faits.
- **Feuille d'export, balance du master** (0.95) : l'**Exporter…** de Kadavra et de Lambda demande QUOI, OÙ (le téléphone, Sapphire, une banque de samples), PLAGE et QUALITÉ, puis **Exporter maintenant**. Dans M, **M PAN** équilibre le mix du studio (Sapphire : MASTER PAN dans sa table de mixage). Général → **EN-TÊTES DE CANAL** : Gain, Pan, Volume affichés dans les en-têtes du Tracker.
- **Wavetable** et **Granular** (0.94) : + Ajouter → **Wavetable** — jusqu'à huit trames, chacune un cycle dessiné au doigt ou par les barres de ses harmoniques (additif) ; **POSITION** passe de l'une à l'autre (MOD → largeur d'impulsion la déplace) ; Forme…, Lisser, Dessiné ↔ Harmoniques, + Trame. + Ajouter → **Granular** — un sample en grains : GRAIN POS (la ligne sur la forme d'onde), GRAIN SIZE, DENSITY, SPRAY, SCAN (0 le fige), PITCH RAND, WIDTH ; MOD → début du sample déplace l'endroit des grains.
- **Field** et **Biology** (0.93, Lambda) : Field transforme une graine en champ mathématique, affiché dans son panneau et entendu avec une voix **harmonique** ou d'**ensemble** — **libre** (il glisse sur toute sa durée) ou **au tempo** (BARS, et un STEP qui le lit et le frappe sur la grille). Biology fait pousser un organisme sonore sur la piste sélectionnée : grains, créatures résonantes et échos qui l'écoutent, d'une intensité AT START à une intensité AT END le long d'une CURVE.
- **Projets** (0.92) : les morceaux de Sapphire vivent dans des dossiers du téléphone (Kadavra/Projects) : **Enregistrer** (dans son dossier ; il s'enregistre aussi tout seul quelques secondes après chaque modification), **Enregistrer comme nouveau…**, **Ouvrir**, **Renommer** (le dossier aussi), **Couleur**, **+ Nouveau morceau**. Les clips audio peuvent durer jusqu'à vingt minutes : au-delà de deux, ils sont lus depuis le stockage pendant la lecture.
- **La table de mixage de Sapphire** (0.91) : jusqu'à 64 canaux en bas tant que Sapphire est ouvert — chacun allumé selon son niveau, avec **M** et **S** ; sept à la fois, les autres glissant sous le master. Maintenez une tranche : **Tout couper** ou **Réinitialiser**. La colonne de droite est le volume du canal sélectionné (ou du master, avec M choisi) ; **Gain · Pan · Volume** ouvre ses curseurs. On change de studio avec les touches sous l'en-tête (KADAVRA, SAPPHIRE, LAMBDA).
- **Trois studios** (0.90) : l'en-tête est fixe — Kadavra, Sapphire, Lambda — et un appui en ouvre un là où on l'a laissé. Chacun a ses sept emplacements : les **1–7** de la table de mixage (un appui ouvre un emplacement ; les vides sont plus sombres) et **M**, le mix du studio avec son propre master. L'**Exporter…** de Kadavra et de Lambda envoie cet audio, le mix ou tous les audios vers le téléphone, vers Sapphire (un nouveau canal audio) ou vers une banque de samples. Sapphire garde les projets.
- **Général** (0.89) : le ⚙ près du Tracker — tempo du morceau, mesure, lignes par temps et gamme ; **Exporter…** (le mix du morceau, chaque canal ou le MIDI ; les mesures ; vers un dossier du téléphone, vers Kadavra ou vers une banque de samples ; WAV 16, 24 ou 32 bits flottant), **Importer…**, **Banques de samples…**. Les nouveaux canaux viennent du **+** après le dernier canal et du **+** sur la ligne après celui sélectionné. Un bloc, un groupe ou une note glissé vers un bord entraîne la vue avec lui.
- **Banques de samples** (0.89) : des dossiers de sons sur le téléphone, dans un dossier Kadavra choisi une fois. Chacune a un nom (celui de son dossier : renommer l'une renomme le dossier) et une couleur. Le + Audio d'un canal audio : **Importer de l'audio** (directement), **Importer dans la banque de samples**, **Importer depuis la banque de samples** (Nouveau y ajoute un fichier et l'y garde).
- **Mouvement** (0.88 ; sa section a disparu en 1.1.0 — les sons gardent leurs mouvements, MOD fait varier les paramètres) : la section **MOTION** d'une couche d'oscillateur, FM ou corde a un onglet par paramètre — VOL, CUT, RES, PITCH, PAN, PW, RESO — chacun avec une **Enveloppe** (délai, attaque, maintien, déclin, soutien, relâchement, quantité dans les unités du paramètre) et un **LFO** (forme — sinus, triangle, dent de scie, carré, aléatoire, dérive, rampe — vitesse ou tempo, délai, attaque, quantité, global : toutes les notes sur un seul LFO, ou chacune le sien). Le graphique le dessine en mouvement ; un • marque les onglets qui bougent. SOURCE → **+ Onde** ajoute jusqu'à trois ondes sous la couche (forme, intervalle, réglage fin, niveau), toutes sous ses enveloppes et son filtre. FILTER → **RÉSONATEUR** : un filtre en peigne accordé sur la note (rapport, demi-tons, résonance, amortissement). L'en-tête du son a **+ Couche** pour une couche à son propre schéma.
- **Canaux audio** : + Canal → Canal audio (ou + Ajouter sur un canal vide → Canal audio). Ses clips sont de l'audio, pas des notes : **● Enreg.** enregistre le micro depuis la tête de lecture pendant la lecture du morceau (utilisez un casque), ou apportez de l'audio de la banque, d'une piste Kadavra ou de n'importe quel fichier (Importer…) ; dans le Tracker, un emplacement vide du canal propose + Audio ici. Un clip se déplace et se redimensionne comme un bloc. Sur l'écran du canal : GAIN, PITCH, MODE — **bande** (sa propre vitesse ; la hauteur la change) ou **warp** (étiré sur le clip : il suit le tempo et la grille, hauteur à part ; FIT sur 1–16 mesures), LENGTH pendant qu'il dure, START dans le fichier, fondus, REVERSE, LOOP. Effets et automation comme sur n'importe quel canal.
- **Ratchets sur n'importe quelle note** : RATCHET, ROLL PITCH et ROLL VELOCITY sont sur la page NOTE (et sur le pas de la grille de batterie).
- **Que faire** (derrière le ?) liste des choses à faire (« étirer un son », « nettoyer un bruit », « faire un drone », « écrire un morceau ») et ouvre le studio et le module qui les font.
- **Traiter** applique le module sur la piste (ou une plage) et met le résultat en place (Annuler le retire) ; **Aperçu** joue un court passage.
- **Import/Export** : WAV, FLAC ou Opus ; fréquence d'échantillonnage, dither, mono, tags et mastering dans **Options** ; chaque export rendu est mesuré et relu.
- **Chaque emplacement à part** : dans Kadavra et Lambda, chaque emplacement s'entend et se voit sur son propre temps (1.5.1 : pas de M) ; les vumètres sont dans **Vumètres**.
- **Confidentialité** : Kadavra n'a pas accès à Internet et ne collecte rien ; projets et enregistrements restent sur le téléphone.

## Mouton

Étirement temporel spectral : Extreme (nuages doux, jusqu'à 100x) ou Vocoder (attaques conservées, gel, étalement, hauteur).

### ÉTIREMENT

Le mode, de combien le son s'allonge, et (Extreme) sa fenêtre et sa graine ou (Vocoder) la hauteur.

### VOCODEUR

L'analyse du vocodeur (taille de FFT, recouvrement, fenêtre), l'étalement et le gel spectral.

### TRANCHES (avancé)

Découpe l'entrée en tranches et les réordonne avant que ce module ne la traite (un pré-traitement).

### Commandes

- **ATTAQUES** : Vocoder : les attaques sont gardées telles quelles au lieu d'être étalées par l'étirement.
- **FACTEUR** : En combien de tranches l'entrée est découpée avant le traitement (2 à 512) ; elles sont réordonnées au hasard (avec graine).
- **FFT** : Taille d'analyse du Vocoder : plus grande = hauteur plus fine, nappes plus douces ; plus petite = timing plus net. Auto : selon la fréquence.
- **FIGER** : Vocoder : maintient le son à FIGER À pendant cette durée (0 = pas de gel) ; le reste est joué étiré.
- **FIGER À** : Où le gel spectral se maintient : 0 = le début, 1 = la fin du matériau.
- **MODE** : Extreme : Paulstretch (nuages doux, toute durée). Vocoder : un vocodeur de phase qui garde les attaques, le gel, l'étalement et la hauteur.
- **CHEVAUCHEMENT** : Recouvrement du Vocoder : 8× est plus doux sur les longs étirements, 4× est plus léger.
- **HAUTEUR** : Vocoder : transpose en demi-tons en gardant la durée.
- **GRAINE** : La graine aléatoire : même graine et mêmes réglages donnent toujours le même résultat ; changez-la pour une nouvelle variation.
- **FORME** : Fenêtre du Vocoder : Hann (par défaut) ou Blackman-Harris (sépare mieux les partiels proches).
- **TRANCHES** : Active ou désactive le pré-traitement en tranches. Désactivé : le module traite l'entrée telle quelle.
- **ÉTALEMENT** : Vocoder : étale le spectre dans le temps ; plus haut = plus délavé, fantomatique.
- **ÉTIREMENT** : Facteur de durée, de 1x à 100x. 8x transforme 10 s en 80 s. La hauteur ne change pas ; les attaques se fondent en texture.
- **VARIATION** : À quel point les longueurs des tranches diffèrent : 0 = tranches égales, 1 = longueurs variant jusqu'à ±90 %.
- **FENÊTRE** : Fenêtre d'analyse, de 0,05 à 1 s. Les fenêtres courtes gardent plus de rythme mais sonnent granuleuses ; les longues donnent des drones doux et flous.

## Safo

Synthèse granulaire avancée : des milliers de grains minuscules lus depuis une piste ou le micro, hors ligne (Traiter) ou en direct (Direct).

### GRANULATION

Les grains eux-mêmes : leur taille, combien par seconde, à quel point ils sont dispersés dans le temps, l'espace et la hauteur.

### FORME D'ONDE

Où les grains sont lus dans la source : la région de boucle, sa vitesse de lecture, le mode de lecture et la durée de sortie.

### ENV. (avancé)

La forme de l'enveloppe de chaque grain : comment il apparaît et disparaît.

### FX (avancé)

Effets après les grains : effets Magie, réverbération et gel.

### FORME (avancé)

Chaque grain : son propre filtre, un niveau aléatoire, des positions calées sur des points, sa probabilité de jouer.

### MOD. (avancé)

Un LFO et une enveloppe sur toute la durée, chacun faisant varier position, hauteur, taille, densité, panoramique ou filtre.

### COUCHE

Une seconde source mélangée (une autre piste) et les presets de Safo : choisir, enregistrer, supprimer.

### JOUER

De grandes commandes pour jouer en direct : un pad (horizontal : où il lit ; vertical : hauteur) et FIGER.

### ENTRÉE (avancé)

En direct depuis le micro : la durée de la fenêtre granulée et à quelle distance derrière l'audio le plus récent elle se termine.

### Commandes

- **QUANTITÉ** : Dose d'effet Magie appliquée, de 0 à 1.
- **RETOUR** : Micro : à quelle distance derrière l'audio le plus récent la fenêtre se termine, de 0 à 600 s ; au-delà d'1 min, il faut un enregistrement.
- **PROBABILITÉ** : La probabilité que chaque grain joue : plus bas = textures plus clairsemées, brisées.
- **DISPERSION DE COUPE** : La fréquence du filtre de chaque grain est déplacée au hasard jusqu'à ce nombre d'octaves : un nuage scintillant et varié.
- **COUPURE** : La fréquence du filtre des grains.
- **DÉCLIN** : Fondu exponentiel sur chaque grain : 0 = aucun, 1 = fort (grains percussifs).
- **SUPPRIMER** : Supprime l'un de vos presets.
- **DENSITÉ** : Grains lancés par seconde, de 1 à 500 Hz. Des valeurs basses donnent des clics ou notes séparés, des valeurs hautes un nuage continu.
- **ÉCART** : Retard aléatoire du début de chaque grain (0 à 1 du temps entre grains) : 0 = pulsation régulière, 1 = dispersé.
- **FIN** : Fin de la région de boucle dans la source (temps).
- **ENV.** : Enveloppe interne de chaque grain : Hann (douce), triangle, Gauss (douce et étroite) ou rectangle (bords nets, clics).
- **CYCLES D'ENV.** : Combien de fois l'enveloppe se répète dans un grain : plus de cycles = un trémolo dans le grain.
- **PROF. D'ENV.** : De combien (et dans quel sens) l'enveloppe fait varier sa cible (0 = désactivé).
- **PHASE D'ENV.** : Où l'enveloppe du grain commence dans son cycle (0 à 1).
- **FORME D'ENV.** : La forme de l'enveloppe : montante, descendante, ou montante puis descendante.
- **ENV. VERS** : Ce que l'enveloppe sur toute la durée fait varier (en direct, elle se répète).
- **FILTRE** : Chaque grain passe par son propre filtre : passe-bas (plus sombre), passe-haut (plus fin) ou passe-bande (une bande accordée).
- **FOCUS** : Mode PROB : à quel point les grains se concentrent sur les passages les plus forts (positions tirées en proportion de niveau^(3 x FOCUS)).
- **FIGER** : Direct : maintient la réverbération et le matériau actuels pendant la lecture.
- **FIGER À** : Hors ligne : fige la réverbération à cette fraction du résultat, puis la laisse résonner (« off » = jamais).
- **GLISS.** : Glissement de hauteur sur chaque grain, en demi-tons du début à la fin.
- **GRAINS** : Motif rythmique : jouer ce nombre de grains, puis sauter SILENCE grains.
- **TAILLE GRAIN** : Durée de chaque grain, de 5 ms à 1 s. Les grains courts bourdonnent et brouillent la hauteur ; les longs gardent la source reconnaissable.
- **VARIATION** : Oscillation rapide et aléatoire de hauteur par grain, jusqu'à ± ce nombre de demi-tons.
- **COUCHE** : Une seconde source pour Traiter/Aperçu : une autre piste avec de l'audio, mélangée via MIX DES COUCHES.
- **MIX DES COUCHES** : Une seconde source (COUCHE : une autre piste) mélangée, avec sa propre graine (Traiter/Aperçu).
- **HAUTEUR DE LA COUCHE** : La hauteur de la seconde source, ajoutée à HAUTEUR.
- **DURÉE** : Durée du résultat hors ligne en secondes (Traiter et Aperçu).
- **PROF. DU LFO** : De combien le LFO fait varier sa cible (0 = désactivé). Appliqué au départ de chaque grain : jamais de clic.
- **VITESSE DU LFO** : La vitesse du LFO.
- **LFO VERS** : Ce que le LFO fait varier : position de lecture, hauteur, taille de grain, densité, panoramique ou filtre du grain.
- **ONDE DU LFO** : L'onde du LFO : sinus, triangle ou un niveau aléatoire par cycle.
- **BOUCLE** : Mode nuage : ce qui se passe aux bords de la boucle : retour au début, aller-retour, ou aller-retour avec des grains lus à l'envers au retour.
- **DISPERSION DU NIVEAU** : Le niveau de chaque grain est baissé au hasard jusqu'à cette valeur : des nuages irréguliers et naturels.
- **MAGIE** : Un effet sur les grains : chorus, trémolo, élargissement Haas, délai déphasé ou vibrato.
- **PANORAMIQUE** : Position gauche/droite aléatoire par grain : 0 = au centre, 1 = totalement écarté.
- **HAUTEUR** : Transposition de chaque grain en demi-tons, par rééchantillonnage.
- **PRÉRÉGLAGE** : Points de départ (nuage, scintillement, pluie, bégaiement, nappe figée…) et vos presets enregistrés ; la boucle et la durée restent.
- **QUANTIFIER** : Positions de lecture calées sur ce nombre de points de la boucle (0 = n'importe où) : des grains rythmiques et répétés.
- **RAMPE** : Incline l'enveloppe du grain : négatif = attaque rapide et long fondu, positif = montée lente et fin rapide.
- **RÉSO.** : La résonance du filtre des grains.
- **RÉVERB** : Dose de réverbération sur le nuage de grains, de 0 à 1.
- **INVERSER** : Probabilité qu'un grain soit lu à l'envers, de 0 à 1.
- **LECTURE ALÉAT.** : Décalage aléatoire de l'endroit où chaque grain lit, en fraction de la boucle : 0 = suit la tête de lecture, 1 = n'importe où dans la boucle.
- **S&H** : Sample & hold : les valeurs aléatoires (décalage de lecture, panoramique, hauteur) ne sont retirées que tous les N grains (1 = à chaque grain).
- **ENREGISTRER** : Enregistre les réglages de Safo comme preset de cette session (nouveau, ou en remplaçant l'un des vôtres).
- **GRAINE** : La graine aléatoire : même graine et mêmes réglages donnent toujours le même résultat ; changez-la pour une nouvelle variation.
- **SILENCE** : Motif rythmique : grains sautés après chaque groupe de GRAINS. 0 = sans trous.
- **DOUX** : Filtre passe-bas en sortie (Hz) ; « off » à 20 kHz. Adoucit les nuages de grains durs ou qui cliquent.
- **SOURCE** : Où lisent les grains : CLOUD parcourt la boucle à la VITESSE ; PROB privilégie les passages forts (FOCUS) ; FIELD dérive, en déplaçant lecture et hauteur (TURB).
- **VITESSE** : Mode nuage : vitesse à laquelle la position de lecture parcourt la boucle (1 = vitesse d'origine, 0 = figé, négatif = à l'envers).
- **ÉTENDUE** : Décalage de hauteur fixe et aléatoire par grain, jusqu'à ± ce nombre de demi-tons (un nuage qui sonne comme un accord).
- **DÉBUT** : Début de la région de boucle dans la source (temps).
- **TURB** : Mode FIELD : vitesse et turbulence du point qui guide la position de lecture et la hauteur.
- **FENÊTRE** : Micro : durée de l'audio que lisent les grains, de 2 à 120 s. Au-delà d'une minute, il faut un enregistrement en cours.

## Charon

Égaliseur paramétrique : huit bandes (cloches, plateaux, filtres passe, coupe-bande, inclinaison) dessinées en courbe, avec analyseur, M/S et G/D.

### BANDE

La bande ouverte : activée, type, fréquence, gain, Q, pente, côté et solo. Faites glisser son point sur la courbe.

### EQ

L'égaliseur entier : mode stéréo, sortie, comparaison A/B, presets, l'analyseur, réinitialisation.

### TRANCHES (avancé)

Découpe l'entrée en tranches et les réordonne avant que ce module ne la traite (un pré-traitement).

### Commandes

- **A/B** : Bascule entre deux réglages, A et B, pour les comparer ; celui qu'on n'entend pas est conservé.
- **ANALYSEUR** : Le spectre derrière la courbe : la piste à la tête de lecture avant Charon, après, les deux, ou désactivé.
- **CLOCHE** : Cloche (pic) : renforce ou atténue une zone autour de sa fréquence.
- **ACCENTUATION** : Accentuation (+) ou atténuation (−) de la bande 1, ±24 dB : cloches, plateaux et inclinaison. Les filtres passe et le coupe-bande n'en ont pas.
- **BP** : Passe-bande : ne garde qu'une zone autour de sa fréquence.
- **COPIER** : Copie le réglage entendu dans l'autre (A vers B, ou B vers A).
- **SUPPRIMER** : Supprime l'un de vos presets.
- **DYNAMIC** : Le gain de la bande 1 suit son propre niveau : de combien il bouge quand la bande est forte (− la baisse, + la relève).
- **FACTEUR** : En combien de tranches l'entrée est découpée avant le traitement (2 à 512) ; elles sont réordonnées au hasard (avec graine).
- **FRÉQ.** : Fréquence de la bande 1, de 20 Hz à 20 kHz : le centre d'une cloche, d'un coupe-bande ou d'un passe-bande ; le coude d'un plateau ou d'un filtre passe.
- **HI** : Plateau aigu : renforce ou atténue tout ce qui est au-dessus de sa fréquence.
- **HP** : Passe-haut : retire ce qui est sous sa fréquence (12 à 48 dB par octave).
- **LO** : Plateau grave : renforce ou atténue tout ce qui est sous sa fréquence.
- **LP** : Passe-bas : retire ce qui est au-dessus de sa fréquence (12 à 48 dB par octave).
- **MODE** : Stéréo : chaque bande sur les deux canaux. Gauche/Droite : bandes par canal. Mid/Side : bandes au centre (G+D) ou sur les côtés (G−D).
- **COUPE-BANDE** : Coupe-bande : retire une zone étroite (ronflement, sifflement, résonance).
- **ACTIVÉ** : Bande 1 activée ou non ; désactivée, elle ne fait rien (ses réglages sont gardés).
- **SORTIE** : Niveau après les bandes, ±24 dB : pour égaliser le volume avant et après (A/B à l'oreille, pas au volume).
- **PK** : Cloche (pic) : renforce ou atténue une zone autour de sa fréquence.
- **PRÉRÉGLAGE** : Points de départ (voix, coupe-bas, air, coupe-bande anti-ronflement, M/S…) et vos presets enregistrés.
- **Q** : Largeur de la bande 1, de 0,1 à 18 : bas = large et doux, haut = étroit (cloches, coupe-bande) ; pour les filtres passe, au-dessus de 0,71, un pic résonant.
- **RÉINITIALISER** : Toutes les bandes reviennent par défaut (plat), mode Stéréo, sortie 0 dB.
- **ENREGISTRER** : Enregistre le réglage entendu comme preset de cette session (nouveau, ou en remplaçant l'un des vôtres).
- **SIDE** : En mode Gauche/Droite ou Mid/Side : la bande 1 agit des deux côtés, seulement à gauche (ou mid), ou seulement à droite (ou side).
- **TRANCHES** : Active ou désactive le pré-traitement en tranches. Désactivé : le module traite l'entrée telle quelle.
- **PENTE** : La raideur de la bande 1 en passe-haut ou passe-bas : 12, 24, 36 ou 48 dB par octave.
- **SOLO** : Écoutez une bande seule (sa zone en passe-bande, ou le filtre passe lui-même) pour trouver quoi couper. Traiter l'ignore.
- **THRESH** : À quel niveau la bande 1 doit arriver pour que sa dynamique commence ; en entier 12 dB au-dessus.
- **INCLINAISON** : Inclinaison : plus brillant ou plus sombre, en faisant pivoter tout le spectre autour de sa fréquence.
- **TYPE** : La forme de la bande 1 : cloche, plateau grave ou aigu, passe-haut ou passe-bas, passe-bande, coupe-bande ou inclinaison (fait pivoter tout le spectre autour de sa fréquence).
- **VARIATION** : À quel point les longueurs des tranches diffèrent : 0 = tranches égales, 1 = longueurs variant jusqu'à ±90 %.

## Wagner

Réverbération : salles (pièce, hall, plaque, chambre, cathédrale, ambiance) ou convolution avec une réponse impulsionnelle en WAV.

### ESPACE

Le mode, la salle, son déclin, sa taille, le pré-délai, la diffusion, la modulation, la largeur et le mix.

### COULEUR

Réflexions précoces, déclin des graves et des aigus, amortissement, ducking, gel et inversion.

### RI

Convolution : importez une réponse impulsionnelle en WAV, rognez-la, normalisez-la ou inversez-la.

### TRANCHES (avancé)

Découpe l'entrée en tranches et les réordonne avant que ce module ne la traite (un pré-traitement).

### Commandes

- **AMORTISSEMENT** : Absorption des aigus, de 0 à 0,95 : plus haut = murs plus sombres et plus doux.
- **DIFFUSION** : Diffusion du son initial, de 0 à 1 : basse = échos distincts, haute = un voile lisse.
- **DUCKING** : Baisse la réverbération quand le son direct est fort et la laisse s'épanouir dans les silences : paroles et attaques plus nettes.
- **RÉFL. PRÉCOCES** : Réflexions précoces par rapport à la réverbération tardive : 0 = seulement la queue, 1 = seulement les premières réflexions (proximité, les murs de la salle).
- **FACTEUR** : En combien de tranches l'entrée est découpée avant le traitement (2 à 512) ; elles sont réordonnées au hasard (avec graine).
- **FIGER** : Maintient la réverbération telle quelle, sans fin ; ce qui arrive n'y entre plus. Une nappe à partir de n'importe quel instant.
- **GATE**: Coupe la queue ce temps après que le son passe sous le seuil du gate.
- **GATE AT**: À quel point le son doit baisser pour que le gate commence à compter.
- **HIGH CUT**: Retire les aigus de la queue: une réverbe plus sombre, plus lointaine.
- **DÉCLIN AIGUS** : Durée de résonance des aigus par rapport au temps de déclin : sous ×1, la queue s'assombrit en s'éteignant (au-dessus de 3 kHz), comme dans les vraies salles.
- **IMPORTER** : Choisit un WAV comme réponse impulsionnelle (copié dans le projet) ; le mode passe en Convolution.
- **INTERVAL**: De combien monte chaque passage du scintillement: une octave, une quinte, ou vers le bas.
- **DURÉE DE LA RI** : N'utilise que cette part de la réponse impulsionnelle (off = toute, jusqu'à 20 s) : une queue plus courte.
- **RI INVERSÉE** : Joue la réponse impulsionnelle à l'envers : l'espace enfle au lieu de s'éteindre.
- **DÉBUT DE LA RI** : Saute le début de la réponse impulsionnelle (le silence qui précède, ou le son direct).
- **LOW CUT**: Retire les graves de la queue: une réverbe plus propre sous la basse.
- **DÉCLIN GRAVES** : Durée de résonance des graves par rapport au temps de déclin : ×2 = deux fois plus long sous 200 Hz (chaleureux), ×0,5 = moitié (serré).
- **MIX** : Équilibre entre son direct et traité, de 0 à 1.
- **MOD.** : Modulation lente des lignes de retard, de 0 à 1 : supprime la résonance métallique et ajoute un miroitement façon chorus.
- **MODE** : Algorithmique (les salles) ou Convolution : le son d'un espace ou d'un appareil réel d'après une réponse impulsionnelle en WAV.
- **NORMALISER** : Ramène la réponse impulsionnelle à une énergie standard, pour que son volume ne dépende pas de sa façon d'être enregistrée.
- **PRÉ-DÉLAI** : Écart avant le début de la réverbération, de 0 à 250 ms (sépare le son direct de la salle).
- **INVERSER** : Réverbération inversée (Traiter seulement) : la queue enfle jusqu'à chaque son au lieu de le suivre.
- **PIÈCE** : La salle : ses retards et ses réflexions précoces. En choisir une règle aussi le déclin, la taille, le pré-délai et le reste qu'elle suggère.
- **RT60** : Temps de déclin : secondes pour que la réverbération baisse de 60 dB, de 0,1 à 30 s.
- **SHIMMER**: Réinjecte la queue transposée vers le haut: chaque passage remonte en s'éteignant.
- **TAILLE** : Taille de la salle, de 0,3 à 3 : met à l'échelle la longueur des retards (plus grand = plus spacieux, densité d'échos plus lente).
- **TRANCHES** : Active ou désactive le pré-traitement en tranches. Désactivé : le module traite l'entrée telle quelle.
- **QUEUE** : Temps ajouté après l'entrée pour laisser la réverbération s'éteindre, de 0 à 30 s.
- **VARIATION** : À quel point les longueurs des tranches diffèrent : 0 = tranches égales, 1 = longueurs variant jusqu'à ±90 %.
- **LARGEUR** : Largeur stéréo de la réverbération, de 0 (mono) à 1.

## Heisenberg

Délai et distorsion réunis : des échos filtrables et transposables à chaque répétition, plus saturation, repli d'onde et réduction de bits.

### DÉLAI

Les échos : temps (libre ou calé sur le tempo), réinjection par côté, mix, ping-pong, répétitions.

### BOUCLE

Ce qui arrive à chaque répétition : filtres, hauteur, saturation, ondulation ; gel ; la queue.

### DIST.

Distorsion : forme, saturation, mix, niveau, le bit crusher et le suréchantillonnage 2x/4x.

### TRANCHES (avancé)

Découpe l'entrée en tranches et les réordonne avant que ce module ne la traite (un pré-traitement).

### Commandes

- **BITS** : Résolution du bit crusher, de 1 à 16 bits (moins = plus rêche).
- **BPM** : Le tempo que suivent les délais synchronisés (celui de la session, fixé à l'exécution).
- **DENSITY** : Combien de grains par seconde.
- **DIFFUSION** : Étale chaque répétition : d'échos nets à un voile proche d'une réverbe.
- **SATURATION** : Avec quelle force le signal est poussé dans la courbe, de 0 à 1.
- **DRIVE HIGH** : À quel point la bande aiguë est saturée.
- **DRIVE LOW** : À quel point la bande grave est saturée.
- **DRIVE MID** : À quel point la bande médium est saturée.
- **FACTEUR** : En combien de tranches l'entrée est découpée avant le traitement (2 à 512) ; elles sont réordonnées au hasard (avec graine).
- **SATURATION FB** : Saturation dans la boucle : chaque répétition un peu plus sale et plus ronde.
- **FB AIGUS** : Filtre passe-haut dans la boucle d'écho (20 Hz à 2 kHz, « off » à 20 Hz) : chaque répétition s'amincit.
- **FB GRAVES** : Filtre passe-bas dans la boucle d'écho (200 Hz à 20 kHz, « off » à 20 kHz) : chaque répétition s'assombrit.
- **RÉINJECTION** : Part de chaque écho qui revient : 0 = un seul écho, 0,95 = des traînées très longues.
- **RÉINJECTION D** : La réinjection du côté droit quand LIER est désactivé : des répétitions qui durent plus d'un côté.
- **GROOVE** : Avec SYNC : normal, pointé (×1,5) ou triolet (×2/3).
- **FIGER** : Maintient ce qui est dans le délai et le répète sans fin ; l'entrée n'y entre plus.
- **FREQ SHIFT** : Déplace chaque répétition de tant de Hz, pas de demi-tons : les répétitions montent ou descendent en spirale et deviennent métalliques.
- **GRAIN PITCH** : La hauteur des grains, en demi-tons ; avec du feedback, elle monte à chaque répétition.
- **GRAIN SIZE** : La durée de chaque grain.
- **GRAINS** : Les répétitions en grains : de courts morceaux du son retardé, éparpillés, transposés, à l'envers.
- **NIVEAU** : Niveau de sortie après la distorsion, de -24 à +12 dB.
- **LIER** : Activé : les deux côtés répètent avec RÉINJECTION. Désactivé : le côté droit a sa propre valeur (RÉINJECTION D).
- **MIX** : Équilibre entre son direct et échos, de 0 à 1.
- **PROF. DE MOD.** : Fait onduler le temps de délai jusqu'à cette valeur : des répétitions façon chorus ou bande.
- **VITESSE DE MOD.** : La vitesse à laquelle PROF. DE MOD. fait onduler le temps.
- **MULTIBAND** : Distord les graves, les médiums et les aigus à part, chacun avec son drive.
- **ORDRE** : Si la distorsion vient avant (pré) ou après (post) le délai.
- **PATTERN** : Où tombent les taps : également, en se pressant de plus en plus, en traînant de plus en plus, ou swingués.
- **PING** : Ping-pong : les échos alternent entre gauche et droite.
- **QUALITÉ** : Fait tourner la distorsion à 2× ou 4× la fréquence : HARD et FOLD cessent de créer un repliement rêche. Un peu plus de CPU.
- **VITESSE** : Maintien d'échantillon du bit crusher, de 1 à 64 (plus haut = fréquence d'échantillonnage effective plus basse).
- **REVERSE** : La probabilité qu'un grain joue à l'envers.
- **SCATTER** : Déplace un peu au hasard le temps de chaque bande : les répétitions scintillent et s'étalent.
- **FORME** : Courbe de distorsion : écrêtage doux, écrêtage dur, asymétrique, repli d'onde ou réduction de bits. Pas encore de suréchantillonnage : dur, repli et réduction créent du repliement.
- **DÉCALER** : Transposition réappliquée à chaque répétition, de -12 à +12 demi-tons (spirales montantes ou descendantes).
- **TRANCHES** : Active ou désactive le pré-traitement en tranches. Désactivé : le module traite l'entrée telle quelle.
- **SPECTRAL** : Retarde chaque bande de fréquences à part : les répétitions se séparent en leurs couleurs.
- **SPLIT HIGH** : Où le médium finit et la bande aiguë commence.
- **SPLIT LOW** : Où la bande grave finit et le médium commence.
- **SPRAY** : À quelle distance du temps de délai les grains sont pris.
- **SYNC** : Le délai en valeur de note au tempo de la session (1/4 = un temps). Libre : TEMPS en ms.
- **QUEUE** : Temps ajouté après l'entrée pour laisser les échos s'éteindre, de 0 à 10 s.
- **RÉPÉTITIONS** : De 1 à 4 échos répartis également dans le temps, en alternant les côtés, les derniers plus forts : des motifs rythmiques.
- **TILT** : Quelles bandes reviennent en dernier : les graves d'un côté, les aigus de l'autre, toutes ensemble au milieu.
- **TEMPS** : Temps entre les échos, de 1 à 2000 ms.
- **VARIATION** : À quel point les longueurs des tranches diffèrent : 0 = tranches égales, 1 = longueurs variant jusqu'à ±90 %.

## Guglielmo

Générateur de bruit et de drones (n'a pas besoin d'audio) : une banque de filtres résonants, un mur de micro-oscillateurs, chaos et réinjection.

### BANQUE

La banque résonante : le bruit résonne sur les partiels d'une note fondamentale.

### MUR

Un mur d'oscillateurs légèrement désaccordés autour des harmoniques.

### CHAOS (avancé)

Un mouvement chaotique des hauteurs (Lorenz, Rössler, Hénon, logistique), des marches aléatoires, une boucle de réinjection.

### FRAPPE

Cordes frappées, cloches ou barres de métal sur le drone : ce qui frappe, à quelle fréquence, combien de temps ça résonne.

### SORTIE

Durée, largeur stéréo, niveau, fondus et graine du résultat.

### Commandes

- **BRILLANT** : Plus brillant : les partiels aigus durent plus longtemps et sonnent plus fort.
- **CHAOS** : De combien l'attracteur de Lorenz courbe les hauteurs, de 0 à 1 (jusqu'à environ ±3 demi-tons).
- **COULEUR** : Couleur de ce bruit, de 0 = blanc (brillant) à 1 = brun (sombre).
- **COULEUR** : La couleur du bruit : blanc (plat), rose (−3 dB/oct), brun (−6), bleu (+3), violet (+6) ; Mélange = le mélange de COULEUR comme avant.
- **NOMBRE** : Nombre de micro-oscillateurs dans le mur, de 0 à 128.
- **EXCITATEUR** : Ce qui les frappe : un pincement (net), une bouffée de bruit (soufflée) ou une mailloche (douce).
- **FONDU** : Fondu d'entrée et de sortie, en secondes.
- **RÉINJECTION** : Une boucle de réinjection croisée saturante, de 0 à 1 : ajoute hurlement et grain.
- **FRAPPES** : Environ combien de frappes par seconde (espacées au hasard).
- **DURÉE** : Durée du résultat en secondes.
- **NIVEAU** : Niveau du mur de micro-oscillateurs, de 0 à 1.
- **MODES** : Combien de partiels de la fondamentale résonnent, de 1 à 16.
- **BRUIT** : Niveau du bruit qui excite la banque, de 0 à 1.
- **Q** : Résonance de la banque, de 5 à 1000 : plus haut = sons plus purs, plus sifflants.
- **VITESSE** : Vitesse du mouvement chaotique, de 0,01 à 10 (1 = vitesse naturelle).
- **BRUIT BRUT** : Le bruit coloré directement en sortie (pas seulement à travers la banque résonante).
- **TENUE** : Combien de temps chaque frappe résonne, en secondes (jusqu'à −60 dB).
- **TONIQUE** : Fondamentale du drone, de 20 à 2000 Hz.
- **GRAINE** : La graine aléatoire : même graine et mêmes réglages donnent toujours le même résultat ; changez-la pour une nouvelle variation.
- **ÉTENDUE** : Désaccord des oscillateurs du mur, jusqu'à ce nombre de cents (battements, épaisseur).
- **ÉTIREMENT** : Inharmonicité, de 0 à 1 : 0 = harmoniques pures, plus haut = partiels étirés, comme une cloche.
- **FRAPPE** : Résonateurs frappés sur le drone : une corde pincée, une cloche ou une barre de métal, sur la TONIQUE et ses harmoniques.
- **NIVEAU DE FRAPPE** : Le niveau des frappes.
- **SYSTÈME** : Le système chaotique qui courbe la banque : Lorenz, Rössler (spirales lentes), Hénon ou la suite logistique (plus saccadée).
- **MARCHE** : Chaque partiel dérive selon une marche aléatoire lente (brownienne), jusqu'à ±2 demi-tons : un drone vivant et instable.
- **LARGEUR** : Largeur stéréo, de 0 à 1.

## Velazquez

Transforme une image en son (n'a pas besoin d'audio). Quatre modes lisent la lumière, la couleur et le contraste comme hauteur, volume, rythme et espace.

### IMAGE

Comment l'image est lue : le mode, la direction, la durée, la réponse à la luminosité et la graine.

### CARTE (avancé)

Quelle caractéristique de l'image pilote le volume, le panoramique, les événements et le poids des couleurs ; avec quelle finesse elle est lue.

### GRAIN

Mode GRAIN : le nuage de grains façonné par l'image.

### PAS

Mode STEP : l'image comme séquenceur pas à pas.

### HARMONIE

Mode HARMONY : les couleurs d'une fenêtre qui parcourt l'image, jouées en accord.

### HAUTEUR (avancé)

L'axe des hauteurs : fréquence la plus grave et la plus aiguë, lignes, type d'axe, tonique et octaves.

### SON (avancé)

Largeur stéréo, harmoniques, niveau et fondus.

### Commandes

- **AXE** : LOG : pas musicaux égaux entre les lignes. LIN : pas égaux en Hz.
- **BPM** : Tempo des pas.
- **COULEUR SELON** : Ce qui fixe la durée du grain en GRAIN, celle de la note en STEP et le poids en HARMONY : la saturation, comme avant.
- **DENSITÉ** : Quantité de grains par seconde pour une colonne bien éclairée.
- **DÉSACCORD** : Désaccord entre les deux oscillateurs de chaque note, en cents (un chorus).
- **CONTOURS** : Combien le contraste local (contours, texture) ajoute de grains, de 0 à 4.
- **ÉVÉNEMENTS SELON** : GRAIN : ce qui ajoute des grains en plus du niveau : les contours, comme avant, ou une autre caractéristique.
- **FONDU** : Fondu d'entrée et de sortie, en secondes.
- **GAMMA** : Réponse à la luminosité, de 0,25 à 4 : au-dessus de 1, seules les parties les plus claires sonnent ; en dessous, les demi-teintes ressortent.
- **GATE** : Luminosité dont une cellule a besoin pour jouer une note, de 0 à 1.
- **GLIDE** : Douceur avec laquelle l'accord change, en secondes.
- **GRAIN** : Durée de base du grain (ms) ; les couleurs vives donnent des grains plus courts, les gris des plus longs.
- **AIGUS** : Hauteur la plus aiguë (ligne du haut), en Hz.
- **HUMAIN** : Décalage temporel aléatoire de chaque note, jusqu'à 10 ms.
- **INVERSER** : Le sombre devient fort et le clair devient silencieux.
- **VARIATION** : Désaccord aléatoire de chaque grain, en cents.
- **DURÉE** : Durée du résultat, de 1 à 300 s ; l'image est étirée dessus (STEP répète son motif).
- **NIVEAU** : Niveau de sortie en dB.
- **NIVEAU SELON** : Quelle caractéristique de l'image fait le volume (et les notes de STEP) : la luminosité, comme avant, ou la couleur, les contours…
- **GRAVES** : Hauteur la plus grave (ligne du bas), en Hz.
- **MODE** : SPECTRAL : l'image comme spectrogramme. GRAIN : nuage de grains. STEP : séquenceur pas à pas. HARMONY : couleurs en accord.
- **OCTAVES** : Étendue de STEP et HARMONY en octaves, de 1 à 6.
- **PAN SELON** : Ce qui place chaque son entre gauche et droite : le choix du mode (couleur ; STEP : hauteur), luminosité, chaleur (rouge−bleu)…
- **PAR TEMPS** : Pas par temps : 4 = doubles croches.
- **RÉSOLUTION** : Combien de colonnes de temps sont lues dans l'image : moins = plus doux et plus grossier ; auto = selon le mode.
- **TONIQUE** : Note de base de STEP et HARMONY, en Hz.
- **LIGNES** : En combien de lignes de hauteur l'image est divisée, de 4 à 128.
- **GAMME** : Les notes associées aux lignes : chromatique, majeure, mineure, pentatonique ou par tons.
- **BALAYAGE** : Sens de lecture du temps : de gauche à droite, de droite à gauche, de haut en bas ou de bas en haut.
- **GRAINE** : La graine aléatoire : même graine et mêmes réglages donnent toujours le même résultat ; changez-la pour une nouvelle variation.
- **PAS** : En combien de colonnes (pas) l'image est découpée, de 2 à 64.
- **SWING** : Retarde un pas sur deux de cette fraction de pas.
- **TIMBRE** : Ajoute les 2e et 3e harmoniques aux sinus purs, de 0 à 1.
- **VOIX** : Combien de notes de l'accord sonnent à la fois, de 1 à 12.
- **LARGEUR** : À quel point les couleurs écartent le son en stéréo, de 0 (mono) à 1.
- **FENÊTRE** : Largeur de la fenêtre qui parcourt l'image, en fraction de sa largeur.

## Field

Le champ mathématique d'une graine, entendu et vu (n'a pas besoin d'audio) : libre et glissant, ou au tempo, sur la grille.

### FIELD

La graine, le type de champ, la voix qui le lit et le niveau.

### TEMPS

Libre (une durée en secondes) ou au tempo : mesures, pas, tempo et métrique.

### Commandes

- **MESURES** : Au tempo : combien de mesures il dure, de 1 à 256.
- **TEMPS** : Au tempo : temps par mesure, de 1 à 32 ; 0 = la métrique du projet.
- **BPM** : Au tempo : battements par minute, de 20 à 400 ; projet = le tempo du projet.
- **FAMILLE** : Le type de champ : celui de la graine, ou fractal, spirale, grille, interférence, chaotique, hybride.
- **DURÉE** : Libre : sa durée, de 1 à 600 s ; celle de la graine = la durée propre à la graine (30 à 180 s).
- **NIVEAU** : Niveau de sortie du résultat, en dB.
- **GRAINE** : La graine aléatoire : même graine et mêmes réglages donnent toujours le même résultat ; changez-la pour une nouvelle variation.
- **PAS** : Au tempo : continu, ou lu et frappé à chaque noire, croche, triolet de croches ou double croche.
- **TEMPS** : Libre : il dure la DURÉE et glisse. Tempo : il dure les MESURES au tempo et tombe sur la grille.
- **VOIX** : Harmonique : une voix et ses harmoniques. Ensemble : fondamentale, partiels, sub et bruit granuleux. Ou celle de la graine.

## Biology

Fait pousser un organisme sonore sur la piste sélectionnée : grains, créatures résonantes et un nuage d'échos qui l'écoutent.

### CROISSANCE

Quelle part d'organisme, quelle part de l'original dessous, et la graine.

### PARCOURS

Son intensité au début et à la fin de l'audio, et la courbe entre les deux.

### Commandes

- **À LA FIN** : Son intensité à la fin de l'audio, de 0 à 1.
- **AU DÉBUT** : L'intensité de l'organisme au début de l'audio, de 0 à 1.
- **COURBE** : Comment il passe d'une intensité à l'autre : en dessous de 1, tôt ; au-dessus de 1, tard.
- **DENSITÉ** : Quelle part de l'organisme pousse : grains, créatures et échos, de 0 à 1.
- **ORIGINAL** : Quelle part de l'audio original reste sous l'organisme, de 0 à 1.
- **GRAINE** : La graine aléatoire : même graine et mêmes réglages donnent toujours le même résultat ; changez-la pour une nouvelle variation.

## Slicer

Découpe la piste sélectionnée en tranches (égales, aux attaques, aux silences, sur la grille du tempo ou à la main), les modifie et les réarrange. La piste n'est pas modifiée.

### COUPER

Où tombent les coupes, les divisions, et comment les tranches sont réordonnées et inversées.

### TRANCHE

Une tranche à la fois (appuyez dessus sur l'onde) : niveau, muet, inverser, supprimer, répéter ; exporter toutes les tranches en fichiers.

### JONCTIONS

Comment les tranches sont jointes : fondu enchaîné et sa courbe, micro-fondus, écart, et si les tranches silencieuses sont gardées.

### ESPACE (avancé)

Des silences aléatoires entre les tranches, et des tranches qui chevauchent la suivante et sonnent ensemble.

### VARIER (avancé)

Hauteur aléatoire (en demi-tons, durée conservée) et vitesse aléatoire (hauteur conservée) pour certaines tranches.

### Commandes

- **EFFACER** : Retire toutes les modifications par tranche (niveau, muet, inversion, suppression, répétition).
- **EFFACER LES COUPES** : Retire toutes les coupes faites à la main (MANUAL joue alors la piste comme une seule tranche).
- **SUPPRIMER** : Cette tranche est exclue du résultat et de l'export.
- **DIVISER** : Chaque tranche est redécoupée en ce nombre de parts égales (1 = telle quelle) : roulements et bégaiements à partir des frappes.
- **EXPORTER** : Enregistre chaque tranche dans son propre WAV, dans un dossier que vous choisissez, dans l'ordre, avec son niveau et son inversion ; les tranches non touchées restent exactes.
- **INVERSER** : Cette tranche joue toujours à l'envers (quel que soit le tirage d'INVERSER).
- **ÉCART** : Silence inséré entre les tranches, de 0 à 2000 ms (avec un écart, le fondu enchaîné devient un fondu d'entrée/sortie).
- **GRILLE** : GRID : une tranche par pas au tempo de la session, depuis le début de l'audio (mesures ou fractions de temps).
- **NIVEAU** : Le niveau de cette tranche, de −48 à +12 dB.
- **MICROFONDU** : Un court fondu à chaque bord de tranche, aussi sur les tranches exportées : pas de clic aux coupes franches (0 = les échantillons exacts).
- **SILENCE MIN.** : SILENCE : le plus court passage calme qui sépare deux sons ; les pauses plus courtes restent dans une tranche.
- **MODE** : Où tombent les coupes : tranches égales, aux attaques, autour des silences, sur la grille du tempo, ou à la main (appui long sur l'onde).
- **MUET** : Cette tranche garde sa place mais reste silencieuse.
- **ORDRE** : ORIG garde l'ordre, SHUFFLE le mélange (avec graine), BACKWARD joue les tranches de la dernière à la première.
- **CHEVAUCHEMENT** : Probabilité qu'une tranche chevauche la suivante : celle-ci commence avant la fin de la précédente et les deux sonnent ensemble.
- **DURÉE CHEVAUCH.** : Combien de temps les deux tranches sonnent ensemble, de 1 à 4000 ms.
- **LIMITE CHEVAUCH.** : La part maximale de la tranche la plus courte qu'un chevauchement peut couvrir, de 5 % à 100 %, pour que les tranches courtes ne soient pas englouties.
- **HAUTEUR** : Probabilité qu'une tranche soit transposée (sa durée est conservée).
- **HAUTEUR HAUTE** : Transposition maximale, en demi-tons (-24 à +24). Chaque tranche choisie reçoit un nombre entier de demi-tons entre le minimum et le maximum.
- **HAUTEUR BASSE** : Transposition minimale, en demi-tons (-24 à +24).
- **RÉPÉTER** : Cette tranche joue ce nombre de fois en plus, l'une après l'autre (avant tout réordonnancement).
- **INVERSER** : Probabilité que chaque tranche joue à l'envers.
- **GRAINE** : La graine aléatoire : même graine et mêmes réglages donnent toujours le même résultat ; changez-la pour une nouvelle variation.
- **SENS.** : ONSETS : à quel point une attaque peut être faible et encore couper. Bas = seulement les frappes fortes, haut = le moindre changement.
- **FORME** : La courbe du fondu enchaîné : puissance égale (par défaut), linéaire ou en S (les deux gardent le niveau du matériau qui continue).
- **DURÉE SILENCE** : Durée de ces silences, de 1 à 4000 ms.
- **VAR. SILENCE** : De combien chaque silence est raccourci au hasard : 0 % = toujours DURÉE SILENCE, 100 % = n'importe où entre 0 et elle.
- **SILENCE** : Probabilité d'un silence après chaque tranche (en plus de l'ÉCART).
- **MUET** : KEEP garde toutes les tranches ; DROP retire celles plus faibles que le SEUIL.
- **VAR. TAILLE** : À quel point les durées des tranches diffèrent : 0 % = égales, 100 % = jusqu'à ±90 %.
- **TRANCHE** : La tranche en cours de modification, par son numéro dans la découpe (ou appuyez dessus sur l'onde).
- **TRANCHES** : En combien de tranches la piste est découpée, de 2 à 512.
- **VITESSE** : Probabilité qu'une tranche joue plus vite ou plus lentement (sa hauteur est conservée).
- **QTÉ VITESSE** : Jusqu'où la vitesse peut aller : 50 % = de 0,5x à 2x, 100 % = de 0,25x à 4x.
- **TEMPO** : Le tempo et la métrique de la session que suit la GRILLE (à changer dans les réglages du projet).
- **SEUIL** : Niveau sous lequel une tranche compte comme silencieuse, en dB RMS.
- **FONDU ENCHAÎNÉ** : Fondu enchaîné à puissance égale à chaque jonction, de 0 à 200 ms (0 = coupes franches).

## Merge

Fusionne jusqu'à sept pistes tranche par tranche en un nouveau son : A est la piste sélectionnée, B à G se choisissent ici. Une suite de coupes, jamais une somme.

### SOURCES

A et B, la part de B, en combien de tranches chacune est découpée, combien de morceaux ; AJOUTER apporte d'autres pistes.

### MIX

Une source à la fois (SRC) : son niveau, sa place et sa probabilité de sonner ; pour C à G aussi la piste, le poids et les tranches.

### ORDRE

Comment les sources alternent, se mélangent et s'inversent.

### TRANSITIONS

Fondu enchaîné et sa courbe, écart, l'enveloppe de chaque morceau et la durée du résultat.

### Commandes

- **A** : Source A : la piste sélectionnée (sélectionnez une autre piste pour la changer).
- **AJOUTER** : Ajoute une autre piste avec de l'audio comme source (C, D… jusqu'à sept en tout) et l'affiche dans MIX.
- **B** : Source B : appuyez pour passer d'une piste avec audio à l'autre.
- **PART DE B** : Part des morceaux pris dans B : 0 % = seulement A, 100 % = seulement B.
- **PROBABILITÉ** : La probabilité que chaque morceau de cette source sonne ; les autres gardent leur place en silence.
- **PROBABILITÉ A** : La probabilité que chaque morceau de A sonne ; les autres gardent leur place en silence (avec graine) : motifs brisés et clairsemés.
- **PROBABILITÉ B** : La probabilité que chaque morceau de B sonne ; les autres gardent leur place en silence (avec graine).
- **PROF. D'ENV.** : De combien l'ENVELOPPE plonge : 100 % depuis le silence, 50 % seulement jusqu'à la moitié.
- **ENVELOPPE** : Le niveau de chaque morceau sur sa durée : plat, montant, descendant ou en arche. Façonne chaque transition.
- **ÉCART** : Silence entre les morceaux, de 0 à 2000 ms.
- **NIVEAU** : Le niveau de cette source dans le résultat.
- **NIVEAU A** : Le niveau de A dans le résultat (sur ses morceaux seulement).
- **NIVEAU B** : Le niveau de B dans le résultat (sur ses morceaux seulement).
- **PAN** : Où se placent les morceaux de cette source entre gauche et droite (un résultat stéréo).
- **PAN A** : Où se placent les morceaux de A entre gauche et droite (un résultat stéréo).
- **PAN B** : Où se placent les morceaux de B entre gauche et droite (un résultat stéréo).
- **MOTIF** : ALT alterne A et B régulièrement, RANDOM choisit au hasard, A>B met A d'abord, B>A met B d'abord.
- **MORCEAUX** : Combien de tranches compte le résultat, de 2 à 1024 (les sources se répètent si besoin).
- **RETIRER** : Retire cette source de la fusion (la piste n'est pas touchée).
- **INVERSER** : Probabilité que chaque morceau joue à l'envers.
- **GRAINE** : La graine aléatoire : même graine et mêmes réglages donnent toujours le même résultat ; changez-la pour une nouvelle variation.
- **FORME** : La courbe du fondu enchaîné entre les morceaux : puissance égale (par défaut), linéaire ou en S.
- **MÉLANGER** : NONE garde l'ordre de chaque source, EACH mélange chaque source séparément, ALL mélange tous les morceaux ensemble.
- **VAR. TAILLE** : À quel point les durées des tranches diffèrent au sein de chaque source.
- **TRANCHES** : En combien de tranches cette source est découpée.
- **TRANCHES A** : En combien de tranches A est découpée, de 2 à 256.
- **TRANCHES B** : En combien de tranches B est découpée, de 2 à 256.
- **SOURCE** : Quelle source MIX affiche : appuyez pour passer par A, B, C…
- **SYNC** : FREE : MORCEAUX morceaux. A, LONGEST, SHORTEST : aussi long que cette source ; des morceaux sont ajoutés jusqu'à l'atteindre.
- **PISTE** : La piste que lit cette source : appuyez pour la prochaine piste libre avec de l'audio.
- **POIDS** : À quelle fréquence cette source est utilisée, à l'échelle de A (1 − PART DE B) et B (PART DE B).
- **FONDU ENCHAÎNÉ** : Fondu enchaîné à puissance égale à chaque jonction, de 0 à 200 ms.

## Twilight

Édition précise et restauration de la piste sélectionnée. Sélectionnez sur la timeline (appui long puis glisser) ; Traiter applique l'opération choisie.

### MODIFIER

Sélection, presse-papiers, arrangement et collage, le tout sur des régions : exact à l'échantillon près, annulable aussitôt.

### NIVEAU

Gain, normalisation, fondu d'entrée et de sortie avec leurs durées et courbes, enveloppes, DC, écrêtage doux, mesure.

### DYNAMIQUE

Gate, expandeur, compresseur et limiteur true peak sur la sélection.

### TEMPS

Tempo à hauteur constante, hauteur à durée constante, vitesse de bande, ajuster à une durée, d'un BPM à un autre.

### RESTAURER

Réduction de bruit, suppression de ronflement, de clics, de pops et d'écrêtage, grondement, nettoyage de voix et silences.

### ANALYSE

Comment la timeline affiche la piste (onde, spectrogramme, spectre), la mesure et la carte avant/après.

### CANAUX (avancé)

Inverser, mono, un seul côté, polarité, balance, séparer en pistes, fichiers mono et stéréo.

### MARQUES (avancé)

Marqueurs : ajouter, naviguer, retirer ; attaques et temps détectés dans l'audio.

### HISTORIQUE (avancé)

Chaque étape annulable, de la plus récente à la plus ancienne : revenez à n'importe laquelle.

### Commandes

- **+ MARQUEUR** : Un marqueur à la tête de lecture.
- **TOUT** : Sélectionne toute la piste.
- **ANALYSER** : Spectre moyen de la sélection et sa fréquence la plus forte (affiché dans la vue Spectre).
- **ATTAQUES** : Un marqueur à chaque attaque détectée dans la sélection (ou la piste).
- **CARTE B/A** : Affiche ou masque la petite carte avant/après dans le coin inférieur droit de la timeline.
- **RETOUR** : Revient avant cette étape (elle et tout ce qui suit sont annulés).
- **TEMPS** : Mesure le tempo de l'audio, marque les temps et place le tempo dans FROM de BPM → BPM.
- **CANAUX** : Canaux sur lesquels agissent les opérations de rendu et la polarité : les deux, gauche seul ou droite seul.
- **EFFACER** : Retire la sélection.
- **EFFACER L'ENV.** : Retire les enveloppes de volume des régions touchées par la sélection.
- **EFFACER LES MARQUES** : Retire tous les marqueurs.
- **COPIER** : Garde la sélection dans le presse-papiers (aucun audio n'est copié : les régions pointent vers les mêmes fichiers).
- **RECADRER** : Ne garde que la sélection de toute la piste.
- **COUPER** : Retire la sélection et la garde dans le presse-papiers.
- **SUPPR. MARQUE** : Retire le marqueur le plus proche de la tête de lecture.
- **SUPPRIMER** : Retire la sélection ; avec le décalage auto, ce qui suit referme le trou.
- **DUPL.** : Place une copie de la sélection juste après elle.
- **BORD ENTRÉE** : Amène le début de la région la plus proche de la tête de lecture à la tête de lecture.
- **BORD SORTIE** : Amène la fin de la région la plus proche de la tête de lecture à la tête de lecture.
- **FIN** : Fin de la sélection en secondes : saisissez-la ou décalez-la par pas de 10 ms.
- **OUBLIER** : Oublie le profil ; la réduction de bruit l'estime alors d'après les passages les plus calmes.
- **INSÉRER** : Insère au début de la sélection un silence aussi long qu'elle.
- **JOINDRE** : Joint les régions qui se suivent ; les autres sont rendues en un seul fichier.
- **G SEUL** : Le côté gauche sur les deux.
- **APPRENDRE** : Apprend le profil de bruit à partir de la sélection : sélectionnez une pause qui ne contient que le bruit.
- **DURÉE** : Durée de la sélection en secondes (le début reste).
- **BOUCLE** : Place les marqueurs de boucle sur la sélection et active la boucle.
- **MARQUER** : Un marqueur à chaque silence trouvé avec les réglages de SILENCES.
- **MARQUER ▶** : Amène la tête de lecture au marqueur suivant.
- **ÉGALISER** : A/B joue l'original au volume du résultat (comparaison équitable), ou tel quel.
- **MESURER** : Crête, true peak, RMS, DC, loudness (LUFS) et échantillons écrêtés de la sélection.
- **MONO** : Gauche et droite moyennés, des deux côtés.
- **DÉPLACER** : Déplace la sélection à la tête de lecture.
- **NORMAL** : Canaux tels qu'enregistrés.
- **COLLER** : Colle au début de la sélection ou à la tête de lecture ; le mode est fixé par l'opération COLLER (insérer, écraser, mixer).
- **POLARITÉ** : Inverse la polarité de la sélection, sur les canaux choisis dans CANAUX.
- **D SEUL** : Le côté droit sur les deux.
- **RÉTABLIR** : Rétablit l'étape qui vient d'être annulée.
- **RÉGION** : Sélectionne la région sous la tête de lecture.
- **RETIRER** : Retire les silences (ce qui suit remonte).
- **INVERSER** : Joue la sélection à l'envers, exactement.
- **DÉCALAGE AUTO** : Activé : supprimer ou insérer déplace ce qui suit. Désactivé : le reste ne bouge pas.
- **RACCOURCIR** : Raccourcit chaque silence à la durée à garder.
- **SILENCE** : Rend la sélection silencieuse ; rien ne bouge.
- **SCINDER** : Coupe les régions à la tête de lecture.
- **SÉPARER LE CANAL** : Place gauche et droite sur deux nouvelles pistes.
- **DÉBUT** : Début de la sélection en secondes : saisissez-le ou décalez-le par pas de 10 ms.
- **ÉCHANGER** : Échange gauche et droite dans la sélection.
- **S–E** : Sélectionne entre les marqueurs de début et de fin du transport.
- **ROGNER** : Rogne à la sélection les régions qu'elle touche.
- **ANNULER** : Annule la dernière étape.
- **VUE** : Comment la timeline affiche la piste sélectionnée : forme d'onde, spectrogramme ou spectre de la sélection.
- **◀ MARQUER** : Amène la tête de lecture au marqueur précédent.

## Sapphire

Composez sur cette piste Sapphire : un instrument modulaire ou des SoundFonts, joués au clavier, en MIDI, par séquenceurs ou dans le tracker ; Traiter en fait le rendu.

### MORCEAU

Le morceau du tracker : ses instruments (patchs modulaires ou presets SoundFont), canaux, lignes par temps, vitesse.

### MOTIF

Le motif affiché dans le tracker, sa durée, motifs nouveaux ou clonés, et l'ordre dans lequel ils jouent.

### RACK

Les modules du patch. Connectez en deux appuis : une sortie, puis une entrée allumée. Appuyez sur le nom d'un module pour ses commandes.

### CÂBLES (avancé)

Chaque connexion, de la sortie à l'entrée ; ✕ en retire une. Les câbles « late » ferment une boucle un sous-bloc plus tard.

### VOIX

Comment les notes deviennent des voix : mono, legato ou poly, unisson, désaccord, écartement stéréo, portamento.

### CLAVIER

Jouez à plusieurs doigts ; ENREG. garde les notes jouées pendant que le transport tourne.

### PATCH

Un nouvel instrument, les quatre exemples et les presets gardés dans la session.

### Commandes

- **ARP** : L'arpégiateur du canal : désactivé, montant, descendant, montant-descendant, ordre (tel que joué), aléatoire, accord. Les notes tenues deviennent un motif sur la grille de VITESSE DE L'ARP.
- **GATE DE L'ARP** : Durée de chaque note arpégée, en part de son pas.
- **VERROU DE L'ARP** : Activé : le dernier accord continue après qu'on a lâché les touches, jusqu'à un nouvel accord.
- **OCTAVES DE L'ARP** : Combien d'octaves l'arpège monte (1 à 4).
- **VITESSE DE L'ARP** : Durée de chaque pas de l'arpégiateur : 1/4, 1/8, 1/16, 1/32 ou triolets.
- **SWING DE L'ARP** : Retarde un pas sur deux, jusqu'à un demi-pas.
- **ATTAQUE** : Le temps que met une note à atteindre son niveau maximal.
- **BASSE** : Exemple : basse mono, dent de scie et sub à travers un ladder avec son enveloppe, glide legato.
- **TEMPS** : Durée du motif en cours de modification, en temps.
- **CANAL** : Le canal que règle la page CANAL (celui du curseur du tracker).
- **CANAUX** : Canaux du tracker (7 à 16) ; chacun joue une note à la fois avec l'instrument que ses notes indiquent.
- **ACCORD** : Activé : le curseur reste en place après une note, donc les notes suivantes forment un accord.
- **CLONER** : Ajoute au morceau une copie du motif affiché (et à la fin de l'ordre).
- **COUPURE** : Où le filtre commence à agir.
- **DÉCLIN** : Le temps qu'il faut ensuite pour descendre jusqu'au MAINTIEN.
- **DÉLAI** : Décale la note plus tard dans sa ligne.
- **DÉSACCORD** : De combien les voix à l'unisson sont désaccordées, en cents (voix extérieures).
- **DRONE** : Exemple : dent de scie grave, quinte et bruit rose à travers un ladder résonant qui bouge lentement ; tenez une touche.
- **RETIRER** : Retire le motif en cours de modification (et ses clips dans l'arrangement).
- **QUANTITÉ D'ENV.** : De combien d'octaves l'enveloppe du filtre ouvre (ou ferme) la coupure.
- **ENVELOPPE** : L'enveloppe d'un module SoundFont : celle du fichier, ou personnalisée (ATTAQUE, DÉCLIN, MAINTIEN, RELÂCHEMENT pour toutes les notes, à partir de celle du preset).
- **FONDU D'ENTRÉE** : Un fondu au début du passage gardé, pour éviter un clic.
- **FONDU DE SORTIE** : Un fondu à la fin du passage gardé.
- **FILTRE** : Le filtre d'un module SoundFont : désactivé, passe-bas, passe-haut, passe-bande ou coupe-bande, façonné par COUPURE et RÉSONANCE.
- **FIN** : Accord fin en cents : des notes sélectionnées, ou du son entier sur une couche ou un module SoundFont.
- **FX 1** : Le premier effet du canal (EQ Charon, Heisenberg, Wagner, compresseur, gate, limiteur) avec ses réglages par défaut ; appuyez pour le changer.
- **FX 1 MIX** : Du canal sec (0 %) à l'effet seul (100 %).
- **FX 2** : Le second effet du canal, après le premier.
- **FX 2 MIX** : Du canal sec (0 %) à l'effet seul (100 %).
- **MODIFIER FX** : Lequel des deux effets du canal les curseurs ci-dessous modifient.
- **MIX FX** : Du canal sec (0 %) à l'effet seul (100 %).
- **GAIN** : Le gain propre du sample, en dB (Normaliser le règle pour que le passage gardé atteigne 0 dB en crête).
- **GATE** : Quelle part de sa durée la note sonne (le reste est silence jusqu'à la suivante).
- **GLIDE** : Portamento : temps que met la hauteur pour rejoindre une nouvelle note.
- **INSTRUMENT** : L'instrument que jouent les notes sélectionnées.
- **SUIVI DU CLAVIER** : À quel point la coupure suit la touche jouée.
- **GLIDE LEGATO** : Activé : glisse seulement d'une note tenue à la suivante. Désactivé : chaque note glisse.
- **DURÉE** : Durée des notes sélectionnées, en lignes.
- **NIVEAU** : Le niveau d'une couche ou d'un module SoundFont, en dB.
- **FONDU DE BOUCLE** : Un fondu enchaîné de la fin de la boucle vers son début, pour que la boucle ne claque pas.
- **MIDI** : Appareils MIDI connectés (USB ou Bluetooth) : leurs notes jouent la piste d'instrument sélectionnée.
- **MODE** : mono : une note, chacune redéclenche ; legato : une note, les notes tenues glissent sans redéclencher ; poly : une voix par note.
- **NOUVEAU** : PATCH : transforme la piste vide en instrument, ou recharge la voix de base. MOTIF : ajoute un motif vide au morceau.
- **NOUVELLE DURÉE** : Durée d'une note saisie, en lignes.
- **NOTES** : Les notes enregistrées sur la piste : elles jouent avec le transport et entrent dans Traiter et les exports ; appuyez pour les effacer.
- **OCTAVE** : Le do le plus grave du clavier.
- **PAD** : Exemple : nappe poly, deux dents de scie par voix, unisson 2, LFO de filtre lent, longue enveloppe.
- **PAN** : Gauche ou droite (sur un module SoundFont, ajouté à la place propre de chaque sample).
- **PANIQUE** : Coupe tous les instruments (une note bloquée).
- **MOTIF** : Le motif affiché et modifié dans le tracker.
- **PÉDALE** : La pédale de sustain du canal au curseur : enfoncée, relevée, aucune. Tant qu'elle est enfoncée, les fins de notes l'attendent.
- **HAUTEUR** : Suit les touches (ROOT le joue tel quel), ou garde sa propre hauteur sur toutes les touches. Les tranches gardent toujours leur hauteur.
- **LECTURE** : Un sample joué tant que la touche est tenue (avec son relâchement), ou une fois jusqu'au bout quoi que fasse la touche (batterie, impacts).
- **ÉCRIRE L'ARP EN NOTES** : Écrit en notes dans le motif ce que joue l'arpégiateur du canal, puis le désactive.
- **PROBABILITÉ** : La probabilité que la note joue à chaque fois (décidée par la graine du morceau : un rendu sonne comme entendu).
- **QUANTIFIER** : Ramène les notes sélectionnées sur les lignes.
- **ENREG.** : Activé : les notes jouées pendant que le transport tourne restent sur la piste (Arrêt les garde ; Annuler les retire).
- **RELÂCHEMENT** : Le temps que met la note à s'éteindre une fois la touche lâchée.
- **RETIRER** : Remet la piste à l'état de piste vide (annuler ramène l'instrument).
- **RENDRE LE CANAL** : Rend seulement ce canal du morceau (avec son arpégiateur et ses effets) dans une nouvelle piste audio pour Kadavra.
- **RÉSONANCE** : À quel point le filtre résonne à sa fréquence de coupure.
- **TONIQUE** : La touche où le sample joue à sa propre hauteur (ou la première note de la gamme dans MORCEAU).
- **LIGNES** : Durée du motif affiché, en lignes (1 à 256).
- **LIGNES/TEMPS** : Lignes par temps du tempo de la session : 4 fait de chaque ligne une double croche en 4/4.
- **ENREGISTRER LE PRÉRÉGLAGE** : Garde ce patch dans la session sous son nom, à charger sur n'importe quelle piste d'instrument.
- **GAMME** : La gamme du morceau (14 intégrées). Avec VERROU DE GAMME activé, les notes saisies s'y placent.
- **VERROU DE GAMME** : Activé : une note saisie hors gamme est écrite sur la note la plus proche de la gamme (en cas d'égalité, vers le bas).
- **SÉQUENCE** : Exemple : une mélodie de 8 pas et un charley euclidien qui jouent avec le transport (appuyez sur Lecture).
- **MORCEAU** : Crée un morceau de notes pour cette piste (tracker, piano roll, courbes, arrangement).
- **VITESSE** : Ticks par ligne : la finesse avec laquelle glissés, vibrato, délais et redéclenchements bougent (Axx la change dans le morceau).
- **ÉTENDUE** : À quel point les voix à l'unisson s'écartent à gauche et à droite.
- **DÉBUT** : Où commencent les notes dans le sample.
- **PAS** : De combien de lignes le curseur avance après une note saisie.
- **MAINTIEN** : Le niveau tenu tant que la touche est enfoncée.
- **TAKE** : Une autre interprétation du même morceau : les chances des notes, les arpèges et le hasard de chaque modulateur tirés à nouveau. 0 est le morceau tel qu'il a été fait.
- **TRACKER** : Activé : l'instrument devient un morceau de tracker (son patch est l'instrument 01). Désactivé : retour au patch unique (Annuler restaure le morceau).
- **TRANSPOSER** : Décale les notes sélectionnées en demi-tons ; sur un module SoundFont, tout le preset (±24).
- **UNISSON** : Oscillateurs par voix, désaccordés (DÉSACCORD) et répartis dans le champ stéréo.
- **VÉLOCITÉ** : La force avec laquelle jouent les touches à l'écran. Sur une couche ou un module SoundFont : de combien la vélocité change le niveau (0 % : toujours au maximum).
- **VUE** : Ce que la zone de vue affiche dans Sapphire : la timeline ou le tracker.
- **VOIX** : Notes simultanées en mode poly (avec unisson, notes × unisson vaut au plus 16). Sur un module SoundFont : 1 à 32 (un sample stéréo en utilise deux).
- **VOLUME** : Niveau de l'instrument avant le fader de la piste.
- **ONDE** : La forme de l'oscillateur : dent de scie, carré (avec LARGEUR D'IMPULSION), triangle, sinus, bruit.
