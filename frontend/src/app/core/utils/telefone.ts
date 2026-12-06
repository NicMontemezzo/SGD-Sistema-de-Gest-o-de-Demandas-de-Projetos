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
