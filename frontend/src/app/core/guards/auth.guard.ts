import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { Perfil } from '../../models/login.model';
import { AuthService } from '../services/auth.service';

export const authGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  const router = inject(Router);
  if (auth.autenticado()) {
    return true;
  }
  return router.createUrlTree(['/login']);
};

/** Tela de um perfil só: sem login vai para o login; com outro perfil volta para as demandas. */
export function perfilGuard(perfil: Perfil): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.autenticado()) {
      return router.createUrlTree(['/login']);
    }
    if (auth.perfil() !== perfil) {
      return router.createUrlTree(['/demandas']);
    }
    return true;
  };
}

export const adminGuard: CanActivateFn = perfilGuard('ADMIN');
export const empresaGuard: CanActivateFn = perfilGuard('EMPRESA');
