import { untrack } from 'svelte';
import { CENTER, type Piece, type Pose } from './autonomous';

export const LOG_LEVELS = ['debug', 'info', 'warn', 'error'] as const;
export type LogLevel = (typeof LOG_LEVELS)[number];

export type LogEntry = { id: number; time: number; level: LogLevel; tag: string; message: string };

/** Flywheel telemetry for one launcher, broadcast by `Core.java`. */
export type LauncherTelemetry = {
	target: number;
	velocity: number;
	enabled: boolean;
};

export type LauncherPiece = Piece;

/** Flywheel and swivel telemetry for the turret, broadcast by `Core.java`. */
export type TurretTelemetry = {
	target: number;
	velocity: number;
	enabled: boolean;
	angle: number;
	swivelOffset: number;
	swivelPosition: number;
};

function telemetry(value: unknown): LauncherTelemetry {
	const item = value as Record<string, unknown> | null | undefined;
	const number = (key: string) =>
		typeof item?.[key] === 'number' && Number.isFinite(item[key]) ? item[key] : 0;

	return {
		target: number('target'),
		velocity: number('velocity'),
		enabled: item?.enabled === true
	};
}

function turretTelemetry(value: unknown): TurretTelemetry {
	const item = value as Record<string, unknown> | null | undefined;
	const number = (key: string) =>
		typeof item?.[key] === 'number' && Number.isFinite(item[key]) ? item[key] : 0;

	return {
		target: number('target'),
		velocity: number('velocity'),
		enabled: item?.enabled === true,
		angle: number('angle'),
		swivelOffset: number('swivelOffset'),
		swivelPosition: number('swivelPosition')
	};
}

/** `connecting` until the first health check answers. */
export type Health = 'connecting' | 'healthy' | 'unhealthy' | 'offline';

const MAX_LOGS = 500;
const HEALTH_INTERVAL_MS = 1000;
const HEALTH_TIMEOUT_MS = 2000;
const RECONNECT_MS = 1000;

/** Health and telemetry from the robot controller's dashboard server (see `Core.java`). */
class RobotConnection {
	health = $state<Health>('connecting');
	/** Whether the telemetry WebSocket is open. */
	streaming = $state(false);
	pose = $state<Pose>({ x: CENTER, y: CENTER, rotation: 0 });
	/** Live flywheel telemetry for the pollen launcher; zero until the robot reports. */
	launcher = $state<Record<LauncherPiece, LauncherTelemetry>>({
		pollen: { target: 0, velocity: 0, enabled: false }
	});
	/** Live flywheel and swivel telemetry for the turret; zero until the robot reports. */
	turret = $state<TurretTelemetry>({
		target: 0,
		velocity: 0,
		enabled: false,
		angle: 0.5,
		swivelOffset: 0,
		swivelPosition: 0
	});
	/** False until a valid position arrives, and while Coordination reports no position (-1). */
	hasPose = $state(false);
	/** True once a launcher telemetry message has arrived. */
	hasLauncherTelemetry = $state(false);
	/** True once a turret telemetry message has arrived. */
	hasTurretTelemetry = $state(false);
	logs = $state<LogEntry[]>([]);

	#nextLogId = 0;

	/** Starts health polling and telemetry; returns a function that stops both. Usable as an attachment. */
	connect = () =>
		untrack(() => {
			let stopped = false;
			let socket: WebSocket | undefined;
			let healthTimer: ReturnType<typeof setTimeout>;
			let reconnectTimer: ReturnType<typeof setTimeout>;

			const poll = async () => {
				try {
					const response = await fetch('/dashboard/api/get-health', {
						cache: 'no-store',
						signal: AbortSignal.timeout(HEALTH_TIMEOUT_MS)
					});
					// 503 is the server reporting itself unhealthy; anything else (e.g. a dev proxy's 502)
					// means it could not be reached
					this.health = response.ok ? 'healthy' : response.status === 503 ? 'unhealthy' : 'offline';
				} catch {
					// fetch rejects (rather than returning a failed response) when the robot is unreachable
					this.health = 'offline';
				}

				if (!stopped) healthTimer = setTimeout(poll, HEALTH_INTERVAL_MS);
			};

			const open = () => {
				this.hasLauncherTelemetry = false;
				this.hasTurretTelemetry = false;
				socket = new WebSocket(`ws://${location.hostname}:8081`);

				socket.onopen = () => {
					this.streaming = true;
					socket?.send(
						JSON.stringify({
							namespace: 'system',
							type: 'subscribeToNamespace',
							payload: 'dashboard'
						})
					);
				};
				socket.onmessage = (event) => this.#receive(event.data);
				socket.onclose = () => {
					this.streaming = false;
					this.hasPose = false;
					this.hasLauncherTelemetry = false;
					this.hasTurretTelemetry = false;
					if (!stopped) reconnectTimer = setTimeout(open, RECONNECT_MS);
				};
			};

			poll();
			open();

			return () => {
				stopped = true;
				clearTimeout(healthTimer);
				clearTimeout(reconnectTimer);
				socket?.close();
			};
		});

	clearLogs() {
		this.logs = [];
	}

	/** Overwrites the robot's field position, e.g. to re-zero it at the autonomous start. */
	async setPose(pose: Pose) {
		const response = await fetch('/dashboard/api/set-position', {
			method: 'POST',
			headers: { 'Content-Type': 'application/json' },
			body: JSON.stringify(pose)
		});

		if (!response.ok)
			throw new Error((await response.text()) || `Robot responded with ${response.status}`);
	}

	#receive(data: string) {
		try {
			const message = JSON.parse(data);

			if (message.type === 'log') {
				const log = JSON.parse(message.payload);

				this.logs.push({
					id: this.#nextLogId++,
					time: Date.now(),
					level: LOG_LEVELS.includes(log.type) ? log.type : 'info',
					tag: String(log.tag ?? ''),
					message: String(log.msg ?? '')
				});

				if (this.logs.length > MAX_LOGS) this.logs.splice(0, this.logs.length - MAX_LOGS);
			}

			if (message.type === 'position') {
				const { x, y, rotation } = JSON.parse(message.payload);
				const valid = [x, y, rotation].every(Number.isFinite) && x >= 0 && y >= 0;

				this.hasPose = valid;
				if (valid) this.pose = { x, y, rotation };
			}

			if (message.type === 'launcher') {
				const payload = JSON.parse(message.payload);

				this.hasLauncherTelemetry = true;
				this.launcher = {
					pollen: telemetry(payload?.pollen)
				};
			}

			if (message.type === 'turret') {
				const payload = JSON.parse(message.payload);

				this.hasTurretTelemetry = true;
				this.turret = turretTelemetry(payload);
			}
		} catch (error) {
			console.warn('Ignoring malformed dashboard message', data, error);
		}
	}
}

export const robot = new RobotConnection();

/** Plain-text log lines, e.g. for saving to a file: `12:00:01.250 INFO  [Tag] message`. */
export function formatLogs(logs: LogEntry[]): string {
	return logs
		.map((log) => {
			const time = new Date(log.time);
			const clock = time.toLocaleTimeString([], { hour12: false });
			const ms = String(time.getMilliseconds()).padStart(3, '0');
			const tag = log.tag ? `[${log.tag}] ` : '';
			return `${clock}.${ms} ${log.level.toUpperCase().padEnd(5)} ${tag}${log.message}`;
		})
		.join('\n');
}
