<script setup lang="ts">
import { computed, ref, watchEffect } from "vue";
import { X } from "lucide-vue-next";
import Modal from "../../components/BaseModal.vue";
import Signature from "../../components/SignatureInput.vue";
import {
  ws,
  me,
  admin,
  user,
  mod,
  modules,
  get,
  term,
  valid,
} from "../../stores/workspace";
import { submitRecords, uploadAttachment } from "../../services/records";
import { run, command } from "../../services/workspaceActions";
import {
  initial,
  selected,
  focusRow,
  formKey,
  popup,
  busy,
  modalError,
} from "../../stores/ui";
import { dateNow } from "../../utils/recordPresentation";
import { type Field, type Data } from "../../types/workspace";
const key = formKey.value,
  m = mod(key)!,
  row = focusRow.value,
  multi = popup.value === "batchEdit",
  d = ref<Data>({}),
  target = ref(""),
  personal = me.value.role === "S",
  st = get("student").find((r) => r.owner === me.value.login)?.data;
const ownerRequired =
  m.manage &&
  !m.fields.some((f) => f.name === "账号") &&
  (!!m.flow || ["tutor", "review", "duplicate"].includes(key));
const fields = computed(() =>
  m.fields.filter(
    (f) =>
      !f.readonly &&
      (!multi || f.name === target.value) &&
      !(
        key === "match" &&
        f.name.includes("志愿") &&
        d.value.模式 !== "按志愿互选"
      ) &&
      !(
        key === "transfer" &&
        f.name === "目标专业" &&
        d.value.异动类型 !== "转专业"
      ) &&
      !(key === "move" && f.name.startsWith("目标") && d.value.类型 !== "调宿"),
  ),
);
const teachers = () =>
  ws.value!.users.filter((u) => u.active && u.role === "T");
const candidate = me.value.role === "C",
  admissionsOnly = new Set([
    "exam",
    "recheck",
    "candidate",
    "interview",
    "result",
    "offer",
    "offerFile",
    "quitOffer",
    "interviewFile",
    "quitInterview",
    "mail",
    "notice",
  ]);
function opts(f: Field): string[][] | undefined {
  const type = f.type;
  if (type.includes("/")) return type.split("/").map((x) => [x, x]);
  if (type === "kind")
    return modules.value.map((x) => [x.key, x.group + " · " + x.name]);
  if (["user", "staff", "teacher"].includes(type))
    return ws
      .value!.users.filter(
        (u) =>
          u.active &&
          (type === "staff"
            ? "APT".includes(u.role)
            : type === "teacher"
              ? u.role === "T"
              : f.name === "接收账号" ||
                u.role === (m.group === "招生管理" ? "C" : "S")),
      )
      .map((x) => [x.login, `${x.name} · ${x.login}`]);
  if (type === "course")
    return get("course")
      .filter((c) => me.value.role !== "T" || c.data.教师 === me.value.login)
      .filter(
        (c) =>
          key !== "evaluation" ||
          get("selection").some(
            (e) => valid(e) && e.data.课程 === c.data.课程代码,
          ),
      )
      .map((x) => [x.data.课程代码, x.data.课程名称 + " · " + x.data.课程代码]);
  if (type === "major")
    return get("major").map((x) => [x.data.专业名称, x.data.专业名称]);
  if (type === "room")
    return get("room")
      .filter((r) => r.data.可排课 === "是")
      .map((x) => [x.data.教室, x.data.教室 + " · " + x.data.容量 + " 人"]);
  if (type === "job")
    return get("job").map((x) => [x.data.岗位名称, x.data.岗位名称]);
  if (type === "award" || type === "honor")
    return get("awardRule")
      .filter((x) => (x.data.类型 === "评优") === (type === "honor"))
      .map((x) => [x.data.名称, x.data.名称]);
}
const criteria = computed(() => {
  if (key === "qualification")
    return get("tutorRule").find((r) => r.data.类别 === d.value.类别)?.data
      .条件;
  if (key === "scholarship" || key === "honor")
    return get("awardRule").find(
      (r) => r.data.名称 === (d.value.奖学金 || d.value.评优项目),
    )?.data.申请条件;
  if (key === "assistant")
    return get("job").find((r) => r.data.岗位名称 === d.value.岗位)?.data
      .岗位要求;
  if (key === "degree") {
    const rule = get("degreeRule").find(
      (r) => r.data.学生类型 === st?.学生类型,
    )?.data;
    return rule
      ? `${rule.学生类型} · 至少 ${rule.最低学分} 学分${rule.需答辩通过 === "是" ? "，需答辩通过" : ""} · ${rule.开始日期} 至 ${rule.结束日期}`
      : "";
  }
});
const hints: Data = {
  流程: "T 为导师，A 为管理员，@账号 为专员，使用 > 连接，例如 T>A",
  可见角色: "留空表示不限，多项用逗号分隔，如 教师,学生",
  可编辑角色: "留空表示不限，如 教师,学生",
  隐藏字段: "用逗号分隔，如 电话,邮箱",
  选项值: "使用 / 分隔，例如 校内/校外",
  编号前缀: "可用 {年} 代表当前年份",
  报考专业: "按已审核通过的招生专业选择",
  不通过类型: "多个原因用逗号分隔",
  学号: key === "student" ? "留空自动编制" : "",
  限定专业: "留空表示不限",
  限定年级: "留空表示不限",
};
const today = dateNow(),
  year = today.slice(0, 4);
const defaults: Data = {
  学期: term.value,
  年度: year,
  申请年度: year,
  毕业年份: year,
  申请日期: today,
  日期: today,
  姓名: me.value.name,
  学号: st?.学号 || "",
  专业: st?.专业 || "",
  论文题目:
    get("thesis").find((r) => r.owner === me.value.login)?.data.论文题目 || "",
  学年: year,
};
if (key === "plan" && personal) {
  const scheme = get("scheme").find(
    (x) => x.data.专业 === st?.专业 && x.data.年级 === st?.年级,
  );
  const courses = get("course").filter(
    (c) =>
      get("selection").some(
        (r) => valid(r) && r.data.课程 === c.data.课程代码,
      ) || scheme?.data.必修课程.split(/[、，,\n]/).includes(c.data.课程名称),
  );
  defaults.计划名称 = scheme?.data.方案名称 || "个人培养计划";
  defaults.课程总表 = courses
    .map(
      (c) => `${c.data.课程性质} · ${c.data.课程名称}（${c.data.学分} 学分）`,
    )
    .join("\n");
  defaults.计划学分 = String(
    courses.reduce((a, c) => a + Number(c.data.学分), 0),
  );
}
if (!multi) {
  for (const f of m.fields) {
    d.value[f.name] =
      row?.data[f.name] ??
      initial.value[f.name] ??
      (((!admin.value || f.name !== "姓名") && defaults[f.name]) || "");
  }
  if (row) d.value._owner = row.owner;
}
watchEffect(() => {
  if (!multi && ["leave", "travel"].includes(key)) {
    const a = d.value.开始日期 || d.value.离校日期,
      b = d.value.结束日期 || d.value.返校日期;
    const n = (Date.parse(b) - Date.parse(a)) / 86400000 + 1;
    d.value.天数 = n > 0 ? String(n) : "";
  }
});
function save() {
  if (candidate && !admissionsOnly.has(key)) return;
  run(
    async () => {
      if (!multi && ownerRequired && !d.value._owner)
        throw Error("请选择所属账号");
      for (const f of fields.value)
        if (f.required && !String(d.value[f.name] ?? "").trim())
          throw Error("请填写" + f.name);
      const payload = { ...d.value };
      if (!multi && m.fields.some((f) => f.name === "账号") && !admin.value)
        payload.账号 =
          me.value.role === "C"
            ? me.value.login
            : payload.账号 || me.value.login;
      if (
        !multi &&
        admin.value &&
        m.fields.some((f) => f.name === "账号") &&
        d.value._owner
      )
        payload.账号 = d.value._owner;
      if (multi && target.value === "账号")
        throw Error("不能通过批量编辑修改记录归属");
      const items = multi
        ? selected.value.map((r) => ({
            ...command(r, "save"),
            data: { ...r.data, [target.value]: d.value[target.value] },
          }))
        : [
            {
              op: "save",
              kind: key,
              id: row?.id,
              version: row?.version || 0,
              data: payload,
            },
          ];
      await submitRecords(items);
    },
    multi ? "已批量保存" : m.manage ? "已保存" : "提交成功",
  );
}
async function upload(e: Event, f: Field) {
  const el = e.target as HTMLInputElement;
  await run(
    async () => {
      for (const file of Array.from(el.files || [])) {
        if (file.size > 12 * 1024 * 1024) throw Error("单个文件不能超过 12 MB");
        d.value[f.name] = [d.value[f.name], (await uploadAttachment(file)).file]
          .filter(Boolean)
          .join(",");
      }
    },
    "",
    false,
  );
  el.value = "";
}
const tags = [
  "姓名",
  "学号",
  "学院",
  "专业",
  "证书编号",
  "核对编号",
  "学校名称",
  "校长姓名",
  "日期",
  "论文题目",
  "报到日期",
  "录取专业",
];
function insert(token: string) {
  d.value.模板正文 = (d.value.模板正文 || "") + `{${token}}`;
}
const smsOptions = computed(() =>
  d.value.渠道 === "短信"
    ? ["联系电话", "手机号"]
    : d.value.渠道 === "邮件"
      ? ["邮箱"]
      : [],
);
async function template(e: Event) {
  const f = (e.target as HTMLInputElement).files?.[0];
  if (f) d.value.模板正文 = await f.text();
}
const inputs: Data = {
  num: "number",
  date: "date",
  "datetime-local": "datetime-local",
  url: "url",
};
</script>
<template>
  <Modal
    :title="
      (multi ? '批量编辑 · ' : row ? '编辑 · ' : m.manage ? '新增 · ' : '') +
      m.name
    "
    :wide="fields.length > 5"
  >
    <p v-if="criteria" role="status">申请条件　{{ criteria }}</p>
    <form
      id="recordForm"
      @submit.prevent="save"
      class="formGrid"
      :class="{ double: fields.length > 5 }"
    >
      <label v-if="multi" class="full"
        >为所选 {{ selected.length }} 条记录修改字段<select
          v-model="target"
          required
        >
          <option value="">请选择字段</option>
          <option
            v-for="f in m.fields.filter(
              (f) =>
                !['auto', 'sign', 'file', 'confirm'].includes(f.type) &&
                f.name !== '账号',
            )"
          >
            {{ f.name }}
          </option>
        </select></label
      >
      <label v-if="ownerRequired && !multi" class="full"
        >所属账号 *<select
          v-model="d._owner"
          required
          :disabled="!!row"
          @change="
            m.fields.some((f) => f.name === '姓名') && (d.姓名 = user(d._owner))
          "
        >
          <option value="">选择申请人或所属人员</option>
          <option
            v-for="u in ws!.users.filter((x) => x.active)"
            :value="u.login"
          >
            {{ u.name }} · {{ u.login }}
          </option>
        </select></label
      >
      <label v-if="key === 'tutor' && admin && !row" class="full"
        >从教师库填入<select
          @change="
            (e) => {
              const val = (e.target as HTMLSelectElement).value;
              d._owner = val;
              d.姓名 = user(val);
              d.学院 =
                teachers().find((x) => x.login === val)?.department || '';
            }
          "
        >
          <option value="">自行录入或选择教师</option>
          <option v-for="u in teachers()" :value="u.login">
            {{ u.name }} · {{ u.department }}
          </option>
        </select></label
      >
      <div
        v-for="f in fields"
        :key="f.name"
        :class="{
          full: ['sign', 'file', 'text', 'template', 'confirm'].includes(
            f.type,
          ),
        }"
      >
        <label :for="'f' + f.name"
          >{{ f.name }}<em v-if="f.required"> *</em></label
        >
        <select
          v-if="opts(f)"
          :id="'f' + f.name"
          v-model="d[f.name]"
          :required="f.required"
          :disabled="!!row && f.name === '账号'"
          @change="f.name === '账号' && '姓名' in d && (d.姓名 = user(d.账号))"
        >
          <option value="">
            {{ opts(f)?.length ? "请选择" : "暂无可选数据，请联系管理员" }}
          </option>
          <option v-for="[v, t] in opts(f)" :value="v">{{ t }}</option>
        </select>
        <template v-else-if="f.type === 'template'"
          ><div class="row">
            <button
              v-for="t in tags"
              type="button"
              draggable="true"
              @dragstart="
                $event.dataTransfer?.setData('text/plain', '{' + t + '}')
              "
              @click="insert(t)"
            >
              {{ t }}
            </button>
          </div>
          <small>点击添加或拖入字段，可导入 UTF-8 文本模板</small
          ><input type="file" accept=".txt" @change="template" /><textarea
            rows="6"
            v-model="d[f.name]"
            :id="'f' + f.name"
            required
          ></textarea>
        </template>
        <textarea
          v-else-if="f.type === 'text'"
          rows="3"
          :id="'f' + f.name"
          :required="f.required"
          v-model="d[f.name]"
        ></textarea>
        <template v-else-if="f.type === 'file'"
          ><input
            type="file"
            :id="'f' + f.name"
            multiple
            @change="upload($event, f)"
            :disabled="busy" /><small>单个文件不超过 12 MB，可多选</small>
          <div class="row" v-for="x in d[f.name]?.split(',').filter(Boolean)">
            {{ x.split(":")[1]
            }}<button
              type="button"
              class="icon"
              aria-label="移除附件"
              @click="
                d[f.name] = d[f.name]
                  .split(',')
                  .filter((a) => a !== x)
                  .join(',')
              "
            >
              <X />
            </button></div
        ></template>
        <Signature v-else-if="f.type === 'sign'" v-model="d[f.name]" />
        <label class="row" v-else-if="f.type === 'confirm'"
          ><input
            type="checkbox"
            :id="'f' + f.name"
            required
            true-value="已确认"
            false-value=""
            v-model="d[f.name]"
          />{{
            key.startsWith("quit")
              ? "我已了解放弃资格的后果，确认自愿放弃。"
              : "我已核对以上信息，确认无误。"
          }}</label
        >
        <input
          v-else
          :id="'f' + f.name"
          :type="inputs[f.type] || 'text'"
          :value="d[f.name]"
          @input="d[f.name] = ($event.target as HTMLInputElement).value"
          :required="f.required"
          :readonly="f.type === 'auto'"
          :min="f.type === 'num' ? 0 : undefined"
          step="any"
          :placeholder="hints[f.name] || '请输入' + f.name"
        />
        <small v-if="hints[f.name]">{{ hints[f.name] }}</small>
      </div>
    </form>
    <template #actions
      ><button @click="popup = ''" :disabled="busy">取消</button
      ><button class="primary" form="recordForm" :disabled="busy">
        {{ m.manage ? "保存" : "确认提交" }}
      </button></template
    ></Modal
  >
</template>
