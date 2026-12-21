# Benchmark on the Galaxy A55 (F0.3)

The diagnostic (Settings → Diagnostics) run by the user on the Galaxy A55, as the phone reported it. Kept here so the
budgets below come from the phone, not from guesses.

## 21 Dec 2026 — Kadavra 1.14.0, debug APK

- samsung SM-A556E (s5e8845), Android 17 (API 37), arm64-v8a; 8 cores: 4 × 2.75 GHz, 4 × 2.05 GHz; 7.3 GB.
- Output 48 000 Hz, 192 frames a burst, low latency and pro audio: yes. Output latency 35.2 ms (median), a key to its
  sound at most 39.2 ms.
- Sound check: all 7 cases as the reference.

| Live case (1024-frame blocks, 23.2 ms each) | × real time | block p99 / max (ms) |
|---|---:|---:|
| Mixer 7 tracks | 18.4 | 1.33 / 1.35 |
| Mixer 7×2 inserts + bus | 2.9 | 8.20 / 8.49 |
| Sapphire song 8 ch, chords | 3.4 | 7.46 / 8.08 |
| Sapphire layers: strings × 8 notes | 7.6 | 3.12 / 3.19 |
| Sapphire pad 16 voices (CINDY) | **2.0** | **41.45** / 45.41 |
| Heisenberg multiband 4× | **1.4** | **33.72** / 70.14 |
| Heisenberg granular | 6.2 | 12.05 / 15.64 |
| Heisenberg spectral | 15.4 | 7.82 / 33.61 |
| Safo insert | 5.8 | 9.91 / 18.49 |
| Mouton freeze long | 6.5 | 8.50 / 37.05 |
| FM 4-op × 8 notes | 3.9 | 8.02 / 37.56 |
| Additive 32 × 8 notes | 3.4 | 7.19 / 22.78 |
| Modal bell × 8 notes | 6.4 | 3.69 / 19.30 |
| Bowed string × 6 notes | 7.8 | 6.19 / 25.07 |
| Guglielmo 16 modes × 6 | 3.8 | 6.07 / 26.75 |

Real time, 10 minutes (7 tracks with EQ + compressor, a reverb bus, a limiter and an 8-channel Sapphire song; 192-frame
blocks of 4.0 ms): the median block 2.9 ms for the first minute, then **3.5–3.6 ms from 1:05 to the end** (the same
work 22 % slower, thermal status "light" from 0:45); **1148 underruns, all between 1:20 and 1:30** (the median block
11.7 ms: the audio thread starved for about ten seconds), none before or after. Heap and native memory steady over the
run (no growth); battery 37.0 → 36.4 °C.

## What it showed, and what was done

- **Everything ran 5–10× slower than the same code on a desktop JVM, and about 1.5× slower than on the CI's x86
  emulator.** The emulator runs the same debug APK; the phone's cores are not that much slower. Most likely the build:
  a debug APK is debuggable, and Android's runtime optimizes debuggable code less (not yet measured on the phone). **1.16.4** builds a "fast" APK on
  every push (the release build, not debuggable, signed with the shared debug key so it installs over the debug one),
  and the diagnostic now says which kind of build it measured.
- **The median block rising 22 % after a minute, and ten seconds starved:** the system decides from the load alone
  which core and clock the audio thread gets. **1.16.4** gives Android a performance hint (ADPF, Android 12+): every
  block, how long it may take and how long it took — the system keeps the thread fast enough to meet it.
- **CINDY's pad and Heisenberg's 4× multiband over the budget** (p99 above 23.2 ms): **1.14.1** made the oversampler
  2.6× faster and CINDY's modulated filter and 2^x cheaper (the CI emulator: multiband 1.8× → 3.4×, pad 1.9× → 3.9×).
- **The slowest single blocks of each case** (up to 70 ms while 99 % stayed far lower) were the first second of each,
  before the runtime had compiled the code: **1.15.1** warms the audio code up at launch on copies, and the benchmark
  shows the slowest block after the first second apart.

## 1.16.4, the fast APK (2026-12-21)

The same phone (SM-A556E, Android 17), build "optimized (not debuggable)", performance hint on. The sound check: all seven
cases the same as the reference.

| Case | Debug APK (1.14.0) × real time | Fast APK (1.16.4) × real time | p99 / max block, fast (ms of 23.2) |
|---|---|---|---|
| Sapphire pad 16 voices | 2.0 | **10.0** | 2.40 / 2.41 |
| Heisenberg multiband 4× | 1.4 | **11.1** | 2.14 / 2.16 |
| Mixer 7×2 inserts + bus | — | 17.2 | 1.56 / 3.09 |
| Additive 32 × 8 notes | 3.4 | 12.4 | 1.95 / 1.98 |
| FM 4-op × 8 notes | 3.9 | 16.8 | 1.44 / 1.48 |
| Guglielmo 16 modes × 6 | 3.8 | 15.3 | 1.57 / 1.60 |
| Lambda biology | — | 10.8 | (offline) |
| Loudness + true peak | — | 7.4 | (offline) |

Real time, 10 minutes, the same heavy session (192-frame blocks of 4.0 ms; the report said "1024-frame blocks", a stale
label, fixed in 1.17.0): **no underruns in 10:00**; the median block 0.45–0.57 ms and the p99 0.6–1.3 ms all along (the
p99 0.96 → 0.81 ms from the first minute to the last: no slowing); the slowest single block 3.92 ms of 4.0 (97 %, at
1:50, without a click); thermal status "light" from 1:45, battery 36.3 → 36.5 °C; the heap's sawtooth steady (after a
collection: heap 21 → 24 MB, PSS 225 → 181 MB). Output latency 35.2 ms (median), a key to its sound at most 39.2 ms.

**What it says:** the build kind was the cost — the same code runs 4–8× faster as an optimized APK, and the real-time
load is about 20 % of the budget where the debug APK used 70–90 %. The heavy cases now keep up five to eleven times over;
nothing on the audio path needs optimizing for the A55 now. What is left to watch is the slowest single block (3.92 ms
once in ten minutes): the performance hint holds the median, not every block.

**Next:** stage 7 goes on with the user's own sessions on the fast APK (clicks heard, heat over long sessions); a new
diagnostic when something feels heavy.
