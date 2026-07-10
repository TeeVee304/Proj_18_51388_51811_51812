package STCSM.toolmanager;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@ActiveProfiles("test")
@SpringBootTest(properties = {
	"JWT_SECRET=8A4B6C9D2E1F3A5B7C9D0E2F4A6B8C0D1E3F5A7B9C1D3E5F7A9B1C3D5E7F9A1C",
	"HMAC_SECRET=4B6C9D2E1F3A5B7C9D0E2F4A6B8C0D1E3F5A7B9C1D3E5F7A9B1C3D5E7F9A1C3E"
})
class ToolmanagerApplicationTests {

	@Test
	void contextLoads() {
	}

}
