import {
	allianceOf,
	clamp,
	clampStart,
	defaultCurve,
	emptyProgram,
	loadLocalProgram,
	mirrorProgram,
	DEFAULT_TOLERANCE,
	type Alliance,
	type Curve,
	type Program,
	type Selection
} from './autonomous';

/** The autonomous program being edited, shared by the field overlay and the path editor. */
class AutonomousEditor {
	program = $state<Program>(loadLocalProgram());
	selected = $state<Selection>(null);
	alliance = $state<Alliance>('red');
	/** Show the start footprint on the live field, e.g. before re-zeroing the robot there. */
	previewStart = $state(false);

	constructor() {
		this.alliance = allianceOf(this.program);
	}

	replace(program: Program) {
		this.program = program;
		this.alliance = allianceOf(program);
		this.selected = null;
	}

	clear() {
		this.replace(emptyProgram(this.alliance));
	}

	/** Switches sides, carrying the whole path across to the other alliance's half. */
	setAlliance(alliance: Alliance) {
		if (alliance === this.alliance) return;

		this.program = mirrorProgram($state.snapshot(this.program));
		this.alliance = alliance;
	}

	toggle(selection: Selection) {
		this.selected = this.selected === selection ? null : selection;
	}

	/** Adds a waypoint at `at`, or on top of the last one so it can be dragged away. */
	addWaypoint(at?: { x: number; y: number }) {
		const waypoints = this.program.waypoints;
		const last = waypoints.at(-1);

		waypoints.push({
			x: at?.x ?? last?.x ?? this.program.start.x,
			y: at?.y ?? last?.y ?? this.program.start.y,
			tolerance: last?.tolerance ?? DEFAULT_TOLERANCE,
			rotation: at ? undefined : last?.rotation,
			intake: last?.intake ?? false,
			actions: []
		});
		this.selected = waypoints.length - 1;
	}

	removeWaypoint(index: number) {
		this.program.waypoints.splice(index, 1);
		// The waypoint now at `index` is reached from a different place, so its curve no longer fits
		this.straighten(index);
		this.selected = null;
	}

	/** Where the leg arriving at waypoint `index` begins: the previous waypoint, or the start. */
	private legStart(index: number) {
		return index === 0 ? this.program.start : this.program.waypoints[index - 1];
	}

	/** Makes the legs arriving at the given waypoints straight lines. */
	private straighten(...indexes: number[]) {
		for (const index of indexes) {
			const point = this.program.waypoints[index];
			if (point) delete point.curve;
		}
	}

	/** Curves or straightens the leg arriving at a waypoint. */
	toggleCurve(index: number) {
		const point = this.program.waypoints[index];
		if (!point) return;

		if (point.curve) delete point.curve;
		else point.curve = defaultCurve(this.legStart(index), point);
	}

	/** The curve of the leg arriving at a waypoint, for the editor to bind its fields to. */
	curveOf(index: number): Curve | undefined {
		return this.program.waypoints[index]?.curve;
	}

	/** Sets one control point of the curve arriving at a waypoint, kept on the field. */
	setHandle(index: number, handle: 1 | 2, at: { x?: number; y?: number }) {
		const curve = this.program.waypoints[index]?.curve;
		if (!curve) return;

		if (at.x !== undefined && Number.isFinite(at.x)) curve[`x${handle}`] = clamp(at.x);
		if (at.y !== undefined && Number.isFinite(at.y)) curve[`y${handle}`] = clamp(at.y);
	}

	/**
	 * Moves the start or a waypoint. Its curve handles go with it, so the curve keeps its shape
	 * around the moved point: the far handle of the leg arriving there, and the near handle of the
	 * leg leaving it.
	 */
	moveNode(node: 'start' | number, to: { x?: number; y?: number }) {
		const target = node === 'start' ? this.program.start : this.program.waypoints[node];
		if (!target) return;

		const place = (value: number | undefined, current: number) => {
			if (value === undefined || !Number.isFinite(value)) return current;
			return node === 'start' ? clampStart(value) : clamp(value);
		};

		const x = place(to.x, target.x);
		const y = place(to.y, target.y);
		const dx = x - target.x;
		const dy = y - target.y;
		if (dx === 0 && dy === 0) return;

		// Assign the exact values rather than adding the deltas, so no float error creeps in
		target.x = x;
		target.y = y;

		const next = node === 'start' ? 0 : node + 1;
		const arriving = node === 'start' ? undefined : this.program.waypoints[node].curve;
		const leaving = this.program.waypoints[next]?.curve;

		if (arriving) {
			arriving.x2 = clamp(arriving.x2 + dx);
			arriving.y2 = clamp(arriving.y2 + dy);
		}
		if (leaving) {
			leaving.x1 = clamp(leaving.x1 + dx);
			leaving.y1 = clamp(leaving.y1 + dy);
		}
	}

	moveWaypoint(index: number, offset: number) {
		const waypoints = this.program.waypoints;
		const target = index + offset;
		if (target < 0 || target >= waypoints.length) return;

		[waypoints[index], waypoints[target]] = [waypoints[target], waypoints[index]];

		// Every leg that now begins or ends somewhere else loses its curve
		const low = Math.min(index, target);
		const high = Math.max(index, target);
		this.straighten(low, low + 1, high, high + 1);
		this.selected = target;
	}
}

export const editor = new AutonomousEditor();
