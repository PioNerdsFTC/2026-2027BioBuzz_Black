package org.pionerds.ftc.teamcode;

public class Environment {

    public static class Capabilities {

        public static boolean vision = false;
        public static boolean drivetrain = true;
        public static boolean useFieldCentricDriving = false;
        public static boolean otos = true;
        public static boolean launchers = true;
        public static boolean aimbotEnabled = true;
        public static boolean useTurret = false;
        // Inverts the teleop drive sticks. Set from the dashboard (see DriveSettings) on the web
        // server thread and read by the robot loop.
        public static volatile boolean isOppositeDriveTele = true;
        public static String sharedEncoderForTurretSwivelName = "drive0";
    }

    public static class Parameters {

        public enum OperatingEnvironment {
            AUTO,
            TELE,

            NONE,
        }

        public enum Side {
            BLUE,
            RED,
        }

        public static OperatingEnvironment operatingEnvironment =
            OperatingEnvironment.NONE;
        public static boolean exitOnError = false; // Should be set to false in actual operation
        public static boolean competing = false;

        // Runtime parameters

        // Set from the dashboard (see Core /api/alliance) on the web server thread, read by the
        // robot loop, so keep writes visible across threads. Defaults to red until the dashboard
        // sends its side.
        public static volatile Side alliance = Side.RED;



        // Disables normal auto, enabled in the AutoBackup class.
        public static boolean emergencyAuto = false;
    }
}
