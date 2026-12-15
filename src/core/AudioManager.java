package core;

import java.io.BufferedInputStream;
import java.io.InputStream;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.UnsupportedAudioFileException;

public final class AudioManager {
    public enum Track {
        INTRO_OUTRO("intro-outtro-music"),
        CUTSCENE("cut-scene-music"),
        MAP_1_2("map-1-2-music"),
        MAP_3("map-3-music");

        private final String baseName;

        Track(String baseName) {
            this.baseName = baseName;
        }
    }

    private static Clip currentClip;
    private static Track currentTrack;
    private static boolean muted = false;
    private static float volumeDb = -4.0f; // Giảm nhẹ âm lượng nền cho dễ chịu

    private AudioManager() { }

    public static synchronized void play(Track track) {
        if (track == null) {
            stop();
            return;
        }
        // Nếu bài này đang phát rồi thì giữ nguyên, không restart từ đầu
        if (track == currentTrack && currentClip != null && currentClip.isRunning()) {
            return;
        }

        stop();
        currentTrack = track;

        if (muted) {
            return;
        }

        Clip clip = loadClip(track.baseName);
        if (clip != null) {
            currentClip = clip;
            applyVolume(currentClip, volumeDb);
            currentClip.setFramePosition(0);
            currentClip.loop(Clip.LOOP_CONTINUOUSLY);
        }
    }

    public static synchronized void stop() {
        if (currentClip != null) {
            try {
                currentClip.stop();
                currentClip.close();
            } catch (Exception ignored) { }
            currentClip = null;
        }
        currentTrack = null;
    }

    public static synchronized void toggleMute() {
        setMuted(!muted);
    }

    public static synchronized void setMuted(boolean mute) {
        if (muted == mute) return;
        muted = mute;
        if (muted) {
            if (currentClip != null && currentClip.isRunning()) {
                currentClip.stop();
            }
        } else if (currentTrack != null) {
            Track resumeTrack = currentTrack;
            currentTrack = null;
            play(resumeTrack);
        }
    }

    public static boolean isMuted() {
        return muted;
    }

    private static Clip loadClip(String baseName) {
        String[] extensions = { ".wav", ".mp3" };
        for (String ext : extensions) {
            String path = "/res/audio/" + baseName + ext;
            try (InputStream raw = AudioManager.class.getResourceAsStream(path)) {
                if (raw == null) continue;
                try (BufferedInputStream buffered = new BufferedInputStream(raw);
                     AudioInputStream audioIn = AudioSystem.getAudioInputStream(buffered)) {
                    Clip clip = AudioSystem.getClip();
                    clip.open(audioIn);
                    return clip;
                }
            } catch (UnsupportedAudioFileException e) {
                System.err.println("[AudioManager] Định dạng chưa hỗ trợ (" + path
                        + "). Hãy chuyển file sang .wav (16-bit PCM).");
            } catch (Exception e) {
                System.err.println("[AudioManager] Không thể phát " + path + ": " + e.getMessage());
            }
        }
        return null;
    }

    private static void applyVolume(Clip clip, float db) {
        if (clip != null && clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
            FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
            float clamped = Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db));
            gain.setValue(clamped);
        }
    }
}