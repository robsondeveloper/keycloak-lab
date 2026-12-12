package br.gov.mt.pjc.keycloaklab.features.eventos.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventoLoginDto {
    private Instant hora;
    private String tipo;
    private String usuario;
    private String client;
    private String ip;
    private String sessao;
    private String erro;
    private Map<String, String> detalhes;
}
