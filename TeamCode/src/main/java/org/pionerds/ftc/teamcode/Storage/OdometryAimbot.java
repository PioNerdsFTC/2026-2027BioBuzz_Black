package org.pionerds.ftc.teamcode.Storage;

import org.pionerds.ftc.teamcode.Coordination.Coordination;

public class OdometryAimbot {

    private static double distance;
    private static double turretAngleToTarget;
    private static double dx;
    private static double dy;
    private static boolean usingAimbot = false;

    public static void enableAimbot() {usingAimbot = true;}
    public static void disableAimbot() {usingAimbot = false;}

    private static final double TURRET_GEAR_RATIO = 1.0;

    public static int getTurretSwivelTicks(){
        if(!usingAimbot) return 0;

        double[] robotFrame = Coordination.fieldToRobot(dx, dy);
        turretAngleToTarget = Math.atan2(robotFrame[1], robotFrame[0]);

        return (int) (turretAngleToTarget * TURRET_GEAR_RATIO * 14.00 / Math.PI); // angle * ratio -> converted from rad to ticks *= (28/2π)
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
