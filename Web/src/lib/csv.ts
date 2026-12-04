/** Quotes a CSV cell when it contains a delimiter, quote or newline. */
export function csvCell(value: string | number): string {
	const text = String(value);
	return /[",\r\n]/.test(text) ? `"${text.replace(/"/g, '""')}"` : text;
}

/** A fixed-precision number, or an empty cell when it is not finite. */
export function formatNumber(value: number, digits: number): string {
	return Number.isFinite(value) ? value.toFixed(digits) : '';
}

/** Joins a header and rows of cells into CRLF-separated CSV. */
export function toCsv(header: readonly string[], rows: (string | number)[][]): string {
	return [header.join(','), ...rows.map((row) => row.map(csvCell).join(','))].join('\r\n');
}

/** A lowercase, dash-separated version of `value` that is safe in a file name. */
export function fileSafe(value: string, fallback = 'session'): string {
	return (
		value
			.trim()
			.replace(/[^a-z0-9]+/gi, '-')
			.replace(/^-+|-+$/g, '')
			.toLowerCase() || fallback
	);
}
