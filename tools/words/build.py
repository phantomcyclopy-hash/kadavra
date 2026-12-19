#!/usr/bin/env python3
"""
Builds app/src/main/java/com/kadrava/audio/guide/WordTables.kt from the files here (1.5.4).

- en.txt: every word or phrase the screen shows, one per line: "id|English".
- <code>.txt (pt, es, ja, zh, hi, fr, ar, ru, bn, ko, ur): "id|translation" for the same ids. A missing id, or an empty
  translation, leaves the English on screen.
- manual/en.txt: the manual's English blocks, "key|English" (written by the test V154Test when the manual changes)
- manual/<code>.txt or manual/<code>.<part>.txt: the manual's blocks, "key|translation", where key is the CRC-32 (8 hex digits) of the English block
  (see Manual.blocks); an English block that changed gets a new key, so its old translation is simply not used.

Run it after editing any of them:  python3 tools/words/build.py
"""
import os, sys, zlib

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "..", "app", "src", "main", "java", "com", "kadrava", "audio", "guide", "WordTables.kt")
CODES = ["pt", "es", "ja", "zh", "hi", "fr", "ar", "ru", "bn", "ko", "ur"]
CHUNK = 40000  # bytes of UTF-8 per constant (a class-file constant holds 64 KB at most)


def read(path):
    out = {}
    if not os.path.exists(path):
        return out
    with open(path, encoding="utf-8") as f:
        for n, line in enumerate(f, 1):
            line = line.rstrip("\n")
            if not line.strip() or line.startswith("#"):
                continue
            if "|" not in line:
                sys.exit(f"{path}:{n}: no '|'")
            k, v = line.split("|", 1)
            k = k.strip()
            if k in out:
                sys.exit(f"{path}:{n}: '{k}' twice")
            out[k] = v.strip()
    return out


def raw(s):
    # inside a Kotlin raw string: $ starts a template, and """ would end it
    return s.replace("$", "${'$'}").replace('"""', '""\\"')


def chunks(lines):
    out, cur, size = [], [], 0
    for l in lines:
        b = len(l.encode("utf-8")) + 1
        if cur and size + b > CHUNK:
            out.append(cur); cur, size = [], 0
        cur.append(l); size += b
    if cur:
        out.append(cur)
    return out


def main():
    en = read(os.path.join(HERE, "en.txt"))
    men = read(os.path.join(HERE, "manual", "en.txt"))
    consts, getters = [], []

    def emit(name, lines):
        parts = chunks(lines) or [[]]
        names = []
        for i, c in enumerate(parts):
            n = f"{name}_{i + 1}"
            names.append(n)
            consts.append(f'    private const val {n} = """\n' + "\n".join(raw(l) for l in c) + '\n"""\n')
        return " + \"\\n\" + ".join(names)

    getters.append(f"        \"en\" -> {emit('EN', [f'{k}|{v}' for k, v in en.items()])}")
    report = []
    for code in CODES:
        tr = read(os.path.join(HERE, code + ".txt"))
        bad = [k for k in tr if k not in en]
        if bad:
            sys.exit(f"{code}.txt: ids not in en.txt: {bad[:10]}")
        lines = [f"{k}|{v}" for k, v in tr.items() if v]
        getters.append(f"        \"{code}\" -> {emit(code.upper(), lines)}")
        man = {}
        mdir = os.path.join(HERE, "manual")
        for fn in sorted(os.listdir(mdir)) if os.path.isdir(mdir) else []:
            if fn == code + ".txt" or (fn.startswith(code + ".") and fn.endswith(".txt")):
                part = read(os.path.join(mdir, fn))
                twice = [k for k in part if k in man]
                if twice:
                    sys.exit(f"manual/{fn}: blocks given twice: {twice[:5]}")
                man.update(part)
        if men:
            stale = [k for k in man if k not in men]
            if stale:
                sys.exit(f"manual {code}: keys not in manual/en.txt: {stale[:10]}")
        mlines = [f"{k}|{v}" for k, v in man.items() if v]
        getters.append(f"        \"manual-{code}\" -> {emit('MANUAL_' + code.upper(), mlines)}")
        report.append(f"{code}: {len(lines)}/{len(en)} words, {len(mlines)} manual blocks")
    src = (
        "package com.kadrava.audio.guide\n\n"
        "/**\n"
        " * 1.5.4: the words and the manual in every language, as text — made by tools/words/build.py from the text files beside it\n"
        " * (edit those and run it; not this file). \"en\": \"id|English\"; a language: \"id|translation\"; \"manual-<code>\":\n"
        " * \"crc|translation\" of the manual's blocks.\n"
        " */\n"
        "internal object WordTables {\n"
        f"    val CODES = listOf({', '.join(chr(34) + c + chr(34) for c in CODES)})\n\n"
        "    /** The table [name] (\"en\", a language's code, or \"manual-\" and a code) as text; empty when there is none. */\n"
        "    fun text(name: String): String = when (name) {\n"
        + "\n".join(getters) +
        "\n        else -> \"\"\n    }\n\n"
        + "\n".join(consts) +
        "}\n"
    )
    with open(OUT, "w", encoding="utf-8") as f:
        f.write(src)
    print("\n".join(report))


if __name__ == "__main__":
    main()
