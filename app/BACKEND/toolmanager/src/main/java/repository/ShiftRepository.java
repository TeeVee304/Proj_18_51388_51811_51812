package repository;
import model.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ShiftRepository extends JpaRepository<Shift, Integer> {}