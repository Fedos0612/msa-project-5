package com.example.batchprocessing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class BatchJobStartupRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BatchJobStartupRunner.class);

    private final JobLauncher jobLauncher;
    private final Job productLoyaltyEtlJob;

    public BatchJobStartupRunner(
            JobLauncher jobLauncher,
            @Qualifier("productLoyaltyEtlJob") Job productLoyaltyEtlJob
    ) {
        this.jobLauncher = jobLauncher;
        this.productLoyaltyEtlJob = productLoyaltyEtlJob;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        log.info("Starting product loyalty ETL job from BatchJobStartupRunner");

        jobLauncher.run(
                productLoyaltyEtlJob,
                new JobParametersBuilder()
                        .addLong("startedAt", System.currentTimeMillis())
                        .toJobParameters()
        );

        log.info("Product loyalty ETL job was launched from BatchJobStartupRunner");
    }
}
