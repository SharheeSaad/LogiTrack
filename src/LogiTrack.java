/**
 * Top-level default-package launcher for LogiTrack.
 * Delegates to {@link com.logitrack.Main#main(String[])} so the application can
 * be run directly from {@code src/} without specifying a package name.
 */
public class LogiTrack {

    public static void main(String[] args) {
        com.logitrack.Main.main(args);
    }
}
