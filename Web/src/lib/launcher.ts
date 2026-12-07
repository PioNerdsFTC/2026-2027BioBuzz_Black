import {
	CENTER,
	FIELD_CM,
	ROBOT_SIZE,
	clamp,
	normalizeAngle,
	round,
	type Alliance,
	type Piece,
	type Pose
} from './autonomous';
import { csvCell, formatNumber } from './csv';
import { CELLS } from './field';

export type LauncherPiece = Piece;

/** Dot colour for each piece, shared by every view. */
export const PIECE_DOTS: Record<LauncherPiece, string> = {
	pollen: 'bg-yellow-300',
	nectar: 'bg-orange-400'
};

export const PIECE_FILLS: Record<LauncherPiece, string> = {
	pollen: 'fill-yellow-300',
	nectar: 'fill-orange-400'
};

export type LauncherTrial = {
	id: string;
	session: string;
	trial: number;
	piece: LauncherPiece;
	x: number;
	y: number;
	rotation: number;
	/** Measured launcher velocity when the target was hit. */
	speed: number;
	/** The CELL aimed at; trials saved before cells were tracked aimed at the field centre. */
	targetX: number;
	targetY: number;
	createdAt: number;
};

export type Point = { x: number; y: number };

/** Which of the alliance's two CELLS to score in. */
export type CellSide = 'far' | 'audience';
/** `auto` aims at whichever alliance CELL is nearer the placement spot. */
export type TargetChoice = 'auto' | CellSide;

export type LauncherTarget = Point & { side: CellSide };

export type LauncherState = {
	version: 1;
	session: string;
	piece: LauncherPiece;
	/** Target launcher velocity, in the units `Launcher.enableLauncher` takes. */
	speed: number;
	placement: { x: number; y: number };
	/** Name of the chosen placement preset, or "custom" after a field click. */
	preset: string;
	target: TargetChoice;
	trials: LauncherTrial[];
};

export type LauncherAggregate = {
	piece: LauncherPiece;
	x: number;
	y: number;
	targetX: number;
	targetY: number;
	/** Distance from the robot to the CELL it aimed at. */
	range: number;
	speed: number;
	count: number;
	trialIds: string[];
};

export type LauncherRegression = {
	a: number;
	b: number;
	r2: number;
	rmse: number;
	samples: number;
	minDistance: number;
	maxDistance: number;
};

export const LAUNCHER_STORAGE_KEY = 'launcher-calibration-v1';
export const DEFAULT_LAUNCHER_SESSION = 'Launcher 1';

/** Where trials saved before CELL targets existed were aimed. */
export const LEGACY_TARGET: Point = { x: CENTER, y: CENTER };

export const CELL_LABELS: Record<CellSide, string> = { far: 'Far', audience: 'Audience' };

/** Centre of one alliance CELL opening, from the field model. */
export function cellCenter(alliance: Alliance, side: CellSide): Point {
	const cell = CELLS.find((item) => item.alliance === alliance && item.side === side)!;
	return { x: cell.x + cell.width / 2, y: cell.y + cell.height / 2 };
}

/** The CELL to aim at from `from`: the chosen one, or the nearer of the alliance's two. */
export function targetFor(alliance: Alliance, choice: TargetChoice, from: Point): LauncherTarget {
	const sides: CellSide[] = choice === 'auto' ? ['far', 'audience'] : [choice];

	return sides
		.map((side) => ({ ...cellCenter(alliance, side), side }))
		.reduce((best, cell) => (distance(from, cell) < distance(from, best) ? cell : best));
}

export const MIN_LAUNCH_SPEED = 0;
/** Matches `Launcher.MAX_LAUNCH_VELOCITY`. */
export const MAX_LAUNCH_SPEED = 3000;
export const LAUNCH_SPEED_STEP = 50;
export const DEFAULT_LAUNCH_SPEED = 1020;

/** How far the robot centre may be from the placement spot, in centimetres. */
export const PLACEMENT_TOLERANCE_CM = 5;
/** Aim must be within this many radians of the bearing to the target CELL. */
export const HEADING_TOLERANCE_RAD = (3 * Math.PI) / 180;

/** Similar trials merge when their centres and speeds land in the same cell. */
export const POSITION_BUCKET_CM = 5;
export const SPEED_BUCKET = 25;

export const PIECE_LABELS: Record<LauncherPiece, string> = {
	pollen: 'Pollen',
	nectar: 'Nectar'
};

export type LauncherPreset = { value: string; label: string; x: number; y: number };

/** Useful practice spots, measured out from the HIVE along each wall. */
export function launcherPresets(): LauncherPreset[] {
	const directions: { name: string; angle: number }[] = [
		{ name: 'Audience', angle: Math.PI / 2 },
		{ name: 'Far', angle: -Math.PI / 2 },
		{ name: 'Red', angle: Math.PI },
		{ name: 'Blue', angle: 0 }
	];
	const presets: LauncherPreset[] = [];

	for (const distanceM of [0.8, 1.2, 1.6]) {
		for (const direction of directions) {
			const x = clampPlacement(CENTER + Math.cos(direction.angle) * distanceM * 100, 'x');
			const y = clampPlacement(CENTER + Math.sin(direction.angle) * distanceM * 100, 'y');

			presets.push({
				value: `${direction.name.toLowerCase()}-${distanceM}`,
				label: `${direction.name} · ${distanceM.toFixed(1)} m`,
				x,
				y
			});
		}
	}

	return presets;
}

export const LAUNCHER_PRESETS = launcherPresets();

export function clampPlacement(value: number, _axis: 'x' | 'y'): number {
	const edge = ROBOT_SIZE / 2;
	return round(clamp(value, edge, FIELD_CM - edge), 1);
}

export function defaultPlacement() {
	const audience = LAUNCHER_PRESETS.find((preset) => preset.value === 'audience-1.2');

	return audience ? { x: audience.x, y: audience.y } : { x: CENTER, y: CENTER + 120 };
}

export function emptyLauncherState(): LauncherState {
	return {
		version: 1,
		session: DEFAULT_LAUNCHER_SESSION,
		piece: 'pollen',
		speed: DEFAULT_LAUNCH_SPEED,
		placement: defaultPlacement(),
		preset: 'audience-1.2',
		target: 'auto',
		trials: []
	};
}

export function newLauncherId(): string {
	return `l-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
}

export function isLauncherPiece(value: unknown): value is LauncherPiece {
	return value === 'pollen' || value === 'nectar';
}

function isTargetChoice(value: unknown): value is TargetChoice {
	return value === 'auto' || value === 'far' || value === 'audience';
}

/** Older trials have no target; they were scored against the field centre. */
function withTarget(trial: LauncherTrial): LauncherTrial {
	const finite = (value: unknown) => typeof value === 'number' && Number.isFinite(value);
	return finite(trial.targetX) && finite(trial.targetY)
		? trial
		: { ...trial, targetX: LEGACY_TARGET.x, targetY: LEGACY_TARGET.y };
}

function isTrial(value: unknown): value is LauncherTrial {
	if (!value || typeof value !== 'object') return false;
	const trial = value as Record<string, unknown>;

	return (
		typeof trial.id === 'string' &&
		typeof trial.session === 'string' &&
		isLauncherPiece(trial.piece) &&
		typeof trial.trial === 'number' &&
		Number.isFinite(trial.trial) &&
		typeof trial.x === 'number' &&
		Number.isFinite(trial.x) &&
		typeof trial.y === 'number' &&
		Number.isFinite(trial.y) &&
		typeof trial.rotation === 'number' &&
		Number.isFinite(trial.rotation) &&
		typeof trial.speed === 'number' &&
		Number.isFinite(trial.speed) &&
		typeof trial.createdAt === 'number' &&
		Number.isFinite(trial.createdAt)
	);
}

export function loadLauncherState(): LauncherState {
	try {
		const raw = localStorage.getItem(LAUNCHER_STORAGE_KEY);
		if (!raw) return emptyLauncherState();

		const parsed = JSON.parse(raw) as Record<string, unknown>;
		if (parsed.version !== 1 || !Array.isArray(parsed.trials)) return emptyLauncherState();

		const placement = parsed.placement as Record<string, unknown> | undefined;
		const x =
			placement && typeof placement.x === 'number' && Number.isFinite(placement.x)
				? clampPlacement(placement.x, 'x')
				: defaultPlacement().x;
		const y =
			placement && typeof placement.y === 'number' && Number.isFinite(placement.y)
				? clampPlacement(placement.y, 'y')
				: defaultPlacement().y;

		return {
			version: 1,
			session:
				typeof parsed.session === 'string' && parsed.session.trim()
					? parsed.session
					: DEFAULT_LAUNCHER_SESSION,
			piece: isLauncherPiece(parsed.piece) ? parsed.piece : 'pollen',
			speed:
				typeof parsed.speed === 'number' && Number.isFinite(parsed.speed)
					? round(clamp(parsed.speed, MIN_LAUNCH_SPEED, MAX_LAUNCH_SPEED), 0)
					: DEFAULT_LAUNCH_SPEED,
			placement: { x, y },
			preset: typeof parsed.preset === 'string' ? parsed.preset : 'custom',
			target: isTargetChoice(parsed.target) ? parsed.target : 'auto',
			trials: parsed.trials.filter(isTrial).map(withTarget)
		};
	} catch {
		return emptyLauncherState();
	}
}

export function saveLauncherState(state: LauncherState): void {
	try {
		localStorage.setItem(LAUNCHER_STORAGE_KEY, JSON.stringify(state));
	} catch {
		// Storage can be unavailable; calibration still works in memory.
	}
}

export function launcherSessionNames(trials: LauncherTrial[], current: string): string[] {
	const names = new Set(trials.map((trial) => trial.session).filter(Boolean));
	if (current.trim()) names.add(current.trim());

	return [...names].sort((a, b) => a.localeCompare(b));
}

export function nextLauncherTrial(trials: LauncherTrial[], session: string): number {
	let max = 0;

	for (const trial of trials) {
		if (trial.session === session && trial.trial > max) max = trial.trial;
	}

	return max + 1;
}

export function distance(from: Point, to: Point): number {
	return Math.hypot(to.x - from.x, to.y - from.y);
}

/** Field heading that points from `from` at `to`. */
export function bearing(from: Point, to: Point): number {
	return Math.atan2(to.y - from.y, to.x - from.x);
}

/** Distance from where a trial was shot to the CELL it aimed at. */
export function trialRange(trial: Pick<LauncherTrial, 'x' | 'y' | 'targetX' | 'targetY'>): number {
	return distance(trial, { x: trial.targetX, y: trial.targetY });
}

export type PlacementError = {
	/** How far the robot is from the box centre, along the aim direction. */
	along: number;
	/** Sideways offset from the box centre. */
	across: number;
	/** Robot heading minus the bearing to the target CELL. */
	heading: number;
	aligned: boolean;
};

/** How far the robot is from the placement box, in the frame that faces `target`. */
export function placementError(pose: Pose, placement: Point, target: Point): PlacementError {
	const aim = bearing(placement, target);
	const dx = pose.x - placement.x;
	const dy = pose.y - placement.y;
	const along = dx * Math.cos(aim) + dy * Math.sin(aim);
	const across = -dx * Math.sin(aim) + dy * Math.cos(aim);
	const heading = normalizeAngle(pose.rotation - aim);

	return {
		along,
		across,
		heading,
		aligned:
			Math.abs(along) <= PLACEMENT_TOLERANCE_CM &&
			Math.abs(across) <= PLACEMENT_TOLERANCE_CM &&
			Math.abs(heading) <= HEADING_TOLERANCE_RAD
	};
}

/**
 * Merge trials that describe nearly the same shot. Bucketing by position, speed and piece keeps
 * near-identical repeats from overweighting the regression, while shots from the same spot at a
 * meaningfully different speed stay separate samples.
 */
export function combineTrials(
	trials: LauncherTrial[],
	positionTolerance = POSITION_BUCKET_CM,
	speedTolerance = SPEED_BUCKET
): LauncherAggregate[] {
	const buckets = new Map<
		string,
		{
			piece: LauncherPiece;
			targetX: number;
			targetY: number;
			sx: number;
			sy: number;
			ss: number;
			count: number;
			ids: string[];
		}
	>();

	for (const trial of trials) {
		// Shots at different CELLS never merge, even from the same spot
		const key = [
			trial.piece,
			Math.round(trial.targetX),
			Math.round(trial.targetY),
			Math.round(trial.x / positionTolerance),
			Math.round(trial.y / positionTolerance),
			Math.round(trial.speed / speedTolerance)
		].join(':');
		const bucket = buckets.get(key);

		if (bucket) {
			bucket.sx += trial.x;
			bucket.sy += trial.y;
			bucket.ss += trial.speed;
			bucket.count++;
			bucket.ids.push(trial.id);
		} else {
			buckets.set(key, {
				piece: trial.piece,
				targetX: trial.targetX,
				targetY: trial.targetY,
				sx: trial.x,
				sy: trial.y,
				ss: trial.speed,
				count: 1,
				ids: [trial.id]
			});
		}
	}

	return [...buckets.values()]
		.map((bucket) => {
			const x = round(bucket.sx / bucket.count, 2);
			const y = round(bucket.sy / bucket.count, 2);
			return {
				piece: bucket.piece,
				x,
				y,
				targetX: bucket.targetX,
				targetY: bucket.targetY,
				range: trialRange({ x, y, targetX: bucket.targetX, targetY: bucket.targetY }),
				speed: round(bucket.ss / bucket.count, 1),
				count: bucket.count,
				trialIds: bucket.ids
			};
		})
		.sort((a, b) => a.range - b.range || a.speed - b.speed);
}

/**
 * Weighted least-squares fit of launcher speed against distance to the CELL aimed at.
 * Returns null until there are samples at two different distances.
 */
export function fitRegression(aggregates: LauncherAggregate[]): LauncherRegression | null {
	if (aggregates.length < 2) return null;

	let weight = 0;
	let sumDistance = 0;
	let sumDistance2 = 0;
	let sumSpeed = 0;
	let sumDistanceSpeed = 0;

	for (const sample of aggregates) {
		const distance = sample.range;
		const w = sample.count;

		weight += w;
		sumDistance += w * distance;
		sumDistance2 += w * distance * distance;
		sumSpeed += w * sample.speed;
		sumDistanceSpeed += w * distance * sample.speed;
	}

	const denominator = weight * sumDistance2 - sumDistance ** 2;
	if (Math.abs(denominator) < 1e-9) return null;

	const b = (weight * sumDistanceSpeed - sumDistance * sumSpeed) / denominator;
	const a = (sumSpeed - b * sumDistance) / weight;
	const meanSpeed = sumSpeed / weight;

	let squaredResidual = 0;
	let squaredTotal = 0;
	let minDistance = Number.POSITIVE_INFINITY;
	let maxDistance = Number.NEGATIVE_INFINITY;

	for (const sample of aggregates) {
		const distance = sample.range;
		const predicted = a + b * distance;
		const w = sample.count;

		squaredResidual += w * (sample.speed - predicted) ** 2;
		squaredTotal += w * (sample.speed - meanSpeed) ** 2;
		minDistance = Math.min(minDistance, distance);
		maxDistance = Math.max(maxDistance, distance);
	}

	return {
		a: round(a, 2),
		b: round(b, 4),
		r2: squaredTotal > 0 ? round(1 - squaredResidual / squaredTotal, 4) : 1,
		rmse: round(Math.sqrt(squaredResidual / weight), 2),
		samples: aggregates.length,
		minDistance: round(minDistance, 1),
		maxDistance: round(maxDistance, 1)
	};
}

export function predictSpeed(regression: LauncherRegression, distanceCm: number): number {
	return regression.a + regression.b * distanceCm;
}

export function launcherCsv(trials: LauncherTrial[]): string {
	const header = [
		'session',
		'trial',
		'piece',
		'x_cm',
		'y_cm',
		'rotation_rad',
		'target_x_cm',
		'target_y_cm',
		'distance_cm',
		'speed'
	].join(',');
	const lines = trials.map((trial) =>
		[
			csvCell(trial.session),
			csvCell(trial.trial),
			csvCell(trial.piece),
			csvCell(formatNumber(trial.x, 2)),
			csvCell(formatNumber(trial.y, 2)),
			csvCell(formatNumber(trial.rotation, 6)),
			csvCell(formatNumber(trial.targetX, 2)),
			csvCell(formatNumber(trial.targetY, 2)),
			csvCell(formatNumber(trialRange(trial), 2)),
			csvCell(formatNumber(trial.speed, 1))
		].join(',')
	);

	return [header, ...lines].join('\r\n');
}

export function launcherRegressionCsv(
	regression: LauncherRegression,
	aggregates: LauncherAggregate[]
): string {
	const header = [
		'model',
		'a',
		'b',
		'r2',
		'rmse',
		'samples',
		'target_x_cm',
		'target_y_cm',
		'distance_cm',
		'measured_speed',
		'predicted_speed',
		'count'
	].join(',');

	const row = (
		distance: number,
		measured: number | null,
		predicted: number,
		count: number | null,
		target: Point | null
	) =>
		[
			'linear',
			csvCell(formatNumber(regression.a, 2)),
			csvCell(formatNumber(regression.b, 4)),
			csvCell(formatNumber(regression.r2, 4)),
			csvCell(formatNumber(regression.rmse, 2)),
			csvCell(regression.samples),
			csvCell(target ? formatNumber(target.x, 2) : ''),
			csvCell(target ? formatNumber(target.y, 2) : ''),
			csvCell(formatNumber(distance, 2)),
			csvCell(measured === null ? '' : formatNumber(measured, 1)),
			csvCell(formatNumber(predicted, 1)),
			csvCell(count === null ? '' : count)
		].join(',');

	const lines = aggregates.map((sample) =>
		row(sample.range, sample.speed, predictSpeed(regression, sample.range), sample.count, {
			x: sample.targetX,
			y: sample.targetY
		})
	);

	// Add a smooth prediction curve, in 10 cm steps, for plotting or interpolation.
	const start = Math.floor(regression.minDistance / 10) * 10;
	const end = Math.ceil(regression.maxDistance / 10) * 10;
	const observed = new Set(lines);

	for (let distance = start; distance <= end; distance += 10) {
		const line = row(distance, null, predictSpeed(regression, distance), null, null);
		if (!observed.has(line)) {
			lines.push(line);
			observed.add(line);
		}
	}

	return [header, ...lines].join('\r\n');
}
