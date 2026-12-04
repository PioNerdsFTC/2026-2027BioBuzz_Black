import type { Alliance } from './autonomous';
import { editor } from './editor.svelte';
import { opmode } from './opmode.svelte';
import { StatusMessage } from './status.svelte';

/** Don't retry a failed push more often than this. */
const RETRY_MS = 5000;

/**
 * Keeps the robot's alliance (`Environment.Parameters.alliance`, via `/api/alliance`) in step with
 * the dashboard's side toggle. The dashboard is the source of truth: picking a side moves the path
 * and tells the robot, and if the robot reports a different side later (it restarted, or refused
 * while an OpMode was running) the dashboard's side is sent again.
 */
class Side {
	status = new StatusMessage();
	busy = $state(false);
	#lastAttempt = 0;

	/** False when the robot is known to be on the other side. */
	get synced() {
		return opmode.robotAlliance === null || opmode.robotAlliance === editor.alliance;
	}

	async set(alliance: Alliance) {
		editor.setAlliance(alliance);
		await this.push();
	}

	async push() {
		if (this.busy) return;

		const alliance = editor.alliance;
		this.busy = true;
		this.#lastAttempt = Date.now();

		try {
			const response = await fetch('/dashboard/api/alliance', {
				method: 'POST',
				headers: { 'Content-Type': 'application/json' },
				body: JSON.stringify({ alliance })
			});

			if (!response.ok)
				throw new Error((await response.text()) || `Robot responded with ${response.status}`);

			const reply = await response.json().catch(() => null);
			opmode.robotAlliance =
				reply?.alliance === 'red' || reply?.alliance === 'blue' ? reply.alliance : alliance;
			this.status.info(`Robot set to ${alliance}`);
		} catch (error) {
			this.status.error(error);
		} finally {
			this.busy = false;
		}
	}

	/**
	 * While the robot reports the other side and nothing is running, push the dashboard's side now
	 * and then every few seconds until it sticks. Returns a cleanup; call from an `$effect`.
	 */
	resync() {
		if (opmode.robotAlliance === null || this.synced || opmode.state === 'running') return;

		if (Date.now() - this.#lastAttempt >= RETRY_MS) void this.push();
		const timer = setInterval(() => this.push(), RETRY_MS);
		return () => clearInterval(timer);
	}
}

export const side = new Side();
