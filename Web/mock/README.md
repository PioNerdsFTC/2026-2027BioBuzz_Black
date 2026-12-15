# Dashboard mock server

A small Bun/TypeScript server that mimics the FTC Robot Controller dashboard
backend defined in [`TeamCode/Core.java`](../../TeamCode/src/main/java/org/pionerds/ftc/teamcode/Core.java).

| Service   | Default URL             | Purpose                                     |
| --------- | ----------------------- | ------------------------------------------- |
| HTTP      | `http://localhost:8080` | Dashboard assets, health, mock controls     |
| WebSocket | `ws://localhost:8081`   | `log`, `position` and `launcher` broadcasts |

## Usage

Development with the normal Vite dev server (recommended):

```sh
bun run mock
bun run dev
```

Vite proxies `/dashboard/*` to the mock HTTP server, and the dashboard connects
to the mock WebSocket on port 8081 automatically. You do not need to build the
app or use the mock server to serve the dev environment.

Run the mock on its own (serves the production build):

```sh
bun run build
bun run mock
```

Then open <http://localhost:8080/dashboard/>.

Use `bun run mock:watch` to restart the server when it changes.

## Endpoints

| Method | Path                                 | Description                                                                           |
| ------ | ------------------------------------ | ------------------------------------------------------------------------------------- |
| `GET`  | `/dashboard/api/get-health`          | Returns `ok` (200) or `unhealthy` (503).                                              |
| `GET`  | `/dashboard/api/opmode`              | Lists OpModes with the active one and its state.                                      |
| `POST` | `/dashboard/api/opmode`              | Body `{ "action": "init", "name": "Tele" }`, `start` or `stop`.                       |
| `GET`  | `/dashboard/api/alliance`            | The robot's side, `{ "alliance": "red" }`; also in the OpMode status.                 |
| `POST` | `/dashboard/api/alliance`            | Body `{ "alliance": "blue" }`. 409 while an OpMode is running.                        |
| `GET`  | `/dashboard/api/trigger-init`        | Returns `ok`, matching the robot controller.                                          |
| `GET`  | `/dashboard/api/autonomous/get-path` | Returns the uploaded autonomous program as JSON.                                      |
| `POST` | `/dashboard/api/autonomous/set-path` | Body is an autonomous program (see below).                                            |
| `POST` | `/dashboard/api/set-position`        | Body `{ "x": 120.5, "y": 200, "rotation": 1.57 }` (cm).                               |
| `POST` | `/dashboard/api/launcher`            | Body `{ "piece": "pollen", "speed": 1020 }` or `{ "piece": "pollen", "stop": true }`. |
| `POST` | `/dashboard/api/mock/health`         | Body `{ "healthy": false }` to simulate an outage.                                    |
| `POST` | `/dashboard/api/mock/log`            | Body `{ "type": "warn", "tag": "Test", "msg": "…" }`.                                 |
| `POST` | `/dashboard/api/mock/position`       | Body `{ "x": 182.88, "y": 182.88, "rotation": 1.57 }`.                                |

The robot position otherwise follows a looping path, and log messages are emitted
every few seconds.

Launcher telemetry is broadcast every 100 ms. The mock ramps the flywheel toward
the requested speed so the dashboard's speed readout behaves like the robot's:

```json
{
	"pollen": { "target": 1020, "velocity": 997.4, "enabled": true },
	"nectar": { "target": 0, "velocity": 0, "enabled": false }
}
```

`POST /dashboard/api/launcher` sets `target`/`enabled`; `{ "stop": true }` disables
that launcher.

An autonomous program, as stored by `AutonomousProgram.java` (positions in
centimetres on a 365.75 cm square field, headings in radians):

```json
{
	"units": "cm",
	"start": { "x": 22.86, "y": 334.66, "rotation": 0 },
	"startActions": [{ "type": "shoot", "piece": "pollen", "count": 1, "speed": 0 }],
	"waypoints": [
		{
			"x": 109.73,
			"y": 219.45,
			"tolerance": 7.32,
			"rotation": 1.57,
			"curve": { "x1": 60, "y1": 300, "x2": 90, "y2": 240 },
			"intake": true,
			"actions": [
				{ "type": "intake", "duration": 1000 },
				{ "type": "wait", "duration": 1000 },
				{ "type": "shoot", "piece": "pollen", "count": 3, "speed": 18000 }
			]
		}
	]
}
```

Action types: `shoot` (`piece`: `pollen`; `count` 1–8;
launcher `speed` 0–30000, 0 for the launcher's default), `aimbot` (`piece`:
`pollen`; `count` 1–8; launcher `power` 0–1, no angle), `intake`
(`duration` ms) and `wait` (`duration` ms, at most 30000). The start and each
waypoint may also have an optional `rotation` heading in radians; omit it to
keep the current heading. A waypoint may also have a `curve`: the two control
points (`x1`, `y1`, `x2`, `y2`, in centimetres on the field) of the cubic Bézier
the robot drives from the previous waypoint (or the start) to that waypoint
instead of a straight line; omit it for a straight leg. Programs without a `units` field are treated as
legacy 0–100 Coordination units and migrated.

## WebSocket protocol

The dashboard sends:

```json
{ "namespace": "system", "type": "subscribeToNamespace", "payload": "dashboard" }
```

The mock then broadcasts FTC-style messages:

```json
{ "namespace": "dashboard", "type": "log", "payload": "{\"type\":\"info\",\"tag\":\"Core\",\"msg\":\"…\"}" }
{ "namespace": "dashboard", "type": "position", "payload": "{\"x\":182.88,\"y\":182.88,\"rotation\":1.57}" }
```

Payloads are JSON strings, matching `FtcWebSocketMessage` on the robot.

## Configuration

| Variable          | Default | Description                                |
| ----------------- | ------- | ------------------------------------------ |
| `MOCK_HTTP_PORT`  | `8080`  | HTTP port.                                 |
| `MOCK_WS_PORT`    | `8081`  | WebSocket port (must match the frontend).  |
| `MOCK_STATIC_DIR` | `build` | Directory served at `/dashboard/`.         |
| `MOCK_UNHEALTHY`  | unset   | Set to `1` to start with an unhealthy API. |
