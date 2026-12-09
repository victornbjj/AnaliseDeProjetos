package br.com.barberpro.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfiguration {
  @Bean
  SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    return http
        .authorizeHttpRequests(
            authorization ->
                authorization
                    .requestMatchers("/", "/admin/login", "/agendar", "/agendar/**", "/css/**", "/js/**")
                    .permitAll()
                    .anyRequest()
                    .authenticated())
        .formLogin(
            form ->
                form.loginPage("/admin/login")
                    .loginProcessingUrl("/admin/login")
                    .defaultSuccessUrl("/admin/barbeiros", true)
                    .failureUrl("/admin/login?error")
                    .permitAll())
        .logout(logout -> logout.logoutSuccessUrl("/admin/login?logout"))
        .build();
  }

  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  UserDetailsService userDetailsService(
      PasswordEncoder passwordEncoder,
      @Value("${app.admin.username:}") String username,
      @Value("${app.admin.password:}") String password) {
    if (username.isBlank() && password.isBlank()) {
      return new InMemoryUserDetailsManager();
    }
    if (username.isBlank() || password.isBlank()) {
      throw new IllegalStateException(
          "Configure ADMIN_USERNAME e ADMIN_PASSWORD juntos para habilitar o login administrativo.");
    }
    return new InMemoryUserDetailsManager(
        User.withUsername(username).password(passwordEncoder.encode(password)).roles("ADMIN").build());
  }
}
