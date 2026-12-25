package cm.naxa.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test

class DeliveryRegisterLabelTest {
    @Test fun operationalStatusMatchesCourierAtEachStage() {
        val steps = mapOf(
            "available" to "À accepter", "accepted" to "Retrait à la pharmacie",
            "picked_up" to "En cours de livraison", "arrived" to "Remise au client",
            "delivered" to "Livrée", "failed" to "Incident signalé", "cancelled" to "Annulée",
            "unknown" to "Statut indisponible"
        )
        for ((status, label) in steps) {
            val row = JSONObject().put("statut", status)
            assertEquals(label, registerStatusLabel(Register.DELIVERIES, row))
            assertEquals(workLabel(row), registerStatusLabel(Register.PURCHASES, row))
        }
    }
}
