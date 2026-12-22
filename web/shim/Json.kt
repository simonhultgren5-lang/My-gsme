@file:Suppress("UnsafeCastFromDynamic")
package org.json

/** The small part of org.json that the save code uses, on top of the browser's JSON. */
class JSONObject private constructor(internal val o: dynamic, @Suppress("UNUSED_PARAMETER") wrap: Unit) {
    constructor() : this(js("({})"), Unit)
    constructor(raw: String) : this(JSON.parse<dynamic>(raw), Unit)
    internal companion object { fun wrap(v: dynamic) = JSONObject(v, Unit) }

    fun put(k: String, v: Any?): JSONObject {
        o[k] = when (v) { is JSONObject -> v.o; is JSONArray -> v.a; else -> v }
        return this
    }
    private fun raw(k: String): dynamic { val v = o[k]; return if (v == undefined) null else v }
    fun optInt(k: String, d: Int = 0): Int { val v = raw(k); return if (jsTypeOf(v) == "number") (v as Double).toInt() else d }
    fun optString(k: String, d: String = ""): String { val v = raw(k); return if (v == null) d else v.toString() }
    fun optBoolean(k: String, d: Boolean = false): Boolean { val v = raw(k); return if (jsTypeOf(v) == "boolean") v else d }
    fun optJSONObject(k: String): JSONObject? { val v = raw(k); return if (v != null && jsTypeOf(v) == "object" && !isArr(v)) JSONObject.wrap(v) else null }
    fun optJSONArray(k: String): JSONArray? { val v = raw(k); return if (v != null && isArr(v)) JSONArray.wrap(v) else null }
    override fun toString(): String = JSON.stringify(o)
}

class JSONArray private constructor(internal val a: dynamic, @Suppress("UNUSED_PARAMETER") wrap: Unit) {
    constructor() : this(js("([])"), Unit)
    internal companion object { fun wrap(v: dynamic) = JSONArray(v, Unit) }
    fun put(v: Any?): JSONArray { a.push(when (v) { is JSONObject -> v.o; is JSONArray -> v.a; else -> v }); return this }
    fun length(): Int = a.length
    fun optJSONObject(i: Int): JSONObject? { val v = a[i]; return if (v != null && jsTypeOf(v) == "object" && !isArr(v)) JSONObject.wrap(v) else null }
    fun optString(i: Int): String { val v = a[i]; return if (v == null) "" else v.toString() }
}

private fun isArr(v: dynamic): Boolean = js("Array").isArray(v)
