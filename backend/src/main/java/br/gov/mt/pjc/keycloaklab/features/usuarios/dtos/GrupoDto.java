package br.gov.mt.pjc.keycloaklab.features.usuarios.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class GrupoDto {
    private String id;
    private String nome;
    private String caminho;
    private List<String> papeisRealm;
}
