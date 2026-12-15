<script setup lang="ts">
import { ref, onMounted } from "vue";
import { X } from "lucide-vue-next";
import { busy, popup, modalError } from "../stores/ui";
defineProps<{ title: string; wide?: boolean }>();
const el = ref<HTMLDialogElement>();
onMounted(() => el.value?.showModal());
</script>
<template>
  <dialog
    ref="el"
    :class="{ wide }"
    aria-labelledby="dlg"
    @cancel.prevent="!busy && (popup = '')"
  >
    <header>
      <h2 id="dlg">{{ title }}</h2>
      <button
        class="icon"
        aria-label="关闭"
        :disabled="busy"
        @click="popup = ''"
      >
        <X />
      </button>
    </header>
    <div class="dialogBody"><slot /></div>
    <div v-if="modalError" class="error" role="alert">{{ modalError }}</div>
    <footer v-if="$slots.actions">
      <span v-if="busy" role="status">正在处理…</span><slot name="actions" />
    </footer>
  </dialog>
</template>
