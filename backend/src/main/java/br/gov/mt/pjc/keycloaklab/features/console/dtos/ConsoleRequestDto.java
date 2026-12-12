package br.gov.mt.pjc.keycloaklab.features.console.dtos;

import br.gov.mt.pjc.keycloaklab.shared.constants.Padroes;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ConsoleRequestDto {
    @NotBlank(message = "Informe o método")
    @Pattern(regexp = "^(GET|POST|PUT|DELETE)$", message = "método deve ser GET, POST, PUT ou DELETE")
    private String metodo;
    @NotBlank(message = "Informe o caminho")
    @Size(max = 500)
    @Pattern(regexp = "^/(admin|realms)/[^\\s]*$", message = "O caminho começa com /admin/ ou /realms/ (ex.: /admin/realms/lab/users)")
    private String caminho;
    @Size(max = 20000)
    private String corpo;
    @Pattern(regexp = "^(JSON|FORM)$", message = "formato deve ser JSON ou FORM")
    private String formato;
    @Size(max = 16000)
    @Pattern(regexp = Padroes.JWT, message = Padroes.MENSAGEM_JWT)
    private String token;
}
