<script lang="ts" module>
	export type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger';
	export type ButtonSize = 'xs' | 'sm' | 'md' | 'lg';
</script>

<script lang="ts">
	import type { HTMLButtonAttributes } from 'svelte/elements';
	import Icon, { type IconName } from '$lib/components/Icon.svelte';

	type Props = HTMLButtonAttributes & {
		variant?: ButtonVariant;
		size?: ButtonSize;
		icon?: IconName;
	};

	let {
		variant = 'secondary',
		size = 'md',
		icon,
		class: className = '',
		children,
		...rest
	}: Props = $props();

	const variants: Record<ButtonVariant, string> = {
		primary: 'border-accent-400/70 bg-accent-500/30 text-text-50 hover:bg-accent-500/45',
		secondary:
			'border-primary-500/40 text-text-400 hover:border-accent-400/70 hover:bg-accent-500/10 hover:text-text-200',
		ghost: 'border-transparent text-text-500 hover:bg-accent-500/15 hover:text-text-200',
		danger: 'border-red-500/60 bg-red-500/15 text-red-300 hover:bg-red-500/25'
	};

	// Icon-only buttons are square
	const sizes: Record<ButtonSize, [string, string]> = {
		xs: ['h-6 gap-1 px-1.5 text-xs', 'h-6 w-6'],
		sm: ['h-7 gap-1.5 px-2 text-xs', 'h-7 w-7'],
		md: ['h-8 gap-2 px-3 text-sm', 'h-8 w-8'],
		lg: ['h-10 gap-2 px-4', 'h-10 w-10']
	};
</script>

<button
	type="button"
	class="inline-flex shrink-0 items-center justify-center rounded-sm border whitespace-nowrap transition-colors outline-none focus-visible:ring-1 focus-visible:ring-accent-300 disabled:pointer-events-none disabled:opacity-40
		{variants[variant]} {sizes[size][children ? 0 : 1]} {className}"
	{...rest}
>
	{#if icon}
		<Icon name={icon} size={size === 'xs' || size === 'sm' ? 13 : 15} />
	{/if}
	{@render children?.()}
</button>
