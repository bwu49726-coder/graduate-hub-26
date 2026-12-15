package cn.yanzhou.domain.policy;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.port.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class RecordAccess {

  static final Set<String> protectedKinds =
      Set.of(
          "fields",
          "access",
          "route",
          "clearRule",
          "send",
          "snapshot",
          "certRule",
          "degreeRule",
          "template");
  final Map<String, String> instructors = new HashMap<>();
  final CatalogRepository store;
  final Account actor;
  final Map<String, Account> users;
  final List<BusinessRecord> configs;
  final Map<String, BusinessRecord> students = new HashMap<>();

  public RecordAccess(
      RecordRepository records,
      CatalogRepository catalog,
      AccountRepository accounts,
      Account actor) {
    this.store = catalog;
    this.actor = actor;
    for (var course : records.records("course"))
      instructors.put(course.val("课程代码"), course.val("教师"));
    users = accounts.users().stream().collect(Collectors.toMap(Account::login, a -> a));
    configs = records.configurations();
    for (var e : configs) if (e.kind().equals("student")) students.putIfAbsent(e.owner(), e);
  }

  public List<BusinessRecord> config(String k, String target) {
    return configs.stream().filter(e -> e.kind().equals(k) && e.val("业务").equals(target)).toList();
  }

  public String rule(String k, String field) {
    if (actor.admin() || protectedKinds.contains(k)) return "";
    return config("access", k).stream()
        .filter(e -> actor.label().equals(e.val("角色")))
        .map(e -> e.val(field))
        .findFirst()
        .orElse("");
  }

  public static boolean contains(String list, String s) {
    return Arrays.asList(list.split("[,，、\\s]+")).contains(s);
  }

  public boolean manages(String k) {
    return actor.admin() || rule(k, "操作").equals("可维护") && !rule(k, "数据范围").equals("不可见");
  }

  public boolean create(ModuleDefinition m) {
    return manages(m.key())
        || actor.is(m.writers())
            && !rule(m.key(), "操作").equals("只读")
            && !rule(m.key(), "数据范围").equals("不可见");
  }

  public boolean canMaintainAdmissionsCatalog() {
    return actor.admin();
  }

  public boolean assigned(BusinessRecord e) {
    return e.steps().contains("@" + actor.login());
  }

  public boolean advisor(BusinessRecord e) {
    var s = students.get(e.owner());
    return actor.is("T") && s != null && s.val("导师").equals(actor.login());
  }

  public boolean review(BusinessRecord e) {
    if (!e.pending() || e.removed() || e.owner().equals(actor.login()) && !actor.admin())
      return false;
    String step = e.current();
    return (step.equals("@" + actor.login())
            || step.equals("A") && actor.admin()
            || step.equals("T") && advisor(e))
        && !rule(e.kind(), "操作").equals("只读");
  }

  public boolean ownCourse(BusinessRecord e) {
    String code = e.val("课程");
    return actor.is("T") && !code.isBlank() && actor.login().equals(instructors.get(code));
  }

  public String submitter(BusinessRecord e) {
    return e.kind().equals("mark") ? instructors.getOrDefault(e.val("课程"), "") : e.owner();
  }

  public boolean canWithdraw(BusinessRecord e) {
    return e.pending()
        && e.stage() == 0
        && submitter(e).equals(actor.login())
        && create(store.module(e.kind()));
  }

  public boolean see(BusinessRecord e) {
    if (e.kind().equals("evaluation")) return e.owner().equals(actor.login());
    if (actor.admin()) return true;
    var m = store.module(e.kind());
    String scope = rule(e.kind(), "数据范围");
    boolean own = e.owner().equals(actor.login());
    if (scope.equals("不可见")) return false;
    if (e.kind().equals("mark") && !e.valid()) return ownCourse(e) || assigned(e);
    if (e.kind().equals("mark") && actor.is("S")) return own && e.valid();
    if (actor.is("T") && Set.of("mark", "selection", "attendance").contains(e.kind()))
      return ownCourse(e) || advisor(e);
    if (e.kind().equals("certificate") && actor.is("S")) return own && e.val("状态").equals("已发放");
    if (own || assigned(e)) return true;
    if (actor.is("T")
        && Set.of(
                "plan",
                "change",
                "transfer",
                "selection",
                "mark",
                "evaluation",
                "practice",
                "match",
                "warning",
                "proposal",
                "mid",
                "predefense",
                "thesis",
                "duplicate",
                "review",
                "defense",
                "excellent",
                "graduate",
                "delay",
                "degree",
                "achievement",
                "scholarship",
                "honor",
                "assistant",
                "work",
                "hardship",
                "leave",
                "travel",
                "clearance",
                "employer",
                "dorm",
                "move",
                "qualification")
            .contains(e.kind())) return advisor(e);
    if (e.kind().equals("recheck")
        || e.kind().equals("exam")
        || e.kind().equals("interviewFile")
        || e.kind().equals("interview")
        || e.kind().equals("result")
        || e.kind().equals("offer")
        || e.kind().equals("offerFile")
        || e.kind().equals("quitOffer")
        || e.kind().equals("quitInterview")) if (actor.is("C")) return own;
    if (e.kind().equals("send"))
      return e.val("渠道").equals("站内信") && e.val("接收账号").equals(actor.login());
    if (own || assigned(e)) return true;
    if (scope.equals("仅本人")) return false;
    if (scope.equals("全部")) return true;
    if (scope.equals("本部门"))
      return !actor.department().isBlank()
          && actor
              .department()
              .equals(
                  e.data().getOrDefault("学院", users.getOrDefault(e.owner(), actor).department()));
    if (e.kind().equals("clearance")) return false;
    if (e.kind().equals("review")
        || e.kind().equals("duplicate")
        || e.kind().equals("warning")
        || e.kind().equals("archive")) return advisor(e);
    if (actor.is("T") && e.steps().contains("T") && advisor(e)) return true;
    if (e.kind().equals("student") && actor.is("T"))
      return advisor(e) || actor.department().equals(e.val("学院"));
    return actor.is(m.shared()) && e.valid();
  }

  public boolean edit(BusinessRecord e) {
    return !e.kind().equals("snapshot")
        && !e.kind().equals("evaluation")
        && (manages(e.kind())
            || submitter(e).equals(actor.login())
                && create(store.module(e.kind()))
                && (e.state().equals("已退回")
                    || e.state().equals("已撤回")
                    || e.kind().equals("tutor")));
  }

  public boolean hidden(String k, String field, boolean input) {
    if (actor.admin()) return false;
    if (input && actor.is("C") && k.equals("recheck") && field.equals("复核后成绩")) return true;
    if (contains(rule(k, "隐藏字段"), field)) return true;
    for (var f : config("fields", k))
      if (f.val("字段名").equals(field))
        for (String x : input ? List.of("可见角色", "可编辑角色") : List.of("可见角色"))
          if (!f.val(x).isEmpty() && !contains(f.val(x), actor.label())) return true;
    return false;
  }

  public List<FieldDefinition> fields(ModuleDefinition m) {
    var list = new ArrayList<>(m.fields());
    for (BusinessRecord f : config("fields", m.key())) {
      String type =
          switch (f.val("类型")) {
            case "多行文本" -> "text";
            case "数字" -> "num";
            case "日期" -> "date";
            case "附件" -> "file";
            case "签名" -> "sign";
            case "选项" -> f.val("选项值");
            default -> "textline";
          };
      list.add(new FieldDefinition(f.val("字段名"), type, f.val("必填").equals("是")));
    }
    return list;
  }

  public Map<String, String> visible(BusinessRecord e) {
    var d = new LinkedHashMap<>(e.data());
    var allowed =
        fields(store.module(e.kind())).stream()
            .map(FieldDefinition::name)
            .collect(Collectors.toSet());
    d.keySet().removeIf(k -> !allowed.contains(k) || hidden(e.kind(), k, false));
    return d;
  }

  public boolean available(ModuleDefinition m) {
    return !rule(m.key(), "数据范围").equals("不可见")
        && (actor.admin()
            || create(m)
            || actor.is(m.shared())
            || Set.of("全部", "本部门", "仅本人").contains(rule(m.key(), "数据范围"))
            || m.flow().contains(actor.role())
            || m.group().equals("招生管理") && actor.is("C")
            || actor.is("S")
                && m.fields().stream().anyMatch(f -> f.type().equals("user"))
                && !m.group().equals("招生管理")
                && !m.key().equals("send"));
  }

  public Account actor() {
    return actor;
  }

  public Map<String, Account> users() {
    return Collections.unmodifiableMap(users);
  }

  public Map<String, BusinessRecord> students() {
    return Collections.unmodifiableMap(students);
  }
}
