package ke.university.udscms.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

/**
 * Stateless JWT-based security configuration. Enforces Role-Based Access
 * Control at the URL level (defense-in-depth alongside @PreAuthorize checks
 * at the service layer) per the permission matrix in UDSCMS-013 Section 6
 * and the RBAC requirements FR-004/FR-005/NFR-009.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;
    private final CorsConfigurationSource corsConfigurationSource;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
                           RestAuthenticationEntryPoint authenticationEntryPoint,
                           RestAccessDeniedHandler accessDeniedHandler,
                           CorsConfigurationSource corsConfigurationSource) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
        this.corsConfigurationSource = corsConfigurationSource;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(eh -> eh
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'"))
                        .httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000)))
                .authorizeHttpRequests(auth -> auth
                        // Public
                        .requestMatchers("/auth/login", "/auth/refresh").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()
                        .requestMatchers("/docs/**").permitAll()
                        .requestMatchers("/certificates/verify/**").permitAll()

                        // Student
                        .requestMatchers("/students/{regNo}").hasAnyRole("STUDENT", "DEPARTMENT_OFFICER", "FINANCE_OFFICER", "REGISTRAR", "ADMINISTRATOR")
                        .requestMatchers("/students/profile").hasRole("STUDENT")
                        .requestMatchers("/clearance-requests/**").hasAnyRole("STUDENT", "DEPARTMENT_OFFICER", "FINANCE_OFFICER", "REGISTRAR", "ADMINISTRATOR")

                        // Self-service profile (SCR-022) - any authenticated user, all roles.
                        // Must precede the broader "/users/**" Administrator-only rule below.
                        .requestMatchers("/users/me").authenticated()

                        // Graduation / Registrar
                        .requestMatchers("/graduation-cohorts/**", "/clearance-sessions/**").hasAnyRole("REGISTRAR", "ADMINISTRATOR")
                        .requestMatchers("/registrar/**").hasAnyRole("REGISTRAR", "ADMINISTRATOR")

                        // Imports
                        .requestMatchers("/imports/students").hasAnyRole("REGISTRAR", "ADMINISTRATOR")
                        .requestMatchers("/imports/finance").hasAnyRole("FINANCE_OFFICER", "ADMINISTRATOR")
                        .requestMatchers("/imports/**").hasAnyRole("REGISTRAR", "FINANCE_OFFICER", "ADMINISTRATOR")

                        // Department
                        .requestMatchers("/department/**").hasAnyRole("DEPARTMENT_OFFICER", "ADMINISTRATOR")

                        // Finance
                        .requestMatchers("/finance/**").hasAnyRole("FINANCE_OFFICER", "ADMINISTRATOR")

                        // Workflow configuration
                        .requestMatchers("/workflow-definitions/**", "/workflow-steps/**").hasAnyRole("ADMINISTRATOR")

                        // Administration
                        .requestMatchers("/users/**", "/roles/**", "/permissions/**", "/departments/**", "/schools/**", "/programmes/**")
                            .hasRole("ADMINISTRATOR")

                        // Reports - broad read access, service layer narrows by role
                        .requestMatchers("/reports/**").hasAnyRole("REGISTRAR", "FINANCE_OFFICER", "DEPARTMENT_OFFICER", "ADMINISTRATOR", "INTERNAL_AUDITOR")

                        // Audit - read only for auditors and admins
                        .requestMatchers("/audit/**").hasAnyRole("INTERNAL_AUDITOR", "ADMINISTRATOR")

                        // Notifications - any authenticated user manages their own
                        .requestMatchers("/notifications/**").authenticated()

                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
}
