<script lang="ts">
	import ErrorText from './ErrorText.svelte';
	import Icon from '$lib/components/Icon.svelte';
	import Button from '$lib/components/ui/Button.svelte';
	import Dot from '$lib/components/ui/Dot.svelte';
	import Meter from '$lib/components/ui/Meter.svelte';
	import Section from '$lib/components/ui/Section.svelte';
	import Stat from '$lib/components/ui/Stat.svelte';
	import { normalizeAngle } from '$lib/autonomous';
	import { calibrator, type ActiveRun } from '$lib/calibrator.svelte';
	import {
		across,
		along,
		deltasBetween,
		DIRECTION_ARROWS,
		DIRECTION_LABELS
	} from '$lib/calibration';
	import { robot } from '$lib/robot.svelte';
	import { degrees, settings } from '$lib/settings.svelte';

	let { run }: { run: ActiveRun } = $props();

	const delta = $derived(deltasBetween(run.start, robot.pose));
	const measured = $derived(along(run.direction, delta));
	const drift = $derived(across(run.direction, delta));
	const offAxis = $derived(normalizeAngle(run.start.rotation));

	function onkeydown(event: KeyboardEvent) {
		if (event.key !== 'Enter' || (event.target as Element).closest('input, button, select')) return;
		event.preventDefault();
		calibrator.record();
	}
</script>

<svelte:window {onkeydown} />

<Section active>
	{#snippet meta()}
		<span class="flex items-center gap-2 text-sm text-text-300">
			<Dot color="bg-red-500" pulse />
			Trial {run.trial}
			<Icon name={DIRECTION_ARROWS[run.direction]} size={14} class="text-accent-300" />
			<span title={DIRECTION_LABELS[run.direction]}>{run.targetIn} in</span>
		</span>
	{/snippet}

	<div class="flex items-end gap-3">
		<Stat
			size="lg"
			value={settings.length(measured)}
			unit="/ {settings.length(run.targetCm)} {settings.suffix}"
		/>
		<ErrorText error={measured / run.targetCm - 1} class="mb-1 ml-auto text-lg" />
	</div>

	<div class="mt-2">
		<Meter
			value={measured}
			target={run.targetCm}
			tone={measured < 0 ? 'bg-red-500' : 'bg-accent-400'}
			label="Distance pushed"
		/>
	</div>

	<div class="mt-3 flex gap-6">
		<Stat size="sm" label="Drift" title="Sideways drift; arrow shows which way">
			<span class="flex items-center gap-1">
				{settings.length(Math.abs(drift))}
				{#if Math.abs(drift) >= 0.05}
					<Icon name={drift > 0 ? 'right' : 'left'} size={12} class="text-text-600" />
				{/if}
			</span>
		</Stat>
		<Stat size="sm" label="Turned" value="{degrees(delta.deltaHeading)}°" />
		{#if Math.abs(offAxis) > Math.PI / 180}
			<Stat size="sm" label="Start heading" tone="text-yellow-300" value="{degrees(offAxis)}°" />
		{/if}
	</div>

	<div class="mt-4 flex gap-2">
		<Button variant="ghost" onclick={() => calibrator.cancel()}>Cancel</Button>
		<Button
			variant="primary"
			icon="check"
			class="ml-auto"
			title="Record (Enter)"
			onclick={() => calibrator.record()}
		>
			Record
		</Button>
	</div>
</Section>
