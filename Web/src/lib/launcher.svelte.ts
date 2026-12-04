import {
	clampPlacement,
	combineTrials,
	fitRegression,
	launcherSessionNames,
	loadLauncherState,
	nextLauncherTrial,
	newLauncherId,
	targetFor,
	LAUNCHER_PRESETS,
	MAX_LAUNCH_SPEED,
	MIN_LAUNCH_SPEED,
	DEFAULT_LAUNCHER_SESSION,
	type LauncherPreset,
	type LauncherState,
	type LauncherTrial
} from './launcher';
import { clamp, round, type Pose } from './autonomous';
import { editor } from './editor.svelte';
import { StatusMessage } from './status.svelte';

/** Launcher calibration data: positions where a shot at a given flywheel speed scores in a CELL. */
class LauncherCalibration {
	data = $state<LauncherState>(loadLauncherState());
	status = new StatusMessage();

	sessions = $derived(launcherSessionNames(this.data.trials, this.data.session));
	trials = $derived(
		this.data.trials
			.filter((trial) => trial.session === this.data.session.trim())
			.sort((a, b) => a.trial - b.trial)
	);
	nextTrial = $derived(nextLauncherTrial(this.data.trials, this.data.session.trim()));
	aggregates = $derived(combineTrials(this.trials));
	regression = $derived(fitRegression(this.aggregates));
	presets = $derived<LauncherPreset[]>(LAUNCHER_PRESETS);
	/** The CELL to aim at: the header's alliance, and the chosen (or nearest) side. */
	target = $derived(targetFor(editor.alliance, this.data.target, this.data.placement));

	/** Target speed as a sane, persisted value. */
	setSpeed(value: number) {
		if (!Number.isFinite(value)) return;
		this.data.speed = round(clamp(value, MIN_LAUNCH_SPEED, MAX_LAUNCH_SPEED), 0);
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

	/** Ask the robot to spin the selected launcher up to the chosen speed. */
	async applySpeed() {
		const { piece, speed } = this.data;

		try {
			const response = await fetch('/dashboard/api/launcher', {
				method: 'POST',
				headers: { 'Content-Type': 'application/json' },
				body: JSON.stringify({ piece, speed })
			});

			if (!response.ok) {
				throw new Error((await response.text()) || `Robot responded with ${response.status}`);
			}

			this.status.info(`${piece === 'pollen' ? 'Pollen' : 'Nectar'} set to ${Math.round(speed)}`);
		} catch (error) {
			this.status.error(error);
		}
	}

	async stop() {
		const { piece } = this.data;

		try {
			const response = await fetch('/dashboard/api/launcher', {
				method: 'POST',
				headers: { 'Content-Type': 'application/json' },
				body: JSON.stringify({ piece, stop: true })
			});

			if (!response.ok) {
				throw new Error((await response.text()) || `Robot responded with ${response.status}`);
			}

			this.status.info('Launcher stopped');
		} catch (error) {
			this.status.error(error);
		}
	}

	/**
	 * Records a confirmed hit. The measured flywheel speed wins when telemetry is available;
	 * otherwise the target speed is used, so the dashboard still works without robot telemetry.
	 */
	record(pose: Pose, measuredSpeed?: number) {
		this.data.session = this.data.session.trim() || DEFAULT_LAUNCHER_SESSION;

		const speed =
			measuredSpeed !== undefined && Number.isFinite(measuredSpeed) && measuredSpeed > 0
				? measuredSpeed
				: this.data.speed;

		const trial: LauncherTrial = {
			id: newLauncherId(),
			session: this.data.session,
			trial: nextLauncherTrial(this.data.trials, this.data.session),
			piece: this.data.piece,
			x: round(pose.x, 2),
			y: round(pose.y, 2),
			rotation: pose.rotation,
			speed: round(speed, 1),
			targetX: round(this.target.x, 2),
			targetY: round(this.target.y, 2),
			createdAt: Date.now()
		};

		this.data.trials.push(trial);
		this.status.info(`Recorded ${trial.piece} hit at ${Math.round(trial.speed)}`);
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
		this.status.info('All launcher trials cleared');
	}
}

export const launcherCalibration = new LauncherCalibration();
