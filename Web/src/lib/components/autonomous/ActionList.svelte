<script lang="ts">
	import Icon from '$lib/components/Icon.svelte';
	import Button from '$lib/components/ui/Button.svelte';
	import NumberField from '$lib/components/ui/NumberField.svelte';
	import RowControls from '$lib/components/ui/RowControls.svelte';
	import Stepper from '$lib/components/ui/Stepper.svelte';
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
	import { PIECE_DOTS } from '$lib/launcher';

	let { actions = $bindable() }: { actions: Action[] } = $props();

	const MAX_SPEED = 30000;

	const pieces: { value: Piece; label: string }[] = [
		{ value: 'pollen', label: 'Pollen' },
		{ value: 'nectar', label: 'Nectar' }
	];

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
				<Stepper
					value={action.count}
					label="count"
					min={1}
					max={MAX_SHOTS}
					onchange={(count) => (action.count = clamp(count, 1, MAX_SHOTS))}
				/>

				<Segmented options={pieces} bind:value={action.piece} label="Piece" size="sm">
					{#snippet option(piece)}
						<span class="h-2 w-2 rounded-full {PIECE_DOTS[piece.value]}"></span>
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

			<span class="ml-auto">
				<RowControls
					index={i}
					count={actions.length}
					label={describeAction(action)}
					onmove={(offset) => move(i, offset)}
					onremove={() => actions.splice(i, 1)}
				/>
			</span>
		</div>
	{/each}

	<div class="mt-1 flex gap-1">
		{#each Object.keys(ACTION_LABELS) as ActionType[] as type}
			<Button
				size="sm"
				icon={ACTION_ICONS[type]}
				class="border-dashed"
				title="Add a {ACTION_LABELS[type].toLowerCase()} action"
				onclick={() => actions.push(defaultAction(type, actions.at(-1)))}
			>
				{ACTION_LABELS[type]}
			</Button>
		{/each}
	</div>
</div>
