import { useRef } from 'react'
import { Outlet } from 'react-router-dom'
import { useFocoAoTrocarDePagina } from '@/shared/lib'
import { Cabecalho } from '@/widgets/cabecalho'
import estilos from './LayoutAutenticado.module.css'

export function LayoutAutenticado() {

  // O <main> fica montado enquanto as páginas trocam dentro dele (Outlet).
  // Por isso é o lugar certo para mover o foco ao h1 de cada página nova.
  const refConteudo = useRef(null)
  useFocoAoTrocarDePagina(refConteudo)

  return (
    <>
      <Cabecalho />
      <main ref={refConteudo} className={estilos.conteudo}>
        <Outlet />
      </main>
    </>
  )
}
