import { INCH, round, type Pose } from './autonomous';
import {
	along,
	createCalibrationRow,
	loadCalibration,
	mostCommonSession,
	nextTrial,
	renumberForAppend,
	sessionNames,
	summarize,
	DEFAULT_SESSION,
	MAX_CUSTOM_DISTANCE_CM,
	PRESET_DISTANCES_IN,
	type CalibrationRow,
	type CalibrationSource,
	type Direction
} from './calibration';
import { robot } from './robot.svelte';
import { StatusMessage } from './status.svelte';

export type CalibrationKind = 'odometer' | 'launcher';

const CALIBRATION_KIND_KEY = 'calibration-kind';

function storedKind(): CalibrationKind {
	try {
		return localStorage.getItem(CALIBRATION_KIND_KEY) === 'launcher' ? 'launcher' : 'odometer';
	} catch {
		return 'odometer';
	}
}

export type ActiveRun = {
	source: CalibrationSource;
	direction: Direction;
	targetIn: number;
	targetCm: number;
	session: string;
	trial: number;
	start: Pose;
};

export type ImportPreview = { fileName: string; rows: CalibrationRow[]; skipped: number };

export const MAX_DISTANCE_IN = round(MAX_CUSTOM_DISTANCE_CM / INCH, 1);

/**
 * Odometry calibration: push the robot a tape-measured distance and compare it with what the
 * odometry reports. Lives outside the panel so a run survives switching tabs.
 */
class Calibrator {
	data = $state(loadCalibration());
	#kind = $state<CalibrationKind>(storedKind());
	direction = $state<Direction>('forward');
	distanceIn = $state(24);
	/** The heading alignment dialog is open, waiting to start a run. */
	aligning = $state(false);
	active = $state<ActiveRun | null>(null);
	importPreview = $state<ImportPreview | null>(null);
	status = new StatusMessage();

	get kind(): CalibrationKind {
		return this.#kind;
	}

	set kind(value: CalibrationKind) {
		this.#kind = value;
		try {
			localStorage.setItem(CALIBRATION_KIND_KEY, value);
		} catch {
			// Storage can be unavailable; the choice still applies for this session.
		}
	}

	sessions = $derived(sessionNames(this.data.rows, this.data.session));
	rows = $derived(
		this.data.rows
			.filter((row) => row.session === this.data.session.trim())
			.sort((a, b) => a.trial - b.trial)
	);
	summary = $derived(summarize(this.rows));
	wrongWay = $derived(this.rows.filter((row) => along(row.direction, row) <= 0).length);
	nextTrial = $derived(nextTrial(this.data.rows, this.data.session.trim()));
	distanceValid = $derived(
		Number.isFinite(this.distanceIn) && this.distanceIn > 0 && this.distanceIn <= MAX_DISTANCE_IN
	);
	targetCm = $derived(round(this.distanceIn * INCH, 2));
	canBegin = $derived(robot.hasPose && this.distanceValid && !this.active);

	begin() {
		if (!this.canBegin) return;

		this.data.session = this.data.session.trim() || DEFAULT_SESSION;
		this.aligning = true;
	}

	/** Captures the start pose; the robot can now be pushed. */
	confirm() {
		this.aligning = false;

		this.active = {
			source: PRESET_DISTANCES_IN.includes(this.distanceIn) ? 'preset' : 'custom',
			direction: this.direction,
			targetIn: this.distanceIn,
			targetCm: this.targetCm,
			session: this.data.session,
			trial: this.nextTrial,
			start: { ...robot.pose }
		};
	}

	record() {
		const run = this.active;
		if (!run) return;

		const row = createCalibrationRow({
			...run,
			trial: nextTrial(this.data.rows, run.session),
			end: { ...robot.pose }
		});

		this.data.rows.push(row);
		this.active = null;
		this.status.info(`Recorded trial ${row.trial}`);
	}

	cancel() {
		this.active = null;
	}

	deleteRow(id: string) {
		this.data.rows = this.data.rows.filter((row) => row.id !== id);
	}

	clearSession() {
		const session = this.data.session.trim();
		this.data.rows = this.data.rows.filter((row) => row.session !== session);
		this.status.info('Session cleared');
	}

	clearAll() {
		this.data.rows = [];
		this.status.info('All calibration rows cleared');
	}

	commitImport(mode: 'append' | 'replace') {
		const preview = this.importPreview;
		if (!preview) return;

		const imported =
			mode === 'append' ? renumberForAppend(preview.rows, this.data.rows) : preview.rows;

		this.data.rows = mode === 'append' ? [...this.data.rows, ...imported] : imported;
		this.data.session = mostCommonSession(imported) ?? this.data.session;
		this.importPreview = null;
		this.status.info(
			`${mode === 'append' ? 'Appended' : 'Replaced with'} ${imported.length} rows` +
				(preview.skipped > 0 ? `, skipped ${preview.skipped}` : '')
		);
	}
}

export const calibrator = new Calibrator();
