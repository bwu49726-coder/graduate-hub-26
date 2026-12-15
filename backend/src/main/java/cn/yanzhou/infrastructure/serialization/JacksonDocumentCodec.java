package cn.yanzhou.infrastructure.serialization;

import cn.yanzhou.domain.port.DocumentCodec;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

@Component
public class JacksonDocumentCodec implements DocumentCodec {
  private final ObjectMapper mapper;

  public JacksonDocumentCodec(ObjectMapper mapper) {
    this.mapper = mapper;
  }

  public String write(Object value) {
    try {
      return mapper.writeValueAsString(value);
    } catch (JsonProcessingException e) {
      throw new IllegalArgumentException("数据无法序列化", e);
    }
  }

  public <T> T read(String value, TypeReference<T> type) {
    try {
      return mapper.readValue(value, type);
    } catch (JsonProcessingException e) {
      throw new IllegalArgumentException("存储数据格式错误", e);
    }
  }
}
