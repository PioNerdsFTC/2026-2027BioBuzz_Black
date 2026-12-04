<script lang="ts">
	import AlignmentGauge from './AlignmentGauge.svelte';
	import Icon from '$lib/components/Icon.svelte';
	import Button from '$lib/components/ui/Button.svelte';
	import NumberField from '$lib/components/ui/NumberField.svelte';
	import Section from '$lib/components/ui/Section.svelte';
	import Segmented from '$lib/components/ui/Segmented.svelte';
	import Stat from '$lib/components/ui/Stat.svelte';
	import { launcherCalibration as launcher } from '$lib/launcher.svelte';
	import {
		bearing,
		distance,
		CELL_LABELS,
		PIECE_DOTS,
		PIECE_LABELS,
		PLACEMENT_TOLERANCE_CM,
		type LauncherPiece,
		type PlacementError,
		type TargetChoice
	} from '$lib/launcher';
	import { editor } from '$lib/editor.svelte';
	import { robot } from '$lib/robot.svelte';
	import { degrees, settings } from '$lib/settings.svelte';

	let { error }: { error: PlacementError | null } = $props();

	const pieces: { value: LauncherPiece; label: string }[] = [
		{ value: 'pollen', label: PIECE_LABELS.pollen },
		{ value: 'nectar', label: PIECE_LABELS.nectar }
	];

	const targets: { value: TargetChoice; label: string; title: string }[] = [
		{ value: 'auto', label: 'Auto', title: 'Aim at the nearer alliance cell' },
		{ value: 'far', label: CELL_LABELS.far, title: 'Aim at the far cell' },
		{ value: 'audience', label: CELL_LABELS.audience, title: 'Aim at the audience-side cell' }
	];

	const placement = $derived(launcher.data.placement);
	const preset = $derived(launcher.presets.find((item) => item.value === launcher.data.preset));
	const outside = $derived(
		error !== null &&
			(Math.abs(error.along) > PLACEMENT_TOLERANCE_CM ||
				Math.abs(error.across) > PLACEMENT_TOLERANCE_CM)
	);

	function setCoordinate(axis: 'x' | 'y', value: number) {
		if (!Number.isFinite(value)) return;
		launcher.setPlacement(axis === 'x' ? value : placement.x, axis === 'y' ? value : placement.y);
	}
</script>

<Section title="Aim">
	{#snippet actions()}
		<Segmented options={pieces} bind:value={launcher.data.piece} label="Launcher" size="sm">
			{#snippet option(piece)}
				<span class="h-2 w-2 rounded-full {PIECE_DOTS[piece.value]}"></span>
				{piece.label}
			{/snippet}
		</Segmented>
	{/snippet}

	<div class="flex gap-4">
		<div class="flex flex-col items-center gap-1">
			<AlignmentGauge {error} />
			<!-- One short instruction: the gauge shows the detail -->
			<span
				class="flex items-center gap-1 text-xs {error?.aligned
					? 'text-green-400'
					: error
						? 'text-yellow-300'
						: 'text-text-700'}"
				aria-live="polite"
			>
				{#if !error}
					No position
				{:else if error.aligned}
					<Icon name="check" size={13} /> Aligned
				{:else if outside}
					Move into box
				{:else}
					<Icon name={error.heading > 0 ? 'rotateCcw' : 'rotateCw'} size={13} />
					{degrees(Math.abs(error.heading))}°
				{/if}
			</span>
		</div>

		<div class="flex min-w-0 flex-1 flex-col gap-3">
			<!-- Which alliance CELL to score in; the field highlights it and its cells are clickable -->
			<Segmented
				options={targets}
				bind:value={launcher.data.target}
				label="Target cell"
				size="sm"
				class="self-start"
			>
				{#snippet option(item)}
					<!-- The dot marks the cell being aimed at, which also shows what Auto picked -->
					{#if launcher.target.side === item.value}
						<span
							class="h-2 w-2 rounded-xs {editor.alliance === 'red' ? 'bg-red-500' : 'bg-blue-500'}"
						></span>
					{/if}
					{item.label}
				{/snippet}
			</Segmented>

			<div class="flex gap-5">
				<Stat
					label="Range"
					value={settings.length(distance(placement, launcher.target), 0)}
					unit={settings.suffix}
				/>
				<Stat label="Bearing" value="{degrees(bearing(placement, launcher.target), 0)}°" />
				<Stat
					label="Spot"
					size="sm"
					value={preset?.label ?? 'Custom'}
					title="Pick a dot on the field, or click anywhere"
				/>
			</div>

			<div class="flex items-center gap-1.5">
				<NumberField
					class="w-20"
					value={placement.x}
					label="Spot x"
					scale={settings.scale}
					suffix="x"
					digits={1}
					onchange={(value) => setCoordinate('x', value)}
				/>
				<NumberField
					class="w-20"
					value={placement.y}
					label="Spot y"
					scale={settings.scale}
					suffix="y"
					digits={1}
					onchange={(value) => setCoordinate('y', value)}
				/>
				<Button
					size="sm"
					variant="ghost"
					icon="crosshair"
					class="ml-auto"
					disabled={!robot.hasPose}
					title="Put the box where the robot is now"
					onclick={() => launcher.useRobotPose(robot.pose)}
				>
					Use robot
				</Button>
			</div>
		</div>
	</div>
</Section>
