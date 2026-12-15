import { ws, user, label, get } from "../stores/workspace";
import type { Field, Row } from "../types/workspace";
export function stageName(r: Row, i = r.stage) {
  let x = r.steps[i];
  return !x
    ? r.state
    : x === "A"
      ? "管理端审核"
      : x === "T"
        ? "导师审核"
        : ((r.kind === "clearance" && ws.value?.clearance[i]) ||
            user(x.slice(1))) + "审核";
}
export function display(f: Field, v: string) {
  if (!v) return "—";
  if (f.type === "kind") return label(v);
  if (["teacher", "user", "staff"].includes(f.type)) return user(v);
  if (f.type === "course")
    return get("course").find((r) => r.data.课程代码 === v)?.data.课程名称 || v;
  if (f.type === "sign") return "已签名";
  if (f.type === "file")
    return v
      .split(",")
      .map((x) => x.split(":")[1])
      .join("、");
  if (f.type === "snapshot") return `${JSON.parse(v).length} 人`;
  return v;
}
export const dateNow = () =>
  new Intl.DateTimeFormat("sv-SE", { timeZone: "Asia/Shanghai" }).format(
    new Date(),
  );
export function matches(r: Row, q: string) {
  return (
    !q ||
    [
      r.owner,
      user(r.owner),
      label(r.kind),
      ...Object.values(r.data).filter((v) => v.length < 10000),
    ]
      .join(" ")
      .toLowerCase()
      .includes(q.trim().toLowerCase())
  );
}
