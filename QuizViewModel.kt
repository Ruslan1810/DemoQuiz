package ru.synergy.abiturients.welcome.presenter.quiz

import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import ru.synergy.abiturients.applicationForm.dataprovider.IFormDataProvider
import ru.synergy.abiturients.applicationForm.navigation.ApplicationFormDestinations
import ru.synergy.abiturients.core.base.FeatureViewModel
import ru.synergy.abiturients.core.models.TypeForm
import ru.synergy.abiturients.core.navigation.compose.NavigationManager
import ru.synergy.abiturients.core.utils.Constants.STRING_SEMICOLON
import ru.synergy.abiturients.domain.model.univer.quiz.QuizModel
import ru.synergy.abiturients.domain.usecases.QuizUseCase
import ru.synergy.abiturients.home.navigation.HomeDestinations
import ru.synergy.abiturients.welcome.dataprovider.IQuizDataProvider
import ru.synergy.abiturients.welcome.models.Constants.digital
import ru.synergy.abiturients.welcome.models.TypeQuiz

@HiltViewModel
internal class QuizViewModel @Inject constructor(
    private val dataProvider: IFormDataProvider,
    private val navigationManager: NavigationManager,
    private val useCase: QuizUseCase,
    private val provider: IQuizDataProvider,
) : FeatureViewModel<QuizContract.Event, QuizContract.State, QuizContract.Effect>() {

    init {
        getQuizData()
        getSaveQuizData()
    }

    override fun handleEvents(event: QuizContract.Event) {
        when (event) {
            is QuizContract.Event.ActionsEvent -> onEventSelected(event)
        }
    }

    override fun setInitialState() = QuizContract.State.initial

    private fun onEventSelected(event: QuizContract.Event.ActionsEvent) {
        when (event) {
            QuizContract.Event.ActionsEvent.GoToHome -> {
                navigationManager.replaceCurrent(direction = HomeDestinations.Common.COMMON_ROOT_ROUT)
            }

            QuizContract.Event.ActionsEvent.ShowShimmer -> setState { copy(isLoad = true) }

            QuizContract.Event.ActionsEvent.CloseShimmer -> viewModelScope.launch {
                /** Апи запрос происходит на экране welcome, задержка нужна чтобы был виден шимер **/
                delay(DELAY_CLOSE_SHIMMER)
                setState { copy(isLoad = false) }
            }

            is QuizContract.Event.ActionsEvent.SelectAnswer -> viewModelScope.launch {
                setState {
                    val nextQuestionId = event.answer.nextquestionid

                    copy(
                        answers = currentState.answers.toMutableMap().apply {
                            put(currentState.currentQuestionId, event.answer)
                        },
                        activeQuiz = if (nextQuestionId == null) {
                            currentState.activeQuiz
                        } else {
                            getUpdatedQuiz(nextQuestionId)
                        },
                    )
                }
                /** задержка нужна чтобы пользовател видел свой выбор,
                 *  иначе происходит моментальный переход на другой квиз**/
                delay(DELAY_SCROLL_TO_NEXT)

                updateCurrentQuestionId(
                    answerNextQuestionId = event.answer.nextquestionid,
                    introduction = event.introduction,
                )
                useCase.setQuizAnswers(currentState.answers)
                setRemainsQuiz()
            }

            is QuizContract.Event.ActionsEvent.NextQuestion -> {
                val answer = currentState.answers[currentState.currentQuestionId]
                val nextQuestionId = currentState.answers[currentState.currentQuestionId]?.nextquestionid

                setState {
                    copy(
                        answers = currentState.answers.toMutableMap().apply {
                            if (answer != null) {
                                put(currentState.currentQuestionId, answer)
                            }
                        },
                        activeQuiz = if (nextQuestionId == null) {
                            currentState.activeQuiz
                        } else {
                            getUpdatedQuiz(nextQuestionId)
                        },
                    )
                }

                updateCurrentQuestionId(nextQuestionId, event.introduction)
            }

            QuizContract.Event.ActionsEvent.PreviousQuestion -> {
                val currentQuestionIndex = currentState.activeQuiz
                    .indexOfFirst { it.id == currentState.currentQuestionId }
                if (currentQuestionIndex > digital.i0) {
                    setState {
                        copy(
                            currentQuestionId = currentState.activeQuiz[currentQuestionIndex - digital.i1].id,
                        )
                    }
                }
            }
        }
    }

    private fun getQuizData() {
        setEvent(event = QuizContract.Event.ActionsEvent.ShowShimmer)
        viewModelScope.launch {
            provider.getQuizData()
                .filterNotNull()
                .collect { quizData ->

                    val defaultList = quizData.quiz
                        .filter {
                            it.type.uppercase() != TypeQuiz.COURSES.name &&
                                it.type.uppercase() != TypeQuiz.BUSINESS.name
                        }
                        .sortedWith(
                            compareBy {
                                when (it.type) {
                                    TypeQuiz.INTRODUCTION.name -> digital.i1
                                    TypeQuiz.DEFAULT.name -> digital.i2
                                    else -> digital.i3
                                }
                            },
                        )

                    setState {
                        copy(
                            quizAllVariants = quizData.quiz,
                            activeQuiz = defaultList,
                            currentQuestionId = quizData.quiz.firstOrNull()?.id.orEmpty(),
                        )
                    }
                }
        }

        setEvent(event = QuizContract.Event.ActionsEvent.CloseShimmer)
    }

    private fun getUpdatedQuiz(nextQuestionId: String): List<QuizModel> {
        val nextQuestionIndex =
            currentState.quizAllVariants.indexOfFirst { it.id == nextQuestionId }
        return buildList {
            addAll(currentState.quizAllVariants.take(digital.i2))
            currentState.quizAllVariants.getOrNull(nextQuestionIndex)?.let { add(it) }
            currentState.quizAllVariants.getOrNull(nextQuestionIndex + digital.i1)?.let { add(it) }
            currentState.quizAllVariants.getOrNull(nextQuestionIndex + digital.i2)?.let { add(it) }
        }
    }

    private fun updateCurrentQuestionId(answerNextQuestionId: String?, introduction: String) {
        val currentQuestionIndex = currentState.activeQuiz
            .indexOfFirst { it.id == currentState.currentQuestionId }
        val nextQuestionId = answerNextQuestionId
            ?: currentState.activeQuiz.getOrNull(currentQuestionIndex + digital.i1)?.id

        if (currentState.activeQuiz.find { it.id == nextQuestionId } != null) {
            setState {
                copy(
                    currentQuestionId = nextQuestionId.orEmpty(),
                )
            }
        } else {
            sendCommentToProvider(
                currentState = currentState,
                dataProvider = dataProvider,
                introduction = introduction,
            )

            navigationManager.navigate(
                direction =
                ApplicationFormDestinations.Common.Form.getNavigationRoute(TypeForm.TYPE_QUIZ.name),
            )
        }
    }

    private fun sendCommentToProvider(
        currentState: QuizContract.State,
        dataProvider: IFormDataProvider,
        introduction: String,
    ) {
        val comment = currentState.answers.toList()
            .joinToString(STRING_SEMICOLON) { (question, answer) -> "$question - ${answer.title}" }
        dataProvider.setFormData(data = introduction + comment)
    }

    private fun getSaveQuizData() {
        setState { copy(answers = useCase.getQuizAnswers()) }
    }

    private fun setRemainsQuiz() {
        useCase.setRemainsQuiz(size = currentState.activeQuiz.size - currentState.answers.size)
    }
}

private const val DELAY_SCROLL_TO_NEXT = 500L
private const val DELAY_CLOSE_SHIMMER = 200L
