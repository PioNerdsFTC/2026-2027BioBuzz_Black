<script lang="ts">
	import ConnectionStatus from './ConnectionStatus.svelte';
	import Segmented from '$lib/components/ui/Segmented.svelte';
	import { settings, type DisplayUnit, type Mode } from '$lib/settings.svelte';

	const modes: { value: Mode; label: string }[] = [
		{ value: 'live', label: 'Live' },
		{ value: 'autonomous', label: 'Autonomous' },
		{ value: 'calibration', label: 'Calibration' }
	];

	const units: { value: DisplayUnit; label: string; title: string }[] = [
		{ value: 'field', label: '0–100', title: 'Field units: 0–100 across the field' },
		{ value: 'cm', label: 'cm', title: 'Centimetres' }
	];
</script>

<header class="flex items-center gap-6 border-b border-primary-600 px-4 py-3">
	<h1 class="text-xl text-text-400">Dashboard</h1>

	<Segmented options={modes} bind:value={settings.mode} label="View" />

	<div class="ml-auto flex items-center gap-6">
		<div class="flex items-center gap-2">
			<span class="text-xs text-text-700">Units</span>
			<Segmented options={units} bind:value={settings.unit} label="Display units" size="sm" />
		</div>

		<ConnectionStatus />
	</div>
</header>
