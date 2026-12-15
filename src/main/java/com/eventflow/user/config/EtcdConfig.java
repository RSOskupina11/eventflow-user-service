package com.eventflow.user.config;

import io.etcd.jetcd.Client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

@Configuration
@ConditionalOnProperty(
        prefix = "app.etcd",
        name = "enabled",
        havingValue = "true"
)
public class EtcdConfig {

    private static final Logger log =
        LoggerFactory.getLogger(EtcdConfig.class);

    @Bean(destroyMethod = "close")
    public Client etcdClient(
            @Value("${app.etcd.endpoint}") String endpoint) {

        return Client.builder()
                .endpoints(endpoint)
                .build();
    }

    @Bean
public ApplicationRunner etcdStartupCheck(
        EtcdConfigurationSource configurationSource) {

    return args -> {

        try {
            var snapshot = configurationSource.load();

            log.info(
                    "Loaded {} configuration settings "
                            + "from etcd at revision {}",
                    snapshot.values().size(),
                    snapshot.revision()
            );

            log.info(
                    "Registration configuration: {}",
                    snapshot.values().getOrDefault(
                            "registration/enabled",
                            "not configured"
                    )
            );

        } catch (ExecutionException | TimeoutException exception) {

            log.warn(
                    "Unable to load etcd configuration: {}",
                    exception.getClass().getSimpleName()
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();
            throw exception;
        }
    };
}
}