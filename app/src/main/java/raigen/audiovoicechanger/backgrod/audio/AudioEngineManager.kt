package raigen.audiovoicechanger.backgrod.audio

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import raigen.audiovoicechanger.backgrod.dsp.FormantVoiceProcessor
import raigen.audiovoicechanger.backgrod.model.AudioBoostMode
import raigen.audiovoicechanger.backgrod.model.AudioItem
import raigen.audiovoicechanger.backgrod.model.SoundClip
import raigen.audiovoicechanger.backgrod.model.VoiceParams
import raigen.audiovoicechanger.backgrod.model.VoicePresets

class AudioEngineManager(private val context: Context) {
    private val prefs = context.getSharedPreferences("raigen_audix_prefs", Context.MODE_PRIVATE)
    private val voiceProcessor = FormantVoiceProcessor(48000)

    private var mediaPlayer: MediaPlayer? = null
    private var bassBoost: BassBoost? = null
    private var equalizer: Equalizer? = null

    @Volatile
    private var micRunning = false
    private var micThread: Thread? = null

    @Volatile
    private var clipTrack: AudioTrack? = null
    private var clipPlayer: MediaPlayer? = null

    private val _tracks = MutableStateFlow<List<AudioItem>>(emptyList())
    val tracks: StateFlow<List<AudioItem>> = _tracks.asStateFlow()

    private val _currentTrack = MutableStateFlow<AudioItem?>(null)
    val currentTrack: StateFlow<AudioItem?> = _currentTrack.asStateFlow()

    private val _isPlaying = MutableStateFlow(false)
    val isPlaying: StateFlow<Boolean> = _isPlaying.asStateFlow()

    private val _isLooping = MutableStateFlow(false)
    val isLooping: StateFlow<Boolean> = _isLooping.asStateFlow()

    private val _positionMs = MutableStateFlow(0L)
    val positionMs: StateFlow<Long> = _positionMs.asStateFlow()

    private val _durationMs = MutableStateFlow(0L)
    val durationMs: StateFlow<Long> = _durationMs.asStateFlow()

    private val _boostMode = MutableStateFlow(AudioBoostMode.NORMAL)
    val boostMode: StateFlow<AudioBoostMode> = _boostMode.asStateFlow()

    private val _voiceFxEnabled = MutableStateFlow(true)
    val voiceFxEnabled: StateFlow<Boolean> = _voiceFxEnabled.asStateFlow()

    private val _localMonitor = MutableStateFlow(false)
    val localMonitor: StateFlow<Boolean> = _localMonitor.asStateFlow()

    private val _speakerRoute = MutableStateFlow(true)
    val speakerRoute: StateFlow<Boolean> = _speakerRoute.asStateFlow()

    private val _stereoMode = MutableStateFlow(true)
    val stereoMode: StateFlow<Boolean> = _stereoMode.asStateFlow()

    private val _activePresetId = MutableStateFlow("normal")
    val activePresetId: StateFlow<String> = _activePresetId.asStateFlow()

    private val _voiceParams = MutableStateFlow(VoicePresets.byId("normal").params)
    val voiceParams: StateFlow<VoiceParams> = _voiceParams.asStateFlow()

    private val _audioLevel = MutableStateFlow(0f)
    val audioLevel: StateFlow<Float> = _audioLevel.asStateFlow()

    private val _playingClipId = MutableStateFlow<String?>(null)
    val playingClipId: StateFlow<String?> = _playingClipId.asStateFlow()

    private val _lastError = MutableStateFlow<String?>(null)
    val lastError: StateFlow<String?> = _lastError.asStateFlow()

    private val _clips = MutableStateFlow(defaultSoundboardClips())
    val clips: StateFlow<List<SoundClip>> = _clips.asStateFlow()

    init {
        loadSavedLocalClips()
        loadSavedImportedTracks()
    }

    fun hasAudioPermission(): Boolean {
        val readPerm = if (Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, readPerm) == PackageManager.PERMISSION_GRANTED
    }

    fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun refreshLocalAudioLibrary() {
        val list = mutableListOf<AudioItem>()
        if (hasAudioPermission()) {
            val projection = arrayOf(
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.DURATION
            )
            runCatching {
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    "${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} > 2000",
                    null,
                    "${MediaStore.Audio.Media.DATE_ADDED} DESC"
                )?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val title = cursor.getString(titleCol) ?: "Unknown Track"
                        val artist = cursor.getString(artistCol)?.takeIf { it != "<unknown>" } ?: "Local Audio"
                        val dur = cursor.getLong(durCol)
                        val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                        list.add(AudioItem(id, title, artist, dur, uri, isImported = false))
                    }
                }
            }
        }
        val imported = loadSavedImportedTracksList()
        _tracks.value = imported + list
    }

    fun importAudioUri(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val title = resolveDisplayName(uri)
        val item = AudioItem(
            id = System.currentTimeMillis(),
            title = title,
            artist = "Imported Audio",
            durationMs = 0L,
            uri = uri,
            isImported = true
        )
        val updated = listOf(item) + _tracks.value.filterNot { it.uri == uri }
        _tracks.value = updated
        saveImportedTracksList(updated.filter { it.isImported })
    }

    fun renameImportedTrack(item: AudioItem, newName: String) {
        val clean = newName.trim()
        if (clean.isEmpty()) return
        val updated = _tracks.value.map { if (it.id == item.id) it.copy(title = clean) else it }
        _tracks.value = updated
        saveImportedTracksList(updated.filter { it.isImported })
    }

    fun deleteImportedTrack(item: AudioItem) {
        val updated = _tracks.value.filterNot { it.id == item.id }
        _tracks.value = updated
        saveImportedTracksList(updated.filter { it.isImported })
    }

    fun playTrack(item: AudioItem) {
        stopMusic()
        _currentTrack.value = item
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, item.uri)
                isLooping = _isLooping.value
                prepare()
                start()
                setOnCompletionListener {
                    if (!_isLooping.value) {
                        _isPlaying.value = false
                        _audioLevel.value = 0f
                        playAdjacentTrack(1)
                    }
                }
            }
            mediaPlayer = mp
            _durationMs.value = mp.duration.toLong().coerceAtLeast(1L)
            _positionMs.value = 0L
            _isPlaying.value = true
            _lastError.value = null
            attachAudioEffects(mp.audioSessionId)
        }.onFailure { err ->
            _isPlaying.value = false
            _lastError.value = "Cannot play track: ${err.localizedMessage ?: "Unsupported format"}"
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer
        if (mp == null) {
            _tracks.value.firstOrNull()?.let { playTrack(it) }
            return
        }
        runCatching {
            if (mp.isPlaying) {
                mp.pause()
                _isPlaying.value = false
                _audioLevel.value = 0f
            } else {
                mp.start()
                _isPlaying.value = true
            }
        }
    }

    fun seekTo(ms: Long) {
        runCatching {
            mediaPlayer?.seekTo(ms.toInt())
            _positionMs.value = ms
        }
    }

    fun toggleLoop() {
        val next = !_isLooping.value
        _isLooping.value = next
        runCatching { mediaPlayer?.isLooping = next }
    }

    fun playAdjacentTrack(delta: Int) {
        val list = _tracks.value
        if (list.isEmpty()) return
        val cur = _currentTrack.value
        val idx = list.indexOfFirst { it.id == cur?.id }.let { if (it < 0) 0 else it }
        val nextIdx = (idx + delta + list.size) % list.size
        playTrack(list[nextIdx])
    }

    fun pollPlaybackProgress() {
        val mp = mediaPlayer ?: return
        runCatching {
            if (mp.isPlaying) {
                _positionMs.value = mp.currentPosition.toLong()
                val t = System.currentTimeMillis() / 160.0
                val modeBoost = when (_boostMode.value) {
                    AudioBoostMode.NORMAL -> 0.55f
                    AudioBoostMode.BASS -> 0.78f
                    AudioBoostMode.DJ -> 0.85f
                    AudioBoostMode.LOUD -> 0.96f
                }
                _audioLevel.value = (0.35f + 0.55f * abs(sin(t).toFloat())) * modeBoost
            }
        }
    }

    fun cycleBoostMode() {
        val modes = AudioBoostMode.entries
        val next = modes[(_boostMode.value.ordinal + 1) % modes.size]
        setBoostMode(next)
    }

    fun setBoostMode(mode: AudioBoostMode) {
        _boostMode.value = mode
        mediaPlayer?.let { attachAudioEffects(it.audioSessionId) }
    }

    private fun attachAudioEffects(sessionId: Int) {
        releaseEffects()
        val mode = _boostMode.value
        runCatching {
            bassBoost = BassBoost(0, sessionId).apply {
                val strength = ((mode.bassDb / 10f) * 1000f).toInt().coerceIn(0, 1000)
                setStrength(strength.toShort())
                enabled = strength > 0
            }
            equalizer = Equalizer(0, sessionId).apply {
                val bands = numberOfBands.toInt()
                val range = bandLevelRange
                val minLvl = range[0].toInt()
                val maxLvl = range[1].toInt()
                for (b in 0 until bands) {
                    val level = when {
                        b == 0 -> ((mode.bassDb / 10f) * maxLvl).toInt()
                        b == bands - 1 -> ((mode.trebleDb / 10f) * maxLvl).toInt()
                        else -> ((mode.gain - 1f) * 400f).toInt()
                    }.coerceIn(minLvl, maxLvl)
                    setBandLevel(b.toShort(), level.toShort())
                }
                enabled = mode != AudioBoostMode.NORMAL
            }
        }
    }

    private fun releaseEffects() {
        runCatching { bassBoost?.release() }
        runCatching { equalizer?.release() }
        bassBoost = null
        equalizer = null
    }

    fun stopMusic() {
        releaseEffects()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        _isPlaying.value = false
        _positionMs.value = 0L
        _audioLevel.value = 0f
    }

    fun selectVoicePreset(presetId: String) {
        val preset = VoicePresets.byId(presetId)
        _activePresetId.value = preset.id
        _voiceParams.value = preset.params
    }

    fun updateVoiceParams(params: VoiceParams) {
        _voiceParams.value = params
    }

    fun setVoiceFxEnabled(enabled: Boolean) {
        _voiceFxEnabled.value = enabled
    }

    fun setLocalMonitor(enabled: Boolean) {
        _localMonitor.value = enabled
        if (enabled) {
            startMicLoopbackMonitor()
        } else {
            stopMicLoopbackMonitor()
        }
    }

    fun setSpeakerRoute(enabled: Boolean) {
        _speakerRoute.value = enabled
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        runCatching {
            @Suppress("DEPRECATION")
            am.isSpeakerphoneOn = enabled
        }
    }

    fun setStereoMode(enabled: Boolean) {
        _stereoMode.value = enabled
    }

    fun maxMediaVolume(): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        return runCatching {
            val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            am.setStreamVolume(AudioManager.STREAM_MUSIC, max, 0)
            true
        }.getOrDefault(false)
    }

    private fun startMicLoopbackMonitor() {
        if (micRunning || !hasMicPermission()) return
        micRunning = true
        voiceProcessor.reset()
        micThread = thread(name = "AudixVoiceMonitor") {
            val rate = 48000
            val minRec = AudioRecord.getMinBufferSize(
                rate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            var rec: AudioRecord? = null
            var track: AudioTrack? = null
            try {
                rec = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    rate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minRec * 2
                )
                val minOut = AudioTrack.getMinBufferSize(
                    rate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(rate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .build()
                    )
                    .setBufferSizeInBytes(minOut * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                if (rec.state != AudioRecord.STATE_INITIALIZED) {
                    _lastError.value = "Microphone hardware failed to initialize"
                    _localMonitor.value = false
                    return@thread
                }
                rec.startRecording()
                track.play()

                val inBuf = ShortArray(512)
                val outBuf = ShortArray(512)
                while (micRunning && _localMonitor.value) {
                    val read = rec.read(inBuf, 0, inBuf.size)
                    if (read > 0) {
                        val level = voiceProcessor.processMonoFrame(
                            input = inBuf,
                            output = outBuf,
                            count = read,
                            params = _voiceParams.value,
                            bypass = !_voiceFxEnabled.value
                        )
                        _audioLevel.value = level
                        track.write(outBuf, 0, read)
                    }
                }
            } catch (t: Throwable) {
                _lastError.value = "Voice monitor error: ${t.localizedMessage}"
                _localMonitor.value = false
            } finally {
                micRunning = false
                runCatching { rec?.stop(); rec?.release() }
                runCatching { track?.stop(); track?.release() }
                _audioLevel.value = 0f
            }
        }
    }

    fun stopMicLoopbackMonitor() {
        micRunning = false
        micThread = null
    }

    fun playClip(clip: SoundClip) {
        stopClip()
        _playingClipId.value = clip.id
        incrementClipPlay(clip.id)

        if (clip.uriString != null) {
            runCatching {
                val mp = MediaPlayer().apply {
                    setDataSource(context, Uri.parse(clip.uriString))
                    prepare()
                    start()
                    setOnCompletionListener {
                        _playingClipId.value = null
                        _audioLevel.value = 0f
                    }
                }
                clipPlayer = mp
            }.onFailure {
                _playingClipId.value = null
                _lastError.value = "Could not play clip: ${it.localizedMessage}"
            }
        } else {
            thread(name = "AudixSynthClip") {
                playSynthesizedClip(clip)
            }
        }
    }

    private fun playSynthesizedClip(clip: SoundClip) {
        val rate = 44100
        val durSec = clip.durationSec.coerceIn(1, 3)
        val totalSamples = rate * durSec
        val pcm = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / rate
            val env = exp(-t * 2.2).toFloat() * sin(PI * (i.toDouble() / totalSamples)).toFloat().coerceAtLeast(0.15f)
            val wave = when (clip.toneMode) {
                "siren" -> {
                    val f = clip.toneHz + 240f * sin(2.0 * PI * 4.0 * t).toFloat()
                    sin(2.0 * PI * f * t).toFloat()
                }
                "bass" -> {
                    val f = clip.toneHz * exp(-t * 1.4).toFloat().coerceAtLeast(45f)
                    (sin(2.0 * PI * f * t) + 0.4 * sin(2.0 * PI * f * 2.0 * t)).toFloat()
                }
                "laser" -> {
                    val f = clip.toneHz * (1.8f - 1.3f * (i.toFloat() / totalSamples))
                    sin(2.0 * PI * f * t).toFloat()
                }
                else -> {
                    (sin(2.0 * PI * clip.toneHz * t) * 0.65 +
                        sin(2.0 * PI * clip.toneHz * 1.5 * t) * 0.35).toFloat()
                }
            }
            pcm[i] = (wave * env * 22000f).toInt().coerceIn(-32767, 32767).toShort()
        }

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()
        clipTrack = track
        runCatching {
            track.write(pcm, 0, pcm.size)
            track.play()
            _audioLevel.value = 0.85f
            Thread.sleep((durSec * 1000L).coerceAtMost(2500L))
        }
        runCatching {
            track.stop()
            track.release()
        }
        if (_playingClipId.value == clip.id) {
            _playingClipId.value = null
            _audioLevel.value = 0f
        }
    }

    fun stopClip() {
        runCatching {
            clipPlayer?.stop()
            clipPlayer?.release()
        }
        clipPlayer = null
        runCatching {
            clipTrack?.stop()
            clipTrack?.release()
        }
        clipTrack = null
        _playingClipId.value = null
        _audioLevel.value = 0f
    }

    fun toggleClipFavorite(clipId: String) {
        _clips.value = _clips.value.map { clip ->
            if (clip.id == clipId) {
                val nextFav = !clip.isFavorite
                clip.copy(
                    isFavorite = nextFav,
                    favorites = (clip.favorites + if (nextFav) 1 else -1).coerceAtLeast(0)
                )
            } else clip
        }
    }

    fun toggleClipLike(clipId: String) {
        _clips.value = _clips.value.map { clip ->
            if (clip.id == clipId) {
                val nextLike = !clip.isLiked
                clip.copy(
                    isLiked = nextLike,
                    likes = (clip.likes + if (nextLike) 1 else -1).coerceAtLeast(0)
                )
            } else clip
        }
    }

    private fun incrementClipPlay(clipId: String) {
        _clips.value = _clips.value.map { clip ->
            if (clip.id == clipId) clip.copy(plays = clip.plays + 1) else clip
        }
    }

    fun addLocalClip(uri: Uri, customTitle: String) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val name = customTitle.trim().ifEmpty { resolveDisplayName(uri) }
        val newClip = SoundClip(
            id = "local_${System.currentTimeMillis()}",
            title = name,
            category = "Local",
            durationSec = 3,
            isLocal = true,
            uriString = uri.toString(),
            plays = 0,
            likes = 0
        )
        _clips.value = listOf(newClip) + _clips.value
        saveLocalClips()
    }

    fun renameLocalClip(clipId: String, newTitle: String) {
        val clean = newTitle.trim()
        if (clean.isEmpty()) return
        _clips.value = _clips.value.map { if (it.id == clipId && it.isLocal) it.copy(title = clean) else it }
        saveLocalClips()
    }

    fun deleteLocalClip(clipId: String) {
        _clips.value = _clips.value.filterNot { it.id == clipId && it.isLocal }
        saveLocalClips()
    }

    private fun resolveDisplayName(uri: Uri): String {
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) {
                    return c.getString(idx).substringBeforeLast('.')
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Audio Clip"
    }

    private fun saveLocalClips() {
        val encoded = _clips.value.filter { it.isLocal }.joinToString("\n") {
            "${it.id}|${it.title.replace("|", " ")}|${it.uriString ?: ""}"
        }
        prefs.edit().putString("local_clips_v2", encoded).apply()
    }

    private fun loadSavedLocalClips() {
        val raw = prefs.getString("local_clips_v2", null).orEmpty()
        if (raw.isBlank()) return
        val locals = raw.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size >= 3) {
                SoundClip(
                    id = p[0],
                    title = p[1],
                    category = "Local",
                    durationSec = 3,
                    isLocal = true,
                    uriString = p[2]
                )
            } else null
        }
        _clips.value = locals + _clips.value
    }

    private fun saveImportedTracksList(items: List<AudioItem>) {
        val encoded = items.joinToString("\n") {
            "${it.id}|${it.title.replace("|", " ")}|${it.uri}"
        }
        prefs.edit().putString("imported_tracks_v2", encoded).apply()
    }

    private fun loadSavedImportedTracks() {
        _tracks.value = loadSavedImportedTracksList()
    }

    private fun loadSavedImportedTracksList(): List<AudioItem> {
        val raw = prefs.getString("imported_tracks_v2", null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size >= 3) {
                AudioItem(
                    id = p[0].toLongOrNull() ?: System.currentTimeMillis(),
                    title = p[1],
                    artist = "Imported Audio",
                    durationMs = 0L,
                    uri = Uri.parse(p[2]),
                    isImported = true
                )
            } else null
        }
    }

    fun release() {
        stopMicLoopbackMonitor()
        stopClip()
        stopMusic()
    }

    companion object {
        fun defaultSoundboardClips(): List<SoundClip> = listOf(
            SoundClip("c1", "Headshot Chime", "Gaming", 2, toneHz = 780f, toneMode = "chime", plays = 1420, likes = 310, favorites = 98),
            SoundClip("c2", "Airhorn Drop", "Meme", 2, toneHz = 420f, toneMode = "siren", plays = 2890, likes = 640, favorites = 215),
            SoundClip("c3", "Sub Bass Boom", "Gaming", 2, toneHz = 110f, toneMode = "bass", plays = 1980, likes = 480, favorites = 175),
            SoundClip("c4", "Cyber Laser FX", "Anime", 2, toneHz = 920f, toneMode = "laser", plays = 1140, likes = 275, favorites = 88),
            SoundClip("c5", "Squad Victory Cue", "Gaming", 2, toneHz = 660f, toneMode = "chime", plays = 2310, likes = 520, favorites = 192),
            SoundClip("c6", "Tactical Alert", "Radio", 2, toneHz = 540f, toneMode = "siren", plays = 890, likes = 190, favorites = 64),
            SoundClip("c7", "Anime Sparkle", "Anime", 2, toneHz = 1080f, toneMode = "chime", plays = 1670, likes = 412, favorites = 154),
            SoundClip("c8", "Boss Entrance 808", "Meme", 2, toneHz = 95f, toneMode = "bass", plays = 1530, likes = 365, favorites = 120)
        )
    }
}
