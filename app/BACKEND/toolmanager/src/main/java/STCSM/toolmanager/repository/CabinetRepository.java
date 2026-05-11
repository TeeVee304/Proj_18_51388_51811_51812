package stcsm.repository;
import stcsm.model.Cabinet;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CabinetRepository extends JpaRepository<Cabinet, String> {}