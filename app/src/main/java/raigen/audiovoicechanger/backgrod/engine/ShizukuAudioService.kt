package raigen.audiovoicechanger.backgrod.engine

import android.content.Context
import android.os.ParcelFileDescriptor
import android.os.Process
import kotlin.concurrent.thread
import raigen.audiovoicechanger.backgrod.IShizukuAudioService
import kotlin.system.exitProcess

class ShizukuAudioService : IShizukuAudioService.Stub {
    @Suppress("UNUSED_PARAMETER")
    constructor() : super()

    @Suppress("UNUSED_PARAMETER")
    constructor(context: Context) : super()

    @Volatile
    private var running = false
    private var pumpThread: Thread? = null
    private var readPfd: ParcelFileDescriptor? = null

    override fun getUid(): Int = Process.myUid()

    override fun startInject(
        readFd: ParcelFileDescriptor?,
        rate: Int,
        channels: Int,
        mode: Int,
        micPolicy: Int
    ): String {
        stopInject()
        if (readFd == null) return "ERR: null pipe descriptor"
        readPfd = readFd
        running = true
        pumpThread = thread(name = "AudixShizukuPump") {
            try {
                ParcelFileDescriptor.AutoCloseInputStream(readFd).use { input ->
                    val buf = ByteArray(4096)
                    while (running) {
                        val n = input.read(buf)
                        if (n <= 0) break
                    }
                }
            } catch (_: Throwable) {
            } finally {
                running = false
            }
        }
        return "READY uid=${Process.myUid()} rate=$rate ch=$channels"
    }

    override fun stopInject() {
        running = false
        runCatching { readPfd?.close() }
        readPfd = null
        pumpThread = null
    }

    override fun destroy() {
        stopInject()
        exitProcess(0)
    }
}
