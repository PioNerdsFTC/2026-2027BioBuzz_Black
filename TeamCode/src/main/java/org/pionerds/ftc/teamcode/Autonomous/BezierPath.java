package org.pionerds.ftc.teamcode.Autonomous;

/**
 * A cubic Bézier curve in field centimetres, sampled into a polyline so the robot can ask
 * "how far along the curve am I?" and "where is the point N cm ahead?" in true arc length.
 * Immutable.
 *
 * <p>Arc length (centimetres from the start of the curve) is the only coordinate the follower
 * deals in: the Bézier parameter t is not uniform in distance, so it is never exposed.
 */
public final class BezierPath {

    /** Aim for one sample about this far apart along the curve. */
    private static final double SAMPLE_SPACING_CM = 1.0;
    private static final int MIN_SEGMENTS = 16;
    private static final int MAX_SEGMENTS = 1024;

    /** Sample points. Sample i sits {@code arc[i]} cm along the curve; the first is the start. */
    private final double[] xs;
    private final double[] ys;
    private final double[] arc;

    /**
     * A curve from (x0, y0) to (x3, y3) bent toward the control points (x1, y1) and (x2, y2).
     * With both control points on the straight line between the ends it is that straight line.
     *
     * @throws IllegalArgumentException if any coordinate is not finite
     */
    public BezierPath(
        double x0, double y0,
        double x1, double y1,
        double x2, double y2,
        double x3, double y3
    ) {
        if (!(Double.isFinite(x0) && Double.isFinite(y0) &&
              Double.isFinite(x1) && Double.isFinite(y1) &&
              Double.isFinite(x2) && Double.isFinite(y2) &&
              Double.isFinite(x3) && Double.isFinite(y3))) {
            throw new IllegalArgumentException("Bezier coordinates must be finite");
        }

        // The control polygon is never shorter than the curve, so it bounds how many samples are
        // needed to keep them roughly SAMPLE_SPACING_CM apart.
        double polygon = Math.hypot(x1 - x0, y1 - y0) +
            Math.hypot(x2 - x1, y2 - y1) +
            Math.hypot(x3 - x2, y3 - y2);
        int segments = (int) Math.min(
            MAX_SEGMENTS,
            Math.max(MIN_SEGMENTS, Math.ceil(polygon / SAMPLE_SPACING_CM))
        );

        xs = new double[segments + 1];
        ys = new double[segments + 1];
        arc = new double[segments + 1];

        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            double u = 1 - t;

            double b0 = u * u * u;
            double b1 = 3 * u * u * t;
            double b2 = 3 * u * t * t;
            double b3 = t * t * t;

            xs[i] = b0 * x0 + b1 * x1 + b2 * x2 + b3 * x3;
            ys[i] = b0 * y0 + b1 * y1 + b2 * y2 + b3 * y3;
        }

        // Land the ends exactly: the floating point sum above can be off by an ulp
        xs[0] = x0;
        ys[0] = y0;
        xs[segments] = x3;
        ys[segments] = y3;

        for (int i = 1; i <= segments; i++) {
            arc[i] = arc[i - 1] + Math.hypot(xs[i] - xs[i - 1], ys[i] - ys[i - 1]);
        }
    }

    /** Total length of the curve in centimetres. */
    public double length() {
        return arc[arc.length - 1];
    }

    public double startX() {
        return xs[0];
    }

    public double startY() {
        return ys[0];
    }

    public double endX() {
        return xs[xs.length - 1];
    }

    public double endY() {
        return ys[ys.length - 1];
    }

    /**
     * The point {@code s} cm along the curve.
     *
     * @param s arc length from the start, clamped to [0, length()]
     * @return {x, y}
     */
    public double[] pointAt(double s) {
        if (!(s > 0)) return new double[] { xs[0], ys[0] };
        if (s >= length()) return new double[] { endX(), endY() };

        int i = segmentAt(s);
        double span = arc[i + 1] - arc[i];
        double f = span > 0 ? (s - arc[i]) / span : 0;

        return new double[] {
            xs[i] + f * (xs[i + 1] - xs[i]),
            ys[i] + f * (ys[i + 1] - ys[i]),
        };
    }

    /**
     * How far along the curve the point nearest (x, y) is, looking only at the stretch from
     * {@code fromS} to {@code toS}. Restricting the search keeps a curve that doubles back near
     * itself from snatching the robot onto the wrong part of the path.
     *
     * @return arc length of the nearest point, in [fromS, toS] clamped to the curve
     */
    public double project(double x, double y, double fromS, double toS) {
        double from = Math.min(Math.max(fromS, 0), length());
        double to = Math.min(Math.max(toS, from), length());

        int first = segmentAt(from);
        int last = segmentAt(to);

        double bestS = from;
        double bestDistSq = Double.POSITIVE_INFINITY;

        for (int i = first; i <= last; i++) {
            double ax = xs[i];
            double ay = ys[i];
            double dx = xs[i + 1] - ax;
            double dy = ys[i + 1] - ay;
            double lenSq = dx * dx + dy * dy;

            double f = lenSq > 0 ? ((x - ax) * dx + (y - ay) * dy) / lenSq : 0;
            f = Math.min(Math.max(f, 0), 1);

            double px = ax + f * dx;
            double py = ay + f * dy;
            double distSq = (x - px) * (x - px) + (y - py) * (y - py);

            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                bestS = arc[i] + f * (arc[i + 1] - arc[i]);
            }
        }

        return Math.min(Math.max(bestS, from), to);
    }

    /** Index of the segment containing arc length {@code s}; the last segment for the very end. */
    private int segmentAt(double s) {
        int lo = 0;
        int hi = arc.length - 2;

        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (arc[mid] <= s) lo = mid;
            else hi = mid - 1;
        }

        return lo;
    }
}
