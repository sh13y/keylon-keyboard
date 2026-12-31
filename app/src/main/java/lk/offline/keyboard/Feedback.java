package lk.offline.keyboard;

import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.VibrationEffect;
import android.os.Vibrator;

/** The sound and the vibration of a key press. Both are off until switched on in Settings. */
final class Feedback {
    static final String[] SOUNDS = {"Disabled", "Phone default", "Soft", "Click", "Wood", "Bubble"};
    private static final int[] FILES = {0, 0, R.raw.key_soft, R.raw.key_click, R.raw.key_wood, R.raw.key_bubble};

    private final Context context;
    private int sound, loaded, vibrate;
    private float volume;
    private SoundPool pool;
    private int sample;

    Feedback(Context context) { this.context = context; }

    void apply(SharedPreferences p) {
        sound = Math.max(0, Math.min(SOUNDS.length - 1, p.getInt("sound", 0)));
        volume = p.getInt("volume", 100) / 100f;
        vibrate = p.getInt("vibrate", 0);
        if (FILES[sound] == 0 || sound == loaded) return;
        if (pool == null) {
            pool = new SoundPool.Builder().setMaxStreams(4).setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
        } else {
            pool.unload(sample);
        }
        sample = pool.load(context, FILES[sound], 1);
        loaded = sound;
    }

    void key(int code) {
        buzz(vibrate);
        if (sound == 0 || volume == 0) return;
        AudioManager audio = context.getSystemService(AudioManager.class);
        if (audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return;        // the phone is on silent
        if (sound == 1) {
            audio.playSoundEffect(code == KeyboardView.SPACE ? AudioManager.FX_KEYPRESS_SPACEBAR : code == KeyboardView.DELETE ? AudioManager.FX_KEYPRESS_DELETE
                    : code == KeyboardView.ENTER ? AudioManager.FX_KEYPRESS_RETURN : AudioManager.FX_KEYPRESS_STANDARD, volume);
        } else if (pool != null) {
            float pitch = code == KeyboardView.SPACE ? 0.8f : code == KeyboardView.DELETE || code == KeyboardView.ENTER ? 0.9f : 1;
            pool.play(sample, volume, volume, 1, 0, pitch);
        }
    }

    /** A long press or a gesture was noticed. */
    void strong() { buzz(vibrate == 0 ? 0 : vibrate + 10); }

    private void buzz(int ms) {
        if (ms <= 0) return;
        Vibrator v = context.getSystemService(Vibrator.class);
        if (v != null && v.hasVibrator()) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
    }

    void close() {
        if (pool != null) pool.release();
        pool = null;
        loaded = 0;
    }
}
