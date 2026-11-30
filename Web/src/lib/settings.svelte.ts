import { FIELD_CM } from './autonomous';

export const MODES = ['live', 'autonomous', 'calibration'] as const;
export type Mode = (typeof MODES)[number];

/**
 * How lengths are shown. Purely cosmetic: programs, calibration data and everything sent to the
 * robot stay in centimetres.
 */
export const UNITS = ['field', 'cm'] as const;
export type DisplayUnit = (typeof UNITS)[number];

function stored<T extends string>(key: string, allowed: readonly T[], fallback: T): T {
	const value = localStorage.getItem(key);
	return allowed.includes(value as T) ? (value as T) : fallback;
}

class Settings {
	#mode = $state(stored('dashboard-mode', MODES, 'live'));
	#unit = $state(stored('display-units', UNITS, 'cm'));

	get mode() {
		return this.#mode;
	}

	set mode(value: Mode) {
		this.#mode = value;
		localStorage.setItem('dashboard-mode', value);
	}

	get unit() {
		return this.#unit;
	}

	set unit(value: DisplayUnit) {
		this.#unit = value;
		localStorage.setItem('display-units', value);
	}

	/** Display units per centimetre. */
	get scale() {
		return this.#unit === 'cm' ? 1 : 100 / FIELD_CM;
	}

	/** Short suffix for lengths; field units are a bare 0-100 number. */
	get suffix() {
		return this.#unit === 'cm' ? 'cm' : '';
	}

	/** A length in centimetres, formatted in the display unit. */
	length(cm: number, digits = 1) {
		return (cm * this.scale).toFixed(digits);
	}
}

export const settings = new Settings();

export function degrees(radians: number, digits = 1) {
	return ((radians * 180) / Math.PI).toFixed(digits);
}
