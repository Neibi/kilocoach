// Diese Datei registriert den Navigationsgraphen des Features intake: Startziel ist IntakeRoute mit IntakeScreen (samt IntakeViewModel, DishListViewModel und BarcodeViewModel, 26b), die Getränkeverwaltung DrinkTypesRoute und den Foto-Graphen (PhotoGraphRoute, Aufgabe 26) mit PhotoEntryScreen und ComponentEditScreen (ComponentEditRoute, Aufgabe 26a, gleiches PhotoViewModel). Mit entryId (26c) zeigt PhotoRoute den gespeicherten Eintrag als Vorschlag (D-92). IntakeRoute.mode setzt den Anfangs-Reiter (Getränke, D-101); der Reiter Getränke öffnet über die DrinkTypesRoute die Getränkeverwaltung.
// Das + an einem Eintrag mit Zutaten (D-113) öffnet ihn mit copyOf (neuer Eintrag statt Ändern). „Mit Zutaten erfassen“ (D-105) öffnet ihn mit manualMode für den gewählten Tag. Die Gericht-Seite (36b, D-104) ist derselbe Graph mit dishMode; nach Speichern oder Löschen geht es zurück in die Gerichteliste.
// Die Routen stehen in Routes.kt, die Abhängigkeiten kommen über IntakeDependencies; :app (KilocoachNavHost) ruft die Funktion auf.
package de.apps.kilocoach.intake

import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import de.apps.kilocoach.domain.time.LogicalDate
import de.apps.kilocoach.intake.barcode.BarcodeViewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import de.apps.kilocoach.intake.dishes.DishListViewModel
import de.apps.kilocoach.intake.drinks.DrinkTypeListScreen
import de.apps.kilocoach.intake.drinks.DrinkTypeListViewModel
import de.apps.kilocoach.intake.drinks.DrinksTab
import de.apps.kilocoach.intake.photo.PhotoEntryScreen
import de.apps.kilocoach.intake.photo.PhotoViewModel
import de.apps.kilocoach.intake.photo.edit.ComponentEditScreen
import de.apps.kilocoach.intake.photo.photoViewModelFactory

/**
 * Graph des Features intake; Startziel ist [IntakeRoute] (heute). Der verschachtelte [PhotoGraphRoute] (Aufgabe 26) trägt das [PhotoViewModel];
 * [onOpenAiSettings] öffnet Einstellungen → KI (das Feature kennt feature-profile nicht, :app verdrahtet es); [onOpenDayCheck] öffnet den Tagescheck des gewählten Tages (Link in IntakeScreen).
 */
fun NavGraphBuilder.intakeGraph(
    deps: IntakeDependencies,
    navController: NavController,
    onOpenAiSettings: () -> Unit,
    onOpenDayCheck: (LogicalDate) -> Unit = {},
) {
    navigation<IntakeGraphRoute>(startDestination = IntakeRoute()) {
        composable<IntakeRoute> { entry ->
            val route = entry.toRoute<IntakeRoute>()
            val viewModel: IntakeViewModel = viewModel(factory = IntakeViewModel.factory(deps, route.dateIso))
            val dishViewModel: DishListViewModel = viewModel(factory = DishListViewModel.factory(deps))
            val barcodeViewModel: BarcodeViewModel = viewModel(factory = BarcodeViewModel.factory(deps))
            IntakeScreen(
                viewModel,
                dishViewModel,
                barcodeViewModel,
                initialMode = route.mode,
                onOpenDayCheck = onOpenDayCheck,
                drinksTab = { date -> DrinksTab(deps, date, onOpenTypes = { navController.navigate(DrinkTypesRoute) }) },
                onOpenPhoto = { date, gallery -> navController.navigate(PhotoGraphRoute(date.toString(), gallery)) },
                onOpenManual = { date, name -> navController.navigate(PhotoGraphRoute(date.toString(), false, dishName = name, manualMode = true)) },
                onOpenDish = { id, name -> navController.navigate(PhotoGraphRoute(null, false, dishMode = true, dishId = id, dishName = name)) },
                onOpenCopyEntry = { id, date -> navController.navigate(PhotoGraphRoute(date.toString(), false, copyOf = id)) },
                onOpenPhotoEntry = { id, date -> navController.navigate(PhotoGraphRoute(date.toString(), false, id)) },
            )
        }
        navigation<PhotoGraphRoute>(startDestination = PhotoRoute) {
            composable<PhotoRoute> { entry ->
                val graphEntry = remember(entry) { navController.getBackStackEntry<PhotoGraphRoute>() }
                val route = graphEntry.toRoute<PhotoGraphRoute>()
                val appContext = LocalContext.current.applicationContext
                val viewModel: PhotoViewModel = viewModel(
                    viewModelStoreOwner = graphEntry,
                    factory = photoViewModelFactory(deps, appContext, route.dateIso, route.entryId, route.dishMode, route.dishId, route.dishName, route.manualMode, route.copyOf),
                )
                PhotoEntryScreen(
                    viewModel = viewModel,
                    gallery = route.gallery,
                    onClose = { navController.popBackStack<PhotoGraphRoute>(inclusive = true) },
                    onOpenAiSettings = onOpenAiSettings,
                    onEdit = { navController.navigate(ComponentEditRoute) },
                )
            }
            composable<ComponentEditRoute> {
                val graphEntry = remember(it) { navController.getBackStackEntry<PhotoGraphRoute>() }
                val route = graphEntry.toRoute<PhotoGraphRoute>()
                val appContext = LocalContext.current.applicationContext
                val viewModel: PhotoViewModel = viewModel(
                    viewModelStoreOwner = graphEntry,
                    factory = photoViewModelFactory(deps, appContext, route.dateIso, route.entryId, route.dishMode, route.dishId, route.dishName, route.manualMode, route.copyOf),
                )
                ComponentEditScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
        }
        composable<DrinkTypesRoute> {
            val viewModel: DrinkTypeListViewModel = viewModel(factory = DrinkTypeListViewModel.factory(deps))
            DrinkTypeListScreen(viewModel)
        }
    }
}
