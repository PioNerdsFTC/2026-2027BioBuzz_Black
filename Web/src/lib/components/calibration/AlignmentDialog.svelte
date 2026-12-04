<script lang="ts">
	import HeadingDial from './HeadingDial.svelte';
	import Icon from '$lib/components/Icon.svelte';
	import Button from '$lib/components/ui/Button.svelte';
	import Dialog from '$lib/components/ui/Dialog.svelte';
	import { normalizeAngle } from '$lib/autonomous';
	import { calibrator } from '$lib/calibrator.svelte';
	import { DIRECTION_ARROWS, DIRECTION_LABELS } from '$lib/calibration';
	import { robot } from '$lib/robot.svelte';
	import { degrees } from '$lib/settings.svelte';

	/** Within a degree of 0 rad counts as aligned. */
	const TOLERANCE = Math.PI / 180;

	const rotation = $derived(normalizeAngle(robot.pose.rotation));
	const aligned = $derived(Math.abs(rotation) <= TOLERANCE);
</script>

<Dialog title="Face 0°" onclose={() => (calibrator.aligning = false)}>
	<div class="flex flex-col items-center gap-3">
		<HeadingDial {rotation} {aligned} />

		<p
			class="flex items-center gap-2 text-base whitespace-nowrap {aligned
				? 'text-green-400'
				: 'text-yellow-300'}"
			aria-live="polite"
		>
			{#if aligned}
				<Icon name="check" size={18} />
				Aligned
			{:else if Math.abs(rotation) > Math.PI - TOLERANCE}
				Turn around
			{:else}
				<Icon name={rotation > 0 ? 'rotateCcw' : 'rotateCw'} size={18} />
				Rotate {degrees(Math.abs(rotation))}° {rotation > 0 ? 'counter-clockwise' : 'clockwise'}
			{/if}
		</p>

		<p class="flex items-center gap-1.5 text-xs text-text-600" title="Then push the robot this far">
			then
			<Icon name={DIRECTION_ARROWS[calibrator.direction]} size={13} class="text-accent-300" />
			{DIRECTION_LABELS[calibrator.direction]}
			{calibrator.distanceIn} in
		</p>
	</div>

	{#snippet actions()}
		<Button variant="ghost" onclick={() => (calibrator.aligning = false)}>Cancel</Button>
		<!-- Enter starts: the dialog focuses this button when it opens -->
		<!-- svelte-ignore a11y_autofocus -->
		<Button
			variant={aligned ? 'primary' : 'secondary'}
			icon="play"
			autofocus
			onclick={() => calibrator.confirm()}
		>
			{aligned ? 'Start' : 'Start anyway'}
		</Button>
	{/snippet}
</Dialog>
