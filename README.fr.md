<div align="center">

# openspin

**App Android libre pour les voitures dont l'écran parle Bosch mySPIN, en commençant par l'Alpine A110.**

[English](README.md) · Français

<img src="docs/images/car-screen.jpg" width="560" alt="Mire envoyée à la voiture : barres de couleur et cinq cibles numérotées">

</div>

> [!WARNING]
> **Expérimental. Jamais testé dans une vraie voiture.** L'app fonctionne avec le simulateur de ce
> dépôt, construit à partir de ce que d'autres projets ont publié. À l'arrêt uniquement, jamais en
> conduisant.

## Pourquoi

La première génération d'Alpine A110 affiche des apps de téléphone avec mySPIN, par câble USB. L'app
d'origine a quitté les stores : la voiture a toujours son menu mySPIN, mais plus rien à y connecter.
openspin veut redonner vie à cet écran.

## Ce que fait cette version

C'est une **sonde**. Elle répond à une question : la voiture accepte-t-elle de nous parler ?

1. Elle trouve la voiture en USB et affiche le nom annoncé.
2. Elle mène l'échange mySPIN et affiche la version et la taille de l'écran.
3. Elle envoie la mire ci-dessus et vous guide pour quelques touches.
4. Elle enregistre un journal à partager. L'app n'a pas accès à Internet : rien ne quitte le téléphone
   sans vous.

Carte, musique et le reste viendront quand une voiture aura répondu : voir la
[feuille de route](docs/roadmap.md) (en anglais).

## Essayer

1. Téléchargez l'APK depuis les [versions publiées](https://github.com/CorentinGC/openspin/releases)
   (Android 9 ou plus récent).
2. Suivez le [guide de test en voiture](docs/car-test.fr.md) : dix minutes, à l'arrêt.
3. Publiez le résultat dans un
   [rapport de véhicule](https://github.com/CorentinGC/openspin/issues/new?template=vehicle-report.yml).
   Le français est bienvenu.

## Questions

**En Bluetooth ou en Wi-Fi ?** Pas à notre connaissance : ces voitures attendent mySPIN sur le câble
USB. Un petit boîtier dans la voiture pourrait un jour faire le relais.

**iPhone ?** Non. Apple réserve l'accès aux accessoires USB à des fabricants agréés.

**Android Auto ?** C'est un autre protocole. openspin ne l'ajoute pas à la voiture.

## Licence

[GPL-3.0](LICENSE). Crédits dans [NOTICE](NOTICE). Projet non affilié à Alpine, Renault ou Bosch. La
documentation technique est en [anglais](README.md#documentation).
