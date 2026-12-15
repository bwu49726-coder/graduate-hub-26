package cn.yanzhou.application.port.in;

import cn.yanzhou.application.dto.AttachmentDownload;

public interface AttachmentUseCase {
  String upload(String actorLogin, String filename, byte[] content);

  AttachmentDownload download(String actorLogin, String id, long recordId);
}
