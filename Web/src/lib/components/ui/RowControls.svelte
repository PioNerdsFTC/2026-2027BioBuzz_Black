<script lang="ts">
	import Button from './Button.svelte';

	/** Reorder and remove buttons for a list row; they appear when the row (a `group`) is hovered. */
	let {
		index,
		count,
		label,
		onmove,
		onremove
	}: {
		index: number;
		count: number;
		/** Names the row for screen readers, e.g. "waypoint 2". */
		label: string;
		onmove?: (offset: number) => void;
		onremove: () => void;
	} = $props();
</script>

<span class="flex opacity-0 group-focus-within:opacity-100 group-hover:opacity-100">
	{#if onmove}
		<Button
			variant="ghost"
			size="xs"
			icon="chevronUp"
			aria-label="Move {label} up"
			disabled={index === 0}
			onclick={() => onmove(-1)}
		/>
		<Button
			variant="ghost"
			size="xs"
			icon="chevronDown"
			aria-label="Move {label} down"
			disabled={index === count - 1}
			onclick={() => onmove(1)}
		/>
	{/if}
	<Button
		variant="ghost"
		size="xs"
		icon="x"
		class="hover:text-red-400"
		aria-label="Remove {label}"
		onclick={onremove}
	/>
</span>
