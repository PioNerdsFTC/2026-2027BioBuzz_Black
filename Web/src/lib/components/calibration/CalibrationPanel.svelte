<script lang="ts">
	import LauncherPanel from './LauncherPanel.svelte';
	import OdometerPanel from './OdometerPanel.svelte';
	import TurretPanel from './TurretPanel.svelte';
	import { calibrator } from '$lib/calibrator.svelte';
</script>

{#if calibrator.kind === 'odometer'}
	<OdometerPanel />
{:else if calibrator.kind === 'turret'}
	<TurretPanel />
{:else}
	<LauncherPanel />
{/if}
