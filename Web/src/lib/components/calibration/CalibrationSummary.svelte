<script lang="ts">
	import ErrorText from './ErrorText.svelte';
	import type { AxisSummary } from '$lib/calibration';

	let { summary, excluded }: { summary: AxisSummary[]; excluded: number } = $props();
</script>

<section class="border-b border-primary-500/40 px-4 py-4">
	<h3 class="mb-2 text-sm text-text-400">Results</h3>

	<table class="w-full text-sm tabular-nums">
		<thead class="text-xs text-text-700">
			<tr>
				<th class="pb-1 text-left font-normal">Axis</th>
				<th class="pb-1 text-right font-normal">Trials</th>
				<th
					class="pb-1 text-right font-normal"
					title="Mean odometry error, ± one standard deviation">Error</th
				>
				<th
					class="pb-1 text-right font-normal"
					title="Multiply the odometry's linear scale by this to match the tape measure">Scale ×</th
				>
			</tr>
		</thead>
		<tbody>
			{#each summary as axis (axis.label)}
				<tr class="border-t border-primary-500/20 {axis.label === 'All' ? 'text-text-400' : ''}">
					<td class="py-1.5 text-text-300">{axis.label}</td>
					<td class="py-1.5 text-right text-text-500">{axis.count}</td>
					<td class="py-1.5 text-right">
						<ErrorText error={axis.meanError} />
						<span class="text-xs text-text-700">±{(axis.spread * 100).toFixed(1)}</span>
					</td>
					<td class="py-1.5 text-right text-lg text-text-50">
						{Number.isFinite(axis.scale) ? axis.scale.toFixed(4) : '—'}
					</td>
				</tr>
			{/each}
		</tbody>
	</table>

	{#if excluded > 0}
		<p class="mt-2 text-xs text-red-400">
			{excluded} wrong-way {excluded === 1 ? 'trial is' : 'trials are'} left out: check the odometry axis
			signs.
		</p>
	{/if}
</section>
