import { untrack } from 'svelte';
import { CENTER, type Pose } from './autonomous';

export const LOG_LEVELS = ['debug', 'info', 'warn', 'error'] as const;
export type LogLevel = (typeof LOG_LEVELS)[number];

export type LogEntry = { id: number; time: number; level: LogLevel; tag: string; message: string };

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
	/** False until a valid position arrives, and while Coordination reports no position (-1). */
	hasPose = $state(false);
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
		} catch (error) {
			console.warn('Ignoring malformed dashboard message', data, error);
		}
	}
}

export const robot = new RobotConnection();
