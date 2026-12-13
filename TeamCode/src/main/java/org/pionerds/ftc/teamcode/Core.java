package org.pionerds.ftc.teamcode;

import android.content.Context;
import android.content.res.AssetManager;
import android.util.Log;
import android.view.Menu;
import android.webkit.MimeTypeMap;
import com.qualcomm.ftccommon.FtcEventLoop;
import com.qualcomm.robotcore.eventloop.opmode.OpModeManager;
import com.qualcomm.robotcore.eventloop.opmode.OpModeRegistrar;
import com.qualcomm.robotcore.util.WebHandlerManager;
import fi.iki.elonen.NanoHTTPD;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.firstinspires.ftc.ftccommon.external.OnCreate;
import org.firstinspires.ftc.ftccommon.external.OnCreateEventLoop;
import org.firstinspires.ftc.ftccommon.external.OnCreateMenu;
import org.firstinspires.ftc.ftccommon.external.OnDestroy;
import org.firstinspires.ftc.ftccommon.external.WebHandlerRegistrar;
import org.firstinspires.ftc.robotcore.internal.webserver.WebHandler;
import org.firstinspires.ftc.robotcore.internal.webserver.websockets.FtcWebSocket;
import org.firstinspires.ftc.robotcore.internal.webserver.websockets.FtcWebSocketMessage;
import org.firstinspires.ftc.robotcore.internal.webserver.websockets.WebSocketManager;
import org.firstinspires.ftc.robotcore.internal.webserver.websockets.WebSocketNamespaceHandler;
import org.json.JSONException;
import org.json.JSONObject;
import org.pionerds.ftc.teamcode.Autonomous.Autonomous;
import org.pionerds.ftc.teamcode.Autonomous.AutonomousProgram;
import org.pionerds.ftc.teamcode.Coordination.Coordination;
import org.pionerds.ftc.teamcode.Logging.Logger;
import org.pionerds.ftc.teamcode.Orchestration.Globals;
import org.pionerds.ftc.teamcode.Orchestration.Scheduler;
import org.pionerds.ftc.teamcode.Storage.LauncherDevice;
import org.pionerds.ftc.teamcode.Storage.Turret;
import org.pionerds.ftc.teamcode.Storage._Launcher;

public class Core {

    private static final String TAG = "PioCore";
    private static final String ASSET_ROOT = "web";
    private static final String ROUTE_PREFIX = "/dashboard";
    private static final String INDEX_FILE = "index.html";
    private static final String WS_NAMESPACE = "dashboard";

    private static Menu menu;

    private static volatile WebSocketManager webSocketManager;
    private static volatile boolean webSocketRegistered = false;

    @OnCreate
    public static void start(Context context) {
        Log.i(TAG, "Initializing hooks");

        DriveSettings.load(context);

        Scheduler.addTask("log:new:debug", str -> {
            Core.broadcast(
                "log",
                "{ \"type\": \"debug\", \"tag\": \"Core\", \"msg\": " +
                    jsonString(str) +
                    " }"
            );
        });

        Scheduler.addTask("log:new:info", str -> {
            Core.broadcast(
                "log",
                "{ \"type\": \"info\", \"tag\": \"Core\", \"msg\": " +
                    jsonString(str) +
                    " }"
            );
        });

        Scheduler.addTask("log:new:warn", str -> {
            Core.broadcast(
                "log",
                "{ \"type\": \"warn\", \"tag\": \"Core\", \"msg\": " +
                    jsonString(str) +
                    " }"
            );
        });

        Scheduler.addTask("log:new:error", str -> {
            Core.broadcast(
                "log",
                "{ \"type\": \"error\", \"tag\": \"Core\", \"msg\": " +
                    jsonString(str) +
                    " }"
            );
        });

        Scheduler.addTask("coordination:update-position", str -> {
            Core.broadcast(
                "position",
                "{ \"x\": " +
                    jsonNumber(Coordination.x) +
                    ", \"y\": " +
                    jsonNumber(Coordination.y) +
                    ", \"rotation\": " +
                    jsonNumber(Coordination.rotation) +
                    " }"
            );
        });

        final long[] lastLauncherBroadcast = { 0 };

        Scheduler.addTask(str -> {
            long now = System.currentTimeMillis();
            if (now - lastLauncherBroadcast[0] < 100) return;
            lastLauncherBroadcast[0] = now;

            if (Globals.has("turret")) {
                Turret turret = Globals.depend("turret");

                Core.broadcast("turret", turretJson(turret));
                Core.broadcast(
                    "launcher",
                    "{ \"pollen\": " + launcherJson(turret) + " }"
                );
            } else if (Globals.has("launcherPollen")) {
                LauncherDevice pollen = Globals.depend("launcherPollen");

                Core.broadcast(
                    "launcher",
                    "{ \"pollen\": " + launcherJson(pollen) + " }"
                );
            }
        });
    }

    @OnDestroy
    public static void stop(Context context) {
        OpModeController.setManager(null);
    }

    @OnCreateMenu
    public static void populateMenu(Context context, Menu menu) {
        Core.menu = menu;
    }

    @WebHandlerRegistrar
    public static void attachWebServer(
        Context context,
        WebHandlerManager manager
    ) {
        try {
            AssetManager assets = context.getAssets();

            ArrayList<String> files = walkAssets(assets, ASSET_ROOT);

            for (String assetPath : files) {
                String relative = assetPath.substring(ASSET_ROOT.length() + 1);
                String route = ROUTE_PREFIX + "/" + relative;

                manager.register(
                    route,
                    assetHandler(assets, assetPath, guessMimeType(relative))
                );
            }

            manager.register(ROUTE_PREFIX, session ->
                redirect(ROUTE_PREFIX + "/")
            );
            manager.register(
                ROUTE_PREFIX + "/",
                assetHandler(
                    assets,
                    ASSET_ROOT + "/" + INDEX_FILE,
                    guessMimeType(INDEX_FILE)
                )
            );
        } catch (Exception e) {
            Log.e(TAG, "Failed to register dashboard assets", e);
        }

        manager.register(ROUTE_PREFIX + "/api/get-health", session ->
            NanoHTTPD.newFixedLengthResponse("ok")
        );

        manager.register(ROUTE_PREFIX + "/api/opmode", session -> {
            if (session.getMethod() == NanoHTTPD.Method.GET) {
                try {
                    return NanoHTTPD.newFixedLengthResponse(
                        NanoHTTPD.Response.Status.OK,
                        "application/json",
                        OpModeController.status().toString()
                    );
                } catch (JSONException e) {
                    return NanoHTTPD.newFixedLengthResponse(
                        NanoHTTPD.Response.Status.INTERNAL_ERROR,
                        NanoHTTPD.MIME_PLAINTEXT,
                        "Could not read OpMode status: " + e.getMessage()
                    );
                }
            }

            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "GET or POST only"
                );
            }

            Map<String, String> body = new HashMap<>();
            session.parseBody(body);

            try {
                String payload = body.get("postData");
                JSONObject json = new JSONObject(payload == null ? "{}" : payload);
                String action = json.optString("action", "");

                switch (action) {
                    case "init":
                        OpModeController.init(json.optString("name", null));
                        break;
                    case "start":
                        OpModeController.start();
                        break;
                    case "stop":
                        OpModeController.stop();
                        break;
                    default:
                        return NanoHTTPD.newFixedLengthResponse(
                            NanoHTTPD.Response.Status.BAD_REQUEST,
                            NanoHTTPD.MIME_PLAINTEXT,
                            "Unknown OpMode action: " + action
                        );
                }

                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.OK,
                    "application/json",
                    OpModeController.status().toString()
                );
            } catch (OpModeController.ControllerException e) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.CONFLICT,
                    NanoHTTPD.MIME_PLAINTEXT,
                    e.getMessage()
                );
            } catch (JSONException e) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.BAD_REQUEST,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "Invalid OpMode request: " + e.getMessage()
                );
            }
        });

        manager.register(ROUTE_PREFIX + "/api/alliance", session -> {
            if (session.getMethod() == NanoHTTPD.Method.GET) {
                return allianceResponse();
            }

            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "GET or POST only"
                );
            }

            Map<String, String> body = new HashMap<>();
            session.parseBody(body);

            try {
                String payload = body.get("postData");
                JSONObject json = new JSONObject(payload == null ? "{}" : payload);
                String value = json.optString("alliance", "");

                Environment.Parameters.Side side;

                if (value.equals("red")) {
                    side = Environment.Parameters.Side.RED;
                } else if (value.equals("blue")) {
                    side = Environment.Parameters.Side.BLUE;
                } else {
                    return NanoHTTPD.newFixedLengthResponse(
                        NanoHTTPD.Response.Status.BAD_REQUEST,
                        NanoHTTPD.MIME_PLAINTEXT,
                        "Alliance must be \"red\" or \"blue\""
                    );
                }

                // Aiming and the start pose read the alliance; don't swap it mid-run.
                if (
                    side != Environment.Parameters.alliance &&
                    OpModeController.isRunning()
                ) {
                    return NanoHTTPD.newFixedLengthResponse(
                        NanoHTTPD.Response.Status.CONFLICT,
                        NanoHTTPD.MIME_PLAINTEXT,
                        "Stop the running OpMode before switching sides"
                    );
                }

                if (side != Environment.Parameters.alliance) {
                    Environment.Parameters.alliance = side;
                    Logger.log("Alliance set to " + value);
                }

                return allianceResponse();
            } catch (JSONException e) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.BAD_REQUEST,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "Invalid alliance request: " + e.getMessage()
                );
            }
        });

        manager.register(ROUTE_PREFIX + "/api/drive", session -> {
            if (session.getMethod() == NanoHTTPD.Method.GET) {
                return driveResponse();
            }

            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "GET or POST only"
                );
            }

            Map<String, String> body = new HashMap<>();
            session.parseBody(body);

            try {
                String payload = body.get("postData");
                JSONObject json = new JSONObject(payload == null ? "{}" : payload);

                if (!(json.opt("invert") instanceof Boolean)) {
                    return NanoHTTPD.newFixedLengthResponse(
                        NanoHTTPD.Response.Status.BAD_REQUEST,
                        NanoHTTPD.MIME_PLAINTEXT,
                        "\"invert\" must be true or false"
                    );
                }

                boolean invert = json.getBoolean("invert");

                if (invert != DriveSettings.invertDrive()) {
                    DriveSettings.setInvertDrive(invert);
                    Logger.log("Teleop drive inverted: " + invert);
                }

                return driveResponse();
            } catch (JSONException e) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.BAD_REQUEST,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "Invalid drive request: " + e.getMessage()
                );
            } catch (IOException e) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.INTERNAL_ERROR,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "Could not save drive settings: " + e.getMessage()
                );
            }
        });

        manager.register(ROUTE_PREFIX + "/api/set-position", session -> {
            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "POST only"
                );
            }

            // Resetting mid-autonomous would make the robot jump off its planned path.
            if (
                Environment.Parameters.operatingEnvironment ==
                    Environment.Parameters.OperatingEnvironment.AUTO &&
                Scheduler.running
            ) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.CONFLICT,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "Stop the autonomous OpMode before resetting the position"
                );
            }

            Map<String, String> body = new HashMap<>();
            session.parseBody(body);

            try {
                JSONObject json = new JSONObject(body.get("postData"));

                double x = json.getDouble("x");
                double y = json.getDouble("y");
                double rotation = json.has("rotation") &&
                    !json.isNull("rotation")
                    ? json.getDouble("rotation")
                    : Coordination.rotation;

                if (
                    !Double.isFinite(x) ||
                    !Double.isFinite(y) ||
                    !Double.isFinite(rotation) ||
                    x < 0 ||
                    x > Coordination.FIELD_CM ||
                    y < 0 ||
                    y > Coordination.FIELD_CM
                ) {
                    return NanoHTTPD.newFixedLengthResponse(
                        NanoHTTPD.Response.Status.BAD_REQUEST,
                        NanoHTTPD.MIME_PLAINTEXT,
                        "Position is out of range"
                    );
                }

                Coordination.setStart(x, y, rotation);
                Logger.log(
                    String.format(
                        Locale.US,
                        "Position reset to (%.2f, %.2f) cm, heading %.3f rad",
                        x,
                        y,
                        rotation
                    )
                );
                Log.i(
                    TAG,
                    "Position reset to (" +
                        x +
                        ", " +
                        y +
                        ") cm, heading " +
                        rotation
                );

                return NanoHTTPD.newFixedLengthResponse("ok");
            } catch (JSONException e) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.BAD_REQUEST,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "Invalid position: " + e.getMessage()
                );
            }
        });

        manager.register(ROUTE_PREFIX + "/api/launcher", session -> {
            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "POST only"
                );
            }

            if (Globals.has("turret")) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.CONFLICT,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "Launcher is not available"
                );
            }

            Map<String, String> body = new HashMap<>();
            session.parseBody(body);

            try {
                String payload = body.get("postData");
                JSONObject json = new JSONObject(payload == null ? "{}" : payload);

                if (!Globals.has("launcherPollen")) {
                    return NanoHTTPD.newFixedLengthResponse(
                        NanoHTTPD.Response.Status.CONFLICT,
                        NanoHTTPD.MIME_PLAINTEXT,
                        "Launcher is not available"
                    );
                }

                Object device = Globals.depend("launcherPollen");

                if (!(device instanceof _Launcher)) {
                    return NanoHTTPD.newFixedLengthResponse(
                        NanoHTTPD.Response.Status.CONFLICT,
                        NanoHTTPD.MIME_PLAINTEXT,
                        "Launcher is not available"
                    );
                }

                _Launcher launcher = (_Launcher) device;

                if (json.optBoolean("stop", false)) {
                    launcher.disableLauncher();
                } else {
                    double speed = json.getDouble("speed");

                    if (
                        !Double.isFinite(speed) ||
                        speed < 0 ||
                        speed > 3000.0
                    ) {
                        return NanoHTTPD.newFixedLengthResponse(
                            NanoHTTPD.Response.Status.BAD_REQUEST,
                            NanoHTTPD.MIME_PLAINTEXT,
                            "Launcher speed is out of range"
                        );
                    }

                    launcher.enableLauncher(speed);
                }

                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.OK,
                    "application/json",
                    launcherJson(launcher)
                );
            } catch (JSONException e) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.BAD_REQUEST,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "Invalid launcher request: " + e.getMessage()
                );
            }
        });

        manager.register(ROUTE_PREFIX + "/api/turret", session -> {
            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "POST only"
                );
            }

            if (!Globals.has("turret")) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.CONFLICT,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "Turret is not available"
                );
            }

            Turret turret = Globals.depend("turret");

            Map<String, String> body = new HashMap<>();
            session.parseBody(body);

            try {
                String payload = body.get("postData");
                JSONObject json = new JSONObject(payload == null ? "{}" : payload);

                boolean hasStop =
                    json.has("stop") && !json.isNull("stop");
                boolean stop = hasStop && json.getBoolean("stop");
                boolean hasSpeed =
                    json.has("speed") && !json.isNull("speed");
                boolean hasAngle =
                    json.has("angle") && !json.isNull("angle");
                boolean hasSwivelOffset =
                    json.has("swivelOffset") && !json.isNull("swivelOffset");

                if (
                    !hasStop &&
                    !hasSpeed &&
                    !hasAngle &&
                    !hasSwivelOffset
                ) {
                    return NanoHTTPD.newFixedLengthResponse(
                        NanoHTTPD.Response.Status.BAD_REQUEST,
                        NanoHTTPD.MIME_PLAINTEXT,
                        "No turret fields"
                    );
                }

                double speed = 0;
                if (hasSpeed) {
                    speed = json.getDouble("speed");

                    if (
                        !Double.isFinite(speed) ||
                        speed < 0 ||
                        speed > 3000.0
                    ) {
                        return NanoHTTPD.newFixedLengthResponse(
                            NanoHTTPD.Response.Status.BAD_REQUEST,
                            NanoHTTPD.MIME_PLAINTEXT,
                            "Turret speed is out of range"
                        );
                    }
                }

                double angle = 0;
                if (hasAngle) {
                    angle = json.getDouble("angle");

                    if (
                        !Double.isFinite(angle) ||
                        angle < 0.0 ||
                        angle > 1.0
                    ) {
                        return NanoHTTPD.newFixedLengthResponse(
                            NanoHTTPD.Response.Status.BAD_REQUEST,
                            NanoHTTPD.MIME_PLAINTEXT,
                            "Turret angle is out of range"
                        );
                    }
                }

                double swivelOffset = 0;
                if (hasSwivelOffset) {
                    swivelOffset = json.getDouble("swivelOffset");

                    if (
                        !Double.isFinite(swivelOffset) ||
                        swivelOffset < -500 ||
                        swivelOffset > 500
                    ) {
                        return NanoHTTPD.newFixedLengthResponse(
                            NanoHTTPD.Response.Status.BAD_REQUEST,
                            NanoHTTPD.MIME_PLAINTEXT,
                            "Turret swivel offset is out of range"
                        );
                    }
                }

                if (stop) {
                    turret.disableLauncher();
                } else if (hasSpeed) {
                    turret.enableLauncher(speed);
                }

                if (hasAngle) {
                    turret.setHoodPosition(angle);
                }

                if (hasSwivelOffset) {
                    turret.setSwivelOffsetTicks(
                        (int) Math.round(swivelOffset)
                    );
                }

                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.OK,
                    "application/json",
                    turretJson(turret)
                );
            } catch (JSONException e) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.BAD_REQUEST,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "Invalid turret request: " + e.getMessage()
                );
            }
        });

        manager.register(ROUTE_PREFIX + "/api/trigger-init", session -> {
            String menuItems = "";

            for (int i = 0; menu != null && i < menu.size(); i++) {
                menuItems += "," + menu.getItem(i);
            }

            return NanoHTTPD.newFixedLengthResponse("ok");
        });

        manager.register(ROUTE_PREFIX + "/api/autonomous/get-path", session ->
            NanoHTTPD.newFixedLengthResponse(
                NanoHTTPD.Response.Status.OK,
                "application/json",
                Autonomous.getProgram().toJson()
            )
        );

        manager.register(ROUTE_PREFIX + "/api/autonomous/set-path", session -> {
            if (session.getMethod() != NanoHTTPD.Method.POST) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.METHOD_NOT_ALLOWED,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "POST only"
                );
            }

            // Setting a program also resets Coordination's start pose, which would make the
            // robot's position jump mid-match. Only accept new programs between OpModes.
            if (
                Environment.Parameters.operatingEnvironment !=
                    Environment.Parameters.OperatingEnvironment.NONE &&
                Scheduler.running
            ) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.CONFLICT,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "An OpMode is running; stop it before uploading a path"
                );
            }

            Map<String, String> body = new HashMap<>();
            session.parseBody(body);

            try {
                AutonomousProgram program = AutonomousProgram.fromJson(
                    body.get("postData")
                );
                Autonomous.setProgram(program);
                Log.i(
                    TAG,
                    "Autonomous program updated with " +
                        program.steps.size() +
                        " waypoints"
                );

                return NanoHTTPD.newFixedLengthResponse("ok");
            } catch (JSONException e) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.BAD_REQUEST,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "Invalid path: " + e.getMessage()
                );
            }
        });

        WebSocketManager sockets = manager.getWebServer().getWebSocketManager();

        if (sockets != null && !webSocketRegistered) {
            sockets.registerNamespaceHandler(new DashboardSocketHandler());
            webSocketManager = sockets;
            webSocketRegistered = true;
        }
    }

    /**
     * Broadcast a message to every dashboard WebSocket subscribed to {@link #WS_NAMESPACE}.
     *
     * @param type a short message type, e.g. "log"
     * @param payload an optional payload, typically a JSON string
     * @return the number of clients the message was sent to
     */
    public static int broadcast(String type, String payload) {
        WebSocketManager sockets = webSocketManager;
        if (sockets == null) return 0;
        return sockets.broadcastToNamespace(
            WS_NAMESPACE,
            new FtcWebSocketMessage(WS_NAMESPACE, type, payload)
        );
    }

    private static final class DashboardSocketHandler
        extends WebSocketNamespaceHandler
    {

        DashboardSocketHandler() {
            super(WS_NAMESPACE);
        }

        @Override
        public void onSubscribe(FtcWebSocket webSocket) {}

        @Override
        public void onUnsubscribe(FtcWebSocket webSocket) {}

        @Override
        public boolean onMessage(
            FtcWebSocketMessage message,
            FtcWebSocket webSocket
        ) {
            if (super.onMessage(message, webSocket)) return true;

            //            webSocket.send(new FtcWebSocketMessage(WS_NAMESPACE, "echo", message.getPayload()));
            return true;
        }
    }

    private static NanoHTTPD.Response driveResponse() {
        return NanoHTTPD.newFixedLengthResponse(
            NanoHTTPD.Response.Status.OK,
            "application/json",
            "{ \"invert\": " + DriveSettings.invertDrive() + " }"
        );
    }

    private static NanoHTTPD.Response allianceResponse() {
        return NanoHTTPD.newFixedLengthResponse(
            NanoHTTPD.Response.Status.OK,
            "application/json",
            "{ \"alliance\": \"" + OpModeController.allianceName() + "\" }"
        );
    }

    private static String jsonString(Object value) {
        String str = String.valueOf(value);
        StringBuilder out = new StringBuilder(str.length() + 2).append('"');

        for (int i = 0; i < str.length(); i++) {
            char c = str.charAt(i);

            switch (c) {
                case '"':
                    out.append("\\\"");
                    break;
                case '\\':
                    out.append("\\\\");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                default:
                    if (c < 0x20) out.append(
                        String.format(Locale.US, "\\u%04x", (int) c)
                    );
                    else out.append(c);
            }
        }

        return out.append('"').toString();
    }

    private static String jsonNumber(double value) {
        return Double.isFinite(value) ? Double.toString(value) : "null";
    }

    private static String launcherJson(LauncherDevice launcher) {
        return (
            "{ \"target\": " +
            jsonNumber(launcher.getLaunchVelocity()) +
            ", \"velocity\": " +
            jsonNumber(launcher.getMeasuredVelocity()) +
            ", \"enabled\": " +
            launcher.isEnabled() +
            " }"
        );
    }

    private static String turretJson(Turret turret) {
        return (
            "{ \"target\": " +
            jsonNumber(turret.getLaunchVelocity()) +
            ", \"velocity\": " +
            jsonNumber(turret.getMeasuredVelocity()) +
            ", \"enabled\": " +
            turret.isEnabled() +
            ", \"angle\": " +
            jsonNumber(turret.getHoodPosition()) +
            ", \"swivelOffset\": " +
            jsonNumber(turret.getSwivelOffsetTicks()) +
            ", \"swivelPosition\": " +
            jsonNumber(turret.getSwivelPositionTicks()) +
            " }"
        );
    }

    private static WebHandler assetHandler(
        AssetManager assets,
        String assetPath,
        String mimeType
    ) {
        return session -> {
            try {
                InputStream stream = assets.open(assetPath);
                return NanoHTTPD.newChunkedResponse(
                    NanoHTTPD.Response.Status.OK,
                    mimeType,
                    stream
                );
            } catch (IOException e) {
                return NanoHTTPD.newFixedLengthResponse(
                    NanoHTTPD.Response.Status.NOT_FOUND,
                    NanoHTTPD.MIME_PLAINTEXT,
                    "Not Found"
                );
            }
        };
    }

    private static NanoHTTPD.Response redirect(String location) {
        NanoHTTPD.Response response = NanoHTTPD.newFixedLengthResponse(
            NanoHTTPD.Response.Status.REDIRECT,
            NanoHTTPD.MIME_PLAINTEXT,
            ""
        );
        response.addHeader("Location", location);
        return response;
    }

    private static ArrayList<String> walkAssets(
        AssetManager assets,
        String path
    ) throws IOException {
        ArrayList<String> output = new ArrayList<>();
        walkAssets(assets, path, output);
        return output;
    }

    private static void walkAssets(
        AssetManager assets,
        String path,
        ArrayList<String> output
    ) throws IOException {
        String[] children = assets.list(path);

        if (children == null || children.length == 0) {
            output.add(path);
            return;
        }

        for (String child : children) {
            walkAssets(assets, path + "/" + child, output);
        }
    }

    private static String guessMimeType(String name) {
        int dot = name.lastIndexOf('.');
        if (dot >= 0) {
            String extension = name.substring(dot + 1).toLowerCase(Locale.US);

            if (extension.equals("js")) return "text/javascript";

            String mimeType =
                MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension);
            if (mimeType != null) return mimeType;
        }
        return "application/octet-stream";
    }

    @OnCreateEventLoop
    public static void attachEventLoop(
        Context context,
        FtcEventLoop eventLoop
    ) {
        OpModeController.setManager(eventLoop.getOpModeManager());
    }

    @OpModeRegistrar
    public static void registerOpMode(OpModeManager manager) {}
}
