import { clamp, round } from './autonomous';
import { csvCell, formatNumber } from './csv';
import {
	DEFAULT_LAUNCH_SPEED,
	LAUNCHER_PRESETS,
	MAX_LAUNCH_SPEED,
	MIN_LAUNCH_SPEED,
	POSITION_BUCKET_CM,
	SPEED_BUCKET,
	clampPlacement,
	defaultPlacement,
	trialRange,
	type TargetChoice
} from './launcher';

export type TurretTrial = {
	id: string;
	session: string;
	trial: number;
	x: number;
	y: number;
	rotation: number;
	targetX: number;
	targetY: number;
	/** Measured turret flywheel speed when the target was hit. */
	speed: number;
	/** Hood angle, from 0 to 1. */
	angle: number;
	/** Swivel tick offset from the aimbot's calculated position. */
	swivelOffset: number;
	createdAt: number;
};

export type TurretState = {
	version: 1;
	session: string;
	/** Target turret flywheel velocity. */
	speed: number;
	/** Hood angle, from 0 to 1. */
	angle: number;
	/** Swivel tick offset from the aimbot's calculated position. */
	swivelOffset: number;
	placement: { x: number; y: number };
	/** Name of the chosen placement preset, or "custom" after a field click. */
	preset: string;
	target: TargetChoice;
	trials: TurretTrial[];
};

export type TurretAggregate = {
	x: number;
	y: number;
	targetX: number;
	targetY: number;
	/** Distance from the robot to the CELL it aimed at. */
	range: number;
	speed: number;
	angle: number;
	swivelOffset: number;
	count: number;
	trialIds: string[];
};

export const TURRET_STORAGE_KEY = 'turret-calibration-v1';
export const DEFAULT_TURRET_SESSION = 'Turret 1';

export const DEFAULT_TURRET_SPEED = DEFAULT_LAUNCH_SPEED;
export const DEFAULT_TURRET_ANGLE = 0.5;
export const MIN_TURRET_ANGLE = 0;
export const MAX_TURRET_ANGLE = 1;
export const TURRET_ANGLE_STEP = 0.01;

export const DEFAULT_SWIVEL_OFFSET = 0;
export const MIN_SWIVEL_OFFSET = -500;
export const MAX_SWIVEL_OFFSET = 500;
export const SWIVEL_OFFSET_STEP = 5;

export function emptyTurretState(): TurretState {
	const preset = LAUNCHER_PRESETS.find((item) => item.value === 'audience-1.2');

	return {
		version: 1,
		session: DEFAULT_TURRET_SESSION,
		speed: DEFAULT_TURRET_SPEED,
		angle: DEFAULT_TURRET_ANGLE,
		swivelOffset: DEFAULT_SWIVEL_OFFSET,
		placement: defaultPlacement(),
		preset: preset?.value ?? 'custom',
		target: 'auto',
		trials: []
	};
}

export function newTurretId(): string {
	return `t-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 10)}`;
}

function isTargetChoice(value: unknown): value is TargetChoice {
	return value === 'auto' || value === 'far' || value === 'audience';
}

function isFiniteNumber(value: unknown): value is number {
	return typeof value === 'number' && Number.isFinite(value);
}

function isTrial(value: unknown): value is TurretTrial {
	if (!value || typeof value !== 'object') return false;
	const trial = value as Record<string, unknown>;

	return (
		typeof trial.id === 'string' &&
		typeof trial.session === 'string' &&
		isFiniteNumber(trial.trial) &&
		isFiniteNumber(trial.x) &&
		isFiniteNumber(trial.y) &&
		isFiniteNumber(trial.rotation) &&
		isFiniteNumber(trial.targetX) &&
		isFiniteNumber(trial.targetY) &&
		isFiniteNumber(trial.speed) &&
		isFiniteNumber(trial.angle) &&
		isFiniteNumber(trial.swivelOffset) &&
		isFiniteNumber(trial.createdAt)
	);
}

function clampSpeed(value: number): number {
	return round(clamp(value, MIN_LAUNCH_SPEED, MAX_LAUNCH_SPEED), 0);
}

function clampAngle(value: number): number {
	return round(clamp(value, MIN_TURRET_ANGLE, MAX_TURRET_ANGLE), 2);
}

export function clampSwivelOffset(value: number): number {
	const clamped = clamp(value, MIN_SWIVEL_OFFSET, MAX_SWIVEL_OFFSET);
	const snapped = Math.round(clamped / SWIVEL_OFFSET_STEP) * SWIVEL_OFFSET_STEP;
	return round(snapped, 0);
}

function clampTrial(trial: TurretTrial): TurretTrial {
	return {
		...trial,
		speed: round(clamp(trial.speed, MIN_LAUNCH_SPEED, MAX_LAUNCH_SPEED), 1),
		angle: clampAngle(trial.angle),
		swivelOffset: clampSwivelOffset(trial.swivelOffset)
	};
}

export function loadTurretState(): TurretState {
	try {
		const raw = localStorage.getItem(TURRET_STORAGE_KEY);
		if (!raw) return emptyTurretState();

		const parsed = JSON.parse(raw) as Record<string, unknown>;
		if (parsed.version !== 1 || !Array.isArray(parsed.trials)) return emptyTurretState();

		const placement = parsed.placement as Record<string, unknown> | undefined;
		const x =
			placement && isFiniteNumber(placement.x)
				? clampPlacement(placement.x, 'x')
				: defaultPlacement().x;
		const y =
			placement && isFiniteNumber(placement.y)
				? clampPlacement(placement.y, 'y')
				: defaultPlacement().y;

		return {
			version: 1,
			session:
				typeof parsed.session === 'string' && parsed.session.trim()
					? parsed.session
					: DEFAULT_TURRET_SESSION,
			speed: isFiniteNumber(parsed.speed) ? clampSpeed(parsed.speed) : DEFAULT_TURRET_SPEED,
			angle: isFiniteNumber(parsed.angle) ? clampAngle(parsed.angle) : DEFAULT_TURRET_ANGLE,
			swivelOffset: isFiniteNumber(parsed.swivelOffset)
				? clampSwivelOffset(parsed.swivelOffset)
				: DEFAULT_SWIVEL_OFFSET,
			placement: { x, y },
			preset: typeof parsed.preset === 'string' ? parsed.preset : 'custom',
			target: isTargetChoice(parsed.target) ? parsed.target : 'auto',
			trials: parsed.trials.filter(isTrial).map(clampTrial)
		};
	} catch {
		return emptyTurretState();
	}
}

export function saveTurretState(state: TurretState): void {
	try {
		localStorage.setItem(TURRET_STORAGE_KEY, JSON.stringify(state));
	} catch {
		// Storage can be unavailable; calibration still works in memory.
	}
}

export function turretSessionNames(trials: TurretTrial[], current: string): string[] {
	const names = new Set(trials.map((trial) => trial.session).filter(Boolean));
	if (current.trim()) names.add(current.trim());

	return [...names].sort((a, b) => a.localeCompare(b));
}

export function nextTurretTrial(trials: TurretTrial[], session: string): number {
	let max = 0;

	for (const trial of trials) {
		if (trial.session === session && trial.trial > max) max = trial.trial;
	}

	return max + 1;
}

/**
 * Merge trials that describe nearly the same shot. Bucketing by position, speed, hood angle and
 * swivel offset keeps near-identical repeats from overweighting the regression, while shots with
 * different settings never merge.
 */
export function combineTrials(
	trials: TurretTrial[],
	positionTolerance = POSITION_BUCKET_CM,
	speedTolerance = SPEED_BUCKET
): TurretAggregate[] {
	const buckets = new Map<
		string,
		{
			targetX: number;
			targetY: number;
			sx: number;
			sy: number;
			ss: number;
			sa: number;
			so: number;
			count: number;
			ids: string[];
		}
	>();

	for (const trial of trials) {
		// Shots at different CELLS never merge, even from the same spot
		const key = [
			Math.round(trial.targetX),
			Math.round(trial.targetY),
			Math.round(trial.x / positionTolerance),
			Math.round(trial.y / positionTolerance),
			Math.round(trial.speed / speedTolerance),
			Math.round(trial.angle / TURRET_ANGLE_STEP),
			Math.round(trial.swivelOffset / SWIVEL_OFFSET_STEP)
		].join(':');
		const bucket = buckets.get(key);

		if (bucket) {
			bucket.sx += trial.x;
			bucket.sy += trial.y;
			bucket.ss += trial.speed;
			bucket.sa += trial.angle;
			bucket.so += trial.swivelOffset;
			bucket.count++;
			bucket.ids.push(trial.id);
		} else {
			buckets.set(key, {
				targetX: trial.targetX,
				targetY: trial.targetY,
				sx: trial.x,
				sy: trial.y,
				ss: trial.speed,
				sa: trial.angle,
				so: trial.swivelOffset,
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
				x,
				y,
				targetX: bucket.targetX,
				targetY: bucket.targetY,
				range: trialRange({ x, y, targetX: bucket.targetX, targetY: bucket.targetY }),
				speed: round(bucket.ss / bucket.count, 1),
				angle: round(bucket.sa / bucket.count, 2),
				swivelOffset: round(bucket.so / bucket.count, 0),
				count: bucket.count,
				trialIds: bucket.ids
			};
		})
		.sort(
			(a, b) =>
				a.range - b.range ||
				a.speed - b.speed ||
				a.angle - b.angle ||
				a.swivelOffset - b.swivelOffset
		);
}

export function turretCsv(trials: TurretTrial[]): string {
	const header = [
		'session',
		'trial',
		'distance_cm',
		'speed',
		'angle',
		'swivel_offset_ticks',
		'x_cm',
		'y_cm',
		'rotation_rad'
	].join(',');
	const lines = trials.map((trial) =>
		[
			csvCell(trial.session),
			csvCell(trial.trial),
			csvCell(formatNumber(trialRange(trial), 2)),
			csvCell(formatNumber(trial.speed, 1)),
			csvCell(formatNumber(trial.angle, 2)),
			csvCell(formatNumber(trial.swivelOffset, 0)),
			csvCell(formatNumber(trial.x, 2)),
			csvCell(formatNumber(trial.y, 2)),
			csvCell(formatNumber(trial.rotation, 6))
		].join(',')
	);

	return [header, ...lines].join('\r\n');
}
