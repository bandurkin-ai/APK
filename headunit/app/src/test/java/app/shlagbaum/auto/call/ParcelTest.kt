package app.shlagbaum.auto.call

import android.os.Parcel
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Формат команд, которые уходят Bluetooth-сервисам магнитол. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ParcelTest {
    @Test fun fytDialCommand() {
        val p = Parcel.obtain()
        Fyt.writeCmd(p, Fyt.CMD_DIAL, arrayOf("+79161234567"))
        p.setDataPosition(0)
        p.enforceInterface("com.syu.ipc.IRemoteModule")
        assertEquals(7, p.readInt())
        assertNull(p.createIntArray())
        assertNull(p.createFloatArray())
        assertArrayEquals(arrayOf("+79161234567"), p.createStringArray())
        p.recycle()
    }

    @Test fun fytHangCommandHasNoArguments() {
        val p = Parcel.obtain()
        Fyt.writeCmd(p, Fyt.CMD_HANG, null)
        p.setDataPosition(0)
        p.enforceInterface("com.syu.ipc.IRemoteModule")
        assertEquals(10, p.readInt())
        assertNull(p.createIntArray())
        assertNull(p.createFloatArray())
        assertNull(p.createStringArray())
        p.recycle()
    }

    @Test fun mtcDialCommand() {
        val p = Parcel.obtain()
        Mtc.writeDial(p, "89035550102")
        p.setDataPosition(0)
        p.enforceInterface("android.microntek.mtcser.BTServiceInf")
        assertEquals("89035550102", p.readString())
        p.recycle()
    }
}
