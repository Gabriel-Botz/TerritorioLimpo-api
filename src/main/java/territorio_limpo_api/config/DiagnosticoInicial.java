package territorio_limpo_api.config;

import java.sql.Connection;

import javax.sql.DataSource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Log de diagnóstico na inicialização, sem segredos: nunca registra URL,
 * chave, senha ou nome de arquivo. Serve para conferir rápido se o
 * ambiente aponta para o Supabase (banco, Storage e JWT).
 */
@Component
public class DiagnosticoInicial {

	private static final Logger log = LoggerFactory.getLogger(DiagnosticoInicial.class);

	private final AuthProperties authProperties;
	private final StorageProperties storageProperties;
	private final DataSource dataSource;

	public DiagnosticoInicial(AuthProperties authProperties, StorageProperties storageProperties,
			DataSource dataSource) {
		this.authProperties = authProperties;
		this.storageProperties = storageProperties;
		this.dataSource = dataSource;
	}

	/** Depois do ApplicationReady: Flyway já rodou e o contexto está completo. */
	@EventListener(ApplicationReadyEvent.class)
	void registrar() {
		log.info("Storage do Supabase configurado: {}", storageProperties.isConfigured() ? "sim" : "não");
		log.info("Decoder de JWT: {}", decoder());
		log.info("Banco: {}", bancoConectado() ? "conectado" : "não conectado");
	}

	/** Espelha a escolha de SegurancaConfig.jwtDecoder, sem expor o valor. */
	private String decoder() {
		if (authProperties.hasJwks()) {
			return "JWKS";
		}
		if (authProperties.hasSecret()) {
			return "HS256";
		}
		return "nenhum";
	}

	private boolean bancoConectado() {
		try (Connection conexao = dataSource.getConnection()) {
			return conexao.isValid(3);
		} catch (Exception falha) {
			return false;
		}
	}
}
