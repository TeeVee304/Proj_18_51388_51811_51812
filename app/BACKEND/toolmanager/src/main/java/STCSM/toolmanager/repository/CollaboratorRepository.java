package STCSM.toolmanager.repository;

import STCSM.toolmanager.model.Collaborator;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CollaboratorRepository extends JpaRepository<Collaborator, String> {
    Optional<Collaborator> findByUsername(String username);
}