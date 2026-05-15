# Cinephile — Application Android de découverte cinématographique

Application Android Kotlin permettant de rechercher des films, gérer des watchlists, créer des quiz et obtenir des recommandations personnalisées via l'API **TMDb** (The Movie Database).

**Projet de Licence 3 — Mai 2026**
Auteurs : Walid CHEMSI & Azaza mohamed yassine

---

## 1. Fonctionnalités

### 🔍 Search
Recherche de films avec filtres combinables :
- Recherche par titre (API `/search/movie`)
- Filtre par année (`primary_release_year`)
- Filtre par genre via *chips* Material (6 genres pré-configurés : Action, Comédie, Drame, Horreur, Science-Fiction, Romance)
- Possibilité de chercher uniquement par filtre (bascule automatique vers `/discover/movie` si pas de titre)
- Affichage en grille 2 colonnes avec poster, titre, **réalisateur**, année et note moyenne
- Long-click sur une carte → ajout direct à la watchlist courante

![Search](./screenshots/search.png)
![Recherche par filtres seuls (année + genre)](./screenshots/search_filters.png)

### 🎬 Details
Détails complets d'un film :
- Poster, backdrop, titre, synopsis, durée, genres, tagline
- Réalisateur + casting (5 acteurs principaux)
- `RatingBar` 0.5 → 5 étoiles avec sauvegarde automatique en Room
- Bouton ♡/♥ favori (toggle)
- Bouton + / ✓ Watchlist (ajout/retrait de la watchlist courante)

![Details](./screenshots/details.png)

### 📂 Watchlist & Watchlist Details
- Gestion de plusieurs watchlists (renommer, supprimer, marquer comme courante)
- FAB pour création rapide (nom auto incrémenté)
- Vue détaillée d'une watchlist : posters, réalisateur, icône poubelle pour suppression
- Watchlist courante toujours définie (initialisée au premier lancement)

![Liste des watchlists](./screenshots/watchlist.png)
![Détail d'une watchlist](./screenshots/watchlist_details.png)

### 🎯 Quiz
- Création de quiz associés à une watchlist
- Génération automatique de questions de **2 types** :
  - Année de sortie du film
  - Réalisateur du film
- QCM à 4 choix avec progression et score final
- Distracteurs intelligents (autres films de la watchlist + années proches)

![Quiz en cours](./screenshots/quiz.png)

### ✨ Recommendation
Algorithme **custom**, indépendant du système TMDb (`/recommendations`).

Pipeline en 4 étapes :
1. Récupération des favoris depuis Room
2. Déduction des genres préférés via les détails TMDb des favoris
3. Appel à `/discover/movie` filtré par ces genres
4. Scoring pondéré :
   ```
   score = voteAverage × 2.0
         + (nb_genres_correspondants × 1.5)
         + 1.0  si voteAverage ≥ 7.5
         − 0.1 × (2010 − année)  si film < 2010
   ```
5. Filtrage des films déjà notés/en watchlist, tri décroissant, top 20

![Recommandations personnalisées](./screenshots/recommendation.png)

---

## 2. Architecture & choix techniques

### Diagramme

![Architecture](./screenshots/Diagramme.png)



### Choix techniques

| Couche | Choix | Justification |
|--------|-------|---------------|
| **Architecture** | MVVM | Séparation stricte UI / état / données, ViewModel survit aux rotations |
| **Async** | Kotlin Coroutines + StateFlow | API moderne, structured concurrency, intégration native avec Lifecycle |
| **Network** | Retrofit + OkHttp Interceptor | Standard de l'industrie ; un `Interceptor` injecte automatiquement la clé API et la langue |
| **Persistance** | Room (SQLite) | Type-safe, support coroutines/Flow, intégré à Lifecycle |
| **Image loading** | Glide | Cache disque + mémoire automatique |
| **UI** | Material 3 + ViewBinding | Type-safe, plus de `findViewById` |
| **DI** | Aucune (manuelle) | Volontaire — projet à petite échelle, ajout de Hilt non justifié |
| **Sécurité** | Clé API dans `local.properties` + `BuildConfig` | Jamais commitée, injectée à la compilation |

### Points techniques notables

- **Modèle hybride** : `Movie` est à la fois entité Room (`@Entity`) et modèle Gson (`@SerializedName`), avec `@Ignore` sur `genreIds` (non persisté mais utilisé runtime pour le scoring).
- **Récupération parallèle des réalisateurs** : `coroutineScope { ... async { } .awaitAll() }` dans `SearchViewModel` pour fetcher les 20 crédits en parallèle au lieu de séquentiellement (≈ 10× plus rapide).
- **Algorithme de recommandation custom** documenté ligne par ligne dans `RecommendationViewModel`.

---

## 3. Problèmes non résolus

- **Filtre par acteur/réalisateur** dans Search : pas implémenté. Nécessiterait un appel intermédiaire à `/search/person` pour obtenir un `person_id`, puis `/discover/movie?with_cast=...` ou `with_crew=...`. Manque de temps.
- **Bug `setCurrent`** : la méthode dans `WatchlistRepository` ne remet pas les autres watchlists à `isCurrent = false`. Plusieurs watchlists peuvent donc être "courantes" simultanément en DB (mais `getCurrent()` ne renvoie que la première via `LIMIT 1`, donc l'utilisateur ne voit rien).
- **Pas de cache offline** : si l'utilisateur perd la connexion, Search/Details/Recommendation échouent silencieusement (juste un Toast d'erreur). Une couche de cache Room pour les réponses API aurait pu être ajoutée (mentionné dans les bonus du sujet).
- **Quiz** : les distracteurs (mauvaises réponses) viennent uniquement des films de la watchlist. Si la watchlist contient peu de films, certaines questions ne peuvent pas être générées (fallback sur "années proches" pour le type 1).
- **Recommendation au démarrage** : si l'utilisateur n'a aucun favori, l'algo retombe sur les films populaires TMDb. Pas idéal, mais documenté.

---

## 4. Git history

![Historique des commits (1/3)](./screenshots/git_log_1.png)
![Historique des commits (2/3)](./screenshots/git_log_2.png)
![Historique des commits (3/3)](./screenshots/git_log_3.png)

### Commits significatifs

#### Côté Walid

**1. `feat(search): add genre chips and year filter with parallel credits fetching`**
Ajout des filtres genre + année dans Search, avec récupération parallèle des réalisateurs via `coroutineScope` + `async`/`awaitAll`. C'est le commit qui rend Search vraiment conforme au sujet (qui demandait explicitement plusieurs critères de filtrage et l'affichage du réalisateur).

**2. `fix(model): make Movie compatible with both Room entity and TMDb API`**
Commit critique après le merge : le binôme avait réécrit `Movie.kt` comme entité Room pure, supprimant les `@SerializedName` Gson et plusieurs champs (`voteAverage`, `genreIds`, `backdropPath`). Sans ce fix, Retrofit ne désérialisait plus correctement les réponses TMDb. Solution : modèle hybride avec `@Entity` + `@SerializedName` + `@Ignore` sur les champs runtime.

**3. `feat: implement Recommendation screen with custom scoring algorithm`**
Implémentation de l'algo de recommandation pondéré, indépendant du système TMDb. Documente en commentaire d'en-tête la formule de score utilisée.

#### Côté Yassine

**4. `added Room entities (Movie, Watchlist, Quiz, UserRating)`**
Pose les fondations de toute la persistance locale : 4 entités Room qui structurent l'ensemble du modèle de données utilisateur. Sans ce commit, aucune watchlist, note ou favori ne pourrait être sauvegardé.

**5. `added DAOs and AppDatabase`**
Création des DAO (`MovieDao`, `WatchlistDao`, `QuizDao`, `UserRatingDao`) et de la base `AppDatabase` singleton. La requête `getMoviesInWatchlist` utilise une jointure SQL (INNER JOIN) entre `movies` et `watchlist_movies` — point clé qui a contraint l'architecture du modèle Movie partagé.

**6. `done watchlist, watchlist details et quiz screens`**
Finalisation des écrans Watchlist, Watchlist Details et Quiz (UI + ViewModels). Intègre l'algorithme de génération de questions avec 2 types (année de sortie + réalisateur) et des distracteurs intelligents.

---

## 5. Paragraphes individuels

### Walid CHEMSI

J'ai pris en charge toute la couche réseau (`TmdbApiService`, `RetrofitClient`, `MovieRepository`) ainsi que les écrans **Search**, **Details** et **Recommendation** avec leurs `ViewModel` respectifs et l'`MovieGridAdapter` partagé. J'ai aussi configuré la navigation initiale (`MainActivity`, `nav_graph.xml`).

La feature dont je suis le plus fier est **l'algorithme de recommandation custom** dans `RecommendationViewModel`. Le sujet exigeait un algorithme original (pas le système TMDb), j'ai conçu un scoring pondéré combinant note TMDb, correspondance avec les genres favoris, bonus d'excellence et malus d'ancienneté. La documentation en commentaire d'en-tête permet d'expliquer chaque étape clairement.

Ma plus grosse difficulté a été **l'intégration entre la couche réseau et la couche persistance** au moment du merge. La classe `Movie` devait servir à la fois de modèle pour Gson (désérialisation TMDb avec `@SerializedName`) et d'entité Room pour la persistance locale, alors qu'au départ chacun de nous l'avait pensée pour son propre usage. J'ai conçu un modèle hybride combinant `@Entity` + `@SerializedName` + `@Ignore` sur les champs runtime, pour qu'on n'ait à modifier le code ni de l'un ni de l'autre.

Ce qui m'a le plus surpris, c'est **la simplicité des coroutines Kotlin pour le parallélisme** : `coroutineScope { ... async { } .awaitAll() }` permet de fetcher 20 endpoints en parallèle en 3 lignes, là où en Java il aurait fallu des `ExecutorService` ou des callbacks chainés.

**Contribution estimée : 50 %**


### Mohamed Yassine Azaza

J'ai été responsable de toute la couche de données de l'application ainsi que de trois écrans principaux. J'ai conçu et implémenté les entités Room (`Movie`, `Watchlist`, `WatchlistMovie`, `Quiz`, `UserRating`), les DAOs associés (`WatchlistDao`, `MovieDao`, `QuizDao`, `UserRatingDao`) et la classe `AppDatabase`. J'ai ensuite développé les écrans Watchlist (`WatchlistFragment`, `WatchlistViewModel`, `WatchlistAdapter`) et WatchlistDetails (`WatchlistDetailsFragment`, `WatchlistDetailsViewModel`, `WatchlistDetailsAdapter`), permettant la gestion complète des listes de films. Enfin, j'ai implémenté l'écran Quiz (`QuizFragment`, `QuizViewModel`, `QuizAdapter`) avec un algorithme de génération automatique de questions basé sur les films présents dans une watchlist.

La partie dont je suis le plus fier est l'algorithme de génération de questions du quiz, qui analyse les films de la watchlist et génère deux types de questions avec des faux choix cohérents calculés automatiquement.

La principale difficulté a été la modélisation de la relation many-to-many entre films et watchlists dans Room. Un film peut appartenir à plusieurs watchlists, et une watchlist contient plusieurs films. Il a fallu créer une table intermédiaire `WatchlistMovie` avec une clé primaire composite, puis écrire une requête SQL avec `INNER JOIN` dans le DAO pour récupérer les films d'une watchlist spécifique.

Ce qui m'a le plus surpris est la puissance de `StateFlow` combiné aux coroutines : l'UI se met à jour automatiquement dès que la base de données change, sans callback manuel.

**Contribution estimée : 50%**

---

## 6. Démo vidéo

Voir le fichier [`demo.mp4`](./demo.mp4) à la racine du projet (max 2 min, voix off en français).

---

## 7. Lancer le projet

```bash
git clone https://git.unistra.fr/azaza/cinephile.git
cd cinephile
```

Créer un fichier `local.properties` à la racine avec :
```properties
tmdb_api_key=eebc2b301d1083d3171af932b9e709f4

```

Puis ouvrir le projet dans Android Studio (AGP 9.0.1+) et lancer sur un émulateur API 29+.
