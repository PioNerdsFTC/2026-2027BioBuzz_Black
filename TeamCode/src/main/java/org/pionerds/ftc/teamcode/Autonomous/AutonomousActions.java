package org.pionerds.ftc.teamcode.Autonomous;

import com.qualcomm.hardware.sparkfun.SparkFunOTOS;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcontroller.external.samples.SensorSparkFunOTOS;
import org.pionerds.ftc.teamcode.Coordination.Coordination;
import org.pionerds.ftc.teamcode.Driver.PuppetDriver;
import org.pionerds.ftc.teamcode.Environment;
import org.pionerds.ftc.teamcode.Hardware.Hardware;
import org.pionerds.ftc.teamcode.Hardware.Odometer;
import org.pionerds.ftc.teamcode.Orchestration.Globals;
import org.pionerds.ftc.teamcode.Orchestration.Scheduler;
import org.pionerds.ftc.teamcode.Storage.Launcher;
import org.pionerds.ftc.teamcode.Storage.Storage;

public class AutonomousActions {

    public static boolean isLaunchingNectar;
    public static double launchingTimeNectar;
    public static boolean isLaunchingPollen;
    public static double launchingTimePollen;
    public static Launcher launcherNectar;
    public static Launcher launcherPollen;

    public static ElapsedTime elapsedTime;

    public static PuppetDriver puppetDriver;
    public static Odometer odometer;

    /** Drive power when far from the target. */
    public static double DRIVE_MAX_POWER = 1.0;
    /** Lowest drive power, just enough to keep the robot creeping into the tolerance. */
    public static double DRIVE_MIN_POWER = 0.15;
    /** Distance from the target at which the robot starts slowing down, in centimetres. */
    public static double DRIVE_SLOWDOWN_CM = 45;
    /** Turn power per radian of heading error. Flip the sign if heading hold turns the wrong way. */
    public static double HEADING_KP = 1.0;
    /** Largest turn power heading hold may use while translating. */
    public static double HEADING_MAX_POWER = 0.3;


    static{
        Scheduler.addTask("init", object -> {
            launcherNectar = Globals.depend("launcherNectar");
            launcherPollen = Globals.depend("launcherPollen");

            elapsedTime = Scheduler.time;

            puppetDriver = new PuppetDriver();
            odometer = Hardware.odometer;
        });
    }


    public static void launchNectar() {
        if(!Environment.Capabilities.launchers) return;
        // Enable the nectar launcher
        launcherNectar.enableLauncher();

        // Enable the feeding servo for the nectar launcher
        Storage.enableNectarServo();
    }


    public static void launchNectar(double speed){
        if(!Environment.Capabilities.launchers) return;
        // Enable the nectar launcher
        launcherNectar.enableLauncher(speed);

        // Enable the feeding servo for the nectar launcher
        Storage.enableNectarServo();
    }

    /** Run the nectar launcher open-loop at a fixed power (autonomous aimbot). */
    public static void launchNectarPower(double power){
        if(!Environment.Capabilities.launchers) return;
        launcherNectar.enableLauncherPower(power);
        Storage.enableNectarServo();
    }

    public static void stopLaunchingNectar(){
        if(!Environment.Capabilities.launchers) return;
        // Disable the nectar launcher
        launcherNectar.disableLauncher();

        // Disable the feeding servo for the nectar launcher
        Storage.disableNectarServo();
    }

    public static void launchPollen() {
        if(!Environment.Capabilities.launchers) return;
        // Enable the nectar launcher
        launcherPollen.enableLauncher();

        // Enable the feeding servo for the nectar launcher
        Storage.enablePollenServo();
    }

    public static void launchPollen(double speed) {
        if(!Environment.Capabilities.launchers) return;
        // Enable the nectar launcher
        launcherPollen.enableLauncher(speed);

        // Enable the feeding servo for the nectar launcher
        Storage.enablePollenServo();
    }

    /** Run the pollen launcher open-loop at a fixed power (autonomous aimbot). */
    public static void launchPollenPower(double power) {
        if(!Environment.Capabilities.launchers) return;
        launcherPollen.enableLauncherPower(power);
        Storage.enablePollenServo();
    }

    public static void stopLaunchingPollen() {
        if(!Environment.Capabilities.launchers) return;
        // Disable the nectar launcher
        launcherPollen.disableLauncher();

        // Disable the feeding servo for the nectar launcher
        Storage.disablePollenServo();
    }

    private static double delayStart = 0.00;
    private static double delayTime = 0.00;
    public static void delay(double milliseconds) {
        delayStart = elapsedTime.milliseconds();
        delayTime = milliseconds;
    }

    public static boolean delay() {
        return elapsedTime.milliseconds() - delayStart >= delayTime;
    }

    public static void enableIntake(){
        Storage.enableIntake();
    }

    public static void disableIntake(){
        Storage.disableIntake();
    }


    /**
     * @param x target field x in centimetres
     * @param y target field y in centimetres
     * @param t tolerance in centimetres
     */
    public static boolean driveToPosition(double x, double y, double t){
        double Δx = x - Coordination.xCm();
        double Δy = y - Coordination.yCm();

        double[] robot = Coordination.fieldToRobot(Δx, Δy);

        // The error is in centimetres, so using it directly as stick input saturates the motors
        // until the last centimetre and the robot coasts far past each waypoint. Scale it to a
        // power that ramps down linearly inside DRIVE_SLOWDOWN_CM instead.
        double distance = Math.hypot(Δx, Δy);
        double power = Math.max(
            DRIVE_MIN_POWER,
            Math.min(DRIVE_MAX_POWER, distance / DRIVE_SLOWDOWN_CM * DRIVE_MAX_POWER)
        );
        double scale = distance > 0 ? power / distance : 0;

        double forward = robot[0] * scale;
        double right = robot[1] * scale;

        if (Environment.Capabilities.useFieldCentricDriving) {
            double left = -right;
            double cos = Math.cos(Hardware.yaw);
            double sin = Math.sin(Hardware.yaw);

            puppetDriver.setX(forward * cos - left * sin);
            puppetDriver.setY(forward * sin + left * cos);
        } else {
            puppetDriver.setX(right);
            puppetDriver.setY(forward);
        }

        return (Math.abs(Δx) <= t && Math.abs(Δy) <= t);
    }

    /**
     * Turn toward {@code θ} while translating, so strafing doesn't slowly rotate the robot. Uses
     * the same sign as {@link #driveToRotation}: positive turn power reduces a positive error.
     */
    public static void holdRotation(double θ) {
        double turn = HEADING_KP * Coordination.headingError(θ);

        puppetDriver.setRotation(
            Math.max(-HEADING_MAX_POWER, Math.min(HEADING_MAX_POWER, turn))
        );
    }

    public static boolean driveToRotation(double θ, double t) {
        double Δθ = Coordination.headingError(θ);

        puppetDriver.setRotation(Δθ);

        return (Math.abs(Δθ) <= t);
    }
}
