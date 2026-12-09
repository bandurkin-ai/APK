package app.shlagbaum.auto.call

import android.content.ComponentName
import android.content.Intent
import android.os.IBinder
import android.os.Parcel

/**
 * Bluetooth-модуль магнитол FYT (com.syu.ms). Протокол — из открытого проекта
 * Pacjonek/fyt-dialer (Apache-2.0): сервис-«тулкит» отдаёт модуль, модуль принимает команды.
 */
object Fyt {
    const val PACKAGE = "com.syu.ms"
    const val TOOLKIT = "com.syu.ipc.IRemoteToolkit"
    const val MODULE = "com.syu.ipc.IRemoteModule"
    const val MODULE_BT = 2
    const val CMD_DIAL = 7
    const val CMD_HANG = 10
    private const val TX_GET_MODULE = 1
    private const val TX_CMD = 1

    fun intents(): List<Intent> =
        listOf(Intent("com.syu.ms.toolkit").setComponent(ComponentName(PACKAGE, "app.ToolkitService")))

    fun writeCmd(data: Parcel, cmd: Int, strs: Array<String>?) {
        data.writeInterfaceToken(MODULE)
        data.writeInt(cmd)
        data.writeIntArray(null)
        data.writeFloatArray(null)
        data.writeStringArray(strs)
    }

    private fun module(toolkit: IBinder): IBinder? {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            data.writeInterfaceToken(TOOLKIT)
            data.writeInt(MODULE_BT)
            toolkit.transact(TX_GET_MODULE, data, reply, 0)
            reply.readException()
            return reply.readStrongBinder()
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    fun cmd(toolkit: IBinder, cmd: Int, strs: Array<String>? = null): Boolean {
        val module = module(toolkit) ?: return false
        val data = Parcel.obtain()
        try {
            writeCmd(data, cmd, strs)
            return module.transact(TX_CMD, data, null, IBinder.FLAG_ONEWAY)
        } finally {
            data.recycle()
        }
    }
}

/**
 * Bluetooth-сервис магнитол Microntek (MTCD/MTCE). Интерфейс — из открытого проекта
 * f1xpl/MtcDialer (Apache-2.0).
 */
object Mtc {
    const val PACKAGE = "android.microntek.mtcser"
    const val TOKEN = "android.microntek.mtcser.BTServiceInf"
    private const val TX_INIT = 1
    private const val TX_HANGUP = 20
    private const val TX_DIAL_OUT = 54

    fun intents(): List<Intent> = listOf("BTSerialService", "BlueToothService").map {
        Intent().setComponent(ComponentName(PACKAGE, "$PACKAGE.$it"))
    }

    fun writeDial(data: Parcel, number: String) {
        data.writeInterfaceToken(TOKEN)
        data.writeString(number)
    }

    private fun call(service: IBinder, code: Int, write: (Parcel) -> Unit): Boolean {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        try {
            write(data)
            val ok = service.transact(code, data, reply, 0)
            reply.readException()
            return ok
        } finally {
            reply.recycle()
            data.recycle()
        }
    }

    fun dial(service: IBinder, number: String): Boolean {
        runCatching { call(service, TX_INIT) { it.writeInterfaceToken(TOKEN) } }
        return call(service, TX_DIAL_OUT) { writeDial(it, number) }
    }

    fun hangup(service: IBinder): Boolean = call(service, TX_HANGUP) { it.writeInterfaceToken(TOKEN) }
}
