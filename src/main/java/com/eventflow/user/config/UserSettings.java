package com.eventflow.user.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

@Component
@RefreshScope
public class UserSettings {

  private final boolean registrationEnabled;

  public UserSettings(@Value("${app.registration.enabled:true}") boolean registrationEnabled) {
    this.registrationEnabled = registrationEnabled;
  }

  public boolean isRegistrationEnabled() {
    return registrationEnabled;
  }
}