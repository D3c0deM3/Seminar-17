package uz.ttpu.hiltlab.feature.notes

import androidx.compose.runtime.remember
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navigation

object NotesRoutes {
    const val NOTES = "notes"
    const val DETAIL = "note/{${NoteDetailViewModel.NOTE_ID_ARG}}"
    fun detail(id: Long) = "note/$id"
    const val EDIT_GRAPH = "edit"
    const val EDIT_TITLE = "edit/title"
    const val EDIT_BODY = "edit/body"
    const val USERS = "users"
}

/** The feature's destinations. The app's NavHost includes them and adds its own. */
fun NavGraphBuilder.notesGraph(navController: NavController, onOpenLab: () -> Unit) {
    composable(NotesRoutes.NOTES) {
        NotesScreen(
            vm = hiltViewModel(),
            onOpenNote = { navController.navigate(NotesRoutes.detail(it)) },
            onNewDraft = { navController.navigate(NotesRoutes.EDIT_GRAPH) },
            onOpenUsers = { navController.navigate(NotesRoutes.USERS) },
            onOpenLab = onOpenLab,
        )
    }

    // Q22: the argument goes into the ViewModel's SavedStateHandle.
    composable(
        NotesRoutes.DETAIL,
        arguments = listOf(navArgument(NoteDetailViewModel.NOTE_ID_ARG) { type = NavType.LongType }),
    ) {
        NoteDetailScreen(hiltViewModel())
    }

    // Q25: nested graph. Both screens get the DraftViewModel of the "edit" back-stack entry.
    navigation(startDestination = NotesRoutes.EDIT_TITLE, route = NotesRoutes.EDIT_GRAPH) {
        composable(NotesRoutes.EDIT_TITLE) { entry ->
            val graphEntry = remember(entry) { navController.getBackStackEntry(NotesRoutes.EDIT_GRAPH) }
            EditTitleScreen(
                vm = hiltViewModel<DraftViewModel>(graphEntry),
                onNext = { navController.navigate(NotesRoutes.EDIT_BODY) },
            )
        }
        composable(NotesRoutes.EDIT_BODY) { entry ->
            val graphEntry = remember(entry) { navController.getBackStackEntry(NotesRoutes.EDIT_GRAPH) }
            EditBodyScreen(
                vm = hiltViewModel<DraftViewModel>(graphEntry),
                // Leaving the graph pops "edit" -> its ViewModelStore is cleared -> onCleared() is logged.
                onDone = { navController.popBackStack(NotesRoutes.EDIT_GRAPH, inclusive = true) },
            )
        }
    }

    composable(NotesRoutes.USERS) { UsersScreen(hiltViewModel()) }
}
