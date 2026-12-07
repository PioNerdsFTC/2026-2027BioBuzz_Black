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
	const allianceTint = { red: 'fill-red-500/15', blue: 'fill-blue-500/15' };
	const allianceCell = { red: 'fill-red-500/30', blue: 'fill-blue-500/30' };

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
			font-size={2.2 * S}>{6 - i}</text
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
			class="{allianceTint[zone.alliance]} {allianceStroke[zone.alliance]}"
			stroke-width={0.3 * S}
			stroke-dasharray={`${1.2 * S} ${0.8 * S}`}
			stroke-opacity="0.7"
		/>
		<text
			x={zone.x + zone.width / 2}
			y={zone.y + zone.height / 2}
			text-anchor="middle"
			dominant-baseline="central"
			transform="rotate({zone.alliance === 'red' ? -90 : 90} {zone.x + zone.width / 2} {zone.y +
				zone.height / 2})"
			class="{allianceFill[zone.alliance]} opacity-70"
			font-size={1.6 * S}>loading</text
		>
	{/each}

	<!-- GARDENS: tape strips on the wall, labelled past the open end (nudged in from the wall) so the start pose doesn't cover it -->
	{#each GARDENS as garden}
		<rect {...box(garden)} class={allianceFill[garden.alliance]} opacity="0.75" />
		<text
			x={garden.alliance === 'red' ? garden.x + garden.width + 1 * S : garden.x - 1 * S}
			y={garden.alliance === 'red' ? FIELD_CM - 1.1 * S : 1.1 * S}
			text-anchor={garden.alliance === 'red' ? 'start' : 'end'}
			dominant-baseline="central"
			class="{allianceFill[garden.alliance]} opacity-70"
			font-size={1.6 * S}>garden</text
		>
	{/each}

	<!-- FLOWERS -->
	{#each FLOWERS as flower}
		<circle
			cx={flower.x}
			cy={flower.y}
			r={FLOWER_RADIUS}
			class="fill-pink-400/15 stroke-pink-400/80"
			stroke-width={0.3 * S}
		>
			<title>FLOWER ({flower.wall} wall)</title>
		</circle>
		<circle cx={flower.x} cy={flower.y} r={0.5 * S} class="fill-pink-400/80" />
	{/each}

	<!--
		HIVE: the frame and CELLS read as one piece with a single outline. Every part is stroked first,
		then every fill is painted over it, which hides the inner half of each stroke and every border
		that falls inside another part, leaving only the outer edge. The fills also hide the grid.
	-->
	<rect {...box(HIVE_FRAME)} class="stroke-amber-500/60" stroke-width={0.8 * S} rx={0.6 * S} />
	{#each CELLS as cell}
		<rect
			{...box(cell)}
			class={allianceStroke[cell.alliance]}
			stroke-width={0.8 * S}
			stroke-opacity="0.8"
			rx={0.6 * S}
		/>
	{/each}

	<rect {...box(HIVE_FRAME)} class="fill-background-950" rx={0.6 * S} />
	<rect {...box(HIVE_FRAME)} class="fill-amber-500/15" rx={0.6 * S} />
	<!-- Blank each CELL before tinting it so the frame's fill doesn't show through -->
	{#each CELLS as cell}
		<rect {...box(cell)} class="fill-background-950" rx={0.6 * S} />
		<rect {...box(cell)} class={allianceCell[cell.alliance]} rx={0.6 * S}>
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
