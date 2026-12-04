<script lang="ts">
	import FlywheelReadout from './FlywheelReadout.svelte';
	import PoseReadout from './PoseReadout.svelte';
	import ConfirmButton from '$lib/components/ui/ConfirmButton.svelte';
	import StatusText from '$lib/components/ui/StatusText.svelte';
	import { headingToCenter } from '$lib/autonomous';
	import { editor } from '$lib/editor.svelte';
	import { robot } from '$lib/robot.svelte';
	import { StatusMessage } from '$lib/status.svelte';

	const status = new StatusMessage();
	let busy = $state(false);

	const start = $derived({
		...editor.program.start,
		rotation:
			editor.program.start.rotation ??
			headingToCenter(editor.program.start.x, editor.program.start.y)
	});

	async function reset() {
		busy = true;
		await status.run(async () => {
			await robot.setPose(start);
			return 'Position set to autonomous start';
		});
		busy = false;
	}
</script>

<div class="flex h-12 shrink-0 items-center gap-5 border-b border-primary-500/30 px-4">
	<PoseReadout pose={robot.hasPose ? robot.pose : null} />

	<div class="flex gap-4">
		<FlywheelReadout piece="pollen" telemetry={robot.launcher.pollen} />
		<FlywheelReadout piece="nectar" telemetry={robot.launcher.nectar} />
	</div>

	<StatusText {status} class="ml-auto" />

	<!-- Hovering or arming shows the start footprint on the field before committing -->
	<div
		role="presentation"
		onpointerenter={() => (editor.previewStart = true)}
		onpointerleave={() => (editor.previewStart = false)}
	>
		<ConfirmButton
			size="sm"
			icon="crosshair"
			confirm="Overwrite position?"
			disabled={busy}
			title="Tell the robot it is at the autonomous start (dashed outline)"
			onconfirm={reset}
		>
			Set to start
		</ConfirmButton>
	</div>
</div>
