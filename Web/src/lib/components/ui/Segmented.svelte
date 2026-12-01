<script lang="ts" generics="T extends string">
	import type { Snippet } from 'svelte';

	type Option = { value: T; label: string; title?: string };

	let {
		options,
		value = $bindable(),
		label,
		size = 'md',
		option
	}: {
		options: readonly Option[];
		value: T;
		/** Accessible name for the group. */
		label: string;
		size?: 'sm' | 'md';
		/** Custom content for each option, defaults to its label. */
		option?: Snippet<[Option]>;
	} = $props();
</script>

<div
	class="inline-flex rounded-sm border border-primary-500/40 bg-background-900/60 p-0.5"
	role="radiogroup"
	aria-label={label}
>
	{#each options as item (item.value)}
		<button
			type="button"
			role="radio"
			aria-checked={value === item.value}
			title={item.title}
			class="flex items-center gap-1.5 rounded-xs transition-colors outline-none focus-visible:ring-1 focus-visible:ring-accent-300
				{size === 'sm' ? 'h-6 px-2 text-xs' : 'h-7 px-3 text-sm'}
				{value === item.value
				? 'bg-accent-500/30 text-text-100'
				: 'text-text-600 hover:bg-accent-500/10 hover:text-text-300'}"
			onclick={() => (value = item.value)}
		>
			{#if option}
				{@render option(item)}
			{:else}
				{item.label}
			{/if}
		</button>
	{/each}
</div>
