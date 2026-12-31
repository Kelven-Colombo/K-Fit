package com.kelven.kfit.dominio

import kotlinx.serialization.Serializable

// Perguntas opcionais e as recomendações que saem delas. São orientações gerais e prudentes, não prescrição:
// condição de saúde sempre remete ao médico.

@Serializable
enum class Objetivo(val nome: String) {
    MUSCULO("Ganhar músculo"), EMAGRECER("Emagrecer"), SAUDE("Saúde e disposição"), FORCA("Ganhar força"), FOLEGO("Melhorar o fôlego")
}

@Serializable
enum class Experiencia(val nome: String) { NUNCA("Nunca treinei"), PARADO("Estou voltando"), TREINO("Já treino") }

@Serializable
enum class Idade(val nome: String) { ATE_17("Até 17"), DE_18("18 a 39"), DE_40("40 a 59"), DE_60("60 ou mais") }

@Serializable
enum class Local(val nome: String) { ACADEMIA("Academia"), CASA_PESOS("Casa, com pesos"), CASA("Casa, sem nada") }

@Serializable
enum class Cuidado(val nome: String) {
    LOMBAR("Dor na lombar"), JOELHO("Dor no joelho"), OMBRO("Dor no ombro"), PRESSAO_ALTA("Pressão alta"), PRESSAO_BAIXA("Pressão baixa ou tontura"),
    CORACAO("Problema no coração"), DIABETES("Diabetes"), GRAVIDEZ("Gravidez"), CIRURGIA("Cirurgia ou lesão recente")
}

@Serializable
data class Perfil(
    val objetivo: Objetivo? = null,
    val experiencia: Experiencia? = null,
    val idade: Idade? = null,
    val dias: Int? = null,
    val local: Local? = null,
    val cuidados: Set<Cuidado> = emptySet(),
) {
    val vazio: Boolean get() = this == Perfil()
}

/** `descanso` e `primeiraSemana` nulos = as respostas não dizem nada sobre isso. */
data class Recomendacao(val regras: List<Regra>, val descanso: Int?, val primeiraSemana: Boolean?)

private fun atencao(titulo: String, texto: String) = Regra(titulo, texto, Regra.ATENCAO)

fun recomendar(p: Perfil): Recomendacao {
    val iniciante = p.experiencia == Experiencia.NUNCA || p.experiencia == Experiencia.PARADO
    val medico = p.cuidados.any { it in setOf(Cuidado.CORACAO, Cuidado.GRAVIDEZ, Cuidado.CIRURGIA) }
    val leve = iniciante || medico || p.idade == Idade.DE_60 || p.idade == Idade.ATE_17
    val regras = buildList {
        add(
            if (leve) Regra("Carga", "Comece leve: termine cada série sentindo que ainda faria umas 3 reps com boa postura.")
            else Regra("Carga", "As 2 últimas reps de cada série ficam difíceis, sem perder a postura."),
        )
        add(Regra("Progressão", "Fechou todas as séries no máximo da faixa? Suba um pouco o peso e volte ao mínimo da faixa."))
        add(Regra("Respiração", "Solte o ar na hora da força. Não prenda."))
        when (p.objetivo) {
            Objetivo.MUSCULO -> add(Regra("Ganhar músculo", "3 séries de 8 a 12 reps funcionam bem. Tente treinar cada músculo 2 vezes por semana."))
            Objetivo.EMAGRECER -> add(Regra("Emagrecer", "A musculação segura o músculo; o peso depende mais da alimentação. Some caminhada ou bike nos outros dias."))
            Objetivo.SAUDE -> add(Regra("Saúde", "2 ou 3 treinos por semana já fazem diferença. Junte uns 150 minutos de caminhada na semana."))
            Objetivo.FORCA -> add(
                if (leve) Regra("Ganhar força", "Primeiro aprenda o movimento com 8 a 12 reps. Só depois passe para menos reps e mais peso.")
                else Regra("Ganhar força", "Nos exercícios principais, 4 a 8 reps com mais peso e descanso maior."),
            )
            Objetivo.FOLEGO -> add(Regra("Fôlego", "12 a 15 reps com descanso curto. Termine com 10 a 20 minutos de cardio em que ainda dê para conversar."))
            null -> Unit
        }
        when (p.dias) {
            null -> Unit
            in 0..3 -> add(Regra("Divisão da semana", "Com ${p.dias} ${if (p.dias == 1) "dia" else "dias"}, treine o corpo todo em cada um, com um dia de folga entre eles."))
            4 -> add(Regra("Divisão da semana", "Com 4 dias, alterne parte de cima e parte de baixo do corpo."))
            else -> add(Regra("Divisão da semana", "Com ${p.dias} dias, divida por músculo e deixe uns 2 dias antes de repetir o mesmo."))
        }
        if (iniciante) add(Regra("Primeiras semanas", "Faça 2 séries por exercício na primeira. Dor muscular leve por um ou dois dias é normal; dor na articulação, não."))
        if (p.idade == Idade.DE_60) add(Regra("Equilíbrio", "Inclua um exercício de equilíbrio e o de sentar e levantar, sempre perto de um apoio."))
        if (p.idade == Idade.ATE_17) add(atencao("Acompanhamento", "Treine com um adulto ou professor por perto. A técnica vem antes do peso."))
        if (Cuidado.LOMBAR in p.cuidados) add(atencao("Lombar", "Prefira aparelhos com encosto. Se for dor, e não cansaço do músculo, troque o exercício."))
        if (Cuidado.JOELHO in p.cuidados) add(atencao("Joelho", "Desça só até onde não dói e sem pressa. Se doer, diminua o movimento ou troque o exercício."))
        if (Cuidado.OMBRO in p.cuidados) add(atencao("Ombro", "Evite puxar ou empurrar por trás da cabeça. Se doer ao levantar o braço, pare na altura que não dói."))
        if (Cuidado.PRESSAO_ALTA in p.cuidados) add(atencao("Pressão alta", "Converse com seu médico antes de começar. Nunca prenda o ar, evite carga máxima e isometria longa."))
        if (Cuidado.PRESSAO_BAIXA in p.cuidados || p.idade == Idade.DE_60) add(Regra("Entre séries", "Levante devagar dos aparelhos e beba água."))
        if (Cuidado.DIABETES in p.cuidados) add(atencao("Diabetes", "Combine com seu médico como treinar. Não treine em jejum e tenha algo doce por perto. Tremor ou suor frio: pare."))
        if (Cuidado.CORACAO in p.cuidados) add(atencao("Coração", "Só comece com liberação do seu cardiologista e siga os limites que ele der."))
        if (Cuidado.GRAVIDEZ in p.cuidados) add(atencao("Gravidez", "Só treine com liberação do obstetra. Sangramento, dor ou contração: pare e procure atendimento."))
        if (Cuidado.CIRURGIA in p.cuidados) add(atencao("Cirurgia ou lesão", "Espere a liberação do médico ou fisioterapeuta e siga o que ele permitir."))
        add(atencao("Enjoo", "Pare, sente e beba água. Se não passar, encerre o treino."))
        add(Regra("Dor no peito, tontura forte ou falta de ar", "Pare na hora e procure atendimento médico.", Regra.PARAR))
    }
    val descanso = when {
        p.objetivo == Objetivo.FORCA -> 120
        p.objetivo == Objetivo.FOLEGO && !leve -> 60
        p.objetivo != null || leve -> 90
        else -> null
    }
    return Recomendacao(regras, descanso, true.takeIf { iniciante })
}

/** Junta as escolhidas às que já existem: mesmo título troca no lugar; as novas entram antes das de parar. */
fun juntarRegras(atuais: List<Regra>, novas: List<Regra>): List<Regra> {
    val porTitulo = novas.associateBy { simples(it.titulo) }
    val trocadas = atuais.map { porTitulo[simples(it.titulo)] ?: it }
    val jaTem = atuais.map { simples(it.titulo) }.toSet()
    val (parar, resto) = (trocadas + novas.filter { simples(it.titulo) !in jaTem }).partition { it.nivel == Regra.PARAR }
    return resto + parar
}
