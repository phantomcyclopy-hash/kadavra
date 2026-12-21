package com.kadavra.signal

import kotlin.math.abs
import kotlin.math.floor

/**
 * 1.10.0 (Lambda live): a small mathematical language for modulation sources — compiled once (off the audio thread) into
 * a program of numbers, evaluated on the audio thread without allocating.
 *
 * Numbers (1, 0.5, 2e3), the variables [VARS] (t seconds since it started, p the phase 0..1 of its own rate, b the song's
 * beats — or t × 2 while the song is stopped —, x the level of the sound coming in, 0..1, r a random value −1..1 new at each
 * cycle of p), pi and e; + − × / % (remainder) and ^ (power, right to left), unary −, parentheses; the functions
 * sin cos tan abs sqrt exp log floor ceil frac tanh sign tri (a triangle of a phase), min max pow atan2 step, clamp(v, lo, hi).
 * The result is kept within −1..1 (NaN or infinite gives 0).
 */
class Expr private constructor(private val code: IntArray, private val consts: DoubleArray, val depth: Int, val text: String) {
    /** Evaluates with [vars] (in the order of [VARS]) on [stack] (at least [depth] long). Allocation-free. */
    fun eval(vars: DoubleArray, stack: DoubleArray): Double {
        var sp = 0
        var i = 0
        while (i < code.size) {
            val op = code[i++]
            when (op) {
                K -> { stack[sp++] = consts[code[i++]] }
                V -> { stack[sp++] = vars[code[i++]] }
                ADD -> { sp--; stack[sp - 1] += stack[sp] }
                SUB -> { sp--; stack[sp - 1] -= stack[sp] }
                MUL -> { sp--; stack[sp - 1] *= stack[sp] }
                DIV -> { sp--; stack[sp - 1] = if (stack[sp] == 0.0) 0.0 else stack[sp - 1] / stack[sp] }
                MOD -> { sp--; val d = stack[sp]; stack[sp - 1] = if (d == 0.0) 0.0 else stack[sp - 1] - d * floor(stack[sp - 1] / d) }
                POW -> { sp--; stack[sp - 1] = Math.pow(stack[sp - 1], stack[sp]) }
                NEG -> { stack[sp - 1] = -stack[sp - 1] }
                F1 -> { val a = stack[sp - 1]; stack[sp - 1] = f1(code[i++], a) }
                F2 -> { sp--; stack[sp - 1] = f2(code[i++], stack[sp - 1], stack[sp]) }
                CLAMP -> { sp -= 2; stack[sp - 1] = stack[sp - 1].coerceIn(minOf(stack[sp], stack[sp + 1]), maxOf(stack[sp], stack[sp + 1])) }
            }
        }
        val v = if (sp > 0) stack[sp - 1] else 0.0
        return if (v.isNaN() || v.isInfinite()) 0.0 else v.coerceIn(-1.0, 1.0)
    }

    private fun f1(f: Int, a: Double): Double = when (f) {
        0 -> kotlin.math.sin(a); 1 -> kotlin.math.cos(a); 2 -> kotlin.math.tan(a); 3 -> abs(a); 4 -> kotlin.math.sqrt(abs(a))
        5 -> kotlin.math.exp(a.coerceAtMost(50.0)); 6 -> if (a > 0) kotlin.math.ln(a) else 0.0; 7 -> floor(a); 8 -> kotlin.math.ceil(a)
        9 -> a - floor(a); 10 -> kotlin.math.tanh(a); 11 -> kotlin.math.sign(a)
        else -> { val q = a - floor(a); if (q < 0.5) 4 * q - 1 else 3 - 4 * q }
    }

    private fun f2(f: Int, a: Double, b: Double): Double = when (f) {
        0 -> minOf(a, b); 1 -> maxOf(a, b); 2 -> Math.pow(a, b); 3 -> kotlin.math.atan2(a, b); else -> if (b >= a) 1.0 else 0.0
    }

    companion object {
        /** The variables, in the order [eval] takes them. */
        val VARS = listOf("t", "p", "b", "x", "r")
        private val FUN1 = listOf("sin", "cos", "tan", "abs", "sqrt", "exp", "log", "floor", "ceil", "frac", "tanh", "sign", "tri")
        private val FUN2 = listOf("min", "max", "pow", "atan2", "step")
        private const val K = 1; private const val V = 2; private const val ADD = 3; private const val SUB = 4; private const val MUL = 5
        private const val DIV = 6; private const val MOD = 7; private const val POW = 8; private const val NEG = 9; private const val F1 = 10
        private const val F2 = 11; private const val CLAMP = 12
        /** The longest text and the deepest stack taken. */
        const val MAX_LENGTH = 240
        const val MAX_DEPTH = 32

        /** [text] compiled, or the reason it cannot be (an English message). */
        fun compile(text: String): Result<Expr> = try { Result.success(Parser(text).run()) } catch (e: IllegalArgumentException) { Result.failure(e) }

        /** [text] compiled, or one giving 0 when it cannot be. */
        fun orZero(text: String): Expr = compile(text).getOrElse { compile("0").getOrThrow() }
    }

    private class Parser(val s: String) {
        var i = 0
        val code = ArrayList<Int>(); val consts = ArrayList<Double>()
        var depth = 0; var max = 0

        fun run(): Expr {
            require(s.length <= MAX_LENGTH) { "too long" }
            require(s.isNotBlank()) { "empty" }
            expr()
            skip()
            require(i == s.length) { "unexpected '${s[i]}' at ${i + 1}" }
            require(max <= MAX_DEPTH) { "too deep" }
            return Expr(code.toIntArray(), consts.toDoubleArray(), max, s)
        }

        fun push(n: Int) { depth += n; if (depth > max) max = depth }
        fun skip() { while (i < s.length && s[i].isWhitespace()) i++ }
        fun peek(): Char? { skip(); return s.getOrNull(i) }
        fun eat(c: Char): Boolean { if (peek() == c) { i++; return true }; return false }

        fun expr() {
            term()
            while (true) when {
                eat('+') -> { term(); code += ADD; push(-1) }
                eat('-') || eat('−') -> { term(); code += SUB; push(-1) }
                else -> return
            }
        }

        fun term() {
            unary()
            while (true) when {
                eat('*') || eat('×') -> { unary(); code += MUL; push(-1) }
                eat('/') -> { unary(); code += DIV; push(-1) }
                eat('%') -> { unary(); code += MOD; push(-1) }
                else -> return
            }
        }

        fun unary() { if (eat('-') || eat('−')) { unary(); code += NEG } else if (eat('+')) unary() else power() }

        fun power() { atom(); if (eat('^')) { unary(); code += POW; push(-1) } }

        fun atom() {
            val c = peek() ?: throw IllegalArgumentException("ends too soon")
            when {
                c == '(' -> { i++; expr(); require(eat(')')) { "missing ')'" } }
                c.isDigit() || c == '.' -> {
                    val st = i
                    while (i < s.length && (s[i].isDigit() || s[i] == '.')) i++
                    if (i < s.length && (s[i] == 'e' || s[i] == 'E') && i + 1 < s.length && (s[i + 1].isDigit() || s[i + 1] == '-' || s[i + 1] == '+')) { i += 2; while (i < s.length && s[i].isDigit()) i++ }
                    val v = s.substring(st, i).toDoubleOrNull() ?: throw IllegalArgumentException("bad number at ${st + 1}")
                    code += K; code += consts.size; consts += v; push(1)
                }
                c.isLetter() -> {
                    val st = i
                    while (i < s.length && (s[i].isLetterOrDigit() || s[i] == '_')) i++
                    val w = s.substring(st, i).lowercase()
                    when {
                        w == "pi" -> { code += K; code += consts.size; consts += Math.PI; push(1) }
                        w == "e" -> { code += K; code += consts.size; consts += Math.E; push(1) }
                        w in VARS -> { code += V; code += VARS.indexOf(w); push(1) }
                        w in FUN1 -> { args(1); code += F1; code += FUN1.indexOf(w) }
                        w in FUN2 -> { args(2); code += F2; code += FUN2.indexOf(w); push(-1) }
                        w == "clamp" -> { args(3); code += CLAMP; push(-2) }
                        else -> throw IllegalArgumentException("unknown '$w'")
                    }
                }
                else -> throw IllegalArgumentException("unexpected '$c' at ${i + 1}")
            }
        }

        fun args(n: Int) {
            require(eat('(')) { "'(' expected" }
            for (k in 0 until n) { if (k > 0) require(eat(',')) { "',' expected" }; expr() }
            require(eat(')')) { "missing ')'" }
        }
    }
}
