<script lang="ts">
	import DirectionPad from './DirectionPad.svelte';
	import Button from '$lib/components/ui/Button.svelte';
	import NumberField from '$lib/components/ui/NumberField.svelte';
	import Section from '$lib/components/ui/Section.svelte';
	import Segmented from '$lib/components/ui/Segmented.svelte';
	import { calibrator, MAX_DISTANCE_IN } from '$lib/calibrator.svelte';
	import { DIRECTION_LABELS, PRESET_DISTANCES_IN } from '$lib/calibration';
	import { robot } from '$lib/robot.svelte';
	import { settings } from '$lib/settings.svelte';

	const presets = PRESET_DISTANCES_IN.map((inches) => ({
		value: String(inches),
		label: `${inches}″`
	}));

	/** Presets highlight when the custom distance matches one. */
	const preset = $derived(String(calibrator.distanceIn));
</script>

<Section title="Trial {calibrator.nextTrial}">
	<div class="flex gap-4">
		<DirectionPad bind:value={calibrator.direction} />

		<div class="flex min-w-0 flex-1 flex-col gap-2">
			<Segmented
				options={presets}
				value={preset}
				label="Distance"
				size="sm"
				class="grid! grid-cols-5"
				onchange={(inches) => (calibrator.distanceIn = Number(inches))}
			/>

			<div class="flex items-center gap-2">
				<NumberField
					class="w-24"
					value={calibrator.distanceIn}
					label="Distance in inches"
					title="Tape-measured distance, up to {MAX_DISTANCE_IN} in"
					suffix="in"
					step={0.5}
					min={1}
					max={MAX_DISTANCE_IN}
					digits={1}
					onchange={(value) => {
						if (Number.isFinite(value)) calibrator.distanceIn = value;
					}}
				/>
				<span class="text-xs text-text-700 tabular-nums" title="Shown on the field as a target">
					= {settings.length(calibrator.targetCm)}
					{settings.suffix}
				</span>
			</div>

			<Button
				variant="primary"
				icon="play"
				class="mt-auto"
				disabled={!calibrator.canBegin}
				title={robot.hasPose ? 'Align the heading, then push the robot' : 'No robot position yet'}
				onclick={() => calibrator.begin()}
			>
				{robot.hasPose
					? `${DIRECTION_LABELS[calibrator.direction]} ${calibrator.distanceIn} in`
					: 'No position'}
			</Button>
		</div>
	</div>
</Section>
