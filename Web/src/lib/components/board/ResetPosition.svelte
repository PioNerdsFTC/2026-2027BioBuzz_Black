<script lang="ts">
	import Icon from '$lib/components/Icon.svelte';
	import { headingToCenter, type Program } from '$lib/autonomous';

	let { program }: { program: Program } = $props();

	let busy = $state(false);
	let status: { type: 'info' | 'error'; msg: string } | null = $state(null);
	let statusTimeout: ReturnType<typeof setTimeout>;

	const startRotation = $derived(
		program.start.rotation ?? headingToCenter(program.start.x, program.start.y)
	);

	async function reset() {
		busy = true;
		clearTimeout(statusTimeout);

		const start = program.start;

		try {
			const response = await fetch('/dashboard/api/set-position', {
				method: 'POST',
				headers: { 'Content-Type': 'application/json' },
				body: JSON.stringify({ x: start.x, y: start.y, rotation: startRotation })
			});

			if (!response.ok)
				throw new Error((await response.text()) || `Robot responded with ${response.status}`);

			status = { type: 'info', msg: 'Robot position reset' };
			statusTimeout = setTimeout(() => (status = null), 3000);
		} catch (error) {
			status = { type: 'error', msg: error instanceof Error ? error.message : String(error) };
		} finally {
			busy = false;
		}
	}
</script>

<div class="mx-2 mb-2 rounded-sm border border-primary-500 px-4 py-3">
	<div class="mb-2 flex items-center justify-between">
		<h2 class="text-sm text-text-600">Autonomous start</h2>
		<span class="text-xs text-text-700">cm · rad</span>
	</div>

	<div class="mb-3 grid grid-cols-3 gap-2 text-sm text-text-300">
		<div class="rounded-sm bg-background-900 px-2 py-1">
			<span class="text-text-700">x</span>
			<span class="float-right">{program.start.x.toFixed(1)}</span>
		</div>
		<div class="rounded-sm bg-background-900 px-2 py-1">
			<span class="text-text-700">y</span>
			<span class="float-right">{program.start.y.toFixed(1)}</span>
		</div>
		<div class="rounded-sm bg-background-900 px-2 py-1">
			<span class="text-text-700">θ</span>
			<span class="float-right">{startRotation.toFixed(2)}</span>
		</div>
	</div>

	<button
		class="flex h-8 w-full items-center justify-center gap-2 rounded-sm border border-accent-500/60 px-2 text-text-500 hover:bg-accent-500/15 hover:text-text-200 disabled:opacity-40"
		disabled={busy}
		onclick={reset}
	>
		<Icon name="bot" size={15} />
		Reset robot to start
	</button>

	<p
		class="mt-2 min-h-4 truncate text-xs transition-opacity
			{status ? 'opacity-100' : 'opacity-0'}
			{status?.type === 'error' ? 'text-red-400' : 'text-accent-300'}"
		role="status"
		title={status?.msg}
	>
		{status?.msg}
	</p>
</div>
