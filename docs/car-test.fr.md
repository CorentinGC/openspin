# Tester dans votre voiture

[English](car-test.md) · Français

Dix minutes. **À l'arrêt, frein à main serré.** Rien n'est installé ni modifié dans la voiture.

## Il vous faut

- un téléphone Android 9 ou plus récent, avec l'APK des
  [versions publiées](https://github.com/CorentinGC/openspin/releases) ;
- un câble USB **de données** : si votre ordinateur voit le téléphone avec ce câble, c'est le bon ;
- une voiture avec une entrée mySPIN dans son menu.

## Étapes

1. Allumez la voiture et attendez que son écran démarre.
2. Branchez le téléphone sur la prise USB de données, pas sur une prise de charge seule.
3. Ouvrez **mySPIN** sur l'écran de la voiture.
4. Si Android propose d'ouvrir openspin, acceptez. Sinon, ouvrez openspin et appuyez sur **Démarrer**.
   Acceptez la demande d'accès USB.
5. Si une image apparaît dans la voiture, suivez ses consignes. Il y en a 7, de 7 secondes chacune.
   Faites exactement ce qui est demandé, rien d'autre : c'est ce qui permettra de comprendre le tactile.
6. Prenez l'écran de la voiture en photo. Vérifiez qu'on n'y voit ni plaque, ni visage, ni adresse.
7. Appuyez sur **Arrêter**, puis sur **Partager le journal**, et enregistrez le fichier.
8. Ouvrez un
   [rapport de véhicule](https://github.com/CorentinGC/openspin/issues/new?template=vehicle-report.yml)
   et joignez le journal. Lisez d'abord [ce qu'il contient](privacy.md) (en anglais).

## Ce que vous pouvez voir

| Sur le téléphone | Signification | Que faire |
|---|---|---|
| Aucune voiture détectée | La voiture n'a pas ouvert sa liaison USB | Essayez un autre câble, l'autre prise, et d'ouvrir mySPIN avant de brancher |
| Voiture détectée, dialogue en cours, puis rien | La voiture attend quelque chose que nous ignorons | Attendez une minute, arrêtez, partagez le journal |
| La voiture affiche notre image | **Ça marche** | Suivez l'écran de la voiture, partagez le journal et une photo |
| Session terminée avec une erreur | La voiture a raccroché | Partagez le journal |

Tous les résultats servent, échecs compris. « Aucune voiture détectée » ne crée pas de journal :
signalez-le avec la voiture, son année et vos essais.

Si tout reste bloqué, débranchez le câble : la voiture revient à la normale.
