<script lang="ts">
	import { tick } from 'svelte';
	import { round } from '$lib/autonomous';

	let {
		value,
		onchange,
		label,
		scale = 1,
		digits = 2,
		step = 1,
		min,
		max,
		suffix,
		placeholder,
		title,
		disabled,
		class: className = ''
	}: {
		/** In base units (e.g. cm, radians); blank when undefined. */
		value: number | undefined;
		/** Receives base units, or NaN when cleared. */
		onchange: (value: number) => void;
		label: string;
		/** Display units per base unit. */
		scale?: number;
		digits?: number;
		/** `step`, `min` and `max` are in display units. */
		step?: number;
		min?: number;
		max?: number;
		suffix?: string;
		placeholder?: string;
		title?: string;
		disabled?: boolean;
		class?: string;
	} = $props();

	const shown = $derived(value === undefined ? '' : String(round(value * scale, digits)));

	async function commit(input: HTMLInputElement) {
		onchange(input.valueAsNumber / scale);

		// The parent may clamp or reject the value, leaving `value` unchanged; show what was kept
		await tick();
		input.value = shown;
	}
</script>

<label
	class="flex h-7 min-w-0 items-center rounded-sm bg-background-900 px-1.5 text-text-200 focus-within:ring-1 focus-within:ring-accent-400
		{disabled ? 'opacity-40' : ''} {className}"
	{title}
>
	<input
		type="number"
		class="w-full min-w-0 bg-transparent text-right tabular-nums outline-none placeholder:text-text-800"
		aria-label={label}
		value={shown}
		{step}
		{min}
		{max}
		{placeholder}
		{disabled}
		onfocus={(event) => event.currentTarget.select()}
		onchange={(event) => commit(event.currentTarget)}
	/>
	{#if suffix}
		<span class="ml-1 text-xs text-text-700">{suffix}</span>
	{/if}
</label>
