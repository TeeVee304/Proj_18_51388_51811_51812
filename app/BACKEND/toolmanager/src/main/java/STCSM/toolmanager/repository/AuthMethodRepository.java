package STCSM.toolmanager.repository;
import STCSM.toolmanager.model.AuthMethod;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AuthMethodRepository extends JpaRepository<AuthMethod, String> {}
