import { ref } from "vue";
import { mod, label, get, rows, user } from "../stores/workspace";
import { display, dateNow } from "../utils/recordPresentation";
import { show } from "../stores/ui";
import { downloadAttachment } from "../api/http";
import { recordHistory } from "./records";
import { type Row, type Data } from "../types/workspace";
import Papa from "papaparse";
export function download(name: string, blob: Blob) {
  const el = document.createElement("a");
  el.href = URL.createObjectURL(blob);
  el.download = name;
  el.click();
  setTimeout(() => URL.revokeObjectURL(el.href), 30000);
}
export function csv(name: string, items: Data[], fields?: string[]) {
  const headers = fields || [...new Set(items.flatMap((d) => Object.keys(d)))];
  download(
    name + ".csv",
    new Blob(
      [
        "\uFEFF",
        Papa.unparse(
          {
            fields: headers,
            data: items.map((r) => headers.map((h) => r[h] ?? "")),
          },
          { escapeFormulae: true },
        ),
      ],
      { type: "text/csv;charset=utf-8" },
    ),
  );
}
export async function parseFile(file: File) {
  let data: Data[] = [];
  if (file.name.endsWith(".xlsx")) {
    const { Workbook } = await import("exceljs");
    const book = new Workbook();
    await book.xlsx.load(await file.arrayBuffer());
    let keys: string[] = [];
    book.worksheets[0].eachRow((r, i) => {
      if (i === 1) {
        r.eachCell((c, j) => (keys[j - 1] = c.text.trim()));
      } else
        data.push(
          Object.fromEntries(
            keys.map((h, j) => {
              const c = r.getCell(j + 1);
              return [
                h,
                c.value instanceof Date
                  ? c.value.toISOString().slice(0, 10)
                  : c.text.trim(),
              ];
            }),
          ),
        );
    });
  } else {
    const out = Papa.parse<Data>(await file.text(), {
      header: true,
      skipEmptyLines: "greedy",
      transformHeader: (h) => h.trim(),
      transform: (v) => v.trim(),
    });
    if (out.errors.length)
      throw Error(
        `请检查表头或第 ${(out.errors[0].row || 0) + 2} 行的列数与引号`,
      );
    data = out.data;
  }
  if (!data.length || data.length > 1000)
    throw Error("单次可导入 1–1000 行数据，请检查文件或分批上传");
  return data;
}
function readable(r: Row) {
  return Object.fromEntries(
    (mod(r.kind)?.fields || [])
      .filter((f) => r.data[f.name] && f.type !== "snapshot")
      .map((f) => [f.name, display(f, r.data[f.name])]),
  ) as Data;
}
export function sheet(name: string, list: Row[]) {
  if (list.every((r) => r.kind === "snapshot"))
    return csv(
      name,
      list.flatMap((r) => JSON.parse(r.data.数据)),
    );
  csv(
    name,
    list.map((r) => ({
      记录编号: String(r.id),
      业务: label(r.kind),
      所属账号: r.owner,
      办理状态: r.state,
      ...r.data,
      ...Object.fromEntries(
        (mod(r.kind)?.fields || [])
          .filter((f) => ["sign", "file", "snapshot"].includes(f.type))
          .map((f) => [f.name, display(f, r.data[f.name])]),
      ),
      更新时间: r.updated,
    })),
  );
}
export const printList = ref<Row[]>([]);
export function printRows(list: Row[]) {
  printList.value = list;
  show("print");
}
export function templates(r: Row) {
  return get("template").filter(
    (t) =>
      t.data.类别 === (r.kind === "certificate" ? r.data.类别 : label(r.kind)),
  );
}
export function documentText(r: Row, template?: Row) {
  const title =
    r.kind === "certificate"
      ? r.data.类别
      : r.kind === "course"
        ? "教学任务通知单"
        : label(r.kind);
  const d: Data = { ...get("unit")[0]?.data, ...r.data, 日期: dateNow() };
  const format =
    template?.data.模板正文 ||
    (r.kind === "degree" &&
      get("degreeRule").find(
        (x) =>
          x.data.学生类型 ===
          get("student").find((e) => e.owner === r.owner)?.data.学生类型,
      )?.data.申请书模板);
  return (
    title +
    "\n\n" +
    (format
      ? format.replace(/\{([^}]+)\}/g, (_, f) => d[f] || "—")
      : [
          `所属人员：${user(r.owner)}`,
          ...Object.entries(readable(r)).map(([k, v]) => `${k}：${v}`),
          `办理状态：${r.state}`,
          `更新日期：${r.updated}`,
        ].join("\n"))
  );
}
export function printText(texts: string[]) {
  const frame = document.createElement("iframe");
  frame.style.cssText =
    "position:fixed;width:1px;height:1px;bottom:0;right:0;border:0";
  document.body.appendChild(frame);
  const doc = frame.contentDocument!;
  let style = doc.createElement("style");
  style.textContent =
    "article{font:18px/2 serif;break-after:page;white-space:pre-wrap;overflow-wrap:anywhere;padding:35px}article:last-child{break-after:auto}article::first-line{font-size:30px;font-weight:700}";
  doc.head.appendChild(style);
  texts.forEach((t) => {
    const a = doc.createElement("article");
    a.textContent = t;
    doc.body.appendChild(a);
  });
  frame.contentWindow!.print();
  setTimeout(() => frame.remove(), 60000);
}
export async function archive(list: Row[], template?: Row, wordOnly = false) {
  const { default: Zip } = await import("jszip");
  const { Document, Paragraph, Packer, HeadingLevel } = await import("docx");
  const zip = new Zip();
  const seen = new Set<string>();
  let items = list;
  if (!wordOnly)
    items = [
      ...new Set([
        ...list,
        ...rows.value.filter(
          (r) =>
            list.some(
              (l) =>
                ["degree", "certificate", "thesis", "graduate"].includes(
                  l.kind,
                ) && l.owner === r.owner,
            ) &&
            (mod(r.kind)?.group === "论文管理" ||
              ["achievement", "plan", "mark", "degree"].includes(r.kind)),
        ),
      ]),
    ];
  for (const r of items) {
    let name = (
      r.data[template?.data.文件名字段 || ""] ||
      `${user(r.owner)}-${label(r.kind)}`
    )
      .replace(/[\\/:*?"<>|]/g, "_")
      .slice(0, 100);
    if (seen.has(name)) name += "-" + r.id;
    seen.add(name);
    const text = documentText(
      r,
      template && templates(r).some((x) => x.id === template.id)
        ? template
        : undefined,
    );
    let lines = text.split("\n");
    if (!wordOnly) {
      const history = await recordHistory(r.id);
      lines.push(
        ...history.map(
          (e: Data) => `${e.happened} ${user(e.actor)} ${e.action} ${e.note}`,
        ),
      );
    }
    const doc = new Document({
      sections: [
        {
          children: lines.map(
            (text, i) =>
              new Paragraph({
                text,
                heading: i ? undefined : HeadingLevel.TITLE,
                spacing: { after: 160 },
              }),
          ),
        },
      ],
    });
    const file = await Packer.toBlob(doc);
    if (wordOnly && items.length === 1) return download(name + ".docx", file);
    zip.file(name + ".docx", file);
    if (!wordOnly)
      for (const f of mod(r.kind)?.fields || []) {
        const v = r.data[f.name];
        if (!v) continue;
        if (f.type === "sign")
          zip.file(name + "/" + f.name + ".png", v.split(",")[1], {
            base64: true,
          });
        if (f.type === "file")
          for (const ref of v.split(",")) {
            const [id, filename] = ref.split(":");
            const attachment = await downloadAttachment(id, r.id);
            zip.file(name + "/" + id.slice(0, 6) + "-" + filename, attachment);
          }
      }
  }
  download(
    label(list[0].kind) + "-" + dateNow() + ".zip",
    await zip.generateAsync({ type: "blob" }),
  );
}
