package cn.yanzhou.application.dto;

import cn.yanzhou.domain.model.BusinessRecord;
import java.util.List;

public record ExchangeResponse(String schema, String module, List<BusinessRecord> records) {}
