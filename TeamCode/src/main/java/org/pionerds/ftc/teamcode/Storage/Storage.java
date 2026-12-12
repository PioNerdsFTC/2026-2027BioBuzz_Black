package org.pionerds.ftc.teamcode.Storage;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;

import org.pionerds.ftc.teamcode.Hardware.Hardware;
import org.pionerds.ftc.teamcode.Orchestration.Globals;
import org.pionerds.ftc.teamcode.Orchestration.Scheduler;

public class Storage {

    private static DcMotorEx intake0;
    private static CRServo transfer0;
    private static CRServo transfer1;
    private static Servo flowerServo0;
    private static Servo flowerServo1;
    private static CRServo servoLid0;
    private static CRServo servoLid1;

    static {
        final boolean[] toggledIntake = { false };
        final boolean[] toggledPollenServo = { false };
        final boolean[] toggledFlowerServo = { false };

        Scheduler.addTask("init", obj -> {
            intake0 = Hardware.mapping.getMotor("intake0");
            if (intake0 != null) intake0.setDirection(
                    DcMotorSimple.Direction.FORWARD
            );

            transfer0 = Hardware.mapping.getContinuousServo("littleLaunchFeed0", DcMotorSimple.Direction.REVERSE);
            transfer1 = Hardware.mapping.getContinuousServo("littleLaunchFeed1", DcMotorSimple.Direction.FORWARD);


            flowerServo0 = Hardware.mapping.getServoMotor(
                "flowerServo0"
            );
//            flowerServo1 = Hardware.mapping.getServoMotor(
//                "flowerServo1"
//            );


//            servoLid0 = Hardware.mapping.getContinuousServo(
//                    "lid0",
//                    DcMotorSimple.Direction.REVERSE
//            );

            servoLid1 = Hardware.mapping.getContinuousServo(
                    "lid1",
                    DcMotorSimple.Direction.FORWARD
            );

            toggledIntake[0] = false;
            toggledPollenServo[0] = false;
            toggledFlowerServo[0] = false;
        });

        Scheduler.addTask("toggle-intake:down", obj -> {
            if (toggledIntake[0]) disableIntake();
            else enableIntake();

            toggledIntake[0] = !toggledIntake[0];
        });

        Scheduler.addTask("toggle-ejection-intake:down", obj -> {
            if (toggledIntake[0]) disableIntake();
            else enableIntakeReverse();

            toggledIntake[0] = !toggledIntake[0];
        });

        Scheduler.addTask("transfer-up:down", obj -> {
            enableTransfer();
        });

        Scheduler.addTask("transfer-up:up", obj -> {
            disableTransfer();
        });

        Scheduler.addTask("transfer-down:down", obj -> {
            enableTransferReverse();
            if (Globals.has("launcherPollen")) {
                LauncherDevice launcher = (LauncherDevice) Globals.depend("launcherPollen");
                if (launcher != null) launcher.enableLauncher(-20000);
            }
        });

        Scheduler.addTask("transfer-down:up", obj -> {
            disableTransfer();
            if (Globals.has("launcherPollen")) {
                LauncherDevice launcher = (LauncherDevice) Globals.depend("launcherPollen");
                if (launcher != null) launcher.disableLauncher();
            }
        });

        Scheduler.addTask("lid-up:down", obj -> {
            if (servoLid1 != null) servoLid1.setPower(1.00);
        });

        Scheduler.addTask("lid-up:up", obj -> {
            if (servoLid1 != null) servoLid1.setPower(0.00);
        });

        Scheduler.addTask("lid-down:down", obj -> {
            if (servoLid1 != null) servoLid1.setPower(-1.00);
        });

        Scheduler.addTask("lid-down:up", obj -> {
            if (servoLid1 != null) servoLid1.setPower(0.00);
        });

        Scheduler.addTask("toggle-flower:down", obj -> {
            if (toggledFlowerServo[0]) disableFlowerServo();
            else enableFlowerServo();

            toggledFlowerServo[0] = !toggledFlowerServo[0];
        });

        Scheduler.addTask("exit", obj -> {
            disableIntake();
            disableTransfer();
            if (servoLid1 != null) servoLid1.setPower(0.00);
            disableFlowerServo();
        });
    }

    // Not used.
    //private final ArrayList<GamePiece> currentInventory = new ArrayList<>();

    public static void enableIntake() {
        if (intake0 != null) intake0.setPower(1.0);
    }

    public static void enableIntakeReverse() {
        if (intake0 != null) intake0.setPower(-1.0);
    }

    public static void disableIntake() {
        if (intake0 != null) intake0.setPower(0.0);
    }

    public static void enableTransfer() {
        if (transfer0 != null) transfer0.setPower(1.0);
        if (transfer1 != null) transfer1.setPower(1.0);
    }

    public static void enableTransferReverse() {
        if (transfer0 != null) transfer0.setPower(-1.0);
        if (transfer1 != null) transfer1.setPower(-1.0);
    }

    public static void disableTransfer() {
        if (transfer0 != null) transfer0.setPower(0.0);
        if (transfer1 != null) transfer1.setPower(0.0);
    }

    public static void enableFlowerServo() {
        if (flowerServo0 != null) flowerServo0.setPosition(1.0);
        //if (flowerServo1 != null) flowerServo1.setPosition(1.0);
    }

    public static void disableFlowerServo() {
        if (flowerServo0 != null) flowerServo0.setPosition(0.5);
        //if (flowerServo1 != null) flowerServo1.setPower(UNKNOWN);
    }

//    // Currently Unused
//    public void addElement(GamePiece gamePiece) {
//        currentInventory.add(gamePiece);
//    }
//
//    // Currently Unused
//    public void removeElement(GamePiece gamePiece) {
//        for (GamePiece currentGamePiece : currentInventory) {
//            if (gamePiece.equals(currentGamePiece)) {
//                currentInventory.remove(gamePiece);
//                return;
//            }
//        }
//    }
}
