package br.gov.mt.pjc.keycloaklab.features.autenticacao.dtos;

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
public class EmailDto {
    private String id;
    private String de;
    private List<String> para;
    private String assunto;
    private Instant criadoEm;
    private String trecho;
    private String texto;
    private List<String> links;
}
