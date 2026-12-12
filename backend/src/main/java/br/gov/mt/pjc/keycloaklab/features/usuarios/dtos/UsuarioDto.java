package br.gov.mt.pjc.keycloaklab.features.usuarios.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UsuarioDto {
    private String id;
    private String usuario;
    private String email;
    private boolean emailVerificado;
    private boolean ativo;
    private String nome;
    private String origem;
    private String federacao;
    private List<String> grupos;
    private List<String> papeisRealm;
    private Map<String, List<String>> atributos;
    private List<String> acoesRequeridas;
}
