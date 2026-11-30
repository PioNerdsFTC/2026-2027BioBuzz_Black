/** A short-lived status line: info messages fade after a few seconds, errors stay until replaced. */
export class StatusMessage {
	current = $state<{ type: 'info' | 'error'; msg: string } | null>(null);
	#timeout: ReturnType<typeof setTimeout> | undefined;

	info(msg: string, duration = 3000) {
		clearTimeout(this.#timeout);
		this.current = { type: 'info', msg };
		this.#timeout = setTimeout(() => (this.current = null), duration);
	}

	error(error: unknown) {
		clearTimeout(this.#timeout);
		this.current = { type: 'error', msg: error instanceof Error ? error.message : String(error) };
	}

	/** Runs `task`, reporting its result message or its error. */
	async run(task: () => Promise<string>) {
		try {
			this.info(await task());
		} catch (error) {
			this.error(error);
		}
	}
}
