package pe.miskythanis.backend.comun.seguridad;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import pe.miskythanis.backend.comun.PropiedadesApp;

/**
 * Seguridad base de la API.
 * <p>
 * Sin estado: no hay sesión HTTP ni formulario de login. La autenticación con JWT
 * se agrega en la etapa 2; mientras tanto las rutas de admin quedan cerradas.
 */
@Configuration
class SeguridadConfig {

	@Bean
	SecurityFilterChain filtroSeguridad(HttpSecurity http, RespuestasSeguridad respuestas) throws Exception {
		return http
				.csrf(csrf -> csrf.disable())
				.cors(Customizer.withDefaults())
				.httpBasic(basic -> basic.disable())
				.formLogin(form -> form.disable())
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				// Respuestas 401/403 en formato ProblemDetail. El 401 (y no 403) le indica al
				// frontend que tiene que renovar el token.
				.exceptionHandling(e -> e
						.authenticationEntryPoint(respuestas)
						.accessDeniedHandler(respuestas))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
						.requestMatchers("/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/tienda/estado").permitAll()
						.requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
						.anyRequest().authenticated())
				.build();
	}

	/** Solo el dominio de la tienda puede llamar a la API desde el navegador. */
	@Bean
	CorsConfigurationSource corsConfigurationSource(PropiedadesApp propiedades) {
		var cors = new CorsConfiguration();
		cors.setAllowedOrigins(propiedades.cors().origenes());
		cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		cors.setAllowCredentials(true); // la cookie de renovación viaja en /auth
		cors.setMaxAge(3600L);

		var fuente = new UrlBasedCorsConfigurationSource();
		fuente.registerCorsConfiguration("/api/**", cors);
		return fuente;
	}

}
