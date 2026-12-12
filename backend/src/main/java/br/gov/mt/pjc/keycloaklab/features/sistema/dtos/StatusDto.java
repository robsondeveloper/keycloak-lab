package br.gov.mt.pjc.keycloaklab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StatusDto {
    private String versao;
    private DiscoveryDto discovery;
    private RealmResumoDto realm;
    private ContagensDto contagens;
    private List<DependenciaDto> dependencias;
}
