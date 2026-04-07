package twinknight.ui;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.util.Duration;
import twinknight.core.ChessBoard;
import twinknight.core.ChessGame;
import twinknight.core.FischerRandomGame;
import twinknight.core.Move;
import twinknight.core.Pos;
import twinknight.core.TimeControl;
import twinknight.net.MultiplayerSession;
import twinknight.pieces.*;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Dialog;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.Slider;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class BoardView extends BorderPane {

    private static final SettingsData SHARED_SETTINGS = new SettingsData();

    private ChessGame game;
    private final ChessGame standardGame;
    private final FischerRandomGame fischerGame = new FischerRandomGame();
    private final Runnable onExitToOpeningMenu;

    private final GridPane grid = new GridPane();
    private final SettingsData settings = SHARED_SETTINGS;
    private Pos selected = null;
    private Set<Pos> legalTargets = Collections.emptySet();
    private Pos lastMoveFrom = null;   // source square of the last executed move
    private Pos lastMoveTo   = null;   // destination square of the last executed move

    private final Label turnLabel = new Label();
    private final Label gameLabel = new Label();
    private final TextArea movesArea = new TextArea();

    private final Label whiteCapturedLabel = new Label();  // white pieces taken by black
    private final Label blackCapturedLabel = new Label();  // black pieces taken by white

    private final Label blackClock = new Label();
    private final Label whiteClock = new Label();
    private HBox topBar;
    private HBox bottomBar;
    private Timeline clockTimer;

    private int whiteSeconds = 600;
    private int blackSeconds = 600;

    private static final int TILE = 64;

    private boolean resultShown = false;

    private StackPane endgameOverlay;
    private Pane startOverlay;

    private Button undoBtn;
    private Button newGameBtn;
    private Button resignBtn;
    private Button offerDrawBtn;
    private Button exitBtn;
    private Button acceptDrawBtn;
    private Button declineDrawBtn;
    private Button rematchBtn;
    private Label drawBanner;

    private final List<Button> timeButtons = new ArrayList<>();
    private TimeControl selectedTimeControl = TimeControl.defaultControl();
    private String modeName = "OVER THE BOARD";
    private boolean gameStarted = false;

    private MultiplayerSession multiplayer;
    private boolean multiplayerMode = false;
    private twinknight.core.Color localSide = twinknight.core.Color.WHITE;
    private boolean undoRequestPending = false;
    private boolean leavingScreen = false;
    private boolean rematchRequestPending = false;
    private Move pendingPromotionMove;
    private boolean pendingPromotionCapture;
    private twinknight.core.Color pendingPromotionMover;

    private StackPane themedPopupOverlay;
    private StackPane settingsOverlay;
    private StackPane helpOverlay;
    private Label themedPopupTitle;
    private Label themedPopupMessage;
    private Button themedPopupOkBtn;
    private Button themedPopupCancelBtn;
    private Runnable themedPopupOkAction;
    private Runnable themedPopupCancelAction;
    private StackPane promotionOverlay;
    private CheckBox settingsMusicEnabledBox;
    private CheckBox settingsSoundEnabledBox;
    private CheckBox settingsLoopBox;
    private ComboBox<String> settingsTrackBox;
    private Slider settingsMusicSlider;
    private Slider settingsSoundSlider;
    private Label settingsMusicValue;
    private Label settingsSoundValue;
    private boolean settingsPreviewDirty = false;

    public BoardView(ChessGame game, Runnable onExitToOpeningMenu) {
        this.game = game;
        this.standardGame = game;
        this.onExitToOpeningMenu = onExitToOpeningMenu;

        if (selectedTimeControl == null) {
            selectedTimeControl = TimeControl.defaultControl();
        }

        game.reset();
        applySelectedTimeControl();

        setStyle("-fx-background-color: #0b0c10;");
        setPadding(new Insets(6));

        StackPane boardFrame = new StackPane(grid);
        boardFrame.setPadding(new Insets(10));
        boardFrame.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(28,30,36,0.98), rgba(9,10,13,0.98));" +
                        "-fx-background-radius: 30px;" +
                        "-fx-border-radius: 30px;" +
                        "-fx-border-color: rgba(255,255,255,0.12);" +
                        "-fx-border-width: 1.2px;"
        );
        boardFrame.setEffect(new DropShadow(42, Color.rgb(0, 0, 0, 0.72)));

        // Clip the frame so grid tiles at corners are cut by the rounded border.
        // Binding keeps the clip in sync as the frame resizes.
        javafx.scene.shape.Rectangle clip = new javafx.scene.shape.Rectangle();
        clip.setArcWidth(24);
        clip.setArcHeight(24);
        clip.widthProperty().bind(boardFrame.widthProperty());
        clip.heightProperty().bind(boardFrame.heightProperty());
        boardFrame.setClip(clip);

        styleClockLabel(blackClock);
        styleClockLabel(whiteClock);

        topBar = new HBox(blackClock);
        topBar.setPadding(new Insets(0, 8, 4, 8));

        bottomBar = new HBox(whiteClock);
        bottomBar.setPadding(new Insets(4, 8, 0, 8));
        updateClockBarLayout();

        // Captured pieces side panel — sits to the right of the board
        // filling the empty dark space between the board and the right panel.
        VBox capturedSidePanel = buildCapturedSidePanel();

        HBox boardRow = new HBox(16, boardFrame, capturedSidePanel);
        boardRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        VBox centerColumn = new VBox(topBar, boardRow, bottomBar);
        centerColumn.setFillWidth(false);
        centerColumn.setAlignment(javafx.geometry.Pos.CENTER);

        StackPane centerHolder = new StackPane(centerColumn);
        centerHolder.setPadding(new Insets(2));
        setCenter(centerHolder);

        setRight(buildRightPanel());

        startOverlay = buildStartOverlay();
        endgameOverlay = buildEndgameOverlay();
        themedPopupOverlay = buildThemedPopupOverlay();
        promotionOverlay = buildPromotionOverlay();
        settingsOverlay = buildSettingsOverlay();
        helpOverlay = buildHelpOverlay();

        centerHolder.getChildren().add(startOverlay);
        centerHolder.getChildren().add(endgameOverlay);
        centerHolder.getChildren().add(themedPopupOverlay);
        centerHolder.getChildren().add(promotionOverlay);
        centerHolder.getChildren().add(settingsOverlay);
        centerHolder.getChildren().add(helpOverlay);

        refreshClocks();

        applyAudioSettings();
        refresh();
    }

    private StackPane buildThemedPopupOverlay() {
        StackPane overlay = new StackPane();
        overlay.setVisible(false);
        overlay.setManaged(false);
        overlay.setStyle("-fx-background-color: rgba(8,8,12,0.72);");

        themedPopupTitle = new Label("TITLE");
        themedPopupTitle.setTextFill(javafx.scene.paint.Color.GOLD);
        themedPopupTitle.setStyle("-fx-font-size: 24px; -fx-font-weight: 900;");

        themedPopupMessage = new Label("MESSAGE");
        themedPopupMessage.setWrapText(true);
        themedPopupMessage.setMaxWidth(340);
        themedPopupMessage.setTextFill(javafx.scene.paint.Color.rgb(235,235,235,0.95));
        themedPopupMessage.setStyle("-fx-font-size: 14px; -fx-font-weight: 700;");

        themedPopupOkBtn = classyButton("OK");
        themedPopupCancelBtn = classyButton("CANCEL");

        themedPopupOkBtn.setPrefWidth(140);
        themedPopupCancelBtn.setPrefWidth(140);

        themedPopupOkBtn.setOnAction(e -> {
            Runnable action = themedPopupOkAction;
            hideThemedPopup();
            if (action != null) action.run();
        });

        themedPopupCancelBtn.setOnAction(e -> {
            Runnable action = themedPopupCancelAction;
            hideThemedPopup();
            if (action != null) action.run();
        });

        HBox buttonRow = new HBox(14, themedPopupOkBtn, themedPopupCancelBtn);
        buttonRow.setAlignment(javafx.geometry.Pos.CENTER);

        VBox panel = new VBox(18, themedPopupTitle, themedPopupMessage, buttonRow);
        panel.setAlignment(javafx.geometry.Pos.CENTER);
        panel.setPadding(new Insets(28));
        panel.setMaxWidth(430);
        panel.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(22,24,29,0.97), rgba(10,12,16,0.97));" +
                        "-fx-background-radius: 26px;" +
                        "-fx-border-radius: 26px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-width: 1.2px;"
        );
        panel.setEffect(new DropShadow(30, Color.rgb(0, 0, 0, 0.65)));

        overlay.getChildren().add(panel);
        return overlay;
    }

    private void showThemedPopup(String title, String message, boolean showCancel,
                                 String okText, String cancelText,
                                 Runnable okAction, Runnable cancelAction) {
        themedPopupTitle.setText(title);
        themedPopupMessage.setText(message);

        themedPopupOkBtn.setText(okText == null ? "OK" : okText);
        themedPopupCancelBtn.setText(cancelText == null ? "CANCEL" : cancelText);

        themedPopupCancelBtn.setVisible(showCancel);
        themedPopupCancelBtn.setManaged(showCancel);

        themedPopupOkAction = okAction;
        themedPopupCancelAction = cancelAction;

        themedPopupOverlay.setVisible(true);
        themedPopupOverlay.setManaged(true);
    }

    private void hideThemedPopup() {
        themedPopupOverlay.setVisible(false);
        themedPopupOverlay.setManaged(false);
        themedPopupOkAction = null;
        themedPopupCancelAction = null;
    }

    private StackPane buildPromotionOverlay() {
        StackPane overlay = new StackPane();
        overlay.setVisible(false);
        overlay.setManaged(false);
        overlay.setStyle("-fx-background-color: rgba(8,8,12,0.72);");

        Label title = new Label("PROMOTE PAWN");
        title.setTextFill(javafx.scene.paint.Color.GOLD);
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: 900;");

        Label subtitle = new Label("Choose a piece");
        subtitle.setTextFill(javafx.scene.paint.Color.rgb(235,235,235,0.92));
        subtitle.setStyle("-fx-font-size: 14px; -fx-font-weight: 700;");

        Button queenBtn = classyButton("QUEEN");
        Button rookBtn = classyButton("ROOK");
        Button bishopBtn = classyButton("BISHOP");
        Button knightBtn = classyButton("KNIGHT");
        Button cancelBtn = classyButton("CANCEL");

        for (Button button : List.of(queenBtn, rookBtn, bishopBtn, knightBtn, cancelBtn)) {
            button.setPrefWidth(118);
        }

        queenBtn.setOnAction(e -> completePromotionChoice('Q'));
        rookBtn.setOnAction(e -> completePromotionChoice('R'));
        bishopBtn.setOnAction(e -> completePromotionChoice('B'));
        knightBtn.setOnAction(e -> completePromotionChoice('N'));
        cancelBtn.setOnAction(e -> cancelPromotionChoice());

        HBox choices = new HBox(12, queenBtn, rookBtn, bishopBtn, knightBtn);
        choices.setAlignment(javafx.geometry.Pos.CENTER);

        VBox panel = new VBox(18, title, subtitle, choices, cancelBtn);
        panel.setAlignment(javafx.geometry.Pos.CENTER);
        panel.setPadding(new Insets(28));
        panel.setMaxWidth(620);
        panel.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(22,24,29,0.97), rgba(10,12,16,0.97));" +
                        "-fx-background-radius: 26px;" +
                        "-fx-border-radius: 26px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-width: 1.2px;"
        );
        panel.setEffect(new DropShadow(30, Color.rgb(0, 0, 0, 0.65)));

        overlay.getChildren().add(panel);
        return overlay;
    }

    private StackPane buildSettingsOverlay() {
        StackPane overlay = new StackPane();
        overlay.setVisible(false);
        overlay.setManaged(false);
        overlay.setStyle("-fx-background-color: rgba(8,8,12,0.76);");

        Label title = new Label("AUDIO CHAMBER");
        title.setTextFill(Color.rgb(255, 222, 130, 0.96));
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: 900;");

        Label subtitle = new Label("Refine the atmosphere of the match");
        subtitle.setTextFill(Color.rgb(220, 220, 220, 0.88));
        subtitle.setStyle("-fx-font-size: 13px; -fx-font-weight: 700;");

        settingsMusicEnabledBox = styledCheckBox("Enable music");
        settingsSoundEnabledBox = styledCheckBox("Enable sound");
        settingsLoopBox = styledCheckBox("Loop selected music");

        settingsTrackBox = new ComboBox<>();
        settingsTrackBox.getItems().addAll(MusicManager.getInstance().getTrackNames());
        settingsTrackBox.setMaxWidth(Double.MAX_VALUE);
        settingsTrackBox.setStyle(
                "-fx-background-color: rgba(255,255,255,0.07);" +
                        "-fx-background-radius: 14px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-radius: 14px;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-size: 13px;" +
                        "-fx-font-weight: 700;"
        );

        settingsMusicSlider = buildSettingsSlider();
        settingsSoundSlider = buildSettingsSlider();
        settingsMusicValue = settingsValueLabel();
        settingsSoundValue = settingsValueLabel();
        settingsMusicSlider.valueProperty().addListener((obs, oldV, newV) -> {
            settingsMusicValue.setText(newV.intValue() + "%");
            previewSettingsAudioIfOverlayOpen();
        });
        settingsSoundSlider.valueProperty().addListener((obs, oldV, newV) -> {
            settingsSoundValue.setText(newV.intValue() + "%");
            previewSettingsAudioIfOverlayOpen();
        });
        settingsMusicEnabledBox.selectedProperty().addListener((obs, oldV, newV) -> previewSettingsAudioIfOverlayOpen());
        settingsSoundEnabledBox.selectedProperty().addListener((obs, oldV, newV) -> previewSettingsAudioIfOverlayOpen());
        settingsLoopBox.selectedProperty().addListener((obs, oldV, newV) -> previewSettingsAudioIfOverlayOpen());
        settingsTrackBox.valueProperty().addListener((obs, oldV, newV) -> previewSettingsAudioIfOverlayOpen());

        Button previewBtn = classyButton("PREVIEW");
        previewBtn.setOnAction(e -> previewSettingsAudio());
        Button saveBtn = classyButton("SAVE");
        saveBtn.setOnAction(e -> saveSettingsOverlay());
        Button closeBtn = classyButton("CLOSE");
        closeBtn.setOnAction(e -> hideSettingsOverlay(true));

        VBox toggles = new VBox(10, settingsMusicEnabledBox, settingsSoundEnabledBox, settingsLoopBox);
        VBox leftColumn = settingsSection(
                "Playback",
                toggles,
                labeledSetting("Select Music", settingsTrackBox),
                previewBtn
        );

        HBox musicRow = new HBox(12, settingsMusicSlider, settingsMusicValue);
        musicRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        HBox soundRow = new HBox(12, settingsSoundSlider, settingsSoundValue);
        soundRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        VBox rightColumn = settingsSection(
                "Mix",
                labeledSetting("Music Volume", musicRow),
                labeledSetting("Sound Volume", soundRow)
        );

        HBox contentRow = new HBox(18, leftColumn, rightColumn);
        contentRow.setAlignment(javafx.geometry.Pos.TOP_CENTER);

        HBox buttonRow = new HBox(12, saveBtn, closeBtn);
        buttonRow.setAlignment(javafx.geometry.Pos.CENTER_RIGHT);

        VBox panel = new VBox(18, title, subtitle, contentRow, buttonRow);
        panel.setPadding(new Insets(28));
        panel.setMaxWidth(760);
        panel.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(20,22,28,0.98), rgba(9,11,15,0.98));" +
                        "-fx-background-radius: 28px;" +
                        "-fx-border-radius: 28px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-width: 1.2px;"
        );
        panel.setEffect(new DropShadow(34, Color.rgb(0, 0, 0, 0.68)));

        overlay.getChildren().add(panel);
        return overlay;
    }

    private VBox settingsSection(String titleText, javafx.scene.Node... content) {
        Label title = new Label(titleText.toUpperCase());
        title.setTextFill(Color.rgb(255, 213, 102, 0.94));
        title.setStyle("-fx-font-size: 14px; -fx-font-weight: 900;");

        VBox box = new VBox(12);
        box.getChildren().add(title);
        box.getChildren().addAll(content);
        box.setPadding(new Insets(16));
        box.setPrefWidth(330);
        box.setStyle(
                "-fx-background-color: rgba(255,255,255,0.05);" +
                        "-fx-background-radius: 18px;" +
                        "-fx-border-color: rgba(255,255,255,0.08);" +
                        "-fx-border-radius: 18px;"
        );
        return box;
    }

    private VBox labeledSetting(String labelText, javafx.scene.Node control) {
        Label label = new Label(labelText);
        label.setTextFill(Color.rgb(235, 235, 235, 0.92));
        label.setStyle("-fx-font-size: 12px; -fx-font-weight: 800;");

        VBox box = new VBox(8, label, control);
        return box;
    }

    private CheckBox styledCheckBox(String text) {
        CheckBox box = new CheckBox(text);
        box.setTextFill(Color.rgb(238, 238, 238, 0.94));
        box.setStyle("-fx-font-size: 13px; -fx-font-weight: 800;");
        return box;
    }

    private Slider buildSettingsSlider() {
        Slider slider = new Slider(0, 100, 50);
        slider.setShowTickLabels(false);
        slider.setShowTickMarks(false);
        slider.setMajorTickUnit(25);
        slider.setBlockIncrement(5);
        return slider;
    }

    private Label settingsValueLabel() {
        Label label = new Label("0%");
        label.setTextFill(Color.rgb(255, 222, 130, 0.95));
        label.setStyle("-fx-font-size: 12px; -fx-font-weight: 900;");
        label.setMinWidth(44);
        return label;
    }

    private void refreshSettingsOverlay() {
        if (settingsMusicEnabledBox == null) return;

        settingsMusicEnabledBox.setSelected(settings.isMusicEnabled());
        settingsSoundEnabledBox.setSelected(settings.isSoundEnabled());
        settingsLoopBox.setSelected(settings.isMusicLoop());
        settingsMusicSlider.setValue(settings.getMusicVolume() * 100.0);
        settingsSoundSlider.setValue(settings.getSoundVolume() * 100.0);
        settingsMusicValue.setText((int) settingsMusicSlider.getValue() + "%");
        settingsSoundValue.setText((int) settingsSoundSlider.getValue() + "%");

        String currentTrack = settings.getSelectedTrack();
        if (currentTrack != null && settingsTrackBox.getItems().contains(currentTrack)) {
            settingsTrackBox.setValue(currentTrack);
        } else if (!settingsTrackBox.getItems().isEmpty()) {
            settingsTrackBox.setValue(settingsTrackBox.getItems().get(0));
        }
    }

    private void previewSettingsAudio() {
        settingsPreviewDirty = true;
        MusicManager musicManager = MusicManager.getInstance();
        musicManager.setVolume(settingsMusicSlider.getValue() / 100.0);
        musicManager.setLoopEnabled(settingsLoopBox.isSelected());
        musicManager.setMusicEnabled(settingsMusicEnabledBox.isSelected());

        if (settingsMusicEnabledBox.isSelected() && settingsTrackBox.getValue() != null) {
            musicManager.playTrack(settingsTrackBox.getValue());
        } else {
            musicManager.stop();
        }

        SoundManager.getInstance().setEnabled(settingsSoundEnabledBox.isSelected());
        SoundManager.getInstance().setVolume(settingsSoundSlider.getValue() / 100.0);
    }

    private void previewSettingsAudioIfOverlayOpen() {
        if (settingsOverlay == null || !settingsOverlay.isVisible()) return;
        previewSettingsAudio();
    }

    private void saveSettingsOverlay() {
        settings.setMusicEnabled(settingsMusicEnabledBox.isSelected());
        settings.setSoundEnabled(settingsSoundEnabledBox.isSelected());
        settings.setMusicLoop(settingsLoopBox.isSelected());
        settings.setMusicVolume(settingsMusicSlider.getValue() / 100.0);
        settings.setSoundVolume(settingsSoundSlider.getValue() / 100.0);
        settings.setSelectedTrack(settingsTrackBox.getValue());

        applyAudioSettings();
        settingsPreviewDirty = false;
        hideSettingsOverlay(false);
        gameLabel.setText("Settings updated");
    }

    private void hideSettingsOverlay(boolean revertUnsavedPreview) {
        if (revertUnsavedPreview && settingsPreviewDirty) {
            applyAudioSettings();
            settingsPreviewDirty = false;
        }
        settingsOverlay.setVisible(false);
        settingsOverlay.setManaged(false);
    }

    private void showPromotionOverlay(Move move, boolean wasCapture, twinknight.core.Color mover) {
        pendingPromotionMove = move;
        pendingPromotionCapture = wasCapture;
        pendingPromotionMover = mover;
        promotionOverlay.setVisible(true);
        promotionOverlay.setManaged(true);
    }

    private void hidePromotionOverlay() {
        promotionOverlay.setVisible(false);
        promotionOverlay.setManaged(false);
    }

    private void cancelPromotionChoice() {
        pendingPromotionMove = null;
        pendingPromotionMover = null;
        hidePromotionOverlay();
    }

    private void completePromotionChoice(char promotionType) {
        if (pendingPromotionMove == null || pendingPromotionMover == null) {
            hidePromotionOverlay();
            return;
        }

        Move move = pendingPromotionMove;
        boolean wasCapture = pendingPromotionCapture;
        twinknight.core.Color mover = pendingPromotionMover;

        pendingPromotionMove = null;
        pendingPromotionMover = null;
        hidePromotionOverlay();

        executeMove(move, mover, wasCapture, true, promotionType);
    }

    private void styleClockLabel(Label lbl) {
        lbl.setTextFill(Color.rgb(235, 235, 235, 0.92));
        lbl.setStyle("-fx-font-size: 16px; -fx-font-weight: 900;");
        lbl.setPadding(new Insets(10, 16, 10, 16));
        lbl.setBackground(new Background(new BackgroundFill(
                javafx.scene.paint.Color.rgb(18, 18, 22, 0.85),
                new CornerRadii(18),
                Insets.EMPTY
        )));
        lbl.setEffect(new DropShadow(16, Color.rgb(0, 0, 0, 0.55)));
    }

    private VBox buildRightPanel() {
        turnLabel.setTextFill(Color.rgb(230, 230, 230, 0.92));
        turnLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: 900;");

        gameLabel.setTextFill(Color.rgb(255, 215, 0, 0.92));
        gameLabel.setStyle("-fx-font-size: 12px; -fx-font-weight: 900;");

        Label movesTitle = new Label("MOVES");
        movesTitle.setTextFill(Color.rgb(240, 240, 240, 0.92));
        movesTitle.setStyle("-fx-font-size: 12px; -fx-font-weight: 900;");

        movesArea.setEditable(false);
        movesArea.setWrapText(true);
        movesArea.setPrefRowCount(10);
        movesArea.setPrefHeight(210);
        movesArea.setPrefWidth(240);
        movesArea.setStyle(
                "-fx-control-inner-background: rgba(14,14,18,0.95);" +
                        "-fx-background-color: rgba(14,14,18,0.95);" +
                        "-fx-text-fill: rgba(240,240,240,0.92);" +
                        "-fx-border-color: rgba(255,255,255,0.14);" +
                        "-fx-border-radius: 14px;" +
                        "-fx-background-radius: 14px;" +
                        "-fx-font-weight: 700;"
        );

        undoBtn = classyButton("UNDO");
        undoBtn.setOnAction(e -> {
            if (!gameStarted || game.isGameOver()) return;

            if (multiplayerMode) {
                if (undoRequestPending) return;
                undoRequestPending = true;
                if (multiplayer != null) multiplayer.sendUndoRequest();
            } else {
                if (game.undo()) {
                    selected = null;
                    legalTargets = Collections.emptySet();
                    refresh();
                }
            }
        });

        offerDrawBtn = classyButton("OFFER DRAW");
        offerDrawBtn.setOnAction(e -> {
            if (!gameStarted || game.isGameOver()) return;
            if (!game.hasDrawOffer()) {
                twinknight.core.Color offeringSide =
                        multiplayerMode ? localSide : game.getTurn();

                game.offerDraw(offeringSide);

                if (multiplayerMode && multiplayer != null) {
                    multiplayer.sendDrawOffer();
                }
                refresh();
            }
        });

        drawBanner = new Label("");
        drawBanner.setTextFill(javafx.scene.paint.Color.rgb(235,235,235,0.92));
        drawBanner.setStyle("-fx-font-size: 11px; -fx-font-weight: 800;");
        drawBanner.setPadding(new Insets(6, 8, 6, 8));
        drawBanner.setBackground(new Background(new BackgroundFill(
                javafx.scene.paint.Color.rgb(30,30,36,0.85),
                new CornerRadii(12),
                Insets.EMPTY
        )));
        drawBanner.setVisible(false);
        drawBanner.setManaged(false);

        acceptDrawBtn = classyButton("ACCEPT DRAW");
        acceptDrawBtn.setOnAction(e -> {
            if (game.hasDrawOffer()) {
                twinknight.core.Color acceptingSide = multiplayerMode ? localSide : game.getTurn();
                game.acceptDraw(acceptingSide);
                if (multiplayerMode && multiplayer != null) multiplayer.sendDrawAccept();
                stopClockIfRunning();
                refresh();
                showResultPopupIfNeeded();
            }
        });
        acceptDrawBtn.setVisible(false);
        acceptDrawBtn.setManaged(false);

        declineDrawBtn = classyButton("DECLINE DRAW");
        declineDrawBtn.setOnAction(e -> {
            if (game.hasDrawOffer()) {
                twinknight.core.Color decliningSide = multiplayerMode ? localSide : game.getTurn();
                game.declineDraw(decliningSide);
                if (multiplayerMode && multiplayer != null) multiplayer.sendDrawDecline();
                refresh();
            }
        });
        declineDrawBtn.setVisible(false);
        declineDrawBtn.setManaged(false);

        newGameBtn = classyButton("NEW GAME");
        newGameBtn.setOnAction(e -> {
            if (multiplayerMode) {
                if (multiplayer != null && multiplayer.isHost()) {
                    game.reset();
                    applySelectedTimeControl();
                    selected = null;
                    legalTargets = Collections.emptySet();
                    resultShown = false;
                    rematchRequestPending = false;
                    gameStarted = true;
                    startClock();
                    multiplayer.sendNewGame(selectedTimeControl);
                    refresh();
                } else {
                    showThemedPopup(
                            "NOTICE",
                            "Only the host can start a new network game.",
                            false,
                            "OK",
                            null,
                            null,
                            null
                    );
                }
            } else {
                resetBoardState();
            }
        });

        rematchBtn = classyButton("REMATCH");
        rematchBtn.setOnAction(e -> {
            if (!multiplayerMode || !game.isGameOver() || multiplayer == null) return;
            if (rematchRequestPending) return;

            rematchRequestPending = true;
            multiplayer.sendRematchRequest();
            gameLabel.setText("Rematch request sent...");
            syncControls();
        });
        rematchBtn.setVisible(false);
        rematchBtn.setManaged(false);

        resignBtn = classyButton("RESIGN");
        resignBtn.setOnAction(e -> {
            if (!gameStarted) return;
            game.resign(game.getTurn());
            if (multiplayerMode && multiplayer != null) multiplayer.sendResign();
            stopClockIfRunning();
            refresh();
            showResultPopupIfNeeded();
        });

        exitBtn = classyButton("EXIT");
        exitBtn.setOnAction(e -> exitToMainMenu());

        undoBtn.setPrefWidth(210);
        offerDrawBtn.setPrefWidth(210);
        acceptDrawBtn.setPrefWidth(210);
        declineDrawBtn.setPrefWidth(210);
        newGameBtn.setPrefWidth(210);
        rematchBtn.setPrefWidth(210);
        resignBtn.setPrefWidth(210);
        exitBtn.setPrefWidth(210);

        VBox box = new VBox(
                8,
                turnLabel,
                gameLabel,
                new Separator(),
                movesTitle,
                movesArea,
                undoBtn,
                offerDrawBtn,
                drawBanner,
                acceptDrawBtn,
                declineDrawBtn,
                newGameBtn,
                rematchBtn,
                resignBtn,
                new Separator(),
                exitBtn
        );
        box.setPadding(new Insets(12));
        box.setPrefWidth(270);
        box.setMinWidth(270);
        box.setMaxWidth(270);

        box.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(18,18,22,0.92), rgba(10,10,12,0.92));" +
                        "-fx-background-radius: 24px;" +
                        "-fx-border-radius: 24px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-width: 1px;"
        );
        box.setEffect(new DropShadow(24, Color.rgb(0, 0, 0, 0.55)));

        syncControls();
        return box;
    }

    private Pane buildStartOverlay() {
        AnchorPane overlay = new AnchorPane();
        overlay.setVisible(true);
        overlay.setManaged(true);
        overlay.setPickOnBounds(false);

        VBox leftMenu = buildOverlayMenuBox();
        VBox rightMenu = buildTimeControlBox();

        AnchorPane.setLeftAnchor(leftMenu, 45.0);
        AnchorPane.setTopAnchor(leftMenu, 95.0);

        AnchorPane.setRightAnchor(rightMenu, 45.0);
        AnchorPane.setTopAnchor(rightMenu, 95.0);

        overlay.getChildren().addAll(leftMenu, rightMenu);
        return overlay;
    }

    private VBox buildOverlayMenuBox() {
        Label title = new Label("MENU");
        title.setTextFill(Color.rgb(240, 240, 240, 0.95));
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 900;");

        Button overTheBoardBtn = classyButton("OVER THE BOARD");
        Button fischerBtn = classyButton("FISCHER RANDOM");
        Button multiplayerBtn = classyButton("MULTIPLAYER");
        Button helpBtn = classyButton("HELP");
        Button settingsBtn = classyButton("SETTINGS");
        Button backBtn = classyButton("BACK");

        overTheBoardBtn.setOnAction(e -> {
            cleanupMultiplayer();
            game = standardGame;
            modeName = "OVER THE BOARD";
            startGameFromOverlay();
        });

        fischerBtn.setOnAction(e -> {
            cleanupMultiplayer();
            game = fischerGame;
            modeName = "FISCHER RANDOM 960";
            startGameFromOverlay();
            if (gameLabel != null) {
                gameLabel.setText(fischerGame.getPositionDescription());
            }
        });

        multiplayerBtn.setOnAction(e -> openMultiplayerDialog());

        helpBtn.setOnAction(e -> openHelpDialog());

        settingsBtn.setOnAction(e -> openSettingsDialog());

        backBtn.setOnAction(e -> {
            exitToMainMenu();
        });

        VBox box = new VBox(14, title, overTheBoardBtn, fischerBtn, multiplayerBtn, helpBtn, settingsBtn, backBtn);
        box.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        box.setPadding(new Insets(20));
        box.setPrefWidth(260);
        box.setMaxWidth(260);
        box.setStyle(
                "-fx-background-color: rgba(10,10,12,0.58);" +
                        "-fx-background-radius: 26px;" +
                        "-fx-border-radius: 26px;" +
                        "-fx-border-color: rgba(255,255,255,0.08);" +
                        "-fx-border-width: 1px;"
        );
        box.setEffect(new DropShadow(20, Color.rgb(0, 0, 0, 0.40)));
        return box;
    }
    private void applyAudioSettings() {
        MusicManager musicManager = MusicManager.getInstance();
        SoundManager soundManager = SoundManager.getInstance();

        soundManager.setEnabled(settings.isSoundEnabled());
        soundManager.setVolume(settings.getSoundVolume());

        musicManager.setVolume(settings.getMusicVolume());
        musicManager.setLoopEnabled(settings.isMusicLoop());
        musicManager.setMusicEnabled(settings.isMusicEnabled());

        if (settings.getSelectedTrack() != null && !settings.getSelectedTrack().isBlank()) {
            if (settings.isMusicEnabled()) {
                musicManager.playTrack(settings.getSelectedTrack());
            }
        }
    }
    private StackPane buildHelpOverlay() {
        StackPane overlay = new StackPane();
        overlay.setVisible(false);
        overlay.setManaged(false);
        overlay.setStyle("-fx-background-color: rgba(8,8,12,0.78);");

        VBox content = new VBox(14);
        content.setPadding(new Insets(18));
        content.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(22,24,29,0.98), rgba(10,12,16,0.98));"
        );

        Label title = new Label("CHESS HELP");
        title.setTextFill(Color.rgb(240, 240, 240, 0.95));
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: 900;");

        Label intro = new Label(
                "Every piece and every major rule is listed below. " +
                        "The symbol is shown beside the explanation."
        );
        intro.setWrapText(true);
        intro.setTextFill(Color.rgb(220, 220, 220, 0.92));
        intro.setStyle("-fx-font-size: 13px; -fx-font-weight: 700;");

        VBox piecesSection = new VBox(10,
                helpSectionTitle("PIECES"),
                pieceHelpRow("♔  King", "Moves 1 square in any direction. Protect it at all costs. If your king is trapped in check, the game is over."),
                pieceHelpRow("♕  Queen", "Moves any number of squares horizontally, vertically, or diagonally. Strongest piece on the board."),
                pieceHelpRow("♖  Rook", "Moves any number of squares horizontally or vertically. Also used in castling."),
                pieceHelpRow("♗  Bishop", "Moves any number of squares diagonally. Each bishop stays on the same color it started on."),
                pieceHelpRow("♘  Knight", "Moves in an L-shape: 2 squares in one direction and then 1 sideways. It can jump over pieces."),
                pieceHelpRow("♙  Pawn", "Moves forward 1 square, or 2 squares from its starting position. Captures 1 square diagonally forward.")
        );

        VBox rulesSection = new VBox(10,
                helpSectionTitle("RULES"),
                ruleHelpRow("⚠  Check", "Your king is under attack. You must remove the threat immediately."),
                ruleHelpRow("🏁  Checkmate", "Your king is in check and there is no legal move to escape. That loses the game."),
                ruleHelpRow("🤝  Stalemate", "The player to move has no legal moves, but is not in check. The game is a draw."),
                ruleHelpRow("♖♔  Castling", "A special move with king and rook. The king moves 2 squares toward the rook, and the rook jumps beside the king. Castling is not allowed if the king has moved, the rook has moved, pieces are in between, or the king passes through check."),
                ruleHelpRow("⚔  Capture", "Most pieces capture by moving onto a square occupied by an enemy piece. Pawns capture diagonally."),
                ruleHelpRow("✨  Promotion", "When a pawn reaches the last rank, it is promoted, usually to a queen."),
                ruleHelpRow("🕊  En Passant", "If a pawn moves forward 2 squares and lands beside your pawn, your pawn may capture it as if it had moved only 1 square. This must be done immediately on the next move."),
                ruleHelpRow("🔁  Draw by Agreement", "If one player offers a draw and the other accepts, the game ends in a draw."),
                ruleHelpRow("⏰  Time Control", "Each side has limited time. If your time runs out, you lose on time unless the game rules say otherwise."),
                ruleHelpRow("↩  Undo / Rematch", "In local play, undo can revert moves. In multiplayer, undo and rematch depend on the other player's response.")
        );

        VBox quickPlaySection = new VBox(10,
                helpSectionTitle("HOW TO PLAY HERE"),
                ruleHelpRow("🖱  Select and Move", "Click one of your pieces, then click a highlighted legal square to move it."),
                ruleHelpRow("🎮  Over the Board", "Both players use the same board and device."),
                ruleHelpRow("🌐  Multiplayer", "Two players connect and play from different devices on the same network."),
                ruleHelpRow("🕰  Time Menu", "Choose a time control from the menu on the right before starting a game.")
        );

        content.getChildren().addAll(title, intro, piecesSection, rulesSection, quickPlaySection);

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle(
                "-fx-background: transparent;" +
                        "-fx-background-color: transparent;"
        );
        scrollPane.setPrefViewportWidth(820);
        scrollPane.setPrefViewportHeight(620);

        Button closeBtn = classyButton("CLOSE");
        closeBtn.setOnAction(e -> hideHelpOverlay());

        VBox panel = new VBox(16, scrollPane, closeBtn);
        panel.setAlignment(javafx.geometry.Pos.CENTER);
        panel.setPadding(new Insets(22));
        panel.setMaxWidth(900);
        panel.setMaxHeight(760);
        panel.setStyle(
                "-fx-background-color: linear-gradient(to bottom, rgba(18,20,25,0.98), rgba(8,10,14,0.98));" +
                        "-fx-background-radius: 28px;" +
                        "-fx-border-radius: 28px;" +
                        "-fx-border-color: rgba(255,255,255,0.10);" +
                        "-fx-border-width: 1.2px;"
        );
        panel.setEffect(new DropShadow(34, Color.rgb(0, 0, 0, 0.68)));

        overlay.getChildren().add(panel);
        return overlay;
    }

    private void openHelpDialog() {
        helpOverlay.setVisible(true);
        helpOverlay.setManaged(true);
    }

    private void hideHelpOverlay() {
        helpOverlay.setVisible(false);
        helpOverlay.setManaged(false);
    }

    private Label helpSectionTitle(String text) {
        Label lbl = new Label(text);
        lbl.setTextFill(Color.rgb(255, 215, 120, 0.96));
        lbl.setStyle("-fx-font-size: 16px; -fx-font-weight: 900;");
        return lbl;
    }

    private HBox pieceHelpRow(String piece, String details) {
        Label pieceLabel = new Label(piece);
        pieceLabel.setMinWidth(190);
        pieceLabel.setPrefWidth(190);
        pieceLabel.setMaxWidth(190);
        pieceLabel.setWrapText(true);
        pieceLabel.setTextFill(Color.rgb(245, 245, 245, 0.96));
        pieceLabel.setStyle("-fx-font-size: 22px; -fx-font-weight: 900;");

        Label detailsLabel = new Label(details);
        detailsLabel.setWrapText(true);
        detailsLabel.setMaxWidth(470);
        detailsLabel.setTextFill(Color.rgb(225, 225, 225, 0.92));
        detailsLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 700;");

        HBox row = new HBox(18, pieceLabel, detailsLabel);
        row.setAlignment(javafx.geometry.Pos.TOP_LEFT);
        row.setPadding(new Insets(10, 12, 10, 12));
        row.setStyle(
                "-fx-background-color: rgba(255,255,255,0.05);" +
                        "-fx-background-radius: 14px;" +
                        "-fx-border-color: rgba(255,255,255,0.08);" +
                        "-fx-border-radius: 14px;"
        );
        return row;
    }

    private HBox ruleHelpRow(String icon, String details) {
        Label iconLabel = new Label(icon);
        iconLabel.setMinWidth(190);
        iconLabel.setPrefWidth(190);
        iconLabel.setMaxWidth(190);
        iconLabel.setWrapText(true);
        iconLabel.setTextFill(Color.rgb(245, 245, 245, 0.96));
        iconLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: 900;");

        Label detailsLabel = new Label(details);
        detailsLabel.setWrapText(true);
        detailsLabel.setMaxWidth(470);
        detailsLabel.setTextFill(Color.rgb(225, 225, 225, 0.92));
        detailsLabel.setStyle("-fx-font-size: 13px; -fx-font-weight: 700;");

        HBox row = new HBox(18, iconLabel, detailsLabel);
        row.setAlignment(javafx.geometry.Pos.TOP_LEFT);
        row.setPadding(new Insets(10, 12, 10, 12));
        row.setStyle(
                "-fx-background-color: rgba(255,255,255,0.05);" +
                        "-fx-background-radius: 14px;" +
                        "-fx-border-color: rgba(255,255,255,0.08);" +
                        "-fx-border-radius: 14px;"
        );
        return row;
    }
    private void openSettingsDialog() {
        refreshSettingsOverlay();
        settingsPreviewDirty = false;
        settingsOverlay.setVisible(true);
        settingsOverlay.setManaged(true);
    }
    private VBox buildTimeControlBox() {
        Label title = new Label("TIME CONTROL");
        title.setTextFill(Color.rgb(240, 240, 240, 0.95));
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 900;");

        VBox box = new VBox(14);
        box.setAlignment(javafx.geometry.Pos.CENTER);
        box.setPadding(new Insets(20));
        box.setPrefWidth(260);
        box.setMaxWidth(260);
        box.setStyle(
                "-fx-background-color: rgba(10,10,12,0.58);" +
                        "-fx-background-radius: 26px;" +
                        "-fx-border-radius: 26px;" +
                        "-fx-border-color: rgba(255,255,255,0.08);" +
                        "-fx-border-width: 1px;"
        );
        box.setEffect(new DropShadow(20, Color.rgb(0, 0, 0, 0.40)));

        box.getChildren().add(title);

        for (TimeControl tc : TimeControl.presets()) {
            Button b = classyButton(tc.label());
            b.setPrefWidth(210);
            b.setOnAction(e -> {
                selectedTimeControl = tc;
                refreshTimeControlButtons();
            });
            timeButtons.add(b);
            box.getChildren().add(b);
        }

        refreshTimeControlButtons();
        return box;
    }

    private void refreshTimeControlButtons() {
        if (selectedTimeControl == null) {
            selectedTimeControl = TimeControl.defaultControl();
        }

        for (Button b : timeButtons) {
            if (b.getText().equals(selectedTimeControl.label())) {
                b.setStyle(selectedButtonStyle());
                b.setEffect(new DropShadow(18, Color.rgb(255, 215, 0, 0.22)));
            } else {
                b.setStyle(normalButtonStyle());
                b.setEffect(null);
            }
        }
    }

    private void startGameFromOverlay() {
        leavingScreen = false;
        rematchRequestPending = false;
        gameStarted = true;
        resultShown = false;
        selected = null;
        legalTargets = Collections.emptySet();

        game.reset();
        applySelectedTimeControl();

        startOverlay.setVisible(false);
        startOverlay.setManaged(false);

        startClock();
        refresh();
    }

    private void applySelectedTimeControl() {
        if (selectedTimeControl == null) {
            selectedTimeControl = TimeControl.defaultControl();
        }

        whiteSeconds = selectedTimeControl.baseSeconds();
        blackSeconds = selectedTimeControl.baseSeconds();
        refreshClocks();
    }

    private void syncControls() {
        boolean playable = gameStarted && !startOverlay.isVisible();

        if (undoBtn != null) {
            if (multiplayerMode) {
                undoBtn.setDisable(!playable || game.isGameOver() || undoRequestPending);
            } else {
                undoBtn.setDisable(!playable || !game.canUndo());
            }
        }

        boolean hasOffer = playable && game.hasDrawOffer();
        boolean opponentOffered = hasOffer &&
                (multiplayerMode
                        ? game.getDrawOfferFrom() != localSide
                        : game.getDrawOfferFrom() != game.getTurn());

        if (hasOffer) {
            if (multiplayerMode) {
                drawBanner.setText(game.getDrawOfferFrom() == localSide ? "You offered a draw" : "Opponent offered a draw");
            } else {
                drawBanner.setText("Draw offered by " + game.getDrawOfferFrom());
            }
            drawBanner.setVisible(true);
            drawBanner.setManaged(true);
        } else {
            drawBanner.setVisible(false);
            drawBanner.setManaged(false);
        }

        acceptDrawBtn.setVisible(opponentOffered);
        acceptDrawBtn.setManaged(opponentOffered);

        declineDrawBtn.setVisible(opponentOffered);
        declineDrawBtn.setManaged(opponentOffered);

        offerDrawBtn.setDisable(!playable || game.isGameOver() || hasOffer);
        resignBtn.setDisable(!playable || game.isGameOver());
        newGameBtn.setDisable(!playable || (multiplayerMode && game.isGameOver()));

        if (rematchBtn != null) {
            boolean showRematch = multiplayerMode && game.isGameOver();
            rematchBtn.setVisible(showRematch);
            rematchBtn.setManaged(showRematch);
            rematchBtn.setDisable(!showRematch || rematchRequestPending);
        }
    }

    private Button classyButton(String text) {
        Button b = new Button(text);
        b.setPrefWidth(210);
        b.setPrefHeight(36);
        b.setFocusTraversable(false);
        b.setStyle(normalButtonStyle());

        DropShadow glow = new DropShadow(18, Color.rgb(255, 215, 0, 0.18));

        b.setOnMouseEntered(e -> {
            if (!timeButtons.contains(b) || !b.getText().equals(selectedTimeControl.label())) {
                b.setStyle(hoverButtonStyle());
            }
            b.setEffect(glow);
            b.setScaleX(1.02);
            b.setScaleY(1.02);
        });

        b.setOnMouseExited(e -> {
            if (timeButtons.contains(b) && b.getText().equals(selectedTimeControl.label())) {
                b.setStyle(selectedButtonStyle());
                b.setEffect(new DropShadow(18, Color.rgb(255, 215, 0, 0.22)));
            } else {
                b.setStyle(normalButtonStyle());
                b.setEffect(null);
            }
            b.setScaleX(1.0);
            b.setScaleY(1.0);
        });

        return b;
    }

    private String normalButtonStyle() {
        return "-fx-background-color: linear-gradient(to bottom, rgba(36,36,44,0.88), rgba(14,14,18,0.88));" +
                "-fx-text-fill: rgba(255,255,255,0.92);" +
                "-fx-font-size: 12px;" +
                "-fx-font-weight: 900;" +
                "-fx-background-radius: 18px;" +
                "-fx-border-radius: 18px;" +
                "-fx-border-color: rgba(255,255,255,0.14);" +
                "-fx-border-width: 1.0px;" +
                "-fx-cursor: hand;";
    }

    private String hoverButtonStyle() {
        return "-fx-background-color: linear-gradient(to bottom, rgba(60,60,72,0.92), rgba(18,18,22,0.92));" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 12px;" +
                "-fx-font-weight: 900;" +
                "-fx-background-radius: 18px;" +
                "-fx-border-radius: 18px;" +
                "-fx-border-color: rgba(255,215,0,0.38);" +
                "-fx-border-width: 1.1px;" +
                "-fx-cursor: hand;";
    }

    private String selectedButtonStyle() {
        return "-fx-background-color: linear-gradient(to bottom, rgba(255,215,0,0.95), rgba(214,170,0,0.95));" +
                "-fx-text-fill: black;" +
                "-fx-font-size: 12px;" +
                "-fx-font-weight: 900;" +
                "-fx-background-radius: 18px;" +
                "-fx-border-radius: 18px;" +
                "-fx-border-color: rgba(255,255,255,0.30);" +
                "-fx-border-width: 1.2px;" +
                "-fx-cursor: hand;";
    }

    private void startClock() {
        stopClockIfRunning();

        clockTimer = new Timeline(new KeyFrame(Duration.seconds(1), e -> {
            if (!gameStarted || game.isGameOver()) return;

            if (game.getTurn() == twinknight.core.Color.WHITE) {
                if (whiteSeconds > 0) whiteSeconds--;
                if (whiteSeconds <= 0) {
                    whiteSeconds = 0;
                    refreshClocks();
                    game.loseOnTime(twinknight.core.Color.WHITE);
                    if (multiplayerMode && multiplayer != null) multiplayer.sendLoseOnTime(twinknight.core.Color.WHITE);
                    stopClockIfRunning();
                    refresh();
                    showResultPopupIfNeeded();
                    return;
                }
            } else {
                if (blackSeconds > 0) blackSeconds--;
                if (blackSeconds <= 0) {
                    blackSeconds = 0;
                    refreshClocks();
                    game.loseOnTime(twinknight.core.Color.BLACK);
                    if (multiplayerMode && multiplayer != null) multiplayer.sendLoseOnTime(twinknight.core.Color.BLACK);
                    stopClockIfRunning();
                    refresh();
                    showResultPopupIfNeeded();
                    return;
                }
            }

            refreshClocks();
        }));
        clockTimer.setCycleCount(Timeline.INDEFINITE);
        clockTimer.play();
    }

    private void refreshClocks() {
        blackClock.setText("Black: " + fmt(blackSeconds));
        whiteClock.setText("White: " + fmt(whiteSeconds));
    }

    private String fmt(int seconds) {
        int m = seconds / 60;
        int s = seconds % 60;
        return String.format("%02d:%02d", m, s);
    }

    /**
     * Builds the captured pieces panel that sits to the right of the board.
     * Shows which pieces each side has lost.
     */
    private VBox buildCapturedSidePanel() {
        Label title = new Label("CAPTURED");
        title.setTextFill(Color.rgb(200, 200, 200, 0.80));
        title.setStyle("-fx-font-size: 11px; -fx-font-weight: 900;");

        Label blackTookTitle = new Label("Black took");
        blackTookTitle.setTextFill(Color.rgb(160, 160, 160, 0.70));
        blackTookTitle.setStyle("-fx-font-size: 10px; -fx-font-weight: 700;");

        whiteCapturedLabel.setWrapText(true);
        whiteCapturedLabel.setMaxWidth(110);
        whiteCapturedLabel.setStyle("-fx-font-size: 15px;");
        whiteCapturedLabel.setTextFill(Color.rgb(248, 248, 252, 0.92));

        Label whiteTookTitle = new Label("White took");
        whiteTookTitle.setTextFill(Color.rgb(160, 160, 160, 0.70));
        whiteTookTitle.setStyle("-fx-font-size: 10px; -fx-font-weight: 700;");

        blackCapturedLabel.setWrapText(true);
        blackCapturedLabel.setMaxWidth(110);
        blackCapturedLabel.setStyle("-fx-font-size: 15px;");
        blackCapturedLabel.setTextFill(Color.rgb(255, 215, 55, 0.92));

        VBox blackCapturedBox = new VBox(6, blackTookTitle, whiteCapturedLabel);
        blackCapturedBox.setAlignment(javafx.geometry.Pos.TOP_LEFT);

        VBox whiteCapturedBox = new VBox(6, whiteTookTitle, blackCapturedLabel);
        whiteCapturedBox.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        BorderPane content = new BorderPane();
        content.setTop(blackCapturedBox);
        content.setCenter(whiteCapturedBox);
        BorderPane.setAlignment(blackCapturedBox, javafx.geometry.Pos.TOP_LEFT);
        BorderPane.setAlignment(whiteCapturedBox, javafx.geometry.Pos.CENTER_LEFT);

        VBox panel = new VBox(8, title, new Separator(), content);
        panel.setPadding(new Insets(10, 10, 10, 10));
        panel.setPrefWidth(120);
        panel.setMaxWidth(120);
        panel.setPrefHeight((TILE * 8) + 12);
        VBox.setVgrow(content, Priority.ALWAYS);
        panel.setStyle(
                "-fx-background-color: rgba(16,17,20,0.82);" +
                        "-fx-background-radius: 14px;" +
                        "-fx-border-radius: 14px;" +
                        "-fx-border-color: rgba(255,255,255,0.08);" +
                        "-fx-border-width: 1px;"
        );
        return panel;
    }

    /**
     * Counts how many pieces of capturedColor are currently missing from the board
     * by comparing the live board state to the starting counts.
     * Returns a string of unicode piece symbols representing what was taken.
     */
    private String buildCapturedString(twinknight.core.Color capturedColor) {
        int pawns = 0, rooks = 0, knights = 0, bishops = 0, queens = 0;
        ChessBoard b = game.getChessBoard();
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece p = b.get(new Pos(r, c));
                if (p == null || p.getColor() != capturedColor) continue;
                if (p instanceof Pawn)   pawns++;
                else if (p instanceof Rook)   rooks++;
                else if (p instanceof Knight) knights++;
                else if (p instanceof Bishop) bishops++;
                else if (p instanceof Queen)  queens++;
            }
        }
        int capP = 8 - pawns;
        int capR = 2 - rooks;
        int capN = 2 - knights;
        int capB = 2 - bishops;
        int capQ = 1 - queens;

        boolean white = (capturedColor == twinknight.core.Color.WHITE);
        String pSym = white ? "♙" : "♟";
        String rSym = white ? "♖" : "♜";
        String nSym = white ? "♘" : "♞";
        String bSym = white ? "♗" : "♝";
        String qSym = white ? "♕" : "♛";

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.max(0, capQ); i++) sb.append(qSym);
        for (int i = 0; i < Math.max(0, capR); i++) sb.append(rSym);
        for (int i = 0; i < Math.max(0, capB); i++) sb.append(bSym);
        for (int i = 0; i < Math.max(0, capN); i++) sb.append(nSym);
        for (int i = 0; i < Math.max(0, capP); i++) sb.append(pSym);

        return sb.toString();
    }

    private void refresh() {
        if (!gameStarted) {
            turnLabel.setText("Mode: " + modeName + " • " + selectedTimeControl.label());
            gameLabel.setText("Choose mode and time control");
        } else {
            if (multiplayerMode) {
                turnLabel.setText("Turn: " + game.getTurn() + " • " + modeName + " • You: " + localSide + " • " + selectedTimeControl.label());
            } else {
                turnLabel.setText("Turn: " + game.getTurn() + " • " + modeName + " • " + selectedTimeControl.label());
            }
            gameLabel.setText(game.getStatusLine());
        }

        movesArea.setText(game.getMoveListText());

        syncControls();
        refreshClocks();

        // Update captured piece displays
        whiteCapturedLabel.setText(buildCapturedString(twinknight.core.Color.WHITE));
        blackCapturedLabel.setText(buildCapturedString(twinknight.core.Color.BLACK));

        grid.getChildren().clear();
        ChessBoard board = game.getChessBoard();
        boolean flipped = isBoardFlipped();

        for (int visualRow = 0; visualRow < 8; visualRow++) {
            for (int visualCol = 0; visualCol < 8; visualCol++) {

                // When flipped, visual row 0 = board row 7 (rank 1 at top for black)
                // and visual col 0 = board col 7 (h-file on the left for black).
                int boardRow = flipped ? (7 - visualRow) : visualRow;
                int boardCol = flipped ? (7 - visualCol) : visualCol;
                Pos p = new Pos(boardRow, boardCol);

                StackPane cell = new StackPane();
                cell.setPrefSize(TILE, TILE);
                cell.setMinSize(TILE, TILE);   // lock size — prevents stretching when
                cell.setMaxSize(TILE, TILE);   // border CSS is toggled on/off

                boolean light = (boardRow + boardCol) % 2 == 0;
                String tileStyle = light
                        ? "linear-gradient(to bottom, rgba(114,118,128,1), rgba(79,83,92,1))"
                        : "linear-gradient(to bottom, rgba(38,42,48,1), rgba(20,23,28,1))";
                Piece piece = board.get(p);
                boolean isCheckedKing = piece instanceof King && game.isInCheck(piece.getColor());

                String style = "-fx-background-color: " + tileStyle + ";" +
                        "-fx-border-color: rgba(255,255,255,0.045);" +
                        "-fx-border-width: 0.55px;";

                // Last-move highlight — soft blue tint on from and to squares
                boolean isLastMove = (lastMoveFrom != null && lastMoveFrom.equals(p))
                        || (lastMoveTo   != null && lastMoveTo.equals(p));
                if (isLastMove) {
                    style += "-fx-background-insets: 0, 3;" +
                            "-fx-background-color: " + tileStyle + ", rgba(92,151,255,0.20);" +
                            "-fx-border-color: rgba(120,175,255,0.82);" +
                            "-fx-border-width: 1.8px;";
                }

                // Selected piece — gold border (overrides last-move if same square)
                if (selected != null && selected.equals(p)) {
                    style += "-fx-background-insets: 0, 3;" +
                            "-fx-background-color: " + tileStyle + ", rgba(255,215,0,0.18);" +
                            "-fx-border-color: rgba(255,215,0,0.95);" +
                            "-fx-border-width: 2.2px;";
                }

                if (isCheckedKing) {
                    style += "-fx-background-insets: 0, 4;" +
                            "-fx-background-color: " + tileStyle + ", rgba(210,48,48,0.28);" +
                            "-fx-border-color: rgba(255,88,88,0.92);" +
                            "-fx-border-width: 2.2px;";
                }

                // Legal destinations — green border
                boolean isLegalTarget = legalTargets != null && legalTargets.contains(p);
                boolean isCaptureTarget = isLegalTarget && game.getChessBoard().get(p) != null && selected != null;
                if (isLegalTarget && !isCaptureTarget) {
                    style += "-fx-background-insets: 0, 22;" +
                            "-fx-background-color: " + tileStyle + ", rgba(123,212,155,0.36);";
                } else if (isCaptureTarget) {
                    style += "-fx-background-insets: 0, 5;" +
                            "-fx-background-color: " + tileStyle + ", rgba(255,120,120,0.16);" +
                            "-fx-border-color: rgba(255,120,120,0.75);" +
                            "-fx-border-width: 2px;";
                }

                cell.setStyle(style);
                cell.setCursor(javafx.scene.Cursor.HAND);

                Label pieceLabel = new Label(pieceToChar(piece));
                pieceLabel.setStyle("-fx-font-size: 42px; -fx-font-weight: 900;");

                if (piece == null) {
                    pieceLabel.setText("");
                    pieceLabel.setEffect(null);
                } else if (piece.getColor() == twinknight.core.Color.WHITE) {
                    pieceLabel.setTextFill(Color.rgb(248, 248, 252, 0.98));
                    pieceLabel.setEffect(new javafx.scene.effect.DropShadow(
                            12, Color.rgb(0, 0, 0, 0.82)
                    ));
                } else {
                    pieceLabel.setTextFill(Color.rgb(232, 191, 82, 0.98));
                    pieceLabel.setEffect(new javafx.scene.effect.DropShadow(
                            9, Color.rgb(0, 0, 0, 0.60)
                    ));
                }

                cell.getChildren().add(pieceLabel);
                addBoardCoordinates(cell, visualRow, visualCol, boardRow, boardCol, light, flipped);
                cell.setOnMouseClicked(e -> onCellClick(p));
                grid.add(cell, visualCol, visualRow);
            }
        }

        showResultPopupIfNeeded();
    }

    private void addBoardCoordinates(StackPane cell, int visualRow, int visualCol,
                                     int boardRow, int boardCol,
                                     boolean lightSquare, boolean flipped) {
        String textColor = lightSquare ? "rgba(18,20,24,0.58)" : "rgba(255,255,255,0.60)";

        // Rank numbers — drawn on the left edge (visualCol == 0)
        if (visualCol == 0) {
            // For white: rank = 8 - boardRow  (rank 8 at top, rank 1 at bottom)
            // For black: rank = boardRow + 1  (rank 1 at top, rank 8 at bottom)
            int rank = flipped ? (boardRow + 1) : (8 - boardRow);
            Label rankLabel = new Label(String.valueOf(rank));
            rankLabel.setMouseTransparent(true);
            rankLabel.setStyle("-fx-font-size: 10px; -fx-font-weight: 800; -fx-text-fill: " + textColor + ";");
            StackPane.setAlignment(rankLabel, javafx.geometry.Pos.TOP_LEFT);
            StackPane.setMargin(rankLabel, new Insets(5, 0, 0, 7));
            cell.getChildren().add(rankLabel);
        }

        // File letters — drawn on the bottom edge (visualRow == 7)
        if (visualRow == 7) {
            // For white: A on the left (col 0) through H on the right (col 7)
            // For black: H on the left (boardCol 7) through A on the right (boardCol 0)
            char file = (char) ('A' + boardCol);
            Label fileLabel = new Label(String.valueOf(file));
            fileLabel.setMouseTransparent(true);
            fileLabel.setStyle("-fx-font-size: 10px; -fx-font-weight: 800; -fx-text-fill: " + textColor + ";");
            StackPane.setAlignment(fileLabel, javafx.geometry.Pos.BOTTOM_RIGHT);
            StackPane.setMargin(fileLabel, new Insets(0, 7, 5, 0));
            cell.getChildren().add(fileLabel);
        }
    }

    private boolean isMyTurn() {
        return !multiplayerMode || game.getTurn() == localSide;
    }

    // Returns true when the board should be rendered from black's perspective.
    // In over-the-board mode, the board flips to the side whose turn it is.
    // In multiplayer, the board stays fixed to the local player's color.
    private boolean isBoardFlipped() {
        if (multiplayerMode) {
            return localSide == twinknight.core.Color.BLACK;
        }
        return gameStarted
                && "OVER THE BOARD".equals(modeName)
                && game.getTurn() == twinknight.core.Color.BLACK;
    }

    private void updateClockBarLayout() {
        if (topBar == null || bottomBar == null) return;

        topBar.getChildren().clear();
        bottomBar.getChildren().clear();

        if (multiplayerMode && localSide == twinknight.core.Color.BLACK) {
            topBar.getChildren().add(whiteClock);
            bottomBar.getChildren().add(blackClock);
        } else {
            topBar.getChildren().add(blackClock);
            bottomBar.getChildren().add(whiteClock);
        }
    }

    private void cleanupMultiplayer() {
        if (multiplayer != null) {
            try {
                if (multiplayerMode) {
                    multiplayer.leaveSession();
                } else {
                    multiplayer.close();
                }
            } catch (Exception ignored) {
            }
            multiplayer = null;
        }
        multiplayerMode = false;
        localSide = twinknight.core.Color.WHITE;
        undoRequestPending = false;
        rematchRequestPending = false;
        updateClockBarLayout();
    }

    private void exitToMainMenu() {
        leavingScreen = true;
        stopClockIfRunning();
        cleanupMultiplayer();
        onExitToOpeningMenu.run();
    }

    private void startMultiplayerGameAfterConnect(twinknight.core.Color assignedColor, TimeControl tc) {
        leavingScreen = false;
        rematchRequestPending = false;
        multiplayerMode = true;
        localSide = assignedColor;
        selectedTimeControl = tc;

        modeName = "MULTIPLAYER (" + assignedColor + ")";
        gameStarted = true;
        resultShown = false;
        selected = null;
        legalTargets = Collections.emptySet();

        game.reset();
        applySelectedTimeControl();
        updateClockBarLayout();

        startOverlay.setVisible(false);
        startOverlay.setManaged(false);

        startClock();
        refresh();
    }

    private void startRematch() {
        rematchRequestPending = false;
        resultShown = false;
        selected = null;
        legalTargets = Collections.emptySet();
        gameStarted = true;

        if (multiplayerMode) {
            localSide = localSide.opposite();
            modeName = "MULTIPLAYER (" + localSide + ")";
        }

        game.reset();
        applySelectedTimeControl();
        updateClockBarLayout();
        lastMoveFrom = null;
        lastMoveTo = null;

        endgameOverlay.setVisible(false);
        endgameOverlay.setManaged(false);

        startOverlay.setVisible(false);
        startOverlay.setManaged(false);

        startClock();
        refresh();
    }

    private MultiplayerSession.Listener createNetListener() {
        return new MultiplayerSession.Listener() {
            @Override
            public void onInfo(String text) {
                Platform.runLater(() -> gameLabel.setText(text));
            }

            @Override
            public void onConnected(twinknight.core.Color assignedColor, TimeControl tc, String peerAddress) {
                Platform.runLater(() -> {
                    startMultiplayerGameAfterConnect(assignedColor, tc);

                    showThemedPopup(
                            "CONNECTED",
                            "Opponent: " + peerAddress + "\nYou are playing: " + assignedColor,
                            false,
                            "OK",
                            null,
                            null,
                            null
                    );
                });
            }

            @Override
            public void onRemoteMove(Move move, int remoteWhite, int remoteBlack, char promotionType) {
                Platform.runLater(() -> {
                    Piece movingPiece = game.getChessBoard().get(move.from());
                    Piece targetPiece = game.getChessBoard().get(move.to());

                    boolean wasCapture = targetPiece != null;
                    boolean wasPromotion = isPromotionMove(movingPiece, move.to());

                    boolean moved = game.tryMove(move, promotionType);
                    if (moved) {
                        lastMoveFrom = move.from();   // record for highlight
                        lastMoveTo   = move.to();

                        whiteSeconds = remoteWhite;
                        blackSeconds = remoteBlack;

                        playMoveSound(wasCapture, wasPromotion);

                        if (game.isInCheck(game.getTurn())) {
                            SoundManager.getInstance().playCheck();
                        }

                        selected = null;
                        legalTargets = Collections.emptySet();
                        refresh();
                    }
                });
            }

            @Override
            public void onRemoteDrawOffer() {
                Platform.runLater(() -> {
                    twinknight.core.Color remoteSide =
                            (localSide == twinknight.core.Color.WHITE)
                                    ? twinknight.core.Color.BLACK
                                    : twinknight.core.Color.WHITE;

                    game.offerDraw(remoteSide);
                    refresh();
                });
            }

            @Override
            public void onRemoteDrawAccept() {
                Platform.runLater(() -> {
                    twinknight.core.Color remoteSide =
                            (localSide == twinknight.core.Color.WHITE)
                                    ? twinknight.core.Color.BLACK
                                    : twinknight.core.Color.WHITE;

                    game.acceptDraw(remoteSide);
                    stopClockIfRunning();
                    refresh();
                    showResultPopupIfNeeded();
                });
            }


            @Override
            public void onRemoteDrawDecline() {
                Platform.runLater(() -> {
                    twinknight.core.Color remoteSide =
                            (localSide == twinknight.core.Color.WHITE)
                                    ? twinknight.core.Color.BLACK
                                    : twinknight.core.Color.WHITE;

                    game.declineDraw(remoteSide);
                    refresh();
                });
            }

            @Override
            public void onRemoteResign() {
                Platform.runLater(() -> {
                    // The remote player resigned — their color is always the opposite of our localSide.
                    // Using game.getTurn() here is wrong: if the opponent resigns on our turn,
                    // game.getTurn() is our color and we would accidentally resign ourselves.
                    game.resign(localSide.opposite());
                    stopClockIfRunning();
                    refresh();
                    showResultPopupIfNeeded();
                });
            }

            @Override
            public void onRemoteLoseOnTime(twinknight.core.Color loser) {
                Platform.runLater(() -> {
                    game.loseOnTime(loser);
                    stopClockIfRunning();
                    refresh();
                    showResultPopupIfNeeded();
                });
            }

            @Override
            public void onRemoteUndoRequest() {
                Platform.runLater(() -> {
                    showThemedPopup(
                            "UNDO REQUEST",
                            "Opponent requested undo of the last move.\nAccept it?",
                            true,
                            "ACCEPT",
                            "DECLINE",
                            () -> {
                                if (game.undo()) {
                                    lastMoveFrom = game.getLastMoveFrom();
                                    lastMoveTo = game.getLastMoveTo();
                                } else {
                                    lastMoveFrom = null;
                                    lastMoveTo = null;
                                }
                                selected = null;
                                legalTargets = Collections.emptySet();
                                if (multiplayer != null) {
                                    multiplayer.sendUndoAccept(
                                            whiteSeconds,
                                            blackSeconds,
                                            String.join(",", game.getPlies())
                                    );
                                }
                                refresh();
                            },
                            () -> {
                                if (multiplayer != null) multiplayer.sendUndoDecline();
                            }
                    );
                });
            }

            @Override
            public void onRemoteUndoAccept(int remoteWhite, int remoteBlack, String pliesCsv) {
                Platform.runLater(() -> {
                    undoRequestPending = false;
                    if (pliesCsv != null) {
                        game.reset();
                        if (!pliesCsv.isBlank()) {
                            game.loadMovesFromSan(List.of(pliesCsv.split(",")));
                        }
                    }
                    lastMoveFrom = game.getLastMoveFrom();
                    lastMoveTo = game.getLastMoveTo();
                    if (remoteWhite >= 0) whiteSeconds = remoteWhite;
                    if (remoteBlack >= 0) blackSeconds = remoteBlack;
                    selected = null;
                    legalTargets = Collections.emptySet();
                    refresh();
                });
            }

            @Override
            public void onRemoteUndoDecline() {
                Platform.runLater(() -> {
                    undoRequestPending = false;
                    showThemedPopup(
                            "NOTICE",
                            "Opponent declined your undo request.",
                            false,
                            "OK",
                            null,
                            null,
                            null
                    );
                });
            }

            @Override
            public void onRemoteNewGame(TimeControl tc) {
                Platform.runLater(() -> {
                    selectedTimeControl = tc;
                    game.reset();
                    applySelectedTimeControl();
                    selected = null;
                    legalTargets = Collections.emptySet();
                    resultShown = false;
                    rematchRequestPending = false;
                    gameStarted = true;
                    startClock();
                    refresh();
                });
            }

            @Override
            public void onRemoteRematchRequest() {
                Platform.runLater(() -> {
                    rematchRequestPending = false;
                    if (multiplayer != null) {
                        multiplayer.sendRematchAccept();
                    }
                    startRematch();
                });
            }

            @Override
            public void onRemoteRematchAccept() {
                Platform.runLater(() -> {
                    rematchRequestPending = false;
                    startRematch();
                });
            }

            @Override
            public void onRemoteRematchDecline() {
                Platform.runLater(() -> {
                    rematchRequestPending = false;
                    showThemedPopup(
                            "REMATCH DECLINED",
                            "Opponent declined the rematch request.",
                            false,
                            "OK",
                            null,
                            null,
                            null
                    );
                    syncControls();
                });
            }

            @Override
            public void onDisconnected(String reason) {
                Platform.runLater(() -> {
                    if (leavingScreen) return;

                    stopClockIfRunning();
                    cleanupMultiplayer();

                    showThemedPopup(
                            "DISCONNECTED",
                            "Network match ended.\n" + reason,
                            false,
                            "OK",
                            null,
                            () -> onExitToOpeningMenu.run(),
                            null
                    );
                });
            }

            @Override
            public void onError(String message, Exception ex) {
                Platform.runLater(() -> {
                    showThemedPopup(
                            "NETWORK ERROR",
                            ex == null ? message : message + "\n" + ex.getMessage(),
                            false,
                            "OK",
                            null,
                            null,
                            null
                    );
                });
            }
        };
    }

    private void openMultiplayerDialog() {
        if (selectedTimeControl == null) {
            selectedTimeControl = TimeControl.defaultControl();
        }

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("Multiplayer");

        ButtonType connectType = new ButtonType("Connect", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(connectType, ButtonType.CANCEL);

        RadioButton hostBtn = new RadioButton("Host game");
        RadioButton joinBtn = new RadioButton("Join game");
        ToggleGroup tg = new ToggleGroup();
        hostBtn.setToggleGroup(tg);
        joinBtn.setToggleGroup(tg);
        hostBtn.setSelected(true);

        TextField ipField = new TextField("127.0.0.1");
        TextField portField = new TextField("55555");

        ipField.setDisable(true);
        hostBtn.setOnAction(e -> ipField.setDisable(true));
        joinBtn.setOnAction(e -> ipField.setDisable(false));

        VBox box = new VBox(
                10,
                new Label("Choose mode:"),
                hostBtn,
                joinBtn,
                new Label("Host IP (only for join):"),
                ipField,
                new Label("Port:"),
                portField
        );
        box.setPadding(new Insets(12));

        dialog.getDialogPane().setContent(box);

        Optional<ButtonType> result = dialog.showAndWait();
        if (result.isEmpty() || result.get() != connectType) return;

        try {
            int port = Integer.parseInt(portField.getText().trim());

            cleanupMultiplayer();

            if (hostBtn.isSelected()) {
                multiplayer = MultiplayerSession.host(port, selectedTimeControl, createNetListener());

                showThemedPopup(
                        "HOSTING",
                        "Game hosted.\nShare your LAN IP and port " + port + " with the other player.",
                        false,
                        "OK",
                        null,
                        null,
                        null
                );

                modeName = "MULTIPLAYER (HOSTING)";
                refresh();
            } else {
                String ip = ipField.getText().trim();
                multiplayer = MultiplayerSession.join(ip, port, createNetListener());
                modeName = "MULTIPLAYER (CONNECTING)";
                refresh();
            }
        } catch (Exception ex) {
            showThemedPopup(
                    "MULTIPLAYER ERROR",
                    "Could not start multiplayer.\n" + ex.getMessage(),
                    false,
                    "OK",
                    null,
                    null,
                    null
            );
        }
    }

    private void onCellClick(Pos p) {
        if (!gameStarted || startOverlay.isVisible() || game.isGameOver()
                || promotionOverlay.isVisible() || settingsOverlay.isVisible()
                || helpOverlay.isVisible()) return;
        if (!isMyTurn()) return;

        ChessBoard board = game.getChessBoard();
        Piece clicked = board.get(p);

        if (selected == null) {
            if (clicked != null && clicked.getColor() == game.getTurn()) {
                selected = p;
                legalTargets = game.legalDestinations(selected);
                refresh();
            }
            return;
        }

        // Check legal targets FIRST — this allows the Chess960 king→rook castling
        // gesture to fire even though the rook is a friendly piece.
        if (legalTargets != null && legalTargets.contains(p)) {
            twinknight.core.Color mover = game.getTurn();

            Piece movingPiece = board.get(selected);
            Piece targetPiece = board.get(p);

            boolean wasCapture = targetPiece != null
                    && targetPiece.getColor() != game.getTurn(); // exclude own rook in Chess960
            boolean wasPromotion = isPromotionMove(movingPiece, p);
            Move move = new Move(selected, p);

            if (wasPromotion) {
                showPromotionOverlay(move, wasCapture, mover);
                return;
            }

            executeMove(move, mover, wasCapture, false, 'Q');
            return;
        }

        // Re-select a different friendly piece
        if (clicked != null && clicked.getColor() == game.getTurn()) {
            selected = p;
            legalTargets = game.legalDestinations(selected);
            refresh();
            return;
        }

        selected = null;
        legalTargets = Collections.emptySet();
        refresh();
    }

    private boolean isPromotionMove(Piece movingPiece, Pos destination) {
        if (!(movingPiece instanceof Pawn)) return false;

        return (movingPiece.getColor() == twinknight.core.Color.WHITE && destination.row() == 0)
                || (movingPiece.getColor() == twinknight.core.Color.BLACK && destination.row() == 7);
    }

    private void executeMove(Move move, twinknight.core.Color mover, boolean wasCapture,
                             boolean wasPromotion, char promotionType) {
        boolean moved = game.tryMove(move, promotionType);
        if (moved) {
            lastMoveFrom = move.from();
            lastMoveTo = move.to();

            if (mover == twinknight.core.Color.WHITE) {
                whiteSeconds += selectedTimeControl.incrementSeconds();
            } else {
                blackSeconds += selectedTimeControl.incrementSeconds();
            }

            playMoveSound(wasCapture, wasPromotion);

            if (game.isInCheck(game.getTurn())) {
                SoundManager.getInstance().playCheck();
            }

            if (multiplayerMode && multiplayer != null) {
                multiplayer.sendMove(move, whiteSeconds, blackSeconds, promotionType);
            }
        }

        selected = null;
        legalTargets = Collections.emptySet();
        refresh();
    }

    private void playMoveSound(boolean wasCapture, boolean wasPromotion) {
        if (wasPromotion) {
            SoundManager.getInstance().playPromotion();
        } else if (wasCapture) {
            SoundManager.getInstance().playCapture();
        } else {
            SoundManager.getInstance().playMove();
        }
    }

    private String pieceToChar(Piece piece) {
        if (piece == null) return "";

        boolean w = piece.getColor() == twinknight.core.Color.WHITE;

        if (piece instanceof King) return w ? "♔" : "♚";
        if (piece instanceof Queen) return w ? "♕" : "♛";
        if (piece instanceof Rook) return w ? "♖" : "♜";
        if (piece instanceof Bishop) return w ? "♗" : "♝";
        if (piece instanceof Knight) return w ? "♘" : "♞";
        if (piece instanceof Pawn) return w ? "♙" : "♟";

        return "?";
    }

    private void stopClockIfRunning() {
        if (clockTimer != null) clockTimer.stop();
    }

    private StackPane buildEndgameOverlay() {
        StackPane overlay = new StackPane();
        overlay.setVisible(false);
        overlay.setManaged(false);
        overlay.setStyle("-fx-background-color: rgba(8,8,12,0.96);");

        Label title = new Label();
        title.setStyle("-fx-font-size: 42px; -fx-font-weight: bold;");
        title.setTextFill(javafx.scene.paint.Color.GOLD);

        Label reason = new Label();
        reason.setStyle("-fx-font-size: 18px; -fx-font-weight: 700;");
        reason.setTextFill(javafx.scene.paint.Color.rgb(235,235,235,0.95));

        Button ok = classyButton("NEW GAME");
        ok.setOnAction(e -> {
            overlay.setVisible(false);
            overlay.setManaged(false);
            resultShown = false;
            resetBoardState();
        });

        VBox box = new VBox(20, title, reason, ok);
        box.setAlignment(javafx.geometry.Pos.CENTER);

        overlay.getChildren().add(box);
        overlay.setUserData(new Label[]{title, reason});

        return overlay;
    }

    private void showResultPopupIfNeeded() {
        if (!gameStarted || !game.isGameOver() || resultShown) return;

        resultShown = true;
        stopClockIfRunning();

        Label[] labels = (Label[]) endgameOverlay.getUserData();
        Label title = labels[0];
        Label reason = labels[1];

        switch (game.getResultType()) {
            case WHITE_WIN -> title.setText("WHITE WINS");
            case BLACK_WIN -> title.setText("BLACK WINS");
            case DRAW -> title.setText("DRAW");
            default -> title.setText("GAME OVER");
        }

        reason.setText(game.getResultReason());

        endgameOverlay.setVisible(true);
        endgameOverlay.setManaged(true);
    }

    private void resetBoardState() {
        leavingScreen = false;
        rematchRequestPending = false;
        cleanupMultiplayer();

        game.reset();
        selected = null;
        legalTargets = Collections.emptySet();
        lastMoveFrom = null;
        lastMoveTo   = null;
        resultShown = false;
        gameStarted = false;

        applySelectedTimeControl();

        endgameOverlay.setVisible(false);
        endgameOverlay.setManaged(false);

        startOverlay.setVisible(true);
        startOverlay.setManaged(true);

        stopClockIfRunning();
        refresh();
    }
}
