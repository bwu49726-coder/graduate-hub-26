import { api } from "../api/http";
import { ws, failure, loading, offline } from "../stores/workspace";
import { busy, modalError, popup, selected, say } from "../stores/ui";
import { recordCommand, submitRecords } from "../services/records";
import type { Row } from "../types/workspace";

export async function refresh() {
  failure.value = "";
  try {
    ws.value = await api("workspace");
  } catch (e) {
    if (ws.value || (e as Error).message !== "请登录后继续")
      failure.value = (e as Error).message;
  } finally {
    loading.value = false;
  }
}

export async function run(task: () => Promise<unknown>, done = "", reload = true) {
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

export const command = recordCommand;

export function remove(list: Row[]) {
  const commands = list.map((row) => command(row, "delete"));
  return run(async () => {
    await submitRecords(commands);
    say(`已删除 ${list.length} 条记录`, () =>
      run(
        () =>
          submitRecords(
            commands.map((item) => ({ ...item, op: "restore", version: item.version + 1 })),
          ),
        "已恢复",
      ),
    );
  });
}

export function batch(op: string, rule?: number, ids: number[] = []) {
  return run(async () => {
    const count = await api("batch", { op, rule, ids });
    say(`处理完成，共 ${count} 条${op === "schedule" ? "，请检查漏排课程" : ""}`);
  });
}

window.addEventListener("online", () => {
  offline.value = false;
  refresh();
});
