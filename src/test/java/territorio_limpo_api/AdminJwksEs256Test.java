package territorio_limpo_api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.ECDSASigner;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.jwk.Curve;
import com.nimbusds.jose.jwk.ECKey;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.gen.ECKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;

import territorio_limpo_api.config.AuthProperties;
import territorio_limpo_api.config.CorsProperties;
import territorio_limpo_api.config.SegurancaConfig;
import territorio_limpo_api.encaminhamento.EncaminhamentoService;
import territorio_limpo_api.ocorrencia.AdminOcorrenciaController;
import territorio_limpo_api.ocorrencia.AdminOcorrenciaService;

/**
 * Autenticação das rotas /api/v1/admin/** contra um JWKS real servido localmente.
 *
 * Não depende do Supabase: o teste gera um par de chaves EC P-256, publica a chave
 * pública em um servidor HTTP local e assina os JWTs com ES256, exatamente como o
 * Supabase faz. Só o formato do token é replicado — nenhum segredo é usado aqui.
 */
@WebMvcTest(controllers = AdminOcorrenciaController.class)
@AutoConfigureMockMvc
@Import(SegurancaConfig.class)
@EnableConfigurationProperties({AuthProperties.class, CorsProperties.class})
class AdminJwksEs256Test {

	private static final String EMISSOR = "https://projeto-teste.supabase.co/auth/v1";

	/** Chave pública do "Supabase" de teste: é a única que aparece no JWKS. */
	private static final ECKey CHAVE_ES256 = novaChave("kid-supabase");

	/** Chave de um "terceiro": assina tokens válidos, mas não está no JWKS. */
	private static final ECKey CHAVE_DE_TERCEIRO = novaChave("kid-terceiro");

	private static final HttpServer SERVIDOR_JWKS = iniciarServidorJwks();

	private static final String JWKS_URI =
			"http://" + SERVIDOR_JWKS.getAddress().getHostString() + ":" + SERVIDOR_JWKS.getAddress().getPort()
					+ "/.well-known/jwks.json";

	@DynamicPropertySource
	static void propriedadesDeAutenticacao(DynamicPropertyRegistry registro) {
		registro.add("app.auth.jwks-uri", () -> JWKS_URI);
		registro.add("app.auth.issuer", () -> EMISSOR);
		registro.add("app.auth.jwt-secret", () -> "");
	}

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AdminOcorrenciaService adminOcorrenciaService;

	@MockitoBean
	private EncaminhamentoService encaminhamentoService;

	@Test
	@DisplayName("token ES256 válido com app_role=ADMIN acessa a rota admin (200)")
	void tokenEs256ComPapelAdminAcessa() throws Exception {
		mockMvc.perform(get("/api/v1/admin/ocorrencias")
						.header("Authorization", "Bearer " + assinar(claims(EMISSOR, true), CHAVE_ES256)))
				.andExpect(status().isOk());
	}

	@Test
	@DisplayName("token ES256 válido sem app_role=ADMIN recebe 403")
	void tokenEs256SemPapelAdminRecebe403() throws Exception {
		mockMvc.perform(get("/api/v1/admin/ocorrencias")
						.header("Authorization", "Bearer " + assinar(claims(EMISSOR, false), CHAVE_ES256)))
				.andExpect(status().isForbidden());
	}

	@Test
	@DisplayName("token com emissor diferente do configurado recebe 401")
	void tokenComEmissorErradoRecebe401() throws Exception {
		String emissoraErrada = "https://outro-projeto.supabase.co/auth/v1";
		mockMvc.perform(get("/api/v1/admin/ocorrencias")
						.header("Authorization", "Bearer " + assinar(claims(emissoraErrada, true), CHAVE_ES256)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("token expirado recebe 401")
	void tokenExpiradoRecebe401() throws Exception {
		mockMvc.perform(get("/api/v1/admin/ocorrencias")
						.header("Authorization", "Bearer " + assinar(claimsExpiradas(EMISSOR, true), CHAVE_ES256)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("token assinado por chave ausente do JWKS recebe 401")
	void tokenDeChaveDesconhecidaRecebe401() throws Exception {
		mockMvc.perform(get("/api/v1/admin/ocorrencias")
						.header("Authorization", "Bearer " + assinar(claims(EMISSOR, true), CHAVE_DE_TERCEIRO)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("token HS256 não é aceito quando o decoder está em JWKS (401)")
	void tokenHs256NaoEhAceitoNoCaminhoJwks() throws Exception {
		String segredo = "segredo-de-teste-para-jwt-com-mais-de-32-bytes";
		mockMvc.perform(get("/api/v1/admin/ocorrencias")
						.header("Authorization", "Bearer " + assinarHs256(claims(EMISSOR, true), segredo)))
				.andExpect(status().isUnauthorized());
	}

	@Test
	@DisplayName("sem token a rota admin continua respondendo 401")
	void semTokenRecebe401() throws Exception {
		mockMvc.perform(get("/api/v1/admin/ocorrencias"))
				.andExpect(status().isUnauthorized());
	}

	@AfterAll
	static void pararServidor() {
		SERVIDOR_JWKS.stop(0);
	}

	// ---------------------------------------------------------------- helpers

	private static ECKey novaChave(String kid) {
		try {
			return new ECKeyGenerator(Curve.P_256)
					.keyID(kid)
					.keyUse(KeyUse.SIGNATURE)
					.algorithm(JWSAlgorithm.ES256)
					.generate();
		} catch (JOSEException excecao) {
			throw new IllegalStateException("Não foi possível gerar a chave EC do teste", excecao);
		}
	}

	private static HttpServer iniciarServidorJwks() {
		try {
			String jwks = new JWKSet(CHAVE_ES256.toPublicJWK()).toString();
			byte[] corpo = jwks.getBytes(StandardCharsets.UTF_8);

			HttpServer servidor = HttpServer.create(
					new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
			servidor.createContext("/.well-known/jwks.json", troca -> {
				troca.getResponseHeaders().add("Content-Type", "application/json");
				troca.sendResponseHeaders(200, corpo.length);
				try (OutputStream saida = troca.getResponseBody()) {
					saida.write(corpo);
				}
			});
			servidor.start();
			return servidor;
		} catch (IOException excecao) {
			throw new IllegalStateException("Não foi possível subir o servidor JWKS do teste", excecao);
		}
	}

	private static JWTClaimsSet claims(String emissora, boolean admin) {
		Instant agora = Instant.now();
		JWTClaimsSet.Builder construtor = base(emissora, agora)
				.expirationTime(Date.from(agora.plus(5, ChronoUnit.MINUTES)));
		return comAppMetadata(construtor, admin).build();
	}

	private static JWTClaimsSet claimsExpiradas(String emissora, boolean admin) {
		Instant passado = Instant.now().minus(10, ChronoUnit.MINUTES);
		JWTClaimsSet.Builder construtor = base(emissora, passado)
				.expirationTime(Date.from(passado.plus(5, ChronoUnit.MINUTES)));
		return comAppMetadata(construtor, admin).build();
	}

	private static JWTClaimsSet.Builder base(String emissora, Instant instante) {
		return new JWTClaimsSet.Builder()
				.issuer(emissora)
				.subject("usuario-teste")
				.jwtID(UUID.randomUUID().toString())
				.issueTime(Date.from(instante));
	}

	private static JWTClaimsSet.Builder comAppMetadata(JWTClaimsSet.Builder construtor, boolean admin) {
		// O mesmo formato do Supabase: o papel mora dentro de app_metadata.
		construtor.claim("app_metadata", admin ? Map.of("app_role", "ADMIN") : Map.of("provider", "email"));
		return construtor;
	}

	private static String assinar(JWTClaimsSet claims, ECKey chave) throws Exception {
		SignedJWT jwt = new SignedJWT(
				new JWSHeader.Builder(JWSAlgorithm.ES256).keyID(chave.getKeyID()).build(), claims);
		jwt.sign(new ECDSASigner(chave));
		return jwt.serialize();
	}

	/** Assina com segredo simétrico (HS256) para provar que o caminho JWKS o rejeita. */
	private static String assinarHs256(JWTClaimsSet claims, String segredo) throws Exception {
		SecretKey chave = new SecretKeySpec(segredo.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.HS256).build(), claims);
		jwt.sign(new MACSigner(chave));
		return jwt.serialize();
	}
}
