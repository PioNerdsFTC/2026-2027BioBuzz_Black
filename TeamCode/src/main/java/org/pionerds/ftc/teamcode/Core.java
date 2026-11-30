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
import org.pionerds.ftc.teamcode.Orchestration.Scheduler;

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
    }

    @OnDestroy
    public static void stop(Context context) {}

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
    ) {}

    @OpModeRegistrar
    public static void registerOpMode(OpModeManager manager) {}
}
