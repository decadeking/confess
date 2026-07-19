<script setup lang="ts">
import { computed, type HTMLAttributes } from "vue"
import { cn } from "@/lib/utils"

interface Props {
  variant?: "default" | "outline" | "ghost" | "link"
  size?: "sm" | "default" | "lg"
  class?: HTMLAttributes["class"]
}

const props = withDefaults(defineProps<Props>(), {
  variant: "default",
  size: "default",
})

const variantClasses = computed(() => ({
  default: "bg-[var(--color-accent-primary)] text-white hover:opacity-90",
  outline: "border bg-transparent hover:bg-slate-50",
  ghost: "hover:bg-slate-50",
  link: "underline-offset-4 hover:underline",
}[props.variant]))

const sizeClasses = computed(() => ({
  sm: "h-8 rounded-md px-3 text-xs",
  default: "h-9 rounded-md px-4 text-sm",
  lg: "h-10 rounded-md px-6 text-base",
}[props.size]))
</script>

<template>
  <button
    :class="cn(
      'inline-flex items-center justify-center gap-2 font-medium transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-offset-2 disabled:pointer-events-none disabled:opacity-50',
      variantClasses,
      sizeClasses,
      props.class,
    )"
    style="border-color: var(--color-border-default)"
  >
    <slot />
  </button>
</template>
