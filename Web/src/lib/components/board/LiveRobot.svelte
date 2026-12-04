<script lang="ts">
	import { untrack } from 'svelte';
	import Robot from './Robot.svelte';
	import { normalizeAngle, type Pose } from '$lib/autonomous';

	/**
	 * The robot marker, eased towards each new pose so it glides between telemetry updates instead
	 * of jumping. Only the drawing is smoothed; readouts and calibration use the raw pose.
	 */
	let { pose, label }: { pose: Pose; label?: string } = $props();

	/** Seconds to cover ~63% of the remaining gap; about one telemetry interval. */
	const TIME_CONSTANT = 0.08;
	/** Jumps further than this (a position reset, a reconnect) snap instead of sliding. */
	const SNAP_CM = 60;

	// Start where the robot is; the frame loop follows it from then on
	let shown = $state<Pose>(untrack(() => ({ ...pose })));

	$effect(() => {
		let frame = requestAnimationFrame(step);
		let last = performance.now();

		function step(now: number) {
			const dt = Math.min((now - last) / 1000, 0.1);
			last = now;

			const target = pose;
			const dx = target.x - shown.x;
			const dy = target.y - shown.y;
			// Turn the short way round, so crossing ±180° doesn't spin the marker
			const dr = normalizeAngle(target.rotation - shown.rotation);

			if (Math.hypot(dx, dy) > SNAP_CM) {
				shown = { ...target };
			} else if (Math.abs(dx) > 0.01 || Math.abs(dy) > 0.01 || Math.abs(dr) > 0.0005) {
				const k = 1 - Math.exp(-dt / TIME_CONSTANT);
				shown = {
					x: shown.x + dx * k,
					y: shown.y + dy * k,
					rotation: normalizeAngle(shown.rotation + dr * k)
				};
			}

			frame = requestAnimationFrame(step);
		}

		return () => cancelAnimationFrame(frame);
	});
</script>

<Robot pose={shown} {label} />
