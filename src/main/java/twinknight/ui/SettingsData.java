package twinknight.ui;

public class SettingsData {

    private boolean musicEnabled = true;
    private boolean soundEnabled = true;
    private boolean musicLoop = true;

    private double musicVolume = 0.50;
    private double soundVolume = 0.80;

    private String selectedTrack = "Mozart Piano Sonata No 16";

    public boolean isMusicEnabled() {
        return musicEnabled;
    }

    public void setMusicEnabled(boolean musicEnabled) {
        this.musicEnabled = musicEnabled;
    }

    public boolean isSoundEnabled() {
        return soundEnabled;
    }

    public void setSoundEnabled(boolean soundEnabled) {
        this.soundEnabled = soundEnabled;
    }

    public boolean isMusicLoop() {
        return musicLoop;
    }

    public void setMusicLoop(boolean musicLoop) {
        this.musicLoop = musicLoop;
    }

    public double getMusicVolume() {
        return musicVolume;
    }

    public void setMusicVolume(double musicVolume) {
        if (musicVolume < 0.0) musicVolume = 0.0;
        if (musicVolume > 1.0) musicVolume = 1.0;
        this.musicVolume = musicVolume;
    }

    public double getSoundVolume() {
        return soundVolume;
    }

    public void setSoundVolume(double soundVolume) {
        if (soundVolume < 0.0) soundVolume = 0.0;
        if (soundVolume > 1.0) soundVolume = 1.0;
        this.soundVolume = soundVolume;
    }

    public String getSelectedTrack() {
        return selectedTrack;
    }

    public void setSelectedTrack(String selectedTrack) {
        if (selectedTrack != null && !selectedTrack.isBlank()) {
            this.selectedTrack = selectedTrack;
        }
    }
}