import { StatusMessage } from './status.svelte';

/**
 * Whether the robot inverts the teleop joystick drive controls
 * (`Environment.Capabilities.isOppositeDriveTele`). The robot owns the value and saves it to disk
 * (`DriveSettings`), so it survives restarts; the dashboard just reports it (with each OpMode
 * status poll) and asks for changes via `/api/drive`.
 */
class DriveSettings {
	/** The robot's current setting; null until it answers. */
	inverted = $state<boolean | null>(null);
	busy = $state(false);
	status = new StatusMessage();

	async set(invert: boolean) {
		if (this.busy) return;

		this.busy = true;

		try {
			const response = await fetch('/dashboard/api/drive', {
				method: 'POST',
				headers: { 'Content-Type': 'application/json' },
				body: JSON.stringify({ invert })
			});

			if (!response.ok)
				throw new Error((await response.text()) || `Robot responded with ${response.status}`);

			const reply = await response.json().catch(() => null);
			this.inverted = typeof reply?.invert === 'boolean' ? reply.invert : invert;
			this.status.info(`Teleop drive ${this.inverted ? 'inverted' : 'normal'}`);
		} catch (error) {
			this.status.error(error);
		} finally {
			this.busy = false;
		}
	}

	toggle() {
		if (this.inverted !== null) return this.set(!this.inverted);
	}
}

export const drive = new DriveSettings();
