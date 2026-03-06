package twinknight.core;

import java.util.List;

public record DatabaseGame(
        String title,
        String white,
        String black,
        String event,
        String site,
        String date,
        String result,
        String description,
        List<String> uciMoves
) {
    public String summaryLine() {
        return white + " vs " + black + " • " + event + " • " + result;
    }

    public String detailsText() {
        return "Title: " + title + "\n"
                + "White: " + white + "\n"
                + "Black: " + black + "\n"
                + "Event: " + event + "\n"
                + "Site: " + site + "\n"
                + "Date: " + date + "\n"
                + "Result: " + result + "\n\n"
                + description;
    }
}
