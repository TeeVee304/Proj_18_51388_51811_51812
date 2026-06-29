package STCSM.toolmanager.gate;

import org.springframework.stereotype.Component;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class GateSyncQueue {

    private final Set<String> dirty = ConcurrentHashMap.newKeySet();

    public void markDirty(String technicianId) {
        if (technicianId != null && !technicianId.isBlank()) {
            dirty.add(technicianId);
        }
    }

    public Set<String> drain() {
        Set<String> drained = new HashSet<>();
        for (Iterator<String> it = dirty.iterator(); it.hasNext(); ) {
            drained.add(it.next());
            it.remove();
        }
        return drained;
    }
}
