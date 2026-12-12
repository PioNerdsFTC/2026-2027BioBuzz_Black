import {
	DEFAULT_TURRET_SESSION,
	MAX_SWIVEL_OFFSET,
	MAX_TURRET_ANGLE,
	MIN_SWIVEL_OFFSET,
	MIN_TURRET_ANGLE,
	combineTrials,
	loadTurretState,
	newTurretId,
	nextTurretTrial,
	turretSessionNames,
	type TurretState,
	type TurretTrial
} from './turret';
import {
	LAUNCHER_PRESETS,
	MAX_LAUNCH_SPEED,
	MIN_LAUNCH_SPEED,
	clampPlacement,
	fitRegression,
	targetFor,
	type LauncherPreset
} from './launcher';
import { clamp, round, type Pose } from './autonomous';
import { editor } from './editor.svelte';
import { StatusMessage } from './status.svelte';

/** Turret calibration data: hood angle and swivel offset at positions where a shot scores. */
class TurretCalibration {
	data = $state<TurretState>(loadTurretState());
	status = new StatusMessage();

	sessions = $derived(turretSessionNames(this.data.trials, this.data.session));
	trials = $derived(
		this.data.trials
			.filter((trial) => trial.session === this.data.session.trim())
			.sort((a, b) => a.trial - b.trial)
	);
	nextTrial = $derived(nextTurretTrial(this.data.trials, this.data.session.trim()));
	aggregates = $derived(combineTrials(this.trials));
	regression = $derived(
		fitRegression(this.aggregates.map((sample) => ({ ...sample, piece: 'pollen' as const })))
	);
	presets = $derived<LauncherPreset[]>(LAUNCHER_PRESETS);
	/** The CELL to aim at: the header's alliance, and the chosen (or nearest) side. */
	target = $derived(targetFor(editor.alliance, this.data.target, this.data.placement));

	/** Target speed as a sane, persisted value. */
	setSpeed(value: number) {
		if (!Number.isFinite(value)) return;
		this.data.speed = round(clamp(value, MIN_LAUNCH_SPEED, MAX_LAUNCH_SPEED), 0);
	}

	setAngle(value: number) {
		if (!Number.isFinite(value)) return;
		this.data.angle = round(clamp(value, MIN_TURRET_ANGLE, MAX_TURRET_ANGLE), 2);
	}

	setSwivelOffset(value: number) {
		if (!Number.isFinite(value)) return;
		this.data.swivelOffset = round(clamp(value, MIN_SWIVEL_OFFSET, MAX_SWIVEL_OFFSET), 0);
	}

	setPlacement(x: number, y: number, preset = 'custom') {
		this.data.placement = {
			x: clampPlacement(x, 'x'),
			y: clampPlacement(y, 'y')
		};
		this.data.preset = preset;
	}

	usePreset(value: string) {
		const preset = this.presets.find((item) => item.value === value);
		if (!preset) return;

		this.data.placement = { x: preset.x, y: preset.y };
		this.data.preset = preset.value;
	}

	useRobotPose(pose: Pose) {
		this.setPlacement(pose.x, pose.y);
	}

	async #post(body: Record<string, unknown>, message: string) {
		try {
			const response = await fetch('/dashboard/api/turret', {
				method: 'POST',
				headers: { 'Content-Type': 'application/json' },
				body: JSON.stringify(body)
			});

			if (!response.ok) {
				throw new Error((await response.text()) || `Robot responded with ${response.status}`);
			}

			this.status.info(message);
		} catch (error) {
			this.status.error(error);
		}
	}

	/** Ask the robot to spin the turret flywheel up to the chosen speed. */
	async applySpeed() {
		await this.#post(
			{ speed: this.data.speed },
			`Turret speed set to ${Math.round(this.data.speed)}`
		);
	}

	async applyAngle() {
		await this.#post({ angle: this.data.angle }, `Hood angle set to ${this.data.angle.toFixed(2)}`);
	}

	async applySwivel() {
		await this.#post(
			{ swivelOffset: this.data.swivelOffset },
			`Swivel offset set to ${Math.round(this.data.swivelOffset)}`
		);
	}

	async stop() {
		await this.#post({ stop: true }, 'Turret stopped');
	}

	/**
	 * Records a confirmed hit. The measured flywheel speed wins when telemetry is available;
	 * otherwise the target speed is used, so the dashboard still works without robot telemetry.
	 */
	record(pose: Pose, measuredSpeed?: number) {
		this.data.session = this.data.session.trim() || DEFAULT_TURRET_SESSION;

		const speed =
			measuredSpeed !== undefined && Number.isFinite(measuredSpeed) && measuredSpeed > 0
				? measuredSpeed
				: this.data.speed;

		const trial: TurretTrial = {
			id: newTurretId(),
			session: this.data.session,
			trial: nextTurretTrial(this.data.trials, this.data.session),
			x: round(pose.x, 2),
			y: round(pose.y, 2),
			rotation: pose.rotation,
			targetX: round(this.target.x, 2),
			targetY: round(this.target.y, 2),
			speed: round(speed, 1),
			angle: round(this.data.angle, 2),
			swivelOffset: round(this.data.swivelOffset, 0),
			createdAt: Date.now()
		};

		this.data.trials.push(trial);
		this.status.info(`Recorded turret hit at ${Math.round(trial.speed)}`);
	}

	deleteTrials(ids: string[]) {
		const remove = new Set(ids);
		this.data.trials = this.data.trials.filter((trial) => !remove.has(trial.id));
	}

	clearSession() {
		const session = this.data.session.trim();
		this.data.trials = this.data.trials.filter((trial) => trial.session !== session);
		this.status.info('Session cleared');
	}

	clearAll() {
		this.data.trials = [];
		this.status.info('All turret trials cleared');
	}
}

export const turretCalibration = new TurretCalibration();
