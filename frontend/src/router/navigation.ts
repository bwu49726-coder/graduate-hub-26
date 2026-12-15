import { computed, nextTick } from "vue";
import { me, admin, mod, label } from "../stores/workspace";
import { page, popup, menu, filterText, selected } from "../stores/ui";
export const current = computed(() => mod(page.value));
export const nav = computed(() => [
  "home",
  ...("ATP".includes(me.value.role) ? ["todo"] : []),
  ...("STC".includes(me.value.role) ? ["mine"] : []),
  ...("STA".includes(me.value.role) ? ["timetable"] : []),
  ...("AT".includes(me.value.role) ? ["stats"] : []),
  ...(admin.value ? ["users"] : []),
  "messages",
]);
const scroll: Record<string, number> = {};
export function go(k: string, q = "") {
  scroll[page.value] = window.scrollY;
  popup.value = "";
  menu.value = false;
  filterText.value = q;
  selected.value = [];
  page.value = k;
  if (location.hash !== "#" + k) location.hash = k;
  document.title = label(k) + " · 研舟";
  nextTick(() => window.scrollTo(0, q ? 0 : scroll[k] || 0));
}
window.addEventListener("hashchange", () => {
  const k = location.hash.slice(1) || "home";
  if (page.value !== k) go(k);
});
