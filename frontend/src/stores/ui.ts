import { ref, shallowRef } from "vue";
import type { Row, Data } from "../types/workspace";
export const busy = ref(false);
export const page = ref(location.hash.slice(1) || "home"),
  menu = ref(false),
  popup = ref(""),
  focusRow = ref<Row>(),
  formKey = ref(""),
  initial = ref<Data>({}),
  selected = ref<Row[]>([]),
  search = ref(""),
  modalError = ref(""),
  filterText = ref(""),
  toast = ref(""),
  undo = shallowRef<() => void>();
let timer = 0;
export function say(text: string, fn?: () => void) {
  toast.value = text;
  undo.value = fn;
  clearTimeout(timer);
  timer = window.setTimeout(
    () => {
      toast.value = "";
      undo.value = undefined;
    },
    fn ? 9500 : 3600,
  );
}
export function show(name: string, r?: Row) {
  modalError.value = "";
  focusRow.value = r;
  popup.value = name;
}
export function edit(k: string, r?: Row, d: Data = {}) {
  formKey.value = k;
  initial.value = d;
  show("form", r);
}
window.addEventListener("session-expired", () => (popup.value = ""));
