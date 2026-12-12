<script lang="ts">
	import Button from '$lib/components/ui/Button.svelte';
	import Meter from '$lib/components/ui/Meter.svelte';
	import NumberField from '$lib/components/ui/NumberField.svelte';
	import Section from '$lib/components/ui/Section.svelte';
	import Stat from '$lib/components/ui/Stat.svelte';
	import Stepper from '$lib/components/ui/Stepper.svelte';
	import { turretCalibration as turret } from '$lib/turret.svelte';
	import {
		DEFAULT_LAUNCH_SPEED,
		LAUNCH_SPEED_STEP,
		MAX_LAUNCH_SPEED,
		MIN_LAUNCH_SPEED
	} from '$lib/launcher';
	import { robot } from '$lib/robot.svelte';

	let { canHit, aligned, onhit }: { canHit: boolean; aligned: boolean; onhit: () => void } =
		$props();

	const QUICK = [DEFAULT_LAUNCH_SPEED, 1500, 2000];

	const telemetry = $derived(robot.turret);
	const target = $derived(turret.data.speed);
	const ready = $derived(
		target > 0 &&
			telemetry.enabled &&
			Math.abs(telemetry.velocity - target) <= Math.max(20, target * 0.03)
	);

	/** Changing the speed spins the flywheel straight to it. */
	function commitSpeed(value: number) {
		if (!Number.isFinite(value)) return;
		turret.setSpeed(value);
		turret.applySpeed();
	}

	function onkeydown(event: KeyboardEvent) {
		if (event.key !== 'Enter' || !canHit) return;
		if ((event.target as Element).closest('input, button, select')) return;
		event.preventDefault();
		onhit();
	}
</script>

<svelte:window {onkeydown} />

<Section title="Flywheel" active={aligned}>
	<div class="flex items-end gap-3">
		<Stat
			size="lg"
			value={Math.round(telemetry.velocity)}
			unit="/ {target}"
			tone={ready ? 'text-green-400' : telemetry.enabled ? 'text-text-50' : 'text-text-600'}
			title="Measured flywheel speed / target"
		/>
		<span
			class="mb-1.5 ml-auto text-xs {ready
				? 'text-green-400'
				: telemetry.enabled
					? 'text-yellow-300'
					: 'text-text-700'}"
		>
			{ready ? 'at speed' : telemetry.enabled ? 'spinning up' : 'off'}
		</span>
	</div>

	<div class="mt-2">
		<Meter
			value={telemetry.velocity}
			{target}
			max={1.25}
			tone={ready ? 'bg-green-500' : 'bg-yellow-400'}
			label="Flywheel speed"
		/>
	</div>

	<div class="mt-3 flex flex-wrap items-center gap-1.5">
		<Stepper
			value={target}
			label="speed"
			step={LAUNCH_SPEED_STEP}
			min={MIN_LAUNCH_SPEED}
			max={MAX_LAUNCH_SPEED}
			showStep
			onchange={commitSpeed}
		>
			<NumberField
				class="w-20 rounded-none"
				value={target}
				label="Target speed"
				step={LAUNCH_SPEED_STEP}
				min={MIN_LAUNCH_SPEED}
				max={MAX_LAUNCH_SPEED}
				digits={0}
				onchange={commitSpeed}
			/>
		</Stepper>
		{#each QUICK as speed (speed)}
			<Button
				size="xs"
				variant={target === speed ? 'primary' : 'secondary'}
				onclick={() => commitSpeed(speed)}
			>
				{speed}
			</Button>
		{/each}
		<span class="ml-auto flex gap-1">
			<Button
				size="sm"
				icon="play"
				title="Spin up to the target"
				onclick={() => turret.applySpeed()}
			/>
			<Button
				size="sm"
				icon="square"
				variant="ghost"
				title="Stop the flywheel"
				onclick={() => turret.stop()}
			/>
		</span>
	</div>

	<Button
		variant="primary"
		icon="crosshair"
		class="mt-3 w-full"
		disabled={!canHit}
		title={canHit
			? 'Record this spot and speed as a hit (Enter)'
			: aligned
				? 'Spin the flywheel up to record'
				: 'Line up in the box first'}
		onclick={onhit}
	>
		{canHit ? 'Hit target' : aligned ? 'Spin up to record' : 'Line up to record'}
	</Button>
</Section>
