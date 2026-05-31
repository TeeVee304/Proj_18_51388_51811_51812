package STCSM.toolmanager.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;

/**
 * Utility for generating secure hex keys.
 */
public class SecretKeyGenerator {

    private static final SecureRandom secureRandom = new SecureRandom();

    /**
     * Generates a 32-byte random hex key.
     *
     * @return The generated hex string.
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
     * Generates a key and saves it to a file.
     *
     * @param filePath The path where the key will be saved.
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

    /**
     * Main method to print newly generated keys.
     *
     * @param args Command line arguments.
     */
    public static void main(String[] args) {
        System.out.println("--- Gerador de Chaves STCSM ---");
        System.out.println("JWT_SECRET:  " + generateHexKey());
        System.out.println("HMAC_SECRET: " + generateHexKey());
    }
}
