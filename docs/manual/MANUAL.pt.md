# Kadavra — manual (v1.18.0)

Feito a partir das próprias descrições do app sobre seus módulos, páginas e controles. No app: ? no painel de um módulo.

## Primeiros passos

- **Faixas** ficam no topo: adicione uma (+) e escolha o tipo — Kadavra (áudio e seus módulos), Lambda (ruído, drones, imagens), Sapphire (composição). A sessão da faixa selecionada define quais módulos o painel oferece.
- **O arpejador** (1.18.0): num canal, **+ Adicionar** → Arpejador. No topo, o que ele toca em dois compassos; **Começar de…** traz arpejos prontos, **Surpreenda-me** cria um ao acaso. **NOTAS**: a ordem, a velocidade dos passos, as oitavas, a duração, quando recomeça. **PASSOS**: um padrão de até 32 passos — toque em um para escolhê-lo, de novo para silenciá-lo, desenhe sobre eles para as velocidades; cada um tem sua nota, oitava, semitons, rufo, chance e duração, ou se liga ao anterior. **RITMO**: batidas distribuídas por igual nos passos, chance, swing, rufos. **AFINAÇÃO**: subida a cada ciclo, uma segunda voz, a escala da música. **LEVADA**: velocidades, acentos, dedilhado, tempo solto. O teclado o toca ao vivo enquanto as teclas estão pressionadas; **≡ → Transformar em notas** o escreve.
- **Músicas grandes** (1.18.0): canais e efeitos são preparados em segundo plano; quando um som ou um efeito não cabe na memória do celular, ele fica de fora e o app avisa. Se o Android fechar o app, a próxima abertura diz por quê.
- **A agulha e o teclado** (1.17.2): toque ou arraste nos números de compasso do Tracker para pôr a agulha de onde a música deve tocar; na horizontal, o teclado do canal recolhe na sua barra (⌨ Keys) e aparece também com um efeito aberto; uma música toca até o fim mesmo com marcadores deixados na linha do tempo do Kadavra.
- **Teclas e velocidade** (1.17.1): as teclas do piano roll, à esquerda, são tocáveis — uma tecla soa enquanto está pressionada, e deslizar toca as teclas que o dedo cruza; uma nota desenhada mantém a velocidade da última nota colocada, tocada ou alterada, assim como mantém sua duração.
- **Módulos** são escolhidos com ‹ › no topo. Tudo fica à vista (1.17): as abas das páginas quebram em linhas, e uma página mostra todos os seus grupos, um embaixo do outro, com uma linha fina entre eles. O painel rola quando é mais alto que a tela. Nenhuma dica cobre a tela (0.75): na dúvida, o **?** — no topo de cada módulo e na linha de cima do Sapphire — abre este manual. Um toque duplo num controle deslizante o volta ao padrão e, enquanto você arrasta, o valor aparece flutuando acima dele (com "fino" quando o dedo se afasta do controle para passos mais finos).
- **A forma de onda** (0.77) é onde o áudio é editado. **Toque**: o cursor de reprodução vai até ali. **Arraste** com um dedo: desloca; com dois dedos: zoom. **Toque longo numa região**: ela é selecionada — arraste suas **bordas** para aparar, suas **alças de fade** redondas (cantos de cima) para ajustar os fades, ou **toque longo e arraste** o corpo para movê-la; as bordas se encaixam em outras bordas, no cursor e nos marcadores. **Toque longo e arraste** em qualquer outro lugar: uma seleção de tempo, cujas **bordas** também podem ser arrastadas. Arrastar uma borda ou um fade com o dedo acima ou abaixo da linha dá mais precisão (e não encaixa). Os botões acima da forma de onda acompanham o que está selecionado — uma região (dividir, duplicar, inverter, ganho, excluir…), uma seleção de tempo (fade in, fade out, silêncio, recortar, aparar, copiar, recortar, colar, excluir, loop, normalizar; o Twilight inteiro é um módulo próprio) — e **⋯** mostra todos os botões. Desfazer ↶ e Refazer ↷ estão sempre ali; o scrub é ligado na ⚙.
- **No Sapphire** (0.78) **Desfazer** ↶ e **Refazer** ↷ ficam sempre na linha de cima: no Tracker, no piano roll, num canal, no master. A tela de um canal tem um **teclado** embaixo (**⌨ Teclas** abre ou recolhe; fica lembrado): vários dedos tocam acordes, um dedo deslizando toca cada tecla por onde passa; − e + mudam a oitava, Vel a força do toque. Ele toca pelo instrumento, efeitos e master do canal, então qualquer mudança é ouvida na hora. No piano roll, uma nota selecionada tem seu próprio ponto de duração; com várias, um ponto no canto inferior direito da seleção mostra a duração em comum (ou "misto") e muda todas; o anel no canto superior direito as alonga em proporção.
- **Reprodução** (0.81): o botão ao lado do transporte diz como a reprodução segue — **→ Avançar** continua depois do fim até você parar, **↺ Loop** volta para onde a reprodução começou quando o conteúdo (ou o marcador de fim) acaba. ⟳ continua repetindo entre os marcadores.
- **Os cabeçalhos do Tracker** (0.81) têm **S** (solo: só os canais em solo tocam) e **M** (mudo) — desde a 0.86, dois botões redondos de vidro fosco claro, acesos na sua cor quando ligados; na horizontal, o osciloscópio ocupa a metade de baixo do cabeçalho. A tela de um canal tem S ao lado de M. No piano roll, arrastar em qualquer ponto da caixa de uma seleção move todas as notas selecionadas.
- **A coluna do master** (0.84) é a primeira do Tracker — à esquerda (na vertical) ou no topo (na horizontal), da largura de um canal: seu nome e seu osciloscópio; toque no cabeçalho para abrir sua tela. Não é um canal, então não pode ser movida nem removida, e canais arrastados para cima dela vão parar logo depois dela.
- **A automação do master, em blocos** (0.85): a própria coluna do master guarda os blocos do seu volume — o mix (0.86). Um toque num lugar vazio dela: + Bloco aqui (quatro tempos, no nível daquele ponto), ou + Linha de automação para o tempo ou seus efeitos, em linhas (AUTO M) ao lado, como num canal. Toque num bloco para selecioná-lo, de novo para desenhá-lo; arraste para movê-lo; segure para Editar, Duração, Excluir. Blocos de uma linha não se sobrepõem; fora deles a curva se mantém. Uma música com curvas de master antigas ganha um bloco por curva, sobre seus pontos (o mesmo som).
- **Uma música nova começa sem canais** (0.87): o **+** do Tracker adiciona o que a música precisa, uma coisa por vez — um bloco (num novo canal de instrumento, no cursor), áudio (um novo canal de áudio), um canal vazio, um bloco de mix no master ou uma linha de automação do master. Os cabeçalhos mostram um nome curto: o do próprio canal, ou seu número e o que ele toca.
- **O master funciona como um canal** (0.87): um toque num lugar vazio dele abre o mesmo menu pequeno — + Bloco (o mix na sua coluna; o da linha numa linha), + Automação (o tempo, seus efeitos), Colar; segurar e mover marca seus blocos junto com os dos canais (movidos, copiados e excluídos juntos); um bloco selecionado tem um ponto de duração no fim.
- **A visualização** (0.87): Mais… → Visualização: acompanha a agulha (só enquanto a música toca; um dedo na grade a pausa por um instante) ou fica onde você deixar. Tocar num bloco, numa seleção ou numa edição nunca a move, no Tracker ou no piano roll. Nomes perto da borda continuam por baixo do lado que se dissolve em vez de quebrar numa coluna de letras.
- **A coluna de um canal é toda dos seus blocos** (0.85): a faixa estreita de volume à direita saiu. O volume de um canal é automatizado como qualquer outra coisa: + Automação → Mix → Volume, na sua própria linha.
- **Adicionar depois / Adicionar antes** (0.85): o menu de um canal (segure o cabeçalho, ou o ≡ da sua tela) adiciona um canal vazio logo depois dele (à direita, ou abaixo na horizontal) ou logo antes.
- **Opções de uma nota** (0.85): Copiar, Excluir, Encaixar, Mais… aparecem quando uma nota é segurada, ou para um grupo de duas ou mais notas — não quando uma nota é desenhada ou tocada. Elas flutuam longe do anel de alongamento e do ponto de duração do grupo.
- **Marcar blocos** (0.84): segure na grade do Tracker e mova o dedo: os blocos por onde ele passa são marcados juntos (um bloco já selecionado entra no grupo) e uma caixa clara os envolve. Arrastar em qualquer ponto dessa caixa move todos, no tempo e entre canais (blocos de automação ficam na sua linha). Suas pílulas (0.86): **Copiar** (como estão posicionados), **Excluir**, **Pronto**; o menu rápido de um lugar vazio passa a ter **Colar**: o primeiro bloco ali, o canal mais baixo naquele, os outros onde estavam. Um toque num lugar vazio os solta; um toque num bloco seleciona só ele. Segurado parado e solto, um bloco ainda abre seu menu, e um lugar vazio, seu menu rápido.
- **Desenhar enquanto toca** (0.84): enquanto a música toca, notas desenhadas ou movidas no piano roll ficam em silêncio (soam quando a agulha chega nelas); parado, uma nota-guia soa por vez enquanto uma nota é arrastada para cima ou para baixo. **↺ Loop** volta assim que o último bloco termina; se começar no silêncio depois dele, esse silêncio é tocado uma vez antes.
- **Canais do Sapphire** começam vazios. Toque no cabeçalho de um canal no Tracker para abrir sua tela e use **+ Adicionar** para incluir módulos: instrumentos (Kadavra Console, oscilador, sintetizador FM, corda dedilhada, sampler, SoundFont, bateria eletrônica, patch modular), o arpejador, efeitos. Cada módulo entra no som na sua posição, de cima para baixo, e nada é substituído: um efeito age sobre o que vem antes dele, então em oscilador → Wagner → oscilador o segundo oscilador sai sem efeito. Arraste uma caixa para reordenar; o ≡ dela copia (cole em qualquer canal com + Adicionar), duplica ou remove.
- **Kadavra Console** (0.63): + Adicionar → Kadavra Console — o banco de sons do próprio app, redondo e suave, nos 32 kHz de um console: os 128 instrumentos General MIDI por família (piano, percussão cromática, órgão, violão e guitarra, baixo, cordas, conjunto, metais, palhetas, flautas, synth lead, pads e efeitos, étnicos, percussivos, efeitos sonoros), as vozes Kadavra (Upright Piano, Glossy EP, Aqua Vibes, Bossa Nylon, Bossa Upright, Spiccato Strings, Breathy Flute, Aero Pad, Sky Choir, Glass Bell, Bubbles, Water Kalimba, Sparkle, Console Chirp) e três kits no mapa de bateria General MIDI (Console; Bossa, com vassourinhas, aro e surdo; Aero, com gotas d'água e vidro). Ele toca como um módulo SoundFont (envelope, timbre, nível). Também aparece na lista de SoundFonts do banco. Créditos: piano, Salamander Grand Piano V3 de Alexander Holm (CC-BY 3.0); cordas, metais, madeiras e piano de armário, VSCO 2 Community Edition da Versilian Studios (CC0); teclados de percussão, harpa, cravo, sax, kalimba e percussão, VCSL (CC0); o resto é sintetizado pelo Kadavra.
- **Console Bank 2** (0.82): os instrumentos respondem ao toque. O piano tem quatro dinâmicas gravadas, os instrumentos percutidos e dedilhados um ataque mais suave e escuro, as gravações suas tomadas suaves e fortes: toque de leve e o som muda, não só o volume. Cordas, metais e madeiras agora são gravações. O telefone toca enquanto a tecla é segurada; o antigo é o Console Chirp. Na velocidade máxima, todos os outros instrumentos soam como antes, e músicas feitas com o primeiro banco continuam com ele.
- **Canais de automação** (0.64): no Tracker, + Automação (um toque num lugar vazio) adiciona um canal de automação ao lado do canal, da largura de um canal, para um dos seus parâmetros; o cabeçalho diz AUTO e o que ele move, e uma linha translúcida marca o valor padrão do parâmetro. Seus blocos mostram a curva; Editar a abre para desenhar: com **✎ Desenhar** ligado, um dedo passando cria a curva, ponto ligado a ponto por retas (um zigue-zague que segue o dedo, nunca degraus; o que ele cobre é substituído), dois dedos movem e dão zoom; **✋ Mover** rola com um dedo como antes. Um toque adiciona um ponto, arrastar move um, segurar muda sua forma (degrau, reta, curvas); o valor padrão aparece como uma linha translúcida atravessando. Desde a 0.83, um ajuste automatizado de delay ou reverb é calculado ao lado da reprodução, não dentro dela, então uma linha em movimento não corre risco de estalo; uma renderização ainda o aplica no lugar, sempre igual.
- **O Tracker na horizontal** (0.66; em Geral desde a 1.2.0): Geral (a ⚙ na barra) → TRACKER **⇅ Vertical** / **⇆ Horizontal** — o tempo da esquerda para a direita, os canais em linhas, seus cabeçalhos à esquerda, números de compasso em cima, canais de automação como linhas abaixo do seu canal; notas e curvas sobem. Tudo funciona igual, só que girado; a escolha fica guardada.
- **Som de abertura** (0.67–0.75): quando o app abre, depois de carregar, o som do Kadavra toca e o logo ganha vida em menos de um segundo — seus pontos gordinhos e brilhantes chegam de todos os lados na batida do som, cada um vivo por conta própria, giram em volta do canto superior esquerdo cada vez mais rápido e depois se juntam no logo com um leve recuo, o brilho se apagando, onde o logo nasce; a tela de trás sai de um desfoque. O tempo é marcado pelo próprio som (não por quando a tela gira). O botão **Som de abertura** do Manual o desliga ou liga. Os pontos do logo são levemente perolados, sem sombra (0.74).
- **O banco de sons**: SoundFonts e samples que você importa ficam no app para todas as músicas (+ Adicionar → SoundFont ou Sampler os lista, com Importar). Um módulo SoundFont mostra seu preset em destaque (‹ ›, Presets… com busca) e tem seu próprio envelope, timbre e nível; "Manter no banco" guarda um módulo com seus ajustes. Uma música copia o que usa.
- **Outros formatos de instrumento** (0.61): Importar… na lista de SoundFonts aceita um .sf2, um **.sf3** (com os samples comprimidos decodificados) ou um **.zip** (ou .dslibrary) de instrumentos **SFZ** ou **DecentSampler** com seus samples — cada um vira um preset de um SoundFont no banco: zonas de tecla e velocidade, notas-raiz, afinação, volume, pan, loops e o envelope de volume são mantidos (não filtros, modulação, gatilhos de release nem keyswitches; de round robins, o primeiro).
- **O sampler**: + Adicionar → Sampler pega um sample do banco, qualquer arquivo de áudio (WAV, MP3, FLAC, OGG…) ou uma faixa no cursor. Em SAMPLE, arraste S e E para guardar um trecho, L para fazer loop; Normalizar, Detectar nota (ROOT afinado), Inverter, fades, Fatias (nos transientes ou iguais, uma por tecla), uma vez ou enquanto segura, com a própria altura ou a das teclas.
- **A bateria eletrônica**: + Adicionar → Bateria eletrônica. PADS: 16 pads (toque num para ouvir e editar), cada um uma batida sintetizada (bumbo, caixa, palma, chimbais, tons, aro, cowbell, prato, clave, zap, ruído, gota d'água, chocalho) ou um sample (banco, uma faixa, qualquer arquivo de áudio), com afinação, decaimento, nível e pan; PAD: timbre, estalo, drive, grupo de corte (o chimbal fechado corta o aberto), inverter, início e fim de um sample; KIT: Boom, Punch, Synthwave, Bossa (bumbo de feltro, aro, vassourinha, chocalho, surdo, agogô, triângulo, pandeiro; um pouco de swing), Aero (bumbo redondo, estalo, gotas d'água, bolha, vidro, sino, brilho), Crushed, Lo-fi, Trap, Techno. PASSOS: uma grade dos pads sobre o bloco do canal (+ 1 compasso cria um): toque num passo para ligar ou desligar, segure para editar — velocidade, chance, ratchet (a batida repetida dentro do passo, com altura e velocidade variando), grade (1/8, 1/16, 1/32, tercinas), swing, preencher um pad (todo passo, contratempos, tempos…). Os passos são notas comuns: o Tracker e o piano roll também os mostram. Um passo pode tocar seu pad **ao contrário** (REVERSE; as teclas uma oitava e uma terça acima dos pads, 52–67, os tocam ao contrário).
- **Breaks**: KIT → Fatiar um break… — um loop (do banco, de uma faixa no cursor ou de qualquer arquivo de áudio) cortado nas batidas ou em 8 ou 16 fatias iguais nos pads (uma corta a outra), afinado para durar 1, 2 ou 4 compassos no tempo da música, e sua própria ordem escrita num novo bloco, pronto para ser rearranjado, repetido e invertido.
- **Stutter** (+ Adicionar → Breaks e sujeira): um beat repeat — a cada tempo, 2 tempos, compasso…, a partir de ONDE e POR QUANTO TEMPO, uma fatia da GRADE (1/4 a 1/64, tercinas) é capturada e repetida, cada repetição com mais FADE e PITCH, ao contrário se pedido, com uma CHANCE decidida sempre do mesmo jeito. **Crusher**: drive numa forma (suave, dura, dobra, retificação), taxa de amostragem, bits, timbre, saída. Os dois funcionam também em faixas, buses e no master, no tempo da música.
- **Synthwave** (0.62): + Adicionar → **Sintetizador FM** (dois operadores: RATIO, DEPTH, DEPTH DECAY, DEPTH HOLD, FEEDBACK — pianos elétricos, sinos, baixos), osciladores com até 7 vozes em uníssono (um supersaw); efeitos **Chorus** (modos I, II, I+II ou livre) e **Pump** (o nível abaixa a cada tempo, 1/8, 1/2 ou compasso e volta por uma curva: o "bombeamento" de sidechain no tempo da música).
- **Módulos mais profundos, sem presets** (0.65): sons são construídos, não escolhidos — + Adicionar oferece só módulos. **Corda dedilhada** (Karplus–Strong): BRIGHTNESS (de feltro a palheta), RING (segundos até sumir no dó central; notas graves soam mais), POSITION (perto do cavalete, fino; no meio, redondo); com o envelope, filtro, LFOs e modulação de qualquer módulo — violões, harpas, kotos, baixos, sinos dedilhados. Todo módulo de oscilador, FM e corda tem um modo de filtro **FORMANT** (três ressonâncias de vogal: o controle de corte vira VOWEL, u o a e i, e se move com o envelope do filtro, LFOs e modulação — baixos que falam, coros, varreduras de vogal) e **DRIVE** (saturação depois do filtro).
- **Tudo à vista** (1.17.0): todas as páginas e grupos de um módulo aparecem (sem Mostrar mais); envelopes e LFOs são desenhados como soam, cada um ao lado dos seus controles, com o tempo de cada estágio escrito embaixo.
- **Mais estável no celular** (1.16.4): as threads de áudio dizem ao Android quanto tempo cada bloco pode levar, para que o sistema as mantenha rápidas o bastante (Android 12 ou mais novo); o diagnóstico mostra se ele fez isso e que tipo de build mediu.
- **Organismo** (1.16.3): uma fonte de modulação que sente o que ouve como o Biology do Lambda — energia, brilho ou atividade — frente ao que ouviu há pouco, para seguir a mixagem; MOOD define o quão devagar, e ele respira um pouco por conta própria.
- **Uma imagem como partitura** (1.16.2): toque num lugar vazio de um canal → Picture… → Steps (células acesas como passos em semicolcheias de uma escala maior, os graves embaixo) ou Chords (as cores como um acorde por compasso): um novo bloco de notas, para tocar com qualquer instrumento e editar como qualquer outro.
- **Takes** (1.16.1): o TAKE da página da música dá outra execução da mesma música — as chances das notas, os arpejos e o acaso de cada modulador sorteados de novo; voltar a 0 é a música como foi feita.
- **Gravar (Bake)** (1.16.0): na aba MOD de um efeito, Bake escreve o que move um controle numa linha de automação ao longo da música toda — os mesmos valores que a modulação dá tocando — e tira a modulação, para que se possa desenhar à mão; só se grava o que não precisa de som. Todo controle que uma modulação move agora também pode ser automatizado.
- **Pronto antes de tocar** (1.15.1): alguns segundos depois de o app abrir, cada efeito e instrumento é tocado uma vez em silêncio, em cópias, para que o celular já tenha compilado o código deles quando você os usar — sem engasgo na primeira vez; o benchmark mostra o bloco mais lento de cada caso depois do primeiro segundo.
- **Pressão e timbre por nota** (1.15.0): duas fontes de rota do sintetizador de camadas, de cada nota — pressão (MPE, aftertouch) e timbre (CC 74 do MPE, deslizando pela tecla) — para que apertar ou deslizar mova só o filtro, o nível ou a forma daquela nota.
- **Distorção e sintetizador modular mais rápidos** (1.14.1): a distorção com sobreamostragem, as alturas dos instrumentos e o filtro modulado do CINDY usam muito menos processador — o mesmo som, amostra por amostra.
- **Instrumentos mais rápidos** (1.14.0): cada fonte do sintetizador de camadas roda como a sua própria rotina compilada — o mesmo som, uma fração do processador; o benchmark em Settings → Diagnostics agora mede também os efeitos e instrumentos adicionados desde a 1.7.
- **Velazquez como instrumento** (1.13.5): + Add → Velazquez lê uma imagem para uma wavetable — cada faixa vertical um ciclo, a sua luz numa altura o harmônico dali (graves embaixo), uma faixa preta em silêncio — e a toca da esquerda para a direita e de volta sob as teclas; no editor de wavetable, Picture… preenche os quadros de uma tabela do mesmo jeito.
- **Guglielmo como instrumento** (1.13.4): + Add → Guglielmo toca o seu ruído e drone pelas teclas — cada nota com o seu próprio banco ressonante nos seus parciais (MODES, RESONANCE, STRETCH, COLOR) e a sua própria parede de osciladores desafinados (WALL, SPREAD), o seu próprio caos entortando o banco (CHAOS, SPEED); o movimento SHAPE move a ressonância.
- **Mouton como insert** (1.13.3): o esticamento do Mouton olha muito à frente e não roda ao vivo; + Add → Mouton é a sua forma ao vivo — FREEZE segura cada banda do que entra (o nível e a própria altura) sem fim, SMEAR deixa as bandas arrastarem e crescerem, SCATTER desfaz as fases no som esticado do modo Extreme, WIDTH separa os dois lados, WINDOW troca nitidez no tempo por nitidez na altura, BLEND mistura com o canal.
- **Safo como insert** (1.13.2): + Add → Safo coloca uma nuvem granular em qualquer canal — grãos dos últimos 4 s que entraram, recuados por BACK, espalhados por SPRAY, afinados por PITCH ± SPREAD, alguns ao contrário (REVERSE), com pan ao acaso; FEEDBACK faz grãos de grãos, FREEZE segura os últimos 4 s, BLEND mistura a nuvem com o canal.
- **Bandas dinâmicas do Charon** (1.13.1): DYNAMIC faz uma banda bell, shelf ou tilt mover o seu ganho com o próprio nível — para baixo para domar o que fica alto (sibilância, ronco), para cima para realçar o que toca — quando a banda passa de THRESH, tudo 12 dB acima.
- **A cor do Wagner** (1.13.0): SHIMMER realimenta a cauda afinada por INTERVAL, então ela sobe enquanto some; GATE corta a cauda um tempo depois que o som cai abaixo de GATE AT; LOW CUT e HIGH CUT moldam só a cauda.
- **Heisenberg espectral** (1.12.3): SPECTRAL atrasa cada faixa de frequências por conta própria. TILT faz os graves ou os agudos voltarem por último (no meio, todos juntos), SCATTER move um pouco ao acaso o tempo de cada faixa; FEEDBACK realimenta cada faixa, FREEZE as segura. Até 2 s.
- **Grãos do Heisenberg** (1.12.2): GRAINS transforma as repetições em grãos do som atrasado — GRAIN SIZE, DENSITY, SPRAY (quão longe do tempo do delay), GRAIN PITCH (com feedback, cada repetição sobe de novo) e REVERSE (a chance de um grão tocar de trás para frente). Com FREEZE, os grãos leem o que o delay guarda.
- **Heisenberg multibanda** (1.12.1): MULTIBAND divide a distorção em graves, médios e agudos em SPLIT LOW e SPLIT HIGH, cada banda com seu drive (DRIVE LOW, DRIVE MID, DRIVE HIGH): um médio sujo sobre um grave limpo, ou um grave crocante sob agudos claros.
- **O laço do Heisenberg** (1.12.0): FREQ SHIFT move cada repetição alguns Hz (não semitons), então as repetições sobem ou descem em espiral e ficam metálicas; DIFFUSION as espalha, de ecos limpos a um véu; com mais de um tap, PATTERN os põe por igual, acelerando, arrastando ou com swing.
- **Guias de onda: palheta soprada e corda friccionada** (1.11.4): modelos físicos que soam enquanto a tecla está pressionada — um tubo soprado por uma palheta (como um clarinete) ou uma corda friccionada por arco. BREATH ou BOW WEIGHT (o movimento SHAPE o move), NOISE (sopro ou breu), TONE (o brilho com que as pontas refletem) e, na corda, POSITION (mais perto do cavalete é mais brilhante). Eles tocam afinados por todo o teclado.
- **Modal** (1.11.3): um corpo percutido ressoando em seus próprios modos. BODY: barra, marimba, sino, placa, tambor, vidro ou corda. RING define quanto tempo ele ressoa, DAMPING quanto antes os modos mais altos morrem (o movimento SHAPE o move), HARDNESS a baqueta (de feltro a metal; golpes mais fortes são mais brilhantes), POSITION onde ele é golpeado (o meio deixa de fora os modos que têm um nó ali). Um segundo golpe se soma ao que ainda ressoa.
- **FM 4 operadores** (1.11.2): quatro operadores senoidais ligados por um de oito algoritmos (ALGORITHM mostra como), o operador 4 realimentando a si mesmo (FEEDBACK). OPERATOR passa por eles; cada um tem RATIO, LEVEL (o volume de uma portadora, a profundidade de um modulador), DETUNE e envelope (ATTACK, DECAY, SUSTAIN). O movimento SHAPE move todas as profundidades juntas. As notas agudas ficam limpas: o que passaria do topo do espectro fica de fora.
- **Aditiva** (1.11.1): um instrumento ou camada de até 32 parciais senoidais. TILT define a rapidez com que seus níveis caem (0 todos iguais, 1 uma serra, 2 um triângulo; o movimento SHAPE o move), ODD / EVEN mantém os ímpares ou os pares, STRETCH os espaça mais conforme sobem (sinos, pianos), HIGHS FADE faz os mais altos morrerem primeiro. O volume fica o mesmo quando a inclinação muda, e nada passa do que a altura permite.
- **Distorção de fase e dobrador de onda** (1.11.0): mais duas fontes de síntese, como instrumentos ou camadas. **A distorção de fase** dobra a fase de um cosseno em uma serra, um pulso ou um pico ressonante (WAVE), até onde SHAPE mandar; **o dobrador de onda** dobra um seno sobre si mesmo (FOLD), fora do centro com SYMMETRY. O movimento SHAPE move qualquer um dos dois (o envelope dele dá o ataque brilhante). Ambos mantêm os harmônicos abaixo do que a altura permite, então as notas agudas ficam limpas.
- **Fonte Curve** (1.10.3): uma curva lida de uma imagem (coluna a coluna) ou de um vídeo (quadro a quadro) move qualquer controle. Escolha o que ela lê — brilho, movimento, saturação, matiz, vermelho, verde, azul, detalhe ou altura (onde a luz fica) — e a sua faixa: como medido, ou esticada para preencher; a profundidade, o deslocamento e a curva da rota a mapeiam no controle. Ela toca uma vez por ciclo: de início no próprio comprimento do vídeo, em qualquer taxa, ou no tempo da música.
- **Instrumento Field** (1.10.2): + Add → Field toca o campo de uma semente como wavetable — ciclos lidos em círculo no campo em momentos do seu tempo — com a posição varrendo devagar, de modo que o campo flui sob as teclas; todos os controles do sintetizador valem. Field… em qualquer camada wavetable tira os quadros do campo de uma nova semente.
- **Fonte Field** (1.10.1): o Field do Lambda move qualquer controle — o campo da semente lido ao longo do seu caminho uma vez por ciclo, livre ou no tempo da música. Seed dá um campo novo, FAMILY o seu tipo (o da própria semente ou um dos seis do Lambda); a mesma semente sempre se move do mesmo jeito.
- **Equação, Caos e Autômato** (1.10.0): mais três fontes para qualquer modulação. **Equação**: uma fórmula que você digita, de t (segundos), p (a sua fase 0..1, livre ou no tempo), b (os tempos da música), x (o nível do que ela ouve, 0..1) e r (um valor aleatório a cada ciclo), com + − × / % ^, parênteses, sin cos tan abs sqrt exp log floor ceil frac tanh sign tri min max pow atan2 step clamp, pi e e; o resultado fica entre −1..1, e uma fórmula que não pode ser lida fica vermelha e não é usada. **Caos**: um caminho que nunca se repete (o sistema de Lorenz); CHAOS define o quão selvagem ele é, e em 0 ele se acalma. **Autômato**: uma fileira de 16 células que cresce por uma regra (0–255) a cada ciclo; as células do meio dão um valor em degraus; Regras lista as regras que continuam crescendo.
- **MPE, pitch bend e aftertouch** (1.9.2): a roda de pitch de um teclado MIDI (±2 semitons) e o aftertouch chegam ao sintetizador que as teclas tocam; de um controlador MPE, cada nota tem o seu próprio bend (48 semitons) e a sua pressão (apertar mais a faz crescer).
- **Duofônico e parafônico** (1.9.1): VOZ → MODO de um oscilador oferece *duofônico* (duas vozes; uma nota tomada por uma terceira volta quando essa tecla é solta) e *parafônico* (uma nota tocada enquanto outras estão seguras entra no envelope delas onde ele está, sem ataque próprio).
- **O sintetizador ouve os moduladores do canal** (1.9.0): na seção MOD de um oscilador, a fonte de uma rota pode ser *modulador 1* a *modulador 4* — a caixa Moduladores do canal. Um LFO do canal dá a todas as vozes o mesmo vibrato ou a mesma varredura de filtro; o nível ou os ataques de outro canal podem fechar um filtro a cada batida.
- **Os moduladores do master; anéis** (1.8.2): o master também tem + Adicionar → *Modulador* — compartilhado pelos seus efeitos ("LFO 1 · master") e baixando o seu VOLUME, ouvindo a mixagem inteira ou um canal. Enquanto a música toca, cada controle movido (∿) mostra um anel no seu slider: onde a modulação o tem agora.
- **Os moduladores de um canal** (1.8.1): + Adicionar → *Modulador* dá ao canal uma caixa **Moduladores**. Cada modulador (um LFO, Aleatório, Deriva, ou o Nível, os Transientes ou o Brilho de um som) pode baixar o **VOLUME** do canal (um tremolo, um duck) e mover o seu **PAN**; os efeitos do canal o encontram primeiro em *+ Modulação* da aba MOD. ("LFO 1 · canal"), então um modulador pode mover vários controles juntos.
- **Modulação entre canais** (1.8.0): uma fonte Nível, Transientes ou Brilho na aba MOD. tem *Ouve* — o próprio som, ou o de outro canal: o nível, os ataques ou o brilho de um canal movem o efeito de outro. O Charon (FREQ, REFORÇO e Q de cada banda, e a SAÍDA) e o Wagner (RT60, AMORT., DIFUSÃO, MOD., LARGURA, MIX, INICIAL) também podem ser movidos; um controle movido mostra ∿.
- **Modulação** (1.7.0): a aba **MOD.** de um efeito (Heisenberg, Chorus, Crusher, Delay de fita, Pump). *+ Modulação* pergunta o que move — um LFO, Aleatório, Deriva, ou o Nível, os Transientes ou o Brilho do som que entra — e qual controle; PROFUNDIDADE define quanto (negativa: no sentido contrário). Um LFO, Aleatório ou Deriva corre na sua TAXA ou, com SYNC, no tempo da música. Várias modulações num mesmo controle se somam; Remover devolve o controle ao seu valor.
- **A visualização e a agulha** (1.6.1): o Tracker e o piano roll ficam onde você os deixa, mesmo durante a reprodução. Para manter a agulha à vista enquanto toca, ative ⚙ → Tracker → *Tracker: seguir a agulha* ou *Piano roll: seguir a agulha* (ou a tecla **Seguir** do piano roll); cada escolha é lembrada.
- **Direitos e o Tracker** (1.6.0): ⚙ → **Sobre** mostra © 2026 Numinal (todos os direitos reservados) e as fontes e sons de terceiros com as suas licenças. O Tracker do Sapphire corre **da esquerda para a direita** por padrão (⚙ → Tracker → Direção: ⇆ Esq./Dir. primeiro, ⇅ Cima/Baixo).
- **O ID do app** (1.5.9): com.kadavra — num celular com um Kadavra anterior, ele se instala como um app novo; exporte os seus projetos do antigo e importe-os aqui.
- **Tudo traduzido** (1.5.8): o que faz cada módulo que dá para adicionar, as mensagens e os passos do histórico, em todos os idiomas; os números de dB ao lado da onda alinhados.
- **Android 16** (1.5.7): o Kadavra agora tem como alvo o Android 16, como o Google Play pede; nada muda no uso.
- **Temas e toque** (1.5.6): ⚙ → Tela → **Tema** — Kadavra, Negativo, Branco, Celeste, Dorfic (os três últimos mantêm as cores das bolinhas e dos medidores); todo toque acende a tecla em que encosta; **Animações** desligadas: tudo muda na hora.
- **Tela** (1.5.5): ⚙ → Tela → **Rotação** (Automático: gira com o celular; Vertical; Horizontal) e **Tema** (Preto, Cinza-escuro, Claro). ⚙ → **Área segura**: espaço livre em cima, embaixo e nas laterais, o furo da câmera, o **Tamanho** do app inteiro e os seus **Cantos**, mais retos ou mais arredondados.
- **Onze idiomas** (1.5.4): ⚙ → Idioma — English, Português, Español, Français, Русский, 中文, 日本語, 한국어, हिन्दी, বাংলা, العربية, اردو. A tela inteira e este manual mudam junto. Nos mixers, os canais somem suavemente sob a fileira de cima.
- **A engrenagem por páginas** (1.5.3): primeiro os ajustes do próprio estúdio, depois Tela, Idioma (English, Português, Español, 日本語), Som e Diagnóstico. Um botão com vários valores abre uma pequena lista com eles.
- **Reprodução estável** (1.5.2): a saída começa com o buffer de que este celular precisa e o guarda, para que tocar e retomar não estalem; o limitador do master abaixa os picos antes que cheguem, então nada distorce; os medidores caem a zero ao parar. Se o celular ainda estala: engrenagem → **Saída estável**.
- **De ponta a ponta** (1.5.1): na horizontal a janela ocupa a tela inteira e suas fileiras de botões nunca deslizam (numa tela estreita são desenhadas um pouco menores). No Kadavra e no Lambda cada lugar tem seu próprio tempo e não existe M. No canal do Sapphire o teclado aparece enquanto um instrumento ou o arpejador está aberto.
- **A janela arrumada** (1.5.0): na horizontal o status fica ao lado do logo e o mixer ocupa toda a altura à direita. O Importar do Kadavra vira Ejetar quando a faixa já tem seu áudio. No Sapphire, um canal abre com uma linha compacta (menu, nome, seu osciloscópio, fechar) — volume e pan ficam no mixer; a linha do master fica no topo do mixer. Com o Tracker da esquerda para a direita, o botão da grade fica no canto. O master tem um limitador: mixes altos são abaixados em vez de distorcer.
- **A janela horizontal** (1.4.0): na horizontal o app é uma janela só — o mixer de lado à direita, o teclado de um canal embaixo; ⚙ → Ilhas para as colunas antigas. ⚙ → Idioma: Português, Español. Slides: o ponto é onde o glide chega (para o lado e para cima ou baixo); dois dedos para o lado: o ataque do vibrato.
- **Slides** (1.3.0): no piano roll, Slide numa nota e depois ∿ para moldá-lo — arraste-o, arraste seu ponto, faça pinça para o vibrato; segure uma segunda nota para conectar. Dois toques rápidos excluem uma nota (Geral → NOTAS). Tela cheia: ⚙ → Barra de status.
- **Um módulo por vez** (1.2.0): num canal do Sapphire, toque no nome de um módulo para abri-lo sobre o estúdio inteiro; o ˅ no cabeçalho dele (1.3.0) traz o resto de volta. O LFO 1 fica em ENVELOPE, o LFO 2 em FILTER, cada desenho ao lado dos seus controles (1.17): os estágios de um envelope tão largos quanto seus tempos pedem, numa escala comprimida para que um curto ainda apareça, cada tempo escrito embaixo, o sustain tracejado (dura enquanto a tecla estiver pressionada). Toque numa nota para ver seus botões; segure num espaço vazio para marcar onde colar. A automação desenha com ✎ ligado. **Horizontal** fica na ⚙.
- **Estúdios independentes** (1.1.0): cada estúdio toca e exporta sozinho. **⚙** em todo estúdio: exportar, scrub, ajustes do app e diagnóstico. **Processar** coloca o resultado no lugar; **Prévia** o toca. **O que fazer** fica atrás do ?. No Sapphire, o teclado de um canal aberto fica embaixo, no lugar do mixer.
- **Kadavra 1.0** (1.0.0): a primeira versão completa — tudo o que está acima, junto.
- **Efeitos** (0.99.5): **EQ dinâmico** (+ Adicionar → EQ), **Delay de fita** e **Convolver** (+ Adicionar → Espaço), e as salas Studio, Spring e Vast do Wagner. O convolver é o efeito mais pesado: num celular mais lento, mantenha seu LENGTH curto.
- **Mais sons** (0.99.4): doze novos presets de instrumento (‹ › num instrumento em camadas), kits de bateria Lo-fi, Trap e Techno, e VARIATION num SoundFont (cada nota um pouco diferente, para notas repetidas que soam tocadas de verdade).
- **Ferramentas de mixagem** (0.99.3): **Multibanda**, **De-esser** e **Transiente** em + Adicionar → Nível. Um **Compressor** ou **Gate** num canal pode ouvir outro canal: toque em **Chave: própria** na caixa dele para escolher (o bumbo abaixando o baixo). No piano roll, ⋯ → **Mais edições…**: quantizar (total ou pela metade), swing, humanizar, crescendo, velocidades, inverter no tempo, inverter alturas, strum.
- **Teclado e TalkBack** (0.99.2): com o TalkBack, cada tecla do teclado de um canal é anunciada quando o dedo a encontra; um toque duplo a toca.
- **Baixa latência** (0.99.1): o que você toca é ouvido mais cedo — o buffer de saída é o menor que o celular permite. Se a reprodução estalar no seu celular, ligue **Saída estável** (botões do Manual): um buffer maior, um pouco mais de atraso.
- **Músicas como arquivos .kdv** (0.99): Sapphire → **Projetos** guarda cada música como um .kdv em **Documents/Kadavra/Projects** (permita uma vez): pastas, salvar, abrir, renomear, cor, mover, duplicar, excluir; **Importar** músicas ou uma pasta delas; **Exportar** algumas ou todas, com o áudio dentro ou sem. Ao abrir uma, ela encontra seus sons no app, nas suas pastas de samples ou no celular. **Pastas de samples** (Geral → Banco de samples…): quaisquer pastas do celular com sons, quantas quiser.
- **Microfone e loop** (0.98): o ícone de **microfone** ao lado de gravar grava no lugar selecionado; o ícone de **sinal** na barra deixa você ouvir. **Loop** volta ao início quando o último compasso termina.
- **Vídeo do campo** (0.97, Lambda): Exportar… → **Vídeo do campo** cria um MP4 do Campo — o campo se movendo, o ponto que seu som lê e esse som.
- **Console Bank 3** (0.96): o Kadavra Console ganha mais seis famílias próprias — **Experimental**, **Breakcore**, **Hyperpop**, **Dreamcore**, **Era dos consoles**, **Nostalgia** — e os kits **Breakcore**, **Hyperpop**, **Chip** e **Lo-fi**. Músicas feitas antes mantêm o banco com que foram feitas.
- **Folha de exportação, balanço do master** (0.95): o **Exportar…** do Kadavra e do Lambda pergunta O QUÊ, ONDE (o celular, o Sapphire, um banco de samples), INTERVALO e QUALIDADE, e depois **Exportar agora**. Em M, **M PAN** equilibra o mix do estúdio (Sapphire: MASTER PAN no mixer). Geral → **CABEÇALHOS DOS CANAIS**: Ganho, Pan, Volume mostrados nos cabeçalhos do Tracker.
- **Wavetable** e **Granular** (0.94): + Adicionar → **Wavetable** — até oito quadros, cada um um ciclo desenhado com o dedo ou pelas barras dos seus harmônicos (aditivo); **POSITION** transforma um no outro (MOD → largura de pulso o move); Forma…, Suavizar, Desenhado ↔ Harmônicos, + Quadro. + Adicionar → **Granular** — um sample em grãos: GRAIN POS (a linha na forma de onda), GRAIN SIZE, DENSITY, SPRAY, SCAN (0 o congela), PITCH RAND, WIDTH; MOD → início do sample move o lugar dos grãos.
- **Field** e **Biology** (0.93, Lambda): o Field transforma uma semente num campo matemático, mostrado no seu painel e ouvido com uma voz **harmônica** ou de **conjunto** — **livre** (desliza pela sua duração) ou **no tempo** (BARS, e um STEP que o lê e o toca na grade). O Biology cultiva um organismo sonoro sobre a faixa selecionada: grãos, criaturas ressonantes e ecos que a escutam, de uma força AT START a uma AT END ao longo de uma CURVE.
- **Projetos** (0.92): as músicas do Sapphire vivem em pastas no celular (Kadavra/Projects): **Salvar** (na sua pasta; também se salva sozinha alguns segundos depois de cada mudança), **Salvar como nova…**, **Abrir**, **Renomear** (a pasta também), **Cor**, **+ Nova música**. Clipes de áudio podem ter até vinte minutos: acima de dois, são lidos do armazenamento enquanto tocam.
- **O mixer do Sapphire** (0.91): até 64 canais embaixo enquanto o Sapphire está aberto — cada um aceso com seu nível, **M** e **S**; sete por vez, os outros deslizando por baixo do master. Segure uma faixa: **Silenciar tudo** ou **Redefinir**. A coluna da direita é o volume do canal selecionado (ou do master, com M escolhido); **Ganho · Pan · Volume** abre seus controles deslizantes. Os estúdios são trocados pelos botões abaixo do cabeçalho (KADAVRA, SAPPHIRE, LAMBDA).
- **Três estúdios** (0.90): o cabeçalho é fixo — Kadavra, Sapphire, Lambda — e um toque abre um deles onde foi deixado. Cada um tem seus sete lugares: os **1–7** do mixer (um toque abre um lugar; os vazios são mais escuros) e **M**, o mix do estúdio com seu próprio master. O **Exportar…** do Kadavra e do Lambda envia este áudio, o mix ou todos os áudios para o celular, para o Sapphire (um novo canal de áudio) ou para um banco de samples. O Sapphire guarda os projetos.
- **Geral** (0.89): a ⚙ junto ao Tracker — tempo da música, compasso, linhas por tempo e escala; **Exportar…** (o mix da música, cada canal ou MIDI; os compassos; para uma pasta do celular, para o Kadavra ou para um banco de samples; WAV 16, 24 ou 32 bits float), **Importar…**, **Bancos de samples…**. Novos canais vêm do **+** depois do último canal e do **+** na linha depois do selecionado. Um bloco, um grupo ou uma nota arrastados até uma borda levam a visualização junto.
- **Bancos de samples** (0.89): pastas de sons no celular, dentro de uma pasta do Kadavra escolhida uma vez. Cada um tem um nome (o da sua pasta: renomear um renomeia a pasta) e uma cor. O + Áudio de um canal de áudio: **Importar áudio** (direto), **Importar para o banco de samples**, **Importar do banco de samples** (Novo traz um arquivo e o guarda lá).
- **Movimento** (0.88; sua seção saiu na 1.1.0 — os sons mantêm seus movimentos, MOD move parâmetros): a seção **MOTION** de uma camada de oscilador, FM ou corda tem uma aba por parâmetro — VOL, CUT, RES, PITCH, PAN, PW, RESO — cada uma com um **Envelope** (atraso, ataque, hold, decaimento, sustentação, release, quantidade nas unidades do parâmetro) e um **LFO** (forma — senoide, triângulo, dente de serra, quadrada, aleatória, deriva, rampa — velocidade ou tempo, atraso, ataque, quantidade, global: todas as notas num LFO só, ou cada uma com o seu). O gráfico o desenha se movendo; um • marca as abas que se movem. SOURCE → **+ Onda** coloca até mais três ondas sob a camada (forma, intervalo, ajuste fino, nível), todas sob seus envelopes e filtro. FILTER → **RESSONADOR**: um filtro pente afinado na nota (razão, semitons, ressonância, amortecimento). O cabeçalho do som tem **+ Camada** para uma camada com esquema próprio.
- **Canais de áudio**: + Canal → Canal de áudio (ou + Adicionar num canal vazio → Canal de áudio). Seus clipes são áudio, sem notas: **● Gravar** grava o microfone a partir do cursor enquanto a música toca (use fones), ou traga áudio do banco, de uma faixa do Kadavra ou de qualquer arquivo (Importar…); no Tracker, um lugar vazio do canal oferece + Áudio ali. Um clipe se move e muda de tamanho como um bloco. Na tela do canal: GAIN, PITCH, MODE — **fita** (velocidade própria; a altura a muda) ou **warp** (esticado no clipe: segue o tempo e a grade, altura à parte; FIT para 1–16 compassos), LENGTH enquanto dura, START no arquivo, fades, REVERSE, LOOP. Efeitos e automação como em qualquer canal.
- **Ratchets em qualquer nota**: RATCHET, ROLL PITCH e ROLL VELOCITY ficam na página NOTE (e no passo da grade de bateria).
- **O que fazer** (atrás do ?) lista coisas a fazer ("alongar um som", "limpar ruído", "fazer um drone", "compor uma música") e abre o estúdio e o módulo que as fazem.
- **Processar** renderiza o módulo sobre a faixa (ou um trecho) e coloca o resultado no lugar (Desfazer o retira); **Prévia** toca um trecho curto.
- **Importar/Exportar**: WAV, FLAC ou Opus; taxa de amostragem, dither, mono, tags e masterização em **Opções**; toda exportação renderizada é medida e lida de volta.
- **Cada lugar por si**: no Kadavra e no Lambda cada lugar é ouvido e visto no seu próprio tempo (1.5.1: sem M); os medidores ficam em **Medidores**.
- **Privacidade**: o Kadavra não acessa a internet e não coleta nada; projetos e gravações ficam no celular.

## Mouton

Alongamento espectral do tempo: Extreme (nuvens suaves, até 100x) ou Vocoder (ataques preservados, congelamento, espalhamento, altura).

### ALONGAMENTO

O modo, quanto o som fica mais longo e (Extreme) sua janela e semente ou (Vocoder) a altura.

### VOCODER

A análise do vocoder (tamanho de FFT, sobreposição, janela), o espalhamento e o congelamento espectral.

### FATIAS (avançado)

Corta a entrada em fatias e as reordena antes de este módulo processá-la (um pré-estágio).

### Controles

- **ATAQUES**: Vocoder: os ataques são mantidos como estão em vez de serem espalhados pelo alongamento.
- **FATOR**: Em quantas fatias a entrada é cortada antes do processamento (2 a 512); elas são reordenadas ao acaso (com semente).
- **FFT**: Tamanho da análise do Vocoder: maior = altura mais precisa, pads mais suaves; menor = tempo mais nítido. Auto: conforme a taxa.
- **CONGELAR**: Vocoder: segura o som em CONGELAR EM por esse tempo (0 = sem congelamento); o resto toca alongado.
- **CONGELAR EM**: Onde o congelamento espectral segura: 0 = o início, 1 = o fim do material.
- **MODO**: Extreme: Paulstretch (nuvens suaves, qualquer duração). Vocoder: um vocoder de fase que preserva ataques, congelamento, espalhamento e altura.
- **SOBREPOSIÇÃO**: Sobreposição do Vocoder: 8× é mais suave em alongamentos longos, 4× é mais leve.
- **AFINAÇÃO**: Vocoder: muda a altura em semitons mantendo a duração.
- **SEMENTE**: A semente aleatória: a mesma semente com os mesmos ajustes sempre dá o mesmo resultado; mude-a para uma nova variação.
- **FORMA**: Janela do Vocoder: Hann (padrão) ou Blackman-Harris (separa melhor parciais próximos).
- **FATIAS**: Liga ou desliga o pré-estágio de fatias. Desligado: o módulo processa a entrada como ela é.
- **ESPALHAMENTO**: Vocoder: espalha o espectro no tempo; mais alto = mais lavado, fantasmagórico.
- **ALONGAMENTO**: Fator de duração, de 1x a 100x. 8x transforma 10 s em 80 s. A altura não muda; os ataques se dissolvem em textura.
- **VARIAÇÃO**: Quanto as durações das fatias diferem: 0 = fatias iguais, 1 = durações variam até ±90%.
- **JANELA**: Janela de análise, de 0,05 a 1 s. Janelas curtas mantêm mais ritmo mas soam granuladas; janelas longas dão drones suaves e borrados.

## Safo

Síntese granular avançada: milhares de grãos minúsculos lidos de uma faixa ou do microfone, offline (Processar) ou ao vivo (Ao vivo).

### GRANULAÇÃO

Os próprios grãos: seu tamanho, quantos por segundo, quão espalhados no tempo, no espaço e na altura.

### FORMA DE ONDA

De onde na fonte os grãos são lidos: a região de loop, sua velocidade de leitura, o modo de leitura e a duração da saída.

### ENV. (avançado)

A forma do envelope de cada grão: como ele entra e sai.

### FX (avançado)

Efeitos depois dos grãos: efeitos Mágica, reverb e congelamento.

### FORMA (avançado)

Cada grão: seu próprio filtro, um nível aleatório, posições encaixadas em pontos, a chance de tocar.

### MOD. (avançado)

Um LFO e um envelope ao longo da duração, cada um movendo posição, altura, tamanho, densidade, pan ou filtro.

### CAMADA

Uma segunda fonte misturada (outra faixa) e os presets do Safo: escolher, salvar, excluir.

### TOCAR

Controles grandes para tocar ao vivo: um pad (na horizontal: onde lê; na vertical: altura) e CONGELAR.

### ENTRADA (avançado)

Ao vivo pelo microfone: qual a duração da janela granulada e quão atrás do áudio mais recente ela termina.

### Controles

- **QUANTIDADE**: Quanto do efeito Mágica é aplicado, de 0 a 1.
- **VOLTAR**: Microfone: quão atrás do áudio mais recente a janela termina, de 0 a 600 s; mais de 1 min atrás exige uma gravação.
- **CHANCE**: A chance de cada grão tocar: menor = texturas mais esparsas e quebradas.
- **DISPERSÃO DO CORTE**: A frequência do filtro de cada grão é movida ao acaso por até esse número de oitavas: uma nuvem cintilante e variada.
- **CORTE**: A frequência do filtro dos grãos.
- **DECAIMENTO**: Fade exponencial ao longo de cada grão: 0 = nenhum, 1 = forte (grãos percussivos).
- **EXCLUIR**: Exclui um dos seus presets.
- **DENSIDADE**: Grãos iniciados por segundo, de 1 a 500 Hz. Valores baixos dão cliques ou notas separadas; valores altos, uma nuvem contínua.
- **DESVIO**: Atraso aleatório no início de cada grão (0 a 1 do tempo entre grãos): 0 = pulso regular, 1 = espalhado.
- **FIM**: Fim da região de loop na fonte (tempo).
- **ENV.**: Envelope interno de cada grão: Hann (suave), triângulo, Gauss (macio e estreito) ou retângulo (bordas duras, cliques).
- **CICLOS DO ENV.**: Quantas vezes o envelope se repete dentro de um grão: mais ciclos = um tremolo dentro do grão.
- **PROF. DO ENV.**: Quanto (e em que direção) o envelope move seu alvo (0 = desligado).
- **FASE DO ENV.**: Onde o envelope do grão começa dentro do seu ciclo (0 a 1).
- **FORMA DO ENV.**: A forma do envelope: subindo, descendo, ou subindo e depois descendo.
- **ENV. PARA**: O que o envelope ao longo de toda a duração move (ao vivo ele se repete).
- **FILTRO**: Cada grão passa pelo seu próprio filtro: passa-baixa (mais escuro), passa-alta (mais fino) ou passa-banda (uma faixa com altura definida).
- **FOCO**: Modo PROB: quanto os grãos se concentram nas partes mais altas (posições sorteadas em proporção a nível^(3 x FOCO)).
- **CONGELAR**: Ao vivo: segura o reverb e o material atuais enquanto toca.
- **CONGELAR EM**: Offline: congela o reverb nesta fração do resultado e depois o deixa soar ('desligado' = nunca).
- **GLISS.**: Deslize de altura ao longo de cada grão, em semitons do início ao fim.
- **GRÃOS**: Padrão rítmico: toca esse número de grãos e depois pula SILÊNCIO grãos.
- **TAM. GRÃO**: Duração de cada grão, de 5 ms a 1 s. Grãos curtos zumbem e borram a altura; grãos longos mantêm a fonte reconhecível.
- **VARIAÇÃO**: Oscilação aleatória e rápida de altura por grão, até ± esse número de semitons.
- **CAMADA**: Uma segunda fonte para Processar/Prévia: outra faixa com áudio, misturada pelo MIX DAS CAMADAS.
- **MIX DAS CAMADAS**: Uma segunda fonte (CAMADA: outra faixa) misturada, com semente própria (Processar/Prévia).
- **AFINAÇÃO DA CAMADA**: A altura da segunda fonte, somada à AFINAÇÃO.
- **DURAÇÃO**: Duração do resultado offline em segundos (Processar e Prévia).
- **PROF. DO LFO**: Quanto o LFO move seu alvo (0 = desligado). Aplicado quando cada grão começa: nunca dá clique.
- **TAXA DO LFO**: A velocidade do LFO.
- **LFO PARA**: O que o LFO move: posição de leitura, altura, tamanho do grão, densidade, pan ou o filtro do grão.
- **ONDA DO LFO**: A onda do LFO: senoide, triângulo ou um nível aleatório por ciclo.
- **LOOP**: Modo nuvem: o que acontece nas bordas do loop: volta ao início, vaivém, ou vaivém com os grãos lidos ao contrário na volta.
- **DISPERSÃO DO NÍVEL**: O nível de cada grão é abaixado ao acaso em até esse tanto: nuvens irregulares e naturais.
- **MÁGICA**: Um efeito nos grãos: chorus, tremolo, alargamento Haas, delay com fase ou vibrato.
- **PANORAMA**: Posição esquerda/direita aleatória por grão: 0 = centralizado, 1 = totalmente espalhado.
- **AFINAÇÃO**: Transposição de cada grão em semitons, por reamostragem.
- **PRESET**: Pontos de partida (nuvem, brilho, chuva, gagueira, pad congelado…) e os presets que você salvou; o loop e a duração ficam.
- **QUANTIZAR**: Posições de leitura encaixadas nesse número de pontos do loop (0 = em qualquer lugar): grãos rítmicos e repetidos.
- **RAMPA**: Inclina o envelope do grão: negativo = ataque rápido e fade longo, positivo = crescimento lento e fim rápido.
- **RESSON.**: A ressonância do filtro dos grãos.
- **REVERB**: Quantidade de reverb na nuvem de grãos, de 0 a 1.
- **INVERTER**: Probabilidade de um grão ser lido ao contrário, de 0 a 1.
- **LEITURA ALEAT.**: Deslocamento aleatório de onde cada grão lê, como fração do loop: 0 = segue o cursor, 1 = em qualquer ponto do loop.
- **S&H**: Sample & hold: valores aleatórios (deslocamento de leitura, pan, altura) só são sorteados de novo a cada N grãos (1 = todo grão).
- **SALVAR**: Salva os ajustes do Safo como um preset desta sessão (novo, ou substituindo um dos seus).
- **SEMENTE**: A semente aleatória: a mesma semente com os mesmos ajustes sempre dá o mesmo resultado; mude-a para uma nova variação.
- **SILÊNCIO**: Padrão rítmico: grãos pulados depois de cada grupo de GRÃOS. 0 = sem pausas.
- **SUAVE**: Filtro passa-baixa na saída (Hz); 'desligado' em 20 kHz. Suaviza nuvens de grãos ásperas ou com cliques.
- **FONTE**: De onde os grãos leem: CLOUD percorre o loop na VELOCIDADE; PROB favorece as partes altas (FOCO); FIELD deriva, movendo leitura e altura (TURB).
- **VELOCIDADE**: Modo nuvem: quão rápido a posição de leitura percorre o loop (1 = velocidade original, 0 = congelado, negativo = ao contrário).
- **ABERTURA**: Deslocamento fixo e aleatório de altura por grão, até ± esse número de semitons (uma nuvem como um acorde).
- **INÍCIO**: Início da região de loop na fonte (tempo).
- **TURB**: Modo FIELD: velocidade e turbulência do ponto que conduz a posição de leitura e a altura.
- **JANELA**: Microfone: duração do áudio que os grãos leem, de 2 a 120 s. Acima de um minuto, precisa de uma gravação em andamento.

## Charon

Equalizador paramétrico: oito bandas (sinos, shelves, filtros de passagem, notch, tilt) desenhadas como uma curva, com analisador, M/S e L/R.

### BANDA

A banda aberta: ligada, tipo, frequência, ganho, Q, inclinação, lado e solo. Arraste seu ponto na curva.

### EQ

O equalizador inteiro: modo estéreo, saída, comparação A/B, presets, o analisador, redefinir.

### FATIAS (avançado)

Corta a entrada em fatias e as reordena antes de este módulo processá-la (um pré-estágio).

### Controles

- **A/B**: Alterna entre dois ajustes, A e B, para compará-los; o que não está sendo ouvido fica guardado.
- **ANALISADOR**: O espectro atrás da curva: a faixa no cursor antes do Charon, depois dele, os dois ou desligado.
- **SINO**: Sino (pico): realça ou atenua uma região em volta da sua frequência.
- **REALCE**: Realce (+) ou corte (−) da banda 1, ±24 dB: sinos, shelves e tilt. Os filtros de passagem e o notch não têm.
- **BP**: Passa-banda: mantém só uma região em volta da sua frequência.
- **COPIAR**: Copia o ajuste que está tocando para o outro (A para B, ou B para A).
- **EXCLUIR**: Exclui um dos seus presets.
- **DYNAMIC**: O ganho da banda 1 segue o próprio nível: o quanto ele se move quando a banda está alta (− abaixa, + realça).
- **FATOR**: Em quantas fatias a entrada é cortada antes do processamento (2 a 512); elas são reordenadas ao acaso (com semente).
- **FREQ.**: Frequência da banda 1, de 20 Hz a 20 kHz: o centro de um sino, notch ou passa-banda; o ponto de virada de um shelf ou filtro de passagem.
- **HI**: Shelf de agudos: realça ou atenua tudo acima da sua frequência.
- **HP**: Passa-alta: remove o que está abaixo da sua frequência (12 a 48 dB por oitava).
- **LO**: Shelf de graves: realça ou atenua tudo abaixo da sua frequência.
- **LP**: Passa-baixa: remove o que está acima da sua frequência (12 a 48 dB por oitava).
- **MODO**: Estéreo: toda banda nos dois canais. Esquerda/Direita: bandas por canal. Mid/Side: bandas no centro (L+R) ou nas laterais (L−R).
- **NOTCH**: Notch: remove uma região estreita (zumbido, um apito, uma ressonância).
- **LIGADO**: Banda 1 ligada ou desligada; desligada, não faz nada (seus ajustes ficam guardados).
- **SAÍDA**: Nível depois das bandas, ±24 dB: para igualar o volume antes e depois (A/B pelo ouvido, não pelo volume).
- **PK**: Sino (pico): realça ou atenua uma região em volta da sua frequência.
- **PRESET**: Pontos de partida (voz, corte de graves, ar, notch de zumbido, M/S…) e os presets que você salvou.
- **Q**: Largura da banda 1, de 0,1 a 18: baixo = largo e suave, alto = estreito (sinos, notch); em filtros de passagem, acima de 0,71 forma um pico ressonante.
- **REDEFINIR**: Todas as bandas voltam ao padrão (plano), modo Estéreo, saída 0 dB.
- **SALVAR**: Salva o ajuste que está tocando como um preset desta sessão (novo, ou substituindo um dos seus).
- **SIDE**: Nos modos Esquerda/Direita ou Mid/Side: a banda 1 age nos dois lados, só na esquerda (ou mid) ou só na direita (ou side).
- **FATIAS**: Liga ou desliga o pré-estágio de fatias. Desligado: o módulo processa a entrada como ela é.
- **INCLINAÇÃO**: A inclinação da banda 1 como passa-alta ou passa-baixa: 12, 24, 36 ou 48 dB por oitava.
- **SOLO**: Ouça uma banda sozinha (sua região como passa-banda, ou o próprio filtro de passagem) para achar o que cortar. Processar ignora isso.
- **THRESH**: O quão alta a banda 1 precisa estar para a dinâmica começar; toda ela 12 dB acima.
- **INCLINAÇÃO**: Tilt: mais brilhante ou mais escuro, girando o espectro inteiro em torno da sua frequência.
- **TIPO**: A forma da banda 1: sino, shelf de graves ou agudos, passa-alta ou passa-baixa, passa-banda, notch ou tilt (inclina o espectro inteiro em torno da sua frequência).
- **VARIAÇÃO**: Quanto as durações das fatias diferem: 0 = fatias iguais, 1 = durações variam até ±90%.

## Wagner

Reverb: salas (sala, hall, plate, câmara, catedral, ambiência) ou convolução com uma resposta ao impulso em WAV.

### ESPAÇO

O modo, a sala, seu decaimento, tamanho, pré-delay, difusão, modulação, largura e mix.

### COR

Reflexões iniciais, decaimento de graves e agudos, amortecimento, ducking, congelamento e inversão.

### IR

Convolução: importe uma resposta ao impulso em WAV, apare, normalize ou inverta.

### FATIAS (avançado)

Corta a entrada em fatias e as reordena antes de este módulo processá-la (um pré-estágio).

### Controles

- **AMORTECIMENTO**: Absorção dos agudos, de 0 a 0,95: mais alto = paredes mais escuras e macias.
- **DIFUSÃO**: Difusão do som inicial, de 0 a 1: baixa = ecos distintos, alta = um véu liso.
- **DUCKING**: Abaixa o reverb enquanto o som seco está alto e o deixa florescer nas pausas: palavras e ataques mais claros.
- **REFL. INICIAIS**: Reflexões iniciais contra o reverb tardio: 0 = só a cauda, 1 = só as primeiras reflexões (proximidade, as paredes da sala).
- **FATOR**: Em quantas fatias a entrada é cortada antes do processamento (2 a 512); elas são reordenadas ao acaso (com semente).
- **CONGELAR**: Segura o reverb como está, sem fim; o que chega depois não entra mais. Um pad a partir de qualquer momento.
- **GATE**: Corta a cauda esse tanto depois que o som cai abaixo do limiar do gate.
- **GATE AT**: O quão baixo o som precisa ficar para o gate começar a contar.
- **HIGH CUT**: Tira os agudos da cauda: um reverb mais escuro, mais distante.
- **DECAIM. AGUDOS**: Quanto tempo os agudos soam em relação ao tempo de decaimento: abaixo de ×1 a cauda escurece enquanto some (acima de 3 kHz), como em salas reais.
- **IMPORTAR**: Escolhe um WAV como resposta ao impulso (copiado para o projeto); o modo passa para Convolução.
- **INTERVAL**: Quanto cada passagem do brilho sobe: uma oitava, uma quinta, ou para baixo.
- **DURAÇÃO DO IR**: Usa só esse tanto da resposta ao impulso (desligado = tudo, até 20 s): uma cauda mais curta.
- **IR INVERTIDO**: Toca a resposta ao impulso ao contrário: o espaço cresce em vez de morrer.
- **INÍCIO DO IR**: Pula o começo da resposta ao impulso (o silêncio antes dela, ou o som direto).
- **LOW CUT**: Tira os graves da cauda: um reverb mais limpo sob o baixo.
- **DECAIM. GRAVES**: Quanto tempo os graves soam em relação ao tempo de decaimento: ×2 = o dobro abaixo de 200 Hz (quente), ×0,5 = metade (seco).
- **MIX**: Equilíbrio entre som seco e processado, de 0 a 1.
- **MOD.**: Modulação lenta das linhas de atraso, de 0 a 1: tira o zumbido metálico e acrescenta um brilho parecido com chorus.
- **MODO**: Algorítmico (as salas) ou Convolução: o som de um espaço ou aparelho real a partir de uma resposta ao impulso em WAV.
- **NORMALIZAR**: Leva a resposta ao impulso a uma energia padrão, para que o volume não dependa de como ela foi gravada.
- **PRÉ-DLY**: Intervalo antes de o reverb começar, de 0 a 250 ms (separa o som seco da sala).
- **INVERTER**: Reverb invertido (só em Processar): a cauda cresce até cada som em vez de vir depois dele.
- **SALA**: A sala: seus atrasos e reflexões iniciais. Escolher uma também define o decaimento, tamanho, pré-delay e o resto que ela sugere.
- **RT60**: Tempo de decaimento: segundos para o reverb cair 60 dB, de 0,1 a 30 s.
- **SHIMMER**: Realimenta a cauda afinada para cima: cada passagem sobe de novo enquanto some.
- **TAMANHO**: Tamanho da sala, de 0,3 a 3: escala as durações dos atrasos (maior = mais espaçoso e com densidade de ecos mais lenta).
- **FATIAS**: Liga ou desliga o pré-estágio de fatias. Desligado: o módulo processa a entrada como ela é.
- **CAUDA**: Tempo extra acrescentado depois da entrada para o reverb terminar de soar, de 0 a 30 s.
- **VARIAÇÃO**: Quanto as durações das fatias diferem: 0 = fatias iguais, 1 = durações variam até ±90%.
- **LARGURA**: Largura estéreo do reverb, de 0 (mono) a 1.

## Heisenberg

Delay e distorção num só: ecos que podem ser filtrados e mudar de altura a cada repetição, mais saturação, dobra de onda e redução de bits.

### DELAY

Os ecos: tempo (livre ou sincronizado ao andamento), feedback por lado, mix, pingue-pongue, taps.

### LOOP

O que acontece a cada repetição: filtros, altura, saturação, oscilação; congelamento; a cauda.

### DIST.

Distorção: forma, drive, mix, nível, o bit crusher e superamostragem 2x/4x.

### FATIAS (avançado)

Corta a entrada em fatias e as reordena antes de este módulo processá-la (um pré-estágio).

### Controles

- **BITS**: Resolução do bit crusher, de 1 a 16 bits (menos = mais áspero).
- **BPM**: O andamento que os delays sincronizados seguem (o da sessão, definido na hora de rodar).
- **DENSITY**: Quantos grãos por segundo.
- **DIFFUSION**: Espalha cada repetição: de ecos limpos a um véu perto de um reverb.
- **DRIVE**: Com que força o sinal é empurrado para a curva, de 0 a 1.
- **DRIVE HIGH**: O quanto a banda aguda é saturada.
- **DRIVE LOW**: O quanto a banda grave é saturada.
- **DRIVE MID**: O quanto a banda média é saturada.
- **FATOR**: Em quantas fatias a entrada é cortada antes do processamento (2 a 512); elas são reordenadas ao acaso (com semente).
- **DRIVE DO FB**: Saturação dentro do loop: cada repetição um pouco mais suja e arredondada.
- **FB AGUDOS**: Filtro passa-alta no loop de eco (20 Hz a 2 kHz, 'desligado' em 20 Hz): cada repetição fica mais fina.
- **FB GRAVES**: Filtro passa-baixa no loop de eco (200 Hz a 20 kHz, 'desligado' em 20 kHz): cada repetição fica mais escura.
- **FEEDBACK**: Quanto de cada eco volta: 0 = um único eco, 0,95 = rastros muito longos.
- **FEEDBACK D**: O feedback do lado direito quando VINCULAR está desligado: repetições que duram mais de um lado.
- **LEVADA**: Com SYNC: normal, pontuado (×1,5) ou tercina (×2/3).
- **CONGELAR**: Segura o que está no delay e repete sem fim; a entrada para de entrar.
- **FREQ SHIFT**: Move cada repetição tantos Hz, não semitons: as repetições sobem ou descem em espiral e ficam metálicas.
- **GRAIN PITCH**: A altura dos grãos, em semitons; com feedback, sobe a cada repetição.
- **GRAIN SIZE**: Quanto dura cada grão.
- **GRAINS**: As repetições em grãos: pedaços curtos do som atrasado, espalhados, afinados, de trás para frente.
- **NÍVEL**: Nível de saída depois da distorção, de -24 a +12 dB.
- **VINCULAR**: Ligado: os dois lados repetem com FEEDBACK. Desligado: o lado direito tem sua própria quantidade (FEEDBACK D).
- **MIX**: Equilíbrio entre seco e ecos, de 0 a 1.
- **PROF. DA MOD.**: Faz o tempo do delay oscilar até esse tanto: repetições como chorus ou fita.
- **TAXA DA MOD.**: A velocidade com que a PROF. DA MOD. faz o tempo oscilar.
- **MULTIBAND**: Distorce os graves, os médios e os agudos separados, cada um com seu drive.
- **ORDEM**: Se a distorção vem antes (pré) ou depois (pós) do delay.
- **PATTERN**: Onde os taps caem: por igual, acelerando cada vez mais juntos, arrastando cada vez mais separados, ou com swing.
- **PING**: Pingue-pongue: os ecos alternam entre esquerda e direita.
- **QUALIDADE**: Roda a distorção a 2× ou 4× a taxa: HARD e FOLD deixam de gerar aliasing áspero. Um pouco mais de CPU.
- **TAXA**: Retenção de amostras do bit crusher, de 1 a 64 (mais alto = taxa de amostragem efetiva menor).
- **REVERSE**: A chance de um grão tocar de trás para frente.
- **SCATTER**: Move um pouco ao acaso o tempo de cada faixa: as repetições cintilam e se espalham.
- **FORMA**: Curva da distorção: clip suave, clip duro, assimétrica, dobra de onda ou redução de bits. Ainda sem superamostragem: duro, dobra e redução geram aliasing.
- **DESLOCAR**: Mudança de altura aplicada de novo a cada repetição, de -12 a +12 semitons (espirais que sobem ou descem).
- **FATIAS**: Liga ou desliga o pré-estágio de fatias. Desligado: o módulo processa a entrada como ela é.
- **SPECTRAL**: Atrasa cada faixa de frequências por conta própria: as repetições se separam em suas cores.
- **SPLIT HIGH**: Onde a banda média termina e a aguda começa.
- **SPLIT LOW**: Onde a banda grave termina e a média começa.
- **SPRAY**: Quão longe do tempo do delay os grãos são tirados.
- **SYNC**: O delay como valor de nota no andamento da sessão (1/4 = um tempo). Livre: TEMPO em ms.
- **CAUDA**: Tempo extra acrescentado depois da entrada para os ecos terminarem de soar, de 0 a 10 s.
- **TAPS**: De 1 a 4 ecos espalhados por igual no tempo, alternando lados, os últimos mais altos: padrões rítmicos.
- **TILT**: Quais faixas voltam por último: os graves para um lado, os agudos para o outro, todas juntas no meio.
- **TEMPO**: Tempo entre ecos, de 1 a 2000 ms.
- **VARIAÇÃO**: Quanto as durações das fatias diferem: 0 = fatias iguais, 1 = durações variam até ±90%.

## Guglielmo

Gerador de ruído e drones (não precisa de áudio): um banco de filtros ressonantes, uma parede de micro-osciladores, caos e feedback.

### BANCO

O banco ressonante: o ruído ressoa nos parciais de uma nota fundamental.

### PAREDE

Uma parede de osciladores levemente desafinados em volta dos harmônicos.

### CAOS (avançado)

Um movimento caótico das alturas (Lorenz, Rössler, Hénon, logístico), passeios aleatórios, um loop de feedback.

### BATIDA

Cordas percutidas, sinos ou barras de metal sobre o drone: o que golpeia, com que frequência, quanto tempo soam.

### SAÍDA

Duração, largura estéreo, nível, fades e semente do resultado.

### Controles

- **BRILHANTE**: Mais brilhante: os parciais agudos duram mais e soam mais alto.
- **CAOS**: Quanto o atrator de Lorenz entorta as alturas, de 0 a 1 (até cerca de ±3 semitons).
- **COR**: Cor desse ruído, de 0 = branco (brilhante) a 1 = marrom (escuro).
- **COR**: A cor do ruído: branco (plano), rosa (−3 dB/oit.), marrom (−6), azul (+3), violeta (+6); Mistura = a mescla de COR como antes.
- **CONTAGEM**: Número de micro-osciladores na parede, de 0 a 128.
- **EXCITADOR**: O que os golpeia: um dedilhado (seco), um sopro de ruído (soprado) ou uma baqueta (macia).
- **FADE**: Fade de entrada e de saída, em segundos.
- **FEEDBACK**: Um loop de feedback cruzado que satura, de 0 a 1: acrescenta uivo e aspereza.
- **BATIDAS**: Mais ou menos quantas batidas por segundo (espaçadas ao acaso).
- **DURAÇÃO**: Duração do resultado em segundos.
- **NÍVEL**: Nível da parede de micro-osciladores, de 0 a 1.
- **MODOS**: Quantos parciais da fundamental ressoam, de 1 a 16.
- **RUÍDO**: Nível do ruído que excita o banco, de 0 a 1.
- **Q**: Ressonância do banco, de 5 a 1000: mais alto = tons mais puros, mais assobiados.
- **TAXA**: Velocidade do movimento caótico, de 0,01 a 10 (1 = velocidade natural).
- **RUÍDO BRUTO**: O ruído colorido direto na saída (não só pelo banco ressonante).
- **VIBRAÇÃO**: Quanto tempo cada batida soa, em segundos (até −60 dB).
- **TÔNICA**: Fundamental do drone, de 20 a 2000 Hz.
- **SEMENTE**: A semente aleatória: a mesma semente com os mesmos ajustes sempre dá o mesmo resultado; mude-a para uma nova variação.
- **ABERTURA**: Desafinação dos osciladores da parede, até esse número de cents (batimento, espessura).
- **ALONGAMENTO**: Inarmonicidade, de 0 a 1: 0 = harmônicos puros, mais alto = parciais alongados, como de sino.
- **BATIDA**: Ressonadores percutidos sobre o drone: uma corda dedilhada, um sino ou uma barra de metal, na TÔNICA e nos seus harmônicos.
- **NÍVEL DA BATIDA**: O nível das batidas.
- **SISTEMA**: O sistema caótico que entorta o banco: Lorenz, Rössler (espirais lentas), Hénon ou o mapa logístico (mais saltitante).
- **PASSEIO**: Cada parcial deriva num passeio aleatório lento (browniano), até ±2 semitons: um drone vivo e instável.
- **LARGURA**: Largura estéreo, de 0 a 1.

## Velazquez

Transforma uma imagem em som (não precisa de áudio). Quatro modos leem luz, cor e contraste como altura, volume, ritmo e espaço.

### IMAGEM

Como a imagem é lida: o modo, a direção, a duração, a resposta à luminosidade e a semente.

### MAPA (avançado)

Qual característica da imagem conduz o volume, o pan, os eventos e o peso da cor; com que detalhe ela é lida.

### GRÃO

Modo GRAIN: a nuvem de grãos moldada pela imagem.

### PASSO

Modo STEP: a imagem como sequenciador de passos.

### HARMONIA

Modo HARMONY: as cores de uma janela que percorre a imagem, tocadas como acorde.

### AFINAÇÃO (avançado)

O eixo da altura: frequência mais grave e mais aguda, linhas, tipo de eixo, tônica e oitavas.

### SOM (avançado)

Largura estéreo, harmônicos, nível e fades.

### Controles

- **EIXO**: LOG: passos musicais iguais entre as linhas. LIN: passos iguais em Hz.
- **BPM**: Andamento dos passos.
- **COR A PARTIR DE**: O que define a duração do grão no GRAIN, a duração da nota no STEP e o peso no HARMONY: a saturação, como antes.
- **DENSIDADE**: Quantidade de grãos por segundo para uma coluna bem iluminada.
- **DESAFINAÇÃO**: Desafinação entre os dois osciladores de cada nota, em cents (um chorus).
- **BORDAS**: Quanto o contraste local (bordas, textura) acrescenta grãos, de 0 a 4.
- **EVENTOS A PARTIR DE**: GRAIN: o que acrescenta grãos além do nível: as bordas, como antes, ou outra característica.
- **FADE**: Fade de entrada e de saída, em segundos.
- **GAMA**: Resposta à luminosidade, de 0,25 a 4: acima de 1 só as partes mais claras soam; abaixo de 1 os meios-tons aparecem.
- **GATE**: Luminosidade que uma célula precisa para tocar uma nota, de 0 a 1.
- **GLIDE**: Com que suavidade o acorde muda, em segundos.
- **GRÃO**: Duração básica do grão (ms); cores vivas fazem grãos mais curtos, cinzas mais longos.
- **AGUDOS**: A altura mais aguda (linha de cima), em Hz.
- **HUMANO**: Deslocamento aleatório no tempo de cada nota, até 10 ms.
- **INVERTER**: O escuro vira som forte e o claro vira silêncio.
- **VARIAÇÃO**: Desafinação aleatória de cada grão, em cents.
- **DURAÇÃO**: Duração do resultado, de 1 a 300 s; a imagem é esticada sobre ela (o STEP repete seu padrão).
- **NÍVEL**: Nível de saída em dB.
- **NÍVEL A PARTIR DE**: Qual característica da imagem gera o volume (e as notas do STEP): a luminosidade, como antes, ou a cor, as bordas…
- **GRAVES**: A altura mais grave (linha de baixo), em Hz.
- **MODO**: SPECTRAL: a imagem como espectrograma. GRAIN: nuvem de grãos. STEP: sequenciador de passos. HARMONY: cores como acorde.
- **OITAVAS**: Extensão do STEP e do HARMONY em oitavas, de 1 a 6.
- **PAN A PARTIR DE**: O que posiciona cada som entre esquerda e direita: o padrão do modo (cor; STEP: altura), luminosidade, temperatura (vermelho−azul)…
- **POR TEMPO**: Passos por tempo: 4 = semicolcheias.
- **RESOLUÇÃO**: Quantas colunas de tempo são lidas da imagem: menos = mais suave e grosseiro; auto = conforme o modo.
- **TÔNICA**: Nota fundamental do STEP e do HARMONY, em Hz.
- **LINHAS**: Em quantas linhas de altura a imagem é dividida, de 4 a 128.
- **ESCALA**: As notas a que as linhas correspondem: cromática, maior, menor, pentatônica ou de tons inteiros.
- **VARREDURA**: Direção de leitura do tempo: da esquerda para a direita, da direita para a esquerda, de cima para baixo ou de baixo para cima.
- **SEMENTE**: A semente aleatória: a mesma semente com os mesmos ajustes sempre dá o mesmo resultado; mude-a para uma nova variação.
- **PASSOS**: Em quantas colunas (passos) a imagem é cortada, de 2 a 64.
- **SWING**: Atrasa cada segundo passo nessa fração de um passo.
- **TIMBRE**: Acrescenta o 2º e o 3º harmônicos às senoides puras, de 0 a 1.
- **VOZES**: Quantas notas do acorde soam ao mesmo tempo, de 1 a 12.
- **LARGURA**: O quanto as cores espalham o som no estéreo, de 0 (mono) a 1.
- **JANELA**: Largura da janela que percorre a imagem, como fração da largura dela.

## Field

O campo matemático de uma semente, ouvido e visto (não precisa de áudio): livre e deslizante, ou no tempo, na grade.

### FIELD

A semente, o tipo de campo, a voz que o lê e o nível.

### TEMPO

Livre (uma duração em segundos) ou no andamento: compassos, passos, andamento e fórmula de compasso.

### Controles

- **COMPASSOS**: No andamento: quantos compassos dura, de 1 a 256.
- **TEMPOS**: No andamento: tempos por compasso, de 1 a 32; 0 = a fórmula de compasso do projeto.
- **BPM**: No andamento: batidas por minuto, de 20 a 400; projeto = o andamento do projeto.
- **FAMÍLIA**: O tipo de campo: o da própria semente, ou fractal, espiral, grade, interferência, caótico, híbrido.
- **DURAÇÃO**: Livre: sua duração, de 1 a 600 s; da semente = a da própria semente (30 a 180 s).
- **NÍVEL**: Nível de saída do resultado, em dB.
- **SEMENTE**: A semente aleatória: a mesma semente com os mesmos ajustes sempre dá o mesmo resultado; mude-a para uma nova variação.
- **PASSO**: No andamento: contínuo, ou lido e tocado a cada semínima, colcheia, tercina de colcheia ou semicolcheia.
- **TEMPO**: Livre: dura a DURAÇÃO e desliza. Andamento: dura os COMPASSOS no andamento e cai na grade.
- **VOZ**: Harmônica: uma voz e seus harmônicos. Conjunto: fundamental, parciais, sub e ruído granulado. Ou a da semente.

## Biology

Cultiva um organismo sonoro sobre a faixa selecionada: grãos, criaturas ressonantes e uma nuvem de ecos que a escutam.

### CRESCIMENTO

Quanto organismo, quanto do original por baixo dele, e a semente.

### PERCURSO

Sua força no início e no fim do áudio, e a curva entre elas.

### Controles

- **NO FIM**: Sua força no fim do áudio, de 0 a 1.
- **NO INÍCIO**: A força do organismo no início do áudio, de 0 a 1.
- **CURVA**: Como ele vai de uma força à outra: abaixo de 1, cedo; acima de 1, tarde.
- **DENSIDADE**: Quanto do organismo cresce: grãos, criaturas e ecos, de 0 a 1.
- **ORIGINAL**: Quanto do áudio original fica por baixo do organismo, de 0 a 1.
- **SEMENTE**: A semente aleatória: a mesma semente com os mesmos ajustes sempre dá o mesmo resultado; mude-a para uma nova variação.

## Slicer

Corta a faixa selecionada em fatias (iguais, nos ataques, nos silêncios, na grade do tempo ou à mão), edita e as rearranja. A faixa não é alterada.

### CORTAR

Onde caem os cortes, as divisões, e como as fatias são reordenadas e invertidas.

### FATIA

Uma fatia por vez (toque nela na onda): nível, mudo, inverter, excluir, repetir; exportar todas as fatias como arquivos.

### UNIÕES

Como as fatias são unidas: crossfade e sua curva, microfades, intervalo e se as fatias silenciosas são mantidas.

### ESPAÇO (avançado)

Silêncios aleatórios entre as fatias, e fatias que se sobrepõem à seguinte e soam juntas.

### VARIAR (avançado)

Altura aleatória (em semitons, mantendo a duração) e velocidade aleatória (mantendo a altura) para algumas fatias.

### Controles

- **LIMPAR**: Remove todas as edições por fatia (nível, mudo, inverter, excluir, repetir).
- **LIMPAR CORTES**: Remove todos os cortes feitos à mão (MANUAL passa a tocar a faixa como uma fatia só).
- **EXCLUIR**: Esta fatia fica de fora do resultado e da exportação.
- **DIVIDIR**: Cada fatia é cortada de novo nesse número de partes iguais (1 = como encontrada): rolls e gagueiras a partir das batidas.
- **EXPORTAR**: Salva cada fatia como um WAV próprio numa pasta que você escolhe, em ordem, com seu nível e inversão; fatias não mexidas ficam exatas.
- **INVERTER**: Esta fatia sempre toca ao contrário (independente do sorteio de INVERTER).
- **INTERVALO**: Silêncio inserido entre as fatias, de 0 a 2000 ms (com intervalo, o crossfade vira fade in/out).
- **GRADE**: GRID: uma fatia por passo no andamento da sessão, desde o início do áudio (compassos ou partes de um tempo).
- **NÍVEL**: O nível desta fatia, de −48 a +12 dB.
- **MICROFADE**: Um fade curto em cada borda de fatia, também nas fatias exportadas: sem cliques nos cortes secos (0 = as amostras exatas).
- **SILÊNCIO MÍN.**: SILENCE: o menor trecho quieto que separa dois sons; pausas menores ficam dentro de uma fatia.
- **MODO**: Onde caem os cortes: fatias iguais, nos ataques, em volta dos silêncios, na grade do andamento ou à mão (toque longo na onda).
- **MUDO**: Esta fatia mantém seu lugar, mas fica em silêncio.
- **ORDEM**: ORIG mantém a ordem, SHUFFLE embaralha (com semente), BACKWARD toca as fatias da última para a primeira.
- **SOBREPOSIÇÃO**: Chance de uma fatia se sobrepor à seguinte: a próxima começa antes desta terminar e as duas soam juntas.
- **DURAÇÃO SOBREP.**: Por quanto tempo as duas fatias soam juntas, de 1 a 4000 ms.
- **LIMITE SOBREP.**: O máximo da fatia mais curta que uma sobreposição pode cobrir, de 5% a 100%, para que fatias curtas não sejam engolidas.
- **AFINAÇÃO**: Chance de uma fatia ser transposta (a duração é mantida).
- **AFINAÇÃO ALTA**: Maior transposição, em semitons (-24 a +24). Cada fatia escolhida recebe um número inteiro de semitons entre o mínimo e o máximo.
- **AFINAÇÃO BAIXA**: Menor transposição, em semitons (-24 a +24).
- **REPETIR**: Esta fatia toca esse número de vezes a mais, uma depois da outra (antes de qualquer reordenação).
- **INVERTER**: Chance de cada fatia tocar ao contrário.
- **SEMENTE**: A semente aleatória: a mesma semente com os mesmos ajustes sempre dá o mesmo resultado; mude-a para uma nova variação.
- **SENS.**: ONSETS: quão pequeno pode ser um ataque e ainda cortar. Baixo = só batidas fortes, alto = qualquer mudança pequena.
- **FORMA**: A curva do crossfade: potência igual (padrão), linear ou curva em S (as duas mantêm o nível do material que continua).
- **DURAÇÃO SILÊNCIO**: Duração desses silêncios, de 1 a 4000 ms.
- **VAR. SILÊNCIO**: Quanto cada silêncio é encurtado ao acaso: 0% = sempre a DURAÇÃO SILÊNCIO, 100% = qualquer valor de 0 até ela.
- **SILÊNCIO**: Chance de um silêncio depois de cada fatia (além do INTERVALO).
- **MUDO**: KEEP mantém todas as fatias; DROP descarta as fatias mais baixas que o LIMIAR.
- **VAR. TAMANHO**: Quanto as durações das fatias diferem: 0% = iguais, 100% = variam até ±90%.
- **FATIA**: A fatia em edição, pelo seu número no corte (ou toque nela na onda).
- **FATIAS**: Em quantas fatias a faixa é cortada, de 2 a 512.
- **VELOCIDADE**: Chance de uma fatia tocar mais rápido ou mais devagar (a altura é mantida).
- **QTD. VELOCIDADE**: Até onde a velocidade pode ir: 50% = 0,5x a 2x, 100% = 0,25x a 4x.
- **TEMPO**: O andamento e a fórmula de compasso da sessão que a GRADE segue (mude nas configurações do projeto).
- **LIMIAR**: Nível abaixo do qual uma fatia conta como silenciosa, em dB RMS.
- **CROSSFADE**: Crossfade de potência igual em cada junção, de 0 a 200 ms (0 = cortes secos).

## Merge

Mescla até sete faixas, fatia por fatia, num som novo: A é a faixa selecionada, B a G são escolhidas aqui. Uma sequência de cortes, nunca uma soma.

### FONTES

A e B, a parte de B, em quantas fatias cada uma é cortada, quantos pedaços; ADICIONAR traz mais faixas.

### MIX

Uma fonte por vez (SRC): seu nível, posição e chance de soar; de C a G também faixa, peso e fatias.

### ORDEM

Como as fontes se alternam, se embaralham e se invertem.

### TRANSIÇÕES

Crossfade e sua curva, intervalo, o envelope de cada pedaço e a duração do resultado.

### Controles

- **A**: Fonte A: a faixa selecionada (selecione outra faixa para trocá-la).
- **ADICIONAR**: Adiciona outra faixa com áudio como fonte (C, D… até sete no total) e a mostra em MIX.
- **B**: Fonte B: toque para passar pelas outras faixas que têm áudio.
- **PARTE DE B**: Parte dos pedaços tirada de B: 0% = só A, 100% = só B.
- **CHANCE**: A chance de cada pedaço desta fonte soar; os outros mantêm seu lugar em silêncio.
- **CHANCE A**: A chance de cada pedaço de A soar; os outros mantêm seu lugar em silêncio (com semente): padrões quebrados e esparsos.
- **CHANCE B**: A chance de cada pedaço de B soar; os outros mantêm seu lugar em silêncio (com semente).
- **PROF. DO ENV.**: O quanto o ENVELOPE afunda: 100% a partir do silêncio, 50% só até a metade.
- **ENVELOPE**: O nível de cada pedaço ao longo da sua duração: plano, crescendo, decaindo ou em arco. Molda cada transição.
- **INTERVALO**: Silêncio entre os pedaços, de 0 a 2000 ms.
- **NÍVEL**: O nível desta fonte no resultado.
- **NÍVEL A**: O nível de A no resultado (só nos pedaços dela).
- **NÍVEL B**: O nível de B no resultado (só nos pedaços dela).
- **PAN**: Onde os pedaços desta fonte ficam entre esquerda e direita (um resultado estéreo).
- **PAN A**: Onde os pedaços de A ficam entre esquerda e direita (um resultado estéreo).
- **PAN B**: Onde os pedaços de B ficam entre esquerda e direita (um resultado estéreo).
- **PADRÃO**: ALT intercala A e B por igual, RANDOM escolhe ao acaso, A>B põe A primeiro, B>A põe B primeiro.
- **PEDAÇOS**: Quantas fatias o resultado tem, de 2 a 1024 (as fontes se repetem se preciso).
- **REMOVER**: Tira esta fonte da mescla (a faixa não é alterada).
- **INVERTER**: Chance de cada pedaço tocar ao contrário.
- **SEMENTE**: A semente aleatória: a mesma semente com os mesmos ajustes sempre dá o mesmo resultado; mude-a para uma nova variação.
- **FORMA**: A curva do crossfade entre os pedaços: potência igual (padrão), linear ou curva em S.
- **EMBARALHAR**: NONE mantém a ordem de cada fonte, EACH embaralha cada fonte separadamente, ALL embaralha todos os pedaços juntos.
- **VAR. TAMANHO**: Quanto as durações das fatias diferem dentro de cada fonte.
- **FATIAS**: Em quantas fatias esta fonte é cortada.
- **FATIAS A**: Em quantas fatias A é cortada, de 2 a 256.
- **FATIAS B**: Em quantas fatias B é cortada, de 2 a 256.
- **FONTE**: Qual fonte o MIX mostra: toque para passar por A, B, C…
- **SYNC**: FREE: PEDAÇOS pedaços. A, LONGEST, SHORTEST: tão longo quanto essa fonte; pedaços são acrescentados até alcançá-la.
- **FAIXA**: A faixa que esta fonte lê: toque para ir à próxima faixa livre com áudio.
- **PESO**: Com que frequência esta fonte é usada, na escala de A (1 − PARTE DE B) e B (PARTE DE B).
- **CROSSFADE**: Crossfade de potência igual em cada junção, de 0 a 200 ms.

## Twilight

Edição precisa e restauração da faixa selecionada. Selecione na linha do tempo (toque longo e arraste); Processar aplica a operação escolhida.

### EDITAR

Seleção, área de transferência, arranjo e colagem, tudo em regiões: exato até a amostra, desfeito na hora.

### NÍVEL

Ganho, normalização, fade in e fade out com suas durações e curvas, envelopes, DC, soft clip, medição.

### DINÂMICA

Gate, expansor, compressor e limitador de true peak sobre a seleção.

### TEMPO

Andamento mantendo a altura, altura mantendo a duração, velocidade de fita, encaixar numa duração, de BPM para BPM.

### RESTAURAR

Redução de ruído, remoção de zumbido, de cliques, de estalos e de clipping, rumble, limpeza de voz e silêncios.

### ANÁLISE

Como a linha do tempo mostra a faixa (onda, espectrograma, espectro), medição e o mapa antes/depois.

### CANAIS (avançado)

Trocar, mono, um lado só, polaridade, balanço, separar em faixas, arquivos mono e estéreo.

### MARCAS (avançado)

Marcadores: adicionar, ir de um a outro, remover; ataques e tempos encontrados no áudio.

### HISTÓRICO (avançado)

Cada passo que pode ser desfeito, do mais recente ao mais antigo: volte a qualquer um deles.

### Controles

- **+ MARCADOR**: Um marcador no cursor.
- **TUDO**: Seleciona a faixa inteira.
- **ANALISAR**: Espectro médio da seleção e sua frequência mais forte (mostrado na visualização Espectro).
- **ATAQUES**: Um marcador em cada ataque encontrado na seleção (ou na faixa).
- **MAPA B/A**: Mostra ou esconde o pequeno mapa antes/depois no canto inferior direito da linha do tempo.
- **VOLTAR**: Volta para antes deste passo (ele e tudo o que veio depois são desfeitos).
- **TEMPOS**: Mede o andamento do áudio, marca os tempos e coloca o andamento em FROM de BPM → BPM.
- **CANAIS**: Canais em que as operações de renderização e a polaridade agem: os dois, só o esquerdo ou só o direito.
- **LIMPAR**: Remove a seleção.
- **LIMPAR ENV.**: Remove os envelopes de volume das regiões que a seleção toca.
- **LIMPAR MARCAS**: Remove todos os marcadores.
- **COPIAR**: Guarda a seleção na área de transferência (nenhum áudio é copiado: as regiões apontam para os mesmos arquivos).
- **RECORTAR**: Mantém só a seleção, da faixa inteira.
- **CORTAR**: Remove a seleção e a guarda na área de transferência.
- **EXCL. MARCA**: Remove o marcador mais próximo do cursor.
- **EXCLUIR**: Remove a seleção; com ripple, o que vem depois fecha o buraco.
- **DUPL.**: Coloca uma cópia da seleção logo depois dela.
- **BORDA ENTRADA**: Leva o início da região mais próxima do cursor até o cursor.
- **BORDA SAÍDA**: Leva o fim da região mais próxima do cursor até o cursor.
- **FIM**: Fim da seleção em segundos: digite, ou ajuste de 10 em 10 ms.
- **ESQUECER**: Esquece o perfil; a redução de ruído passa a estimá-lo pelos trechos mais quietos.
- **INSERIR**: Insere, no início da seleção, um silêncio tão longo quanto ela.
- **UNIR**: Une regiões que continuam uma à outra; as demais são renderizadas num único arquivo.
- **SÓ E**: O lado esquerdo nos dois.
- **APRENDER**: Aprende o perfil do ruído a partir da seleção: selecione uma pausa que tenha só o ruído.
- **DURAÇÃO**: Duração da seleção em segundos (o início fica).
- **LOOP**: Põe os marcadores de loop na seleção e liga o loop.
- **MARCAR**: Um marcador em cada silêncio encontrado com os ajustes de SILÊNCIOS.
- **MARCAR ▶**: Leva o cursor ao próximo marcador.
- **IGUALAR**: O A/B toca o original no volume do resultado (comparação justa), ou como ele é.
- **MEDIR**: Pico, true peak, RMS, DC, loudness (LUFS) e amostras clipadas da seleção.
- **MONO**: Esquerdo e direito em média, nos dois lados.
- **MOVER**: Move a seleção para o cursor.
- **NORMAL**: Canais como foram gravados.
- **COLAR**: Cola no início da seleção ou no cursor; o modo é definido pela operação COLAR (inserir, sobrescrever, mixar).
- **POLARIDADE**: Inverte a polaridade da seleção, nos canais escolhidos em CANAIS.
- **SÓ D**: O lado direito nos dois.
- **REFAZER**: Refaz o passo que acabou de ser desfeito.
- **REGIÃO**: Seleciona a região sob o cursor.
- **REMOVER**: Remove os silêncios (o que vem depois sobe).
- **INVERTER**: Toca a seleção ao contrário, exatamente.
- **RIPPLE**: Ligado: excluir ou inserir move o que vem depois. Desligado: o resto fica no lugar.
- **ENCURTAR**: Encurta cada silêncio até a duração a manter.
- **SILÊNCIO**: Silencia a seleção; nada se move.
- **DIVIDIR**: Corta as regiões no cursor.
- **SEPARAR CANAL**: Coloca esquerdo e direito em duas faixas novas.
- **INÍCIO**: Início da seleção em segundos: digite, ou ajuste de 10 em 10 ms.
- **TROCAR**: Troca esquerdo e direito da seleção.
- **S–E**: Seleciona entre os marcadores de início e fim do transporte.
- **APARAR**: Apara até a seleção as regiões que ela toca.
- **DESFAZER**: Desfaz o último passo.
- **VISUALIZAÇÃO**: Como a linha do tempo mostra a faixa selecionada: forma de onda, espectrograma ou o espectro da seleção.
- **◀ MARCAR**: Leva o cursor ao marcador anterior.

## Sapphire

Componha nesta faixa do Sapphire: um instrumento modular ou SoundFonts, tocados pelas teclas, MIDI, sequenciadores ou pelo tracker; Processar o renderiza.

### MÚSICA

A música do tracker: seus instrumentos (patches modulares ou presets de SoundFont), canais, linhas por tempo, velocidade.

### PADRÃO

O padrão mostrado no tracker, sua duração, padrões novos ou clonados e a ordem em que tocam.

### RACK

Os módulos do patch. Conecte com dois toques: uma saída, depois uma entrada acesa. Toque no nome de um módulo para ver seus controles.

### CABOS (avançado)

Cada conexão, da saída para a entrada; ✕ remove uma. Cabos 'late' fecham um loop um sub-bloco depois.

### VOZ

Como as notas viram vozes: mono, legato ou poli, uníssono, desafinação, abertura estéreo, portamento.

### TECLAS

Toque com vários dedos; GRAVAR guarda as notas tocadas enquanto o transporte roda.

### PATCH

Um instrumento novo, os quatro exemplos e os presets guardados na sessão.

### Controles

- **ARP**: O arpejador do canal: desligado, subindo, descendo, sobe-desce, ordem (como tocado), aleatório, acorde. As notas seguradas viram um padrão na grade da TAXA DO ARP.
- **GATE DO ARP**: Quanto dura cada nota arpejada, como parte do seu passo.
- **TRAVA DO ARP**: Ligado: o último acorde continua tocando depois que as teclas são soltas, até um acorde novo.
- **OITAVAS DO ARP**: Quantas oitavas o arpejo sobe (1 a 4).
- **TAXA DO ARP**: Duração de cada passo do arpejador: 1/4, 1/8, 1/16, 1/32 ou tercinas.
- **SWING DO ARP**: Atrasa um passo a cada dois, até meio passo.
- **ATAQUE**: Quanto tempo a nota leva para chegar ao nível máximo.
- **BAIXO**: Exemplo: baixo mono, dente de serra e sub passando por um ladder com seu envelope, glide legato.
- **TEMPOS**: Duração do padrão em edição, em tempos.
- **CANAL**: O canal que a página CANAL ajusta (o canal do cursor do tracker).
- **CANAIS**: Canais do tracker (7 a 16); cada um toca uma nota por vez com o instrumento que suas notas indicam.
- **ACORDE**: Ligado: o cursor fica parado depois de uma nota, então as próximas formam um acorde.
- **CLONAR**: Acrescenta uma cópia do padrão mostrado à música (e ao fim da ordem).
- **CORTE**: Onde o filtro começa a agir.
- **DECAIMENTO**: Quanto tempo a nota leva, depois, para cair até a SUSTENTAÇÃO.
- **DELAY**: Atrasa a nota dentro da sua linha.
- **DESAFINAÇÃO**: Quanto as vozes em uníssono são desafinadas, em cents (as vozes de fora).
- **DRONE**: Exemplo: dente de serra grave, quinta e ruído rosa por um ladder ressonante que se move devagar; segure uma tecla.
- **DESCARTAR**: Remove o padrão em edição (e seus clipes no arranjo).
- **QUANTIDADE DO ENV.**: Quantas oitavas o envelope do filtro abre (ou fecha) o corte.
- **ENVELOPE**: O envelope de um módulo SoundFont: o do próprio arquivo, ou personalizado (ATAQUE, DECAIMENTO, SUSTENTAÇÃO, LIBERAÇÃO para todas as notas, a partir do próprio preset).
- **FADE IN**: Um fade no início do trecho mantido, para não dar clique.
- **FADE OUT**: Um fade no fim do trecho mantido.
- **FILTRO**: O filtro de um módulo SoundFont: desligado, passa-baixa, passa-alta, passa-banda ou notch, moldado por CORTE e RESSONÂNCIA.
- **FINO**: Afinação fina em cents: das notas selecionadas, ou do som inteiro numa camada ou num módulo SoundFont.
- **FX 1**: O primeiro efeito do canal (EQ Charon, Heisenberg, Wagner, compressor, gate, limitador) com seus ajustes padrão; toque para trocá-lo.
- **FX 1 MIX**: Do canal seco (0 %) até só o efeito (100 %).
- **FX 2**: O segundo efeito do canal, depois do primeiro.
- **FX 2 MIX**: Do canal seco (0 %) até só o efeito (100 %).
- **EDITAR FX**: Qual dos dois efeitos do canal os controles abaixo alteram.
- **MIX DO FX**: Do canal seco (0 %) até só o efeito (100 %).
- **GANHO**: O ganho próprio do sample, em dB (Normalizar o ajusta para que o trecho mantido chegue a 0 dB de pico).
- **GATE**: Quanto da sua duração a nota soa (o resto é silêncio até a próxima).
- **GLIDE**: Portamento: tempo para a altura ir até uma nota nova.
- **INSTRUMENTO**: O instrumento que as notas selecionadas tocam.
- **SEGUIR TECLADO**: Quanto o corte acompanha a tecla tocada.
- **GLIDE LEGATO**: Ligado: só desliza de uma nota segurada para a próxima. Desligado: toda nota desliza.
- **DURAÇÃO**: Quanto duram as notas selecionadas, em linhas.
- **NÍVEL**: O nível de uma camada ou de um módulo SoundFont, em dB.
- **FADE DO LOOP**: Um crossfade do fim do loop para o seu início, para o loop não dar clique.
- **MIDI**: Dispositivos MIDI conectados (USB ou Bluetooth): suas notas tocam a faixa de instrumento selecionada.
- **MODO**: mono: uma nota, cada uma redispara; legato: uma nota, notas seguradas deslizam sem redisparar; poli: uma voz por nota.
- **NOVO**: PATCH: transforma a faixa vazia num instrumento, ou recarrega a voz básica. PADRÃO: acrescenta um padrão vazio à música.
- **NOVA DURAÇÃO**: Quanto dura uma nota digitada, em linhas.
- **NOTAS**: As notas gravadas na faixa: tocam com o transporte e entram no Processar e nas exportações; toque para limpar.
- **OITAVA**: O dó mais grave do teclado.
- **PAD**: Exemplo: pad poli, dois dentes de serra por voz, uníssono 2, LFO lento no filtro, envelope longo.
- **PAN**: Esquerda ou direita (num módulo SoundFont, somado ao lugar próprio de cada sample).
- **PÂNICO**: Silencia todos os instrumentos (uma nota presa).
- **PADRÃO**: O padrão mostrado e editado no tracker.
- **PEDAL**: O pedal de sustentação do canal no cursor: pressionado, solto, nenhum. Enquanto pressionado, o fim das notas espera por ele.
- **AFINAÇÃO**: Segue as teclas (ROOT o toca como é), ou a própria altura em todas as teclas. Fatias sempre mantêm a própria altura.
- **TOCAR**: Um sample tocado enquanto a tecla é segurada (com seu release), ou uma vez até o fim, não importa o que a tecla faça (bateria, golpes).
- **GRAVAR ARP EM NOTAS**: Escreve o que o arpejador do canal toca como notas no padrão e desliga o arpejador.
- **PROBABILIDADE**: A chance de a nota tocar a cada vez (decidida pela semente da música: uma renderização soa como foi ouvida).
- **QUANTIZAR**: Leva as notas selecionadas para as linhas.
- **GRAVAR**: Ligado: as notas tocadas enquanto o transporte roda ficam na faixa (Parar as guarda; Desfazer as remove).
- **LIBERAÇÃO**: Quanto tempo a nota leva para sumir depois que a tecla é solta.
- **REMOVER**: Volta a faixa a ser uma faixa vazia (desfazer traz o instrumento de volta).
- **RENDERIZAR CANAL**: Renderiza só este canal da música (com seu arpejador e efeitos) numa nova faixa de áudio para o Kadavra.
- **RESSONÂNCIA**: Quanto o filtro ressoa no seu ponto de corte.
- **TÔNICA**: A tecla em que o sample toca na própria altura (ou a primeira nota da escala em MÚSICA).
- **LINHAS**: Duração do padrão mostrado, em linhas (1 a 256).
- **LINHAS/TEMPO**: Linhas por tempo do andamento da sessão: 4 faz cada linha valer uma semicolcheia em 4/4.
- **SALVAR PRESET**: Guarda este patch na sessão com o nome dele, para carregar em qualquer faixa de instrumento.
- **ESCALA**: A escala da música (14 embutidas). Com TRAVA DE ESCALA ligada, as notas digitadas caem nela.
- **TRAVA DE ESCALA**: Ligado: uma nota digitada fora da escala é escrita na nota mais próxima da escala (empates vão para baixo).
- **SEQUÊNCIA**: Exemplo: uma melodia de 8 passos e um chimbal euclidiano que tocam com o transporte (aperte Tocar).
- **MÚSICA**: Cria uma música de notas para esta faixa (tracker, piano roll, curvas, arranjo).
- **VELOCIDADE**: Ticks por linha: com que finura slides, vibrato, atrasos e redisparos se movem (Axx a muda na música).
- **ABERTURA**: O quanto as vozes em uníssono se abrem para a esquerda e a direita.
- **INÍCIO**: Onde, no sample, as notas começam.
- **PASSO**: Quantas linhas o cursor anda depois de uma nota digitada.
- **SUSTENTAÇÃO**: O nível mantido enquanto a tecla está pressionada.
- **TAKE**: Outra execução da mesma música: as chances das notas, os arpejos e o acaso de cada modulador sorteados de novo. 0 é a música como foi feita.
- **TRACKER**: Ligado: o instrumento vira uma música de tracker (seu patch é o instrumento 01). Desligado: volta ao patch único (Desfazer restaura a música).
- **TRANSPOR**: Move as notas selecionadas em semitons; num módulo SoundFont, o preset inteiro (±24).
- **UNÍSSONO**: Osciladores por voz, desafinados (DESAFINAÇÃO) e abertos no campo estéreo.
- **VELOCIDADE**: A força com que as teclas na tela tocam. Numa camada ou módulo SoundFont: quanto a velocidade muda o nível (0 %: sempre no máximo).
- **VISUALIZAÇÃO**: O que a área de visualização mostra no Sapphire: a linha do tempo ou o tracker.
- **VOZES**: Notas ao mesmo tempo no modo poli (com uníssono, notas × uníssono é no máximo 16). Num módulo SoundFont: 1 a 32 (um sample estéreo usa duas).
- **VOLUME**: Nível do instrumento antes do fader da faixa.
- **ONDA**: A forma do oscilador: dente de serra, quadrada (com LARGURA DE PULSO), triângulo, senoide, ruído.
