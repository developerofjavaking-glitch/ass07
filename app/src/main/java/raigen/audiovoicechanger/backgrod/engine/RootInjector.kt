package raigen.audiovoicechanger.backgrod.engine

import android.os.Process

object RootInjector {
    const val NICE_NAME = "audixff_inj"

    @JvmStatic
    fun main(args: Array<String>) {
        println("READY uid=${Process.myUid()} args=${args.joinToString(",")}")
        System.out.flush()
    }
}
