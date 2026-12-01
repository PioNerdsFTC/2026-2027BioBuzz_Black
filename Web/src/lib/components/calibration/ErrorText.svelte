<script lang="ts">
	/** An odometry error fraction, coloured by how far off it is. */
	let { error, class: className = '' }: { error: number; class?: string } = $props();

	const tone = $derived(
		!Number.isFinite(error) || error < -1
			? 'text-red-400'
			: Math.abs(error) < 0.02
				? 'text-green-400'
				: Math.abs(error) < 0.05
					? 'text-yellow-300'
					: 'text-red-400'
	);
</script>

<span class="tabular-nums {tone} {className}">
	{#if !Number.isFinite(error)}
		—
	{:else if error < -1}
		wrong way
	{:else}
		{error > 0 ? '+' : error < 0 ? '−' : ''}{Math.abs(error * 100).toFixed(1)}%
	{/if}
</span>
