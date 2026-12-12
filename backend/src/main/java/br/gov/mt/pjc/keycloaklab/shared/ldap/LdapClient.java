package br.gov.mt.pjc.keycloaklab.shared.ldap;

import br.gov.mt.pjc.keycloaklab.shared.dtos.ChamadaDto;
import br.gov.mt.pjc.keycloaklab.shared.http.DependenciaIndisponivelException;
import br.gov.mt.pjc.keycloaklab.shared.keycloak.RegistroChamadas;
import br.gov.mt.pjc.keycloaklab.shared.util.CliUtils;
import io.quarkus.arc.Arc;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import javax.naming.AuthenticationException;
import javax.naming.CommunicationException;
import javax.naming.Context;
import javax.naming.NamingEnumeration;
import javax.naming.NamingException;
import javax.naming.directory.Attribute;
import javax.naming.directory.Attributes;
import javax.naming.directory.SearchControls;
import javax.naming.directory.SearchResult;
import javax.naming.ldap.ExtendedRequest;
import javax.naming.ldap.ExtendedResponse;
import javax.naming.ldap.InitialLdapContext;
import javax.naming.ldap.LdapContext;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Hashtable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Leitura do diretório LDAP com JNDI ({@code javax.naming}, do próprio JDK). Cada operação do
 * protocolo vira uma chamada no terminal: {@code BIND} (login no diretório), {@code SEARCH} (busca) e
 * {@code EXOP} (operação estendida "password modify", RFC 3062).
 */
@ApplicationScoped
public class LdapClient {

    private static final String SERVICO = "LLDAP (LDAP)";
    private static final String URL_PUBLICA = "ldap://localhost:23890";
    private static final Pattern CODIGO_LDAP = Pattern.compile("error code (\\d+)");

    @ConfigProperty(name = "lab.ldap.url")
    String url;

    @ConfigProperty(name = "lab.ldap.base-dn")
    String baseDn;

    @ConfigProperty(name = "lab.ldap.bind-dn")
    String bindDn;

    @ConfigProperty(name = "lab.ldap.senha")
    String senha;

    @Inject
    RegistroChamadas registro;

    /** Uma entrada do diretório: DN + atributos (cada atributo pode ter vários valores). */
    public record Entrada(String dn, Map<String, List<String>> atributos) {
        public String primeiro(String nome) {
            List<String> valores = atributos.get(nome.toLowerCase());
            return valores == null || valores.isEmpty() ? null : valores.getFirst();
        }

        public List<String> todos(String nome) {
            return atributos.getOrDefault(nome.toLowerCase(), List.of());
        }
    }

    public String url() {
        return url;
    }

    public String usuariosDn() {
        return "ou=people," + baseDn;
    }

    public String gruposDn() {
        return "ou=groups," + baseDn;
    }

    /** Abre uma conexão autenticada como o admin do diretório (BIND simples). */
    public LdapContext conectar() {
        Hashtable<String, String> ambiente = new Hashtable<>();
        ambiente.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        ambiente.put(Context.PROVIDER_URL, url);
        ambiente.put(Context.SECURITY_AUTHENTICATION, "simple");
        ambiente.put(Context.SECURITY_PRINCIPAL, bindDn);
        ambiente.put(Context.SECURITY_CREDENTIALS, senha);
        ambiente.put("com.sun.jndi.ldap.connect.timeout", "3000");
        ambiente.put("com.sun.jndi.ldap.read.timeout", "5000");
        long inicio = System.nanoTime();
        String cli = "ldapwhoami -x -H " + URL_PUBLICA + " -D " + CliUtils.delimitarDuplo(bindDn) + " -W";
        try {
            LdapContext contexto = new InitialLdapContext(ambiente, null);
            registrar("BIND", bindDn, 0, inicio, cli, "bind simples como " + bindDn, "sucesso (resultCode 0)", null);
            return contexto;
        } catch (CommunicationException e) {
            registrar("BIND", bindDn, null, inicio, cli, null, null, "Sem resposta do diretório em " + url);
            throw new DependenciaIndisponivelException(SERVICO, url, false, e);
        } catch (NamingException e) {
            Integer codigo = codigo(e);
            registrar("BIND", bindDn, codigo, inicio, cli, null, null, e.getExplanation());
            throw new LdapException(codigo, "O LDAP recusou o bind de " + bindDn + ": " + e.getExplanation());
        }
    }

    /** Busca em subárvore e devolve as entradas com os atributos pedidos. */
    public List<Entrada> buscar(LdapContext contexto, String base, String filtro, String... atributos) {
        SearchControls controles = new SearchControls();
        controles.setSearchScope(SearchControls.SUBTREE_SCOPE);
        controles.setReturningAttributes(atributos);
        controles.setTimeLimit(5000);
        long inicio = System.nanoTime();
        String cli = "ldapsearch -x -H " + URL_PUBLICA + " -D " + CliUtils.delimitarDuplo(bindDn) + " -W -b "
                + CliUtils.delimitarDuplo(base) + " " + CliUtils.delimitarDuplo(filtro) + " " + String.join(" ", atributos);
        String caminho = base + " " + filtro;
        try {
            List<Entrada> entradas = new ArrayList<>();
            NamingEnumeration<SearchResult> resultados = contexto.search(base, filtro, controles);
            while (resultados.hasMore()) {
                SearchResult resultado = resultados.next();
                entradas.add(new Entrada(resultado.getNameInNamespace(), atributos(resultado.getAttributes())));
            }
            registrar("SEARCH", caminho, 0, inicio, cli, "escopo sub; atributos " + String.join(", ", atributos),
                    ldif(entradas), null);
            return entradas;
        } catch (NamingException e) {
            Integer codigo = codigo(e);
            if (codigo != null && codigo == 32) {
                registrar("SEARCH", caminho, 32, inicio, cli, null, "noSuchObject (0 entradas)", null);
                return List.of();
            }
            registrar("SEARCH", caminho, codigo, inicio, cli, null, null, e.getExplanation());
            throw new LdapException(codigo, "Busca LDAP falhou: " + e.getExplanation());
        }
    }

    /**
     * Define a senha de um usuário com a operação estendida Password Modify (OID 1.3.6.1.4.1.4203.1.11.1).
     * É assim que o lab grava as senhas no LLDAP: a API GraphQL não aceita senhas.
     */
    public void definirSenha(LdapContext contexto, String dnUsuario, String novaSenha) {
        long inicio = System.nanoTime();
        String cli = "ldappasswd -x -H " + URL_PUBLICA + " -D " + CliUtils.delimitarDuplo(bindDn) + " -W -s '••••' "
                + CliUtils.delimitarDuplo(dnUsuario);
        try {
            contexto.extendedOperation(new PasswordModify(dnUsuario, novaSenha));
            registrar("EXOP", dnUsuario, 0, inicio, cli, "passwordModify (1.3.6.1.4.1.4203.1.11.1) userIdentity="
                    + dnUsuario + " newPasswd=••••", "sucesso (resultCode 0)", null);
        } catch (NamingException e) {
            Integer codigo = codigo(e);
            registrar("EXOP", dnUsuario, codigo, inicio, cli, "passwordModify", null, e.getExplanation());
            throw new LdapException(codigo, "O LDAP recusou a troca de senha: " + e.getExplanation());
        }
    }

    /**
     * Faz um BIND como o próprio usuário (é assim que o Keycloak valida a senha de um usuário federado).
     * Devolve false se o diretório responder 49 (credenciais inválidas).
     */
    public boolean autentica(String dnUsuario, String senhaUsuario) {
        Hashtable<String, String> ambiente = new Hashtable<>();
        ambiente.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        ambiente.put(Context.PROVIDER_URL, url);
        ambiente.put(Context.SECURITY_AUTHENTICATION, "simple");
        ambiente.put(Context.SECURITY_PRINCIPAL, dnUsuario);
        ambiente.put(Context.SECURITY_CREDENTIALS, senhaUsuario);
        ambiente.put("com.sun.jndi.ldap.connect.timeout", "3000");
        long inicio = System.nanoTime();
        String cli = "ldapwhoami -x -H " + URL_PUBLICA + " -D " + CliUtils.delimitarDuplo(dnUsuario) + " -w '••••'";
        try {
            new InitialLdapContext(ambiente, null).close();
            registrar("BIND", dnUsuario, 0, inicio, cli, "bind simples como " + dnUsuario, "sucesso (resultCode 0)", null, dnUsuario);
            return true;
        } catch (AuthenticationException e) {
            registrar("BIND", dnUsuario, 49, inicio, cli, "bind simples como " + dnUsuario, "invalidCredentials (resultCode 49)",
                    null, dnUsuario);
            return false;
        } catch (CommunicationException e) {
            registrar("BIND", dnUsuario, null, inicio, cli, null, null, "Sem resposta do diretório em " + url, dnUsuario);
            throw new DependenciaIndisponivelException(SERVICO, url, false, e);
        } catch (NamingException e) {
            Integer codigo = codigo(e);
            registrar("BIND", dnUsuario, codigo, inicio, cli, null, null, e.getExplanation(), dnUsuario);
            throw new LdapException(codigo, "Bind LDAP falhou: " + e.getExplanation());
        }
    }

    /** O diretório responde e aceita o bind do admin? (silencioso, para status e health check) */
    public boolean responde() {
        Hashtable<String, String> ambiente = new Hashtable<>();
        ambiente.put(Context.INITIAL_CONTEXT_FACTORY, "com.sun.jndi.ldap.LdapCtxFactory");
        ambiente.put(Context.PROVIDER_URL, url);
        ambiente.put(Context.SECURITY_AUTHENTICATION, "simple");
        ambiente.put(Context.SECURITY_PRINCIPAL, bindDn);
        ambiente.put(Context.SECURITY_CREDENTIALS, senha);
        ambiente.put("com.sun.jndi.ldap.connect.timeout", "2000");
        try {
            new InitialLdapContext(ambiente, null).close();
            return true;
        } catch (AuthenticationException e) {
            return true;
        } catch (NamingException e) {
            return false;
        }
    }

    public static void fechar(LdapContext contexto) {
        try {
            if (contexto != null) {
                contexto.close();
            }
        } catch (NamingException ignorado) {
            // conexão já encerrada
        }
    }

    private void registrar(String operacao, String caminho, Integer codigo, long inicio, String cli,
                           String corpo, String resposta, String erro) {
        registrar(operacao, caminho, codigo, inicio, cli, corpo, resposta, erro, bindDn);
    }

    private void registrar(String operacao, String caminho, Integer codigo, long inicio, String cli,
                           String corpo, String resposta, String erro, String identidade) {
        if (!Arc.container().requestContext().isActive()) {
            return;
        }
        registro.registrar(new ChamadaDto(ChamadaDto.ALVO_LDAP, cli, operacao, caminho, codigo,
                RegistroChamadas.duracaoMs(inicio), identidade.split(",")[0], List.of(), corpo, resposta, erro));
    }

    private static Map<String, List<String>> atributos(Attributes atributos) throws NamingException {
        Map<String, List<String>> mapa = new LinkedHashMap<>();
        NamingEnumeration<? extends Attribute> todos = atributos.getAll();
        while (todos.hasMore()) {
            Attribute atributo = todos.next();
            List<String> valores = new ArrayList<>();
            NamingEnumeration<?> lista = atributo.getAll();
            while (lista.hasMore()) {
                Object valor = lista.next();
                valores.add(valor instanceof byte[] bytes ? new String(bytes, StandardCharsets.UTF_8) : String.valueOf(valor));
            }
            mapa.put(atributo.getID().toLowerCase(), valores);
        }
        return mapa;
    }

    /** Resposta no formato LDIF, como o ldapsearch mostraria. */
    private static String ldif(List<Entrada> entradas) {
        StringBuilder texto = new StringBuilder("# " + entradas.size() + " entrada(s)\n");
        for (Entrada entrada : entradas) {
            texto.append("\ndn: ").append(entrada.dn()).append('\n');
            entrada.atributos().forEach((nome, valores) -> valores.forEach(valor -> texto.append(nome).append(": ").append(valor).append('\n')));
        }
        return texto.toString().trim();
    }

    private static Integer codigo(NamingException e) {
        if (e instanceof AuthenticationException) {
            return 49;
        }
        Matcher m = CODIGO_LDAP.matcher(String.valueOf(e.getMessage()));
        return m.find() ? Integer.valueOf(m.group(1)) : null;
    }

    /** Erro do protocolo LDAP com o código de resultado (49 = credenciais inválidas, 32 = não existe...). */
    public static class LdapException extends RuntimeException {
        private final Integer codigo;

        public LdapException(Integer codigo, String mensagem) {
            super(mensagem);
            this.codigo = codigo;
        }

        public Integer getCodigo() {
            return codigo;
        }
    }

    /**
     * Pedido da operação estendida Password Modify (RFC 3062), codificado em BER:
     * {@code SEQUENCE { userIdentity [0] OCTET STRING, newPasswd [2] OCTET STRING }}.
     */
    static final class PasswordModify implements ExtendedRequest {
        static final String OID = "1.3.6.1.4.1.4203.1.11.1";
        private final byte[] valor;

        PasswordModify(String dnUsuario, String novaSenha) {
            ByteArrayOutputStream conteudo = new ByteArrayOutputStream();
            escrever(conteudo, 0x80, dnUsuario.getBytes(StandardCharsets.UTF_8));
            escrever(conteudo, 0x82, novaSenha.getBytes(StandardCharsets.UTF_8));
            ByteArrayOutputStream sequencia = new ByteArrayOutputStream();
            escrever(sequencia, 0x30, conteudo.toByteArray());
            this.valor = sequencia.toByteArray();
        }

        private static void escrever(ByteArrayOutputStream saida, int etiqueta, byte[] dados) {
            saida.write(etiqueta);
            int tamanho = dados.length;
            if (tamanho < 128) {
                saida.write(tamanho);
            } else if (tamanho < 256) {
                saida.write(0x81);
                saida.write(tamanho);
            } else {
                saida.write(0x82);
                saida.write(tamanho >> 8);
                saida.write(tamanho & 0xFF);
            }
            saida.writeBytes(dados);
        }

        @Override
        public String getID() {
            return OID;
        }

        @Override
        public byte[] getEncodedValue() {
            return valor.clone();
        }

        @Override
        public ExtendedResponse createExtendedResponse(String id, byte[] berValue, int offset, int length) {
            return new ExtendedResponse() {
                @Override
                public String getID() {
                    return id;
                }

                @Override
                public byte[] getEncodedValue() {
                    return berValue;
                }
            };
        }
    }
}
