<script lang="ts">
	import Robot from '$lib/components/board/Robot.svelte';
	import { FIELD_CM, type Pose } from '$lib/autonomous';
	import { calibrator } from '$lib/calibrator.svelte';
	import { DIRECTION_VECTOR } from '$lib/calibration';
	import { robot } from '$lib/robot.svelte';

	const S = FIELD_CM / 100;

	/** Where the trial starts: the captured pose while running, else the robot right now. */
	const origin = $derived<Pose | null>(
		calibrator.active?.start ?? (robot.hasPose ? robot.pose : null)
	);
	const vector = $derived(DIRECTION_VECTOR[calibrator.active?.direction ?? calibrator.direction]);
	const distance = $derived(calibrator.active?.targetCm ?? calibrator.targetCm);
	const target = $derived(
		origin && { x: origin.x + vector.x * distance, y: origin.y + vector.y * distance }
	);
</script>

{#if origin && target}
	<svg
		class="pointer-events-none absolute inset-0 h-full w-full overflow-visible"
		viewBox="0 0 {FIELD_CM} {FIELD_CM}"
		aria-hidden="true"
	>
		<!-- Planned travel to the tape-measured target -->
		<line
			x1={origin.x}
			y1={origin.y}
			x2={target.x}
			y2={target.y}
			class={calibrator.active ? 'stroke-accent-200/70' : 'stroke-accent-200/40'}
			stroke-width={0.4 * S}
			stroke-dasharray="{1.2 * S} {0.8 * S}"
		/>
		<circle
			cx={target.x}
			cy={target.y}
			r={1.6 * S}
			class="fill-none {calibrator.active ? 'stroke-accent-200' : 'stroke-accent-200/50'}"
			stroke-width={0.4 * S}
		/>
		<circle cx={target.x} cy={target.y} r={0.4 * S} class="fill-accent-200" />

		<!-- Travel so far, as the odometry sees it -->
		{#if calibrator.active}
			<line
				x1={origin.x}
				y1={origin.y}
				x2={robot.pose.x}
				y2={robot.pose.y}
				class="stroke-text-50"
				stroke-width={0.5 * S}
				stroke-linecap="round"
			/>
		{/if}
	</svg>

	{#if calibrator.active}
		<Robot pose={calibrator.active.start} ghost label="Trial start" />
	{/if}
{/if}
