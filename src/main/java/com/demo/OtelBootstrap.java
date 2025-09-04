package com.demo.otel;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.metrics.Meter;
import io.opentelemetry.api.trace.Tracer;
import io.opentelemetry.api.common.Attributes;
import io.opentelemetry.exporter.otlp.metrics.OtlpGrpcMetricExporter;
import io.opentelemetry.exporter.otlp.trace.OtlpGrpcSpanExporter;
import io.opentelemetry.sdk.OpenTelemetrySdk;
import io.opentelemetry.sdk.logs.SdkLoggerProvider;
import io.opentelemetry.sdk.logs.export.BatchLogRecordProcessor;
import io.opentelemetry.sdk.logs.export.OtlpGrpcLogExporter;
import io.opentelemetry.sdk.metrics.SdkMeterProvider;
import io.opentelemetry.sdk.metrics.export.PeriodicMetricReader;
import io.opentelemetry.sdk.resources.Resource;
import io.opentelemetry.sdk.trace.SdkTracerProvider;
import io.opentelemetry.sdk.trace.export.BatchSpanProcessor;
import io.opentelemetry.semconv.ResourceAttributes;
import java.time.Duration;

public final class OtelBootstrap {
  private static volatile boolean initialized = false;

  public static synchronized void init() {
    if (initialized) return;
    String endpoint = System.getenv().getOrDefault("OTEL_EXPORTER_OTLP_ENDPOINT", "http://localhost:4317");

    Resource resource = Resource.getDefault().merge(
      Resource.create(Attributes.builder()
        .put(ResourceAttributes.SERVICE_NAME, "azure-func-java")
        .put(ResourceAttributes.SERVICE_VERSION, "1.0.0")
        .build())
    );

    var spanExporter = OtlpGrpcSpanExporter.builder().setEndpoint(endpoint).build();
    var tracerProvider = SdkTracerProvider.builder()
      .addSpanProcessor(BatchSpanProcessor.builder(spanExporter).build())
      .setResource(resource).build();

    var metricExporter = OtlpGrpcMetricExporter.builder().setEndpoint(endpoint).build();
    var meterProvider = SdkMeterProvider.builder()
      .registerMetricReader(PeriodicMetricReader.builder(metricExporter)
        .setInterval(Duration.ofSeconds(5)).build())
      .setResource(resource).build();

    var logExporter = OtlpGrpcLogExporter.builder().setEndpoint(endpoint).build();
    var loggerProvider = SdkLoggerProvider.builder()
      .addLogRecordProcessor(BatchLogRecordProcessor.builder(logExporter).build())
      .setResource(resource).build();

    var sdk = OpenTelemetrySdk.builder()
      .setTracerProvider(tracerProvider)
      .setMeterProvider(meterProvider)
      .setLoggerProvider(loggerProvider)
      .build();

    GlobalOpenTelemetry.set(sdk);
    initialized = true;
  }

  public static Tracer tracer() { return GlobalOpenTelemetry.getTracer("com.demo.tracer"); }
  public static Meter meter() { return GlobalOpenTelemetry.getMeter("com.demo.meter"); }
}
