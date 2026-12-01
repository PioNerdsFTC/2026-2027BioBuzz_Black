<script lang="ts">
	import Icon, { type IconName } from '$lib/components/Icon.svelte';
	import { DIRECTION_LABELS, type Direction } from '$lib/calibration';

	let { value = $bindable(), disabled }: { value: Direction; disabled?: boolean } = $props();

	/** Laid out as on the field: the robot faces 0 rad, towards the blue wall (right). */
	const CELLS: { direction: Direction; icon: IconName; area: string }[] = [
		{ direction: 'left', icon: 'up', area: 'col-start-2 row-start-1' },
		{ direction: 'backward', icon: 'left', area: 'col-start-1 row-start-2' },
		{ direction: 'forward', icon: 'right', area: 'col-start-3 row-start-2' },
		{ direction: 'right', icon: 'down', area: 'col-start-2 row-start-3' }
	];
</script>

<div
	class="grid grid-cols-[repeat(3,2.75rem)] grid-rows-[repeat(3,2.75rem)] gap-1"
	role="radiogroup"
	aria-label="Direction"
>
	{#each CELLS as cell (cell.direction)}
		<button
			type="button"
			role="radio"
			aria-checked={value === cell.direction}
			aria-label={DIRECTION_LABELS[cell.direction]}
			title={DIRECTION_LABELS[cell.direction]}
			{disabled}
			class="{cell.area} grid place-items-center rounded-sm border transition-colors disabled:opacity-40
				{value === cell.direction
				? 'border-accent-300 bg-accent-500/30 text-text-50'
				: 'border-primary-500/30 text-text-500 hover:border-accent-400/70 hover:bg-accent-500/10'}"
			onclick={() => (value = cell.direction)}
		>
			<Icon name={cell.icon} size={18} />
		</button>
	{/each}

	<!-- The robot, front to the right -->
	<div class="col-start-2 row-start-2 grid place-items-center" aria-hidden="true">
		<div class="relative grid h-8 w-8 place-items-center rounded-md bg-primary-700 text-text-100">
			<Icon name="right" size={16} />
		</div>
	</div>
</div>
