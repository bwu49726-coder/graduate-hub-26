<script setup lang="ts">
import { ref, onMounted, computed } from "vue";
import { Check, Printer, Download, Send } from "lucide-vue-next";
import Modal from "../../components/BaseModal.vue";
import {
  focusRow as row,
  show,
  edit,
  busy,
  selected,
  modalError,
} from "../../stores/ui";
import { deliverRecord, recordHistory, submitRecords } from "../../services/records";
import { run, command } from "../../services/workspaceActions";
import {
  mod,
  label,
  user,
  valid,
  me,
  rows,
  ws,
  admin,
  get,
} from "../../stores/workspace";
import { stageName, display } from "../../utils/recordPresentation";
import { go } from "../../router/navigation";
import { type Data } from "../../types/workspace";
import { sheet, printRows, archive } from "../../services/documentExports";
const r = row.value,
  items = r ? [r] : selected.value,
  history = ref<Data[]>([]),
  note = ref(""),
  confirm = ref(""),
  loading = ref(false);
async function load() {
  if (!r) return;
  loading.value = true;
  try {
    history.value = await recordHistory(r.id);
  } catch (e) {
    modalError.value = (e as Error).message;
  } finally {
    loading.value = false;
  }
}
onMounted(load);
function decision(op: string) {
  if (op === "reject" && !note.value.trim()) {
    modalError.value = "请填写退回原因";
    return;
  }
  if (confirm.value !== op && op !== "withdraw") {
    confirm.value = op;
    return;
  }
  run(
    () =>
      submitRecords(items.map((x) => command(x, op, note.value))),
    op === "approve"
      ? "审核已通过"
      : op === "reject"
        ? "已退回修改"
        : "已撤回申请",
  );
}
const related = computed(() =>
  !r
    ? []
    : rows.value.filter(
        (x) =>
          x.id !== r.id &&
          x.owner === r.owner &&
          [
            "student",
            "scheme",
            "plan",
            "mark",
            "exam",
            "candidate",
            "thesis",
            "review",
            "defense",
            "achievement",
            "graduate",
            "degree",
            "proposal",
            "mid",
          ].includes(x.kind) &&
          !["admin"].includes(x.owner),
      ),
);
const errors = computed(
  () => r?.reasons?.split(/[,，、]/).filter(Boolean) || [],
);
const endRef = ref<HTMLElement>();
function jumpError(reason: string) {
  note.value = reason;
  modalError.value = "";
  endRef.value?.scrollIntoView({ behavior: "smooth", block: "nearest" });
}
</script>
<template>
  <Modal :title="r ? label(r.kind) : `批量审核 · ${items.length} 条`" wide
    ><template v-if="r">
      <div class="row">
        <span class="badge" :data-state="r.state">{{ r.state }}</span><span>{{
          user(r.owner)
        }}</span
        ><small
          ><template v-if="r.submitter !== r.owner"
            >提交人 {{ user(r.submitter) }} · </template
          >更新于 {{ r.updated }}</small
        >
      </div>
      <dl class="detailGrid">
        <template v-for="f in mod(r.kind)?.fields" :key="f.name"
          ><template v-if="r.data[f.name]"
            ><dt>{{ f.name }}</dt>
            <dd>
              <img
                class="sign"
                v-if="f.type === 'sign'"
                :src="r.data[f.name]"
                alt="手写签名"
              /><template v-else-if="f.type === 'file'"
                ><a
                  v-for="x in r.data[f.name].split(',')"
                  :href="`/api/files/${x.split(':')[0]}/${r.id}`"
                  download
                  >{{ x.split(":")[1] }} ↓　</a
                ></template
              ><a
                v-else-if="f.type === 'url' && /^https?:/.test(r.data[f.name])"
                :href="r.data[f.name]"
                target="_blank"
                rel="noopener noreferrer"
                >{{ r.data[f.name] }} ↗</a
              ><template v-else>{{ display(f, r.data[f.name]) }}</template>
            </dd></template
          ></template
        >
      </dl>
      <div class="row">
        <button
          v-if="r.kind === 'major' && mod('student')"
          @click="go('student', r.data.专业名称)"
        >
          查看专业学生</button
        ><button
          v-if="
            r.kind === 'course' && me.role === 'S' && mod('selection')?.create
          "
          @click="edit('selection', undefined, { 课程: r.data.课程代码 })"
        >
          提交选课</button
        ><button v-if="r.kind === 'snapshot'" @click="sheet('高基报表', [r])">
          导出快照</button
        ><button @click="printRows([r])"><Printer />打印与 Word</button
        ><button
          @click="run(() => archive([r!]), '归档完成', false)"
          :disabled="busy"
        >
          <Download />下载材料</button
        ><button
          v-if="admin && valid(r) && ws?.gateway"
          @click="run(() => deliverRecord(r!.id), '网关已接收')"
        >
          <Send />提交至网关
        </button>
      </div>
      <p
        v-if="r.kind === 'send' && r.data.渠道 !== '站内信' && !ws?.gateway"
        class="error"
      >
        网关未配置，尚未发送。
      </p>
      <div class="row steps" v-if="r.steps.length">
        <span v-for="(_, i) in r.steps" :class="{ accent: i === r.stage }"
          >{{ i < r.stage ? "✓" : i + 1 }} {{ stageName(r, i) }}
          {{ i === r.stage && r.state === "待审核" ? "· 当前" : "" }}</span
        >
      </div>
      <details v-if="related.length">
        <summary>相关材料与培养记录（{{ related.length }}）</summary>
        <button class="link" v-for="x in related" @click="show('detail', x)">
          {{ label(x.kind) }} ·
          {{ Object.values(x.data).find((v) => v.length < 40) }} · {{ x.state }}
        </button>
      </details>
      <details :open="!!r.steps.length">
        <summary>操作历史</summary>
        <p v-if="loading">正在加载…</p>
        <p v-for="x in history">
          <small>{{ x.happened }}</small>　{{ user(x.actor) }} ·
          {{ x.action }}　{{ x.note }}
        </p>
      </details></template
    >
    <ul v-else>
      <li v-for="item in items">
        {{ user(item.owner) }} · {{ label(item.kind) }} · {{ stageName(item) }}
      </li>
    </ul>
    <template v-if="items.every((x) => x.review)"
      ><span ref="endRef"></span
      ><label
        >审核意见（退回时必填）<textarea
          v-model="note"
          rows="3"
          aria-describedby="review-help"
          placeholder="填写意见，申请人可见"
        ></textarea
        ><small id="review-help"
          >请选择快捷退回原因，或输入说明，便于申请人修改。</small
        ></label
      ><button type="button" v-for="x in errors" @click="jumpError(x)">
        {{ x }}
      </button>
      <p v-if="confirm">
        确认{{ confirm === "approve" ? "通过" : "退回" }}以上
        {{ items.length }} 条申请？此决定将记录在审核历史中。
      </p></template
    >
    <template #actions
      ><button v-if="r?.edit" @click="edit(r.kind, r)">
        {{ r.state === "已退回" ? "修改并重提" : "编辑" }}</button
      ><button
        v-if="r?.withdraw"
        :disabled="busy"
        @click="decision('withdraw')"
      >
        撤回申请</button
      ><template v-if="items.every((x) => x.review)"
        ><button class="danger" :disabled="busy" @click="decision('reject')">
          {{ confirm === "reject" ? "确认退回" : "退回修改" }}</button
        ><button class="primary" :disabled="busy" @click="decision('approve')">
          <Check />{{ confirm === "approve" ? "确认通过" : "审核通过" }}
        </button></template
      ><button v-else @click="show('')">关闭</button></template
    ></Modal
  >
</template>
