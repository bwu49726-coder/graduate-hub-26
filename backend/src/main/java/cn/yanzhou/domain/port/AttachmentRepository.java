package cn.yanzhou.domain.port;

import cn.yanzhou.domain.model.*;
import java.util.*;

public interface AttachmentRepository {
  void save(Attachment attachment);

  Attachment get(String id);

  boolean canReference(String id, String uploader, boolean existingReference);
}
