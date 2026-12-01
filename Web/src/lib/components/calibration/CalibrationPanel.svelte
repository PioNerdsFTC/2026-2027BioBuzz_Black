<script lang="ts">
	import ActiveTrial from './ActiveTrial.svelte';
	import AlignmentDialog from './AlignmentDialog.svelte';
	import CalibrationSummary from './CalibrationSummary.svelte';
	import ImportDialog from './ImportDialog.svelte';
	import SessionBar from './SessionBar.svelte';
	import TrialSetup from './TrialSetup.svelte';
	import TrialTable from './TrialTable.svelte';
	import { calibrator } from '$lib/calibrator.svelte';
</script>

<div class="min-h-0 flex-1 overflow-y-auto">
	<SessionBar />

	{#if calibrator.active}
		<ActiveTrial run={calibrator.active} />
	{:else}
		<TrialSetup />
	{/if}

	{#if calibrator.rows.length}
		<CalibrationSummary summary={calibrator.summary} excluded={calibrator.wrongWay} />
	{/if}

	<TrialTable rows={calibrator.rows} />
</div>

{#if calibrator.aligning}
	<AlignmentDialog />
{/if}

{#if calibrator.importPreview}
	<ImportDialog preview={calibrator.importPreview} />
{/if}
