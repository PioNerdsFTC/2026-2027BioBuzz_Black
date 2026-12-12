package org.pionerds.ftc.teamcode.Storage;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import org.pionerds.ftc.teamcode.Environment;
import org.pionerds.ftc.teamcode.Hardware.Hardware;
import org.pionerds.ftc.teamcode.Logging.Logger;
import org.pionerds.ftc.teamcode.Orchestration.Scheduler;

public class Turret implements LauncherDevice {

    private String name;
    private DcMotorEx launchMotor;
    private Servo hoodServo;
    private DcMotorEx swivelMotor;

    private boolean isEnabled = false;

    private static double HOOD_DEGREES = 68.0;

    private static final double LAUNCH_VELOCITY_STEP = 50.0;
    private static final double MAX_LAUNCH_VELOCITY = 3000.0;

    private double[] launcherOffsetFromCamera = new double[2];
    private double hiveHeightMeters = 1.4605;

    private double hoodPosition = 0.5;
    private int swivelOffsetTicks = 0;
    private Double powerOverride = null;

    public Turret(
            String name,
            String motorName,
            String launchServoName,
            boolean reverseDirection
    ) {
        this.name = name;
        launchMotor = Hardware.mapping.getMotor(motorName);
        if (launchMotor != null && reverseDirection) launchMotor.setDirection(
                DcMotorSimple.Direction.REVERSE
        );

        swivelMotor = Hardware.mapping.getMotor("swivelMotor");
        if (swivelMotor != null && reverseDirection) swivelMotor.setDirection(
                DcMotorSimple.Direction.FORWARD
        );

        hoodServo = Hardware.mapping.getServoMotor(launchServoName);
        if (hoodServo != null) hoodServo.setPosition(hoodPosition);

        if (launchMotor != null) {
            launchMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            launchMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
        }

        if (swivelMotor != null) {
            swivelMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
            swivelMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            swivelMotor.setTargetPositionTolerance(5);
        }

        /*UUID rightTrigger = Scheduler.addTask("right-trigger", trigger -> {
            setLaunchAngle((Float) trigger * 180);
        });*/

        final boolean[] launcherToggled = {false};

        UUID toggleLauncher = Scheduler.addTask("toggle-launcher:down", obj -> {
            if (launcherToggled[0]){
                disableLauncher();
            } else {
                enableLauncher(1020);
            }

            launcherToggled[0] = !launcherToggled[0];
        });

        UUID updateLauncher = Scheduler.addTask(obj -> {
            this.updateLaunchVelocity();
        });

        UUID updateSwivel = Scheduler.addTask(obj -> {
            this.updateTurretSwivel();
        });

        AtomicReference<UUID> exit = new AtomicReference<>();

        exit.set(
                Scheduler.addTask("exit", obj -> {
                    //Scheduler.removeTask(rightTrigger);
                    disableLauncher();
                    if (launchMotor != null) launchMotor.setVelocity(0.00);
                    if (swivelMotor != null) swivelMotor.setVelocity(0.00);
                    Scheduler.removeTask(toggleLauncher);
                    Scheduler.removeTask(updateLauncher);
                    Scheduler.removeTask(updateSwivel);
                    Scheduler.removeTask(exit.get());
                })
        );
    }


    /**
     * @param theta hood angle in degrees, 0-180. Servo positions are 0-1.
     */
    /*public void setLaunchAngle(double theta) {
        if (hoodServo != null) hoodServo.setPosition(theta / 180);
    }*/

    private double overrideLaunchSpeed = 0.00;
    private boolean hasOverrideLaunchSpeed = false;

    @Override
    public void enableLauncher() {
        isEnabled = true;
        overrideLaunchSpeed = 0.00;
        hasOverrideLaunchSpeed = false;
        powerOverride = null;
    }

    @Override
    public void enableLauncher(double speed) {
        isEnabled = true;
        setOverrideLaunchSpeed(speed);
        powerOverride = null;
    }

    @Override
    public void enableLauncherPower(double power) {
        isEnabled = true;
        hasOverrideLaunchSpeed = false;
        overrideLaunchSpeed = 0.00;
        powerOverride = Math.max(0.0, Math.min(1.0, power));
    }

    @Override
    public void disableLauncher() {
        isEnabled = false;
        overrideLaunchSpeed = 0.00;
        hasOverrideLaunchSpeed = false;
        powerOverride = null;
    }

    @Override
    public boolean isEnabled() {
        return isEnabled;
    }

    public void setHoodPosition(double position) {
        hoodPosition = Math.max(0.0, Math.min(1.0, position));
        if (hoodServo != null) hoodServo.setPosition(hoodPosition);
    }

    public double getHoodPosition() {
        return hoodPosition;
    }

    public void setSwivelOffsetTicks(int offset) {
        int clamped = Math.max(-500, Math.min(500, offset));
        swivelOffsetTicks = (int) (Math.round(clamped / 5.0) * 5);
    }

    public int getSwivelOffsetTicks() {
        return swivelOffsetTicks;
    }

    public int getSwivelPositionTicks() {
        if (swivelMotor == null) return 0;
        return swivelMotor.getCurrentPosition();
    }

    @Override
    public double getMeasuredVelocity() {
        if (launchMotor == null) return 0;
        return launchMotor.getVelocity();
    }

    /**
     * Register "pressed" events that nudge the launcher velocity up and down.
     * Each press changes the target velocity by {@link #LAUNCH_VELOCITY_STEP}.
     */
    public void registerVelocityControls(
            String increaseEvent,
            String decreaseEvent
    ) {
        UUID increase = Scheduler.addTask(increaseEvent, obj ->
                increaseLaunchVelocity()
        );
        UUID decrease = Scheduler.addTask(decreaseEvent, obj ->
                decreaseLaunchVelocity()
        );

        AtomicReference<UUID> exit = new AtomicReference<>();

        exit.set(
                Scheduler.addTask("exit", obj -> {
                    Scheduler.removeTask(increase);
                    Scheduler.removeTask(decrease);
                    Scheduler.removeTask(exit.get());
                })
        );
    }

    public void increaseLaunchVelocity() {
        setOverrideLaunchSpeed(overrideLaunchSpeed + LAUNCH_VELOCITY_STEP);
    }

    public void decreaseLaunchVelocity() {
        setOverrideLaunchSpeed(overrideLaunchSpeed - LAUNCH_VELOCITY_STEP);
    }

    @Override
    public double getLaunchVelocity() {
        return overrideLaunchSpeed;
    }

    private void setOverrideLaunchSpeed(double speed) {
        overrideLaunchSpeed = Math.max(
                0.00,
                Math.min(speed, MAX_LAUNCH_VELOCITY)
        );
        hasOverrideLaunchSpeed = true;
        powerOverride = null;

        Logger.log(
                name + " velocity set to: " + overrideLaunchSpeed
        );
    }

    // Called every tick
    public void updateLaunchVelocity() {
        if (launchMotor == null) {
            return;
        }

        if (!isEnabled) {
            // Logger.log("LAUNCH VELOCITY SET TO: 0.00");
            launchMotor.setVelocity(0.00);
            return;
        }

        if (powerOverride != null) {
            launchMotor.setPower(powerOverride);
            return;
        }

        if (hasOverrideLaunchSpeed) {
            // Logger.log("LAUNCH VELOCITY SET TO: "+overrideLaunchSpeed);
            launchMotor.setVelocity(overrideLaunchSpeed);
            return;
        }

        if (!(Environment.Capabilities.vision || Environment.Capabilities.aimbotEnabled)) {
            launchMotor.setVelocity(OdometryAimbot.getTurretFlywheelSpeed());
            return;
        }

        try {
            double speed = Environment.Capabilities.aimbotEnabled ? OdometryAimbot.getTurretFlywheelSpeed() : 0.0;
            launchMotor.setVelocity(speed > 0 ? speed : 1020.0);
        } catch(Exception e) {
            // Ignore. Aimbot will throw sometimes ~~
        }
    }

    // Called every tick
    public void updateTurretSwivel(){
        /* Make the CRServo swivelServo move in the direction
         (-1.0 power or 1.0 power) quickest to get to the angle returned
        by OdometryAimbot.java:getDesiredTurretAngle(). */

        // Also make sure that it can be called every tick without issue.
        if (swivelMotor == null) return;
        if (!Scheduler.running) return;
        swivelMotor.setTargetPosition(OdometryAimbot.getTurretSwivelTicks() + swivelOffsetTicks);
        swivelMotor.setMode(DcMotor.RunMode.RUN_TO_POSITION);
        swivelMotor.setVelocity(1000);


    }
}