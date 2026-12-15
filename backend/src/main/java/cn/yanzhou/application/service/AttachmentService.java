package cn.yanzhou.application.service;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.application.port.in.AttachmentUseCase;
import cn.yanzhou.application.dto.AttachmentDownload;
import cn.yanzhou.domain.model.*;
import cn.yanzhou.domain.policy.*;
import cn.yanzhou.domain.port.*;
import cn.yanzhou.domain.service.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class AttachmentService implements AttachmentUseCase {
  private final AttachmentRepository attachments;
  private final RecordRepository records;
  private final CatalogRepository catalog;
  private final PermissionService permissions;
  private final AccountDirectory accounts;

  public AttachmentService(
      AttachmentRepository attachments,
      RecordRepository records,
      CatalogRepository catalog,
      PermissionService permissions,
      AccountDirectory accounts) {
    this.attachments = attachments;
    this.records = records;
    this.catalog = catalog;
    this.permissions = permissions;
    this.accounts = accounts;
  }

  public String upload(String actorLogin, String filename, byte[] content) {
    Account actor = accounts.account(actorLogin);
    check(
        content != null && content.length > 0 && content.length <= 12 * 1024 * 1024,
        "文件为空或超过 12 MB");
    String name = Objects.toString(filename, "附件").replaceAll("[\\p{Cntrl}/\\\\,:]", "_");
    check(name.length() <= 180, "文件名称过长");
    String id = UUID.randomUUID().toString();
    attachments.save(new Attachment(id, actor.login(), name, content));
    return id + ":" + name;
  }

  public AttachmentDownload download(String actorLogin, String id, long recordId) {
    Account actor = accounts.account(actorLogin);
    var access = permissions.forAccount(actor);
    var record = records.get(recordId, false);
    permit(
        !record.removed()
            && access.see(record)
            && access.fields(catalog.module(record.kind())).stream()
                .filter(
                    field ->
                        field.type().equals("file")
                            && !access.hidden(record.kind(), field.name(), false))
                .anyMatch(
                    field ->
                        Arrays.stream(record.val(field.name()).split(","))
                            .anyMatch(value -> value.startsWith(id + ":"))));
    Attachment attachment = attachments.get(id);
    return new AttachmentDownload(attachment.filename(), attachment.bytes());
  }
}
