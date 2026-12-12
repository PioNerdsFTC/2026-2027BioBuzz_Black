<script lang="ts">
	import Icon from '$lib/components/Icon.svelte';
	import Segmented from '$lib/components/ui/Segmented.svelte';
	import { calibrator, type CalibrationKind } from '$lib/calibrator.svelte';

	const kinds: { value: CalibrationKind; label: string; icon: 'ruler' | 'launcher' | 'turret' }[] =
		[
			{ value: 'odometer', label: 'Odometer', icon: 'ruler' },
			{ value: 'launcher', label: 'Launcher', icon: 'launcher' },
			{ value: 'turret', label: 'Turret', icon: 'turret' }
		];
</script>

<Segmented options={kinds} bind:value={calibrator.kind} label="Calibration" size="sm">
	{#snippet option(kind)}
		<Icon name={kinds.find((item) => item.value === kind.value)!.icon} size={13} />
		{kind.label}
	{/snippet}
</Segmented>
