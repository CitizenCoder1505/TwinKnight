package twinknight.ui;

import javafx.scene.media.Media;
import javafx.scene.media.MediaPlayer;

import java.net.URL;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class MusicManager {

    private static final MusicManager INSTANCE = new MusicManager();

    private final Map<String, String> trackMap = new LinkedHashMap<>();
    private final List<String> trackOrder = new ArrayList<>();

    private MediaPlayer player;
    private String currentTrackName;

    private boolean musicEnabled = true;
    private boolean loopEnabled = true;
    private double volume = 0.50;

    private MusicManager() {
        addTrack("Mozart Symphony 29: II", "/music/k201.mp3");
        addTrack("Mozart Piano Sonata 11: III", "/music/k331.mp3");
        addTrack("Mozart Piano and Wind Quintet: III", "/music/k452.mp3");
        addTrack("Mozart Eine Kleine Nachtmusik", "/music/k525.mp3");
        addTrack("Mozart Piano Sonata No 16", "/music/k545.mp3");
        addTrack("Beethoven Symphony No 5", "/music/symphony 5.mp3");
        addTrack("Beethoven Symphony No 9", "/music/symphony 9.mp3");
        addTrack("Debussy Clair de Lune", "/music/Clair De Lune.mp3");

        if (!trackOrder.isEmpty()) {
            currentTrackName = trackOrder.get(0);
        }
    }

    private void addTrack(String displayName, String resourcePath) {
        trackMap.put(displayName, resourcePath);
        trackOrder.add(displayName);
    }

    public static MusicManager getInstance() {
        return INSTANCE;
    }

    public List<String> getTrackNames() {
        return new ArrayList<>(trackOrder);
    }

    public String getCurrentTrackName() {
        return currentTrackName;
    }

    public boolean isMusicEnabled() {
        return musicEnabled;
    }

    public boolean isLoopEnabled() {
        return loopEnabled;
    }

    public double getVolume() {
        return volume;
    }

    public void setMusicEnabled(boolean musicEnabled) {
        this.musicEnabled = musicEnabled;

        if (!musicEnabled) {
            stop();
        } else {
            if (currentTrackName == null && !trackOrder.isEmpty()) {
                currentTrackName = trackOrder.get(0);
            }
            if (currentTrackName != null) {
                playTrack(currentTrackName);
            }
        }
    }

    public void setLoopEnabled(boolean loopEnabled) {
        this.loopEnabled = loopEnabled;
        if (player != null) {
            player.setCycleCount(loopEnabled ? MediaPlayer.INDEFINITE : 1);
        }
    }

    public void setVolume(double volume) {
        if (volume < 0.0) volume = 0.0;
        if (volume > 1.0) volume = 1.0;

        this.volume = volume;

        if (player != null) {
            player.setVolume(volume);
        }
    }

    public void playTrack(String trackName) {
        if (trackName == null || trackName.isBlank()) return;

        if (trackName.equals(currentTrackName) && player != null) {
            player.setVolume(volume);
            player.setCycleCount(loopEnabled ? MediaPlayer.INDEFINITE : 1);
            if (musicEnabled && player.getStatus() != MediaPlayer.Status.PLAYING) {
                player.play();
            }
            return;
        }

        currentTrackName = trackName;

        if (!musicEnabled) return;

        String path = trackMap.get(trackName);
        if (path == null) {
            System.out.println("Unknown track: " + trackName);
            return;
        }

        stop();

        try {
            URL url = getClass().getResource(path);
            if (url == null) {
                System.out.println("Music file not found: " + path);
                return;
            }

            Media media = new Media(url.toExternalForm());
            player = new MediaPlayer(media);
            player.setVolume(volume);
            player.setCycleCount(loopEnabled ? MediaPlayer.INDEFINITE : 1);

            player.setOnEndOfMedia(() -> {
                if (!musicEnabled) return;

                if (loopEnabled) {
                    player.seek(javafx.util.Duration.ZERO);
                    player.play();
                } else {
                    playNextTrack();
                }
            });

            player.setOnError(() -> {
                System.out.println("MediaPlayer error: " + player.getError());
            });

            player.play();
        } catch (Exception e) {
            System.out.println("Failed to play track: " + trackName);
            e.printStackTrace();
        }
    }

    public void playNextTrack() {
        if (trackOrder.isEmpty()) return;

        if (currentTrackName == null) {
            playTrack(trackOrder.get(0));
            return;
        }

        int idx = trackOrder.indexOf(currentTrackName);
        if (idx == -1) {
            playTrack(trackOrder.get(0));
            return;
        }

        int next = (idx + 1) % trackOrder.size();
        playTrack(trackOrder.get(next));
    }

    public void replayCurrentTrack() {
        if (currentTrackName != null) {
            playTrack(currentTrackName);
        }
    }

    public void pause() {
        if (player != null) {
            player.pause();
        }
    }

    public void resume() {
        if (player != null && musicEnabled) {
            player.play();
        } else if (player == null && musicEnabled && currentTrackName != null) {
            playTrack(currentTrackName);
        }
    }

    public void stop() {
        if (player != null) {
            try {
                player.stop();
                player.dispose();
            } catch (Exception ignored) {
            }
            player = null;
        }
    }

    public boolean isPlaying() {
        return player != null && player.getStatus() == MediaPlayer.Status.PLAYING;
    }
}
