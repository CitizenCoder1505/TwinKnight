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

        showOpeningMenu();

        Scene scene = new Scene(root, 1000, 700);
        stage.setTitle("Chess");
        stage.setScene(scene);
        stage.show();
    }

    private void showOpeningMenu() {
        root.setCenter(new MenuView(this::showBoardMenu));
    }

    private void showBoardMenu() {
        root.setCenter(new BoardView(game, this::showOpeningMenu));
    }
}