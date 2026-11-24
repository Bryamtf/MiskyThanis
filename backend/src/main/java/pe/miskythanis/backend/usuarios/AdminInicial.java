package pe.miskythanis.backend.usuarios;

import java.time.Clock;
import java.time.OffsetDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import pe.miskythanis.backend.usuarios.datos.Usuario;
import pe.miskythanis.backend.usuarios.datos.UsuarioRepositorio;

/**
 * Al arrancar, crea la cuenta de administrador con {@code app.auth.admin.*} solo si
 * todavía no existe ningún admin. Después esos datos se ignoran: la contraseña se
 * cambia desde el panel.
 */
@Component
class AdminInicial implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(AdminInicial.class);
	private static final int LARGO_MINIMO_PASSWORD = 8;

	private final UsuarioRepositorio usuarios;
	private final PasswordEncoder passwords;
	private final PropiedadesAuth propiedades;
	private final Clock reloj;

	AdminInicial(UsuarioRepositorio usuarios, PasswordEncoder passwords, PropiedadesAuth propiedades, Clock reloj) {
		this.usuarios = usuarios;
		this.passwords = passwords;
		this.propiedades = propiedades;
		this.reloj = reloj;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (usuarios.existsByRol(Rol.ADMIN)) {
			return;
		}
		var datos = propiedades.admin();
		if (!StringUtils.hasText(datos.nombre()) || !StringUtils.hasText(datos.email())
				|| !StringUtils.hasText(datos.password())) {
			log.warn("No existe ningún administrador y faltan app.auth.admin.nombre/email/password: no se crea ninguno");
			return;
		}
		if (datos.password().length() < LARGO_MINIMO_PASSWORD) {
			log.error("La contraseña inicial del administrador debe tener al menos {} caracteres: no se crea",
					LARGO_MINIMO_PASSWORD);
			return;
		}
		var email = Emails.normalizar(datos.email());
		if (usuarios.existsByEmail(email)) {
			log.error("El correo {} ya pertenece a un cliente: no se puede crear el administrador con él", email);
			return;
		}

		var ahora = OffsetDateTime.now(reloj);
		var admin = new Usuario(datos.nombre().trim(), email, passwords.encode(datos.password()), Rol.ADMIN, ahora);
		admin.marcarEmailVerificado(ahora);
		usuarios.save(admin);
		log.info("Administrador inicial creado: {}", email);
	}

}
