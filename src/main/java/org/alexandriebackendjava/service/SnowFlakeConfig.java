package org.alexandriebackendjava.service;

import org.alexandriebackendjava.service.SnowFlake;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SnowFlakeConfig {

    @Bean
    public SnowFlake snowFlake(
            @Value("${snowflake.epoch}") long epoch,
            @Value("${snowflake.worker-id:1}") long workerId,
            @Value("${snowflake.process-id:1}") long processId
    ) {
        return new SnowFlake(epoch, workerId, processId);
    }
}