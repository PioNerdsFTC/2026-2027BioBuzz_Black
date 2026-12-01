<script lang="ts">
	import { FIELD_CM, ROBOT_SIZE, type Program, type Selection } from '$lib/autonomous';

	let { program, selected }: { program: Program; selected: Selection } = $props();

	// Sizes are tuned on a 0-100 field; the viewBox is in centimetres
	const S = FIELD_CM / 100;
	const ARROW = `M ${-1.1 * S} ${-1 * S} L ${0.9 * S} 0 L ${-1.1 * S} ${1 * S}`;
	const deg = (radians: number) => (radians * 180) / Math.PI;

	const nodes = $derived([program.start, ...program.waypoints]);

	/** Each leg, split into its midpoint (for the direction arrow) and its drawable path. */
	const legs = $derived(
		nodes.slice(1).map((to, i) => {
			const from = nodes[i];
			return {
				x: (from.x + to.x) / 2,
				y: (from.y + to.y) / 2,
				angle: deg(Math.atan2(to.y - from.y, to.x - from.x)),
				points: `${from.x},${from.y} ${to.x},${to.y}`,
				long: Math.hypot(to.x - from.x, to.y - from.y) > 6 * S,
				intake: program.waypoints[i].intake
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
		<polyline
			points={leg.points}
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
