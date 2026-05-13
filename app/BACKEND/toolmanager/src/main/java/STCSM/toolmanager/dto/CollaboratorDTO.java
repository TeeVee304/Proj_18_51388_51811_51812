package STCSM.toolmanager.dto;

import STCSM.toolmanager.model.Collaborator;


//filtra  para não enviar a password
public record CollaboratorDTO(
        String id,
        String firstName,
        String lastName,
        String username,
        Collaborator.Role role,
        Boolean suspended
) {
    public static CollaboratorDTO from(Collaborator c) {
        return new CollaboratorDTO(
                c.getId(), c.getFirstName(), c.getLastName(),
                c.getUsername(), c.getRole(), c.getSuspended()
        );
    }
}