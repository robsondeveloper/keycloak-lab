package br.gov.mt.pjc.keycloaklab.features.servicos.dtos;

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
public class ChamarApiDto {
    @NotBlank(message = "Informe o método")
    @Pattern(regexp = "^(GET|POST)$", message = "método deve ser GET ou POST")
    private String metodo;
    @NotBlank(message = "Informe o recurso")
    @Pattern(regexp = "^(eu|pedidos|relatorios)$", message = "recurso deve ser eu, pedidos ou relatorios")
    private String recurso;
    @Size(max = 16000)
    @Pattern(regexp = Padroes.JWT, message = Padroes.MENSAGEM_JWT)
    private String token;
}
