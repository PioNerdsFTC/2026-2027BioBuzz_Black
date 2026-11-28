<script lang="ts">
	import { FIELD_CM, ROBOT_SIZE } from '$lib/autonomous';

	let { x = $bindable(), y = $bindable(), rotation = $bindable() } = $props();
</script>

<div
	style="left: {(x / FIELD_CM) * 100}%; top: {(y / FIELD_CM) * 100}%; width: {(ROBOT_SIZE /
		FIELD_CM) *
		100}%; height: {(ROBOT_SIZE / FIELD_CM) * 100}%; transform: rotate({rotation}rad);"
	class="absolute -translate-x-1/2 -translate-y-1/2 rounded-lg bg-primary-700"
>
	<svg
		class="pointer-events-none absolute top-1/2 left-1/2 h-1/2 w-1/2 -translate-y-1/2 text-text-100"
		viewBox="0 0 100 100"
		fill="none"
		aria-hidden="true"
	>
		<path d="M8 50H82" stroke="currentColor" stroke-width="12" stroke-linecap="round" />
		<path d="M62 20L96 50L62 80Z" fill="currentColor" />
	</svg>
</div>
