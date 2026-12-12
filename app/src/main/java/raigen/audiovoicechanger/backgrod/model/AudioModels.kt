package raigen.audiovoicechanger.backgrod.model

import android.net.Uri
import kotlinx.serialization.Serializable

data class AudioItem(
    val id: Long,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val uri: Uri,
    val isImported: Boolean = false
)

enum class AudioBoostMode(
    val id: Int,
    val label: String,
    val bassDb: Float,
    val trebleDb: Float,
    val gain: Float
) {
    NORMAL(0, "Normal", 0f, 0f, 1.0f),
    BASS(1, "Bass+", 8.5f, 1.5f, 1.25f),
    DJ(2, "DJ Club", 6.5f, 5.5f, 1.35f),
    LOUD(3, "Max Loud", 5.0f, 4.0f, 1.65f)
}

@Serializable
data class VoiceParams(
    val pitchSt: Float = 0f,
    val formantSt: Float = 0f,
    val gateDb: Int = -80,
    val hpHz: Int = 45,
    val softness: Float = 0f,
    val bassDb: Float = 0f,
    val ringHz: Int = 0,
    val echoMix: Float = 0f,
    val drive: Float = 0f,
    val radioBand: Boolean = false,
    val gain: Float = 1.5f
)

data class VoicePreset(
    val id: String,
    val name: String,
    val tag: String,
    val params: VoiceParams
)

object VoicePresets {
    val ALL: List<VoicePreset> = listOf(
        VoicePreset(
            id = "normal",
            name = "Normal",
            tag = "Original",
            params = VoiceParams(
                pitchSt = 0f, formantSt = 0f, gateDb = -80, hpHz = 45,
                softness = 0f, bassDb = 0f, ringHz = 0, echoMix = 0f,
                drive = 0f, radioBand = false, gain = 1.5f
            )
        ),
        VoicePreset(
            id = "female",
            name = "Female",
            tag = "Natural Girl",
            params = VoiceParams(
                pitchSt = 7.5f, formantSt = 2.6f, gateDb = -80, hpHz = 130,
                softness = 0.28f, bassDb = -2.0f, ringHz = 0, echoMix = 0f,
                drive = 0f, radioBand = false, gain = 1.75f
            )
        ),
        VoicePreset(
            id = "sweet_girl",
            name = "Sweet Girl",
            tag = "Young / Soft",
            params = VoiceParams(
                pitchSt = 8.75f, formantSt = 3.4f, gateDb = -80, hpHz = 160,
                softness = 0.40f, bassDb = -3.5f, ringHz = 0, echoMix = 0.05f,
                drive = 0f, radioBand = false, gain = 1.8f
            )
        ),
        VoicePreset(
            id = "mature_girl",
            name = "Mature Girl",
            tag = "Calm / Deep",
            params = VoiceParams(
                pitchSt = 6.0f, formantSt = 2.0f, gateDb = -80, hpHz = 115,
                softness = 0.20f, bassDb = -1.0f, ringHz = 0, echoMix = 0f,
                drive = 0f, radioBand = false, gain = 1.7f
            )
        ),
        VoicePreset(
            id = "child",
            name = "Child",
            tag = "Kid Voice",
            params = VoiceParams(
                pitchSt = 10.25f, formantSt = 5.0f, gateDb = -80, hpHz = 195,
                softness = 0.25f, bassDb = -5.0f, ringHz = 0, echoMix = 0f,
                drive = 0f, radioBand = false, gain = 1.85f
            )
        ),
        VoicePreset(
            id = "anime",
            name = "Anime Girl",
            tag = "Cute / Bright",
            params = VoiceParams(
                pitchSt = 9.75f, formantSt = 4.0f, gateDb = -80, hpHz = 180,
                softness = 0.35f, bassDb = -4.0f, ringHz = 0, echoMix = 0.06f,
                drive = 0f, radioBand = false, gain = 1.8f
            )
        ),
        VoicePreset(
            id = "deep_male",
            name = "Deep Male",
            tag = "Heavy Bass",
            params = VoiceParams(
                pitchSt = -3.5f, formantSt = -1.8f, gateDb = -80, hpHz = 45,
                softness = 0f, bassDb = 4.5f, ringHz = 0, echoMix = 0f,
                drive = 0.06f, radioBand = false, gain = 1.65f
            )
        ),
        VoicePreset(
            id = "monster",
            name = "Monster",
            tag = "Demon Boss",
            params = VoiceParams(
                pitchSt = -7.0f, formantSt = -4.6f, gateDb = -80, hpHz = 35,
                softness = 0f, bassDb = 7.0f, ringHz = 22, echoMix = 0.22f,
                drive = 0.32f, radioBand = false, gain = 1.85f
            )
        ),
        VoicePreset(
            id = "robot",
            name = "Robot",
            tag = "Cyborg AI",
            params = VoiceParams(
                pitchSt = -0.5f, formantSt = 1.0f, gateDb = -80, hpHz = 110,
                softness = 0f, bassDb = -1.0f, ringHz = 86, echoMix = 0.16f,
                drive = 0.18f, radioBand = false, gain = 1.75f
            )
        ),
        VoicePreset(
            id = "radio",
            name = "Army Radio",
            tag = "Walkie-Talkie",
            params = VoiceParams(
                pitchSt = 0f, formantSt = 0f, gateDb = -80, hpHz = 330,
                softness = 0f, bassDb = -9.0f, ringHz = 0, echoMix = 0f,
                drive = 0.30f, radioBand = true, gain = 1.9f
            )
        )
    )

    fun byId(id: String): VoicePreset = ALL.firstOrNull { it.id == id } ?: ALL.first()
}

data class SoundClip(
    val id: String,
    val title: String,
    val category: String,
    val durationSec: Int,
    val isLocal: Boolean = false,
    val uriString: String? = null,
    val toneHz: Float = 440f,
    val toneMode: String = "chime",
    val plays: Int = 0,
    val likes: Int = 0,
    val favorites: Int = 0,
    val isLiked: Boolean = false,
    val isFavorite: Boolean = false
)

enum class InjectMethod(val id: String, val label: String) {
    SHIZUKU("shizuku", "Shizuku (No Root)"),
    ROOT("root", "Root / KernelSU / Magisk")
}

data class ShizukuStatus(
    val appInstalled: Boolean = false,
    val binderAlive: Boolean = false,
    val permissionGranted: Boolean = false,
    val serviceBound: Boolean = false,
    val serviceUid: Int = -1,
    val statusDetail: String = "Checking Shizuku service..."
)

data class RootStatus(
    val suAvailable: Boolean = false,
    val suPath: String = "",
    val managerName: String = "None detected",
    val uid: Int = -1,
    val moduleInstalled: Boolean = false,
    val moduleRemovePending: Boolean = false,
    val daemonRunning: Boolean = false,
    val statusDetail: String = "Not checked yet"
)
