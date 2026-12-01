<script lang="ts">
	import { normalizeAngle } from '$lib/autonomous';

	let { rotation, aligned }: { rotation: number; aligned: boolean } = $props();

	const R = 80;
	const angle = $derived(normalizeAngle(rotation));
	const deg = $derived((angle * 180) / Math.PI);

	const point = (radians: number, radius = R) =>
		`${radius * Math.cos(radians)} ${radius * Math.sin(radians)}`;

	/** The short way from the target (0) to the current heading; positive is clockwise on screen. */
	const arc = $derived(`M ${point(0)} A ${R} ${R} 0 0 ${angle > 0 ? 1 : 0} ${point(angle)}`);
	const ticks = Array.from({ length: 24 }, (_, i) => (i * Math.PI) / 12);
</script>

<svg
	viewBox="-100 -100 200 200"
	class="h-48 w-48"
	role="img"
	aria-label="Heading {deg.toFixed(1)}°"
>
	<circle r={R} class="fill-background-900 stroke-primary-500/40" stroke-width="1.5" />

	{#each ticks as tick, i}
		<line
			x1={(R - (i % 6 === 0 ? 10 : 5)) * Math.cos(tick)}
			y1={(R - (i % 6 === 0 ? 10 : 5)) * Math.sin(tick)}
			x2={R * Math.cos(tick)}
			y2={R * Math.sin(tick)}
			class="stroke-text-800"
			stroke-width="1.5"
		/>
	{/each}

	<!-- Error between target and heading -->
	{#if !aligned}
		<path d={arc} fill="none" class="stroke-yellow-400" stroke-width="6" stroke-linecap="round" />
	{/if}

	<!-- Target: 0 rad, facing the blue wall -->
	<path
		d="M {R + 4} 0 L {R + 14} -7 L {R + 14} 7 Z"
		class={aligned ? 'fill-green-400' : 'fill-accent-300'}
	/>

	<!-- The robot and its heading -->
	<g transform="rotate({deg})">
		<line
			x2={R - 14}
			class={aligned ? 'stroke-green-400' : 'stroke-text-100'}
			stroke-width="4"
			stroke-linecap="round"
		/>
		<rect x="-16" y="-16" width="32" height="32" rx="5" class="fill-primary-700" />
		<path d="M -6 -7 L 8 0 L -6 7 Z" class="fill-text-100" />
	</g>
</svg>
