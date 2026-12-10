// Recalcula a divisão 50/30/20 enquanto a pessoa digita a renda. Nada sai da página.
(() => {
  const campo = document.getElementById('renda')
  const partes = document.querySelectorAll('[data-parte]')
  if (!campo || partes.length === 0) return

  const moeda = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL', maximumFractionDigits: 0 })
  const inteiro = new Intl.NumberFormat('pt-BR', { maximumFractionDigits: 0 })
  const LIMITE = 999999999

  const atualizar = () => {
    const digitos = campo.value.replace(/\D/g, '').slice(0, 9)
    const renda = Math.min(Number(digitos || 0), LIMITE)
    campo.value = digitos ? inteiro.format(renda) : ''
    partes.forEach((parte) => {
      parte.textContent = moeda.format(Math.round(renda * Number(parte.dataset.parte)))
    })
  }

  campo.addEventListener('input', atualizar)
})()
