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
    private static double robotHeading;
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

    public static double getDesiredTurretAngleDelta(){
        if(!usingAimbot){
            return 0.00;
        }

        double candidate1 = headingToHive - 2 * Math.PI;
        double candidate2 = headingToHive;
        double candidate3 = headingToHive + 2 * Math.PI;

        double delta1 = candidate1 - robotHeading;
        double delta2 = candidate2 - robotHeading;
        double delta3 = candidate3 - robotHeading;

        double ABSdelta1 = Math.abs( candidate1 - robotHeading );
        double ABSdelta2 = Math.abs( candidate2 - robotHeading );
        double ABSdelta3 = Math.abs( candidate3 - robotHeading );

        double smallestValue = Math.min(Math.min(ABSdelta1,ABSdelta2),ABSdelta3);

        if(ABSdelta1 == smallestValue){
            return delta1;
        } else if(ABSdelta2 == smallestValue){
            return delta2;
        } else {
            return delta3;
        }

    }



    public static double getDesiredTurretVelocity(){
        return 0.00;
    }



    public static void fetchData(){
        double[] hivePos = Coordination.retrieveClosestHive();

        distance = Math.sqrt( Math.pow(hivePos[0]-Coordination.x,2) + Math.pow(hivePos[1]-Coordination.y,2) );
        headingToHive = Math.atan2( hivePos[1]-Coordination.y, hivePos[0]-Coordination.x );
        robotHeading = Coordination.rotation;
    }

    private static double calculateWithRegression(double x){
        return x;
    }
}
