<script lang="ts">
	import AlignmentDialog from './AlignmentDialog.svelte';
	import ImportDialog from './ImportDialog.svelte';
	import OdometerResults from './OdometerResults.svelte';
	import OdometerSetup from './OdometerSetup.svelte';
	import OdometerTable from './OdometerTable.svelte';
	import OdometerTrial from './OdometerTrial.svelte';
	import SessionControls from './SessionControls.svelte';
	import MenuDivider from '$lib/components/ui/MenuDivider.svelte';
	import MenuItem from '$lib/components/ui/MenuItem.svelte';
	import { calibrator } from '$lib/calibrator.svelte';
	import { calibrationCsv, parseCalibrationCsv, type CalibrationRow } from '$lib/calibration';
	import { fileSafe } from '$lib/csv';
	import { download, pickFile } from '$lib/files';

	const status = calibrator.status;

	function exportCsv(rows: CalibrationRow[], label: string) {
		download(
			`odometry-calibration-${fileSafe(label)}.csv`,
			calibrationCsv(rows),
			'text/csv;charset=utf-8'
		);
		status.info(`Exported ${rows.length} rows`);
	}

	function exportAll() {
		const rows = calibrator.data.rows
			.slice()
			.sort((a, b) => a.session.localeCompare(b.session) || a.trial - b.trial);
		exportCsv(rows, 'all');
	}

	async function importCsv() {
		const file = await pickFile('.csv,text/csv');
		if (!file) return;

		const result = parseCalibrationCsv(await file.text());

		if (result.error) status.error(result.error);
		else if (result.rows.length === 0) status.error('No valid calibration rows found');
		else
			calibrator.importPreview = {
				fileName: file.name,
				rows: result.rows,
				skipped: result.skipped
			};
	}
</script>

<SessionControls bind:value={calibrator.data.session} sessions={calibrator.sessions} {status}>
	<MenuItem icon="upload" onclick={importCsv}>Import CSV…</MenuItem>
	<MenuItem
		icon="download"
		disabled={calibrator.rows.length === 0}
		onclick={() => exportCsv(calibrator.rows, calibrator.data.session)}
	>
		Export session ({calibrator.rows.length})
	</MenuItem>
	<MenuItem icon="download" disabled={calibrator.data.rows.length === 0} onclick={exportAll}>
		Export all ({calibrator.data.rows.length})
	</MenuItem>
	<MenuDivider />
	<MenuItem
		icon="trash"
		confirm="Clear this session?"
		disabled={calibrator.rows.length === 0}
		onclick={() => calibrator.clearSession()}
	>
		Clear session
	</MenuItem>
	<MenuItem
		icon="trash"
		confirm="Clear every session?"
		disabled={calibrator.data.rows.length === 0}
		onclick={() => calibrator.clearAll()}
	>
		Clear all
	</MenuItem>
</SessionControls>

<div class="min-h-0 flex-1 overflow-y-auto">
	{#if calibrator.active}
		<OdometerTrial run={calibrator.active} />
	{:else}
		<OdometerSetup />
	{/if}

	<OdometerResults />
	<OdometerTable rows={calibrator.rows} />
</div>

{#if calibrator.aligning}
	<AlignmentDialog />
{/if}

{#if calibrator.importPreview}
	<ImportDialog preview={calibrator.importPreview} />
{/if}
