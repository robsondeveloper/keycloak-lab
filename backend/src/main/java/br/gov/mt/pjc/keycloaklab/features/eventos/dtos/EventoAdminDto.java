package br.gov.mt.pjc.keycloaklab.features.eventos.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EventoAdminDto {
    private Instant hora;
    private String operacao;
    private String recurso;
    private String caminho;
    private String autor;
    private String ip;
    private String representacao;
    private String erro;
}
