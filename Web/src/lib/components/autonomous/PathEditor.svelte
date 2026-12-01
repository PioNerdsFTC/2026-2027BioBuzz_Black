<script lang="ts">
	import EditorToolbar from './EditorToolbar.svelte';
	import PathRow, { PATH_GRID } from './PathRow.svelte';
	import Icon from '$lib/components/Icon.svelte';
	import NumberField from '$lib/components/ui/NumberField.svelte';
	import { clamp, clampStart, normalizeAngle, MAX_TOLERANCE, type Waypoint } from '$lib/autonomous';
	import { editor } from '$lib/editor.svelte';
	import { settings } from '$lib/settings.svelte';

	const DEGREES = 180 / Math.PI;

	const program = $derived(editor.program);
	const waypoints = $derived(program.waypoints);

	function setCoordinate(point: Waypoint, key: 'x' | 'y' | 'tolerance', value: number) {
		if (!Number.isFinite(value)) return;
		point[key] = key === 'tolerance' ? clamp(value, 0.1, MAX_TOLERANCE) : clamp(value);
	}

	function setRotation(point: { rotation?: number }, value: number) {
		point.rotation = Number.isFinite(value) ? normalizeAngle(value) : undefined;
	}

	const rowButton =
		'grid h-6 w-6 place-items-center rounded-sm text-text-600 hover:bg-accent-500/15 hover:text-text-200 disabled:pointer-events-none disabled:opacity-0';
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
				{@render length(program.start.x, 'Start x', (value) => {
					if (Number.isFinite(value)) program.start.x = clampStart(value);
				})}
				{@render length(program.start.y, 'Start y', (value) => {
					if (Number.isFinite(value)) program.start.y = clampStart(value);
				})}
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
						setCoordinate(point, 'x', value)
					)}
					{@render length(point.y, `Waypoint ${i + 1} y`, (value) =>
						setCoordinate(point, 'y', value)
					)}
					{@render length(point.tolerance, `Waypoint ${i + 1} tolerance`, (value) =>
						setCoordinate(point, 'tolerance', value)
					)}
					{@render heading(point, `Waypoint ${i + 1} heading`)}
				{/snippet}
				{#snippet controls()}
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
					<span class="flex opacity-0 group-focus-within:opacity-100 group-hover:opacity-100">
						<button
							class={rowButton}
							aria-label="Move waypoint {i + 1} up"
							disabled={i === 0}
							onclick={() => editor.moveWaypoint(i, -1)}
						>
							<Icon name="chevronUp" size={14} />
						</button>
						<button
							class={rowButton}
							aria-label="Move waypoint {i + 1} down"
							disabled={i === waypoints.length - 1}
							onclick={() => editor.moveWaypoint(i, 1)}
						>
							<Icon name="chevronDown" size={14} />
						</button>
						<button
							class="{rowButton} hover:text-red-400"
							aria-label="Remove waypoint {i + 1}"
							onclick={() => editor.removeWaypoint(i)}
						>
							<Icon name="x" size={14} />
						</button>
					</span>
				{/snippet}
			</PathRow>
		{/each}

		<button
			class="mt-2 flex h-8 w-full items-center justify-center gap-2 rounded-sm border border-dashed border-accent-500/30 text-sm text-text-600 hover:border-accent-400 hover:text-text-200"
			onclick={() => editor.addWaypoint()}
		>
			<Icon name="plus" size={14} />
			Add waypoint
		</button>
	</div>
</div>
