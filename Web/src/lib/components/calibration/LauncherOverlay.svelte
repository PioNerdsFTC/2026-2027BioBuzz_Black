<script lang="ts">
	import { FIELD_CM, ROBOT_SIZE } from '$lib/autonomous';
	import {
		bearing as bearingBetween,
		distance,
		CELL_LABELS,
		PIECE_FILLS,
		PLACEMENT_TOLERANCE_CM,
		placementError
	} from '$lib/launcher';
	import { editor } from '$lib/editor.svelte';
	import { CELLS } from '$lib/field';
	import { launcherCalibration } from '$lib/launcher.svelte';
	import { robot } from '$lib/robot.svelte';
	import { settings } from '$lib/settings.svelte';

	const launcher = launcherCalibration;
	const S = FIELD_CM / 100;

	const placement = $derived(launcher.data.placement);
	const target = $derived(launcher.target);
	const bearing = $derived(bearingBetween(placement, target));
	/** The alliance's two CELLS; clicking one aims at it. */
	const cells = $derived(CELLS.filter((cell) => cell.alliance === editor.alliance));
	const bearingDegrees = $derived((bearing * 180) / Math.PI);
	const box = $derived(ROBOT_SIZE + 2 * PLACEMENT_TOLERANCE_CM);
	const error = $derived(robot.hasPose ? placementError(robot.pose, placement, target) : null);
	const aligned = $derived(error?.aligned === true);
	const zoneClass = $derived(
		aligned ? 'stroke-green-400 fill-green-500/15' : 'stroke-yellow-300/80 fill-yellow-400/10'
	);

	function place(event: MouseEvent) {
		const rect = (event.currentTarget as HTMLElement).getBoundingClientRect();
		const x = ((event.clientX - rect.left) / rect.width) * FIELD_CM;
		const y = ((event.clientY - rect.top) / rect.height) * FIELD_CM;

		launcher.setPlacement(x, y);
	}
</script>

<button
	type="button"
	class="absolute inset-0 cursor-crosshair bg-transparent"
	aria-label="Place the launcher calibration box here"
	title="Click to place the box"
	onclick={place}
></button>

<svg
	class="pointer-events-none absolute inset-0 h-full w-full overflow-visible"
	viewBox="0 0 {FIELD_CM} {FIELD_CM}"
	aria-hidden="true"
>
	<!-- Aim line from the placement spot to the target CELL -->
	<line
		x1={placement.x}
		y1={placement.y}
		x2={target.x}
		y2={target.y}
		class="stroke-amber-400/50"
		stroke-width={0.35 * S}
		stroke-dasharray="{1.3 * S} {0.9 * S}"
	/>

	<!-- Target CELL -->
	<circle
		cx={target.x}
		cy={target.y}
		r={2.2 * S}
		class="fill-amber-500/15 stroke-amber-400"
		stroke-width={0.4 * S}
	/>
	<line
		x1={target.x - 3 * S}
		y1={target.y}
		x2={target.x + 3 * S}
		y2={target.y}
		class="stroke-amber-400/80"
		stroke-width={0.3 * S}
	/>
	<line
		x1={target.x}
		y1={target.y - 3 * S}
		x2={target.x}
		y2={target.y + 3 * S}
		class="stroke-amber-400/80"
		stroke-width={0.3 * S}
	/>

	<!-- Recorded valid speeds -->
	{#each launcher.trials as trial (trial.id)}
		<circle
			cx={trial.x}
			cy={trial.y}
			r={0.9 * S}
			class={trial.piece === 'pollen' ? 'fill-yellow-300/60' : 'fill-orange-400/60'}
		/>
	{/each}

	<!-- Box where the robot should sit, rotated to face the HIVE -->
	<g transform="translate({placement.x} {placement.y}) rotate({bearingDegrees})">
		<rect
			x={-box / 2}
			y={-box / 2}
			width={box}
			height={box}
			rx={1.2 * S}
			class="{zoneClass} transition-colors"
			stroke-width={0.45 * S}
			stroke-dasharray={aligned ? undefined : `${1.2 * S} ${0.7 * S}`}
		/>
		<rect
			x={-ROBOT_SIZE / 2}
			y={-ROBOT_SIZE / 2}
			width={ROBOT_SIZE}
			height={ROBOT_SIZE}
			rx={0.9 * S}
			class="fill-none stroke-text-500/50"
			stroke-width={0.25 * S}
		/>
		<line
			x1={box / 2}
			y1="0"
			x2={box / 2 + 2.2 * S}
			y2="0"
			class={aligned ? 'stroke-green-400' : 'stroke-yellow-300/80'}
			stroke-width={0.5 * S}
			stroke-linecap="round"
		/>
		<path
			d="M {box / 2 + 2.2 * S} 0 L {box / 2 + 1 * S} {-0.9 * S} L {box / 2 + 1 * S} {0.9 * S} Z"
			class={aligned ? 'fill-green-400' : 'fill-yellow-300/80'}
		/>
	</g>

	<!-- Range readout next to the box -->
	<text
		x={placement.x}
		y={placement.y + box / 2 + 3 * S}
		text-anchor="middle"
		class={aligned ? 'fill-green-400' : 'fill-yellow-300/80'}
		font-size={2.1 * S}
	>
		{settings.length(distance(placement, target), 0)}
		{settings.suffix}
	</text>
</svg>

<!-- Practice spots: pick one instead of placing the box by hand -->
{#each launcher.presets as preset (preset.value)}
	<button
		type="button"
		aria-label="Use spot {preset.label}"
		title={preset.label}
		style="left: {(preset.x / FIELD_CM) * 100}%; top: {(preset.y / FIELD_CM) * 100}%;"
		class="absolute h-3 w-3 -translate-x-1/2 -translate-y-1/2 rounded-full border transition
			{launcher.data.preset === preset.value
			? 'border-text-50 bg-text-50'
			: 'border-amber-300/70 bg-background-950/60 hover:scale-150 hover:bg-amber-300'}"
		onclick={() => launcher.usePreset(preset.value)}
	></button>
{/each}

<!-- Alliance CELLS: click one to aim at it (Auto in the panel picks the nearer) -->
{#each cells as cell (cell.side)}
	<button
		type="button"
		aria-label="Aim at the {CELL_LABELS[cell.side]} cell"
		aria-pressed={target.side === cell.side}
		title="{CELL_LABELS[cell.side]} cell{launcher.data.target === 'auto' ? ' · auto' : ''}"
		style="left: {(cell.x / FIELD_CM) * 100}%; top: {(cell.y / FIELD_CM) *
			100}%; width: {(cell.width / FIELD_CM) * 100}%; height: {(cell.height / FIELD_CM) * 100}%;"
		class="absolute rounded-sm border-2 transition
			{target.side === cell.side ? 'border-amber-400' : 'border-transparent hover:border-amber-400/50'}"
		onclick={() => (launcher.data.target = cell.side)}
	></button>
{/each}
