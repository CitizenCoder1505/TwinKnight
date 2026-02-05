package twinknight.app;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class Chess extends Application {

    @Override
    public void start(Stage stage) {
        StackPane root = new StackPane();

        // src/main/resources/images/bg.png
        Image bg = new Image(getClass().getResourceAsStream("/images/openingBG.png"));

        BackgroundSize size = new BackgroundSize(
                100, 100, true, true, true, true
        ); // cover

        root.setBackground(new Background(new BackgroundImage(
                bg,
                BackgroundRepeat.NO_REPEAT,
                BackgroundRepeat.NO_REPEAT,
                BackgroundPosition.CENTER,
                size
        )));

        Scene scene = new Scene(root, 1000, 700);
        stage.setTitle("Chess");
        stage.setScene(scene);
        stage.show();
    }
}
