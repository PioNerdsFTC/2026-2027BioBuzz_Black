<script lang="ts">
	import PoseReadout from './PoseReadout.svelte';
	import ConfirmButton from '$lib/components/ui/ConfirmButton.svelte';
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
			return 'Robot moved to start';
		});
		busy = false;
	}
</script>

<div class="flex h-12 shrink-0 items-center gap-4 border-b border-primary-500/30 px-4">
	<PoseReadout pose={robot.hasPose ? robot.pose : null} />

	<p
		class="ml-auto truncate text-xs {status.current?.type === 'error'
			? 'text-red-400'
			: 'text-accent-300'}"
		role="status"
	>
		{status.current?.msg}
	</p>

	<!-- Hovering or arming shows the start footprint on the field before committing -->
	<div
		role="presentation"
		onpointerenter={() => (editor.previewStart = true)}
		onpointerleave={() => (editor.previewStart = false)}
	>
		<ConfirmButton
			size="sm"
			icon="crosshair"
			confirm="Overwrite robot position?"
			disabled={busy}
			title="Set the robot's position to the autonomous start"
			onconfirm={reset}
		>
			Reset to auto start
		</ConfirmButton>
	</div>
</div>
