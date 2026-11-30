<script lang="ts">
	import type { Snippet } from 'svelte';

	let { top = false, children }: { top?: boolean; children: Snippet } = $props();
</script>

<div
	class="pointer-events-none absolute inset-x-0 flex justify-center {top
		? 'top-[8%]'
		: 'top-1/2 -translate-y-1/2'}"
>
	<p
		class="rounded-sm border border-primary-500/40 bg-background-950/85 px-3 py-1.5 text-sm text-text-500"
	>
		{@render children()}
	</p>
</div>
