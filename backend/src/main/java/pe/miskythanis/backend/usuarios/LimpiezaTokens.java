package pe.miskythanis.backend.usuarios;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import pe.miskythanis.backend.usuarios.datos.TokenUsuarioRepositorio;

/** Borra los tokens vencidos hace más de una semana; ya no sirven para nada. */
@Component
class LimpiezaTokens {

	private static final Logger log = LoggerFactory.getLogger(LimpiezaTokens.class);
	private static final Duration MARGEN = Duration.ofDays(7);

	private final TokenUsuarioRepositorio tokens;
	private final Clock reloj;

	LimpiezaTokens(TokenUsuarioRepositorio tokens, Clock reloj) {
		this.tokens = tokens;
		this.reloj = reloj;
	}

	@Scheduled(cron = "0 0 4 * * *", zone = "America/Lima")
	@Transactional
	void limpiar() {
		var borrados = tokens.borrarExpiradosAntesDe(OffsetDateTime.now(reloj).minus(MARGEN));
		if (borrados > 0) {
			log.info("Tokens vencidos borrados: {}", borrados);
		}
	}

}
