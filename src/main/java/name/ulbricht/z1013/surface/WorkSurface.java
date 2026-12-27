package name.ulbricht.z1013.surface;

import static name.ulbricht.z1013.ui.Nodes.restyle;
import static name.ulbricht.z1013.ui.Nodes.setClass;

import java.util.ResourceBundle;

import javafx.scene.canvas.Canvas;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;
import javafx.scene.transform.Rotate;

import name.ulbricht.z1013.machine.Keyboard;

/// The work surface: the board, dimmed, with the television set over the HF modulator, the
/// keyboard with its ribbon cable to connector X2 and the red reset key at its real place.
/// Everything keeps the proportions of the design and scales with the space available.
public final class WorkSurface extends Region {

    /// Width of the design in pixels.
    public static final double DESIGN_WIDTH = 1060;

    /// Height of the design in pixels.
    public static final double DESIGN_HEIGHT = 976;

    // Positions in the design
    private static final double BOARD_X = 20;
    private static final double BOARD_Y = 14;
    private static final double BOARD_WIDTH = 1020;
    // The television set stands at the top left, over the HF modulator
    private static final double TV_X = 24;
    private static final double TV_Y = 20;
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
    private static final double BOARD_SHADOW = 24;

    private final Canvas board = new Canvas();
    private final ScreenView screen = new ScreenView();
    private final Television television = new Television(this.screen);
    private final Button resetKey = new Button();
    private final Label resetLabel = new Label("RESET");
    private final Region cable = new Region();
    private final Rotate cableAngle = new Rotate(CABLE_ANGLE);
    private final KeyboardView keyboard;
    private boolean pictureOnly;

    /// Creates the work surface.
    ///
    /// @param reset presses the reset key of the Z1013
    /// @param keyboard the keyboard of the Z1013
    /// @param messages the texts of the user interface
    public WorkSurface(final Runnable reset, final Keyboard keyboard, final ResourceBundle messages) {
        getStyleClass().add("work-surface");
        // The board lies a little above the surface; the light falls from the top left
        final var dim = new ColorAdjust(0, DIM_SATURATION, DIM_BRIGHTNESS, 0);
        dim.setInput(new DropShadow(BOARD_SHADOW, BOARD_SHADOW / 2, BOARD_SHADOW / 2, Color.rgb(0, 0, 0, 0.6)));
        this.board.setEffect(dim);
        this.keyboard = new KeyboardView(keyboard, messages);
        this.cable.getStyleClass().add("ribbon-cable");
        this.cable.getTransforms().add(this.cableAngle);
        this.cable.visibleProperty().bind(this.keyboard.visibleProperty());
        this.resetKey.getStyleClass().add("reset-key");
        this.resetKey.setFocusTraversable(false);
        this.resetKey.setOnAction(_ -> reset.run());
        this.resetLabel.getStyleClass().add("reset-label");
        this.resetLabel.setMouseTransparent(true);
        showParts();
        // A click on the surface takes the keyboard focus back, e.g. from the command search
        setOnMousePressed(_ -> requestFocus());
    }

    /// Returns the screen.
    ///
    /// @return the view of the Z1013 screen
    public ScreenView screen() {
        return this.screen;
    }

    /// Shows only the picture, filling the surface on black, or the whole work surface with board,
    /// television, keyboard and reset key.
    ///
    /// @param on `true` for the picture only
    public void setPictureOnly(final boolean on) {
        this.pictureOnly = on;
        setClass(this, "picture-only", on);
        this.television.setPictureOnly(on);
        showParts();
        requestLayout();
    }

    // Only the television remains for the picture alone
    private void showParts() {
        if (this.pictureOnly) {
            getChildren().setAll(this.television);
        } else {
            getChildren().setAll(this.board, this.cable, this.television, this.keyboard, this.resetKey,
                    this.resetLabel);
        }
    }

    /// Returns the on-screen keyboard.
    ///
    /// @return the keyboard lying on the board
    public KeyboardView keyboard() {
        return this.keyboard;
    }

    @Override
    protected void layoutChildren() {
        if (this.pictureOnly) {
            this.television.resizeRelocate(0, 0, getWidth(), getHeight());
            return;
        }
        final var scale = Math.min(getWidth() / DESIGN_WIDTH, getHeight() / DESIGN_HEIGHT);
        final var left = (getWidth() - DESIGN_WIDTH * scale) / 2;
        final var top = (getHeight() - DESIGN_HEIGHT * scale) / 2;
        layoutBoard(left, top, scale);
        this.television.resizeRelocate(snapPositionX(left + TV_X * scale), snapPositionY(top + TV_Y * scale),
                snapSizeX(Television.DESIGN_WIDTH * scale), snapSizeY(Television.DESIGN_HEIGHT * scale));
        layoutCable(left, top, scale);
        final var keyboardWidth = snapSizeX(KEYBOARD_WIDTH * scale);
        this.keyboard.resizeRelocate(snapPositionX(left + KEYBOARD_X * scale), snapPositionY(top + KEYBOARD_Y * scale),
                keyboardWidth, snapSizeY(this.keyboard.prefHeight(keyboardWidth)));
        layoutResetKey(scale);
    }

    private void layoutBoard(final double left, final double top, final double scale) {
        final var width = Math.round(BOARD_WIDTH * scale);
        final var height = Math.round(width * BoardPlan.HEIGHT / BoardPlan.WIDTH);
        if (this.board.getWidth() != width || this.board.getHeight() != height) {
            this.board.setWidth(width);
            this.board.setHeight(height);
            final var graphics = this.board.getGraphicsContext2D();
            graphics.clearRect(0, 0, width, height);
            Board.draw(graphics, width);
        }
        this.board.relocate(snapPositionX(left + BOARD_X * scale), snapPositionY(top + BOARD_Y * scale));
    }

    private void layoutCable(final double left, final double top, final double scale) {
        final var width = CABLE_WIDTH * scale;
        restyle(this.cable, "-fx-background-color: linear-gradient(from 0px 0px to 0px " + WIRE * scale
                + "px, repeat, #d9d9d2 75%, #a8a8a0 75%);");
        this.cable.resizeRelocate(left + CABLE_X * scale, top + CABLE_Y * scale, CABLE_LENGTH * scale, width);
        this.cableAngle.setPivotY(width / 2);
    }

    // The key lies at its place on the board, its label to the right of it
    private void layoutResetKey(final double scale) {
        final var key = BoardPlan.RESET.scaled(this.board.getWidth() / BoardPlan.WIDTH)
                .moved(this.board.getLayoutX(), this.board.getLayoutY());
        restyle(this.resetKey, "-fx-background-insets: 0, 1, " + KEY_INSET * scale + ";");
        this.resetKey.resizeRelocate(snapPositionX(key.x()), snapPositionY(key.y()), snapSizeX(key.width()),
                snapSizeY(key.height()));
        restyle(this.resetLabel, "-fx-font-size: " + LABEL_SIZE * scale + "px;");
        final var labelHeight = this.resetLabel.prefHeight(-1);
        this.resetLabel.resizeRelocate(snapPositionX(key.x() + key.width() + LABEL_GAP * scale),
                snapPositionY(key.y() + (key.height() - labelHeight) / 2), this.resetLabel.prefWidth(-1), labelHeight);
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
