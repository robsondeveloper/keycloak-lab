package br.gov.mt.pjc.keycloaklab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Configuração do realm lab que interessa aos roteiros. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class RealmResumoDto {
    private String nome;
    private String nomeExibicao;
    private boolean loginComEmail;
    private boolean registro;
    private boolean forcaBruta;
    private int falhasMaximas;
    private String politicaSenha;
    private boolean eventosLogin;
    private boolean eventosAdmin;
    private String sslExigido;
    private int accessTokenSegundos;
    private int sessaoOciosaSegundos;
    private String remetenteEmail;
}
