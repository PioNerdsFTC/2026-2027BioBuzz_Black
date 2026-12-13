<script lang="ts">
	import Button from '$lib/components/ui/Button.svelte';
	import { drive } from '$lib/drive.svelte';

	const title = $derived(
		drive.status.current?.type === 'error'
			? drive.status.current.msg
			: drive.inverted === null
				? 'Invert teleop joysticks (robot offline)'
				: `Teleop joysticks are ${drive.inverted ? 'inverted' : 'normal'} · click to ${drive.inverted ? 'restore' : 'invert'}`
	);
</script>

<Button
	size="sm"
	variant={drive.status.current?.type === 'error'
		? 'danger'
		: drive.inverted
			? 'primary'
			: 'secondary'}
	aria-pressed={drive.inverted === null ? undefined : drive.inverted}
	disabled={drive.inverted === null || drive.busy}
	{title}
	onclick={() => drive.toggle()}
>
	Invert drive
</Button>
