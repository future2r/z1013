package name.ulbricht.z1013;

import java.util.ResourceBundle;

import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.transform.Rotate;

/// The work surface: the board, dimmed, with the screen in its bezel over the HF modulator, the
/// keyboard with its ribbon cable to connector X2 and the red reset key at its real place.
/// Everything keeps the proportions of the design and scales with the space available.
final class WorkSurface extends Region {

    /// Size of the design in pixels.
    static final double DESIGN_WIDTH = 1060;
    static final double DESIGN_HEIGHT = 976;

    // Positions in the design
    private static final double BOARD_X = 20;
    private static final double BOARD_Y = 14;
    private static final double BOARD_WIDTH = 1020;
    private static final double BEZEL_X = 50;
    private static final double BEZEL_Y = 50;
    private static final double BEZEL_SIZE = 470;
    private static final double BEZEL_PADDING = 12;
    private static final double KEYBOARD_X = 410;
    private static final double KEYBOARD_Y = 650;
    private static final double KEYBOARD_WIDTH = 620;
    // The ribbon cable runs from connector X2 under the keyboard
    private static final double CABLE_X = 70;
    private static final double CABLE_Y = 626;
    private static final double CABLE_LENGTH = 346;
    private static final double CABLE_WIDTH = 22;
    private static final double CABLE_ANGLE = 10.5;
    private static final double WIRE = 4;
    private static final double KEY_INSET = 8;
    private static final double LABEL_GAP = 13;
    private static final double LABEL_SIZE = 12;
    // The board shows no activity and stays in the background
    private static final double DIM_SATURATION = -0.4;
    private static final double DIM_BRIGHTNESS = -0.45;

    private final Canvas board = new Canvas();
    private final ScreenView screen = new ScreenView();
    private final StackPane bezel = new StackPane(this.screen);
    private final Button resetKey = new Button();
    private final Label resetLabel = new Label("RESET");
    private final Region cable = new Region();
    private final Rotate cableAngle = new Rotate(CABLE_ANGLE);
    private final KeyboardView keyboard;

    /// Creates the work surface.
    ///
    /// @param reset presses the reset key of the Z1013
    /// @param keyboard the keyboard of the Z1013
    /// @param messages the texts of the user interface
    WorkSurface(final Runnable reset, final Keyboard keyboard, final ResourceBundle messages) {
        getStyleClass().add("work-surface");
        this.board.setEffect(new ColorAdjust(0, DIM_SATURATION, DIM_BRIGHTNESS, 0));
        this.keyboard = new KeyboardView(keyboard, messages);
        this.cable.getStyleClass().add("ribbon-cable");
        this.cable.getTransforms().add(this.cableAngle);
        this.cable.visibleProperty().bind(this.keyboard.visibleProperty());
        this.bezel.getStyleClass().add("bezel");
        this.resetKey.getStyleClass().add("reset-key");
        this.resetKey.setFocusTraversable(false);
        this.resetKey.setOnAction(_ -> reset.run());
        this.resetLabel.getStyleClass().add("reset-label");
        this.resetLabel.setMouseTransparent(true);
        getChildren().addAll(this.board, this.cable, this.bezel, this.keyboard, this.resetKey, this.resetLabel);
        // A click on the surface takes the keyboard focus back, e.g. from the command search
        setOnMousePressed(_ -> requestFocus());
    }

    /// Returns the screen.
    ///
    /// @return the view of the Z1013 screen
    ScreenView screen() {
        return this.screen;
    }

    /// Returns the on-screen keyboard.
    ///
    /// @return the keyboard lying on the board
    KeyboardView keyboard() {
        return this.keyboard;
    }

    @Override
    protected void layoutChildren() {
        final var scale = Math.min(getWidth() / DESIGN_WIDTH, getHeight() / DESIGN_HEIGHT);
        final var left = (getWidth() - DESIGN_WIDTH * scale) / 2;
        final var top = (getHeight() - DESIGN_HEIGHT * scale) / 2;

        final var boardWidth = Math.round(BOARD_WIDTH * scale);
        final var boardHeight = Math.round(boardWidth * Board.PLAN_HEIGHT / Board.PLAN_WIDTH);
        final var boardX = snapPositionX(left + BOARD_X * scale);
        final var boardY = snapPositionY(top + BOARD_Y * scale);
        if (this.board.getWidth() != boardWidth || this.board.getHeight() != boardHeight) {
            this.board.setWidth(boardWidth);
            this.board.setHeight(boardHeight);
            final var graphics = this.board.getGraphicsContext2D();
            graphics.clearRect(0, 0, boardWidth, boardHeight);
            Board.draw(graphics, boardWidth);
        }
        this.board.relocate(boardX, boardY);

        final var bezelSize = BEZEL_SIZE * scale;
        this.bezel.setPadding(new Insets(BEZEL_PADDING * scale));
        this.bezel.resizeRelocate(snapPositionX(left + BEZEL_X * scale), snapPositionY(top + BEZEL_Y * scale),
                snapSizeX(bezelSize), snapSizeY(bezelSize));

        final var cableWidth = CABLE_WIDTH * scale;
        restyle(this.cable, "-fx-background-color: linear-gradient(from 0px 0px to 0px " + WIRE * scale
                + "px, repeat, #d9d9d2 75%, #a8a8a0 75%);");
        this.cable.resizeRelocate(left + CABLE_X * scale, top + CABLE_Y * scale, CABLE_LENGTH * scale, cableWidth);
        this.cableAngle.setPivotY(cableWidth / 2);

        final var keyboardWidth = snapSizeX(KEYBOARD_WIDTH * scale);
        this.keyboard.resizeRelocate(snapPositionX(left + KEYBOARD_X * scale), snapPositionY(top + KEYBOARD_Y * scale),
                keyboardWidth, snapSizeY(this.keyboard.prefHeight(keyboardWidth)));

        final var boardScale = boardWidth / Board.PLAN_WIDTH;
        final var key = Board.RESET;
        final var keyX = boardX + key[0] * boardScale;
        final var keyY = boardY + key[1] * boardScale;
        final var keyWidth = (key[2] - key[0]) * boardScale;
        final var keyHeight = (key[3] - key[1]) * boardScale;
        restyle(this.resetKey, "-fx-background-insets: 0, 1, " + KEY_INSET * scale + ";");
        this.resetKey.resizeRelocate(snapPositionX(keyX), snapPositionY(keyY), snapSizeX(keyWidth),
                snapSizeY(keyHeight));
        restyle(this.resetLabel, "-fx-font-size: " + LABEL_SIZE * scale + "px;");
        final var labelHeight = this.resetLabel.prefHeight(-1);
        this.resetLabel.resizeRelocate(snapPositionX(keyX + keyWidth + LABEL_GAP * scale),
                snapPositionY(keyY + (keyHeight - labelHeight) / 2), this.resetLabel.prefWidth(-1), labelHeight);
    }

    // Changing the style applies the CSS again and lays out again, so only when it changes
    private static void restyle(final Node node, final String style) {
        if (!style.equals(node.getStyle())) {
            node.setStyle(style);
        }
    }

    @Override
    protected double computePrefWidth(final double height) {
        return DESIGN_WIDTH;
    }

    @Override
    protected double computePrefHeight(final double width) {
        return DESIGN_HEIGHT;
    }

    @Override
    protected double computeMinWidth(final double height) {
        return 0;
    }

    @Override
    protected double computeMinHeight(final double width) {
        return 0;
    }
}
