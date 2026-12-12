<script lang="ts">
	import TurretAim from './TurretAim.svelte';
	import TurretAngle from './TurretAngle.svelte';
	import TurretFit from './TurretFit.svelte';
	import TurretSpeed from './TurretSpeed.svelte';
	import TurretSwivel from './TurretSwivel.svelte';
	import TurretTable from './TurretTable.svelte';
	import SessionControls from './SessionControls.svelte';
	import MenuDivider from '$lib/components/ui/MenuDivider.svelte';
	import MenuItem from '$lib/components/ui/MenuItem.svelte';
	import { fileSafe } from '$lib/csv';
	import { download } from '$lib/files';
	import { placementError } from '$lib/launcher';
	import { turretCsv, type TurretTrial } from '$lib/turret';
	import { turretCalibration as turret } from '$lib/turret.svelte';
	import { robot } from '$lib/robot.svelte';

	const status = turret.status;

	const error = $derived(
		robot.hasPose ? placementError(robot.pose, turret.data.placement, turret.target) : null
	);
	const aligned = $derived(error?.aligned === true);
	const telemetry = $derived(robot.turret);
	const hasTelemetry = $derived(robot.hasTurretTelemetry);
	/** Measured speed when the robot reports it, else the target, so it works without telemetry. */
	const recordSpeed = $derived(hasTelemetry ? telemetry.velocity : turret.data.speed);
	const canHit = $derived(aligned && recordSpeed > 0 && (!hasTelemetry || telemetry.enabled));

	function hitTarget() {
		if (!canHit || !robot.hasPose) return;
		turret.record(
			robot.pose,
			hasTelemetry && telemetry.velocity > 0 ? telemetry.velocity : undefined
		);
	}

	function exportCsv(rows: TurretTrial[], label: string) {
		download(
			`turret-calibration-${fileSafe(label)}.csv`,
			turretCsv(rows),
			'text/csv;charset=utf-8'
		);
		status.info(`Exported ${rows.length} rows`);
	}

	function exportAll() {
		const rows = turret.data.trials
			.slice()
			.sort((a, b) => a.session.localeCompare(b.session) || a.trial - b.trial);
		exportCsv(rows, 'all');
	}
</script>

<SessionControls bind:value={turret.data.session} sessions={turret.sessions} {status}>
	<MenuItem
		icon="download"
		disabled={turret.trials.length === 0}
		onclick={() => exportCsv(turret.trials, turret.data.session)}
	>
		Export session ({turret.trials.length})
	</MenuItem>
	<MenuItem icon="download" disabled={turret.data.trials.length === 0} onclick={exportAll}>
		Export all ({turret.data.trials.length})
	</MenuItem>
	<MenuDivider />
	<MenuItem
		icon="trash"
		confirm="Clear this session?"
		disabled={turret.trials.length === 0}
		onclick={() => turret.clearSession()}
	>
		Clear session
	</MenuItem>
	<MenuItem
		icon="trash"
		confirm="Clear every session?"
		disabled={turret.data.trials.length === 0}
		onclick={() => turret.clearAll()}
	>
		Clear all
	</MenuItem>
</SessionControls>

<div class="min-h-0 flex-1 overflow-y-auto">
	<TurretAim {error} />
	<TurretSpeed {canHit} {aligned} onhit={hitTarget} />
	<TurretAngle />
	<TurretSwivel />
	<TurretFit />
	<TurretTable aggregates={turret.aggregates} total={turret.trials.length} />
</div>
