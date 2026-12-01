import type { LogLevel } from '$lib/robot.svelte';

/** Log levels hidden from the log list. */
export const hiddenLevels = $state<Record<LogLevel, boolean>>({
	debug: false,
	info: false,
	warn: false,
	error: false
});
