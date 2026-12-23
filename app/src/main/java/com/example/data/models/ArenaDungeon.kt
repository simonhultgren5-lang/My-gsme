package com.example.data.models

/** The look of a place: colours for the floor and the light. */
enum class ArenaDungeon(
    val displayName: String,
    val shortName: String,
    val floorHex: Long,
    val floorCenterHex: Long,
    val accentHex: Long,
    val secondaryHex: Long
) {
    MOLTEN_FOUNDRY(
        displayName = "Molten Foundry",
        shortName = "Foundry",
        floorHex = 0xFF181C2A,
        floorCenterHex = 0xFF282230,
        accentHex = 0xFFFF8A2B,
        secondaryHex = 0xFFFFB347
    ),
    FROSTSPIRE_SANCTUM(
        displayName = "Frostspire Sanctum",
        shortName = "Frostspire",
        floorHex = 0xFF131D2C,
        floorCenterHex = 0xFF1B3046,
        accentHex = 0xFF4CC9FF,
        secondaryHex = 0xFF2CE5F5
    ),
    ABYSSAL_CRYPT(
        displayName = "Abyssal Crypt",
        shortName = "Crypt",
        floorHex = 0xFF171326,
        floorCenterHex = 0xFF2A1D42,
        accentHex = 0xFFA77BFF,
        secondaryHex = 0xFFFF4B62
    )
}
