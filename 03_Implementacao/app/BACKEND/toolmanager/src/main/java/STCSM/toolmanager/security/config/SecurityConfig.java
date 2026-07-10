package STCSM.toolmanager.security.config;

import STCSM.toolmanager.security.CsrfHeaderFilter;
import STCSM.toolmanager.security.CustomUserDetailsService;
import STCSM.toolmanager.security.HmacSecurityFilter;
import STCSM.toolmanager.security.JwtAuthenticationFilter;
import STCSM.toolmanager.security.RateLimitFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;


/**
 * Main configuration class for Spring Security.
 * Configures authentication, authorization, cors, and filters.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;
    private final HmacSecurityFilter hmacFilter;
    private final CustomUserDetailsService userDetailsService;
    private final List<String> allowedOrigins;
    private final int rateLimitCabinetsPerMinute;
    private final int rateLimitAdminPerMinute;


    /**
     * Constructs the SecurityConfig.
     *
     * @param jwtFilter          the filter handling JWT validation
     * @param hmacFilter         the filter handling HMAC signature validation
     * @param userDetailsService the service to load user credentials
     */
    public SecurityConfig(JwtAuthenticationFilter jwtFilter, HmacSecurityFilter hmacFilter, CustomUserDetailsService userDetailsService,
                          @org.springframework.beans.factory.annotation.Value("${stcsm.security.allowed-origins:http://localhost:5173,http://localhost:5174,http://127.0.0.1:5173}") String allowedOrigins,
                          @org.springframework.beans.factory.annotation.Value("${stcsm.security.ratelimit.cabinets-per-minute:300}") int rateLimitCabinetsPerMinute,
                          @org.springframework.beans.factory.annotation.Value("${stcsm.security.ratelimit.admin-per-minute:100}") int rateLimitAdminPerMinute) {
        this.jwtFilter = jwtFilter;
        this.hmacFilter = hmacFilter;
        this.userDetailsService = userDetailsService;
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(",")).map(String::trim).toList();
        this.rateLimitCabinetsPerMinute = rateLimitCabinetsPerMinute;
        this.rateLimitAdminPerMinute = rateLimitAdminPerMinute;
    }


    /**
     * Configures the password encoder.
     *
     * @return the configured PasswordEncoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }


    /**
     * Configures the authentication provider using the custom user details service.
     *
     * @return the configured DaoAuthenticationProvider
     */
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }


    /**
     * Exposes the AuthenticationManager bean.
     *
     * @param config the authentication configuration
     * @return the AuthenticationManager
     * @throws Exception if an error occurs while retrieving the manager
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }


    /**
     * Configures Cross-Origin Resource Sharing (CORS).
     *
     * @return the CORS configuration source
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(allowedOrigins);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        /**
         * The one-time temporary password for a freshly created employee is returned
         * in this response header; it must be exposed so the admin's browser can read it.
         */
        config.setExposedHeaders(List.of("X-Temporary-Password"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }


    /**
     * Configures the HTTP security filter chain.
     * Sets up stateless sessions, CORS, CSP headers, endpoint authorization, and filter order.
     *
     * @param http the HttpSecurity to modify
     * @return the configured SecurityFilterChain
     * @throws Exception if an error occurs during configuration
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http.cors(cors -> cors.configurationSource(corsConfigurationSource())).csrf(AbstractHttpConfigurer::disable).sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS)).headers(headers -> headers.contentSecurityPolicy(csp -> csp.policyDirectives("default-src 'self'; " + "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com; " + "font-src 'self' https://fonts.gstatic.com; " + "img-src 'self' data:; " + "object-src 'none'; " + "base-uri 'self'; " + "form-action 'self'; " + "frame-ancestors 'none'")).httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31536000)).contentTypeOptions(contentTypeOptions -> {
                }).frameOptions(frameOptions -> frameOptions.deny()).referrerPolicy(referrerPolicy -> referrerPolicy.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN)).permissionsPolicyHeader(permissions -> permissions.policy("geolocation=(), microphone=(), camera=(), payment=(), usb=()"))).authenticationProvider(authenticationProvider()).authorizeHttpRequests(auth -> auth.requestMatchers("/auth/login", "/auth/logout").permitAll().requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll().requestMatchers("/ws/**").permitAll().requestMatchers("/ping").permitAll()

                        .requestMatchers("/account/change-password").hasAnyRole("TECHNICIAN", "SUPERVISOR", "ADMIN")

                        .requestMatchers("/cabinets", "/cabinets/**", "/employees", "/employees/**", "/tools", "/tools/**", "/shifts", "/shifts/**", "/loans", "/loans/**", "/allocations", "/allocations/**", "/audit-logs", "/audit-logs/**").hasAnyRole("TECHNICIAN", "SUPERVISOR", "ADMIN")

                        .anyRequest().hasRole("ADMIN"))

                /**
                 * Missing/invalid/expired credentials -> 401 (lets the SPA log out
                 * and re-authenticate on an expired token, instead of the previous
                 * catch-all 403). A request that IS authenticated but lacks the role
                 * is reported as 403 by the access-denied handler.
                 */
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) ->
                                response.sendError(jakarta.servlet.http.HttpServletResponse.SC_UNAUTHORIZED))
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                response.sendError(jakarta.servlet.http.HttpServletResponse.SC_FORBIDDEN)))

                /**
                 * Per-IP rate limiting on the hardware and admin surfaces, and the
                 * custom-header CSRF check for cookie-authenticated writes, run before
                 * authentication so abusive/forged requests are rejected early.
                 */
                .addFilterBefore(new RateLimitFilter(rateLimitCabinetsPerMinute, rateLimitAdminPerMinute), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(new CsrfHeaderFilter(), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class).addFilterAfter(hmacFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}