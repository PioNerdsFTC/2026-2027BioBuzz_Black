<script lang="ts">
	import PathLines from './PathLines.svelte';
	import BoardMessage from '$lib/components/board/BoardMessage.svelte';
	import { clamp, round, FIELD_CM, ROBOT_SIZE, type Selection } from '$lib/autonomous';
	import { editor } from '$lib/editor.svelte';
	import { settings } from '$lib/settings.svelte';

	let field: HTMLDivElement;
	let dragging = $state<Selection>(null);
	/** A curve handle being dragged: control point 1 or 2 of the leg arriving at a waypoint. */
	let draggingHandle = $state<{ index: number; handle: 1 | 2 } | null>(null);
	let pointer = $state<{ x: number; y: number } | null>(null);

	const program = $derived(editor.program);
	const percent = (cm: number) => (cm / FIELD_CM) * 100;

	function toField(event: PointerEvent) {
		const rect = field.getBoundingClientRect();

		return {
			x: round(clamp(((event.clientX - rect.left) / rect.width) * FIELD_CM), 1),
			y: round(clamp(((event.clientY - rect.top) / rect.height) * FIELD_CM), 1)
		};
	}

	function onpointerdown(event: PointerEvent) {
		// Only clicks on empty field add waypoints; markers start drags instead
		if (event.button === 0 && event.target === field) editor.addWaypoint(toField(event));
	}

	function startDrag(event: PointerEvent, target: Selection) {
		if (event.button !== 0) return;

		event.stopPropagation();
		(event.currentTarget as HTMLElement).setPointerCapture(event.pointerId);
		dragging = editor.selected = target;
	}

	function startHandleDrag(event: PointerEvent, index: number, handle: 1 | 2) {
		if (event.button !== 0) return;

		event.stopPropagation();
		(event.currentTarget as HTMLElement).setPointerCapture(event.pointerId);
		draggingHandle = { index, handle };
	}

	function onpointermove(event: PointerEvent) {
		const position = (pointer = toField(event));

		if (draggingHandle) {
			editor.setHandle(draggingHandle.index, draggingHandle.handle, position);
		} else if (dragging !== null) {
			// Moving a point also moves the curve handles attached to it
			editor.moveNode(dragging, position);
		}
	}

	function endDrag() {
		dragging = null;
		draggingHandle = null;
	}

	/** The curved legs touching the selected point, whose handles are shown. */
	const handled = $derived.by(() => {
		const node =
			editor.selected === 'start' ? 0 : editor.selected === null ? -1 : editor.selected + 1;

		return program.waypoints.flatMap((point, i) =>
			point.curve && (node === i || node === i + 1) ? [{ index: i, curve: point.curve }] : []
		);
	});

	/** The dragged marker's position, else the pointer's. */
	const readout = $derived.by(() => {
		if (draggingHandle) {
			const curve = program.waypoints[draggingHandle.index]?.curve;
			if (curve) {
				return draggingHandle.handle === 1
					? { x: curve.x1, y: curve.y1 }
					: { x: curve.x2, y: curve.y2 };
			}
		}

		if (dragging === 'start') return program.start;
		return dragging !== null ? program.waypoints[dragging] : pointer;
	});
</script>

<div
	bind:this={field}
	role="application"
	aria-label="Autonomous path: click to add a waypoint"
	class="absolute inset-0 cursor-crosshair touch-none"
	{onpointerdown}
	{onpointermove}
	onpointerup={endDrag}
	onpointercancel={endDrag}
	onpointerleave={() => (pointer = null)}
>
	<PathLines {program} selected={editor.selected} />

	<!-- Starting position, the 18 in. robot footprint -->
	<button
		type="button"
		aria-label="Start"
		title="Start · drag to move"
		style="left: {percent(program.start.x)}%; top: {percent(program.start.y)}%; width: {percent(
			ROBOT_SIZE
		)}%; height: {percent(ROBOT_SIZE)}%;"
		class="absolute -translate-x-1/2 -translate-y-1/2 cursor-grab rounded-sm border-2 active:cursor-grabbing
			{editor.alliance === 'red' ? 'border-red-400 bg-red-500/30' : 'border-blue-400 bg-blue-500/30'}
			{editor.selected === 'start' ? 'outline-2 outline-offset-2 outline-accent-200' : ''}"
		onpointerdown={(event) => startDrag(event, 'start')}
	>
		{#if program.startActions.length}
			<span class="absolute top-0.5 right-0.5 h-2 w-2 rounded-full bg-accent-200"></span>
		{/if}
	</button>

	{#each program.waypoints as point, i}
		<button
			type="button"
			aria-label="Waypoint {i + 1}"
			title="Waypoint {i + 1} · drag to move, right-click or Delete to remove"
			style="left: {percent(point.x)}%; top: {percent(point.y)}%;"
			class="absolute flex h-6 w-6 -translate-x-1/2 -translate-y-1/2 cursor-grab items-center justify-center rounded-full border text-xs font-semibold active:cursor-grabbing
				{editor.selected === i
				? 'border-accent-100 bg-accent-200 text-background-950'
				: 'border-accent-300 bg-background-950 text-accent-200'}"
			onpointerdown={(event) => startDrag(event, i)}
			oncontextmenu={(event) => {
				event.preventDefault();
				editor.removeWaypoint(i);
			}}
			onkeydown={(event) => {
				if (event.key === 'Delete' || event.key === 'Backspace') editor.removeWaypoint(i);
			}}
		>
			{i + 1}
			{#if point.actions.length}
				<span
					class="absolute -top-0.5 -right-0.5 h-2 w-2 rounded-full border border-background-950 bg-accent-200"
				></span>
			{/if}
		</button>
	{/each}

	<!-- Curve handles, above the waypoints so they stay grabbable when they overlap one -->
	{#each handled as { index, curve }}
		{#each [1, 2] as const as handle}
			<button
				type="button"
				aria-label="Waypoint {index + 1} curve handle {handle}"
				title="Curve handle · drag to bend waypoint {index + 1}'s leg"
				style="left: {percent(handle === 1 ? curve.x1 : curve.x2)}%; top: {percent(
					handle === 1 ? curve.y1 : curve.y2
				)}%;"
				class="absolute h-3.5 w-3.5 -translate-x-1/2 -translate-y-1/2 rotate-45 cursor-grab border border-accent-100 bg-background-950 active:cursor-grabbing"
				onpointerdown={(event) => startHandleDrag(event, index, handle)}
			></button>
		{/each}
	{/each}

	{#if readout}
		<div
			class="pointer-events-none absolute right-1.5 bottom-1.5 rounded-xs bg-background-950/85 px-1.5 py-0.5 text-xs text-text-400 tabular-nums"
		>
			{settings.length(readout.x)}, {settings.length(readout.y)}
			<span class="text-text-700">{settings.suffix}</span>
		</div>
	{/if}

	{#if program.waypoints.length === 0}
		<BoardMessage top>Click the field to add a waypoint</BoardMessage>
	{/if}
</div>
