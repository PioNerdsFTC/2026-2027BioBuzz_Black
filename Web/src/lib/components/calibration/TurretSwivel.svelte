<script lang="ts">
	import Button from '$lib/components/ui/Button.svelte';
	import NumberField from '$lib/components/ui/NumberField.svelte';
	import Section from '$lib/components/ui/Section.svelte';
	import Stat from '$lib/components/ui/Stat.svelte';
	import Stepper from '$lib/components/ui/Stepper.svelte';
	import { turretCalibration as turret } from '$lib/turret.svelte';
	import { MAX_SWIVEL_OFFSET, MIN_SWIVEL_OFFSET, SWIVEL_OFFSET_STEP } from '$lib/turret';
	import { robot } from '$lib/robot.svelte';

	const target = $derived(turret.data.swivelOffset);

	/** Changing the offset nudges the aimbot's swivel target straight away. */
	function commitOffset(value: number) {
		if (!Number.isFinite(value)) return;
		turret.setSwivelOffset(value);
		turret.applySwivel();
	}
</script>

<Section title="Swivel offset">
	<div class="flex items-end gap-5">
		<Stat
			label="Target"
			value={Math.round(target)}
			unit="ticks"
			title="Swivel offset target saved by calibration"
		/>
		<Stat
			label="Actual offset"
			value={Math.round(robot.turret.swivelOffset)}
			unit="ticks"
			title="Swivel offset reported by the robot"
		/>
		<Stat
			label="Position"
			value={Math.round(robot.turret.swivelPosition)}
			unit="ticks"
			title="Swivel position reported by the robot"
		/>
	</div>

	<div class="mt-3 flex flex-wrap items-center gap-1.5">
		<Stepper
			value={target}
			label="swivel offset"
			step={SWIVEL_OFFSET_STEP}
			min={MIN_SWIVEL_OFFSET}
			max={MAX_SWIVEL_OFFSET}
			showStep
			onchange={commitOffset}
		>
			<NumberField
				class="w-20 rounded-none"
				value={target}
				label="Swivel offset"
				step={SWIVEL_OFFSET_STEP}
				min={MIN_SWIVEL_OFFSET}
				max={MAX_SWIVEL_OFFSET}
				digits={0}
				onchange={commitOffset}
			/>
		</Stepper>
		<Button
			size="xs"
			variant="ghost"
			icon="rotateCcw"
			class="ml-auto"
			title="Reset the offset to zero"
			onclick={() => commitOffset(0)}
		>
			Reset
		</Button>
	</div>

	<p class="mt-2 text-xs text-text-700">The offset is added to the aimbot's swivel target.</p>
</Section>
