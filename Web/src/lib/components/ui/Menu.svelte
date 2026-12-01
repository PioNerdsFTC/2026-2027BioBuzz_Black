<script lang="ts">
	import type { Snippet } from 'svelte';
	import type { Attachment } from 'svelte/attachments';
	import Icon from '$lib/components/Icon.svelte';

	let { label, children }: { label: string; children: Snippet } = $props();

	const id = $props.id();
	let trigger: HTMLButtonElement;

	/** Places the popover under the trigger, right-aligned, each time it opens. */
	const anchor: Attachment<HTMLElement> = (menu) => {
		const ontoggle = (event: Event) => {
			if ((event as ToggleEvent).newState !== 'open') return;

			const rect = trigger.getBoundingClientRect();
			menu.style.top = `${rect.bottom + 4}px`;
			menu.style.right = `${window.innerWidth - rect.right}px`;
		};

		menu.addEventListener('toggle', ontoggle);
		return () => menu.removeEventListener('toggle', ontoggle);
	};
</script>

<button
	bind:this={trigger}
	type="button"
	popovertarget={id}
	aria-label={label}
	title={label}
	class="grid h-8 w-8 shrink-0 place-items-center rounded-sm text-text-500 hover:bg-accent-500/15 hover:text-text-200"
>
	<Icon name="more" />
</button>

<div
	{id}
	popover
	{@attach anchor}
	class="m-0 min-w-48 flex-col rounded-sm border border-primary-500/60 bg-background-950 p-1 font-mono text-sm text-text-400 shadow-xl [&:popover-open]:flex"
	style="inset: auto;"
>
	{@render children()}
</div>
