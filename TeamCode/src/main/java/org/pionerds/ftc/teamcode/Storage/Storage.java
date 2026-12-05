package org.pionerds.ftc.teamcode.Storage;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.Servo;

import java.util.ArrayList;
import org.pionerds.ftc.teamcode.Hardware.Hardware;
import org.pionerds.ftc.teamcode.Orchestration.Globals;
import org.pionerds.ftc.teamcode.Orchestration.Scheduler;

public class Storage {

    private static DcMotorEx intake0;
    private static DcMotorEx transfer0;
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
                    DcMotorSimple.Direction.REVERSE
            );
            transfer0 = Hardware.mapping.getMotor("transfer0");
            if (transfer0 != null) transfer0.setDirection(
                DcMotorSimple.Direction.REVERSE
            );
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

        Scheduler.addTask("pollen-up:down", obj -> {
            enablePollenServo();
        });

        Scheduler.addTask("pollen-up:up", obj -> {
            disablePollenServo();
        });

        Scheduler.addTask("pollen-down:down", obj -> {
            enablePollenServoReverse();
            ((_Launcher) Globals.depend("launcherPollen")).enableLauncher(-20000);
        });

        Scheduler.addTask("pollen-down:up", obj -> {
            disablePollenServo();
            ((_Launcher) Globals.depend("launcherPollen")).disableLauncher();
        });

        Scheduler.addTask("lid-up:down", obj -> {
            servoLid1.setPower(1.00);
        });

        Scheduler.addTask("lid-up:up", obj -> {
            servoLid1.setPower(0.00);
        });

        Scheduler.addTask("lid-down:down", obj -> {
            servoLid1.setPower(-1.00);
        });

        Scheduler.addTask("lid-down:up", obj -> {
            servoLid1.setPower(0.00);
        });

        Scheduler.addTask("toggle-flower:down", obj -> {
            if (toggledFlowerServo[0]) disableNectarServo();
            else enableNectarServo();

            toggledFlowerServo[0] = !toggledFlowerServo[0];
        });
    }

    private final ArrayList<GamePiece> currentInventory = new ArrayList<>();

    public static void enableIntake() {
        if (intake0 != null) intake0.setPower(1.0);
    }

    public static void enableIntakeReverse() {
        if (intake0 != null) intake0.setPower(-1.0);
    }

    public static void disableIntake() {
        if (intake0 != null) intake0.setPower(0.0);
    }

    public static void enablePollenServo() {
        if (servoPollen0 != null) servoPollen0.setPower(1.0);
        if (servoPollen1 != null) servoPollen1.setPower(1.0);
    }

    public static void enablePollenServoReverse() {
        if (servoPollen0 != null) servoPollen0.setPower(-1.0);
        if (servoPollen1 != null) servoPollen1.setPower(-1.0);
    }

    public static void disablePollenServo() {
        if (servoPollen0 != null) servoPollen0.setPower(0.0);
        if (servoPollen1 != null) servoPollen1.setPower(0.0);
    }

    public static void enableFlowerServo() {
        if (flowerServo0 != null) flowerServo0.setPosition(1.0);
        //if (flowerServo1 != null) flowerServo1.setPosition(1.0);
    }

    public static void disableFlowerServo() {
        if (flowerServo0 != null) flowerServo0.setPower(0.62);
        //if (flowerServo1 != null) flowerServo1.setPower(UNKNOWN);
    }

    // Currently Unused
    public void addElement(GamePiece gamePiece) {
        currentInventory.add(gamePiece);
    }

    // Currently Unused
    public void removeElement(GamePiece gamePiece) {
        for (GamePiece currentGamePiece : currentInventory) {
            if (gamePiece.equals(currentGamePiece)) {
                currentInventory.remove(gamePiece);
                return;
            }
        }
    }
}
