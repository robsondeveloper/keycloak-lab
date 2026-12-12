package br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class AcoesUsuarioDto {
    @NotNull(message = "Informe a lista de ações (pode ser vazia)")
    @Size(max = 8)
    private List<@Pattern(regexp = "^[A-Za-z_-]{3,60}$", message = "Ação inválida") String> acoes;
}
