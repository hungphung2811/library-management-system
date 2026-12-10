package lms.system.config;

import lms.security.PermissionJwtConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Chỉ lo xác thực JWT. Phân quyền theo endpoint do PermissionInterceptor (security-common) kiểm theo khóa
 * Controller/method. Tắt bằng app.security.enabled=false và lms.security.permission.enabled=false (chỉ profile dev).
 */
@Configuration
public class SecurityConfiguration {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http,
                                            @Value("${app.security.enabled:true}") boolean enabled) throws Exception {
        http.csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        if (!enabled) {
            return http.authorizeHttpRequests(a -> a.anyRequest().permitAll()).build();
        }

        return http
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/v3/api-docs/**", "/swagger-ui/**",
                                "/swagger-ui.html").permitAll()
                        // ADR-0011: customer-api đọc trang đã xuất bản và gửi form liên hệ, không có JWT. permitAll
                        // đúng ba (method, đường dẫn); CmsPublicController thêm @PublicEndpoint. Đặt trước /internal/**
                        .requestMatchers(HttpMethod.GET, "/internal/cms/public/pages",
                                "/internal/cms/public/pages/*").permitAll()
                        .requestMatchers(HttpMethod.POST, "/internal/cms/public/contact-requests").permitAll()
                        // Link công khai của file lưu trong DB (FileContentController, @PublicEndpoint)
                        .requestMatchers(HttpMethod.GET, "/internal/files/content/tenants/*/*").permitAll()
                        // Chỉ xác thực ở đây; quyền theo endpoint (Controller/method) do PermissionInterceptor kiểm
                        .requestMatchers("/internal/**").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(PermissionJwtConverter.create())))
                .build();
    }
}
