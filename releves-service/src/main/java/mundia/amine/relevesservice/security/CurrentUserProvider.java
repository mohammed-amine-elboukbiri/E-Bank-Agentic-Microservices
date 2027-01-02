package mundia.amine.relevesservice.security;

/** Utilisateur connecte, lu dans le jeton JWT par JwtCurrentUserProvider. */
public interface CurrentUserProvider {
    CurrentUser get();
}
