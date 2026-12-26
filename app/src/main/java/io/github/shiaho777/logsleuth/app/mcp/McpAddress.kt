package io.github.shiaho777.logsleuth.app.mcp

import android.content.Context
import android.util.AtomicFile
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** File absence means dynamic mode. All storage operations run on IO. */
@Singleton
internal class McpAddress @Inject constructor(
    @ApplicationContext private val context: Context,
    private val status: McpStatus,
) {
    private val file by lazy { AtomicFile(File(context.noBackupFilesDir, "mcp-address")) }
    private val mode = MutableStateFlow<Boolean?>(null)
    val fixed = mode.asStateFlow()
    @Volatile lateinit var path: String
        private set

    @Synchronized
    fun load() {
        if (mode.value != null) return
        val saved = try {
            file.openRead().bufferedReader().use { it.readText() }
        } catch (error: FileNotFoundException) {
            if (file.baseFile.exists()) throw error
            ""
        }
        if (saved.isNotEmpty()) {
            require(UUID.fromString(saved).toString() == saved)
            path = "/mcp/$saved"
        }
        mode.value = saved.isNotEmpty()
    }

    @Synchronized
    fun publish() {
        load()
        if (mode.value != true) path = "/mcp/${UUID.randomUUID()}"
        status.set(McpState(endpoint = endpoint()))
    }

    @Synchronized
    fun rotate(fixed: Boolean) {
        val token = UUID.randomUUID().toString()
        val saved = if (fixed) token else ""
        val output = file.startWrite()
        try {
            output.write(saved.toByteArray())
            file.finishWrite(output)
        } catch (error: IOException) {
            file.failWrite(output)
            throw error
        }
        if (file.readFully().decodeToString() != saved) throw IOException("MCP address write failed")
        path = "/mcp/$token"
        mode.value = fixed
        status.replaceEndpoint(endpoint())
    }

    private fun endpoint() = "http://127.0.0.1:$MCP_PORT$path"
}
