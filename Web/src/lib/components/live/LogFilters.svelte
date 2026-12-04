<script lang="ts">
	import { hiddenLevels, LEVEL_DOTS } from './filter.svelte';
	import Button from '$lib/components/ui/Button.svelte';
	import Dot from '$lib/components/ui/Dot.svelte';
	import { download } from '$lib/files';
	import { formatLogs, robot, LOG_LEVELS, type LogLevel } from '$lib/robot.svelte';

	const counts = $derived(
		Object.fromEntries(
			LOG_LEVELS.map((level) => [level, robot.logs.filter((log) => log.level === level).length])
		) as Record<LogLevel, number>
	);
	const shown = $derived(robot.logs.filter((log) => !hiddenLevels[log.level]));

	function save() {
		const stamp = new Date().toISOString().slice(0, 19).replace(/[T:]/g, '-');
		download(`robot-logs-${stamp}.txt`, formatLogs(shown) + '\n', 'text/plain;charset=utf-8');
	}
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
			<Dot color={LEVEL_DOTS[level]} dim={hiddenLevels[level]} />
			{counts[level]}
		</button>
	{/each}
</div>

<Button
	variant="ghost"
	size="sm"
	icon="download"
	aria-label="Download shown logs"
	title="Download shown logs (.txt)"
	disabled={shown.length === 0}
	onclick={save}
/>
<Button
	variant="ghost"
	size="sm"
	icon="trash"
	aria-label="Clear logs"
	title="Clear logs"
	disabled={robot.logs.length === 0}
	onclick={() => robot.clearLogs()}
/>
