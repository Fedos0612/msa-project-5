package com.example.batchprocessing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
public class BatchJobController {

    private static final Logger log = LoggerFactory.getLogger(BatchJobController.class);

    private final JobLauncher jobLauncher;
    private final Job productLoyaltyEtlJob;

    public BatchJobController(
            JobLauncher jobLauncher,
            @Qualifier("productLoyaltyEtlJob") Job productLoyaltyEtlJob
    ) {
        this.jobLauncher = jobLauncher;
        this.productLoyaltyEtlJob = productLoyaltyEtlJob;
    }

    @PostMapping("/api/batch/product-loyalty/run")
    public ResponseEntity<Map<String, Object>> runProductLoyaltyEtlJob() throws Exception {
        String requestId = UUID.randomUUID().toString();

        log.info(
                "API request received to start Product Loyalty ETL job. requestId={}, traceId={}, spanId={}, uri={}",
                requestId,
                valueOrNotSet(MDC.get("traceId")),
                valueOrNotSet(MDC.get("spanId")),
                valueOrNotSet(MDC.get("uri"))
        );

        JobExecution jobExecution = jobLauncher.run(
                productLoyaltyEtlJob,
                new JobParametersBuilder()
                        .addString("requestId", requestId)
                        .addLong("requestedAt", System.currentTimeMillis())
                        .toJobParameters()
        );

        log.info(
                "Product Loyalty ETL job was triggered by API. requestId={}, jobExecutionId={}, status={}, traceId={}, spanId={}, uri={}",
                requestId,
                jobExecution.getId(),
                jobExecution.getStatus(),
                valueOrNotSet(MDC.get("traceId")),
                valueOrNotSet(MDC.get("spanId")),
                valueOrNotSet(MDC.get("uri"))
        );

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("requestId", requestId);
        response.put("jobExecutionId", jobExecution.getId());
        response.put("jobName", productLoyaltyEtlJob.getName());
        response.put("status", jobExecution.getStatus().toString());
        response.put("startedAt", jobExecution.getStartTime());
        response.put("endedAt", jobExecution.getEndTime());
        response.put("apiTimestamp", Instant.now().toString());

        return ResponseEntity.accepted().body(response);
    }

    private String valueOrNotSet(String value) {
        return value == null || value.isBlank() ? "not_set" : value;
    }
}
