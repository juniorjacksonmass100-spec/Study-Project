package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.example.R
import java.io.File
import java.io.FileOutputStream

data class SoundInfo(
    val key: String,
    val displayName: String,
    val description: String,
    val resId: Int? = null,
    val customFilePath: String? = null
)

object SoundPlayer {
    private var mediaPlayer: MediaPlayer? = null

    val BUILT_IN_SOUNDS = listOf(
        SoundInfo("sound_soft_piano", "Soft Piano", "Gentle piano chord with warm resonance", R.raw.sound_soft_piano),
        SoundInfo("sound_gentle_bell", "Gentle Bell", "Clear harmonic bell chime", R.raw.sound_gentle_bell),
        SoundInfo("sound_morning_chime", "Morning Chime", "Bright uplifting morning triad arpeggio", R.raw.sound_morning_chime),
        SoundInfo("sound_cute_notification", "Cute Notification", "Playful two-tone reminder pop", R.raw.sound_cute_notification),
        SoundInfo("sound_digital_reminder", "Digital Reminder", "Crisp modern electronic prompt", R.raw.sound_digital_reminder),
        SoundInfo("sound_calm_melody", "Calm Melody", "Peaceful pentatonic soothing tone", R.raw.sound_calm_melody),
        SoundInfo("sound_classic_alarm", "Classic Alarm", "Rhythmic distinct reminder alert", R.raw.sound_classic_alarm),
        SoundInfo("sound_wake_up_melody", "Wake-Up Melody", "Soothing multi-harmonic wake up arpeggio", R.raw.sound_wake_up_melody)
    )

    fun getAllAvailableSounds(context: Context): List<SoundInfo> {
        val list = BUILT_IN_SOUNDS.toMutableList()
        val customDir = File(context.filesDir, "custom_sounds")
        if (customDir.exists()) {
            customDir.listFiles()?.forEach { file ->
                if (file.isFile && (file.extension.equals("mp3", true) ||
                            file.extension.equals("wav", true) ||
                            file.extension.equals("ogg", true) ||
                            file.extension.equals("m4a", true))
                ) {
                    list.add(
                        SoundInfo(
                            key = "custom_${file.name}",
                            displayName = file.nameWithoutExtension.replace('_', ' ').capitalizeWords(),
                            description = "Custom uploaded sound (${file.extension.uppercase()})",
                            customFilePath = file.absolutePath
                        )
                    )
                }
            }
        }
        return list
    }

    fun playSound(context: Context, soundKey: String) {
        stopSound()
        try {
            val sound = getAllAvailableSounds(context).find { it.key == soundKey }
                ?: BUILT_IN_SOUNDS.first()

            val mp = if (sound.customFilePath != null) {
                MediaPlayer().apply {
                    setDataSource(sound.customFilePath)
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .build()
                    )
                    prepare()
                }
            } else if (sound.resId != null) {
                MediaPlayer.create(context, sound.resId)
            } else {
                null
            }

            mp?.apply {
                setOnCompletionListener {
                    it.release()
                    if (mediaPlayer == it) mediaPlayer = null
                }
                start()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun stopSound() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            mediaPlayer = null
        }
    }

    fun saveCustomAudio(context: Context, sourceUri: Uri, originalName: String): String? {
        return try {
            val customDir = File(context.filesDir, "custom_sounds").apply { mkdirs() }
            val cleanName = originalName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val destFile = File(customDir, cleanName)

            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output)
                }
            }
            "custom_${destFile.name}"
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun String.capitalizeWords(): String =
        split(" ").joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
}
