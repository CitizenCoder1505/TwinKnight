package twinknight.ui;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import twinknight.core.DatabaseGame;
import twinknight.core.FamousGamesDatabase;

import java.util.List;
import java.util.function.Consumer;

public class DatabaseView extends BorderPane {

    public DatabaseView(Consumer<DatabaseGame> onOpenGame, Runnable onBack) {
        setStyle("-fx-background-color: #0b0c10;");
        setPadding(new Insets(16));

        Label title = new Label("FAMOUS GAMES DATABASE");
        title.setTextFill(Color.GOLD);
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: 900;");

        Label subtitle = new Label("Classic masterpieces, famous players, and world championship games");
        subtitle.setTextFill(Color.rgb(235, 235, 235, 0.9));
        subtitle.setStyle("-fx-font-size: 13px; -fx-font-weight: 700;");

        VBox header = new VBox(6, title, subtitle);
        header.setPadding(new Insets(0, 0, 14, 0));
        setTop(header);

        List<DatabaseGame> games = FamousGamesDatabase.allGames();

        ListView<DatabaseGame> listView = new ListView<>();
        listView.getItems().addAll(games);
        listView.setCellFactory(v -> new ListCell<>() {
            @Override
            protected void updateItem(DatabaseGame item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                } else {
                    setText(item.title() + "\n" + item.summaryLine());
                    setStyle("-fx-font-weight: 700;");
                }
            }
        });

        TextArea details = new TextArea();
        details.setEditable(false);
        details.setWrapText(true);
        details.setPrefRowCount(18);
        details.setStyle(
                "-fx-control-inner-background: rgba(14,14,18,0.95);" +
                        "-fx-background-color: rgba(14,14,18,0.95);" +
                        "-fx-text-fill: rgba(240,240,240,0.92);" +
                        "-fx-border-color: rgba(255,255,255,0.14);" +
                        "-fx-border-radius: 14px;" +
                        "-fx-background-radius: 14px;" +
                        "-fx-font-weight: 700;"
        );

        Button openBtn = classyButton("OPEN BOARD REPLAY");
        Button backBtn = classyButton("BACK");

        openBtn.setDisable(true);
        openBtn.setOnAction(e -> {
            DatabaseGame selected = listView.getSelectionModel().getSelectedItem();
            if (selected != null) onOpenGame.accept(selected);
        });
        backBtn.setOnAction(e -> onBack.run());

        listView.getSelectionModel().selectedItemProperty().addListener((obs, oldV, selected) -> {
            if (selected == null) {
                details.clear();
                openBtn.setDisable(true);
            } else {
                details.setText(selected.detailsText()
                        + "\n\nStored moves: " + selected.uciMoves().size()
                        + " half-moves");
                openBtn.setDisable(false);
            }
        });

        if (!games.isEmpty()) listView.getSelectionModel().selectFirst();

        VBox left = styledBox(new Label("GAMES"), listView);
        VBox right = styledBox(new Label("DETAILS"), details, openBtn, backBtn);
        left.setPrefWidth(360);
        right.setPrefWidth(420);

        HBox body = new HBox(16, left, right);
        setCenter(body);
    }

    private VBox styledBox(javafx.scene.Node... nodes) {
        VBox box = new VBox(12, nodes);
        box.setPadding(new Insets(14));
        box.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(18,18,22,0.92), rgba(10,10,12,0.92));" +
                        "-fx-background-radius: 24px;" +
                        "-fx-border-radius: 24px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-width: 1px;"
        );
        box.setEffect(new DropShadow(24, Color.rgb(0, 0, 0, 0.55)));
        return box;
    }

    private Button classyButton(String text) {
        Button b = new Button(text);
        b.setPrefWidth(220);
        b.setPrefHeight(38);
        b.setFocusTraversable(false);
        b.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(36,36,44,0.88), rgba(14,14,18,0.88));" +
                        "-fx-text-fill: rgba(255,255,255,0.92);" +
                        "-fx-font-size: 12px;" +
                        "-fx-font-weight: 900;" +
                        "-fx-background-radius: 18px;" +
                        "-fx-border-radius: 18px;" +
                        "-fx-border-color: rgba(255,255,255,0.14);" +
                        "-fx-border-width: 1.0px;" +
                        "-fx-cursor: hand;"
        );
        return b;
    }
}
