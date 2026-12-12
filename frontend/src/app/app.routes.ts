import { Routes } from '@angular/router';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    title: 'Keycloak Lab',
    loadComponent: () =>
      import('./features/inicio/inicio-page/inicio-page').then((m) => m.InicioPage),
  },
  {
    path: 'clients',
    title: 'Realms e clients · Keycloak Lab',
    loadComponent: () =>
      import('./features/clients/clients-page/clients-page').then((m) => m.ClientsPage),
  },
  {
    path: 'fluxo-codigo',
    title: 'Authorization Code + PKCE · Keycloak Lab',
    loadComponent: () =>
      import('./features/fluxo-codigo/fluxo-codigo-page/fluxo-codigo-page').then(
        (m) => m.FluxoCodigoPage,
      ),
  },
  {
    path: 'tokens',
    title: 'Anatomia dos tokens · Keycloak Lab',
    loadComponent: () =>
      import('./features/tokens/tokens-page/tokens-page').then((m) => m.TokensPage),
  },
  {
    path: 'servicos',
    title: 'Serviço a serviço · Keycloak Lab',
    loadComponent: () =>
      import('./features/servicos/servicos-page/servicos-page').then((m) => m.ServicosPage),
  },
  {
    path: 'dispositivo',
    title: 'Device Authorization Grant · Keycloak Lab',
    loadComponent: () =>
      import('./features/dispositivo/dispositivo-page/dispositivo-page').then(
        (m) => m.DispositivoPage,
      ),
  },
  {
    path: 'usuarios',
    title: 'Usuários, grupos e papéis · Keycloak Lab',
    loadComponent: () =>
      import('./features/usuarios/usuarios-page/usuarios-page').then((m) => m.UsuariosPage),
  },
  {
    path: 'federacao',
    title: 'Federação LDAP · Keycloak Lab',
    loadComponent: () =>
      import('./features/federacao/federacao-page/federacao-page').then((m) => m.FederacaoPage),
  },
  {
    path: 'autenticacao',
    title: 'Autenticação forte · Keycloak Lab',
    loadComponent: () =>
      import('./features/autenticacao/autenticacao-page/autenticacao-page').then(
        (m) => m.AutenticacaoPage,
      ),
  },
  {
    path: 'eventos',
    title: 'Sessões e eventos · Keycloak Lab',
    loadComponent: () =>
      import('./features/eventos/eventos-page/eventos-page').then((m) => m.EventosPage),
  },
  {
    path: 'console',
    title: 'Console da Admin API · Keycloak Lab',
    loadComponent: () =>
      import('./features/console/console-page/console-page').then((m) => m.ConsolePage),
  },
  { path: '**', redirectTo: '' },
];
