package org.pionerds.ftc.teamcode.Autonomous;

import com.qualcomm.robotcore.util.ElapsedTime;
import com.qualcomm.robotcore.util.ReadWriteFile;

import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.firstinspires.ftc.robotcore.internal.system.AppUtil;
import org.json.JSONException;
import org.pionerds.ftc.teamcode.Autonomous.AutonomousProgram.Action;
import org.pionerds.ftc.teamcode.Autonomous.AutonomousProgram.Step;
import org.pionerds.ftc.teamcode.Coordination.Coordination;
import org.pionerds.ftc.teamcode.Driver.PuppetDriver;
import org.pionerds.ftc.teamcode.Drivetrain.Drivetrain;
import org.pionerds.ftc.teamcode.Drivetrain.RobotCentricDrivetrain;
import org.pionerds.ftc.teamcode.Environment;
import org.pionerds.ftc.teamcode.Hardware.Hardware;
import org.pionerds.ftc.teamcode.Logging.Logger;
import org.pionerds.ftc.teamcode.Orchestration.Scheduler;

/**
 * Runs the dashboard's {@link AutonomousProgram}: drives to each waypoint (in a straight line, or
 * along the curve the dashboard drew for the leg), then runs its actions.
 * Actions are in {@link AutonomousActions}. This class is the orchestrator of AutonomousActions & AutonomousPrograms
 */
public class Autonomous {

    /** How close the robot has to be to a waypoint's heading, in radians. */
    private static final double ROTATION_TOLERANCE = Math.toRadians(2);

    /** How long the launcher needs to reach speed before the first shot. */
    private static final double LAUNCHER_SPIN_UP_MS = 1500;
    /** How long the feed servo runs per piece launched. */
    private static final double FEED_MS = 400;

    /** How often to log movement progress while driving to a waypoint. */
    private static final double MOVEMENT_LOG_INTERVAL_MS = 250;

    private static final ElapsedTime movementLogTimer = new ElapsedTime();

    private static double lastLogTargetXCm = Double.NaN;
    private static double lastLogTargetYCm = Double.NaN;
    private static double lastLogDistanceCm = Double.NaN;

    /** Hardware commands that actions are broken down into. */
    private static final class Op {

        enum Kind {
            LAUNCH_ON,
            LAUNCH_POWER,
            LAUNCH_OFF,
            FEED_ON,
            FEED_OFF,
            INTAKE_ON,
            INTAKE_OFF,
            FLOWER_ON,
            FLOWER_OFF,
            DELAY,
        }

        final Kind kind;
        /** LAUNCH_ON / LAUNCH_POWER / LAUNCH_OFF: "pollen". */
        final String piece;
        /**
         * LAUNCH_ON: launcher speed, 0 for the launcher's default. LAUNCH_POWER: launcher motor
         * power, 0-1. DELAY: milliseconds.
         */
        final double value;

        Op(Kind kind, String piece, double value) {
            this.kind = kind;
            this.piece = piece;
            this.value = value;
        }

        Op(Kind kind) {
            this(kind, null, 0);
        }
    }

    private static final ArrayList<Step> stepQueue = new ArrayList<>();
    private static final ArrayDeque<Op> opQueue = new ArrayDeque<>();
    private static final ElapsedTime opTimer = new ElapsedTime();

    private static double opsResumeAt = 0;
    private static boolean intakeRunning = false;

    /**
     * Program uploaded from the dashboard. Loaded into the queues when an autonomous run starts.
     * Replaced wholesale (never mutated) since it is written from the web server thread.
     */
    private static volatile AutonomousProgram program = AutonomousProgram.EMPTY;


    private static final File file = AppUtil.getInstance().getSettingsFile("auto-program");

    /**
     * Master flag for whether Auto will run or not. If true, or set to true in operation, Auto will stop executing anything.
     */
    private static boolean disabled = false;

    static {
        Scheduler.addTask(obj -> {
            if (
                disabled ||
                Environment.Parameters.emergencyAuto ||
                !isAuto() ||
                !Scheduler.running
            ) {
                return;
            }

            if (!Environment.Capabilities.otos) {
                Logger.error("!!! OTOS suddenly not available. Stopping Auto !!!");
                disabled = true;
            }

            if (!opQueue.isEmpty() || opTimer.milliseconds() < opsResumeAt) {
                stop();
                tickOps();
                return;
            }

            if (stepQueue.isEmpty()) {
                stop();
                return;
            }

            moveToPositionTick(stepQueue.get(0));
        });

        // Occurs when otos lost, then reaquired.
        Scheduler.addTask("hardware:enable:otos", obj -> {
            disabled = !selfTest();
        });


        Scheduler.addTask("pre-run", obj -> {
            if (Environment.Parameters.emergencyAuto || !isAuto()) {
                disabled = true;
                return;
            }

            if (!Environment.Capabilities.otos) {
                Logger.error("Odometer not available, Autonomous will not run");
                disabled = true;
                return;
            }

            ensureProgramLoaded();

            AutonomousProgram current = program;

            double[] start = current.start;

            if (start != null) {
                Double startRotation = current.startRotation;

                if (startRotation == null) {
                    startRotation = Math.atan2(
                        Coordination.CENTER_CM - start[1],
                        Coordination.CENTER_CM - start[0]
                    );
                }

                Coordination.setStart(start[0], start[1], startRotation);

                Logger.log(
                    "Autonomous: start heading " + startRotation + " rad"
                );
            }

            Drivetrain.overrideDriver(AutonomousActions.puppetDriver);
            RobotCentricDrivetrain.overrideDriver(AutonomousActions.puppetDriver);

            clearQueues();

            // The first leg begins at the start pose (setStart above moved Coordination there)
            legStartX = start != null ? start[0] : Coordination.xCm();
            legStartY = start != null ? start[1] : Coordination.yCm();
            AutonomousActions.disableFlowerLoader();

            opQueue.addAll(expand(current.startActions));
            stepQueue.addAll(current.steps);

            Logger.log(
                "Autonomous: loaded " + current.steps.size() + " waypoints"
            );
        });

        Scheduler.addTask("exit", obj -> {
            disabled = false;

            if (!isAuto()) return;

            clearQueues();
        });
    }

    private static boolean selfTest() {
        if (
                Environment.Capabilities.otos &&
                Environment.Capabilities.drivetrain
        )  return true;
        return false;
    }

    private static boolean isAuto() {
        return (
            Environment.Parameters.operatingEnvironment ==
            Environment.Parameters.OperatingEnvironment.AUTO
        );
    }

    /**
     * Queue a movement to {x, y, tolerance} in centimeters, optionally
     * {x, y, tolerance, rotation} where rotation is a target heading in radians.
     */
    public static void requestMovement(double[] xyT) {
        Double rotation = xyT.length > 3 ? xyT[3] : null;
        stepQueue.add(
            new Step(
                xyT[0],
                xyT[1],
                xyT[2],
                rotation,
                false,
                Collections.emptyList()
            )
        );
    }

    public static void setProgram(AutonomousProgram program) {
        Autonomous.program = program;

        ReadWriteFile.writeFile(file, program.toJson());

        double[] start = program.start;
        if (start == null) return;

        Double rotation = program.startRotation;
        if (rotation == null) {
            rotation = Math.atan2(
                Coordination.CENTER_CM - start[1],
                Coordination.CENTER_CM - start[0]
            );
        }

        Coordination.setStart(start[0], start[1], rotation);
    }

    /** Falls back to the program saved on disk when none has been uploaded this session. */
    private static void ensureProgramLoaded() {
        if (!program.equals(AutonomousProgram.EMPTY)) return;

        String res = ReadWriteFile.readFile(file);

        try {
            program = AutonomousProgram.fromJson(res);
        } catch (JSONException e) {
            Logger.warn("Autonomous: invalid autonomous program saved to disk ???");
        }
    }

    /**
     * Start pose of the current program as {x, y, rotation} (centimeters, radians), or null if the
     * program does not set one. Loads the saved program first if nothing has been uploaded yet.
     * Without an explicit rotation the robot faces the field center.
     */
    public static double[] getStartPose() {
        ensureProgramLoaded();

        double[] start = program.start;
        if (start == null) return null;

        Double rotation = program.startRotation;
        if (rotation == null) {
            rotation = Math.atan2(
                Coordination.CENTER_CM - start[1],
                Coordination.CENTER_CM - start[0]
            );
        }

        return new double[] { start[0], start[1], rotation };
    }

    public static AutonomousProgram getProgram() {
        ensureProgramLoaded();
        return program;
    }

    /**
     * Where the leg being driven began: the previous waypoint (or the start pose). A curved leg is
     * drawn from here, which is where the dashboard draws it, not from wherever the robot happened
     * to stop within the previous waypoint's tolerance.
     */
    private static double legStartX = Double.NaN;
    private static double legStartY = Double.NaN;

    /** Step whose curve {@link #activePath} was built for; null when none has been set up. */
    private static Step pathStep = null;
    /** The curve being followed, or null when the step is a straight run. */
    private static BezierPath activePath = null;
    /** How far along {@link #activePath} the robot has got, in cm. Only ever grows. */
    private static double pathProgress = 0;

    /**
     * How far ahead of its progress the robot looks for its place on the curve. Wide enough to
     * catch it up after a bump, narrow enough that a curve passing close to itself cannot snatch
     * the robot onto a later stretch.
     */
    private static final double PATH_SEARCH_CM = 60;

    /**
     * A curved leg only counts as finished once the robot has this many tolerances of curve left or
     * fewer. Being within tolerance of the end point is not enough on its own: a loop that comes
     * back to where it started is "there" before it has gone anywhere.
     */
    private static final double PATH_FINISH_TOLERANCES = 2;

    private enum Phase { NONE, TRANSLATE, ROTATE }

    /** Step and phase the PID controllers are currently tracking; a change resets them. */
    private static Step activeStep = null;
    private static Phase activePhase = Phase.NONE;
    /** Heading held while translating: whatever the robot faced when the step began. */
    private static double holdHeading = 0;

    private static void enterPhase(Step step, Phase phase) {
        if (step == activeStep && phase == activePhase) return;

        if (step != activeStep) holdHeading = Coordination.rotation;

        activeStep = step;
        activePhase = phase;
        AutonomousActions.resetMotion();
    }

    /** Drive toward the step's position, then its heading, then queue its actions. */
    public static void moveToPositionTick(Step step) {
        PuppetDriver puppet = AutonomousActions.puppetDriver;

        preparePath(step);
        trackPathProgress();

        if (!isPositionReached(step)) {
            enterPhase(step, Phase.TRANSLATE);
            setIntake(step.intake);
            drivePositionToward(step);
            return;
        }

        if (!isRotationReached(step)) {
            enterPhase(step, Phase.ROTATE);
            setIntake(false);
            puppet.setX(0.00);
            puppet.setY(0.00);
            driveRotationToward(step.rotation);
            return;
        }

        stop();
        enterPhase(null, Phase.NONE);
        setIntake(false);
        stepQueue.remove(0);
        opQueue.addAll(expand(step.actions));

        legStartX = step.x;
        legStartY = step.y;
        clearPath();

        Logger.debug(
            "Autonomous: reached (" + step.x + ", " + step.y + "), " +
                stepQueue.size() + " waypoints left"
        );
    }

    /**
     * Waypoints arrive from the dashboard in centimeters, matching the odometer. Feed the target
     * and its tolerance straight to {@link AutonomousActions#driveToPosition}, which converts the
     * field error into the drivetrain's frame via {@link Coordination#fieldToRobot}.
     */
    private static void drivePositionToward(Step step) {
        if (activePath != null) {
            AutonomousActions.driveAlongPath(
                activePath,
                pathProgress,
                step.tolerance,
                holdHeading
            );
            return;
        }

        AutonomousActions.driveToPosition(
            step.x,
            step.y,
            step.tolerance,
            holdHeading
        );
    }

    /**
     * Builds the step's curve the first time the step is looked at. A step without a curve, or
     * whose curve has collapsed to a point, is driven straight.
     */
    private static void preparePath(Step step) {
        if (step == pathStep) return;

        clearPath();
        pathStep = step;

        if (step.curve == null) return;

        if (!Double.isFinite(legStartX) || !Double.isFinite(legStartY)) {
            // Nothing to draw the curve from (no start pose and no position yet)
            Logger.warn("Autonomous: no start for a curved leg, driving it straight");
            return;
        }

        BezierPath path;
        try {
            path = new BezierPath(
                legStartX, legStartY,
                step.curve.x1, step.curve.y1,
                step.curve.x2, step.curve.y2,
                step.x, step.y
            );
        } catch (IllegalArgumentException e) {
            Logger.warn("Autonomous: unusable curve, driving it straight");
            return;
        }

        if (!(path.length() > 1e-6)) return;

        activePath = path;
        Logger.log(
            "Autonomous: following a " + Math.round(path.length()) + " cm curve to (" +
                step.x + ", " + step.y + ")"
        );
    }

    /** Moves the robot's place on the curve forward to where it now is; never backward. */
    private static void trackPathProgress() {
        if (activePath == null) return;

        double x = Coordination.xCm();
        double y = Coordination.yCm();
        // OTOS can drop out for a tick; keep the last known place rather than poisoning it
        if (!Double.isFinite(x) || !Double.isFinite(y)) return;

        double found = activePath.project(
            x,
            y,
            pathProgress,
            pathProgress + PATH_SEARCH_CM
        );

        pathProgress = Math.max(pathProgress, found);
    }

    private static void clearPath() {
        pathStep = null;
        activePath = null;
        pathProgress = 0;
    }

    private static void driveRotationToward(double target) {
        AutonomousActions.driveToRotation(
            target,
            ROTATION_TOLERANCE
        );
    }

    private static boolean isPositionReached(Step step) {
        double tolerance = step.tolerance;

        boolean near =
            Math.abs(step.x - Coordination.xCm()) <= tolerance &&
            Math.abs(step.y - Coordination.yCm()) <= tolerance;

        if (!near || activePath == null) return near;

        return (
            activePath.length() - pathProgress <=
            PATH_FINISH_TOLERANCES * tolerance
        );
    }

    private static boolean isRotationReached(Step step) {
        if (step.rotation == null) return true;

        return (
            Math.abs(normalizeAngle(step.rotation - Coordination.rotation)) <=
            ROTATION_TOLERANCE
        );
    }

    /**
     * Break actions down into hardware commands.
     */
    private static List<Op> expand(List<Action> actions) {
        ArrayList<Op> ops = new ArrayList<>();
        String spinning = null;

        for (int i = 0; i < actions.size(); i++) {
            Action action = actions.get(i);

            switch (action.type) {
                case SHOOT:
                case AIMBOT:
                    if (action.type == Action.Type.AIMBOT) {
                        // Aimbot has no angle control: run the launcher open-loop at a power
                        ops.add(new Op(Op.Kind.LAUNCH_POWER, action.piece, action.value));
                    } else {
                        ops.add(new Op(Op.Kind.LAUNCH_ON, action.piece, action.value));
                    }

                    if (!action.piece.equals(spinning)) ops.add(
                        new Op(Op.Kind.DELAY, null, LAUNCHER_SPIN_UP_MS)
                    );

                    spinning = action.piece;

                    // Feed only once the launcher has had time to spin up.
                    ops.add(new Op(Op.Kind.FEED_ON, action.piece, 0));
                    ops.add(new Op(Op.Kind.DELAY, null, FEED_MS * action.count));

                    boolean nextIsSameShot =
                        i + 1 < actions.size() &&
                        (actions.get(i + 1).type == Action.Type.SHOOT ||
                            actions.get(i + 1).type == Action.Type.AIMBOT) &&
                        actions.get(i + 1).piece.equals(action.piece);

                    if (!nextIsSameShot) {
                        ops.add(new Op(Op.Kind.FEED_OFF, action.piece, 0));
                        ops.add(new Op(Op.Kind.LAUNCH_OFF, action.piece, 0));
                        spinning = null;
                    }
                    break;
                case INTAKE:
                    ops.add(new Op(Op.Kind.INTAKE_ON));
                    ops.add(new Op(Op.Kind.DELAY, null, action.value));
                    ops.add(new Op(Op.Kind.INTAKE_OFF));
                    break;
                case WAIT:
                    ops.add(new Op(Op.Kind.DELAY, null, action.value));
                    break;
                case FLOWER_ON:
                    ops.add(new Op(Op.Kind.FLOWER_ON));
                    break;
                case FLOWER_OFF:
                    ops.add(new Op(Op.Kind.FLOWER_OFF));
                    break;
            }
        }

        return ops;
    }

    private static void tickOps() {
        while (!opQueue.isEmpty()) {
            if (opTimer.milliseconds() < opsResumeAt) return;

            Op op = opQueue.poll();

            switch (op.kind) {
                case LAUNCH_ON:
                    Logger.log(
                        "Autonomous: launching " + op.piece +
                            (op.value > 0 ? " at " + op.value : " at default speed")
                    );
                    setLauncher(op.piece, true, op.value);
                    break;
                case LAUNCH_POWER:
                    Logger.log(
                        "Autonomous: aimbot launching " + op.piece +
                            " at " + Math.round(op.value * 100) + "% power"
                    );
                    setLauncherPower(op.piece, op.value);
                    break;
                case LAUNCH_OFF:
                    setLauncher(op.piece, false, 0);
                    break;
                case FEED_ON:
                    AutonomousActions.feedPollen();
                    break;
                case FEED_OFF:
                    AutonomousActions.stopFeedingPollen();
                    break;
                case INTAKE_ON:
                    setIntake(true);
                    break;
                case INTAKE_OFF:
                    setIntake(false);
                    break;
                case FLOWER_ON:
                    AutonomousActions.enableFlowerLoader();
                    break;
                case FLOWER_OFF:
                    AutonomousActions.disableFlowerLoader();
                    break;
                case DELAY:
                    opsResumeAt = opTimer.milliseconds() + op.value;
                    break;
            }
        }
    }

    /** @param speed launcher speed, or 0 for the launcher's default */
    private static void setLauncher(String piece, boolean on, double speed) {
        if (!piece.equals("pollen")) return;
        if (AutonomousActions.launcherPollen == null) return;

        if (!on) AutonomousActions.stopLaunchingPollen();
        else if (speed > 0) AutonomousActions.launchPollen(speed);
        else AutonomousActions.launchPollen();
    }

    /** Run a launcher open-loop at a fixed power (autonomous aimbot shots). */
    private static void setLauncherPower(String piece, double power) {
        if (!piece.equals("pollen")) return;
        if (AutonomousActions.launcherPollen == null) return;

        AutonomousActions.launchPollenPower(power);
    }

    private static void setIntake(boolean on) {
        if (on == intakeRunning) return;
        intakeRunning = on;

        if (on) AutonomousActions.enableIntake();
        else AutonomousActions.disableIntake();
    }

    /** Drop everything queued and leave every mechanism off. */
    private static void clearQueues() {
        opQueue.clear();
        stepQueue.clear();
        opsResumeAt = 0;

        resetMovementLog();

        activeStep = null;
        activePhase = Phase.NONE;
        clearPath();
        legStartX = Double.NaN;
        legStartY = Double.NaN;
        if (AutonomousActions.puppetDriver != null) AutonomousActions.resetMotion();

        setLauncher("pollen", false, 0);

        intakeRunning = true;
        setIntake(false);

        stop();
    }

    private static void resetMovementLog() {
        lastLogTargetXCm = Double.NaN;
        lastLogTargetYCm = Double.NaN;
        lastLogDistanceCm = Double.NaN;
        movementLogTimer.reset();
    }

    private static void stop() {
        PuppetDriver puppet = AutonomousActions.puppetDriver;
        if (puppet == null) return;

        puppet.setX(0.00);
        puppet.setY(0.00);
        puppet.setRotation(0.00);
    }

    private static double normalizeAngle(double angle) {
        double twoPi = 2 * Math.PI;

        angle %= twoPi;
        if (angle > Math.PI) angle -= twoPi;
        if (angle < -Math.PI) angle += twoPi;

        return angle;
    }
}
