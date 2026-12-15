import { api } from "../api/http";
import { ws, demo, failure, loading, offline } from "../stores/workspace";
import { busy, modalError, popup, selected, say } from "../stores/ui";
import type { Row } from "../types/workspace";
export async function refresh() {
  failure.value = "";
  try {
    ws.value = await api("workspace");
    demo.value = !!ws.value?.demo;
  } catch (e) {
    if (ws.value || (e as Error).message !== "请登录后继续")
      failure.value = (e as Error).message;
  } finally {
    loading.value = false;
  }
}
export async function run(
  task: () => Promise<unknown>,
  done = "",
  reload = true,
) {
  if (busy.value) return;
  busy.value = true;
  modalError.value = "";
  try {
    await task();
    if (reload) {
      popup.value = "";
      selected.value = [];
      await refresh();
    }
    if (done) say(done);
  } catch (e) {
    if (popup.value) modalError.value = (e as Error).message;
    else say((e as Error).message);
  } finally {
    busy.value = false;
  }
}
export const command = (r: Row, op: string, note = "") => ({
  id: r.id,
  kind: r.kind,
  version: r.version,
  op,
  note,
});
export function remove(list: Row[]) {
  const cmds = list.map((r) => command(r, "delete"));
  return run(async () => {
    await api("records", cmds);
    say(`已删除 ${list.length} 条记录`, () =>
      run(
        () =>
          api(
            "records",
            cmds.map((c) => ({ ...c, op: "restore", version: c.version + 1 })),
          ),
        "已恢复",
      ),
    );
  });
}
export function batch(op: string, rule?: number, ids: number[] = []) {
  return run(async () => {
    const n = await api("batch", { op, rule, ids });
    say(`处理完成，共 ${n} 条${op === "schedule" ? "，请检查漏排课程" : ""}`);
  });
}
window.addEventListener("online", () => {
  offline.value = false;
  refresh();
});
