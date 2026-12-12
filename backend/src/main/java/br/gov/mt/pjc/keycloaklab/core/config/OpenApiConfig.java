package br.gov.mt.pjc.keycloaklab.core.config;

import jakarta.ws.rs.ApplicationPath;
import jakarta.ws.rs.core.Application;
import org.eclipse.microprofile.openapi.annotations.OpenAPIDefinition;
import org.eclipse.microprofile.openapi.annotations.info.Info;

/**
 * Define o prefixo {@code /v1} para todos os recursos REST e os metadados do Swagger.
 * As chamadas ao Keycloak (mostradas no terminal) usam outros caminhos: {@code /realms/...} e
 * {@code /admin/realms/...}, na porta 28400.
 */
@ApplicationPath("/v1")
@OpenAPIDefinition(info = @Info(
        title = "Keycloak Lab API",
        version = "1.0",
        description = "API didática para aprender Keycloak: cada resposta mostra as chamadas feitas ao servidor."))
public class OpenApiConfig extends Application {
}
