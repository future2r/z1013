package name.ulbricht.z1013.dialog;

import java.util.Optional;
import java.util.ResourceBundle;

/// The facts the About dialog shows: the version of the application and the platform it runs on.
///
/// @param version the version line, such as "Version 1.0.2"
/// @param java the version of the Java runtime
/// @param javafx the version of the JavaFX runtime
/// @param system the operating system with its version and architecture
public record About(String version, String java, String javafx, String system) {

    /// The facts of the running application.
    ///
    /// @param messages the texts of the user interface
    /// @return the facts
    public static About current(final ResourceBundle messages) {
        final var descriptor = About.class.getModule().getDescriptor();
        return of(descriptor == null ? Optional.empty() : descriptor.rawVersion(), Runtime.version(),
                System.getProperty("javafx.runtime.version"), System.getProperty("os.name"),
                System.getProperty("os.version"), System.getProperty("os.arch"), messages);
    }

    /// Puts the facts into the lines of the dialog.
    ///
    /// @param version the version of the module; empty while it runs from the classes of a build
    /// @param java the version of the Java runtime
    /// @param javafx the version of the JavaFX runtime, or `null` if it is not known
    /// @param osName the name of the operating system
    /// @param osVersion its version
    /// @param osArch its architecture
    /// @param messages the texts of the user interface
    /// @return the facts
    static About of(final Optional<String> version, final Runtime.Version java, final String javafx,
            final String osName, final String osVersion, final String osArch, final ResourceBundle messages) {
        final var line = version.filter(text -> !text.isBlank())
                .map(text -> messages.getString("about.version").formatted(text))
                .orElse(messages.getString("about.development"));
        return new About(line, java.toString(), javafx == null ? messages.getString("about.unknown") : javafx,
                "%s %s (%s)".formatted(osName, osVersion, osArch));
    }
}
