package cn.yanzhou.domain.service;

import static cn.yanzhou.domain.policy.Checks.*;
import static cn.yanzhou.domain.policy.RecordValues.*;

import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.RecordAccess;
import cn.yanzhou.domain.port.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;

public class WorkflowService {
  private final RecordOperations records;
  private final RecordReferences references;
  private final AccountDirectory accounts;
  private final AuditRepository audit;
  private final NotificationRepository notifications;
  private final FormValidationPolicy formValidation;
  private final RecordBusinessPolicy businessRules;
  private final ApprovalRoutingPolicy routing;
  private final ApprovalEffects effects;

  public WorkflowService(
      RecordOperations records,
      RecordReferences references,
      AccountDirectory accounts,
      AuditRepository audit,
      NotificationRepository notifications,
      FormValidationPolicy formValidation,
      RecordBusinessPolicy businessRules,
      ApprovalRoutingPolicy routing,
      ApprovalEffects effects) {
    this.records = records;
    this.references = references;
    this.accounts = accounts;
    this.audit = audit;
    this.notifications = notifications;
    this.formValidation = formValidation;
    this.businessRules = businessRules;
    this.routing = routing;
    this.effects = effects;
  }

  void remind(BusinessRecord record) {
    if (!record.pending()) return;
    String step = record.current();
    String title = records.module(record.kind()).name() + " · 有一条新待办";
    if (step.equals("A")) {
      for (Account account : accounts.users())
        if (account.admin()) notifications.notify(account.login(), record.id(), title);
    } else
      notifications.notify(
          step.equals("T")
              ? references.own("student", record.owner()).getFirst().val("导师")
              : step.substring(1),
          record.id(),
          title);
  }

  public long save(
      RecordAccess access, String kind, Map<String, String> input, BusinessRecord old) {
    var module = records.module(kind);
    String actor = access.actor().login();
    var data = new LinkedHashMap<>(input);
    permit(
        old == null
            ? access.create(module)
            : access.see(old) && access.edit(old) && old.kind().equals(kind));
    String owner = old == null ? actor : old.owner();
    if (old == null && !access.actor().admin()) {
      if (module.group().equals("招生管理") && access.actor().is("C")) owner = actor;
      else if (module.fields().stream().anyMatch(field -> field.name().equals("账号"))
          && Set.of("mark", "evaluation", "attendance", "work").contains(kind))
        owner = data.getOrDefault("账号", actor);
      else owner = actor;
    } else if (old == null && access.actor().admin()) {
      if (module.fields().stream().anyMatch(field -> field.name().equals("账号"))
          && !data.getOrDefault("账号", "").isBlank()) owner = data.get("账号");
      else if (input.containsKey("_owner") && !input.get("_owner").isBlank())
        owner = accounts.account(input.get("_owner")).login();
    }
    if (module.fields().stream().anyMatch(field -> field.name().equals("账号")))
      data.put("账号", owner);
    else data.remove("_owner");
    formValidation.validate(access, module, data, old);
    final String accountOwner = owner;
    if (data.containsKey("账号")) {
      Account target = accounts.account(accountOwner);
      check(target.is(module.group().equals("招生管理") ? "C" : "S"), "业务归属账号角色不匹配");
      if (!access.actor().admin() && !owner.equals(access.actor().login())) {
        check(Set.of("mark","attendance","evaluation","work","exam","candidate","interview","interviewFile","quitInterview","result","offer","offerFile","quitOffer","mail","notice","recheck").contains(kind),"此业务必须由本人提交，不能变更归属账号");
        if (Set.of("mark", "attendance", "evaluation").contains(kind))
          check(
              data.containsKey("课程")
                  && records.records("selection").stream()
                      .anyMatch(
                          record ->
                              record.valid()
                                  && record.owner().equals(accountOwner)
                                  && record.val("课程").equals(data.get("课程"))
                                  && (access.actor().is("T")
                                      ? records.records("course").stream()
                                          .anyMatch(
                                              course ->
                                                  course.val("课程代码").equals(data.get("课程"))
                                                      && course
                                                          .val("教师")
                                                          .equals(access.actor().login()))
                                      : access.actor().login().equals(accountOwner))),
              "该学生未选此课程或你没有授课权限");
        if (kind.equals("work"))
          check(
              data.containsKey("岗位")
                  && records.records("assistant").stream()
                      .anyMatch(
                          record ->
                              record.valid()
                                  && record.owner().equals(accountOwner)
                                  && record.val("岗位").equals(data.get("岗位")))
                  && records.records("job").stream()
                      .anyMatch(
                          j ->
                              j.val("岗位名称").equals(data.get("岗位"))
                                  && j.val("用工部门").equals(access.actor().department())),
              "学生未获批该岗位或你没有该部门权限");
      }
    }
    if (Set.of(
            "match",
            "change",
            "transfer",
            "delay",
            "rename",
            "move",
            "degree",
            "graduate",
            "employer",
            "scholarship",
            "honor",
            "hardship",
            "leave",
            "travel",
            "assistant",
            "achievement")
        .contains(kind)) check(access.students().containsKey(owner), "请先为学生建立学籍");
    if (old != null) check(old.owner().equals(owner), "不能更改记录归属，请新建记录");
    businessRules.validateBusiness(access, kind, owner, data, old == null ? 0 : old.id());
    boolean direct = access.manages(kind) && !kind.equals("evaluation");
    List<String> steps = direct ? List.of() : routing.flow(access, module, owner, data);
    long id;
    if (old == null) {
      id = records.insert(kind, owner, data, steps, actor);
    } else {
      id = old.id();
      boolean again = !direct && !steps.isEmpty();
      records.update(old, data, again ? "待审核" : old.state(), again ? 0 : old.stage(), false);
      if (again) records.replaceSteps(id, steps);
      audit.event(id, actor, again ? "重新提交" : "修改", "");
    }
    BusinessRecord saved = records.get(id, false);
    if (direct && kind.equals("result") && saved.valid()) effects.apply(saved, actor, "复试成绩已发布");
    if (direct && kind.equals("match") && saved.valid())
      records.patch(
          references.own("student", owner).getFirst(), Map.of("导师", data.get("导师")), actor);
    if (direct && kind.equals("degree") && data.get("授予状态").equals("已授予"))
      effects.apply(saved, actor, "学位授予");
    remind(saved);
    if (saved.valid() && !owner.equals(actor))
      notifications.notify(owner, id, module.name() + "已更新");
    if (kind.equals("send") && data.get("渠道").equals("站内信"))
      notifications.notify(
          data.get("接收账号"),
          id,
          data.get("标题")
              + "："
              + data.get("内容").substring(0, Math.min(140, data.get("内容").length())));
    return id;
  }

  public void act(RecordAccess access, BusinessRecord record, String op, String note) {
    permit(access.see(record));
    String actor = access.actor().login(), state = record.state(), name;
    int stage = record.stage();
    boolean remove = false;
    check(!record.removed() || op.equals("restore"), "记录已删除");
    switch (op) {
      case "approve", "reject" -> {
        permit(access.review(record));
        boolean pass = op.equals("approve");
        check(pass || !note.isBlank(), "请填写退回原因");
        name = pass ? "审核通过" : "退回修改";
        if (!pass
            && record.kind().equals("match")
            && record.val("模式").startsWith("按志愿")
            && stage == 0
            && record.current().startsWith("@")) {
          var choice = List.of(record.val("导师"), record.val("第二志愿"), record.val("第三志愿"));
          int next = choice.indexOf(record.current().substring(1)) + 1;
          if (next > 0 && next < choice.size() && !choice.get(next).isBlank()) {
            var steps = new ArrayList<>(record.steps());
            steps.set(0, "@" + choice.get(next));
            records.replaceSteps(record.id(), steps);
            name = "转下一志愿";
          } else state = "已退回";
        } else if (!pass) state = "已退回";
        else if (++stage == record.steps().size()) {
          state = "已通过";
          effects.apply(record, actor, note);
        }
        notifications.notify(
            access.submitter(record),
            record.id(),
            records.module(record.kind()).name() + " · " + name);
        if (record.kind().equals("recheck") && !note.isBlank())
          audit.event(record.id(), actor, "复核意见", note);
        if (record.kind().equals("exam") && !note.isBlank())
          audit.event(record.id(), actor, "复核意见", note);
        if (record.kind().equals("mark") && state.equals("已通过"))
          notifications.notify(record.owner(), record.id(), "成绩已发布 · " + record.val("课程"));
      }
      case "withdraw" -> {
        permit(access.canWithdraw(record));
        state = "已撤回";
        name = "撤回";
      }
      case "delete", "restore" -> {
        permit(access.manages(record.kind()) && record.removed() == op.equals("restore"));
        remove = !record.removed();
        name = remove ? "删除" : "恢复";
        if (remove && record.kind().equals("course"))
          check(
              records.records("selection").stream()
                  .noneMatch(x -> active(x) && x.val("课程").equals(record.val("课程代码"))),
              "已有选课，不能删除");
        if (!remove)
          businessRules.validateBusiness(
              access, record.kind(), record.owner(), record.data(), record.id());
      }
      default -> throw new IllegalArgumentException();
    }
    BusinessRecord latest = records.get(record.id(), false);
    records.update(latest, latest.data(), state, stage, remove);
    audit.event(record.id(), actor, name, note);
    if (!remove && op.matches("approve|reject")) remind(records.get(record.id(), false));
  }
}
