package com.example.keyconfig

import com.example.keyconfig.data.remote.PresetDto

enum class SwitchType(val api: String, val blurb: String) {
    LINEAR("Linear", "Smooth all the way down, no bump."),
    TACTILE("Tactile", "A bump you can feel when the key actuates."),
    CLICKY("Clicky", "A bump plus an audible click.");

    companion object {
        fun fromApi(v: String?) = entries.firstOrNull { it.api.equals(v, ignoreCase = true) } ?: LINEAR
    }
}

enum class SwitchHousing(val api: String, val sound: String) {
    POLYCARBONATE("Polycarbonate", "bright, clacky"),
    NYLON("Nylon", "deep, muted"),
    POM("POM", "smooth, poppy"),
    UHMWPE("UHMWPE", "soft, creamy");

    companion object {
        fun fromApi(v: String?) = entries.firstOrNull { it.api.equals(v, ignoreCase = true) } ?: POLYCARBONATE
    }
}

enum class SwitchStem(val api: String, val feel: String) {
    POM("POM", "very smooth"),
    NYLON("Nylon", "slightly scratchy, full sound"),
    UHMWPE("UHMWPE", "slick and quiet"),
    LY("LY", "smooth with a sharp bottom-out");

    companion object {
        fun fromApi(v: String?) = entries.firstOrNull { it.api.equals(v, ignoreCase = true) } ?: POM
    }
}

data class SwitchSpec(
    val type: SwitchType = SwitchType.LINEAR,
    val housing: SwitchHousing = SwitchHousing.POLYCARBONATE,
    val stem: SwitchStem = SwitchStem.POM,
    val springWeight: Int = 55,
    val isLubed: Boolean = true,
    val isFilmed: Boolean = false
) {
    fun soundProfile(): String {
        val base = when {
            housing == SwitchHousing.NYLON || housing == SwitchHousing.UHMWPE -> "Deep thock"
            type == SwitchType.CLICKY -> "Sharp click"
            else -> "Crisp clack"
        }
        val extras = buildList {
            if (isLubed) add("smooth") else add("a little scratchy")
            if (isFilmed) add("no housing wobble")
        }
        return "$base · ${extras.joinToString(", ")}"
    }

    fun weightClass(): String = when {
        springWeight < 45 -> "Light"
        springWeight <= 62 -> "Medium"
        else -> "Heavy"
    }

    companion object {
        const val MIN_WEIGHT = 35
        const val MAX_WEIGHT = 80

        fun fromPreset(p: PresetDto) = SwitchSpec(
            type = SwitchType.fromApi(p.switchType),
            housing = SwitchHousing.fromApi(p.switchHousing),
            stem = SwitchStem.fromApi(p.switchStem),
            springWeight = (p.springWeight ?: 55).coerceIn(MIN_WEIGHT, MAX_WEIGHT),
            isLubed = p.isLubed ?: true,
            isFilmed = p.isFilmed ?: false
        )
    }
}
