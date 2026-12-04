<script lang="ts">
	import {
		HEADING_TOLERANCE_RAD,
		PLACEMENT_TOLERANCE_CM,
		type PlacementError
	} from '$lib/launcher';

	/**
	 * The robot relative to its placement box, in the aim frame: the target CELL is up. The inner square is
	 * the position tolerance; the needle is the robot's heading, upright when aimed.
	 */
	let { error }: { error: PlacementError | null } = $props();

	const R = 40;
	/** Pixels per centimetre: the tolerance box fills the middle half of the gauge. */
	const K = R / 2 / PLACEMENT_TOLERANCE_CM;
	const limit = (value: number) => Math.max(-R + 6, Math.min(R - 6, value));

	const dot = $derived(error ? { x: limit(error.across * K), y: limit(-error.along * K) } : null);
	const tone = $derived(
		!error ? 'text-text-700' : error.aligned ? 'text-green-400' : 'text-yellow-300'
	);
	const headingDeg = $derived(error ? (error.heading * 180) / Math.PI : 0);
	const wedge = (HEADING_TOLERANCE_RAD * 180) / Math.PI;
</script>

<svg
	viewBox="{-R - 4} {-R - 10} {2 * R + 8} {2 * R + 14}"
	class="h-28 w-28 shrink-0 {tone}"
	role="img"
	aria-label={error ? (error.aligned ? 'Aligned' : 'Not aligned') : 'No position'}
>
	<!-- Target CELL direction -->
	<path d="M 0 {-R - 9} L 4 {-R - 3} L -4 {-R - 3} Z" class="fill-amber-400" />

	<rect
		x={-R}
		y={-R}
		width={2 * R}
		height={2 * R}
		rx="4"
		class="fill-background-900 stroke-primary-500/30"
	/>
	<line x1="0" x2="0" y1={-R} y2={R} class="stroke-primary-500/20" />
	<line y1="0" y2="0" x1={-R} x2={R} class="stroke-primary-500/20" />

	<rect
		x={-R / 2}
		y={-R / 2}
		width={R}
		height={R}
		rx="2"
		fill="currentColor"
		fill-opacity="0.12"
		stroke="currentColor"
		stroke-dasharray={error?.aligned ? undefined : '3 2'}
	/>

	{#if dot && error}
		<g transform="translate({dot.x} {dot.y})">
			<!-- Allowed heading wedge, then the robot's heading -->
			<path
				d="M 0 0 L {-22 * Math.sin((wedge * Math.PI) / 180)} {-22 *
					Math.cos((wedge * Math.PI) / 180)} A 22 22 0 0 1 {22 *
					Math.sin((wedge * Math.PI) / 180)} {-22 * Math.cos((wedge * Math.PI) / 180)} Z"
				fill="currentColor"
				fill-opacity="0.15"
			/>
			<line
				y2="-22"
				transform="rotate({headingDeg})"
				stroke="currentColor"
				stroke-width="2.5"
				stroke-linecap="round"
			/>
			<circle r="5" fill="currentColor" class="stroke-background-950" stroke-width="1.5" />
		</g>
	{/if}
</svg>
