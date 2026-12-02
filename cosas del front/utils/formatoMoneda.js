export function formatearCLP(valor) {
  const numero = Number(valor ?? 0)
  return (Number.isFinite(numero) ? numero : 0).toLocaleString('es-CL', {
    style: 'currency',
    currency: 'CLP',
    maximumFractionDigits: 0,
  })
}