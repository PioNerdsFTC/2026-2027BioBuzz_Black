<script lang="ts">
	import { FIELD_CM, ROBOT_SIZE, type Pose } from '$lib/autonomous';

	let {
		pose,
		ghost = false,
		label
	}: {
		pose: Pose;
		/** A dashed outline, for where the robot was or will be. */
		ghost?: boolean;
		label?: string;
	} = $props();

	const percent = (cm: number) => (cm / FIELD_CM) * 100;
</script>

<div
	style="left: {percent(pose.x)}%; top: {percent(pose.y)}%; width: {percent(
		ROBOT_SIZE
	)}%; height: {percent(ROBOT_SIZE)}%; transform: translate(-50%, -50%) rotate({pose.rotation}rad);"
	class="pointer-events-none absolute rounded-lg
		{ghost
		? 'border-2 border-dashed border-text-300/60 text-text-300/70'
		: 'bg-primary-700 text-text-100 shadow-lg'}"
	title={label}
>
	<!-- Heading arrow; 0 rad faces +x -->
	<svg
		class="absolute top-1/2 left-1/2 h-1/2 w-1/2 -translate-y-1/2"
		viewBox="0 0 100 100"
		fill="none"
		aria-hidden="true"
	>
		<path d="M8 50H82" stroke="currentColor" stroke-width="12" stroke-linecap="round" />
		<path d="M62 20L96 50L62 80Z" fill="currentColor" />
	</svg>
</div>
