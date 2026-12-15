<script lang="ts">
	import EditorToolbar from './EditorToolbar.svelte';
	import PathRow, { PATH_GRID } from './PathRow.svelte';
	import Icon from '$lib/components/Icon.svelte';
	import Button from '$lib/components/ui/Button.svelte';
	import RowControls from '$lib/components/ui/RowControls.svelte';
	import NumberField from '$lib/components/ui/NumberField.svelte';
	import { clamp, normalizeAngle, MAX_TOLERANCE, type Waypoint } from '$lib/autonomous';
	import { editor } from '$lib/editor.svelte';
	import { settings } from '$lib/settings.svelte';

	const DEGREES = 180 / Math.PI;

	const program = $derived(editor.program);
	const waypoints = $derived(program.waypoints);

	function setTolerance(point: Waypoint, value: number) {
		if (!Number.isFinite(value)) return;
		point.tolerance = clamp(value, 0.1, MAX_TOLERANCE);
	}

	function setRotation(point: { rotation?: number }, value: number) {
		point.rotation = Number.isFinite(value) ? normalizeAngle(value) : undefined;
	}
</script>

{#snippet length(value: number, label: string, onchange: (value: number) => void)}
	<NumberField
		{value}
		{label}
		{onchange}
		scale={settings.scale}
		digits={settings.unit === 'cm' ? 1 : 2}
		step={settings.unit === 'cm' ? 1 : 0.5}
	/>
{/snippet}

{#snippet heading(point: { rotation?: number }, label: string)}
	<NumberField
		value={point.rotation}
		{label}
		scale={DEGREES}
		digits={1}
		step={5}
		suffix="°"
		placeholder="keep"
		title="Heading in degrees; blank keeps the current heading"
		onchange={(value) => setRotation(point, value)}
	/>
{/snippet}

<div class="flex min-h-0 flex-1 flex-col">
	<div class="border-b border-primary-500/30 px-4 py-2">
		<EditorToolbar />
	</div>

	<div class="min-h-0 flex-1 overflow-y-auto p-4">
		<div class="{PATH_GRID} px-2 pb-1 text-right text-xs text-text-700">
			<span></span>
			<span>x {settings.suffix}</span>
			<span>y {settings.suffix}</span>
			<span title="Tolerance: how close counts as reached, on each axis">± {settings.suffix}</span>
			<span title="Heading in degrees">θ</span>
		</div>

		<PathRow
			selected={editor.selected === 'start'}
			onselect={() => editor.toggle('start')}
			bind:actions={program.startActions}
		>
			{#snippet marker()}
				<span
					title="Start"
					class="h-4 w-4 rounded-sm border-2 {editor.alliance === 'red'
						? 'border-red-400 bg-red-500/30'
						: 'border-blue-400 bg-blue-500/30'}"
				></span>
			{/snippet}
			{#snippet fields()}
				{@render length(program.start.x, 'Start x', (value) =>
					editor.moveNode('start', { x: value })
				)}
				{@render length(program.start.y, 'Start y', (value) =>
					editor.moveNode('start', { y: value })
				)}
				<span></span>
				{@render heading(program.start, 'Start heading')}
			{/snippet}
		</PathRow>

		{#each waypoints as point, i}
			<PathRow
				selected={editor.selected === i}
				onselect={() => editor.toggle(i)}
				bind:actions={point.actions}
			>
				{#snippet marker()}
					<span
						class="grid h-5 w-5 place-items-center rounded-full border text-[0.65rem] font-semibold
							{editor.selected === i
							? 'border-accent-100 bg-accent-200 text-background-950'
							: 'border-accent-300 text-accent-200'}">{i + 1}</span
					>
				{/snippet}
				{#snippet fields()}
					{@render length(point.x, `Waypoint ${i + 1} x`, (value) =>
						editor.moveNode(i, { x: value })
					)}
					{@render length(point.y, `Waypoint ${i + 1} y`, (value) =>
						editor.moveNode(i, { y: value })
					)}
					{@render length(point.tolerance, `Waypoint ${i + 1} tolerance`, (value) =>
						setTolerance(point, value)
					)}
					{@render heading(point, `Waypoint ${i + 1} heading`)}
				{/snippet}
				{#snippet details()}
					{#if point.curve}
						<div
							class="mb-2 grid grid-cols-[3.5rem_repeat(4,4.75rem)] items-center gap-2 text-xs text-text-700"
						>
							<span title="Control points of the curve arriving here: two (x, y) pairs">Curve</span>
							{@render length(point.curve.x1, `Waypoint ${i + 1} curve handle 1 x`, (value) =>
								editor.setHandle(i, 1, { x: value })
							)}
							{@render length(point.curve.y1, `Waypoint ${i + 1} curve handle 1 y`, (value) =>
								editor.setHandle(i, 1, { y: value })
							)}
							{@render length(point.curve.x2, `Waypoint ${i + 1} curve handle 2 x`, (value) =>
								editor.setHandle(i, 2, { x: value })
							)}
							{@render length(point.curve.y2, `Waypoint ${i + 1} curve handle 2 y`, (value) =>
								editor.setHandle(i, 2, { y: value })
							)}
						</div>
					{/if}
				{/snippet}
				{#snippet controls()}
					<button
						class="grid h-6 w-6 place-items-center rounded-sm {point.curve
							? 'bg-accent-300/20 text-accent-200'
							: 'text-text-700 hover:text-text-300'}"
						aria-label="Curve the leg to waypoint {i + 1}"
						aria-pressed={!!point.curve}
						title={point.curve
							? 'Curved leg · click to drive straight'
							: 'Drive a curve to this waypoint instead of a straight line'}
						onclick={() => editor.toggleCurve(i)}
					>
						<Icon name="curve" size={14} />
					</button>
					<button
						class="grid h-6 w-6 place-items-center rounded-sm {point.intake
							? 'bg-yellow-300/20 text-yellow-300'
							: 'text-text-700 hover:text-text-300'}"
						aria-label="Collect while driving to waypoint {i + 1}"
						aria-pressed={point.intake}
						title="Collect on the way"
						onclick={() => (point.intake = !point.intake)}
					>
						<Icon name="intake" size={14} />
					</button>
					<RowControls
						index={i}
						count={waypoints.length}
						label="waypoint {i + 1}"
						onmove={(offset) => editor.moveWaypoint(i, offset)}
						onremove={() => editor.removeWaypoint(i)}
					/>
				{/snippet}
			</PathRow>
		{/each}

		<Button
			icon="plus"
			class="mt-2 w-full border-dashed"
			title="Add a waypoint after the last one, or click the field"
			onclick={() => editor.addWaypoint()}
		>
			Add waypoint
		</Button>
	</div>
</div>
