package org.pionerds.ftc.teamcode.Storage;

import org.pionerds.ftc.teamcode.Coordination.Coordination;

public class OdometryAimbot {
    private static double distance;
    private static double turretAngle;
    private static double robotAngle;






    private static void fetchData(){
        double[] hivePos = Coordination.retrieveClosestHive();

        distance = Math.sqrt( Math.pow(hivePos[0],2) + Math.pow(hivePos[1],2) );
        turretAngle = Math.atan2( hivePos[1], hivePos[0] );
    }

    private static double calculateWithRegression(double x){
        return x;
    }
}
