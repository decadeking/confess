<script setup lang="ts">
import SidebarNav from "./SidebarNav.vue"
import TopNavbar from "./TopNavbar.vue"
import RightPanel from "./RightPanel.vue"
</script>

<template>
  <div class="flex h-screen flex-col bg-[var(--color-bg-base)]">
    <TopNavbar />
    <div class="flex flex-1 overflow-hidden">
      <SidebarNav />
      <main class="flex-1 overflow-hidden bg-[var(--color-bg-base)]">
        <router-view />
      </main>
      <RightPanel />
    </div>
  </div>
</template>
