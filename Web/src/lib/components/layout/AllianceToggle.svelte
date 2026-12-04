<script lang="ts">
	import Segmented from '$lib/components/ui/Segmented.svelte';
	import type { Alliance } from '$lib/autonomous';
	import { editor } from '$lib/editor.svelte';
	import { opmode } from '$lib/opmode.svelte';
	import { side } from '$lib/side.svelte';

	const options: { value: Alliance; label: string; title: string }[] = [
		{
			value: 'red',
			label: 'Red',
			title: 'Red alliance · moves the path and sets the robot to red'
		},
		{
			value: 'blue',
			label: 'Blue',
			title: 'Blue alliance · moves the path and sets the robot to blue'
		}
	];

	const dots: Record<Alliance, string> = { red: 'bg-red-500', blue: 'bg-blue-500' };

	// Keep the robot on the dashboard's side (after restarts, or once a running OpMode stops)
	$effect(() => side.resync());

	const title = $derived(
		opmode.robotAlliance === null
			? 'Robot side unknown (offline)'
			: side.synced
				? `Robot is on ${opmode.robotAlliance}`
				: `Robot is still on ${opmode.robotAlliance}${opmode.state === 'running' ? ' · stop the OpMode to switch' : ''}`
	);
</script>

<div class="flex items-center gap-2" {title}>
	<Segmented
		{options}
		value={editor.alliance}
		label="Alliance"
		onchange={(alliance) => side.set(alliance)}
	>
		{#snippet option(item)}
			<span class="h-2.5 w-2.5 rounded-xs {dots[item.value]}"></span>
			{item.label}
		{/snippet}
	</Segmented>

	<!-- Robot's own side: a matching swatch when in step, a pulsing one when it differs -->
	{#if opmode.robotAlliance}
		<span
			class="flex items-center gap-1 text-xs {side.synced ? 'text-text-700' : 'text-yellow-300'}"
			role="status"
			aria-label={title}
		>
			<span class="text-[0.65rem] tracking-wide uppercase">Robot</span>
			<span
				class="h-2.5 w-2.5 rounded-xs {dots[opmode.robotAlliance]} {side.synced || side.busy
					? ''
					: 'animate-pulse'}"
			></span>
		</span>
	{/if}

	{#if side.status.current?.type === 'error'}
		<span class="max-w-48 truncate text-xs text-red-400" title={side.status.current.msg}>
			{side.status.current.msg}
		</span>
	{/if}
</div>
