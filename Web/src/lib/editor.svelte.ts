import {
	allianceOf,
	emptyProgram,
	loadLocalProgram,
	mirrorProgram,
	DEFAULT_TOLERANCE,
	type Alliance,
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
		this.selected = null;
	}

	moveWaypoint(index: number, offset: number) {
		const waypoints = this.program.waypoints;
		const target = index + offset;
		if (target < 0 || target >= waypoints.length) return;

		[waypoints[index], waypoints[target]] = [waypoints[target], waypoints[index]];
		this.selected = target;
	}
}

export const editor = new AutonomousEditor();
