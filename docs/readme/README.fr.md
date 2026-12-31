# Little Piano — apprendre le piano sur Android hors ligne

[简体中文](../../README.md) · [繁體中文](README.zh-TW.md) · [English](README.en.md) · [日本語](README.ja.md) · [한국어](README.ko.md) · Français · [Deutsch](README.de.md) · [Español](README.es.md)

Little Piano est une application Android open source pour les débutants : exercices sur partition, jeu de rythme, jeu libre et enregistrement des interprétations. Elle fonctionne hors ligne sur Android 7.0 (API 24) ou version ultérieure, sans compte ni autorisation de microphone.

[Site du projet](https://liuyueyi.github.io/nursery-rhyme-music/) · [Télécharger l’APK](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) · [Confidentialité](https://liuyueyi.github.io/nursery-rhyme-music/privacy-policy.html)

![Écran d’accueil de l’application](../home34.png)

## Fonctionnalités

- Suivre une notation chiffrée ou une portée, note par note, avec démonstration et vitesse réglable.
- Jouer à un jeu de rythme à trois vitesses et conserver ses scores sur l’appareil.
- Utiliser plusieurs sons d’instruments, jouer librement et enregistrer ses morceaux. Import et export de fichiers `.piano` individuels, jusqu’à 16 MiB par fichier.
- Chercher par titre, compositeur ou région, enregistrer des favoris et reprendre sa progression locale. Interface disponible en huit langues.

## Installation et compilation

Téléchargez l’APK signé depuis [GitHub Releases](https://github.com/liuyueyi/nursery-rhyme-music/releases/latest) et installez-le sur Android 7.0 ou plus récent. L’appareil peut demander l’autorisation d’installer depuis cette source.

Pour compiler : JDK 21, Android SDK 36, NDK 28.2.13676358 et CMake 3.22.1. Exécutez `./gradlew assembleDebug testDebugUnitTest lintDebug`. Voir le [guide de développement](../../README.md#构建和测试).

## Questions fréquentes

**Faut-il Internet ou un compte ?** L’application fonctionne hors ligne et sans compte. Le téléchargement et le partage via d’autres services peuvent nécessiter Internet.

**Le microphone est-il utilisé ?** Non. L’application enregistre les touches et leur synchronisation. La désinstallation ou l’effacement des données supprime les œuvres locales ; les sauvegardes et copies exportées peuvent subsister séparément.

**Toutes les chansons et tous les sons sont-ils sous licence MIT ?** Non. Le code original que les contributeurs sont autorisés à concéder est sous licence MIT. Les partitions, paroles, arrangements, échantillons et autres contenus tiers ont leurs propres droits. Les preuves d’autorisation mondiale du répertoire actuel sont incomplètes ; voir l’[étude des droits](../copyright-review.md) et les [sources audio](../recordings.md).

Développeur : yihui · [GitHub](https://github.com/liuyueyi/nursery-rhyme-music) · [Contact](mailto:yihuihuiyi@gmail.com) · [Licence MIT](../../LICENSE)
