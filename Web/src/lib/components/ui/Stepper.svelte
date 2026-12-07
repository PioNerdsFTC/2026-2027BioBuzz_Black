<script lang="ts">
	import type { Snippet } from 'svelte';

	/** −/+ buttons around a value. The parent clamps; buttons disable at `min`/`max`. */
	let {
		value,
		onchange,
		step = 1,
		min = -Infinity,
		max = Infinity,
		label,
		showStep = false,
		children
	}: {
		value: number;
		onchange: (value: number) => void;
		step?: number;
		min?: number;
		max?: number;
		label: string;
		/** Label the buttons with the step size, e.g. "−50". */
		showStep?: boolean;
		/** Replaces the plain value, e.g. with an editable field. */
		children?: Snippet;
	} = $props();

	const button =
		'h-full px-2 text-text-500 hover:bg-accent-500/15 hover:text-text-100 disabled:pointer-events-none disabled:opacity-30';
</script>

<span
	class="flex h-7 items-center overflow-hidden rounded-sm bg-background-900 text-xs"
	role="group"
	aria-label={label}
>
	<button
		type="button"
		class={button}
		aria-label="Decrease {label}"
		disabled={value <= min}
		onclick={() => onchange(value - step)}
	>
		−{showStep ? step : ''}
	</button>
	{#if children}
		{@render children()}
	{:else}
		<span class="min-w-4 text-center text-sm text-text-100 tabular-nums">{value}</span>
	{/if}
	<button
		type="button"
		class={button}
		aria-label="Increase {label}"
		disabled={value >= max}
		onclick={() => onchange(value + step)}
	>
		+{showStep ? step : ''}
	</button>
</span>
