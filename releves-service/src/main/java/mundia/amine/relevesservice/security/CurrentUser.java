package mundia.amine.relevesservice.security;

import mundia.amine.relevesservice.exception.ForbiddenException;

/** Utilisateur connecte. customerId est null pour un conseiller. */
public record CurrentUser(String username, Role role, Long customerId) {

    public enum Role { CLIENT, CONSEILLER }

    public Long requireClient() {
        if (role != Role.CLIENT) throw new ForbiddenException("Action réservée aux clients");
        return customerId;
    }

    public void requireAdvisor() {
        if (role != Role.CONSEILLER) throw new ForbiddenException("Action réservée aux conseillers");
    }
}
