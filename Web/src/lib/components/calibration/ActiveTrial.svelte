<script lang="ts">
	import ErrorText from './ErrorText.svelte';
	import Button from '$lib/components/ui/Button.svelte';
	import { normalizeAngle } from '$lib/autonomous';
	import { calibrator, type ActiveRun } from '$lib/calibrator.svelte';
	import { across, along, deltasBetween, DIRECTION_LABELS } from '$lib/calibration';
	import { robot } from '$lib/robot.svelte';
	import { degrees, settings } from '$lib/settings.svelte';

	let { run }: { run: ActiveRun } = $props();

	/** The bar runs to 150% of the target so overshoot stays visible. */
	const BAR_MAX = 1.5;

	const delta = $derived(deltasBetween(run.start, robot.pose));
	const measured = $derived(along(run.direction, delta));
	const drift = $derived(across(run.direction, delta));
	const error = $derived(measured / run.targetCm - 1);
	const progress = $derived(Math.min(Math.max(measured / run.targetCm, 0), BAR_MAX) / BAR_MAX);
	const offAxis = $derived(normalizeAngle(run.start.rotation));

	function onkeydown(event: KeyboardEvent) {
		if (event.key !== 'Enter' || (event.target as Element).closest('input, button, select')) return;
		event.preventDefault();
		calibrator.record();
	}
</script>

<svelte:window {onkeydown} />

<section class="border-b border-accent-500/40 bg-accent-500/5 px-4 py-4">
	<div class="mb-3 flex items-center gap-2">
		<span class="h-2 w-2 animate-pulse rounded-full bg-red-500"></span>
		<h3 class="text-sm text-text-300">
			Trial {run.trial} · {DIRECTION_LABELS[run.direction]}
			{run.targetIn} in
		</h3>
		<span class="ml-auto text-xs text-text-700">push the robot, then record</span>
	</div>

	<div class="flex items-baseline gap-2 tabular-nums">
		<span class="text-4xl text-text-50">{settings.length(measured)}</span>
		<span class="text-text-600">/ {settings.length(run.targetCm)} {settings.suffix}</span>
		<ErrorText {error} class="ml-auto text-lg" />
	</div>

	<!-- Measured distance against the target tick -->
	<div class="relative mt-2 h-2 rounded-full bg-background-900">
		<div
			class="h-full rounded-full transition-[width] duration-100 {measured < 0
				? 'bg-red-500'
				: 'bg-accent-400'}"
			style="width: {progress * 100}%"
		></div>
		<div
			class="absolute -top-1 -bottom-1 w-0.5 bg-text-100"
			style="left: {100 / BAR_MAX}%"
			title="Target"
		></div>
	</div>

	<dl class="mt-3 flex gap-5 text-xs tabular-nums">
		<div class="flex gap-1.5">
			<dt class="text-text-700">drift</dt>
			<dd class="text-text-300">
				{settings.length(Math.abs(drift))}
				{settings.suffix}
				{Math.abs(drift) >= 0.05 ? (drift > 0 ? 'right' : 'left') : ''}
			</dd>
		</div>
		<div class="flex gap-1.5">
			<dt class="text-text-700">turned</dt>
			<dd class="text-text-300">{degrees(delta.deltaHeading)}°</dd>
		</div>
		{#if Math.abs(offAxis) > Math.PI / 180}
			<div class="text-yellow-300">started {degrees(offAxis)}° off axis</div>
		{/if}
	</dl>

	<div class="mt-4 flex gap-2">
		<Button variant="ghost" onclick={() => calibrator.cancel()}>Cancel</Button>
		<Button
			variant="primary"
			icon="check"
			class="ml-auto"
			title="Record (Enter)"
			onclick={() => calibrator.record()}
		>
			Record trial
		</Button>
	</div>
</section>
