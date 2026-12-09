package app.shlagbaum.auto.call

import app.shlagbaum.auto.call.DialMethod.AUTO
import app.shlagbaum.auto.call.DialMethod.CALL_INTENT
import app.shlagbaum.auto.call.DialMethod.DIAL_INTENT
import app.shlagbaum.auto.call.DialMethod.FYT
import app.shlagbaum.auto.call.DialMethod.MTC
import app.shlagbaum.auto.call.DialMethod.TELECOM
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChainTest {
    @Test fun unknownHeadUnitFallsBackToDialer() {
        assertEquals(listOf(DIAL_INTENT), chain(Probe(), AUTO))
    }

    @Test fun fytUnit() {
        assertEquals(listOf(FYT, DIAL_INTENT), chain(Probe(fyt = true), AUTO))
    }

    @Test fun everythingFoundGoesFromMostReliable() {
        val all = Probe(fyt = true, mtc = true, hfpAccount = true, btCallPackage = "com.syu.bt", btDialPackage = "com.syu.bt")
        assertEquals(listOf(FYT, MTC, TELECOM, CALL_INTENT, DIAL_INTENT), chain(all, AUTO))
    }

    @Test fun pinnedMethodGoesFirstEvenIfNotDetected() {
        assertEquals(listOf(MTC, FYT, DIAL_INTENT), chain(Probe(fyt = true), MTC))
    }

    @Test fun pinnedMethodIsNotRepeated() {
        assertEquals(listOf(DIAL_INTENT, FYT), chain(Probe(fyt = true), DIAL_INTENT))
    }

    @Test fun simLineOfTheHeadUnitIsNeverUsed() {
        // Без Bluetooth-линии способ TELECOM в авто-цепочку не попадает.
        assertFalse(TELECOM in chain(Probe(callHandlers = listOf("com.android.server.telecom")), AUTO))
    }

    @Test fun bluetoothPackagesAreRecognised() {
        listOf("com.syu.bt", "com.microntek.bluetooth", "com.ts.bt", "com.zjinnova.btphone", "com.hct.bluetoothphone")
            .forEach { assertTrue(it, isBtPackage(it)) }
        listOf("com.android.dialer", "com.google.android.dialer", "com.android.phone", "com.android.server.telecom", "app.shlagbaum.auto", "com.whatsapp")
            .forEach { assertFalse(it, isBtPackage(it)) }
    }
}
