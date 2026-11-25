<template>
  <svg class="ic" :width="size" :height="size" :style="{ verticalAlign: '-2px' }">
    <use :href="`/icons.svg#i-${name}`" />
  </svg>
</template>

<script setup>
/**
 * 图标组件：复用 public/icons.svg 的 sprite，设计稿与实现保持一致。
 * sprite 内 stroke="currentColor"，颜色跟随父级 color。
 */
defineProps({
  name: { type: String, default: 'dashboard' },
  size: { type: [Number, String], default: 18 }
})
</script>

<style scoped>
.ic { display: inline-block; flex: none; }
</style>
