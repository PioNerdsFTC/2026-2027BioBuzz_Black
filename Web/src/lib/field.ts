import { CENTER, FIELD_CM, INCH } from './autonomous';

/**
 * BIOBUZZ field elements in centimetres, drawn with the audience at the bottom
 * (y = FIELD_CM) and the red ALLIANCE AREA on the left (x = 0), matching Coordination's start
 * positions. TILE columns A-F run red to blue, rows 1-6 run from the audience wall (row 1) to the
 * far wall (row 6), per Figure 9-5.
 *
 * Sources: BIOBUZZ Competition Manual TU12 (2026-12-03), section 9 and Figures 9-2 to 9-11, and the
 * official field CAD (STEP, 2026-09-09). The manual gives sizes in text but positions only in
 * figures, and says the CAD is the official representation (+/-1 in.), so positions below are CAD
 * measurements taken from the field center (x toward blue, z toward the audience), stored here
 * as CENTER + offset. Wall-anchored items hang off the drawn walls at FIELD_CM, the manual's
 * nominal 144 in. (the CAD interior measures 141.0 in., so these can sit up to ~1.5 in. off).
 */

export type Rect = { x: number; y: number; width: number; height: number };

const TILE = FIELD_CM / 6;

function centered(cx: number, cy: number, width: number, height: number): Rect {
	return { x: cx - width / 2, y: cy - height / 2, width, height };
}

/** A rectangle from CAD offsets (inches) of its edges from the field center. */
function fromCenter(x0: number, x1: number, z0: number, z1: number): Rect {
	return {
		x: CENTER + x0 * INCH,
		y: CENTER + z0 * INCH,
		width: (x1 - x0) * INCH,
		height: (z1 - z0) * INCH
	};
}

/** Frame at the field center: 49.46 in. wide, 38.95 in. deep (section 9.6.1, Figure 9-8). */
export const HIVE_FRAME = centered(CENTER, CENTER, 49.46 * INCH, 38.95 * INCH);

export type Cell = Rect & {
	alliance: 'red' | 'blue';
	side: 'far' | 'audience';
	aprilTags: number[];
};

/**
 * Top-down footprint of each CELL, drawn extended (tilted fully away from its HIVE pivot), which is
 * the larger of the two staged footprints in the CAD (+/-0.1 in.): 21.1 in. wide, 22.35 in. deep,
 * starting 2.72 in. from the field's center line. Openings are 20 in. wide x 14 in. tall x 12 in.
 * deep (section 9.6.2, Figure 9-11); the AprilTags sit on the CELL bottom, 4 per cluster.
 */
const CELL_NEAR = 2.72;
const CELL_FAR = 25.07;
const RED_CELL_X = [-23.27, -2.21] as const;
const BLUE_CELL_X = [2.16, 23.35] as const;

export const CELLS: Cell[] = [
	{
		...fromCenter(...RED_CELL_X, -CELL_FAR, -CELL_NEAR),
		alliance: 'red',
		side: 'far',
		aprilTags: [30, 31, 32, 33]
	},
	{
		...fromCenter(...RED_CELL_X, CELL_NEAR, CELL_FAR),
		alliance: 'red',
		side: 'audience',
		aprilTags: [34, 35, 36, 37]
	},
	{
		...fromCenter(...BLUE_CELL_X, CELL_NEAR, CELL_FAR),
		alliance: 'blue',
		side: 'audience',
		aprilTags: [38, 39, 40, 41]
	},
	{
		...fromCenter(...BLUE_CELL_X, -CELL_FAR, -CELL_NEAR),
		alliance: 'blue',
		side: 'far',
		aprilTags: [42, 43, 44, 45]
	}
];

/**
 * The FLOWERS form a pinwheel on the tile seams, one per wall, offset 23.39 in. from the wall's
 * center and with the axis 2.47 in. in from the wall (Figures 9-5 and 9-17, field CAD).
 */
const FLOWER_ALONG = 23.39 * INCH;
const FLOWER_INSET = 2.47 * INCH;

export const FLOWERS: { x: number; y: number; wall: string }[] = [
	{ x: CENTER - FLOWER_ALONG, y: FLOWER_INSET, wall: 'far' },
	{ x: CENTER + FLOWER_ALONG, y: FIELD_CM - FLOWER_INSET, wall: 'audience' },
	{ x: FLOWER_INSET, y: CENTER + FLOWER_ALONG, wall: 'red' },
	{ x: FIELD_CM - FLOWER_INSET, y: CENTER - FLOWER_ALONG, wall: 'blue' }
];

/** 4 in. diameter FLOWER top opening (section 9.7). */
export const FLOWER_RADIUS = 2 * INCH;

/**
 * 23 in. x 2 in. tape strips in opposite corners (section 9.3): red in tile A1 (audience wall,
 * against the red wall), blue in tile F6 (far wall, against the blue wall).
 */
export const GARDENS: (Rect & { alliance: 'red' | 'blue' })[] = [
	{ x: 0, y: FIELD_CM - 2 * INCH, width: 23 * INCH, height: 2 * INCH, alliance: 'red' },
	{ x: FIELD_CM - 23 * INCH, y: 0, width: 23 * INCH, height: 2 * INCH, alliance: 'blue' }
];

/**
 * 23 in. wide x 11 in. deep against the alliance wall (section 9.3, Figure 9-3): red in tile A5
 * (second row from the far wall), blue in tile F2 (second row from the audience). The zone's
 * center is 35.25 in. from the field center along the wall.
 */
const LOADING_ZONE_ALONG = 35.25 * INCH;

export const LOADING_ZONES: (Rect & { alliance: 'red' | 'blue' })[] = [
	{
		...centered((11 / 2) * INCH, CENTER - LOADING_ZONE_ALONG, 11 * INCH, 23 * INCH),
		alliance: 'red'
	},
	{
		...centered(FIELD_CM - (11 / 2) * INCH, CENTER + LOADING_ZONE_ALONG, 11 * INCH, 23 * INCH),
		alliance: 'blue'
	}
];

export const TILE_SIZE = TILE;
