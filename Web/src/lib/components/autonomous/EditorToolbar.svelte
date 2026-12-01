<script lang="ts">
	import Icon, { type IconName } from '$lib/components/Icon.svelte';
	import ConfirmButton from '$lib/components/ui/ConfirmButton.svelte';
	import { fetchProgram, parseProgram, uploadProgram } from '$lib/autonomous';
	import { editor } from '$lib/editor.svelte';
	import { download, pickFile } from '$lib/files';
	import { StatusMessage } from '$lib/status.svelte';

	const status = new StatusMessage();
	let busy = $state(false);

	async function run(task: () => Promise<string>) {
		busy = true;
		await status.run(task);
		busy = false;
	}

	const upload = () =>
		run(async () => {
			await uploadProgram(editor.program);
			return 'Uploaded to robot';
		});

	const load = () =>
		run(async () => {
			editor.replace(await fetchProgram(editor.alliance));
			return 'Loaded from robot';
		});

	function exportFile() {
		download(
			`autonomous-${editor.alliance}.json`,
			JSON.stringify(editor.program, null, '\t'),
			'application/json'
		);
	}

	const importFile = () =>
		run(async () => {
			const file = await pickFile('application/json,.json');
			if (!file) return '';

			const imported = parseProgram(JSON.parse(await file.text()), editor.alliance);
			if (!imported) throw new Error(`${file.name} is not an autonomous program`);

			editor.replace(imported);
			return `Imported ${file.name}`;
		});
</script>

{#snippet tool(icon: IconName, arrow: IconName, label: string, onclick: () => void)}
	<button
		class="flex h-8 items-center gap-0.5 rounded-sm px-2 text-text-500 hover:bg-accent-500/15 hover:text-text-200 disabled:opacity-40"
		disabled={busy}
		aria-label={label}
		title={label}
		{onclick}
	>
		<Icon name={icon} />
		<Icon name={arrow} size={12} />
	</button>
{/snippet}

<div class="flex items-center gap-1">
	<div class="flex gap-1" role="radiogroup" aria-label="Alliance">
		{#each ['red', 'blue'] as const as value}
			<button
				role="radio"
				aria-checked={editor.alliance === value}
				aria-label="{value} alliance"
				title="{value} alliance · resets the start position"
				class="h-6 w-6 rounded-sm border-2 transition
					{value === 'red' ? 'bg-red-500' : 'bg-blue-500'}
					{editor.alliance === value ? 'border-text-100' : 'border-transparent opacity-35 hover:opacity-70'}"
				onclick={() => editor.setAlliance(value)}
			></button>
		{/each}
	</div>

	<p
		class="min-w-0 flex-1 truncate px-3 text-xs transition-opacity
			{status.current ? 'opacity-100' : 'opacity-0'}
			{status.current?.type === 'error' ? 'text-red-400' : 'text-accent-300'}"
		role="status"
		title={status.current?.msg}
	>
		{status.current?.msg}
	</p>

	{@render tool('bot', 'down', 'Load from robot', load)}
	{@render tool('bot', 'up', 'Upload to robot', upload)}
	<span class="mx-1 h-5 w-px bg-primary-500/40"></span>
	{@render tool('file', 'down', 'Export file', exportFile)}
	{@render tool('file', 'up', 'Import file', importFile)}
	<span class="mx-1 h-5 w-px bg-primary-500/40"></span>
	<ConfirmButton
		variant="ghost"
		icon="trash"
		confirm="Clear path?"
		aria-label="Clear path"
		title="Clear path"
		onconfirm={() => editor.clear()}
	/>
</div>
