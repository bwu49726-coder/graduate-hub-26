package cn.yanzhou.application.port.in;

import cn.yanzhou.application.command.RecordCommand;
import cn.yanzhou.application.dto.AuditView;
import java.util.List;

public interface RecordCommandUseCase {
  List<Long> execute(String actorLogin, List<RecordCommand> commands);

  List<AuditView> history(String actorLogin, long id);
}
