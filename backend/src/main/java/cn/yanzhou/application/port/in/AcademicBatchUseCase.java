package cn.yanzhou.application.port.in;

import cn.yanzhou.application.command.BatchCommand;

public interface AcademicBatchUseCase {
  int execute(String actorLogin, BatchCommand command);
}
