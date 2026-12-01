package com.pixguard.backend.config;

import java.io.IOException;
import jakarta.servlet.http.HttpServletResponse;
import com.pixguard.backend.repository.UsuarioRepository;
import com.pixguard.backend.security.ApiPrincipal;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }
    @Bean UserDetailsService userDetailsService(UsuarioRepository users) {
        return email -> {
            var user = users.findByEmailIgnoreCase(email.trim())
                .filter(u -> u.isAtivo() && u.getSenhaHash() != null)
                .orElseThrow(() -> new UsernameNotFoundException("Credenciais inválidas."));
            return new ApiPrincipal(user.getId(),user.getEmail(),user.getSenhaHash(),user.getPerfil().name());
        };
    }
    @Bean SecurityFilterChain securityFilterChain(HttpSecurity http, UserDetailsService users, PasswordEncoder encoder) throws Exception {
        var provider = new DaoAuthenticationProvider(users);
        provider.setPasswordEncoder(encoder);
        return http.authenticationProvider(provider)
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET,"/api/public/health","/api/public/tipos-golpe","/api/auth/csrf").permitAll()
                .requestMatchers(HttpMethod.POST,"/api/usuarios","/api/auth/login").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET,"/api/tipos-golpe","/api/tipos-golpe/**","/api/perguntas","/api/perguntas/**").permitAll()
                .requestMatchers("/api/tipos-golpe","/api/tipos-golpe/**","/api/perguntas","/api/perguntas/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET,"/api/usuarios").hasRole("ADMIN")
                .requestMatchers("/api/usuarios/*","/api/ocorrencias","/api/ocorrencias/**",
                    "/api/analises","/api/analises/**","/api/respostas","/api/respostas/**",
                    "/api/auth/me","/api/auth/logout").authenticated()
                .anyRequest().denyAll())
            .formLogin(form -> form.loginPage("/api/auth/login").loginProcessingUrl("/api/auth/login")
                .usernameParameter("email").passwordParameter("senha")
                .successHandler((request,response,auth) -> response.setStatus(204))
                .failureHandler((request,response,error) -> error(response,401,"INVALID_CREDENTIALS","Email ou senha inválidos.")))
            .logout(logout -> logout.logoutUrl("/api/auth/logout")
                .invalidateHttpSession(true).deleteCookies("JSESSIONID")
                .logoutSuccessHandler((request,response,auth) -> response.setStatus(204)))
            .httpBasic(basic -> basic.disable())
            .requestCache(cache -> cache.disable())
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((request,response,error) -> error(response,401,"UNAUTHENTICATED","Entre na sua conta para continuar."))
                .accessDeniedHandler((request,response,error) -> error(response,403,"FORBIDDEN","Acesso negado ou token CSRF inválido.")))
            .build();
    }
    private static void error(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":\""+code+"\",\"message\":\""+message+"\",\"fieldErrors\":{}}");
    }
}
