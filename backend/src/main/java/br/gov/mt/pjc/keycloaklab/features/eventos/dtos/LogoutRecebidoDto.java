package br.gov.mt.pjc.keycloaklab.features.eventos.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.List;

/** Um logout_token recebido no canal de trás (backchannel logout), já validado. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class LogoutRecebidoDto {
    private long id;
    private Instant recebidoEm;
    private String sid;
    private String sub;
    private String usuario;
    private String issuer;
    private List<String> audiencia;
    private JsonNode eventos;
    private boolean assinaturaValida;
    private boolean valido;
    private String motivo;
    private String kid;
    private JsonNode cabecalho;
    private JsonNode payload;
    private br.gov.mt.pjc.keycloaklab.shared.dtos.ChamadaDto chamada;
}
