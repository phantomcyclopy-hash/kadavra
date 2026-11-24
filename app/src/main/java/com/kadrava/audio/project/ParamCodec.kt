package com.kadrava.audio.project

import java.lang.reflect.Field
import java.lang.reflect.Modifier
import java.lang.reflect.ParameterizedType
import java.lang.reflect.Type
import java.lang.reflect.WildcardType

/**
 * Turns the session's data classes (tracks, engine parameters, mixer) into JSON values and back, by their field names.
 *
 * Reading is forgiving on purpose, so that a session saved by an older or newer version still opens:
 * - an object starts from its defaults (the no-argument constructor Kotlin generates when every parameter has a default, or a
 *   [factories] entry) and only the fields present in the file are replaced: a field added later keeps its default, a field
 *   that no longer exists is ignored;
 * - a value of the wrong type, an unknown enum name or a null for a field keeps the default;
 * - after reading, the object's own `validate()` (when it has one) is run; an object that fails it is replaced by its default,
 *   so a damaged value can never reach an engine.
 * Fields are found by reflection (the release build is not minified, so names are kept); static and synthetic fields are skipped.
 */
class ParamCodec(private val factories: Map<Class<*>, () -> Any> = emptyMap()) {
    /** Problems met while reading (a field that could not be read, an object replaced by its default). */
    val problems = ArrayList<String>()

    fun encode(v: Any?): Any? = when (v) {
        null -> null
        is String, is Boolean -> v
        is Float, is Double -> v
        is Int, is Long, is Short, is Byte -> (v as Number).toLong()
        is Enum<*> -> v.name
        is Collection<*> -> v.map { encode(it) }
        is FloatArray -> v.map { it }
        is DoubleArray -> v.map { it }
        is IntArray -> v.map { it.toLong() }
        else -> {
            val m = LinkedHashMap<String, Any?>()
            for (f in fieldsOf(v.javaClass)) m[f.name] = encode(f.get(v))
            m
        }
    }

    /** Reads [json] as an instance of [cls], starting from [fallback] (or the class's defaults). */
    fun <T : Any> decode(json: Any?, cls: Class<T>, fallback: T? = null): T {
        @Suppress("UNCHECKED_CAST")
        return decodeValue(json, cls, cls, fallback, cls.simpleName) as T
    }

    private fun decodeValue(json: Any?, cls: Class<*>, type: Type, current: Any?, path: String): Any? {
        if (json == null) return current
        try {
            return when {
                cls == String::class.java -> json as? String ?: current
                cls == java.lang.Boolean.TYPE || cls == java.lang.Boolean::class.java -> json as? Boolean ?: current
                cls == Integer.TYPE || cls == Integer::class.java -> (json as? Number)?.let { n -> n.toLong().takeIf { it in Int.MIN_VALUE..Int.MAX_VALUE }?.toInt() } ?: current
                cls == java.lang.Long.TYPE || cls == java.lang.Long::class.java -> (json as? Number)?.toLong() ?: current
                cls == java.lang.Float.TYPE || cls == java.lang.Float::class.java -> (json as? Number)?.toFloat()?.takeIf { it.isFinite() } ?: current
                cls == java.lang.Double.TYPE || cls == java.lang.Double::class.java -> (json as? Number)?.toDouble()?.takeIf { it.isFinite() } ?: current
                cls == java.lang.Short.TYPE || cls == java.lang.Short::class.java -> (json as? Number)?.toShort() ?: current
                cls.isEnum -> cls.enumConstants?.firstOrNull { (it as Enum<*>).name == json } ?: run { problems.add("$path: unknown value '$json'"); current }
                List::class.java.isAssignableFrom(cls) -> decodeList(json, type, current, path)
                cls == FloatArray::class.java -> (json as? List<*>)?.let { l -> FloatArray(l.size) { (l[it] as Number).toFloat() } } ?: current
                cls == DoubleArray::class.java -> (json as? List<*>)?.let { l -> DoubleArray(l.size) { (l[it] as Number).toDouble() } } ?: current
                cls == IntArray::class.java -> (json as? List<*>)?.let { l -> IntArray(l.size) { (l[it] as Number).toInt() } } ?: current
                else -> decodeObject(json, cls, current, path)
            }
        } catch (e: Exception) {
            problems.add("$path: ${e.javaClass.simpleName} ${e.message ?: ""}".trim())
            return current
        }
    }

    private fun decodeList(json: Any?, type: Type, current: Any?, path: String): Any? {
        val list = json as? List<*> ?: return current
        val elemType = (type as? ParameterizedType)?.actualTypeArguments?.firstOrNull()?.let { if (it is WildcardType) it.upperBounds.first() else it }
        val elemCls = rawClass(elemType) ?: return current
        val defaults = current as? List<*>
        val out = ArrayList<Any?>(list.size)
        for ((i, x) in list.withIndex()) {
            val d = defaults?.getOrNull(i) ?: defaultOf(elemCls)
            val v = decodeValue(x, elemCls, elemType!!, d, "$path[$i]")
            if (v == null && elemCls.isPrimitiveOrBoxed()) return current       // a list of numbers with a hole: keep the default list
            out.add(v)
        }
        return out
    }

    private fun decodeObject(json: Any?, cls: Class<*>, current: Any?, path: String): Any? {
        val map = json as? Map<*, *> ?: return current
        val base = defaultOf(cls) ?: return current
        for (f in fieldsOf(cls)) {
            if (!map.containsKey(f.name)) continue
            val now = f.get(base)
            val v = decodeValue(map[f.name], f.type, f.genericType, now, "$path.${f.name}")
            if (v != null && v !== now) f.set(base, v)
        }
        val validate = try { cls.getMethod("validate") } catch (_: NoSuchMethodException) { null }
        if (validate != null && validate.parameterCount == 0) {
            try { validate.invoke(base) } catch (e: Exception) {
                val cause = (e as? java.lang.reflect.InvocationTargetException)?.targetException ?: e
                problems.add("$path: ${cause.message ?: cause.javaClass.simpleName} (defaults used)")
                return current ?: defaultOf(cls)
            }
        }
        return base
    }

    private fun defaultOf(cls: Class<*>): Any? {
        factories[cls]?.let { return it() }
        return try {
            val c = cls.getDeclaredConstructor()
            c.isAccessible = true
            c.newInstance()
        } catch (_: Exception) { null }
    }

    private fun Class<*>.isPrimitiveOrBoxed(): Boolean = isPrimitive || Number::class.java.isAssignableFrom(this) || this == java.lang.Boolean::class.java

    private fun rawClass(t: Type?): Class<*>? = when (t) {
        is Class<*> -> t
        is ParameterizedType -> t.rawType as? Class<*>
        else -> null
    }

    private val cache = HashMap<Class<*>, List<Field>>()

    private fun fieldsOf(cls: Class<*>): List<Field> = cache.getOrPut(cls) {
        cls.declaredFields.filter { f -> !Modifier.isStatic(f.modifiers) && !Modifier.isTransient(f.modifiers) && !f.isSynthetic && '$' !in f.name }
            .onEach { it.isAccessible = true }
    }
}
