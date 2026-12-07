<script lang="ts">
	import Button from '$lib/components/ui/Button.svelte';
	import Dot from '$lib/components/ui/Dot.svelte';
	import Select from '$lib/components/ui/Select.svelte';
	import StatusText from '$lib/components/ui/StatusText.svelte';
	import { OPMODE_STATE_LABELS, opmode, type OpModeState } from '$lib/opmode.svelte';

	const DOTS: Record<OpModeState, string> = {
		unknown: 'bg-text-700',
		'not-started': 'bg-text-600',
		init: 'bg-yellow-400',
		running: 'bg-green-500',
		stopped: 'bg-text-600',
		'emergency-stop': 'bg-red-500'
	};

	/** One button walks the OpMode lifecycle: init → start → stop. */
	const ACTIONS = {
		init: { label: 'Init', variant: 'secondary', icon: undefined },
		start: { label: 'Start', variant: 'primary', icon: 'play' },
		stop: { label: 'Stop', variant: 'danger', icon: 'square' }
	} as const;

	const action = $derived<keyof typeof ACTIONS>(
		opmode.state === 'running' ? 'stop' : opmode.state === 'init' ? 'start' : 'init'
	);
	const stateLabel = $derived(
		[OPMODE_STATE_LABELS[opmode.state], opmode.active].filter(Boolean).join(' · ')
	);
	const options = $derived(
		opmode.opmodes.map((item) => ({ value: item.name, label: item.name, title: item.group }))
	);
	const canAdvance = $derived(
		!opmode.busy &&
			opmode.state !== 'unknown' &&
			opmode.state !== 'emergency-stop' &&
			(action !== 'init' || opmode.selected.length > 0)
	);

	function advance() {
		if (action === 'init') void opmode.init();
		else if (action === 'start') void opmode.start();
		else void opmode.stop();
	}
</script>

<div class="flex items-center gap-2">
	<StatusText status={opmode.status} class="max-w-40" />

	<Dot color={DOTS[opmode.state]} pulse={opmode.state === 'init'} title="OpMode: {stateLabel}" />

	<Select
		class="max-w-40 min-w-28"
		{options}
		bind:value={opmode.selected}
		label="OpMode"
		placeholder="No OpModes"
		title={stateLabel}
		disabled={opmode.busy || opmode.state === 'running'}
	/>

	<Button
		size="sm"
		variant={ACTIONS[action].variant}
		icon={ACTIONS[action].icon}
		disabled={!canAdvance}
		title="{ACTIONS[action].label} {action === 'init' ? opmode.selected : (opmode.active ?? '')}"
		onclick={advance}
	>
		{ACTIONS[action].label}
	</Button>
</div>
