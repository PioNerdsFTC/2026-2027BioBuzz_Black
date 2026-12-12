<script lang="ts">
	import EmptyState from '$lib/components/ui/EmptyState.svelte';
	import RowControls from '$lib/components/ui/RowControls.svelte';
	import Section from '$lib/components/ui/Section.svelte';
	import { launcherCalibration } from '$lib/launcher.svelte';
	import { type LauncherAggregate } from '$lib/launcher';
	import { settings } from '$lib/settings.svelte';

	let { aggregates, total }: { aggregates: LauncherAggregate[]; total: number } = $props();
</script>

<Section
	title="Hits"
	meta={total
		? `${total}${aggregates.length !== total ? ` · ${aggregates.length} merged` : ''}`
		: undefined}
>
	{#if aggregates.length === 0}
		<EmptyState>No hits in this session</EmptyState>
	{:else}
		<table class="data-table">
			<thead>
				<tr>
					<th>#</th>
					<th>Range {settings.suffix}</th>
					<th>Speed</th>
					<th title="Similar hits merged into this row">Hits</th>
					<th></th>
				</tr>
			</thead>
			<tbody>
				{#each aggregates as sample, index (sample.trialIds[0])}
					<tr
						class="group"
						title="({settings.length(sample.x)}, {settings.length(sample.y)}) {settings.suffix}"
					>
						<td class="text-text-600!">{index + 1}</td>
						<td class="text-text-500!">{settings.length(sample.range)}</td>
						<td class="text-text-100!">{Math.round(sample.speed)}</td>
						<td class="text-text-600!">{sample.count}×</td>
						<td class="w-6 pl-2">
							<RowControls
								index={0}
								count={1}
								label="hits at speed {Math.round(sample.speed)}"
								onremove={() => launcherCalibration.deleteTrials(sample.trialIds)}
							/>
						</td>
					</tr>
				{/each}
			</tbody>
		</table>
	{/if}
</Section>
