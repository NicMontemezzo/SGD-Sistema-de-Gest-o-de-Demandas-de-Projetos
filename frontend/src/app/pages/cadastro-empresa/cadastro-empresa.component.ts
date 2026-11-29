import { Component, inject } from '@angular/core';
import { AbstractControl, FormBuilder, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EmpresaService } from '../../core/services/empresa.service';
import { NotificacaoService } from '../../core/services/notificacao.service';

/** 00.000.000/0000-00 enquanto digita. */
export function mascararCnpj(valor: string): string {
  const d = valor.replace(/\D/g, '').slice(0, 14);
  return d
    .replace(/^(\d{2})(\d)/, '$1.$2')
    .replace(/^(\d{2})\.(\d{3})(\d)/, '$1.$2.$3')
    .replace(/\.(\d{3})(\d)/, '.$1/$2')
    .replace(/(\d{4})(\d)/, '$1-$2');
}

/** (45) 99999-8888 ou (45) 3333-4444 enquanto digita. */
export function mascararTelefone(valor: string): string {
  const d = valor.replace(/\D/g, '').slice(0, 11);
  if (d.length <= 2) {
    return d.length ? `(${d}` : '';
  }
  const meio = d.length === 11 ? 5 : 4;
  const numero = d.slice(2);
  const fim = numero.length > meio ? `${numero.slice(0, meio)}-${numero.slice(meio)}` : numero;
  return `(${d.slice(0, 2)}) ${fim}`;
}

/** Mesma conta dos dígitos verificadores que o back-end faz (@CNPJ). */
export function cnpjValido(valor: string): boolean {
  const d = valor.replace(/\D/g, '');
  if (d.length !== 14 || /^(\d)\1+$/.test(d)) {
    return false;
  }
  const digito = (base: string): number => {
    let peso = base.length - 7;
    let soma = 0;
    for (const c of base) {
      soma += Number(c) * peso--;
      if (peso < 2) peso = 9;
    }
    const resto = soma % 11;
    return resto < 2 ? 0 : 11 - resto;
  };
  const primeiro = digito(d.slice(0, 12));
  const segundo = digito(d.slice(0, 12) + primeiro);
  return d.endsWith(`${primeiro}${segundo}`);
}

function validarCnpj(control: AbstractControl): ValidationErrors | null {
  return !control.value || cnpjValido(control.value) ? null : { cnpj: true };
}

/** Página pública: a empresa se cadastra e espera a coordenação aprovar para poder entrar. */
@Component({
  selector: 'app-cadastro-empresa',
  standalone: true,
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './cadastro-empresa.component.html',
  styleUrl: './cadastro-empresa.component.scss'
})
export class CadastroEmpresaComponent {
  private readonly fb = inject(FormBuilder);
  private readonly empresaService = inject(EmpresaService);
  private readonly notificacao = inject(NotificacaoService);
  private readonly router = inject(Router);

  readonly form = this.fb.nonNullable.group(
    {
      nome: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(150)]],
      cnpj: ['', [Validators.required, validarCnpj]],
      responsavel: ['', [Validators.required, Validators.minLength(3), Validators.maxLength(150)]],
      email: ['', [Validators.required, Validators.email, Validators.maxLength(150)]],
      telefone: ['', [Validators.required, Validators.pattern(/^\(\d{2}\) 9?\d{4}-\d{4}$/)]],
      senha: ['', [Validators.required, Validators.minLength(8), Validators.maxLength(72)]],
      confirmacao: ['', [Validators.required]]
    },
    { validators: (g: AbstractControl) => (g.value.senha === g.value.confirmacao ? null : { senhasDiferentes: true }) }
  );

  enviando = false;

  invalido(campo: string): boolean {
    const c = this.form.get(campo);
    return !!c && c.invalid && (c.dirty || c.touched);
  }

  get senhasDiferentes(): boolean {
    const confirmacao = this.form.controls.confirmacao;
    return this.form.hasError('senhasDiferentes') && (confirmacao.dirty || confirmacao.touched);
  }

  formatarCnpj(): void {
    this.form.controls.cnpj.setValue(mascararCnpj(this.form.controls.cnpj.value), { emitEvent: false });
  }

  formatarTelefone(): void {
    this.form.controls.telefone.setValue(mascararTelefone(this.form.controls.telefone.value), { emitEvent: false });
  }

  enviar(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.enviando = true;
    const { confirmacao, ...dados } = this.form.getRawValue();
    this.empresaService.cadastrar({ ...dados, email: dados.email.trim() }).subscribe({
      next: () => {
        this.notificacao.aviso(
          'Assim que a coordenação conferir os dados e aprovar o cadastro, entre com o e-mail e a senha informados.',
          'Cadastro enviado!'
        );
        this.router.navigate(['/login']);
      },
      // 400 (campos) e 409 (CNPJ ou e-mail já cadastrados) já aparecem pelo errorInterceptor
      error: () => (this.enviando = false)
    });
  }
}
