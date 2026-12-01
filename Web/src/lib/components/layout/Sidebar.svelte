<script lang="ts">
	import type { Snippet } from 'svelte';

	let {
		title,
		actions,
		children
	}: {
		title: string;
		/** Controls on the right of the title bar. */
		actions?: Snippet;
		/** Fills the remaining height; scroll inside it as needed. */
		children: Snippet;
	} = $props();
</script>

<aside class="flex min-h-0 flex-col border-l border-primary-500/60">
	<div class="flex h-14 shrink-0 items-center gap-2 border-b border-primary-500/60 px-4">
		<h2 class="text-lg text-text-500">{title}</h2>
		<div class="ml-auto flex items-center gap-1">
			{@render actions?.()}
		</div>
	</div>

	<div class="flex min-h-0 flex-1 flex-col">
		{@render children()}
	</div>
</aside>
