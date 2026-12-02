package io.github.marcosfaria94.bolao.data

import io.github.marcosfaria94.bolao.domain.Autenticacao
import io.github.marcosfaria94.bolao.domain.CalculoRateio
import io.github.marcosfaria94.bolao.domain.Calendario
import io.github.marcosfaria94.bolao.domain.Concurso
import io.github.marcosfaria94.bolao.domain.Conferencia
import io.github.marcosfaria94.bolao.domain.Datas
import io.github.marcosfaria94.bolao.domain.Dinheiro
import io.github.marcosfaria94.bolao.domain.Especiais
import io.github.marcosfaria94.bolao.domain.Extra
import io.github.marcosfaria94.bolao.domain.Formato
import io.github.marcosfaria94.bolao.domain.LeituraComprovante
import io.github.marcosfaria94.bolao.domain.Mensagens
import io.github.marcosfaria94.bolao.domain.Modalidade
import io.github.marcosfaria94.bolao.domain.Palpite
import io.github.marcosfaria94.bolao.domain.PrecosDosConcursos
import io.github.marcosfaria94.bolao.domain.Volante
import io.github.marcosfaria94.bolao.domain.indices.ResultadoK
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

fun novoId(): String = UUID.randomUUID().toString()

val Aposta.palpite: Palpite get() = Palpite(numeros, trevos, extra, palpitesLoteca)

/**
 * Todas as regras de contabilidade do bolão, como funções puras sobre o [Estado].
 * Cada operação devolve um novo Estado; quem chama é que grava (Repositorio.atualizar).
 *
 * O registro só cresce: nenhum lançamento, aposta registrada, apuração ou comprovante
 * é alterado ou apagado depois de criado. Cada registro gera um [Comprovante] único.
 *
 * Desde a 0.10 a aposta e o rateio são registrados antes do comprovante (da Caixa e dos Pix):
 * enquanto esperam o comprovante e a conferência dele (aba Comprovantes), ainda podem ser
 * descartados; o comprovante do bolão sai na conferência. Desde a 0.36 a aposta não espera mais o
 * comprovante da Caixa: ela é feita no site da Caixa (o "Transcrever") e confirmada no app, que cria o
 * comprovante do bolão; anexar o comprovante da Caixa ficou opcional. No modo individual não há
 * comprovante nenhum e tudo pode ser excluído.
 */
object Operacoes {

    // ---------- consultas ----------

    fun saldo(e: Estado): Long = e.lancamentos.sumOf { it.valor }

    fun apostaFeitaEm(e: Estado, data: LocalDate): Boolean = e.apostas.any { it.registrada && it.dataAposta == data }

    fun rascunhos(e: Estado): List<Aposta> = e.apostas.filter { !it.registrada }.sortedByDescending { it.criadaEm }

    fun apostasDoMes(e: Estado, mes: YearMonth): List<Aposta> =
        e.apostas.filter { it.registrada && YearMonth.from(it.dataAposta) == mes }

    /**
     * Número que a próxima aposta registrada em [hoje] vai receber (Nº1 = primeira do mês). Depois de
     * uma aposta descartada (antes da conferência) pode sobrar um buraco: o próximo nunca repete um número.
     */
    fun proximoNumero(e: Estado, hoje: LocalDate): Int {
        val doMes = apostasDoMes(e, YearMonth.from(hoje))
        return maxOf(doMes.size, doMes.maxOfOrNull { it.numero } ?: 0) + 1
    }

    // ---------- a confirmar (desde a 0.36; de 0.10 a 0.35, esperando o comprovante da Caixa) ----------

    /**
     * Registrada e ainda não confirmada, sem o comprovante da Caixa: falta fazer a aposta no site da Caixa e confirmar
     * ([aprovarAposta]). Até a 0.35 ela esperava o comprovante da Caixa (que desde a 0.36 é opcional).
     */
    fun aguardandoComprovante(a: Aposta): Boolean = a.registrada && a.pendenteDeAnexo && a.comprovante == null

    /** Registrada, com o comprovante da Caixa anexado (opcional desde a 0.36), esperando a conferência (aprovação). */
    fun aguardandoConferencia(a: Aposta): Boolean = a.registrada && a.pendenteDeAnexo && a.comprovante != null

    /** Apostas a confirmar (sem o comprovante da Caixa), na ordem do registro. */
    fun apostasSemComprovante(e: Estado): List<Aposta> =
        e.apostas.filter { aguardandoComprovante(it) }.sortedWith(compareBy({ it.dataAposta }, { it.numero }, { it.criadaEm }))

    /** Apostas com o comprovante da Caixa anexado, esperando a conferência. */
    fun apostasParaConferir(e: Estado): List<Aposta> =
        e.apostas.filter { aguardandoConferencia(it) }.sortedWith(compareBy({ it.dataAposta }, { it.numero }, { it.criadaEm }))

    /** Todos os integrantes já têm o comprovante do Pix no rateio. */
    fun pixCompletos(e: Estado, r: Rateio): Boolean = e.pessoas.all { r.pix.containsKey(it.id) }

    /** Rateios esperando os comprovantes dos Pix (algum integrante ainda sem). */
    fun rateiosSemPix(e: Estado): List<Rateio> = e.rateios.filter { it.pendenteDeAnexo && !pixCompletos(e, it) }

    /** Rateios com todos os Pix anexados, esperando a conferência. */
    fun rateiosParaConferir(e: Estado): List<Rateio> = e.rateios.filter { it.pendenteDeAnexo && pixCompletos(e, it) }

    /** Apostas e rateios do mês [mes] que ainda esperam comprovante ou conferência. */
    fun pendentesDeAnexo(e: Estado, mes: YearMonth): Int =
        e.apostas.count { it.registrada && it.pendenteDeAnexo && YearMonth.from(it.dataAposta) == mes } +
            e.rateios.count { it.pendenteDeAnexo && YearMonth.from(it.data) == mes }

    /** Número da aposta: o registrado, ou o que um rascunho receberia se fosse registrado em [hoje]. */
    fun numeroDe(e: Estado, a: Aposta, hoje: LocalDate): Int = if (a.registrada) a.numero else proximoNumero(e, hoje)

    /** Número do próximo aporte com data em [data] (Nº1 = primeiro aporte do mês; recomeça a cada mês). */
    fun proximoNumeroAporte(e: Estado, data: LocalDate): Int =
        e.lancamentos.count { it.tipo == TipoLancamento.APORTE && YearMonth.from(it.data) == YearMonth.from(data) } + 1

    /** Número do próximo rateio registrado em [hoje] (Nº1 = primeiro rateio do mês; recomeça a cada mês). */
    fun proximoNumeroRateio(e: Estado, hoje: LocalDate): Int {
        val mes = YearMonth.from(hoje)
        val lancados = e.lancamentos.count { it.tipo == TipoLancamento.RATEIO && YearMonth.from(it.data) == mes }
        val maior = e.rateios.filter { YearMonth.from(it.data) == mes }.maxOfOrNull { it.numeroNoMes } ?: 0
        return maxOf(lancados, maior) + 1
    }

    /**
     * Nº do lançamento no mês, como nos comprovantes: o da aposta (aposta e prêmio), o do aporte e o
     * do rateio, na ordem em que foram registrados no mês. null nos outros lançamentos.
     */
    fun numeroNoMes(e: Estado, l: Lancamento): Int? {
        fun posicao(tipo: TipoLancamento): Int? {
            val doMes = e.lancamentos.filter { it.tipo == tipo && YearMonth.from(it.data) == YearMonth.from(l.data) }
            return doMes.indexOfFirst { it.id == l.id }.takeIf { it >= 0 }?.plus(1)
        }
        return when (l.tipo) {
            TipoLancamento.APOSTA, TipoLancamento.PREMIO ->
                l.apostaId?.let { id -> e.apostas.firstOrNull { it.id == id } }?.numero?.takeIf { it > 0 }
            TipoLancamento.APORTE -> posicao(TipoLancamento.APORTE)
            TipoLancamento.RATEIO ->
                e.rateios.firstOrNull { it.numero == l.rateioNumero }?.numeroNoMes?.takeIf { it > 0 } ?: posicao(TipoLancamento.RATEIO)
            else -> null
        }
    }

    fun aportesDoMes(e: Estado, mes: YearMonth): Long =
        e.lancamentos.filter { it.tipo == TipoLancamento.APORTE && YearMonth.from(it.data) == mes }.sumOf { it.valor }

    fun aporteMensalRegistrado(e: Estado, mes: YearMonth): Boolean =
        e.lancamentos.any { it.tipo == TipoLancamento.APORTE && !it.eventual && YearMonth.from(it.data) == mes }

    /**
     * O aporte mensal de [mes] é cobrado? A partir do mês escolhido no cadastro; sem essa
     * escolha, no mês do cadastro só se ele foi feito no dia 1º.
     */
    fun aporteMensalDevido(e: Estado, mes: YearMonth): Boolean {
        e.inicioAportes?.let { inicio -> runCatching { YearMonth.parse(inicio) }.getOrNull()?.let { return !mes.isBefore(it) } }
        val cadastro = e.cadastradoEm ?: return true
        val mesCadastro = YearMonth.from(cadastro)
        return mes.isAfter(mesCadastro) || (mes == mesCadastro && cadastro.dayOfMonth == 1)
    }

    fun aporteMensalPendente(e: Estado, hoje: LocalDate): Boolean {
        val mes = YearMonth.from(hoje)
        return e.cadastroConcluido && aporteMensalDevido(e, mes) && !aporteMensalRegistrado(e, mes)
    }

    /** Aporte mensal do grupo (o valor de Ajustes × integrantes). */
    fun valorAporteMensal(e: Estado): Long = e.config.aporteMensal * e.pessoas.size.coerceAtLeast(1)

    /** Saldo no fim do mês anterior a [mes]. O saldo inicial do cadastro conta como "anterior". */
    fun saldoAnterior(e: Estado, mes: YearMonth): Long = e.lancamentos.filter {
        it.data.isBefore(mes.atDay(1)) || (it.tipo == TipoLancamento.SALDO_INICIAL && YearMonth.from(it.data) == mes)
    }.sumOf { it.valor }

    fun rendimentoDoMes(e: Estado, mes: YearMonth): Long =
        e.lancamentos.filter { it.tipo == TipoLancamento.RENDIMENTO && YearMonth.from(it.data) == mes }.sumOf { it.valor }

    private val TIPOS_DO_EXTRATO = setOf(
        TipoLancamento.APORTE, TipoLancamento.APOSTA, TipoLancamento.PREMIO, TipoLancamento.RATEIO,
        TipoLancamento.COMPLEMENTO, TipoLancamento.DIVISAO_FINAL,
    )

    fun ordenados(lista: List<Lancamento>): List<Lancamento> = lista.sortedWith(compareBy<Lancamento>({ it.data }, { it.criadoEm }))

    /** Movimentações do mês, na ordem em que aconteceram, no formato do EXTRATO. */
    fun movimentosDoMes(e: Estado, mes: YearMonth): List<Mensagens.Movimento> =
        ordenados(e.lancamentos.filter { YearMonth.from(it.data) == mes && it.tipo in TIPOS_DO_EXTRATO })
            .map { l ->
                val aposta = l.apostaId?.let { id -> e.apostas.firstOrNull { it.id == id } }
                when (l.tipo) {
                    TipoLancamento.APORTE -> Mensagens.Movimento(l.data, Mensagens.Categoria.APORTE, Mensagens.descricaoAporte(), l.valor)
                    TipoLancamento.COMPLEMENTO -> Mensagens.Movimento(l.data, Mensagens.Categoria.APORTE, "COMPLEMENTO ADM.", l.valor)
                    TipoLancamento.APOSTA -> Mensagens.Movimento(
                        l.data, Mensagens.Categoria.APOSTA,
                        aposta?.let { Mensagens.descricaoAposta(it.numero, it.modalidade) } ?: "APOSTA", l.valor,
                    )
                    TipoLancamento.PREMIO -> Mensagens.Movimento(
                        l.data, Mensagens.Categoria.PREMIO,
                        aposta?.let { Mensagens.descricaoPremio(it.numero, it.modalidade) } ?: "PRÊMIO", l.valor,
                    )
                    TipoLancamento.DIVISAO_FINAL -> Mensagens.Movimento(l.data, Mensagens.Categoria.RATEIO, "DIVISÃO FINAL", l.valor)
                    else -> Mensagens.Movimento(l.data, Mensagens.Categoria.RATEIO, Mensagens.descricaoRateio(), l.valor)
                }
            }

    fun textoExtrato(e: Estado, mes: YearMonth): String =
        Mensagens.extrato(mes, saldoAnterior(e, mes), rendimentoDoMes(e, mes), movimentosDoMes(e, mes))

    /** Descrição curta de um lançamento, para as listas do app ("APOSTA Nº05 LM"). */
    fun descricao(e: Estado, l: Lancamento): String {
        val aposta = l.apostaId?.let { id -> e.apostas.firstOrNull { it.id == id } }
        fun n(v: Int) = v.toString().padStart(2, '0')
        return when (l.tipo) {
            TipoLancamento.SALDO_INICIAL -> "SALDO INICIAL"
            TipoLancamento.APORTE -> if (l.eventual) "APORTE ADICIONAL" else "APORTE"
            TipoLancamento.APOSTA -> aposta?.let { "APOSTA Nº${n(it.numero)} ${it.modalidade.sigla}" } ?: "APOSTA"
            TipoLancamento.PREMIO -> aposta?.let { "PRÊMIO Nº${n(it.numero)} ${it.modalidade.sigla}" } ?: "PRÊMIO"
            TipoLancamento.RATEIO -> "RATEIO"
            TipoLancamento.RENDIMENTO -> "RENDIMENTO"
            TipoLancamento.COMPLEMENTO -> "COMPLEMENTO DO ADM."
            TipoLancamento.DIVISAO_FINAL -> "DIVISÃO FINAL"
        }
    }

    /** O que foi apostado, para as linhas "NÚMEROS: ..." do bloco da aposta. */
    fun jogoDe(a: Aposta): Mensagens.Jogo = Mensagens.Jogo(
        numeros = a.numeros,
        trevos = a.trevos,
        extra = a.extra,
        palpitesLoteca = a.palpitesLoteca,
        bilheteFederal = a.bilheteFederal,
        fracoesFederal = a.fracoesFederal,
    )

    /** Bloco APOSTA do termo, com o saldo de antes da aposta. */
    private fun blocoAposta(e: Estado, a: Aposta, hoje: LocalDate, saldoAtual: Long): String = Mensagens.aposta(
        numero = numeroDe(e, a, hoje),
        dataAposta = if (a.registrada) a.dataAposta else hoje,
        modalidade = a.modalidade,
        concurso = a.concurso,
        premioEstimado = a.premioEstimado,
        dataSorteio = a.dataSorteio,
        jogo = jogoDe(a),
        saldoAtual = saldoAtual,
        valor = a.valor,
    )

    /** Saldo logo antes do lançamento de [tipo] ligado à aposta [apostaId]. */
    fun saldoAntesDe(e: Estado, apostaId: String, tipo: TipoLancamento): Long {
        val l = e.lancamentos.firstOrNull { it.apostaId == apostaId && it.tipo == tipo } ?: return saldo(e)
        return saldoAntesDoLancamento(e, l)
    }

    /** Saldo logo antes do lançamento [l] (os lançamentos registrados antes dele). */
    fun saldoAntesDoLancamento(e: Estado, l: Lancamento): Long = e.lancamentos.filter { it.criadoEm < l.criadoEm }.sumOf { it.valor }

    // ---------- provisionado e extra ----------

    data class Provisao(
        val apostasRestantes: Int,
        val valorPorAposta: Long,
        val aportesDoMes: Long,
        /** Valor ainda necessário para as apostas que faltam no mês, nunca acima dos aportes do mês. */
        val provisionado: Long,
    )

    fun provisao(e: Estado, hoje: LocalDate): Provisao {
        val dias = e.parametros.dias
        val mes = YearMonth.from(hoje)
        val aportes = aportesDoMes(e, mes)
        if (dias.isEmpty()) {
            // Sem dia definido (desde a 0.22): não há apostas programadas a contar. Fica reservado o que
            // ainda sobra dos aportes do mês depois das apostas já feitas nele.
            val gasto = apostasDoMes(e, mes).sumOf { it.valor }
            return Provisao(0, 0, aportes, (maxOf(aportes, 0) - gasto).coerceAtLeast(0))
        }
        val restantes = Calendario.apostasRestantesNoMes(hoje, apostaFeitaEm(e, hoje), dias)
        // As apostas do mês: os dias do calendário que o mês tem (o 31 não conta em abril).
        val noMes = Calendario.diasProgramados(mes, dias).size.coerceAtLeast(1)
        val porAposta = CalculoRateio.valorPorAposta(e.config.aporteMensal, e.pessoas.size.coerceAtLeast(1), noMes)
        return Provisao(restantes, porAposta, aportes, CalculoRateio.provisionado(restantes, porAposta, aportes))
    }

    /** Extra = Saldo Líquido − Provisionado (o que pode ser rateado). Pode ser negativo. */
    fun extra(e: Estado, hoje: LocalDate): Long = saldo(e) - provisao(e, hoje).provisionado

    // ---------- comprovantes ----------

    fun nomeImagem(tipo: TipoComprovante, id: String): String = "recibo-${tipo.name.lowercase()}-${id.take(8)}.png"

    /** Partes do registro que entram no código de autenticação. */
    fun partesAutenticacao(c: Comprovante): List<String> =
        listOf(c.tipo.name, c.titulo, c.texto, c.data.toString(), c.criadoEm.toString()) +
            c.anexos.map { "${it.nome}:${it.sha256.orEmpty()}" }

    private fun novoComprovante(
        e: Estado,
        tipo: TipoComprovante,
        titulo: String,
        texto: String,
        data: LocalDate,
        agora: Long,
        anexos: List<Arquivo> = emptyList(),
        envioDispensado: Boolean = false,
        apostaId: String? = null,
        rateioNumero: Int? = null,
        mes: String? = null,
    ): Comprovante {
        val id = novoId()
        val rascunho = Comprovante(
            id = id, tipo = tipo, titulo = titulo, texto = texto, data = data, criadoEm = agora,
            imagem = Arquivo(nomeImagem(tipo, id), nomeImagem(tipo, id), "image/png", agora),
            // No bolão informal (desde a 0.22) nada é enviado ao grupo: o comprovante fica só no app.
            anexos = anexos, autenticacao = "", envioDispensado = envioDispensado || e.informal,
            apostaId = apostaId, rateioNumero = rateioNumero, mes = mes,
        )
        return rascunho.copy(autenticacao = Autenticacao.calcular(e.comprovantes.lastOrNull()?.autenticacao, partesAutenticacao(rascunho)))
    }

    /** Índice do primeiro comprovante cuja autenticação não confere (null = corrente íntegra). */
    fun primeiraAutenticacaoQuebrada(e: Estado): Int? {
        var anterior: String? = null
        e.comprovantes.forEachIndexed { i, c ->
            if (Autenticacao.calcular(anterior, partesAutenticacao(c)) != c.autenticacao) return i
            anterior = c.autenticacao
        }
        return null
    }

    fun comprovantesPendentesDeEnvio(e: Estado): List<Comprovante> =
        e.comprovantes.filter { !it.envioDispensado && !e.enviado(it) }

    fun registrarEnvio(e: Estado, comprovanteId: String, agora: Long): Estado {
        require(e.comprovantes.any { it.id == comprovanteId }) { "Comprovante não encontrado." }
        return e.copy(envios = e.envios + Envio(comprovanteId, agora))
    }

    /** Comprovante que registrou um lançamento (o do extrato, para o rendimento do mês). */
    fun comprovanteDoLancamento(e: Estado, l: Lancamento): Comprovante? = when (l.tipo) {
        TipoLancamento.APORTE -> e.comprovantes.firstOrNull { it.tipo == TipoComprovante.APORTE && it.criadoEm == l.criadoEm }
        TipoLancamento.APOSTA -> e.comprovantes.lastOrNull { it.tipo == TipoComprovante.APOSTA && it.apostaId == l.apostaId }
        TipoLancamento.PREMIO -> e.comprovantes.lastOrNull { it.tipo == TipoComprovante.APURACAO && it.apostaId == l.apostaId }
        TipoLancamento.RATEIO -> e.comprovantes.lastOrNull { it.tipo == TipoComprovante.RATEIO && it.rateioNumero == l.rateioNumero }
        TipoLancamento.RENDIMENTO -> e.comprovantes.lastOrNull { it.tipo == TipoComprovante.EXTRATO && it.mes == YearMonth.from(l.data).toString() }
        TipoLancamento.COMPLEMENTO, TipoLancamento.DIVISAO_FINAL -> e.comprovantes.lastOrNull { it.tipo == TipoComprovante.EXTINCAO }
        TipoLancamento.SALDO_INICIAL -> null
    }

    fun comprovanteDaAposta(e: Estado, a: Aposta): Comprovante? =
        e.comprovantes.lastOrNull { it.tipo == TipoComprovante.APOSTA && it.apostaId == a.id }

    fun comprovanteDaApuracao(e: Estado, a: Aposta): Comprovante? =
        e.comprovantes.lastOrNull { it.tipo == TipoComprovante.APURACAO && it.apostaId == a.id }

    // ---------- aporte ----------

    /** Prévia do bloco APORTE (o saldo atual é o de agora; o número é o que o aporte vai receber). */
    fun textoAporte(e: Estado, data: LocalDate, valor: Long, adicional: Boolean): String =
        Mensagens.aporte(proximoNumeroAporte(e, data), data, saldo(e), valor, adicional)

    /** Título do próximo aporte com data em [data] ("APORTE Nº 1 - 01/06/2026"). */
    fun tituloAporte(e: Estado, data: LocalDate): String = Mensagens.tituloAporte(proximoNumeroAporte(e, data), data)

    /** Aporte mensal: valor de Ajustes, no dia 1º do mês, só registrado (sem mensagem). */
    fun registrarAporteMensal(e: Estado, hoje: LocalDate, agora: Long): Estado {
        val mes = YearMonth.from(hoje)
        require(!aporteMensalRegistrado(e, mes)) { "O aporte mensal de ${Datas.mesAno(mes)} já foi registrado." }
        return registrarAporte(e, mes.atDay(1), valorAporteMensal(e), eventual = false, agora = agora)
    }

    /** Aporte adicional (com a concordância dos 3, registrada no grupo): data e valor livres. */
    fun registrarAporteAdicional(e: Estado, data: LocalDate, valor: Long, agora: Long): Estado =
        registrarAporte(e, data, valor, eventual = true, agora = agora)

    private fun registrarAporte(e: Estado, data: LocalDate, valor: Long, eventual: Boolean, agora: Long): Estado {
        require(valor > 0) { "Informe o valor do aporte." }
        require(!mesFechado(e, YearMonth.from(data))) { "O extrato de ${Datas.mesAno(YearMonth.from(data))} já foi fechado." }
        // Nº do aporte no mês (recomeça a cada mês), como no termo.
        val numero = proximoNumeroAporte(e, data)
        val texto = Mensagens.aporte(numero, data, saldo(e), valor, adicional = eventual)
        val lanc = Lancamento(id = novoId(), data = data, criadoEm = agora, tipo = TipoLancamento.APORTE, valor = valor, eventual = eventual)
        val c = novoComprovante(
            e, TipoComprovante.APORTE, Mensagens.tituloAporte(numero, data), texto, data, agora,
            envioDispensado = !eventual,
        )
        return e.copy(lancamentos = e.lancamentos + lanc, comprovantes = e.comprovantes + c)
    }

    // ---------- aposta ----------

    fun salvarRascunho(e: Estado, a: Aposta): Estado {
        require(!a.registrada) { "A aposta já foi registrada." }
        val atual = e.apostas.firstOrNull { it.id == a.id }
        require(atual == null || !atual.registrada) { "A aposta já foi registrada." }
        return e.copy(apostas = if (atual != null) e.apostas.map { if (it.id == a.id) a else it } else e.apostas + a)
    }

    fun excluirRascunho(e: Estado, id: String): Estado =
        e.copy(apostas = e.apostas.filterNot { it.id == id && !it.registrada })

    /** Bloco APOSTA. Para aposta já registrada, vale o comprovante (saldo de antes dela). */
    fun textoAposta(e: Estado, a: Aposta, hoje: LocalDate): String =
        comprovanteDaAposta(e, a)?.texto ?: run {
            val saldoAntes = if (a.registrada) saldoAntesDe(e, a.id, TipoLancamento.APOSTA) else saldo(e)
            blocoAposta(e, a, hoje, saldoAntes)
        }

    fun tituloAposta(e: Estado, a: Aposta, hoje: LocalDate): String =
        Mensagens.tituloAposta(numeroDe(e, a, hoje), if (a.registrada) a.dataAposta else hoje)

    /** Uma diferença entre a aposta do app e o comprovante da Caixa. */
    data class Divergencia(val campo: String, val noApp: String, val naCaixa: String)

    /**
     * Compara a aposta com o que foi lido no comprovante da Caixa. Só entra o que a leitura
     * conseguiu com segurança (o resto da leitura fica null e não conta).
     */
    fun divergencias(a: Aposta, l: LeituraComprovante.Lida): List<Divergencia> = buildList {
        val m = a.modalidade
        fun nums(v: List<Int>) = if (m.formato == Formato.COLUNAS) v.joinToString(" ") else v.sorted().joinToString(" ") { m.rotulo(it) }
        l.concurso?.takeIf { it != a.concurso }?.let { add(Divergencia("Concurso", a.concurso.toString(), it.toString())) }
        l.numeros?.let { lidos ->
            val iguais = if (m.formato == Formato.COLUNAS) lidos == a.numeros else lidos.sorted() == a.numeros.sorted()
            if (!iguais) add(Divergencia("Números", nums(a.numeros), nums(lidos)))
        }
        l.trevos?.takeIf { it.sorted() != a.trevos.sorted() }?.let { add(Divergencia("Trevos", a.trevos.sorted().joinToString(" "), it.joinToString(" "))) }
        l.extra?.takeIf { !Conferencia.mesmoNome(it, a.extra) }?.let {
            add(Divergencia(if (m.extra == Extra.MES_DE_SORTE) "Mês de Sorte" else "Time do Coração", a.extra ?: "—", it))
        }
        l.palpitesLoteca?.takeIf { it != a.palpitesLoteca }?.let { add(Divergencia("Palpites", a.palpitesLoteca.joinToString(" "), it.joinToString(" "))) }
        l.bilhete?.takeIf { it.filter(Char::isDigit) != a.bilheteFederal.orEmpty().filter(Char::isDigit) }?.let {
            add(Divergencia("Bilhete", a.bilheteFederal.orEmpty(), it))
        }
    }

    /** A aposta como está no comprovante da Caixa (o que foi lido com segurança). */
    fun ajustarPeloComprovante(a: Aposta, l: LeituraComprovante.Lida): Aposta = a.copy(
        concurso = l.concurso ?: a.concurso,
        numeros = l.numeros ?: a.numeros,
        trevos = l.trevos ?: a.trevos,
        extra = l.extra ?: a.extra,
        palpitesLoteca = l.palpitesLoteca ?: a.palpitesLoteca,
        bilheteFederal = l.bilhete ?: a.bilheteFederal,
    )

    /**
     * Registra a aposta: dá o número do mês, marca como registrada e desconta do saldo. No bolão, a
     * aposta fica esperando a confirmação (desde a 0.36; até a 0.35, o comprovante da Caixa e a
     * conferência), que cria o comprovante do bolão ([aprovarAposta]); até lá ela pode ser descartada
     * ([descartarAposta]). No modo individual não há comprovante: a aposta já fica valendo.
     */
    fun registrarAposta(e: Estado, id: String, hoje: LocalDate, agora: Long): Estado {
        val a = e.apostas.first { it.id == id }
        require(!a.registrada) { "A aposta já foi registrada." }
        require(a.valor > 0) { "Informe o valor da aposta." }
        require(a.concurso > 0) { "Informe o número do concurso." }
        val numero = proximoNumero(e, hoje)
        val registrada = a.copy(
            numero = numero, dataAposta = hoje, eventual = false, registrada = true,
            pendenteDeAnexo = !e.individual,
            comprovante = if (e.individual) null else a.comprovante,
        )
        val lanc = Lancamento(
            id = novoId(), data = hoje, criadoEm = agora, tipo = TipoLancamento.APOSTA, valor = -a.valor, apostaId = id,
        )
        return e.copy(apostas = e.apostas.map { if (it.id == id) registrada else it }, lancamentos = e.lancamentos + lanc)
    }

    /**
     * A aposta espelho da Lotomania (desde a 0.20): uma aposta nova, ainda não registrada, no mesmo
     * concurso e com o mesmo valor da [original], com os números que ficaram de fora dela.
     */
    fun apostaEspelho(original: Aposta, agora: Long): Aposta = original.copy(
        id = novoId(),
        numero = 0,
        numeros = Volante.espelho(original.modalidade, original.numeros),
        espelho = false,
        registrada = false,
        comprovante = null,
        apuracao = null,
        pendenteDeAnexo = false,
        notasDoAnexo = emptyList(),
        criadaEm = agora,
    )

    /**
     * Registra a aposta [id] e, se ela pede a aposta espelho (Lotomania com [Aposta.espelho]), registra
     * também a espelho, logo depois (o número seguinte do mês). Devolve o estado e a espelho registrada
     * (null = sem espelho).
     */
    fun registrarComEspelho(e: Estado, id: String, hoje: LocalDate, agora: Long): Pair<Estado, Aposta?> {
        val a = e.apostas.first { it.id == id }
        val comUma = registrarAposta(e, id, hoje, agora)
        if (!a.espelho || !Volante.temEspelho(a.modalidade)) return comUma to null
        require(a.numeros.size == a.modalidade.qtdAposta) { "Complete o volante antes da aposta espelho." }
        val espelho = apostaEspelho(a, agora + 1)
        val comAsDuas = registrarAposta(salvarRascunho(comUma, espelho), espelho.id, hoje, agora + 1)
        return comAsDuas to comAsDuas.apostas.first { it.id == espelho.id }
    }

    // ---------- teimosinha (desde a 0.22) ----------

    /** A teimosinha vai de 2 a [MAXIMO_DA_TEIMOSINHA] concursos seguidos. */
    const val MAXIMO_DA_TEIMOSINHA = 24

    /** A modalidade tem teimosinha (a Loteca muda de jogos e a Federal de bilhete a cada concurso). */
    fun temTeimosinha(m: Modalidade): Boolean = m.formato != Formato.LOTECA && m.formato != Formato.FEDERAL

    /**
     * A aposta [a] aceita a teimosinha: a modalidade tem ([temTeimosinha]) e o concurso dela não é um concurso
     * especial (desde a 0.28: Mega da Virada, Quina de São João... têm volante próprio, sem a teimosinha).
     */
    fun aceitaTeimosinha(a: Aposta): Boolean = temTeimosinha(a.modalidade) && Especiais.doConcurso(a.modalidade, a.concurso) == null

    /** Em quantos concursos seguidos a aposta [a] (ainda não registrada) vai valer: 1 = só no dela. */
    fun concursosDaTeimosinha(a: Aposta): Int =
        if (!aceitaTeimosinha(a)) 1 else a.teimosinha.coerceIn(1, MAXIMO_DA_TEIMOSINHA)

    /** Quantas apostas o registro de [a] vai fazer: uma por concurso da teimosinha, vezes 2 com a aposta espelho. */
    fun apostasDoRegistro(a: Aposta): Int = concursosDaTeimosinha(a) * (if (a.espelho && Volante.temEspelho(a.modalidade)) 2 else 1)

    /** O rascunho como ele vai ser registrado: com a teimosinha desligada nos Parâmetros, só no concurso dele. */
    fun comoVaiSerRegistrado(e: Estado, a: Aposta): Aposta = if (e.parametros.teimosinha && aceitaTeimosinha(a)) a else a.copy(teimosinha = 0)

    /**
     * Registra de uma vez os rascunhos [ids] (desde a 0.44, o "Registrar em lote" da tela dos Rascunhos), na ordem dada,
     * cada um como o "Registrar aposta" do volante (com a espelho e os concursos da teimosinha; com a teimosinha desligada
     * nos Parâmetros, só no concurso dele). Os que já foram registrados ou não existem mais ficam de fora. Devolve o estado
     * e as apostas registradas, em ordem.
     */
    fun registrarEmLote(e: Estado, ids: List<String>, hoje: LocalDate, agora: Long): Pair<Estado, List<Aposta>> {
        var est = e
        val feitas = mutableListOf<Aposta>()
        ids.forEachIndexed { i, id ->
            val a = est.apostas.firstOrNull { it.id == id && !it.registrada } ?: return@forEachIndexed
            val final = comoVaiSerRegistrado(est, a)
            val (x, lista) = registrarTudo(salvarRascunho(est, final), final.id, hoje, agora + i * 100L)
            est = x
            feitas += lista
        }
        return est to feitas
    }

    /**
     * Registra a aposta [id] com tudo o que ela pede (desde a 0.22): a aposta espelho da Lotomania e a
     * teimosinha, que vira uma aposta por concurso (o da aposta e os seguintes), cada uma com o seu
     * número no mês, a sua apuração e o seu comprovante. As dos concursos seguintes ficam sem o dia do
     * sorteio e sem o prêmio estimado até a Caixa divulgar. Devolve o estado e as apostas registradas, em ordem.
     */
    fun registrarTudo(e: Estado, id: String, hoje: LocalDate, agora: Long): Pair<Estado, List<Aposta>> {
        val original = e.apostas.first { it.id == id }
        val n = concursosDaTeimosinha(original)
        var est = e
        val ids = mutableListOf<String>()
        var t = agora
        for (i in 0 until n) {
            val alvo = if (i == 0) {
                val marcada = if (n > 1) original.copy(teimosinha = n, teimosinhaOrdem = 1, teimosinhaDe = id) else original.copy(teimosinha = 0)
                est = salvarRascunho(est, marcada)
                id
            } else {
                val copia = original.copy(
                    id = novoId(), numero = 0, concurso = original.concurso + i, dataSorteio = null, premioEstimado = null,
                    criadaEm = t, teimosinha = n, teimosinhaOrdem = i + 1, teimosinhaDe = id, indices = null,
                    comprovante = null, registrada = false, apuracao = null, pendenteDeAnexo = false, notasDoAnexo = emptyList(),
                )
                est = salvarRascunho(est, copia)
                copia.id
            }
            val (novo, espelho) = registrarComEspelho(est, alvo, hoje, t)
            est = novo
            ids += alvo
            espelho?.let { ids += it.id }
            t += 2
        }
        return est to ids.map { i -> est.apostas.first { it.id == i } }
    }

    /** As apostas da mesma teimosinha da aposta [a] (ela também), na ordem dos concursos. */
    fun daMesmaTeimosinha(e: Estado, a: Aposta): List<Aposta> =
        if (!a.ehTeimosinha) listOf(a) else e.apostas.filter { it.teimosinhaDe == a.teimosinhaDe }.sortedWith(compareBy({ it.teimosinhaOrdem }, { it.numero }))

    /**
     * Guarda nas apostas registradas, ainda sem o resultado, o k1, o k2 e as odds do concurso delas
     * (desde a 0.21), quando os índices de agora ([itens]) são desse concurso. A aposta que já tem os
     * seus não muda. Sem nada a guardar, devolve o mesmo estado. Desde a 0.33, a aposta de um concurso especial
     * anunciado à parte guarda o k1 e o k2 dele ([especial]: a média dos últimos especiais).
     */
    fun guardarIndices(
        e: Estado,
        itens: Map<Modalidade, Indices.Item>,
        especial: (Modalidade, Int) -> ResultadoK? = { _, _ -> null },
    ): Estado {
        var mudou = false
        val apostas = e.apostas.map { a ->
            if (!a.registrada || a.indices != null || a.apuracao != null) return@map a
            val item = itens[a.modalidade] ?: return@map a
            val k = item.k?.takeIf { it.numero == a.concurso }
                ?: especial(a.modalidade, a.concurso)?.takeIf { it.k1 != null }
                ?: return@map a
            mudou = true
            a.copy(indices = IndicesDaAposta(k1 = k.k1, k2 = k.k2, odds = item.odds, especial = k.especial))
        }
        return if (mudou) e.copy(apostas = apostas) else e
    }

    /**
     * Registro com o comprovante da Caixa já anexado e conferido na hora (dados de exemplo e testes):
     * registra e aprova de uma vez, como até a 0.9.
     */
    fun registrarApostaComComprovante(e: Estado, id: String, hoje: LocalDate, agora: Long): Estado {
        requireNotNull(e.apostas.first { it.id == id }.comprovante) { "Anexe o comprovante da Caixa." }
        return aprovarAposta(registrarAposta(e, id, hoje, agora), id, agora)
    }

    /**
     * Anexa o comprovante da Caixa a uma aposta que espera por ele. [ajustada]: a aposta como está no
     * comprovante (os números e o concurso lidos), quando são diferentes dos do app; [notas]: o que
     * mudou ou não deu para ler, para a conferência.
     */
    fun anexarNaAposta(e: Estado, id: String, arquivo: Arquivo, ajustada: Aposta? = null, notas: List<String> = emptyList()): Estado {
        val a = e.apostas.first { it.id == id }
        require(a.registrada && a.pendenteDeAnexo) { "Esta aposta não espera comprovante." }
        val base = ajustada?.takeIf { it.id == id } ?: a
        // O comprovante mudou o jogo: guarda como era, para o "tirar o comprovante" desfazer (desde a 0.22).
        val antes = a.antesDoAnexo ?: jogoDaAposta(a).takeIf { it != jogoDaAposta(base) }
        return e.copy(apostas = e.apostas.map { if (it.id == id) base.copy(comprovante = arquivo, notasDoAnexo = notas, antesDoAnexo = antes) else it })
    }

    /** O jogo da aposta (o que o comprovante da Caixa pode mudar). */
    fun jogoDaAposta(a: Aposta): JogoDaAposta =
        JogoDaAposta(a.concurso, a.dataSorteio, a.premioEstimado, a.numeros, a.trevos, a.extra, a.palpitesLoteca, a.bilheteFederal, a.valor)

    private fun Aposta.comoAntesDoAnexo(): Aposta {
        val j = antesDoAnexo
        val base = if (j == null) this else copy(
            concurso = j.concurso, dataSorteio = j.dataSorteio, premioEstimado = j.premioEstimado, numeros = j.numeros,
            trevos = j.trevos, extra = j.extra, palpitesLoteca = j.palpitesLoteca, bilheteFederal = j.bilheteFederal, valor = j.valor,
        )
        return base.copy(comprovante = null, notasDoAnexo = emptyList(), antesDoAnexo = null)
    }

    /** O dia do sorteio e o prêmio do concurso da aposta (que mudou pelo comprovante da Caixa), antes da conferência. */
    fun ajustarSorteio(e: Estado, id: String, data: LocalDate?, premio: Long?): Estado = e.copy(
        apostas = e.apostas.map { a ->
            if (a.id == id && a.pendenteDeAnexo) a.copy(dataSorteio = data ?: a.dataSorteio, premioEstimado = premio ?: a.premioEstimado) else a
        },
    )

    /**
     * Tira o comprovante da Caixa anexado (na conferência): a aposta volta a esperar o comprovante e,
     * se ele tinha mudado o jogo, volta a ser como era antes dele (até a 0.21 a mudança ficava: anexar
     * de novo "dava certo" com o jogo já trocado). O mesmo arquivo em outras apostas que esperam a
     * conferência (uma teimosinha, um comprovante com vários jogos) sai delas também.
     */
    fun desanexarDaAposta(e: Estado, id: String): Estado {
        val a = e.apostas.first { it.id == id }
        require(aguardandoConferencia(a)) { "Esta aposta já foi conferida." }
        val arquivo = a.comprovante?.nome
        return e.copy(
            apostas = e.apostas.map {
                if (it.id == id || (aguardandoConferencia(it) && it.comprovante?.nome == arquivo)) it.comoAntesDoAnexo() else it
            },
        )
    }

    /**
     * A confirmação da aposta (desde a 0.36; até a 0.35, só a conferência do comprovante da Caixa): cria
     * o comprovante do bolão (o bloco APOSTA do termo, com o saldo de logo antes da aposta e, se ele foi
     * anexado, o comprovante da Caixa junto). Depois disso a aposta vale como as outras: não pode mais
     * ser descartada, e a apuração já pode sair.
     */
    fun aprovarAposta(e: Estado, id: String, agora: Long): Estado {
        val a = e.apostas.first { it.id == id }
        require(a.registrada) { "Registre a aposta antes." }
        require(a.pendenteDeAnexo) { "Esta aposta já foi confirmada." }
        val conferida = a.copy(pendenteDeAnexo = false, notasDoAnexo = emptyList(), antesDoAnexo = null, falhaNaEfetivacao = null)
        val texto = blocoAposta(e, conferida, a.dataAposta, saldoAntesDe(e, id, TipoLancamento.APOSTA))
        val c = novoComprovante(
            e, TipoComprovante.APOSTA, Mensagens.tituloAposta(a.numero, a.dataAposta), texto, a.dataAposta, agora,
            anexos = listOfNotNull(a.comprovante), apostaId = id,
        )
        return e.copy(apostas = e.apostas.map { if (it.id == id) conferida else it }, comprovantes = e.comprovantes + c)
    }

    /** A aposta ainda pode ser descartada (antes da confirmação; no modo individual, sempre). */
    fun podeDescartar(e: Estado, a: Aposta): Boolean = !a.registrada || e.individual || a.pendenteDeAnexo

    /**
     * Descarta uma aposta registrada que ainda não foi conferida (no modo individual, qualquer uma):
     * ela sai do app e os lançamentos dela (o valor, e no individual o prêmio) também. As apostas do
     * mês registradas depois dela, ainda sem conferência, sobem um número para não deixar buraco.
     */
    fun descartarAposta(e: Estado, id: String): Estado {
        val a = e.apostas.firstOrNull { it.id == id } ?: return e
        if (!a.registrada) return excluirRascunho(e, id)
        require(podeDescartar(e, a)) { "A aposta Nº${a.numero} já foi confirmada: não pode mais ser descartada." }
        val semEla = e.copy(
            apostas = e.apostas.filterNot { it.id == id },
            lancamentos = e.lancamentos.filterNot { it.apostaId == id },
        )
        return renumerarApostas(semEla, YearMonth.from(a.dataAposta), a.numero)
    }

    /**
     * "Descartar tudo" (desde a 0.25): descarta de uma vez as apostas sem o comprovante da Caixa (a seção
     * "Esperando comprovante" dos Comprovantes). Só os jogos (desde a 0.26, pedido do usuário): os rateios
     * esperando os Pix ficam, e as apostas com o comprovante anexado (esperando a conferência) também. Da
     * mais nova para a mais velha, para a numeração do mês fechar sem buracos.
     */
    fun descartarApostasSemComprovante(e: Estado): Estado {
        var x = e
        apostasSemComprovante(e).sortedWith(compareByDescending<Aposta> { it.dataAposta }.thenByDescending { it.numero })
            .forEach { x = descartarAposta(x, it.id) }
        return x
    }

    /**
     * As lixeiras do Painel de Jogos (desde a 0.27): exclui de uma vez as apostas [ids] que ainda podem sair do
     * app ([podeDescartar]: as que falta registrar, as que esperam o comprovante da Caixa ou a conferência e,
     * no modo individual, qualquer uma); as já conferidas ficam. Da mais nova para a mais velha, para a
     * numeração do mês fechar sem buracos.
     */
    fun descartarApostas(e: Estado, ids: Collection<String>): Estado {
        var x = e
        e.apostas.filter { it.id in ids && podeDescartar(e, it) }
            .sortedWith(compareBy<Aposta> { it.registrada }.thenByDescending { it.dataAposta }.thenByDescending { it.numero })
            .forEach { x = descartarAposta(x, it.id) }
        return x
    }

    /** Fecha o buraco do número [livre] no [mes], se todas as apostas depois dele ainda puderem mudar de número. */
    private fun renumerarApostas(e: Estado, mes: YearMonth, livre: Int): Estado {
        val depois = e.apostas.filter { it.registrada && YearMonth.from(it.dataAposta) == mes && it.numero > livre }
        if (depois.isEmpty() || depois.any { !podeDescartar(e, it) }) return e
        val ids = depois.map { it.id }.toSet()
        return e.copy(apostas = e.apostas.map { if (it.id in ids) it.copy(numero = it.numero - 1) else it })
    }

    // ---------- concurso das apostas que ainda não valem ----------

    /** O próximo concurso de uma modalidade (o que está recebendo apostas), como a Caixa informa. */
    data class ProximoConcurso(val numero: Int, val data: LocalDate?, val premio: Long?)

    /**
     * O concurso da aposta já passou ([proximo] é maior): vale para a aposta em andamento e para a
     * registrada que ainda espera o comprovante, quando ela foi registrada depois do sorteio do
     * concurso dela (o app estava com o concurso desatualizado). Com o comprovante da Caixa anexado,
     * vale o concurso do comprovante. A Loteca (os 14 jogos) e a Federal (o bilhete) não mudam sozinhas.
     */
    fun concursoDesatualizado(a: Aposta, proximo: Int): Boolean {
        if (a.modalidade.formato == Formato.LOTECA || a.modalidade.formato == Formato.FEDERAL) return false
        if (a.comprovante != null || a.concurso !in 1 until proximo) return false
        if (!a.registrada) return true
        // A teimosinha registrada vale para os concursos dela (a Caixa já tem a aposta em cada um).
        if (a.ehTeimosinha) return false
        val sorteio = a.dataSorteio
        return a.pendenteDeAnexo && (sorteio == null || sorteio.isBefore(a.dataAposta))
    }

    /**
     * A aposta que ainda não vale (em andamento ou esperando o comprovante) está no concurso [p]
     * sem a data do sorteio (a Caixa não tinha divulgado), e agora a data chegou.
     */
    fun semDataDivulgada(a: Aposta, p: ProximoConcurso): Boolean =
        a.concurso == p.numero && a.dataSorteio == null && p.data != null && a.apuracao == null &&
            // A teimosinha é registrada sem o dia dos concursos seguintes: o dia chega mesmo depois da conferência.
            (a.ehTeimosinha || ((!a.registrada || a.pendenteDeAnexo) && a.comprovante == null))

    /**
     * As apostas registradas que ficaram sem o dia do sorteio (os concursos seguintes de uma teimosinha)
     * e cujo concurso a Caixa já sorteou: sem o dia, a apuração nunca sairia. Quem chama busca o concurso
     * na Caixa e grava o dia ([comDataDoSorteio]).
     */
    fun semDataJaSorteadas(e: Estado, ultimos: Map<Modalidade, Int>): List<Aposta> = e.apostas.filter { a ->
        a.registrada && a.dataSorteio == null && a.apuracao?.confirmadaEm == null && a.concurso > 0 &&
            (ultimos[a.modalidade] ?: 0) >= a.concurso
    }

    /** Só a parte das datas do [atualizarConcursos]: o dia do sorteio (e o prêmio) que a Caixa divulgou depois. */
    fun completarDatas(e: Estado, proximos: Map<Modalidade, ProximoConcurso>): Estado {
        var mudou = false
        val apostas = e.apostas.map { a ->
            val p = proximos[a.modalidade]
            if (p != null && semDataDivulgada(a, p)) a.copy(dataSorteio = p.data, premioEstimado = a.premioEstimado ?: p.premio).also { mudou = true } else a
        }
        return if (mudou) e.copy(apostas = apostas) else e
    }

    /** O próximo concurso de cada modalidade, pelos índices guardados (o que a Caixa está recebendo agora). */
    fun proximosConcursos(itens: Map<Modalidade, Indices.Item>): Map<Modalidade, ProximoConcurso> = itens.mapNotNull { (m, item) ->
        val numero = item.proximoNumero ?: return@mapNotNull null
        val u = item.ultimo
        m to ProximoConcurso(numero, u?.proximaData?.takeIf { u.proximoNumero == numero }, u?.premioEstimadoProximo?.takeIf { u.proximoNumero == numero })
    }.toMap()

    /** Grava o dia do sorteio das apostas ([datas]: id da aposta -> dia) que ficaram sem ele. */
    fun comDataDoSorteio(e: Estado, datas: Map<String, LocalDate>): Estado =
        if (datas.isEmpty()) e else e.copy(apostas = e.apostas.map { a -> datas[a.id]?.takeIf { a.dataSorteio == null }?.let { a.copy(dataSorteio = it) } ?: a })

    /** A aposta passada para o próximo concurso (número, sorteio e prêmio estimado). */
    fun noConcurso(a: Aposta, p: ProximoConcurso): Aposta =
        a.copy(concurso = p.numero, dataSorteio = p.data ?: a.dataSorteio, premioEstimado = p.premio ?: a.premioEstimado)

    /**
     * Atualiza o concurso das apostas que ainda não valem ([concursoDesatualizado]) para o próximo
     * concurso de cada modalidade. Devolve o estado e as apostas mudadas (antes e depois).
     */
    fun atualizarConcursos(e: Estado, proximos: Map<Modalidade, ProximoConcurso>): Pair<Estado, List<Pair<Aposta, Aposta>>> {
        val mudadas = mutableListOf<Pair<Aposta, Aposta>>()
        var completou = false
        val apostas = e.apostas.map { a ->
            val p = proximos[a.modalidade]
            when {
                p == null -> a
                concursoDesatualizado(a, p.numero) -> noConcurso(a, p).also { mudadas += a to it }
                // A data do sorteio que a Caixa ainda não tinha divulgado chegou: completa, sem aviso.
                semDataDivulgada(a, p) -> a.copy(dataSorteio = p.data, premioEstimado = a.premioEstimado ?: p.premio).also { completou = true }
                else -> a
            }
        }
        return (if (mudadas.isEmpty() && !completou) e else e.copy(apostas = apostas)) to mudadas
    }

    /**
     * O parâmetro "Excluir rascunho ao virar o concurso" (desde a 0.44, pedido do usuário): com ele ligado, o rascunho
     * cujo concurso já passou ([concursoDesatualizado]) sai do app, em vez de passar para o próximo concurso. Devolve o
     * estado e os rascunhos excluídos (desligado, nada muda).
     */
    fun excluirRascunhosVencidos(e: Estado, proximos: Map<Modalidade, ProximoConcurso>): Pair<Estado, List<Aposta>> {
        if (!e.parametros.excluirRascunhosVencidos) return e to emptyList()
        val vencidos = e.apostas.filter { a -> !a.registrada && proximos[a.modalidade]?.let { concursoDesatualizado(a, it.numero) } == true }
        if (vencidos.isEmpty()) return e to emptyList()
        val ids = vencidos.map { it.id }.toSet()
        return e.copy(apostas = e.apostas.filterNot { it.id in ids }) to vencidos
    }

    // ---------- o preço dos concursos com preço diferente (desde a 0.44) ----------

    /** O preço da aposta simples da [m] no [concurso]: o do concurso ([PrecosDosConcursos], ex.: a Quina Friday) ou o de Ajustes. */
    fun precoSimples(e: Estado, m: Modalidade, concurso: Int): Long = PrecosDosConcursos.simples(m, concurso) ?: e.config.preco(m)

    /** O que a aposta [a] deve valer com o preço do concurso dela (só as de números; null = nada a corrigir). */
    private fun valorCorrigido(e: Estado, a: Aposta): Long? {
        if (a.modalidade.formato != Formato.NUMEROS || a.numeros.isEmpty()) return null
        val combinacoes = Volante.apostasSimples(a.modalidade, a.numeros.size, a.trevos.size)
        val doConcurso = PrecosDosConcursos.simples(a.modalidade, a.concurso)
        return when {
            doConcurso != null -> (doConcurso * combinacoes).takeIf { it != a.valor }
            // O rascunho que saiu de um concurso com preço diferente (passou para o próximo): volta ao preço de Ajustes.
            !a.registrada && PrecosDosConcursos.daModalidade(a.modalidade).any { a.valor == it.simples * combinacoes } ->
                (e.config.preco(a.modalidade) * combinacoes).takeIf { it != a.valor && it > 0 }
            else -> null
        }
    }

    /**
     * Acerta o valor das apostas que ainda não valem (os rascunhos e as registradas que falta efetivar, sem o comprovante
     * do bolão) num concurso com o preço diferente: a aposta e o lançamento dela (o saldo) passam a ter o preço do concurso.
     * As já confirmadas não mudam. Sem nada a corrigir, devolve o mesmo estado.
     */
    fun corrigirPrecos(e: Estado): Estado {
        val novos = e.apostas.mapNotNull { a ->
            if (a.registrada && !aguardandoComprovante(a)) return@mapNotNull null
            valorCorrigido(e, a)?.let { a.id to it }
        }.toMap()
        if (novos.isEmpty()) return e
        return e.copy(
            apostas = e.apostas.map { a -> novos[a.id]?.let { a.copy(valor = it) } ?: a },
            lancamentos = e.lancamentos.map { l ->
                val v = l.apostaId?.let { novos[it] }
                if (v != null && l.tipo == TipoLancamento.APOSTA) l.copy(valor = -v) else l
            },
        )
    }

    // ---------- o "Efetivar apostas" (desde a 0.44) ----------

    /**
     * Guarda o resultado do "Efetivar apostas": as [falhas] (id -> o porquê) ganham a nota que faz aparecer o "Confirmar";
     * as que foram para o carrinho ([foram]) perdem a nota de uma vez de antes.
     */
    fun guardarEfetivacao(e: Estado, falhas: Map<String, String>, foram: Collection<String>): Estado {
        if (falhas.isEmpty() && e.apostas.none { it.id in foram && it.falhaNaEfetivacao != null }) return e
        return e.copy(
            apostas = e.apostas.map { a ->
                when {
                    !a.registrada -> a
                    a.id in falhas -> a.copy(falhaNaEfetivacao = falhas.getValue(a.id).ifBlank { "A efetivação não deu certo." })
                    a.id in foram -> a.copy(falhaNaEfetivacao = null)
                    else -> a
                }
            },
        )
    }

    /**
     * O concurso fechou no site antes da efetivação (desde a 0.45, pedido do usuário: "avisar que os jogos não puderam ser
     * feitos mas que uma cópia foi colocada nos Rascunhos para o próximo concurso; se o parâmetro rascunho estiver desabilitado
     * os jogos serão perdidos"): as apostas [ids] (a [principal], a espelho e os concursos da teimosinha) saem do app, com o
     * valor de volta ao saldo, e, com os rascunhos permitidos, uma cópia do jogo da [principal] fica nos Rascunhos, no
     * concurso [seguinte]. Devolve o estado e a cópia (null = sem cópia: os rascunhos estão desligados).
     */
    fun concursoFechouNoSite(e: Estado, principal: Aposta, ids: Collection<String>, seguinte: Int, hoje: LocalDate, agora: Long): Pair<Estado, Aposta?> {
        val semElas = descartarApostas(e, ids + principal.id)
        if (!e.parametros.permitirRascunhos) return semElas to null
        val concurso = if (seguinte > principal.concurso) seguinte else principal.concurso + 1
        val antes = precoSimples(e, principal.modalidade, principal.concurso)
        val depois = precoSimples(e, principal.modalidade, concurso)
        val valor = if (principal.modalidade == Modalidade.FEDERAL || antes <= 0 || antes == depois) principal.valor else principal.valor * depois / antes
        val copia = Aposta(
            id = novoId(), numero = 0, modalidade = principal.modalidade, concurso = concurso, dataAposta = hoje, valor = valor,
            eventual = principal.eventual, numeros = principal.numeros, trevos = principal.trevos, extra = principal.extra,
            palpitesLoteca = principal.palpitesLoteca, bilheteFederal = principal.bilheteFederal, fracoesFederal = principal.fracoesFederal,
            espelho = principal.espelho, teimosinha = principal.teimosinha.takeIf { it > 1 } ?: 0, criadaEm = agora,
        )
        return salvarRascunho(semElas, copia) to copia
    }

    /** As apostas que falta efetivar e cuja efetivação falhou (as que mostram o "Confirmar"). */
    fun apostasComFalhaNaEfetivacao(e: Estado): List<Aposta> = apostasSemComprovante(e).filter { it.falhaNaEfetivacao != null }

    // ---------- apuração ----------

    /** Registro da apuração a partir do resultado da Caixa e da conferência. */
    fun apuracaoDe(c: Concurso, r: Conferencia.Resultado, premio: Long, agora: Long) = Apuracao(
        acertos = r.acertos,
        premio = premio,
        dezenasSorteadas = c.dezenas,
        segundoSorteio = c.segundoSorteio,
        trevosSorteados = c.trevos,
        extraSorteado = c.timeOuMes,
        resultadosLoteca = (0 until Volante.JOGOS_LOTECA).map { c.jogosLoteca.getOrNull(it)?.resultado.orEmpty() },
        premiosFederal = c.bilhetesFederal,
        faixa = r.faixas.joinToString(" + ") { it.descricao }.ifBlank { null },
        faixasPremiadas = r.faixas.map { it.faixa },
        rateioOficial = c.faixas,
        acumulou = if (c.temResultado) c.acumulado else null,
        precisaConfirmar = r.precisaConfirmarValor || r.observacoes.isNotEmpty(),
        conferidaEm = agora,
    )

    /** Guarda a conferência automática (ainda sem confirmar): só um aviso, não é registro. */
    fun guardarConferencia(e: Estado, id: String, apuracao: Apuracao): Estado =
        e.copy(apostas = e.apostas.map { if (it.id == id && it.registrada && it.apuracao?.confirmadaEm == null) it.copy(apuracao = apuracao) else it })

    fun mesFechado(e: Estado, mes: YearMonth): Boolean = e.extratos.any { it.mes == mes.toString() }

    /** O prêmio entra na data do sorteio; se aquele mês já foi fechado no extrato, entra hoje. */
    fun dataDoPremio(e: Estado, a: Aposta, hoje: LocalDate): LocalDate {
        val s = a.dataSorteio ?: return hoje
        return if (s.isAfter(hoje) || mesFechado(e, YearMonth.from(s))) hoje else s
    }

    /** Bloco APURAÇÃO da aposta [a], apurada em [hoje], com o [saldoAtual] de antes do prêmio. */
    private fun blocoApuracao(a: Aposta, hoje: LocalDate, saldoAtual: Long, apuracao: Apuracao): String =
        Mensagens.apuracao(
            numero = a.numero,
            dataAposta = a.dataAposta,
            modalidade = a.modalidade,
            concurso = a.concurso,
            premioEstimado = a.premioEstimado,
            dataApuracao = hoje,
            saldoAtual = saldoAtual,
            premio = apuracao.premio,
            acertos = apuracao.acertos,
        )

    /**
     * Prévia do bloco APURAÇÃO (o saldo atual é o de agora, antes do prêmio). Depois de registrada,
     * vale o comprovante.
     */
    fun textoApuracao(e: Estado, a: Aposta, apuracao: Apuracao, hoje: LocalDate): String =
        comprovanteDaApuracao(e, a)?.texto ?: blocoApuracao(a, hoje, saldo(e), apuracao)

    /** Confirma a apuração: soma o prêmio ao saldo e cria o comprovante (com a imagem dos acertos). */
    fun confirmarApuracao(e: Estado, id: String, apuracao: Apuracao, hoje: LocalDate, agora: Long, imagem: Arquivo? = null): Estado {
        val a = e.apostas.first { it.id == id }
        require(a.registrada) { "Registre a aposta antes de apurar." }
        require(!a.pendenteDeAnexo) { "A aposta Nº${a.numero} ainda espera a conferência do comprovante da Caixa." }
        require(a.apuracao?.confirmadaEm == null) { "Esta aposta já foi apurada." }
        require(apuracao.premio >= 0) { "Prêmio inválido." }
        val confirmada = apuracao.copy(confirmadaEm = agora)
        if (e.individual) {
            // Modo individual: só o prêmio entra no saldo (sem comprovante).
            val premioIndividual = listOfNotNull(
                Lancamento(
                    id = novoId(), data = a.dataSorteio?.takeIf { !it.isAfter(hoje) } ?: hoje, criadoEm = agora,
                    tipo = TipoLancamento.PREMIO, valor = apuracao.premio, apostaId = id,
                ).takeIf { apuracao.premio > 0 },
            )
            return e.copy(
                apostas = e.apostas.map { if (it.id == id) it.copy(apuracao = confirmada) else it },
                lancamentos = e.lancamentos + premioIndividual,
            )
        }
        // O resultado (premiada ou não) e os acertos no bloco; a imagem dos acertos vai anexada.
        val texto = blocoApuracao(a, hoje, saldo(e), apuracao)
        val premio = if (apuracao.premio > 0) {
            listOf(
                Lancamento(
                    id = novoId(), data = dataDoPremio(e, a, hoje), criadoEm = agora,
                    tipo = TipoLancamento.PREMIO, valor = apuracao.premio, apostaId = id,
                ),
            )
        } else {
            emptyList()
        }
        val c = novoComprovante(
            e, TipoComprovante.APURACAO, Mensagens.tituloApuracao(a.numero, hoje), texto, hoje, agora,
            anexos = listOfNotNull(imagem), apostaId = id,
        )
        return e.copy(
            apostas = e.apostas.map { if (it.id == id) it.copy(apuracao = confirmada) else it },
            lancamentos = e.lancamentos + premio,
            comprovantes = e.comprovantes + c,
        )
    }

    // ---------- rateio ----------

    data class CalculoDoRateio(
        val extra: Long,
        val pedido: Long,
        val cota: Long,
        /** Soma das cotas (o que sai do saldo). */
        val total: Long,
        /** Centavos que sobram do arredondamento para baixo e ficam no saldo. */
        val sobra: Long,
        val saldoFinal: Long,
    )

    /** Rateio de [pedido] (no máximo o Extra): cota = pedido ÷ integrantes, arredondada para baixo. */
    fun calcularRateio(e: Estado, hoje: LocalDate, pedido: Long): CalculoDoRateio {
        val n = e.pessoas.size.coerceAtLeast(1)
        val cota = pedido.coerceAtLeast(0) / n
        val total = cota * n
        return CalculoDoRateio(extra(e, hoje), pedido, cota, total, pedido - total, saldo(e) - total)
    }

    /** Prévia do bloco RATEIO de [total] em [hoje] (o número é o que o rateio vai receber no mês). */
    fun textoRateio(e: Estado, hoje: LocalDate, total: Long): String =
        Mensagens.rateio(proximoNumeroRateio(e, hoje), hoje, saldo(e), total)

    /** Título do próximo rateio em [hoje] ("RATEIO Nº1 - 14/06/26"). */
    fun tituloRateio(e: Estado, hoje: LocalDate): String = Mensagens.tituloRateio(proximoNumeroRateio(e, hoje), hoje)

    /**
     * Registra o rateio de [pedido] (no máximo o Extra): o total das cotas sai do saldo e o rateio fica
     * esperando os comprovantes dos Pix de cada integrante (aba Comprovantes) e a conferência, que cria
     * o comprovante do bolão ([aprovarRateio]). Até lá ele pode ser descartado ([descartarRateio]).
     */
    fun registrarRateio(e: Estado, hoje: LocalDate, pedido: Long, agora: Long): Estado {
        require(!e.individual) { "O modo individual não tem rateio." }
        val extra = extra(e, hoje)
        require(extra > 0) { "Não há valor a ser rateado." }
        require(pedido <= extra) { "Valor acima de ${Dinheiro.rs(extra)} não pode ser rateado." }
        val calc = calcularRateio(e, hoje, pedido)
        require(calc.cota > 0) { "O valor é pequeno demais para dividir entre ${e.pessoas.size}." }
        // [numero] é só a chave interna (corrida); no comprovante vai o número do rateio no mês.
        val numero = e.proximoRateio
        val noMes = proximoNumeroRateio(e, hoje)
        val rateio = Rateio(
            numero, hoje, saldo(e), provisao(e, hoje).provisionado, calc.cota, emptyList(), agora,
            numeroNoMes = noMes, pendenteDeAnexo = true,
        )
        val lanc = Lancamento(
            id = novoId(), data = hoje, criadoEm = agora, tipo = TipoLancamento.RATEIO,
            valor = -calc.total, rateioNumero = numero,
        )
        return e.copy(rateios = e.rateios + rateio, lancamentos = e.lancamentos + lanc, proximoRateio = numero + 1)
    }

    /** Registro com os comprovantes dos Pix (na ordem dos integrantes) e a conferência na hora (exemplos e testes). */
    fun registrarRateioComPix(e: Estado, hoje: LocalDate, pedido: Long, comprovantes: List<Arquivo>, agora: Long): Estado {
        require(comprovantes.size == e.pessoas.size) { "Anexe os comprovantes dos ${e.pessoas.size} Pix." }
        var novo = registrarRateio(e, hoje, pedido, agora)
        val numero = novo.rateios.last().numero
        e.pessoas.forEachIndexed { i, p -> novo = anexarPix(novo, numero, p.id, comprovantes[i]) }
        return aprovarRateio(novo, numero, agora)
    }

    fun rateio(e: Estado, numero: Int): Rateio = e.rateios.first { it.numero == numero }

    /** Anexa o comprovante do Pix de [pessoaId] num rateio que espera os Pix. */
    fun anexarPix(e: Estado, numero: Int, pessoaId: String, arquivo: Arquivo): Estado {
        val r = rateio(e, numero)
        require(r.pendenteDeAnexo) { "Este rateio já foi conferido." }
        require(e.pessoas.any { it.id == pessoaId }) { "Integrante não encontrado." }
        return e.copy(rateios = e.rateios.map { if (it.numero == numero) it.copy(pix = it.pix + (pessoaId to arquivo)) else it })
    }

    /** Tira o comprovante do Pix de [pessoaId] (na conferência). */
    fun desanexarPix(e: Estado, numero: Int, pessoaId: String): Estado {
        require(rateio(e, numero).pendenteDeAnexo) { "Este rateio já foi conferido." }
        return e.copy(rateios = e.rateios.map { if (it.numero == numero) it.copy(pix = it.pix - pessoaId) else it })
    }

    /** O lançamento (a saída do total) do rateio [numero]. */
    fun lancamentoDoRateio(e: Estado, numero: Int): Lancamento? =
        e.lancamentos.firstOrNull { it.tipo == TipoLancamento.RATEIO && it.rateioNumero == numero }

    /**
     * Conferência do rateio: com o Pix de cada integrante anexado, cria o comprovante do bolão (o
     * bloco RATEIO do termo, com o saldo de logo antes do rateio e os Pix na ordem dos integrantes).
     */
    fun aprovarRateio(e: Estado, numero: Int, agora: Long): Estado {
        val r = rateio(e, numero)
        require(r.pendenteDeAnexo) { "Este rateio já foi conferido." }
        require(pixCompletos(e, r)) { "Faltam comprovantes de Pix neste rateio." }
        val l = requireNotNull(lancamentoDoRateio(e, numero)) { "Rateio sem lançamento." }
        val anexos = e.pessoas.map { r.pix.getValue(it.id) }
        val saldoAntes = saldoAntesDoLancamento(e, l)
        val noMes = r.numeroNoMes.takeIf { it > 0 } ?: numeroNoMes(e, l) ?: 1
        val c = novoComprovante(
            e, TipoComprovante.RATEIO, Mensagens.tituloRateio(noMes, r.data), Mensagens.rateio(noMes, r.data, saldoAntes, -l.valor),
            r.data, agora, anexos = anexos, rateioNumero = numero,
        )
        val conferido = r.copy(pendenteDeAnexo = false, comprovantes = anexos, pix = emptyMap(), saldoLiquido = saldoAntes)
        return e.copy(rateios = e.rateios.map { if (it.numero == numero) conferido else it }, comprovantes = e.comprovantes + c)
    }

    /**
     * Descarta um rateio que ainda não foi conferido: ele sai do app e o valor volta ao saldo. Os
     * rateios do mês registrados depois dele, ainda sem conferência, sobem um número.
     */
    fun descartarRateio(e: Estado, numero: Int): Estado {
        val r = rateio(e, numero)
        require(r.pendenteDeAnexo) { "Este rateio já foi conferido: não pode mais ser descartado." }
        val semEle = e.copy(
            rateios = e.rateios.filterNot { it.numero == numero },
            lancamentos = e.lancamentos.filterNot { it.tipo == TipoLancamento.RATEIO && it.rateioNumero == numero },
        )
        val mes = YearMonth.from(r.data)
        val depois = semEle.rateios.filter { YearMonth.from(it.data) == mes && it.numeroNoMes > r.numeroNoMes }
        if (r.numeroNoMes <= 0 || depois.isEmpty() || depois.any { !it.pendenteDeAnexo }) return semEle
        val chaves = depois.map { it.numero }.toSet()
        return semEle.copy(rateios = semEle.rateios.map { if (it.numero in chaves) it.copy(numeroNoMes = it.numeroNoMes - 1) else it })
    }

    // ---------- extrato ----------

    data class Conferido(
        /** Saldo que o app calcula agora, sem o rendimento já lançado para o mês. */
        val calculado: Long,
        val informado: Long,
        val rendimento: Long,
        val alerta: String?,
    )

    /**
     * O Administrador digita o saldo atual da caixinha; o rendimento é a diferença
     * para o saldo calculado pelos lançamentos.
     */
    fun conferirSaldo(e: Estado, mes: YearMonth, informado: Long): Conferido {
        val calculado = saldo(e) - rendimentoDoMes(e, mes)
        val rendimento = informado - calculado
        val limite = maxOf(100L, calculado * 2 / 100)
        val alerta = when {
            rendimento < 0 -> "O saldo informado é ${Dinheiro.rs(-rendimento)} menor " +
                "que o calculado. Confira se falta registrar alguma aposta ou rateio."
            rendimento > limite -> "Um rendimento de ${Dinheiro.rs(rendimento)} " +
                "é alto para um mês. Confira se falta registrar algum aporte ou prêmio."
            else -> null
        }
        return Conferido(calculado, informado, rendimento, alerta)
    }

    /** null = pode registrar; senão, o motivo. */
    fun impedimentoDoExtrato(e: Estado, mes: YearMonth, hoje: LocalDate): String? = when {
        mesFechado(e, mes) -> "O extrato de ${Datas.mesAno(mes)} já foi registrado."
        pendentesDeAnexo(e, mes) > 0 ->
            "Há ${pendentesDeAnexo(e, mes)} registro(s) de ${Datas.mesAno(mes)} esperando a confirmação, o comprovante ou a conferência " +
                "(aba Comprovantes): resolva antes de fechar o mês."
        hoje.isBefore(mes.atEndOfMonth()) ->
            if (hoje.plusDays(1) == mes.atEndOfMonth()) "O extrato só pode ser registrado a partir de amanhã, último dia do mês."
            else "O extrato só pode ser registrado a partir do último dia do mês (${Datas.longa(mes.atEndOfMonth())})."
        else -> null
    }

    private fun comRendimento(e: Estado, mes: YearMonth, informado: Long, hoje: LocalDate, agora: Long): Pair<Estado, Conferido> {
        val c = conferirSaldo(e, mes, informado)
        val data = if (YearMonth.from(hoje) == mes) hoje else mes.atEndOfMonth()
        val rendimento = if (c.rendimento != 0L) {
            listOf(
                Lancamento(
                    id = novoId(), data = data, criadoEm = agora, tipo = TipoLancamento.RENDIMENTO,
                    valor = c.rendimento, obs = "Rendimento de $mes",
                ),
            )
        } else {
            emptyList()
        }
        return e.copy(lancamentos = e.lancamentos + rendimento) to c
    }

    /** Como o bloco EXTRATO vai ficar com o saldo [informado]. */
    fun previaExtrato(e: Estado, mes: YearMonth, informado: Long, hoje: LocalDate): String =
        textoExtrato(comRendimento(e, mes, informado, hoje, Long.MAX_VALUE).first, mes)

    /** Lança o rendimento do mês, fecha o mês e cria o comprovante. Um extrato por mês, sem refazer. */
    fun registrarExtrato(e: Estado, mes: YearMonth, informado: Long, hoje: LocalDate, agora: Long): Estado {
        impedimentoDoExtrato(e, mes, hoje)?.let { throw IllegalArgumentException(it) }
        val (novo, c) = comRendimento(e, mes, informado, hoje, agora)
        val texto = textoExtrato(novo, mes)
        val comprovante = novoComprovante(
            e, TipoComprovante.EXTRATO, Mensagens.tituloExtrato(hoje), texto, hoje, agora, mes = mes.toString(),
        )
        return novo.copy(
            extratos = e.extratos + Extrato(mes.toString(), informado, c.rendimento, agora),
            comprovantes = e.comprovantes + comprovante,
        )
    }

    /** Meses sem extrato: os já terminados e o atual a partir do último dia. */
    fun extratosPendentes(e: Estado, hoje: LocalDate): List<YearMonth> {
        if (!e.cadastroConcluido) return emptyList()
        val inicio = listOfNotNull(e.cadastradoEm, e.lancamentos.minOfOrNull { it.data }).minOrNull() ?: return emptyList()
        val atual = YearMonth.from(hoje)
        var m = YearMonth.from(inicio)
        val lista = mutableListOf<YearMonth>()
        while (!m.isAfter(atual)) {
            val terminou = m.isBefore(atual) || Calendario.ehUltimoDiaDoMes(hoje)
            if (terminou && !mesFechado(e, m)) lista += m
            m = m.plusMonths(1)
        }
        return lista
    }

    // ---------- extinção (Parte 5) ----------

    data class DivisaoFinal(
        val saldo: Long,
        /** Saldo ÷ integrantes, arredondado para cima na segunda casa decimal. */
        val cota: Long,
        val total: Long,
        /** Diferença do arredondamento, coberta pelo Administrador. */
        val complemento: Long,
    )

    fun divisaoFinal(e: Estado): DivisaoFinal {
        val s = saldo(e)
        val n = e.pessoas.size.coerceAtLeast(1)
        val cota = if (s <= 0) 0 else (s + n - 1) / n
        return DivisaoFinal(s, cota, cota * n, cota * n - s)
    }

    /** O que ainda impede a extinção (vazio = pode extinguir). */
    fun impedimentosDaExtincao(e: Estado): List<String> = buildList {
        if (e.individual) return@buildList
        val esperando = e.apostas.count { it.registrada && it.pendenteDeAnexo } + e.rateios.count { it.pendenteDeAnexo }
        if (esperando > 0) add("$esperando registro(s) esperando a confirmação, o comprovante ou a conferência (aba Comprovantes).")
        val naoApuradas = e.apostas.count { it.registrada && !it.pendenteDeAnexo && it.apuracao?.confirmadaEm == null }
        if (naoApuradas > 0) add("$naoApuradas aposta(s) ainda sem apuração.")
        val rascunhos = rascunhos(e).size
        if (rascunhos > 0) add("$rascunhos aposta(s) em andamento: registre ou descarte.")
        val naoEnviados = comprovantesPendentesDeEnvio(e).size
        if (naoEnviados > 0) add("$naoEnviados comprovante(s) ainda não enviados ao grupo.")
        if (saldo(e) <= 0) add("Não há saldo remanescente para dividir.")
    }

    /**
     * Começa a extinção (Parte 5 do termo), depois de resolvidas todas as pendências.
     * A extinção forçada não passa por aqui: é a formatação do app (Repositorio.formatar).
     */
    fun iniciarExtincao(e: Estado, agora: Long): Estado {
        require(e.extincao == null) { "A extinção já começou." }
        impedimentosDaExtincao(e).firstOrNull()?.let { throw IllegalArgumentException(it) }
        return e.copy(extincao = Extincao(iniciadaEm = agora))
    }

    fun anexarNaExtincao(e: Estado, pessoaId: String, arquivo: Arquivo): Estado {
        val x = requireNotNull(e.extincao) { "A extinção não começou." }
        require(x.registradaEm == null) { "A divisão final já foi registrada." }
        return e.copy(extincao = x.copy(comprovantes = x.comprovantes + (pessoaId to arquivo)))
    }

    fun textoExtincao(e: Estado): String {
        val d = divisaoFinal(e)
        return Mensagens.extincao(d.saldo, d.complemento, d.total)
    }

    /** Registra a divisão final: complemento do Administrador, saída das cotas e o comprovante. */
    fun registrarExtincao(e: Estado, hoje: LocalDate, agora: Long): Estado {
        val x = requireNotNull(e.extincao) { "A extinção não começou." }
        require(x.registradaEm == null) { "A divisão final já foi registrada." }
        val anexos = e.pessoas.map { p -> requireNotNull(x.comprovantes[p.id]) { "Falta o comprovante do Pix de ${p.apelido}." } }
        val d = divisaoFinal(e)
        require(d.saldo > 0) { "Não há saldo para dividir." }
        val lancs = buildList {
            if (d.complemento > 0) {
                add(
                    Lancamento(
                        id = novoId(), data = hoje, criadoEm = agora, tipo = TipoLancamento.COMPLEMENTO,
                        valor = d.complemento, pessoaId = e.administrador?.id, obs = "Arredondamento coberto pelo Administrador",
                    ),
                )
            }
            add(Lancamento(id = novoId(), data = hoje, criadoEm = agora + 1, tipo = TipoLancamento.DIVISAO_FINAL, valor = -d.total))
        }
        val c = novoComprovante(
            e, TipoComprovante.EXTINCAO, Mensagens.tituloExtincao(hoje), textoExtincao(e), hoje, agora,
            anexos = anexos, envioDispensado = true,
        )
        return e.copy(
            lancamentos = e.lancamentos + lancs,
            comprovantes = e.comprovantes + c,
            extincao = x.copy(registradaEm = agora),
        )
    }
}
