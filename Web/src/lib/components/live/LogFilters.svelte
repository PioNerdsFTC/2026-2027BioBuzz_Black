<script lang="ts">
	import { hiddenLevels } from './filter.svelte';
	import Button from '$lib/components/ui/Button.svelte';
	import { robot, LOG_LEVELS, type LogLevel } from '$lib/robot.svelte';

	const DOTS: Record<LogLevel, string> = {
		debug: 'bg-blue-300/80',
		info: 'bg-blue-500',
		warn: 'bg-yellow-500',
		error: 'bg-red-500'
	};

	const counts = $derived(
		Object.fromEntries(
			LOG_LEVELS.map((level) => [level, robot.logs.filter((log) => log.level === level).length])
		) as Record<LogLevel, number>
	);
</script>

<div class="flex items-center gap-0.5" role="group" aria-label="Show log levels">
	{#each LOG_LEVELS as level (level)}
		<button
			type="button"
			aria-label="{level} logs"
			aria-pressed={!hiddenLevels[level]}
			title="{hiddenLevels[level] ? 'Show' : 'Hide'} {level}"
			class="flex h-7 items-center gap-1.5 rounded-sm px-2 text-xs tabular-nums transition
				{hiddenLevels[level]
				? 'text-text-800 line-through hover:text-text-600'
				: 'text-text-400 hover:bg-accent-500/10'}"
			onclick={() => (hiddenLevels[level] = !hiddenLevels[level])}
		>
			<span class="h-2 w-2 rounded-full {DOTS[level]} {hiddenLevels[level] ? 'opacity-30' : ''}"
			></span>
			{counts[level]}
		</button>
	{/each}
</div>

<Button
	variant="ghost"
	size="sm"
	icon="trash"
	aria-label="Clear logs"
	title="Clear logs"
	disabled={robot.logs.length === 0}
	onclick={() => robot.clearLogs()}
/>
