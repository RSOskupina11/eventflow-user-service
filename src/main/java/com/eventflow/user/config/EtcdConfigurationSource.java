package com.eventflow.user.config;

import io.etcd.jetcd.ByteSequence;
import io.etcd.jetcd.Client;
import io.etcd.jetcd.KeyValue;
import io.etcd.jetcd.kv.GetResponse;
import io.etcd.jetcd.options.GetOption;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

@Component
@ConditionalOnProperty(
        prefix = "app.etcd",
        name = "enabled",
        havingValue = "true"
)
public class EtcdConfigurationSource {

    private final Client client;
    private final String prefix;
    private final long requestTimeoutMs;

    public EtcdConfigurationSource(
            Client client,
            @Value("${app.etcd.prefix}") String prefix,
            @Value("${app.etcd.request-timeout-ms}")
            long requestTimeoutMs) {

        if (prefix.isBlank() || !prefix.endsWith("/")) {
            throw new IllegalArgumentException(
                    "etcd configuration prefix must end with /"
            );
        }

        if (requestTimeoutMs <= 0) {
            throw new IllegalArgumentException(
                    "etcd request timeout must be positive"
            );
        }

        this.client = client;
        this.prefix = prefix;
        this.requestTimeoutMs = requestTimeoutMs;
    }

    public ConfigurationSnapshot load()
            throws InterruptedException,
                   ExecutionException,
                   TimeoutException {

        ByteSequence prefixBytes = ByteSequence.from(
                prefix,
                StandardCharsets.UTF_8
        );

        GetOption options = GetOption.builder()
                .isPrefix(true)
                .build();

        CompletableFuture<GetResponse> future =
                client.getKVClient().get(prefixBytes, options);

        GetResponse response;

        try {
            response = future.get(
                    requestTimeoutMs,
                    TimeUnit.MILLISECONDS
            );
        } catch (TimeoutException | InterruptedException exception) {
            future.cancel(true);
            throw exception;
        }

        Map<String, String> values = new HashMap<>();

        for (KeyValue entry : response.getKvs()) {

            String fullKey = entry.getKey()
                    .toString(StandardCharsets.UTF_8);

            String relativeKey =
                    fullKey.substring(prefix.length());

            String value = entry.getValue()
                    .toString(StandardCharsets.UTF_8);

            values.put(relativeKey, value);
        }

        return new ConfigurationSnapshot(
                response.getHeader().getRevision(),
                values
        );
    }

    public record ConfigurationSnapshot(
            long revision,
            Map<String, String> values
    ) {

        public ConfigurationSnapshot {
            values = Map.copyOf(values);
        }
    }
}