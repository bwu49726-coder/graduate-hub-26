import { ref, computed } from "vue";
import type { Workspace, Row } from "../types/workspace";
import { icons, titles } from "../config/navigation";
export const ws = ref<Workspace>();
export const loading = ref(true),
  demo = ref(false),
  failure = ref(""),
  offline = ref(!navigator.onLine);
export const me = computed(() => ws.value!.me),
  admin = computed(() => me.value?.role === "A"),
  modules = computed(() => ws.value?.modules || []),
  rows = computed(() => ws.value?.rows || []),
  todo = computed(() => rows.value.filter((r) => r.review)),
  mine = computed(() =>
    rows.value.filter((r) => r.submitter === me.value.login && r.steps.length),
  ),
  unread = computed(
    () => ws.value?.messages.filter((m) => !m.seen).length || 0,
  );
export const groups = computed(() => [
  ...new Set(modules.value.map((m) => m.group)),
]);
export const mod = (k: string) => modules.value.find((m) => m.key === k),
  get = (k: string) => rows.value.filter((r) => r.kind === k),
  label = (k: string) => titles[k] || mod(k)?.name || k,
  user = (login: string) =>
    ws.value?.users.find((u) => u.login === login)?.name || login,
  icon = (k: string) =>
    icons[k] || icons[mod(k)?.group || ""] || icons["论文管理"];
export const valid = (r: Row) => ["已生效", "已通过"].includes(r.state);
export const term = computed(
  () =>
    get("semester").find((r) => r.data.状态 === "当前学期")?.data.学期名称 ||
    "",
);
window.addEventListener("offline", () => (offline.value = true));
window.addEventListener("session-expired", () => (ws.value = undefined));
