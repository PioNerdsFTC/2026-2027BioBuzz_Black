<script lang="ts">
	import type { Snippet } from 'svelte';
	import Field from './Field.svelte';

	let { children }: { children?: Snippet } = $props();
</script>

<!-- The field is square, so size it to the smaller of the available width and height -->
<div class="flex min-h-0 grow items-center justify-center p-2" style="container-type: size">
	<div
		class="relative border border-primary-500"
		style="width: min(100cqw - 3rem, 100cqh - 3rem); height: min(100cqw - 3rem, 100cqh - 3rem);"
	>
		<Field />
		{@render children?.()}
	</div>
</div>
