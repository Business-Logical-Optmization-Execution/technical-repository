import { ROTAS } from '@/shared/config'
import { Card, TituloPagina } from '@/shared/ui'
import { FormCadastroProduto } from '@/features/cadastrar-produto'
import estilos from './CadastrarProdutoPage.module.css'

export function CadastrarProdutoPage() {

    return (
        <div className={estilos.pagina}>
            <TituloPagina titulo="Cadastrar produto" admin voltarPara={ROTAS.inicio} />
            <Card>
                <FormCadastroProduto />
            </Card>
        </div>
    )
}
