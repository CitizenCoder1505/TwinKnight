package twinknight.core;

import java.util.ArrayList;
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
                        "Morphy's classic miniature: rapid development, open lines, and a famous queen sacrifice.",
                        moves("""
                                1. e4 e5 2. Nf3 d6 3. d4 Bg4 4. dxe5 Bxf3 5. Qxf3 dxe5
                                6. Bc4 Nf6 7. Qb3 Qe7 8. Nc3 c6 9. Bg5 b5 10. Nxb5 cxb5
                                11. Bxb5+ Nbd7 12. O-O-O Rd8 13. Rxd7 Rxd7 14. Rd1 Qe6
                                15. Bxd7+ Nxd7 16. Qb8+ Nxb8 17. Rd8#
                                """)
                ),

                new DatabaseGame(
                        "Game of the Century",
                        "Donald Byrne",
                        "Bobby Fischer",
                        "Rosenwald Memorial",
                        "New York",
                        "1956",
                        "0-1",
                        "The legendary Fischer queen sacrifice game. Still one of the most famous attacking wins ever.",
                        moves("""
                                1. Nf3 Nf6 2. c4 g6 3. Nc3 Bg7 4. d4 O-O 5. Bf4 d5 6. Qb3 dxc4
                                7. Qxc4 c6 8. e4 Nbd7 9. Rd1 Nb6 10. Qc5 Bg4 11. Bg5 Na4
                                12. Qa3 Nxc3 13. bxc3 Nxe4 14. Bxe7 Qb6 15. Bc4 Nxc3
                                16. Bc5 Rfe8+ 17. Kf1 Be6 18. Bxb6 Bxc4+ 19. Kg1 Ne2+
                                20. Kf1 Nxd4+ 21. Kg1 Ne2+ 22. Kf1 Nc3+ 23. Kg1 axb6
                                24. Qb4 Ra4 25. Qxb6 Nxd1 26. h3 Rxa2 27. Kh2 Nxf2
                                28. Re1 Rxe1 29. Qd8+ Bf8 30. Nxe1 Bd5 31. Nf3 Ne4
                                32. Qb8 b5 33. h4 h5 34. Ne5 Kg7 35. Kg1 Bc5+ 36. Kf1 Ng3+
                                37. Ke1 Bb4+ 38. Kd1 Bb3+ 39. Kc1 Ne2+ 40. Kb1 Nc3+
                                41. Kc1 Rc2#
                                """)
                ),

                new DatabaseGame(
                        "World Championship 1972, Game 6",
                        "Bobby Fischer",
                        "Boris Spassky",
                        "World Championship",
                        "Reykjavik",
                        "1972",
                        "1-0",
                        "Fischer's famous strategic masterpiece with 1.c4.",
                        moves("""
                                1. c4 e6 2. Nf3 d5 3. d4 Nf6 4. Nc3 Be7 5. Bg5 O-O 6. e3 h6
                                7. Bh4 b6 8. cxd5 Nxd5 9. Bxe7 Qxe7 10. Nxd5 exd5 11. Rc1 Be6
                                12. Qa4 c5 13. Qa3 Rc8 14. Bb5 a6 15. dxc5 bxc5 16. O-O Ra7
                                17. Be2 Nd7 18. Nd4 Qf8 19. Nxe6 fxe6 20. e4 d4 21. f4 Qe7
                                22. e5 Rb8 23. Bc4 Kh8 24. Qh3 Nf8 25. b3 a5 26. f5 exf5
                                27. Rxf5 Nh7 28. Rcf1 Qd8 29. Qg3 Re7 30. h4 Rbb7 31. e6 Rbc7
                                32. Qe5 Qe8 33. a4 Qd8 34. R1f2 Qe8 35. R2f3 Qd8 36. Bd3 Qe8
                                37. Qe4 Nf6 38. Rxf6 gxf6 39. Rxf6 Kg8 40. Bc4 Kh8 41. Qf4 1-0
                                """)
                ),

                new DatabaseGame(
                        "World Championship 1972, Game 8",
                        "Bobby Fischer",
                        "Boris Spassky",
                        "World Championship",
                        "Reykjavik",
                        "1972",
                        "1-0",
                        "Another smooth Fischer win from the match, building pressure then converting.",
                        moves("""
                                1. c4 c5 2. Nc3 Nc6 3. Nf3 Nf6 4. g3 g6 5. Bg2 Bg7 6. O-O O-O
                                7. d4 cxd4 8. Nxd4 Nxd4 9. Qxd4 d6 10. Bg5 Be6 11. Qf4 Qa5
                                12. Rac1 Rab8 13. b3 Rfc8 14. Qd2 a6 15. Be3 b5 16. Ba7 bxc4
                                17. Bxb8 Rxb8 18. bxc4 Bxc4 19. Rfd1 Nd7 20. Nd5 Qxd2
                                21. Nxe7+ Kf8 22. Rxd2 Kxe7 23. Rxc4 Rb1+ 24. Bf1 Nc5
                                25. Kg2 a5 26. e4 Ba1 27. f4 f6 28. Re2 Ke6 29. Rec2 Bb2
                                30. Be2 h5 31. Rd2 Ba3 32. f5+ gxf5 33. exf5+ Ke5
                                34. Rcd4 Kxf5 35. Rd5+ Ke6 36. Rxd6+ Ke7 37. Rc6 1-0
                                """)
                ),

                new DatabaseGame(
                        "World Championship 1972, Game 13",
                        "Boris Spassky",
                        "Bobby Fischer",
                        "World Championship",
                        "Reykjavik",
                        "1972",
                        "0-1",
                        "A deep, famous Fischer endgame win. This one is pure cold-blooded technique.",
                        moves("""
                                1. e4 Nf6 2. e5 Nd5 3. d4 d6 4. Nf3 g6 5. Bc4 Nb6 6. Bb3 Bg7
                                7. Nbd2 O-O 8. h3 a5 9. a4 dxe5 10. dxe5 Na6 11. O-O Nc5
                                12. Qe2 Qe8 13. Ne4 Nbxa4 14. Bxa4 Nxa4 15. Re1 Nb6
                                16. Bd2 a4 17. Bg5 h6 18. Bh4 Bf5 19. g4 Be6 20. Nd4 Bc4
                                21. Qd2 Qd7 22. Rad1 Rfe8 23. f4 Bd5 24. Nc5 Qc8 25. Qc3 e6
                                26. Kh2 Nd7 27. Nd3 c5 28. Nb5 Qc6 29. Nd6 Qxd6 30. exd6 Bxc3
                                31. bxc3 f6 32. g5 hxg5 33. fxg5 f5 34. Bg3 Kf7 35. Ne5+ Nxe5
                                36. Bxe5 b5 37. Rf1 Rh8 38. Bf6 a3 39. Rf4 a2 40. c4 Bxc4
                                41. d7 Bd5 42. Kg3 Ra3+ 43. c3 Rha8 44. Rh4 e5 45. Rh7+ Ke6
                                46. Re7+ Kd6 47. Rxe5 Rxc3+ 48. Kf2 Rc2+ 49. Ke1 Kxd7
                                50. Rexd5+ Kc6 51. Rd6+ Kb7 52. Rd7+ Ka6 53. R7d2 Rxd2
                                54. Kxd2 b4 55. h4 Kb5 56. h5 c4 57. Ra1 gxh5 58. g6 h4
                                59. g7 h3 60. Be7 Rg8 61. Bf8 h2 62. Kc2 Kc6 63. Rd1 b3+
                                64. Kc3 h1=Q 65. Rxh1 Kd5 66. Kb2 f4 67. Rd1+ Ke4 68. Rc1 Kd3
                                69. Rd1+ Ke2 70. Rc1 f3 71. Bc5 Rxg7 72. Rxc4 Rd7
                                73. Re4+ Kf1 74. Bd4 f2 0-1
                                """)
                ),

                new DatabaseGame(
                        "World Championship 1972, Game 14",
                        "Bobby Fischer",
                        "Boris Spassky",
                        "World Championship",
                        "Reykjavik",
                        "1972",
                        "1/2-1/2",
                        "A shorter championship draw for variety in the database.",
                        moves("""
                                1. c4 e6 2. Nf3 d5 3. d4 Nf6 4. Nc3 Be7 5. Bf4 O-O 6. e3 c5
                                7. dxc5 Nc6 8. cxd5 exd5 9. Be2 Bxc5 10. O-O Be6 11. Rc1 Rc8
                                12. a3 h6 13. Bg3 Bb6 14. Ne5 Ne7 15. Na4 Ne4 16. Rxc8 Bxc8
                                17. Nf3 Bd7 18. Be5 Bxa4 19. Qxa4 Nc6 20. Bf4 Qf6 21. Bb5 Qxb2
                                22. Bxc6 Nc3 23. Qb4 Qxb4 24. axb4 bxc6 25. Be5 Nb5 26. Rc1 Rc8
                                27. Nd4 f6 28. Bxf6 Bxd4 29. Bxd4 Nxd4 30. exd4 Rb8 31. Kf1 Rxb4
                                32. Rxc6 Rxd4 33. Ra6 Kf7 34. Rxa7+ Kf6 35. Rd7 h5 36. Ke2 g5
                                37. Ke3 Re4+ 38. Kd3 Ke6 39. Rg7 Kf6 40. Rd7 Ke6 1/2-1/2
                                """)
                ),

                new DatabaseGame(
                        "World Championship 2013, Game 5",
                        "Magnus Carlsen",
                        "Viswanathan Anand",
                        "World Championship",
                        "Chennai",
                        "2013",
                        "1-0",
                        "A very Carlsen win: the position looks equal until your position starts paying rent.",
                        moves("""
                                1. c4 e6 2. d4 d5 3. Nc3 c6 4. e4 dxe4 5. Nxe4 Bb4+ 6. Nc3 c5
                                7. a3 Ba5 8. Nf3 Nf6 9. Be3 Nc6 10. Qd3 cxd4 11. Nxd4 Ng4
                                12. O-O-O Nxe3 13. fxe3 Bc7 14. Nxc6 bxc6 15. Qxd8+ Bxd8
                                16. Be2 Ke7 17. Bf3 Bd7 18. Ne4 Bb6 19. c5 f5 20. cxb6 fxe4
                                21. b7 Rab8 22. Bxe4 Rxb7 23. Rhf1 Rb5 24. Rf4 g5 25. Rf3 h5
                                26. Rdf1 Be8 27. Bc2 Rc5 28. Rf6 h4 29. e4 a5 30. Kd2 Rb5
                                31. b3 Bh5 32. Kc3 Rc5+ 33. Kb2 Rd8 34. R1f2 Rd4 35. Rh6 Bd1
                                36. Bb1 Rb5 37. Kc3 c5 38. Rb2 e5 39. Rg6 a4 40. Rxg5 Rxb3+
                                41. Rxb3 Bxb3 42. Rxe5+ Kd6 43. Rh5 Rd1 44. e5+ Kd5 45. Bh7
                                Rc1+ 46. Kb2 Rg1 47. Bg8+ Kc6 48. Rh6+ Kd7 49. Bxb3 axb3
                                50. Kxb3 Rxg2 51. Rxh4 Ke6 52. a4 Kxe5 53. a5 Kd6 54. Rh7 Kd5
                                55. a6 c4+ 56. Kc3 Ra2 57. a7 Kc5 58. h4 1-0
                                """)
                ),

                new DatabaseGame(
                        "World Championship 2013, Game 9",
                        "Viswanathan Anand",
                        "Magnus Carlsen",
                        "World Championship",
                        "Chennai",
                        "2013",
                        "0-1",
                        "The decisive late-match Carlsen win with Black.",
                        moves("""
                                1. d4 Nf6 2. c4 e6 3. Nc3 Bb4 4. f3 d5 5. a3 Bxc3+ 6. bxc3 c5
                                7. cxd5 exd5 8. e3 c4 9. Ne2 Nc6 10. g4 O-O 11. Bg2 Na5
                                12. O-O Nb3 13. Ra2 b5 14. Ng3 a5 15. g5 Ne8 16. e4 Nxc1
                                17. Qxc1 Ra6 18. e5 Nc7 19. f4 b4 20. axb4 axb4 21. Rxa6 Nxa6
                                22. f5 b3 23. Qf4 Nc7 24. f6 g6 25. Qh4 Ne8 26. Qh6 b2
                                27. Rf4 b1=Q+ 28. Nf1 Qe1 0-1
                                """)
                ),

                new DatabaseGame(
                        "World Championship 2013, Game 10",
                        "Magnus Carlsen",
                        "Viswanathan Anand",
                        "World Championship",
                        "Chennai",
                        "2013",
                        "1/2-1/2",
                        "The draw that sealed Carlsen's title. Short, but historically important.",
                        moves("""
                                1. e4 c5 2. Nf3 e6 3. d4 cxd4 4. Nxd4 Nc6 5. Nxc6 bxc6
                                6. Nc3 d5 7. Bd3 Nf6 8. O-O Be7 9. b3 O-O 10. Bb2 Bb7
                                11. Qe2 Nd7 12. Rad1 Nc5 13. exd5 cxd5 14. Qh5 Nxd3
                                15. Rxd3 Bf6 16. Rh3 h6 17. Na4 Bxb2 18. Nxb2 Qf6 19. Na4 Rac8
                                20. c3 Ba6 21. Re1 d4 22. Qe5 dxc3 23. Qxf6 gxf6 24. Nxc3 Kg7
                                25. f3 f5 26. f4 Rc5 27. Ree3 Rd8 28. Reg3+ Kf8 29. Rxh6 Rd2
                                30. h4 Bb7 31. h5 Rc2 32. Rh8+ Ke7 33. h6 Rc1+ 34. Kh2 R5xc3
                                35. Rxc3 Rxc3 36. h7 Rc2 37. Rg8 Bxg2 38. Rxg2 Rxg2+
                                39. Kxg2 1/2-1/2
                                """)
                ),

                new DatabaseGame(
                        "Kasparov vs Topalov",
                        "Garry Kasparov",
                        "Veselin Topalov",
                        "Hoogovens",
                        "Wijk aan Zee",
                        "1999",
                        "1-0",
                        "A famous attacking game. I included a shorter, tactical classic from a later era.",
                        moves("""
                                1. e4 d6 2. d4 Nf6 3. Nc3 g6 4. Be3 Bg7 5. Qd2 c6 6. f3 b5
                                7. Nge2 Nbd7 8. Bh6 Bxh6 9. Qxh6 Bb7 10. a3 e5 11. O-O-O Qe7
                                12. Kb1 a6 13. Nc1 O-O-O 14. Nb3 exd4 15. Rxd4 c5 16. Rd1 Nb6
                                17. g3 Kb8 18. Na5 Ba8 19. Bh3 d5 20. Qf4+ Ka7 21. Rhe1 d4
                                22. Nd5 Nfxd5 23. exd5 Qd6 24. Rxd4 cxd4 25. Re7+ Kb8
                                26. Rb7+ Bxb7 27. Qxd4 Rhe8 28. Nxb7 Kxb7 29. Qg7 Re7
                                30. Qxh7 Qxd5 31. b3 Qd1+ 32. Kb2 Qd4+ 33. Kb1 Re1+
                                34. Ka2 Qa1#
                                """)
                )
        );
    }

    private static List<String> moves(String score) {
        String cleaned = score
                .replace('\n', ' ')
                .replace('\r', ' ')
                .replace("0-0-0", "O-O-O")
                .replace("0-0", "O-O")
                .replace("½", "1/2")
                .trim();

        String[] raw = cleaned.split("\\s+");
        List<String> out = new ArrayList<>();

        for (String token : raw) {
            if (token.isBlank()) continue;
            if (token.matches("\\d+\\.")) continue;
            if (token.matches("1-0|0-1|1/2-1/2|\\*")) continue;

            if (token.matches("\\d+\\..+")) {
                token = token.substring(token.indexOf('.') + 1);
                if (token.isBlank()) continue;
            }

            out.add(token);
        }

        return out;
    }
}