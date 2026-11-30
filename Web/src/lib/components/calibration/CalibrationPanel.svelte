<script lang="ts">
	import { onMount } from 'svelte';

	import Icon from '$lib/components/Icon.svelte';
	import AlignmentGuide from './AlignmentGuide.svelte';
	import { INCH, normalizeAngle, round } from '$lib/autonomous';
	import {
		DIRECTIONS,
		DIRECTION_AXIS,
		DIRECTION_LABELS,
		MAX_CUSTOM_DISTANCE_CM,
		PRESET_DISTANCES,
		calibrationCsv,
		createCalibrationRow,
		deltasBetween,
		emptyCalibrationState,
		loadCalibration,
		mostCommonSession,
		nextTrial,
		parseCalibrationCsv,
		renumberForAppend,
		saveCalibration,
		sessionNames,
		type CalibrationRow,
		type CalibrationSource,
		type CalibrationState,
		type Direction,
		type Pose
	} from '$lib/calibration';

	let {
		robot,
		telemetryReceived,
		visible
	}: { robot: Pose; telemetryReceived: boolean; visible: boolean } = $props();

	type PendingStart = {
		source: CalibrationSource;
		direction: Direction;
		targetIn: number;
		targetCm: number;
		session: string;
	};

	type ActiveRun = PendingStart & { start: Pose };

	type ImportPreview = {
		fileName: string;
		rows: CalibrationRow[];
		skipped: number;
	};

	let calibration = $state<CalibrationState>(emptyCalibrationState());
	let loaded = $state(false);
	let active = $state<ActiveRun | null>(null);
	let pending = $state<PendingStart | null>(null);
	let importPreview = $state<ImportPreview | null>(null);
	let customDirection = $state<Direction>('forward');
	let customInches = $state(36);
	let importInput: HTMLInputElement;
	let status: { type: 'info' | 'error'; msg: string } | null = $state(null);
	let statusTimeout: ReturnType<typeof setTimeout>;

	onMount(() => {
		calibration = loadCalibration();
		loaded = true;
	});

	$effect(() => {
		const snapshot = $state.snapshot(calibration);
		if (loaded) saveCalibration(snapshot);
	});

	const sessions = $derived(sessionNames(calibration.rows, calibration.session));
	const currentRows = $derived(
		calibration.rows
			.filter((row) => row.session === calibration.session)
			.sort((a, b) => a.trial - b.trial)
	);
	const activeDelta = $derived(active ? deltasBetween(active.start, robot) : null);
	const activeError = $derived(active ? normalizeAngle(-active.start.rotation) : 0);
	const activeOffAxis = $derived(active ? Math.abs(activeError) > Math.PI / 180 : false);
	const activeTrial = $derived(active ? nextTrial(calibration.rows, active.session) : 0);
	const customCm = $derived(Number.isFinite(customInches) ? round(customInches * INCH, 2) : NaN);
	const customValid = $derived(
		Number.isFinite(customCm) && customCm > 0 && customCm <= MAX_CUSTOM_DISTANCE_CM
	);
	const canStart = $derived(
		telemetryReceived && !active && !pending && !importPreview && !!calibration.session.trim()
	);

	function setStatus(type: 'info' | 'error', msg: string, duration = 4000) {
		clearTimeout(statusTimeout);
		status = { type, msg };

		if (type === 'info') {
			statusTimeout = setTimeout(() => (status = null), duration);
		}
	}

	function isActive(source: CalibrationSource, direction: Direction, targetIn: number) {
		return (
			!!active &&
			active.source === source &&
			active.direction === direction &&
			active.targetIn === targetIn
		);
	}

	function begin(source: CalibrationSource, direction: Direction, targetIn: number) {
		if (!canStart) return;

		const session = calibration.session.trim();
		calibration.session = session;
		pending = {
			source,
			direction,
			targetIn,
			targetCm: round(targetIn * INCH, 2),
			session
		};
	}

	function confirmStart() {
		if (!pending) return;

		active = {
			...pending,
			start: { x: robot.x, y: robot.y, rotation: robot.rotation }
		};
		pending = null;
	}

	function finishActive() {
		if (!active) return;

		const row = createCalibrationRow({
			session: active.session,
			trial: nextTrial(calibration.rows, active.session),
			source: active.source,
			direction: active.direction,
			targetIn: active.targetIn,
			start: active.start,
			end: { x: robot.x, y: robot.y, rotation: robot.rotation }
		});

		calibration.rows.push(row);
		active = null;
		setStatus('info', `Recorded trial ${row.trial}`);
	}

	function cancelActive() {
		if (!active) return;
		active = null;
		setStatus('info', 'Run cancelled');
	}

	function startCustom() {
		if (!customValid) return;
		begin('custom', customDirection, customInches);
	}

	function fileSafe(value: string): string {
		return (
			value
				.trim()
				.replace(/[^a-z0-9]+/gi, '-')
				.replace(/^-+|-+$/g, '')
				.toLowerCase() || 'session'
		);
	}

	function downloadCsv(rows: CalibrationRow[], label: string) {
		if (rows.length === 0) {
			setStatus('error', 'No calibration rows to export');
			return;
		}

		const url = URL.createObjectURL(
			new Blob([calibrationCsv(rows)], { type: 'text/csv;charset=utf-8' })
		);
		const link = document.createElement('a');
		link.href = url;
		link.download = `odometry-calibration-${fileSafe(label)}.csv`;
		link.click();
		URL.revokeObjectURL(url);
		setStatus('info', `Exported ${rows.length} rows`);
	}

	function exportSession() {
		downloadCsv(currentRows, calibration.session);
	}

	function exportAll() {
		downloadCsv(
			calibration.rows.slice().sort((a, b) => {
				const session = a.session.localeCompare(b.session);
				return session !== 0 ? session : a.trial - b.trial;
			}),
			'all'
		);
	}

	async function importFile(event: Event) {
		const input = event.currentTarget as HTMLInputElement;
		const file = input.files?.[0];
		input.value = '';
		if (!file) return;

		try {
			const result = parseCalibrationCsv(await file.text());

			if (result.error) {
				setStatus('error', result.error);
				return;
			}

			if (result.rows.length === 0) {
				setStatus('error', 'No valid calibration rows found');
				return;
			}

			importPreview = { fileName: file.name, rows: result.rows, skipped: result.skipped };
		} catch (error) {
			setStatus('error', error instanceof Error ? error.message : String(error));
		}
	}

	function commitImport(mode: 'append' | 'replace') {
		if (!importPreview) return;

		const imported =
			mode === 'append'
				? renumberForAppend(importPreview.rows, calibration.rows)
				: importPreview.rows;

		if (mode === 'append') {
			calibration.rows.push(...imported);
		} else {
			calibration.rows = imported;
		}

		const session = mostCommonSession(imported);
		if (session) calibration.session = session;

		const skipped = importPreview.skipped;
		setStatus(
			'info',
			`${mode === 'append' ? 'Appended' : 'Replaced with'} ${imported.length} rows${
				skipped > 0 ? `, skipped ${skipped}` : ''
			}`
		);
		importPreview = null;
	}

	function deleteRow(row: CalibrationRow) {
		calibration.rows = calibration.rows.filter((current) => current.id !== row.id);
	}

	function clearSession() {
		if (!window.confirm(`Clear all rows in "${calibration.session}"?`)) return;
		calibration.rows = calibration.rows.filter((row) => row.session !== calibration.session);
		setStatus('info', 'Session cleared');
	}

	function clearAll() {
		if (!window.confirm('Clear every calibration row from this browser?')) return;
		calibration.rows = [];
		setStatus('info', 'All calibration rows cleared');
	}
</script>

<div class="flex flex-col gap-0 pb-4">
	<div class="border-b border-primary-500 px-4 py-3">
		<label class="mb-1 block text-xs text-text-700" for="calibration-session">Session</label>
		<input
			id="calibration-session"
			class="h-8 w-full rounded-sm bg-background-900 px-2 text-text-200 outline-none focus:ring-1 focus:ring-accent-400"
			bind:value={calibration.session}
			list="calibration-sessions"
			autocomplete="off"
		/>
		<datalist id="calibration-sessions">
			{#each sessions as session}
				<option value={session}></option>
			{/each}
		</datalist>

		<div class="mt-2 flex flex-wrap gap-1">
			<button
				class="flex h-7 items-center gap-1 rounded-sm border border-primary-500/60 px-2 text-xs text-text-500 hover:bg-accent-500/10 hover:text-text-200"
				onclick={exportSession}
			>
				<Icon name="file" size={13} />
				Export session
			</button>
			<button
				class="flex h-7 items-center gap-1 rounded-sm border border-primary-500/60 px-2 text-xs text-text-500 hover:bg-accent-500/10 hover:text-text-200"
				onclick={exportAll}
			>
				<Icon name="file" size={13} />
				Export all
			</button>
			<button
				class="flex h-7 items-center gap-1 rounded-sm border border-primary-500/60 px-2 text-xs text-text-500 hover:bg-accent-500/10 hover:text-text-200"
				onclick={() => importInput.click()}
			>
				<Icon name="up" size={13} />
				Import CSV
			</button>
			<button
				class="flex h-7 items-center gap-1 rounded-sm border border-primary-500/60 px-2 text-xs text-text-500 hover:bg-red-500/15 hover:text-red-300 disabled:opacity-40"
				disabled={currentRows.length === 0}
				onclick={clearSession}
			>
				<Icon name="trash" size={13} />
				Clear session
			</button>
			<button
				class="flex h-7 items-center gap-1 rounded-sm border border-primary-500/60 px-2 text-xs text-text-500 hover:bg-red-500/15 hover:text-red-300 disabled:opacity-40"
				disabled={calibration.rows.length === 0}
				onclick={clearAll}
			>
				<Icon name="trash" size={13} />
				Clear all
			</button>
		</div>

		<input
			bind:this={importInput}
			type="file"
			accept=".csv,text/csv"
			class="hidden"
			onchange={importFile}
		/>

		<p
			class="mt-2 min-h-4 truncate text-xs
				{status ? 'opacity-100' : 'opacity-0'}
				{status?.type === 'error' ? 'text-red-400' : 'text-accent-300'}"
			role="status"
			title={status?.msg}
		>
			{status?.msg}
		</p>
	</div>

	{#if active && activeDelta}
		<div class="border-b border-accent-500/40 bg-accent-500/5 px-4 py-3">
			<div class="mb-2 flex items-start justify-between gap-2">
				<div>
					<p class="text-xs text-text-700">Trial {activeTrial} · {active.session}</p>
					<p class="text-sm text-text-200">
						Move {active.targetIn} in · {active.targetCm.toFixed(2)} cm
						{DIRECTION_LABELS[active.direction].toLowerCase()}
					</p>
				</div>
				<span class="rounded-sm border border-accent-500/40 px-1.5 text-xs text-accent-300"
					>Δ{DIRECTION_AXIS[active.direction].toUpperCase()}</span
				>
			</div>

			{#if activeOffAxis}
				<p class="mb-2 text-xs text-yellow-300">
					Started {activeError.toFixed(2)} rad off-axis
				</p>
			{/if}

			<div class="grid grid-cols-4 gap-1 text-center text-xs">
				<div class="rounded-sm bg-background-900 px-1 py-1">
					<span class="block text-text-700">Δx</span>
					<span class="text-text-200">{activeDelta.deltaX.toFixed(1)}</span>
				</div>
				<div class="rounded-sm bg-background-900 px-1 py-1">
					<span class="block text-text-700">Δy</span>
					<span class="text-text-200">{activeDelta.deltaY.toFixed(1)}</span>
				</div>
				<div class="rounded-sm bg-background-900 px-1 py-1">
					<span class="block text-text-700">Δp</span>
					<span class="text-accent-200">
						{(DIRECTION_AXIS[active.direction] === 'x'
							? activeDelta.deltaX
							: activeDelta.deltaY
						).toFixed(1)}
					</span>
				</div>
				<div class="rounded-sm bg-background-900 px-1 py-1">
					<span class="block text-text-700">dist</span>
					<span class="text-text-200">{activeDelta.distance.toFixed(1)}</span>
				</div>
			</div>

			<p class="mt-1 text-xs text-text-700">
				Δθ {activeDelta.deltaHeading.toFixed(3)} rad · start ({active.start.x.toFixed(1)},
				{active.start.y.toFixed(1)}, {active.start.rotation.toFixed(2)})
			</p>

			<div class="mt-2 flex gap-1">
				<button
					class="h-8 flex-1 rounded-sm bg-accent-500/25 px-3 text-sm text-text-100 hover:bg-accent-500/40"
					onclick={finishActive}
				>
					Finish
				</button>
				<button
					class="h-8 rounded-sm px-3 text-sm text-text-500 hover:bg-accent-500/15 hover:text-text-200"
					onclick={cancelActive}
				>
					Cancel
				</button>
			</div>
		</div>
	{/if}

	<div class="border-b border-primary-500 px-4 py-3">
		<div class="mb-2 flex items-center justify-between">
			<h2 class="text-sm text-text-600">Presets</h2>
			<span class="text-xs text-text-700">in · cm</span>
		</div>

		{#each DIRECTIONS as direction}
			<div class="mb-3">
				<div class="mb-1 flex items-center justify-between text-xs">
					<span class="text-text-500">{DIRECTION_LABELS[direction]}</span>
					<span class="rounded-sm border border-accent-500/40 px-1.5 text-accent-300"
						>Δ{DIRECTION_AXIS[direction].toUpperCase()}</span
					>
				</div>
				<div class="grid grid-cols-5 gap-1">
					{#each PRESET_DISTANCES as preset}
						{@const activeHere = isActive('preset', direction, preset.inches)}
						<button
							class="flex h-11 flex-col items-center justify-center rounded-sm border px-0.5 text-[0.68rem] leading-tight transition
								{activeHere
								? 'border-accent-200 bg-accent-500/25 text-text-100'
								: 'border-accent-500/25 text-text-400 hover:border-accent-400 hover:bg-accent-500/10 hover:text-text-200'}
								disabled:pointer-events-none disabled:opacity-35"
							disabled={!canStart && !activeHere}
							title="{preset.inches} in = {preset.cm.toFixed(2)} cm {DIRECTION_LABELS[
								direction
							].toLowerCase()}"
							onclick={() =>
								activeHere ? finishActive() : begin('preset', direction, preset.inches)}
						>
							{#if activeHere}
								<span class="font-semibold">Finish</span>
								<span class="text-[0.6rem] text-accent-200">{preset.inches} in</span>
							{:else}
								<span>{preset.inches} in</span>
								<span class="text-[0.6rem] text-text-700">{preset.cm.toFixed(1)} cm</span>
							{/if}
						</button>
					{/each}
				</div>
			</div>
		{/each}

		<div class="mt-4 border-t border-primary-500/40 pt-3">
			<h2 class="mb-2 text-sm text-text-600">Custom test</h2>
			<div class="flex items-end gap-2">
				<label class="flex min-w-0 flex-1 flex-col gap-1 text-xs text-text-700">
					Direction
					<select
						class="h-8 rounded-sm bg-background-900 px-2 text-text-200 outline-none focus:ring-1 focus:ring-accent-400"
						bind:value={customDirection}
						disabled={!!active || !!pending}
					>
						{#each DIRECTIONS as direction}
							<option value={direction}>{DIRECTION_LABELS[direction]}</option>
						{/each}
					</select>
				</label>

				<label class="flex w-24 flex-col gap-1 text-xs text-text-700">
					Distance (in)
					<input
						type="number"
						min="1"
						max={MAX_CUSTOM_DISTANCE_CM / INCH}
						step="0.5"
						class="h-8 rounded-sm bg-background-900 px-2 text-right text-text-200 outline-none focus:ring-1 focus:ring-accent-400"
						bind:value={customInches}
						disabled={!!active || !!pending}
					/>
				</label>

				<button
					class="h-8 rounded-sm border border-accent-500/50 px-3 text-xs text-text-400 hover:border-accent-400 hover:bg-accent-500/15 hover:text-text-200 disabled:border-primary-500 disabled:text-text-700 disabled:opacity-40"
					disabled={active
						? !(
								active.source === 'custom' &&
								active.direction === customDirection &&
								active.targetIn === customInches
							)
						: !customValid || !canStart}
					onclick={() =>
						active &&
						active.source === 'custom' &&
						active.direction === customDirection &&
						active.targetIn === customInches
							? finishActive()
							: startCustom()}
				>
					{active &&
					active.source === 'custom' &&
					active.direction === customDirection &&
					active.targetIn === customInches
						? 'Finish'
						: 'Start'}
				</button>
			</div>
			<p class="mt-1 text-xs text-text-700">
				{customValid
					? `${customCm.toFixed(2)} cm`
					: `Max ${(MAX_CUSTOM_DISTANCE_CM / INCH).toFixed(1)} in`}
			</p>
		</div>
	</div>

	<div class="px-4 py-3">
		<div class="mb-2 flex items-center justify-between">
			<h2 class="text-sm text-text-600">Rows</h2>
			<span class="text-xs text-text-700">{currentRows.length} in session</span>
		</div>

		{#if currentRows.length === 0}
			<p class="text-xs text-text-700">No runs captured in this session yet.</p>
		{:else}
			<div class="overflow-x-auto">
				<table class="w-full text-xs">
					<thead class="text-text-700">
						<tr>
							<th class="py-1 pr-1 text-left font-normal">#</th>
							<th class="py-1 pr-1 text-left font-normal">Test</th>
							<th class="py-1 pr-1 text-right font-normal">Δp</th>
							<th class="py-1 pr-1 text-right font-normal">Dist</th>
							<th class="py-1 text-right font-normal"></th>
						</tr>
					</thead>
					<tbody>
						{#each currentRows as row (row.id)}
							<tr class="border-t border-accent-500/20 align-top">
								<td class="py-1 pr-1 text-text-500">{row.trial}</td>
								<td class="py-1 pr-1 text-text-300">
									<span class="block">
										{DIRECTION_LABELS[row.direction]} · {row.targetIn} in
									</span>
									<span class="block text-[0.65rem] text-text-700">
										{row.targetCm.toFixed(2)} cm · Δ{row.primaryAxis.toUpperCase()} · {row.source}
									</span>
								</td>
								<td class="py-1 pr-1 text-right text-accent-200">
									{row.deltaPrimary.toFixed(1)}
								</td>
								<td class="py-1 pr-1 text-right text-text-300">
									{row.distance.toFixed(1)}
								</td>
								<td class="py-1 text-right">
									<button
										class="inline-grid h-5 w-5 place-items-center rounded-sm text-text-700 hover:bg-red-500/15 hover:text-red-300"
										aria-label="Delete trial {row.trial}"
										onclick={() => deleteRow(row)}
									>
										<Icon name="x" size={12} />
									</button>
								</td>
							</tr>
							<tr class="text-[0.65rem] text-text-700">
								<td colspan="5" class="pb-1 pl-5">
									Δx {row.deltaX.toFixed(2)} · Δy {row.deltaY.toFixed(2)} · Δθ
									{row.deltaHeading.toFixed(3)} rad · start ({row.start.x.toFixed(1)},
									{row.start.y.toFixed(1)}, {row.start.rotation.toFixed(2)}) → end ({row.end.x.toFixed(
										1
									)}, {row.end.y.toFixed(1)}, {row.end.rotation.toFixed(2)})
									{#if Math.abs(row.startHeadingError) > Math.PI / 180}
										<span class="text-yellow-400/80">
											· started {row.startHeadingError.toFixed(2)} rad off-axis
										</span>
									{/if}
								</td>
							</tr>
						{/each}
					</tbody>
				</table>
			</div>
		{/if}
	</div>
</div>

{#if visible && pending}
	<AlignmentGuide
		direction={pending.direction}
		targetIn={pending.targetIn}
		targetCm={pending.targetCm}
		{robot}
		onok={confirmStart}
		oncancel={() => (pending = null)}
	/>
{/if}

{#if visible && importPreview}
	<div class="fixed inset-0 z-40 grid place-items-center bg-background-950/85 p-4">
		<div
			role="dialog"
			aria-modal="true"
			aria-labelledby="import-title"
			class="w-full max-w-sm rounded-sm border border-primary-500 bg-background-950 p-4"
		>
			<h2 id="import-title" class="text-lg text-text-300">Import calibration CSV</h2>
			<p class="mt-1 text-sm text-text-500">{importPreview.fileName}</p>
			<p class="mt-2 text-xs text-text-700">
				{importPreview.rows.length} valid rows
				{#if importPreview.skipped > 0}
					· {importPreview.skipped} skipped
				{/if}
			</p>

			<div class="mt-4 flex flex-wrap justify-end gap-2">
				<button
					class="h-8 rounded-sm px-3 text-text-500 hover:bg-accent-500/15 hover:text-text-200"
					onclick={() => (importPreview = null)}
				>
					Cancel
				</button>
				<button
					class="h-8 rounded-sm border border-accent-500/50 px-3 text-text-400 hover:bg-accent-500/15 hover:text-text-200"
					onclick={() => commitImport('append')}
				>
					Append
				</button>
				<button
					class="h-8 rounded-sm bg-accent-500/25 px-3 text-text-100 hover:bg-accent-500/40"
					onclick={() => commitImport('replace')}
				>
					Replace
				</button>
			</div>
		</div>
	</div>
{/if}
