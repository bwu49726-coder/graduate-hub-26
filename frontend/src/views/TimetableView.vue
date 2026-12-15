<script setup lang="ts">
import { ref, computed } from "vue";
import { Printer } from "lucide-vue-next";
import { ws, me, get, user, valid, term } from "../stores/workspace";
import { show } from "../stores/ui";
import { printText } from "../services/documentExports";
const semester = ref(term.value),
  teacher = ref(""),
  room = ref(""),
  week = ["周一", "周二", "周三", "周四", "周五", "周六", "周日"],
  slots = ["1-2", "3-4", "5-6", "7-8", "9-10"];
const courses = computed(() =>
  get("course").filter(
    (r) =>
      (!semester.value || r.data.学期 === semester.value) &&
      (!teacher.value || r.data.教师 === teacher.value) &&
      (!room.value || r.data.教室 === room.value) &&
      (me.value.role === "T"
        ? r.data.教师 === me.value.login
        : me.value.role === "S"
          ? get("selection").some(
              (e) => valid(e) && e.data.课程 === r.data.课程代码,
            )
          : true),
  ),
);
function printCalendar() {
  printText([
    "课程表　" +
      semester.value +
      "\n\n" +
      courses.value
        .map((c) =>
          [
            c.data.星期 || "待排",
            c.data.节次,
            c.data.课程名称,
            c.data.教室,
            user(c.data.教师),
          ].join("　"),
        )
        .join("\n"),
  ]);
}
</script>
<template>
  <div class="pageTitle">
    <h1>我的课表</h1>
    <button @click="printCalendar"><Printer />打印课表</button>
  </div>
  <section class="panel">
    <div class="row">
      <select aria-label="学期" v-model="semester">
        <option value="">全部学期</option>
        <option
          v-for="s in new Set([
            ...get('semester').map((r) => r.data.学期名称),
            ...get('course').map((r) => r.data.学期),
          ])"
        >
          {{ s }}
        </option></select
      ><select v-model="teacher" aria-label="教师">
        <option value="">全部教师</option>
        <option
          v-for="u in ws!.users.filter((u) => u.role === 'T')"
          :value="u.login"
        >
          {{ u.name }}
        </option></select
      ><select v-model="room" aria-label="教室">
        <option value="">全部教室</option>
        <option v-for="r in get('room')">{{ r.data.教室 }}</option>
      </select>
    </div>
    <p>
      {{ courses.length }} 门课程，{{
        courses.filter((c) => !c.data.星期 || !c.data.教室).length
      }}
      门待排课
    </p>
    <div class="tableWrap">
      <table class="calendar">
        <thead>
          <tr>
            <th>节次</th>
            <th v-for="d in week">{{ d }}</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="slot in slots">
            <th>{{ slot }}</th>
            <td v-for="d in week">
              <button
                v-for="c in courses.filter(
                  (r) => r.data.星期 === d && r.data.节次 === slot,
                )"
                @click="show('detail', c)"
              >
                {{ c.data.课程名称
                }}<small>{{ c.data.教室 }} · {{ user(c.data.教师) }}</small>
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
  </section>
</template>
