<script lang="ts" module>
	// Stroke icons on a 24px grid (Lucide-style)
	const ICONS = {
		bot: [
			'M12 8V4H8',
			'M2 14h2',
			'M20 14h2',
			'M15 13v2',
			'M9 13v2',
			'M6 8h12a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2Z'
		],
		file: ['M15 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V7Z', 'M14 2v4a2 2 0 0 0 2 2h4'],
		down: ['M12 5v14', 'm19 12-7 7-7-7'],
		up: ['M12 19V5', 'm5 12 7-7 7 7'],
		left: ['M19 12H5', 'm12 19-7-7 7-7'],
		right: ['M5 12h14', 'm12 5 7 7-7 7'],
		more: [
			'M12 13a1 1 0 1 0 0-2 1 1 0 0 0 0 2Z',
			'M19 13a1 1 0 1 0 0-2 1 1 0 0 0 0 2Z',
			'M5 13a1 1 0 1 0 0-2 1 1 0 0 0 0 2Z'
		],
		check: ['M20 6 9 17l-5-5'],
		play: ['M6 3l14 9-14 9V3Z'],
		crosshair: [
			'M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20Z',
			'M22 12h-4',
			'M6 12H2',
			'M12 6V2',
			'M12 22v-4'
		],
		rotateCw: ['M21 12a9 9 0 1 1-9-9c2.52 0 4.93 1 6.74 2.74L21 8', 'M21 3v5h-5'],
		rotateCcw: ['M3 12a9 9 0 1 0 9-9 9.75 9.75 0 0 0-6.74 2.74L3 8', 'M3 3v5h5'],
		trash: [
			'M3 6h18',
			'M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6',
			'M8 6V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2'
		],
		plus: ['M5 12h14', 'M12 5v14'],
		x: ['M18 6 6 18', 'm6 6 12 12'],
		chevronUp: ['m18 15-6-6-6 6'],
		chevronDown: ['m6 9 6 6 6-6'],
		intake: ['M12 3v12', 'm6 9 6 6 6-6', 'M5 21h14'],
		flower: [
			'M12 16.5A4.5 4.5 0 1 1 7.5 12 4.5 4.5 0 1 1 12 7.5a4.5 4.5 0 1 1 4.5 4.5 4.5 4.5 0 1 1-4.5 4.5Z',
			'M12 7.5V9',
			'M7.5 12H9',
			'M16.5 12H15',
			'M12 16.5V15'
		],
		launcher: ['M12 21V9', 'm6 15 6-6 6 6', 'M5 3h14'],
		turret: ['M3 21h18', 'M5 21v-7a7 7 0 0 1 14 0v7', 'M12 7V3', 'M12 3h4'],
		aimbot: [
			'M12 2v3',
			'M12 19v3',
			'M2 12h3',
			'M19 12h3',
			'M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20Z',
			'M12 16a4 4 0 1 0 0-8 4 4 0 0 0 0 8Z'
		],
		curve: ['M4 20C4 8 20 16 20 4', 'M2 20h4', 'M18 4h4'],
		feed: ['m6 17 5-5-5-5', 'm13 17 5-5-5-5'],
		wait: ['M12 6v6l4 2', 'M12 22a10 10 0 1 0 0-20 10 10 0 0 0 0 20Z'],
		download: ['M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4', 'm7 10 5 5 5-5', 'M12 15V3'],
		upload: ['M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4', 'm17 8-5-5-5 5', 'M12 3v12'],
		square: ['M5 3h14a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2Z'],
		ruler: [
			'M21.3 15.3a2.4 2.4 0 0 1 0 3.4l-2.6 2.6a2.4 2.4 0 0 1-3.4 0L2.7 8.7a2.41 2.41 0 0 1 0-3.4l2.6-2.6a2.41 2.41 0 0 1 3.4 0Z',
			'm14.5 12.5 2-2',
			'm11.5 9.5 2-2',
			'm8.5 6.5 2-2',
			'm17.5 15.5 2-2'
		]
	};

	export type IconName = keyof typeof ICONS;
</script>

<script lang="ts">
	let {
		name,
		size = 16,
		class: className = ''
	}: { name: IconName; size?: number; class?: string } = $props();
</script>

<svg
	width={size}
	height={size}
	viewBox="0 0 24 24"
	fill="none"
	stroke="currentColor"
	stroke-width="2"
	stroke-linecap="round"
	stroke-linejoin="round"
	class="shrink-0 {className}"
	aria-hidden="true"
>
	{#each ICONS[name] as d}
		<path {d} />
	{/each}
</svg>
