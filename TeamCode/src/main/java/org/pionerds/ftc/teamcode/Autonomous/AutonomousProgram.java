package org.pionerds.ftc.teamcode.Autonomous;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.pionerds.ftc.teamcode.Coordination.Coordination;

/**
 * An autonomous routine built in the dashboard: a starting position, actions to run before moving,
 * and an ordered list of waypoints, each with actions that run once the robot reaches it.
 * All positions are in centimetres; headings are in radians. Immutable, so it is safe to share
 * across threads.
 */
public class AutonomousProgram {
    public static final double MAX_DURATION_MS = 30000;
    public static final int MAX_SHOTS = 8;
    /** Upper bound for a SHOOT launcher speed, in the units Launcher.enableLauncher(speed) takes. */
    public static final double MAX_SHOOT_SPEED = 30000;

    /** Largest waypoint tolerance in centimetres. */
    private static final double MAX_TOLERANCE_CM = Coordination.FIELD_CM / 2;
    /** Size of one legacy 0-100 Coordination unit, used to migrate saved programs. */
    private static final double LEGACY_UNIT_CM = Coordination.FIELD_CM / 100;

    public static final AutonomousProgram EMPTY =
            new AutonomousProgram(null, null, Collections.emptyList(), Collections.emptyList());

    /**
     * What the robot should do, not how: Autonomous turns these into motor and servo commands,
     * including launcher spin-up and feed timing.
     */
    public static class Action {
        public enum Type {
            SHOOT,
            AIMBOT,
            INTAKE,
            WAIT,
            FLOWER_ON,
            FLOWER_OFF
        }

        public final Type type;

        /** SHOOT and AIMBOT: "pollen". */
        public final String piece;

        /** SHOOT and AIMBOT: how many pieces to launch. */
        public final int count;

        /**
         * SHOOT: launcher wheel speed, 0 for the launcher's default. AIMBOT: launcher motor power,
         * 0-1 (no angle control; the robot aims). INTAKE and WAIT: duration in ms.
         */
        public final double value;

        Action(Type type, String piece, int count, double value) {
            this.type = type;
            this.piece = piece;
            this.count = count;
            this.value = value;
        }
    }

    /**
     * Control points of the cubic Bézier curve a leg follows, in centimetres. The curve runs from
     * the previous waypoint (or the start) to the waypoint that owns it: (x1, y1) pulls the path
     * away from where the leg begins and (x2, y2) pulls it toward where the leg ends.
     */
    public static class Curve {
        public final double x1;
        public final double y1;
        public final double x2;
        public final double y2;

        public Curve(double x1, double y1, double x2, double y2) {
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
        }
    }

    public static class Step {
        public final double x;
        public final double y;
        public final double tolerance;

        /** Target heading in radians, or null to keep the current heading. */
        public final Double rotation;

        /** Run the intake while driving to this waypoint. */
        public final boolean intake;
        public final List<Action> actions;

        /** How to get here from the previous waypoint, or null to drive in a straight line. */
        public final Curve curve;

        public Step(double x, double y, double tolerance, Double rotation, boolean intake, List<Action> actions) {
            this(x, y, tolerance, rotation, intake, actions, null);
        }

        public Step(double x, double y, double tolerance, Double rotation, boolean intake, List<Action> actions, Curve curve) {
            this.x = x;
            this.y = y;
            this.tolerance = tolerance;
            this.rotation = rotation;
            this.intake = intake;
            this.actions = Collections.unmodifiableList(new ArrayList<>(actions));
            this.curve = curve;
        }
    }

    /** {x, y}, or null to keep Coordination's default starting position. */
    public final double[] start;

    /** Target heading in radians, or null to use the gyro's reset heading. */
    public final Double startRotation;

    public final List<Action> startActions;
    public final List<Step> steps;

    AutonomousProgram(double[] start, Double startRotation, List<Action> startActions, List<Step> steps) {
        this.start = start == null ? null : start.clone();
        this.startRotation = startRotation;
        this.startActions = Collections.unmodifiableList(new ArrayList<>(startActions));
        this.steps = Collections.unmodifiableList(new ArrayList<>(steps));
    }

    public static AutonomousProgram fromJson(String body) throws JSONException {
        if (body == null) throw new JSONException("Missing request body");

        JSONObject json = new JSONObject(body);

        // Programs saved before the switch to centimetres have no units; scale their coordinates.
        double scale = "cm".equals(json.optString("units"))
                ? 1.0
                : LEGACY_UNIT_CM;

        double[] start = null;
        Double startRotation = null;
        if (json.has("start") && !json.isNull("start")) {
            JSONObject point = json.getJSONObject("start");
            start = new double[] {
                    coordinate(point, "x", "start", scale),
                    coordinate(point, "y", "start", scale) };

            if (point.has("rotation") && !point.isNull("rotation")) {
                startRotation = rotation(point, "start");
            }
        }

        List<Action> startActions = parseActions(json.optJSONArray("startActions"), "start");

        JSONArray waypoints = json.getJSONArray("waypoints");
        ArrayList<Step> steps = new ArrayList<>();

        for (int i = 0; i < waypoints.length(); i++) {
            JSONObject point = waypoints.getJSONObject(i);
            String where = "waypoint " + (i + 1);

            double tolerance = point.getDouble("tolerance") * scale;
            if (!(tolerance > 0 && tolerance <= MAX_TOLERANCE_CM)) {
                throw new JSONException(where + " tolerance is out of range");
            }

            Double rotation = point.has("rotation") && !point.isNull("rotation")
                    ? rotation(point, where)
                    : null;

            steps.add(new Step(
                    coordinate(point, "x", where, scale),
                    coordinate(point, "y", where, scale),
                    tolerance,
                    rotation,
                    point.optBoolean("intake", false),
                    parseActions(point.optJSONArray("actions"), where),
                    parseCurve(point, where, scale)
            ));
        }

        return new AutonomousProgram(start, startRotation, startActions, steps);
    }

    public String toJson() {
        try {
            JSONObject json = new JSONObject();
            json.put("units", "cm");

            if (start != null) {
                JSONObject startJson = new JSONObject().put("x", start[0]).put("y", start[1]);
                if (startRotation != null) startJson.put("rotation", startRotation);

                json.put("start", startJson);
            } else {
                json.put("start", JSONObject.NULL);
            }

            json.put("startActions", actionsToJson(startActions));

            JSONArray waypoints = new JSONArray();
            for (Step step : steps) {
                JSONObject waypoint = new JSONObject()
                        .put("x", step.x)
                        .put("y", step.y)
                        .put("tolerance", step.tolerance)
                        .put("intake", step.intake)
                        .put("actions", actionsToJson(step.actions));

                if (step.rotation != null) waypoint.put("rotation", step.rotation);

                if (step.curve != null) {
                    waypoint.put("curve", new JSONObject()
                            .put("x1", step.curve.x1)
                            .put("y1", step.curve.y1)
                            .put("x2", step.curve.x2)
                            .put("y2", step.curve.y2));
                }

                waypoints.put(waypoint);
            }

            return json.put("waypoints", waypoints).toString();
        } catch (JSONException e) {
            // Only thrown for non-finite numbers, which fromJson never accepts
            throw new IllegalStateException(e);
        }
    }

    private static double coordinate(JSONObject point, String key, String where, double scale) throws JSONException {
        double value = point.getDouble(key);
        double max = Coordination.FIELD_CM / scale;
        if (!(value >= 0 && value <= max)) throw new JSONException(where + " " + key + " is out of range");
        return value * scale;
    }

    /** The waypoint's optional "curve" object, or null for a straight leg. */
    private static Curve parseCurve(JSONObject point, String where, double scale) throws JSONException {
        if (!point.has("curve") || point.isNull("curve")) return null;

        JSONObject curve = point.getJSONObject("curve");
        String curveWhere = where + " curve";

        return new Curve(
                coordinate(curve, "x1", curveWhere, scale),
                coordinate(curve, "y1", curveWhere, scale),
                coordinate(curve, "x2", curveWhere, scale),
                coordinate(curve, "y2", curveWhere, scale)
        );
    }

    private static double rotation(JSONObject point, String where) throws JSONException {
        double value = point.getDouble("rotation");
        if (!Double.isFinite(value)) throw new JSONException(where + " rotation is not finite");
        return value;
    }

    private static List<Action> parseActions(JSONArray array, String where) throws JSONException {
        ArrayList<Action> actions = new ArrayList<>();
        if (array == null) return actions;

        for (int i = 0; i < array.length(); i++) {
            JSONObject action = array.getJSONObject(i);
            String type = action.getString("type");

            switch (type) {
                case "shoot": {
                    String piece = action.getString("piece");
                    // Legacy saved programs may contain "nectar" actions; ignore them.
                    if (piece.equals("nectar")) {
                        continue;
                    }
                    if (!piece.equals("pollen")) {
                        throw new JSONException(where + " has an unknown game piece '" + piece + "'");
                    }

                    int count = action.getInt("count");
                    if (count < 1 || count > MAX_SHOTS) throw new JSONException(where + " shot count is out of range");

                    double speed = action.getDouble("speed");
                    if (!(speed >= 0 && speed <= MAX_SHOOT_SPEED)) throw new JSONException(where + " launcher speed is out of range");

                    actions.add(new Action(Action.Type.SHOOT, piece, count, speed));
                    break;
                }
                case "aimbot": {
                    String piece = action.getString("piece");
                    // Legacy saved programs may contain "nectar" actions; ignore them.
                    if (piece.equals("nectar")) {
                        continue;
                    }
                    if (!piece.equals("pollen")) {
                        throw new JSONException(where + " has an unknown game piece '" + piece + "'");
                    }

                    int count = action.getInt("count");
                    if (count < 1 || count > MAX_SHOTS) throw new JSONException(where + " shot count is out of range");

                    double power = action.getDouble("power");
                    if (!(power >= 0 && power <= 1)) throw new JSONException(where + " launcher power is out of range");

                    actions.add(new Action(Action.Type.AIMBOT, piece, count, power));
                    break;
                }
                case "intake":
                    actions.add(new Action(Action.Type.INTAKE, null, 0, duration(action, where)));
                    break;
                case "wait":
                    actions.add(new Action(Action.Type.WAIT, null, 0, duration(action, where)));
                    break;
                case "flower_on":
                    actions.add(new Action(Action.Type.FLOWER_ON, null, 0, 0));
                    break;
                case "flower_off":
                    actions.add(new Action(Action.Type.FLOWER_OFF, null, 0, 0));
                    break;
                default:
                    throw new JSONException(where + " has an unknown action '" + type + "'");
            }
        }

        return actions;
    }

    private static double duration(JSONObject action, String where) throws JSONException {
        double duration = action.getDouble("duration");
        if (!(duration >= 0 && duration <= MAX_DURATION_MS)) throw new JSONException(where + " duration is out of range");
        return duration;
    }

    private static JSONArray actionsToJson(List<Action> actions) throws JSONException {
        JSONArray array = new JSONArray();

        for (Action action : actions) {
            JSONObject json = new JSONObject();

            switch (action.type) {
                case SHOOT:
                    json.put("type", "shoot").put("piece", action.piece).put("count", action.count).put("speed", action.value);
                    break;
                case AIMBOT:
                    json.put("type", "aimbot").put("piece", action.piece).put("count", action.count).put("power", action.value);
                    break;
                case INTAKE:
                    json.put("type", "intake").put("duration", action.value);
                    break;
                case WAIT:
                    json.put("type", "wait").put("duration", action.value);
                    break;
                case FLOWER_ON:
                    json.put("type", "flower_on");
                    break;
                case FLOWER_OFF:
                    json.put("type", "flower_off");
                    break;
            }

            array.put(json);
        }

        return array;
    }
}
