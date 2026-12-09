package com.learn2code.backend.reliability;

import javax.sql.DataSource;
import org.springframework.context.annotation.*;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.*;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
public class ReliabilityConfig {
    // Additive, repeatable schema setup; never drops application data.
    @Bean
    public DataSourceInitializer reliabilitySchema(DataSource dataSource) {
        var initializer = new DataSourceInitializer();
        initializer.setDataSource(dataSource);
        initializer.setDatabasePopulator(new ResourceDatabasePopulator(new ClassPathResource("reliability-schema.sql")));
        return initializer;
    }
}
