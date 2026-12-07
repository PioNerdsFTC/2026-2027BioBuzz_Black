<script lang="ts">
	import Icon from '$lib/components/Icon.svelte';
	import Dot from '$lib/components/ui/Dot.svelte';
	import EmptyState from '$lib/components/ui/EmptyState.svelte';
	import Section from '$lib/components/ui/Section.svelte';
	import Stat from '$lib/components/ui/Stat.svelte';
	import { launcherCalibration as launcher } from '$lib/launcher.svelte';
	import { predictSpeed, PIECE_DOTS, PIECE_FILLS, PIECE_LABELS } from '$lib/launcher';
	import { settings } from '$lib/settings.svelte';

	const W = 300;
	const H = 140;
	const PAD = { left: 34, right: 8, top: 8, bottom: 18 };

	const regression = $derived(launcher.regression);
	const points = $derived(launcher.aggregates);
	const pieces = $derived([...new Set(points.map((point) => point.piece))]);

	/** Axes padded around the data so no dot sits on the frame. */
	const domain = $derived.by(() => {
		const ranges = points.map((point) => point.range);
		const speeds = points.map((point) => point.speed);
		const pad = (min: number, max: number, minimum: number) => {
			const extra = Math.max((max - min) * 0.1, minimum);
			return [min - extra, max + extra] as const;
		};
		return {
			x: pad(Math.min(...ranges), Math.max(...ranges), 10),
			y: pad(Math.min(...speeds), Math.max(...speeds), 50)
		};
	});

	const sx = (range: number) =>
		PAD.left + ((range - domain.x[0]) / (domain.x[1] - domain.x[0])) * (W - PAD.left - PAD.right);
	const sy = (speed: number) =>
		H -
		PAD.bottom -
		((speed - domain.y[0]) / (domain.y[1] - domain.y[0])) * (H - PAD.top - PAD.bottom);

	const yTicks = $derived([domain.y[0], (domain.y[0] + domain.y[1]) / 2, domain.y[1]]);
	const predictions = $derived(
		regression
			? [
					regression.minDistance,
					(regression.minDistance + regression.maxDistance) / 2,
					regression.maxDistance
				]
			: []
	);
</script>

<Section title="Speed vs range" meta={regression ? `${regression.samples} points` : undefined}>
	{#if points.length === 0}
		<EmptyState
			><Icon name="crosshair" size={13} /> Line up, spin up, hit, then repeat at other ranges</EmptyState
		>
	{:else}
		<svg viewBox="0 0 {W} {H}" class="w-full" role="img" aria-label="Launcher speed against range">
			{#each yTicks as tick (tick)}
				<line
					x1={PAD.left}
					x2={W - PAD.right}
					y1={sy(tick)}
					y2={sy(tick)}
					class="stroke-primary-500/15"
				/>
				<text
					x={PAD.left - 4}
					y={sy(tick)}
					text-anchor="end"
					dominant-baseline="central"
					class="fill-text-700"
					font-size="9"
				>
					{Math.round(tick)}
				</text>
			{/each}
			{#each domain.x as tick (tick)}
				<text
					x={sx(tick)}
					y={H - 4}
					text-anchor={tick === domain.x[0] ? 'start' : 'end'}
					class="fill-text-700"
					font-size="9"
				>
					{settings.length(tick, 0)}
					{settings.suffix}
				</text>
			{/each}

			{#if regression}
				<line
					x1={sx(domain.x[0])}
					y1={sy(predictSpeed(regression, domain.x[0]))}
					x2={sx(domain.x[1])}
					y2={sy(predictSpeed(regression, domain.x[1]))}
					class="stroke-accent-300"
					stroke-width="2"
					stroke-linecap="round"
				/>
			{/if}

			{#each points as point (point.trialIds[0])}
				<g>
					<title>
						{PIECE_LABELS[point.piece]} · {settings.length(point.range)}
						{settings.suffix} · {Math.round(point.speed)}{point.count > 1
							? ` · ${point.count} hits`
							: ''}
					</title>
					<circle cx={sx(point.range)} cy={sy(point.speed)} r="9" fill="transparent" />
					<circle
						cx={sx(point.range)}
						cy={sy(point.speed)}
						r={Math.min(4 + point.count, 7)}
						class="{PIECE_FILLS[point.piece]} stroke-background-950"
						stroke-width="2"
					/>
				</g>
			{/each}
		</svg>

		{#if pieces.length > 1}
			<div class="mt-1 flex gap-3 text-xs text-text-500">
				{#each pieces as piece (piece)}
					<span class="flex items-center gap-1.5"
						><Dot color={PIECE_DOTS[piece]} />{PIECE_LABELS[piece]}</span
					>
				{/each}
			</div>
		{/if}

		{#if regression}
			<div class="mt-3 flex flex-wrap gap-x-5 gap-y-2">
				<Stat label="Speed =" size="sm" title="Speed = a + b × range (cm)">
					{regression.a.toFixed(1)}
					{regression.b >= 0 ? '+' : '−'}
					{Math.abs(regression.b).toFixed(3)}·r
				</Stat>
				<Stat label="R²" size="sm" value={regression.r2.toFixed(3)} />
				<Stat label="RMSE" size="sm" value={regression.rmse.toFixed(1)} />
			</div>
			<div class="mt-2 flex gap-5">
				{#each predictions as range, index (index)}
					<Stat
						label="@ {settings.length(range, 0)} {settings.suffix}"
						size="sm"
						tone="text-text-300"
						value={Math.round(predictSpeed(regression, range))}
						title="Predicted speed"
					/>
				{/each}
			</div>
		{:else}
			<p class="mt-2 text-xs text-text-700">Add a hit at a second range to fit a line</p>
		{/if}
	{/if}
</Section>
