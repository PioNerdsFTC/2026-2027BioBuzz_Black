package org.pionerds.ftc.teamcode.Storage;

import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.pionerds.ftc.teamcode.Coordination.Coordination;
import org.pionerds.ftc.teamcode.Environment;
import org.pionerds.ftc.teamcode.Hardware.Hardware;
import org.pionerds.ftc.teamcode.Orchestration.Scheduler;

public class OdometryAimbot {
    private static double distance;
    private static double turretAngle;
    private static double turretAngleToTarget;
    private static double headingToHive;
    private static double robotHeading;
    private static final double TURRET_GEAR_RATIO = 1.0;
    private static final double minMotorTurn = (-2.0 * Math.PI);
    private static final double maxMotorTurn = (2.0 * Math.PI);
    private static boolean usingAimbot = false;
    public static void enableAimbot() {usingAimbot = true;}
    public static void disableAimbot() {usingAimbot = false;}
    private static DcMotorEx sharedEncoderPort;

    static{
        Scheduler.addTask("init", (obj)->{
            sharedEncoderPort = Hardware.mapping.getMotor(Environment.Capabilities.sharedEncoderForTurretSwivelName);
        });

        Scheduler.addTask(obj -> fetchData());

        turretAngle = 0.00;
    }

    public static double getDesiredTurretAngleDelta(){
        if(!usingAimbot){
            return 0.00;
        }

        updateTurretAngleFromEncoder();

        double desired = normalizeAngle(turretAngleToTarget);

        desired = Math.max(minMotorTurn, Math.min(maxMotorTurn, desired));

        return desired - turretAngle;
    }

    private static double normalizeAngle(double angle){
        double twoPi = 2.0 * Math.PI;

        angle %= twoPi;
        if(angle > Math.PI) angle -= twoPi;
        if(angle < -Math.PI) angle += twoPi;

        return angle;
    }

    private static void updateTurretAngleFromEncoder(){
        if(sharedEncoderPort == null) return;

        double ticksPerRev = sharedEncoderPort.getMotorType().getTicksPerRev();
        if(ticksPerRev <= 0) return;

        double ticksPerRad = (ticksPerRev * TURRET_GEAR_RATIO) / (2.0 * Math.PI);
        turretAngle = sharedEncoderPort.getCurrentPosition() / ticksPerRad;
    }



    public static double getDesiredTurretVelocity(){
        return 0.00;
    }



    public static void fetchData(){
        double[] hivePos = Coordination.retrieveClosestHive();

        double dx = hivePos[0] - Coordination.x;
        double dy = hivePos[1] - Coordination.y;

        distance = Math.hypot(dx, dy);

        double[] robotFrame = Coordination.fieldToRobot(dx, dy);
        turretAngleToTarget = Math.atan2(robotFrame[1], robotFrame[0]);
    }

    private static double calculateWithRegression(double x){
        return x;
    }
}
