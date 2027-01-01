package mundia.amine.creditservice.security;

/** Seul point a remplacer pour passer a Keycloak : lire l'utilisateur dans le jeton JWT. */
public interface CurrentUserProvider {
    CurrentUser get();
}
