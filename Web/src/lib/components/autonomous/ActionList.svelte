<script lang="ts">
	import Icon from '$lib/components/Icon.svelte';
	import NumberField from '$lib/components/ui/NumberField.svelte';
	import Segmented from '$lib/components/ui/Segmented.svelte';
	import {
		clamp,
		defaultAction,
		describeAction,
		ACTION_ICONS,
		ACTION_LABELS,
		MAX_DURATION_MS,
		MAX_POWER,
		MAX_SHOTS,
		type Action,
		type ActionType,
		type Piece
	} from '$lib/autonomous';

	let { actions = $bindable() }: { actions: Action[] } = $props();

	const MAX_SPEED = 30000;

	const pieces: { value: Piece; label: string }[] = [
		{ value: 'pollen', label: 'Pollen' },
		{ value: 'nectar', label: 'Nectar' }
	];
	const dots: Record<Piece, string> = { pollen: 'bg-yellow-300', nectar: 'bg-orange-400' };

	const iconButton =
		'grid h-6 w-6 place-items-center rounded-sm text-text-600 hover:bg-accent-500/15 hover:text-text-200 disabled:pointer-events-none disabled:opacity-0';
	const stepButton = 'h-full px-2 text-text-500 hover:text-text-100 disabled:opacity-30';

	function move(index: number, offset: number) {
		const target = index + offset;
		if (target < 0 || target >= actions.length) return;

		[actions[index], actions[target]] = [actions[target], actions[index]];
	}
</script>

{#snippet seconds(action: Action & { duration: number })}
	<NumberField
		class="w-20"
		value={action.duration}
		label="Seconds"
		scale={1 / 1000}
		step={0.25}
		min={0}
		suffix="s"
		onchange={(ms) => {
			if (Number.isFinite(ms)) action.duration = Math.round(clamp(ms, 0, MAX_DURATION_MS));
		}}
	/>
{/snippet}

<div class="flex flex-col gap-1">
	{#each actions as action, i}
		<div class="group flex h-8 items-center gap-2">
			<span class="flex w-20 items-center gap-1.5 text-accent-200">
				<Icon name={ACTION_ICONS[action.type]} size={14} />
				{ACTION_LABELS[action.type]}
			</span>

			{#if action.type === 'shoot' || action.type === 'aimbot'}
				<span class="flex h-7 items-center rounded-sm bg-background-900">
					<button
						class={stepButton}
						aria-label="Fewer"
						disabled={action.count <= 1}
						onclick={() => action.count--}>−</button
					>
					<span class="w-4 text-center text-text-100 tabular-nums" aria-label="Count"
						>{action.count}</span
					>
					<button
						class={stepButton}
						aria-label="More"
						disabled={action.count >= MAX_SHOTS}
						onclick={() => action.count++}>+</button
					>
				</span>

				<Segmented options={pieces} bind:value={action.piece} label="Piece" size="sm">
					{#snippet option(piece)}
						<span class="h-2 w-2 rounded-full {dots[piece.value]}"></span>
						{piece.label}
					{/snippet}
				</Segmented>

				{#if action.type === 'shoot'}
					<NumberField
						class="w-24"
						value={action.speed}
						label="Launcher speed"
						title="Launcher speed; 0 uses the launcher default"
						placeholder="default"
						step={100}
						min={0}
						max={MAX_SPEED}
						onchange={(value) => {
							if (Number.isFinite(value)) action.speed = clamp(value, 0, MAX_SPEED);
						}}
					/>
				{:else}
					<!-- Aimbot aims on its own; only the launcher power is set -->
					<NumberField
						class="w-20"
						value={action.power}
						label="Launcher power"
						title="Launcher motor power"
						scale={100}
						digits={0}
						step={5}
						min={0}
						max={100}
						suffix="%"
						onchange={(value) => {
							if (Number.isFinite(value)) action.power = clamp(value, 0, MAX_POWER);
						}}
					/>
				{/if}
			{:else if action.type === 'intake'}
				<span class="text-text-600">for</span>
				{@render seconds(action)}
			{:else}
				{@render seconds(action)}
			{/if}

			<span class="ml-auto flex opacity-0 group-focus-within:opacity-100 group-hover:opacity-100">
				<button
					class={iconButton}
					aria-label="Move up"
					disabled={i === 0}
					onclick={() => move(i, -1)}
				>
					<Icon name="chevronUp" size={14} />
				</button>
				<button
					class={iconButton}
					aria-label="Move down"
					disabled={i === actions.length - 1}
					onclick={() => move(i, 1)}
				>
					<Icon name="chevronDown" size={14} />
				</button>
				<button
					class="{iconButton} hover:text-red-400"
					aria-label="Remove {describeAction(action)}"
					onclick={() => actions.splice(i, 1)}
				>
					<Icon name="x" size={14} />
				</button>
			</span>
		</div>
	{/each}

	<div class="mt-1 flex gap-1">
		{#each Object.keys(ACTION_LABELS) as ActionType[] as type}
			<button
				class="flex h-7 items-center gap-1.5 rounded-sm border border-dashed border-accent-500/40 px-2 text-xs text-text-500 hover:border-accent-400 hover:text-text-200"
				onclick={() => actions.push(defaultAction(type, actions.at(-1)))}
			>
				<Icon name="plus" size={12} />
				{ACTION_LABELS[type]}
			</button>
		{/each}
	</div>
</div>
