<script lang="ts">
	import type { Snippet } from 'svelte';

	let { children }: { children: Snippet } = $props();
</script>

<p
	class="flex items-center justify-center gap-2 rounded-sm border border-dashed border-primary-500/30 px-4 py-5 text-center text-xs text-text-700"
>
	{@render children()}
</p>
