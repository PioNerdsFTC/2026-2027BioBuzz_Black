package org.pionerds.ftc.teamcode.Storage;

import org.pionerds.ftc.teamcode.Coordination.Coordination;

public class OdometryAimbot {
    private static double distance;
    private static double turretAngle;
    private static double robotAngle;






    private static void fetchData(){
        distance = Coordination.retrieveClosestCellDistance();
    }

    private static double calculateWithRegression(double x){
        return x;
    }
}
