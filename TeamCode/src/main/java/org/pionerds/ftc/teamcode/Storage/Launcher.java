package org.pionerds.ftc.teamcode.Storage;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.firstinspires.ftc.robotcore.external.navigation.AngleUnit;
import org.firstinspires.ftc.vision.apriltag.AprilTagClusterDetection;
import org.pionerds.ftc.teamcode.Environment;
import org.pionerds.ftc.teamcode.Hardware.Hardware;
import org.pionerds.ftc.teamcode.Logging.Logger;
import org.pionerds.ftc.teamcode.Orchestration.Globals;
import org.pionerds.ftc.teamcode.Orchestration.Scheduler;
import org.pionerds.ftc.teamcode.Vision.Vision;

public class Launcher {

    private String name;
    private DcMotorEx launchMotor;
    private Servo hoodServo;

    private boolean isEnabled = false;

    private static double HOOD_DEGREES = 68.0;

    private double[] launcherOffsetFromCamera = new double[2];
    private double hiveHeightMeters = 1.4605;

    public Launcher(
            String name,
            String motorName,
            String launchServoName,
            boolean reverseDirection
    ) {
        launchMotor = Hardware.mapping.getMotor(motorName);
        if (launchMotor != null && reverseDirection) launchMotor.setDirection(
                DcMotorSimple.Direction.REVERSE
        );

        //hoodServo = Hardware.mapping.getServoMotor(launchServoName);

        if (launchMotor != null) {
            launchMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            launchMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        }

        /*UUID rightTrigger = Scheduler.addTask("right-trigger", trigger -> {
            setLaunchAngle((Float) trigger * 180);
        });*/

        final boolean[] launcherToggled = {false};

        UUID toggleLauncher = Scheduler.addTask("toggle-launcher:down", obj -> {
            if (launcherToggled[0]) disableLauncher();
            else enableLauncher();

            launcherToggled[0] = !launcherToggled[0];
        });

        UUID updateLauncher = Scheduler.addTask(obj -> {
            this.updateLaunchVelocity();
        });

        AtomicReference<UUID> exit = new AtomicReference<>();

        exit.set(
                Scheduler.addTask("exit", obj -> {
                    //Scheduler.removeTask(rightTrigger);
                    Scheduler.removeTask(toggleLauncher);
                    Scheduler.removeTask(updateLauncher);
                    Scheduler.removeTask(exit.get());
                })
        );
    }

    public void setLauncherOffsetFromCamera(double[] launcherOffsetFromCamera) {
        this.launcherOffsetFromCamera = launcherOffsetFromCamera;
    }

    /**
     * @param theta hood angle in degrees, 0-180. Servo positions are 0-1.
     */
    /*public void setLaunchAngle(double theta) {
        if (hoodServo != null) hoodServo.setPosition(theta / 180);
    }*/

    private double overrideLaunchSpeed = 0.00;

    /** When non-null, the launcher runs open-loop at this power instead of the aimbot velocity. */
    private Double powerOverride = null;

    public void enableLauncher() {
        isEnabled = true;
        powerOverride = null;
    }

    public void enableLauncher(double speed) {
        isEnabled = true;
        overrideLaunchSpeed = speed;
        powerOverride = null;
    }

    /**
     * Run the launcher open-loop at a fixed motor power, bypassing the aimbot's velocity control.
     * Used by autonomous aimbot shots, which set power rather than a hood angle.
     *
     * @param power motor power, 0-1
     */
    public void enableLauncherPower(double power) {
        isEnabled = true;
        overrideLaunchSpeed = 0.00;
        powerOverride = Math.max(0.0, Math.min(1.0, power));
    }

    public void disableLauncher() {
        isEnabled = false;
        overrideLaunchSpeed = 0.00;
        powerOverride = null;
    }

    public boolean isEnabled() {
        return isEnabled;
    }

    public boolean updateLaunchVelocity() {
        if (isEnabled && launchMotor != null) {
            if (powerOverride != null) {
                // Open-loop power control (autonomous aimbot shots)
                launchMotor.setPower(powerOverride);
                return true;
            }

            if (Environment.Capabilities.vision && Environment.Capabilities.aimbotEnabled) {
                if(overrideLaunchSpeed == 0.00){
                    // Does not use override launch speed
                    AprilTagClusterDetection clusterDetection = Vision.getClusterTagByName("BLUE SCORING");
                    if (clusterDetection != null && clusterDetection.ftcPose != null) {


                        double xi = launcherOffsetFromCamera[0];
                        double xf = clusterDetection.ftcPose.y * 0.0254;
                        double yi = launcherOffsetFromCamera[1];
                        double yf = hiveHeightMeters;
                        double θ = HOOD_DEGREES * Math.PI / 180.0;

                        // Logger.log("xi = " + xi);
                        // Logger.log("xf = " + xf);
                        // Logger.log("yi = " + yi);
                        // Logger.log("fi = " + yf);
                        // Logger.log("theta = " + θ);

                        // Logger.warn("LAUNCH VELOCITY SET TO: " + Aimbot.getAngularVelocity(xi, xf, yi, yf, θ));
                        // Logger.warn("LAUNCH VELOCITY GET IS: " + launchMotor.getVelocity());
                        launchMotor.setVelocity(Aimbot.getAngularVelocity(xi, xf, yi, yf, θ));
                        return true;
                    }
                } else {
                    // Uses override launch speed
                    // Logger.log("LAUNCH VELOCITY SET TO: "+overrideLaunchSpeed);
                    launchMotor.setVelocity(overrideLaunchSpeed);
                    return true;
                }
            } else if (launchMotor != null) {
                // Logger.log("LAUNCH VELOCITY SET TO: 20000.00");
                launchMotor.setVelocity(20000.00);
                return true;
            }
        } else if (launchMotor != null) {
            // Logger.log("LAUNCH VELOCITY SET TO: 0.00");
            launchMotor.setVelocity(0.00);
            return true;
        }
        return false;
    }
}
