package twinknight.core;

import java.util.List;

public record TimeControl(int baseSeconds, int incrementSeconds, String displayName) {

    public static TimeControl ofMinutes(int minutes, int incrementSeconds) {
        return new TimeControl(minutes * 60, incrementSeconds, minutes + "+" + incrementSeconds);
    }

    public String label() {
        return displayName;
    }

    public static List<TimeControl> presets() {
        return List.of(
                ofMinutes(1, 0),
                ofMinutes(3, 0),
                ofMinutes(3, 2),
                ofMinutes(5, 0),
                ofMinutes(10, 0),
                ofMinutes(15, 10)
        );
    }

    public static TimeControl defaultControl() {
        return ofMinutes(5, 0);
    }
}