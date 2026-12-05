package pe.edu.untels.bicisafe.usuarios.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.edu.untels.bicisafe.usuarios.domain.Usuario;
import pe.edu.untels.bicisafe.usuarios.repository.UsuarioRepository;

/** Crea la cuenta del administrador técnico si se configuraron sus credenciales. */
@Component
public class InicializadorAdministrador implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(InicializadorAdministrador.class);

    private final UsuarioRepository usuarios;
    private final PasswordEncoder passwordEncoder;
    private final String correo;
    private final String password;

    public InicializadorAdministrador(UsuarioRepository usuarios, PasswordEncoder passwordEncoder,
                                      @Value("${bicisafe.admin.correo:}") String correo,
                                      @Value("${bicisafe.admin.password:}") String password) {
        this.usuarios = usuarios;
        this.passwordEncoder = passwordEncoder;
        this.correo = correo;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (correo.isBlank() || password.isBlank() || usuarios.existsByCorreoIgnoreCase(correo)) {
            return;
        }
        usuarios.save(Usuario.administrador(correo.trim().toLowerCase(), passwordEncoder.encode(password),
                "Administrador BiciSafe"));
        LOGGER.info("Cuenta de administrador creada: {}", correo);
    }
}
