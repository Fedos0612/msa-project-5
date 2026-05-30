package com.example.batchprocessing;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

@Component
public class BatchMonitoring {

    private final Counter jobSuccessCounter;
    private final Counter jobFailureCounter;
    private final Counter productsWrittenCounter;

    private final AtomicLong lastJobDurationMs = new AtomicLong(0);
    private final AtomicLong productsRows = new AtomicLong(0);
    private final AtomicLong lastJobSuccess = new AtomicLong(0);
    private final AtomicLong lastJobFailure = new AtomicLong(0);

    public BatchMonitoring(MeterRegistry meterRegistry) {
        this.jobSuccessCounter = Counter.builder("spring.batch.job.success")
                .description("Total number of successfully completed Spring Batch jobs")
                .tag("job", "productLoyaltyEtlJob")
                .register(meterRegistry);

        this.jobFailureCounter = Counter.builder("spring.batch.job.failure")
                .description("Total number of failed Spring Batch jobs")
                .tag("job", "productLoyaltyEtlJob")
                .register(meterRegistry);

        this.productsWrittenCounter = Counter.builder("spring.batch.products.written")
                .description("Total number of product rows written by Spring Batch")
                .tag("job", "productLoyaltyEtlJob")
                .register(meterRegistry);

        Gauge.builder("spring.batch.job.last.duration.milliseconds", lastJobDurationMs, AtomicLong::get)
                .description("Last Spring Batch job duration in milliseconds")
                .tag("job", "productLoyaltyEtlJob")
                .register(meterRegistry);

        Gauge.builder("spring.batch.products.rows", productsRows, AtomicLong::get)
                .description("Current number of rows in products table")
                .tag("job", "productLoyaltyEtlJob")
                .register(meterRegistry);

        Gauge.builder("spring.batch.job.last.success", lastJobSuccess, AtomicLong::get)
                .description("Last job success flag: 1 means success, 0 means not success")
                .tag("job", "productLoyaltyEtlJob")
                .register(meterRegistry);

        Gauge.builder("spring.batch.job.last.failure", lastJobFailure, AtomicLong::get)
                .description("Last job failure flag: 1 means failure, 0 means not failure")
                .tag("job", "productLoyaltyEtlJob")
                .register(meterRegistry);
    }

    public void recordSuccess(long durationMs, long rowsCount) {
        jobSuccessCounter.increment();
        productsWrittenCounter.increment(rowsCount);

        lastJobDurationMs.set(durationMs);
        productsRows.set(rowsCount);
        lastJobSuccess.set(1);
        lastJobFailure.set(0);
    }

    public void recordFailure(long durationMs) {
        jobFailureCounter.increment();

        lastJobDurationMs.set(durationMs);
        lastJobSuccess.set(0);
        lastJobFailure.set(1);
    }
}