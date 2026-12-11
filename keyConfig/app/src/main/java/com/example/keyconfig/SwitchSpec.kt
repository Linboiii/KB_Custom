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

    private val weightNorm: Float
        get() = (springWeight - MIN_WEIGHT).toFloat() / (MAX_WEIGHT - MIN_WEIGHT)

    fun actuationForce(): Int = springWeight

    fun bottomOutForce(): Int = (springWeight * 1.22f + when (type) {
        SwitchType.LINEAR -> 0f
        SwitchType.TACTILE -> 6f
        SwitchType.CLICKY -> 9f
    }).toInt()

    fun preTravelMm(): Float = when (type) {
        SwitchType.LINEAR -> 2.0f
        SwitchType.TACTILE -> 1.8f
        SwitchType.CLICKY -> 2.2f
    }

    fun totalTravelMm(): Float = 4.0f

    fun thock(): Float = (0.25f + when (housing) {
        SwitchHousing.NYLON -> 0.35f
        SwitchHousing.UHMWPE -> 0.3f
        SwitchHousing.POM -> 0.2f
        SwitchHousing.POLYCARBONATE -> 0f
    } + (if (isFilmed) 0.1f else 0f) + (if (isLubed) 0.1f else 0f) + 0.1f * weightNorm -
        (if (type == SwitchType.CLICKY) 0.2f else 0f)).coerceIn(0.05f, 1f)

    fun clack(): Float = (0.15f + when (housing) {
        SwitchHousing.POLYCARBONATE -> 0.5f
        SwitchHousing.POM -> 0.3f
        SwitchHousing.UHMWPE -> 0.15f
        SwitchHousing.NYLON -> 0.1f
    } + (if (type == SwitchType.CLICKY) 0.35f else 0f) - (if (isLubed) 0.1f else 0f) -
        (if (stem == SwitchStem.LY) 0f else 0.05f)).coerceIn(0.05f, 1f)

    fun smoothness(): Float = (0.35f + (if (isLubed) 0.35f else 0f) + when (stem) {
        SwitchStem.POM -> 0.15f
        SwitchStem.UHMWPE -> 0.2f
        SwitchStem.LY -> 0.1f
        SwitchStem.NYLON -> -0.05f
    } + when (type) {
        SwitchType.LINEAR -> 0.1f
        SwitchType.TACTILE -> -0.05f
        SwitchType.CLICKY -> -0.1f
    }).coerceIn(0.05f, 1f)

    fun tactility(): Float = (when (type) {
        SwitchType.LINEAR -> 0.05f
        SwitchType.TACTILE -> 0.72f
        SwitchType.CLICKY -> 0.88f
    } + 0.1f * weightNorm).coerceIn(0.05f, 1f)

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
