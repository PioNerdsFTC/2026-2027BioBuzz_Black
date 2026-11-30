<script lang="ts">
	import { normalizeAngle } from '$lib/autonomous';
	import { DIRECTION_LABELS, type Direction, type Pose } from '$lib/calibration';

	let {
		direction,
		targetIn,
		targetCm,
		robot,
		onok,
		oncancel
	}: {
		direction: Direction;
		targetIn: number;
		targetCm: number;
		robot: Pose;
		onok: () => void;
		oncancel: () => void;
	} = $props();

	const ALIGNED = Math.PI / 180;

	const error = $derived(normalizeAngle(-robot.rotation));
	const absError = $derived(Math.abs(error));
	const aligned = $derived(absError <= ALIGNED);
	const turn = $derived(
		aligned
			? 'Aligned'
			: absError >= Math.PI - ALIGNED
				? 'Turn either way'
				: error > 0
					? 'Turn clockwise'
					: 'Turn counterclockwise'
	);
	const hot = $derived(1 - Math.min(1, absError / Math.PI));
	const background = $derived(hotColdColor(hot));

	function hotColdColor(value: number): string {
		const stops = [
			{ at: 0, rgb: [29, 78, 216] },
			{ at: 0.5, rgb: [245, 158, 11] },
			{ at: 1, rgb: [220, 38, 38] }
		];
		const t = Math.min(1, Math.max(0, value));
		const [from, to] = t < 0.5 ? [stops[0], stops[1]] : [stops[1], stops[2]];
		const fraction = (t - from.at) / (to.at - from.at);
		const rgb = from.rgb.map((channel, i) =>
			Math.round(channel + (to.rgb[i] - channel) * fraction)
		);

		return `rgb(${rgb.join(' ')})`;
	}

	function handleKey(event: KeyboardEvent) {
		if (event.key === 'Enter') {
			event.preventDefault();
			onok();
		} else if (event.key === 'Escape') {
			event.preventDefault();
			oncancel();
		}
	}
</script>

<svelte:window onkeydown={handleKey} />

<div class="fixed inset-0 z-50 grid place-items-center bg-background-950/85 p-4">
	<div
		role="dialog"
		aria-modal="true"
		aria-labelledby="alignment-title"
		class="w-full max-w-sm overflow-hidden rounded-sm border border-primary-500 bg-background-950"
	>
		<div
			class="px-6 py-8 text-center text-white transition-colors duration-200"
			style="background-color: {background}"
		>
			<p class="mb-1 text-xs tracking-wide text-white/80 uppercase">Align robot to 0 rad</p>
			<h2 id="alignment-title" class="text-2xl font-semibold" aria-live="polite">
				{turn}
			</h2>
			<p class="mt-3 text-sm text-white/90">
				Move {targetIn} in · {targetCm.toFixed(2)} cm
				{DIRECTION_LABELS[direction].toLowerCase()}
			</p>
			<p class="mt-1 text-xs text-white/80">
				Heading error {error.toFixed(2)} rad · current {robot.rotation.toFixed(2)} rad
			</p>

			<div class="mt-4 flex items-center justify-between text-[0.65rem] text-white/70 uppercase">
				<span>Cold</span>
				<span>Hot</span>
			</div>
			<div class="mt-1 h-1.5 w-full overflow-hidden rounded-full bg-black/25">
				<div
					class="h-full rounded-full bg-white/85 transition-all duration-200"
					style="width: {Math.round(hot * 100)}%"
				></div>
			</div>
		</div>

		<div class="flex items-center justify-end gap-2 border-t border-primary-500/50 px-4 py-3">
			<button
				class="h-8 rounded-sm px-3 text-text-500 hover:bg-accent-500/15 hover:text-text-200"
				onclick={oncancel}
			>
				Cancel
			</button>
			<button
				class="h-8 rounded-sm bg-accent-500/25 px-4 text-text-100 hover:bg-accent-500/40"
				onclick={onok}
			>
				Ok
			</button>
		</div>
	</div>
</div>
