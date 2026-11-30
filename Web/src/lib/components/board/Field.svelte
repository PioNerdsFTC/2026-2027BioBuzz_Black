<script lang="ts">
	import { FIELD_CM } from '$lib/autonomous';
	import {
		CELLS,
		FLOWER_RADIUS,
		FLOWERS,
		GARDENS,
		HIVE_FRAME,
		LOADING_ZONES,
		TILE_SIZE,
		type Rect
	} from '$lib/field';

	const COLUMNS = ['A', 'B', 'C', 'D', 'E', 'F'];

	const allianceFill = { red: 'fill-red-500', blue: 'fill-blue-500' };
	const allianceStroke = { red: 'stroke-red-500', blue: 'stroke-blue-500' };

	// Keep the original look now that the viewBox is in centimetres.
	const S = FIELD_CM / 100;

	const box = (rect: Rect) => ({ x: rect.x, y: rect.y, width: rect.width, height: rect.height });
	const tiles = Array.from({ length: 6 }, (_, i) => i);
</script>

<!-- Overflow is visible so the axis labels can sit in the margin Board leaves around the field -->
<svg
	class="pointer-events-none absolute inset-0 h-full w-full overflow-visible select-none"
	viewBox="0 0 {FIELD_CM} {FIELD_CM}"
	aria-hidden="true"
>
	<!-- Alliance halves -->
	<rect x="0" y="0" width={FIELD_CM / 2} height={FIELD_CM} class="fill-red-500/5" />
	<rect x={FIELD_CM / 2} y="0" width={FIELD_CM / 2} height={FIELD_CM} class="fill-blue-500/5" />

	<!-- TILE grid, labelled outside the field -->
	{#each tiles.slice(1) as i}
		<line
			x1={i * TILE_SIZE}
			y1="0"
			x2={i * TILE_SIZE}
			y2={FIELD_CM}
			class="stroke-primary-500/20"
			stroke-width={0.25 * S}
		/>
		<line
			x1="0"
			y1={i * TILE_SIZE}
			x2={FIELD_CM}
			y2={i * TILE_SIZE}
			class="stroke-primary-500/20"
			stroke-width={0.25 * S}
		/>
	{/each}

	{#each tiles as i}
		<text
			x={(i + 0.5) * TILE_SIZE}
			y={-1.2 * S}
			text-anchor="middle"
			class="fill-text-700"
			font-size={2.2 * S}>{COLUMNS[i]}</text
		>
		<text
			x={-1.4 * S}
			y={(i + 0.5) * TILE_SIZE}
			text-anchor="end"
			dominant-baseline="central"
			class="fill-text-700"
			font-size={2.2 * S}>{i + 1}</text
		>
	{/each}

	<text x={FIELD_CM / 2} y={103 * S} text-anchor="middle" class="fill-text-700" font-size={2 * S}
		>▼ audience ▼</text
	>

	<!-- LOADING ZONES -->
	{#each LOADING_ZONES as zone}
		<!-- Open on the wall side, so the dashes don't run over the perimeter -->
		<path
			d={zone.alliance === 'red'
				? `M 0 ${zone.y} H ${zone.x + zone.width} V ${zone.y + zone.height} H 0`
				: `M ${FIELD_CM} ${zone.y} H ${zone.x} V ${zone.y + zone.height} H ${FIELD_CM}`}
			class="fill-none {allianceStroke[zone.alliance]}"
			stroke-width={0.4 * S}
			stroke-dasharray={`${1.5 * S} ${1 * S}`}
		/>
		<text
			x={zone.x + zone.width / 2}
			y={zone.y + zone.height / 2}
			text-anchor="middle"
			dominant-baseline="middle"
			transform="rotate(-90 {zone.x + zone.width / 2} {zone.y + zone.height / 2})"
			class={allianceFill[zone.alliance]}
			font-size={2 * S}>loading</text
		>
	{/each}

	<!-- GARDENS -->
	{#each GARDENS as garden}
		<rect {...box(garden)} class="{allianceFill[garden.alliance]} opacity-60" />
		<text
			x={garden.x + garden.width / 2}
			y={garden.alliance === 'red' ? garden.y + garden.height + 2.4 * S : garden.y - 1 * S}
			text-anchor="middle"
			class={allianceFill[garden.alliance]}
			font-size={2 * S}>garden</text
		>
	{/each}

	<!-- FLOWERS -->
	{#each FLOWERS as flower}
		<circle
			cx={flower.x}
			cy={flower.y}
			r={FLOWER_RADIUS}
			class="fill-pink-400/30 stroke-pink-400"
			stroke-width={0.4 * S}
		/>
		<text
			x={flower.x}
			y={flower.y}
			text-anchor="middle"
			dominant-baseline="central"
			class="fill-pink-300"
			font-size={2.2 * S}>✿</text
		>
	{/each}

	<!-- HIVE structure -->
	<rect
		{...box(HIVE_FRAME)}
		class="fill-amber-900/20 stroke-amber-500/70"
		stroke-width={0.4 * S}
		rx={0.8 * S}
	/>
	<text
		x={FIELD_CM / 2}
		y={HIVE_FRAME.y + HIVE_FRAME.height / 2}
		text-anchor="middle"
		dominant-baseline="central"
		class="fill-amber-400/80"
		font-size={2.4 * S}>HIVE</text
	>

	{#each CELLS as cell}
		<rect
			{...box(cell)}
			class="{allianceStroke[cell.alliance]} {cell.alliance === 'red'
				? 'fill-red-500/15'
				: 'fill-blue-500/15'}"
			stroke-width={0.4 * S}
			rx={0.5 * S}
		>
			<title>{cell.alliance} {cell.side} cell · AprilTags {cell.aprilTags.join(', ')}</title>
		</rect>
	{/each}

	<!-- Perimeter, alliance walls colored -->
	<line
		x1={0.3 * S}
		y1="0"
		x2={0.3 * S}
		y2={FIELD_CM}
		class="stroke-red-500"
		stroke-width={0.6 * S}
	/>
	<line
		x1={FIELD_CM - 0.3 * S}
		y1="0"
		x2={FIELD_CM - 0.3 * S}
		y2={FIELD_CM}
		class="stroke-blue-500"
		stroke-width={0.6 * S}
	/>
</svg>
