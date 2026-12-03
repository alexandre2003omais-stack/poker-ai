package br.com.pokerai.ui.screens

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private data class Lesson(
    val title: String,
    val explanation: String,
    val question: String,
    val answers: List<String>,
    val correct: Int,
    val feedback: String,
)

private data class CourseModule(
    val title: String,
    val subtitle: String,
    val lessons: List<Lesson>,
)

private val courseModules = listOf(
    CourseModule("01. Primeiros passos", "Entenda o objetivo e como uma mão acontece.", listOf(
        Lesson("O objetivo do Texas Hold'em", "Você recebe duas cartas fechadas. Cinco cartas comunitárias podem ser abertas na mesa. Seu objetivo é formar a melhor mão de cinco cartas usando qualquer combinação das suas duas cartas e das cinco comunitárias. Você também pode ganhar se todos os adversários desistirem.", "Quantas cartas comunitárias podem ser abertas?", listOf("Três", "Cinco", "Sete"), 1, "No Texas Hold'em são até cinco cartas comunitárias: flop (3), turn (1) e river (1)."),
        Lesson("As etapas de uma mão", "Pré-flop: cada jogador recebe duas cartas. Flop: três cartas comunitárias. Turn: quarta carta. River: quinta carta. Depois das rodadas de apostas, se ainda houver mais de um jogador, acontece o showdown.", "Quantas cartas são abertas no flop?", listOf("Duas", "Três", "Quatro"), 1, "O flop sempre abre três cartas comunitárias de uma vez."),
        Lesson("Como ganhar uma mão", "Você pode vencer mostrando a melhor combinação de cinco cartas no showdown ou fazendo todos os outros jogadores desistirem. Não é obrigatório chegar ao river para ganhar.", "É possível ganhar sem mostrar suas cartas?", listOf("Sim, se todos desistirem", "Não, sempre há showdown", "Só com par de ases"), 0, "Se todos os adversários foldarem, você ganha o pote sem mostrar suas cartas."),
    )),
    CourseModule("02. Ranking das mãos", "Aprenda a reconhecer as combinações, da mais forte à mais fraca.", listOf(
        Lesson("Royal flush e straight flush", "Royal flush é A-K-Q-J-10 do mesmo naipe. Straight flush é uma sequência de cinco cartas do mesmo naipe. O ás pode ser alto (10-J-Q-K-A) ou baixo na sequência A-2-3-4-5, mas não conecta K-A-2.", "Qual mão é a mais forte do pôquer tradicional?", listOf("Quadra", "Royal flush", "Full house"), 1, "Royal flush é a sequência máxima do mesmo naipe."),
        Lesson("Quadra, full house e flush", "Quadra: quatro cartas do mesmo valor. Full house: uma trinca mais um par. Flush: cinco cartas do mesmo naipe, sem precisar estarem em sequência. Na comparação, quadra vence full house, que vence flush.", "O que forma um full house?", listOf("Duas duplas", "Trinca e um par", "Cinco cartas do mesmo naipe"), 1, "Full house é uma trinca e um par."),
        Lesson("Sequência, trinca, dois pares e par", "Sequência: cinco valores consecutivos. Trinca: três cartas do mesmo valor. Dois pares: duas duplas diferentes. Par: duas cartas do mesmo valor. Carta alta é usada quando nenhuma combinação aparece.", "Qual mão vence: dois pares ou uma trinca?", listOf("Dois pares", "Trinca", "Empate sempre"), 1, "Trinca vence dois pares."),
        Lesson("Desempates e kickers", "Quando jogadores têm a mesma categoria, compare primeiro os valores que formam a combinação. Se ainda empatar, compare os kickers em ordem. Na melhor mão de cinco cartas, naipes não desempatarão. Se as cinco melhores cartas forem iguais, o pote é dividido.", "Dois jogadores têm o mesmo par. O que pode decidir?", listOf("A cor do naipe", "Os kickers", "Quem apostou primeiro"), 1, "Os kickers são as cartas laterais que completam a melhor mão."),
    )),
    CourseModule("03. Posições e blinds", "Descubra por que agir por último é uma vantagem.", listOf(
        Lesson("Dealer e posições", "O botão do dealer marca a posição de referência e gira uma posição a cada mão. Small blind e big blind ficam à esquerda do botão. Em geral, posições finais (cutoff e botão) têm vantagem porque agem depois no pós-flop.", "Qual posição normalmente tem mais informação no pós-flop?", listOf("Botão", "Small blind", "Big blind"), 0, "O botão costuma agir por último nas rodadas pós-flop e vê as ações dos demais antes de decidir."),
        Lesson("Small blind e big blind", "Os blinds são apostas obrigatórias que iniciam o pote. O small blind fica à esquerda do botão e o big blind à esquerda do small blind. No pré-flop, a ação começa à esquerda do big blind; nas rodadas seguintes, começa no primeiro jogador ativo à esquerda do botão.", "Quem coloca o big blind?", listOf("O jogador à esquerda do small blind", "O dealer sempre", "Quem tiver menos fichas"), 0, "O big blind fica imediatamente à esquerda do small blind."),
    )),
    CourseModule("04. Apostas e decisões", "Entenda fold, check, call, bet e raise.", listOf(
        Lesson("Fold, check e call", "Fold é desistir da mão. Check é passar a ação sem apostar, permitido quando ninguém apostou naquela rodada. Call é pagar o valor da aposta atual para continuar na mão.", "Quando você pode dar check?", listOf("Quando existe uma aposta para pagar", "Quando ainda não há aposta na rodada", "Sempre que quiser"), 1, "Check só é possível quando não há aposta pendente para você pagar."),
        Lesson("Bet, raise e all-in", "Bet é fazer a primeira aposta da rodada. Raise é aumentar uma aposta existente. All-in é colocar todas as fichas restantes em jogo. Regras de tamanho mínimo e reabertura de ação podem variar conforme a estrutura e as regras da mesa.", "Você aumenta uma aposta que já existe. Qual ação é essa?", listOf("Bet", "Raise", "Check"), 1, "Raise significa aumentar uma aposta que já foi feita."),
        Lesson("Pot, stack e posição", "Pote (pot) é o total de fichas disputadas. Stack é a quantidade de fichas que você tem. Antes de agir, observe o tamanho do pote, as fichas efetivas dos jogadores envolvidos e sua posição.", "O que significa stack?", listOf("Total de cartas na mesa", "Suas fichas disponíveis", "O valor do small blind"), 1, "Stack é a quantidade de fichas que o jogador tem para jogar."),
    )),
    CourseModule("05. Probabilidades básicas", "Comece a pensar em outs, odds e preço do call.", listOf(
        Lesson("O que são outs", "Outs são cartas ainda desconhecidas que podem melhorar sua mão para provavelmente vencer. Conte apenas cartas que realmente ajudam; algumas podem não ser outs limpos se também completarem uma mão melhor para o adversário.", "Você tem quatro cartas para um flush e precisa de mais uma. Quantos outs de naipe normalmente restam?", listOf("Nove", "Quatro", "Treze"), 0, "Normalmente nove cartas daquele naipe ainda podem completar seu flush, assumindo que nenhuma esteja conhecida."),
        Lesson("Regra do 2 e do 4", "Como estimativa rápida: no flop, multiplique seus outs por 4 para estimar a chance de acertar até o river; no turn, multiplique por 2 para estimar a chance no river. É uma aproximação, não uma probabilidade exata, e pressupõe outs limpos.", "Com 9 outs no flop, qual estimativa rápida até o river?", listOf("18%", "36%", "54%"), 1, "9 × 4 ≈ 36%. É uma estimativa aproximada."),
        Lesson("Pot odds em linguagem simples", "Pot odds comparam o preço do call com o pote que você pode ganhar. Exemplo: há 100 no pote e o adversário aposta 50. Você paga 50 para disputar um pote final de 200. Precisa vencer pelo menos 25% das vezes para o call empatar no longo prazo, ignorando apostas futuras.", "Pote 100, aposta 50. Depois do seu call, o pote final será 200. Qual equity mínima aproximada para empatar?", listOf("10%", "25%", "50%"), 1, "Você paga 50 para disputar 200: 50 ÷ 200 = 25%."),
    )),
    CourseModule("06. Estratégia para iniciantes", "Crie bons hábitos antes de tentar jogadas avançadas.", listOf(
        Lesson("Seleção de mãos iniciais", "Nem toda mão merece entrar no pote. Pares altos e cartas altas conectadas costumam ser mais fortes. Mãos fracas e desconectadas ficam difíceis de jogar, especialmente fora de posição. A seleção correta depende da posição, tamanho dos stacks e ações anteriores.", "Por que a posição importa ao escolher mãos iniciais?", listOf("Porque muda a ordem e a informação disponível", "Porque muda o valor das cartas", "Porque o botão recebe cartas extras"), 0, "A posição muda quem age primeiro e quanto de informação você tem antes de decidir."),
        Lesson("Evite perseguir perdas", "Não aumente apostas só porque perdeu a mão anterior. Isso é tilt e costuma levar a decisões piores. Faça pausas, respeite seu limite de fichas e avalie a qualidade da decisão, não apenas o resultado de uma mão.", "Você perdeu duas mãos seguidas. Qual é a melhor atitude?", listOf("Dobrar as apostas para recuperar", "Manter o plano e avaliar com calma", "Jogar qualquer mão"), 1, "Mantenha o plano e evite perseguir perdas."),
        Lesson("Revisão de mãos", "Depois de jogar, registre a situação: posição, cartas, tamanho dos stacks, ações e motivo da decisão. Pergunte: o que eu sabia naquele momento? Minha decisão fazia sentido com essa informação? Uma boa decisão pode perder e uma decisão ruim pode ganhar.", "O que deve ser avaliado ao revisar uma mão?", listOf("Só se ganhou o pote", "A qualidade da decisão com as informações disponíveis", "A sorte do adversário"), 1, "O foco é o processo de decisão, não somente o resultado."),
    )),
)

private const val PREFS_NAME = "poker_training_progress"
private const val COMPLETED_KEY = "completed_lessons"

@Composable
fun TrainingScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    var completed by remember { mutableStateOf(prefs.getStringSet(COMPLETED_KEY, emptySet())?.toSet() ?: emptySet()) }
    var selectedModule by remember { mutableIntStateOf(-1) }
    var selectedLesson by remember { mutableIntStateOf(-1) }
    var selectedAnswer by remember { mutableIntStateOf(-1) }
    var submitted by remember { mutableStateOf(false) }
    val totalLessons = courseModules.sumOf { it.lessons.size }
    val progress = completed.size.toFloat() / totalLessons

    if (selectedModule >= 0 && selectedLesson >= 0) {
        val lesson = courseModules[selectedModule].lessons[selectedLesson]
        Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            OutlinedButton(onClick = { selectedLesson = -1; selectedAnswer = -1; submitted = false }) { Text("← Voltar ao módulo") }
            Text(courseModules[selectedModule].title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Text(lesson.title, style = MaterialTheme.typography.headlineSmall)
            Text(lesson.explanation, style = MaterialTheme.typography.bodyLarge)
            Text("Vamos conferir se você entendeu:", style = MaterialTheme.typography.titleMedium)
            Text(lesson.question, style = MaterialTheme.typography.bodyLarge)
            lesson.answers.forEachIndexed { index, answer ->
                OutlinedButton(onClick = { if (!submitted) selectedAnswer = index }, modifier = Modifier.fillMaxWidth(), enabled = !submitted) {
                    Text(if (selectedAnswer == index) "✓  $answer" else answer)
                }
            }
            if (!submitted) {
                Button(onClick = { submitted = true }, enabled = selectedAnswer >= 0, modifier = Modifier.fillMaxWidth()) { Text("Conferir resposta") }
            } else {
                val isCorrect = selectedAnswer == lesson.correct
                Text(if (isCorrect) "Resposta correta!" else "Ainda não. Vamos aprender com o erro.", color = if (isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium)
                Text(lesson.feedback, style = MaterialTheme.typography.bodyMedium)
                Button(onClick = {
                    if (isCorrect) {
                        completed = completed + "$selectedModule:$selectedLesson"
                        prefs.edit().putStringSet(COMPLETED_KEY, completed).apply()
                    }
                    selectedLesson = -1
                    selectedAnswer = -1
                    submitted = false
                }, modifier = Modifier.fillMaxWidth()) { Text(if (isCorrect) "Concluir aula" else "Voltar e tentar novamente") }
            }
        }
        return
    }

    LazyColumn(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Academia POKER AI", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text("Do zero ao jogo consciente. Estude no seu ritmo e teste o que aprendeu.", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.width(4.dp))
            Text(completed.size.toString() + " de " + totalLessons + " aulas concluídas", style = MaterialTheme.typography.labelLarge)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
        }
        items(courseModules) { module ->
            val moduleIndex = courseModules.indexOf(module)
            val done = module.lessons.indices.count { "$moduleIndex:$it" in completed }
            Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(module.title, style = MaterialTheme.typography.titleMedium)
                    Text(module.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(done.toString() + "/" + module.lessons.size + " aulas concluídas", style = MaterialTheme.typography.labelMedium)
                    module.lessons.forEachIndexed { lessonIndex, lesson ->
                        OutlinedButton(onClick = {
                            selectedModule = moduleIndex
                            selectedLesson = lessonIndex
                            selectedAnswer = -1
                            submitted = false
                        }, modifier = Modifier.fillMaxWidth()) {
                            val mark = if ("$moduleIndex:$lessonIndex" in completed) "✓ " else ""
                            Text(mark + lesson.title)
                        }
                    }
                }
            }
        }
        item {
            Text("Aprenda primeiro em ambiente de estudo ou com fichas fictícias. O conteúdo é educativo e não garante resultados financeiros.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
