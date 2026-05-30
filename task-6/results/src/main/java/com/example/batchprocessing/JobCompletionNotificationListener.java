package com.example.batchprocessing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.temporal.ChronoUnit;

@Component
public class JobCompletionNotificationListener implements JobExecutionListener {

    private static final Logger log = LoggerFactory.getLogger(JobCompletionNotificationListener.class);

    private final JdbcTemplate jdbcTemplate;
    private final BatchMonitoring batchMonitoring;

    public JobCompletionNotificationListener(
            JdbcTemplate jdbcTemplate,
            BatchMonitoring batchMonitoring
    ) {
        this.jdbcTemplate = jdbcTemplate;
        this.batchMonitoring = batchMonitoring;
    }

    @Override
    public void beforeJob(JobExecution jobExecution) {
        log.info("Spring Batch ETL job started. jobName={}, jobId={}",
                jobExecution.getJobInstance().getJobName(),
                jobExecution.getJobId());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        long durationMs = calculateDurationMs(jobExecution);

        if (jobExecution.getStatus() == BatchStatus.COMPLETED) {
            Integer productsCount = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM products",
                    Integer.class
            );

            long rowsCount = productsCount == null ? 0 : productsCount;

            batchMonitoring.recordSuccess(durationMs, rowsCount);

            log.info("Spring Batch ETL job completed successfully. durationMs={}", durationMs);
            log.info("Rows in products table: {}", rowsCount);

            jdbcTemplate.query(
                    "SELECT product_id, product_sku, product_name, product_amount, product_data, loyality_data FROM products ORDER BY product_id",
                    (rs, rowNum) -> String.format(
                            "product_id=%d, product_sku=%d, product_name=%s, product_amount=%d, product_data=%s, loyality_data=%s",
                            rs.getLong("product_id"),
                            rs.getLong("product_sku"),
                            rs.getString("product_name"),
                            rs.getLong("product_amount"),
                            rs.getString("product_data"),
                            rs.getString("loyality_data")
                    )
            ).forEach(row -> log.info("Loaded product: {}", row));

        } else {
            batchMonitoring.recordFailure(durationMs);

            log.error("Spring Batch ETL job finished with status={}. durationMs={}",
                    jobExecution.getStatus(),
                    durationMs);
        }
    }

    private long calculateDurationMs(JobExecution jobExecution) {
        if (jobExecution.getStartTime() == null || jobExecution.getEndTime() == null) {
            return 0L;
        }

        return ChronoUnit.MILLIS.between(
                jobExecution.getStartTime(),
                jobExecution.getEndTime()
        );
    }
}