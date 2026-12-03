package name.ulbricht.z1013;

import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;

import javafx.css.PseudoClass;
import javafx.scene.input.KeyCode;
import javafx.scene.control.Label;
import javafx.scene.layout.Region;

/// The original foil keyboard on the screen: four rows of eight keys.
///
/// Each of the keys `@` to `W` shows its S1 character at the top left and its S2 character at the
/// top right. A click on S1 to S4 selects a layer and highlights its labels; it stays until the
/// same key is clicked again. A click on another key strikes it, together with the shift key of
/// the layer. Keys that are down, clicked or typed, look pressed. The keyboard keeps its
/// proportions; all sizes follow from its width.
final class KeyboardView extends Region {

    private static final int KEYS = Keyboard.KEYS;
    private static final int COLUMNS = 8;
    private static final int ROWS = 4;
    private static final int NO_LAYER = -1;
    // Sizes in percent of the width
    private static final double PADDING = 2.2;
    private static final double GAP = 1.2;
    private static final double HINT_GAP = 1.4;
    private static final double HINT_LINE = 2.4;
    private static final double KEY_ASPECT = 1.36;
    private static final double PERCENT = 100;
    private static final double PREF_WIDTH = 620;
    private static final String[] ROW_THREE = {"S1", "S2", "S3", "S4", "←", "␣", "→", "Ent"};
    // The control keys of the S4 layer that the monitor knows
    private static final Map<Integer, String> CONTROLS = Map.of(1, "ALPHA", 7, "GRAPH", 20, "CLS", 21, "ENT",
            16, "←", 17, "→");
    private static final PseudoClass ACTIVE = PseudoClass.getPseudoClass("active");
    private static final PseudoClass DOWN = PseudoClass.getPseudoClass("down");
    private static final PseudoClass DIM = PseudoClass.getPseudoClass("dim");
    private static final PseudoClass SMALL = PseudoClass.getPseudoClass("small");

    private final Keyboard keyboard;
    private final ResourceBundle messages;
    private final Key[] keys = new Key[KEYS];
    private final Label hint = new Label();
    private final Label help = new Label();
    private List<Integer> down = List.of();
    private int layer = NO_LAYER;

    /// Creates the keyboard.
    ///
    /// @param keyboard the keyboard of the Z1013
    /// @param messages the texts of the user interface
    KeyboardView(final Keyboard keyboard, final ResourceBundle messages) {
        this.keyboard = keyboard;
        this.messages = messages;
        getStyleClass().add("keyboard");
        for (var key = 0; key < KEYS; key++) {
            final var view = new Key(key);
            this.keys[key] = view;
            getChildren().add(view);
        }
        this.hint.getStyleClass().add("keyboard-hint");
        this.help.getStyleClass().add("keyboard-hint");
        this.help.setText(messages.getString("keyboard.help"));
        getChildren().addAll(this.hint, this.help);
        showLayer();
    }

    /// Shows the keys that are down now; called once per frame.
    void update() {
        final var pressed = this.keyboard.pressedKeys();
        if (!pressed.equals(this.down)) {
            this.down = pressed;
            for (final var key : this.keys) {
                key.pseudoClassStateChanged(DOWN, pressed.contains(key.number));
            }
        }
    }

    /// Returns the selected layer.
    ///
    /// @return the shift key S1 to S4, or -1 for the normal layer
    int layer() {
        return this.layer;
    }

    /// Clicks a key: S1 to S4 select or leave a layer, the other keys are struck.
    ///
    /// @param key the key, `row * 8 + column`
    void click(final int key) {
        if (key >= Keyboard.S1 && key <= Keyboard.S4) {
            this.layer = this.layer == key ? NO_LAYER : key;
            showLayer();
        } else if (key < Keyboard.S1 && this.layer != NO_LAYER) {
            this.keyboard.strike(this.layer, key);
        } else {
            this.keyboard.strike(key);
        }
    }

    /// Returns the Z1013 key a PC key holds when the PC keyboard keeps key positions: the letters
    /// A to W, @ (also the key left of 1), F1 to F4 for S1 to S4, the arrow keys (Backspace too),
    /// space and Enter.
    ///
    /// @param code the PC key
    /// @return the key, `row * 8 + column`, or -1 if the Z1013 has none in that place
    static int keyAt(final KeyCode code) {
        return switch (code) {
            case AT, BACK_QUOTE, DEAD_CIRCUMFLEX -> 0;
            case A, B, C, D, E, F, G, H, I, J, K, L, M, N, O, P, Q, R, S, T, U, V, W -> code.getChar().charAt(0) - '@';
            case F1 -> Keyboard.S1;
            case F2 -> Keyboard.S2;
            case F3 -> Keyboard.S3;
            case F4 -> Keyboard.S4;
            case LEFT, BACK_SPACE -> Keyboard.LEFT;
            case SPACE -> Keyboard.SPACE;
            case RIGHT -> Keyboard.RIGHT;
            case ENTER -> Keyboard.ENTER;
            default -> -1;
        };
    }

    private void showLayer() {
        for (final var key : this.keys) {
            key.show(this.layer);
        }
        final var name = this.layer == NO_LAYER ? "keyboard.layer" : "keyboard.layer." + Keyboard.keyName(this.layer);
        this.hint.setText(this.messages.getString(name));
    }

    @Override
    protected void layoutChildren() {
        final var width = getWidth();
        final var unit = width / PERCENT;
        restyle("-fx-font-size: " + unit + "px;");
        final var padding = PADDING * unit;
        final var gap = GAP * unit;
        final var keyWidth = (width - 2 * padding - (COLUMNS - 1) * gap) / COLUMNS;
        final var keyHeight = keyWidth / KEY_ASPECT;
        for (var key = 0; key < KEYS; key++) {
            final var x = padding + (key % COLUMNS) * (keyWidth + gap);
            final var y = padding + (key / COLUMNS) * (keyHeight + gap);
            final var left = snapPositionX(x);
            final var top = snapPositionY(y);
            this.keys[key].resizeRelocate(left, top, snapPositionX(x + keyWidth) - left,
                    snapPositionY(y + keyHeight) - top);
        }
        final var hintY = padding + ROWS * keyHeight + (ROWS - 1) * gap + HINT_GAP * unit;
        final var hintHeight = HINT_LINE * unit;
        this.hint.resizeRelocate(padding, hintY, this.hint.prefWidth(-1), hintHeight);
        final var helpWidth = this.help.prefWidth(-1);
        this.help.resizeRelocate(width - padding - helpWidth, hintY, helpWidth, hintHeight);
    }

    @Override
    protected double computePrefWidth(final double height) {
        return PREF_WIDTH;
    }

    @Override
    protected double computePrefHeight(final double width) {
        final var unit = (width < 0 ? PREF_WIDTH : width) / PERCENT;
        final var keyWidth = (PERCENT - 2 * PADDING - (COLUMNS - 1) * GAP) / COLUMNS;
        return unit * (2 * PADDING + ROWS * keyWidth / KEY_ASPECT + (ROWS - 1) * GAP + HINT_GAP + HINT_LINE);
    }

    // Changing the style applies the CSS again and lays out again, so only when it changes
    private void restyle(final String style) {
        if (!style.equals(getStyle())) {
            setStyle(style);
        }
    }

    // One key with its labels
    private final class Key extends Region {

        private final int number;
        private final Label main = new Label();
        private final Label shiftOne = new Label();
        private final Label shiftTwo = new Label();

        Key(final int number) {
            this.number = number;
            getStyleClass().add("key");
            this.main.getStyleClass().add("key-main");
            this.shiftOne.getStyleClass().add("key-corner");
            this.shiftTwo.getStyleClass().add("key-corner");
            getChildren().addAll(this.main, this.shiftOne, this.shiftTwo);
            if (number >= Keyboard.S1) {
                this.main.setText(ROW_THREE[number - Keyboard.S1]);
                getStyleClass().add("key-function");
            } else {
                this.shiftOne.setText(label(Keyboard.S1, number));
                this.shiftTwo.setText(label(Keyboard.S2, number));
            }
            setOnMousePressed(_ -> click(this.number));
        }

        // Shows the labels of a layer
        void show(final int layer) {
            if (this.number >= Keyboard.S1) {
                pseudoClassStateChanged(ACTIVE, this.number == layer);
                return;
            }
            this.shiftOne.pseudoClassStateChanged(ACTIVE, layer == Keyboard.S1);
            this.shiftTwo.pseudoClassStateChanged(ACTIVE, layer == Keyboard.S2);
            var text = label(NO_LAYER, this.number);
            var dim = layer == Keyboard.S1 || layer == Keyboard.S2;
            if (layer == Keyboard.S3) {
                text = label(Keyboard.S3, this.number);
            } else if (layer == Keyboard.S4) {
                final var control = CONTROLS.get(this.number);
                dim = control == null;
                if (control != null) {
                    text = control;
                }
            }
            this.main.setText(text);
            this.main.pseudoClassStateChanged(DIM, dim);
            this.main.pseudoClassStateChanged(SMALL, text.length() > 2);
        }

        @Override
        protected void layoutChildren() {
            final var insets = getInsets();
            final var left = insets.getLeft();
            final var top = insets.getTop();
            final var inner = getWidth() - left - insets.getRight();
            final var innerHeight = getHeight() - top - insets.getBottom();
            place(this.shiftOne, left, top);
            place(this.shiftTwo, left + inner - this.shiftTwo.prefWidth(-1), top);
            final var width = this.main.prefWidth(-1);
            final var height = this.main.prefHeight(-1);
            final var y = this.number >= Keyboard.S1 ? top + (innerHeight - height) / 2 : top + innerHeight - height;
            place(this.main, left + (inner - width) / 2, y);
        }

        private static void place(final Label label, final double x, final double y) {
            label.resizeRelocate(x, y, label.prefWidth(-1), label.prefHeight(-1));
        }
    }

    // The character a key gives in a layer, as printed on the key
    private static String label(final int layer, final int key) {
        final char character;
        if (layer == Keyboard.S1) {
            character = (char) (key < COLUMNS ? 'X' + key : '0' + key - COLUMNS);
        } else if (layer == Keyboard.S2) {
            character = (char) (key < COLUMNS ? 'x' + key : ' ' + key - COLUMNS);
        } else if (layer == Keyboard.S3) {
            character = (char) ('`' + key);
        } else {
            character = (char) ('@' + key);
        }
        if (character == Keyboard.DELETE) {
            return "DEL";
        }
        return character == ' ' ? "␣" : String.valueOf(character);
    }
}
