<script lang="ts">
	/** A small status or identity dot. `color` is a Tailwind background class. */
	let {
		color,
		pulse = false,
		dim = false,
		title
	}: { color: string; pulse?: boolean; dim?: boolean; title?: string } = $props();
</script>

<span
	class="inline-block h-2 w-2 shrink-0 rounded-full {color} {pulse ? 'animate-pulse' : ''} {dim
		? 'opacity-30'
		: ''}"
	{title}
	aria-hidden={title ? undefined : 'true'}
></span>
