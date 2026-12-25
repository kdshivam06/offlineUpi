package com.demo.upimesh;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.demo.upimesh.model.MeshPacket;
import com.demo.upimesh.service.BridgeIngestionService;
import com.demo.upimesh.service.DemoService;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@EnabledIfSystemProperty(named = "upi.mesh.benchmark", matches = "true")
class SettlementBenchmarkTest {

    private static final int WARMUP = 20;
    private static final int SAMPLES = 100;
    private static final BigDecimal AMOUNT = new BigDecimal("0.01");

    @Autowired
    private DemoService demoService;

    @Autowired
    private BridgeIngestionService bridge;

    @Test
    void reportsSequentialBridgeIngestionLatency() throws Exception {
        String session = UUID.randomUUID().toString();
        demoService.initializeSession(session);
        long[] nanos = new long[SAMPLES];

        for (int i = 0; i < WARMUP + SAMPLES; i++) {
            MeshPacket packet = demoService.createPacket(
                    "alice@demo", "bob@demo", AMOUNT, "1234", 5);

            long started = System.nanoTime();
            var result = bridge.ingest(packet, "benchmark-bridge", 3, session);
            long elapsed = System.nanoTime() - started;

            assertEquals("SETTLED", result.outcome());
            if (i >= WARMUP) {
                nanos[i - WARMUP] = elapsed;
            }
        }

        Arrays.sort(nanos);
        System.out.printf(Locale.ROOT,
                "SETTLEMENT_BENCHMARK warmup=%d n=%d concurrency=1 p50_ms=%.3f p95_ms=%.3f%n",
                WARMUP, SAMPLES, percentileMs(nanos, 0.50), percentileMs(nanos, 0.95));
    }

    private static double percentileMs(long[] sorted, double percentile) {
        int index = (int) Math.ceil(sorted.length * percentile) - 1;
        return sorted[index] / 1_000_000.0;
    }
}
