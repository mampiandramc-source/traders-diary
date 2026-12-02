# Trader's Diary — Android native

Première base native Android en Kotlin + Jetpack Compose.

## Splash screen
- Utilise le logo PNG original dans `app/src/main/res/drawable-nodpi/traders_diary_logo.png`.
- Fond gris-noir profond `#111316`.
- Logo centré, sans texte ajouté.
- Reflet lumineux discret.
- Durée programmée : 4 secondes avant l'écran suivant.

## Ouvrir le projet
Ouvrir le dépôt dans Android Studio, avec JDK 17 et Android SDK 35. Laisser Gradle synchroniser les dépendances, puis lancer la configuration `app`.

## Compatibilité
- Minimum Android 6.0 (API 23).
- Cible Android 15 (API 35).

L'écran d'accueil après le splash est volontairement provisoire : il sera remplacé par le vrai tableau de bord Trader's Diary.
