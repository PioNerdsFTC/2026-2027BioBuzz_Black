import { untrack } from 'svelte';
import type { Alliance } from './autonomous';
import { drive } from './drive.svelte';
import { StatusMessage } from './status.svelte';

/** Mirrors the states the robot controller reports from `OpModeManagerImpl`. */
export const OPMODE_STATES = [
	'unknown',
	'not-started',
	'init',
	'running',
	'stopped',
	'emergency-stop'
] as const;

export type OpModeState = (typeof OPMODE_STATES)[number];

export type OpModeInfo = { name: string; group: string; autonomous: boolean };

const POLL_INTERVAL_MS = 1000;
const REQUEST_TIMEOUT_MS = 2000;
const SELECTED_KEY = 'dashboard-opmode';

export const OPMODE_STATE_LABELS: Record<OpModeState, string> = {
	unknown: 'Unknown',
	'not-started': 'Not started',
	init: 'Initialized',
	running: 'Running',
	stopped: 'Stopped',
	'emergency-stop': 'Emergency stopped'
};

function isState(value: unknown): value is OpModeState {
	return typeof value === 'string' && (OPMODE_STATES as readonly string[]).includes(value);
}

function isOpMode(value: unknown): value is OpModeInfo {
	if (!value || typeof value !== 'object') return false;

	const opmode = value as Record<string, unknown>;
	return (
		typeof opmode.name === 'string' &&
		typeof opmode.group === 'string' &&
		typeof opmode.autonomous === 'boolean'
	);
}

/**
 * The dashboard's OpMode controller: polls what the robot controller has registered, tracks the
 * active OpMode and forwards init/start/stop requests. The robot rejects unsafe transitions.
 */
class OpModeController {
	state = $state<OpModeState>('unknown');
	active = $state<string | null>(null);
	opmodes = $state<OpModeInfo[]>([]);
	/** `Environment.Parameters.alliance` as the robot last reported it; null until it answers. */
	robotAlliance = $state<Alliance | null>(null);
	busy = $state(false);
	status = new StatusMessage();

	#selected = $state(localStorage.getItem(SELECTED_KEY) ?? '');
	#timer: ReturnType<typeof setTimeout> | undefined;

	get selected() {
		return this.#selected;
	}

	set selected(name: string) {
		this.#selected = name;
		localStorage.setItem(SELECTED_KEY, name);
	}

	/** Starts status polling; returns a function that stops it. Usable as an attachment. */
	connect = () =>
		untrack(() => {
			let stopped = false;

			const poll = async () => {
				await this.refresh();
				if (!stopped) this.#timer = setTimeout(poll, POLL_INTERVAL_MS);
			};

			poll();

			return () => {
				stopped = true;
				clearTimeout(this.#timer);
			};
		});

	async refresh() {
		try {
			const response = await fetch('/dashboard/api/opmode', {
				cache: 'no-store',
				signal: AbortSignal.timeout(REQUEST_TIMEOUT_MS)
			});

			if (response.ok) this.#apply(await response.json());
		} catch {
			// Forget the robot's side while it is unreachable, so it is pushed again on reconnect
			this.robotAlliance = null;
			drive.inverted = null;
			// The connection status already reports an unreachable robot.
		}
	}

	async init(name = this.#selected) {
		if (!name) return;
		await this.#send({ action: 'init', name }, `Initializing ${name}…`);
	}

	async start() {
		await this.#send({ action: 'start' }, 'Starting OpMode…');
	}

	async stop() {
		await this.#send({ action: 'stop' }, 'Stopping OpMode…');
	}

	async #send(body: Record<string, string>, message: string) {
		if (this.busy) return;

		this.busy = true;

		try {
			const response = await fetch('/dashboard/api/opmode', {
				method: 'POST',
				headers: { 'Content-Type': 'application/json' },
				body: JSON.stringify(body)
			});

			if (!response.ok)
				throw new Error((await response.text()) || `Robot responded with ${response.status}`);

			this.status.info(message);

			let payload: unknown;

			try {
				payload = await response.json();
			} catch {
				// An older robot controller may answer with plain text; polling will catch up.
			}

			if (payload) this.#apply(payload);

			// The manager applies transitions asynchronously, so the response can still describe
			// the previous state. Show the requested one until the next poll confirms it.
			this.#optimistic(body.action, body.name);
		} catch (error) {
			this.status.error(error);
		} finally {
			this.busy = false;
		}
	}

	#optimistic(action: string, name?: string) {
		if (action === 'init') {
			this.state = 'init';
			this.active = name ?? this.#selected;
		} else if (action === 'start') {
			this.state = 'running';
		} else if (action === 'stop') {
			this.state = 'stopped';
			this.active = null;
		}
	}

	#apply(data: unknown) {
		if (!data || typeof data !== 'object') return;

		const payload = data as Record<string, unknown>;

		if (Array.isArray(payload.opmodes)) {
			this.opmodes = payload.opmodes.filter(isOpMode);
		}

		if (payload.alliance === 'red' || payload.alliance === 'blue') {
			this.robotAlliance = payload.alliance;
		}

		if (typeof payload.invertDrive === 'boolean') drive.inverted = payload.invertDrive;

		const previousActive = this.active;
		this.state = isState(payload.state) ? payload.state : 'unknown';
		this.active = typeof payload.active === 'string' && payload.active ? payload.active : null;

		if (this.active && this.active !== previousActive) this.selected = this.active;

		if (!this.opmodes.some((opmode) => opmode.name === this.#selected)) {
			this.selected = this.opmodes[0]?.name ?? '';
		}
	}
}

export const opmode = new OpModeController();
