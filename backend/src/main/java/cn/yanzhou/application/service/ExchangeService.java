package cn.yanzhou.application.service;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.application.dto.ExchangeResponse;
import cn.yanzhou.application.dto.RecordExport;
import cn.yanzhou.application.port.in.ExchangeUseCase;
import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.*;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class ExchangeService implements ExchangeUseCase {
  private final RecordRepository records;
  private final CatalogRepository catalog;
  private final ExchangeGateway gateway;
  private final AuditRepository audit;
  private final AccountDirectory accounts;

  public ExchangeService(
      RecordRepository records,
      CatalogRepository catalog,
      ExchangeGateway gateway,
      AuditRepository audit,
      AccountDirectory accounts) {
    this.records = records;
    this.catalog = catalog;
    this.gateway = gateway;
    this.audit = audit;
    this.accounts = accounts;
  }

  @Transactional(readOnly = true)
  public ExchangeResponse export(String actorLogin, String kind, long after, int limit) {
    Account actor = accounts.account(actorLogin);
    permit(actor.admin() && !kind.equals("evaluation"));
    catalog.module(kind);
    check(after >= 0 && limit > 0 && limit <= 1000, "分页大小应为 1–1000，游标不可为负");
    return new ExchangeResponse(
        "1.0",
        kind,
        records.exchange(kind, after, limit).stream()
            .map(
                record ->
                    new RecordExport(
                        record.id(),
                        record.kind(),
                        record.owner(),
                        record.data(),
                        record.state(),
                        record.steps(),
                        record.stage(),
                        record.version(),
                        record.removed(),
                        record.created(),
                        record.updated()))
            .toList());
  }

  public void deliver(String actorLogin, long id) {
    Account actor = accounts.account(actorLogin);
    permit(actor.admin());
    var record = records.get(id, false);
    permit(!record.kind().equals("evaluation"));
    check(record.valid() && gateway.configured(), "未配置对接网关或记录尚未生效");
    gateway.deliver(record);
    audit.event(id, actor.login(), "对接网关已接收", "");
  }
}
