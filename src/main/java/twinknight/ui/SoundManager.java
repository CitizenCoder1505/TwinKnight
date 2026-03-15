package twinknight.ui;

import javafx.scene.media.AudioClip;

import java.net.URL;

public class SoundManager {

    private static SoundManager instance;

    private final AudioClip moveSound;
    private final AudioClip captureSound;
    private final AudioClip checkSound;
    private final AudioClip promotionSound;

    private double volume = 0.85;
    private boolean enabled = true;

    private SoundManager() {
        moveSound = loadClip("/sound/move.mp3");
        captureSound = loadClip("/sound/capture.mp3");
        checkSound = loadClip("/sound/check.mp3");
        promotionSound = loadClip("/sound/promotion.mp3");
    }

    public static SoundManager getInstance() {
        if (instance == null) {
            instance = new SoundManager();
        }
        return instance;
    }

    private AudioClip loadClip(String resourcePath) {
        try {
            URL url = getClass().getResource(resourcePath);
            if (url == null) {
                System.out.println("Sound file not found: " + resourcePath);
                return null;
            }
            AudioClip clip = new AudioClip(url.toExternalForm());
            clip.setVolume(volume);
            return clip;
        } catch (Exception e) {
            System.out.println("Failed to load sound: " + resourcePath);
            e.printStackTrace();
            return null;
        }
    }

    private void play(AudioClip clip) {
        if (!enabled) return;
        if (clip == null) return;

        try {
            clip.setVolume(volume);
            clip.play();
        } catch (Exception e) {
            System.out.println("Failed to play sound.");
            e.printStackTrace();
        }
    }

    public void playMove() {
        play(moveSound);
    }

    public void playCapture() {
        play(captureSound);
    }

    public void playCheck() {
        play(checkSound);
    }

    public void playPromotion() {
        play(promotionSound);
    }

    public void setVolume(double volume) {
        if (volume < 0.0) volume = 0.0;
        if (volume > 1.0) volume = 1.0;
        this.volume = volume;
    }

    public double getVolume() {
        return volume;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isEnabled() {
        return enabled;
    }
}