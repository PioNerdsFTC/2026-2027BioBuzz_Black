<script lang="ts">
	import LauncherAim from './LauncherAim.svelte';
	import LauncherFit from './LauncherFit.svelte';
	import LauncherSpeed from './LauncherSpeed.svelte';
	import LauncherTable from './LauncherTable.svelte';
	import SessionControls from './SessionControls.svelte';
	import MenuDivider from '$lib/components/ui/MenuDivider.svelte';
	import MenuItem from '$lib/components/ui/MenuItem.svelte';
	import { fileSafe } from '$lib/csv';
	import { download } from '$lib/files';
	import {
		launcherCsv,
		launcherRegressionCsv,
		placementError,
		type LauncherTrial
	} from '$lib/launcher';
	import { launcherCalibration as launcher } from '$lib/launcher.svelte';
	import { robot } from '$lib/robot.svelte';

	const status = launcher.status;

	const error = $derived(
		robot.hasPose ? placementError(robot.pose, launcher.data.placement, launcher.target) : null
	);
	const aligned = $derived(error?.aligned === true);
	const telemetry = $derived(robot.launcher[launcher.data.piece]);
	const hasTelemetry = $derived(robot.hasLauncherTelemetry);
	/** Measured speed when the robot reports it, else the target, so it works without telemetry. */
	const recordSpeed = $derived(hasTelemetry ? telemetry.velocity : launcher.data.speed);
	const canHit = $derived(aligned && recordSpeed > 0 && (!hasTelemetry || telemetry.enabled));

	function hitTarget() {
		if (!canHit || !robot.hasPose) return;
		launcher.record(
			robot.pose,
			hasTelemetry && telemetry.velocity > 0 ? telemetry.velocity : undefined
		);
	}

	function exportCsv(rows: LauncherTrial[], label: string) {
		download(
			`launcher-calibration-${fileSafe(label)}.csv`,
			launcherCsv(rows),
			'text/csv;charset=utf-8'
		);
		status.info(`Exported ${rows.length} rows`);
	}

	function exportAll() {
		const rows = launcher.data.trials
			.slice()
			.sort((a, b) => a.session.localeCompare(b.session) || a.trial - b.trial);
		exportCsv(rows, 'all');
	}

	function exportRegression() {
		const regression = launcher.regression;
		if (!regression) return status.error('Record hits from at least two ranges first');

		download(
			`launcher-regression-${fileSafe(launcher.data.session)}.csv`,
			launcherRegressionCsv(regression, launcher.aggregates),
			'text/csv;charset=utf-8'
		);
		status.info(`Exported regression from ${regression.samples} points`);
	}
</script>

<SessionControls bind:value={launcher.data.session} sessions={launcher.sessions} {status}>
	<MenuItem icon="download" disabled={!launcher.regression} onclick={exportRegression}>
		Export regression
	</MenuItem>
	<MenuItem
		icon="download"
		disabled={launcher.trials.length === 0}
		onclick={() => exportCsv(launcher.trials, launcher.data.session)}
	>
		Export session ({launcher.trials.length})
	</MenuItem>
	<MenuItem icon="download" disabled={launcher.data.trials.length === 0} onclick={exportAll}>
		Export all ({launcher.data.trials.length})
	</MenuItem>
	<MenuDivider />
	<MenuItem
		icon="trash"
		confirm="Clear this session?"
		disabled={launcher.trials.length === 0}
		onclick={() => launcher.clearSession()}
	>
		Clear session
	</MenuItem>
	<MenuItem
		icon="trash"
		confirm="Clear every session?"
		disabled={launcher.data.trials.length === 0}
		onclick={() => launcher.clearAll()}
	>
		Clear all
	</MenuItem>
</SessionControls>

<div class="min-h-0 flex-1 overflow-y-auto">
	<LauncherAim {error} />
	<LauncherSpeed {canHit} {aligned} onhit={hitTarget} />
	<LauncherFit />
	<LauncherTable aggregates={launcher.aggregates} total={launcher.trials.length} />
</div>
