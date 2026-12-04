<script lang="ts">
	import type { Snippet } from 'svelte';

	let {
		title,
		meta,
		actions,
		active = false,
		class: className = '',
		children
	}: {
		title?: string;
		/** Small muted text beside the title, e.g. a count. */
		meta?: string | Snippet;
		/** Controls on the right of the title row. */
		actions?: Snippet;
		/** Highlights a section that is waiting on the user, e.g. a running trial. */
		active?: boolean;
		class?: string;
		children: Snippet;
	} = $props();
</script>

<section
	class="border-b px-4 py-3 last:border-b-0 {active
		? 'border-accent-500/40 bg-accent-500/5'
		: 'border-primary-500/30'} {className}"
>
	{#if title || meta || actions}
		<header class="mb-2 flex min-h-6 items-center gap-2">
			{#if title}<h3 class="text-xs tracking-wide text-text-600 uppercase">{title}</h3>{/if}
			{#if typeof meta === 'string'}
				<span class="text-xs text-text-700 tabular-nums">{meta}</span>
			{:else if meta}
				{@render meta()}
			{/if}
			{#if actions}<div class="ml-auto flex items-center gap-1">{@render actions()}</div>{/if}
		</header>
	{/if}
	{@render children()}
</section>
