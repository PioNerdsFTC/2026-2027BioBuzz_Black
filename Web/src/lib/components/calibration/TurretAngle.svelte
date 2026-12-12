<script lang="ts">
	import Button from '$lib/components/ui/Button.svelte';
	import NumberField from '$lib/components/ui/NumberField.svelte';
	import Section from '$lib/components/ui/Section.svelte';
	import Stat from '$lib/components/ui/Stat.svelte';
	import Stepper from '$lib/components/ui/Stepper.svelte';
	import { turretCalibration as turret } from '$lib/turret.svelte';
	import { MAX_TURRET_ANGLE, MIN_TURRET_ANGLE, TURRET_ANGLE_STEP } from '$lib/turret';
	import { robot } from '$lib/robot.svelte';

	const QUICK = [0.25, 0.5, 0.75];

	const target = $derived(turret.data.angle);

	/** Changing the hood retracts or extends the servo straight to the position. */
	function commitAngle(value: number) {
		if (!Number.isFinite(value)) return;
		turret.setAngle(value);
		turret.applyAngle();
	}
</script>

<Section title="Hood angle">
	<div class="flex items-end gap-5">
		<Stat
			label="Actual"
			value={robot.turret.angle.toFixed(2)}
			title="Hood position reported by the robot"
		/>
		<Stat label="Target" value={target.toFixed(2)} title="Hood position being sent" />
	</div>

	<div class="mt-3 flex flex-wrap items-center gap-1.5">
		<Stepper
			value={target}
			label="hood position"
			step={TURRET_ANGLE_STEP}
			min={MIN_TURRET_ANGLE}
			max={MAX_TURRET_ANGLE}
			onchange={commitAngle}
		>
			<NumberField
				class="w-20 rounded-none"
				value={target}
				label="Hood position"
				step={TURRET_ANGLE_STEP}
				min={MIN_TURRET_ANGLE}
				max={MAX_TURRET_ANGLE}
				digits={2}
				onchange={commitAngle}
			/>
		</Stepper>
		{#each QUICK as angle (angle)}
			<Button
				size="xs"
				variant={target === angle ? 'primary' : 'secondary'}
				onclick={() => commitAngle(angle)}
			>
				{angle.toFixed(2)}
			</Button>
		{/each}
	</div>

	<p class="mt-2 text-xs text-text-700">
		0.0–1.0 is the servo position, from fully retracted to fully extended.
	</p>
</Section>
