<script lang="ts">
	import type { Snippet } from 'svelte';
	import { modal } from '$lib/attachments';

	let {
		title,
		onclose,
		children,
		actions
	}: {
		title: string;
		/** Escape and Cancel both land here. */
		onclose: () => void;
		children: Snippet;
		actions?: Snippet;
	} = $props();

	const id = $props.id();
</script>

<dialog
	{@attach modal}
	aria-labelledby="{id}-title"
	class="m-auto w-full max-w-sm rounded-sm border border-primary-500/70 bg-background-950 font-mono text-text-400 shadow-2xl backdrop:bg-background-950/75 backdrop:backdrop-blur-[2px]"
	oncancel={(event) => {
		event.preventDefault();
		onclose();
	}}
>
	<h2 id="{id}-title" class="border-b border-primary-500/40 px-4 py-3 text-text-300">{title}</h2>
	<div class="p-4">
		{@render children()}
	</div>
	{#if actions}
		<div class="flex justify-end gap-2 border-t border-primary-500/40 px-4 py-3">
			{@render actions()}
		</div>
	{/if}
</dialog>
