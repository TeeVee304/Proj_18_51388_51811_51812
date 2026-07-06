package STCSM.toolmanager.plano_testes;

import STCSM.toolmanager.security.HmacService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * T7 - Custo de Desempenho da Ciberseguranca (valida [D8]).
 *
 * <p>Mede o overhead real introduzido pela verificacao HMAC-SHA256 por pedido,
 * comparando com uma baseline sem seguranca (comparacao de strings simples), tal como
 * pedido no plano de testes ("Overhead de latencia (ms) introduzido pela verificacao
 * HMAC-SHA256 por pedido").
 *
 * <p>NOTA DE AMBITO: este ficheiro cobre apenas a componente HMAC. A componente de
 * encriptacao AES-GCM (via PiiAttributeConverter) e a de rate-limiting (HTTP 429)
 * ficam por fazer aqui de proposito: a classe PiiAttributeConverter recusa-se a
 * carregar (falha logo no static initializer) sem a variavel de ambiente
 * PII_ENCRYPTION_KEY, e o Danil pediu explicitamente para NAO injetar nenhuma chave
 * ficticia enquanto espera pelo ficheiro real do colega.
 */
class T7_SecurityOverheadTest {

    private static final int WARMUP_RUNS = 2_000;
    private static final int MEASURED_RUNS = 20_000;
    private static final String SECRET = "benchmark-secret";
    private static final String PAYLOAD = "1700000000000nonce-1{\"cabinetId\":\"CAB-1\",\"tools\":[\"T-1\",\"T-2\"]}";

    @Test
    void hmacOverheadIsMarginalComparedToNoSecurity() {
        HmacService hmac = new HmacService();
        String signature = hmac.calculateHmac(PAYLOAD, SECRET);

        for (int i = 0; i < WARMUP_RUNS; i++) {
            noopBaseline(PAYLOAD, signature);
        }
        long baselineStart = System.nanoTime();
        for (int i = 0; i < MEASURED_RUNS; i++) {
            noopBaseline(PAYLOAD, signature);
        }
        double baselineMs = (System.nanoTime() - baselineStart) / 1_000_000.0 / MEASURED_RUNS;

        for (int i = 0; i < WARMUP_RUNS; i++) {
            hmac.verifyHmac(PAYLOAD, SECRET, signature);
        }
        long hmacStart = System.nanoTime();
        for (int i = 0; i < MEASURED_RUNS; i++) {
            hmac.verifyHmac(PAYLOAD, SECRET, signature);
        }
        double hmacMs = (System.nanoTime() - hmacStart) / 1_000_000.0 / MEASURED_RUNS;

        double overheadMs = hmacMs - baselineMs;
        System.out.printf("[T7] baseline=%.5f ms | com HMAC=%.5f ms | overhead=%.5f ms/pedido%n",
                baselineMs, hmacMs, overheadMs);

        assertTrue(overheadMs < 5.0,
                "overhead do HMAC por pedido deveria ser marginal (<5ms), foi " + overheadMs + " ms");
    }

    private static boolean noopBaseline(String data, String signature) {
        return data.length() == signature.length();
    }
}
