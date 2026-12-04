<script lang="ts">
	import ErrorStrip from './ErrorStrip.svelte';
	import ErrorText from './ErrorText.svelte';
	import EmptyState from '$lib/components/ui/EmptyState.svelte';
	import Section from '$lib/components/ui/Section.svelte';
	import Stat from '$lib/components/ui/Stat.svelte';
	import { calibrator } from '$lib/calibrator.svelte';
</script>

<Section title="Scale">
	{#if calibrator.summary.length === 0}
		<EmptyState>Record trials in both directions to get a scale</EmptyState>
	{:else}
		<div class="grid grid-cols-[repeat(auto-fit,minmax(7rem,1fr))] gap-3">
			{#each calibrator.summary as axis (axis.label)}
				<Stat
					label="{axis.label} · {axis.count}"
					size="md"
					title="Multiply the odometry's linear scale by this to match the tape measure"
				>
					<span class={axis.label === 'All' ? 'text-text-300' : 'text-text-50'}>
						×{Number.isFinite(axis.scale) ? axis.scale.toFixed(4) : '—'}
					</span>
					<span class="ml-1 text-xs" title="Mean error ± one standard deviation">
						<ErrorText error={axis.meanError} />
						<span class="text-text-700">±{(axis.spread * 100).toFixed(1)}</span>
					</span>
				</Stat>
			{/each}
		</div>

		<div class="mt-3">
			<ErrorStrip rows={calibrator.rows} />
		</div>
	{/if}

	{#if calibrator.wrongWay > 0}
		<p class="mt-2 text-xs text-red-400">
			{calibrator.wrongWay} wrong-way {calibrator.wrongWay === 1 ? 'trial' : 'trials'} left out · check
			odometry axis signs
		</p>
	{/if}
</Section>
