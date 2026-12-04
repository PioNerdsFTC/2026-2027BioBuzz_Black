<script lang="ts">
	import type { Snippet } from 'svelte';
	import type { IconName } from '$lib/components/Icon.svelte';
	import Button from './Button.svelte';
	import ConfirmButton from './ConfirmButton.svelte';

	let {
		icon,
		disabled,
		confirm,
		onclick,
		children
	}: {
		icon?: IconName;
		disabled?: boolean;
		/** Makes the item destructive: the first click arms it and shows this text. */
		confirm?: string;
		onclick: () => void;
		children: Snippet;
	} = $props();

	const style = 'w-full justify-start! px-2!';
</script>

{#if confirm}
	<ConfirmButton variant="ghost" {icon} {disabled} {confirm} class={style} onconfirm={onclick}>
		{@render children()}
	</ConfirmButton>
{:else}
	<Button variant="ghost" {icon} {disabled} class={style} {onclick}>
		{@render children()}
	</Button>
{/if}
