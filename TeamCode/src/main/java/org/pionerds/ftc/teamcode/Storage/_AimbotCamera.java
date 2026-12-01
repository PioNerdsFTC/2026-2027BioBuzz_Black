package org.pionerds.ftc.teamcode.Storage;

public class _AimbotCamera {

    private static final double g = 9.80665;
    private static final double flywheelRadius = 0.051;
    private static final double ticksPerRotation = 28.0 * (1.0/1.0);


    public static double getAngularVelocity(
            double xi,
            double xf,
            double yi,
            double yf,
            double θ
    ){
        double r = flywheelRadius;

        double Δx = xf-xi;
        double Δy = yf-yi;

        double cosθ = Math.cos(θ);
        double tanθ = Math.tan(θ);

        double coefficient = (Δx / cosθ);


        // Inside Sqrt() ======

        double numerator = g;
        double denominator = 2 * ( Δx * tanθ - Δy );


        if (Δx <= 0 || Math.abs(cosθ) < 1e-9 || denominator <= 0) {
            throw new IllegalArgumentException(
                    "Aimbot: target out of range at this angle (Δx=" + Δx +
                            ", Δy=" + Δy + ", denom=" + denominator + ")"
            );
        }


        double fraction = numerator / denominator;

        // ====================

        double sqrt = Math.sqrt(fraction);

        double v = coefficient * sqrt;



        // Divide by radius of flywheel to set ω_{LaunchMotor}
        double ω = v / r;

        // Calculate ticks/second for encoders
        double γ = ω * (ticksPerRotation) / (2 * Math.PI);



        // Return gamma (γ)
        return γ;
    }







    public static double getCalculatedAngle(
        double xi,
        double xf,
        double yf,
        double v
    ) {
        double[] experimentalAngles = calculateLaunchAnglesTheoretical(
            xi,
            xf,
            yf,
            v
        );

        // Both angles hit the target, averaging them does not. Use the flatter (faster) shot.
        double minAngle = experimentalAngles[0];

        return empericalCorrectionForAngle(minAngle);
    }

    private static double empericalCorrectionForAngle(double angle) {
        return angle + 0.00;
    }

    public static double[] calculateLaunchAnglesTheoretical(
        double xi,
        double xf,
        double yf,
        double v
    ) {
        double Δx = xf - xi;
        double Δy = yf;

        if (Δx == 0) {
            throw new IllegalArgumentException(
                "Target must not be directly above the launcher!"
            );
        }

        double ΔxSq = Δx * Δx;
        double vv = v * v;
        double vvvv = vv * vv;

        // Discriminant / inner term under the square root: v^4 - g * (g * dx^2 + 2 * dy * v^2)
        double innerSqrt = vvvv - g * (g * ΔxSq + 2 * Δy * vv);

        if (innerSqrt < 0) {
            throw new IllegalArgumentException(
                "Target is out of range for the given launch velocity!"
            );
        }

        double sqrtTerm = Math.sqrt(innerSqrt);
        double denominator = g * Δx;

        // min angle
        double tanMin = (vv - sqrtTerm) / denominator;

        // max angle
        double tanMax = (vv + sqrtTerm) / denominator;

        double thetaMinRad = Math.atan(tanMin);
        double thetaMaxRad = Math.atan(tanMax);

        return new double[] { thetaMinRad, thetaMaxRad };
    }
}
