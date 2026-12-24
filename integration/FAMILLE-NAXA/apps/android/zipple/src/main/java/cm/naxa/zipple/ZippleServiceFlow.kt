package cm.naxa.zipple

internal object ZippleServiceFlow {
    fun pointAction(space: String, pickup: Boolean): String =
        if (space == "snack_bar" && pickup) "pickup_create" else "table_create"

    fun nextLine(state: String, orderStatus: String, orderId: String, itemId: String,
                 canManage: Boolean, canServe: Boolean): String? {
        if (orderStatus == "cancelled" || orderId.isBlank() || itemId.isBlank()) return null
        val next = when (state) {
            "received" -> "preparing"
            "preparing" -> "ready"
            "ready" -> "served"
            else -> return null
        }
        return next.takeIf { canManage || (canServe && it == "served") }
    }
}
