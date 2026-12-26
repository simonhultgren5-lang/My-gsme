package java.util

class UUID private constructor(private val s: String) {
    override fun toString() = s
    companion object {
        private var n = 0
        fun randomUUID() = UUID("w" + kotlin.js.Date.now().toLong().toString(36) + (n++).toString(36) + kotlin.random.Random.nextInt(1_000_000).toString(36))
    }
}
