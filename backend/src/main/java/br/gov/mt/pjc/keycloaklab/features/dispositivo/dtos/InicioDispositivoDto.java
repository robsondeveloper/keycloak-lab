package br.gov.mt.pjc.keycloaklab.features.dispositivo.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InicioDispositivoDto {
    private String id;
    private String userCode;
    private String verificationUri;
    private String verificationUriComplete;
    private long expiraEmSegundos;
    private int intervaloSegundos;
}
