<script lang="ts">
	import DirectionPad from './DirectionPad.svelte';
	import Button from '$lib/components/ui/Button.svelte';
	import NumberField from '$lib/components/ui/NumberField.svelte';
	import { calibrator, MAX_DISTANCE_IN } from '$lib/calibrator.svelte';
	import { DIRECTION_LABELS, DIRECTION_VECTOR, PRESET_DISTANCES_IN } from '$lib/calibration';
	import { robot } from '$lib/robot.svelte';
	import { settings } from '$lib/settings.svelte';

	const vector = $derived(DIRECTION_VECTOR[calibrator.direction]);
	const expected = $derived(
		`Δ${vector.x ? 'x' : 'y'} ${vector.x + vector.y > 0 ? '+' : '−'}${settings.length(calibrator.targetCm)}`
	);
</script>

<section class="border-b border-primary-500/40 px-4 py-4">
	<div class="mb-3 flex items-baseline justify-between">
		<h3 class="text-sm text-text-400">New trial</h3>
		<span class="text-xs text-text-700">Trial {calibrator.nextTrial}</span>
	</div>

	<div class="flex gap-5">
		<div class="flex flex-col items-center gap-1.5">
			<DirectionPad bind:value={calibrator.direction} />
			<span class="text-xs text-text-500">{DIRECTION_LABELS[calibrator.direction]}</span>
		</div>

		<div class="flex min-w-0 flex-1 flex-col gap-2">
			<div class="grid grid-cols-5 gap-1" role="radiogroup" aria-label="Distance">
				{#each PRESET_DISTANCES_IN as inches}
					<button
						type="button"
						role="radio"
						aria-checked={calibrator.distanceIn === inches}
						class="h-8 rounded-sm border text-xs tabular-nums transition-colors
							{calibrator.distanceIn === inches
							? 'border-accent-300 bg-accent-500/30 text-text-50'
							: 'border-primary-500/30 text-text-400 hover:border-accent-400/70 hover:bg-accent-500/10'}"
						onclick={() => (calibrator.distanceIn = inches)}
					>
						{inches}″
					</button>
				{/each}
			</div>

			<div class="flex items-center gap-2 text-xs text-text-700">
				<span>Custom</span>
				<NumberField
					class="w-24"
					value={calibrator.distanceIn}
					label="Distance in inches"
					suffix="in"
					step={0.5}
					min={1}
					max={MAX_DISTANCE_IN}
					digits={1}
					onchange={(value) => {
						if (Number.isFinite(value)) calibrator.distanceIn = value;
					}}
				/>
				<span class="ml-auto tabular-nums" title="Expected odometry change">
					expect <span class="text-text-300">{expected}</span>
					{settings.suffix}
				</span>
			</div>
		</div>
	</div>

	<div class="mt-4 flex items-center gap-3">
		<p class="text-xs {robot.hasPose ? 'text-text-700' : 'text-yellow-300'}">
			{#if !robot.hasPose}
				Waiting for robot position…
			{:else if !calibrator.distanceValid}
				Enter a distance up to {MAX_DISTANCE_IN} in
			{:else}
				Start pose is captured after heading alignment
			{/if}
		</p>
		<Button
			variant="primary"
			icon="play"
			class="ml-auto"
			disabled={!calibrator.canBegin}
			onclick={() => calibrator.begin()}
		>
			Start trial
		</Button>
	</div>
</section>
