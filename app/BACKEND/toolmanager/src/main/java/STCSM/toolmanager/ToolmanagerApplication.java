package STCSM.toolmanager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

@SpringBootApplication
public class ToolmanagerApplication {

	public static void main(String[] args) {
		loadEnv();
		SpringApplication.run(ToolmanagerApplication.class, args);
	}

	/**
	 * Carrega o ficheiro .env para as propriedades do sistema.
	 * Permite separar segredos do código e mantê-los sincronizados com o Simulador.
	 */
	private static void loadEnv() {
		// Procura o .env em vários níveis acima (útil dependendo de onde o Maven é corrido)
		Path envPath = Paths.get(".env");
		if (!Files.exists(envPath)) envPath = Paths.get("../../.env");
		if (!Files.exists(envPath)) envPath = Paths.get("../../../.env");

		if (Files.exists(envPath)) {
			try {
				List<String> lines = Files.readAllLines(envPath);
				for (String line : lines) {
					line = line.trim();
					if (line.isEmpty() || line.startsWith("#")) continue;
					String[] parts = line.split("=", 2);
					if (parts.length == 2) {
						String key = parts[0].trim();
						String value = parts[1].trim();
						System.setProperty(key, value);
						System.out.println("  [OK] " + String.format("%-15s", key) + " -> Carregada");
					}
				}
				System.out.println("-------------------------------------------------------------------------------");
				System.out.println(">>> .env carregado com sucesso de: " + envPath.toAbsolutePath());
			} catch (IOException e) {
				System.err.println("Erro ao carregar .env: " + e.getMessage());
			}
		} else {
			System.out.println(">>> Aviso: Ficheiro .env não encontrado. Usando fallbacks do application.properties.");
		}
	}

}
