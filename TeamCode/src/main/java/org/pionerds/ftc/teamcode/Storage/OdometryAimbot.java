package org.pionerds.ftc.teamcode.Storage;

import com.qualcomm.robotcore.hardware.DcMotorEx;

import org.pionerds.ftc.teamcode.Coordination.Coordination;
import org.pionerds.ftc.teamcode.Environment;
import org.pionerds.ftc.teamcode.Hardware.Hardware;
import org.pionerds.ftc.teamcode.Orchestration.Scheduler;

public class OdometryAimbot {
    private static double distance;
    private static double turretAngle;
    private static double headingToHive;
    private static double robotAngle;
    private static final double TICKS_PER_RAD = 1.00;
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

        turretAngle = 0.00;
    }

    public static double getDesiredTurretAngle(){
        if(!usingAimbot){
            return 0.00;
        }

        double normalizedAngle = headingToHive;


        return turretAngle;
    }



    public static double getDesiredTurrentVelocity(){
        return 0.00;
    }



    public static void fetchData(){
        double[] hivePos = Coordination.retrieveClosestHive();

        distance = Math.sqrt( Math.pow(hivePos[0],2) + Math.pow(hivePos[1],2) );
        headingToHive = Math.atan2( hivePos[1], hivePos[0] );
    }

    private static double calculateWithRegression(double x){
        return x;
    }
}
