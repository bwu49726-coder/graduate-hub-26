<script setup lang="ts">
import { ref } from "vue";
import { CheckCheck } from "lucide-vue-next";
import { ws, rows, unread } from "../stores/workspace";
import { show, say } from "../stores/ui";
import { setMessageRead } from "../services/messageActions";
async function read(id: number, seen = true) {
  const affected = ws.value!.messages.filter(
    (m) => (!id || m.id === id) && !!m.seen !== seen,
  );
  affected.forEach((m) => (m.seen = seen));
  try {
    await setMessageRead(id, seen);
  } catch (e) {
    affected.forEach((m) => (m.seen = !seen));
    say("标记失败，已恢复原状态");
  }
}
function open(id: number, rid: number) {
  read(id);
  const r = rows.value.find((e) => e.id === rid);
  if (r) show("detail", r);
  else say("已读，关联记录不可访问或已删除");
}

const onlyUnread = ref(false);
</script>
<template>
  <div class="pageTitle">
    <h1>消息中心</h1>
    <button :disabled="!unread" @click="read(0)">
      <CheckCheck />全部标为已读
    </button>
  </div>
  <section class="panel">
    <label class="row"
      ><input v-model="onlyUnread" type="checkbox" />仅看未读（{{
        unread
      }}）</label
    >
    <div
      class="task"
      v-for="msg in ws!.messages.filter((m) => !onlyUnread || !m.seen)"
    >
      <button class="plain grow" @click="open(msg.id, msg.rid)">
        {{ msg.title }}<small>{{ msg.created }}</small></button
      ><button class="link" @click="read(msg.id, !msg.seen)">
        {{ msg.seen ? "标为未读" : "标为已读" }}
      </button>
    </div>
    <div v-if="onlyUnread ? !unread : !ws!.messages.length" class="empty">
      暂无{{ onlyUnread ? "未读" : "" }}消息
    </div>
  </section>
</template>
