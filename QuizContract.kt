package ru.synergy.abiturients.welcome.presenter.quiz

import ru.synergy.abiturients.core.base.ViewEvent
import ru.synergy.abiturients.core.base.ViewSideEffect
import ru.synergy.abiturients.core.base.ViewState
import ru.synergy.abiturients.core.utils.Constants.STRING_EMPTY
import ru.synergy.abiturients.domain.model.univer.quiz.AnswerModel
import ru.synergy.abiturients.domain.model.univer.quiz.QuizData
import ru.synergy.abiturients.domain.model.univer.quiz.QuizModel

class QuizContract {
    data class State(
        var quizSaveData: Map<Int, QuizData> = mutableMapOf(),
        val quizAllVariants: List<QuizModel>,
        val activeQuiz: List<QuizModel>,
        val currentQuestionId: String,
        val answers: Map<String, AnswerModel>,
        var typeScreen: String = STRING_EMPTY,
        val isLoad: Boolean,
    ) : ViewState {
        companion object {
            val initial = State(
                quizAllVariants = listOf(),
                activeQuiz = listOf(),
                currentQuestionId = STRING_EMPTY,
                answers = emptyMap(),
                isLoad = false,
            )
        }
    }

    sealed class Event : ViewEvent {
        /** Actions section */
        sealed class ActionsEvent : Event() {
            data object GoToHome : ActionsEvent()
            data class SelectAnswer(val currentQuestionId: String, val answer: AnswerModel, val introduction: String) :
                ActionsEvent()

            data object PreviousQuestion : ActionsEvent()
            data class NextQuestion(val introduction: String) : ActionsEvent()
            data object ShowShimmer : ActionsEvent()
            data object CloseShimmer : ActionsEvent()
        }
    }

    sealed class Effect : ViewSideEffect
}
