package cm.naxa.cotiz

private fun validDigits(value: String) = value.length <= 12 && value.all { it in '0'..'9' }

internal fun acceptPinEdit(previous: String, proposed: String): String =
    if (validDigits(proposed)) proposed else previous

internal fun canEnrollPin(value: String, minimum: Int): Boolean =
    minimum in 4..12 && value.length >= minimum && validDigits(value)
