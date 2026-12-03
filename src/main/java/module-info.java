/// Emulator of the Robotron Z1013 home computer.
// The module is named after the computer; javac warns about the digits at the end of "z1013"
@SuppressWarnings("module")
module name.ulbricht.z1013 {
    requires javafx.controls;

    // Only the JavaFX launcher needs access, to create the application class
    exports name.ulbricht.z1013 to javafx.graphics;
}
