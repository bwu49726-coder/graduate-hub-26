<script setup lang="ts">
import { computed, ref } from "vue";
import { Upload, Download, Printer } from "lucide-vue-next";
import Modal from "../../components/BaseModal.vue";
import {
  popup,
  formKey,
  selected,
  edit,
  show,
  busy,
  modalError,
} from "../../stores/ui";
import {
  me,
  admin,
  modules,
  mod,
  get,
  label,
  ws,
} from "../../stores/workspace";
import { saveAccounts } from "../../services/accountActions";
import { submitRecords } from "../../services/records";
import { run, batch } from "../../services/workspaceActions";
import { go } from "../../router/navigation";
import { type Data } from "../../types/workspace";
import {
  csv,
  parseFile,
  printList,
  documentText,
  templates,
  printText,
  archive,
} from "../../services/documentExports";
const k = formKey.value,
  m = mod(k),
  preview = ref<Data[]>([]),
  rule = ref(0),
  filter = ref(""),
  count = ref(1),
  print = printList.value,
  template = ref(0);
const grouping = computed(() =>
  modules.value.filter((x) => x.name.includes(filter.value)),
);
const headers =
  k === "users"
    ? ["login", "name", "role", "department", "password"]
    : [
        ...(m?.manage &&
        (m.flow || k === "tutor") &&
        !m.fields.some((f) => f.name === "账号")
          ? ["所属账号"]
          : []),
        ...(m?.fields || [])
          .filter((f) => !f.readonly && f.type !== "auto")
          .map((f) => f.name),
      ];
async function pick(e: Event) {
  const f = (e.target as HTMLInputElement).files?.[0];
  preview.value = [];
  if (f)
    await run(
      async () => {
        if (f.size > 12 * 1024 * 1024) throw Error("文件不能超过 12 MB");
        const data = await parseFile(f);
        const unknown = Object.keys(data[0]).filter(
          (h) => !headers.includes(h),
        );
        if (unknown.length)
          throw Error("无法识别列 " + unknown.join("、") + "，请使用导入模板");
        const blank = data.flatMap((row, i) =>
          headers
            .filter(
              (h) =>
                m?.fields.find((x) => x.name === h)?.required &&
                !String(row[h] || "").trim(),
            )
            .map((h) => `第 ${i + 2} 行缺少必填项“${h}”`),
        );
        if (blank.length)
          throw Error(
            blank.slice(0, 3).join("；") + (blank.length > 3 ? "；…" : ""),
          );
        if (k === "users") {
          const malformed = data.findIndex(
            (x) =>
              !x.login ||
              !x.name ||
              !x.role ||
              !x.password ||
              x.password.length < 8,
          );
          if (malformed >= 0)
            throw Error(
              `第 ${malformed + 2} 行账号、姓名、角色及 8 位初始密码均为必填`,
            );
        }
        preview.value = data;
      },
      "",
      false,
    );
}
function apply() {
  run(async () => {
    if (k === "users") await saveAccounts(preview.value);
    else {
      const records = preview.value.map((d) => ({
        op: "save",
        kind: k,
        version: 0,
        data: {
          ...d,
          ...(m?.fields.some((f) => f.name === "账号")
            ? { 账号: d.账号 || d.所属账号 || me.value.login }
            : {}),
          _owner: d.所属账号 || me.value.login,
        },
      }));
      await submitRecords(records);
    }
  }, `已导入 ${preview.value.length} 条`);
}
const title: Data = {
  catalog: "全部功能",
  import: "批量导入 · " + label(k),
  certificate: "同步名单与编号",
  print: "打印与下载",
};
const picked = computed(() =>
  get("template").find((t) => t.id === template.value),
);
const texts = computed(() =>
  print.map((r) =>
    documentText(
      r,
      templates(r).some((t) => t.id === template.value)
        ? picked.value
        : undefined,
    ),
  ),
);
</script>
<template>
  <Modal :title="title[popup]" wide>
    <template v-if="popup === 'catalog'"
      ><input
        type="search"
        v-model="filter"
        placeholder="搜索功能名称"
        autofocus
      />
      <section
        v-for="g in new Set(grouping.map((m) => m.group))"
        class="catalog"
      >
        <h3>{{ g }}</h3>
        <div class="row">
          <button
            v-for="x in grouping.filter((m) => m.group === g)"
            @click="go(x.key)"
          >
            {{ x.name }}
          </button>
        </div>
      </section>
      <p v-if="!grouping.length">没有可用的功能，请更换关键词。</p></template
    >
    <template v-if="popup === 'import'"
      ><button @click="csv(label(k) + '导入模板', [], headers)">
        <Download />下载 CSV 模板
      </button>
      <p>
        请保留表头，使用 UTF-8 CSV 或 Excel 首个工作表，每批最多 1000
        行。账号、课程请填写登录名和课程代码。任一行失败，整批回滚。
      </p>
      <p v-if="k === 'users'">
        角色代码为 A 管理员、P 专员、T 教师、S 学生、C 考生。密码至少 8 位。
      </p>
      <p v-if="m">
        必填列　{{
          m.fields
            .filter((f) => f.required)
            .map((f) => f.name)
            .join("、")
        }}
      </p>
      <input type="file" accept=".csv,.tsv,.xlsx" @change="pick" /><template
        v-if="preview.length"
        ><p>
          共 {{ preview.length }} 条，预览前
          {{ Math.min(5, preview.length) }} 条
        </p>
        <div class="tableWrap">
          <table>
            <thead>
              <tr>
                <th v-for="h in headers">{{ h }}</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="r in preview.slice(0, 5)">
                <td v-for="h in headers">
                  {{ h === "password" ? "••••••" : r[h] }}
                </td>
              </tr>
            </tbody>
          </table>
        </div></template
      ></template
    >
    <template v-if="popup === 'certificate'"
      ><label
        >编号规则<select v-model.number="rule">
          <option :value="0">请选择规则</option>
          <option v-for="r in get('certRule')" :value="r.id">
            {{ r.data.规则名称 }} · {{ r.data.类别 }} · {{ r.data.批次 }}
          </option>
        </select></label
      >
      <p>
        按规则同步本年度名单，编制编号时仅处理本批次中尚未编号的{{
          selected.length ? "选中记录" : "全部记录"
        }}。
      </p>
      <button @click="go('certRule')">管理编号规则</button></template
    >
    <template v-if="popup === 'print'"
      ><div class="row">
        <label
          >打印模板<select v-model.number="template">
            <option :value="0">默认版式</option>
            <option v-for="t in templates(print[0])" :value="t.id">
              {{ t.data.模板名称 }}
            </option>
          </select></label
        ><label
          >循环打印份数<input
            type="number"
            min="1"
            max="30"
            v-model.number="count"
            aria-describedby="print-help" /></label
        ><small id="print-help">每份文档将重复打印指定次数。</small>
      </div>
      <p>共 {{ print.length }} 份文档 · 预览第一份。打印时可选择另存为 PDF。</p>
      <pre>{{ texts[0] }}</pre>
    </template>
    <template #actions
      ><button
        v-if="popup === 'import'"
        class="primary"
        :disabled="busy || !preview.length"
        @click="apply"
      >
        <Upload />确认导入 {{ preview.length }} 条</button
      ><template v-if="popup === 'certificate'"
        ><button :disabled="!rule || busy" @click="batch('sync', rule)">
          同步名单</button
        ><button
          class="primary"
          :disabled="!rule || busy"
          @click="
            batch(
              'number',
              rule,
              selected.map((x) => x.id),
            )
          "
        >
          编制编号
        </button></template
      ><template v-if="popup === 'print'"
        ><button
          :disabled="busy"
          @click="run(() => archive(print, picked, true), '已生成 Word')"
        >
          <Download />下载 Word</button
        ><button
          class="primary"
          :disabled="!Number.isInteger(count) || count < 1 || count > 30"
          @click="printText(Array.from({ length: count }, () => texts).flat())"
        >
          <Printer />打印 / PDF
        </button></template
      ></template
    ></Modal
  >
</template>
