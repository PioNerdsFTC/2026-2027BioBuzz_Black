package org.pionerds.ftc.teamcode;

import android.content.Context;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Teleop drive settings chosen from the dashboard that must outlive a robot controller restart.
 * Stored as a small JSON file in the app's private files directory.
 */
public class DriveSettings {

    private static final String FILE_NAME = "drive-settings.json";
    private static final Object lock = new Object();

    private static File file;

    private DriveSettings() {}

    /** Reads the saved settings into {@link Environment.Capabilities}; keeps defaults if none. */
    public static void load(Context context) {
        synchronized (lock) {
            file = new File(context.getFilesDir(), FILE_NAME);

            if (!file.isFile()) return;

            try {
                byte[] bytes = new byte[(int) file.length()];
                try (java.io.FileInputStream in = new java.io.FileInputStream(file)) {
                    int read = 0;
                    while (read < bytes.length) {
                        int n = in.read(bytes, read, bytes.length - read);
                        if (n < 0) break;
                        read += n;
                    }
                }

                JSONObject json = new JSONObject(new String(bytes, StandardCharsets.UTF_8));

                if (json.has("invertDrive")) {
                    Environment.Capabilities.isOppositeDriveTele = json.getBoolean("invertDrive");
                }
            } catch (IOException | JSONException e) {
                android.util.Log.w("PioCore", "Ignoring unreadable " + FILE_NAME, e);
            }
        }
    }

    /** Sets whether the teleop joystick drive controls are inverted and saves it to disk. */
    public static void setInvertDrive(boolean inverted) throws IOException {
        synchronized (lock) {
            Environment.Capabilities.isOppositeDriveTele = inverted;

            if (file == null) throw new IOException("Settings storage is not ready");

            try {
                byte[] data = new JSONObject()
                    .put("invertDrive", inverted)
                    .toString()
                    .getBytes(StandardCharsets.UTF_8);

                // Write beside the target, then rename, so a power loss can't leave a torn file
                File temp = new File(file.getParentFile(), FILE_NAME + ".tmp");

                try (FileOutputStream out = new FileOutputStream(temp)) {
                    out.write(data);
                    out.getFD().sync();
                }

                if (!temp.renameTo(file)) throw new IOException("Could not replace " + FILE_NAME);
            } catch (JSONException e) {
                throw new IOException(e);
            }
        }
    }

    public static boolean invertDrive() {
        return Environment.Capabilities.isOppositeDriveTele;
    }
}
