package STCSM.toolmanager.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;

public class SecretKeyGenerator {

    private static final SecureRandom secureRandom = new SecureRandom();

    /**
     * Gera uma chave aleatória de 32 bytes (64 chars hex)
     */
    public static String generateHexKey() {
        byte[] bytes = new byte[32]; // 32 bytes = 256 bits
        secureRandom.nextBytes(bytes);

        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            hexString.append(String.format("%02X", b));
        }
        return hexString.toString();
    }

    /**
     * Gera a chave e guarda num ficheiro
     */
    public static void generateAndSaveToFile(String filePath) {
        try {
            String key = generateHexKey();
            Files.writeString(Path.of(filePath), key);
            System.out.println("Chave gerada e guardada em: " + filePath);
            System.out.println("KEY: " + key);
        } catch (IOException e) {
            throw new RuntimeException("Erro ao guardar chave", e);
        }
    }

    public static void main(String[] args) {
        // Exemplo de uso: gera uma chave para o HMAC
        System.out.println("--- Gerador de Chaves STCSM ---");
        System.out.println("JWT_SECRET:  " + generateHexKey());
        System.out.println("HMAC_SECRET: " + generateHexKey());
    }
}