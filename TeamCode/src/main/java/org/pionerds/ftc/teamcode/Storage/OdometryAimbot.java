package org.pionerds.ftc.teamcode.Storage;

import org.pionerds.ftc.teamcode.Coordination.Coordination;
import org.pionerds.ftc.teamcode.Environment;
import org.pionerds.ftc.teamcode.Orchestration.Scheduler;

public class OdometryAimbot {

    private static double distance;
    private static double turretAngleToTarget;
    private static double dx;
    private static double dy;
    private static boolean usingAimbot = false;

    static {
        Scheduler.addTask(obj -> fetchData());
        Scheduler.addTask("exit", obj -> {
            usingAimbot = false;
            distance = 0.0;
            turretAngleToTarget = 0.0;
            dx = 0.0;
            dy = 0.0;
        });
    }

    public static void enableAimbot() {usingAimbot = true;}
    public static void disableAimbot() {usingAimbot = false;}

    private static final double TURRET_GEAR_RATIO = 1.0;

    public static int getTurretSwivelTicks(){
        if(!Environment.Capabilities.aimbotEnabled) return 0;

        double[] robotFrame = Coordination.fieldToRobot(dx, dy);
        turretAngleToTarget = Math.atan2(robotFrame[1], robotFrame[0]);

        double ticks = turretAngleToTarget * TURRET_GEAR_RATIO * 14.00 / Math.PI; // angle * ratio -> converted from rad to ticks *= (28/2π)

        return swivelTicksToRegression(ticks);
    }

    private static int swivelTicksToRegression(double ticks){
        return (int) ticks;
    }

    public static double getTurretFlywheelSpeed(){
        distance = Math.hypot(dx, dy);

        return flywheelSpeedToRegression(distance);
    }

    private static double flywheelSpeedToRegression(double x){
        return x;
    }

    public static void fetchData(){
        if (Coordination.x < 0 || Coordination.y < 0 ||
                !Double.isFinite(Coordination.x) || !Double.isFinite(Coordination.y))
        {
            return;
        }

        double[] hivePos = Coordination.retrieveClosestHive();

        dx = hivePos[0] - Coordination.x;
        dy = hivePos[1] - Coordination.y;

    }

}
