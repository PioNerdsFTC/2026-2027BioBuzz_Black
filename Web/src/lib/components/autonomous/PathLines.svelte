<script lang="ts">
	import {
		FIELD_CM,
		ROBOT_SIZE,
		curveHeading,
		curveLength,
		curvePath,
		curvePoint,
		type Program,
		type Selection
	} from '$lib/autonomous';

	let { program, selected }: { program: Program; selected: Selection } = $props();

	// Sizes are tuned on a 0-100 field; the viewBox is in centimetres
	const S = FIELD_CM / 100;
	const ARROW = `M ${-1.1 * S} ${-1 * S} L ${0.9 * S} 0 L ${-1.1 * S} ${1 * S}`;
	const deg = (radians: number) => (radians * 180) / Math.PI;

	const nodes = $derived([program.start, ...program.waypoints]);

	/** Which of `nodes` (the start, then each waypoint) is selected, or -1. */
	const selectedNode = $derived(selected === 'start' ? 0 : selected === null ? -1 : selected + 1);

	/** Each leg, split into its midpoint (for the direction arrow) and its drawable path. */
	const legs = $derived(
		nodes.slice(1).map((to, i) => {
			const from = nodes[i];
			const curve = program.waypoints[i].curve;
			const mid = curve
				? curvePoint(from, curve, to, 0.5)
				: { x: (from.x + to.x) / 2, y: (from.y + to.y) / 2 };

			return {
				x: mid.x,
				y: mid.y,
				angle: deg(
					curve ? curveHeading(from, curve, to, 0.5) : Math.atan2(to.y - from.y, to.x - from.x)
				),
				d: curve ? curvePath(from, curve, to) : `M ${from.x} ${from.y} L ${to.x} ${to.y}`,
				long:
					(curve ? curveLength(from, curve, to) : Math.hypot(to.x - from.x, to.y - from.y)) > 6 * S,
				intake: program.waypoints[i].intake,
				// Handles are shown for the legs touching the selected point
				guides: curve && (selectedNode === i || selectedNode === i + 1) ? { from, to, curve } : null
			};
		})
	);
</script>

<svg
	class="pointer-events-none absolute inset-0 h-full w-full"
	viewBox="0 0 {FIELD_CM} {FIELD_CM}"
	aria-hidden="true"
>
	<!-- Square tolerance boxes: a waypoint counts as reached within `tolerance` on each axis -->
	{#each program.waypoints as point, i}
		<rect
			x={point.x - point.tolerance}
			y={point.y - point.tolerance}
			width={point.tolerance * 2}
			height={point.tolerance * 2}
			class={selected === i
				? 'fill-accent-300/15 stroke-accent-300/60'
				: 'fill-none stroke-accent-300/25'}
			stroke-width={0.25 * S}
		/>
	{/each}

	{#each legs as leg}
		<path
			d={leg.d}
			fill="none"
			class={leg.intake ? 'stroke-yellow-300' : 'stroke-accent-200/80'}
			stroke-width={(leg.intake ? 0.7 : 0.45) * S}
			stroke-linejoin="round"
		/>

		{#if leg.long}
			<path
				d={ARROW}
				transform="translate({leg.x} {leg.y}) rotate({leg.angle})"
				fill="none"
				class={leg.intake ? 'stroke-yellow-300' : 'stroke-accent-200'}
				stroke-width={0.45 * S}
				stroke-linecap="round"
				stroke-linejoin="round"
			/>
		{/if}
	{/each}

	<!-- Curve handles: a line from each end of a curved leg to its control point -->
	{#each legs as leg}
		{#if leg.guides}
			<path
				d="M {leg.guides.from.x} {leg.guides.from.y} L {leg.guides.curve.x1} {leg.guides.curve
					.y1} M {leg.guides.to.x} {leg.guides.to.y} L {leg.guides.curve.x2} {leg.guides.curve.y2}"
				fill="none"
				class="stroke-accent-300/70"
				stroke-width={0.25 * S}
				stroke-dasharray="{0.8 * S} {0.6 * S}"
			/>
		{/if}
	{/each}

	<!-- Headings -->
	{#each nodes as node, i}
		{#if node.rotation !== undefined}
			<line
				transform="translate({node.x} {node.y}) rotate({deg(node.rotation)})"
				x2={i === 0 ? ROBOT_SIZE / 2 : 3 * S}
				class="stroke-accent-100"
				stroke-width={(i === 0 ? 0.6 : 0.45) * S}
				stroke-linecap="round"
			/>
		{/if}
	{/each}
</svg>
