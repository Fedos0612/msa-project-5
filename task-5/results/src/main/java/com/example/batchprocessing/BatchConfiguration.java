package com.example.batchprocessing;

import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.database.builder.JdbcBatchItemWriterBuilder;
import org.springframework.batch.item.file.FlatFileItemReader;
import org.springframework.batch.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.batch.item.file.mapping.BeanWrapperFieldSetMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;

@Configuration
public class BatchConfiguration {

    @Bean
    public FlatFileItemReader<ProductData> reader() {
        BeanWrapperFieldSetMapper<ProductData> fieldSetMapper = new BeanWrapperFieldSetMapper<>();
        fieldSetMapper.setTargetType(ProductData.class);

        return new FlatFileItemReaderBuilder<ProductData>()
                .name("productDataCsvReader")
                .resource(new ClassPathResource("product-data.csv"))
                .linesToSkip(1)
                .delimited()
                .names("productId", "productSku", "productName", "productAmount", "productData")
                .fieldSetMapper(fieldSetMapper)
                .build();
    }

    @Bean
    public JdbcBatchItemWriter<ProductData> writer(DataSource dataSource) {
        return new JdbcBatchItemWriterBuilder<ProductData>()
                .dataSource(dataSource)
                .sql("""
                        INSERT INTO products (
                            product_id,
                            product_sku,
                            product_name,
                            product_amount,
                            product_data,
                            loyality_data,
                            updated_at
                        )
                        VALUES (
                            :productId,
                            :productSku,
                            :productName,
                            :productAmount,
                            :productData,
                            :loyalityData,
                            CURRENT_TIMESTAMP
                        )
                        ON CONFLICT (product_id)
                        DO UPDATE SET
                            product_sku = EXCLUDED.product_sku,
                            product_name = EXCLUDED.product_name,
                            product_amount = EXCLUDED.product_amount,
                            product_data = EXCLUDED.product_data,
                            loyality_data = EXCLUDED.loyality_data,
                            updated_at = CURRENT_TIMESTAMP
                        """)
                .beanMapped()
                .assertUpdates(false)
                .build();
    }

    @Bean
    public Step loadProductsStep(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            FlatFileItemReader<ProductData> reader,
            ProductLoyalityProcessor processor,
            JdbcBatchItemWriter<ProductData> writer
    ) {
        return new StepBuilder("loadProductsStep", jobRepository)
                .<ProductData, ProductData>chunk(5, transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .faultTolerant()
                .retry(Exception.class)
                .retryLimit(2)
                .build();
    }

    @Bean(name = "productLoyaltyEtlJob")
    public Job productLoyaltyEtlJob(
            JobRepository jobRepository,
            Step loadProductsStep,
            JobCompletionNotificationListener listener
    ) {
        return new JobBuilder("productLoyaltyEtlJob", jobRepository)
                .incrementer(new RunIdIncrementer())
                .listener(listener)
                .start(loadProductsStep)
                .build();
    }
}
