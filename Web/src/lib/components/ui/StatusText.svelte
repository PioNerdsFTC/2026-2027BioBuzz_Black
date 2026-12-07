<script lang="ts">
	import type { StatusMessage } from '$lib/status.svelte';

	/** The latest result of an action: accent for info, red for errors, blank when idle. */
	let { status, class: className = '' }: { status: StatusMessage; class?: string } = $props();
</script>

<p
	class="min-w-0 truncate text-xs transition-opacity {status.current
		? 'opacity-100'
		: 'opacity-0'} {status.current?.type === 'error'
		? 'text-red-400'
		: 'text-accent-300'} {className}"
	role="status"
	title={status.current?.msg}
>
	{status.current?.msg}
</p>
