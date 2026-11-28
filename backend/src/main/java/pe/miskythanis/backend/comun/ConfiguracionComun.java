package pe.miskythanis.backend.comun;

import java.time.Clock;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import pe.miskythanis.backend.comun.antispam.PropiedadesAntispam;

@Configuration
@EnableScheduling
@EnableConfigurationProperties({ PropiedadesApp.class, PropiedadesAntispam.class })
class ConfiguracionComun {

	/** Reloj único de la aplicación; en las pruebas se puede reemplazar por uno fijo. */
	@Bean
	Clock reloj() {
		return Clock.systemUTC();
	}

}
