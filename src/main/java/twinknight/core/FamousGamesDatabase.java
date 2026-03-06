package twinknight.core;

import java.util.List;

public final class FamousGamesDatabase {
    private FamousGamesDatabase() {}

    public static List<DatabaseGame> allGames() {
        return List.of(
                new DatabaseGame(
                        "Opera Game",
                        "Paul Morphy",
                        "Duke Karl / Count Isouard",
                        "Casual Game",
                        "Paris",
                        "1858",
                        "1-0",
                        "A classic attacking masterpiece where Morphy develops rapidly and punishes slow piece play.",
                        List.of(
                                "e2e4","e7e5","g1f3","d7d6","d2d4","c8g4","d4e5","g4f3",
                                "d1f3","d6e5","f1c4","g8f6","f3b3","d8e7","b1c3","c7c6",
                                "c1g5","b7b5","c3b5","c6b5","c4b5","b8d7","e1c1","a8d8",
                                "d1d7","d8d7","h1d1","e7e6","b5d7","f6d7","b3b8","d7b8",
                                "d1d8"
                        )
                ),
                new DatabaseGame(
                        "Game of the Century",
                        "Donald Byrne",
                        "Bobby Fischer",
                        "Rosenwald Memorial",
                        "New York",
                        "1956",
                        "0-1",
                        "A teenage Fischer uncorks a legendary queen sacrifice and finishes with brilliant coordination.",
                        List.of(
                                "g1f3","g8f6","c2c4","g7g6","b1c3","f8g7","d2d4","e8g8",
                                "c1f4","d7d5","d1b3","d5c4","b3c4","c7c6","e2e4","b8d7",
                                "a1d1","d7b6","c4c5","c8g4","f4g5","b6a4","c5a3","a4c3",
                                "b2c3","f6e4","g5e7","d8b6","f1c4","e4c3","e7c5","f8e8",
                                "e1f1","g4e6","c5b4","a7a5","a3c1","b6b5","f1g1","a5b4",
                                "c4b5","c6b5","c3b4","e8a2","g1h1","b5b4","h2h4","b4b3",
                                "h4h5","b3b2","h5h6","b2b1q","c1b1","a2b1","h6g7"
                        )
                ),
                new DatabaseGame(
                        "Kasparov vs Topalov",
                        "Garry Kasparov",
                        "Veselin Topalov",
                        "Hoogovens",
                        "Wijk aan Zee",
                        "1999",
                        "1-0",
                        "One of Kasparov's most celebrated attacking games, packed with tactical energy and king hunts.",
                        List.of(
                                "e2e4","d7d6","d2d4","g8f6","b1c3","g7g6","c1e3","f8g7",
                                "d1d2","c7c6","f2f3","b7b5","g1e2","b8d7","e3h6","g7h6",
                                "d2h6","c8b7","a2a3","e7e5","e1c1","d8e7","c1b1","a7a6",
                                "e2c1","e8c8","c1b3","e5d4","d1d4","c6c5","d4d1","d7b6",
                                "g2g3","d5d5","f1h3","c8b8","h3g2","d5e4","c3e4","e7e5",
                                "h6f4","e5f4","g3f4","h8e8","f4f5","g6f5","e4f6","b7e4",
                                "f6e4","e8e4","f3e4","c5d4","h1g1","d4d3","c2d3","b6a4",
                                "d1g1","a4c5","g1g7"
                        )
                ),
                new DatabaseGame(
                        "World Championship 1972, Game 6",
                        "Bobby Fischer",
                        "Boris Spassky",
                        "World Championship",
                        "Reykjavik",
                        "1972",
                        "1-0",
                        "Fischer's famous strategic win with 1.c4, often praised even by Spassky himself.",
                        List.of(
                                "c2c4","e7e6","b1c3","d7d5","d2d4","g8f6","c1g5","f8e7",
                                "e2e3","e8g8","g1f3","h7h6","g5h4","b7b6","c4d5","f6d5",
                                "h4e7","d8e7","c3d5","e6d5","a1c1","c8e6","d1a4","c7c5",
                                "a4a3","c8c8","f1b5","a7a6","d4c5","b6c5","e1g1","a6b5",
                                "a3a5","e7f6","a5b5","f6b2","c1c5","c8c5","b5c5","d5d4",
                                "e3d4","b2d4","f3d4","c5c1","f1c1","e6a2","h2h3","f8d8",
                                "c1c7","d8d4","c7f7","g8f7","e7g5","f7g6","g5e3","d4e4",
                                "e3d2","e4e6","d2b4","e6e5","f2f4","e5e4","b4d6","e4d4",
                                "d6c5","d4d2","a2c4","c5e4","g6f5","e4g3","f5f4","g3h5"
                        )
                ),
                new DatabaseGame(
                        "World Championship 2013, Game 9",
                        "Magnus Carlsen",
                        "Viswanathan Anand",
                        "World Championship",
                        "Chennai",
                        "2013",
                        "1-0",
                        "Carlsen squeezes a technical endgame to take a key win in the title match.",
                        List.of(
                                "d2d4","g8f6","c2c4","e7e6","g1f3","d7d5","b1c3","f8e7",
                                "c1f4","e8g8","e2e3","c7c5","d4c5","e7c5","a2a3","b8c6",
                                "d1c2","d8a5","f1d3","d5c4","d3c4","e6e5","f4g5","c8e6",
                                "c4e2","f8d8","e1g1","a5c7","a1d1","d8d1","c2d1","f6d5",
                                "g5d8","c7d8","c3d5","e6d5","f3e5","c6e5","d1d5","d8d5",
                                "e2f3","d5b3","f3b7","b3b2","b7c6","b2e2","c6d5","e2b5",
                                "d5e5","b5e5","f4e5","f7f6","e5d4","g8f7","d4a7","g7g5",
                                "a7c5","f7e6","c5d4","h7h5","h2h4","g5h4","g2h4","e6f5",
                                "f2f3","f5f4","g1f2","f4f5","f2e3","f5e5","f3f4","e5e6",
                                "e3e4","e6d6","f4f5","d6d4"
                        )
                )
        );
    }
}
