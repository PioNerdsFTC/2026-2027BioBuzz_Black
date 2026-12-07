import { INCH, normalizeAngle, round, type Pose } from './autonomous';
import { csvCell, formatNumber } from './csv';
import type { IconName } from '$lib/components/Icon.svelte';

export type { Pose };

export type Direction = 'forward' | 'backward' | 'left' | 'right';
export type CalibrationSource = 'preset' | 'custom';
export type PrimaryAxis = 'x' | 'y';

export type CalibrationRow = {
	id: string;
	session: string;
	trial: number;
	source: CalibrationSource;
	direction: Direction;
	targetIn: number;
	targetCm: number;
	primaryAxis: PrimaryAxis;
	start: Pose;
	end: Pose;
	deltaX: number;
	deltaY: number;
	deltaPrimary: number;
	distance: number;
	deltaHeading: number;
	startHeadingError: number;
};

export type CalibrationState = {
	version: 1;
	session: string;
	rows: CalibrationRow[];
};

export const DIRECTIONS: Direction[] = ['forward', 'backward', 'left', 'right'];

export const DIRECTION_LABELS: Record<Direction, string> = {
	forward: 'Forward',
	backward: 'Backward',
	left: 'Strafe left',
	right: 'Strafe right'
};

/** Field-frame arrows for each direction, with the robot facing right (0 rad). */
export const DIRECTION_ARROWS: Record<Direction, IconName> = {
	forward: 'right',
	backward: 'left',
	left: 'up',
	right: 'down'
};

export const DIRECTION_AXIS: Record<Direction, PrimaryAxis> = {
	forward: 'x',
	backward: 'x',
	left: 'y',
	right: 'y'
};

/**
 * Field-frame unit vector each direction moves the robot when it faces 0 rad. Coordination maps
 * the robot's front to +x and its right to +y at that heading.
 */
export const DIRECTION_VECTOR: Record<Direction, { x: number; y: number }> = {
	forward: { x: 1, y: 0 },
	backward: { x: -1, y: 0 },
	left: { x: 0, y: -1 },
	right: { x: 0, y: 1 }
};

export const PRESET_DISTANCES_IN = [6, 12, 18, 24, 36, 48, 60, 72, 96, 120];

export const PRESET_DISTANCES = PRESET_DISTANCES_IN.map((inches) => ({
	inches,
	cm: round(inches * INCH, 2)
}));

export const MAX_CUSTOM_DISTANCE_CM = 500;

const STORAGE_KEY = 'odometry-calibration-v1';
export const DEFAULT_SESSION = 'Calibration 1';

const CSV_COLUMNS = [
	'session',
	'trial',
	'source',
	'direction',
	'target_in',
	'target_cm',
	'primary_axis',
	'start_x_cm',
	'start_y_cm',
	'start_heading_rad',
	'start_heading_error_rad',
	'end_x_cm',
	'end_y_cm',
	'end_heading_rad',
	'delta_x_cm',
	'delta_y_cm',
	'delta_primary_cm',
	'distance_cm',
	'delta_heading_rad'
] as const;

export function emptyCalibrationState(): CalibrationState {
	return { version: 1, session: DEFAULT_SESSION, rows: [] };
}

export function newId(): string {
	return `${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
}

export function isDirection(value: unknown): value is Direction {
	return typeof value === 'string' && DIRECTIONS.includes(value as Direction);
}

export function isSource(value: unknown): value is CalibrationSource {
	return value === 'preset' || value === 'custom';
}

export function isPrimaryAxis(value: unknown): value is PrimaryAxis {
	return value === 'x' || value === 'y';
}

export function deltasBetween(start: Pose, end: Pose) {
	const deltaX = end.x - start.x;
	const deltaY = end.y - start.y;

	return {
		deltaX,
		deltaY,
		distance: Math.hypot(deltaX, deltaY),
		deltaHeading: normalizeAngle(end.rotation - start.rotation)
	};
}

export function createCalibrationRow(input: {
	session: string;
	trial: number;
	source: CalibrationSource;
	direction: Direction;
	targetIn: number;
	start: Pose;
	end: Pose;
}): CalibrationRow {
	const primaryAxis = DIRECTION_AXIS[input.direction];
	const targetCm = round(input.targetIn * INCH, 2);
	const { deltaX, deltaY, distance, deltaHeading } = deltasBetween(input.start, input.end);

	return {
		id: newId(),
		session: input.session,
		trial: input.trial,
		source: input.source,
		direction: input.direction,
		targetIn: input.targetIn,
		targetCm,
		primaryAxis,
		start: { ...input.start },
		end: { ...input.end },
		deltaX,
		deltaY,
		deltaPrimary: primaryAxis === 'x' ? deltaX : deltaY,
		distance,
		deltaHeading,
		startHeadingError: normalizeAngle(-input.start.rotation)
	};
}

export function nextTrial(rows: CalibrationRow[], session: string): number {
	let max = 0;

	for (const row of rows) {
		if (row.session === session && row.trial > max) max = row.trial;
	}

	return max + 1;
}

export function sessionNames(rows: CalibrationRow[], current: string): string[] {
	const names = new Set(rows.map((row) => row.session).filter(Boolean));
	if (current.trim()) names.add(current.trim());

	return [...names].sort((a, b) => a.localeCompare(b));
}

export function mostCommonSession(rows: CalibrationRow[]): string | undefined {
	const counts = new Map<string, number>();

	for (const row of rows) {
		if (!row.session) continue;
		counts.set(row.session, (counts.get(row.session) ?? 0) + 1);
	}

	let best: string | undefined;
	let bestCount = 0;

	for (const [session, count] of counts) {
		if (count > bestCount) {
			best = session;
			bestCount = count;
		}
	}

	return best;
}

export function renumberForAppend(
	imported: CalibrationRow[],
	existing: CalibrationRow[]
): CalibrationRow[] {
	const nextBySession = new Map<string, number>();

	for (const row of existing) {
		nextBySession.set(row.session, Math.max(nextBySession.get(row.session) ?? 0, row.trial));
	}

	return imported.map((row) => {
		const trial = (nextBySession.get(row.session) ?? 0) + 1;
		nextBySession.set(row.session, trial);

		return { ...row, id: newId(), trial };
	});
}

function isPose(value: unknown): value is Pose {
	if (!value || typeof value !== 'object') return false;
	const pose = value as Record<string, unknown>;

	return (
		typeof pose.x === 'number' &&
		Number.isFinite(pose.x) &&
		typeof pose.y === 'number' &&
		Number.isFinite(pose.y) &&
		typeof pose.rotation === 'number' &&
		Number.isFinite(pose.rotation)
	);
}

function isCalibrationRow(value: unknown): value is CalibrationRow {
	if (!value || typeof value !== 'object') return false;
	const row = value as Record<string, unknown>;

	return (
		typeof row.id === 'string' &&
		typeof row.session === 'string' &&
		typeof row.trial === 'number' &&
		Number.isFinite(row.trial) &&
		isSource(row.source) &&
		isDirection(row.direction) &&
		typeof row.targetIn === 'number' &&
		Number.isFinite(row.targetIn) &&
		typeof row.targetCm === 'number' &&
		Number.isFinite(row.targetCm) &&
		isPrimaryAxis(row.primaryAxis) &&
		isPose(row.start) &&
		isPose(row.end) &&
		typeof row.deltaX === 'number' &&
		Number.isFinite(row.deltaX) &&
		typeof row.deltaY === 'number' &&
		Number.isFinite(row.deltaY) &&
		typeof row.deltaPrimary === 'number' &&
		Number.isFinite(row.deltaPrimary) &&
		typeof row.distance === 'number' &&
		Number.isFinite(row.distance) &&
		typeof row.deltaHeading === 'number' &&
		Number.isFinite(row.deltaHeading) &&
		typeof row.startHeadingError === 'number' &&
		Number.isFinite(row.startHeadingError)
	);
}

export function loadCalibration(): CalibrationState {
	try {
		const raw = localStorage.getItem(STORAGE_KEY);
		if (!raw) return emptyCalibrationState();

		const parsed = JSON.parse(raw) as Record<string, unknown>;
		if (parsed.version !== 1 || !Array.isArray(parsed.rows)) return emptyCalibrationState();

		return {
			version: 1,
			session:
				typeof parsed.session === 'string' && parsed.session.trim()
					? parsed.session
					: DEFAULT_SESSION,
			rows: parsed.rows.filter(isCalibrationRow)
		};
	} catch {
		return emptyCalibrationState();
	}
}

export function saveCalibration(state: CalibrationState): void {
	try {
		localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
	} catch {
		// Storage can be unavailable (private mode, quota); calibration still works in memory.
	}
}

export function calibrationCsv(rows: CalibrationRow[]): string {
	const header = CSV_COLUMNS.join(',');
	const lines = rows.map((row) =>
		[
			csvCell(row.session),
			csvCell(row.trial),
			csvCell(row.source),
			csvCell(row.direction),
			csvCell(formatNumber(row.targetIn, 2)),
			csvCell(formatNumber(row.targetCm, 2)),
			csvCell(row.primaryAxis),
			csvCell(formatNumber(row.start.x, 2)),
			csvCell(formatNumber(row.start.y, 2)),
			csvCell(formatNumber(row.start.rotation, 6)),
			csvCell(formatNumber(row.startHeadingError, 6)),
			csvCell(formatNumber(row.end.x, 2)),
			csvCell(formatNumber(row.end.y, 2)),
			csvCell(formatNumber(row.end.rotation, 6)),
			csvCell(formatNumber(row.deltaX, 2)),
			csvCell(formatNumber(row.deltaY, 2)),
			csvCell(formatNumber(row.deltaPrimary, 2)),
			csvCell(formatNumber(row.distance, 2)),
			csvCell(formatNumber(row.deltaHeading, 6))
		].join(',')
	);

	return [header, ...lines].join('\r\n');
}

function parseCsv(text: string): string[][] {
	const rows: string[][] = [];
	let row: string[] = [];
	let cell = '';
	let quoted = false;

	for (let i = 0; i < text.length; i++) {
		const char = text[i];

		if (quoted) {
			if (char === '"') {
				if (text[i + 1] === '"') {
					cell += '"';
					i++;
				} else {
					quoted = false;
				}
			} else {
				cell += char;
			}
			continue;
		}

		if (char === '"') {
			quoted = true;
		} else if (char === ',') {
			row.push(cell);
			cell = '';
		} else if (char === '\n') {
			row.push(cell);
			rows.push(row);
			row = [];
			cell = '';
		} else if (char === '\r') {
			continue;
		} else {
			cell += char;
		}
	}

	if (cell.length > 0 || row.length > 0) {
		row.push(cell);
		rows.push(row);
	}

	return rows.filter((line) => line.length > 1 || line[0] !== '');
}

export type CsvImportResult = {
	rows: CalibrationRow[];
	skipped: number;
	error?: string;
};

export function parseCalibrationCsv(text: string): CsvImportResult {
	const lines = parseCsv(text.replace(/^\uFEFF/, ''));

	if (lines.length === 0) return { rows: [], skipped: 0, error: 'CSV is empty' };

	const header = lines[0].map((column) => column.trim());
	const index = new Map(header.map((column, i) => [column, i]));
	const missing = CSV_COLUMNS.filter((column) => !index.has(column));

	if (missing.length > 0) {
		return {
			rows: [],
			skipped: 0,
			error: `Missing columns: ${missing.join(', ')}`
		};
	}

	const rows: CalibrationRow[] = [];
	let skipped = 0;

	for (const line of lines.slice(1)) {
		const cell = (column: (typeof CSV_COLUMNS)[number]) => (line[index.get(column)!] ?? '').trim();
		const number = (column: (typeof CSV_COLUMNS)[number]) => {
			const value = cell(column);
			return value === '' ? Number.NaN : Number(value);
		};

		const session = cell('session') || 'Imported';
		const trial = number('trial');
		const source = cell('source');
		const direction = cell('direction');
		const primaryAxis = cell('primary_axis');
		const targetIn = number('target_in');
		const targetCm = number('target_cm');
		const start: Pose = {
			x: number('start_x_cm'),
			y: number('start_y_cm'),
			rotation: number('start_heading_rad')
		};
		const end: Pose = {
			x: number('end_x_cm'),
			y: number('end_y_cm'),
			rotation: number('end_heading_rad')
		};
		const deltaX = number('delta_x_cm');
		const deltaY = number('delta_y_cm');
		const deltaPrimary = number('delta_primary_cm');
		const distance = number('distance_cm');
		const deltaHeading = number('delta_heading_rad');
		const startHeadingError = number('start_heading_error_rad');

		const valid =
			isSource(source) &&
			isDirection(direction) &&
			isPrimaryAxis(primaryAxis) &&
			primaryAxis === DIRECTION_AXIS[direction] &&
			Number.isInteger(trial) &&
			trial > 0 &&
			Number.isFinite(targetIn) &&
			Number.isFinite(targetCm) &&
			isPose(start) &&
			isPose(end) &&
			Number.isFinite(deltaX) &&
			Number.isFinite(deltaY) &&
			Number.isFinite(deltaPrimary) &&
			Number.isFinite(distance) &&
			Number.isFinite(deltaHeading) &&
			Number.isFinite(startHeadingError);

		if (!valid) {
			skipped++;
			continue;
		}

		rows.push({
			id: newId(),
			session,
			trial,
			source,
			direction,
			targetIn,
			targetCm,
			primaryAxis,
			start,
			end,
			deltaX,
			deltaY,
			deltaPrimary,
			distance,
			deltaHeading,
			startHeadingError
		});
	}

	return { rows, skipped };
}

type Delta = { deltaX: number; deltaY: number };

/** Distance travelled in the intended direction; negative if the robot went the wrong way. */
export function along(direction: Direction, delta: Delta): number {
	const v = DIRECTION_VECTOR[direction];
	return delta.deltaX * v.x + delta.deltaY * v.y;
}

/** Sideways drift, positive to the right of the intended direction. */
export function across(direction: Direction, delta: Delta): number {
	const v = DIRECTION_VECTOR[direction];
	return delta.deltaY * v.x - delta.deltaX * v.y;
}

/** Odometry error as a fraction of the measured-by-hand target: -0.05 means 5% short. */
export function trialError(row: CalibrationRow): number {
	return along(row.direction, row) / row.targetCm - 1;
}

export type AxisSummary = {
	label: string;
	count: number;
	meanError: number;
	spread: number;
	/** Multiply odometry distances by this to match the tape measure (least squares). */
	scale: number;
};

function summarizeRows(label: string, rows: CalibrationRow[]): AxisSummary {
	const errors = rows.map(trialError);
	const meanError = errors.reduce((sum, error) => sum + error, 0) / errors.length;
	const spread = Math.sqrt(
		errors.reduce((sum, error) => sum + (error - meanError) ** 2, 0) / errors.length
	);

	let targetTimesMeasured = 0;
	let measuredSquared = 0;

	for (const row of rows) {
		const measured = along(row.direction, row);
		targetTimesMeasured += row.targetCm * measured;
		measuredSquared += measured ** 2;
	}

	return {
		label,
		count: rows.length,
		meanError,
		spread,
		scale: measuredSquared > 0 ? targetTimesMeasured / measuredSquared : Number.NaN
	};
}

/**
 * Per-axis and combined results; axes without trials are left out. Trials that went the wrong way
 * point at a sign or axis bug rather than a scale error, so they are excluded.
 */
export function summarize(allRows: CalibrationRow[]): AxisSummary[] {
	const rows = allRows.filter((row) => along(row.direction, row) > 0);
	const groups: [string, CalibrationRow[]][] = [
		['Forward / back', rows.filter((row) => row.primaryAxis === 'x')],
		['Strafe', rows.filter((row) => row.primaryAxis === 'y')]
	];
	const summaries = groups
		.filter(([, group]) => group.length > 0)
		.map(([label, group]) => summarizeRows(label, group));

	if (summaries.length > 1) summaries.push(summarizeRows('All', rows));

	return summaries;
}
