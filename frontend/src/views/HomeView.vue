<script setup lang="ts">
import { computed, ref } from "vue";
import {
  ArrowUpRight,
  CalendarDays,
  ChevronRight,
  Inbox,
  GraduationCap,
  BookOpen,
  UsersRound,
  CalendarCheck,
  ScrollText,
  Bell,
  ClipboardCheck,
  ArrowRight,
  CheckCheck,
  Settings2,
} from "lucide-vue-next";
import {
  ws,
  me,
  get,
  todo,
  mine,
  unread,
  mod,
  label,
  icon,
  term,
  user,
  valid,
  modules,
} from "../stores/workspace";
import { roles } from "../config/navigation";
import { go, nav } from "../router/navigation";
import { show } from "../stores/ui";
const now = new Date(),
  hour = now.getHours(),
  greeting =
    hour < 6
      ? "凌晨好"
      : hour < 12
        ? "上午好"
        : hour < 14
          ? "中午好"
          : hour < 18
            ? "下午好"
            : "晚上好";
const who = me.value.role,
  reviewer = "ATP".includes(who),
  tab = ref("全部");
const list = computed(() => (reviewer ? todo.value : mine.value));
const tabs = computed(() => [
  "全部",
  ...new Set(list.value.map((r) => mod(r.kind)!.group)),
]);
const shown = computed(() =>
  list.value.filter(
    (r) => tab.value === "全部" || mod(r.kind)?.group === tab.value,
  ),
);
const cards = computed<[string, string, number | string, typeof Inbox][]>(
  () => {
    const first: [string, string, number, typeof Inbox] = reviewer
      ? ["todo", "待我审核", todo.value.length, Inbox]
      : [
          "mine",
          "进行中申请",
          mine.value.filter((r) => r.state === "待审核").length,
          ClipboardCheck,
        ];
    const last: [string, string, number, typeof Inbox] = [
      "messages",
      "未读消息",
      unread.value,
      Bell,
    ];
    if (who === "A" || who === "T")
      return [
        first,
        [
          "student",
          who === "A" ? "在读研究生" : "指导学生",
          get("student").filter(
            (r) =>
              r.data.状态 === "在读" &&
              (who === "A" || r.data.导师 === me.value.login),
          ).length,
          GraduationCap,
        ],
        [
          "course",
          who === "T" ? "我的授课" : "开设课程",
          get("course").filter(
            (r) => who === "A" || r.data.教师 === me.value.login,
          ).length,
          BookOpen,
        ],
        who === "A"
          ? ["tutor", "在册导师", get("tutor").length, UsersRound]
          : last,
      ];
    if (who === "S")
      return [
        first,
        [
          "timetable",
          "已选课程",
          get("selection").filter(valid).length,
          CalendarCheck,
        ],
        [
          "mark",
          "已修学分",
          get("mark")
            .filter((r) => valid(r) && Number(r.data.成绩) >= 60)
            .reduce(
              (a, r) =>
                a +
                Number(
                  get("course").find((c) => c.data.课程代码 === r.data.课程)
                    ?.data.学分 || 0,
                ),
              0,
            ),
          GraduationCap,
        ],
        last,
      ];
    if (who === "C")
      return [
        first,
        ["exam", "初试总分", get("exam")[0]?.data.总分 || "未发布", ScrollText],
        [
          "result",
          "复试结果",
          get("result")[0]?.data.结果 || "未发布",
          GraduationCap,
        ],
        last,
      ];
    return [first, last];
  },
);
const shortcuts: Record<string, string[]> = {
  A: ["student", "course", "candidate", "degree", "post", "stats"],
  S: ["course", "timetable", "mark", "plan", "leave", "scholarship"],
  T: ["timetable", "student", "mark", "adjust", "scheme", "tutor"],
  C: ["guide", "exam", "recheck", "interviewFile", "result", "offerFile"],
  P: ["todo", "messages"],
};
const quick = computed(() =>
  shortcuts[who].filter((k) => mod(k) || nav.value.includes(k)),
);
</script>
<template>
  <div class="hero">
    <div>
      <h1>{{ greeting }}，{{ me.name }}</h1>
      <p>
        <CalendarDays />{{
          now.toLocaleDateString("zh-CN", {
            month: "long",
            day: "numeric",
            weekday: "long",
          })
        }}<span v-if="term">{{ term }}</span>
      </p>
    </div>
  </div>
  <div class="metrics">
    <button
      v-for="([k, t, n, ic], i) in cards.filter(
        (c) => mod(c[0]) || nav.includes(c[0]),
      )"
      :key="k"
      class="panel"
      @click="go(k)"
    >
      <span class="tile" :class="'t' + i"><component :is="ic" /></span
      ><span
        >{{ t }}<strong>{{ n }}</strong></span
      ><ArrowUpRight />
    </button>
  </div>
  <div class="boards">
    <section class="panel tasks">
      <div class="heading">
        <h2>
          {{ reviewer ? "待办事项" : "我的申请" }} <b>{{ list.length }}</b>
        </h2>
        <button class="link" @click="go(reviewer ? 'todo' : 'mine')">
          查看全部<ChevronRight />
        </button>
      </div>
      <div class="tabs" v-if="tabs.length > 1">
        <button
          v-for="t in tabs"
          :key="t"
          :class="{ chosen: tab === t }"
          @click="tab = t"
        >
          {{ t }}
        </button>
      </div>
      <div v-if="!shown.length" class="empty">
        <CheckCheck />{{ reviewer ? "当前待办已处理完毕" : "还没有提交申请"
        }}<button v-if="!reviewer" @click="show('catalog')">浏览业务</button>
      </div>
      <button
        class="task"
        v-for="r in shown.slice(0, 7)"
        :key="r.id"
        @click="show('detail', r)"
      >
        <span
          class="tile"
          :class="
            't' +
            (([
              '培养管理',
              '学籍管理',
              '研工管理',
              '招生管理',
              '论文管理',
              '毕业与学位',
            ].indexOf(mod(r.kind)!.group) +
              1) %
              6)
          "
          ><component :is="icon(r.kind)" /></span
        ><span class="grow"
          >{{ label(r.kind)
          }}<small
            >{{ reviewer ? user(r.owner) + "　·　" : ""
            }}{{ mod(r.kind)?.group }}</small
          ></span
        ><time>{{ r.updated.slice(5, 16) }}</time
        ><span class="badge" :data-state="r.state">{{ r.state }}</span
        ><ChevronRight />
      </button>
    </section>
    <div class="rightCol">
      <section class="panel">
        <div class="heading">
          <h2>快捷入口</h2>
          <button class="link" @click="show('catalog')">
            全部功能<ChevronRight />
          </button>
        </div>
        <div class="quick">
          <button v-for="(k, i) in quick" :key="k" @click="go(k)">
            <span class="tile" :class="'t' + i"
              ><component :is="icon(k)" /></span
            >{{ k === "course" && who === "S" ? "在线选课" : label(k) }}
          </button>
        </div>
        <div class="row" v-if="get('link').length">
          <a
            v-for="r in get('link')"
            :href="r.data.链接"
            target="_blank"
            rel="noopener noreferrer"
            >{{ r.data.名称 }} ↗</a
          >
        </div>
      </section>
      <section v-if="mod('post')" class="panel">
        <div class="heading">
          <h2>通知公告</h2>
          <button class="link" @click="go('post')">更多<ChevronRight /></button>
        </div>
        <button
          class="post"
          v-for="r in get('post').slice(0, 4)"
          :key="r.id"
          @click="show('detail', r)"
        >
          <span>{{ r.data.标题 }}</span><time>{{
            r.created.slice(5, 10)
          }}</time>
        </button>
        <p v-if="!get('post').length" class="empty">暂无公告</p>
      </section>
    </div>
  </div>
</template>
