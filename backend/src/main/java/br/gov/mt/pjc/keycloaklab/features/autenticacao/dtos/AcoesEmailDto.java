package br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos;

import br.gov.mt.pjc.keycloaklab.shared.constants.Padroes;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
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
public class AcoesEmailDto {
    @NotBlank(message = "Informe o usuário")
    @Pattern(regexp = Padroes.USUARIO, message = Padroes.MENSAGEM_USUARIO)
    private String usuario;
    @NotEmpty(message = "Escolha ao menos uma ação")
    @Size(max = 6)
    private List<@Pattern(regexp = "^[A-Za-z_-]{3,60}$", message = "Ação inválida") String> acoes;
    @Min(value = 60, message = "Validade mínima: 60 s")
    @Max(value = 43200, message = "Validade máxima: 12 h")
    private Integer validadeSegundos;
}
