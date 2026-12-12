<script lang="ts">
	import Board from '$lib/components/board/Board.svelte';
	import BoardMessage from '$lib/components/board/BoardMessage.svelte';
	import LiveRobot from '$lib/components/board/LiveRobot.svelte';
	import Robot from '$lib/components/board/Robot.svelte';
	import PathEditor from '$lib/components/autonomous/PathEditor.svelte';
	import PathOverlay from '$lib/components/autonomous/PathOverlay.svelte';
	import CalibrationPanel from '$lib/components/calibration/CalibrationPanel.svelte';
	import CalibrationTabs from '$lib/components/calibration/CalibrationTabs.svelte';
	import OdometerOverlay from '$lib/components/calibration/OdometerOverlay.svelte';
	import LauncherOverlay from '$lib/components/calibration/LauncherOverlay.svelte';
	import TurretOverlay from '$lib/components/calibration/TurretOverlay.svelte';
	import Header from '$lib/components/layout/Header.svelte';
	import Sidebar from '$lib/components/layout/Sidebar.svelte';
	import LiveToolbar from '$lib/components/live/LiveToolbar.svelte';
	import LogFilters from '$lib/components/live/LogFilters.svelte';
	import LogList from '$lib/components/live/LogList.svelte';
	import { persist } from '$lib/attachments';
	import { headingToCenter, saveLocalProgram } from '$lib/autonomous';
	import { saveCalibration } from '$lib/calibration';
	import { calibrator } from '$lib/calibrator.svelte';
	import { launcherCalibration } from '$lib/launcher.svelte';
	import { saveLauncherState } from '$lib/launcher';
	import { turretCalibration } from '$lib/turret.svelte';
	import { saveTurretState } from '$lib/turret';
	import { editor } from '$lib/editor.svelte';
	import { opmode } from '$lib/opmode.svelte';
	import { robot } from '$lib/robot.svelte';
	import { settings, type Mode } from '$lib/settings.svelte';

	const TITLES: Record<Mode, string> = {
		live: 'Logs',
		autonomous: 'Path',
		calibration: 'Calibration'
	};

	const start = $derived(editor.program.start);
</script>

<div
	class="grid h-screen grid-rows-[auto_minmax(0,1fr)] font-mono text-text-400"
	{@attach robot.connect}
	{@attach opmode.connect}
	{@attach persist(() => $state.snapshot(editor.program), saveLocalProgram)}
	{@attach persist(() => $state.snapshot(calibrator.data), saveCalibration)}
	{@attach persist(() => $state.snapshot(launcherCalibration.data), saveLauncherState)}
	{@attach persist(() => $state.snapshot(turretCalibration.data), saveTurretState)}
>
	<Header />

	<main class="grid min-h-0 grid-cols-[minmax(0,1fr)_minmax(30rem,40vw)]">
		<section class="flex min-h-0 flex-col" aria-label="Field">
			{#if settings.mode === 'live'}
				<LiveToolbar />
			{/if}

			<Board>
				{#if settings.mode === 'autonomous'}
					<PathOverlay />
				{:else}
					{#if settings.mode === 'live' && editor.previewStart}
						<Robot
							pose={{ ...start, rotation: start.rotation ?? headingToCenter(start.x, start.y) }}
							ghost
							label="Autonomous start"
						/>
					{/if}

					{#if settings.mode === 'calibration'}
						{#if calibrator.kind === 'odometer'}
							<OdometerOverlay />
						{:else if calibrator.kind === 'turret'}
							<TurretOverlay />
						{:else}
							<LauncherOverlay />
						{/if}
					{/if}

					{#if robot.hasPose}
						<LiveRobot pose={robot.pose} label="Robot" />
					{:else}
						<BoardMessage>
							{robot.streaming ? 'No position yet' : 'Waiting for telemetry…'}
						</BoardMessage>
					{/if}
				{/if}
			</Board>
		</section>

		<Sidebar title={TITLES[settings.mode]}>
			{#snippet actions()}
				{#if settings.mode === 'live'}
					<LogFilters />
				{:else if settings.mode === 'calibration'}
					<CalibrationTabs />
				{/if}
			{/snippet}

			{#if settings.mode === 'live'}
				<LogList />
			{:else if settings.mode === 'autonomous'}
				<PathEditor />
			{:else}
				<CalibrationPanel />
			{/if}
		</Sidebar>
	</main>
</div>
