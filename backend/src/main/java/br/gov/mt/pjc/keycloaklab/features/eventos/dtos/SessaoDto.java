package br.gov.mt.pjc.keycloaklab.features.eventos.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SessaoDto {
    private String id;
    private String usuario;
    private String ip;
    private Instant inicio;
    private Instant ultimoAcesso;
    private List<String> clients;
}
