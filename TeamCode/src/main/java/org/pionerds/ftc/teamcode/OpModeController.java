package org.pionerds.ftc.teamcode;

import com.qualcomm.robotcore.eventloop.opmode.OpModeManagerImpl;
import com.qualcomm.robotcore.robot.RobotState;
import java.util.List;
import org.firstinspires.ftc.robotcore.internal.opmode.OpModeMeta;
import org.firstinspires.ftc.robotcore.internal.opmode.RegisteredOpModes;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Lets the dashboard list, initialize, start and stop the robot's OpModes.
 *
 * <p>The robot controller normally drives these transitions from Driver Station commands. The
 * dashboard calls the same {@link OpModeManagerImpl} methods, so it is a convenience for testing
 * and practice and should not be used while a match is running on the Driver Station.
 */
public final class OpModeController {

    /** Internal OpMode the manager switches to when nothing should be running. */
    private static final String STOP_OP_MODE = "$Stop$Robot$";

    private static volatile OpModeManagerImpl manager;

    private OpModeController() {}

    /** Kept up to date by {@link Core#attachEventLoop}. */
    public static void setManager(OpModeManagerImpl opModeManager) {
        manager = opModeManager;
    }

    /** The registered OpModes, the active one and the robot's current state. */
    public static JSONObject status() throws JSONException {
        JSONObject status = new JSONObject();
        OpModeManagerImpl opModeManager = manager;

        status.put("state", stateName(opModeManager));
        status.put("active", activeName(opModeManager));
        status.put("alliance", allianceName());
        status.put("invertDrive", DriveSettings.invertDrive());

        JSONArray opmodes = new JSONArray();
        List<OpModeMeta> registered = RegisteredOpModes.getInstance().getOpModes();

        for (OpModeMeta meta : registered) {
            // Skip the SDK's own utilities (e.g. "$Stop$Robot$"); the dashboard only drives
            // user-written OpModes.
            if (meta.flavor == OpModeMeta.Flavor.SYSTEM) continue;

            JSONObject entry = new JSONObject();
            entry.put("name", meta.name);
            entry.put("group", meta.group == null ? "" : meta.group);
            entry.put("autonomous", meta.flavor == OpModeMeta.Flavor.AUTONOMOUS);
            opmodes.put(entry);
        }

        status.put("opmodes", opmodes);
        return status;
    }

    /** Selects and initializes an OpMode by its registered name. */
    public static void init(String name) throws ControllerException {
        OpModeManagerImpl opModeManager = requireManager();

        if (name == null || name.isEmpty()) {
            throw new ControllerException("Choose an OpMode to initialize");
        }

        if (opModeManager.getRobotState() == RobotState.RUNNING) {
            throw new ControllerException("Stop the running OpMode before initializing another");
        }

        if (RegisteredOpModes.getInstance().getOpModeMetadata(name) == null) {
            throw new ControllerException("Unknown OpMode: " + name);
        }

        opModeManager.initOpMode(name);
    }

    /** Starts the OpMode that was last initialized. */
    public static void start() throws ControllerException {
        OpModeManagerImpl opModeManager = requireManager();
        RobotState state = opModeManager.getRobotState();

        if (state == RobotState.RUNNING) {
            throw new ControllerException("The OpMode is already running");
        }

        if (state != RobotState.INIT) {
            throw new ControllerException("Initialize the OpMode before starting it");
        }

        opModeManager.startActiveOpMode();
    }

    /** Stops the active OpMode and returns the robot to the stopped state. */
    public static void stop() throws ControllerException {
        OpModeManagerImpl opModeManager = requireManager();
        RobotState state = opModeManager.getRobotState();

        if (state != RobotState.RUNNING && state != RobotState.INIT) {
            throw new ControllerException("No OpMode is running or initialized");
        }

        opModeManager.stopActiveOpMode();
    }

    private static OpModeManagerImpl requireManager() throws ControllerException {
        OpModeManagerImpl opModeManager = manager;

        if (opModeManager == null) {
            throw new ControllerException("The OpMode controller is not ready yet");
        }

        return opModeManager;
    }

    /** Whether a user OpMode is running (initialized-but-not-started does not count). */
    public static boolean isRunning() {
        OpModeManagerImpl opModeManager = manager;
        return "running".equals(stateName(opModeManager)) && activeName(opModeManager) != null;
    }

    /** The robot's alliance as the dashboard spells it. */
    public static String allianceName() {
        return Environment.Parameters.alliance == Environment.Parameters.Side.RED ? "red" : "blue";
    }

    private static String stateName(OpModeManagerImpl opModeManager) {
        if (opModeManager == null) return "unknown";

        RobotState state = opModeManager.getRobotState();
        if (state == null) return "unknown";

        switch (state) {
            case NOT_STARTED:
                return "not-started";
            case INIT:
                return "init";
            case RUNNING:
                return "running";
            case STOPPED:
                return "stopped";
            case EMERGENCY_STOP:
                return "emergency-stop";
            default:
                return "unknown";
        }
    }

    private static String activeName(OpModeManagerImpl opModeManager) {
        if (opModeManager == null) return null;

        String name = opModeManager.getActiveOpModeName();

        if (name == null || name.isEmpty() || name.startsWith("$")) return null;
        if (name.equals(STOP_OP_MODE)) return null;

        return name;
    }

    /** A rejected OpMode transition, with a message safe to show in the dashboard. */
    public static class ControllerException extends Exception {

        public ControllerException(String message) {
            super(message);
        }
    }
}
