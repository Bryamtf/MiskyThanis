package pe.miskythanis.backend.comun.seguridad;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import pe.miskythanis.backend.comun.PropiedadesApp;
import pe.miskythanis.backend.comun.antispam.FormularioAntispam;

/**
 * Seguridad de la API.
 * <p>
 * Sin estado: no hay sesión HTTP. Cada petición autenticada trae un token de acceso
 * JWT en {@code Authorization: Bearer}. El módulo {@code usuarios} emite los tokens y
 * define el {@code JwtDecoder}; aquí solo se validan.
 */
@Configuration
class SeguridadConfig {

	@Bean
	SecurityFilterChain filtroSeguridad(HttpSecurity http, RespuestasSeguridad respuestas) throws Exception {
		return http
				.csrf(csrf -> csrf.disable()) // sin cookies de sesión; /auth/refresh revisa Origin
				.cors(Customizer.withDefaults())
				.httpBasic(basic -> basic.disable())
				.formLogin(form -> form.disable())
				.logout(logout -> logout.disable())
				.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.oauth2ResourceServer(o -> o
						.authenticationEntryPoint(respuestas)
						.accessDeniedHandler(respuestas)
						.jwt(jwt -> jwt.jwtAuthenticationConverter(convertidorJwt())))
				// Respuestas 401/403 en formato ProblemDetail. El 401 (y no 403) le indica al
				// frontend que tiene que renovar el token.
				.exceptionHandling(e -> e
						.authenticationEntryPoint(respuestas)
						.accessDeniedHandler(respuestas))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers("/actuator/health", "/actuator/health/**").permitAll()
						.requestMatchers("/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/tienda/estado").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/catalogo/**").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/distritos", "/api/v1/antispam/formulario").permitAll()
						// Tienda: públicas, pero si llega un token válido el pedido se hace "con sesión".
						.requestMatchers(HttpMethod.POST, "/api/v1/carrito/validar", "/api/v1/pedidos",
								"/api/v1/pedidos/consultar", "/api/v1/pedidos/seguimiento/*/cancelar").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/pedidos/seguimiento/*").permitAll()
						.requestMatchers(HttpMethod.POST, "/api/v1/auth/**").permitAll()
						.requestMatchers("/api/v1/me", "/api/v1/me/**").authenticated()
						.requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
						.anyRequest().authenticated())
				.build();
	}

	/** El claim {@code rol} del JWT se convierte en la autoridad {@code ROLE_ADMIN} / {@code ROLE_CLIENTE}. */
	private static JwtAuthenticationConverter convertidorJwt() {
		var autoridades = new JwtGrantedAuthoritiesConverter();
		autoridades.setAuthoritiesClaimName(ClaimsJwt.ROL);
		autoridades.setAuthorityPrefix("ROLE_");
		var convertidor = new JwtAuthenticationConverter();
		convertidor.setJwtGrantedAuthoritiesConverter(autoridades);
		return convertidor;
	}

	/** Solo el dominio de la tienda puede llamar a la API desde el navegador. */
	@Bean
	CorsConfigurationSource corsConfigurationSource(PropiedadesApp propiedades) {
		var cors = new CorsConfiguration();
		cors.setAllowedOrigins(propiedades.cors().origenes());
		cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		cors.setAllowedHeaders(List.of("Authorization", "Content-Type", FormularioAntispam.ENCABEZADO_TOKEN,
				FormularioAntispam.ENCABEZADO_TRAMPA));
		cors.setExposedHeaders(List.of("Retry-After"));
		cors.setAllowCredentials(true); // la cookie de renovación viaja en /auth
		cors.setMaxAge(3600L);

		var fuente = new UrlBasedCorsConfigurationSource();
		fuente.registerCorsConfiguration("/api/**", cors);
		return fuente;
	}

}
