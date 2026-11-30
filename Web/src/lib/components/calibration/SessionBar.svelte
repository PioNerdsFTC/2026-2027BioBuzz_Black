<script lang="ts">
	import Icon from '$lib/components/Icon.svelte';
	import ConfirmButton from '$lib/components/ui/ConfirmButton.svelte';
	import Menu from '$lib/components/ui/Menu.svelte';
	import { calibrator } from '$lib/calibrator.svelte';
	import { calibrationCsv, parseCalibrationCsv, type CalibrationRow } from '$lib/calibration';
	import { download, pickFile } from '$lib/files';

	const status = calibrator.status;

	const item =
		'flex h-8 w-full items-center gap-2 rounded-xs px-2 text-left hover:bg-accent-500/15 hover:text-text-200 disabled:pointer-events-none disabled:opacity-40';

	function fileSafe(value: string) {
		return (
			value
				.trim()
				.replace(/[^a-z0-9]+/gi, '-')
				.replace(/^-+|-+$/g, '')
				.toLowerCase() || 'session'
		);
	}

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

<div class="border-b border-primary-500/40 px-4 py-3">
	<div class="flex items-center gap-2">
		<label class="flex min-w-0 flex-1 items-center gap-2">
			<span class="text-xs text-text-700">Session</span>
			<input
				class="h-8 min-w-0 flex-1 rounded-sm bg-background-900 px-2 text-sm text-text-200 outline-none focus:ring-1 focus:ring-accent-400"
				bind:value={calibrator.data.session}
				list="calibration-sessions"
				autocomplete="off"
				placeholder="Session name"
			/>
		</label>
		<datalist id="calibration-sessions">
			{#each calibrator.sessions as session}
				<option value={session}></option>
			{/each}
		</datalist>

		<Menu label="Session actions">
			<button class={item} onclick={importCsv}>
				<Icon name="up" size={14} /> Import CSV…
			</button>
			<button
				class={item}
				disabled={calibrator.rows.length === 0}
				onclick={() => exportCsv(calibrator.rows, calibrator.data.session)}
			>
				<Icon name="file" size={14} /> Export session ({calibrator.rows.length})
			</button>
			<button class={item} disabled={calibrator.data.rows.length === 0} onclick={exportAll}>
				<Icon name="file" size={14} /> Export all ({calibrator.data.rows.length})
			</button>
			<hr class="my-1 border-primary-500/30" />
			<ConfirmButton
				variant="ghost"
				icon="trash"
				class="w-full justify-start! px-2!"
				confirm="Clear this session?"
				disabled={calibrator.rows.length === 0}
				onconfirm={() => calibrator.clearSession()}
			>
				Clear session
			</ConfirmButton>
			<ConfirmButton
				variant="ghost"
				icon="trash"
				class="w-full justify-start! px-2!"
				confirm="Clear every session?"
				disabled={calibrator.data.rows.length === 0}
				onconfirm={() => calibrator.clearAll()}
			>
				Clear all
			</ConfirmButton>
		</Menu>
	</div>

	{#if status.current}
		<p
			class="mt-2 truncate text-xs {status.current.type === 'error'
				? 'text-red-400'
				: 'text-accent-300'}"
			role="status"
		>
			{status.current.msg}
		</p>
	{/if}
</div>
