<script lang="ts">
	import type { Pose } from '$lib/autonomous';
	import { degrees, settings } from '$lib/settings.svelte';

	let { pose }: { pose: Pose | null } = $props();
</script>

<dl class="flex items-baseline gap-4 text-sm tabular-nums">
	{#each [['x', pose?.x], ['y', pose?.y]] as const as [axis, value]}
		<div class="flex items-baseline gap-1.5">
			<dt class="text-text-700">{axis}</dt>
			<dd class="w-14 text-right text-text-200">
				{value === undefined ? '—' : settings.length(value)}
			</dd>
		</div>
	{/each}
	<div class="flex items-baseline gap-1.5">
		<dt class="text-text-700">θ</dt>
		<dd class="w-14 text-right text-text-200">{pose ? `${degrees(pose.rotation)}°` : '—'}</dd>
	</div>
	<span class="text-xs text-text-700">{settings.suffix}</span>
</dl>
