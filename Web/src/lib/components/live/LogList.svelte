<script lang="ts">
	import { fade } from 'svelte/transition';
	import Icon from '$lib/components/Icon.svelte';
	import { stickToBottom } from '$lib/attachments';
	import { hiddenLevels } from './filter.svelte';
	import { robot, type LogLevel } from '$lib/robot.svelte';

	let pinned = $state(true);
	let list: HTMLElement;

	const logs = $derived(robot.logs.filter((log) => !hiddenLevels[log.level]));

	const STYLES: Record<LogLevel, { badge: string; text: string }> = {
		debug: { badge: 'bg-blue-300/80', text: 'text-text-700' },
		info: { badge: 'bg-blue-500', text: 'text-text-300' },
		warn: { badge: 'bg-yellow-500', text: 'text-yellow-200' },
		error: { badge: 'bg-red-500', text: 'text-red-400' }
	};

	const time = (ms: number) => new Date(ms).toLocaleTimeString([], { hour12: false });
</script>

<div class="relative min-h-0 flex-1">
	<ol
		bind:this={list}
		class="h-full overflow-y-auto py-1 text-sm"
		{@attach stickToBottom((value) => (pinned = value))}
	>
		{#each logs as log (log.id)}
			<li
				in:fade={{ duration: 150 }}
				class="grid grid-cols-[4.5rem_1rem_7rem_1fr] items-baseline gap-x-3 border-b border-accent-500/10 px-4 py-1"
			>
				<time class="text-xs text-text-800 tabular-nums">{time(log.time)}</time>
				<span
					class="grid h-4 w-4 place-items-center rounded-xs text-[0.65rem] text-black {STYLES[
						log.level
					].badge}"
					title={log.level}>{log.level[0].toUpperCase()}</span
				>
				<span class="truncate text-accent-300" title={log.tag}>{log.tag}</span>
				<p class="break-words whitespace-pre-wrap {STYLES[log.level].text}">{log.message}</p>
			</li>
		{:else}
			<li class="px-4 py-8 text-center text-text-700">
				{robot.logs.length ? 'No logs match the filter' : 'Waiting for logs…'}
			</li>
		{/each}
	</ol>

	{#if !pinned}
		<button
			transition:fade={{ duration: 100 }}
			class="absolute bottom-3 left-1/2 flex -translate-x-1/2 items-center gap-1.5 rounded-full border border-accent-400/60 bg-background-900 px-3 py-1 text-xs text-text-200 shadow-lg hover:bg-accent-500/25"
			onclick={() => list.scrollTo({ top: list.scrollHeight, behavior: 'smooth' })}
		>
			<Icon name="down" size={12} />
			Latest
		</button>
	{/if}
</div>
