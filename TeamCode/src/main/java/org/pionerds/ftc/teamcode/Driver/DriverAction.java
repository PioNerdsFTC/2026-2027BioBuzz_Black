package org.pionerds.ftc.teamcode.Driver;

public enum DriverAction {
    ENABLE_AIMBOT,
    DISABLE_AIMBOT,
    TOGGLE_INTAKE,
    TOGGLE_FLOWER,
    TRIGGER_POLLEN_LAUNCHER,
    TOGGLE_LAUNCHER,
    INCREASE_POLLEN_SPEED,
    DECREASE_POLLEN_SPEED,
    TURN_LEFT,
    TRIGGER_INTAKE,
    TRIGGER_EJECTION_INTAKE,
    TRANSFER_UP,
    TRANSFER_DOWN,
    LID_DOWN,
    LID_UP,
    TRIGGER_RESET,
    TURN_RIGHT,
    ORIENT_TO_TARGET;

    public String toString() {
        return this.name().toLowerCase().replace('_', '-');
    }
}
