package com.eventflow.user.config;

import com.eventflow.etcd.config.ConfigurationProvider;
import com.eventflow.etcd.config.DynamicProperty;
import com.eventflow.etcd.config.DynamicSchema;
import com.eventflow.etcd.config.ServiceSettings;
import com.fasterxml.jackson.annotation.JsonAutoDetect;
import com.fasterxml.jackson.annotation.JsonIgnore;
import org.springframework.context.annotation.Bean;
import org.springframework.stereotype.Component;

@Component
@JsonAutoDetect(fieldVisibility = JsonAutoDetect.Visibility.NONE,
    getterVisibility = JsonAutoDetect.Visibility.NONE, isGetterVisibility = JsonAutoDetect.Visibility.NONE)
public class UserSettings extends ServiceSettings {
  private static final DynamicProperty<Boolean> REGISTRATION_ENABLED =
      DynamicProperty.flag("app.registration.enabled");

  public UserSettings(ConfigurationProvider configuration) {
    super(configuration);
  }

  @Bean
  public static DynamicSchema dynamicSchema() {
    return DynamicSchema.of(REGISTRATION_ENABLED);
  }

  public boolean isRegistrationEnabled() {
    return getDynamic(REGISTRATION_ENABLED);
  }

  public String getJwtPrivateKeyPath() {
    return getProperty("app.jwt.private-key-path", String.class);
  }

  public String getJwtPublicKeyPath() {
    return getProperty("app.jwt.public-key-path", String.class);
  }

  public long getJwtExpirationSeconds() {
    return getProperty("app.jwt.expiration-seconds", Long.class);
  }

  public String getJwtIssuer() {
    return getProperty("app.jwt.issuer", String.class);
  }

  public String getJwtAudience() {
    return getProperty("app.jwt.audience", String.class);
  }

  public boolean isApiDocsEnabled() {
    return getProperty("springdoc.api-docs.enabled", Boolean.class);
  }

  @JsonIgnore
  public String getDatabasePassword() {
    return getProperty("spring.datasource.password", String.class);
  }
}