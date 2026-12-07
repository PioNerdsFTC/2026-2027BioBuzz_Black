<script lang="ts">
	import Dot from '$lib/components/ui/Dot.svelte';
	import Meter from '$lib/components/ui/Meter.svelte';
	import { PIECE_DOTS, PIECE_LABELS, type LauncherPiece } from '$lib/launcher';
	import type { LauncherTelemetry } from '$lib/robot.svelte';

	let { piece, telemetry }: { piece: LauncherPiece; telemetry: LauncherTelemetry } = $props();

	/** Within 3% (or 20) of the target counts as up to speed. */
	const ready = $derived(
		telemetry.enabled &&
			telemetry.target > 0 &&
			Math.abs(telemetry.velocity - telemetry.target) <= Math.max(20, telemetry.target * 0.03)
	);
</script>

<div
	class="flex w-28 flex-col gap-1"
	title="{PIECE_LABELS[piece]} flywheel · {Math.round(telemetry.velocity)} of {Math.round(
		telemetry.target
	)}{telemetry.enabled ? '' : ' · off'}"
>
	<span class="flex items-center gap-1.5 text-xs tabular-nums">
		<Dot color={PIECE_DOTS[piece]} dim={!telemetry.enabled} />
		<span class={telemetry.enabled ? 'text-text-200' : 'text-text-700'}>
			{Math.round(telemetry.velocity)}
		</span>
		{#if telemetry.enabled}
			<span class="text-text-700">/ {Math.round(telemetry.target)}</span>
		{/if}
	</span>
	<Meter
		value={telemetry.velocity}
		target={telemetry.target}
		max={1.25}
		tone={ready ? 'bg-green-500' : telemetry.enabled ? 'bg-yellow-400' : 'bg-text-800'}
		label="{PIECE_LABELS[piece]} flywheel speed"
	/>
</div>
