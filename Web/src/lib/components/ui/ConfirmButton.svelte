<script lang="ts">
	import type { ComponentProps, Snippet } from 'svelte';
	import Button from './Button.svelte';

	type Props = Omit<ComponentProps<typeof Button>, 'onclick'> & {
		/** Runs on the second click; the first only arms the button. */
		onconfirm: () => void;
		/** Shown while armed. */
		confirm?: string;
		/** Called as the button arms or disarms, e.g. to preview the effect. */
		onarm?: (armed: boolean) => void;
		children?: Snippet;
	};

	let { onconfirm, confirm = 'Confirm?', onarm, variant, children, ...rest }: Props = $props();

	let armed = $state(false);
	let timeout: ReturnType<typeof setTimeout>;

	function setArmed(value: boolean) {
		clearTimeout(timeout);
		if (armed === value) return;

		armed = value;
		onarm?.(value);
		if (value) timeout = setTimeout(() => setArmed(false), 3000);
	}
</script>

<Button
	{...rest}
	variant={armed ? 'danger' : variant}
	aria-label={armed ? confirm : rest['aria-label']}
	title={armed ? confirm : rest.title}
	onclick={() => {
		if (!armed) return setArmed(true);

		setArmed(false);
		onconfirm();
	}}
	onblur={() => setArmed(false)}
>
	{#if armed}
		{confirm}
	{:else}
		{@render children?.()}
	{/if}
</Button>
