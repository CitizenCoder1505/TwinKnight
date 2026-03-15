package twinknight.ui;

import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.effect.DropShadow;
import javafx.scene.image.Image;
import javafx.scene.layout.*;
import javafx.geometry.*;
import javafx.scene.paint.*;

public class MenuView extends StackPane {

    public MenuView(Runnable onPlay, Runnable onDatabase) {
        setAlignment(Pos.BOTTOM_CENTER);
        setPadding(new Insets(0,0,100,50));
        setBackgroundImage("/images/openingBG.png");

        Button databaseBtn = buildMainButton("DATABASE");
        Button playBtn = buildMainButton("PLAY");

        databaseBtn.setOnAction(e -> onDatabase.run());
        playBtn.setOnAction(e -> onPlay.run());

        VBox buttons = new VBox(18, databaseBtn, playBtn);
        buttons.setAlignment(Pos.BOTTOM_CENTER);

        getChildren().add(buttons);
    }

    private Button buildMainButton(String text) {
        Button btn = new Button(text);
        btn.setPrefSize(240, 64);

        String normal =
                "-fx-background-color: linear-gradient(to bottom, rgba(30,30,36,0.92), rgba(12,12,16,0.92));" +
                        "-fx-text-fill: rgba(255,255,255,0.92);" +
                        "-fx-font-size: 18px;" +
                        "-fx-font-weight: 800;" +
                        "-fx-background-radius: 20px;" +
                        "-fx-border-radius: 20px;" +
                        "-fx-border-color: rgba(255,255,255,0.22);" +
                        "-fx-border-width: 1.2px;" +
                        "-fx-padding: 10 26 10 26;" +
                        "-fx-cursor: hand;";

        String hover =
                "-fx-background-color: linear-gradient(to bottom, rgba(50,50,60,0.95), rgba(16,16,20,0.95));" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 18px;" +
                        "-fx-font-weight: 800;" +
                        "-fx-background-radius: 20px;" +
                        "-fx-border-radius: 20px;" +
                        "-fx-border-color: rgba(255,255,255,0.40);" +
                        "-fx-border-width: 1.4px;" +
                        "-fx-padding: 10 26 10 26;" +
                        "-fx-cursor: hand;";

        DropShadow glow = new DropShadow();
        glow.setRadius(22);
        glow.setSpread(0.12);
        glow.setColor(Color.rgb(255, 255, 255, 0.22));

        btn.setOnMouseEntered(e -> {
            btn.setStyle(hover);
            btn.setEffect(glow);
            btn.setTranslateY(-2);
            btn.setScaleX(1.04);
            btn.setScaleY(1.04);
        });

        btn.setOnMouseExited(e -> {
            btn.setStyle(normal);
            btn.setEffect(null);
            btn.setTranslateY(0);
            btn.setScaleX(1.0);
            btn.setScaleY(1.0);
        });

        btn.setFocusTraversable(false);
        btn.setStyle(normal);
        return btn;
    }

    private void setBackgroundImage(String path) {
        Image bg = new Image(getClass().getResourceAsStream(path));
        BackgroundSize size = new BackgroundSize(100, 100, true, true, true, true);

        setBackground(new Background(new BackgroundImage(
                bg,
                BackgroundRepeat.NO_REPEAT,
                BackgroundRepeat.NO_REPEAT,
                BackgroundPosition.CENTER,
                size
        )));
    }
}
