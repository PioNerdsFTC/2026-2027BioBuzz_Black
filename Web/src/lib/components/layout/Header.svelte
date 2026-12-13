<script lang="ts">
	import AllianceToggle from './AllianceToggle.svelte';
	import ConnectionStatus from './ConnectionStatus.svelte';
	import DriveInvert from './DriveInvert.svelte';
	import OpModeControls from './OpModeControls.svelte';
	import Segmented from '$lib/components/ui/Segmented.svelte';
	import { settings, type DisplayUnit, type Mode } from '$lib/settings.svelte';

	const modes: { value: Mode; label: string }[] = [
		{ value: 'live', label: 'Live' },
		{ value: 'autonomous', label: 'Autonomous' },
		{ value: 'calibration', label: 'Calibration' }
	];

	const units: { value: DisplayUnit; label: string; title: string }[] = [
		{ value: 'cm', label: 'cm', title: 'Show lengths in centimetres' },
		{ value: 'field', label: '%', title: 'Show lengths as 0–100 across the field' }
	];
</script>

<header class="flex items-center gap-4 border-b border-primary-600 px-4 py-2.5">
	<Segmented options={modes} bind:value={settings.mode} label="View" />
	<AllianceToggle />

	<div class="ml-auto flex items-center gap-4">
		<OpModeControls />
		<DriveInvert />
		<Segmented options={units} bind:value={settings.unit} label="Display units" size="sm" />
		<ConnectionStatus />
	</div>
</header>
