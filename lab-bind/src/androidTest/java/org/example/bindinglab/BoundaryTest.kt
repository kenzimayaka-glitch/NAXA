package org.example.bindinglab

import android.os.Bundle
import android.util.Base64
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BoundaryTest {
    @Test fun holdBindingProof() {
        val i=InstrumentationRegistry.getInstrumentation()
        val args=InstrumentationRegistry.getArguments()
        val client=LocalBinding(i.targetContext)
        val proof=client.evidence("BIND",checkNotNull(args.getString("broker")))
        val result=Base64.encodeToString(proof.toString().toByteArray(),Base64.NO_WRAP)
        i.sendStatus(2,Bundle().apply { putString("binding_result",result) })
    }
}
