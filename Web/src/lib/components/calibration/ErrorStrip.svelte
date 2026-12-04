<script lang="ts">
	import { trialError, type CalibrationRow } from '$lib/calibration';

	/**
	 * Each trial's odometry error as a dot on a −RANGE…+RANGE strip, over bands for good (±2%)
	 * and acceptable (±5%). Clustered dots mean a consistent scale error; spread means noise.
	 */
	let { rows }: { rows: CalibrationRow[] } = $props();

	const RANGE = 0.1;
	const W = 300;
	const H = 22;
	const x = (error: number) =>
		((Math.max(-RANGE, Math.min(RANGE, error)) + RANGE) / (2 * RANGE)) * W;
	const pct = (error: number) => `${error > 0 ? '+' : ''}${(error * 100).toFixed(1)}%`;
</script>

<svg
	viewBox="0 -2 {W} {H + 14}"
	class="w-full overflow-visible"
	role="img"
	aria-label="Error of each trial"
>
	<rect x={x(-0.05)} y="0" width={x(0.05) - x(-0.05)} height={H} class="fill-yellow-400/10" />
	<rect x={x(-0.02)} y="0" width={x(0.02) - x(-0.02)} height={H} class="fill-green-500/15" />
	<line x1={x(0)} x2={x(0)} y1="0" y2={H} class="stroke-text-600" stroke-width="1" />

	{#each rows as row (row.id)}
		{@const error = trialError(row)}
		{@const clipped = Math.abs(error) > RANGE}
		<g>
			<title>Trial {row.trial} · {error < -1 ? 'wrong way' : pct(error)}</title>
			<!-- Larger invisible hit target for the tooltip -->
			<circle cx={x(error)} cy={H / 2} r="8" fill="transparent" />
			<circle
				cx={x(error)}
				cy={H / 2}
				r="4"
				class="{clipped
					? 'fill-red-400'
					: Math.abs(error) < 0.02
						? 'fill-green-400'
						: Math.abs(error) < 0.05
							? 'fill-yellow-300'
							: 'fill-red-400'} stroke-background-950"
				stroke-width="1.5"
				fill-opacity="0.85"
			/>
		</g>
	{/each}

	{#each [-RANGE, -0.05, 0, 0.05, RANGE] as tick (tick)}
		<text x={x(tick)} y={H + 11} text-anchor="middle" class="fill-text-700" font-size="9">
			{tick === 0 ? '0' : pct(tick).replace('.0', '')}
		</text>
	{/each}
</svg>
