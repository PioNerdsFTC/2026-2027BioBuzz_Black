import type { LogLevel } from '$lib/robot.svelte';

/** Log levels hidden from the log list. Debug (e.g. movement) starts hidden. */
export const hiddenLevels = $state<Record<LogLevel, boolean>>({
	debug: true,
	info: false,
	warn: false,
	error: false
});

export const LEVEL_DOTS: Record<LogLevel, string> = {
	debug: 'bg-blue-300/80',
	info: 'bg-blue-500',
	warn: 'bg-yellow-500',
	error: 'bg-red-500'
};
