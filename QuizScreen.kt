package ru.synergy.abiturients.welcome.presenter.quiz

import android.annotation.SuppressLint
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.RadioButton
import androidx.compose.material.Scaffold
import androidx.compose.material.Text
import androidx.compose.material.ripple.rememberRipple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import com.synergy.uistyle.R as UIStyleR
import kotlinx.coroutines.flow.Flow
import ru.synergy.abiturients.core.base.ScreenRoute
import ru.synergy.abiturients.qwiz.R
import ru.synergy.abiturients.welcome.models.Constants.digital
import ru.synergy.abiturients.welcome.models.Constants.dimensions
import ru.synergy.abiturients.welcome.models.Constants.fontSize
import ru.synergy.abiturients.welcome.models.StateEventEffectModel
import ru.synergy.mobile.compose.R as ComposeR
import ru.synergy.mobile.compose.R as LibUIR
import ru.synergy.mobile.compose.component.base.utils.IconSource
import ru.synergy.mobile.compose.component.cell.Cell
import ru.synergy.mobile.compose.component.cell.model.CellMiddlePart
import ru.synergy.mobile.compose.component.cell.model.CellRightPart
import ru.synergy.mobile.compose.component.cell.model.CellTexStyle
import ru.synergy.mobile.compose.component.cell.model.CellText
import ru.synergy.mobile.compose.component.impl.button.DsButton
import ru.synergy.mobile.compose.component.impl.button.model.DsButtonIconData
import ru.synergy.mobile.compose.component.impl.button.model.DsButtonSideElement
import ru.synergy.mobile.compose.component.impl.button.model.IconPosition
import ru.synergy.mobile.compose.component.nav_bars.NavBarIconProfile
import ru.synergy.mobile.compose.component.nav_bars.standard.StandardNavBar
import ru.synergy.mobile.compose.component.nav_bars.standard.model.StandardNavBarMiddlePart
import ru.synergy.mobile.compose.component.nav_bars.standard.model.StandardNavBarRightPart
import ru.synergy.mobile.compose.component.progressindicator.ProgressBarStyles
import ru.synergy.mobile.compose.component.progressindicator.ProgressIndicator
import ru.synergy.mobile.compose.component.progressindicator.style.ValueType
import ru.synergy.mobile.compose.core.ViewScale
import ru.synergy.mobile.compose.libui.test.ShimmerLayout
import ru.synergy.mobile.compose.theme_ds.SynergyTheme

private val localStateEventEffectModel = compositionLocalOf<StateEventEffectModel> {
    error("StateEventEffectModel class not found!")
}

@Composable
internal fun QuizNavGraph() {
    val viewModel = hiltViewModel<QuizViewModel>()

    ScreenRoute(viewModel = viewModel) { state, onEventSent, effect ->
        QuizScreen(state = state, onEventSent = onEventSent, effect = effect)
    }
}

@Composable
private fun QuizScreen(
    state: QuizContract.State,
    onEventSent: (QuizContract.Event) -> Unit,
    effect: Flow<QuizContract.Effect>,
) {
    val stateEventEffectModel = StateEventEffectModel(state = state, event = onEventSent, effect = effect)

    CompositionLocalProvider(localStateEventEffectModel provides stateEventEffectModel) {
        Scaffold(
            topBar = { TopBarView() },
        ) { contentPadding ->
            QuizContent(contentPadding = contentPadding)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun QuizContent(contentPadding: PaddingValues) {
    val state = localStateEventEffectModel.current.state
    val questions = state.activeQuiz

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(contentPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        val pagerState = rememberPagerState(pageCount = { questions.size })

        LaunchedEffect(state.currentQuestionId) {
            val currentQuestionIndex = state.activeQuiz
                .indexOfFirst { it.id == state.currentQuestionId }
            if (currentQuestionIndex >= digital.i0 && currentQuestionIndex < questions.size) {
                pagerState.scrollToPage(currentQuestionIndex)
            }
        }

        Column(
            modifier = Modifier,
            verticalArrangement = Arrangement.spacedBy(dimensions.d30Negative),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(digital.f2)
                    .background(
                        color = SynergyTheme.colors.bgPrimary,
                        shape = RoundedCornerShape(
                            bottomEnd = SynergyTheme.dimensions.x8,
                            bottomStart = SynergyTheme.dimensions.x8,
                        ),
                    )
                    .zIndex(digital.f1)
                    .padding(
                        horizontal = SynergyTheme.dimensions.x6,
                    ),
            ) {
                HorizontalPager(
                    state = pagerState,
                    pageSpacing = SynergyTheme.dimensions.d100,
                    userScrollEnabled = false,
                ) {
                    ContentPager()
                }
            }

            Box(
                modifier = Modifier
                    .wrapContentSize()
                    .background(SynergyTheme.colors.bgAccentStatic)
                    .padding(top = SynergyTheme.dimensions.x10, bottom = SynergyTheme.dimensions.x10)
                    .zIndex(digital.f05),
            ) {
                BlockButtons()
            }
        }
    }
}

@Composable
private fun ContentPager() {
    val state = localStateEventEffectModel.current.state

    val questions = state.activeQuiz
    val currentQuestion = questions.firstOrNull { it.id == state.currentQuestionId }
    val currentQuestionIndex = questions.indexOfFirst { it.id == state.currentQuestionId }

    if (state.isLoad) {
        ContentPagerShimmer()
    } else {
        Column(
            Modifier
                .fillMaxSize(),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                modifier = Modifier.padding(
                    top = SynergyTheme.dimensions.x5,
                    bottom = SynergyTheme.dimensions.x3,
                ),
                text = stringResource(
                    R.string.welcome_progress_indicator_title,
                    currentQuestionIndex + digital.i1,
                    questions.size,
                ),
                style = SynergyTheme.typography.text1Semibold.copy(
                    lineHeight = SynergyTheme.fontSize.f22,
                ),
                color = SynergyTheme.colors.textPrimary,
                maxLines = digital.i1,
                textAlign = TextAlign.End,
            )
            ProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                progress = (currentQuestionIndex + digital.i1) / questions.size.toFloat(),
                style = ProgressBarStyles.simpleProgressBar().copy(valueType = ValueType.ONLY_TEXT),
            )
            Text(
                modifier = Modifier.padding(
                    top = SynergyTheme.dimensions.x4,
                    bottom = SynergyTheme.dimensions.x7_5,
                ),
                text = currentQuestion?.title.orEmpty(),
                style = SynergyTheme.typography.title1Semibold.copy(
                    fontSize = SynergyTheme.fontSize.f24,
                    lineHeight = fontSize.f30,
                ),
            )

            BlockAnswers()
        }
    }
}

@SuppressLint("MutableCollectionMutableState")
@Composable
private fun BlockAnswers() {
    val state = localStateEventEffectModel.current.state
    val onEventSent = localStateEventEffectModel.current.event

    val currentQuestion = state.activeQuiz.firstOrNull { it.id == state.currentQuestionId }
    val selectedAnswer = state.answers[state.currentQuestionId]

    val context = LocalContext.current

    Column(
        modifier = Modifier
            .verticalScroll(rememberScrollState()),
    ) {
        currentQuestion?.answers.orEmpty().forEach { answer ->
            Row(
                modifier = Modifier
                    .padding(bottom = SynergyTheme.dimensions.x1_5)
                    .fillMaxWidth()
                    .border(
                        width = SynergyTheme.dimensions.divider,
                        color = if (selectedAnswer == answer) {
                            SynergyTheme.colors.elementsAccent
                        } else {
                            SynergyTheme.colors.elementsBorderCard
                        },
                        shape = SynergyTheme.shapes.large,
                    ),
                verticalAlignment = Alignment.CenterVertically,

            ) {
                Box {
                    Cell(
                        modifier = Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = rememberRipple(
                                color = SynergyTheme.colors.iconSecondary,
                                radius = SynergyTheme.dimensions.x5,
                                bounded = false,
                            ),
                            onClick = {
                                onEventSent(
                                    QuizContract.Event.ActionsEvent.SelectAnswer(
                                        currentQuestionId = state.currentQuestionId,
                                        answer = answer,
                                        introduction = context.getString(R.string.welcomу_introduction_comment),
                                    ),
                                )
                            },
                        ),
                        middlePart = CellMiddlePart(
                            textStyle = CellTexStyle(
                                title = SynergyTheme.typography.textSemibold.copy(
                                    fontSize = SynergyTheme.fontSize.f16,
                                    lineHeight = SynergyTheme.fontSize.f24,
                                ),

                            ),
                            text = CellText(
                                title = AnnotatedString(text = answer.title),
                            ),
                        ),
                        rightPart =
                        CellRightPart.RadioButton(
                            isSelected = selectedAnswer == answer,
                            isEnabled = true,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun BlockButtons() {
    val event = localStateEventEffectModel.current.event
    val state = localStateEventEffectModel.current.state

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(SynergyTheme.dimensions.x7_5),
    ) {
        val previousEnabled = state.activeQuiz.firstOrNull()?.id != state.currentQuestionId
        val nextEnabled = state.answers.containsKey(state.currentQuestionId)

        val context = LocalContext.current

        if (!state.isLoad) {
            DsButton.L(
                modifier = Modifier
                    .align(Alignment.BottomEnd),
                onClick = {
                    event.invoke(
                        QuizContract.Event.ActionsEvent.NextQuestion(
                            introduction = context.getString(R.string.welcomу_introduction_comment),
                        ),
                    )
                },
                sideElement = DsButtonSideElement.Icon(
                    iconData = DsButtonIconData(
                        icon = IconSource.FromResource(
                            resourceId = ComposeR.drawable.ic_20dp_navigation_open,
                            contentDescription = null,
                        ),
                        position = IconPosition.TRAILING,
                    ),
                ),
                text = stringResource(R.string.welcome_btn_title_next),
                color = SynergyTheme.buttonColors.white,
                isFillMaxWidth = !previousEnabled,
                enabled = nextEnabled,
                maxViewScale = ViewScale.M,
            )
            if (previousEnabled) {
                DsButton.L(
                    modifier = Modifier
                        .align(Alignment.BottomStart),
                    onClick = {
                        event.invoke(QuizContract.Event.ActionsEvent.PreviousQuestion)
                    },
                    sideElement = DsButtonSideElement.Icon(
                        iconData = DsButtonIconData(
                            icon = IconSource.FromResource(
                                resourceId = R.drawable.ic_20dp_navigation_arrow_left,
                                contentDescription = null,
                            ),
                        ),
                    ),
                    text = stringResource(R.string.welcome_btn_title_back),
                    color = SynergyTheme.buttonColors.primary,
                    maxViewScale = ViewScale.M,
                )
            }
        }
    }
}

@Composable
private fun ContentPagerShimmer() {
    Column(
        modifier = Modifier
            .fillMaxSize(),
    ) {
        ShimmerLayout {
            Shimmer(
                Modifier
                    .padding(top = SynergyTheme.dimensions.x5)
                    .width(dimensions.d200)
                    .height(dimensions.d20)
                    .clip(SynergyTheme.shapes.extraSmall),
            )
        }
        ShimmerLayout {
            Shimmer(
                Modifier
                    .padding(top = SynergyTheme.dimensions.x3)
                    .fillMaxWidth()
                    .height(dimensions.d6)
                    .clip(SynergyTheme.shapes.small),
            )
        }

        ShimmerLayout {
            Shimmer(
                Modifier
                    .padding(top = SynergyTheme.dimensions.x4)
                    .fillMaxWidth()
                    .height(dimensions.d28)
                    .clip(SynergyTheme.shapes.superSmall),
            )
        }
        ShimmerLayout {
            Shimmer(
                Modifier
                    .padding(
                        top = SynergyTheme.dimensions.x1,
                        bottom = SynergyTheme.dimensions.x7_5,
                    )
                    .width(dimensions.d220)
                    .height(dimensions.d28)
                    .clip(SynergyTheme.shapes.superSmall),
            )
        }
        repeat(digital.i4) {
            ShimmerLayout {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            width = SynergyTheme.dimensions.divider,
                            color = SynergyTheme.colors.elementsBorderCard,
                            shape = SynergyTheme.shapes.large,
                        ),
                    verticalAlignment = Alignment.CenterVertically,

                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = SynergyTheme.dimensions.x4),
                    ) {
                        Shimmer(
                            Modifier
                                .width(dimensions.d100)
                                .height(SynergyTheme.dimensions.x5)
                                .clip(SynergyTheme.shapes.superSmall),
                        )
                    }
                    RadioButton(selected = false, onClick = { })
                }
            }

            Spacer(modifier = Modifier.height(SynergyTheme.dimensions.x1_5))
        }
    }
}

@Composable
private fun TopBarView() {
    StandardNavBar(
        backgroundColor = SynergyTheme.colors.bgPrimary,
        middlePart = StandardNavBarMiddlePart.Title(
            title = stringResource(R.string.welcome_title_qwiz),
        ),
        rightPart = rightPart(),
    )
}

@Composable
private fun rightPart(): StandardNavBarRightPart {
    val event = localStateEventEffectModel.current.event

    return StandardNavBarRightPart.Icons(
        rightIcon = NavBarIconProfile(
            icon = IconSource.FromResource(
                resourceId = LibUIR.drawable.ic_20dp_navigation_close,
                contentDescription = null,
                tint = SynergyTheme.colors.iconSecondary,
            ),
            backgroundColor = UIStyleR.color.backgroundPrimary,
            onClick = {
                event.invoke(QuizContract.Event.ActionsEvent.GoToHome)
            },
        ),
    )
}
