<script lang="ts">
	import ErrorText from './ErrorText.svelte';
	import Icon from '$lib/components/Icon.svelte';
	import EmptyState from '$lib/components/ui/EmptyState.svelte';
	import RowControls from '$lib/components/ui/RowControls.svelte';
	import Section from '$lib/components/ui/Section.svelte';
	import { calibrator } from '$lib/calibrator.svelte';
	import {
		across,
		along,
		trialError,
		DIRECTION_ARROWS,
		DIRECTION_LABELS,
		type CalibrationRow
	} from '$lib/calibration';
	import { degrees, settings } from '$lib/settings.svelte';

	let { rows }: { rows: CalibrationRow[] } = $props();

	const pose = (p: CalibrationRow['start']) =>
		`(${settings.length(p.x)}, ${settings.length(p.y)}, ${degrees(p.rotation)}°)`;
</script>

<Section title="Trials" meta={rows.length ? String(rows.length) : undefined}>
	{#if rows.length === 0}
		<EmptyState>No trials in this session</EmptyState>
	{:else}
		<table class="data-table">
			<thead>
				<tr>
					<th>#</th>
					<th class="text-left!">Test</th>
					<th>Measured {settings.suffix}</th>
					<th>Error</th>
					<th title="Sideways drift">Drift</th>
					<th></th>
				</tr>
			</thead>
			<tbody>
				{#each rows as row (row.id)}
					<tr
						class="group"
						title="Start {pose(row.start)} → end {pose(row.end)} · turned {degrees(
							row.deltaHeading
						)}°"
					>
						<td class="text-text-600!">{row.trial}</td>
						<td class="text-left!">
							<span class="flex items-center gap-1.5">
								<span class="text-accent-300" title={DIRECTION_LABELS[row.direction]}>
									<Icon name={DIRECTION_ARROWS[row.direction]} size={13} />
								</span>
								{row.targetIn} in
							</span>
						</td>
						<td class="text-text-100!">{settings.length(along(row.direction, row))}</td>
						<td><ErrorText error={trialError(row)} /></td>
						<td class="text-text-500!">{settings.length(across(row.direction, row))}</td>
						<td class="w-6 pl-2">
							<RowControls
								index={0}
								count={1}
								label="trial {row.trial}"
								onremove={() => calibrator.deleteRow(row.id)}
							/>
						</td>
					</tr>
				{/each}
			</tbody>
		</table>
	{/if}
</Section>
