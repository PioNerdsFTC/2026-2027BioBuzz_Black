import type { IconName } from '$lib/components/Icon.svelte';

/**
 * Actions run in order once the robot reaches a waypoint (or before it moves, for the start).
 * Mirrors `AutonomousProgram.java`.
 */
export type Action =
	| { type: 'shoot'; piece: Piece; count: number; speed: number }
	| { type: 'aimbot'; piece: Piece; count: number; power: number }
	| { type: 'intake'; duration: number }
	| { type: 'wait'; duration: number }
	| { type: 'flower_on' }
	| { type: 'flower_off' };

export type Piece = 'pollen';

export type ActionType = Action['type'];

/** A position on the field, in centimetres. */
export type Point = { x: number; y: number };

/**
 * Control points of a leg's cubic Bézier curve, in centimetres: (x1, y1) pulls the path away from
 * where the leg begins and (x2, y2) pulls it toward where the leg ends.
 */
export type Curve = { x1: number; y1: number; x2: number; y2: number };

/**
 * A single autonomous waypoint, in centimetres on both axes.
 * The robot considers a waypoint reached once it is within `tolerance` on each axis.
 */
export type Waypoint = {
	x: number;
	y: number;
	tolerance: number;
	/**
	 * Bends the leg that arrives at this waypoint (from the previous waypoint, or the start) into
	 * a cubic Bézier curve. Undefined drives a straight line.
	 */
	curve?: Curve;
	/** Target heading in radians, or undefined to keep the current heading. */
	rotation?: number;
	/** Run the intake while driving to this waypoint. */
	intake: boolean;
	actions: Action[];
};

export type Program = {
	/** Positions are in centimetres; headings are in radians. */
	units: 'cm';
	start: { x: number; y: number; rotation?: number };
	startActions: Action[];
	waypoints: Waypoint[];
};

/** Either the start position or a waypoint index. */
export type Selection = 'start' | number | null;

export type Alliance = 'red' | 'blue';

/** A field pose: centimetres from the red/far corner, heading in radians (0 faces +x, the blue wall). */
export type Pose = { x: number; y: number; rotation: number };

/** Field width and depth in centimetres. */
export const FIELD_CM = 365.75;

/** 1 inch in centimetres. */
export const INCH = 2.54;

/** Robots must fit in an 18 in. cube. */
export const ROBOT_SIZE = 18 * INCH;

/** Distance from any field edge to the field centre, in centimetres. */
export const CENTER = FIELD_CM / 2;

/** Size of one legacy 0-100 Coordination unit, used to migrate saved programs. */
export const LEGACY_UNIT = FIELD_CM / 100;

export const MAX_DURATION_MS = 30000;
export const MAX_SHOTS = 8;

/** Launcher motor power for an aimbot shot, 0-1. */
export const MAX_POWER = 1;

/** Largest waypoint tolerance, in centimetres. */
export const MAX_TOLERANCE = FIELD_CM / 2;

/**
 * Starting positions touching the alliance wall, outside the LOADING ZONE.
 * These replace Coordination's defaults once uploaded.
 */
export const START_POSITIONS: Record<Alliance, { x: number; y: number }> = {
	red: { x: round(ROBOT_SIZE / 2), y: round(0.915 * FIELD_CM) },
	blue: { x: round(FIELD_CM - ROBOT_SIZE / 2), y: round(0.085 * FIELD_CM) }
};

/** Two legacy Coordination units, preserving the previous default. */
export const DEFAULT_TOLERANCE = round(2 * LEGACY_UNIT, 2);

/** Default start heading: face the center of the field from the given position. */
export function headingToCenter(x: number, y: number): number {
	return 0.0;
}

export function defaultStartRotation(alliance: Alliance): number {
	const start = START_POSITIONS[alliance];
	return headingToCenter(start.x, start.y);
}

export const ACTION_LABELS: Record<ActionType, string> = {
	shoot: 'Shoot',
	aimbot: 'Aimbot',
	intake: 'Intake',
	wait: 'Wait',
	flower_on: 'Flower on',
	flower_off: 'Flower off'
};

export const ACTION_ICONS: Record<ActionType, IconName> = {
	shoot: 'launcher',
	aimbot: 'aimbot',
	intake: 'intake',
	wait: 'wait',
	flower_on: 'flower',
	flower_off: 'flower'
};

const STORAGE_KEY = 'autonomous-program';
const LEGACY_STORAGE_KEY = 'autonomous-path';

export function clamp(value: number, min = 0, max = FIELD_CM): number {
	return Math.min(max, Math.max(min, value));
}

/** Keep the robot footprint inside the field. */
export function clampStart(value: number): number {
	return round(clamp(value, ROBOT_SIZE / 2, FIELD_CM - ROBOT_SIZE / 2), 1);
}

export function round(value: number, digits = 2): number {
	const factor = 10 ** digits;
	return Math.round(value * factor) / factor;
}

/** Wrap an angle to [-pi, pi]. */
export function normalizeAngle(angle: number): number {
	const twoPi = 2 * Math.PI;
	return ((((angle + Math.PI) % twoPi) + twoPi) % twoPi) - Math.PI;
}

/**
 * A starting curve for a leg: both control points bowed to one side of the straight line, so the
 * curve is visible and the handles can be grabbed. Picks the side that keeps them on the field.
 */
export function defaultCurve(from: Point, to: Point): Curve {
	const dx = to.x - from.x;
	const dy = to.y - from.y;
	const length = Math.hypot(dx, dy);

	// Unit normal to the leg; arbitrary when the leg has no length
	const nx = length > 0 ? -dy / length : 0;
	const ny = length > 0 ? dx / length : 1;
	const bow = Math.max(length * 0.2, 10);

	const build = (side: number): Curve => ({
		x1: from.x + dx / 3 + nx * bow * side,
		y1: from.y + dy / 3 + ny * bow * side,
		x2: from.x + (2 * dx) / 3 + nx * bow * side,
		y2: from.y + (2 * dy) / 3 + ny * bow * side
	});
	const onField = (curve: Curve) =>
		[curve.x1, curve.y1, curve.x2, curve.y2].every((value) => value >= 0 && value <= FIELD_CM);

	const curve = [build(1), build(-1)].find(onField) ?? build(1);

	return {
		x1: round(clamp(curve.x1), 2),
		y1: round(clamp(curve.y1), 2),
		x2: round(clamp(curve.x2), 2),
		y2: round(clamp(curve.y2), 2)
	};
}

/** The point a fraction `t` (0-1) of the way along the Bézier parameter of a leg. */
export function curvePoint(from: Point, curve: Curve, to: Point, t: number): Point {
	const u = 1 - t;
	const a = u * u * u;
	const b = 3 * u * u * t;
	const c = 3 * u * t * t;
	const d = t * t * t;

	return {
		x: a * from.x + b * curve.x1 + c * curve.x2 + d * to.x,
		y: a * from.y + b * curve.y1 + c * curve.y2 + d * to.y
	};
}

/** Direction of travel along a leg's curve at parameter `t`, in radians (0 faces +x). */
export function curveHeading(from: Point, curve: Curve, to: Point, t: number): number {
	const u = 1 - t;
	const dx =
		3 * u * u * (curve.x1 - from.x) +
		6 * u * t * (curve.x2 - curve.x1) +
		3 * t * t * (to.x - curve.x2);
	const dy =
		3 * u * u * (curve.y1 - from.y) +
		6 * u * t * (curve.y2 - curve.y1) +
		3 * t * t * (to.y - curve.y2);

	// A cusp has no direction; fall back to the straight line
	return Math.hypot(dx, dy) < 1e-9 ? Math.atan2(to.y - from.y, to.x - from.x) : Math.atan2(dy, dx);
}

/** Length of a leg's curve in centimetres (a 32-step polyline: well within a millimetre). */
export function curveLength(from: Point, curve: Curve, to: Point): number {
	const steps = 32;
	let length = 0;
	let last: Point = from;

	for (let i = 1; i <= steps; i++) {
		const point = curvePoint(from, curve, to, i / steps);
		length += Math.hypot(point.x - last.x, point.y - last.y);
		last = point;
	}

	return length;
}

/** SVG path data for a leg's curve. */
export function curvePath(from: Point, curve: Curve, to: Point): string {
	return `M ${from.x} ${from.y} C ${curve.x1} ${curve.y1}, ${curve.x2} ${curve.y2}, ${to.x} ${to.y}`;
}

export function defaultAction(type: ActionType, previous?: Action): Action {
	switch (type) {
		case 'shoot':
			// Repeat the last shot's settings, since consecutive shots usually match
			return previous?.type === 'shoot'
				? { ...previous }
				: { type, piece: 'pollen', count: 1, speed: 0 };
		case 'aimbot':
			// Aimbot has no angle control: the robot aims, the user only sets launcher power
			return previous?.type === 'aimbot'
				? { ...previous }
				: { type, piece: 'pollen', count: 1, power: 0.8 };
		case 'intake':
			return { type, duration: 1000 };
		case 'wait':
			return { type, duration: 500 };
		case 'flower_on':
		case 'flower_off':
			return { type };
	}
}

/** Red starts on the left (x < centre), blue on the right. */
export function allianceOf(program: Program): Alliance {
	return program.start.x < CENTER ? 'red' : 'blue';
}

export function emptyProgram(alliance: Alliance = 'red'): Program {
	return {
		units: 'cm',
		start: { ...START_POSITIONS[alliance], rotation: defaultStartRotation(alliance) },
		startActions: [],
		waypoints: []
	};
}

/**
 * The same program for the other alliance. The field is symmetric under a half turn about its
 * centre (alliance areas, LOADING ZONES and GARDENS all swap), so every point and heading rotates
 * by 180°.
 */
export function mirrorProgram(program: Program): Program {
	const flip = (value: number) => round(FIELD_CM - value, 2);
	const turn = (rotation?: number) =>
		rotation === undefined ? undefined : normalizeAngle(rotation + Math.PI);

	return {
		...program,
		start: {
			x: clampStart(flip(program.start.x)),
			y: clampStart(flip(program.start.y)),
			rotation: turn(program.start.rotation)
		},
		waypoints: program.waypoints.map((point) => ({
			...point,
			x: flip(point.x),
			y: flip(point.y),
			rotation: turn(point.rotation),
			...(point.curve && {
				curve: {
					x1: flip(point.curve.x1),
					y1: flip(point.curve.y1),
					x2: flip(point.curve.x2),
					y2: flip(point.curve.y2)
				}
			})
		}))
	};
}

export function describeAction(action: Action): string {
	switch (action.type) {
		case 'shoot':
			return `Shoot ${action.count} ${action.piece} @ ${action.speed > 0 ? action.speed : 'default speed'}`;
		case 'aimbot':
			return `Aimbot ${action.count} ${action.piece} @ ${Math.round(action.power * 100)}%`;
		case 'intake':
			return `Intake ${action.duration / 1000}s`;
		case 'wait':
			return `Wait ${action.duration / 1000}s`;
		case 'flower_on':
			return 'Flower on';
		case 'flower_off':
			return 'Flower off';
	}
}

function isNumber(value: unknown): value is number {
	return typeof value === 'number' && Number.isFinite(value);
}

function isAction(value: unknown): value is Action {
	if (!value || typeof value !== 'object') return false;
	const action = value as Record<string, unknown>;

	switch (action.type) {
		case 'shoot':
			return action.piece === 'pollen' && isNumber(action.count) && isNumber(action.speed);
		case 'aimbot':
			return action.piece === 'pollen' && isNumber(action.count) && isNumber(action.power);
		case 'intake':
		case 'wait':
			return isNumber(action.duration);
		case 'flower_on':
		case 'flower_off':
			return true;
		default:
			return false;
	}
}

function parseActions(value: unknown): Action[] {
	if (!Array.isArray(value)) return [];

	// Programs saved before shots took a launcher speed carry a hood `angle` instead; fall back
	// to the launcher's default speed rather than dropping the shot.
	return value
		.map((action) =>
			action?.type === 'shoot' && !isNumber(action.speed) && isNumber(action.angle)
				? { type: 'shoot', piece: action.piece, count: action.count, speed: 0 }
				: action
		)
		.filter(isAction);
}

/** A usable curve, or undefined (a straight leg) when it is missing or malformed. */
function parseCurve(value: unknown, scale: number): Curve | undefined {
	if (!value || typeof value !== 'object') return undefined;
	const curve = value as Record<string, unknown>;

	if (![curve.x1, curve.y1, curve.x2, curve.y2].every(isNumber)) return undefined;

	return {
		x1: clamp((curve.x1 as number) * scale),
		y1: clamp((curve.y1 as number) * scale),
		x2: clamp((curve.x2 as number) * scale),
		y2: clamp((curve.y2 as number) * scale)
	};
}

function parseWaypoint(value: unknown, scale = 1): Waypoint | null {
	if (!value || typeof value !== 'object') return null;
	const point = value as Record<string, unknown>;

	if (!isNumber(point.x) || !isNumber(point.y) || !isNumber(point.tolerance)) return null;

	const curve = parseCurve(point.curve, scale);

	return {
		x: clamp(point.x * scale),
		y: clamp(point.y * scale),
		tolerance: clamp(point.tolerance * scale, 0.1, MAX_TOLERANCE),
		...(curve && { curve }),
		rotation: isNumber(point.rotation) ? normalizeAngle(point.rotation) : undefined,
		intake: point.intake === true,
		actions: parseActions(point.actions)
	};
}

/** Accepts programs, and bare waypoint arrays from older saves. Returns null if unusable. */
export function parseProgram(value: unknown, alliance: Alliance = 'red'): Program | null {
	if (Array.isArray(value)) {
		return {
			...emptyProgram(alliance),
			waypoints: value
				.map((point) => parseWaypoint(point, LEGACY_UNIT))
				.filter((point) => point !== null)
		};
	}

	if (!value || typeof value !== 'object') return null;
	const json = value as Record<string, unknown>;
	if (!Array.isArray(json.waypoints)) return null;

	// Programs saved before the switch to centimetres have no units; scale their coordinates.
	const scale = json.units === 'cm' ? 1 : LEGACY_UNIT;
	const start = json.start as Record<string, unknown> | null | undefined;

	let startPose = {
		...START_POSITIONS[alliance],
		rotation: defaultStartRotation(alliance)
	};

	if (start && isNumber(start.x) && isNumber(start.y)) {
		const x = clampStart(start.x * scale);
		const y = clampStart(start.y * scale);

		startPose = {
			x,
			y,
			rotation: isNumber(start.rotation) ? normalizeAngle(start.rotation) : headingToCenter(x, y)
		};
	}

	return {
		units: 'cm',
		start: startPose,
		startActions: parseActions(json.startActions),
		waypoints: json.waypoints
			.map((point) => parseWaypoint(point, scale))
			.filter((point) => point !== null)
	};
}

export async function fetchProgram(alliance: Alliance): Promise<Program> {
	const response = await fetch('/dashboard/api/autonomous/get-path');
	if (!response.ok) throw new Error(`Robot responded with ${response.status}`);

	const program = parseProgram(await response.json(), alliance);
	if (!program) throw new Error('Malformed program from robot');

	return program;
}

export async function uploadProgram(program: Program): Promise<void> {
	const response = await fetch('/dashboard/api/autonomous/set-path', {
		method: 'POST',
		headers: { 'Content-Type': 'application/json' },
		body: JSON.stringify(program)
	});

	if (!response.ok)
		throw new Error((await response.text()) || `Robot responded with ${response.status}`);
}

export function loadLocalProgram(): Program {
	for (const key of [STORAGE_KEY, LEGACY_STORAGE_KEY]) {
		try {
			const program = parseProgram(JSON.parse(localStorage.getItem(key) ?? 'null'));
			if (program) return program;
		} catch {
			// fall through to the next key
		}
	}

	return emptyProgram();
}

export function saveLocalProgram(program: Program) {
	localStorage.setItem(STORAGE_KEY, JSON.stringify(program));
}
