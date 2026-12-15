<script lang="ts" module>
	/** Columns shared by the header and every row: marker, x, y, tolerance, heading, actions, controls. */
	export const PATH_GRID = 'grid grid-cols-[1.75rem_repeat(4,4.75rem)_minmax(0,1fr)_auto] gap-2';
</script>

<script lang="ts">
	import type { Snippet } from 'svelte';
	import ActionList from './ActionList.svelte';
	import Icon from '$lib/components/Icon.svelte';
	import { ACTION_ICONS, type Action } from '$lib/autonomous';

	let {
		selected,
		onselect,
		actions = $bindable(),
		marker,
		fields,
		controls,
		details
	}: {
		selected: boolean;
		onselect: () => void;
		actions: Action[];
		marker: Snippet;
		/** Four cells: x, y, tolerance, heading. */
		fields: Snippet;
		controls?: Snippet;
		/** Extra rows shown above the actions while the row is selected. */
		details?: Snippet;
	} = $props();
</script>

<div
	class="group rounded-sm border-l-2 {selected
		? 'border-accent-300 bg-accent-500/10'
		: 'border-transparent hover:bg-accent-500/5'}"
>
	<!-- Inputs and buttons inside stop the click, so only the row background toggles -->
	<!-- svelte-ignore a11y_click_events_have_key_events, a11y_no_static_element_interactions -->
	<div
		class="{PATH_GRID} cursor-pointer items-center px-2 py-1"
		onclick={(event) => {
			if (!(event.target as Element).closest('input, button')) onselect();
		}}
		onfocusin={() => !selected && onselect()}
	>
		{@render marker()}
		{@render fields()}

		<span class="flex min-w-0 items-center gap-0.5 overflow-hidden text-accent-300">
			{#each actions as action}
				<Icon name={ACTION_ICONS[action.type]} size={13} />
			{/each}
		</span>

		<span class="flex justify-end">{@render controls?.()}</span>
	</div>

	{#if selected}
		<div class="ml-10 pr-2 pb-3">
			{@render details?.()}
			<ActionList bind:actions />
		</div>
	{/if}
</div>
