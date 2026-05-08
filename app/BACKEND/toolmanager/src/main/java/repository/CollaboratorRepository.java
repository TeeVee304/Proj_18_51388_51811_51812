package repository;
import model.Collaborator;
import org.springframework.data.jpa.repository.JpaRepository;
public interface CollaboratorRepository extends JpaRepository<Collaborator, String> {}