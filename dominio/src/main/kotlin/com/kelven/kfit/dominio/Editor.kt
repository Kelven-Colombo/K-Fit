package com.kelven.kfit.dominio

// Mudanças que o usuário faz no próprio plano. Tudo devolve um plano novo e válido.

const val MAX_TREINOS = 7
const val MAX_SERIES = 10
const val MAX_REPS = 100
const val MAX_SEGUNDOS = 600

/** "Leg press 45°" -> "leg-press-45". É o que liga exercícios de mesmo nome ao mesmo histórico. */
fun apelido(nome: String): String = simples(nome).replace(' ', '-').ifEmpty { "exercicio" }

fun Plano.mudarTreino(id: String, regra: (Treino) -> Treino): Plano = copy(treinos = treinos.map { if (it.id == id) regra(it) else it })

/** A letra livre mais próxima do começo: é ela que aparece na anilha e dá a cor. */
private fun Plano.letraLivre(): String = ('A'..'Z').map(Char::toString).first { treinoPorId(it) == null }

private fun Plano.adicionar(modelo: Treino): Plano {
    val letra = letraLivre()
    // "Treino A" vira "Treino C"; nome escolhido pela pessoa fica.
    val nome = if (modelo.nome.isBlank() || NOME_PADRAO.matches(modelo.nome)) "Treino $letra" else modelo.nome
    return copy(treinos = treinos + modelo.copy(id = letra, nome = nome))
}

private val NOME_PADRAO = Regex("Treino [A-Z]")

/** Devolve o plano e o id do treino criado, ou null se já está no limite. */
fun Plano.novoTreino(): Pair<Plano, String>? = juntar(listOf(Treino("", "")))?.let { it to it.treinos.last().id }

fun Plano.duplicarTreino(id: String): Pair<Plano, String>? {
    val t = treinoPorId(id) ?: return null
    val nome = if (NOME_PADRAO.matches(t.nome)) t.nome else "${t.nome} (cópia)"
    return juntar(listOf(t.copy(nome = nome)))?.let { it to it.treinos.last().id }
}

/** Põe treinos de fora no fim da sequência, sem mexer nos que já existem. Null se passar do limite. */
fun Plano.juntar(novos: List<Treino>): Plano? =
    if (treinos.size + novos.size > MAX_TREINOS) null else novos.fold(this) { p, t -> p.adicionar(t) }

fun Plano.semTreino(id: String): Plano = copy(treinos = treinos.filter { it.id != id })

private fun <T> List<T>.mover(i: Int, para: Int): List<T> =
    if (i !in indices || para !in indices) this else toMutableList().apply { add(para, removeAt(i)) }

fun Plano.moverTreino(id: String, passo: Int): Plano = treinos.indexOfFirst { it.id == id }.let { copy(treinos = treinos.mover(it, it + passo)) }

fun Treino.moverExercicio(i: Int, passo: Int): Treino = copy(exercicios = exercicios.mover(i, i + passo))
fun Treino.semExercicio(i: Int): Treino = copy(exercicios = exercicios.filterIndexed { k, _ -> k != i })
fun Treino.mudarExercicio(i: Int, regra: (ItemPlano) -> ItemPlano): Treino = copy(exercicios = exercicios.mapIndexed { k, x -> if (k == i) regra(x) else x })

private val ItemPlano.todos get() = listOf(this) + alternativas

/** Este exercício já está no treino, como principal ou alternativa? `menos` = posição que não conta. */
fun Treino.tem(id: String?, menos: Int? = null): Boolean = exercicios.withIndex().any { (k, x) -> k != menos && x.todos.any { it.id == id } }

/** Põe no fim ou, com `i`, no lugar de outro. Null se o exercício já está no treino. */
fun Treino.comExercicio(item: ItemPlano, i: Int? = null): Treino? = when {
    tem(item.id, menos = i) -> null
    i == null -> copy(exercicios = exercicios + item)
    else -> mudarExercicio(i) { item }
}

/** A alternativa guarda só o que muda: séries e faixa vêm do principal, a não ser que o tipo seja outro. */
fun Treino.comAlternativa(i: Int, item: ItemPlano): Treino? {
    val principal = exercicios.getOrNull(i) ?: return null
    if (tem(item.id)) return null
    val mesmoTipo = item.tipo == principal.tipo
    val alt = item.copy(
        series = null, passo = item.passo ?: 2.5, tipo = item.tipo ?: if (mesmoTipo) null else REPS,
        reps = if (mesmoTipo) null else item.reps, segundos = if (mesmoTipo) null else item.segundos,
        cadaLado = item.cadaLado == true, dica = item.dica.orEmpty(), alternativas = emptyList(),
    )
    return mudarExercicio(i) { it.copy(alternativas = it.alternativas + alt) }
}

fun ItemPlano.semAlternativa(id: String?): ItemPlano = copy(alternativas = alternativas.filter { it.id != id })

/** `tipo` explícito só para uma alternativa de repetições dentro de um exercício de tempo. */
private const val REPS = "reps"

/** Mudar uma ponta da faixa empurra a outra, para nunca ficar invertida. */
fun ItemPlano.mudarFaixa(min: Int? = null, max: Int? = null): ItemPlano {
    val limite = if (tipo == ItemPlano.TEMPO) MAX_SEGUNDOS else MAX_REPS
    val (a, b) = faixa ?: listOf(8, 12)
    var novoMin = (min ?: a).coerceIn(1, limite)
    var novoMax = (max ?: b).coerceIn(1, limite)
    if (novoMin > novoMax) if (min != null) novoMax = novoMin else novoMin = novoMax
    val nova = listOf(novoMin, novoMax)
    return if (tipo == ItemPlano.TEMPO) copy(segundos = nova) else copy(reps = nova)
}

fun ItemPlano.mudarTipo(tempo: Boolean): ItemPlano =
    if (tempo) copy(tipo = ItemPlano.TEMPO, segundos = segundos ?: listOf(20, 30), passo = 5.0) else copy(tipo = null, reps = reps ?: listOf(10, 12), passo = 2.5)

/**
 * Id para um exercício escrito à mão. Mesmo nome = mesmo exercício e mesmo histórico;
 * se o id já é de um com outro nome (alguém renomeou), cria outro.
 */
fun Plano.idPara(nome: String): String {
    val base = apelido(nome)
    val usados = treinos.flatMap { t -> t.exercicios.flatMap { it.todos } }.filter { it.id != null }.associate { it.id!! to it.nome.orEmpty() }
    return generateSequence(1) { it + 1 }.map { if (it == 1) base else "$base-$it" }.first { id -> usados[id]?.let { apelido(it) == base } ?: true }
}

fun Plano.exercicioProprio(nome: String) = ItemPlano(id = idPara(nome), nome = nome.trim(), series = 3, reps = listOf(10, 12), passo = 2.5)
