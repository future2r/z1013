package name.ulbricht.z1013.ui;

import java.util.ResourceBundle;

import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.stage.Window;

/// Prepares the dialogs of the main window: they belong to it and share its look.
public final class Dialogs {

    private final ResourceBundle messages;
    private Window owner;

    /// Creates the dialogs, at first without a window they belong to.
    ///
    /// @param messages the texts of the user interface
    public Dialogs(final ResourceBundle messages) {
        this.messages = messages;
    }

    /// Returns the window the dialogs belong to.
    ///
    /// @return the window, or `null` before it is shown
    public Window owner() {
        return this.owner;
    }

    /// Sets the window the dialogs belong to.
    ///
    /// @param window the main window
    public void setOwner(final Window window) {
        this.owner = window;
    }

    /// Returns a text of the user interface.
    ///
    /// @param key the key of the text
    /// @return the text
    public String text(final String key) {
        return this.messages.getString(key);
    }

    /// Gives a dialog its owner, the style sheet and the theme, which it needs because it has a scene of its own.
    ///
    /// @param <D> the type of the dialog
    /// @param dialog the dialog
    /// @return the dialog
    public <D extends Dialog<?>> D prepare(final D dialog) {
        dialog.initOwner(this.owner);
        dialog.setHeaderText(null);
        final var pane = dialog.getDialogPane();
        pane.getStylesheets().add(Theme.stylesheet());
        Theme.followSystem(pane);
        return dialog;
    }

    /// Creates a message to show.
    ///
    /// @param type the kind of the message
    /// @param title the title
    /// @param message the message
    /// @param buttons the buttons, none for the usual ones of the kind
    /// @return the dialog
    public Alert alert(final Alert.AlertType type, final String title, final String message,
            final ButtonType... buttons) {
        final var alert = prepare(new Alert(type, message, buttons));
        alert.setTitle(title);
        return alert;
    }

    /// Shows an error without waiting for the answer: the emulation goes on.
    ///
    /// @param message the message
    public void showError(final String message) {
        alert(Alert.AlertType.ERROR, text("error.title"), message).show();
    }
}
