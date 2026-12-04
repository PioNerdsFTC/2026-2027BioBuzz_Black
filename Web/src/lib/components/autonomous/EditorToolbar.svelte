<script lang="ts">
	import Button from '$lib/components/ui/Button.svelte';
	import ConfirmButton from '$lib/components/ui/ConfirmButton.svelte';
	import Menu from '$lib/components/ui/Menu.svelte';
	import MenuDivider from '$lib/components/ui/MenuDivider.svelte';
	import MenuItem from '$lib/components/ui/MenuItem.svelte';
	import StatusText from '$lib/components/ui/StatusText.svelte';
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

<div class="flex items-center gap-2">
	<StatusText {status} class="flex-1" />

	<!-- Both replace one side with the other, so name the direction -->
	<ConfirmButton
		size="sm"
		icon="download"
		confirm="Replace this path?"
		disabled={busy}
		title="Replace this path with the one saved on the robot"
		onconfirm={load}
	>
		Load from robot
	</ConfirmButton>
	<Button
		size="sm"
		variant="primary"
		icon="upload"
		disabled={busy}
		title="Save this path to the robot"
		onclick={upload}
	>
		Upload
	</Button>

	<Menu label="Path file actions">
		<MenuItem icon="download" onclick={exportFile}>Export .json</MenuItem>
		<MenuItem icon="upload" disabled={busy} onclick={importFile}>Import .json…</MenuItem>
		<MenuDivider />
		<MenuItem
			icon="trash"
			confirm="Clear every waypoint?"
			disabled={editor.program.waypoints.length === 0 && editor.program.startActions.length === 0}
			onclick={() => editor.clear()}
		>
			Clear path
		</MenuItem>
	</Menu>
</div>
