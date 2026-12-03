import type { Attachment } from 'svelte/attachments';

/**
 * Saves whatever `read` returns, again each time the state it reads changes. Read through
 * `$state.snapshot` to track nested changes.
 */
export function persist<T>(read: () => T, write: (value: T) => void): Attachment {
	return () => write(read());
}

/**
 * Keeps a scroll container pinned to its newest (bottom) content while the user is at the bottom,
 * and reports whether it is pinned so the caller can offer a way back.
 */
export function stickToBottom(onpin: (pinned: boolean) => void): Attachment<HTMLElement> {
	return (node: HTMLElement) => {
		let pinned = true;

		const onscroll = () => {
			const atBottom = node.scrollHeight - node.scrollTop - node.clientHeight < 24;
			if (atBottom !== pinned) onpin((pinned = atBottom));
		};
		const observer = new MutationObserver(() => {
			if (pinned) node.scrollTop = node.scrollHeight;
		});

		node.scrollTop = node.scrollHeight;
		node.addEventListener('scroll', onscroll, { passive: true });
		observer.observe(node, { childList: true, subtree: true });

		return () => {
			node.removeEventListener('scroll', onscroll);
			observer.disconnect();
		};
	};
}

/** Opens a `<dialog>` as a modal (focus trap, Escape, top layer) for as long as it is mounted. */
export const modal: Attachment<HTMLDialogElement> = (dialog: HTMLDialogElement) => {
	dialog.showModal();
	return () => dialog.close();
};
