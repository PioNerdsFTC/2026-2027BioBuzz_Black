package org.pionerds.ftc.teamcode.Coordination;

import org.pionerds.ftc.teamcode.Autonomous.Autonomous;
import org.pionerds.ftc.teamcode.Environment;
import org.pionerds.ftc.teamcode.Hardware.Hardware;
import org.pionerds.ftc.teamcode.Logging.Logger;
import org.pionerds.ftc.teamcode.Orchestration.Scheduler;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Field dimensions are 365.75 cm x 365.75 cm. All positions are stored in centimeters, matching
 * the dashboard and the odometer.
 */
public class Coordination {

    /** Field width and depth in centimeters. */
    public static final double FIELD_CM = 365.75;

    /** Distance from any field edge to the field center, in centimeters. */
    public static final double CENTER_CM = FIELD_CM / 2;

    public static double x = -1;
    public static double y = -1;

    public static double rotation = 0;

    /** Current field position in centimeters. */
    public static double xCm() {
        return x;
    }

    public static double yCm() {
        return y;
    }

    private static double startX = -1;
    private static double startY = -1;

    /**
     * Field heading the robot had when the gyro and odometer were reset. The odometer's axes are
     * fixed to the robot's axes at that moment, so this is what turns an odometer displacement
     * into a field displacement. It is also the offset that maps the gyro's zero onto the field.
     */
    private static double rotationOffset = 0;

    /**
     * Odometer reading at the start pose. The OTOS reports centimeters in the robot's axes as they
     * were when tracking was reset (x forward, y to the left), not field coordinates.
     */
    private static double odomXOrigin = 0;
    private static double odomYOrigin = 0;

    /** Here to reduce how many logging calls are made. */
    private static int logIteration = 0;

    static {
        Scheduler.addTask("init", obj -> {
            // TODO: implement robot starting positions

            if (
                Environment.Parameters.alliance ==
                Environment.Parameters.Side.RED
            ) {
                Coordination.x = 0;
                Coordination.y = (FIELD_CM * 85) / 100;
            } else {
                Coordination.x = FIELD_CM;
                Coordination.y = (FIELD_CM * 15) / 100;
            }

            Coordination.rotation = 0;
            rotationOffset = 0;
            odomXOrigin = Hardware.odometer.x;
            odomYOrigin = Hardware.odometer.y;

            startX = Coordination.x;
            startY = Coordination.y;

            if (
                Environment.Parameters.operatingEnvironment ==
                Environment.Parameters.OperatingEnvironment.AUTO
            ) {
                double[] pose = Autonomous.getStartPose();

                if (pose != null) setStart(pose[0], pose[1], pose[2]);
            }

            Scheduler.addTask(200, obj2 -> {
                updateRemotes();
            });
        });

        AtomicInteger c = new AtomicInteger();

        Scheduler.addTask("trigger-reset:up", obj -> {
            if (c.get() == 0) {
                Scheduler.addTask(2000, obj2 -> {
                    c.set(0);
                });
            }

            if (c.get() == 3) {
                Coordination.rotation = 0;
                rotationOffset = 0;
                Hardware.odometer.reset();
                Coordination.x = 0;
                Coordination.y = 0;
                c.set(0);
            }

            c.set(c.get() + 1);
        });

        Scheduler.addTask(obj -> {
            Coordination.rotation = normalizeAngle(
                rotationOffset - Hardware.yaw
            );

            if (Environment.Capabilities.otos) {
                updatePosition();

                if (Environment.Parameters.competing) return;

                logIteration++;

                if (logIteration >= 20) {
                    Logger.debug("X: " + x + ", Y: " + y + ", R: " +  rotation);
                    logIteration = 0;
                }
            }
        });

        Scheduler.addTask("exit", obj -> {
            Coordination.x = -1;
            Coordination.y = -1;
            Coordination.rotation = -1;
            rotationOffset = 0;
            odomXOrigin = 0;
            odomYOrigin = 0;
        });
    }

    /**
     * Converts the odometer's displacement into field coordinates.
     *
     * <p>The OTOS resets its tracking frame when the gyro resets, so its readings are in
     * centimeters along the robot's axes at that moment: +x is the robot's front, +y is its
     * left. The defining field heading of those axes is {@link #rotationOffset}, not the start
     * heading: the robot may be rotated between init and the start pose. Rotating the
     * displacement by that heading gives a field displacement, which is added to the start
     * position.
     */
    private static void updatePosition() {
        // The OTOS reports centimeters, matching the dashboard's units.
        // SparkFun OTOS axes: +x is the robot's front, +y is its LEFT (not x-right / y-forward).
        double forward = Hardware.odometer.x - odomXOrigin;
        double right = -(Hardware.odometer.y - odomYOrigin);

        double cos = Math.cos(rotationOffset);
        double sin = Math.sin(rotationOffset);

        Coordination.x = startX - right * sin + forward * cos;
        Coordination.y = startY + right * cos + forward * sin;
    }

    /**
     * Override the starting position, in centimeters, e.g. with one programmed from the dashboard.
     * Call at the start pose, after the robot has been placed.
     */
    public static void setStart(double x, double y) {
        setStart(x, y, null);
    }

    /**
     * Override the starting position (centimeters) and heading (radians), e.g. with one programmed
     * from the dashboard. The current physical pose becomes this field pose. Call at the start
     * pose, not during init: this also captures the odometry origin.
     */
    public static void setStart(double x, double y, Double rotation) {
        Coordination.x = x;
        Coordination.y = y;

        // The gyro zeroed when the odometer reset, so the field heading at that moment is the
        // start heading plus however far the robot has turned since.
        rotationOffset = normalizeAngle(
            rotation == null ? Hardware.yaw : rotation + Hardware.yaw
        );
        Coordination.rotation = rotation == null ? 0 : rotation;

        startX = x;
        startY = y;

        odomXOrigin = Hardware.odometer.x;
        odomYOrigin = Hardware.odometer.y;
    }

    /**
     * Converts a field-frame vector (e.g. waypoint minus current position) into the robot's own
     * axes using the current heading. Inverse of the rotation in {@link #updatePosition}, but with
     * the live heading rather than the odometer-reset heading, since the robot may have turned
     * since.
     *
     * @return {forward, right} in the same units as the input
     */
    public static double[] fieldToRobot(double dx, double dy) {
        double cos = Math.cos(rotation);
        double sin = Math.sin(rotation);

        return new double[] { dx * cos + dy * sin, -dx * sin + dy * cos };
    }

    public static double[] retrieveClosestHive() {
        double HIVE_CENTER_TO_CENTER = 64.75; // CM
        double CELL_OFFSET_FROM_CENTER = HIVE_CENTER_TO_CENTER / 2;

        double RAISED_CELL_Y_OFFSET = 47.20; // CM

        double cellPositionX = -1;

        if (Environment.Parameters.alliance == Environment.Parameters.Side.BLUE) {
            cellPositionX = FIELD_CM / 2 + CELL_OFFSET_FROM_CENTER;
        } else {
            cellPositionX = FIELD_CM / 2 - CELL_OFFSET_FROM_CENTER;
        }

        double firstCellY = FIELD_CM / 2 - RAISED_CELL_Y_OFFSET;
        double secondCellY = FIELD_CM / 2 + RAISED_CELL_Y_OFFSET;

        if(
                Math.sqrt(Math.pow(Coordination.x - cellPositionX, 2) + Math.pow(Coordination.y - firstCellY, 2)) <=
                Math.sqrt(Math.pow(Coordination.x - cellPositionX, 2) + Math.pow(Coordination.y - secondCellY, 2))
        ){
            return new double[]{cellPositionX,firstCellY};
        } else {
            return new double[]{cellPositionX,secondCellY};
        }

    }

    /**
     * Signed shortest turn from the current heading to {@code target}, in (-π, π]. Measured in
     * the same frame as {@link #rotation}: positive means the field heading must increase, which
     * is a clockwise turn since {@code rotation = rotationOffset - yaw}.
     */
    public static double headingError(double target) {
        return normalizeAngle(target - rotation);
    }

    private static double normalizeAngle(double angle) {
        double twoPi = 2 * Math.PI;

        angle %= twoPi;
        if (angle > Math.PI) angle -= twoPi;
        if (angle < -Math.PI) angle += twoPi;

        return angle;
    }

    private static void updateRemotes() {
        Scheduler.trigger("coordination:update-position", null);

        Scheduler.addTask(200, obj -> {
            updateRemotes();
        });
    }
}
