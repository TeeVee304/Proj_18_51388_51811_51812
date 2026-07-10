package STCSM.toolmanager.security;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.SecureRandom;


/**
 * Utility class for generating secure random cryptographic keys.
 */
public class SecretKeyGenerator {

    private static final SecureRandom secureRandom = new SecureRandom();

    
    /**
     * Generates a random 32-byte hexadecimal key string.
     *
     * @return the generated hex string
     */
    public static String generateHexKey() {
        byte[] bytes = new byte[32]; 
        secureRandom.nextBytes(bytes);

        StringBuilder hexString = new StringBuilder();
        for (byte b : bytes) {
            hexString.append(String.format("%02X", b));
        }
        return hexString.toString();
    }

    
    /**
     * Generates a hex key and saves it directly to a specified file.
     *
     * @param filePath the path of the file to save the key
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
     * Main method to act as a CLI utility for printing generated keys.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        System.out.println("--- Gerador de Chaves STCSM ---");
        System.out.println("JWT_SECRET:  " + generateHexKey());
        System.out.println("HMAC_SECRET: " + generateHexKey());
    }
}
