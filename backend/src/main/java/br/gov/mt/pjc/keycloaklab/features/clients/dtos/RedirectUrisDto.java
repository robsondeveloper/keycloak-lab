package br.gov.mt.pjc.keycloaklab.features.clients.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RedirectUrisDto {
    @NotNull(message = "Informe a lista de redirect URIs (pode ser vazia)")
    @Size(max = 10, message = "No máximo 10 redirect URIs")
    private List<@NotBlank(message = "Redirect URI vazio") @Size(max = 300) String> redirectUris;
}
