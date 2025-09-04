package com.function;

import com.demo.otel.OtelBootstrap;
import com.microsoft.azure.functions.*;
import com.microsoft.azure.functions.annotation.*;
import io.opentelemetry.api.metrics.LongCounter;
import io.opentelemetry.api.trace.Span;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Function {
  static { OtelBootstrap.init(); } // init once

  private static final Logger log = LoggerFactory.getLogger(Function.class);
  private static final LongCounter requests =
    OtelBootstrap.meter().counterBuilder("http_requests_total")
      .setDescription("Total HTTP requests").build();

  @FunctionName("HttpExample")
  public HttpResponseMessage run(
      @HttpTrigger(name = "req", methods = {HttpMethod.GET, HttpMethod.POST},
                   authLevel = AuthorizationLevel.ANONYMOUS)
      HttpRequestMessage<String> request,
      final ExecutionContext context) {

    Span span = OtelBootstrap.tracer().spanBuilder("Function.HttpExample").startSpan();
    try {
      String name = request.getQueryParameters().getOrDefault("name", "world");
      requests.add(1);
      log.info("Handling request for name={}", name);
      return request.createResponseBuilder(HttpStatus.OK)
          .body("Hello, " + name)
          .build();
    } catch (Exception e) {
      log.error("Function error", e);
      throw e;
    } finally {
      span.end();
    }
  }
}
