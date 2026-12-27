package name.ulbricht.z1013.dialog;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ResourceBundle;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;

import name.ulbricht.z1013.ui.AppIcons;

/// The About dialog: the application icon, name, version and a short description, then the versions of
/// Java and JavaFX and the operating system. Its layout and texts are in `about.fxml`; only the values
/// and the icon are set here.
public final class AboutDialog extends Dialog<ButtonType> {

    /// The size of the application icon in the dialog, in pixels.
    public static final int ICON_SIZE = 64;

    @FXML
    private ImageView icon;
    @FXML
    private Label version;
    @FXML
    private Label java;
    @FXML
    private Label javafx;
    @FXML
    private Label system;

    /// Creates the dialog.
    ///
    /// @param about the facts to show
    /// @param messages the texts of the user interface
    public AboutDialog(final About about, final ResourceBundle messages) {
        final var loader = new FXMLLoader(AboutDialog.class.getResource("about.fxml"), messages);
        loader.setRoot(getDialogPane());
        loader.setController(this);
        try {
            loader.load();
        } catch (final IOException e) {
            throw new UncheckedIOException("Cannot load about.fxml", e);
        }
        setTitle(messages.getString("about.title"));
        this.icon.setImage(AppIcons.image(ICON_SIZE));
        this.version.setText(about.version());
        this.java.setText(about.java());
        this.javafx.setText(about.javafx());
        this.system.setText(about.system());
    }
}
