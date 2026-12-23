package com.eventflow.user.config;

import com.eventflow.etcd.config.ConfigurationProvider;
import java.util.Map;
import org.springframework.mock.env.MockEnvironment;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class UserSettingsTest {
    @Test
    void dynamicUpdatesCannotReplaceJwtOrDatabaseConfiguration() {
        var environment = new MockEnvironment()
                .withProperty("app.registration.enabled", "true")
                .withProperty("app.jwt.issuer", "local-issuer")
                .withProperty("app.jwt.private-key-path", "/run/keys/private.pem")
                .withProperty("spring.datasource.password", "${DB_PASSWORD}")
                .withProperty("DB_PASSWORD", "test-only");
        var provider = new ConfigurationProvider(environment, UserSettings.dynamicSchema());
        var settings = new UserSettings(provider);
        provider.update(Map.of("app.registration.enabled", "false",
                "app.jwt.issuer", "ignored", "app.jwt.private-key-path", "ignored",
                "spring.datasource.password", "ignored", "DB_PASSWORD", "ignored"));
        assertFalse(settings.isRegistrationEnabled());
        assertTrue(provider.getProperty("app.registration.enabled", Boolean.class));
        assertEquals("local-issuer", settings.getJwtIssuer());
        assertEquals("/run/keys/private.pem", settings.getJwtPrivateKeyPath());
        assertEquals("test-only", settings.getDatabasePassword());
        assertFalse(settings.toString().contains("test-only"));
    }

    @Test
    void appliesOnlyValidSnapshots() {
        var provider = TestSettings.provider();
        var properties = new UserSettings(provider);
        assertTrue(properties.isRegistrationEnabled());
        provider.update(Map.of("app.registration.enabled", "false"));
        assertFalse(properties.isRegistrationEnabled());
        assertThrows(IllegalArgumentException.class,
                () -> provider.update(Map.of("app.registration.enabled", "invalid")));

        assertFalse(properties.isRegistrationEnabled());
        provider.update(Map.of());
        assertTrue(properties.isRegistrationEnabled());
    }
}
