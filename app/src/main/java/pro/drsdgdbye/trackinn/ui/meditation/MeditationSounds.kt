package pro.drsdgdbye.trackinn.ui.meditation

import pro.drsdgdbye.trackinn.R

internal enum class MeditationSound(val key: String, val audio: Int, val label: Int) {
    START("meditation_start", R.raw.meditation_start, R.string.sound_start),
    END("meditation_end", R.raw.meditation_end, R.string.sound_end),
    CHECKPOINT("meditation_checkpoint", R.raw.meditation_checkpoint, R.string.sound_checkpoint),
    BOWL("meditation_tibetan_bowl", R.raw.meditation_tibetan_bowl, R.string.sound_tibetan_bowl),
    TEMPLE("meditation_temple_bell", R.raw.meditation_temple_bell, R.string.sound_temple_bell),
    DAITOKUJI("meditation_daitokuji_bell", R.raw.meditation_daitokuji_bell, R.string.sound_daitokuji_bell),
    PAISTE("meditation_paiste_gong", R.raw.meditation_paiste_gong, R.string.sound_paiste_gong);

    companion object {
        fun forKey(key: String?) = entries.firstOrNull { it.key == key } ?: START
    }
}
