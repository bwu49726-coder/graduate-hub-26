package cn.yanzhou.application.service;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.application.dto.ExchangeResponse;
import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.*;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class ExchangeService {
  private final RecordRepository records;
  private final CatalogRepository catalog;
  private final ExchangeGateway gateway;
  private final AuditRepository audit;

  public ExchangeService(
      RecordRepository records,
      CatalogRepository catalog,
      ExchangeGateway gateway,
      AuditRepository audit) {
    this.records = records;
    this.catalog = catalog;
    this.gateway = gateway;
    this.audit = audit;
  }

  @Transactional(readOnly = true)
  public ExchangeResponse export(Account actor, String kind, long after, int limit) {
    permit(actor.admin() && !kind.equals("evaluation"));
    catalog.module(kind);
    check(after >= 0 && limit > 0 && limit <= 1000, "分页大小应为 1–1000，游标不可为负");
    return new ExchangeResponse("1.0", kind, records.exchange(kind, after, limit));
  }

  public void deliver(Account actor, long id) {
    permit(actor.admin());
    var record = records.get(id, false);
    permit(!record.kind().equals("evaluation"));
    check(record.valid() && gateway.configured(), "未配置对接网关或记录尚未生效");
    gateway.deliver(record);
    audit.event(id, actor.login(), "对接网关已接收", "");
  }
}
