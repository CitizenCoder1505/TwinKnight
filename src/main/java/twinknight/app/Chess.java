package twinknight.app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.stage.Stage;
import twinknight.core.ChessGame;
import twinknight.ui.BoardView;
import twinknight.ui.MenuView;

public class Chess extends Application {

    private final ChessGame game = new ChessGame();
    private BorderPane root;

    @Override
    public void start(Stage stage) {
        root = new BorderPane();

        showMenu();

        Scene scene = new Scene(root, 900, 650);
        stage.setTitle("Chess");
        stage.setScene(scene);
        stage.show();
    }

    private void showMenu() {
        root.setCenter(new MenuView(this::showChessBoard));
    }

    private void showChessBoard() {
        root.setCenter(new BoardView(game));
    }
}
