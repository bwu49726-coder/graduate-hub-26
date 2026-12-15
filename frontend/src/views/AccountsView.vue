<script setup lang="ts">
import { ref, computed } from "vue";
import { Upload, Plus } from "lucide-vue-next";
import { ws, me } from "../stores/workspace";
import { busy, show, formKey } from "../stores/ui";
import { roles } from "../config/navigation";
import { saveAccounts, setAccountActive } from "../services/accountActions";
import { run } from "../services/workspaceActions";
const query = ref(""),
  account = ref({
    login: "",
    name: "",
    role: "S",
    department: "",
    password: "",
  }),
  creating = ref(false);
const users = computed(() =>
  ws.value!.users.filter((u) =>
    [u.login, u.department, u.name, roles[u.role]]
      .join(" ")
      .includes(query.value),
  ),
);
</script>
<template>
  <div class="pageTitle">
    <h1>账号管理</h1>
    <div class="row">
      <button
        @click="
          formKey = 'users';
          show('import');
        "
      >
        <Upload />导入账号</button
      ><button class="primary" @click="creating = !creating">
        <Plus />新增账号
      </button>
    </div>
  </div>
  <section class="panel registry">
    <form
      class="toolbar"
      v-if="creating"
      @submit.prevent="
        run(async () => {
          await saveAccounts([account]);
          creating = false;
          account.password = '';
        }, '已创建账号')
      "
    >
      <label>账号<input v-model="account.login" required /></label
      ><label>姓名<input v-model="account.name" required /></label
      ><label>部门<input v-model="account.department" /></label
      ><label
        >角色<select v-model="account.role">
          <option v-for="(name, key) in roles" :value="key">{{ name }}</option>
        </select></label
      ><label
        >初始密码<input
          type="password"
          required
          minlength="8"
          v-model="account.password"
          autocomplete="new-password" /></label
      ><button class="primary" :disabled="busy">保存</button>
    </form>
    <div class="toolbar">
      <input
        v-model="query"
        type="search"
        placeholder="搜索姓名、角色、部门或账号"
      />
    </div>
    <div class="tableWrap">
      <table>
        <thead>
          <tr>
            <th>账号</th>
            <th>姓名</th>
            <th>角色</th>
            <th>部门</th>
            <th>账号状态</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="u in users">
            <td>{{ u.login }}</td>
            <td>{{ u.name }}</td>
            <td>{{ roles[u.role] }}</td>
            <td>{{ u.department || "—" }}</td>
            <td>{{ u.active ? "已启用" : "已停用" }}</td>
            <td>
              <button
                class="link"
                v-if="me.login !== u.login"
                @click="
                  run(
                    () => setAccountActive(u.login, !u.active),
                    '状态已更新',
                  )
                "
              >
                {{ u.active ? "停用" : "启用" }}
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>
    <div class="empty" v-if="!users.length">未找到匹配账号</div>
  </section>
</template>
