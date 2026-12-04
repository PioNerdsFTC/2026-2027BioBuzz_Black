<script lang="ts">
	import Icon from '$lib/components/Icon.svelte';
	import Segmented from '$lib/components/ui/Segmented.svelte';
	import { calibrator, type CalibrationKind } from '$lib/calibrator.svelte';

	const kinds: { value: CalibrationKind; label: string; icon: 'ruler' | 'launcher' }[] = [
		{ value: 'odometer', label: 'Odometer', icon: 'ruler' },
		{ value: 'launcher', label: 'Launcher', icon: 'launcher' }
	];
</script>

<Segmented options={kinds} bind:value={calibrator.kind} label="Calibration" size="sm">
	{#snippet option(kind)}
		<Icon name={kinds.find((item) => item.value === kind.value)!.icon} size={13} />
		{kind.label}
	{/snippet}
</Segmented>
