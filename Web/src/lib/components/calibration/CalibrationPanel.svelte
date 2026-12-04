<script lang="ts">
	import LauncherPanel from './LauncherPanel.svelte';
	import OdometerPanel from './OdometerPanel.svelte';
	import { calibrator } from '$lib/calibrator.svelte';
</script>

{#if calibrator.kind === 'odometer'}
	<OdometerPanel />
{:else}
	<LauncherPanel />
{/if}
