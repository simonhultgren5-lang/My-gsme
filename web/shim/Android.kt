package android.content

abstract class SharedPreferences {
    abstract fun getString(k: String, d: String?): String?
    abstract fun edit(): Editor
    abstract class Editor {
        abstract fun putString(k: String, v: String?): Editor
        abstract fun remove(k: String): Editor
        abstract fun apply()
    }
}
abstract class Context {
    val applicationContext: Context get() = this
    abstract fun getSharedPreferences(n: String, m: Int): SharedPreferences
    companion object { const val MODE_PRIVATE = 0 }
}
