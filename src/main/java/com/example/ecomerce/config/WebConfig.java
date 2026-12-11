package com.example.ecomerce.config;

import com.example.ecomerce.repository.UserRepository;
import com.example.ecomerce.service.JwtService;
import org.springframework.http.HttpMethod;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
public class WebConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CorsConfigurationSource corsConfigurationSource,
            JwtService jwtService,
            UserRepository userRepository,
            JsonAuthenticationEntryPoint authenticationEntryPoint,
            JsonAccessDeniedHandler accessDeniedHandler) throws Exception {
        http
                /// Permitem comunicarea dintre FrontEnd si BackEnd
                .cors(cors -> cors.configurationSource(corsConfigurationSource))
                .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**"))
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                /// Punem restrictii ce endpointuri sunt permitAll si care authenticated
                .authorizeHttpRequests(req -> req
                        .requestMatchers(HttpMethod.POST, "/api/products", "/products/add")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/products/{id}", "/products/{id}")
                        .hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/products/{id}", "/products/delete/{id}")
                        .hasRole("ADMIN")
                        .requestMatchers(RESTRICTED_AREA).authenticated()
                        .requestMatchers(WHITE_AREA).permitAll()
                        .anyRequest().permitAll()
                )
                /// setam enpoint pentru login (/authentication) intoarce pagina de logare pentru Get Request
                /// si seteaza in Security Context Holder user-url dupa ce se face Post Request
                .formLogin(form -> form
                        .loginPage("/authentication").permitAll()
                        .defaultSuccessUrl("/").permitAll()
                        .usernameParameter("username")
                )
                .addFilterBefore(
                        new JwtAuthenticationFilter(jwtService, userRepository),
                        UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    /// Setam encoder pentru a salva parola in format corect, nu RAW
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /// enpoint-uri
    private static final String[] WHITE_AREA = {"/user/add", "/authentication", "/login", "/", "/manual/login", "/products/all", "/products/{id}", "/category", "/category/{id}", "/api/config/info", "/api/auth/**", "/api/products", "/api/products/{id}"};
    private static final String[] RESTRICTED_AREA = {"/user/me", "/api/auth/me", "/resctricted"};

}
