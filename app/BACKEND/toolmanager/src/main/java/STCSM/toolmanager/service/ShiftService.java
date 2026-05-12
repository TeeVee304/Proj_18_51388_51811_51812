package STCSM.toolmanager.service;

import STCSM.toolmanager.model.Shift;
import STCSM.toolmanager.repository.ShiftRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ShiftService {

    private final ShiftRepository repo;

    public List<Shift> getAll() {
        return repo.findAll();
    }

    @Transactional
    public Shift create(Shift shift) {
        return repo.save(shift);
    }

    @Transactional
    public void delete(Integer id) {
        if (!repo.existsById(id)) {
            throw new EntityNotFoundException("Shift not found with id: " + id);
        }
        repo.deleteById(id);
    }
}
