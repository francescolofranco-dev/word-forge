package com.wordforge.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.wordforge.domain.ReviewPromptPolicy
import com.wordforge.domain.ReviewPromptState
import com.wordforge.ui.screens.StatisticsScreen
import com.wordforge.ui.screens.AddWordScreen
import com.wordforge.ui.screens.EditWordScreen
import com.wordforge.ui.screens.ExercisePromptScreen
import com.wordforge.ui.screens.HowItWorksScreen
import com.wordforge.ui.screens.OverdueReviewScreen
import com.wordforge.ui.screens.QuizScreen
import com.wordforge.ui.screens.RandomPracticeScreen
import com.wordforge.ui.screens.WordDetailScreen
import com.wordforge.ui.screens.WordListScreen
import com.wordforge.ui.theme.ThemeMode
import com.wordforge.viewmodel.WordViewModel
import com.wordforge.data.ReminderFrequency

@Composable
fun NavGraph(
    navController: NavHostController,
    themeMode: ThemeMode,
    onThemeModeChange: (ThemeMode) -> Unit,
    reminderFrequency: ReminderFrequency,
    onReminderFrequencyChange: (ReminderFrequency) -> Unit,
    notificationsGranted: Boolean,
    shouldOfferNotifications: Boolean,
    onNotificationEducationShown: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onboardingComplete: Boolean = true,
    reviewPromptState: ReviewPromptState = ReviewPromptState(),
    reviewPromptCheckTimeMs: Long = System.currentTimeMillis(),
    onRateApp: () -> Unit = {},
    onSnoozeReviewPrompt: () -> Unit = {},
    onDeclineReviewPrompt: () -> Unit = {},
    viewModel: WordViewModel = viewModel()
) {
    val allWords by viewModel.allWords.collectAsStateWithLifecycle()
    val showReviewPrompt = remember(
        allWords,
        reviewPromptState,
        onboardingComplete,
        reviewPromptCheckTimeMs,
    ) {
        ReviewPromptPolicy.shouldShowPrompt(
            words = allWords,
            state = reviewPromptState,
            onboardingComplete = onboardingComplete,
            nowMs = maxOf(reviewPromptCheckTimeMs, System.currentTimeMillis()),
        )
    }

    NavHost(
        navController = navController,
        startDestination = Screen.WordList.route
    ) {
        composable(Screen.WordList.route) {
            WordListScreen(
                viewModel = viewModel,
                onNavigateToExercisePrompt = { navController.navigate(Screen.ExercisePrompt.route) },
                onNavigateToStatistics = { navController.navigate(Screen.Statistics.route) },
                onNavigateToAddWord = {
                    navController.navigate(Screen.AddWord.route)
                },
                onNavigateToDetail = { wordId ->
                    navController.navigate(Screen.WordDetail.createRoute(wordId))
                },
                onNavigateToHowItWorks = {
                    navController.navigate(Screen.HowItWorks.route)
                },
                onNavigateToOverdueReview = {
                    navController.navigate(Screen.OverdueReview.route)
                },
                onNavigateToRandomPractice = {
                    navController.navigate(Screen.RandomPractice.route)
                },
                onNavigateToEdit = { wordId ->
                    navController.navigate(Screen.EditWord.createRoute(wordId))
                },
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                reminderFrequency = reminderFrequency,
                onReminderFrequencyChange = onReminderFrequencyChange,
                notificationsGranted = notificationsGranted,
                onRequestNotificationPermission = onRequestNotificationPermission,
                showReviewPrompt = showReviewPrompt,
                onRateApp = onRateApp,
                onSnoozeReviewPrompt = onSnoozeReviewPrompt,
                onDeclineReviewPrompt = onDeclineReviewPrompt,
            )
        }

        composable(Screen.ExercisePrompt.route) {
            ExercisePromptScreen(words = allWords, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.Statistics.route) {
            StatisticsScreen(words = allWords, onNavigateBack = { navController.popBackStack() })
        }

        composable(Screen.OverdueReview.route) {
            OverdueReviewScreen(
                viewModel = viewModel,
                onFinished = { navController.popBackStack() },
                showReviewPrompt = showReviewPrompt,
                onRateApp = onRateApp,
                onSnoozeReviewPrompt = onSnoozeReviewPrompt,
                onDeclineReviewPrompt = onDeclineReviewPrompt,
            )
        }

        composable(Screen.RandomPractice.route) {
            RandomPracticeScreen(
                words = allWords,
                onFinished = { navController.popBackStack() },
            )
        }

        composable(Screen.HowItWorks.route) {
            HowItWorksScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.AddWord.route) {
            val words by viewModel.allWords.collectAsStateWithLifecycle()
            AddWordScreen(
                onAddItem = viewModel::addItem,
                onNavigateBack = {
                    navController.popBackStack()
                },
                existingItems = words,
                shouldOfferNotifications = shouldOfferNotifications,
                onNotificationEducationShown = onNotificationEducationShown,
                onRequestNotificationPermission = onRequestNotificationPermission,
            )
        }

        composable(
            route = Screen.Quiz.route,
            arguments = listOf(navArgument("wordId") { type = NavType.StringType })
        ) { backStackEntry ->
            val wordId = backStackEntry.arguments?.getString("wordId") ?: return@composable
            QuizScreen(
                wordId = wordId,
                viewModel = viewModel,
                onFinished = {
                    navController.popBackStack()
                }
            )
        }

        composable(
            route = Screen.WordDetail.route,
            arguments = listOf(navArgument("wordId") { type = NavType.StringType })
        ) { backStackEntry ->
            val wordId = backStackEntry.arguments?.getString("wordId") ?: return@composable
            WordDetailScreen(
                wordId = wordId,
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                },
                onNavigateToQuiz = { id ->
                    navController.navigate(Screen.Quiz.createRoute(id))
                },
                onNavigateToEdit = { id ->
                    navController.navigate(Screen.EditWord.createRoute(id))
                }
            )
        }

        composable(
            route = Screen.EditWord.route,
            arguments = listOf(navArgument("wordId") { type = NavType.StringType })
        ) { backStackEntry ->
            val wordId = backStackEntry.arguments?.getString("wordId") ?: return@composable
            EditWordScreen(
                wordId = wordId,
                viewModel = viewModel,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
