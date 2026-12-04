<script lang="ts">
	/**
	 * A horizontal bar of `value` against `target`. The track runs to `max` × target so overshoot
	 * stays visible, with a tick at the target.
	 */
	let {
		value,
		target,
		max = 1.5,
		tone = 'bg-accent-400',
		label
	}: { value: number; target: number; max?: number; tone?: string; label: string } = $props();

	const fraction = $derived(
		target > 0 ? Math.min(Math.max(value / target, 0), max) / max : value > 0 ? 1 : 0
	);
</script>

<div
	class="relative h-2 rounded-full bg-background-900"
	role="meter"
	aria-label={label}
	aria-valuenow={value}
	aria-valuemin={0}
	aria-valuemax={target * max}
>
	<div
		class="h-full rounded-full transition-[width] duration-150 {tone}"
		style="width: {fraction * 100}%"
	></div>
	{#if target > 0}
		<div class="absolute -top-1 -bottom-1 w-0.5 bg-text-100" style="left: {100 / max}%"></div>
	{/if}
</div>
