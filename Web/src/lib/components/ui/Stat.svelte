<script lang="ts">
	import type { Snippet } from 'svelte';

	/** A labelled value; `size="lg"` is the headline number of a section. */
	let {
		label,
		value,
		unit,
		size = 'md',
		tone = 'text-text-100',
		title,
		children
	}: {
		label?: string;
		value?: string | number;
		unit?: string;
		size?: 'sm' | 'md' | 'lg';
		tone?: string;
		title?: string;
		/** Replaces `value`, e.g. for coloured text. */
		children?: Snippet;
	} = $props();

	const sizes = { sm: 'text-sm', md: 'text-lg', lg: 'text-4xl' };
</script>

<div class="flex min-w-0 flex-col" {title}>
	{#if label}<span class="text-[0.65rem] tracking-wide text-text-700 uppercase">{label}</span>{/if}
	<span class="flex items-baseline gap-1 tabular-nums">
		<span class="{sizes[size]} {tone}">
			{#if children}{@render children()}{:else}{value ?? '—'}{/if}
		</span>
		{#if unit}<span class="text-xs text-text-600">{unit}</span>{/if}
	</span>
</div>
