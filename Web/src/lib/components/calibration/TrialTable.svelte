<script lang="ts">
	import ErrorText from './ErrorText.svelte';
	import Icon, { type IconName } from '$lib/components/Icon.svelte';
	import { calibrator } from '$lib/calibrator.svelte';
	import {
		across,
		along,
		trialError,
		DIRECTION_LABELS,
		type CalibrationRow,
		type Direction
	} from '$lib/calibration';
	import { degrees, settings } from '$lib/settings.svelte';

	let { rows }: { rows: CalibrationRow[] } = $props();

	/** Field-frame arrows, matching the direction pad. */
	const ARROWS: Record<Direction, IconName> = {
		forward: 'right',
		backward: 'left',
		left: 'up',
		right: 'down'
	};

	const pose = (p: CalibrationRow['start']) =>
		`(${settings.length(p.x)}, ${settings.length(p.y)}, ${degrees(p.rotation)}°)`;
</script>

<section class="px-4 py-4">
	<div class="mb-2 flex items-baseline justify-between">
		<h3 class="text-sm text-text-400">Trials</h3>
		<span class="text-xs text-text-700">{rows.length} in session</span>
	</div>

	{#if rows.length === 0}
		<p
			class="rounded-sm border border-dashed border-primary-500/30 px-4 py-6 text-center text-xs text-text-700"
		>
			Recorded trials appear here. Run a few in each direction for a reliable scale.
		</p>
	{:else}
		<table class="w-full text-sm tabular-nums">
			<thead class="text-xs text-text-700">
				<tr>
					<th class="pb-1 text-left font-normal">#</th>
					<th class="pb-1 text-left font-normal">Test</th>
					<th class="pb-1 text-right font-normal">Measured</th>
					<th class="pb-1 text-right font-normal">Error</th>
					<th class="pb-1 text-right font-normal" title="Sideways drift">Drift</th>
					<th></th>
				</tr>
			</thead>
			<tbody>
				{#each rows as row (row.id)}
					<tr
						class="group border-t border-primary-500/20"
						title="Start {pose(row.start)} → end {pose(row.end)} · turned {degrees(
							row.deltaHeading
						)}°"
					>
						<td class="py-1.5 text-text-600">{row.trial}</td>
						<td class="py-1.5 text-text-300">
							<span class="flex items-center gap-1.5">
								<span class="text-accent-300" title={DIRECTION_LABELS[row.direction]}>
									<Icon name={ARROWS[row.direction]} size={13} />
								</span>
								{row.targetIn} in
							</span>
						</td>
						<td class="py-1.5 text-right text-text-200">
							{settings.length(along(row.direction, row))}
						</td>
						<td class="py-1.5 text-right"><ErrorText error={trialError(row)} /></td>
						<td class="py-1.5 text-right text-text-500">
							{settings.length(across(row.direction, row))}
						</td>
						<td class="py-1.5 pl-2 text-right">
							<button
								class="grid h-6 w-6 place-items-center rounded-sm text-text-700 opacity-0 group-hover:opacity-100 hover:bg-red-500/15 hover:text-red-300 focus-visible:opacity-100"
								aria-label="Delete trial {row.trial}"
								onclick={() => calibrator.deleteRow(row.id)}
							>
								<Icon name="x" size={13} />
							</button>
						</td>
					</tr>
				{/each}
			</tbody>
		</table>
	{/if}
</section>
