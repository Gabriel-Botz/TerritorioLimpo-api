package territorio_limpo_api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidationException;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;

import territorio_limpo_api.config.AuthProperties;
import territorio_limpo_api.config.SegurancaConfig;

/**
 * Caminho alternativo HS256 (SUPABASE_JWT_SECRET), que continua disponível quando
 * não há JWKS. Não depende do Supabase: o token é assinado no próprio teste.
 */
class DecoderJwtHs256Test {

	private static final String EMISSOR = "https://projeto-teste.supabase.co/auth/v1";
	private static final String SEGREDO = "segredo-de-teste-para-jwt-com-mais-de-32-bytes";

	@Test
	@DisplayName("HS256 decodifica token assinado com o segredo e emissor correto")
	void hs256AceitaTokenValido() throws Exception {
		JwtDecoder decoder = decoderComSegredo();

		Jwt jwt = decoder.decode(assinar(EMISSOR));

		assertEquals("usuario-teste", jwt.getSubject());
		assertEquals(EMISSOR, jwt.getIssuer().toString());
	}

	@Test
	@DisplayName("HS256 rejeita token com emissor diferente do configurado")
	void hs256RejeitaEmissorErrado() throws Exception {
		JwtDecoder decoder = decoderComSegredo();

		assertThrows(JwtValidationException.class,
				() -> decoder.decode(assinar("https://outro-projeto.supabase.co/auth/v1")));
	}

	@Test
	@DisplayName("sem JWKS e sem segredo o decoder recusa o token (não autentica)")
	void semConfiguracaoRecusaToken() {
		JwtDecoder decoder = new SegurancaConfig().jwtDecoder(new AuthProperties());

		assertThrows(JwtException.class, () -> decoder.decode(assinar(EMISSOR)));
	}

	private JwtDecoder decoderComSegredo() {
		AuthProperties propriedades = new AuthProperties();
		propriedades.setJwtSecret(SEGREDO);
		propriedades.setIssuer(EMISSOR);
		return new SegurancaConfig().jwtDecoder(propriedades);
	}

	private String assinar(String emissora) throws Exception {
		Instant agora = Instant.now();
		JWTClaimsSet claims = new JWTClaimsSet.Builder()
				.issuer(emissora)
				.subject("usuario-teste")
				.jwtID(UUID.randomUUID().toString())
				.issueTime(Date.from(agora))
				.expirationTime(Date.from(agora.plus(5, ChronoUnit.MINUTES)))
				.build();

		SecretKey chave = new SecretKeySpec(SEGREDO.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
		SignedJWT jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.HS256).build(), claims);
		jwt.sign(new MACSigner(chave));
		return jwt.serialize();
	}
}
