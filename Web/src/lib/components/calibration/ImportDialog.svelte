<script lang="ts">
	import Button from '$lib/components/ui/Button.svelte';
	import Dialog from '$lib/components/ui/Dialog.svelte';
	import { calibrator, type ImportPreview } from '$lib/calibrator.svelte';

	let { preview }: { preview: ImportPreview } = $props();
</script>

<Dialog title="Import calibration CSV" onclose={() => (calibrator.importPreview = null)}>
	<p class="text-sm text-text-300">{preview.fileName}</p>
	<p class="mt-1 text-xs text-text-600">
		{preview.rows.length} valid rows
		{#if preview.skipped > 0}
			· <span class="text-yellow-300">{preview.skipped} skipped</span>
		{/if}
	</p>
	<p class="mt-3 text-xs text-text-700">
		Append keeps the {calibrator.data.rows.length} rows already here; Replace discards them.
	</p>

	{#snippet actions()}
		<Button variant="ghost" onclick={() => (calibrator.importPreview = null)}>Cancel</Button>
		<Button
			variant="danger"
			onclick={() => calibrator.commitImport('replace')}
			title="Discard the saved rows">Replace</Button
		>
		<Button
			variant="primary"
			onclick={() => calibrator.commitImport('append')}
			title="Keep the saved rows">Append</Button
		>
	{/snippet}
</Dialog>
