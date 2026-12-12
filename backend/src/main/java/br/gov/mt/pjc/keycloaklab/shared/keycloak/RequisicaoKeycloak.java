package br.gov.mt.pjc.keycloaklab.shared.keycloak;

import br.gov.mt.pjc.keycloaklab.shared.util.JwtUtils;
import br.gov.mt.pjc.keycloaklab.shared.util.MascaraUtils;
import lombok.Getter;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Descreve uma chamada ao Keycloak. Chamadas a {@code /admin/...} usam, por padrão, o token do admin
 * do realm master; as de protocolo ({@code /realms/...}) vão sem autenticação, com formulário.
 *
 * <pre>{@code
 * RequisicaoKeycloak.post(Lab.TOKEN)
 *         .formulario("grant_type", "client_credentials")
 *         .formulario("client_id", "lab-servico")
 *         .formulario("client_secret", segredo)
 *         .identidade("client lab-servico");
 * }</pre>
 */
@Getter
public class RequisicaoKeycloak {

    public static final String IDENTIDADE_ADMIN = "admin (master)";
    public static final String IDENTIDADE_ANONIMA = "sem autenticação";

    private final String metodo;
    /** Caminho absoluto no Keycloak, com ou sem query: "/admin/realms/lab/clients?clientId=x". */
    private String caminho;
    private Object corpo;
    private final Map<String, String> formulario = new LinkedHashMap<>();
    private boolean usarTokenAdmin;
    private String token;
    private String identidade;
    private String cli;
    private final Map<String, String> cabecalhos = new LinkedHashMap<>();
    private final Set<Integer> statusAceitos = new HashSet<>();
    private boolean registrada = true;

    private RequisicaoKeycloak(String metodo, String caminho) {
        this.metodo = metodo;
        this.caminho = caminho;
        this.usarTokenAdmin = caminho.startsWith("/admin/");
        this.identidade = usarTokenAdmin ? IDENTIDADE_ADMIN : IDENTIDADE_ANONIMA;
    }

    public static RequisicaoKeycloak get(String caminho) {
        return new RequisicaoKeycloak("GET", caminho);
    }

    public static RequisicaoKeycloak post(String caminho) {
        return new RequisicaoKeycloak("POST", caminho);
    }

    public static RequisicaoKeycloak put(String caminho) {
        return new RequisicaoKeycloak("PUT", caminho);
    }

    public static RequisicaoKeycloak delete(String caminho) {
        return new RequisicaoKeycloak("DELETE", caminho);
    }

    public static RequisicaoKeycloak de(String metodo, String caminho) {
        return new RequisicaoKeycloak(metodo, caminho);
    }

    /** Acrescenta um parâmetro de query (codificado). */
    public RequisicaoKeycloak consulta(String nome, Object valor) {
        if (valor != null) {
            caminho += (caminho.contains("?") ? "&" : "?") + nome + "="
                    + URLEncoder.encode(String.valueOf(valor), StandardCharsets.UTF_8);
        }
        return this;
    }

    /** Corpo JSON (Admin API). */
    public RequisicaoKeycloak corpo(Object corpo) {
        this.corpo = corpo;
        return this;
    }

    /** Campo de formulário application/x-www-form-urlencoded (endpoints de protocolo). */
    public RequisicaoKeycloak formulario(String nome, String valor) {
        if (valor != null) {
            formulario.put(nome, valor);
        }
        return this;
    }

    public RequisicaoKeycloak cli(String cli) {
        this.cli = cli;
        return this;
    }

    public RequisicaoKeycloak identidade(String identidade) {
        this.identidade = identidade;
        return this;
    }

    /** Envia com um bearer token (de um usuário, de um serviço, colado no console). */
    public RequisicaoKeycloak token(String outroToken) {
        this.usarTokenAdmin = false;
        this.token = outroToken;
        String usuario = JwtUtils.payload(outroToken).path("preferred_username").asString(null);
        this.identidade = "token " + MascaraUtils.mascarar(outroToken) + (usuario != null ? " (" + usuario + ")" : "");
        return this;
    }

    /** Sem cabeçalho Authorization (protocolo público ou autenticação do client no corpo). */
    public RequisicaoKeycloak semToken() {
        this.usarTokenAdmin = false;
        this.token = null;
        if (IDENTIDADE_ADMIN.equals(identidade)) {
            this.identidade = IDENTIDADE_ANONIMA;
        }
        return this;
    }

    public RequisicaoKeycloak cabecalho(String nome, String valor) {
        cabecalhos.put(nome, valor);
        return this;
    }

    /** Não aparece no terminal (ex.: espera em laço, health check). */
    public RequisicaoKeycloak silenciosa() {
        this.registrada = false;
        return this;
    }

    /** Status de erro que fazem parte do fluxo normal (ex.: 404 = "ainda não existe"). */
    public RequisicaoKeycloak aceitar(int... status) {
        for (int codigo : status) {
            statusAceitos.add(codigo);
        }
        return this;
    }

    public boolean temFormulario() {
        return !formulario.isEmpty();
    }

    public boolean admin() {
        return caminho.startsWith("/admin/");
    }
}
