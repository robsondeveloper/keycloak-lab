package br.gov.mt.pjc.keycloaklab.features.sistema.dtos;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/** Endereços, usuários, segredos e comandos de CLI. APENAS PARA ESTUDO. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CredenciaisDto {
    private List<EnderecoDto> enderecos;
    private List<UsuarioCredencialDto> usuarios;
    private List<ClienteCredencialDto> clients;
    private AdminCredencialDto admin;
    private List<String> comandos;
}
