package cn.yanzhou.infrastructure.gateway;

import static cn.yanzhou.domain.policy.Checks.*;

import cn.yanzhou.domain.exception.BusinessException;
import cn.yanzhou.domain.model.BusinessRecord;
import cn.yanzhou.domain.port.ExchangeGateway;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.*;

@Component
public class HttpExchangeGateway implements ExchangeGateway {
  private final String url;
  private final String token;
  private final RestClient client;

  public HttpExchangeGateway(
      @Value("${GATEWAY_URL:}") String url, @Value("${GATEWAY_TOKEN:}") String token) {
    this.url = url;
    this.token = token;
    var factory = new SimpleClientHttpRequestFactory();
    factory.setConnectTimeout(5000);
    factory.setReadTimeout(15000);
    client = RestClient.builder().requestFactory(factory).build();
  }

  public boolean configured() {
    return !url.isBlank();
  }

  public void deliver(BusinessRecord record) {
    check(configured(), "未配置对接网关");
    try {
      client
          .post()
          .uri(url)
          .headers(
              headers -> {
                if (!token.isBlank()) headers.setBearerAuth(token);
                headers.set("Idempotency-Key", record.id() + "-" + record.version());
              })
          .body(Map.of("module", record.kind(), "id", record.id(), "data", record.data()))
          .retrieve()
          .toBodilessEntity();
    } catch (RestClientException error) {
      throw new BusinessException("对接未成功，请核对网关服务后重试");
    }
  }
}
