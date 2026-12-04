<script lang="ts" generics="T extends string">
	type Option = { value: T; label: string; title?: string };

	let {
		options,
		value = $bindable(),
		label,
		disabled,
		placeholder,
		title,
		class: className = ''
	}: {
		options: readonly Option[];
		value: T;
		/** Accessible name. */
		label: string;
		disabled?: boolean;
		/** Shown as the only option when there are none. */
		placeholder?: string;
		title?: string;
		class?: string;
	} = $props();
</script>

<select
	class="h-8 min-w-0 rounded-sm border border-primary-500/40 bg-background-900 px-2 text-sm text-text-300 outline-none focus:border-accent-400 disabled:pointer-events-none disabled:opacity-40 {className}"
	bind:value
	aria-label={label}
	{title}
	disabled={disabled || options.length === 0}
>
	{#if options.length === 0}
		<option value="">{placeholder ?? 'None'}</option>
	{:else}
		{#each options as option (option.value)}
			<option value={option.value} title={option.title}>{option.label}</option>
		{/each}
	{/if}
</select>
