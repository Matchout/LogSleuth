package io.github.shiaho777.logsleuth.app.mcp

/** Confined to one request. Cache misses too, never share across clients or pages. */
internal class RequestPackages(private val resolve: (Int) -> String?) {
    private val names = HashMap<Int, String?>()

    fun lookup(uid: Int): String? {
        if (uid !in names) names[uid] = resolve(uid)
        return names[uid]
    }
}
