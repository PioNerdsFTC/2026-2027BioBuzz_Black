package org.pionerds.ftc.teamcode.Storage;

public interface LauncherDevice {
    void enableLauncher();

    void enableLauncher(double speed);

    void enableLauncherPower(double power);

    void disableLauncher();

    boolean isEnabled();

    double getLaunchVelocity();

    double getMeasuredVelocity();
}
