package stcsm.repository;
import stcsm.model.AuthMethod;
import org.springframework.data.jpa.repository.JpaRepository;
public interface AuthMethodRepository extends JpaRepository<AuthMethod, String> {}