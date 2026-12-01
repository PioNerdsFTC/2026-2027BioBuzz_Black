<script lang="ts">
	import { robot, type Health } from '$lib/robot.svelte';

	const STATES: Record<Health, { label: string; dot: string; text: string }> = {
		connecting: { label: 'Connecting…', dot: 'bg-text-700 animate-pulse', text: 'text-text-600' },
		healthy: { label: 'Healthy', dot: 'bg-green-500', text: 'text-green-400' },
		unhealthy: { label: 'Unhealthy', dot: 'bg-yellow-400', text: 'text-yellow-300' },
		offline: { label: 'Robot offline', dot: 'bg-red-500 animate-pulse', text: 'text-red-400' }
	};

	const state = $derived(STATES[robot.health]);
	const noTelemetry = $derived(robot.health === 'healthy' && !robot.streaming);
</script>

<div
	class="flex items-center gap-2 text-sm"
	role="status"
	title="Health check: {robot.health} · telemetry {robot.streaming ? 'streaming' : 'disconnected'}"
>
	<span class="h-2 w-2 rounded-full {state.dot}"></span>
	<span class={state.text}>{state.label}</span>
	{#if noTelemetry}
		<span class="text-yellow-300">· no telemetry</span>
	{/if}
</div>
