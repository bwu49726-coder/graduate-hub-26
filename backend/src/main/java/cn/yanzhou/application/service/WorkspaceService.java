package cn.yanzhou.application.service;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.application.dto.*;
import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.*;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class WorkspaceService {
  private final RecordRepository records;
  private final CatalogRepository catalog;
  private final PermissionService permissions;
  private final NotificationRepository notifications;
  private final AcademicService academic;
  private final ExchangeGateway gateway;
  private final boolean demo;

  public WorkspaceService(
      RecordRepository records,
      CatalogRepository catalog,
      PermissionService permissions,
      NotificationRepository notifications,
      AcademicService academic,
      ExchangeGateway gateway,
      @Value("${DEMO:false}") boolean demo) {
    this.records = records;
    this.catalog = catalog;
    this.permissions = permissions;
    this.notifications = notifications;
    this.academic = academic;
    this.gateway = gateway;
    this.demo = demo;
  }

  @Transactional(readOnly = true)
  public WorkspaceResponse load(Account actor) {
    RecordAccess access = permissions.forAccount(actor);
    List<BusinessRecord> visible = records.all().stream().filter(access::see).toList();
    Set<String> kinds =
        visible.stream().map(BusinessRecord::kind).collect(java.util.stream.Collectors.toSet());
    List<ModuleView> modules =
        catalog.modules().stream()
            .filter(module -> access.available(module) || kinds.contains(module.key()))
            .map(
                module ->
                    new ModuleView(
                        module.key(),
                        module.name(),
                        module.group(),
                        access.fields(module).stream()
                            .filter(field -> !access.hidden(module.key(), field.name(), false))
                            .map(
                                field ->
                                    new FieldView(
                                        field.name(),
                                        field.type(),
                                        field.required(),
                                        access.hidden(module.key(), field.name(), true)))
                            .toList(),
                        access.create(module),
                        access.manages(module.key()),
                        module.flow()))
            .toList();
    List<RecordView> views =
        visible.stream()
            .map(
                record ->
                    new RecordView(
                        record.id(),
                        record.kind(),
                        record.owner(),
                        access.visible(record),
                        record.version(),
                        record.state(),
                        record.stage(),
                        record.steps(),
                        access.config("route", record.kind()).stream()
                            .filter(rule -> RecordValues.inRange(rule, record.data()))
                            .map(rule -> rule.val("不通过类型"))
                            .findFirst()
                            .orElse(""),
                        record.updated(),
                        record.created(),
                        access.edit(record),
                        access.review(record),
                        access.submitter(record),
                        access.canWithdraw(record)))
            .toList();
    List<Account> users =
        access.users().values().stream()
            .filter(
                user ->
                    actor.admin()
                        || user.active()
                            && (user.is("TA")
                                || user.login().equals(actor.login())
                                || visible.stream()
                                    .anyMatch(
                                        record ->
                                            record.owner().equals(user.login())
                                                || record.steps().contains("@" + user.login()))))
            .sorted(Comparator.comparing(Account::login))
            .toList();
    List<String> clearance =
        records.records("clearRule").stream()
            .sorted(Comparator.comparingDouble(rule -> RecordValues.num(rule.val("顺序"))))
            .map(rule -> rule.val("部门"))
            .toList();
    return new WorkspaceResponse(
        actor,
        modules,
        views,
        users,
        notifications.messages(actor.login()),
        academic.evaluations(actor),
        gateway.configured(),
        demo,
        clearance);
  }
}
