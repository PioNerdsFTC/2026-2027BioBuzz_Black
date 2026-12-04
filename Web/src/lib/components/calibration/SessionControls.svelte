<script lang="ts">
	import type { Snippet } from 'svelte';
	import Menu from '$lib/components/ui/Menu.svelte';
	import StatusText from '$lib/components/ui/StatusText.svelte';
	import type { StatusMessage } from '$lib/status.svelte';

	/** Session name (with earlier sessions suggested) and a menu of file and clear actions. */
	let {
		value = $bindable(),
		sessions,
		status,
		children
	}: {
		value: string;
		sessions: string[];
		status: StatusMessage;
		/** Menu items. */
		children: Snippet;
	} = $props();

	const id = $props.id();
</script>

<div class="flex items-center gap-2 border-b border-primary-500/30 px-4 py-2">
	<input
		class="h-8 w-40 min-w-0 rounded-sm bg-background-900 px-2 text-sm text-text-200 outline-none focus:ring-1 focus:ring-accent-400"
		bind:value
		list="{id}-sessions"
		autocomplete="off"
		placeholder="Session name"
		aria-label="Session"
		title="Session: trials are grouped and exported by this name"
	/>
	<datalist id="{id}-sessions">
		{#each sessions as session (session)}
			<option value={session}></option>
		{/each}
	</datalist>

	<StatusText {status} class="flex-1" />

	<Menu label="Session actions">
		{@render children()}
	</Menu>
</div>
